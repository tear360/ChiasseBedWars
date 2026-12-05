package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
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
 * /train [bridge|parkour|pvp|bed|duel|records|challenge|accept|deny]
 */
public final class TrainCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public TrainCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BwApi api = Services.api();
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.train")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (api.training() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        if (args.length == 0) {
            api.training().openMenu(player);
            return true;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "records", "record" -> {
                Map<String, Long> records = api.training().records(player.getUniqueId());
                player.sendMessage(fr.chiasse.bedwars.util.Text.c("&8&m------&r &bTes records &8&m------"));
                if (records.isEmpty()) {
                    player.sendMessage(fr.chiasse.bedwars.util.Text.c("&7Aucun record pour le moment."));
                    return true;
                }
                records.forEach((course, value) -> player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                        "&8- &f" + course + " &7: &a" + (value > 1000 ? TimeUtil.duration(value / 1000) : value))));
            }
            case "challenge" -> {
                if (args.length < 2) {
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    plugin.messages().send(sender, "general.unknown-player", "player", args[1]);
                    return true;
                }
                if (plugin.trainingModule() != null) {
                    plugin.trainingModule().impl().duels().request(player, target);
                }
            }
            case "accept" -> {
                if (plugin.trainingModule() != null) {
                    plugin.trainingModule().impl().duels().accept(player);
                }
            }
            case "deny" -> {
                if (plugin.trainingModule() != null) {
                    plugin.trainingModule().impl().duels().deny(player);
                }
            }
            case "leave", "quitter" -> api.training().leave(player.getUniqueId());
            default -> api.training().startSession(player, action);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("bridge", "parkour", "pvp", "bed", "duel", "records", "challenge", "accept", "deny", "leave")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("challenge")) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    completions.add(online.getName());
                }
            }
        }
        return completions;
    }
}
