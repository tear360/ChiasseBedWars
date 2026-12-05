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
    public void build(Player viewer) {
        Map<String, Object> snapshot = Map.of();
        try {
            snapshot = game.snapshot();
        } catch (Exception exception) {
            service.error(viewer, "admin.game.snapshot", exception);
        }

        List<String> lore = new ArrayList<>();
        lore.add("&7Etat : " + game.state().colored());
        lore.add("&7Arène : &f" + game.arenaName() + " &7| Map : &f" + game.mapName());
        lore.add("&7Theme : " + game.theme().colored());
        lore.add("&7Mode : &f" + game.mode().display() + " &7| Variante : " + game.variant().colored());
        lore.add("&7Classee : " + (game.ranked() ? "&aoui" : "&7non"));
        lore.add("&7Joueurs : &f" + game.playerCount() + "&7/&f" + game.maxPlayers()
                + " &7| Spectateurs : &f" + game.spectators().size());
        lore.add("&7Equipes vivantes : &f" + game.aliveTeams());
        lore.add("&7Duree : &f" + TimeUtil.duration(Math.max(0,
                (System.currentTimeMillis() - game.startedAt()) / 1000)));
        Object teams = snapshot.get("teams");
        if (teams instanceof List<?> list && !list.isEmpty()) {
            lore.add("");
            lore.add("&7Equipes :");
            for (int i = 0; i < Math.min(8, list.size()); i++) {
                lore.add("&8- &7" + list.get(i));
            }
        }
        lore.add("");
        lore.add("&8ID : " + game.id());
        set(4, Items.make(Material.PAPER, "&ePartie &f" + shortArena(game), lore));

        set(19, Items.make(Material.ENDER_PEARL, "&aTeleporter l'administrateur",
                        "&7Te teleporte en spectateur",
                        "&7sur cette partie.",
                        "",
                        "&eClique pour te teleporter"),
                (player, click) -> {
                    player.closeInventory();
                    service.teleportToGame(player, game);
                });

        set(21, Items.make(Material.PLAYER_HEAD, "&eJoueurs de la partie",
                        "&7Voir les joueurs et te teleporter",
                        "&7vers l'un d'eux.",
                        "",
                        "&f" + game.playerCount() + " &7joueur(s)",
                        "&eClique pour ouvrir"),
                (player, click) -> service.open(player, new PlayersListMenu(service, game, 0)));

        set(23, Items.make(Material.REDSTONE, "&6Inspecter les generateurs",
                        "&7Voir les generateurs de la map",
                        "&7et s'y teleporter.",
                        "",
                        "&eClique pour ouvrir"),
                (player, click) -> service.open(player, new GeneratorListMenu(service, game.arenaName(), 0)));

        set(25, Items.make(Material.TNT, "&cArreter la partie",
                        "&7Arrete immediatement la partie.",
                        "&7Les joueurs sont renvoyes au lobby.",
                        "",
                        "&cAction irreversible",
                        "&eClique pour demander confirmation"),
                (player, click) -> service.open(player, new ConfirmMenu(plugin,
                        "Arreter la partie " + game.arenaName() + " (" + game.playerCount() + " joueurs).",
                        () -> service.stopGame(player, game),
                        () -> service.open(player, new ActiveGamesMenu(service, 0)))));

        set(40, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(45, Items.make(Material.ARROW, "&7Retour aux parties"), (player, click) ->
                service.open(player, new ActiveGamesMenu(service, 0)));
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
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
