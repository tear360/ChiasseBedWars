package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Detail d'une partie : joueurs, equipes, generateurs, arret et teleportation.
 */
public final class GameDetailMenu extends Menu {

    private final AdminServiceImpl service;
    private final GameHandle game;

    public GameDetailMenu(AdminServiceImpl service, GameHandle game) {
        super(service.plugin(), "&8Partie &f" + shortArena(game), 6);
        this.service = service;
        this.game = game;
    }

    private static String shortArena(GameHandle game) {
        String name = game.arenaName();
        return name == null ? "?" : (name.length() > 20 ? name.substring(0, 20) : name);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.game-detail.title", "arena", shortArena(game));
    }

    @Override
    public void build(Player viewer) {
        Map<String, Object> snapshot = Map.of();
        try {
            snapshot = game.snapshot();
        } catch (Exception exception) {
            service.error(viewer, "admin.game.snapshot", exception);
        }

        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.admin.game-detail.lore.state", "state", game.state().colored()));
        lore.add(tr(viewer, "gui.admin.game-detail.lore.arena",
                "arena", game.arenaName(), "map", game.mapName()));
        lore.add(tr(viewer, "gui.common.theme", "theme", game.theme().colored()));
        lore.add(tr(viewer, "gui.admin.game-detail.lore.mode",
                "mode", game.mode().display(), "variant", game.variant().colored()));
        lore.add(tr(viewer, game.ranked()
                ? "gui.admin.game-detail.lore.ranked" : "gui.admin.game-detail.lore.unranked"));
        lore.add(tr(viewer, "gui.admin.game-detail.lore.players",
                "players", game.playerCount(), "max", game.maxPlayers(),
                "spectators", game.spectators().size()));
        lore.add(tr(viewer, "gui.admin.game-detail.lore.alive-teams", "count", game.aliveTeams()));
        lore.add(tr(viewer, "gui.common.duration", "duration",
                TimeUtil.duration(Math.max(0,
                        (System.currentTimeMillis() - game.startedAt()) / 1000))));
        Object teams = snapshot.get("teams");
        if (teams instanceof List<?> list && !list.isEmpty()) {
            lore.add("");
            lore.add(tr(viewer, "gui.admin.game-detail.lore.teams"));
            for (int i = 0; i < Math.min(8, list.size()); i++) {
                lore.add("&8- &7" + list.get(i));
            }
        }
        lore.add("");
        lore.add(tr(viewer, "gui.admin.game-detail.lore.id", "id", game.id()));
        set(4, Items.make(Material.PAPER, tr(viewer, "gui.admin.game-detail.header",
                "arena", shortArena(game)), lore));

        set(19, Items.make(Material.ENDER_PEARL, tr(viewer, "gui.admin.game-detail.teleport.name"),
                        List.of(
                                tr(viewer, "gui.admin.game-detail.teleport.lore.1"),
                                tr(viewer, "gui.admin.game-detail.teleport.lore.2"),
                                "",
                                tr(viewer, "gui.admin.game-detail.teleport.click"))),
                (player, click) -> {
                    player.closeInventory();
                    service.teleportToGame(player, game);
                });

        set(21, Items.make(Material.PLAYER_HEAD, tr(viewer, "gui.admin.game-detail.players.name"),
                        List.of(
                                tr(viewer, "gui.admin.game-detail.players.lore.1"),
                                tr(viewer, "gui.admin.game-detail.players.lore.2"),
                                "",
                                tr(viewer, "gui.admin.game-detail.players.count", "count", game.playerCount()),
                                tr(viewer, "gui.admin.game-detail.players.click"))),
                (player, click) -> service.open(player, new PlayersListMenu(service, game, 0)));

        set(23, Items.make(Material.REDSTONE, tr(viewer, "gui.admin.game-detail.generators.name"),
                        List.of(
                                tr(viewer, "gui.admin.game-detail.generators.lore.1"),
                                tr(viewer, "gui.admin.game-detail.generators.lore.2"),
                                "",
                                tr(viewer, "gui.admin.game-detail.generators.click"))),
                (player, click) -> service.open(player, new GeneratorListMenu(service, game.arenaName(), 0)));

        set(25, Items.make(Material.TNT, tr(viewer, "gui.admin.game-detail.stop.name"),
                        List.of(
                                tr(viewer, "gui.admin.game-detail.stop.lore.1"),
                                tr(viewer, "gui.admin.game-detail.stop.lore.2"),
                                "",
                                tr(viewer, "gui.admin.game-detail.stop.warning"),
                                tr(viewer, "gui.admin.game-detail.stop.click"))),
                (player, click) -> service.open(player, new ConfirmMenu(plugin,
                        "gui.admin.confirm.stop-game",
                        new Object[]{"arena", game.arenaName(), "players", game.playerCount()},
                        () -> service.stopGame(player, game),
                        () -> service.open(player, new ActiveGamesMenu(service, 0)))));

        set(40, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(45, Items.make(Material.ARROW, tr(viewer, "gui.admin.game-detail.back")), (player, click) ->
                service.open(player, new ActiveGamesMenu(service, 0)));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    static String playerName(UUID uuid) {
        if (uuid == null) {
            return "?";
        }
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return online.getName();
        }
        try {
            if (Services.ready()) {
                String name = Services.api().profiles().get(uuid).nameOrUnknown();
                if (name != null && !name.isBlank()) {
                    return name;
                }
            }
        } catch (Exception ignored) {
            // profil indisponible
        }
        String fallback = Bukkit.getOfflinePlayer(uuid).getName();
        return fallback == null ? uuid.toString().substring(0, 8) : Text.strip(fallback);
    }
}
