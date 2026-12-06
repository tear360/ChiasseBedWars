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
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.private.title");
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
            lore.add(tr(viewer, "gui.admin.private.lore.state", "state", game.state().colored()));
            lore.add(tr(viewer, "gui.common.mode", "mode", game.mode().display()));
            lore.add(tr(viewer, "gui.admin.private.lore.players",
                    "current", game.playerCount(), "max", game.maxPlayers()));
            lore.add(tr(viewer, "gui.common.duration", "duration", TimeUtil.duration(Math.max(0,
                    (System.currentTimeMillis() - game.startedAt()) / 1000))));
            lore.add("");
            lore.add(tr(viewer, "gui.admin.private.lore.left-click"));
            lore.add(tr(viewer, "gui.admin.private.lore.right-click"));
            set(i, Items.make(Material.IRON_DOOR, "&d" + game.arenaName(), lore),
                    (player, click) -> {
                        if (click.isRightClick()) {
                            service.open(player, new ConfirmMenu(plugin,
                                    tr(player, "gui.admin.private.confirm", "arena", game.arenaName()),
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
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    tr(viewer, "gui.admin.private.empty.name"),
                    tr(viewer, "gui.admin.private.empty.lore1"),
                    tr(viewer, "gui.admin.private.empty.lore2")));
        }

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous")), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.next")), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(48, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(50, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
