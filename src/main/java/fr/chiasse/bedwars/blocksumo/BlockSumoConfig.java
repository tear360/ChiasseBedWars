package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

/**
 * Configuration du mode BlockSumo (blocksumo.yml).
 */
public final class BlockSumoConfig {

    private final ChiasseBedWars plugin;

    private boolean enabled;
    private int minPlayers;
    private int maxPlayers;
    private int waitSeconds;
    private int waitStepSeconds;
    private int maxGameMinutes;
    private int lives;
    private int woolAmount;
    private int woolLifetimeSeconds;
    private int powerIntervalSeconds;
    private int maxPowers;
    private int maxBuildHeight;
    private int boundsRadius;
    private String worldName;

    public BlockSumoConfig(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "blocksumo.yml");
        if (!file.isFile()) {
            plugin.saveResource("blocksumo.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        enabled = yaml.getBoolean("blocksumo.enabled", true);
        minPlayers = Math.max(2, yaml.getInt("blocksumo.min-players", 2));
        maxPlayers = Math.max(minPlayers, Math.min(8, yaml.getInt("blocksumo.max-players", 8)));
        waitSeconds = Math.max(10, yaml.getInt("blocksumo.wait-seconds", 80));
        waitStepSeconds = Math.max(1, yaml.getInt("blocksumo.wait-step-seconds", 10));
        maxGameMinutes = Math.max(2, yaml.getInt("blocksumo.max-game-minutes", 10));
        lives = Math.max(1, Math.min(10, yaml.getInt("blocksumo.lives", 5)));
        woolAmount = Math.max(8, Math.min(64, yaml.getInt("blocksumo.wool-amount", 64)));
        woolLifetimeSeconds = Math.max(1, Math.min(30, yaml.getInt("blocksumo.wool-lifetime-seconds", 5)));
        powerIntervalSeconds = Math.max(3, yaml.getInt("blocksumo.power-interval-seconds", 12));
        maxPowers = Math.max(1, Math.min(8, yaml.getInt("blocksumo.max-powers", 4)));
        maxBuildHeight = Math.max(8, Math.min(120, yaml.getInt("blocksumo.max-build-height", 30)));
        boundsRadius = Math.max(16, Math.min(200, yaml.getInt("blocksumo.bounds-radius", 48)));
        worldName = yaml.getString("blocksumo.world", "bw_blocksumo");
        if (worldName == null || worldName.isBlank()) {
            worldName = "bw_blocksumo";
        }
    }

    public boolean enabled() {
        return enabled;
    }

    public int minPlayers() {
        return minPlayers;
    }

    public int maxPlayers() {
        return maxPlayers;
    }

    public int waitSeconds() {
        return waitSeconds;
    }

    public int waitStepSeconds() {
        return waitStepSeconds;
    }

    public int maxGameMinutes() {
        return maxGameMinutes;
    }

    public int lives() {
        return lives;
    }

    public int woolAmount() {
        return woolAmount;
    }

    public int woolLifetimeSeconds() {
        return woolLifetimeSeconds;
    }

    public int powerIntervalSeconds() {
        return powerIntervalSeconds;
    }

    public int maxPowers() {
        return maxPowers;
    }

    public int maxBuildHeight() {
        return maxBuildHeight;
    }

    public int boundsRadius() {
        return boundsRadius;
    }

    public String worldName() {
        return worldName;
    }
}
