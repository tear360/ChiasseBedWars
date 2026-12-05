package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Choix de l'adversaire pour un duel d'entraînement.
 */
public final class DuelMenu extends Menu {

    private final TrainingServiceImpl service;
    private final DuelManager duels;

    public DuelMenu(ChiasseBedWars plugin, TrainingServiceImpl service, DuelManager duels) {
        super(plugin, "&8» &dDuel - choisis un adversaire", 6);
        this.service = service;
        this.duels = duels;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        int slot = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(viewer) || slot >= 45) {
                continue;
            }
            boolean busy = duels.inDuel(online.getUniqueId());
            Material icon = busy ? Material.RED_DYE : Material.PLAYER_HEAD;
            set(slot, Items.head(online.getUniqueId(), "&f" + online.getName(),
                            List.of("&7Clique pour défier ce joueur.", "",
                                    busy ? "&cDéjà en duel" : "&aDisponible")),
                    player -> {
                        if (duels.inDuel(online.getUniqueId())) {
                            plugin.messages().send(player, "training.duel-busy");
                            return;
                        }
                        plugin.menus().open(player, new DuelKitMenu(plugin, service, duels, online));
                    });
            slot++;
        }
        if (slot == 0) {
            set(22, Items.make(Material.PAPER, "&7Aucun joueur disponible",
                    List.of("&7Reviens quand d'autres joueurs sont connectés.")));
        }
        set(49, Items.make(Material.ARROW, "&7Retour"),
                player -> plugin.menus().open(player, new TrainingMenu(plugin, service)));
        set(53, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
    }
}
