package fr.chiasse.bedwars.sheepwars.queue;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.PartyView;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import fr.chiasse.bedwars.sheepwars.SwContext;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.map.SwArena;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import fr.chiasse.bedwars.sheepwars.map.SwMapValidator;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Files SheepWars : une file par format (1v1 ... 8v8), respect des parties,
 * lancement des que le format est complet ou apres un delai de recherche.
 *
 * Chaque joueur choisit une variante (classique, rapide, chaos) : la variante
 * majoritaire de la selection lance la partie. Une generation de map en cours
 * ne bloque jamais le thread principal et retente au tick suivant si elle
 * echoue.
 */
public final class SwQueues {

    private final SwContext context;
    private final ChiasseBedWars plugin;
    private final Map<Integer, Set<UUID>> queues = new LinkedHashMap<>();
    private final Map<UUID, Long> joinedAt = new LinkedHashMap<>();
    private final Map<UUID, Integer> format = new LinkedHashMap<>();
    private final Map<UUID, SheepWarsConfig.Variant> variants = new LinkedHashMap<>();
    private final Set<Integer> pending = new LinkedHashSet<>();
    private final Map<Integer, Long> retryAt = new HashMap<>();
    private final Random random = new Random();
    private final Set<Integer> formats = new LinkedHashSet<>(List.of(1, 2, 3, 4, 5, 8));

    public SwQueues(SwContext context) {
        this.context = context;
        this.plugin = context.plugin;
        for (int size : formats) {
            queues.put(size, new LinkedHashSet<>());
        }
    }

    public Collection<Integer> formats() {
        return formats;
    }

    public void tick() {
        for (Map.Entry<Integer, Set<UUID>> entry : queues.entrySet()) {
            int teamSize = entry.getKey();
            if (pending.contains(teamSize)) {
                continue;
            }
            Long retry = retryAt.get(teamSize);
            if (retry != null && System.currentTimeMillis() < retry) {
                continue;
            }
            Set<UUID> waiting = entry.getValue();
            if (waiting.isEmpty()) {
                continue;
            }
            int needed = teamSize * 2;
            boolean full = waiting.size() >= needed;
            long oldest = System.currentTimeMillis();
            for (UUID uuid : waiting) {
                oldest = Math.min(oldest, joinedAt.getOrDefault(uuid, oldest));
            }
            boolean force = waiting.size() >= Math.max(2, context.config.minPlayers())
                    && System.currentTimeMillis() - oldest >= 45_000L;
            if (full || force) {
                start(teamSize, new ArrayList<>(waiting));
            }
        }
    }

    private void start(int teamSize, List<UUID> candidates) {
        // regroupe les joueurs par party pour ne pas les separer
        List<List<UUID>> groups = new ArrayList<>();
        Set<UUID> used = new LinkedHashSet<>();
        for (UUID uuid : candidates) {
            if (used.contains(uuid)) {
                continue;
            }
            List<UUID> group = new ArrayList<>();
            group.add(uuid);
            used.add(uuid);
            PartyView party = partyOf(uuid);
            if (party != null) {
                for (UUID member : party.members()) {
                    if (candidates.contains(member) && !used.contains(member)) {
                        group.add(member);
                        used.add(member);
                    }
                }
            }
            groups.add(group);
        }
        int max = teamSize * 2;
        List<UUID> selected = new ArrayList<>();
        for (List<UUID> group : groups) {
            if (selected.size() + group.size() > max) {
                continue;
            }
            selected.addAll(group);
        }
        if (selected.size() < Math.max(2, context.config.minPlayers())) {
            return;
        }
        SheepWarsConfig.Variant variant = variantOf(selected);
        pending.add(teamSize);
        prepareArena(teamSize).thenAccept(arena -> {
            pending.remove(teamSize);
            if (arena == null) {
                // Ne relance pas une generation a chaque seconde tant que la
                // cause (monde impossible a creer, validation...) persiste.
                retryAt.put(teamSize, System.currentTimeMillis() + 5_000L);
                plugin.getLogger().warning("SheepWars: aucune map disponible pour lancer une partie "
                        + teamSize + "v" + teamSize + " (nouvelle tentative dans 5s).");
                return;
            }
            retryAt.remove(teamSize);
            List<UUID> stillWaiting = new ArrayList<>();
            for (UUID uuid : selected) {
                if (inQueue(uuid) && context.sessions.byPlayer(uuid) == null) {
                    stillWaiting.add(uuid);
                }
            }
            if (stillWaiting.size() < Math.max(2, context.config.minPlayers())) {
                WorldService.of(plugin).deleteWorld(arena.world);
                return;
            }
            for (UUID uuid : stillWaiting) {
                leave(uuid, false);
            }
            SwSession session = context.sessions.start(arena, variant, teamSize, stillWaiting);
            if (session == null) {
                plugin.getLogger().warning("SheepWars: creation de partie impossible sur " + arena.name);
                WorldService.of(plugin).deleteWorld(arena.world);
            } else {
                plugin.getLogger().info("SheepWars: partie " + session.id() + " lancee sur "
                        + arena.name + " (" + stillWaiting.size() + " joueurs, " + variant + ").");
            }
        });
    }

    /** Variante la plus demandee par les joueurs selectionnes. */
    private SheepWarsConfig.Variant variantOf(Collection<UUID> players) {
        Map<SheepWarsConfig.Variant, Integer> counts = new HashMap<>();
        for (UUID uuid : players) {
            SheepWarsConfig.Variant variant = variants.getOrDefault(uuid, SheepWarsConfig.Variant.CLASSIC);
            counts.merge(variant, 1, Integer::sum);
        }
        SheepWarsConfig.Variant best = SheepWarsConfig.Variant.CLASSIC;
        int bestCount = 0;
        for (Map.Entry<SheepWarsConfig.Variant, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }

    private PartyView partyOf(UUID uuid) {
        try {
            if (plugin.core() != null && plugin.core().parties() != null) {
                return plugin.core().parties().partyOf(uuid).orElse(null);
            }
        } catch (Throwable ignored) {
            // parties indisponibles
        }
        return null;
    }

    /**
     * Choisit un template, ou lance une generation asynchrone si aucun
     * template n'existe. Le futur est complete sur le thread principal.
     */
    private CompletableFuture<SwArena> prepareArena(int teamSize) {
        List<SwArena> templates = new ArrayList<>(context.arenas.templates());
        if (!templates.isEmpty()) {
            SwArena template = templates.get(random.nextInt(templates.size()));
            SwArena instance = context.arenas.instantiate(template);
            if (instance != null) {
                instance.teamSize = teamSize;
                return CompletableFuture.completedFuture(instance);
            }
        }
        ThemeId theme = SwMapGenerator.sheepThemes()
                .get(random.nextInt(SwMapGenerator.sheepThemes().size()));
        long seed = ThreadLocalRandom.current().nextLong();
        String world = SwMapGenerator.worldName(theme, seed) + "_q" + System.currentTimeMillis() % 100000;
        return context.generator.generateAsync(theme, context.config, seed, 0, world)
                .thenApply(arena -> {
                    if (arena == null) {
                        return null;
                    }
                    arena.teamSize = teamSize;
                    SwMapValidator.Result result = context.validator.validate(arena);
                    if (!result.valid()) {
                        plugin.getLogger().warning("SheepWars: map generee rejetee\n" + result.report());
                        WorldService.of(plugin).deleteWorld(arena.world);
                        return null;
                    }
                    return arena;
                });
    }

    public boolean join(Player player, int teamSize) {
        return join(player, teamSize, SheepWarsConfig.Variant.CLASSIC);
    }

    public boolean join(Player player, int teamSize, SheepWarsConfig.Variant variant) {
        if (player == null || !formats.contains(teamSize)) {
            return false;
        }
        if (context.sessions.byPlayer(player.getUniqueId()) != null) {
            return false;
        }
        if (inQueue(player.getUniqueId())) {
            leave(player.getUniqueId(), true);
        }
        List<UUID> members = new ArrayList<>();
        members.add(player.getUniqueId());
        PartyView party = partyOf(player.getUniqueId());
        if (party != null && party.isLeader(player.getUniqueId())) {
            for (UUID member : party.members()) {
                if (member.equals(player.getUniqueId())) {
                    continue;
                }
                if (inQueue(member) || context.sessions.byPlayer(member) != null) {
                    continue;
                }
                members.add(member);
            }
        }
        long now = System.currentTimeMillis();
        SheepWarsConfig.Variant chosen = variant == null ? SheepWarsConfig.Variant.CLASSIC : variant;
        for (UUID member : members) {
            queues.computeIfAbsent(teamSize, key -> new LinkedHashSet<>()).add(member);
            joinedAt.put(member, now);
            format.put(member, teamSize);
            variants.put(member, chosen);
        }
        for (UUID member : members) {
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                plugin.messages().send(online, "sw.queue.joined", "format", teamSize + "v" + teamSize);
                showQueueTitle(online, teamSize);
                if (chosen != SheepWarsConfig.Variant.CLASSIC) {
                    online.sendMessage(fr.chiasse.bedwars.util.Text.c("&7Variante : &b" + chosen.display()));
                }
            }
        }
        // Met a jour le compteur affiche aux joueurs deja en file.
        for (UUID waiting : queues.getOrDefault(teamSize, Set.of())) {
            if (members.contains(waiting)) {
                continue;
            }
            Player online = Bukkit.getPlayer(waiting);
            if (online != null) {
                showQueueTitle(online, teamSize);
            }
        }
        return true;
    }

    /** Sous-titre indiquant la file SheepWars en cours. */
    private void showQueueTitle(Player player, int teamSize) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            player.showTitle(Title.title(
                    fr.chiasse.bedwars.util.Text.c(plugin.messages().get("sw.queue.title")),
                    fr.chiasse.bedwars.util.Text.c(plugin.messages().get("sw.queue.subtitle",
                            "format", teamSize + "v" + teamSize,
                            "count", size(teamSize),
                            "needed", teamSize * 2))));
        } catch (Throwable ignored) {
            // titre non bloquant
        }
    }

    public boolean inQueue(UUID uuid) {
        return uuid != null && format.containsKey(uuid);
    }

    public void leave(UUID uuid, boolean notify) {
        if (uuid == null) {
            return;
        }
        Integer teamSize = format.remove(uuid);
        if (teamSize != null) {
            Set<UUID> queue = queues.get(teamSize);
            if (queue != null) {
                queue.remove(uuid);
            }
        }
        joinedAt.remove(uuid);
        variants.remove(uuid);
        if (notify) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                plugin.messages().send(player, "sw.queue.left");
            }
        }
    }

    public void leaveAll() {
        queues.values().forEach(Set::clear);
        joinedAt.clear();
        format.clear();
        variants.clear();
        pending.clear();
        retryAt.clear();
    }

    public int size(int teamSize) {
        Set<UUID> queue = queues.get(teamSize);
        return queue == null ? 0 : queue.size();
    }

    public int total() {
        int total = 0;
        for (Set<UUID> queue : queues.values()) {
            total += queue.size();
        }
        return total;
    }

    public int formatOf(UUID uuid) {
        return format.getOrDefault(uuid, 0);
    }

    public SheepWarsConfig.Variant variantOf(UUID uuid) {
        return variants.getOrDefault(uuid, SheepWarsConfig.Variant.CLASSIC);
    }

    public long waitSeconds(UUID uuid) {
        Long since = joinedAt.get(uuid);
        return since == null ? 0 : (System.currentTimeMillis() - since) / 1000L;
    }

    /** Cree une partie privee avec une map precise et les joueurs fournis. */
    public SwSession startPrivate(SwArena arena, SheepWarsConfig.Variant variant, int teamSize,
                                  Collection<UUID> players) {
        if (arena == null) {
            return null;
        }
        for (UUID uuid : players) {
            leave(uuid, false);
        }
        return context.sessions.start(arena, variant, teamSize, players);
    }
}
