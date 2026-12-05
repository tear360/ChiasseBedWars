package fr.chiasse.bedwars.sheepwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Interface principale SheepWars : formats de file, encyclopedie, stats et
 * acces admin. Meme grammaire visuelle que les menus BedWars.
 */
public final class SwMenu extends Menu {

    private final SheepWarsModule module;

    public SwMenu(SheepWarsModule module) {
        super(module.plugin(), module.plugin().messages().get("sw.menu.title"), 5);
        this.module = module;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.CYAN_STAINED_GLASS_PANE, " ");
        int[] formats = {1, 2, 3, 4, 5, 8};
        int slot = 10;
        for (int format : formats) {
            int teamSize = format;
            set(slot, formatIcon(teamSize), player -> {
                player.closeInventory();
                module.join(player, teamSize);
            });
            slot++;
            if (slot == 14) {
                slot = 19;
            }
        }
        set(29, Items.make(Material.SHEEP_SPAWN_EGG, "&d&lEncyclopedie des moutons",
                List.of("&7Tous les moutons, leurs capacites,", "&7leur rarete et leurs conseils.")), player -> {
            player.closeInventory();
            module.openEncyclopedia(player);
        });
        set(31, Items.make(Material.PAPER, "&b&lStatistiques SheepWars",
                List.of("&7Tes stats, ton niveau et ton XP", "&7propres au mode SheepWars.")), player -> {
            player.closeInventory();
            module.openStats(player);
        });
        set(33, Items.make(Material.BOOK, "&9&lReplays",
                List.of("&7Derniers replays SheepWars.", "&7/sw replay list")), player -> {
            player.closeInventory();
            player.sendMessage(Text.c("&bReplays &8: &f/sw replay list"));
        });
        if (viewer.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            set(40, Items.make(Material.COMMAND_BLOCK, "&c&lAdministration",
                    List.of("&7Maps, moutons, statut du mode.")), player -> {
                player.closeInventory();
                module.openAdmin(player);
            });
        }
        boolean queued = module.queues().inQueue(viewer.getUniqueId());
        set(49, Items.make(queued ? Material.BARRIER : Material.LIME_DYE,
                queued ? "&cQuitter la file" : "&7Fermer",
                queued ? List.of("&7File : &f" + module.queues().formatOf(viewer.getUniqueId())
                        + "v" + module.queues().formatOf(viewer.getUniqueId())) : List.of()),
                player -> {
                    if (queued) {
                        module.leave(player);
                    }
                    player.closeInventory();
                });
    }

    private ItemStack formatIcon(int teamSize) {
        int waiting = module.queues().size(teamSize);
        List<String> lore = new ArrayList<>();
        lore.add("&7Iles flottantes, moutons et vide.");
        lore.add(" ");
        lore.add("&fEn file &8: &b" + waiting);
        lore.add("&fEn partie &8: &b" + module.sessions().playing());
        lore.add(" ");
        lore.add("&eClic pour rejoindre.");
        return Items.make(Material.SHEEP_SPAWN_EGG, "&b&l" + teamSize + "v" + teamSize, lore);
    }
}
