package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /start : demarre immediatement la salle d'attente du mode ou se trouve le
 * joueur, sans attendre le compte a rebours. Reserve aux rangs VIP et
 * administrateur (ou a la permission chiasse.bedwars.start).
 */
public final class StartCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public StartCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    private String text(CommandSender sender, String key, Object... placeholders) {
        return plugin.messages().get(plugin.messages().languageOf(sender), key, placeholders);
    }

    private void send(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(fr.chiasse.bedwars.util.Text.c(text(sender, key, placeholders)));
    }

    private boolean allowed(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        if (player.hasPermission("chiasse.bedwars.start")
                || player.hasPermission("chiasse.bedwars.rank.vip")
                || player.hasPermission("chiasse.bedwars.rank.admin")) {
            return true;
        }
        var ranks = plugin.ranks();
        if (ranks != null && ranks.service() != null) {
            String id = ranks.service().rankOf(player).id();
            if (id != null) {
                String lower = id.toLowerCase(Locale.ROOT);
                return lower.equals("vip") || lower.equals("admin")
                        || lower.equals("mvp") || lower.equals("media");
            }
        }
        return false;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!allowed(sender)) {
            send(sender, "start.no-perm");
            return true;
        }
        String wanted = args.length == 0 ? null : args[0].toLowerCase(Locale.ROOT);
        Player player = sender instanceof Player online ? online : null;

        if (wanted == null) {
            if (player == null) {
                send(sender, "start.only-player");
                return true;
            }
            if (plugin.blockSumo() != null && plugin.blockSumo().inQueue(player)) {
                startBlockSumo(sender, plugin.blockSumo());
                return true;
            }
            if (plugin.bomberman() != null && plugin.bomberman().inQueue(player)) {
                startBomberman(sender, plugin.bomberman());
                return true;
            }
            if (plugin.blockSumo() != null && plugin.blockSumo().inGame(player)
                    || plugin.bomberman() != null && plugin.bomberman().inGame(player)) {
                send(sender, "start.already");
            } else {
                send(sender, "start.no-game");
            }
            return true;
        }

        switch (wanted) {
            case "blocksumo", "bsumo", "sumo" -> {
                if (plugin.blockSumo() == null || !plugin.blockSumo().available()) {
                    send(sender, "bsumo.cmd.disabled");
                    return true;
                }
                if (player != null && !plugin.blockSumo().inQueue(player)) {
                    send(sender, "start.no-game");
                    return true;
                }
                startBlockSumo(sender, plugin.blockSumo());
            }
            case "bomberman", "bm", "bomb" -> {
                if (plugin.bomberman() == null || !plugin.bomberman().available()) {
                    send(sender, "bmb.cmd.disabled");
                    return true;
                }
                if (player != null && !plugin.bomberman().inQueue(player)) {
                    send(sender, "start.no-game");
                    return true;
                }
                startBomberman(sender, plugin.bomberman());
            }
            default -> send(sender, "start.usage");
        }
        return true;
    }

    private void startBlockSumo(CommandSender sender, fr.chiasse.bedwars.blocksumo.BlockSumoModule module) {
        Player player = sender instanceof Player online ? online : null;
        if (module.forceStart(player)) {
            send(sender, "start.started", "mode", "BlockSumo");
        } else if (player == null) {
            send(sender, "start.not-enough", "mode", "BlockSumo");
        }
    }

    private void startBomberman(CommandSender sender, fr.chiasse.bedwars.bomberman.BombermanModule module) {
        Player player = sender instanceof Player online ? online : null;
        if (module.forceStart(player)) {
            send(sender, "start.started", "mode", "Bomberman");
        } else if (player == null) {
            send(sender, "start.not-enough", "mode", "Bomberman");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String input = args[0].toLowerCase(Locale.ROOT);
        return List.of("blocksumo", "bomberman").stream()
                .filter(option -> option.startsWith(input))
                .toList();
    }
}
