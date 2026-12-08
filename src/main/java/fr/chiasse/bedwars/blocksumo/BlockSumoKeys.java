package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.NamespacedKey;

/**
 * Cles persistantes des objets et projectiles BlockSumo.
 */
public final class BlockSumoKeys {

    /** Identifiant du pouvoir porte par un objet ramasse sur l'ile centrale. */
    public static final NamespacedKey POWER = new NamespacedKey(ChiasseBedWars.get(), "blocksumo_power");

    /** Marque un item au sol pose sur l'ile centrale. */
    public static final NamespacedKey POWER_ITEM = new NamespacedKey(ChiasseBedWars.get(), "blocksumo_power_item");

    /** Marque un projectile (trident ou boule de neige) lance par un joueur. */
    public static final NamespacedKey PROJECTILE = new NamespacedKey(ChiasseBedWars.get(), "blocksumo_projectile");

    private BlockSumoKeys() {
    }
}
