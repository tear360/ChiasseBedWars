package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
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

    /** Bouton retour traduit dans la langue du spectateur. */
    protected void addBack(int slot, Player viewer) {
        set(slot, UiItems.make(UiIcon.BACK, tr(viewer, "gui.common.back")), player -> plugin.menus().back(player));
    }

    /** Bouton fermer traduit dans la langue du spectateur. */
    protected void addClose(int slot, Player viewer) {
        set(slot, UiItems.make(UiIcon.CLOSE, tr(viewer, "gui.common.close")),
                (Player player) -> player.closeInventory());
    }
}
