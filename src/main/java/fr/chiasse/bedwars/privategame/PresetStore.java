package fr.chiasse.bedwars.privategame;

import com.google.gson.reflect.TypeToken;
import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.GameSettings;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Presets de configuration de partie privee, stockes par joueur.
 */
public final class PresetStore {

    public static final int MAX_PRESETS = 9;
    private static final Type TYPE = new TypeToken<Map<String, GameSettings>>() {
    }.getType();

    private final ChiasseBedWars plugin;
    private final Path directory;
    private final Map<UUID, Map<String, GameSettings>> cache = new HashMap<>();

    public PresetStore(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.directory = plugin.getDataFolder().toPath().resolve("presets");
    }

    private Path file(UUID owner) {
        return directory.resolve(owner + ".json");
    }

    public Map<String, GameSettings> list(UUID owner) {
        return new LinkedHashMap<>(load(owner));
    }

    public GameSettings get(UUID owner, String name) {
        return load(owner).get(name);
    }

    public boolean save(UUID owner, String name, GameSettings settings) {
        if (owner == null || name == null || name.isBlank() || settings == null) {
            return false;
        }
        Map<String, GameSettings> presets = load(owner);
        if (!presets.containsKey(name) && presets.size() >= MAX_PRESETS) {
            return false;
        }
        presets.put(name, settings.copy());
        persist(owner, presets);
        return true;
    }

    public boolean delete(UUID owner, String name) {
        Map<String, GameSettings> presets = load(owner);
        if (presets.remove(name) == null) {
            return false;
        }
        persist(owner, presets);
        return true;
    }

    public String nextName(UUID owner) {
        Map<String, GameSettings> presets = load(owner);
        for (int index = 1; index <= MAX_PRESETS; index++) {
            String name = "Preset " + index;
            if (!presets.containsKey(name)) {
                return name;
            }
        }
        return null;
    }

    private Map<String, GameSettings> load(UUID owner) {
        return cache.computeIfAbsent(owner, id -> {
            Map<String, GameSettings> loaded = JsonFile.read(file(id), TYPE, LinkedHashMap::new);
            return loaded == null ? new LinkedHashMap<>() : new LinkedHashMap<>(loaded);
        });
    }

    private void persist(UUID owner, Map<String, GameSettings> presets) {
        try {
            JsonFile.write(file(owner), presets);
        } catch (Exception exception) {
            plugin.getLogger().warning("Sauvegarde des presets impossible pour " + owner + ": "
                    + exception.getMessage());
        }
    }
}
