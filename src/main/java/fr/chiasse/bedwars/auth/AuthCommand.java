package fr.chiasse.bedwars.auth;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * /register &lt;mot de passe&gt; &lt;confirmation&gt; et /login &lt;mot de passe&gt;.
 */
public final class AuthCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;
    private final AuthService service;

    public AuthCommand(ChiasseBedWars plugin, AuthService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        String name = command.getName().toLowerCase(java.util.Locale.ROOT);
        if (name.equals("register")) {
            if (args.length < 2) {
                plugin.messages().send(player, "auth.register.usage");
                return true;
            }
            service.register(player, args[0], args[1]);
            return true;
        }
        if (args.length < 1) {
            plugin.messages().send(player, "auth.login.usage");
            return true;
        }
        service.login(player, args[0]);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
