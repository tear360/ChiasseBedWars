package fr.chiasse.bedwars.util;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Region cubique, sérialisable pour la persistance des arènes.
 */
public final class Cuboid {

    private final String world;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;

    public Cuboid(String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.world = world;
        this.minX = Math.min(x1, x2);
        this.minY = Math.min(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxY = Math.max(y1, y2);
        this.maxZ = Math.max(z1, z2);
    }

    public static Cuboid of(Location a, Location b) {
        return new Cuboid(a.getWorld().getName(),
                a.getBlockX(), a.getBlockY(), a.getBlockZ(),
                b.getBlockX(), b.getBlockY(), b.getBlockZ());
    }

    public static Cuboid of(Location center, int radius, int height) {
        return new Cuboid(center.getWorld().getName(),
                center.getBlockX() - radius, center.getBlockY() - 4, center.getBlockZ() - radius,
                center.getBlockX() + radius, center.getBlockY() + height, center.getBlockZ() + radius);
    }

    public boolean contains(Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        return contains(location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public boolean contains(String worldName, int x, int y, int z) {
        if (worldName == null || !worldName.equals(world)) {
            return false;
        }
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean containsBlock(Block block) {
        if (block == null) {
            return false;
        }
        World w = block.getWorld();
        return contains(w.getName(), block.getX(), block.getY(), block.getZ());
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public Location center() {
        return new Location(org.bukkit.Bukkit.getWorld(world),
                (minX + maxX) / 2.0 + 0.5, (minY + maxY) / 2.0, (minZ + maxZ) / 2.0 + 0.5);
    }

    public String world() {
        return world;
    }

    public int minX() {
        return minX;
    }

    public int minY() {
        return minY;
    }

    public int minZ() {
        return minZ;
    }

    public int maxX() {
        return maxX;
    }

    public int maxY() {
        return maxY;
    }

    public int maxZ() {
        return maxZ;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("world", world);
        map.put("minX", minX);
        map.put("minY", minY);
        map.put("minZ", minZ);
        map.put("maxX", maxX);
        map.put("maxY", maxY);
        map.put("maxZ", maxZ);
        return map;
    }

    @SuppressWarnings("unchecked")
    public static Cuboid fromMap(Map<String, Object> map) {
        if (map == null) {
            return null;
        }
        return new Cuboid(
                String.valueOf(map.getOrDefault("world", "world")),
                ((Number) map.getOrDefault("minX", 0)).intValue(),
                ((Number) map.getOrDefault("minY", 0)).intValue(),
                ((Number) map.getOrDefault("minZ", 0)).intValue(),
                ((Number) map.getOrDefault("maxX", 0)).intValue(),
                ((Number) map.getOrDefault("maxY", 0)).intValue(),
                ((Number) map.getOrDefault("maxZ", 0)).intValue());
    }

    @Override
    public String toString() {
        return world + " [" + minX + "," + minY + "," + minZ + " -> " + maxX + "," + maxY + "," + maxZ + "]";
    }
}
