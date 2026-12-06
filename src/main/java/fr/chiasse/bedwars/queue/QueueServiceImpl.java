package fr.chiasse.bedwars.queue;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.api.PartyView;
import fr.chiasse.bedwars.api.QueueService;
import fr.chiasse.bedwars.api.event.MatchFoundEvent;
import fr.chiasse.bedwars.matchmaking.Candidate;
import fr.chiasse.bedwars.matchmaking.MatchmakingService;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Files d'attente : regroupement des joueurs et de leurs parties, compte a
 * rebours, selection d'arene et lancement de la partie.
 */
public final class QueueServiceImpl implements QueueService {

    private final ChiasseBedWars plugin;
    private final MatchmakingService matchmaking;
    private final Map<String, GameQueue> queues = new ConcurrentHashMap<>();
    private final Map<UUID, String> membership = new ConcurrentHashMap<>();
    private final Map<String, Integer> lastRatedWindow = new ConcurrentHashMap<>();
    private BukkitTask task;

    public QueueServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.matchmaking = new MatchmakingService(plugin);
        for (GameModeType mode : GameModeType.values()) {
            for (GameVariant variant : new GameVariant[]{GameVariant.NORMAL, GameVariant.RATED}) {
                GameQueue queue = new GameQueue(mode, variant);
                queues.put(queue.key(), queue);
            }
        }
    }

    public void start() {
        task = plugin.tasks().timer(20L, 20L, this::tick);
    }

    public MatchmakingService matchmaking() {
        return matchmaking;
    }

    private BwApi api() {
        try {
            return Services.ready() ? Services.api() : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private GameQueue queue(GameModeType mode, GameVariant variant) {
        return queues.computeIfAbsent(mode.name() + ":" + variant.name(),
                ignored -> new GameQueue(mode, variant));
    }

    @Override
    public void join(Player player, GameModeType mode, GameVariant variant, GameSettings settings) {
        if (player == null || mode == null) {
            return;
        }
        if (variant == GameVariant.RATED && !plugin.config().module("rated")) {
            plugin.messages().send(player, "queue.rated-disabled");
            return;
        }
        if (variant == GameVariant.PRIVATE || variant == GameVariant.TRAINING) {
            plugin.messages().send(player, "queue.invalid-variant");
            return;
        }
        BwApi api = api();
        if (api != null && api.games() != null && api.games().byPlayer(player.getUniqueId()).isPresent()) {
            plugin.messages().send(player, "queue.already-in-game");
            return;
        }
        if (inQueue(player.getUniqueId())) {
            plugin.messages().send(player, "queue.already-queued");
            return;
        }

        PartyView party = null;
        if (api != null && api.parties() != null) {
            party = api.parties().partyOf(player.getUniqueId()).orElse(null);
        }
        Set<UUID> group = new LinkedHashSet<>();
        group.add(player.getUniqueId());
        if (party != null) {
            if (party.size() > mode.teamSize()) {
                plugin.messages().send(player, "queue.party-too-big",
                        "size", party.size(), "mode", mode.display(), "max", mode.teamSize());
                return;
            }
            for (UUID member : party.members()) {
                Player online = Bukkit.getPlayer(member);
                if (online == null) {
                    plugin.messages().send(player, "queue.member-offline");
                    return;
                }
                if (api.games() != null && api.games().byPlayer(member).isPresent()) {
                    plugin.messages().send(player, "queue.member-in-game", "player", online.getName());
                    return;
                }
                if (inQueue(member)) {
                    plugin.messages().send(player, "queue.member-queued", "player", online.getName());
                    return;
                }
                group.add(member);
            }
        }

        GameQueue queue = queue(mode, variant);
        if (settings != null) {
            queue.settings(settings.copy());
        } else if (queue.settings() == null) {
            queue.settings(GameSettings.defaults(mode));
        }
        String partyId = party == null ? null : party.id();
        for (UUID member : group) {
            int rating = 1000;
            if (api != null && api.stats() != null) {
                try {
                    rating = api.stats().rating(member);
                } catch (Throwable ignored) {
                    rating = 1000;
                }
            }
            queue.add(new QueueEntry(member, partyId, rating));
            membership.put(member, queue.key());
        }
        for (UUID member : group) {
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                plugin.messages().send(online, "queue.joined", "mode", mode.colored(), "variant", variant.colored());
            }
        }
        broadcastCount(queue);
        if (queue.size() >= minPlayers(queue) && !queue.countingDown()) {
            beginCountdown(queue);
        }
    }

    @Override
    public void leave(Player player) {
        if (player == null) {
            return;
        }
        if (!inQueue(player.getUniqueId())) {
            plugin.messages().send(player, "queue.not-queued");
            return;
        }
        leave(player.getUniqueId());
        plugin.messages().send(player, "queue.left");
    }

    @Override
    public void leave(UUID player) {
        if (player == null) {
            return;
        }
        String key = membership.get(player);
        if (key == null) {
            return;
        }
        GameQueue queue = queues.get(key);
        membership.remove(player);
        if (queue == null) {
            return;
        }
        BwApi api = api();
        PartyView party = null;
        if (api != null && api.parties() != null) {
            party = api.parties().partyOf(player).orElse(null);
        }
        if (party != null && party.isLeader(player) && party.size() > 1) {
            for (UUID member : party.members()) {
                if (queue.remove(member)) {
                    membership.remove(member);
                    Player online = Bukkit.getPlayer(member);
                    if (online != null && !member.equals(player)) {
                        plugin.messages().send(online, "queue.left-party-leader");
                    }
                }
            }
        } else {
            queue.remove(player);
        }
        if (queue.size() < minPlayers(queue) && queue.countingDown()) {
            queue.resetCountdown();
            broadcast(queue, "queue.countdown-cancelled");
        }
        broadcastCount(queue);
    }

    @Override
    public boolean inQueue(UUID player) {
        return player != null && membership.containsKey(player);
    }

    @Override
    public int size(GameModeType mode, GameVariant variant) {
        if (mode == null || variant == null) {
            return 0;
        }
        return queue(mode, variant).size();
    }

    @Override
    public int totalWaiting() {
        return membership.size();
    }

    @Override
    public Collection<UUID> waiting(UUID player) {
        String key = player == null ? null : membership.get(player);
        GameQueue queue = key == null ? null : queues.get(key);
        return queue == null ? List.of() : queue.players();
    }

    @Override
    public Map<GameModeType, Integer> counts() {
        Map<GameModeType, Integer> counts = new EnumMap<>(GameModeType.class);
        for (GameQueue queue : queues.values()) {
            counts.merge(queue.mode(), queue.size(), Integer::sum);
        }
        return counts;
    }

    @Override
    public long waitSeconds(UUID player) {
        String key = player == null ? null : membership.get(player);
        GameQueue queue = key == null ? null : queues.get(key);
        if (queue == null) {
            return 0;
        }
        for (QueueEntry entry : queue.entries()) {
            if (entry.player().equals(player)) {
                return entry.waitSeconds();
            }
        }
        return 0;
    }

    @Override
    public void openMenu(Player player) {
        if (player == null) {
            return;
        }
        new QueueMenu(plugin).openLive(player);
    }

    // ---------------------------------------------------------------- internals

    private int minPlayers(GameQueue queue) {
        int config = Math.max(2, plugin.config().integer("queue.min-players", 2));
        int needed = Math.max(2, queue.mode().teamSize() * 2);
        return Math.min(queue.mode().maxPlayers(), Math.max(config, needed));
    }

    private int maxPlayers(GameQueue queue) {
        return Math.max(minPlayers(queue), queue.mode().maxPlayers());
    }

    public void tick() {
        for (GameQueue queue : queues.values()) {
            try {
                tickQueue(queue);
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING, "Erreur dans la file " + queue.key(), throwable);
                queue.resetCountdown();
            }
        }
        expandRatedWindows();
    }

    private void tickQueue(GameQueue queue) {
        List<UUID> offline = new ArrayList<>();
        for (UUID player : queue.players()) {
            if (Bukkit.getPlayer(player) == null) {
                offline.add(player);
            }
        }
        for (UUID player : offline) {
            queue.remove(player);
            membership.remove(player);
        }

        if (queue.size() == 0) {
            queue.resetCountdown();
            return;
        }

        if (queue.variant() == GameVariant.RATED) {
            long timeout = plugin.config().integer("matchmaking.rated.queue-timeout-seconds", 300);
            if (queue.longestWaitSeconds() > timeout) {
                broadcast(queue, "queue.timeout");
                for (UUID player : queue.players()) {
                    membership.remove(player);
                }
                queue.players().forEach(queue::remove);
                queue.resetCountdown();
                return;
            }
        }

        int min = minPlayers(queue);
        if (queue.size() < min) {
            if (queue.countingDown()) {
                queue.resetCountdown();
                broadcast(queue, "queue.countdown-cancelled");
            }
            return;
        }
        if (!queue.countingDown()) {
            beginCountdown(queue);
            return;
        }
        long left = queue.countdownSecondsLeft();
        if (left != queue.lastAnnouncedSecond()) {
            queue.lastAnnouncedSecond((int) left);
            if (left <= 5 || left % 5 == 0) {
                broadcast(queue, "queue.countdown", "seconds", left);
            }
        }
        if (queue.countdownExpired()) {
            launch(queue);
        }
    }

    private void beginCountdown(GameQueue queue) {
        int seconds = Math.max(3, plugin.config().integer("queue.countdown-seconds", 15));
        queue.startCountdown(seconds * 1000L);
        broadcast(queue, "queue.countdown-started", "seconds", seconds, "mode", queue.mode().colored());
    }

    private void launch(GameQueue queue) {
        queue.resetCountdown();
        int min = minPlayers(queue);
        int max = maxPlayers(queue);
        List<Candidate> candidates = new ArrayList<>();
        for (QueueEntry entry : queue.entries()) {
            candidates.add(new Candidate(entry.player(), entry.partyId(), entry.rating(), entry.joinedAt()));
        }
        List<UUID> selected = matchmaking.select(queue.variant(), candidates, min, max);
        if (selected.size() < min) {
            broadcast(queue, "queue.match-waiting");
            return;
        }
        BwApi api = api();
        if (api == null || api.games() == null || api.arenas() == null) {
            broadcast(queue, "queue.unavailable");
            return;
        }
        GameSettings settings = queue.settings() == null
                ? GameSettings.defaults(queue.mode()) : queue.settings().copy();
        settings.startingCountdownSeconds = Math.max(5,
                plugin.config().integer("queue.countdown-seconds", 15));
        ThemeId theme = ThemeId.MEDIEVAL;
        try {
            if (api.maps() != null) {
                Optional<ThemeId> vote = api.maps().winningTheme();
                theme = vote.orElseGet(api.maps()::nextRotationTheme);
            }
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.FINE, "Theme par defaut utilise", throwable);
        }
        if (theme == null) {
            theme = ThemeId.MEDIEVAL;
        }
        settings.theme = theme.name();

        Arena arena = null;
        long start = System.nanoTime();
        try {
            arena = api.arenas().allocate(queue.mode(), theme, settings.arena, settings).orElse(null);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Allocation d'arene impossible", throwable);
        }
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        if (arena == null) {
            broadcast(queue, "queue.no-arena", "theme", theme.display());
            return;
        }
        for (UUID player : selected) {
            queue.remove(player);
            membership.remove(player);
        }
        try {
            api.games().create(arena, queue.mode(), queue.variant(), settings, selected);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Creation de partie impossible", throwable);
            try {
                api.arenas().release(arena);
            } catch (Throwable ignored) {
                // rien de plus
            }
            broadcast(queue, "queue.unavailable");
            return;
        }
        if (api.maps() != null) {
            try {
                api.maps().recordPlayed(theme);
                api.maps().resetVotes();
            } catch (Throwable ignored) {
                // non bloquant
            }
        }
        for (UUID player : selected) {
            Player online = Bukkit.getPlayer(player);
            if (online != null) {
                plugin.messages().send(online, "queue.match-found",
                        "theme", theme.colored(), "players", selected.size());
            }
        }
        Bukkit.getPluginManager().callEvent(new MatchFoundEvent(selected, queue.mode(), queue.variant()));
        plugin.getLogger().info("Partie lancee: " + queue.key() + " (" + selected.size()
                + " joueurs, arene " + arena.name + ", generation " + elapsedMs + " ms)");
    }

    /** Elargit et affiche la fenetre de recherche des files classees. */
    public void expandRatedWindows() {
        for (GameQueue queue : queues.values()) {
            if (queue.variant() != GameVariant.RATED || queue.size() == 0) {
                continue;
            }
            int window = matchmaking.currentWindow(queue.longestWaitSeconds());
            Integer previous = lastRatedWindow.put(queue.key(), window);
            if (previous == null || window != previous) {
                broadcast(queue, "queue.rated-window", "window", window);
            }
        }
    }

    private void broadcastCount(GameQueue queue) {
        for (UUID player : queue.players()) {
            Player online = Bukkit.getPlayer(player);
            if (online != null) {
                plugin.messages().send(online, "queue.position",
                        "count", queue.size(), "min", minPlayers(queue));
                showQueueTitle(online, queue);
            }
        }
    }

    /** Sous-titre indiquant la file en cours (mode et variante). */
    private void showQueueTitle(Player player, GameQueue queue) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            fr.chiasse.bedwars.i18n.Language language = plugin.messages().languageOf(player);
            player.showTitle(Title.title(
                    Text.c(plugin.messages().get(language, "queue.title")),
                    Text.c(plugin.messages().get(language, "queue.subtitle",
                            "mode", queue.mode().display(),
                            "variant", queue.variant().display(),
                            "count", queue.size(),
                            "min", minPlayers(queue)))));
        } catch (Throwable ignored) {
            // titre non bloquant (client ou API indisponible)
        }
    }

    private void broadcast(GameQueue queue, String key, Object... placeholders) {
        for (UUID player : queue.players()) {
            Player online = Bukkit.getPlayer(player);
            if (online != null) {
                plugin.messages().send(online, key, placeholders);
            }
        }
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        queues.clear();
        membership.clear();
        lastRatedWindow.clear();
    }

    public Map<String, String> messageDefaults() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("queue.rated-disabled", "&cLes parties classées sont désactivées.");
        map.put("queue.invalid-variant", "&cCette variante ne passe pas par la file d'attente.");
        map.put("queue.already-in-game", "&cTu es déjà dans une partie.");
        map.put("queue.already-queued", "&cTu es déjà en file d'attente.");
        map.put("queue.not-queued", "&7Tu n'es pas en file d'attente.");
        map.put("queue.party-too-big", "&cTa party ({size}) est trop grande pour le mode {mode} (max {max}/équipe).");
        map.put("queue.member-offline", "&cUn membre de ta party est hors ligne.");
        map.put("queue.member-in-game", "&f{player} &cest déjà dans une partie.");
        map.put("queue.member-queued", "&f{player} &cest déjà en file d'attente.");
        map.put("queue.joined", "&aRecherche lancée : &f{mode} &7- &f{variant}");
        map.put("queue.left", "&7Tu as quitté la file d'attente.");
        map.put("queue.left-party-leader", "&7Le chef de ta party a quitté la file.");
        map.put("queue.position", "&7File : &f{count}&7/&f{min} &7joueurs requis.");
        map.put("queue.countdown-started", "&ePartie trouvée ! Début dans &f{seconds}s &7({mode}&7).");
        map.put("queue.countdown", "&eDémarrage dans &f{seconds}s&e...");
        map.put("queue.countdown-cancelled", "&cCompte à rebours annulé : pas assez de joueurs.");
        map.put("queue.match-waiting", "&7Recherche de joueurs complémentaires...");
        map.put("queue.match-found", "&aPartie trouvée sur &f{theme}&a avec &f{players} &ajoueurs !");
        map.put("queue.no-arena", "&cImpossible de préparer une arène &f{theme}&c, nouvelle tentative...");
        map.put("queue.unavailable", "&cLe système de parties est indisponible pour le moment.");
        map.put("queue.timeout", "&cAucun adversaire trouvé. File d'attente quittée.");
        map.put("queue.rated-window", "&7Recherche élargie : écart de niveau autorisé &f±{window} &7MMR.");
        map.put("queue.menu-title", "&8» &cFiles d'attente");
        map.put("queue.menu-mode", "&f{mode} &7- &f{variant}");
        map.put("queue.menu-mode-lore", "&7En attente : &f{count}\n&7Temps estimé : &f{wait}\n\n&eClique pour rejoindre");
        map.put("queue.menu-leave", "&cQuitter la file");
        map.put("queue.menu-vote", "&eVoter pour une map");
        map.put("queue.menu-party", "&dTa party : &f{size} membre(s)");
        map.put("queue.title", "&c&lBedWars");
        map.put("queue.subtitle", "&fFile &e{mode} &7· &f{variant} &8- &7{count}&8/&7{min}");
        return map;
    }
}
