package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * /cosmetics
 */
public final class CosmeticsCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public CosmeticsCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BwApi api = Services.api();
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.cosmetics")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (api.cosmetics() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        api.cosmetics().openMenu(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
