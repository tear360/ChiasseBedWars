package fr.chiasse.bedwars.ranks;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * /rank [info [joueur]] | list | set &lt;joueur&gt; &lt;rang&gt; | reload
 */
public final class RankCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;
    private final RankService service;

    public RankCommand(ChiasseBedWars plugin, RankService service) {
        this.plugin = plugin;
        this.service = service;
    }

    private boolean manage(CommandSender sender) {
        return sender.hasPermission("chiasse.bedwars.rank.manage")
                || sender.hasPermission("chiasse.bedwars.admin");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "list" -> list(sender);
            case "info" -> info(sender, args);
            case "set" -> set(sender, args);
            case "reload" -> reload(sender);
            case "help" -> plugin.messages().sendList(sender, "rank.usage");
            default -> plugin.messages().sendList(sender, "rank.usage");
        }
        return true;
    }

    private void list(CommandSender sender) {
        List<Rank> ranks = service.store().all();
        plugin.messages().send(sender, "rank.list-header", "count", ranks.size());
        for (Rank rank : ranks) {
            plugin.messages().send(sender, "rank.list-line",
                    "id", rank.id(),
                    "display", Text.color(rank.display()),
                    "weight", rank.weight(),
                    "permissions", rank.permissions().size(),
                    "default", rank.defaultRank() ? " &a(defaut)" : "");
        }
    }

    private void info(CommandSender sender, String[] args) {
        if (args.length > 1) {
            target(sender, args[1], true);
            return;
        }
        if (sender instanceof Player player) {
            show(sender, player.getUniqueId(), player.getName());
            return;
        }
        plugin.messages().send(sender, "rank.usage-target");
    }

    private void show(CommandSender sender, UUID id, String name) {
        Rank rank = service.rankOf(id, name);
        plugin.messages().send(sender, "rank.info",
                "player", name,
                "rank", Text.color(rank.display()),
                "id", rank.id(),
                "permissions", rank.permissions().size());
    }

    private void set(CommandSender sender, String[] args) {
        if (!manage(sender)) {
            plugin.messages().send(sender, "general.no-permission");
            return;
        }
        if (args.length < 3) {
            plugin.messages().send(sender, "rank.set-usage");
            return;
        }
        Player online = Bukkit.getPlayerExact(args[1]);
        UUID id;
        String name;
        if (online != null) {
            id = online.getUniqueId();
            name = online.getName();
        } else {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(args[1]);
            if (offline == null || (!offline.hasPlayedBefore() && !offline.isOnline())) {
                plugin.messages().send(sender, "rank.player-unknown", "player", args[1]);
                return;
            }
            id = offline.getUniqueId();
            name = offline.getName() == null ? args[1] : offline.getName();
        }
        String rankId = args[2].toLowerCase(Locale.ROOT);
        if (!service.setRank(id, name, rankId)) {
            plugin.messages().send(sender, "rank.unknown", "rank", args[2],
                    "ranks", String.join(", ", service.store().ids()));
            return;
        }
        Rank rank = service.store().byId(rankId);
        plugin.messages().send(sender, "rank.set",
                "player", name,
                "rank", rank == null ? rankId : Text.color(rank.display()));
    }

    private void reload(CommandSender sender) {
        if (!manage(sender)) {
            plugin.messages().send(sender, "general.no-permission");
            return;
        }
        service.reload();
        plugin.messages().send(sender, "rank.reloaded", "count", service.store().all().size());
    }

    private void target(CommandSender sender, String name, boolean notify) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            show(sender, online.getUniqueId(), online.getName());
            return;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        if (offline == null || !offline.hasPlayedBefore()) {
            if (notify) {
                plugin.messages().send(sender, "rank.player-unknown", "player", name);
            }
            return;
        }
        show(sender, offline.getUniqueId(), offline.getName() == null ? name : offline.getName());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("info", "list", "set", "reload")) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(sub);
                }
            }
            return out;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(player.getName());
                }
            }
            return out;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            for (String id : service.store().ids()) {
                if (id.startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    out.add(id);
                }
            }
        }
        return out;
    }
}
