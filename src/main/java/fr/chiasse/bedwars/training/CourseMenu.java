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

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        Long personal = service.records(viewer.getUniqueId()).get(type.key());

        set(4, Items.make(type.icon(), "&b&l" + type.display(),
                List.of("&7" + type.description(), "",
                        "&7Ton record : " + (personal == null ? "&8—"
                                : "&e" + CourseType.formatValue(type.key(), personal)),
                        "&7Limite : &f" + type.durationSeconds() + "s")));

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
            lore.add("&7" + type.recordLabel() + " : &e"
                    + CourseType.formatValue(type.key(), entry.getValue()));
            set(slot, Items.make(material, prefix + "#" + rank + " &f" + entry.getKey(), lore));
            slot++;
            rank++;
        }
        if (top.isEmpty()) {
            set(22, Items.make(Material.PAPER, "&7Aucun record enregistré",
                    List.of("&7Sois le premier à terminer ce parcours !")));
        }

        set(48, Items.make(Material.LIME_DYE, "&a&lJouer",
                        List.of("&7Lance ce parcours.")),
                player -> service.startSession(player, type.name()));
        set(49, Items.make(Material.ARROW, "&7Retour"),
                player -> plugin.menus().open(player, new TrainingMenu(plugin, service)));
        set(50, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
    }
}
