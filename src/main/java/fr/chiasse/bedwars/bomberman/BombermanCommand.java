package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /bomberman (alias /bm) : menu, file, sortie et administration.
 */
public final class BombermanCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public BombermanCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    private BombermanModule module() {
        return plugin.bomberman();
    }

    /** Message traduit pour l'expediteur (langue du joueur, sinon defaut). */
    private void send(CommandSender sender, String key, Object... placeholders) {
        if (sender == null) {
            return;
        }
        sender.sendMessage(fr.chiasse.bedwars.util.Text.c(plugin.messages().get(
                plugin.messages().languageOf(sender), key, placeholders)));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BombermanModule module = module();
        if (module == null || !module.available()) {
            send(sender, "bmb.disabled");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player player)) {
                send(sender, "general.player-only");
                return true;
            }
            module.openMenu(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "join", "jouer", "play" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "general.player-only");
                    return true;
                }
                module.join(player);
            }
            case "leave", "quitter" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "general.player-only");
                    return true;
                }
                module.leave(player);
            }
            case "start", "forcer" -> {
                if (!sender.hasPermission("chiasse.bedwars.bomberman.admin")) {
                    send(sender, "general.no-permission");
                    return true;
                }
                if (!module.forceStart(sender instanceof Player player ? player : null)) {
                    send(sender, "bmb.queue.not-enough", "current", module.waiting(),
                            "minimum", module.config() == null ? 2 : module.config().minPlayers());
                } else {
                    send(sender, "bmb.cmd.started");
                }
            }
            case "status", "etat" -> {
                send(sender, "bmb.cmd.status", "queue", module.waiting(),
                        "playing", module.playing());
                BombermanSession active = module.sessions().active();
                send(sender, "bmb.cmd.status-state",
                        "state", active == null ? "-" : active.state());
            }
            default -> send(sender, "bmb.cmd.help");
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
