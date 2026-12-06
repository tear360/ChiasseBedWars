package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Choix du kit avant d'envoyer une invitation de duel.
 */
public final class DuelKitMenu extends Menu {

    private final TrainingServiceImpl service;
    private final DuelManager duels;
    private final Player target;

    public DuelKitMenu(ChiasseBedWars plugin, TrainingServiceImpl service, DuelManager duels, Player target) {
        super(plugin, "&8» &dDuel contre &f" + target.getName(), 3);
        this.service = service;
        this.duels = duels;
        this.target = target;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.training.kit.title", "player", target.getName());
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        int slot = 10;
        for (DuelKit kit : DuelKit.values()) {
            String key = "gui.training.kit." + kit.name().toLowerCase(Locale.ROOT);
            List<String> lore = new ArrayList<>();
            lore.add("&7" + tr(viewer, key + ".description"));
            lore.add("");
            lore.add(tr(viewer, "gui.training.kit.click", "player", target.getName()));
            set(slot, Items.make(kit.icon(), "&d&l" + tr(viewer, key + ".name"), lore),
                    player -> {
                        player.closeInventory();
                        duels.request(player, target, kit);
                    });
            slot += 2;
        }
        set(22, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                player -> plugin.menus().open(player, new DuelMenu(plugin, service, duels)));
    }
}
