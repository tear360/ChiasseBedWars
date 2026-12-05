package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.model.ThemeId;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

import java.util.Random;

/**
 * Decorations coherentes par theme. Toutes les structures sont placees dans
 * une couronne exterieure des iles, hors des trajets de ponts, des plateformes
 * de lit et des spawns, afin de ne jamais gener le gameplay.
 */
public final class Decorations {

    private Decorations() {
    }

    public static void decorateTeamIsland(World world, ThemeId theme, Random random,
                                          int centerX, int centerZ, int top, int radius,
                                          int bedX, int bedZ, double dirX, double dirZ, int variant) {
        int attempts = 0;
        int placed = 0;
        int target = 3 + (variant % 2);
        double ringMin = Math.max(6, radius - 7.0);
        double ringMax = radius - 2.5;
        while (placed < target && attempts < 14) {
            attempts++;
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = ringMin + random.nextDouble() * (ringMax - ringMin);
            int x = centerX + (int) Math.round(Math.cos(angle) * distance);
            int z = centerZ + (int) Math.round(Math.sin(angle) * distance);
            if (Math.hypot(x - bedX, z - bedZ) < 9.5) {
                continue;
            }
            if (!hasGround(world, x, top, z)) {
                continue;
            }
            double dx = x - centerX;
            double dz = z - centerZ;
            double length = Math.hypot(dx, dz);
            if (length > 0.001) {
                double dot = (dx * dirX + dz * dirZ) / length;
                if (dot > 0.62) {
                    // cote du pont : on garde l'acces degage
                    continue;
                }
            }
            if (!clear(world, x, top + 1, z, 3)) {
                continue;
            }
            build(world, theme, random, x, top + 1, z);
            placed++;
        }
    }

    public static void decorateCenter(World world, ThemeId theme, Random random, int top, int centerRadius) {
        ThemeDefinition definition = ThemeRegistry.get().of(theme);
        // Anneau de sol : pur decor, aucun bloc au-dessus
        int ringRadius = Math.max(6, centerRadius - 8);
        for (int angle = 0; angle < 360; angle += 12) {
            double radians = Math.toRadians(angle);
            int x = (int) Math.round(Math.cos(radians) * ringRadius);
            int z = (int) Math.round(Math.sin(radians) * ringRadius);
            WorldService.place(world, x, top, z, definition.accent().createBlockData());
        }

        // Piliers d'angle autour du monument
        int[][] corners = {{5, 5}, {-5, 5}, {5, -5}, {-5, -5}};
        for (int[] corner : corners) {
            int x = corner[0];
            int z = corner[1];
            if (!hasGround(world, x, top, z)) {
                continue;
            }
            for (int y = 1; y <= 3; y++) {
                WorldService.place(world, x, top + y, z, definition.secondary().createBlockData());
            }
            WorldService.place(world, x, top + 4, z, definition.light().createBlockData());
        }

        // Nuages / anneaux flottants au-dessus du centre (hors gameplay)
        int height = top + 14 + random.nextInt(6);
        for (int i = 0; i < 26; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 6 + random.nextDouble() * 10;
            int x = (int) Math.round(Math.cos(angle) * distance);
            int z = (int) Math.round(Math.sin(angle) * distance);
            Material material = switch (theme) {
                case CELESTE, NATURE -> Material.WHITE_WOOL;
                case SPATIAL -> Material.PURPLE_STAINED_GLASS;
                case VOLCANIQUE -> Material.MAGMA_BLOCK;
                default -> definition.glass();
            };
            WorldService.place(world, x, height + random.nextInt(3), z, material.createBlockData());
        }

        // Petites iles satellites decoratives
        for (int i = 0; i < 3; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int sx = (int) Math.round(Math.cos(angle) * (centerRadius + 14));
            int sz = (int) Math.round(Math.sin(angle) * (centerRadius + 14));
            int sy = top + 8 + random.nextInt(8);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.hypot(dx, dz) > 2.4) {
                        continue;
                    }
                    WorldService.place(world, sx + dx, sy, sz + dz, definition.surface().createBlockData());
                    if (Math.hypot(dx, dz) <= 1.4) {
                        WorldService.place(world, sx + dx, sy - 1, sz + dz, definition.filler().createBlockData());
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Structures
    // ------------------------------------------------------------------

    private static void build(World world, ThemeId theme, Random random, int x, int y, int z) {
        switch (theme) {
            case MEDIEVAL -> medievalTower(world, x, y, z);
            case FUTURISTE -> neonPylon(world, x, y, z);
            case NATURE -> giantTree(world, x, y, z, random);
            case VOLCANIQUE -> basaltCluster(world, x, y, z, random);
            case CELESTE -> cloudTemple(world, x, y, z);
            case INDUSTRIEL -> factoryPipe(world, x, y, z, random);
            case DESERTIQUE -> sandPyramid(world, x, y, z, random.nextBoolean() ? 3 : 4);
            case AQUATIQUE -> coralReef(world, x, y, z, random);
            case SPATIAL -> orbitalPillar(world, x, y, z);
            default -> simplePost(world, x, y, z, Material.OAK_FENCE);
        }
    }

    private static void medievalTower(World world, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                for (int h = 0; h < 5; h++) {
                    set(world, x + dx, y + h, z + dz, Material.STONE_BRICKS);
                }
            }
        }
        set(world, x, y, z, Material.COBBLESTONE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(world, x + dx, y + 5, z + dz, Material.STONE_BRICK_WALL);
            }
        }
        set(world, x, y + 6, z, Material.LANTERN);
    }

    private static void neonPylon(World world, int x, int y, int z) {
        for (int h = 0; h < 5; h++) {
            set(world, x, y + h, z, Material.COPPER_BLOCK);
        }
        set(world, x, y + 5, z, Material.SEA_LANTERN);
        set(world, x + 1, y, z, Material.CYAN_CONCRETE);
        set(world, x - 1, y, z, Material.CYAN_CONCRETE);
        set(world, x, y, z + 1, Material.CYAN_CONCRETE);
        set(world, x, y, z - 1, Material.CYAN_CONCRETE);
        set(world, x + 1, y + 4, z, Material.CYAN_STAINED_GLASS);
        set(world, x - 1, y + 4, z, Material.CYAN_STAINED_GLASS);
    }

    private static void giantTree(World world, int x, int y, int z, Random random) {
        int height = 5 + random.nextInt(3);
        for (int h = 0; h < height; h++) {
            set(world, x, y + h, z, Material.OAK_LOG);
        }
        int radius = 2;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz + dy * dy > radius * radius + 2) {
                        continue;
                    }
                    if (dx == 0 && dz == 0 && dy <= 0) {
                        continue;
                    }
                    set(world, x + dx, y + height - 1 + dy, z + dz, Material.OAK_LEAVES);
                }
            }
        }
        set(world, x + 2, y, z, Material.FERN);
        set(world, x - 2, y, z + 1, Material.SHORT_GRASS);
    }

    private static void basaltCluster(World world, int x, int y, int z, Random random) {
        for (int i = 0; i < 3; i++) {
            int bx = x + random.nextInt(3) - 1;
            int bz = z + random.nextInt(3) - 1;
            int height = 2 + random.nextInt(3);
            for (int h = 0; h < height; h++) {
                set(world, bx, y + h, bz, Material.BASALT);
            }
            set(world, bx, y + height, bz, Material.SHROOMLIGHT);
        }
        set(world, x, y, z, Material.POLISHED_BLACKSTONE);
    }

    private static void cloudTemple(World world, int x, int y, int z) {
        for (int h = 0; h < 4; h++) {
            set(world, x, y + h, z, Material.QUARTZ_PILLAR);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) > 2.2) {
                    continue;
                }
                set(world, x + dx, y + 1, z + dz, Material.WHITE_WOOL);
            }
        }
        set(world, x, y + 5, z, Material.SEA_LANTERN);
    }

    private static void factoryPipe(World world, int x, int y, int z, Random random) {
        int height = 3 + random.nextInt(3);
        for (int h = 0; h < height; h++) {
            set(world, x, y + h, z, Material.COPPER_BLOCK);
        }
        set(world, x, y + height, z, Material.HOPPER);
        set(world, x + 1, y + 1, z, Material.COPPER_BLOCK);
        set(world, x + 1, y + 1, z + 1, Material.COPPER_BLOCK);
        set(world, x + 1, y + 1, z + 2, Material.COPPER_BLOCK);
        set(world, x + 1, y + 2, z + 2, Material.REDSTONE_LAMP);
    }

    private static void sandPyramid(World world, int x, int y, int z, int size) {
        for (int level = 0; level < size; level++) {
            int span = size - level - 1;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    set(world, x + dx, y + level, z + dz,
                            level == size - 1 ? Material.CHISELED_SANDSTONE : Material.SANDSTONE);
                }
            }
        }
        set(world, x, y + size, z, Material.SANDSTONE_WALL);
    }

    private static void coralReef(World world, int x, int y, int z, Random random) {
        Material[] corals = {Material.TUBE_CORAL_BLOCK, Material.BRAIN_CORAL_BLOCK,
                Material.BUBBLE_CORAL_BLOCK, Material.FIRE_CORAL_BLOCK};
        for (int i = 0; i < 4; i++) {
            int cx = x + random.nextInt(3) - 1;
            int cz = z + random.nextInt(3) - 1;
            int height = 1 + random.nextInt(2);
            for (int h = 0; h < height; h++) {
                set(world, cx, y + h, cz, corals[random.nextInt(corals.length)]);
            }
        }
        set(world, x, y, z, Material.PRISMARINE);
    }

    private static void orbitalPillar(World world, int x, int y, int z) {
        for (int h = 0; h < 5; h++) {
            set(world, x, y + h, z, Material.IRON_BLOCK);
        }
        set(world, x, y + 5, z, Material.END_ROD);
        set(world, x + 1, y + 3, z, Material.PURPLE_CONCRETE);
        set(world, x - 1, y + 3, z, Material.PURPLE_CONCRETE);
        set(world, x, y + 3, z + 1, Material.PURPLE_CONCRETE);
        set(world, x, y + 3, z - 1, Material.PURPLE_CONCRETE);
    }

    private static void simplePost(World world, int x, int y, int z, Material material) {
        for (int h = 0; h < 3; h++) {
            set(world, x, y + h, z, material);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void set(World world, int x, int y, int z, Material material) {
        if (material == null || material.isAir()) {
            return;
        }
        Block block = world.getBlockAt(x, y, z);
        if (!block.getType().isAir()) {
            return;
        }
        BlockData data = material.createBlockData();
        block.setBlockData(data, false);
    }

    private static boolean hasGround(World world, int x, int top, int z) {
        return world.getBlockAt(x, top, z).getType().isSolid()
                && world.getBlockAt(x, top + 1, z).getType().isAir();
    }

    private static boolean clear(World world, int x, int y, int z, int height) {
        for (int h = 0; h < height; h++) {
            if (!world.getBlockAt(x, y + h, z).getType().isAir()) {
                return false;
            }
        }
        return true;
    }
}
