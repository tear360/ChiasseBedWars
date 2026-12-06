package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Registre des succès permanents et vérification après chaque partie.
 */
public final class AchievementRegistry {

    public static final List<Achievement> ALL = List.of(
            new Achievement("first_win", "Première victoire", "Remporter ta première partie.", 200, 100, Material.GOLDEN_APPLE, false),
            new Achievement("first_kill", "Première élimination", "Éliminer un adversaire.", 100, 50, Material.IRON_SWORD, false),
            new Achievement("first_bed", "Premier lit détruit", "Détruire le lit d'une équipe ennemie.", 250, 120, Material.RED_BED, false),
            new Achievement("streak_3", "Série de 3", "Gagner 3 parties d'affilée.", 400, 200, Material.BLAZE_POWDER, false),
            new Achievement("streak_5", "Série de 5", "Gagner 5 parties d'affilée.", 700, 350, Material.MAGMA_BLOCK, false),
            new Achievement("streak_10", "Invaincu", "Gagner 10 parties d'affilée.", 1500, 800, Material.NETHER_STAR, true),
            new Achievement("flawless", "Sans une égratignure", "Gagner une partie sans mourir.", 500, 250, Material.SHIELD, false),
            new Achievement("kills_100", "Boucher", "100 éliminations au total.", 800, 400, Material.DIAMOND_SWORD, false),
            new Achievement("beds_50", "Briseur de lits", "50 lits détruits au total.", 900, 450, Material.DIAMOND_PICKAXE, false),
            new Achievement("first_rated", "Premiers pas classés", "Terminer une partie classée.", 300, 150, Material.EMERALD, false),
            new Achievement("level_10", "Niveau 10", "Atteindre le niveau 10.", 0, 500, Material.EXPERIENCE_BOTTLE, false),
            new Achievement("level_25", "Niveau 25", "Atteindre le niveau 25.", 0, 1500, Material.EXPERIENCE_BOTTLE, false),
            new Achievement("level_50", "Niveau 50", "Atteindre le niveau 50.", 0, 4000, Material.EXPERIENCE_BOTTLE, true)
    );

    private AchievementRegistry() {
    }

    public static Achievement byId(String id) {
        for (Achievement achievement : ALL) {
            if (achievement.id.equalsIgnoreCase(id)) {
                return achievement;
            }
        }
        return null;
    }

    /**
     * Vérifie et débloque les succès atteints.
     *
     * @param bedsLostBefore nombre de lits perdus avant la partie (pour "flawless")
     */
    public static List<Achievement> check(ChiasseBedWars plugin, PlayerProfile profile, GameSummary summary) {
        List<Achievement> unlocked = new ArrayList<>();
        if (profile == null) {
            return unlocked;
        }
        PlayerResult result = summary == null || profile.uuid == null ? null : summary.result(UUID.fromString(profile.uuid));
        // Verifiable a partir du resultat de partie : gagner sans mourir une seule fois.
        boolean wonWithoutLosingBed = result != null && result.winner && result.deaths == 0;

        for (Achievement achievement : ALL) {
            if (profile.achievements.contains(achievement.id) || !meets(achievement.id, profile, wonWithoutLosingBed)) {
                continue;
            }
            profile.achievements.add(achievement.id);
            if (achievement.xp > 0 || achievement.coins > 0) {
                ProgressionUtil.grant(plugin, profile, achievement.xp, achievement.coins);
            }
            unlocked.add(achievement);
            announce(plugin, profile, achievement);
        }
        return unlocked;
    }

    private static boolean meets(String id, PlayerProfile profile, boolean flawless) {
        return switch (id) {
            case "first_win" -> profile.stats.wins >= 1;
            case "first_kill" -> profile.stats.kills >= 1;
            case "first_bed" -> profile.stats.bedsBroken >= 1;
            case "streak_3" -> profile.stats.bestWinStreak >= 3;
            case "streak_5" -> profile.stats.bestWinStreak >= 5;
            case "streak_10" -> profile.stats.bestWinStreak >= 10;
            case "flawless" -> flawless;
            case "kills_100" -> profile.stats.kills >= 100;
            case "beds_50" -> profile.stats.bedsBroken >= 50;
            case "first_rated" -> profile.rated.wins + profile.rated.losses >= 1;
            case "level_10" -> profile.level >= 10;
            case "level_25" -> profile.level >= 25;
            case "level_50" -> profile.level >= 50;
            default -> false;
        };
    }

    private static void announce(ChiasseBedWars plugin, PlayerProfile profile, Achievement achievement) {
        Player player = profile.uuid == null ? null : Bukkit.getPlayer(UUID.fromString(profile.uuid));
        if (player == null) {
            return;
        }
        fr.chiasse.bedwars.i18n.Language language = plugin.messages().languageOf(player);
        player.sendMessage(Text.c("&8&m--------------------------------"));
        player.sendMessage(Text.c(plugin.messages().get(language, "gui.stats.achievement.toast-title",
                "name", plugin.messages().get(language, "gui.stats.achievement." + achievement.id + ".name"))));
        player.sendMessage(Text.c("&7" + plugin.messages().get(language,
                "gui.stats.achievement." + achievement.id + ".description")));
        if (achievement.xp > 0 || achievement.coins > 0) {
            player.sendMessage(Text.c(plugin.messages().get(language, "gui.stats.achievement.toast-reward",
                    "xp", achievement.xp, "coins", achievement.coins)));
        }
        player.sendMessage(Text.c("&8&m--------------------------------"));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
    }
}
