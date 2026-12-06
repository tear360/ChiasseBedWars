package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

/**
 * Generateur d'arenes SheepWars.
 *
 * Structure : iles d'equipes en cercle autour du vide, ile centrale neutre,
 * iles secondaires servant de couverture, laines magiques et pads a moutons
 * neutres. Aucun pont n'est construit : les joueurs volent de plateforme en
 * plateforme avec leurs moutons.
 *
 * La generation est decoupee en deux temps pour ne jamais bloquer le serveur :
 * le plan (geometrie + liste de blocs) est calcule sur un thread asynchrone,
 * les chunks utiles sont generes par le chunk system, puis les blocs sont poses
 * sur le thread principal par tranches de quelques millisecondes reparties sur
 * plusieurs ticks. Le monde est cree sans prechargement de la zone de spawn et
 * aucun chunk n'est genere pendant la pose : ni la creation du monde ni la pose
 * ne bloquent un tick entier.
 */
public final class SwMapGenerator {

    /**
     * Prefixe propre a SheepWars : le nettoyage des arenes BedWars ne doit
     * jamais toucher a une instance SheepWars en cours de creation.
     */
    public static final String WORLD_PREFIX = "bw_sw_";

    /** Budget de pose de blocs par tick (ms). */
    private static final long SLICE_MILLIS = 12L;
    /** Garde-fou : une generation ne doit pas s'eterniser. */
    private static final int MAX_TICKS = 600;
    /** Garde-fou du prechargement des chunks (40 s). */
    private static final long PRELOAD_TIMEOUT_TICKS = 800L;

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final AtomicInteger counter = new AtomicInteger();

    public SwMapGenerator(ChiasseBedWars plugin, WorldService worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    public static String worldName(ThemeId theme, long seed) {
        return WORLD_PREFIX + theme.key() + "_" + Long.toHexString(seed & 0xffffffL);
    }

    // ------------------------------------------------------------------
    // Plan (pur, executable hors thread principal)
    // ------------------------------------------------------------------

    /** Un bloc a poser : aucune reference Bukkit hors Material. */
    public record Placement(int x, int y, int z, Material material) {
    }

    /** Geometrie complete d'une arene, prete a etre posee dans un monde. */
    public record Plan(SwArena arena, List<Placement> blocks, int spawnY) {
    }

    /**
     * Calcule la geometrie de l'arene sans toucher a un monde : peut tourner
     * sur un thread asynchrone.
     */
    public Plan plan(ThemeId theme, SheepWarsConfig config, long seed, int variant, String worldName) {
        ThemeId effective = theme == null ? ThemeId.CELESTE : theme;
        int teams = config.teams();
        int radius = config.islandRadius();
        int distance = config.islandDistance();
        int y = config.islandHeight();
        String name = worldName == null || worldName.isBlank()
                ? worldName(effective, seed) + "_" + counter.incrementAndGet()
                : worldName;

        Taste taste = Taste.of(effective);
        List<Placement> blocks = new ArrayList<>();
        SwArena arena = new SwArena();
        arena.name = "sw_" + effective.key() + "_" + Long.toHexString(seed & 0xffffL);
        arena.world = name;
        arena.theme = effective.name();
        arena.seed = seed;
        arena.variant = variant;
        arena.teamSize = config.playersPerTeam();

        // maps.variants : nombre de dispositions structurelles par theme. Le seed
        // choisit laquelle : deux generations de seeds differents ne produisent pas
        // exactement la meme arene, tout en restant deterministes pour un seed donne.
        int mapVariant = (int) Math.floorMod(seed, (long) Math.max(1, config.mapVariants()));
        double variantOffset = mapVariant * (Math.PI / 32.0);

        List<TeamColor> colors = TeamColor.balanced(teams);
        double orbit = distance / 2.0;
        for (int i = 0; i < teams; i++) {
            double angle = Math.PI * 2 * i / teams + Math.PI / teams + variantOffset;
            int cx = (int) Math.round(Math.cos(angle) * orbit);
            int cz = (int) Math.round(Math.sin(angle) * orbit);
            TeamColor color = colors.get(i % colors.size());
            buildTeamIsland(blocks, cx, y, cz, radius, taste, color, angle);
            SwIsland island = new SwIsland(color.name(),
                    new SerializableLocation(name, cx + 0.5, y + 1, cz + 0.5, 0, 0),
                    new SerializableLocation(name, cx + 0.5, y + 1.4, cz + 0.5,
                            (float) Math.toDegrees(-angle) + 90f, 0),
                    radius);
            arena.islands.add(island);
            arena.magicWools.add(wool(blocks, cx + (int) (radius * 0.55), y + 1, cz, "RED", config));
            arena.magicWools.add(wool(blocks, cx - (int) (radius * 0.55), y + 1, cz + 2, "BLUE", config));
        }

        buildCenterIsland(blocks, 0, y, 0, config.centerRadius(), taste);
        arena.center = new SwIsland("CENTER",
                new SerializableLocation(name, 0.5, y + 1, 0.5, 0, 0),
                new SerializableLocation(name, 0.5, y + 1.4, 0.5, 0, 0),
                config.centerRadius());
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 2 * i;
            int nx = (int) Math.round(Math.cos(angle) * (config.centerRadius() * 0.5));
            int nz = (int) Math.round(Math.sin(angle) * (config.centerRadius() * 0.5));
            arena.neutralSpawns.add(new SerializableLocation(name, nx + 0.5, y + 1, nz + 0.5, 0, 0));
            arena.bonusPads.add(new SerializableLocation(name, nx + 0.5, y + 1, nz + 0.5, 0, 0));
            blocks.add(new Placement(nx, y + 1, nz, Material.LIGHT_GRAY_CARPET));
        }
        arena.magicWools.add(wool(blocks, 0, y + 1, config.centerRadius() - 3, "GREEN", config));
        arena.magicWools.add(wool(blocks, 0, y + 1, -(config.centerRadius() - 3), "YELLOW", config));

        int secondary = Math.max(0, config.secondaryIslands() + mapVariant % 2);
        for (int i = 0; i < secondary; i++) {
            double angle = Math.PI * 2 * i / Math.max(1, secondary) + Math.PI / 8 + variantOffset;
            int sx = (int) Math.round(Math.cos(angle) * orbit * 0.55);
            int sz = (int) Math.round(Math.sin(angle) * orbit * 0.55);
            buildSecondaryIsland(blocks, sx, y, sz, 5, taste);
            String bonus = switch (i % 3) {
                case 0 -> "PURPLE";
                case 1 -> "WHITE";
                default -> "YELLOW";
            };
            arena.magicWools.add(wool(blocks, sx, y + 1, sz, bonus, config));
        }

        int extent = (int) Math.round(orbit + radius + 16);
        arena.minX = -extent;
        arena.maxX = extent;
        arena.minZ = -extent;
        arena.maxZ = extent;
        arena.minY = y - 16;
        arena.maxY = y + 24;
        arena.spectator = new SerializableLocation(name, 0.5, y + 26, 0.5, 0, 45);
        return new Plan(arena, blocks, y + 1);
    }

    // ------------------------------------------------------------------
    // Generation asynchrone
    // ------------------------------------------------------------------

    /**
     * Genere une arene sans bloquer le serveur. Le futur est complete sur le
     * thread principal avec l'arene prete (ou null en cas d'echec).
     */
    public CompletableFuture<SwArena> generateAsync(ThemeId theme, SheepWarsConfig config, long seed,
                                                    int variant, String worldName) {
        CompletableFuture<SwArena> future = new CompletableFuture<>();
        if (Bukkit.isPrimaryThread()) {
            plugin.tasks().async(() -> planThenBuild(theme, config, seed, variant, worldName, future));
        } else {
            planThenBuild(theme, config, seed, variant, worldName, future);
        }
        return future;
    }

    private void planThenBuild(ThemeId theme, SheepWarsConfig config, long seed, int variant,
                               String worldName, CompletableFuture<SwArena> future) {
        Plan plan;
        try {
            plan = plan(theme, config, seed, variant, worldName);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Planification SheepWars impossible", throwable);
            complete(future, null);
            return;
        }
        plugin.tasks().run(() -> build(plan, future));
    }

    /** Cree le monde puis enchaine sur le prechargement des chunks et la pose. */
    private void build(Plan plan, CompletableFuture<SwArena> future) {
        if (!plugin.isEnabled()) {
            complete(future, null);
            return;
        }
        World world;
        try {
            world = worlds.createVoidWorld(plan.arena().world);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Creation du monde SheepWars impossible", throwable);
            complete(future, null);
            return;
        }
        if (world == null) {
            complete(future, null);
            return;
        }
        plan.arena().world = world.getName();
        String worldName = world.getName();
        try {
            world.setSpawnLocation(0, plan.spawnY(), 0);
            world.setKeepSpawnInMemory(false);
        } catch (Throwable ignored) {
            // reglages non bloquants
        }
        preload(world, worldName, plan, future);
    }

    /**
     * Demande au chunk system de generer les chunks qui vont recevoir des blocs.
     * Un chunk genere au premier setBlockData coute plusieurs centaines de
     * millisecondes dans le tick courant : le prechargement deplace ce cout sur
     * les threads du chunk system. Aucun join() ici, il deadlockerait le thread
     * principal qui doit continuer a faire avancer les chargements.
     */
    private void preload(World world, String worldName, Plan plan, CompletableFuture<SwArena> future) {
        Set<Long> chunks = new HashSet<>();
        for (Placement placement : plan.blocks()) {
            chunks.add(chunkKey(placement.x() >> 4, placement.z() >> 4));
        }
        List<CompletableFuture<Chunk>> loads = new ArrayList<>(chunks.size());
        for (long key : chunks) {
            try {
                loads.add(world.getChunkAtAsync((int) (key >> 32), (int) key, true));
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING,
                        "Chargement du chunk SheepWars impossible dans " + worldName, throwable);
            }
        }
        boolean[] started = {false};
        BukkitTask[] timeout = {plugin.tasks().later(PRELOAD_TIMEOUT_TICKS, () -> {
            if (started[0] || !plugin.isEnabled()) {
                return;
            }
            started[0] = true;
            plugin.getLogger().warning("SheepWars: chunks de " + worldName + " non charges apres "
                    + (PRELOAD_TIMEOUT_TICKS / 20) + " s, generation abandonnee.");
            worlds.deleteWorld(worldName);
            complete(future, null);
        })};
        CompletableFuture.allOf(loads.toArray(new CompletableFuture[0]))
                .whenComplete((ignored, error) -> plugin.tasks().run(() -> {
                    if (started[0]) {
                        return;
                    }
                    started[0] = true;
                    if (timeout[0] != null) {
                        timeout[0].cancel();
                    }
                    if (error != null || !plugin.isEnabled()) {
                        if (error != null) {
                            plugin.getLogger().log(Level.SEVERE,
                                    "Chargement des chunks SheepWars impossible pour " + worldName, error);
                        }
                        worlds.deleteWorld(worldName);
                        complete(future, null);
                        return;
                    }
                    place(world, worldName, plan, future);
                }));
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xffffffffL);
    }

    /** Pose les blocs precharges par tranches de SLICE_MILLIS par tick. */
    private void place(World world, String worldName, Plan plan, CompletableFuture<SwArena> future) {
        List<Placement> blocks = plan.blocks();
        Map<Material, BlockData> cache = new EnumMap<>(Material.class);
        long start = System.currentTimeMillis();
        int[] cursor = {0};
        int[] ticks = {0};
        BukkitTask[] task = {null};
        task[0] = plugin.tasks().timer(1, 1, () -> {
            ticks[0]++;
            long sliceStart = System.nanoTime();
            try {
                while (cursor[0] < blocks.size()
                        && (System.nanoTime() - sliceStart) < SLICE_MILLIS * 1_000_000L) {
                    Placement placement = blocks.get(cursor[0]++);
                    BlockData data = cache.computeIfAbsent(placement.material(),
                            material -> material.createBlockData());
                    world.getBlockAt(placement.x(), placement.y(), placement.z()).setBlockData(data, false);
                }
                if (cursor[0] < blocks.size() && ticks[0] < MAX_TICKS) {
                    return;
                }
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.SEVERE, "Pose des blocs SheepWars interrompue", throwable);
                if (task[0] != null) {
                    task[0].cancel();
                }
                worlds.deleteWorld(worldName);
                complete(future, null);
                return;
            }
            if (task[0] != null) {
                task[0].cancel();
            }
            if (cursor[0] < blocks.size()) {
                plugin.getLogger().warning("SheepWars: generation de " + worldName
                        + " interrompue apres " + MAX_TICKS + " ticks.");
                worlds.deleteWorld(worldName);
                complete(future, null);
                return;
            }
            long millis = System.currentTimeMillis() - start;
            plugin.getLogger().info("SheepWars: map " + worldName + " generee en " + millis
                    + " ms sur " + ticks[0] + " tick(s), " + blocks.size() + " blocs.");
            complete(future, plan.arena());
        });
    }

    private void complete(CompletableFuture<SwArena> future, SwArena arena) {
        plugin.tasks().run(() -> future.complete(arena));
    }

    // ------------------------------------------------------------------
    // Construction (remplit la liste de blocs)
    // ------------------------------------------------------------------

    private void buildTeamIsland(List<Placement> blocks, int cx, int y, int cz, int radius, Taste taste,
                                 TeamColor color, double angle) {
        disc(blocks, cx, y, cz, radius, taste.top);
        disc(blocks, cx, y - 1, cz, radius, taste.fill);
        disc(blocks, cx, y - 2, cz, Math.max(2, radius - 2), taste.fill);
        disc(blocks, cx, y - 3, cz, Math.max(2, radius - 4), taste.stone);
        disc(blocks, cx, y - 4, cz, Math.max(2, radius - 6), taste.stone);
        ring(blocks, cx, y, cz, radius, color.wool());

        int wallX = cx + (int) Math.round(Math.cos(angle) * (radius - 3));
        int wallZ = cz + (int) Math.round(Math.sin(angle) * (radius - 3));
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 3) {
                    continue;
                }
                blocks.add(new Placement(wallX + dx, y + 1, wallZ + dz, taste.cover));
                if (Math.abs(dx) + Math.abs(dz) <= 2) {
                    blocks.add(new Placement(wallX + dx, y + 2, wallZ + dz, taste.cover));
                }
            }
        }
        blocks.add(new Placement(cx, y + 1, cz, Material.LANTERN));
    }

    private void buildCenterIsland(List<Placement> blocks, int cx, int y, int cz, int radius, Taste taste) {
        disc(blocks, cx, y, cz, radius, taste.top);
        disc(blocks, cx, y - 1, cz, radius, taste.fill);
        disc(blocks, cx, y - 2, cz, Math.max(3, radius - 3), taste.stone);
        disc(blocks, cx, y - 3, cz, Math.max(3, radius - 5), taste.stone);
        ring(blocks, cx, y, cz, radius, taste.accent);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 4) {
                    blocks.add(new Placement(cx + dx, y + 1, cz + dz, taste.accent));
                }
            }
        }
        blocks.add(new Placement(cx, y + 2, cz, Material.BEACON));
        blocks.add(new Placement(cx, y + 3, cz, Material.SEA_LANTERN));
    }

    private void buildSecondaryIsland(List<Placement> blocks, int cx, int y, int cz, int radius, Taste taste) {
        disc(blocks, cx, y, cz, radius, taste.top);
        disc(blocks, cx, y - 1, cz, radius, taste.fill);
        disc(blocks, cx, y - 2, cz, Math.max(1, radius - 2), taste.stone);
        ring(blocks, cx, y, cz, radius, taste.accent);
    }

    private static void disc(List<Placement> blocks, int cx, int y, int cz, int radius, Material material) {
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= r2) {
                    blocks.add(new Placement(cx + dx, y, cz + dz, material));
                }
            }
        }
    }

    private static void ring(List<Placement> blocks, int cx, int y, int cz, int radius, Material material) {
        int outer = radius * radius;
        int inner = Math.max(0, radius - 1) * Math.max(0, radius - 1);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d = dx * dx + dz * dz;
                if (d <= outer && d > inner) {
                    blocks.add(new Placement(cx + dx, y, cz + dz, material));
                }
            }
        }
    }

    private SwMagicWoolSpot wool(List<Placement> blocks, int x, int y, int z, String bonus,
                                 SheepWarsConfig config) {
        blocks.add(new Placement(x, y, z, woolMaterial(bonus)));
        return new SwMagicWoolSpot(bonus,
                new SerializableLocation("", x + 0.5, y, z + 0.5, 0, 0),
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
                        Material.DEEPSLATE_BRICKS, Material.IRON_CHAIN, Material.IRON_BARS);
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
