package fr.chiasse.bedwars.sheepwars.stats;

/**
 * Statistiques SheepWars, totalement separees de celles de BedWars.
 * Stockees dans le profil du joueur (champ sheepwars).
 */
public class SwStats {

    public int games;
    public int wins;
    public int losses;
    public int kills;
    public int deaths;
    public int sheepLaunched;
    public int sheepHit;
    public int sheepKills;
    public int bonusCollected;
    public int magicWools;
    public int neutralCaptured;
    public long playtimeSeconds;
    public long xp;

    public double accuracy() {
        return sheepLaunched <= 0 ? 0.0 : (double) sheepHit / sheepLaunched * 100.0;
    }

    public double kd() {
        return deaths <= 0 ? kills : (double) kills / deaths;
    }

    public double winRate() {
        return games <= 0 ? 0.0 : (double) wins / games * 100.0;
    }

    public int level() {
        return SwProgress.levelFor(xp);
    }

    public void recordGame(boolean win, long seconds) {
        games++;
        playtimeSeconds += Math.max(0, seconds);
        if (win) {
            wins++;
        } else {
            losses++;
        }
    }
}
