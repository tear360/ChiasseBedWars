package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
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
 * /stats [joueur]
 */
public final class StatsCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public StatsCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BwApi api = Services.api();
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (api.stats() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        PlayerProfile target = args.length > 0
                ? plugin.profiles().get(Bukkit.getOfflinePlayer(args[0]).getUniqueId(), args[0])
                : plugin.profiles().get(player.getUniqueId(), player.getName());
        api.stats().openMenu(player, target);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                    completions.add(online.getName());
                }
            }
        }
        return completions;
    }
}
