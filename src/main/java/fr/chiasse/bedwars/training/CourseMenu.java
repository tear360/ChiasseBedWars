package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Détail d'un parcours : record personnel et classement.
 */
public final class CourseMenu extends Menu {

    private final TrainingServiceImpl service;
    private final CourseType type;

    public CourseMenu(ChiasseBedWars plugin, TrainingServiceImpl service, CourseType type) {
        super(plugin, "&8» &b" + type.display(), 6);
        this.service = service;
        this.type = type;
    }

    private String courseKey() {
        return TrainingMenu.courseKey(type);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.training.course.title",
                "course", tr(viewer, "gui.training.course." + courseKey() + ".name"));
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        Long personal = service.records(viewer.getUniqueId()).get(type.key());

        set(4, Items.make(type.icon(),
                "&b&l" + tr(viewer, "gui.training.course." + courseKey() + ".name"),
                List.of("&7" + tr(viewer, "gui.training.course." + courseKey() + ".description"), "",
                        tr(viewer, "gui.training.course.personal", "value", personal == null
                                ? tr(viewer, "gui.training.none")
                                : "&e" + CourseType.formatValue(type.key(), personal)),
                        tr(viewer, "gui.training.course.limit", "seconds", type.durationSeconds()))));

        List<Map.Entry<String, Long>> top = service.leaderboard(type.key(), 10);
        int slot = 19;
        int rank = 1;
        for (Map.Entry<String, Long> entry : top) {
            if (slot > 43) {
                break;
            }
            Material material = switch (rank) {
                case 1 -> Material.GOLD_BLOCK;
                case 2 -> Material.IRON_BLOCK;
                case 3 -> Material.COPPER_BLOCK;
                default -> Material.PAPER;
            };
            String prefix = rank == 1 ? "&6" : rank == 2 ? "&7" : rank == 3 ? "&c" : "&8";
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.training.personal-best",
                    "label", tr(viewer, type.timeBased()
                            ? "gui.training.record.best" : "gui.training.record.total"),
                    "value", "&e" + CourseType.formatValue(type.key(), entry.getValue())));
            set(slot, Items.make(material, prefix + "#" + rank + " &f" + entry.getKey(), lore));
            slot++;
            rank++;
        }
        if (top.isEmpty()) {
            set(22, Items.make(Material.PAPER, tr(viewer, "gui.training.course.no-record.name"),
                    trLore(viewer, "gui.training.course.no-record.lore")));
        }

        set(48, Items.make(Material.LIME_DYE, tr(viewer, "gui.training.play.name"),
                        trLore(viewer, "gui.training.play.lore")),
                player -> service.startSession(player, type.name()));
        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                player -> plugin.menus().open(player, new TrainingMenu(plugin, service)));
        set(50, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
    }
}
