package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

/**
 * Tous les records personnels d'entraînement.
 */
public final class RecordsMenu extends Menu {

    private final TrainingServiceImpl service;

    private static final String[] KEYS = {
            "bridge", "parkour", "bed", "pvp", "pvp_kills", "duel_wins"
    };

    public RecordsMenu(ChiasseBedWars plugin, TrainingServiceImpl service) {
        super(plugin, "&8» &eMes records", 4);
        this.service = service;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.training.records.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        Map<String, Long> records = service.records(viewer.getUniqueId());
        int slot = 10;
        for (String key : KEYS) {
            long value = records.getOrDefault(key, 0L);
            Material material = value <= 0 ? Material.GRAY_DYE : Material.LIME_DYE;
            set(slot, Items.make(material, "&f" + tr(viewer, "gui.training.records.entry." + key),
                    List.of(tr(viewer, "gui.training.records.value", "value", value <= 0
                                    ? tr(viewer, "gui.training.none")
                                    : "&e" + CourseType.formatValue(key, value)),
                            tr(viewer, "gui.training.records.key", "key", key))));
            slot++;
            if (slot == 17) {
                slot = 19;
            }
        }
        set(31, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                player -> plugin.menus().open(player, new TrainingMenu(plugin, service)));
        set(35, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
    }
}
