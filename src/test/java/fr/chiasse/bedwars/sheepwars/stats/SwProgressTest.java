package fr.chiasse.bedwars.sheepwars.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de la courbe de niveau : elle doit etre monotone et coherente entre
 * niveau, XP et progression.
 */
class SwProgressTest {

    @Test
    void premierNiveauSansXp() {
        assertEquals(0, SwProgress.xpForLevel(1));
        assertEquals(1, SwProgress.levelFor(0));
    }

    @Test
    void courbeStrictementCroissante() {
        long previous = -1;
        for (int level = 1; level <= 40; level++) {
            long xp = SwProgress.xpForLevel(level);
            assertTrue(xp > previous, "xpForLevel doit croitre au niveau " + level);
            previous = xp;
        }
    }

    @Test
    void niveauCorrespondAuSeuil() {
        for (int level = 1; level <= 20; level++) {
            assertEquals(level, SwProgress.levelFor(SwProgress.xpForLevel(level)));
        }
    }

    @Test
    void progressionEntreZeroEtUn() {
        for (long xp = 0; xp < 20_000; xp += 137) {
            double progress = SwProgress.progress(xp);
            assertTrue(progress >= 0.0 && progress <= 1.0, "progression hors bornes pour " + xp);
        }
        assertTrue(SwProgress.xpToNext(0) > 0);
    }

    @Test
    void victoireRapportePlusQueDefaite() {
        long win = SwProgress.gameXp(true, 2, 3, 1);
        long loss = SwProgress.gameXp(false, 0, 0, 0);
        assertTrue(win > loss);
        assertTrue(loss >= 40, "la participation rapporte toujours de l'XP");
    }
}
