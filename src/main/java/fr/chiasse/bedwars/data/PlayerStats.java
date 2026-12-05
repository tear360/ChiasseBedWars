package fr.chiasse.bedwars.data;

/**
 * Statistiques compétitives d'un joueur (cumulées sur toutes les saisons).
 */
public class PlayerStats {

    public int games;
    public int wins;
    public int losses;
    public int kills;
    public int deaths;
    public int finalKills;
    public int finalDeaths;
    public int bedsBroken;
    public int bedsLost;
    public int resourcesCollected;
    public int damageDealt;
    public long playtimeSeconds;
    public long xpEarned;
    public int currentWinStreak;
    public int bestWinStreak;
    public int arrowsHit;
    public int blocksPlaced;

    public double kd() {
        return deaths <= 0 ? kills : (double) kills / deaths;
    }

    public double fkd() {
        return finalDeaths <= 0 ? finalKills : (double) finalKills / finalDeaths;
    }

    public double winRate() {
        return games <= 0 ? 0 : (double) wins / games * 100.0;
    }

    public void recordWin() {
        wins++;
        games++;
        currentWinStreak++;
        bestWinStreak = Math.max(bestWinStreak, currentWinStreak);
    }

    public void recordLoss() {
        losses++;
        games++;
        currentWinStreak = 0;
    }

    public void recordKill(boolean finalKill) {
        kills++;
        if (finalKill) {
            finalKills++;
        }
    }

    public void recordDeath(boolean finalDeath) {
        deaths++;
        if (finalDeath) {
            finalDeaths++;
        }
    }
}
