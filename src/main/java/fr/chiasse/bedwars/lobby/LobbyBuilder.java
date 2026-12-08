package fr.chiasse.bedwars.lobby;

import org.bukkit.Material;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;

/**
 * Construction du lobby : château central, ponts, zone de files, podium,
 * showcase et parcours. Tout est deterministe et sans physique pour rester
 * rapide au demarrage.
 */
public final class LobbyBuilder {

    private final World world;

    public LobbyBuilder(World world) {
        this.world = world;
    }

    public void build() {
        countryside();
        grandCastle();
        bridges();
        showcaseIsland();
        podiumIsland();
        guildIsland();
        themeIslands();
        queueArea();
        parkour();
        easterEggs();
        dailyChest();
        themeIslandPaths();
        pond();
        cottage(-44, 22);
        windmill(26, 50);
        ruinedTower(-52, -34);
        scatterTrees();
        clouds();
        decorativeVillagers();
    }

    // -------------------------------------------------------------- campagne

    /**
     * Sol de campagne autour du chateau : herbe, terre et collines douces.
     * Le centre (chateau, files, parcours) est laisse intact.
     */
    private void countryside() {
        int radius = LobbyLayout.COUNTRYSIDE_RADIUS;
        int baseY = LobbyLayout.FLOOR_Y - 1;
        int squared = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > squared || protectedColumn(x, z)) {
                    continue;
                }
                int y = baseY + hillHeight(x, z);
                set(x, y, z, surface(x, z));
                set(x, y - 1, z, Material.DIRT);
                if (Math.floorMod(x + z, 3) != 0) {
                    set(x, y - 2, z, Material.DIRT);
                }
            }
        }
    }

    /** Colonnes a ne pas couvrir : centre bati, abords du parcours. */
    private boolean protectedColumn(int x, int z) {
        if (Math.abs(x) <= LobbyLayout.COUNTRYSIDE_GAP
                && Math.abs(z) <= LobbyLayout.COUNTRYSIDE_GAP) {
            return true;
        }
        for (int[] point : LobbyLayout.PARKOUR) {
            if (Math.abs(x - point[0]) <= 4 && Math.abs(z - point[1]) <= 4) {
                return true;
            }
        }
        return false;
    }

    private int hillHeight(int x, int z) {
        if (x * x + z * z < 26 * 26 || inRoadCorridor(x, z)) {
            return 0;
        }
        double wave = Math.sin(x * 0.09) * Math.cos(z * 0.11)
                + 0.5 * Math.sin((x + z) * 0.045);
        int height = (int) Math.round(1.1 + 1.7 * wave);
        return Math.max(0, Math.min(3, height));
    }

    private Material surface(int x, int z) {
        int hash = Math.floorMod(x * 17 + z * 31, 29);
        if (hash == 0) {
            return Material.MOSS_BLOCK;
        }
        if (hash == 1 || hash == 2) {
            return Material.PODZOL;
        }
        if (hash == 3) {
            return Material.COARSE_DIRT;
        }
        return Material.GRASS_BLOCK;
    }

    /** Couloirs des quatre diagonales, aplatis pour laisser passer les chemins. */
    private boolean inRoadCorridor(int x, int z) {
        if (Math.abs(x) < 14 || Math.abs(z) < 14) {
            return false;
        }
        return Math.abs(Math.abs(x) - Math.abs(z)) <= 4;
    }

    /** Quatre chemins de 5 blocs de large reliant le chateau aux iles a theme. */
    private void themeIslandPaths() {
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                for (int step = 14; step <= 32; step++) {
                    int x = sx * step;
                    int z = sz * step;
                    for (int offset = -2; offset <= 2; offset++) {
                        set(x + offset, LobbyLayout.FLOOR_Y, z, Material.SMOOTH_QUARTZ);
                        set(x, LobbyLayout.FLOOR_Y, z + offset, Material.SMOOTH_QUARTZ);
                        set(x + offset, LobbyLayout.FLOOR_Y - 1, z, Material.DEEPSLATE_TILES);
                        set(x, LobbyLayout.FLOOR_Y - 1, z + offset, Material.DEEPSLATE_TILES);
                    }
                }
                for (int step = 17; step <= 32; step += 5) {
                    int x = sx * step;
                    int z = sz * step;
                    for (int[] rail : new int[][]{{x + 3, z}, {x - 3, z}, {x, z + 3}, {x, z - 3}}) {
                        set(rail[0], LobbyLayout.FLOOR_Y + 1, rail[1], Material.DEEPSLATE_TILES);
                        set(rail[0], LobbyLayout.FLOOR_Y + 2, rail[1], Material.LANTERN);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- decor

    /** Plan d'eau decoratif avec sa plage. */
    private void pond() {
        int cx = 46;
        int cz = -14;
        int radius = 9;
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                int distance = x * x + z * z;
                if (distance > (radius + 1) * (radius + 1)) {
                    continue;
                }
                for (int y = LobbyLayout.FLOOR_Y; y <= LobbyLayout.FLOOR_Y + 4; y++) {
                    set(cx + x, y, cz + z, Material.AIR);
                }
                if (distance > radius * radius) {
                    set(cx + x, LobbyLayout.FLOOR_Y - 1, cz + z, Material.SAND);
                } else {
                    set(cx + x, LobbyLayout.FLOOR_Y - 1, cz + z, Material.WATER);
                }
            }
        }
        set(cx - radius - 2, LobbyLayout.FLOOR_Y - 1, cz, Material.SAND);
        set(cx + radius + 2, LobbyLayout.FLOOR_Y - 1, cz, Material.SAND);
        pillar(cx + radius + 2, cz + radius + 2, LobbyLayout.FLOOR_Y, 3,
                Material.OAK_FENCE, Material.LANTERN);
    }

    /** Petite maison de campagne. */
    private void cottage(int cx, int cz) {
        flatten(cx - 4, cz - 4, cx + 4, cz + 4);
        box(cx - 3, LobbyLayout.FLOOR_Y, cz - 3, cx + 3, LobbyLayout.FLOOR_Y, cz + 3,
                Material.OAK_PLANKS);
        for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 3; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (Math.abs(x) != 3 && Math.abs(z) != 3) {
                        continue;
                    }
                    boolean window = y == LobbyLayout.FLOOR_Y + 2
                            && (Math.abs(x) == 3 ? Math.abs(z) == 1 : Math.abs(x) == 1);
                    boolean door = z == 3 && x == 0 && y <= LobbyLayout.FLOOR_Y + 2;
                    Material material = door ? Material.AIR
                            : window ? Material.GLASS_PANE
                            : y == LobbyLayout.FLOOR_Y + 1 ? Material.COBBLESTONE
                            : Material.OAK_PLANKS;
                    set(cx + x, y, cz + z, material);
                }
            }
        }
        for (int layer = 0; layer <= 3; layer++) {
            int y = LobbyLayout.FLOOR_Y + 4 + layer;
            for (int x = -4 + layer; x <= 4 - layer; x++) {
                for (int z = -4 + layer; z <= 4 - layer; z++) {
                    if (Math.abs(x) == 4 - layer || Math.abs(z) == 4 - layer) {
                        set(cx + x, y, cz + z, Material.SPRUCE_STAIRS);
                    }
                }
            }
        }
        set(cx - 3, LobbyLayout.FLOOR_Y + 4, cz - 3, Material.LANTERN);
        set(cx + 3, LobbyLayout.FLOOR_Y + 4, cz + 3, Material.LANTERN);
    }

    /** Moulin a vent : tour de pierre et ailes de toile. */
    private void windmill(int cx, int cz) {
        flatten(cx - 5, cz - 5, cx + 5, cz + 5);
        disc(cx, cz, LobbyLayout.FLOOR_Y, 3, Material.STONE_BRICKS);
        for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 8; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    int distance = x * x + z * z;
                    if (distance <= 9 && distance >= 5) {
                        set(cx + x, y, cz + z,
                                y % 4 == 0 ? Material.COBBLESTONE : Material.STONE_BRICKS);
                    }
                }
            }
        }
        box(cx - 1, LobbyLayout.FLOOR_Y + 1, cz + 3, cx + 1, LobbyLayout.FLOOR_Y + 2, cz + 3,
                Material.AIR);
        disc(cx, cz, LobbyLayout.FLOOR_Y + 9, 3, Material.DEEPSLATE_TILES);
        disc(cx, cz, LobbyLayout.FLOOR_Y + 10, 2, Material.DEEPSLATE_TILES);
        set(cx, LobbyLayout.FLOOR_Y + 11, cz, Material.DEEPSLATE_TILES);
        for (int[] arm : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int length = 1; length <= 4; length++) {
                int x = cx + arm[0] * length;
                int z = cz + arm[1] * length;
                set(x, LobbyLayout.FLOOR_Y + 7, z, Material.QUARTZ_PILLAR);
                if (length >= 2) {
                    set(x, LobbyLayout.FLOOR_Y + 8, z, Material.WHITE_WOOL);
                    set(x, LobbyLayout.FLOOR_Y + 9, z, Material.WHITE_WOOL);
                }
            }
        }
    }

    /** Tour en ruine, ouverte en haut. */
    private void ruinedTower(int cx, int cz) {
        flatten(cx - 5, cz - 5, cx + 5, cz + 5);
        disc(cx, cz, LobbyLayout.FLOOR_Y, 4, Material.STONE_BRICKS);
        for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 9; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    int distance = x * x + z * z;
                    if (distance > 16 || distance < 9) {
                        continue;
                    }
                    boolean broken = y > LobbyLayout.FLOOR_Y + 6
                            && Math.floorMod(x * 13 + z * 7 + y * 3, 9) == 0;
                    if (broken) {
                        continue;
                    }
                    set(cx + x, y, cz + z,
                            Math.floorMod(x + z + y, 7) == 0
                                    ? Material.MOSSY_STONE_BRICKS
                                    : Material.STONE_BRICKS);
                }
            }
        }
        for (int[] offset : new int[][]{{-3, 0}, {3, 0}, {0, -3}, {0, 3}}) {
            set(cx + offset[0], LobbyLayout.FLOOR_Y + 10, cz + offset[1], Material.STONE_BRICK_WALL);
        }
    }

    private void flatten(int minX, int minZ, int maxX, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                set(x, LobbyLayout.FLOOR_Y - 1, z, Material.GRASS_BLOCK);
                for (int y = LobbyLayout.FLOOR_Y; y <= LobbyLayout.FLOOR_Y + 12; y++) {
                    set(x, y, z, Material.AIR);
                }
            }
        }
    }

    /** Arbres eparpilles sur la campagne, hors chemins, eau et batiments. */
    private void scatterTrees() {
        int[][] spots = {
                {-64, 4}, {-58, 30}, {-40, 44}, {-24, 56}, {-8, 62}, {12, 60}, {30, 62},
                {48, 40}, {62, 8}, {58, -22}, {44, 58}, {-62, -18}, {-46, -52}, {-20, -62},
                {4, -60}, {22, -52}, {50, -46}, {64, -8}, {36, -62}, {-62, -34}
        };
        Material[] logs = {Material.OAK_LOG, Material.BIRCH_LOG, Material.SPRUCE_LOG};
        Material[] leaves = {Material.OAK_LEAVES, Material.BIRCH_LEAVES, Material.SPRUCE_LEAVES};
        for (int index = 0; index < spots.length; index++) {
            int x = spots[index][0];
            int z = spots[index][1];
            if (inRoadCorridor(x, z) || protectedColumn(x, z)) {
                continue;
            }
            int y = LobbyLayout.FLOOR_Y + hillHeight(x, z);
            tree(x, y, z, logs[index % logs.length], leaves[index % leaves.length]);
            if (index % 3 == 0) {
                set(x + 1, y, z + 1, Material.SHORT_GRASS);
                set(x - 1, y, z - 1, Material.POPPY);
            }
        }
    }

    /** Nuages decoratifs, bien au-dessus du parcours. */
    private void clouds() {
        int[][] spots = {{-40, 60}, {52, 18}, {8, -56}, {-58, -12}, {36, -50}, {-22, 68}, {64, -30}};
        for (int index = 0; index < spots.length; index++) {
            int cx = spots[index][0];
            int cz = spots[index][1];
            int radius = 4 + index % 3;
            disc(cx, cz, LobbyLayout.CLOUD_Y, radius, Material.WHITE_WOOL);
            disc(cx, cz, LobbyLayout.CLOUD_Y - 1, Math.max(2, radius - 2), Material.WHITE_WOOL);
            disc(cx + radius / 2, cz - radius / 2, LobbyLayout.CLOUD_Y + 1,
                    Math.max(2, radius - 3), Material.WHITE_WOOL);
        }
    }

    /** Villageois decoratifs, immobiles et sans interaction. */
    private void decorativeVillagers() {
        org.bukkit.NamespacedKey key = new org.bukkit.NamespacedKey("chiasse", "lobby_decor");
        for (org.bukkit.entity.Entity entity : new ArrayList<>(world.getEntities())) {
            if (entity.getPersistentDataContainer().has(key,
                    org.bukkit.persistence.PersistentDataType.BYTE)) {
                entity.remove();
            }
        }
        spawnDecorVillager(key, -37.5, 22.5, org.bukkit.entity.Villager.Profession.FARMER);
        spawnDecorVillager(key, 20.5, 52.5, org.bukkit.entity.Villager.Profession.LIBRARIAN);
        spawnDecorVillager(key, 34.5, -18.5, org.bukkit.entity.Villager.Profession.FISHERMAN);
        spawnDecorVillager(key, -44.5, -30.5, org.bukkit.entity.Villager.Profession.CLERIC);
    }

    private void spawnDecorVillager(org.bukkit.NamespacedKey key, double x, double z,
                                    org.bukkit.entity.Villager.Profession profession) {
        Location location = new Location(world, x, LobbyLayout.FLOOR_Y, z);
        org.bukkit.entity.Villager villager = world.spawn(location,
                org.bukkit.entity.Villager.class, entity -> {
                    entity.setAI(false);
                    entity.setSilent(true);
                    entity.setInvulnerable(true);
                    entity.setPersistent(true);
                    entity.setCollidable(false);
                    entity.setProfession(profession);
                    entity.setVillagerType(org.bukkit.entity.Villager.Type.PLAINS);
                    entity.getPersistentDataContainer().set(key,
                            org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
                });
        if (villager == null) {
            return;
        }
        villager.setRotation(0f, 0f);
    }

    // ---------------------------------------------------------------- structure

    /**
     * Château central : plateforme carrée, cour intérieure, remparts, quatre
     * tours d'angle, porte sud et poste nord donnant sur le parkour.
     */
    private void grandCastle() {
        int platform = LobbyLayout.CASTLE_PLATFORM_HALF;
        int minX = LobbyLayout.CASTLE_MIN_X;
        int maxX = LobbyLayout.CASTLE_MAX_X;
        int minZ = LobbyLayout.CASTLE_MIN_Z;
        int maxZ = LobbyLayout.CASTLE_MAX_Z;

        // Socle de l'île, volontairement plus large que les remparts.
        box(-platform, LobbyLayout.FLOOR_Y, -platform, platform, LobbyLayout.FLOOR_Y, platform,
                Material.STONE_BRICKS);
        box(-platform + 1, LobbyLayout.FLOOR_Y - 1, -platform + 1,
                platform - 1, LobbyLayout.FLOOR_Y - 1, platform - 1, Material.DEEPSLATE_BRICKS);
        box(-platform + 3, LobbyLayout.FLOOR_Y - 2, -platform + 3,
                platform - 3, LobbyLayout.FLOOR_Y - 2, platform - 3, Material.DEEPSLATE);

        // Bordure extérieure en dalles sombres.
        for (int i = -platform; i <= platform; i++) {
            set(i, LobbyLayout.FLOOR_Y, -platform, Material.DEEPSLATE_TILES);
            set(i, LobbyLayout.FLOOR_Y, platform, Material.DEEPSLATE_TILES);
            set(-platform, LobbyLayout.FLOOR_Y, i, Material.DEEPSLATE_TILES);
            set(platform, LobbyLayout.FLOOR_Y, i, Material.DEEPSLATE_TILES);
        }

        // Cour du château.
        box(minX, LobbyLayout.FLOOR_Y, minZ, maxX, LobbyLayout.FLOOR_Y, maxZ,
                Material.POLISHED_DEEPSLATE);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (Math.floorMod(x * 7 + z * 11, 19) == 0) {
                    set(x, LobbyLayout.FLOOR_Y, z, Material.STONE_BRICKS);
                }
            }
        }

        // On nettoie l'ancien centre (colonnes, logo, panneaux) avant de bâtir.
        box(minX, LobbyLayout.FLOOR_Y + 1, minZ, maxX,
                LobbyLayout.FLOOR_Y + 7, maxZ, Material.AIR);

        // Allée centrale vers les deux portes.
        for (int z = 4; z <= maxZ; z++) {
            set(0, LobbyLayout.FLOOR_Y + 1, z, Material.RED_CARPET);
        }
        for (int z = minZ + 1; z <= -4; z++) {
            set(0, LobbyLayout.FLOOR_Y + 1, z, Material.RED_CARPET);
        }

        castleWalls();
        castleTower(LobbyLayout.CASTLE_MIN_X + 2, LobbyLayout.CASTLE_MIN_Z + 3);
        castleTower(LobbyLayout.CASTLE_MAX_X - 2, LobbyLayout.CASTLE_MIN_Z + 3);
        castleTower(LobbyLayout.CASTLE_MIN_X + 2, LobbyLayout.CASTLE_MAX_Z - 2);
        castleTower(LobbyLayout.CASTLE_MAX_X - 2, LobbyLayout.CASTLE_MAX_Z - 2);
        castleGatehouse();
        spawnDais();
    }

    private void castleWalls() {
        int minX = LobbyLayout.CASTLE_MIN_X;
        int maxX = LobbyLayout.CASTLE_MAX_X;
        int minZ = LobbyLayout.CASTLE_MIN_Z;
        int maxZ = LobbyLayout.CASTLE_MAX_Z;

        for (int x = minX; x <= maxX; x++) {
            for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 5; y++) {
                if (!gateOpening(x, y, maxZ)) {
                    set(x, y, maxZ, wallMaterial(x, y, maxZ));
                }
                if (!gateOpening(x, y, minZ)) {
                    set(x, y, minZ, wallMaterial(x, y, minZ));
                }
            }
            // Créneaux.
            if (x % 2 == 0) {
                set(x, LobbyLayout.FLOOR_Y + 6, maxZ, Material.DEEPSLATE_BRICKS);
                set(x, LobbyLayout.FLOOR_Y + 6, minZ, Material.DEEPSLATE_BRICKS);
            }
        }

        for (int z = minZ; z <= maxZ; z++) {
            for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 5; y++) {
                set(maxX, y, z, wallMaterial(maxX, y, z));
                set(minX, y, z, wallMaterial(minX, y, z));
            }
            if (z % 2 == 0) {
                set(maxX, LobbyLayout.FLOOR_Y + 6, z, Material.DEEPSLATE_BRICKS);
                set(minX, LobbyLayout.FLOOR_Y + 6, z, Material.DEEPSLATE_BRICKS);
            }
        }

        // Clés de voûte et lanternes des deux portes.
        for (int z : new int[]{minZ, maxZ}) {
            set(0, LobbyLayout.FLOOR_Y + 5, z, Material.GOLD_BLOCK);
            set(-3, LobbyLayout.FLOOR_Y + 5, z, Material.SEA_LANTERN);
            set(3, LobbyLayout.FLOOR_Y + 5, z, Material.SEA_LANTERN);
        }

        // Lanternes et bannières sur les faces intérieures.
        for (int x = -10; x <= 10; x += 5) {
            set(x, LobbyLayout.FLOOR_Y + 4, maxZ - 1, Material.SEA_LANTERN);
            set(x, LobbyLayout.FLOOR_Y + 4, minZ + 1, Material.SEA_LANTERN);
            set(x, LobbyLayout.FLOOR_Y + 3, maxZ - 1, Material.RED_BANNER);
            set(x, LobbyLayout.FLOOR_Y + 3, minZ + 1, Material.RED_BANNER);
        }
        for (int z = -10; z <= 10; z += 5) {
            set(maxX - 1, LobbyLayout.FLOOR_Y + 4, z, Material.SEA_LANTERN);
            set(minX + 1, LobbyLayout.FLOOR_Y + 4, z, Material.SEA_LANTERN);
        }
    }

    private boolean gateOpening(int x, int y, int z) {
        return (z == LobbyLayout.CASTLE_MIN_Z || z == LobbyLayout.CASTLE_MAX_Z)
                && x >= -3 && x <= 3
                && y <= LobbyLayout.FLOOR_Y + 4;
    }

    private Material wallMaterial(int x, int y, int z) {
        int hash = Math.floorMod(x * 31 + z * 17 + y * 7, 13);
        if (hash == 0) {
            return Material.MOSSY_STONE_BRICKS;
        }
        if (hash == 1) {
            return Material.CRACKED_STONE_BRICKS;
        }
        if (y == LobbyLayout.FLOOR_Y + 1) {
            return Material.DEEPSLATE_BRICKS;
        }
        return Material.STONE_BRICKS;
    }

    private void castleTower(int cx, int cz) {
        // Corps creux 5x5.
        box(cx - 2, LobbyLayout.FLOOR_Y + 1, cz - 2,
                cx + 2, LobbyLayout.FLOOR_Y + 1, cz + 2, Material.STONE_BRICKS);
        for (int y = LobbyLayout.FLOOR_Y + 2; y <= LobbyLayout.FLOOR_Y + 12; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                        set(cx + x, y, cz + z,
                                y % 5 == 0 ? Material.DEEPSLATE_BRICKS : Material.STONE_BRICKS);
                    }
                }
            }
        }

        // Fenêtres à volets rouges.
        for (int y : new int[]{LobbyLayout.FLOOR_Y + 5, LobbyLayout.FLOOR_Y + 9}) {
            set(cx, y, cz - 2, Material.RED_STAINED_GLASS_PANE);
            set(cx, y, cz + 2, Material.RED_STAINED_GLASS_PANE);
            set(cx - 2, y, cz, Material.RED_STAINED_GLASS_PANE);
            set(cx + 2, y, cz, Material.RED_STAINED_GLASS_PANE);
        }

        // Toit à degrés et flèche dorée.
        box(cx - 3, LobbyLayout.FLOOR_Y + 13, cz - 3,
                cx + 3, LobbyLayout.FLOOR_Y + 13, cz + 3, Material.DEEPSLATE_TILES);
        box(cx - 2, LobbyLayout.FLOOR_Y + 14, cz - 2,
                cx + 2, LobbyLayout.FLOOR_Y + 14, cz + 2, Material.DEEPSLATE_TILES);
        box(cx - 1, LobbyLayout.FLOOR_Y + 15, cz - 1,
                cx + 1, LobbyLayout.FLOOR_Y + 15, cz + 1, Material.DEEPSLATE_TILES);
        set(cx, LobbyLayout.FLOOR_Y + 16, cz, Material.DEEPSLATE_TILES);
        set(cx, LobbyLayout.FLOOR_Y + 17, cz, Material.GOLD_BLOCK);
        set(cx, LobbyLayout.FLOOR_Y + 18, cz, Material.SEA_LANTERN);

        // Bannière côté cour et lanterne d'angle.
        set(cx, LobbyLayout.FLOOR_Y + 6, cz - 2, Material.RED_BANNER);
        set(cx, LobbyLayout.FLOOR_Y + 7, cz - 2, Material.LANTERN);
    }

    private void castleGatehouse() {
        // Deux tours de porte encadrent l'entrée sud.
        for (int side : new int[]{-1, 1}) {
            int gx = side * 5;
            box(gx - 1, LobbyLayout.FLOOR_Y + 1, 13,
                    gx + 1, LobbyLayout.FLOOR_Y + 9, 15, Material.STONE_BRICKS);
            box(gx - 1, LobbyLayout.FLOOR_Y + 10, 13,
                    gx + 1, LobbyLayout.FLOOR_Y + 10, 15, Material.DEEPSLATE_TILES);
            set(gx, LobbyLayout.FLOOR_Y + 11, 14, Material.GOLD_BLOCK);
            set(gx, LobbyLayout.FLOOR_Y + 12, 14, Material.SEA_LANTERN);
            set(gx, LobbyLayout.FLOOR_Y + 5, 15, Material.RED_STAINED_GLASS_PANE);
            set(gx, LobbyLayout.FLOOR_Y + 8, 15, Material.RED_BANNER);
        }
        set(0, LobbyLayout.FLOOR_Y + 5, LobbyLayout.CASTLE_MAX_Z, Material.GOLD_BLOCK);
    }

    private void spawnDais() {
        disc(0, 0, LobbyLayout.FLOOR_Y, 5, Material.POLISHED_DEEPSLATE);
        ring(0, 0, LobbyLayout.FLOOR_Y, 5, Material.GOLD_BLOCK);
        ring(0, 0, LobbyLayout.FLOOR_Y, 4, Material.RED_CARPET);
        set(0, LobbyLayout.FLOOR_Y, 0, Material.SEA_LANTERN);

        // Deux piliers lumineux marquent l'axe du spawn.
        for (int x : new int[]{-5, 5}) {
            set(x, LobbyLayout.FLOOR_Y + 1, 0, Material.POLISHED_DEEPSLATE);
            set(x, LobbyLayout.FLOOR_Y + 2, 0, Material.LANTERN);
        }
    }

    private void bridges() {
        bridge(LobbyLayout.CASTLE_PLATFORM_HALF, 20, 0, 0, 3);
        bridge(-LobbyLayout.CASTLE_PLATFORM_HALF, -20, 0, 0, 3);
        bridge(0, 0, LobbyLayout.CASTLE_PLATFORM_HALF, 20, 3);
        bridge(0, 0, -LobbyLayout.CASTLE_PLATFORM_HALF, -20, 3);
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
            npcPedestal(column[0], column[1], Material.POLISHED_DEEPSLATE, Material.SEA_LANTERN);
        }
        for (int[] column : new int[][]{
                LobbyLayout.PRIVATE_NPC, LobbyLayout.LEADERBOARD_NPC,
                LobbyLayout.COSMETICS_NPC, LobbyLayout.STATS_NPC,
                LobbyLayout.TRAINING_NPC, LobbyLayout.GUILD_NPC}) {
            npcPedestal(column[0], column[1], Material.STONE_BRICKS, Material.LANTERN);
        }
        // Tapis d'accueil
        box(-1, LobbyLayout.FLOOR_Y + 1, -6, 1, LobbyLayout.FLOOR_Y + 1, -4, Material.RED_CARPET);
    }

    private void npcPedestal(int x, int z, Material base, Material top) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(x + dx, LobbyLayout.FLOOR_Y + 1, z + dz, base);
            }
        }
        set(x, LobbyLayout.FLOOR_Y + 2, z, top);
        set(x - 1, LobbyLayout.FLOOR_Y + 2, z, base);
        set(x + 1, LobbyLayout.FLOOR_Y + 2, z, base);
        set(x, LobbyLayout.FLOOR_Y + 2, z - 1, base);
        set(x, LobbyLayout.FLOOR_Y + 2, z + 1, base);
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
            // Parcours aux couleurs du château : pierre taillée, ardoise et or.
            Material material = i == LobbyLayout.PARKOUR.size() - 1
                    ? Material.GOLD_BLOCK : Material.STONE_BRICKS;
            disc(point[0], point[1], point[2], 2, material);
            ring(point[0], point[1], point[2], 2, Material.DEEPSLATE_TILES);
            set(point[0], point[2] - 1, point[1], Material.SEA_LANTERN);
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
            set(egg[0], egg[1] + 1, egg[2], Material.AIR);
            set(egg[0], egg[1] + 2, egg[2], Material.AIR);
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
