package fr.chiasse.bedwars.game;

import org.bukkit.Location;
import org.bukkit.block.Block;

import java.util.HashSet;
import java.util.Set;

/**
 * Suivi des blocs poses par les joueurs : seuls ceux-la peuvent etre casses.
 */
public final class BuildGuard {

    private final Set<String> placed = new HashSet<>();

    public static String key(Block block) {
        return key(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public static String key(Location location) {
        return key(location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public static String key(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }

    public void mark(Block block) {
        placed.add(key(block));
    }

    public void unmark(Block block) {
        placed.remove(key(block));
    }

    public boolean isPlaced(Block block) {
        return placed.contains(key(block));
    }

    public boolean isProtected(Block block) {
        return isPlaced(block);
    }

    public int size() {
        return placed.size();
    }

    public void clear() {
        placed.clear();
    }

    public Set<String> raw() {
        return placed;
    }
}
