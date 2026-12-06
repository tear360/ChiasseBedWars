package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.i18n.LanguageMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /language [code] — ouvre le menu des langues pour un joueur, change
 * directement la langue avec un code, ou définit la langue du serveur depuis la
 * console. Le choix d'un joueur est enregistré dans son profil.
 */
public final class LanguageCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public LanguageCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("chiasse.bedwars.language")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (args.length == 0) {
            if (sender instanceof Player player) {
                plugin.menus().open(player, new LanguageMenu(plugin));
            } else {
                plugin.messages().sendList(sender, "language.help");
            }
            return true;
        }
        Language language = Language.parse(args[0], null);
        if (language == null) {
            plugin.messages().send(sender, "language.unknown", "code", args[0]);
            return true;
        }
        if (sender instanceof Player player) {
            plugin.messages().setLanguage(player, language);
            return true;
        }
        if (plugin.messages().setDefaultLanguage(language)) {
            plugin.messages().send(sender, "language.set-server", "language", language.display());
        } else {
            plugin.messages().send(sender, "general.error");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String input = args[0].toLowerCase(Locale.ROOT);
        List<String> codes = new ArrayList<>();
        for (String code : Language.codes()) {
            if (code.startsWith(input)) {
                codes.add(code);
            }
        }
        return codes;
    }
}
