package fr.chiasse.bedwars.gamemode;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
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
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        int slot = 11;
        for (GameMode mode : plugin.gamemodes().modes()) {
            if (slot > 15) {
                break;
            }
            set(slot++, icon(mode), player -> {
                player.closeInventory();
                mode.openMenu(player);
            });
        }
        set(22, Items.make(Material.BARRIER, "&cFermer"), player -> player.closeInventory());
    }

    private ItemStack icon(GameMode mode) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + mode.description());
        lore.add(" ");
        if (!mode.available()) {
            lore.add("&cMode desactive sur ce serveur.");
            lore.add("&8Activez son module dans config.yml.");
        } else {
            lore.add("&fEn partie : &e" + mode.playing());
            lore.add("&fEn file : &e" + mode.waiting());
            lore.add(" ");
            lore.add("&eClique pour ouvrir.");
        }
        ItemStack stack = Items.make(mode.icon(), "&f&l" + mode.display(), lore);
        return mode.available() ? Items.glow(stack) : stack;
    }

    @Override
    public String title() {
        return Text.strip(super.title());
    }
}
