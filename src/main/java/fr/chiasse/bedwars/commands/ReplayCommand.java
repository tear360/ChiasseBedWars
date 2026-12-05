package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.model.ReplayMeta;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /replay [list|play <id>|stop]
 */
public final class ReplayCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public ReplayCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BwApi api = Services.api();
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.replay")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (api.replays() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        if (args.length == 0) {
            api.replays().openMenu(player);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list", "liste" -> {
                List<ReplayMeta> replays = api.replays().listFor(player.getUniqueId(), "all", 10);
                if (replays.isEmpty()) {
                    plugin.messages().send(sender, "bw.replay.none");
                    return true;
                }
                player.sendMessage(Text.c("&8&m------&r &bTes replays &8&m------"));
                for (ReplayMeta meta : replays) {
                    player.sendMessage(Text.c("&8- &f" + meta.id + " &7" + meta.theme + " &8| &7"
                            + fr.chiasse.bedwars.model.GameModeType.parse(meta.mode).display() + " &8| &7" + fr.chiasse.bedwars.util.TimeUtil.duration(meta.durationSeconds())
                            + (meta.corrupted ? " &c(corrompu)" : "")));
                }
            }
            case "play", "voir" -> {
                if (args.length < 2) {
                    return true;
                }
                if (!api.replays().play(player, args[1])) {
                    plugin.messages().send(sender, "bw.replay.unavailable", "replay", args[1]);
                }
            }
            case "stop", "quitter" -> api.replays().stop(player);
            default -> api.replays().openMenu(player);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("list", "play", "stop")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
        }
        return completions;
    }
}
