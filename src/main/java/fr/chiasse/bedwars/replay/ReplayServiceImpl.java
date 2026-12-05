package fr.chiasse.bedwars.replay;

import com.google.gson.reflect.TypeToken;
import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.ReplayRecorder;
import fr.chiasse.bedwars.api.ReplayService;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.ReplayMeta;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Service de replays : indexation asynchrone, stockage compressé et
 * orchestration des sessions de visionnage.
 */
public final class ReplayServiceImpl implements ReplayService {

    private static final Type INDEX_TYPE = new TypeToken<List<ReplayMeta>>() {
    }.getType();
    private static final Type FAVORITES_TYPE = new TypeToken<Map<String, List<String>>>() {
    }.getType();

    private final ChiasseBedWars plugin;
    private final Path directory;
    private final Path indexFile;
    private final Path favoritesFile;
    private final Map<String, ReplayMeta> index = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> favorites = new ConcurrentHashMap<>();
    private final Map<UUID, ReplayPlayer> sessions = new ConcurrentHashMap<>();
    private final ExecutorService io;
    private volatile boolean started;

    public ReplayServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.directory = plugin.getDataFolder().toPath().resolve("replays");
        this.indexFile = directory.resolve("index.json");
        this.favoritesFile = directory.resolve("favorites.json");
        this.io = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "ChiasseBW-Replays");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Impossible de creer le dossier des replays", exception);
        }
        loadIndex();
        loadFavorites();
        this.started = true;
        plugin.getLogger().info("Replays: " + index.size() + " enregistrement(s) indexe(s).");
        io.execute(this::rebuildMissingIndex);
    }

    private void loadIndex() {
        List<ReplayMeta> loaded = JsonFile.read(indexFile, INDEX_TYPE, ArrayList::new);
        for (ReplayMeta meta : loaded) {
            if (meta != null && meta.id != null) {
                index.put(meta.id, meta);
            }
        }
    }

    private void loadFavorites() {
        Map<String, List<String>> raw = JsonFile.read(favoritesFile, FAVORITES_TYPE, HashMap::new);
        for (Map.Entry<String, List<String>> entry : raw.entrySet()) {
            try {
                UUID owner = UUID.fromString(entry.getKey());
                favorites.put(owner, new LinkedHashSet<>(entry.getValue()));
            } catch (IllegalArgumentException ignored) {
                // cle invalide
            }
        }
    }

    /** Complete l'index pour les fichiers presents mais non indexes. */
    private void rebuildMissingIndex() {
        if (!Files.isDirectory(directory)) {
            return;
        }
        boolean changed = false;
        try (var stream = Files.list(directory)) {
            List<Path> files = stream
                    .filter(path -> path.getFileName().toString().endsWith(".bwr.gz"))
                    .toList();
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                String id = fileName.substring(0, fileName.length() - ".bwr.gz".length());
                if (index.containsKey(id)) {
                    continue;
                }
                Optional<ReplayData> data = ReplayFormat.read(file);
                if (data.isEmpty()) {
                    continue;
                }
                ReplayMeta meta = ReplayFormat.metaOf(data.get());
                meta.id = id;
                meta.sizeBytes = sizeOf(file);
                index.put(id, meta);
                changed = true;
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Indexation des replays incomplete", exception);
        }
        if (changed) {
            saveIndex();
        }
    }

    private long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException exception) {
            return 0;
        }
    }

    private void saveIndex() {
        List<ReplayMeta> snapshot = new ArrayList<>(index.values());
        snapshot.sort(Comparator.comparingLong((ReplayMeta meta) -> meta.endedAt).reversed());
        try {
            JsonFile.write(indexFile, snapshot);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Sauvegarde de l'index des replays impossible", exception);
        }
    }

    private void saveFavorites() {
        Map<String, List<String>> raw = new LinkedHashMap<>();
        for (Map.Entry<UUID, Set<String>> entry : favorites.entrySet()) {
            raw.put(entry.getKey().toString(), new ArrayList<>(entry.getValue()));
        }
        try {
            JsonFile.write(favoritesFile, raw);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Sauvegarde des favoris de replay impossible", exception);
        }
    }

    // ---------------------------------------------------------------- service

    @Override
    public boolean enabled() {
        if (!started || !plugin.config().module("replays")) {
            return false;
        }
        long threshold = plugin.config().longValue("replays.disable-below-free-memory-mb", 400);
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        long freeMb = (runtime.maxMemory() - used) / (1024L * 1024L);
        return freeMb >= threshold;
    }

    @Override
    public ReplayRecorder start(String gameId, Map<String, Object> metadata) {
        if (!enabled()) {
            return new NoopRecorder(gameId);
        }
        long maxBytes = plugin.config().longValue("replays.max-replay-mb", 8) * 1024L * 1024L;
        return new ReplayRecorderImpl(gameId, metadata, maxBytes, this::enqueueSave);
    }

    @Override
    public void finish(ReplayRecorder recorder, GameSummary summary) {
        if (recorder == null || !recorder.active()) {
            return;
        }
        try {
            recorder.finish(summary);
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Echec de finalisation d'un replay", exception);
            recorder.abort("erreur de finalisation");
        }
    }

    private void enqueueSave(ReplayData data) {
        if (data == null || !plugin.config().module("replays")) {
            return;
        }
        // Identifiant unique par enregistrement, meme si la partie est rejouee.
        data.id = newId();
        io.execute(() -> persist(data));
    }

    private String newId() {
        return "r" + Long.toHexString(System.currentTimeMillis())
                + Integer.toHexString(ThreadLocalRandom.current().nextInt(0xFFFF));
    }

    private void persist(ReplayData data) {
        try {
            Path file = file(data.id);
            ReplayFormat.write(file, data);
            ReplayMeta meta = ReplayFormat.metaOf(data);
            meta.id = data.id;
            meta.sizeBytes = sizeOf(file);
            index.put(meta.id, meta);
            saveIndex();
            enforceGlobalLimit();
            plugin.getLogger().info("Replay enregistre: " + data.id + " (" + meta.sizeBytes / 1024 + " Ko, "
                    + meta.eventCount + " evenements)");
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Echec de sauvegarde du replay " + data.id, exception);
        }
    }

    private void enforceGlobalLimit() {
        long limit = plugin.config().longValue("replays.max-size-mb", 512) * 1024L * 1024L;
        long total = index.values().stream().mapToLong(meta -> meta.sizeBytes).sum();
        if (total <= limit) {
            return;
        }
        List<ReplayMeta> ordered = new ArrayList<>(index.values());
        ordered.sort(Comparator.comparingLong(meta -> meta.endedAt));
        for (ReplayMeta meta : ordered) {
            if (total <= limit) {
                break;
            }
            total -= meta.sizeBytes;
            deleteFile(meta.id);
            index.remove(meta.id);
        }
        saveIndex();
    }

    private Path file(String replayId) {
        return directory.resolve(replayId + ".bwr.gz");
    }

    private void deleteFile(String replayId) {
        try {
            Files.deleteIfExists(file(replayId));
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Suppression du replay " + replayId + " impossible", exception);
        }
    }

    @Override
    public List<ReplayMeta> listFor(UUID player, String filter, int limit) {
        if (player == null) {
            return List.of();
        }
        String normalized = filter == null ? "all" : filter.toLowerCase();
        Set<String> favouriteIds = favorites.getOrDefault(player, Set.of());
        List<ReplayMeta> result = new ArrayList<>();
        for (ReplayMeta meta : index.values()) {
            if (!meta.involves(player)) {
                continue;
            }
            boolean won = meta.winners.contains(player.toString());
            meta.wonByOwner = won;
            switch (normalized) {
                case "wins" -> {
                    if (!won) {
                        continue;
                    }
                }
                case "losses" -> {
                    if (won) {
                        continue;
                    }
                }
                case "favorites" -> {
                    if (!favouriteIds.contains(meta.id)) {
                        continue;
                    }
                }
                default -> {
                    // tous
                }
            }
            result.add(meta);
        }
        result.sort(Comparator.comparingLong((ReplayMeta meta) -> meta.endedAt).reversed());
        if (limit > 0 && result.size() > limit) {
            return new ArrayList<>(result.subList(0, limit));
        }
        return result;
    }

    @Override
    public List<ReplayMeta> recent(int limit) {
        List<ReplayMeta> all = new ArrayList<>(index.values());
        all.sort(Comparator.comparingLong((ReplayMeta meta) -> meta.endedAt).reversed());
        if (limit > 0 && all.size() > limit) {
            return new ArrayList<>(all.subList(0, limit));
        }
        return all;
    }

    @Override
    public void openMenu(Player viewer) {
        if (viewer == null) {
            return;
        }
        if (!plugin.config().module("replays")) {
            plugin.messages().send(viewer, "replay.disabled");
            return;
        }
        new ReplayMenu(this, plugin, "all", 0).open(viewer);
    }

    @Override
    public boolean play(Player viewer, String replayId) {
        if (viewer == null || replayId == null) {
            return false;
        }
        ReplayMeta meta = index.get(replayId);
        Path file = file(replayId);
        if (meta == null || !Files.exists(file)) {
            plugin.messages().send(viewer, "replay.not-found");
            return false;
        }
        if (inActiveGame(viewer)) {
            plugin.messages().send(viewer, "replay.in-game");
            return false;
        }
        stop(viewer);
        plugin.messages().send(viewer, "replay.loading");
        io.execute(() -> {
            Optional<ReplayData> data = ReplayFormat.read(file);
            if (data.isEmpty()) {
                index.remove(replayId);
                saveIndex();
                plugin.tasks().run(() -> plugin.messages().send(viewer, "replay.corrupted"));
                return;
            }
            plugin.tasks().run(() -> {
                if (!viewer.isOnline()) {
                    return;
                }
                try {
                    ReplayPlayer player = new ReplayPlayer(this, viewer, data.get(), replayId);
                    sessions.put(viewer.getUniqueId(), player);
                    player.start();
                } catch (Exception exception) {
                    plugin.getLogger().log(Level.WARNING, "Lecture du replay " + replayId + " impossible", exception);
                    plugin.messages().send(viewer, "replay.playback-error");
                }
            });
        });
        return true;
    }

    private boolean inActiveGame(Player viewer) {
        try {
            if (!fr.chiasse.bedwars.services.Services.ready()) {
                return false;
            }
            var games = fr.chiasse.bedwars.services.Services.api().games();
            return games != null && games.byPlayer(viewer.getUniqueId()).isPresent();
        } catch (Exception exception) {
            return false;
        }
    }

    @Override
    public void stop(Player viewer) {
        if (viewer == null) {
            return;
        }
        toStop(viewer.getUniqueId());
    }

    public void toStop(UUID viewerId) {
        ReplayPlayer player = sessions.remove(viewerId);
        if (player != null) {
            player.close();
        }
    }

    @Override
    public boolean playing(UUID viewer) {
        return viewer != null && sessions.containsKey(viewer);
    }

    public ReplayPlayer session(UUID viewer) {
        return viewer == null ? null : sessions.get(viewer);
    }

    public void sessionClosed(UUID viewer) {
        sessions.remove(viewer);
    }

    @Override
    public void setFavorite(UUID player, String replayId, boolean favorite) {
        if (player == null || replayId == null || !index.containsKey(replayId)) {
            return;
        }
        Set<String> set = favorites.computeIfAbsent(player, key -> new LinkedHashSet<>());
        if (favorite) {
            set.add(replayId);
        } else {
            set.remove(replayId);
        }
        saveFavorites();
    }

    public boolean isFavorite(UUID player, String replayId) {
        return player != null && favorites.getOrDefault(player, Set.of()).contains(replayId);
    }

    @Override
    public boolean delete(UUID owner, String replayId) {
        ReplayMeta meta = index.get(replayId);
        if (meta == null || owner == null || !meta.involves(owner)) {
            return false;
        }
        ReplayPlayer active = sessions.get(owner);
        if (active != null && active.replayId().equals(replayId)) {
            active.close();
        }
        deleteFile(replayId);
        index.remove(replayId);
        for (Set<String> set : favorites.values()) {
            set.remove(replayId);
        }
        saveIndex();
        saveFavorites();
        return true;
    }

    @Override
    public void purgeExpired() {
        int days = plugin.config().integer("replays.expire-days", 14);
        if (days <= 0) {
            return;
        }
        long cutoff = System.currentTimeMillis() - days * 86_400_000L;
        List<String> removed = new ArrayList<>();
        for (ReplayMeta meta : new ArrayList<>(index.values())) {
            if (meta.endedAt > 0 && meta.endedAt < cutoff) {
                removed.add(meta.id);
            }
        }
        for (String id : removed) {
            deleteFile(id);
            index.remove(id);
        }
        if (!removed.isEmpty()) {
            saveIndex();
            saveFavorites();
            plugin.getLogger().info("Replays expires supprimes: " + removed.size());
        }
    }

    @Override
    public void shutdown() {
        for (UUID viewer : new ArrayList<>(sessions.keySet())) {
            ReplayPlayer player = sessions.remove(viewer);
            if (player != null) {
                player.close();
            }
        }
        saveIndex();
        saveFavorites();
        io.shutdown();
        try {
            if (!io.awaitTermination(8, TimeUnit.SECONDS)) {
                io.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        started = false;
    }

    // ------------------------------------------------------------- accesseurs

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public Path directory() {
        return directory;
    }

    public ReplayMeta meta(String id) {
        return id == null ? null : index.get(id);
    }

    public int count() {
        return index.size();
    }

    public Map<String, ReplayMeta> indexView() {
        return Collections.unmodifiableMap(index);
    }

    /**
     * Exporte un replay vers un fichier JSON decompresse, pour un outil externe.
     * L'index et l'autorisation sont verifies avant toute lecture.
     */
    public boolean export(UUID owner, String replayId, Path target) {
        ReplayMeta meta = index.get(replayId);
        if (meta == null || owner == null || !meta.involves(owner) || target == null) {
            return false;
        }
        Optional<ReplayData> data = ReplayFormat.read(file(replayId));
        if (data.isEmpty()) {
            return false;
        }
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(target, fr.chiasse.bedwars.data.JsonFile.GSON.toJson(data.get()),
                    java.nio.charset.StandardCharsets.UTF_8);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Export du replay " + replayId + " impossible", exception);
            return false;
        }
    }

    /** Enregistreur inactif lorsque les replays sont desactives. */
    private static final class NoopRecorder implements ReplayRecorder {
        private final String gameId;

        private NoopRecorder(String gameId) {
            this.gameId = gameId;
        }

        @Override
        public String gameId() {
            return gameId;
        }

        @Override
        public boolean active() {
            return false;
        }

        @Override
        public void log(String type, Map<String, Object> data) {
        }

        @Override
        public void position(UUID player, Location location) {
        }

        @Override
        public void snapshot(UUID player, String type, Map<String, Object> data) {
        }

        @Override
        public void finish(GameSummary summary) {
        }

        @Override
        public void abort(String reason) {
        }

        @Override
        public long sizeEstimate() {
            return 0;
        }
    }
}
