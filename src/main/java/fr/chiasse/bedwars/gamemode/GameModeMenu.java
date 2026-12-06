package fr.chiasse.bedwars.gamemode;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Selecteur commun aux modes : c'est le point d'entree unique depuis le lobby.
 */
public final class GameModeMenu extends Menu {

    public GameModeMenu(ChiasseBedWars plugin) {
        super(plugin, plugin.messages().get("modes.title"), 3);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "modes.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        int slot = 11;
        for (GameMode mode : plugin.gamemodes().modes()) {
            if (slot > 15) {
                break;
            }
            set(slot++, icon(viewer, mode), player -> {
                player.closeInventory();
                mode.openMenu(player);
            });
        }
        set(22, UiItems.make(UiIcon.CLOSE, tr(viewer, "gui.common.close")), player -> player.closeInventory());
    }

    private ItemStack icon(Player viewer, GameMode mode) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + mode.description());
        lore.add(" ");
        if (!mode.available()) {
            lore.add(tr(viewer, "gui.lobby.gamemode.disabled"));
            lore.add(tr(viewer, "gui.lobby.gamemode.disabled-hint"));
        } else {
            lore.add(tr(viewer, "gui.lobby.gamemode.playing", "count", mode.playing()));
            lore.add(tr(viewer, "gui.lobby.gamemode.waiting", "count", mode.waiting()));
            lore.add(" ");
            lore.add(tr(viewer, "gui.lobby.gamemode.click"));
        }
        ItemStack stack = UiItems.makeForMode(mode.id(), mode.icon(),
                "&f&l" + mode.display().toUpperCase(), lore);
        return mode.available() ? Items.glow(stack) : stack;
    }

    @Override
    public String title() {
        return Text.strip(super.title());
    }
}
