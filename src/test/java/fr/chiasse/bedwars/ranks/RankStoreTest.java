package fr.chiasse.bedwars.ranks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankStoreTest {

    @Test
    void loadsRanksAndDefault(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("ranks.yml");
        Files.writeString(file, """
                ranks:
                  default:
                    display: "&7Joueur"
                    prefix: "&7"
                    weight: 0
                    default: true
                    permissions:
                      - "chiasse.bedwars.play"
                  vip:
                    display: "&aVIP"
                    prefix: "&a[VIP] "
                    weight: 10
                    permissions:
                      - "chiasse.bedwars.rank.vip"
                """);
        RankStore store = new RankStore(file, Logger.getLogger("RankStoreTest"));
        assertEquals(2, store.all().size());
        assertEquals("default", store.defaultRank().id());
        assertEquals("vip", store.all().get(0).id());
        assertNotNull(store.byId("VIP"));
        assertEquals(List.of("chiasse.bedwars.rank.vip"), store.byId("vip").permissions());
        assertTrue(store.byId("vip").prefixFor("Steve").endsWith("Steve"));
        assertNull(store.byId("inconnu"));
    }

    @Test
    void fallsBackWhenFileIsMissing(@TempDir Path directory) {
        RankStore store = new RankStore(directory.resolve("absent.yml"), Logger.getLogger("RankStoreTest"));
        assertEquals(1, store.all().size());
        assertEquals("default", store.defaultRank().id());
        assertTrue(store.defaultRank().permissions().contains("chiasse.bedwars.play"));
    }
}
