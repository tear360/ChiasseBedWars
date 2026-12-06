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
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.active-games.title");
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
            lore.add(tr(viewer, "gui.admin.active-games.lore.state", "state", game.state().colored()));
            lore.add(tr(viewer, "gui.admin.active-games.lore.mode",
                    "mode", game.mode().display(), "variant", game.variant().display()));
            lore.add(tr(viewer, "gui.common.theme", "theme", game.theme().colored()));
            lore.add(tr(viewer, "gui.admin.active-games.lore.players",
                    "players", game.playerCount(), "max", game.maxPlayers(),
                    "alive", game.aliveTeams()));
            lore.add(tr(viewer, "gui.common.duration", "duration",
                    TimeUtil.duration(Math.max(0,
                            (System.currentTimeMillis() - game.startedAt()) / 1000))));
            lore.add("");
            lore.add(tr(viewer, "gui.admin.active-games.lore.click"));
            set(i, Items.make(game.mode().icon(), tr(viewer, "gui.admin.active-games.entry",
                            "arena", game.arenaName(), "id", shortId(game.id())), lore),
                    (player, click) -> service.open(player, new GameDetailMenu(service, game)));
        }

        if (games.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    tr(viewer, "gui.admin.active-games.empty.name"),
                    List.of(
                            tr(viewer, "gui.admin.active-games.empty.lore.1"),
                            tr(viewer, "gui.admin.active-games.empty.lore.2"))));
        }

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous"),
                tr(viewer, "gui.common.page", "page", page + 1, "pages", maxPage + 1)),
                (player, click) -> {
                    if (page > 0) {
                        page--;
                        refresh(player);
                    }
                });
        set(49, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(50, Items.make(Material.ARROW, tr(viewer, "gui.common.next")), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(48, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    static String shortId(String id) {
        if (id == null) {
            return "?";
        }
        return id.length() <= 8 ? id : id.substring(0, 8);
    }
}
