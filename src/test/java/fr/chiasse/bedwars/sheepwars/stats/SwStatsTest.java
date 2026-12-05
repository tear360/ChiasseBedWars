package fr.chiasse.bedwars.sheepwars.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des statistiques SheepWars : separation BedWars/SheepWars, calculs de
 * ratios et cumul des parties.
 */
class SwStatsTest {

    @Test
    void statistiquesInitialesNeutres() {
        SwStats stats = new SwStats();
        assertEquals(0, stats.games);
        assertEquals(0.0, stats.kd(), 1.0E-9);
        assertEquals(0.0, stats.accuracy(), 1.0E-9);
        assertEquals(0.0, stats.winRate(), 1.0E-9);
        assertEquals(1, stats.level());
    }

    @Test
    void cumulDesParties() {
        SwStats stats = new SwStats();
        stats.recordGame(true, 300);
        stats.recordGame(false, 200);
        assertEquals(2, stats.games);
        assertEquals(1, stats.wins);
        assertEquals(1, stats.losses);
        assertEquals(500, stats.playtimeSeconds);
        assertEquals(50.0, stats.winRate(), 1.0E-9);
    }

    @Test
    void kdEtPrecision() {
        SwStats stats = new SwStats();
        stats.kills = 9;
        stats.deaths = 3;
        stats.sheepLaunched = 20;
        stats.sheepHit = 5;
        assertEquals(3.0, stats.kd(), 1.0E-9);
        assertEquals(25.0, stats.accuracy(), 1.0E-9);
    }

    @Test
    void xpFaitMonterLeNiveau() {
        SwStats stats = new SwStats();
        int before = stats.level();
        stats.xp = SwProgress.xpForLevel(7);
        assertEquals(7, stats.level());
        assertTrue(stats.level() > before);
    }
}
