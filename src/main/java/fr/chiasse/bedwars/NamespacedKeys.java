package fr.chiasse.bedwars;

import org.bukkit.NamespacedKey;

/**
 * Cles de donnees persistantes utilisees par plusieurs modules.
 */
public final class NamespacedKeys {

    /** Marque une entite comme mouton neutre SheepWars. */
    public static final NamespacedKey SW_NEUTRAL =
            new NamespacedKey(ChiasseBedWars.get(), "sw_neutral");

    /** Villageois de boutique / d'ameliorations d'une partie BedWars. */
    public static final NamespacedKey GAME_NPC =
            new NamespacedKey(ChiasseBedWars.get(), "game_npc");

    /** Equipe proprietaire du villageois de partie. */
    public static final NamespacedKey GAME_NPC_TEAM =
            new NamespacedKey(ChiasseBedWars.get(), "game_npc_team");

    private NamespacedKeys() {
    }
}
