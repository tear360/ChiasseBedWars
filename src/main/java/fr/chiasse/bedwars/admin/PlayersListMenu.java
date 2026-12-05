package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Liste paginee des joueurs d'une partie.
 */
public final class PlayersListMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final AdminServiceImpl service;
    private final GameHandle game;
    private int page;

    public PlayersListMenu(AdminServiceImpl service, GameHandle game, int page) {
        super(service.plugin(), "&8Joueurs - " + game.arenaName(), 6);
        this.service = service;
        this.game = game;
        this.page = Math.max(0, page);
    }

    @Override
    public void build(Player viewer) {
        List<UUID> players = new ArrayList<>(game.players());
        List<UUID> spectators = new ArrayList<>(game.spectators());
        players.addAll(spectators);

        int maxPage = Math.max(0, (players.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < players.size(); i++) {
            UUID uuid = players.get(start + i);
            boolean spectator = game.isSpectator(uuid);
            List<String> lore = new ArrayList<>();
            lore.add("&7Statut : " + (spectator ? "&7spectateur" : "&aen jeu"));
            Player online = Bukkit.getPlayer(uuid);
            lore.add("&7En ligne : " + (online != null ? "&aoui" : "&cnon"));
            lore.add("");
            lore.add("&eClique pour te teleporter vers ce joueur");
            set(i, Items.head(uuid, "&f" + GameDetailMenu.playerName(uuid), lore),
                    (player, click) -> {
                        Player target = Bukkit.getPlayer(uuid);
                        if (target == null) {
                            plugin.messages().send(player, "admin.player-offline",
                                    "player", GameDetailMenu.playerName(uuid));
                            return;
                        }
                        player.closeInventory();
                        player.teleport(target.getLocation());
                        plugin.messages().send(player, "admin.world-teleport", "world", target.getWorld().getName());
                    });
        }

        if (players.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Aucun joueur"));
        }

        set(45, Items.make(Material.ARROW, "&ePage precedente"), (player, click) -> {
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
        set(48, Items.make(Material.ARROW, "&7Retour a la partie"), (player, click) ->
                service.open(player, new GameDetailMenu(service, game)));
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
