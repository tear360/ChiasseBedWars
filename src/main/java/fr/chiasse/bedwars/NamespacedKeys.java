package fr.chiasse.bedwars;

import org.bukkit.NamespacedKey;

/**
 * Cles de donnees persistantes utilisees par plusieurs modules.
 */
public final class NamespacedKeys {

    /** Marque une entite comme mouton neutre SheepWars. */
    public static final NamespacedKey SW_NEUTRAL =
            new NamespacedKey(ChiasseBedWars.get(), "sw_neutral");

    private NamespacedKeys() {
    }
}
