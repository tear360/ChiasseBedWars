package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.data.PlayerStats;
import fr.chiasse.bedwars.model.GameSummary;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Statistiques, progression et classements.
 */
public interface StatsService {

    PlayerProfile profile(UUID player);

    PlayerStats stats(UUID player);

    /** Applique le résultat d'une partie : stats, XP, niveaux, monnaie, défis. */
    void applyResult(GameSummary summary);

    List<PlayerProfile> leaderboard(String metric, int limit);

    int value(PlayerProfile profile, String metric);

    String metricDisplay(String metric);

    List<String> metrics();

    void openMenu(Player viewer, PlayerProfile target);

    void saveAll();

    // ---- classement compétitif ----

    int rating(UUID player);

    /** Applique le calcul Elo/Glicko d'une partie classée (met à jour les profils). */
    void applyRated(GameSummary summary);

    int season();

    void checkSeason();

    /** Reinitialisation partielle du classement en debut de saison. */
    void softResetSeason(int newSeason);
}
