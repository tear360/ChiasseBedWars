package fr.chiasse.bedwars.data;

import fr.chiasse.bedwars.ChiasseBedWars;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Cache de profils + sauvegarde asynchrone (une seule thread d'écriture)
 * pour ne jamais bloquer le thread principal.
 */
public final class ProfileStore {

    private final ChiasseBedWars plugin;
    private final Path directory;
    private final Map<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();
    private final ExecutorService io;
    private volatile boolean closed;

    public ProfileStore(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.directory = plugin.getDataFolder().toPath().resolve("players");
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Impossible de creer le dossier des profils", exception);
        }
        this.io = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ChiasseBW-Profiles");
            thread.setDaemon(true);
            return thread;
        });
    }

    public ProfileStore(ChiasseBedWars plugin, Path directory) {
        this.plugin = plugin;
        this.directory = directory;
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Impossible de creer le dossier des profils", exception);
        }
        this.io = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ChiasseBW-Profiles");
            thread.setDaemon(true);
            return thread;
        });
    }

    private Path file(UUID id) {
        return directory.resolve(id + ".json");
    }

    public PlayerProfile get(UUID id) {
        return get(id, null);
    }

    public PlayerProfile get(UUID id, String knownName) {
        if (id == null) {
            return null;
        }
        PlayerProfile cached = cache.get(id);
        if (cached != null) {
            if (knownName != null && !knownName.equals(cached.name)) {
                cached.name = knownName;
                cached.dirty = true;
            }
            return cached;
        }
        PlayerProfile loaded = JsonFile.read(file(id), PlayerProfile.class,
                () -> new PlayerProfile(id, knownName == null ? "Joueur" : knownName));
        if (loaded.uuid == null) {
            loaded.uuid = id.toString();
        }
        if (loaded.name == null || loaded.name.equals("Joueur")) {
            if (knownName != null) {
                loaded.name = knownName;
            }
        }
        cache.put(id, loaded);
        return loaded;
    }

    public PlayerProfile findLoaded(UUID id) {
        return id == null ? null : cache.get(id);
    }

    public Collection<PlayerProfile> loaded() {
        return cache.values();
    }

    public void markDirty(PlayerProfile profile) {
        if (profile != null) {
            profile.lastSeen = System.currentTimeMillis();
            profile.dirty = true;
        }
    }

    public void save(PlayerProfile profile) {
        if (profile == null || profile.uuid == null) {
            return;
        }
        PlayerProfile copy = profile;
        io.execute(() -> write(copy));
    }

    public void saveAndUnload(UUID id) {
        PlayerProfile profile = cache.remove(id);
        if (profile != null) {
            io.execute(() -> write(profile));
        }
    }

    private void write(PlayerProfile profile) {
        if (closed && !plugin.isEnabled()) {
            // dernier passage : on ecrit quand meme pour ne rien perdre
        }
        try {
            JsonFile.write(file(UUID.fromString(profile.uuid)), profile);
            profile.dirty = false;
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Echec de sauvegarde du profil " + profile.name, exception);
        }
    }

    public void flush() {
        for (PlayerProfile profile : cache.values()) {
            if (profile.dirty) {
                save(profile);
            }
        }
    }

    /** Tous les profils du disque (classements hors-ligne). */
    public List<PlayerProfile> scanAll() {
        List<PlayerProfile> result = new ArrayList<>();
        if (!Files.isDirectory(directory)) {
            return result;
        }
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(path -> {
                try {
                    UUID id = UUID.fromString(path.getFileName().toString().replace(".json", ""));
                    PlayerProfile profile = cache.get(id);
                    if (profile == null) {
                        profile = JsonFile.read(path, PlayerProfile.class, () -> null);
                    }
                    if (profile != null) {
                        result.add(profile);
                    }
                } catch (IllegalArgumentException ignored) {
                    // nom de fichier non conforme
                }
            });
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Lecture des profils impossible", exception);
        }
        return result;
    }

    public void shutdown() {
        closed = true;
        flush();
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                io.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
