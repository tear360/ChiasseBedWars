package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.event.LevelUpEvent;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;

/**
 * Calculs de progression partagés (XP, niveaux, monnaie, titres).
 */
public final class ProgressionUtil {

    private ProgressionUtil() {
    }

    /**
     * Ajoute de l'XP et de la monnaie, recalcule le niveau.
     *
     * @return le nombre de niveaux gagnés.
     */
    public static int grant(ChiasseBedWars plugin, PlayerProfile profile, long xp, long coins) {
        if (profile == null) {
            return 0;
        }
        int oldLevel = profile.level;
        profile.xp += Math.max(0, xp);
        profile.coins += Math.max(0, coins);

        int gained = 0;
        while (profile.level < 1000 && profile.xp >= PlayerProfile.xpForLevel(profile.level + 1)) {
            profile.level++;
            gained++;
        }
        Titles.refresh(profile);
        plugin.profiles().markDirty(profile);

        if (gained > 0 && profile.uuid != null) {
            Bukkit.getPluginManager().callEvent(new LevelUpEvent(profile.id(), oldLevel, profile.level));
            Player online = Bukkit.getPlayer(profile.id());
            if (online != null) {
                online.showTitle(Title.title(
                        Text.c("&6&lNIVEAU " + profile.level),
                        Text.c("&eBravo " + profile.nameOrUnknown() + " !"),
                        Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(1800), Duration.ofMillis(500))));
                online.playSound(online.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            }
        }
        return gained;
    }

    public static int levelsFromXp(long xp) {
        int level = 1;
        while (level < 1000 && xp >= PlayerProfile.xpForLevel(level + 1)) {
            level++;
        }
        return level;
    }

    /** Progression vers le niveau suivant, entre 0 et 1. */
    public static double levelProgress(PlayerProfile profile) {
        long currentFloor = PlayerProfile.xpForLevel(profile.level);
        long nextFloor = PlayerProfile.xpForLevel(profile.level + 1);
        if (nextFloor <= currentFloor) {
            return 1.0;
        }
        return Math.max(0, Math.min(1, (double) (profile.xp - currentFloor) / (nextFloor - currentFloor)));
    }

    public static long xpToNextLevel(PlayerProfile profile) {
        return Math.max(0, PlayerProfile.xpForLevel(profile.level + 1) - profile.xp);
    }

    public static String progressBar(PlayerProfile profile, int length) {
        double fraction = levelProgress(profile);
        int filled = (int) Math.round(fraction * length);
        StringBuilder sb = new StringBuilder("&a");
        sb.append("|".repeat(filled));
        sb.append("&7");
        sb.append("|".repeat(Math.max(0, length - filled)));
        return sb.toString();
    }

    public static String formatCoins(long coins) {
        return String.format("%,d", coins).replace(',', ' ');
    }

    public static Component component(String legacy) {
        return Text.c(legacy);
    }
}
