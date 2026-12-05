package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * /bugreport &lt;description&gt; — enregistre un rapport consultable par les admins.
 */
public final class BugReportCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public BugReportCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BwApi api = Services.api();
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.bugreport")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (api.bugs() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        if (args.length == 0) {
            plugin.messages().sendList(sender, "bw.bug.usage");
            return true;
        }
        String message = String.join(" ", args).trim();
        String context = "monde=" + player.getWorld().getName()
                + " x=" + player.getLocation().getBlockX()
                + " y=" + player.getLocation().getBlockY()
                + " z=" + player.getLocation().getBlockZ()
                + " partie=" + api.games().byPlayer(player.getUniqueId())
                .map(handle -> handle.id() + "/" + handle.state().name())
                .orElse("aucune")
                + " tps=" + String.format("%.1f", Bukkit.getTPS()[0]);
        long start = System.nanoTime();
        BugReport report = api.bugs().submit(player.getUniqueId(), player.getName(), message, context);
        if (api.metrics() != null) {
            api.metrics().timing("bugs.submit", (System.nanoTime() - start) / 1_000_000);
        }
        if (report == null) {
            String error = api.bugs().lastError();
            player.sendMessage(Text.c("&cRapport refusé : &7" + (error == null || error.isBlank()
                    ? "vérifie la longueur du message et réessaie plus tard." : error)));
            return true;
        }
        plugin.messages().send(sender, "bw.bug.created", "id", report.id);
        player.sendMessage(Text.c("&7Un administrateur examinera ton rapport. Merci !"));
        plugin.getLogger().info("[BUG] " + player.getName() + " : " + message + " (#" + report.id + ")");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
