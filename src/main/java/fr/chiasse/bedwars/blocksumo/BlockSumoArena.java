package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Arene BlockSumo : huit petites iles disposees en cercle autour d'une ile
 * centrale plus grande, dans le vide.
 *
 * Repere :
 *   - surface des iles : y=70 ;
 *   - iles des joueurs : rayon 3, a 18 blocs du centre ;
 *   - ile centrale : rayon 7, avec quatre dalles a pouvoirs ;
 *   - vide : y=40, une chute coute une vie.
 */
public final class BlockSumoArena {

    public static final int ISLAND_Y = 70;
    public static final int VOID_Y = 40;
    public static final int CENTER_RADIUS = 7;
    public static final int PLAYER_ISLAND_RADIUS = 3;
    public static final int PLAYER_ISLAND_DISTANCE = 18;
    public static final int PLAYER_ISLANDS = 8;
    public static final int TOP_Y = 200;

    private static final Material[] ISLAND_RINGS = {
            Material.RED_CONCRETE,
            Material.BLUE_CONCRETE,
            Material.GREEN_CONCRETE,
            Material.YELLOW_CONCRETE,
            Material.PURPLE_CONCRETE,
            Material.ORANGE_CONCRETE,
            Material.CYAN_CONCRETE,
            Material.PINK_CONCRETE
    };

    private final ChiasseBedWars plugin;
    private final BlockSumoConfig config;
    private final Random random = new Random();
    private final List<Location> spawns = new ArrayList<>();
    private final List<Location> pads = new ArrayList<>();

    private World world;

    public BlockSumoArena(ChiasseBedWars plugin, BlockSumoConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public boolean build() {
        world = WorldService.of(plugin).createVoidWorld(config.worldName());
        if (world == null) {
            return false;
        }
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.MOB_GRIEFING, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
        world.setGameRule(GameRule.DO_ENTITY_DROPS, false);
        world.setGameRule(GameRule.DO_FIRE_TICK, false);
        world.setGameRule(GameRule.FALL_DAMAGE, false);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, false);
        world.setGameRule(GameRule.NATURAL_REGENERATION, false);
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(6000);
        world.setSpawnLocation(0, ISLAND_Y + 1, 0);
        // Filet de securite : personne ne franchit le bord du monde.
        world.getWorldBorder().setCenter(0, 0);
        world.getWorldBorder().setSize(Math.max(80, config.boundsRadius() * 2 + 24));

        clearVolume();
        buildCenter();
        buildPlayerIslands();
        plugin.getLogger().info("BlockSumo: arene construite dans " + world.getName()
                + " (" + PLAYER_ISLANDS + " iles).");
        return true;
    }

    private void clearVolume() {
        for (int x = -48; x <= 48; x++) {
            for (int z = -48; z <= 48; z++) {
                for (int y = 60; y <= 108; y++) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
            }
        }
    }

    private void buildCenter() {
        disc(0, 0, CENTER_RADIUS, ISLAND_Y, Material.SMOOTH_QUARTZ, Material.QUARTZ_BLOCK);
        disc(0, 0, CENTER_RADIUS - 1, ISLAND_Y - 1, Material.QUARTZ_BLOCK, Material.QUARTZ_BLOCK);
        disc(0, 0, CENTER_RADIUS - 3, ISLAND_Y - 2, Material.QUARTZ_BLOCK, Material.QUARTZ_BLOCK);
        // Quatre dalles lumineuses : les pouvoirs y apparaissent.
        int[][] offsets = {{0, 4}, {4, 0}, {0, -4}, {-4, 0}};
        for (int[] offset : offsets) {
            world.getBlockAt(offset[0], ISLAND_Y, offset[1]).setType(Material.SEA_LANTERN, false);
            pads.add(new Location(world, offset[0] + 0.5, ISLAND_Y + 1.1, offset[1] + 0.5));
        }
    }

    private void buildPlayerIslands() {
        for (int i = 0; i < PLAYER_ISLANDS; i++) {
            double angle = Math.toRadians(45.0 * i + 22.5);
            int cx = (int) Math.round(Math.cos(angle) * PLAYER_ISLAND_DISTANCE);
            int cz = (int) Math.round(Math.sin(angle) * PLAYER_ISLAND_DISTANCE);
            Material ring = ISLAND_RINGS[i % ISLAND_RINGS.length];
            disc(cx, cz, PLAYER_ISLAND_RADIUS, ISLAND_Y, Material.SMOOTH_STONE, ring);
            disc(cx, cz, PLAYER_ISLAND_RADIUS - 1, ISLAND_Y - 1, Material.STONE_BRICKS, Material.STONE_BRICKS);
            disc(cx, cz, PLAYER_ISLAND_RADIUS - 2, ISLAND_Y - 2, Material.STONE_BRICKS, Material.STONE_BRICKS);
            float yaw = (float) Math.toDegrees(Math.atan2(-cx, -cz));
            spawns.add(new Location(world, cx + 0.5, ISLAND_Y + 1, cz + 0.5, yaw, 0f));
        }
    }

    /** Disque plein : la couronne exterieure prend le materiau de bord. */
    private void disc(int cx, int cz, int radius, int y, Material center, Material ring) {
        int squared = radius * radius + radius;
        int ringSquared = (radius - 1) * (radius - 1);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance > squared) {
                    continue;
                }
                Material material = distance >= ringSquared ? ring : center;
                world.getBlockAt(cx + dx, y, cz + dz).setType(material, false);
            }
        }
    }

    public World world() {
        return world;
    }

    public boolean isArenaWorld(World other) {
        return other != null && world != null && other.getName().equals(world.getName());
    }

    public int players() {
        return PLAYER_ISLANDS;
    }

    public Location spawn(int island) {
        if (spawns.isEmpty()) {
            return new Location(world, 0.5, ISLAND_Y + 1, 0.5);
        }
        return spawns.get(Math.floorMod(island, spawns.size())).clone();
    }

    public Location spectator() {
        return new Location(world, 0.5, ISLAND_Y + 16, 0.5, 0f, 30f);
    }

    public Location center() {
        return new Location(world, 0.5, ISLAND_Y + 1, 0.5);
    }

    public Location randomPad() {
        if (pads.isEmpty()) {
            return center();
        }
        return pads.get(random.nextInt(pads.size())).clone();
    }

    public int maxHeight() {
        return Math.min(TOP_Y, ISLAND_Y + config.maxBuildHeight());
    }

    public boolean withinHorizontal(Location location) {
        if (location == null) {
            return false;
        }
        double x = location.getX();
        double z = location.getZ();
        return x * x + z * z <= (double) config.boundsRadius() * config.boundsRadius();
    }

    public boolean withinBounds(Location location) {
        return location != null && withinHorizontal(location)
                && location.getY() <= maxHeight()
                && location.getY() >= VOID_Y - 10;
    }

    /** Vrai si le bloc fait partie du decor indestructible (iles, dalles). */
    public boolean isProtectedBlock(org.bukkit.block.Block block) {
        if (block == null || !isArenaWorld(block.getWorld())) {
            return false;
        }
        return block.getType() == Material.SMOOTH_QUARTZ
                || block.getType() == Material.QUARTZ_BLOCK
                || block.getType() == Material.SMOOTH_STONE
                || block.getType() == Material.STONE_BRICKS
                || block.getType() == Material.SEA_LANTERN;
    }

    /** Retire les pouvoirs au sol laisses par la manche precedente. */
    public void clearPowers() {
        if (world == null) {
            return;
        }
        for (Entity entity : new ArrayList<>(world.getEntities())) {
            if (entity instanceof Item item && item.getPersistentDataContainer().has(
                    BlockSumoKeys.POWER_ITEM, org.bukkit.persistence.PersistentDataType.BYTE)) {
                item.remove();
            }
        }
    }
}
