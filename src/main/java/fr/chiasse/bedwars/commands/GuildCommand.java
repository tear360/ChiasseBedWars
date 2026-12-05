package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * /guild create|invite|accept|leave|kick|info|top...
 */
public final class GuildCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public GuildCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (plugin.guildModule() == null || !plugin.modules().isStarted("guilds")) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.guild")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (!plugin.guildModule().service().handleCommand(player, args)) {
            plugin.messages().sendList(sender, "bw.guild.help");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("create", "invite", "accept", "deny", "leave", "kick", "info", "top",
                    "promote", "demote", "disband", "chat")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }
        if (args.length == 2 && List.of("invite", "kick", "promote", "demote").contains(args[0].toLowerCase())) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    completions.add(online.getName());
                }
            }
        }
        return completions;
    }
}
