package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.PartyView;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * /party invite|accept|deny|leave|kick|list|disband|transfer|tp|chat
 */
public final class PartyCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;

    public PartyCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.player-only");
            return true;
        }
        BwApi api = Services.api();
        if (api.parties() == null) {
            plugin.messages().send(sender, "general.disabled");
            return true;
        }
        if (!player.hasPermission("chiasse.bedwars.party")) {
            plugin.messages().send(sender, "general.no-permission");
            return true;
        }
        if (args.length == 0) {
            handle(api, player, "list");
            return true;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "invite", "inviter" -> {
                if (args.length < 2) {
                    plugin.messages().send(sender, "bw.party.usage-invite");
                    return true;
                }
                Player target = target(args, 1);
                if (target == null) {
                    plugin.messages().send(sender, "general.unknown-player", "player", args[1]);
                    return true;
                }
                api.parties().invite(player, target);
            }
            case "accept", "accepter" -> api.parties().accept(player);
            case "deny", "refuse" -> api.parties().deny(player);
            case "leave", "quitter" -> api.parties().leave(player.getUniqueId());
            case "kick", "exclure" -> {
                Player target = target(args, 1);
                if (target == null) {
                    plugin.messages().send(sender, "bw.party.usage-kick");
                    return true;
                }
                api.parties().kick(player, target.getUniqueId());
            }
            case "disband", "dissoudre" -> api.parties().disband(player.getUniqueId());
            case "transfer", "chef" -> {
                Player target = target(args, 1);
                if (target == null) {
                    plugin.messages().send(sender, "general.unknown-player", "player", args[1]);
                    return true;
                }
                api.parties().transfer(player, target.getUniqueId());
            }
            case "tp", "teleport" -> api.parties().teleportToParty(player);
            case "chat", "c" -> {
                if (args.length < 2) {
                    return true;
                }
                api.parties().chat(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
            }
            case "list", "liste" -> handle(api, player, "list");
            default -> plugin.messages().sendList(sender, "bw.party.help");
        }
        return true;
    }

    private void handle(BwApi api, Player player, String action) {
        Optional<? extends PartyView> party = api.parties().partyOf(player.getUniqueId());
        if (party.isEmpty()) {
            plugin.messages().send(player, "lobby.party-none");
            return;
        }
        player.sendMessage(Text.c("&8&m------&r &dParty &7(" + party.get().size() + ") &8&m------"));
        for (UUID member : party.get().members()) {
            Player online = Bukkit.getPlayer(member);
            String name = online != null ? online.getName() : String.valueOf(Bukkit.getOfflinePlayer(member).getName());
            String crown = member.equals(party.get().leader()) ? " &6[chef]" : "";
            String status = online == null ? " &8(hors ligne)" : " &a(en ligne)";
            player.sendMessage(Text.c("&8- &f" + name + crown + status));
        }
    }

    private Player target(String[] args, int index) {
        if (args.length <= index) {
            return null;
        }
        return Bukkit.getPlayerExact(args[index]);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("invite", "accept", "deny", "leave", "kick", "disband", "transfer", "tp", "chat", "list")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }
        if (args.length == 2) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    completions.add(online.getName());
                }
            }
        }
        return completions;
    }
}
