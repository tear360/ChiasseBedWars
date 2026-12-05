package fr.chiasse.bedwars.sheepwars.stats;

/**
 * Courbe de niveau SheepWars, independante de la progression BedWars.
 * Chaque niveau demande un peu plus d'XP que le precedent.
 */
public final class SwProgress {

    private SwProgress() {
    }

    public static long xpForLevel(int level) {
        if (level <= 1) {
            return 0;
        }
        long total = 0;
        long step = 500;
        for (int i = 1; i < level; i++) {
            total += step;
            step += 150;
        }
        return total;
    }

    public static int levelFor(long xp) {
        int level = 1;
        while (level < 200 && xp >= xpForLevel(level + 1)) {
            level++;
        }
        return level;
    }

    public static long xpToNext(long xp) {
        int level = levelFor(xp);
        return Math.max(0, xpForLevel(level + 1) - xp);
    }

    public static double progress(long xp) {
        int level = levelFor(xp);
        long start = xpForLevel(level);
        long end = xpForLevel(level + 1);
        if (end <= start) {
            return 1.0;
        }
        return Math.max(0, Math.min(1, (double) (xp - start) / (end - start)));
    }

    /** Recompense d'une partie : participation, victoire, eliminations, moutons. */
    public static long gameXp(boolean win, int kills, int sheepHit, int bonus) {
        return 40L + (win ? 120 : 0) + kills * 25L + sheepHit * 6L + bonus * 4L;
    }
}
