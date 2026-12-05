package fr.chiasse.bedwars.model;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Configuration d'une partie (surtout pour les parties privées et les presets).
 */
public class GameSettings {

    public int teamSize = 1;
    public int teamCount = 8;
    public double generatorMultiplier = 1.0;
    public int respawnSeconds = 5;
    public int startingCountdownSeconds = 20;
    public int maxDurationMinutes = 45;
    public int deathmatchMinutes = 20;
    public int autoDestroyBedsMinutes = 0;
    public boolean keepInventory = true;
    public boolean friendlyFire = false;
    public boolean upgradesEnabled = true;
    public boolean eventsEnabled = true;
    public boolean suddenDeath = true;
    public String theme;
    public String arena;
    public Set<String> enabledEvents = new LinkedHashSet<>();
    public Map<String, Integer> upgradeCosts = new LinkedHashMap<>();

    public static GameSettings defaults(GameModeType mode) {
        GameSettings settings = new GameSettings();
        settings.teamSize = mode.teamSize();
        settings.teamCount = mode.teams();
        return settings;
    }

    public int maxPlayers() {
        return Math.max(1, teamSize) * Math.max(1, teamCount);
    }

    public GameSettings copy() {
        GameSettings copy = new GameSettings();
        copy.teamSize = teamSize;
        copy.teamCount = teamCount;
        copy.generatorMultiplier = generatorMultiplier;
        copy.respawnSeconds = respawnSeconds;
        copy.startingCountdownSeconds = startingCountdownSeconds;
        copy.maxDurationMinutes = maxDurationMinutes;
        copy.deathmatchMinutes = deathmatchMinutes;
        copy.autoDestroyBedsMinutes = autoDestroyBedsMinutes;
        copy.keepInventory = keepInventory;
        copy.friendlyFire = friendlyFire;
        copy.upgradesEnabled = upgradesEnabled;
        copy.eventsEnabled = eventsEnabled;
        copy.suddenDeath = suddenDeath;
        copy.theme = theme;
        copy.arena = arena;
        copy.enabledEvents = new LinkedHashSet<>(enabledEvents);
        copy.upgradeCosts = new LinkedHashMap<>(upgradeCosts);
        return copy;
    }

    public GameModeType inferredMode() {
        if (teamSize >= 4) {
            return GameModeType.SQUAD;
        }
        if (teamSize == 3) {
            return GameModeType.TRIO;
        }
        if (teamSize == 2) {
            return GameModeType.DUO;
        }
        return GameModeType.SOLO;
    }
}
