package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Menu principal du mode entraînement.
 */
public final class TrainingMenu extends Menu {

    private final TrainingServiceImpl service;

    public TrainingMenu(ChiasseBedWars plugin, TrainingServiceImpl service) {
        super(plugin, "&8» &bEntraînement", 5);
        this.service = service;
    }

    /** Cle de traduction d'un parcours (bridge, parkour, bed, pvp, duel). */
    static String courseKey(CourseType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.training.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        Map<String, Long> records = service.records(viewer.getUniqueId());

        CourseType[] types = {CourseType.BRIDGE, CourseType.PARKOUR, CourseType.BED,
                CourseType.PVP, CourseType.DUEL};
        int[] slots = {10, 12, 14, 16, 22};
        for (int i = 0; i < types.length; i++) {
            CourseType type = types[i];
            ItemStack icon = Items.make(type.icon(),
                    "&b&l" + tr(viewer, "gui.training.course." + courseKey(type) + ".name"),
                    lore(viewer, type, records));
            set(slots[i], icon, player -> service.startSession(player, type.name()));
        }

        set(31, Items.make(Material.BOOK, tr(viewer, "gui.training.records.name"),
                        trLore(viewer, "gui.training.records.lore")),
                player -> plugin.menus().open(player, new RecordsMenu(plugin, service)));

        set(33, Items.make(Material.DIAMOND_SWORD, tr(viewer, "gui.training.duel-arena.name"),
                        trLore(viewer, "gui.training.duel-arena.lore")),
                player -> plugin.menus().open(player, new DuelMenu(plugin, service, service.duels())));

        if (service.inTraining(viewer.getUniqueId())) {
            set(40, Items.make(Material.BARRIER, tr(viewer, "gui.training.leave.name"),
                            trLore(viewer, "gui.training.leave.lore")),
                    player -> {
                        player.closeInventory();
                        service.leave(player.getUniqueId());
                    });
        } else {
            set(40, Items.make(Material.COMPASS, tr(viewer, "gui.training.lobby.name"),
                            trLore(viewer, "gui.training.lobby.lore")),
                    player -> {
                        player.closeInventory();
                        service.leave(player.getUniqueId());
                    });
        }
        set(44, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
    }

    private List<String> lore(Player viewer, CourseType type, Map<String, Long> records) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + tr(viewer, "gui.training.course." + courseKey(type) + ".description"));
        lore.add("");
        if (type == CourseType.DUEL) {
            lore.add(tr(viewer, "gui.training.duel-wins",
                    "count", records.getOrDefault("duel_wins", 0L)));
            lore.add(tr(viewer, "gui.training.duel-face"));
        } else {
            Long personal = records.get(type.key());
            lore.add(tr(viewer, "gui.training.personal-best",
                    "label", tr(viewer, type.timeBased()
                            ? "gui.training.record.best" : "gui.training.record.total"),
                    "value", personal == null
                            ? tr(viewer, "gui.training.none")
                            : "&e" + CourseType.formatValue(type.key(), personal)));
        }
        List<Map.Entry<String, Long>> top = service.leaderboard(type.key(), 3);
        if (!top.isEmpty()) {
            lore.add("");
            lore.add(tr(viewer, "gui.training.top3"));
            int index = 1;
            for (Map.Entry<String, Long> entry : top) {
                lore.add(" &8" + index + ". &f" + entry.getKey() + " &7- &e"
                        + CourseType.formatValue(type.key(), entry.getValue()));
                index++;
            }
        }
        lore.add("");
        lore.add(tr(viewer, type == CourseType.DUEL
                ? "gui.training.click-duel" : "gui.training.click-start"));
        return lore;
    }
}
