package fr.chiasse.bedwars.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Position sérialisable en JSON.
 */
public class SerializableLocation {

    public String world;
    public double x;
    public double y;
    public double z;
    public float yaw;
    public float pitch;

    public SerializableLocation() {
    }

    public SerializableLocation(String world, double x, double y, double z, float yaw, float pitch) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static SerializableLocation of(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        return new SerializableLocation(location.getWorld().getName(),
                location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    public static SerializableLocation ofBlock(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        return new SerializableLocation(location.getWorld().getName(),
                location.getBlockX() + 0.5, location.getBlockY(), location.getBlockZ() + 0.5,
                location.getYaw(), location.getPitch());
    }

    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        if (bukkitWorld == null) {
            return null;
        }
        return new Location(bukkitWorld, x, y, z, yaw, pitch);
    }

    public Location toLocation(World fallback) {
        World bukkitWorld = Bukkit.getWorld(world);
        if (bukkitWorld == null) {
            bukkitWorld = fallback;
        }
        if (bukkitWorld == null) {
            return null;
        }
        return new Location(bukkitWorld, x, y, z, yaw, pitch);
    }

    public int blockX() {
        return (int) Math.floor(x);
    }

    public int blockY() {
        return (int) Math.floor(y);
    }

    public int blockZ() {
        return (int) Math.floor(z);
    }

    public String key() {
        return world + ":" + blockX() + ":" + blockY() + ":" + blockZ();
    }

    public SerializableLocation add(double dx, double dy, double dz) {
        return new SerializableLocation(world, x + dx, y + dy, z + dz, yaw, pitch);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("world", world);
        map.put("x", x);
        map.put("y", y);
        map.put("z", z);
        map.put("yaw", yaw);
        map.put("pitch", pitch);
        return map;
    }

    public static SerializableLocation fromMap(Map<String, Object> map) {
        if (map == null) {
            return null;
        }
        return new SerializableLocation(
                String.valueOf(map.getOrDefault("world", "world")),
                ((Number) map.getOrDefault("x", 0)).doubleValue(),
                ((Number) map.getOrDefault("y", 0)).doubleValue(),
                ((Number) map.getOrDefault("z", 0)).doubleValue(),
                ((Number) map.getOrDefault("yaw", 0)).floatValue(),
                ((Number) map.getOrDefault("pitch", 0)).floatValue());
    }

    @Override
    public String toString() {
        return String.format("%s %.1f %.1f %.1f", world, x, y, z);
    }
}
