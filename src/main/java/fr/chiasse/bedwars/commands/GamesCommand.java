package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.gamemode.GameMode;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Commande de la plateforme, independante d'un mode : selection, file,
 * sortie et liste des mini-jeux disponibles.
 */
public final class GamesCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("menu", "list", "join", "leave");

    private final ChiasseBedWars plugin;

    public GamesCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("games.usage",
                        "&e/games &7- choisir un mini-jeu, &e/games join <mode>&7, &e/games leave"),
                Map.entry("games.list-header", "&8» &6Mini-jeux &7({count})"),
                Map.entry("games.list-line",
                        "&8- &e{display} &7({id}) &8- &f{playing} en jeu&7, &f{waiting} en file"),
                Map.entry("games.unknown",
                        "&cMini-jeu inconnu : &f{mode}&7. Disponibles : &f{modes}&7."),
                Map.entry("games.unavailable", "&cCe mini-jeu est desactive."),
                Map.entry("games.none", "&7Tu n'es ni en file ni en partie."),
                Map.entry("games.console", "&7Mini-jeux : &f{modes}")
        ));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu", "open", "play" -> {
                if (sender instanceof Player player) {
                    plugin.gamemodes().openSelector(player);
                } else {
                    list(sender);
                }
            }
            case "list" -> list(sender);
            case "join" -> join(sender, args);
            case "leave" -> leave(sender);
            default -> plugin.messages().send(sender, "games.usage");
        }
        return true;
    }

    private void list(CommandSender sender) {
        List<GameMode> modes = new ArrayList<>(plugin.gamemodes().modes());
        if (modes.isEmpty()) {
            plugin.messages().send(sender, "games.console", "modes", "-");
            return;
        }
        plugin.messages().send(sender, "games.list-header", "count", modes.size());
        for (GameMode mode : modes) {
            plugin.messages().send(sender, "games.list-line",
                    "display", mode.display(),
                    "id", mode.id(),
                    "playing", mode.playing(),
                    "waiting", mode.waiting());
        }
    }

    private void join(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(sender, "games.usage");
            return;
        }
        GameMode mode = plugin.gamemodes().find(args[1]).orElse(null);
        if (mode == null) {
            plugin.messages().send(sender, "games.unknown",
                    "mode", args[1], "modes", String.join(", ", ids()));
            return;
        }
        if (!mode.available()) {
            plugin.messages().send(sender, "games.unavailable");
            return;
        }
        mode.quickJoin(player);
    }

    private void leave(CommandSender sender) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        boolean left = false;
        BwApi api = Services.ready() ? Services.api() : null;
        if (api != null) {
            if (api.queues() != null && api.queues().inQueue(player.getUniqueId())) {
                api.queues().leave(player);
                left = true;
            }
            if (api.games() != null && api.games().byPlayer(player.getUniqueId()).isPresent()) {
                api.games().leave(player.getUniqueId());
                left = true;
            }
        }
        if (plugin.sheepWars() != null
                && (plugin.sheepWars().inQueue(player) || plugin.sheepWars().inGame(player))) {
            plugin.sheepWars().leave(player);
            left = true;
        }
        if (!left) {
            plugin.messages().send(sender, "games.none");
        }
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.messages().send(sender, "general.player-only");
        return null;
    }

    private List<String> ids() {
        return plugin.gamemodes().modes().stream().map(GameMode::id).toList();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> out = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(sub);
                }
            }
            return out;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("join")) {
            List<String> out = new ArrayList<>();
            for (String id : ids()) {
                if (id.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(id);
                }
            }
            return out;
        }
        return List.of();
    }
}
