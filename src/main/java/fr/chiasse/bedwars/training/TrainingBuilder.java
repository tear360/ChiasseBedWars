package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.util.Cuboid;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;

/**
 * Construit les parcours d'entraînement dans le monde vide.
 * Toutes les écritures sont sans physique et idempotentes.
 */
public final class TrainingBuilder {

    private final ChiasseBedWars plugin;
    private final WorldService worlds;

    public TrainingBuilder(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.worlds = WorldService.of(plugin);
    }

    public TrainingMap build(World world) {
        TrainingMap map = new TrainingMap(world);
        int y = map.baseY();

        buildHub(world, y);
        buildBridge(world, y, map);
        buildParkour(world, y, map);
        buildBed(world, y, map);
        buildPvp(world, y, map);
        buildDuel(world, y, map);

        map.hub = at(world, 0.5, y + 1, 0.5, 0f, 0f);
        return map;
    }

    // ------------------------------------------------------------------
    // Hub
    // ------------------------------------------------------------------

    private void buildHub(World world, int y) {
        BlockData quartz = Material.SMOOTH_QUARTZ.createBlockData();
        BlockData lamp = Material.SEA_LANTERN.createBlockData();
        BlockData glass = Material.LIGHT_BLUE_STAINED_GLASS.createBlockData();
        worlds.fill(world, -8, y, -8, 8, y, 8, quartz);
        for (int i = -8; i <= 8; i++) {
            for (int j = -8; j <= 8; j++) {
                int distance = Math.max(Math.abs(i), Math.abs(j));
                if (distance == 8) {
                    worlds.setBlock(world, i, y, j, glass);
                }
            }
        }
        for (int i : new int[]{-6, 6}) {
            for (int j : new int[]{-6, 6}) {
                worlds.fill(world, i, y + 1, j, i, y + 3, j, Material.QUARTZ_PILLAR.createBlockData());
                worlds.setBlock(world, i, y + 4, j, lamp);
            }
        }
        worlds.setBlock(world, 0, y, 0, Material.LODESTONE.createBlockData());
        sign(world, 3, y + 2, 0, "&b&lChiasseBW", "&7Entraînement");
    }

    // ------------------------------------------------------------------
    // Bridge
    // ------------------------------------------------------------------

    private void buildBridge(World world, int y, TrainingMap map) {
        int length = Math.max(8, Math.min(40, plugin.config().integer("training.bridge-length", 24)));
        BlockData bricks = Material.STONE_BRICKS.createBlockData();
        BlockData edge = Material.CHISELED_STONE_BRICKS.createBlockData();

        int startMinX = -64;
        int startMaxX = -52;
        worlds.fill(world, startMinX, y, -7, startMaxX, y, 7, bricks);
        for (int x = startMinX; x <= startMaxX; x++) {
            worlds.setBlock(world, x, y, -7, edge);
            worlds.setBlock(world, x, y, 7, edge);
        }

        int endMinX = startMaxX + length;
        int endMaxX = endMinX + 12;
        worlds.fill(world, endMinX, y, -7, endMaxX, y, 7, bricks);
        for (int x = endMinX; x <= endMaxX; x++) {
            worlds.setBlock(world, x, y, -7, edge);
            worlds.setBlock(world, x, y, 7, edge);
        }
        // balise de fin
        worlds.fill(world, endMaxX - 2, y + 1, -1, endMaxX - 2, y + 2, 1,
                Material.LIME_STAINED_GLASS.createBlockData());
        worlds.setBlock(world, endMaxX - 2, y + 3, 0, Material.SEA_LANTERN.createBlockData());
        sign(world, startMinX + 2, y + 2, 0, "&a&lPose de blocs", "&7Traverse jusqu'à la plateforme");

        map.bridgeStart = at(world, startMinX + 3.5, y + 1, 0.5, 90f, 0f);
        map.bridgeZone = new Cuboid(world.getName(), startMinX, y - 2, -10, endMaxX, y + 6, 10);
        map.bridgeFinish = new Cuboid(world.getName(), endMinX, y, -7, endMaxX, y + 3, 7);
    }

    // ------------------------------------------------------------------
    // Parkour
    // ------------------------------------------------------------------

    private void buildParkour(World world, int y, TrainingMap map) {
        BlockData startBlock = Material.QUARTZ_BLOCK.createBlockData();
        BlockData plank = Material.BIRCH_PLANKS.createBlockData();
        BlockData checkpoint = Material.LAPIS_BLOCK.createBlockData();
        BlockData finish = Material.GOLD_BLOCK.createBlockData();

        worlds.fill(world, -2, y, 27, 2, y, 33, startBlock);
        for (int x = -2; x <= 2; x++) {
            for (int z = 27; z <= 33; z++) {
                if (Math.abs(x) == 2 || z == 27 || z == 33) {
                    worlds.setBlock(world, x, y, z, Material.SMOOTH_QUARTZ.createBlockData());
                }
            }
        }
        sign(world, 0, y + 2, 27, "&e&lParcours", "&7Atteins la plateforme dorée");

        int platforms = 12;
        int checkpointIndex = 0;
        for (int i = 0; i < platforms; i++) {
            int cx = 6 + i * 4;
            int cz = 30 + (i % 2 == 0 ? 2 : -2);
            int cy = y + (i / 3);
            boolean isCheckpoint = i == 3 || i == 6 || i == 9;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    worlds.setBlock(world, cx + dx, cy, cz + dz,
                            isCheckpoint ? checkpoint : plank);
                }
            }
            if (isCheckpoint) {
                map.parkourCheckpoints.add(at(world, cx + 0.5, cy + 1, cz + 0.5, 90f, 0f));
                checkpointIndex++;
            }
        }

        int endX = 6 + platforms * 4;
        int endY = y + (platforms / 3);
        worlds.fill(world, endX - 2, endY, 27, endX + 2, endY, 33, finish);
        for (int x = endX - 2; x <= endX + 2; x++) {
            for (int z = 27; z <= 33; z++) {
                if (x == endX - 2 || x == endX + 2 || z == 27 || z == 33) {
                    worlds.setBlock(world, x, endY + 1, z, Material.GOLD_BLOCK.createBlockData());
                }
            }
        }
        worlds.setBlock(world, endX, endY + 1, 30, Material.BEACON.createBlockData());

        map.parkourStart = at(world, 0.5, y + 1, 30.5, 90f, 0f);
        map.parkourFinish = new Cuboid(world.getName(), endX - 2, endY, 27, endX + 2, endY + 2, 33);
        if (map.parkourCheckpoints.size() > checkpointIndex) {
            map.parkourCheckpoints.subList(checkpointIndex, map.parkourCheckpoints.size()).clear();
        }
    }

    // ------------------------------------------------------------------
    // Bed drill
    // ------------------------------------------------------------------

    private void buildBed(World world, int y, TrainingMap map) {
        BlockData sand = Material.SMOOTH_SANDSTONE.createBlockData();
        worlds.fill(world, 52, y, -48, 68, y, -32, sand);
        for (int x = 52; x <= 68; x++) {
            for (int z = -48; z <= -32; z++) {
                if (x == 52 || x == 68 || z == -48 || z == -32) {
                    worlds.setBlock(world, x, y, z, Material.CUT_SANDSTONE.createBlockData());
                }
            }
        }
        sign(world, 60, y + 2, -46, "&c&lDestruction de lit", "&7Casse la défense puis le lit");

        map.bedStart = at(world, 60.5, y + 1, -46.5, 0f, 10f);
        map.bedReset = new Cuboid(world.getName(), 55, y, -45, 65, y + 3, -35);
        resetBed(world, map);
    }

    /** Reconstruit le lit et sa défense (appelé au démarrage d'une session). */
    public void resetBed(World world, TrainingMap map) {
        if (world == null || map == null || map.bedReset == null) {
            return;
        }
        int y = map.baseY();
        worlds.clearRegion(world, 55, y, -45, 65, y + 3, -35);

        // plateforme intérieure
        worlds.fill(world, 55, y, -45, 65, y, -35, Material.SMOOTH_SANDSTONE.createBlockData());

        // lit orienté sud : pied en -40, tête en -39
        BlockData foot = Material.RED_BED.createBlockData();
        BlockData head = Material.RED_BED.createBlockData();
        if (foot instanceof Bed bedFoot && head instanceof Bed bedHead) {
            bedFoot.setFacing(BlockFace.SOUTH);
            bedFoot.setPart(Bed.Part.FOOT);
            bedHead.setFacing(BlockFace.SOUTH);
            bedHead.setPart(Bed.Part.HEAD);
        }
        worlds.setBlock(world, 60, y, -40, foot);
        worlds.setBlock(world, 60, y, -39, head);

        // défense : deux anneaux + toit partiel
        Material[] layers = new Material[]{
                Material.WHITE_WOOL, Material.COBBLESTONE, Material.OAK_PLANKS, Material.STONE_BRICKS
        };
        for (int ring = 0; ring < 2; ring++) {
            int radius = 2 + ring;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    int x = 60 + dx;
                    int z = -40 + dz;
                    Material material = layers[(Math.abs(dx) + Math.abs(dz) + ring) % layers.length];
                    worlds.setBlock(world, x, y, z, material.createBlockData());
                    worlds.setBlock(world, x, y + 1, z, material.createBlockData());
                    if (ring == 0) {
                        worlds.setBlock(world, x, y + 2, z, material.createBlockData());
                    }
                }
            }
        }
        // couvercle directement au-dessus du lit, puis toit
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                worlds.setBlock(world, 60 + dx, y + 1, -40 + dz,
                        Material.OAK_PLANKS.createBlockData());
            }
        }
        worlds.fill(world, 58, y + 2, -42, 62, y + 2, -37,
                Material.STONE_BRICKS.createBlockData());
    }

    // ------------------------------------------------------------------
    // PvP
    // ------------------------------------------------------------------

    private void buildPvp(World world, int y, TrainingMap map) {
        int cx = -60;
        int cz = 60;
        int radius = 14;
        BlockData floor = Material.SANDSTONE.createBlockData();
        BlockData border = Material.CUT_SANDSTONE.createBlockData();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > radius) {
                    continue;
                }
                worlds.setBlock(world, cx + dx, y, cz + dz,
                        distance > radius - 1.2 ? border : floor);
            }
        }
        for (int[] pillar : new int[][]{{-9, -9}, {9, -9}, {-9, 9}, {9, 9}}) {
            worlds.fill(world, cx + pillar[0], y + 1, cz + pillar[1],
                    cx + pillar[0], y + 3, cz + pillar[1],
                    Material.QUARTZ_PILLAR.createBlockData());
            worlds.setBlock(world, cx + pillar[0], y + 4, cz + pillar[1],
                    Material.SEA_LANTERN.createBlockData());
        }
        sign(world, cx, y + 2, cz - radius - 2, "&4&lCombat PvP", "&7Élimine les mannequins");

        map.pvpSpawn = at(world, cx + 0.5, y + 1, cz + 8.5, 180f, 5f);
        map.pvpZone = new Cuboid(world.getName(), cx - radius - 2, y - 2, cz - radius - 2,
                cx + radius + 2, y + 12, cz + radius + 2);
    }

    // ------------------------------------------------------------------
    // Duel
    // ------------------------------------------------------------------

    private void buildDuel(World world, int y, TrainingMap map) {
        int cx = 70;
        int cz = 60;
        int radius = 12;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > radius) {
                    continue;
                }
                Material material = distance > radius - 1.5 ? Material.POLISHED_ANDESITE : Material.SMOOTH_STONE;
                worlds.setBlock(world, cx + dx, y, cz + dz, material.createBlockData());
            }
        }
        worlds.fill(world, cx - radius, y + 1, cz - 1, cx - radius, y + 3, cz + 1,
                Material.RED_STAINED_GLASS_PANE.createBlockData());
        worlds.fill(world, cx + radius, y + 1, cz - 1, cx + radius, y + 3, cz + 1,
                Material.BLUE_STAINED_GLASS_PANE.createBlockData());
        for (int dz = -1; dz <= 1; dz++) {
            worlds.setBlock(world, cx - 6, y, cz + dz, Material.RED_CARPET.createBlockData());
            worlds.setBlock(world, cx + 6, y, cz + dz, Material.BLUE_CARPET.createBlockData());
        }
        sign(world, cx, y + 2, cz - radius - 2, "&d&lArène de duel", "&7Affronte un autre joueur");

        map.duelSpawnA = at(world, cx - 6.5, y + 1, cz + 0.5, -90f, 5f);
        map.duelSpawnB = at(world, cx + 6.5, y + 1, cz + 0.5, 90f, 5f);
        map.duelZone = new Cuboid(world.getName(), cx - radius - 2, y - 2, cz - radius - 2,
                cx + radius + 2, y + 12, cz + radius + 2);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void sign(World world, int x, int y, int z, String line1, String line2) {
        worlds.setBlock(world, x, y, z, Material.OAK_SIGN.createBlockData());
        org.bukkit.block.Block block = world.getBlockAt(x, y, z);
        if (block.getState() instanceof org.bukkit.block.Sign sign) {
            sign.setLine(0, fr.chiasse.bedwars.util.Text.color(line1));
            sign.setLine(1, fr.chiasse.bedwars.util.Text.color(line2));
            sign.update(true, false);
        }
    }

    private SerializableLocation at(World world, double x, double y, double z, float yaw, float pitch) {
        return new SerializableLocation(world.getName(), x, y, z, yaw, pitch);
    }

    public void clearEntities(World world) {
        if (world == null) {
            return;
        }
        for (org.bukkit.entity.Entity entity : new java.util.ArrayList<>(world.getEntities())) {
            if (entity instanceof org.bukkit.entity.Player) {
                continue;
            }
            entity.remove();
        }
    }

    /** Nettoie les blocs posés par les joueurs sur le parcours de pose de blocs. */
    public void clearBridgeArea(World world, TrainingMap map) {
        if (world == null || map == null || map.bridgeZone == null) {
            return;
        }
        int y = map.baseY();
        for (int x = -52; x < map.bridgeFinish.minX(); x++) {
            for (int z = -7; z <= 7; z++) {
                for (int dy = 0; dy <= 3; dy++) {
                    if (world.getBlockAt(x, y + dy, z).getType() != Material.AIR) {
                        worlds.setBlock(world, x, y + dy, z, Material.AIR.createBlockData());
                    }
                }
            }
        }
    }

    public World spawnWorld() {
        return Bukkit.getWorld("bw_training");
    }
}
