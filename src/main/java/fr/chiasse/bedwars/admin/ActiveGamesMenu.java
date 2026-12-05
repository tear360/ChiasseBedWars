package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Supervision des parties actives.
 */
public final class ActiveGamesMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final AdminServiceImpl service;
    private int page;

    public ActiveGamesMenu(AdminServiceImpl service, int page) {
        super(service.plugin(), "&8Parties actives", 6);
        this.service = service;
        this.page = Math.max(0, page);
    }

    @Override
    public void build(Player viewer) {
        List<GameHandle> games = new ArrayList<>();
        try {
            if (service.games() != null) {
                games.addAll(service.games().active());
            }
        } catch (Exception exception) {
            service.error(viewer, "admin.games.list", exception);
        }
        games.sort(Comparator.comparingLong(GameHandle::startedAt).reversed());

        int maxPage = Math.max(0, (games.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < games.size(); i++) {
            GameHandle game = games.get(start + i);
            List<String> lore = new ArrayList<>();
            lore.add("&7Etat : " + game.state().colored());
            lore.add("&7Mode : &f" + game.mode().display() + " &7| Variante : &f" + game.variant().display());
            lore.add("&7Theme : " + game.theme().colored());
            lore.add("&7Joueurs : &f" + game.playerCount() + "&7/&f" + game.maxPlayers()
                    + " &7| Equipes vivantes : &f" + game.aliveTeams());
            lore.add("&7Duree : &f" + TimeUtil.duration(Math.max(0,
                    (System.currentTimeMillis() - game.startedAt()) / 1000)));
            lore.add("");
            lore.add("&eClique pour superviser");
            set(i, Items.make(game.mode().icon(),
                            "&e" + game.arenaName() + " &8#" + shortId(game.id()), lore),
                    (player, click) -> service.open(player, new GameDetailMenu(service, game)));
        }

        if (games.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Aucune partie active",
                    "&7Les parties apparaitront ici des qu'une",
                    "&7file d'attente lancera une map."));
        }

        set(45, Items.make(Material.ARROW, "&ePage precedente",
                "&7Page &f" + (page + 1) + "&7/&f" + (maxPage + 1)), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(50, Items.make(Material.ARROW, "&ePage suivante"), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(48, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, "&7Retour"), (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    static String shortId(String id) {
        if (id == null) {
            return "?";
        }
        return id.length() <= 8 ? id : id.substring(0, 8);
    }
}
