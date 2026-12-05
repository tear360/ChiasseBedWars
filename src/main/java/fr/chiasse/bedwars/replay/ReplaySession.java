package fr.chiasse.bedwars.replay;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * État d'une session de visionnage : temps courant, vitesse, caméra
 * et état du joueur avant lancement (pour restauration).
 */
public final class ReplaySession {

    private final UUID viewer;
    private final String replayId;
    private long timeMs;
    private double speed = 1.0;
    private boolean paused;
    private SpectatorCamera.Mode camera = SpectatorCamera.Mode.FREE;
    private UUID followTarget;

    private Location previousLocation;
    private GameMode previousMode = GameMode.SURVIVAL;
    private ItemStack[] previousInventory = new ItemStack[0];
    private float previousFlySpeed = 0.05f;
    private boolean previousAllowFlight;
    private boolean previousFlying;

    public ReplaySession(UUID viewer, String replayId, long durationMs) {
        this.viewer = viewer;
        this.replayId = replayId;
        this.timeMs = 0;
    }

    public UUID viewer() {
        return viewer;
    }

    public String replayId() {
        return replayId;
    }

    public long timeMs() {
        return timeMs;
    }

    public void timeMs(long value) {
        this.timeMs = Math.max(0, value);
    }

    public void advance(long deltaMs) {
        if (!paused) {
            this.timeMs = Math.max(0, this.timeMs + deltaMs);
        }
    }

    public double speed() {
        return speed;
    }

    public void speed(double value) {
        this.speed = Math.max(0.25, Math.min(8.0, value));
    }

    public double nextSpeed() {
        double[] steps = {0.5, 1.0, 2.0, 4.0};
        for (double step : steps) {
            if (step > speed + 0.001) {
                speed(step);
                return speed;
            }
        }
        speed(0.5);
        return speed;
    }

    public boolean paused() {
        return paused;
    }

    public void paused(boolean value) {
        this.paused = value;
    }

    public boolean togglePaused() {
        paused = !paused;
        return paused;
    }

    public SpectatorCamera.Mode camera() {
        return camera;
    }

    public void camera(SpectatorCamera.Mode mode) {
        this.camera = mode == null ? SpectatorCamera.Mode.FREE : mode;
    }

    public UUID followTarget() {
        return followTarget;
    }

    public void followTarget(UUID target) {
        this.followTarget = target;
    }

    public Location previousLocation() {
        return previousLocation;
    }

    public void previousLocation(Location location) {
        this.previousLocation = location;
    }

    public GameMode previousMode() {
        return previousMode;
    }

    public void previousMode(GameMode mode) {
        this.previousMode = mode == null ? GameMode.SURVIVAL : mode;
    }

    public ItemStack[] previousInventory() {
        return previousInventory;
    }

    public void previousInventory(ItemStack[] inventory) {
        this.previousInventory = inventory == null ? new ItemStack[0] : inventory;
    }

    public float previousFlySpeed() {
        return previousFlySpeed;
    }

    public void previousFlySpeed(float speed) {
        this.previousFlySpeed = speed;
    }

    public boolean previousAllowFlight() {
        return previousAllowFlight;
    }

    public void previousAllowFlight(boolean value) {
        this.previousAllowFlight = value;
    }

    public boolean previousFlying() {
        return previousFlying;
    }

    public void previousFlying(boolean value) {
        this.previousFlying = value;
    }
}
