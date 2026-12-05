package fr.chiasse.bedwars.training;

import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Session d'entraînement en cours pour un joueur.
 */
public final class TrainingSession {

    private final UUID player;
    private final CourseType type;
    private final long createdAt = System.currentTimeMillis();

    private long startedAt;
    private boolean started;
    private boolean finished;
    private int checkpoint;
    private int progress;
    private int target = 1;
    private String lastDisplay = "";
    private Location returnLocation;
    private final Set<String> placedBlocks = new HashSet<>();

    public TrainingSession(UUID player, CourseType type) {
        this.player = player;
        this.type = type;
    }

    public UUID player() {
        return player;
    }

    public CourseType type() {
        return type;
    }

    public long createdAt() {
        return createdAt;
    }

    public long startedAt() {
        return startedAt;
    }

    public boolean started() {
        return started;
    }

    public void start() {
        if (!started) {
            started = true;
            startedAt = System.currentTimeMillis();
        }
    }

    public long elapsed() {
        if (!started) {
            return 0;
        }
        return Math.max(0, System.currentTimeMillis() - startedAt);
    }

    public long elapsedSeconds() {
        return elapsed() / 1000;
    }

    public boolean timedOut() {
        return started && elapsedSeconds() > type.durationSeconds();
    }

    public boolean finished() {
        return finished;
    }

    public void finish() {
        this.finished = true;
    }

    public int checkpoint() {
        return checkpoint;
    }

    public void checkpoint(int value) {
        this.checkpoint = Math.max(0, value);
    }

    public int progress() {
        return progress;
    }

    public void progress(int value) {
        this.progress = Math.max(0, value);
    }

    public int target() {
        return target;
    }

    public void target(int value) {
        this.target = Math.max(1, value);
    }

    public String lastDisplay() {
        return lastDisplay;
    }

    public void lastDisplay(String value) {
        this.lastDisplay = value;
    }

    public Location returnLocation() {
        return returnLocation;
    }

    public void returnLocation(Location location) {
        this.returnLocation = location;
    }

    public Set<String> placedBlocks() {
        return placedBlocks;
    }

    public void trackBlock(Location location) {
        if (location != null) {
            placedBlocks.add(key(location));
        }
    }

    public boolean ownsBlock(Location location) {
        return location != null && placedBlocks.contains(key(location));
    }

    public static String key(Location location) {
        return location.getWorld().getName() + ":" + location.getBlockX() + ":"
                + location.getBlockY() + ":" + location.getBlockZ();
    }

    public org.bukkit.entity.Player bukkit() {
        return Bukkit.getPlayer(player);
    }
}
