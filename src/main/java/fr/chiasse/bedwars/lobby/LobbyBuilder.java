package fr.chiasse.bedwars.lobby;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.BlockData;

/**
 * Construction du lobby : iles, ponts, zone de files, podium, showcase et parcours.
 * Tout est deterministe et sans physique pour rester rapide au demarrage.
 */
public final class LobbyBuilder {

    private final World world;

    public LobbyBuilder(World world) {
        this.world = world;
    }

    public void build() {
        centralIsland();
        bridges();
        showcaseIsland();
        podiumIsland();
        guildIsland();
        themeIslands();
        queueArea();
        parkour();
        easterEggs();
        dailyChest();
    }

    // ---------------------------------------------------------------- structure

    private void centralIsland() {
        disc(0, 0, LobbyLayout.FLOOR_Y, LobbyLayout.ISLAND_RADIUS, Material.SMOOTH_QUARTZ);
        ring(0, 0, LobbyLayout.FLOOR_Y, LobbyLayout.ISLAND_RADIUS, Material.CYAN_CONCRETE);
        ring(0, 0, LobbyLayout.FLOOR_Y, LobbyLayout.ISLAND_RADIUS - 1, Material.LIGHT_BLUE_CONCRETE);
        disc(0, 0, LobbyLayout.FLOOR_Y - 1, LobbyLayout.ISLAND_RADIUS, Material.QUARTZ_BLOCK);
        ring(0, 0, LobbyLayout.FLOOR_Y - 2, LobbyLayout.ISLAND_RADIUS, Material.POLISHED_DIORITE);

        // Logo central en dalles de pierre sombre
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) + Math.abs(z) <= 2) {
                    set(x, LobbyLayout.FLOOR_Y, z, Material.CRIMSON_PLANKS);
                }
            }
        }
        set(0, LobbyLayout.FLOOR_Y, 0, Material.SEA_LANTERN);

        // Pillars lumineux aux quatre coins de l'ile
        for (int[] corner : new int[][]{{9, 9}, {-9, 9}, {9, -9}, {-9, -9}}) {
            pillar(corner[0], corner[1], LobbyLayout.FLOOR_Y + 1, 4,
                    Material.QUARTZ_PILLAR, Material.REDSTONE_LAMP);
            set(corner[0], LobbyLayout.FLOOR_Y + 5, corner[1], Material.RED_STAINED_GLASS);
        }

        // Lanternes suspendues
        for (int[] lantern : new int[][]{{5, 5}, {-5, 5}, {5, -5}, {-5, -5}}) {
            set(lantern[0], LobbyLayout.FLOOR_Y + 4, lantern[1], Material.SEA_LANTERN);
            set(lantern[0], LobbyLayout.FLOOR_Y + 5, lantern[1], Material.IRON_CHAIN);
        }
    }

    private void bridges() {
        bridge(12, 20, 0, 0, 3);
        bridge(-12, -20, 0, 0, 3);
        bridge(0, 0, 12, 20, 3);
        bridge(0, 0, -12, -15, 3);
    }

    private void bridge(int fromX, int toX, int fromZ, int toZ, int halfWidth) {
        if (fromX != toX) {
            int step = Integer.signum(toX - fromX);
            for (int x = fromX; x != toX; x += step) {
                for (int z = -halfWidth; z <= halfWidth; z++) {
                    set(x, LobbyLayout.FLOOR_Y, fromZ + z, Material.SMOOTH_QUARTZ);
                }
                if (Math.abs(x) % 4 == 0) {
                    set(x, LobbyLayout.FLOOR_Y + 1, fromZ - halfWidth - 1, Material.QUARTZ_PILLAR);
                    set(x, LobbyLayout.FLOOR_Y + 2, fromZ - halfWidth - 1, Material.SEA_LANTERN);
                }
            }
        } else {
            int step = Integer.signum(toZ - fromZ);
            for (int z = fromZ; z != toZ; z += step) {
                for (int x = -halfWidth; x <= halfWidth; x++) {
                    set(fromX + x, LobbyLayout.FLOOR_Y, z, Material.SMOOTH_QUARTZ);
                }
            }
        }
    }

    private void showcaseIsland() {
        int cx = LobbyLayout.SHOWCASE_ISLAND[0];
        int cz = LobbyLayout.SHOWCASE_ISLAND[1];
        disc(cx, cz, LobbyLayout.FLOOR_Y, 7, Material.WHITE_CONCRETE);
        ring(cx, cz, LobbyLayout.FLOOR_Y, 7, Material.PINK_CONCRETE);
        disc(cx, cz, LobbyLayout.FLOOR_Y - 1, 7, Material.QUARTZ_BLOCK);
        // Estrade des cosmetiques
        box(cx - 4, LobbyLayout.FLOOR_Y + 1, cz - 1, cx + 4, LobbyLayout.FLOOR_Y + 1, cz + 1, Material.POLISHED_ANDESITE);
        for (int i = 0; i < 5; i++) {
            set(cx - 4 + i * 2, LobbyLayout.FLOOR_Y + 2, cz, Material.SEA_LANTERN);
        }
        pillar(cx, cz - 5, LobbyLayout.FLOOR_Y + 1, 5, Material.QUARTZ_PILLAR, Material.PINK_STAINED_GLASS);
    }

    private void podiumIsland() {
        int cx = LobbyLayout.PODIUM_ISLAND[0];
        int cz = LobbyLayout.PODIUM_ISLAND[1];
        disc(cx, cz, LobbyLayout.FLOOR_Y, 7, Material.POLISHED_DEEPSLATE);
        ring(cx, cz, LobbyLayout.FLOOR_Y, 7, Material.GOLD_BLOCK);
        disc(cx, cz, LobbyLayout.FLOOR_Y - 1, 7, Material.DEEPSLATE_BRICKS);
        // Podium 1 / 2 / 3
        box(cx - 1, LobbyLayout.FLOOR_Y + 1, cz - 1, cx + 1, LobbyLayout.FLOOR_Y + 3, cz + 1, Material.GOLD_BLOCK);
        box(cx - 5, LobbyLayout.FLOOR_Y + 1, cz - 1, cx - 3, LobbyLayout.FLOOR_Y + 2, cz + 1, Material.IRON_BLOCK);
        box(cx + 3, LobbyLayout.FLOOR_Y + 1, cz - 1, cx + 5, LobbyLayout.FLOOR_Y + 2, cz + 1, Material.COPPER_BLOCK);
    }

    private void guildIsland() {
        int cx = LobbyLayout.GUILD_ISLAND[0];
        int cz = LobbyLayout.GUILD_ISLAND[1];
        disc(cx, cz, LobbyLayout.FLOOR_Y, 7, Material.DARK_OAK_PLANKS);
        ring(cx, cz, LobbyLayout.FLOOR_Y, 7, Material.DARK_OAK_LOG);
        // Tableau des guildes
        box(cx - 3, LobbyLayout.FLOOR_Y + 1, cz + 3, cx + 3, LobbyLayout.FLOOR_Y + 3, cz + 3, Material.DARK_OAK_LOG);
        box(cx - 2, LobbyLayout.FLOOR_Y + 2, cz + 4, cx + 2, LobbyLayout.FLOOR_Y + 2, cz + 4, Material.OAK_SIGN);
    }

    private void themeIslands() {
        // Nord-ouest : medieval
        themeBase(-34, -34, Material.STONE_BRICKS, Material.MOSSY_STONE_BRICKS);
        castle(-34, -34);

        // Nord-est : futuriste
        themeBase(34, -34, Material.WHITE_CONCRETE, Material.LIGHT_BLUE_CONCRETE);
        futuristic(34, -34);

        // Sud-ouest : nature
        themeBase(-34, 34, Material.GRASS_BLOCK, Material.MOSS_BLOCK);
        nature(-34, 34);

        // Sud-est : volcanique
        themeBase(34, 34, Material.BLACKSTONE, Material.MAGMA_BLOCK);
        volcanic(34, 34);
    }

    private void themeBase(int cx, int cz, Material floor, Material rim) {
        disc(cx, cz, LobbyLayout.FLOOR_Y, 9, floor);
        ring(cx, cz, LobbyLayout.FLOOR_Y, 9, rim);
        disc(cx, cz, LobbyLayout.FLOOR_Y - 1, 9, Material.DIRT);
        disc(cx, cz, LobbyLayout.FLOOR_Y - 2, 7, Material.STONE);
    }

    private void castle(int cx, int cz) {
        box(cx - 3, LobbyLayout.FLOOR_Y + 1, cz - 3, cx + 3, LobbyLayout.FLOOR_Y + 4, cz + 3, Material.STONE_BRICKS);
        box(cx - 2, LobbyLayout.FLOOR_Y + 1, cz - 2, cx + 2, LobbyLayout.FLOOR_Y + 4, cz + 2, Material.AIR);
        box(cx - 2, LobbyLayout.FLOOR_Y + 4, cz - 2, cx + 2, LobbyLayout.FLOOR_Y + 4, cz + 2, Material.STONE_BRICK_SLAB);
        pillar(cx - 3, cz - 3, LobbyLayout.FLOOR_Y + 5, 2, Material.STONE_BRICKS, Material.RED_BANNER);
        pillar(cx + 3, cz - 3, LobbyLayout.FLOOR_Y + 5, 2, Material.STONE_BRICKS, Material.RED_BANNER);
        pillar(cx - 3, cz + 3, LobbyLayout.FLOOR_Y + 5, 2, Material.STONE_BRICKS, Material.RED_BANNER);
        pillar(cx + 3, cz + 3, LobbyLayout.FLOOR_Y + 5, 2, Material.STONE_BRICKS, Material.RED_BANNER);
        set(cx, LobbyLayout.FLOOR_Y + 5, cz, Material.SEA_LANTERN);
    }

    private void futuristic(int cx, int cz) {
        for (int[] offset : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            pillar(cx + offset[0], cz + offset[1], LobbyLayout.FLOOR_Y + 1, 6,
                    Material.QUARTZ_PILLAR, Material.SEA_LANTERN);
        }
        box(cx - 1, LobbyLayout.FLOOR_Y + 1, cz - 1, cx + 1, LobbyLayout.FLOOR_Y + 5, cz + 1, Material.LIGHT_BLUE_STAINED_GLASS);
        set(cx, LobbyLayout.FLOOR_Y + 6, cz, Material.BEACON);
    }

    private void nature(int cx, int cz) {
        tree(cx, LobbyLayout.FLOOR_Y + 1, cz, Material.OAK_LOG, Material.OAK_LEAVES);
        tree(cx - 5, LobbyLayout.FLOOR_Y + 1, cz + 3, Material.BIRCH_LOG, Material.BIRCH_LEAVES);
        tree(cx + 5, LobbyLayout.FLOOR_Y + 1, cz - 3, Material.OAK_LOG, Material.AZALEA_LEAVES);
        for (int i = 0; i < 8; i++) {
            int x = cx - 6 + i * 2;
            set(x, LobbyLayout.FLOOR_Y + 1, cz + 6, Material.SHORT_GRASS);
        }
    }

    private void volcanic(int cx, int cz) {
        for (int[] offset : new int[][]{{-4, 0}, {4, 0}, {0, -4}, {0, 4}}) {
            pillar(cx + offset[0], cz + offset[1], LobbyLayout.FLOOR_Y + 1, 3,
                    Material.BASALT, Material.MAGMA_BLOCK);
        }
        disc(cx, cz, LobbyLayout.FLOOR_Y + 1, 2, Material.MAGMA_BLOCK);
        set(cx, LobbyLayout.FLOOR_Y + 2, cz, Material.MAGMA_BLOCK);
    }

    private void queueArea() {
        for (int[] column : LobbyLayout.MODE_NPC_POSITIONS) {
            npcPedestal(column[0], column[1], Material.CYAN_CONCRETE, Material.SEA_LANTERN);
        }
        for (int[] column : new int[][]{
                LobbyLayout.PRIVATE_NPC, LobbyLayout.LEADERBOARD_NPC,
                LobbyLayout.COSMETICS_NPC, LobbyLayout.STATS_NPC,
                LobbyLayout.TRAINING_NPC, LobbyLayout.GUILD_NPC}) {
            npcPedestal(column[0], column[1], Material.POLISHED_ANDESITE, Material.LANTERN);
        }
        // Tapis d'accueil
        box(-1, LobbyLayout.FLOOR_Y + 1, -6, 1, LobbyLayout.FLOOR_Y + 1, -4, Material.RED_CARPET);
        // Panneau d'information au-dessus des files
        box(-10, LobbyLayout.FLOOR_Y + 1, -10, 10, LobbyLayout.FLOOR_Y + 1, -10, Material.DARK_OAK_PLANKS);
        for (int x = -10; x <= 10; x += 4) {
            pillar(x, -10, LobbyLayout.FLOOR_Y + 2, 3, Material.DARK_OAK_LOG, Material.SEA_LANTERN);
        }
    }

    private void npcPedestal(int x, int z, Material base, Material top) {
        set(x, LobbyLayout.FLOOR_Y + 1, z, base);
        set(x, LobbyLayout.FLOOR_Y + 2, z, top);
    }

    /** Ajoute la plaque de depart meme sur un lobby deja construit. */
    public void ensureParkourStartPlate() {
        int[] point = LobbyLayout.PARKOUR.get(0);
        set(point[0], point[2], point[1], Material.SEA_LANTERN);
        set(point[0], point[2] + 1, point[1], Material.LIGHT_WEIGHTED_PRESSURE_PLATE);
    }

    private void parkour() {
        for (int i = 0; i < LobbyLayout.PARKOUR.size(); i++) {
            int[] point = LobbyLayout.PARKOUR.get(i);
            Material material = i == LobbyLayout.PARKOUR.size() - 1 ? Material.GOLD_BLOCK : Material.WHITE_CONCRETE;
            disc(point[0], point[1], point[2], 2, material);
            ring(point[0], point[1], point[2], 2, Material.CYAN_CONCRETE);
            if (i == 0) {
                // Depart bien visible : socle lumineux + plaque de pression doree.
                set(point[0], point[2], point[1], Material.SEA_LANTERN);
                set(point[0], point[2] + 1, point[1], Material.LIGHT_WEIGHTED_PRESSURE_PLATE);
            }
            if (i == LobbyLayout.PARKOUR.size() - 1) {
                // Balise au ras de la plateforme : elle ne bloque pas l'atterrissage.
                set(point[0], point[2], point[1], Material.BEACON);
            }
        }
    }

    private void easterEggs() {
        for (int[] egg : LobbyLayout.EASTER_EGGS) {
            // Le bloc est volontairement discret, cache dans le decor.
            set(egg[0], egg[1], egg[2], Material.BARREL);
        }
    }

    private void dailyChest() {
        int x = LobbyLayout.DAILY_CHEST[0];
        int z = LobbyLayout.DAILY_CHEST[1];
        set(x, LobbyLayout.FLOOR_Y + 1, z - 1, Material.CHISELED_QUARTZ_BLOCK);
        set(x, LobbyLayout.FLOOR_Y + 1, z + 1, Material.CHISELED_QUARTZ_BLOCK);
        set(x, LobbyLayout.FLOOR_Y + 2, z - 1, Material.SEA_LANTERN);
        set(x, LobbyLayout.FLOOR_Y + 2, z + 1, Material.SEA_LANTERN);
        set(x, LobbyLayout.FLOOR_Y + 1, z, Material.CHEST);
        pillar(x - 2, z, LobbyLayout.FLOOR_Y + 1, 2, Material.QUARTZ_PILLAR, Material.EMERALD_BLOCK);
        pillar(x + 2, z, LobbyLayout.FLOOR_Y + 1, 2, Material.QUARTZ_PILLAR, Material.EMERALD_BLOCK);
    }

    // ------------------------------------------------------------------ helpers

    private void set(int x, int y, int z, Material material) {
        if (x < -200 || x > 200 || z < -200 || z > 200 || y < 0 || y > 200) {
            return;
        }
        Block block = world.getBlockAt(x, y, z);
        block.setType(material, false);
    }

    private void setData(int x, int y, int z, BlockData data) {
        world.getBlockAt(x, y, z).setBlockData(data, false);
    }

    private void disc(int cx, int cz, int y, int radius, Material material) {
        int sq = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= sq) {
                    set(cx + x, y, cz + z, material);
                }
            }
        }
    }

    private void ring(int cx, int cz, int y, int radius, Material material) {
        int outer = radius * radius;
        int inner = (radius - 1) * (radius - 1);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d = x * x + z * z;
                if (d <= outer && d > inner) {
                    set(cx + x, y, cz + z, material);
                }
            }
        }
    }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, material);
                }
            }
        }
    }

    private void pillar(int x, int z, int y0, int height, Material base, Material top) {
        for (int i = 0; i < height; i++) {
            set(x, y0 + i, z, base);
        }
        set(x, y0 + height, z, top);
    }

    private void tree(int x, int y, int z, Material log, Material leaves) {
        for (int i = 0; i < 4; i++) {
            set(x, y + i, z, log);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 3; dy <= 5; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 4) <= 3) {
                        set(x + dx, y + dy, z + dz, leaves);
                    }
                }
            }
        }
    }
}
