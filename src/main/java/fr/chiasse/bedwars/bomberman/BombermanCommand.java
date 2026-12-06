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

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BombermanModule module = module();
        if (module == null || !module.available()) {
            sender.sendMessage(fr.chiasse.bedwars.util.Text.c("&cBomberman est desactive."));
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(fr.chiasse.bedwars.util.Text.c("&cCommande reservee aux joueurs."));
                return true;
            }
            module.openMenu(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "join", "jouer", "play" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(fr.chiasse.bedwars.util.Text.c("&cCommande reservee aux joueurs."));
                    return true;
                }
                module.join(player);
            }
            case "leave", "quitter" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(fr.chiasse.bedwars.util.Text.c("&cCommande reservee aux joueurs."));
                    return true;
                }
                module.leave(player);
            }
            case "start", "forcer" -> {
                if (!sender.hasPermission("chiasse.bedwars.bomberman.admin")) {
                    sender.sendMessage(fr.chiasse.bedwars.util.Text.c("&cTu n'as pas la permission."));
                    return true;
                }
                if (!module.forceStart(sender instanceof Player player ? player : null)) {
                    sender.sendMessage(fr.chiasse.bedwars.util.Text.c(
                            "&cPas assez de joueurs dans la file."));
                } else {
                    sender.sendMessage(fr.chiasse.bedwars.util.Text.c(
                            "&aPartie Bomberman lancee."));
                }
            }
            case "status", "etat" -> {
                sender.sendMessage(fr.chiasse.bedwars.util.Text.c(
                        "&c&lBomberman &7- file : &f" + module.waiting()
                                + "&7, joueurs en partie : &f" + module.playing()));
                BombermanSession active = module.sessions().active();
                sender.sendMessage(fr.chiasse.bedwars.util.Text.c(
                        "&7Etat : &f" + (active == null ? "aucune partie" : active.state())
                                + "&7, equipes : rouge, bleu, violet, orange."));
            }
            default -> sender.sendMessage(fr.chiasse.bedwars.util.Text.c(
                    "&cBomberman &8: &f/bm join&7, &f/bm leave&7, &f/bm menu&7, "
                            + "&f/bm start&7, &f/bm status"));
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
