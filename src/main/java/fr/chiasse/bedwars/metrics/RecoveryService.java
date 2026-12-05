package fr.chiasse.bedwars.metrics;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Procedure de recuperation apres crash.
 *
 * IMPORTANT : les mondes d'arene ne sont jamais supprimes ici. Ils peuvent
 * contenir des maps sauvegardees, donc le nettoyage est delegue a
 * ArenaService.cleanupOrphans() qui connait les mondes proteges.
 * Seuls les mondes de replay (temporaires par nature) sont supprimes.
 */
public final class RecoveryService {

    public record RecoveryReport(int replayWorldsDeleted, int filesDeleted, int gamesStopped, String message) {
    }

    private final ChiasseBedWars plugin;

    public RecoveryService(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public RecoveryReport run() {
        int replayWorldsDeleted = deleteOrphanReplayWorlds();
        int filesDeleted = deleteTempFiles();
        int gamesStopped = stopPhantomGames();
        cleanArenaOrphans();

        String message = replayWorldsDeleted + " monde(s) de replay, "
                + filesDeleted + " fichier(s) temporaire(s), "
                + gamesStopped + " partie(s) fantome(s)";
        plugin.getLogger().info("Recuperation terminee : " + message);
        return new RecoveryReport(replayWorldsDeleted, filesDeleted, gamesStopped, message);
    }

    private void cleanArenaOrphans() {
        if (!Services.ready()) {
            return;
        }
        try {
            Services.api().arenas().cleanupOrphans();
        } catch (Exception exception) {
            plugin.getLogger().fine("Recuperation : nettoyage des arenes ignore ("
                    + exception.getMessage() + ")");
        }
    }

    private int deleteOrphanReplayWorlds() {
        Path container = Bukkit.getWorldContainer().toPath();
        if (!Files.isDirectory(container)) {
            return 0;
        }
        int deleted = 0;
        try (Stream<Path> stream = Files.list(container)) {
            List<Path> candidates = stream
                    .filter(Files::isDirectory)
                    .filter(path -> isReplayWorld(path.getFileName().toString()))
                    .toList();
            for (Path path : candidates) {
                String name = path.getFileName().toString();
                if (Bukkit.getWorld(name) != null) {
                    continue;
                }
                if (deleteDirectory(path)) {
                    deleted++;
                }
            }
        } catch (IOException exception) {
            plugin.getLogger().warning("Recuperation : lecture du dossier des mondes impossible: "
                    + exception.getMessage());
        }
        return deleted;
    }

    private static boolean isReplayWorld(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.startsWith("bwreplay_") || lower.startsWith("bw_replay_");
    }

    private int deleteTempFiles() {
        Path data = plugin.getDataFolder().toPath();
        if (!Files.isDirectory(data)) {
            return 0;
        }
        int deleted = 0;
        try (Stream<Path> stream = Files.walk(data, 4)) {
            List<Path> temps = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".tmp"))
                    .toList();
            for (Path path : temps) {
                try {
                    Files.deleteIfExists(path);
                    deleted++;
                } catch (IOException ignored) {
                    // fichier verrouille, on retentera au prochain demarrage
                }
            }
        } catch (IOException exception) {
            plugin.getLogger().warning("Recuperation : nettoyage des .tmp impossible: " + exception.getMessage());
        }
        return deleted;
    }

    private int stopPhantomGames() {
        if (!Services.ready()) {
            return 0;
        }
        try {
            int active = Services.api().games().all().size();
            if (active > 0) {
                Services.api().games().stopAll("recuperation apres redemarrage");
                return active;
            }
        } catch (Exception exception) {
            plugin.getLogger().fine("Recuperation : aucune partie a arreter (" + exception.getMessage() + ")");
        }
        return 0;
    }

    static boolean deleteDirectory(Path path) {
        if (path == null || !Files.exists(path)) {
            return false;
        }
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder()).forEach(entry -> {
                try {
                    Files.deleteIfExists(entry);
                } catch (IOException ignored) {
                    // fichier verrouille par le systeme
                }
            });
            return !Files.exists(path);
        } catch (IOException exception) {
            return false;
        }
    }
}
