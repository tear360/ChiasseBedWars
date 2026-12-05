package fr.chiasse.bedwars.replay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fr.chiasse.bedwars.model.ReplayMeta;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Sérialisation compressée et tolérante aux erreurs du format de replay.
 */
public final class ReplayFormat {

    public static final int VERSION = 1;

    private static final Logger LOGGER = Logger.getLogger("ChiasseBedWars");
    private static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .serializeNulls()
            .create();

    private ReplayFormat() {
    }

    public static void write(Path path, ReplayData data) throws IOException {
        if (path == null || data == null) {
            return;
        }
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try (OutputStream output = Files.newOutputStream(temp);
             GZIPOutputStream gzip = new GZIPOutputStream(output, 8192);
             Writer writer = new OutputStreamWriter(gzip, StandardCharsets.UTF_8)) {
            GSON.toJson(data, writer);
        }
        try {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailure) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static Optional<ReplayData> read(Path path) {
        if (path == null || !Files.exists(path)) {
            return Optional.empty();
        }
        try (Reader reader = new InputStreamReader(
                new GZIPInputStream(Files.newInputStream(path), 8192), StandardCharsets.UTF_8)) {
            ReplayData data = GSON.fromJson(reader, ReplayData.class);
            if (data == null) {
                quarantine(path, "contenu vide");
                return Optional.empty();
            }
            if (data.formatVersion > VERSION) {
                LOGGER.warning("Replay " + path.getFileName() + " version " + data.formatVersion
                        + " plus recente que " + VERSION + " : lecture en mode degrade.");
            }
            if (data.events == null) {
                data.events = new java.util.ArrayList<>();
            }
            if (data.snapshots == null) {
                data.snapshots = new java.util.ArrayList<>();
            }
            if (data.players == null) {
                data.players = new java.util.ArrayList<>();
            }
            return Optional.of(data);
        } catch (Exception exception) {
            quarantine(path, exception.getMessage());
            return Optional.empty();
        }
    }

    public static ReplayMeta metaOf(ReplayData data) {
        ReplayMeta meta = new ReplayMeta();
        meta.id = data.id;
        meta.gameId = data.gameId;
        meta.arena = data.arena;
        meta.theme = data.theme;
        meta.mode = data.mode;
        meta.variant = data.variant;
        meta.winnerTeam = data.winnerTeam;
        meta.startedAt = data.startedAt;
        meta.endedAt = data.endedAt;
        meta.formatVersion = data.formatVersion;
        meta.eventCount = data.events.size();
        meta.playerCount = data.players.size();
        for (ReplayData.PlayerInfo player : data.players) {
            if (player.uuid != null) {
                meta.playerIds.add(player.uuid);
            }
            if (player.name != null) {
                meta.playerNames.add(player.name);
            }
            if (player.winner && player.uuid != null) {
                meta.winners.add(player.uuid);
            }
        }
        return meta;
    }

    private static void quarantine(Path path, String reason) {
        try {
            Path corrupt = path.resolveSibling(path.getFileName() + ".corrupt");
            Files.move(path, corrupt, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.log(Level.WARNING, "Replay corrompu deplace vers " + corrupt.getFileName()
                    + " (" + reason + ")");
        } catch (IOException ignored) {
            LOGGER.log(Level.WARNING, "Replay illisible: " + path.getFileName());
        }
    }
}
