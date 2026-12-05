package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.model.PlayerResult;

import java.util.List;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * Calcul Elo (variante par équipe) pour les parties classées.
 */
public final class EloService {

    private EloService() {
    }

    /** Probabilité que l'équipe A batte l'équipe B. */
    public static double expected(double ratingA, double ratingB) {
        return 1.0 / (1.0 + Math.pow(10.0, (ratingB - ratingA) / 400.0));
    }

    public static double averageRating(List<PlayerResult> players, ToIntFunction<UUID> ratingProvider) {
        if (players == null || players.isEmpty()) {
            return 1000.0;
        }
        double sum = 0;
        int count = 0;
        for (PlayerResult player : players) {
            if (player.uuid == null) {
                continue;
            }
            sum += ratingProvider.applyAsInt(player.uuid);
            count++;
        }
        return count == 0 ? 1000.0 : sum / count;
    }

    /**
     * Delta de points pour un joueur.
     *
     * @param k            facteur K
     * @param expected     probabilité de victoire de son équipe
     * @param won          son équipe a-t-elle gagné
     */
    public static int delta(int k, double expected, boolean won) {
        double raw = k * ((won ? 1.0 : 0.0) - expected);
        return (int) Math.round(raw);
    }

    /** Multiplicateur pour les parties de placement. */
    public static int forPlacement(int k, boolean placement, int remainingPlacementGames) {
        if (!placement || remainingPlacementGames <= 0) {
            return k;
        }
        return (int) Math.round(k * 1.75);
    }
}
