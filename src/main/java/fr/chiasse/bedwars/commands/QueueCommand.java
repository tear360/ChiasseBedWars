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
import java.util.Locale;

/**
 * /queue [leave] — ouvre les files d'attente ou quitte la file courante.
 * Raccourci pratique quand le joueur a fermé le menu.
 */
public final class QueueCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public QueueCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        BwApi api = Services.ready() ? Services.api() : null;
        if (api == null || api.queues() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        String action = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "leave", "quitter", "quit" -> api.queues().leave(player);
            case "menu", "join", "rejoindre" -> api.queues().openMenu(player);
            default -> plugin.messages().send(sender, "queue.usage");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String input = args[0].toLowerCase(Locale.ROOT);
        return List.of("leave", "menu").stream()
                .filter(option -> option.startsWith(input))
                .toList();
    }
}
