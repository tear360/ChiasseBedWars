package fr.chiasse.bedwars.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Lecture/écriture JSON atomique et tolérante aux fichiers corrompus.
 */
public final class JsonFile {

    public static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .serializeNulls()
            .create();

    public static final Type MAP_TYPE = new TypeToken<java.util.Map<String, Object>>() {
    }.getType();

    private JsonFile() {
    }

    public static <T> T read(Path path, Class<T> type, Supplier<T> fallback) {
        return read(path, (Type) type, fallback);
    }

    public static <T> T read(Path path, Type type, Supplier<T> fallback) {
        if (path == null || !Files.exists(path)) {
            return fallback.get();
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            T value = GSON.fromJson(reader, type);
            return value != null ? value : fallback.get();
        } catch (Exception exception) {
            backupCorrupt(path, exception);
            return fallback.get();
        }
    }

    public static void write(Path path, Object value) throws IOException {
        if (path == null) {
            return;
        }
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(value), StandardCharsets.UTF_8);
        try {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailure) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void backupCorrupt(Path path, Exception exception) {
        try {
            Path backup = path.resolveSibling(path.getFileName() + ".corrupt");
            Files.move(path, backup, StandardCopyOption.REPLACE_EXISTING);
            java.util.logging.Logger.getLogger("ChiasseBedWars").log(Level.WARNING,
                    "Fichier JSON corrompu deplace vers " + backup.getFileName(), exception);
        } catch (IOException ignored) {
            // rien de plus a faire
        }
    }
}
