package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.i18n.LanguageMenu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.MapTemplate;
import fr.chiasse.bedwars.model.RatedTier;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Commande principale /bw.
 */
public final class BwCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "help", "join", "leave", "vote", "stats", "top", "challenges", "cosmetics",
            "friends", "party", "guild", "replay", "train", "private", "preset", "season",
            "status", "debug", "admin", "bugs", "arena", "map", "spectate", "version", "shop",
            "language", "lang");

    private static final List<String> THEMES = List.of(
            "medieval", "futuriste", "nature", "volcanique", "celeste",
            "industriel", "desertique", "aquatique", "spatial");

    private final ChiasseBedWars plugin;

    public BwCommand(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        BwApi api = Services.api();
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> help(sender);
            case "version" -> sender.sendMessage(Text.c("&7ChiasseBedWars &f"
                    + plugin.getPluginMeta().getVersion() + " &8| &7serveur &f" + Bukkit.getVersion()));
            case "join" -> join(sender, api, args);
            case "leave" -> leave(sender, api);
            case "vote" -> vote(sender, api, args);
            case "stats" -> stats(sender, api, args);
            case "top" -> top(sender, api, args);
            case "challenges" -> challenges(sender, api);
            case "cosmetics" -> cosmetics(sender, api);
            case "friends" -> friends(sender, api);
            case "party" -> party(sender, api, args);
            case "guild" -> guild(sender, args);
            case "replay" -> replay(sender, api);
            case "train" -> train(sender, api, args);
            case "private" -> privateGame(sender);
            case "preset" -> preset(sender);
            case "season" -> season(sender, api);
            case "status" -> status(sender, api);
            case "debug" -> debug(sender, api);
            case "admin" -> admin(sender, api);
            case "bugs" -> bugs(sender, api, args);
            case "arena" -> arena(sender, api, args);
            case "map" -> map(sender, api, args);
            case "spectate" -> spectate(sender, api, args);
            case "shop" -> plugin.messages().send(sender, "bw.shop.hint");
            case "language", "lang" -> language(sender, args);
            default -> plugin.messages().send(sender, "general.unknown-command");
        }
        return true;
    }

    // ---------------------------------------------------------------- joueur

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.messages().send(sender, "general.player-only");
        return null;
    }

    private void join(CommandSender sender, BwApi api, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.queues() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        if (args.length < 2) {
            api.queues().openMenu(player);
            return;
        }
        GameModeType mode = GameModeType.parse(args[1]);
        boolean rated = args.length > 2
                && (args[2].equalsIgnoreCase("rated") || args[2].equalsIgnoreCase("classe")
                || args[2].equalsIgnoreCase("ranked"));
        if (rated && !plugin.config().module("rated")) {
            plugin.messages().send(sender, "bw.rated.disabled");
            rated = false;
        }
        api.queues().join(player, mode, rated ? GameVariant.RATED : GameVariant.NORMAL, GameSettings.defaults(mode));
    }

    private void leave(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        boolean queued = api.queues() != null && api.queues().inQueue(player.getUniqueId());
        if (queued) {
            api.queues().leave(player.getUniqueId());
            plugin.messages().send(sender, "queue.left");
        }
        if (api.games() != null && api.games().byPlayer(player.getUniqueId()).isPresent()) {
            api.games().leave(player.getUniqueId());
        } else if (!queued) {
            plugin.messages().send(sender, "game.left");
        }
    }

    private void vote(CommandSender sender, BwApi api, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (player != null && !player.hasPermission("chiasse.bedwars.vote")) {
            plugin.messages().send(sender, "general.no-permission");
            return;
        }
        if (api.maps() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        if (args.length < 2) {
            if (api.queues() != null) {
                api.queues().openMenu(player);
            }
            return;
        }
        ThemeId theme = ThemeId.parse(args[1]);
        api.maps().vote(player.getUniqueId(), theme);
        plugin.messages().send(sender, "map.vote-cast", "theme", theme.colored());
        StringBuilder line = new StringBuilder("&7Votes : ");
        for (Map.Entry<ThemeId, Integer> entry : api.maps().votes().entrySet()) {
            line.append(entry.getKey().color()).append(entry.getKey().display()).append(" &8(")
                    .append(entry.getValue()).append(") &7 ");
        }
        sender.sendMessage(Text.c(line.toString()));
    }

    private void stats(CommandSender sender, BwApi api, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.stats() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        PlayerProfile target;
        if (args.length > 1) {
            target = plugin.profiles().get(Bukkit.getOfflinePlayer(args[1]).getUniqueId(), args[1]);
        } else {
            target = plugin.profiles().get(player.getUniqueId(), player.getName());
        }
        if (target == null) {
            plugin.messages().send(sender, "general.unknown-player", "player", args[1]);
            return;
        }
        api.stats().openMenu(player, target);
    }

    private void top(CommandSender sender, BwApi api, String[] args) {
        if (api.stats() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        String metric = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "wins";
        List<PlayerProfile> top = api.stats().leaderboard(metric, 10);
        sender.sendMessage(Text.c("&8&m------&r &eClassement &f" + api.stats().metricDisplay(metric) + " &8&m------"));
        if (top.isEmpty()) {
            sender.sendMessage(Text.c("&7Aucune donnée pour le moment."));
            return;
        }
        int rank = 1;
        for (PlayerProfile profile : top) {
            sender.sendMessage(Text.c("&e#" + rank + " &f" + profile.nameOrUnknown()
                    + " &7- &a" + api.stats().value(profile, metric)
                    + " &8(" + RatedTier.of(profile.rated.rating).colored() + "&8)"));
            rank++;
        }
    }

    private void challenges(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.challenges() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.challenges().openMenu(player);
    }

    private void cosmetics(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.cosmetics() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.cosmetics().openMenu(player);
    }

    private void friends(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.social() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.social().openMenu(player);
    }

    private void party(CommandSender sender, BwApi api, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (args.length < 2) {
            plugin.messages().sendList(sender, "bw.party.help");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (api.parties() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        switch (action) {
            case "invite" -> {
                Player target = named(args, 2);
                if (target == null) {
                    plugin.messages().send(sender, "bw.party.usage-invite");
                    return;
                }
                api.parties().invite(player, target);
            }
            case "accept", "join" -> api.parties().accept(player);
            case "deny", "refuse" -> api.parties().deny(player);
            case "leave", "quitter" -> api.parties().leave(player.getUniqueId());
            case "list", "liste" -> {
                Optional<? extends fr.chiasse.bedwars.api.PartyView> party = api.parties().partyOf(player.getUniqueId());
                if (party.isEmpty()) {
                    plugin.messages().send(sender, "lobby.party-none");
                    return;
                }
                sender.sendMessage(Text.c("&dParty &7(" + party.get().size() + ") :"));
                for (java.util.UUID member : party.get().members()) {
                    Player online = Bukkit.getPlayer(member);
                    String name = online != null ? online.getName() : Bukkit.getOfflinePlayer(member).getName();
                    sender.sendMessage(Text.c("&8- &f" + name + (member.equals(party.get().leader()) ? " &6[chef]" : "")));
                }
            }
            case "kick", "exclure" -> {
                Player target = named(args, 2);
                if (target == null) {
                    plugin.messages().send(sender, "bw.party.usage-kick");
                    return;
                }
                api.parties().kick(player, target.getUniqueId());
            }
            case "disband", "dissoudre" -> api.parties().disband(player.getUniqueId());
            case "transfer", "chef" -> {
                Player target = named(args, 2);
                if (target == null) {
                    return;
                }
                api.parties().transfer(player, target.getUniqueId());
            }
            case "tp" -> api.parties().teleportToParty(player);
            case "chat", "c" -> {
                if (args.length < 3) {
                    return;
                }
                api.parties().chat(player, String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)));
            }
            default -> plugin.messages().sendList(sender, "bw.party.help");
        }
    }

    private void guild(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (plugin.guildModule() == null || !plugin.modules().isStarted("guilds")) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        String[] rest = args.length > 1 ? java.util.Arrays.copyOfRange(args, 1, args.length) : new String[0];
        if (!plugin.guildModule().service().handleCommand(player, rest)) {
            plugin.messages().sendList(sender, "bw.guild.help");
        }
    }

    private void replay(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.replays() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.replays().openMenu(player);
    }

    private void train(CommandSender sender, BwApi api, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.training() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        if (args.length < 2) {
            api.training().openMenu(player);
            return;
        }
        String course = args[1].toLowerCase(Locale.ROOT);
        if (course.equals("challenge") && args.length > 2) {
            Player target = named(args, 2);
            if (target != null && plugin.trainingModule() != null) {
                plugin.trainingModule().impl().duels().request(player, target);
            }
            return;
        }
        if (course.equals("accept")) {
            if (plugin.trainingModule() != null) {
                plugin.trainingModule().impl().duels().accept(player);
            }
            return;
        }
        if (course.equals("deny")) {
            if (plugin.trainingModule() != null) {
                plugin.trainingModule().impl().duels().deny(player);
            }
            return;
        }
        api.training().startSession(player, course);
    }

    private void privateGame(CommandSender sender) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (plugin.privateModule() == null || !plugin.modules().isStarted("private-games")) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        plugin.privateModule().service().openMenu(player);
    }

    private void preset(CommandSender sender) {
        privateGame(sender);
    }

    private void season(CommandSender sender, BwApi api) {
        if (api.stats() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        Player player = sender instanceof Player p ? p : null;
        sender.sendMessage(Text.c("&8&m------&r &6Saison &f" + api.stats().season() + " &8&m------"));
        if (player != null) {
            PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
            RatedTier tier = profile.rated.tier();
            sender.sendMessage(Text.c("&7Classement : " + tier.colored() + " &8| &7MMR : &f" + profile.rated.rating));
            sender.sendMessage(Text.c("&7Victoires saison : &a" + profile.rated.seasonWins
                    + " &8| &7Défaites : &c" + profile.rated.seasonLosses));
            if (profile.rated.placementGames > 0) {
                sender.sendMessage(Text.c("&ePlacement en cours : &f" + profile.rated.placementGames + " parties"));
            }
        }
        sender.sendMessage(Text.c("&7Durée d'une saison : &f" + plugin.config().integer("rated.season-length-days", 60) + " jours"));
    }

    private void status(CommandSender sender, BwApi api) {
        if (!sender.hasPermission("chiasse.bedwars.admin") && !(sender instanceof org.bukkit.command.ConsoleCommandSender)) {
            plugin.messages().send(sender, "general.no-permission");
            return;
        }
        if (api.metrics() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.metrics().sendStatus(sender);
    }

    private void debug(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null || !requireAdmin(player)) {
            return;
        }
        if (api.admin() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.admin().toggleDebug(player);
    }

    private void admin(CommandSender sender, BwApi api) {
        Player player = player(sender);
        if (player == null || !requireAdmin(player)) {
            return;
        }
        if (api.admin() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        api.admin().openPanel(player);
    }

    private void bugs(CommandSender sender, BwApi api, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        if (api.bugs() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        if (args.length > 1 && args[1].equalsIgnoreCase("export")) {
            Path file = api.bugs().acceptedFile();
            sender.sendMessage(Text.c("&aBugs acceptés : &f" + api.bugs().count(BugReport.Status.ACCEPTED)
                    + " &8| &7fichier : &f" + file.toAbsolutePath()));
            sender.sendMessage(Text.c("&eClique ici pour ouvrir le fichier")
                    .clickEvent(ClickEvent.openFile(file.toAbsolutePath().toString())));
            return;
        }
        Player player = sender instanceof Player p ? p : null;
        if (player == null) {
            sender.sendMessage(Text.c("&cInterface disponible en jeu seulement. &7/bw bugs export"));
            return;
        }
        BugReport.Status filter = null;
        if (args.length > 1) {
            filter = switch (args[1].toLowerCase(Locale.ROOT)) {
                case "open", "nouveau", "nouveaux" -> BugReport.Status.OPEN;
                case "accepted", "accepte", "acceptes" -> BugReport.Status.ACCEPTED;
                case "resolved", "resolu", "resolus" -> BugReport.Status.RESOLVED;
                case "rejected", "refuse", "refuses" -> BugReport.Status.REJECTED;
                default -> null;
            };
        }
        if (filter == null) {
            api.bugs().openPanel(player);
        } else {
            api.bugs().openPanel(player, filter);
        }
    }

    private void arena(CommandSender sender, BwApi api, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        Player player = sender instanceof Player online ? online : null;
        if (api.arenas() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        if (args.length < 2) {
            plugin.messages().sendList(sender, "bw.arena.help");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "list", "liste" -> {
                if (api.arenas().all().isEmpty()) {
                    player.sendMessage(Text.c("&7Aucune arène enregistrée."));
                    return;
                }
                for (Arena arena : api.arenas().all()) {
                    player.sendMessage(Text.c("&8- &e" + arena.name + " &7theme=&f" + arena.theme
                            + " &7mode=&f" + arena.mode + " &7monde=&f" + arena.world
                            + " &7equipes=&f" + arena.teamCount()));
                }
            }
            case "tp", "teleport" -> {
                if (args.length < 3) {
                    return;
                }
                Optional<Arena> arena = api.arenas().byName(args[2]);
                if (arena.isEmpty()) {
                    plugin.messages().send(sender, "arena.not-found", "name", args[2]);
                    return;
                }
                Location location = arena.get().spectatorLocation();
                if (location == null) {
                    location = arena.get().centerLocation();
                }
                if (location == null) {
                    plugin.messages().send(sender, "bw.arena.no-world");
                    return;
                }
                if (player == null) {
                    plugin.messages().send(sender, "general.player-only");
                    return;
                }
                player.teleport(location);
            }
            case "create", "creer" -> {
                if (args.length < 3) {
                    plugin.messages().sendList(sender, "bw.arena.help");
                    return;
                }
                String name = args[2];
                ThemeId theme = args.length > 3 ? ThemeId.parse(args[3]) : ThemeId.MEDIEVAL;
                GameModeType mode = args.length > 4 ? GameModeType.parse(args[4]) : GameModeType.SOLO;
                World world = api.arenas().createEditingWorld("bw_edit_" + name.toLowerCase(Locale.ROOT));
                Arena arena = api.arenas().createManual(name, theme, mode, world, sender.getName());
                api.arenas().save(arena);
                if (player != null) {
                    player.teleport(new Location(world, 0.5, 80, 0.5));
                }
                sender.sendMessage(Text.c("&aArène &f" + name + "&a créée dans le monde &f" + world.getName()
                        + "&a. Utilise &f/bw admin &apour éditer."));
            }
            case "delete", "supprimer" -> {
                if (args.length < 4 || !args[3].equalsIgnoreCase("confirm")) {
                    plugin.messages().send(sender, "bw.arena.confirm", "arena", args.length > 2 ? args[2] : "?");
                    return;
                }
                boolean removed = api.arenas().delete(args[2]);
                plugin.messages().send(sender, removed ? "arena.deleted" : "arena.not-found",
                        "name", args[2]);
            }
            case "generate", "generer" -> generateArena(sender, api, args, 2);
            default -> plugin.messages().sendList(sender, "bw.arena.help");
        }
    }

    private void map(CommandSender sender, BwApi api, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        Player player = sender instanceof Player online ? online : null;
        if (api.maps() == null || api.arenas() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        if (args.length < 2) {
            plugin.messages().sendList(sender, "bw.map.help");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "list", "liste" -> {
                if (api.maps().templates().isEmpty()) {
                    sender.sendMessage(Text.c("&7Aucun template sauvegardé."));
                    return;
                }
                for (MapTemplate template : api.maps().templates()) {
                    sender.sendMessage(Text.c("&8- &e" + template.name + " &7theme=&f" + template.theme
                            + " &7mode=&f" + template.mode + " &7jouées=&f" + template.plays
                            + " &7seed=&f" + template.seed));
                }
            }
            case "generate", "generer" -> generateArena(sender, api, args, 2);
            case "save", "sauver" -> {
                if (args.length < 4) {
                    plugin.messages().sendList(sender, "bw.map.help");
                    return;
                }
                Optional<Arena> arena = api.arenas().byName(args[3]);
                if (arena.isEmpty()) {
                    plugin.messages().send(sender, "arena.not-found", "name", args[3]);
                    return;
                }
                MapTemplate template = api.maps().saveTemplate(args[2], arena.get());
                if (template == null) {
                    plugin.messages().send(sender, "bw.map.save-failed");
                } else {
                    sender.sendMessage(Text.c("&aTemplate &f" + template.name + "&a sauvegardé."));
                }
            }
            case "delete", "supprimer" -> {
                if (args.length < 3) {
                    return;
                }
                boolean removed = api.maps().deleteTemplate(args[2]);
                plugin.messages().send(sender, removed ? "map.deleted" : "map.not-found", "name", args[2]);
            }
            case "validate", "valider" -> {
                if (args.length < 3) {
                    return;
                }
                Optional<Arena> arena = api.arenas().byName(args[2]);
                if (arena.isEmpty()) {
                    plugin.messages().send(sender, "arena.not-found", "name", args[2]);
                    return;
                }
                boolean valid = api.maps().validate(arena.get());
                sender.sendMessage(Text.c((valid ? "&aMap valide." : "&cMap invalide.")));
                sender.sendMessage(Text.c("&7" + api.maps().lastValidationReport()));
            }
            default -> plugin.messages().sendList(sender, "bw.map.help");
        }
    }

    private void generateArena(CommandSender sender, BwApi api, String[] args, int themeIndex) {
        ThemeId theme = args.length > themeIndex ? ThemeId.parse(args[themeIndex]) : ThemeId.MEDIEVAL;
        GameModeType mode = args.length > themeIndex + 1 ? GameModeType.parse(args[themeIndex + 1]) : GameModeType.SOLO;
        sender.sendMessage(Text.c("&7Génération d'une map " + theme.colored() + " &7(" + mode.display() + ")..."));
        long start = System.nanoTime();
        Arena arena = api.maps().generate(theme, mode, new Random().nextLong());
        long ms = (System.nanoTime() - start) / 1_000_000;
        if (arena == null) {
            sender.sendMessage(Text.c("&cGénération échouée : " + api.maps().lastValidationReport()));
            return;
        }
        arena.name = "gen_" + theme.key() + "_" + Long.toHexString(arena.seed & 0xFFFFF);
        api.arenas().register(arena);
        api.arenas().save(arena);
        sender.sendMessage(Text.c("&aMap &f" + arena.name + "&a générée en &f" + ms + " ms&a ("
                + arena.teamCount() + " équipes, seed " + arena.seed + ")."));
        if (sender instanceof Player player) {
            Location location = arena.spectatorLocation();
            if (location != null) {
                player.teleport(location);
            }
        }
    }

    private void spectate(CommandSender sender, BwApi api, String[] args) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        if (api.games() == null) {
            plugin.messages().send(sender, "general.disabled");
            return;
        }
        GameHandle game;
        if (args.length > 1) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.messages().send(sender, "general.unknown-player", "player", args[1]);
                return;
            }
            game = api.games().byPlayer(target.getUniqueId()).orElse(null);
        } else {
            game = api.games().byPlayer(player.getUniqueId()).orElse(null);
        }
        if (game == null) {
            plugin.messages().send(sender, "bw.spectate.none");
            return;
        }
        game.addPlayer(player.getUniqueId(), true);
    }

    private boolean requireAdmin(CommandSender sender) {
        if (sender.hasPermission("chiasse.bedwars.admin")) {
            return true;
        }
        plugin.messages().send(sender, "general.no-permission");
        return false;
    }

    private Player named(String[] args, int index) {
        if (args.length <= index) {
            return null;
        }
        return Bukkit.getPlayerExact(args[index]);
    }

    private void help(CommandSender sender) {
        plugin.messages().sendList(sender, "bw.help");
        if (sender.hasPermission("chiasse.bedwars.admin")) {
            sender.sendMessage(Text.c(plugin.messages().get("bw.help-admin")));
        }
    }

    /** /bw language [code] : menu pour un joueur, changement direct sinon. */
    private void language(CommandSender sender, String[] args) {
        if (args.length < 2) {
            if (sender instanceof Player player) {
                plugin.menus().open(player, new LanguageMenu(plugin));
            } else {
                plugin.messages().sendList(sender, "language.help");
            }
            return;
        }
        Language language = Language.parse(args[1], null);
        if (language == null) {
            plugin.messages().send(sender, "language.unknown", "code", args[1]);
            return;
        }
        if (sender instanceof Player player) {
            plugin.messages().setLanguage(player, language);
            return;
        }
        if (plugin.messages().setDefaultLanguage(language)) {
            plugin.messages().send(sender, "language.set-server", "language", language.display());
        } else {
            plugin.messages().send(sender, "general.error");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    completions.add(sub);
                }
            }
            return completions;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (sub) {
                case "join" -> {
                    for (GameModeType mode : GameModeType.values()) {
                        completions.add(mode.key());
                    }
                    completions.add("rated");
                }
                case "vote" -> completions.addAll(THEMES);
                case "top" -> completions.addAll(List.of("wins", "kills", "beds", "rating", "level", "kd"));
                case "stats", "spectate" -> {
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        completions.add(online.getName());
                    }
                }
                case "train" -> completions.addAll(List.of("bridge", "parkour", "pvp", "bed", "duel", "challenge", "accept", "deny"));
                case "party" -> completions.addAll(List.of("invite", "accept", "deny", "leave", "list", "kick", "disband", "tp", "chat", "transfer"));
                case "guild" -> completions.addAll(List.of("create", "invite", "accept", "deny", "leave", "kick", "info", "top", "promote", "demote", "disband"));
                case "bugs" -> completions.addAll(List.of("open", "accepted", "resolved", "rejected", "export"));
                case "arena" -> completions.addAll(List.of("list", "tp", "create", "delete", "generate"));
                case "map" -> completions.addAll(List.of("list", "generate", "save", "delete", "validate"));
                case "language", "lang" -> completions.addAll(Language.codes());
                default -> {
                }
            }
            return filter(completions, args[1]);
        }
        if (args.length == 3) {
            if (sub.equals("party") && List.of("invite", "kick", "transfer").contains(args[1].toLowerCase(Locale.ROOT))) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    completions.add(online.getName());
                }
                return filter(completions, args[2]);
            }
            if (sub.equals("arena") && List.of("tp", "delete", "save").contains(args[1].toLowerCase(Locale.ROOT))) {
                if (Services.api().arenas() != null) {
                    for (Arena arena : Services.api().arenas().all()) {
                        completions.add(arena.name);
                    }
                }
                return filter(completions, args[2]);
            }
            if (sub.equals("map") && args[1].equalsIgnoreCase("generate")) {
                completions.addAll(THEMES);
                return filter(completions, args[2]);
            }
            if (sub.equals("arena") && args[1].equalsIgnoreCase("generate")) {
                completions.addAll(THEMES);
                return filter(completions, args[2]);
            }
            if (sub.equals("map") && args[1].equalsIgnoreCase("save")) {
                if (Services.api().arenas() != null) {
                    for (Arena arena : Services.api().arenas().all()) {
                        completions.add(arena.name);
                    }
                }
                return filter(completions, args[2]);
            }
        }
        if (args.length == 5 && sub.equals("arena") && args[1].equalsIgnoreCase("create")) {
            for (GameModeType mode : GameModeType.values()) {
                completions.add(mode.key());
            }
            return filter(completions, args[4]);
        }
        return completions;
    }

    private List<String> filter(List<String> values, String prefix) {
        List<String> result = new ArrayList<>();
        String lower = prefix.toLowerCase(Locale.ROOT);
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(value);
            }
        }
        return result;
    }
}
