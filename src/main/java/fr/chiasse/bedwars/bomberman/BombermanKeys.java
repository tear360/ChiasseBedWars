package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.NamespacedKey;

/**
 * Cles PDC utilisees par le mode (bombes, creeper, selecteur d'equipe).
 */
public final class BombermanKeys {

    private BombermanKeys() {
    }

    public static final NamespacedKey BOMB = new NamespacedKey(ChiasseBedWars.getPlugin(ChiasseBedWars.class), "bomberman_bomb");
    public static final NamespacedKey CREEPER_OWNER = new NamespacedKey(ChiasseBedWars.getPlugin(ChiasseBedWars.class), "bomberman_creeper_owner");
    public static final NamespacedKey CREEPER_TEAM = new NamespacedKey(ChiasseBedWars.getPlugin(ChiasseBedWars.class), "bomberman_creeper_team");
    public static final NamespacedKey CREEPER_RADIUS = new NamespacedKey(ChiasseBedWars.getPlugin(ChiasseBedWars.class), "bomberman_creeper_radius");
    public static final NamespacedKey TEAM_SELECTOR = new NamespacedKey(ChiasseBedWars.getPlugin(ChiasseBedWars.class), "bomberman_team_selector");
}
