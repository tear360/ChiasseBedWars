package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /blocksumo (alias /bsumo, /sumo) : menu, file, sortie et administration.
 */
public final class BlockSumoCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public BlockSumoCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    private BlockSumoModule module() {
        return plugin.blockSumo();
    }

    private String text(CommandSender sender, String key, Object... placeholders) {
        return plugin.messages().get(plugin.messages().languageOf(sender), key, placeholders);
    }

    private void send(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(fr.chiasse.bedwars.util.Text.c(text(sender, key, placeholders)));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BlockSumoModule module = module();
        if (module == null || !module.available()) {
            send(sender, "bsumo.cmd.disabled");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player player)) {
                send(sender, "bsumo.cmd.only-player");
                return true;
            }
            module.openMenu(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "join", "jouer", "play" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "bsumo.cmd.only-player");
                    return true;
                }
                module.join(player);
            }
            case "leave", "quitter" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "bsumo.cmd.only-player");
                    return true;
                }
                module.leave(player);
            }
            case "start", "forcer" -> {
                if (!sender.hasPermission("chiasse.bedwars.blocksumo.admin")) {
                    send(sender, "bsumo.cmd.no-perm");
                    return true;
                }
                if (module.forceStart(sender instanceof Player player ? player : null)) {
                    send(sender, "bsumo.cmd.started");
                }
            }
            case "status", "etat" -> send(sender, "bsumo.cmd.status",
                    "queue", module.waiting(), "playing", module.playing());
            default -> send(sender, "bsumo.cmd.help");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("menu", "join", "leave", "start", "status").stream()
                    .filter(option -> option.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
