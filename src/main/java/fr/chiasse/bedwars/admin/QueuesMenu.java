package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Supervision des files d'attente.
 */
public final class QueuesMenu extends Menu {

    private final AdminServiceImpl service;

    public QueuesMenu(AdminServiceImpl service) {
        super(service.plugin(), "&8Files d'attente", 5);
        this.service = service;
    }

    @Override
    public void build(Player viewer) {
        int total = 0;
        int slot = 10;
        for (GameModeType mode : GameModeType.values()) {
            for (GameVariant variant : new GameVariant[]{GameVariant.NORMAL, GameVariant.RATED}) {
                int count = safeSize(mode, variant);
                total += count;
                List<String> lore = new ArrayList<>();
                lore.add("&7File : &f" + mode.display() + " &7/ " + variant.colored());
                lore.add("&7Joueurs en attente : &f" + count);
                lore.add("&7Taille d'equipe : &f" + mode.teamSize() + " &7| Equipes : &f" + mode.teams());
                lore.add("&7Capacite : &f" + mode.maxPlayers());
                set(slot++, Items.make(variant == GameVariant.RATED ? Material.GOLD_INGOT : mode.icon(),
                        "&e" + mode.display() + " &7- " + variant.display(), lore));
            }
        }

        set(4, Items.make(Material.HOPPER, "&eFiles d'attente",
                "&7Joueurs en attente au total : &f" + total,
                "&7Parties actives : &f" + service.activeGames(),
                "&7Joueurs connectes : &f" + org.bukkit.Bukkit.getOnlinePlayers().size()));

        set(31, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(39, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        set(41, Items.make(Material.ARROW, "&7Retour"), (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private int safeSize(GameModeType mode, GameVariant variant) {
        try {
            return service.queues() == null ? 0 : service.queues().size(mode, variant);
        } catch (Exception exception) {
            return 0;
        }
    }
}
