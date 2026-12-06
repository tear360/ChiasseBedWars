package fr.chiasse.bedwars.sheepwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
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
    protected String titleFor(Player viewer) {
        return tr(viewer, "sw.menu.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.CYAN_STAINED_GLASS_PANE, " ");
        int[] formats = {1, 2, 3, 4, 5, 8};
        int slot = 10;
        for (int format : formats) {
            int teamSize = format;
            set(slot, formatIcon(viewer, teamSize), player -> {
                player.closeInventory();
                module.join(player, teamSize);
            });
            slot++;
            if (slot == 14) {
                slot = 19;
            }
        }
        set(29, Items.make(Material.SHEEP_SPAWN_EGG, tr(viewer, "sw.menu.encyclopedia"),
                trLore(viewer, "gui.sheepwars.menu.encyclopedia.lore")), player -> {
            player.closeInventory();
            module.openEncyclopedia(player);
        });
        set(31, UiItems.make(UiIcon.STATS, tr(viewer, "sw.menu.stats"),
                trLore(viewer, "gui.sheepwars.menu.stats.lore")), player -> {
            player.closeInventory();
            module.openStats(player);
        });
        set(33, UiItems.make(UiIcon.REPLAYS, tr(viewer, "gui.sheepwars.menu.replays.name"),
                trLore(viewer, "gui.sheepwars.menu.replays.lore")), player -> {
            player.closeInventory();
            player.sendMessage(tr(viewer, "gui.sheepwars.menu.replays.hint"));
        });
        if (viewer.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            set(40, Items.make(Material.COMMAND_BLOCK, tr(viewer, "sw.menu.admin"),
                    trLore(viewer, "gui.sheepwars.menu.admin.lore")), player -> {
                player.closeInventory();
                module.openAdmin(player);
            });
        }
        boolean queued = module.queues().inQueue(viewer.getUniqueId());
        set(49, Items.make(queued ? Material.BARRIER : Material.LIME_DYE,
                queued ? tr(viewer, "gui.common.leave") : tr(viewer, "gui.common.close"),
                queued
                        ? List.of(tr(viewer, "gui.sheepwars.menu.queue.lore",
                        "format", module.queues().formatOf(viewer.getUniqueId())))
                        : List.of()),
                player -> {
                    if (queued) {
                        module.leave(player);
                    }
                    player.closeInventory();
                });
    }

    private ItemStack formatIcon(Player viewer, int teamSize) {
        int waiting = module.queues().size(teamSize);
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.sheepwars.menu.format.lore1"));
        lore.add(" ");
        lore.add(tr(viewer, "gui.sheepwars.menu.format.queue", "count", waiting));
        lore.add(tr(viewer, "gui.sheepwars.menu.format.playing", "count", module.sessions().playing()));
        lore.add(" ");
        lore.add(tr(viewer, "gui.sheepwars.menu.format.click"));
        return Items.make(Material.SHEEP_SPAWN_EGG, "&b&l" + teamSize + "v" + teamSize, lore);
    }
}
