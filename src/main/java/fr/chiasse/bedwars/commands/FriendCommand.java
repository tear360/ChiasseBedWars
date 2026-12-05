package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * /friend add|remove|list|accept|deny
 */
public final class FriendCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public FriendCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (plugin.socialModule() == null || !plugin.modules().isStarted("social")) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.friend")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (args.length == 0) {
            plugin.socialModule().service().openMenu(player);
            return true;
        }
        if (!plugin.socialModule().service().handleCommand(player, args)) {
            plugin.messages().sendList(sender, "bw.friend.help");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("add", "remove", "list", "accept", "deny", "menu")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }
        if (args.length == 2 && List.of("add", "remove").contains(args[0].toLowerCase())) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    completions.add(online.getName());
                }
            }
        }
        return completions;
    }
}
