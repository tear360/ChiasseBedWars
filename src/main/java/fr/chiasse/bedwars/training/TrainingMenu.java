package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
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

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        Map<String, Long> records = service.records(viewer.getUniqueId());

        CourseType[] types = {CourseType.BRIDGE, CourseType.PARKOUR, CourseType.BED,
                CourseType.PVP, CourseType.DUEL};
        int[] slots = {10, 12, 14, 16, 22};
        for (int i = 0; i < types.length; i++) {
            CourseType type = types[i];
            ItemStack icon = Items.make(type.icon(), "&b&l" + type.display(), lore(viewer, type, records));
            set(slots[i], icon, player -> service.startSession(player, type.name()));
        }

        set(31, Items.make(Material.BOOK, "&e&lMes records",
                        List.of("&7Consulte tous tes temps", "&7et tes compteurs d'entraînement.")),
                player -> plugin.menus().open(player, new RecordsMenu(plugin, service)));

        set(33, Items.make(Material.DIAMOND_SWORD, "&d&lArène de duel",
                        List.of("&7Défie un joueur en 1v1.", "&7Aucun impact sur le classement.", "",
                                "&aClic pour choisir un adversaire")),
                player -> plugin.menus().open(player, new DuelMenu(plugin, service, service.duels())));

        if (service.inTraining(viewer.getUniqueId())) {
            set(40, Items.make(Material.BARRIER, "&c&lQuitter l'entraînement",
                            List.of("&7Retourne au lobby.")),
                    player -> {
                        player.closeInventory();
                        service.leave(player.getUniqueId());
                    });
        } else {
            set(40, Items.make(Material.COMPASS, "&7Lobby", List.of("&7Retourne au lobby.")),
                    player -> {
                        player.closeInventory();
                        service.leave(player.getUniqueId());
                    });
        }
        set(44, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
    }

    private List<String> lore(Player viewer, CourseType type, Map<String, Long> records) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + type.description());
        lore.add("");
        if (type == CourseType.DUEL) {
            lore.add("&7Duels gagnés : &d" + records.getOrDefault("duel_wins", 0L));
            lore.add("&7Affronte un autre joueur en duel.");
        } else {
            Long personal = records.get(type.key());
            lore.add("&7" + type.recordLabel() + " : " + (personal == null ? "&8—"
                    : "&e" + CourseType.formatValue(type.key(), personal)));
        }
        List<Map.Entry<String, Long>> top = service.leaderboard(type.key(), 3);
        if (!top.isEmpty()) {
            lore.add("");
            lore.add("&8Top 3 :");
            int index = 1;
            for (Map.Entry<String, Long> entry : top) {
                lore.add(" &8" + index + ". &f" + entry.getKey() + " &7- &e"
                        + CourseType.formatValue(type.key(), entry.getValue()));
                index++;
            }
        }
        lore.add("");
        lore.add("&aClic pour " + (type == CourseType.DUEL ? "choisir un adversaire" : "commencer"));
        return lore;
    }
}
