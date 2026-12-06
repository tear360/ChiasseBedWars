package fr.chiasse.bedwars.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Profil complet d'un joueur, sérialisé en JSON.
 */
public class PlayerProfile {

    public String uuid;
    public String name;

    public int level = 1;
    public long xp;
    public long coins;
    public int prestige;

    public PlayerStats stats = new PlayerStats();
    /** Statistiques du mode SheepWars, totalement separees de BedWars. */
    public fr.chiasse.bedwars.sheepwars.stats.SwStats sheepwars =
            new fr.chiasse.bedwars.sheepwars.stats.SwStats();
    public RatedData rated = new RatedData();
    public Cosmetics cosmetics = new Cosmetics();
    public PlayerSettings settings = new PlayerSettings();

    public Set<String> friends = new LinkedHashSet<>();
    public Set<String> friendRequestsIn = new LinkedHashSet<>();
    public Set<String> friendRequestsOut = new LinkedHashSet<>();
    public Set<String> blocked = new LinkedHashSet<>();

    public String guildId;
    public String guildRank;

    /** Identifiant du rang (ranks.yml) ; null = rang par defaut. */
    public String rank;

    public Map<String, Integer> challengeProgress = new LinkedHashMap<>();
    public Set<String> completedChallenges = new LinkedHashSet<>();
    public Set<String> achievements = new LinkedHashSet<>();
    public Map<String, Long> trainingRecords = new LinkedHashMap<>();

    public long lastSeen;
    public long lastDailyReward;
    public int dailyStreak;
    public long totalPlayTimeSeconds;
    public String title = "NONE";

    public transient boolean dirty;

    public PlayerProfile() {
    }

    public PlayerProfile(UUID id, String name) {
        this.uuid = id.toString();
        this.name = name;
    }

    public UUID id() {
        return UUID.fromString(uuid);
    }

    public String nameOrUnknown() {
        return name == null ? "Inconnu" : name;
    }

    public List<UUID> friendIds() {
        List<UUID> ids = new ArrayList<>();
        for (String raw : friends) {
            try {
                ids.add(UUID.fromString(raw));
            } catch (IllegalArgumentException ignored) {
                // entree invalide ignoree
            }
        }
        return ids;
    }

    public boolean isFriend(UUID other) {
        return other != null && friends.contains(other.toString());
    }

    public long xpNeededForNextLevel() {
        return xpForLevel(level + 1);
    }

    public static long xpForLevel(int targetLevel) {
        if (targetLevel <= 1) {
            return 0;
        }
        long total = 0;
        for (int i = 1; i < targetLevel; i++) {
            total += 500L + (long) i * 250L;
        }
        return total;
    }
}
