package fr.chiasse.bedwars.sheepwars.command;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.sheepwars.map.SwArena;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import fr.chiasse.bedwars.sheepwars.map.SwMapValidator;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import fr.chiasse.bedwars.sheepwars.sheep.SheepLauncher;
import fr.chiasse.bedwars.sheepwars.sheep.SheepTrails;
import fr.chiasse.bedwars.sheepwars.sheep.SheepType;
import fr.chiasse.bedwars.sheepwars.stats.SwProgress;
import fr.chiasse.bedwars.sheepwars.stats.SwStats;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Commande unique du mode SheepWars : /sw.
 */
public final class SwCommand implements CommandExecutor, TabCompleter {

    private final ChiasseBedWars plugin;
    private final SheepWarsModule module;

    public SwCommand(ChiasseBedWars plugin, SheepWarsModule module) {
        this.plugin = plugin;
        this.module = module;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!module.config().enabled()) {
            plugin.messages().send(sender, "sw.cmd.disabled");
            return true;
        }
        String sub = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> help(sender);
            case "menu" -> withPlayer(sender, module::openMenu);
            case "join" -> join(sender, args);
            case "leave" -> withPlayer(sender, module::leave);
            case "stats" -> stats(sender, args);
            case "top" -> top(sender, args);
            case "replay" -> replay(sender, args);
            case "private" -> privateGame(sender, args);
            case "arena" -> arena(sender, args);
            case "sheep" -> sheep(sender, args);
            case "cosmetics" -> cosmetics(sender, args);
            case "kit", "kits" -> kit(sender, args);
            case "reload" -> reload(sender);
            case "debug" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("simulate")) {
                    if (admin(sender)) {
                        simulate(sender);
                    }
                } else {
                    debug(sender);
                }
            }
            case "status" -> status(sender);
            default -> plugin.messages().send(sender, "sw.cmd.unknown");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Sous-commandes joueur
    // ------------------------------------------------------------------

    private void help(CommandSender sender) {
        plugin.messages().send(sender, "sw.cmd.help");
        if (sender.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            plugin.messages().sendRaw(sender, "&cAdmin &8: &f/sw arena&7, &f/sw sheep&7, &f/sw status&7, "
                    + "&f/sw debug&7, &f/sw reload");
            plugin.messages().sendRaw(sender, "&eVariantes &8: &f/sw join <format> <rapide|chaos>&7, "
                    + "traînée : &f/sw cosmetics <trainee>");
        }
    }

    private void join(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "sw.cmd.only-player");
            return;
        }
        int teamSize = args.length > 1 ? parseFormat(args[1]) : module.config().playersPerTeam();
        if (teamSize <= 0 || !ALLOWED_FORMATS.contains(teamSize)) {
            plugin.messages().sendRaw(player, text(player, "sw.cmd.join.format"));
            return;
        }
        SheepWarsConfig.Variant variant = args.length > 2 ? variantOrNull(args[2]) : null;
        if (args.length > 2 && variant == null) {
            plugin.messages().sendRaw(player, text(player, "sw.cmd.join.variant"));
            return;
        }
        module.join(player, teamSize, variant == null ? SheepWarsConfig.Variant.CLASSIC : variant);
    }

    /** Formats proposes par le serveur : 1v1 a 8v8. */
    private static final java.util.List<Integer> ALLOWED_FORMATS = java.util.List.of(1, 2, 3, 4, 5, 8);

    /** /sw kit [id] : choix du kit applique a chaque entree en partie. */
    private void kit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "sw.cmd.only-player");
            return;
        }
        if (args.length < 2) {
            StringBuilder ids = new StringBuilder();
            for (fr.chiasse.bedwars.sheepwars.kit.SheepKit option
                    : fr.chiasse.bedwars.sheepwars.kit.SheepKit.values()) {
                if (ids.length() > 0) {
                    ids.append(", ");
                }
                ids.append(option.id());
            }
            String current = module.kits().kitOf(player.getUniqueId())
                    .display(plugin, plugin.messages().languageOf(player));
            plugin.messages().send(player, "sw.kit.current", "kit", current, "kits", ids.toString());
            return;
        }
        fr.chiasse.bedwars.sheepwars.kit.SheepKit kit
                = fr.chiasse.bedwars.sheepwars.kit.SheepKit.parse(args[1]);
        if (kit == null) {
            plugin.messages().send(player, "sw.kit.unknown", "kit", args[1]);
            return;
        }
        module.kits().choose(player, kit);
        plugin.messages().send(player, "sw.kit.chosen", "kit",
                kit.display(plugin, plugin.messages().languageOf(player)));
    }

    private SheepWarsConfig.Variant variantOrNull(String raw) {
        if (raw == null) {
            return null;
        }
        for (SheepWarsConfig.Variant variant : SheepWarsConfig.Variant.values()) {
            if (variant.name().equalsIgnoreCase(raw) || variant.display().equalsIgnoreCase(raw)) {
                return variant;
            }
        }
        return null;
    }

    private void stats(CommandSender sender, String[] args) {
        Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
        if (target == null && sender instanceof Player player) {
            target = player;
        }
        if (target == null) {
            plugin.messages().send(sender, "sw.cmd.only-player");
            return;
        }
        SwStats stats = statsOf(target.getUniqueId(), target.getName());
        sender.sendMessage(Text.c(text(sender, "sw.cmd.stats.header", "player", target.getName())));
        sender.sendMessage(Text.c(text(sender, "sw.cmd.stats.level",
                "level", stats.level(), "xp", stats.xp,
                "percent", Math.round(SwProgress.progress(stats.xp) * 100))));
        sender.sendMessage(Text.c(text(sender, "sw.cmd.stats.games",
                "games", stats.games, "wins", stats.wins, "losses", stats.losses,
                "rate", String.format(Locale.ROOT, "%.1f", stats.winRate()))));
        sender.sendMessage(Text.c(text(sender, "sw.cmd.stats.combat",
                "kills", stats.kills, "deaths", stats.deaths,
                "kd", String.format(Locale.ROOT, "%.2f", stats.kd()))));
        sender.sendMessage(Text.c(text(sender, "sw.cmd.stats.sheep",
                "launched", stats.sheepLaunched, "hits", stats.sheepHit,
                "accuracy", String.format(Locale.ROOT, "%.1f", stats.accuracy()))));
        sender.sendMessage(Text.c(text(sender, "sw.cmd.stats.wools",
                "wools", stats.magicWools, "neutral", stats.neutralCaptured,
                "bonus", stats.bonusCollected)));
    }

    private void top(CommandSender sender, String[] args) {
        String field = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "wins";
        List<PlayerProfile> profiles = new ArrayList<>(plugin.profiles().scanAll());
        profiles.removeIf(profile -> profile.sheepwars == null || profile.sheepwars.games <= 0);
        profiles.sort(Comparator.comparingInt((PlayerProfile profile) -> switch (field) {
            case "kills" -> profile.sheepwars.kills;
            case "sheep" -> profile.sheepwars.sheepLaunched;
            case "xp" -> (int) Math.min(Integer.MAX_VALUE, profile.sheepwars.xp);
            default -> profile.sheepwars.wins;
        }).reversed());
        sender.sendMessage(Text.c(text(sender, "sw.cmd.top.header", "field", field)));
        int rank = 1;
        for (PlayerProfile profile : profiles.subList(0, Math.min(10, profiles.size()))) {
            SwStats stats = profile.sheepwars;
            int value = switch (field) {
                case "kills" -> stats.kills;
                case "sheep" -> stats.sheepLaunched;
                case "xp" -> (int) Math.min(Integer.MAX_VALUE, stats.xp);
                default -> stats.wins;
            };
            sender.sendMessage(Text.c(text(sender, "sw.cmd.top.line",
                    "rank", rank++, "player", profile.nameOrUnknown(), "value", value)));
        }
        if (profiles.isEmpty()) {
            sender.sendMessage(Text.c(text(sender, "sw.cmd.top.empty")));
        }
    }

    private void replay(CommandSender sender, String[] args) {
        if (args.length < 2 || args[1].equalsIgnoreCase("list")) {
            List<String> ids = module.replays().list();
            sender.sendMessage(Text.c(text(sender, "sw.cmd.replay.header", "count", ids.size())));
            for (String id : ids.subList(0, Math.min(10, ids.size()))) {
                sender.sendMessage(Text.c(text(sender, "sw.cmd.replay.line", "id", id)));
            }
            if (ids.isEmpty()) {
                sender.sendMessage(Text.c(text(sender, "sw.cmd.replay.empty")));
            }
            return;
        }
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "sw.cmd.only-player");
            return;
        }
        if (args[1].equalsIgnoreCase("stop")) {
            module.replays().stop(player);
            return;
        }
        if (args[1].equalsIgnoreCase("play")) {
            if (args.length < 3) {
                plugin.messages().sendRaw(player, text(player, "sw.cmd.replay.usage"));
                return;
            }
            if (!module.replays().play(player, args[2])) {
                plugin.messages().sendRaw(player, text(player, "sw.cmd.replay.missing", "id", args[2]));
            }
            return;
        }
        if (!module.replays().play(player, args[1])) {
            plugin.messages().sendRaw(player, text(player, "sw.cmd.replay.missing", "id", args[1]));
        }
    }

    private void privateGame(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "sw.cmd.only-player");
            return;
        }
        if (!player.hasPermission("chiasse.bedwars.sheepwars.private")) {
            plugin.messages().send(player, "sw.cmd.no-perm");
            return;
        }
        final int teamSize = Math.max(1, args.length > 1 && parseFormat(args[1]) > 0
                ? parseFormat(args[1]) : module.config().playersPerTeam());
        SheepWarsConfig.Variant variant = SheepWarsConfig.Variant.CLASSIC;
        String mapName = null;
        for (int i = 2; i < args.length; i++) {
            SheepWarsConfig.Variant parsed = variantOrNull(args[i]);
            if (parsed != null) {
                variant = parsed;
            } else if (mapName == null) {
                mapName = args[i];
            }
        }
        final SheepWarsConfig.Variant chosen = variant;
        SwArena arena = mapName == null ? null : module.arenas().find(mapName);
        if (arena != null) {
            final SwArena candidate = arena;
            boolean template = module.arenas().templates().stream()
                    .anyMatch(entry -> entry.name != null && entry.name.equalsIgnoreCase(candidate.name));
            if (template) {
                arena = module.arenas().instantiate(candidate);
            }
        }
        if (arena != null) {
            startPrivateGame(player, arena, teamSize, chosen);
            return;
        }
        ThemeId theme = ThemeId.CELESTE;
        long seed = System.nanoTime();
        String world = SwMapGenerator.worldName(theme, seed) + "_p" + (System.nanoTime() % 1000);
        plugin.messages().sendRaw(player, text(player, "sw.cmd.private.generating"));
        module.generator().generateAsync(theme, module.config(), seed, 0, world).thenAccept(created -> {
            if (created == null) {
                plugin.messages().sendRaw(player, text(player, "sw.cmd.private.no-map"));
                return;
            }
            created.teamSize = teamSize;
            module.arenas().track(created);
            startPrivateGame(player, created, teamSize, chosen);
        });
    }

    private void startPrivateGame(Player player, SwArena arena, int teamSize,
                                  SheepWarsConfig.Variant variant) {
        List<java.util.UUID> players = new ArrayList<>();
        players.add(player.getUniqueId());
        try {
            if (plugin.core() != null && plugin.core().parties() != null) {
                plugin.core().parties().partyOf(player.getUniqueId()).ifPresent(party -> {
                    for (java.util.UUID member : party.members()) {
                        if (Bukkit.getPlayer(member) != null) {
                            players.add(member);
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
            // parties indisponibles
        }
        SwSession session = module.queues().startPrivate(arena, variant, teamSize, players);
        if (session == null) {
            plugin.messages().sendRaw(player, text(player, "sw.cmd.private.failed"));
        } else {
            plugin.messages().sendRaw(player, text(player, "sw.cmd.private.started",
                    "variant", variant.display(), "map", arena.name));
        }
    }

    // ------------------------------------------------------------------
    // Administration
    // ------------------------------------------------------------------

    private boolean admin(CommandSender sender) {
        if (!sender.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            plugin.messages().send(sender, "sw.cmd.no-perm");
            return false;
        }
        return true;
    }

    private void arena(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        switch (action) {
            case "list" -> {
                sender.sendMessage(Text.c("&bTemplates SheepWars &7(" + module.arenas().templates().size() + ")"));
                for (SwArena arena : module.arenas().templates()) {
                    sender.sendMessage(Text.c("&f- &b" + arena.name + " &7(" + arena.theme + ", "
                            + arena.teamCount() + " equipes, monde " + arena.world + ")"));
                }
                sender.sendMessage(Text.c("&7Generees en attente : " + module.arenas().generatedArenas().size()));
            }
            case "generate" -> generate(sender, args);
            case "validate" -> {
                SwArena arena = target(args, 2);
                if (arena == null) {
                    plugin.messages().sendRaw(sender, "&cAucune arene. Utilisez /sw arena generate.");
                    return;
                }
                SwMapValidator.Result result = module.validator().validate(arena);
                String[] lines = result.report().split("\n");
                for (String line : lines) {
                    sender.sendMessage(Text.c((result.valid() ? "&a" : "&c") + line));
                }
            }
            case "save" -> {
                if (args.length < 3) {
                    plugin.messages().sendRaw(sender, "&c/sw arena save <nom> [arene]");
                    return;
                }
                SwArena source = args.length > 3 ? module.arenas().find(args[3]) : module.arenas().lastGenerated();
                if (source == null) {
                    plugin.messages().sendRaw(sender, "&cAucune arene a sauvegarder.");
                    return;
                }
                SwMapValidator.Result result = module.validator().validate(source);
                if (!result.valid()) {
                    plugin.messages().sendRaw(sender, "&cMap invalide, sauvegarde refusee :\n" + result.report());
                    return;
                }
                SwArena saved = module.arenas().saveTemplate(args[2], source);
                if (saved == null) {
                    plugin.messages().sendRaw(sender, "&cSauvegarde impossible (copie du monde).");
                } else {
                    module.arenas().forgetGenerated(source.name);
                    plugin.messages().sendRaw(sender, "&aTemplate &f" + saved.name + "&a sauvegarde.");
                    WorldService.of(plugin).deleteWorld(source.world);
                }
            }
            case "delete" -> {
                if (args.length < 3 || !module.arenas().deleteTemplate(args[2])) {
                    plugin.messages().sendRaw(sender, "&cTemplate introuvable.");
                } else {
                    plugin.messages().sendRaw(sender, "&aTemplate supprime.");
                }
            }
            case "test" -> {
                SwArena template = target(args, 2);
                if (template == null) {
                    plugin.messages().sendRaw(sender, "&cArene introuvable.");
                    return;
                }
                final SwArena candidate = template;
                boolean isTemplate = module.arenas().templates().stream()
                        .anyMatch(entry -> entry.name != null && entry.name.equalsIgnoreCase(candidate.name));
                SwArena instance = isTemplate ? module.arenas().instantiate(template) : template;
                if (instance == null) {
                    instance = template;
                }
                SwMapValidator.Result result = module.validator().validate(instance);
                for (String line : result.report().split("\n")) {
                    sender.sendMessage(Text.c((result.valid() ? "&a" : "&c") + line));
                }
                if (instance != template) {
                    fr.chiasse.bedwars.arena.WorldService.of(plugin).deleteWorld(instance.world);
                }
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    plugin.messages().send(sender, "sw.cmd.only-player");
                    return;
                }
                SwArena arena = target(args, 2);
                if (arena == null || arena.spectatorLocation() == null) {
                    plugin.messages().sendRaw(player, "&cArene introuvable.");
                    return;
                }
                player.teleport(arena.spectatorLocation());
            }
            default -> plugin.messages().sendRaw(sender,
                    "&c/sw arena <list|generate|validate|save|delete|test|tp>");
        }
    }

    private void generate(CommandSender sender, String[] args) {
        ThemeId theme = args.length > 2 ? ThemeId.parse(args[2]) : ThemeId.CELESTE;
        int teamSize = args.length > 3 ? parseFormat(args[3]) : module.config().playersPerTeam();
        if (teamSize <= 0) {
            teamSize = module.config().playersPerTeam();
        }
        long seed = args.length > 4 ? parseSeed(args[4]) : System.nanoTime();
        String world = SwMapGenerator.worldName(theme, seed) + "_" + (System.nanoTime() % 10000);
        final int format = teamSize;
        long start = System.currentTimeMillis();
        sender.sendMessage(Text.c("&7Generation asynchrone de la map..."));
        module.generator().generateAsync(theme, module.config(), seed, 0, world).thenAccept(arena -> {
            if (arena == null) {
                plugin.messages().sendRaw(sender, "&cGeneration impossible.");
                return;
            }
            arena.teamSize = format;
            module.arenas().track(arena);
            SwMapValidator.Result result = module.validator().validate(arena);
            long millis = System.currentTimeMillis() - start;
            sender.sendMessage(Text.c("&aMap generee &f" + arena.name + " &7(" + theme + ", "
                    + arena.teamCount() + " equipes, " + millis + " ms hors thread principal)"));
            sender.sendMessage(Text.c(result.valid() ? "&a" + result.report() : "&c" + result.report()));
        });
    }

    private void sheep(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        switch (action) {
            case "list" -> {
                sender.sendMessage(Text.c("&bMoutons SheepWars &7(" + module.registry().size() + ")"));
                for (SheepDefinition definition : module.registry().all()) {
                    sender.sendMessage(Text.c("&f- " + definition.rarity().color() + definition.id()
                            + " &7(" + definition.rarity().display() + ", rayon "
                            + definition.radius() + ", duree " + (definition.durationTicks() / 20) + "s, "
                            + (definition.bowOnly() ? "arc" : "main") + ")"));
                }
            }
            case "give" -> {
                if (args.length < 3) {
                    plugin.messages().sendRaw(sender, "&c/sw sheep give <type> [joueur] [quantite]");
                    return;
                }
                SheepDefinition definition = module.registry().get(args[2]);
                if (definition == null) {
                    plugin.messages().sendRaw(sender, "&cType inconnu. /sw sheep list");
                    return;
                }
                Player target = args.length > 3 ? Bukkit.getPlayerExact(args[3])
                        : (sender instanceof Player player ? player : null);
                if (target == null) {
                    plugin.messages().sendRaw(sender, "&cJoueur introuvable.");
                    return;
                }
                int amount = args.length > 4 ? Math.max(1, parseAmount(args[4])) : 1;
                ItemStack item = SheepItems.create(plugin, definition, amount,
                        plugin.messages().languageOf(target));
                target.getInventory().addItem(item);
                plugin.messages().sendRaw(sender, "&a" + amount + " x &f" + definition.display()
                        + "&a donne a &f" + target.getName());
                plugin.messages().sendRaw(target, "&aTu recois &f" + definition.display() + "&a.");
            }
            case "test" -> {
                if (!(sender instanceof Player player)) {
                    plugin.messages().send(sender, "sw.cmd.only-player");
                    return;
                }
                SwSession session = module.sessions().byPlayer(player.getUniqueId());
                if (session == null) {
                    plugin.messages().sendRaw(player, "&cLance une partie (/sw private) pour tester un mouton.");
                    return;
                }
                SheepDefinition definition = args.length > 2
                        ? module.registry().get(args[2])
                        : module.registry().random(new java.util.Random(), module.config().allowedSheep());
                if (definition == null) {
                    plugin.messages().sendRaw(player, "&cType inconnu. /sw sheep list");
                    return;
                }
                SwPlayer swPlayer = session.player(player.getUniqueId());
                module.projectiles().launch(session, swPlayer, definition,
                        player.getEyeLocation(), player.getEyeLocation().getDirection().multiply(1.4));
                plugin.messages().sendRaw(player, "&aTest de &f" + definition.display() + "&a.");
            }
            default -> plugin.messages().sendRaw(sender, "&c/sw sheep <list|give|test>");
        }
    }

    /** Trainees de lancement : purement cosmetiques, bornees par sheepwars.yml. */
    private void cosmetics(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "sw.cmd.only-player");
            return;
        }
        SwSession session = module.sessions().byPlayer(player.getUniqueId());
        SwSession reference = session != null ? session : module.sessions().all().stream()
                .findFirst().orElse(null);
        List<String> trails = module.config().trails().stream()
                .map(raw -> raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT))
                .filter(raw -> !raw.isEmpty())
                .toList();
        if (args.length < 2 || args[1].equalsIgnoreCase("list")) {
            player.sendMessage(Text.c(text(player, "sw.cmd.cosmetics.header")));
            player.sendMessage(Text.c(text(player, "sw.cmd.cosmetics.available",
                    "trails", String.join(", ", trails))));
            if (reference != null) {
                player.sendMessage(Text.c(text(player, "sw.cmd.cosmetics.current",
                        "trail", SheepTrails.selected(reference, session == null ? null
                                : session.player(player.getUniqueId())))));
            }
            player.sendMessage(Text.c(text(player, "sw.cmd.cosmetics.usage",
                    "trails", String.join("|", trails))));
            return;
        }
        String id = args[1].toUpperCase(Locale.ROOT);
        SwSession target = reference;
        if (target == null) {
            PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
            boolean allowed = trails.contains(id)
                    && (id.equals("NONE") || SheepTrails.particleOf(id) != null);
            if (!allowed || profile == null || profile.cosmetics == null) {
                plugin.messages().sendRaw(player, text(player, "sw.cmd.cosmetics.unknown"));
                return;
            }
            profile.cosmetics.particleTrail = id;
            plugin.profiles().markDirty(profile);
        } else if (!SheepTrails.select(target, player, id)) {
            plugin.messages().sendRaw(player, text(player, "sw.cmd.cosmetics.unknown"));
            return;
        }
        plugin.messages().send(player, "cosmetics.selected", "name", id);
    }

    private void reload(CommandSender sender) {
        if (!admin(sender)) {
            return;
        }
        module.reload();
        plugin.messages().send(sender, "sw.cmd.reloaded",
                "sheep", module.registry().size(), "maps", module.arenas().templates().size());
    }

    private void debug(CommandSender sender) {
        if (!admin(sender)) {
            return;
        }

        sender.sendMessage(Text.c("&bSheepWars debug"));
        sender.sendMessage(Text.c("&fMoutons actifs &7" + module.projectiles().total()
                + " &8| &fSessions &7" + module.sessions().count()));
        for (String line : module.sessions().describe()) {
            sender.sendMessage(Text.c("&7- " + line));
        }
        sender.sendMessage(Text.c("&fFiles &7" + module.queues().total()
                + " &8| &freplays &7" + module.replays().list().size()));
        sender.sendMessage(Text.c("&fResource pack &7" + module.resourcePack().status()));
    }

    /**
     * Test de fumee : cree une partie sans joueur, lance les dix moutons et
     * verifie qu'aucune capacite ne leve d'exception.
     */
    private void simulate(CommandSender sender) {
        ThemeId theme = ThemeId.CELESTE;
        long seed = System.nanoTime();
        String world = SwMapGenerator.worldName(theme, seed) + "_sim" + (System.nanoTime() % 1000);
        module.generator().generateAsync(theme, module.config(), seed, 0, world)
                .thenAccept(arena -> runSimulation(sender, arena));
    }

    private void runSimulation(CommandSender sender, SwArena generated) {
        if (generated == null) {
            sender.sendMessage(Text.c("&cSimulation : generation impossible."));
            return;
        }
        SwArena arena = generated;
        arena.teamSize = 2;
        module.arenas().track(arena);
        SwSession session = module.sessions().create(arena, SheepWarsConfig.Variant.CLASSIC, 2);
        session.startNow();
        org.bukkit.Location origin = arena.center.spawn.toLocation(arena.bukkitWorld()).add(0, 2, 0);
        int launched = 0;
        for (SheepDefinition definition : module.registry().enabled()) {
            org.bukkit.util.Vector velocity = new org.bukkit.util.Vector(
                    (Math.random() - 0.5) * 1.2, 0.35, (Math.random() - 0.5) * 1.2);
            if (module.projectiles().launch(session, null, definition, origin, velocity) != null) {
                launched++;
            }
        }
        sender.sendMessage(Text.c("&aSimulation : &f" + launched + " moutons lances, "
                + session.neutralSheep().count() + " neutres, "
                + session.magicWoolCount() + " laines actives."));
        plugin.tasks().laterSeconds(6, () -> {
            sender.sendMessage(Text.c("&aSimulation terminee : &f" + session.activeSheep()
                    + " moutons encore en vol, etat " + session.state()));
            session.stop("simulation");
        });
    }

    private void status(CommandSender sender) {
        plugin.messages().send(sender, "sw.status.header");
        sender.sendMessage(Text.c("&fMoutons &7" + module.registry().size()
                + " &8| &fTypes actifs &7" + module.registry().enabled().size()));
        sender.sendMessage(Text.c("&fMaps (templates) &7" + module.arenas().templates().size()
                + " &8| &fParties &7" + module.sessions().count()
                + " &8| &fJoueurs &7" + module.sessions().playing()));
        sender.sendMessage(Text.c("&fFiles &7" + module.queues().total()
                + " &8| &fMoutons en vol &7" + module.projectiles().total()));
        sender.sendMessage(Text.c("&fFormats &7" + module.queues().formats()));
        sender.sendMessage(Text.c("&fResource pack &7" + module.resourcePack().status()));
        sender.sendMessage(Text.c("&fGeneration &7themes " + SwMapGenerator.sheepThemes().size()
                + " &8| &flaines " + module.config().magicWoolEnabled()
                + " &8| &fneutres " + module.config().neutralEnabled()));
    }

    // ------------------------------------------------------------------
    // Utilitaires
    // ------------------------------------------------------------------

    private SwArena target(String[] args, int index) {
        if (args.length > index) {
            return module.arenas().find(args[index]);
        }
        return module.arenas().lastGenerated();
    }

    /** Message traduit dans la langue du joueur, ou langue par defaut pour la console. */
    private String text(CommandSender sender, String key, Object... placeholders) {
        if (sender instanceof Player player) {
            return plugin.messages().get(plugin.messages().languageOf(player), key, placeholders);
        }
        return plugin.messages().get(key, placeholders);
    }

    private void withPlayer(CommandSender sender, java.util.function.Consumer<Player> action) {
        if (sender instanceof Player player) {
            action.accept(player);
        } else {
            plugin.messages().send(sender, "sw.cmd.only-player");
        }
    }

    private int parseFormat(String raw) {
        if (raw == null) {
            return -1;
        }
        String value = raw.toLowerCase(Locale.ROOT).replace("v", "x");
        try {
            if (value.contains("x")) {
                String[] parts = value.split("x");
                int first = Integer.parseInt(parts[0]);
                int second = Integer.parseInt(parts[1]);
                return first == second ? first : -1;
            }
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private long parseSeed(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            return raw.hashCode();
        }
    }

    private int parseAmount(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            return 1;
        }
    }

    private SwStats statsOf(java.util.UUID uuid, String name) {
        PlayerProfile profile = plugin.profiles().get(uuid, name);
        if (profile.sheepwars == null) {
            profile.sheepwars = new SwStats();
        }
        return profile.sheepwars;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(List.of("menu", "join", "leave", "stats", "top", "replay", "private",
                    "arena", "sheep", "cosmetics", "status", "debug", "reload", "help"), args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            return switch (sub) {
                case "join", "private" -> filter(List.of("1v1", "2v2", "3v3", "4v4", "5v5", "8v8"), args[1]);
                case "stats" -> filter(onlineNames(), args[1]);
                case "top" -> filter(List.of("wins", "kills", "sheep", "xp"), args[1]);
                case "replay" -> filter(List.of("list", "play", "stop"), args[1]);
                case "arena" -> filter(List.of("list", "generate", "validate", "save", "delete", "test", "tp"), args[1]);
                case "sheep" -> filter(List.of("list", "give", "test"), args[1]);
                case "cosmetics" -> filter(module.config().trails(), args[1]);
                case "kit", "kits" -> {
                    List<String> kits = new ArrayList<>();
                    for (fr.chiasse.bedwars.sheepwars.kit.SheepKit option
                            : fr.chiasse.bedwars.sheepwars.kit.SheepKit.values()) {
                        kits.add(option.id());
                    }
                    yield filter(kits, args[1]);
                }
                default -> List.of();
            };
        }
        if (args.length == 3) {
            if (sub.equals("arena") && args[1].equalsIgnoreCase("generate")) {
                List<String> themes = new ArrayList<>();
                for (ThemeId theme : SwMapGenerator.sheepThemes()) {
                    themes.add(theme.name().toLowerCase(Locale.ROOT));
                }
                return filter(themes, args[2]);
            }
            if (sub.equals("sheep")) {
                List<String> ids = new ArrayList<>();
                for (SheepType type : SheepType.values()) {
                    ids.add(type.id());
                }
                return filter(ids, args[2]);
            }
            if (sub.equals("arena") || sub.equals("sheep")) {
                return filter(arenaNames(), args[2]);
            }
            if (sub.equals("join") || sub.equals("private")) {
                return filter(List.of("classique", "rapide", "chaos"), args[2]);
            }
        }
        if (args.length == 4) {
            if (sub.equals("sheep")) {
                return filter(onlineNames(), args[3]);
            }
            if (sub.equals("arena") && args[1].equalsIgnoreCase("generate")) {
                return filter(List.of("1v1", "2v2", "3v3", "4v4", "5v5", "8v8"), args[3]);
            }
        }
        return List.of();
    }

    private List<String> arenaNames() {
        List<String> names = new ArrayList<>();
        module.arenas().templates().forEach(arena -> names.add(arena.name));
        module.arenas().generatedArenas().forEach(arena -> names.add(arena.name));
        return names;
    }

    private List<String> onlineNames() {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            names.add(player.getName());
        }
        return names;
    }

    private List<String> filter(List<String> values, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(value);
            }
        }
        return result;
    }
}
