package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Parties privees actives, avec arret possible.
 */
public final class PrivateGamesMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final AdminServiceImpl service;
    private int page;

    public PrivateGamesMenu(AdminServiceImpl service, int page) {
        super(service.plugin(), "&8Parties privees", 6);
        this.service = service;
        this.page = Math.max(0, page);
    }

    @Override
    public void build(Player viewer) {
        List<GameHandle> games = new ArrayList<>();
        try {
            if (service.games() != null) {
                for (GameHandle game : service.games().active()) {
                    if (game.variant() == GameVariant.PRIVATE) {
                        games.add(game);
                    }
                }
            }
        } catch (Exception exception) {
            service.error(viewer, "admin.private.list", exception);
        }

        int maxPage = Math.max(0, (games.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < games.size(); i++) {
            GameHandle game = games.get(start + i);
            List<String> lore = new ArrayList<>();
            lore.add("&7Etat : " + game.state().colored());
            lore.add("&7Mode : &f" + game.mode().display());
            lore.add("&7Joueurs : &f" + game.playerCount() + "&7/&f" + game.maxPlayers());
            lore.add("&7Duree : &f" + TimeUtil.duration(Math.max(0,
                    (System.currentTimeMillis() - game.startedAt()) / 1000)));
            lore.add("");
            lore.add("&eClic gauche : superviser");
            lore.add("&cClic droit : arreter (confirmation)");
            set(i, Items.make(Material.IRON_DOOR, "&d" + game.arenaName(), lore),
                    (player, click) -> {
                        if (click.isRightClick()) {
                            service.open(player, new ConfirmMenu(plugin,
                                    "Arreter la partie privee " + game.arenaName() + ".",
                                    () -> {
                                        service.stopGame(player, game);
                                        service.open(player, new PrivateGamesMenu(service, page));
                                    },
                                    () -> service.open(player, new PrivateGamesMenu(service, page))));
                        } else {
                            service.open(player, new GameDetailMenu(service, game));
                        }
                    });
        }

        if (games.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Aucune partie privee active",
                    "&7Les parties privees creees par les joueurs",
                    "&7apparaitront ici."));
        }

        set(45, Items.make(Material.ARROW, "&ePage precedente"), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.ARROW, "&ePage suivante"), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(48, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(50, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, "&7Retour"), (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
