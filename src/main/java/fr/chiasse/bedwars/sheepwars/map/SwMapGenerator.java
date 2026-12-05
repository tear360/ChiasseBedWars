package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

/**
 * Generateur d'arenes SheepWars.
 *
 * Structure : iles d'equipes en cercle autour du vide, ile centrale neutre,
 * iles secondaires servant de couverture, laines magiques et pads a moutons
 * neutres. Aucun pont n'est construit : les joueurs volent de plateforme en
 * plateforme avec leurs moutons.
 */
public final class SwMapGenerator {

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final AtomicInteger counter = new AtomicInteger();

    public SwMapGenerator(ChiasseBedWars plugin, WorldService worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    /**
     * Prefixe propre a SheepWars : le nettoyage des arenes BedWars ne doit
     * jamais toucher a une instance SheepWars en cours de creation.
     */
    public static final String WORLD_PREFIX = "bw_sw_";

    public static String worldName(ThemeId theme, long seed) {
        return WORLD_PREFIX + theme.key() + "_" + Long.toHexString(seed & 0xffffffL);
    }

    public SwArena generate(ThemeId theme, SheepWarsConfig config, long seed, int variant, String worldName) {
        ThemeId effective = theme == null ? ThemeId.CELESTE : theme;
        int teams = config.teams();
        int radius = config.islandRadius();
        int distance = config.islandDistance();
        int y = config.islandHeight();
        String name = worldName == null || worldName.isBlank()
                ? worldName(effective, seed) + "_" + counter.incrementAndGet()
                : worldName;
        World world = worlds.createVoidWorld(name);
        if (world == null) {
            return null;
        }
        try {
            Taste taste = Taste.of(effective);
            SwArena arena = new SwArena();
            arena.name = "sw_" + effective.key() + "_" + Long.toHexString(seed & 0xffffL);
            arena.world = world.getName();
            arena.theme = effective.name();
            arena.seed = seed;
            arena.variant = variant;
            arena.teamSize = config.playersPerTeam();

            List<TeamColor> colors = TeamColor.balanced(teams);
            double orbit = distance / 2.0;
            for (int i = 0; i < teams; i++) {
                double angle = Math.PI * 2 * i / teams + Math.PI / teams;
                int cx = (int) Math.round(Math.cos(angle) * orbit);
                int cz = (int) Math.round(Math.sin(angle) * orbit);
                TeamColor color = colors.get(i % colors.size());
                buildTeamIsland(world, cx, y, cz, radius, taste, color, angle);
                SwIsland island = new SwIsland(color.name(),
                        new SerializableLocation(world.getName(), cx + 0.5, y + 1, cz + 0.5, 0, 0),
                        new SerializableLocation(world.getName(), cx + 0.5, y + 1.4, cz + 0.5,
                                (float) Math.toDegrees(-angle) + 90f, 0),
                        radius);
                arena.islands.add(island);
                // deux laines magiques par ile d'equipe
                arena.magicWools.add(wool(world, cx + (int) (radius * 0.55), y + 1, cz, "RED", config));
                arena.magicWools.add(wool(world, cx - (int) (radius * 0.55), y + 1, cz + 2, "BLUE", config));
            }

            // ile centrale
            buildCenterIsland(world, 0, y, 0, config.centerRadius(), taste);
            arena.center = new SwIsland("CENTER",
                    new SerializableLocation(world.getName(), 0.5, y + 1, 0.5, 0, 0),
                    new SerializableLocation(world.getName(), 0.5, y + 1.4, 0.5, 0, 0),
                    config.centerRadius());
            for (int i = 0; i < 4; i++) {
                double angle = Math.PI / 2 * i;
                int nx = (int) Math.round(Math.cos(angle) * (config.centerRadius() * 0.5));
                int nz = (int) Math.round(Math.sin(angle) * (config.centerRadius() * 0.5));
                arena.neutralSpawns.add(new SerializableLocation(world.getName(), nx + 0.5, y + 1, nz + 0.5, 0, 0));
                arena.bonusPads.add(new SerializableLocation(world.getName(), nx + 0.5, y + 1, nz + 0.5, 0, 0));
                world.getBlockAt(nx, y + 1, nz).setBlockData(Material.LIGHT_GRAY_CARPET.createBlockData(), false);
            }
            arena.magicWools.add(wool(world, 0, y + 1, config.centerRadius() - 3, "GREEN", config));
            arena.magicWools.add(wool(world, 0, y + 1, -(config.centerRadius() - 3), "YELLOW", config));

            // iles secondaires (couvertures)
            int secondary = config.secondaryIslands();
            for (int i = 0; i < secondary; i++) {
                double angle = Math.PI * 2 * i / Math.max(1, secondary) + Math.PI / 8;
                int sx = (int) Math.round(Math.cos(angle) * orbit * 0.55);
                int sz = (int) Math.round(Math.sin(angle) * orbit * 0.55);
                buildSecondaryIsland(world, sx, y, sz, 5, taste);
                String bonus = switch (i % 3) {
                    case 0 -> "PURPLE";
                    case 1 -> "WHITE";
                    default -> "YELLOW";
                };
                arena.magicWools.add(wool(world, sx, y + 1, sz, bonus, config));
            }

            int extent = (int) Math.round(orbit + radius + 16);
            arena.minX = -extent;
            arena.maxX = extent;
            arena.minZ = -extent;
            arena.maxZ = extent;
            arena.minY = y - 16;
            arena.maxY = y + 24;
            arena.spectator = new SerializableLocation(world.getName(), 0.5, y + 26, 0.5, 0, 45);
            world.setSpawnLocation(0, y + 1, 0);
            return arena;
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Generation SheepWars impossible", throwable);
            worlds.deleteWorld(world.getName());
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Construction
    // ------------------------------------------------------------------

    private void buildTeamIsland(World world, int cx, int y, int cz, int radius, Taste taste,
                                 TeamColor color, double angle) {
        disc(world, cx, y, cz, radius, taste.top.createBlockData());
        disc(world, cx, y - 1, cz, radius, taste.fill.createBlockData());
        disc(world, cx, y - 2, cz, Math.max(2, radius - 2), taste.fill.createBlockData());
        disc(world, cx, y - 3, cz, Math.max(2, radius - 4), taste.stone.createBlockData());
        disc(world, cx, y - 4, cz, Math.max(2, radius - 6), taste.stone.createBlockData());

        // bordure colorée
        ring(world, cx, y, cz, radius, color.wool().createBlockData());
        // couverture côté extérieur (protège des tirs venant du centre)
        int wallX = cx + (int) Math.round(Math.cos(angle) * (radius - 3));
        int wallZ = cz + (int) Math.round(Math.sin(angle) * (radius - 3));
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 3) {
                    continue;
                }
                world.getBlockAt(wallX + dx, y + 1, wallZ + dz)
                        .setBlockData(taste.cover.createBlockData(), false);
                if (Math.abs(dx) + Math.abs(dz) <= 2) {
                    world.getBlockAt(wallX + dx, y + 2, wallZ + dz)
                            .setBlockData(taste.cover.createBlockData(), false);
                }
            }
        }
        // lanterne au centre de l'ile
        world.getBlockAt(cx, y + 1, cz).setBlockData(Material.LANTERN.createBlockData(), false);
    }

    private void buildCenterIsland(World world, int cx, int y, int cz, int radius, Taste taste) {
        disc(world, cx, y, cz, radius, taste.top.createBlockData());
        disc(world, cx, y - 1, cz, radius, taste.fill.createBlockData());
        disc(world, cx, y - 2, cz, Math.max(3, radius - 3), taste.stone.createBlockData());
        disc(world, cx, y - 3, cz, Math.max(3, radius - 5), taste.stone.createBlockData());
        ring(world, cx, y, cz, radius, taste.accent.createBlockData());
        // petit temple central
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 4) {
                    world.getBlockAt(cx + dx, y + 1, cz + dz)
                            .setBlockData(taste.accent.createBlockData(), false);
                }
            }
        }
        world.getBlockAt(cx, y + 2, cz).setBlockData(Material.BEACON.createBlockData(), false);
        world.getBlockAt(cx, y + 3, cz).setBlockData(Material.SEA_LANTERN.createBlockData(), false);
    }

    private void buildSecondaryIsland(World world, int cx, int y, int cz, int radius, Taste taste) {
        disc(world, cx, y, cz, radius, taste.top.createBlockData());
        disc(world, cx, y - 1, cz, radius, taste.fill.createBlockData());
        disc(world, cx, y - 2, cz, Math.max(1, radius - 2), taste.stone.createBlockData());
        ring(world, cx, y, cz, radius, taste.accent.createBlockData());
    }

    private static void disc(World world, int cx, int y, int cz, int radius, BlockData data) {
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= r2) {
                    world.getBlockAt(cx + dx, y, cz + dz).setBlockData(data, false);
                }
            }
        }
    }

    private static void ring(World world, int cx, int y, int cz, int radius, BlockData data) {
        int outer = radius * radius;
        int inner = Math.max(0, radius - 1) * Math.max(0, radius - 1);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d = dx * dx + dz * dz;
                if (d <= outer && d > inner) {
                    world.getBlockAt(cx + dx, y, cz + dz).setBlockData(data, false);
                }
            }
        }
    }

    private SwMagicWoolSpot wool(World world, int x, int y, int z, String bonus,
                                 SheepWarsConfig config) {
        world.getBlockAt(x, y, z).setBlockData(woolMaterial(bonus).createBlockData(), false);
        return new SwMagicWoolSpot(bonus,
                new SerializableLocation(world.getName(), x + 0.5, y, z + 0.5, 0, 0),
                config.magicWoolRespawnSeconds());
    }

    public static Material woolMaterial(String bonus) {
        return switch (bonus == null ? "WHITE" : bonus.toUpperCase()) {
            case "RED" -> Material.RED_WOOL;
            case "GREEN" -> Material.GREEN_WOOL;
            case "BLUE" -> Material.BLUE_WOOL;
            case "YELLOW" -> Material.YELLOW_WOOL;
            case "PURPLE" -> Material.PURPLE_WOOL;
            default -> Material.WHITE_WOOL;
        };
    }

    /** Palette de materiaux par theme. */
    private record Taste(Material top, Material fill, Material stone, Material accent, Material cover) {

        static Taste of(ThemeId theme) {
            return switch (theme) {
                case MEDIEVAL -> new Taste(Material.GRASS_BLOCK, Material.DIRT, Material.STONE_BRICKS,
                        Material.OAK_FENCE, Material.COBBLESTONE);
                case FUTURISTE -> new Taste(Material.LIGHT_GRAY_CONCRETE, Material.GRAY_CONCRETE,
                        Material.IRON_BLOCK, Material.SEA_LANTERN, Material.LIGHT_BLUE_STAINED_GLASS);
                case NATURE -> new Taste(Material.MOSS_BLOCK, Material.DIRT, Material.DRIPSTONE_BLOCK,
                        Material.OAK_LEAVES, Material.OAK_LOG);
                case VOLCANIQUE -> new Taste(Material.BLACKSTONE, Material.BASALT, Material.OBSIDIAN,
                        Material.MAGMA_BLOCK, Material.POLISHED_BLACKSTONE_BRICKS);
                case CELESTE -> new Taste(Material.WHITE_CONCRETE, Material.QUARTZ_BLOCK,
                        Material.SMOOTH_QUARTZ, Material.END_ROD, Material.GLASS);
                case INDUSTRIEL -> new Taste(Material.GRAY_CONCRETE, Material.ANDESITE,
                        Material.DEEPSLATE_BRICKS, Material.CHAIN, Material.IRON_BARS);
                case DESERTIQUE -> new Taste(Material.SAND, Material.SANDSTONE, Material.CUT_SANDSTONE,
                        Material.CHISELED_SANDSTONE, Material.SANDSTONE_WALL);
                case AQUATIQUE -> new Taste(Material.SAND, Material.PRISMARINE, Material.PRISMARINE_BRICKS,
                        Material.SEA_LANTERN, Material.TUBE_CORAL_BLOCK);
                case SPATIAL -> new Taste(Material.PURPLE_CONCRETE, Material.PURPUR_BLOCK,
                        Material.END_STONE_BRICKS, Material.END_ROD, Material.PURPLE_STAINED_GLASS);
            };
        }
    }

    /** Liste des themes disponibles pour les commandes et le generateur. */
    public static List<ThemeId> sheepThemes() {
        return new ArrayList<>(List.of(ThemeId.CELESTE, ThemeId.VOLCANIQUE, ThemeId.MEDIEVAL,
                ThemeId.SPATIAL, ThemeId.AQUATIQUE, ThemeId.NATURE, ThemeId.FUTURISTE,
                ThemeId.DESERTIQUE, ThemeId.INDUSTRIEL));
    }
}
