package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GeneratorPoint;
import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.model.ThemeId;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Generateur procedural d'arenes BedWars.
 *
 * <p>Le generateur construit une ile centrale, un anneau d'iles d'equipes
 * symetriques et separees par le vide, les plateformes de lit, les spawns et
 * les generateurs. Aucun pont ne relie les iles : les joueurs construisent
 * le leur. Toutes les positions sont determinees par la seed, ce qui rend une
 * map parfaitement reproductible.</p>
 */
public final class MapGenerator {

    private enum Shape {
        ROUND, SQUARE, DIAMOND;

        boolean inside(double dx, double dz, double radius) {
            double ax = Math.abs(dx);
            double az = Math.abs(dz);
            return switch (this) {
                case SQUARE -> ax <= radius * 0.82 && az <= radius * 0.82;
                case DIAMOND -> (ax + az) <= radius * 1.25;
                default -> (dx * dx + dz * dz) <= radius * radius;
            };
        }
    }

    /** Version de geometrie : incrementee quand les maps doivent etre regenerees. */
    public static final String MAP_VERSION = "4";

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final ThemeRegistry themes = ThemeRegistry.get();

    public MapGenerator(ChiasseBedWars plugin, WorldService worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    public Arena generate(ThemeId themeId, GameModeType mode, long seed, int variant, String worldName) {
        ThemeDefinition theme = themes.of(themeId);
        World world = worlds.createVoidWorld(worldName);
        if (world == null) {
            throw new IllegalStateException("Impossible de creer le monde " + worldName);
        }

        int centerRadius = Math.max(12, plugin.config().integer("mapgen.center-radius", 22));
        int islandRadius = Math.max(10, plugin.config().integer("mapgen.island-radius", 18));
        int distance = Math.max(islandRadius * 2 + centerRadius + 8,
                plugin.config().integer("mapgen.island-distance", 68));
        int top = plugin.config().integer("mapgen.island-height", 70);
        int bedRadius = Math.max(4, plugin.config().integer("mapgen.bed-platform-radius", 7));
        int variantCount = Math.max(1, plugin.config().integer("mapgen.variants-per-theme", 3));

        int chosenVariant = Math.floorMod(variant, variantCount);
        Shape shape = Shape.values()[chosenVariant % Shape.values().length];
        double angleOffset = switch (chosenVariant % 3) {
            case 1 -> Math.PI / 16.0;
            case 2 -> Math.PI / 8.0;
            default -> 0.0;
        };
        int bridgeWidth = 0;

        Random random = new Random(seed);

        int teams = Math.max(2, mode.teams());
        List<TeamColor> colors = TeamColor.balanced(teams);

        int[] teamX = new int[teams];
        int[] teamZ = new int[teams];
        for (int i = 0; i < teams; i++) {
            double angle = (Math.PI * 2.0 * i / teams) + angleOffset;
            teamX[i] = (int) Math.round(Math.cos(angle) * distance);
            teamZ[i] = (int) Math.round(Math.sin(angle) * distance);
        }

        // Prechargement cible : uniquement les chunks qui recoivent des blocs.
        preloadChunks(world, teamX, teamZ, islandRadius, centerRadius);

        // Ile centrale
        buildIsland(world, 0, 0, top, centerRadius, Shape.ROUND, theme, random, true);
        buildCenterMonument(world, top, theme);
        Arena arena = new Arena();
        arena.name = "gen-" + themeId.key() + "-" + Long.toHexString(seed);
        arena.world = world.getName();
        arena.theme = themeId.name();
        arena.mode = mode.name();
        arena.source = "generated";
        arena.seed = seed;
        arena.variant = chosenVariant;
        arena.createdAt = System.currentTimeMillis();
        arena.center = new SerializableLocation(world.getName(), 0.5, top + 1, 0.5, 180f, 0f);
        arena.spectator = new SerializableLocation(world.getName(), 0.5, top + 26, 0.5, 90f, 60f);
        arena.metadata.put("variant", switch (chosenVariant % 3) {
            case 1 -> "etoile";
            case 2 -> "diamant";
            default -> "anneau";
        });
        arena.metadata.put("shape", shape.name().toLowerCase(Locale.ROOT));
        arena.metadata.put("bridge-width", "0");
        arena.metadata.put("map-version", MAP_VERSION);

        List<GeneratorPoint> centerGenerators = buildCenterGenerators(world, top, theme);
        arena.generators.addAll(centerGenerators);

        for (int i = 0; i < teams; i++) {
            int cx = teamX[i];
            int cz = teamZ[i];
            TeamColor color = colors.get(i);

            buildIsland(world, cx, cz, top, islandRadius, shape, theme, random, false);

            double length = Math.hypot(cx, cz);
            double dirX = length == 0 ? 1 : -cx / length;
            double dirZ = length == 0 ? 0 : -cz / length;

            buildTeamFacilities(world, arena, theme, random, color, cx, cz, top, islandRadius,
                    bedRadius, dirX, dirZ, chosenVariant);
        }

        // Decorations du centre (hors trajets des ponts)
        Decorations.decorateCenter(world, themeId, random, top, centerRadius);

        int spread = distance + islandRadius + 20;
        arena.minX = -spread;
        arena.maxX = spread;
        arena.minZ = -spread;
        arena.maxZ = spread;
        arena.minY = top - 50;
        arena.maxY = top + 70;

        world.setSpawnLocation(0, top + 1, 0);
        return arena;
    }

    // ------------------------------------------------------------------
    // Terrain
    // ------------------------------------------------------------------

    /**
     * Charge en une seule passe les chunks qui vont recevoir des blocs : disques
     * des iles et couloirs de ponts. Charger toute la zone englobante generait
     * des centaines de chunks vides (plusieurs secondes de blocage du thread
     * principal) ; a l'inverse, laisser chaque pose de bloc declencher son propre
     * chargement coute encore plus cher (une synchronisation par chunk).
     */
    private void preloadChunks(World world, int[] teamX, int[] teamZ, int islandRadius, int centerRadius) {
        Set<Long> chunks = new HashSet<>();
        addChunkDisc(chunks, 0, 0, centerRadius + 3);
        for (int i = 0; i < teamX.length; i++) {
            addChunkDisc(chunks, teamX[i], teamZ[i], islandRadius + 3);
        }
        // Chargement synchrone : les chunks de la zone de spawn sont deja charges par
        // Paper a la creation du monde ; cette boucle ne complete que les bords.
        // (Un join() sur getChunkAtAsync bloquerait le thread principal : le chunk
        // system a besoin des ticks pour faire progresser les chargements.)
        for (long key : chunks) {
            int chunkX = (int) (key >> 32);
            int chunkZ = (int) key;
            try {
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    world.getChunkAt(chunkX, chunkZ);
                }
            } catch (Throwable ignored) {
                // un chunk manquant sera charge a la pose du premier bloc
            }
        }
    }

    private static void addChunkDisc(Set<Long> chunks, int centerX, int centerZ, int radius) {
        int minChunkX = (centerX - radius) >> 4;
        int maxChunkX = (centerX + radius) >> 4;
        int minChunkZ = (centerZ - radius) >> 4;
        int maxChunkZ = (centerZ + radius) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                chunks.add(chunkKey(chunkX, chunkZ));
            }
        }
    }

    private static void addChunkSegment(Set<Long> chunks, int fromX, int fromZ, int toX, int toZ,
                                        double radius) {
        double minX = Math.min(fromX, toX) - radius;
        double maxX = Math.max(fromX, toX) + radius;
        double minZ = Math.min(fromZ, toZ) - radius;
        double maxZ = Math.max(fromZ, toZ) + radius;
        int minChunkX = (int) Math.floor(minX) >> 4;
        int maxChunkX = (int) Math.floor(maxX) >> 4;
        int minChunkZ = (int) Math.floor(minZ) >> 4;
        int maxChunkZ = (int) Math.floor(maxZ) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                double rectMinX = chunkX * 16.0 - radius;
                double rectMaxX = chunkX * 16.0 + 15.0 + radius;
                double rectMinZ = chunkZ * 16.0 - radius;
                double rectMaxZ = chunkZ * 16.0 + 15.0 + radius;
                if (segmentIntersectsRect(fromX, fromZ, toX, toZ, rectMinX, rectMinZ, rectMaxX, rectMaxZ)) {
                    chunks.add(chunkKey(chunkX, chunkZ));
                }
            }
        }
    }

    /** Test precis segment / rectangle (Liang-Barsky) : aucun chunk du pont oublie. */
    private static boolean segmentIntersectsRect(double x0, double z0, double x1, double z1,
                                                 double minX, double minZ, double maxX, double maxZ) {
        double dx = x1 - x0;
        double dz = z1 - z0;
        double tMin = 0.0;
        double tMax = 1.0;
        double[] p = {-dx, dx, -dz, dz};
        double[] q = {x0 - minX, maxX - x0, z0 - minZ, maxZ - z0};
        for (int axis = 0; axis < 4; axis++) {
            if (Math.abs(p[axis]) < 1.0E-9) {
                if (q[axis] < 0.0) {
                    return false;
                }
                continue;
            }
            double t = q[axis] / p[axis];
            if (p[axis] < 0.0) {
                tMin = Math.max(tMin, t);
            } else {
                tMax = Math.min(tMax, t);
            }
            if (tMin > tMax) {
                return false;
            }
        }
        return true;
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private void buildIsland(World world, int cx, int cz, int top, int radius, Shape shape,
                             ThemeDefinition theme, Random random, boolean center) {
        BlockData surface = theme.surface().createBlockData();
        BlockData secondary = theme.secondary().createBlockData();
        BlockData filler = theme.filler().createBlockData();
        BlockData accent = theme.accent().createBlockData();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (!shape.inside(dx, dz, radius)) {
                    continue;
                }
                boolean rim = !shape.inside(dx, dz, radius - 2.5);
                boolean inner = shape.inside(dx, dz, radius - 6);

                BlockData topData = surface;
                if (rim) {
                    topData = secondary;
                } else if (center && inner && ((Math.abs(dx) <= 1) || (Math.abs(dz) <= 1))) {
                    topData = accent;
                } else if (random.nextDouble() < 0.06) {
                    topData = secondary;
                }
                WorldService.place(world, cx + dx, top, cz + dz, topData);

                WorldService.place(world, cx + dx, top - 1, cz + dz, rim ? filler : secondary);
                WorldService.place(world, cx + dx, top - 2, cz + dz, filler);
                WorldService.place(world, cx + dx, top - 3, cz + dz, filler);

                if (shape.inside(dx, dz, radius - 4)) {
                    WorldService.place(world, cx + dx, top - 4, cz + dz, filler);
                }
                if (shape.inside(dx, dz, radius - 7)) {
                    WorldService.place(world, cx + dx, top - 5, cz + dz, filler);
                }
            }
        }
    }

    /**
     * Pont rasterise comme un segment epais : on teste chaque bloc de la boite
     * englobante contre la distance au segment. Contrairement a un pas a pas
     * le long de la ligne, cela garantit une bande pleine et connexe (4-voisins)
     * quel que soit l'angle, y compris les ponts en diagonale a 45 degres.
     * Le trajet commence dans l'ile d'equipe et se termine dans l'ile centrale :
     * aucun trou possible aux extremites.
     */
    private void buildBridge(World world, int cx, int cz, double dirX, double dirZ,
                             int centerRadius, int islandRadius, int top, int width, ThemeDefinition theme) {
        double start = Math.max(2.0, islandRadius * 0.55);
        double end = Math.max(2.0, centerRadius * 0.5);
        double ax = cx + dirX * start;
        double az = cz + dirZ * start;
        double bx = -dirX * end;
        double bz = -dirZ * end;
        double dx = bx - ax;
        double dz = bz - az;
        double lengthSq = dx * dx + dz * dz;
        if (lengthSq < 1.0E-6) {
            return;
        }
        double half = Math.max(1.5, width / 2.0 + 0.35);
        double halfSq = half * half;

        BlockData deck = theme.bridge().createBlockData();
        BlockData side = theme.secondary().createBlockData();
        BlockData filler = theme.filler().createBlockData();

        int minX = (int) Math.floor(Math.min(ax, bx) - half - 1);
        int maxX = (int) Math.ceil(Math.max(ax, bx) + half + 1);
        int minZ = (int) Math.floor(Math.min(az, bz) - half - 1);
        int maxZ = (int) Math.ceil(Math.max(az, bz) + half + 1);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double px = x + 0.5 - ax;
                double pz = z + 0.5 - az;
                double t = (px * dx + pz * dz) / lengthSq;
                if (t < 0.0 || t > 1.0) {
                    continue;
                }
                double ox = px - dx * t;
                double oz = pz - dz * t;
                if (ox * ox + oz * oz > halfSq) {
                    continue;
                }
                WorldService.place(world, x, top, z, deck);
                WorldService.place(world, x, top - 1, z, side);
                WorldService.place(world, x, top - 2, z, filler);
            }
        }

        // Piliers de soutien reguliers sous le tablier
        int pillars = (int) Math.floor(Math.sqrt(lengthSq) / 9.0);
        for (int index = 0; index <= pillars; index++) {
            double t = pillars == 0 ? 0.5 : index / (double) pillars;
            int pillarX = (int) Math.floor(ax + dx * t);
            int pillarZ = (int) Math.floor(az + dz * t);
            for (int down = 3; down <= 6; down++) {
                WorldService.place(world, pillarX, top - down, pillarZ, side);
            }
        }
    }

    private void buildTeamFacilities(World world, Arena arena, ThemeDefinition theme, Random random,
                                     TeamColor color, int cx, int cz, int top, int islandRadius,
                                     int bedRadius, double dirX, double dirZ, int variant) {
        // Plateforme de lit, decalee a l'oppose du centre
        int bedCenterX = (int) Math.round(cx - dirX * 4);
        int bedCenterZ = (int) Math.round(cz - dirZ * 4);
        BlockData platform = color.concrete().createBlockData();
        BlockData platformRim = theme.secondary().createBlockData();
        BlockData spawnGround = color.concrete().createBlockData();

        for (int dx = -bedRadius; dx <= bedRadius; dx++) {
            for (int dz = -bedRadius; dz <= bedRadius; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > bedRadius) {
                    continue;
                }
                int x = bedCenterX + dx;
                int z = bedCenterZ + dz;
                WorldService.place(world, x, top, z,
                        distance > bedRadius - 1.5 ? platformRim : platform);
            }
        }

        // Lit : pied + tete, oriente vers l'exterieur
        BlockFace facing;
        double outwardX = -dirX;
        double outwardZ = -dirZ;
        if (Math.abs(outwardX) >= Math.abs(outwardZ)) {
            facing = outwardX >= 0 ? BlockFace.EAST : BlockFace.WEST;
        } else {
            facing = outwardZ >= 0 ? BlockFace.SOUTH : BlockFace.NORTH;
        }
        int bedX = bedCenterX;
        int bedZ = bedCenterZ;
        placeBed(world, bedX, top + 1, bedZ, facing, color.bed());

        // Spawn face au centre, degage
        int spawnX = (int) Math.round(cx + dirX * 3);
        int spawnZ = (int) Math.round(cz + dirZ * 3);
        WorldService.place(world, spawnX, top, spawnZ, spawnGround);
        org.bukkit.Location spawnLocation = new org.bukkit.Location(world,
                spawnX + 0.5, top + 1, spawnZ + 0.5);
        spawnLocation.setDirection(new Vector(dirX, 0, dirZ));

        ArenaTeam team = new ArenaTeam(color, SerializableLocation.of(spawnLocation));
        team.bed = new SerializableLocation(world.getName(), bedX + 0.5, top + 1, bedZ + 0.5,
                spawnLocation.getYaw(), 0f);
        team.bedFacing = new SerializableLocation(world.getName(),
                bedX + facing.getModX() + 0.5, top + 1, bedZ + facing.getModZ() + 0.5, 0f, 0f);
        team.shopRadius = Math.max(8, bedRadius + 4);

        // Generateurs d'equipe (fer / or) sur le pourtour interne
        double perpX = -dirZ;
        double perpZ = dirX;
        team.generators.add(createGenerator(world, arena, theme, color, GeneratorType.IRON,
                cx + (int) Math.round(perpX * 5) + (int) Math.round(dirX * 2),
                cz + (int) Math.round(perpZ * 5) + (int) Math.round(dirZ * 2), top, random));
        team.generators.add(createGenerator(world, arena, theme, color, GeneratorType.GOLD,
                cx - (int) Math.round(perpX * 5) + (int) Math.round(dirX * 2),
                cz - (int) Math.round(perpZ * 5) + (int) Math.round(dirZ * 2), top, random));

        arena.teams.add(team);

        Decorations.decorateTeamIsland(world, ThemeId.parse(theme.id().name()), random, cx, cz, top,
                islandRadius, bedCenterX, bedCenterZ, dirX, dirZ, variant);
    }

    private GeneratorPoint createGenerator(World world, Arena arena, ThemeDefinition theme,
                                           TeamColor color, GeneratorType type, int x, int z, int top,
                                           Random random) {
        // Nettoyage et socle
        WorldService.place(world, x, top, z, theme.accent().createBlockData());
        for (int air = top + 1; air <= top + 3; air++) {
            WorldService.place(world, x, air, z, Material.AIR.createBlockData());
        }
        GeneratorPoint point = new GeneratorPoint(type,
                new SerializableLocation(world.getName(), x + 0.5, top + 1, z + 0.5, 0f, 0f),
                color == null ? null : color.name());
        if (color == null) {
            arena.generators.add(point);
        }
        return point;
    }

    private void buildCenterMonument(World world, int top, ThemeDefinition theme) {
        Material accent = theme.accent();
        Material light = theme.light();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = 1; y <= 4; y++) {
                    WorldService.place(world, dx, top + y, dz,
                            (y == 4 ? accent : theme.secondary()).createBlockData());
                }
            }
        }
        WorldService.place(world, 0, top + 5, 0, light.createBlockData());
        // Marques de couleur au sol pour rendre le centre reconnaissable
        for (int dx = -3; dx <= 3; dx++) {
            WorldService.place(world, dx, top, 0, accent.createBlockData());
            WorldService.place(world, 0, top, dx, accent.createBlockData());
        }
    }

    private List<GeneratorPoint> buildCenterGenerators(World world, int top, ThemeDefinition theme) {
        List<GeneratorPoint> points = new ArrayList<>();
        int[][] diamondSpots = {{10, 0}, {-10, 0}};
        int[][] emeraldSpots = {{0, 10}, {0, -10}};
        for (int[] spot : diamondSpots) {
            points.add(centerGenerator(world, theme, GeneratorType.DIAMOND, spot[0], spot[1], top));
        }
        for (int[] spot : emeraldSpots) {
            points.add(centerGenerator(world, theme, GeneratorType.EMERALD, spot[0], spot[1], top));
        }
        return points;
    }

    private GeneratorPoint centerGenerator(World world, ThemeDefinition theme, GeneratorType type,
                                           int x, int z, int top) {
        WorldService.place(world, x, top, z, theme.secondary().createBlockData());
        for (int air = top + 1; air <= top + 3; air++) {
            WorldService.place(world, x, air, z, Material.AIR.createBlockData());
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                WorldService.place(world, x + dx, top, z + dz, theme.bridge().createBlockData());
            }
        }
        return new GeneratorPoint(type,
                new SerializableLocation(world.getName(), x + 0.5, top + 1, z + 0.5, 0f, 0f),
                null);
    }

    private void placeBed(World world, int x, int y, int z, BlockFace facing, Material material) {
        Block foot = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x + facing.getModX(), y, z + facing.getModZ());
        BlockData footData = material.createBlockData();
        if (footData instanceof Bed bed) {
            bed.setPart(Bed.Part.FOOT);
            bed.setFacing(facing);
        }
        foot.setBlockData(footData, false);
        BlockData headData = material.createBlockData();
        if (headData instanceof Bed bed) {
            bed.setPart(Bed.Part.HEAD);
            bed.setFacing(facing);
        }
        head.setBlockData(headData, false);
    }

    /** Une arene generee par une ancienne version doit etre regeneree. */
    public static boolean currentGeometry(Arena arena) {
        if (arena == null) {
            return false;
        }
        if (!"generated".equalsIgnoreCase(arena.source)) {
            return true;
        }
        return arena.metadata != null && MAP_VERSION.equals(arena.metadata.get("map-version"));
    }

    /** Genere un nom de monde unique pour une arene. */
    public static String worldName(ThemeId theme, long seed) {
        return "bw_arena_" + theme.key() + "_" + Long.toHexString(seed)
                + "_" + Integer.toHexString(seedCount++);
    }

    private static int seedCount = (int) (System.currentTimeMillis() & 0x7fff);

    public Arena preview(String name, ThemeId theme, GameModeType mode, long seed, int variant) {
        Arena generated = generate(theme, mode, seed, variant, worldName(theme, seed));
        if (generated != null) {
            generated.name = name;
        }
        return generated;
    }

    public boolean worldLoaded(String name) {
        return Bukkit.getWorld(name) != null;
    }
}
