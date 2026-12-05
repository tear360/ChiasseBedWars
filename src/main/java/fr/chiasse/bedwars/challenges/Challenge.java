package fr.chiasse.bedwars.challenges;

import org.bukkit.Material;

/**
 * Instance d'un défi actif pour une période donnée.
 */
public class Challenge {

    public final String id;
    public final String metric;
    public final String display;
    public final String description;
    public final int target;
    public final long xp;
    public final long coins;
    public final boolean weekly;
    public final Material icon;
    public final String periodKey;

    public Challenge(String id, String metric, String display, String description, int target,
                     long xp, long coins, boolean weekly, Material icon, String periodKey) {
        this.id = id;
        this.metric = metric;
        this.display = display;
        this.description = description;
        this.target = target;
        this.xp = xp;
        this.coins = coins;
        this.weekly = weekly;
        this.icon = icon;
        this.periodKey = periodKey;
    }

    public String storageKey() {
        return (weekly ? "w:" : "d:") + periodKey + ":" + id;
    }

    public int progress(fr.chiasse.bedwars.data.PlayerProfile profile) {
        if (profile == null) {
            return 0;
        }
        return Math.min(target, profile.challengeProgress.getOrDefault(storageKey(), 0));
    }

    public boolean completed(fr.chiasse.bedwars.data.PlayerProfile profile) {
        return profile != null && profile.completedChallenges.contains(storageKey());
    }

    public int percent(fr.chiasse.bedwars.data.PlayerProfile profile) {
        return (int) Math.round(100.0 * progress(profile) / Math.max(1, target));
    }

    public String periodLabel() {
        return weekly ? "Hebdomadaire" : "Quotidien";
    }
}
