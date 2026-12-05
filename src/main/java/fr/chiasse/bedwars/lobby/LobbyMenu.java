package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Base des menus du lobby : bordure, retour et fermeture.
 */
public abstract class LobbyMenu extends Menu {

    protected LobbyMenu(ChiasseBedWars plugin, String title, int rows) {
        super(plugin, title, rows);
    }

    protected void drawFrame() {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    protected void addBack(int slot) {
        set(slot, Items.make(Material.ARROW, "&7« Retour"), player -> plugin.menus().back(player));
    }

    protected void addClose(int slot) {
        set(slot, Items.make(Material.BARRIER, "&cFermer"), (org.bukkit.entity.Player player) -> player.closeInventory());
    }
}
