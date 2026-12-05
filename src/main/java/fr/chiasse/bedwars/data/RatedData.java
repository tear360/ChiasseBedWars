package fr.chiasse.bedwars.data;

import fr.chiasse.bedwars.model.RatedTier;

/**
 * Données de classement compétitif.
 */
public class RatedData {

    public int rating = 1000;
    public int season = 1;
    public int peakRating = 1000;
    public int wins;
    public int losses;
    public int placementGames;
    public int seasonWins;
    public int seasonLosses;
    public long seasonRewardClaimed;

    public RatedTier tier() {
        return RatedTier.of(rating);
    }

    public double winRate() {
        int total = wins + losses;
        return total <= 0 ? 0 : (double) wins / total * 100.0;
    }

    public boolean inPlacement() {
        return placementGames > 0;
    }
}
