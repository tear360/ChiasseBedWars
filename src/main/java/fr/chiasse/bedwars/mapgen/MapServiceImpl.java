package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.MapService;
import fr.chiasse.bedwars.api.event.MapGeneratedEvent;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.MapTemplate;
import fr.chiasse.bedwars.model.ThemeId;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Service de generation et de gestion des maps.
 */
public final class MapServiceImpl implements MapService {

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final MapGenerator generator;
    private final MapValidator validator;
    private final Path mapsDirectory;
    private final Map<String, MapTemplate> templates = new ConcurrentHashMap<>();
    private final Map<UUID, ThemeId> votes = new ConcurrentHashMap<>();
    private final Map<ThemeId, Long> lastPlayed = new ConcurrentHashMap<>();
    private final AtomicInteger counter = new AtomicInteger();
    private volatile String lastReport = "aucune generation effectuee";

    public MapServiceImpl(ChiasseBedWars plugin, WorldService worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
        this.generator = new MapGenerator(plugin, worlds);
        this.validator = new MapValidator(plugin);
        this.mapsDirectory = plugin.getDataFolder().toPath()
                .resolve(plugin.config().string("mapgen.templates-dir", "maps"));
    }

    public void start() {
        try {
            Files.createDirectories(mapsDirectory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Dossier des templates inaccessible", exception);
        }
        loadTemplates();
        loadRotation();
        loadVotes();
        plugin.getLogger().info("Mapgen pret: " + templates.size() + " template(s), "
                + ThemeRegistry.get().all().size() + " themes.");
    }

    // ------------------------------------------------------------------
    // Generation
    // ------------------------------------------------------------------

    @Override
    public Arena generate(ThemeId theme, GameModeType mode, long seed) {
        ThemeId effectiveTheme = theme == null
                ? ThemeId.parse(plugin.config().string("mapgen.default-theme", "MEDIEVAL"))
                : theme;
        GameModeType effectiveMode = mode == null ? GameModeType.SOLO : mode;
        int variants = Math.max(1, plugin.config().integer("mapgen.variants-per-theme", 3));
        int attempts = 3;

        for (int attempt = 0; attempt < attempts; attempt++) {
            long useSeed = seed + attempt * 7919L;
            int variant = (int) Math.floorMod(useSeed >>> 7, variants);
            String worldName = MapGenerator.worldName(effectiveTheme, useSeed)
                    + "_" + counter.incrementAndGet();
            long start = System.nanoTime();
            Arena arena = null;
            try {
                arena = generator.generate(effectiveTheme, effectiveMode, useSeed, variant, worldName);
                long millis = (System.nanoTime() - start) / 1_000_000L;
                if (arena == null) {
                    plugin.getLogger().warning("Generation nulle pour " + effectiveTheme + " (seed " + useSeed + ")");
                    continue;
                }
                ValidationResult validation = validator.validate(arena);
                lastReport = validation.report()
                        + "\n  theme=" + effectiveTheme + " seed=" + useSeed + " duree=" + millis + "ms";
                fireGenerated(arena, millis, validation.valid());
                if (validation.valid()) {
                    recordPlayed(effectiveTheme);
                    return arena;
                }
                plugin.getLogger().warning("Map rejetee:\n" + validation.report());
                worlds.deleteWorld(worldName);
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.SEVERE,
                        "Echec de generation " + effectiveTheme + " (seed " + useSeed + ")", throwable);
                worlds.deleteWorld(arena != null ? arena.world : worldName);
            }
        }
        lastReport = "Generation impossible apres " + attempts + " tentatives pour " + effectiveTheme;
        plugin.getLogger().warning(lastReport);
        return null;
    }

    @Override
    public Arena generateRandom(ThemeId theme, GameModeType mode) {
        return generate(theme, mode, ThreadLocalRandom.current().nextLong());
    }

    private void fireGenerated(Arena arena, long millis, boolean valid) {
        try {
            if (!Bukkit.isPrimaryThread()) {
                return;
            }
            Bukkit.getPluginManager().callEvent(new MapGeneratedEvent(arena, millis, valid));
        } catch (Throwable ignored) {
            // un listener defaillant ne doit pas casser la generation
        }
    }

    @Override
    public String lastValidationReport() {
        return lastReport;
    }

    @Override
    public boolean validate(Arena arena) {
        return validator.validate(arena).valid();
    }

    public ValidationResult validateDetailed(Arena arena) {
        return validator.validate(arena);
    }

    // ------------------------------------------------------------------
    // Templates
    // ------------------------------------------------------------------

    private String slug(String input) {
        String lower = input == null ? "map" : input.toLowerCase(Locale.ROOT).trim();
        String slug = lower.replaceAll("[^a-z0-9_-]+", "-").replaceAll("-{2,}", "-");
        slug = slug.replaceAll("(^-|-$)", "");
        return slug.isBlank() ? "map" : slug;
    }

    @Override
    public MapTemplate saveTemplate(String name, Arena arena) {
        if (name == null || name.isBlank() || arena == null || arena.world == null) {
            return null;
        }
        Path folder = mapsDirectory.resolve(slug(name));
        Path worldPath = folder.resolve("world");
        if (!worlds.copyWorldTo(arena.world, worldPath)) {
            plugin.getLogger().warning("Sauvegarde du template " + name + " impossible (copie du monde)");
            return null;
        }
        MapTemplate template = new MapTemplate(name, deepCopy(arena));
        template.sourceWorld = arena.world;
        template.author = arena.metadata.getOrDefault("author", "generateur");
        templates.put(slug(name), template);
        writeTemplate(folder, template);
        return template;
    }

    private void writeTemplate(Path folder, MapTemplate template) {
        try {
            Files.createDirectories(folder);
            JsonFile.write(folder.resolve("template.json"), template);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Ecriture du template " + template.name + " impossible", exception);
        }
    }

    private void loadTemplates() {
        templates.clear();
        if (!Files.isDirectory(mapsDirectory)) {
            return;
        }
        try (Stream<Path> stream = Files.list(mapsDirectory)) {
            for (Path folder : stream.filter(Files::isDirectory).toList()) {
                Path metadata = folder.resolve("template.json");
                if (!Files.isRegularFile(metadata)) {
                    continue;
                }
                MapTemplate template = JsonFile.read(metadata, MapTemplate.class, () -> null);
                if (template == null || template.arena == null) {
                    plugin.getLogger().warning("Template invalide ignore: " + folder.getFileName());
                    continue;
                }
                templates.put(folder.getFileName().toString(), template);
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Lecture des templates impossible", exception);
        }
    }

    @Override
    public Collection<MapTemplate> templates() {
        return List.copyOf(templates.values());
    }

    @Override
    public Optional<MapTemplate> template(String name) {
        if (name == null) {
            return Optional.empty();
        }
        MapTemplate template = templates.get(slug(name));
        if (template == null) {
            for (MapTemplate candidate : templates.values()) {
                if (candidate.name.equalsIgnoreCase(name)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.ofNullable(template);
    }

    @Override
    public Arena instantiate(MapTemplate template, String instanceName) {
        if (template == null || template.arena == null) {
            return null;
        }
        Path folder = mapsDirectory.resolve(slug(template.name));
        Path source = folder.resolve("world");
        if (!Files.isDirectory(source)) {
            plugin.getLogger().warning("Monde du template absent: " + template.name);
            return null;
        }
        String worldName = "bw_arena_tpl_" + slug(template.name) + "_" + counter.incrementAndGet();
        try {
            worlds.copyDirectory(source, worlds.worldFolder(worldName));
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Instanciation du template " + template.name + " impossible", exception);
            return null;
        }
        World world = worlds.createVoidWorld(worldName);
        if (world == null) {
            worlds.deleteWorld(worldName);
            return null;
        }
        Arena arena = ArenaCopy.deepCopy(template.arena, worldName);
        if (arena == null) {
            return null;
        }
        arena.name = instanceName == null || instanceName.isBlank() ? template.name : instanceName;
        arena.source = "template";
        arena.templateName = template.name;
        arena.createdAt = System.currentTimeMillis();
        template.plays++;
        template.lastPlayed = System.currentTimeMillis();
        updateTemplate(template);
        return arena;
    }

    @Override
    public boolean deleteTemplate(String name) {
        if (name == null) {
            return false;
        }
        String key = slug(name);
        MapTemplate removed = templates.remove(key);
        Path folder = mapsDirectory.resolve(key);
        boolean deleted = worlds.deleteDirectory(folder);
        return removed != null || deleted;
    }

    @Override
    public void updateTemplate(MapTemplate template) {
        if (template == null || template.name == null) {
            return;
        }
        templates.put(slug(template.name), template);
        writeTemplate(mapsDirectory.resolve(slug(template.name)), template);
    }

    // ------------------------------------------------------------------
    // Rotation
    // ------------------------------------------------------------------

    @Override
    public ThemeId nextRotationTheme() {
        List<ThemeId> all = new ArrayList<>(ThemeRegistry.get().all());
        if (!plugin.config().bool("mapgen.rotation.enabled", true)) {
            return all.get(ThreadLocalRandom.current().nextInt(all.size()));
        }
        int avoidLast = Math.max(0, plugin.config().integer("mapgen.rotation.avoid-last", 3));
        all.sort(Comparator.comparingLong(theme -> lastPlayed.getOrDefault(theme, 0L)));
        int keep = Math.max(1, all.size() - avoidLast);
        List<ThemeId> candidates = all.subList(0, keep);
        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    @Override
    public void recordPlayed(ThemeId theme) {
        if (theme == null) {
            return;
        }
        lastPlayed.put(theme, System.currentTimeMillis());
        saveRotation();
    }

    @Override
    public Map<ThemeId, Long> lastPlayed() {
        return new EnumMap<>(lastPlayed);
    }

    private Path rotationFile() {
        return plugin.getDataFolder().toPath().resolve("map-rotation.json");
    }

    private void saveRotation() {
        Map<String, Long> raw = new LinkedHashMap<>();
        lastPlayed.forEach((theme, time) -> raw.put(theme.name(), time));
        try {
            JsonFile.write(rotationFile(), raw);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.FINE, "Sauvegarde de la rotation impossible", exception);
        }
    }

    private void loadRotation() {
        lastPlayed.clear();
        Type type = new com.google.gson.reflect.TypeToken<Map<String, Long>>() {
        }.getType();
        Map<String, Long> raw = JsonFile.read(rotationFile(), type, LinkedHashMap::new);
        if (raw != null) {
            raw.forEach((key, value) -> {
                try {
                    lastPlayed.put(ThemeId.valueOf(key), value);
                } catch (IllegalArgumentException ignored) {
                    // theme inconnu
                }
            });
        }
    }

    // ------------------------------------------------------------------
    // Vote
    // ------------------------------------------------------------------

    @Override
    public void vote(UUID player, ThemeId theme) {
        if (player == null || theme == null) {
            return;
        }
        votes.put(player, theme);
        saveVotes();
    }

    @Override
    public Map<ThemeId, Integer> votes() {
        Map<ThemeId, Integer> counts = new EnumMap<>(ThemeId.class);
        for (ThemeId theme : votes.values()) {
            counts.merge(theme, 1, Integer::sum);
        }
        return counts;
    }

    @Override
    public Optional<ThemeId> winningTheme() {
        Map<ThemeId, Integer> counts = votes();
        if (counts.isEmpty()) {
            return Optional.empty();
        }
        int best = 0;
        for (int value : counts.values()) {
            best = Math.max(best, value);
        }
        List<ThemeId> ties = new ArrayList<>();
        for (Map.Entry<ThemeId, Integer> entry : counts.entrySet()) {
            if (entry.getValue() == best) {
                ties.add(entry.getKey());
            }
        }
        if (ties.size() == 1) {
            return Optional.of(ties.get(0));
        }
        ties.sort(Comparator.comparingLong(theme -> lastPlayed.getOrDefault(theme, 0L)));
        return Optional.of(ties.get(0));
    }

    @Override
    public void resetVotes() {
        votes.clear();
        saveVotes();
    }

    @Override
    public int voterCount() {
        return votes.size();
    }

    private Path votesFile() {
        return plugin.getDataFolder().toPath().resolve("map-votes.json");
    }

    private void saveVotes() {
        Map<String, String> raw = new LinkedHashMap<>();
        votes.forEach((player, theme) -> raw.put(player.toString(), theme.name()));
        try {
            JsonFile.write(votesFile(), raw);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.FINE, "Sauvegarde des votes impossible", exception);
        }
    }

    private void loadVotes() {
        votes.clear();
        Type type = new com.google.gson.reflect.TypeToken<Map<String, String>>() {
        }.getType();
        Map<String, String> raw = JsonFile.read(votesFile(), type, LinkedHashMap::new);
        if (raw == null) {
            return;
        }
        raw.forEach((key, value) -> {
            try {
                votes.put(UUID.fromString(key), ThemeId.valueOf(value));
            } catch (IllegalArgumentException ignored) {
                // entree invalide
            }
        });
    }

    // ------------------------------------------------------------------

    @Override
    public void shutdown() {
        saveRotation();
        saveVotes();
    }

    public Arena deepCopy(Arena arena) {
        if (arena == null) {
            return null;
        }
        return JsonFile.GSON.fromJson(JsonFile.GSON.toJson(arena), Arena.class);
    }

    public MapGenerator generator() {
        return generator;
    }

    public MapValidator validator() {
        return validator;
    }

    public Path mapsDirectory() {
        return mapsDirectory;
    }

    public List<MapTemplate> sortedTemplates() {
        List<MapTemplate> list = new ArrayList<>(templates.values());
        Collections.sort(list, Comparator.comparingInt((MapTemplate t) -> t.plays).reversed()
                .thenComparing(t -> t.name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }
}
