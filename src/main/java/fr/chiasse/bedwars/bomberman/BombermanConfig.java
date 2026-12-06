package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

/**
 * Configuration du mode Bomberman (bomberman.yml).
 */
public final class BombermanConfig {

    private final ChiasseBedWars plugin;

    private boolean enabled;
    private int minPlayers;
    private int maxPlayers;
    private int maxPerTeam;
    private int countdownSeconds;
    private int lobbySeconds;
    private int maxGameMinutes;
    private int fuseTicks;
    private int explosionRadius;
    private int maxActiveBombs;
    private int tntAmount;
    private double bonusChance;
    private boolean friendlyFire;
    private String worldName;

    public BombermanConfig(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "bomberman.yml");
        if (!file.isFile()) {
            plugin.saveResource("bomberman.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        enabled = yaml.getBoolean("bomberman.enabled", true);
        minPlayers = Math.max(2, yaml.getInt("bomberman.min-players", 2));
        maxPlayers = Math.max(minPlayers, Math.min(8, yaml.getInt("bomberman.max-players", 8)));
        maxPerTeam = Math.max(1, Math.min(2, yaml.getInt("bomberman.max-per-team", 2)));
        countdownSeconds = Math.max(5, yaml.getInt("bomberman.countdown", 20));
        lobbySeconds = Math.max(5, yaml.getInt("bomberman.lobby-seconds", 12));
        maxGameMinutes = Math.max(2, yaml.getInt("bomberman.max-game-minutes", 8));
        fuseTicks = Math.max(20, Math.min(200, yaml.getInt("bomberman.fuse-ticks", 80)));
        explosionRadius = Math.max(1, Math.min(8, yaml.getInt("bomberman.explosion-radius", 3)));
        maxActiveBombs = Math.max(1, Math.min(4, yaml.getInt("bomberman.max-active-bombs", 2)));
        tntAmount = Math.max(1, Math.min(64, yaml.getInt("bomberman.tnt-amount", 16)));
        bonusChance = Math.max(0.0, Math.min(0.6, yaml.getDouble("bomberman.bonus-chance", 0.16)));
        friendlyFire = yaml.getBoolean("bomberman.friendly-fire", false);
        worldName = yaml.getString("bomberman.world", "bw_bomberman");
        if (worldName == null || worldName.isBlank()) {
            worldName = "bw_bomberman";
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

    public int maxPerTeam() {
        return maxPerTeam;
    }

    public int countdownSeconds() {
        return countdownSeconds;
    }

    public int lobbySeconds() {
        return lobbySeconds;
    }

    public int maxGameMinutes() {
        return maxGameMinutes;
    }

    public int fuseTicks() {
        return fuseTicks;
    }

    public int explosionRadius() {
        return explosionRadius;
    }

    public int maxActiveBombs() {
        return maxActiveBombs;
    }

    public int tntAmount() {
        return tntAmount;
    }

    public double bonusChance() {
        return bonusChance;
    }

    public boolean friendlyFire() {
        return friendlyFire;
    }

    public String worldName() {
        return worldName;
    }
}
