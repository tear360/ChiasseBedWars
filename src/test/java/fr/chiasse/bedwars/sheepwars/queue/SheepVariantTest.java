package fr.chiasse.bedwars.sheepwars.queue;

import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Variantes de partie : parsing tolerant, multiplicateur de moutons et
 * affichage. La variante est choisie par les joueurs et influence la
 * distribution, jamais les capacites.
 */
class SheepVariantTest {

    @Test
    void parseParNomOuParAffichage() {
        assertSame(SheepWarsConfig.Variant.RAPID, SheepWarsConfig.Variant.parse("rapide"));
        assertSame(SheepWarsConfig.Variant.RAPID, SheepWarsConfig.Variant.parse("RAPID"));
        assertSame(SheepWarsConfig.Variant.CHAOS, SheepWarsConfig.Variant.parse("Chaos"));
        assertSame(SheepWarsConfig.Variant.CLASSIC, SheepWarsConfig.Variant.parse("classique"));
    }

    @Test
    void varianteInconnueRetombeSurClassique() {
        assertSame(SheepWarsConfig.Variant.CLASSIC, SheepWarsConfig.Variant.parse("licorne"));
        assertSame(SheepWarsConfig.Variant.CLASSIC, SheepWarsConfig.Variant.parse(null));
    }

    @Test
    void chaosDistribueDeuxFoisPlusDeMoutons() {
        assertEquals(1, SheepWarsConfig.Variant.CLASSIC.sheepMultiplier());
        assertEquals(1, SheepWarsConfig.Variant.RAPID.sheepMultiplier());
        assertEquals(2, SheepWarsConfig.Variant.CHAOS.sheepMultiplier());
    }

    @Test
    void affichageNonVide() {
        for (SheepWarsConfig.Variant variant : SheepWarsConfig.Variant.values()) {
            assertTrue(variant.display() != null && !variant.display().isBlank());
        }
    }
}
