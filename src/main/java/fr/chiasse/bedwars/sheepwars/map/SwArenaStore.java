package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.SerializableLocation;
import org.bukkit.World;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Sauvegarde et instanciation des arenes SheepWars.
 *
 * Un template = sheepwars-maps/&lt;slug&gt;/world + arena.json. Une partie
 * copie ce monde dans une instance isolee (bw_arena_sw_...) puis la detruit a
 * la fin : deux parties ne partagent jamais un monde.
 */
public final class SwArenaStore {

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final Path directory;
    private final Map<String, SwArena> templates = new LinkedHashMap<>();
    private final Map<String, SwArena> generated = new LinkedHashMap<>();
    private final AtomicInteger counter = new AtomicInteger();

    public SwArenaStore(ChiasseBedWars plugin, WorldService worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
        java.io.File mapFile = new java.io.File(plugin.getDataFolder(), "sheep-maps.yml");
        if (!mapFile.isFile()) {
            plugin.saveResource("sheep-maps.yml", false);
        }
        org.bukkit.configuration.file.YamlConfiguration mapYaml =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(mapFile);
        this.directory = plugin.getDataFolder().toPath()
                .resolve(mapYaml.getString("maps.templates-dir", "sheepwars-maps"));
    }

    /**
     * Supprime les mondes SheepWars laisses par un arret brutal. Ils ne sont
     * jamais reutilises : une instance = une partie.
     */
    public int cleanupOrphans() {
        int removed = 0;
        Path container = org.bukkit.Bukkit.getWorldContainer().toPath();
        if (!Files.isDirectory(container)) {
            return 0;
        }
        try (Stream<Path> stream = Files.list(container)) {
            for (Path path : stream.filter(Files::isDirectory).toList()) {
                String name = path.getFileName().toString();
                if (!name.startsWith(SwMapGenerator.WORLD_PREFIX)) {
                    continue;
                }
                if (org.bukkit.Bukkit.getWorld(name) != null) {
                    continue;
                }
                if (worlds.deleteDirectory(path)) {
                    removed++;
                    plugin.getLogger().info("SheepWars: monde orphelin supprime " + name);
                }
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Nettoyage des mondes SheepWars impossible", exception);
        }
        return removed;
    }

    public void start() {
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Dossier des maps SheepWars inaccessible", exception);
        }
        load();
        plugin.getLogger().info("SheepWars: " + templates.size() + " template(s) de map.");
    }

    private void load() {
        templates.clear();
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> stream = Files.list(directory)) {
            for (Path folder : stream.filter(Files::isDirectory).toList()) {
                Path file = folder.resolve("arena.json");
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                SwArena arena = JsonFile.read(file, SwArena.class, () -> null);
                if (arena == null || arena.islands == null || arena.islands.isEmpty()) {
                    plugin.getLogger().warning("Template SheepWars invalide ignore: " + folder.getFileName());
                    continue;
                }
                templates.put(folder.getFileName().toString(), arena);
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Lecture des maps SheepWars impossible", exception);
        }
    }

    public String slug(String input) {
        String value = input == null ? "map" : input.toLowerCase(Locale.ROOT).trim();
        String slug = value.replaceAll("[^a-z0-9_-]+", "-").replaceAll("-{2,}", "-")
                .replaceAll("(^-|-$)", "");
        return slug.isBlank() ? "map" : slug;
    }

    public SwArena saveTemplate(String name, SwArena arena) {
        if (name == null || name.isBlank() || arena == null || arena.world == null) {
            return null;
        }
        Path folder = directory.resolve(slug(name));
        // Les chunks sont ecrits en asynchrone : decharger le monde force
        // l'ecriture complete des regions avant la copie du dossier.
        World loaded = arena.bukkitWorld();
        if (loaded != null) {
            loaded.save();
            if (!org.bukkit.Bukkit.unloadWorld(loaded, true)) {
                plugin.getLogger().warning("Dechargement impossible du monde " + loaded.getName()
                        + " : copie du template risquee.");
            }
        }
        if (!worlds.copyWorldTo(arena.world, folder.resolve("world"))) {
            plugin.getLogger().warning("Sauvegarde du template SheepWars " + name
                    + " impossible (copie du monde)");
            return null;
        }
        SwArena copy = copy(arena);
        copy.name = name;
        copy.source = "template";
        copy.templateName = name;
        copy.world = folder.resolve("world").getFileName().toString();
        templates.put(slug(name), copy);
        try {
            Files.createDirectories(folder);
            JsonFile.write(folder.resolve("arena.json"), copy);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Ecriture du template SheepWars impossible", exception);
            return null;
        }
        return copy;
    }

    public Collection<SwArena> templates() {
        return List.copyOf(templates.values());
    }

    /** Enregistre une arene generee en memoire (avant validation/sauvegarde). */
    public void track(SwArena arena) {
        if (arena != null && arena.name != null) {
            generated.put(slug(arena.name), arena);
        }
    }

    public Collection<SwArena> generatedArenas() {
        return List.copyOf(generated.values());
    }

    public SwArena lastGenerated() {
        SwArena last = null;
        for (SwArena arena : generated.values()) {
            if (last == null || arena.createdAt >= last.createdAt) {
                last = arena;
            }
        }
        return last;
    }

    /** Cherche une arene par nom parmi les templates puis les arenes generees. */
    public SwArena find(String name) {
        if (name == null) {
            return null;
        }
        SwArena template = templates.get(slug(name));
        if (template != null) {
            return template;
        }
        SwArena recent = generated.get(slug(name));
        if (recent != null) {
            return recent;
        }
        for (SwArena arena : generated.values()) {
            if (arena.name != null && arena.name.equalsIgnoreCase(name)) {
                return arena;
            }
        }
        for (SwArena arena : templates.values()) {
            if (arena.name != null && arena.name.equalsIgnoreCase(name)) {
                return arena;
            }
        }
        return null;
    }

    public void forgetGenerated(String name) {
        if (name != null) {
            generated.remove(slug(name));
        }
    }

    public Optional<SwArena> template(String name) {
        if (name == null) {
            return Optional.empty();
        }
        SwArena direct = templates.get(slug(name));
        if (direct != null) {
            return Optional.of(direct);
        }
        for (SwArena arena : templates.values()) {
            if (arena.name != null && arena.name.equalsIgnoreCase(name)) {
                return Optional.of(arena);
            }
        }
        return Optional.empty();
    }

    public boolean deleteTemplate(String name) {
        if (name == null) {
            return false;
        }
        String key = slug(name);
        SwArena removed = templates.remove(key);
        boolean folder = worlds.deleteDirectory(directory.resolve(key));
        return removed != null || folder;
    }

    /** Instancie un template dans un monde isole pret a jouer. */
    public SwArena instantiate(SwArena template) {
        if (template == null || template.name == null) {
            return null;
        }
        Path source = directory.resolve(slug(template.name)).resolve("world");
        if (!Files.isDirectory(source)) {
            plugin.getLogger().warning("Monde du template SheepWars absent: " + template.name);
            return null;
        }
        String worldName = SwMapGenerator.WORLD_PREFIX + slug(template.name) + "_" + counter.incrementAndGet();
        try {
            worlds.copyDirectory(source, worlds.worldFolder(worldName));
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Copie du monde SheepWars impossible", exception);
            return null;
        }
        World world = worlds.createVoidWorld(worldName);
        if (world == null) {
            worlds.deleteWorld(worldName);
            return null;
        }
        SwArena instance = copy(template);
        instance.world = worldName;
        instance.source = "template";
        instance.name = template.name;
        instance.createdAt = System.currentTimeMillis();
        rewriteWorld(instance, worldName);
        return instance;
    }

    public SwArena copy(SwArena arena) {
        return arena == null ? null : JsonFile.GSON.fromJson(JsonFile.GSON.toJson(arena), SwArena.class);
    }

    public void rewriteWorld(SwArena arena, String world) {
        if (arena == null) {
            return;
        }
        arena.world = world;
        for (SwIsland island : arena.allIslands()) {
            if (island.center != null) {
                island.center.world = world;
            }
            if (island.spawn != null) {
                island.spawn.world = world;
            }
        }
        for (SwMagicWoolSpot wool : arena.magicWools) {
            if (wool.location != null) {
                wool.location.world = world;
            }
        }
        rewrite(arena.neutralSpawns, world);
        rewrite(arena.bonusPads, world);
        if (arena.spectator != null) {
            arena.spectator.world = world;
        }
    }

    private static void rewrite(List<SerializableLocation> locations, String world) {
        if (locations == null) {
            return;
        }
        for (SerializableLocation location : locations) {
            if (location != null) {
                location.world = world;
            }
        }
    }

    public List<SwArena> sorted() {
        List<SwArena> all = new ArrayList<>(templates.values());
        all.sort(Comparator.comparing(arena -> arena.name == null ? "" : arena.name,
                String.CASE_INSENSITIVE_ORDER));
        return all;
    }

    public Path directory() {
        return directory;
    }
}
