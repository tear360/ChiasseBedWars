package fr.chiasse.bedwars.sheepwars.sheep;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du catalogue : identifiants et model-data uniques, capacites
 * enregistrees, parametres coherents.
 */
class SheepCatalogTest {

    @Test
    void dixMoutonsAvecIdentifiantsEtModelesUniques() {
        Set<String> ids = new HashSet<>();
        Set<Integer> models = new HashSet<>();
        for (SheepType type : SheepType.values()) {
            assertTrue(ids.add(type.id()), "identifiant duplique " + type.id());
            assertTrue(models.add(type.customModelData()), "model-data duplique " + type.customModelData());
            assertTrue(type.customModelData() >= 1001 && type.customModelData() <= 1010);
            assertTrue(type.radius() > 0);
            assertTrue(type.durationTicks() > 0);
            assertTrue(type.cooldownTicks() > 0);
            assertNotNull(type.messageKey());
        }
        assertEquals(10, ids.size());
    }

    @Test
    void chaqueMoutonADeuxCapacites() {
        for (SheepType type : SheepType.values()) {
            assertTrue(SheepAbilities.exists(type.id()),
                    "aucune capacite enregistree pour " + type.id());
            assertNotNull(SheepAbilities.get(type.id()));
        }
        assertEquals(SheepType.values().length, SheepAbilities.count());
    }

    @Test
    void parseParIdNomOuNomAffiche() {
        assertSame(SheepType.EXPLOSIVE, SheepType.parse("explosive"));
        assertSame(SheepType.EXPLOSIVE, SheepType.parse("EXPLOSIVE"));
        assertSame(SheepType.EXPLOSIVE, SheepType.parse("Mouton explosif"));
        assertSame(SheepType.TELEPORTER, SheepType.parse("teleporter"));
        assertNull(SheepType.parse("licorne"));
        assertNull(SheepType.parse(null));
    }

    @Test
    void rareteOrdonneeEtParse() {
        assertTrue(Rarity.COMMON.weight() > Rarity.LEGENDARY.weight());
        assertTrue(Rarity.LEGENDARY.power() > Rarity.COMMON.power());
        assertSame(Rarity.EPIC, Rarity.parse("epique", Rarity.COMMON));
        assertSame(Rarity.COMMON, Rarity.parse("inconnue", Rarity.COMMON));
    }

    @Test
    void definitionsParDefautCoherentes() {
        SheepDefinition definition = SheepDefinition.defaults(SheepType.EXPLOSIVE);
        assertEquals("explosive", definition.id());
        assertTrue(definition.enabled());
        assertTrue(definition.damage() > 0);
        assertFalse(definition.bowOnly());
        assertTrue(definition.lifetimeTicks() > 0);
        assertTrue(definition.maxDistance() > 0);
    }
}
