package fr.chiasse.bedwars.arena;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.ArenaService;
import fr.chiasse.bedwars.api.MapService;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.mapgen.MapGenerator;
import fr.chiasse.bedwars.mapgen.MapServiceImpl;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GeneratorPoint;
import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.MapTemplate;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.model.ThemeId;
import org.bukkit.Bukkit;
import org.bukkit.Location;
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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Gestion des arenes : persistance JSON, reservation par partie, instanciation
 * de copies pour permettre plusieurs parties simultanees, et operations
 * d'edition en jeu.
 */
public final class ArenaServiceImpl implements ArenaService {

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final MapService maps;
    private final Path arenasDirectory;

    private final Map<String, Arena> saved = new ConcurrentHashMap<>();
    private final Map<String, Arena> active = new ConcurrentHashMap<>();
    private final Set<String> busy = ConcurrentHashMap.newKeySet();
    private final AtomicInteger counter = new AtomicInteger();

    public ArenaServiceImpl(ChiasseBedWars plugin, WorldService worlds, MapService maps) {
        this.plugin = plugin;
        this.worlds = worlds;
        this.maps = maps;
        this.arenasDirectory = plugin.getDataFolder().toPath().resolve("arenas");
    }

    public void start() {
        try {
            Files.createDirectories(arenasDirectory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Dossier des arenes inaccessible", exception);
        }
        loadArenas();
        cleanupOrphans();
        plugin.getLogger().info("Arenes pretes: " + saved.size() + " enregistree(s).");
    }

    // ------------------------------------------------------------------
    // Persistance
    // ------------------------------------------------------------------

    private String key(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }

    private String slug(String name) {
        String lower = name == null ? "arena" : name.toLowerCase(Locale.ROOT).trim();
        String slug = lower.replaceAll("[^a-z0-9_-]+", "-").replaceAll("-{2,}", "-");
        slug = slug.replaceAll("(^-|-$)", "");
        return slug.isBlank() ? "arena" : slug;
    }

    private Path arenaFile(String name) {
        return arenasDirectory.resolve(slug(name) + ".json");
    }

    private void loadArenas() {
        saved.clear();
        if (!Files.isDirectory(arenasDirectory)) {
            return;
        }
        try (Stream<Path> stream = Files.list(arenasDirectory)) {
            for (Path file : stream.filter(path -> path.getFileName().toString().endsWith(".json")).toList()) {
                Arena arena = JsonFile.read(file, Arena.class, () -> null);
                if (arena == null || arena.name == null || arena.world == null) {
                    plugin.getLogger().warning("Arene invalide ignoree: " + file.getFileName());
                    continue;
                }
                saved.put(key(arena.name), arena);
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Lecture des arenes impossible", exception);
        }
    }

    private Set<String> protectedWorlds() {
        Set<String> names = ConcurrentHashMap.newKeySet();
        for (Arena arena : saved.values()) {
            if (arena.world != null) {
                names.add(arena.world);
            }
        }
        return names;
    }

    @Override
    public void save(Arena arena) {
        if (arena == null || arena.name == null || arena.name.isBlank()) {
            return;
        }
        saved.put(key(arena.name), arena);
        try {
            JsonFile.write(arenaFile(arena.name), arena);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Sauvegarde de l'arene " + arena.name + " impossible", exception);
        }
    }

    @Override
    public Arena register(Arena arena) {
        if (arena == null) {
            return null;
        }
        if (arena.name == null || arena.name.isBlank()) {
            arena.name = "arena-" + counter.incrementAndGet();
        }
        save(arena);
        return arena;
    }

    @Override
    public Collection<Arena> all() {
        Map<String, Arena> union = new LinkedHashMap<>();
        saved.forEach((name, arena) -> union.put(name, arena));
        active.values().forEach(arena -> union.putIfAbsent(key(arena.name), arena));
        List<Arena> list = new ArrayList<>(union.values());
        list.sort(Comparator.comparing(a -> a.name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    @Override
    public Optional<Arena> byName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        Arena arena = saved.get(key(name));
        if (arena == null) {
            for (Arena candidate : active.values()) {
                if (candidate.name.equalsIgnoreCase(name)) {
                    arena = candidate;
                    break;
                }
            }
        }
        return Optional.ofNullable(arena);
    }

    @Override
    public List<Arena> templates(GameModeType mode, ThemeId theme) {
        List<Arena> result = new ArrayList<>();
        for (Arena arena : saved.values()) {
            if (!arena.enabled) {
                continue;
            }
            if (mode != null && !arena.mode.equalsIgnoreCase(mode.name())) {
                continue;
            }
            if (theme != null && !arena.theme.equalsIgnoreCase(theme.name())) {
                continue;
            }
            result.add(arena);
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Allocation
    // ------------------------------------------------------------------

    @Override
    public Optional<Arena> allocate(GameModeType mode, ThemeId theme, String preferredArena, GameSettings settings) {
        GameModeType effectiveMode = mode == null ? GameModeType.SOLO : mode;
        ThemeId effectiveTheme = theme;
        String preferred = preferredArena;

        if (settings != null) {
            if (settings.theme != null && !settings.theme.isBlank()) {
                effectiveTheme = ThemeId.parse(settings.theme);
            }
            if (settings.arena != null && !settings.arena.isBlank()) {
                preferred = settings.arena;
            }
        }

        // 1. arene explicitement demandee
        if (preferred != null && !preferred.isBlank()) {
            Optional<Arena> requested = byName(preferred);
            if (requested.isPresent() && MapGenerator.currentGeometry(requested.get())) {
                Optional<Arena> resolved = useSaved(requested.get());
                if (resolved.isPresent()) {
                    return resolved;
                }
            }
            Optional<MapTemplate> template = maps.template(preferred);
            if (template.isPresent() && MapGenerator.currentGeometry(template.get().arena)) {
                Arena instance = maps.instantiate(template.get(),
                        template.get().name + "-" + counter.incrementAndGet());
                if (instance != null) {
                    reserve(instance);
                    return Optional.of(instance);
                }
            }
        }

        // 2. templates proceduraux sauvegardes
        List<MapTemplate> candidates = new ArrayList<>();
        for (MapTemplate template : maps.templates()) {
            if (template == null || template.arena == null
                    || !MapGenerator.currentGeometry(template.arena)) {
                continue;
            }
            if (effectiveTheme != null && template.themeId() != effectiveTheme) {
                continue;
            }
            if (template.gameMode() != effectiveMode) {
                continue;
            }
            candidates.add(template);
        }
        if (!candidates.isEmpty()) {
            java.util.Collections.shuffle(candidates, ThreadLocalRandom.current());
            for (MapTemplate template : candidates) {
                Arena instance = maps.instantiate(template,
                        template.name + "-" + counter.incrementAndGet());
                if (instance != null && instance.bukkitWorld() != null) {
                    reserve(instance);
                    return Optional.of(instance);
                }
            }
        }

        // 3. arenes enregistrees du bon mode
        List<Arena> savedCandidates = new ArrayList<>(templates(effectiveMode, effectiveTheme));
        if (!savedCandidates.isEmpty()) {
            java.util.Collections.shuffle(savedCandidates, ThreadLocalRandom.current());
            for (Arena arena : savedCandidates) {
                if (!MapGenerator.currentGeometry(arena)) {
                    continue;
                }
                Optional<Arena> resolved = useSaved(arena);
                if (resolved.isPresent()) {
                    return resolved;
                }
            }
        }

        // 4. generation procedurale
        ThemeId themeToUse = effectiveTheme != null ? effectiveTheme
                : ThemeId.parse(plugin.config().string("mapgen.default-theme", "MEDIEVAL"));
        Arena generated = maps.generateRandom(themeToUse, effectiveMode);
        if (generated != null) {
            reserve(generated);
            return Optional.of(generated);
        }

        // 5. rotation de secours si le theme demande echoue
        ThemeId fallback = maps.nextRotationTheme();
        if (fallback != null && fallback != themeToUse) {
            generated = maps.generateRandom(fallback, effectiveMode);
            if (generated != null) {
                reserve(generated);
                return Optional.of(generated);
            }
        }
        String report = maps.lastValidationReport();
        plugin.getLogger().severe("Aucune arene disponible pour " + effectiveMode + " / " + effectiveTheme
                + (report == null || report.isBlank() ? "" : " : " + report));
        return Optional.empty();
    }

    private Optional<Arena> useSaved(Arena arena) {
        if (arena == null || arena.world == null) {
            return Optional.empty();
        }
        if (Bukkit.getWorld(arena.world) == null) {
            // monde decharge : on le recharge depuis le disque
            worlds.createVoidWorld(arena.world);
        }
        if (!busy.contains(arena.world)) {
            busy.add(arena.world);
            active.put(arena.world, arena);
            return Optional.of(arena);
        }
        Arena copy = instantiateSaved(arena);
        if (copy != null) {
            busy.add(copy.world);
            active.put(copy.world, copy);
            return Optional.of(copy);
        }
        return Optional.empty();
    }

    private Arena instantiateSaved(Arena arena) {
        Path source = worlds.worldFolder(arena.world);
        if (!Files.isDirectory(source)) {
            plugin.getLogger().warning("Monde de l'arene absent: " + arena.world);
            return null;
        }
        String worldName = "bw_arena_copy_" + slug(arena.name) + "_" + counter.incrementAndGet();
        try {
            worlds.copyDirectory(source, worlds.worldFolder(worldName));
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Copie de l'arene " + arena.name + " impossible", exception);
            return null;
        }
        World world = worlds.createVoidWorld(worldName);
        if (world == null) {
            worlds.deleteWorld(worldName);
            return null;
        }
        Arena copy = fr.chiasse.bedwars.mapgen.ArenaCopy.deepCopy(arena, worldName);
        if (copy == null) {
            return null;
        }
        copy.name = arena.name + " #" + counter.get();
        copy.source = "copy";
        return copy;
    }

    private void reserve(Arena arena) {
        if (arena == null || arena.world == null) {
            return;
        }
        busy.add(arena.world);
        active.put(arena.world, arena);
    }

    @Override
    public void release(Arena arena) {
        if (arena == null || arena.world == null) {
            return;
        }
        busy.remove(arena.world);
        active.remove(arena.world);
        boolean persistent = saved.values().stream().anyMatch(candidate -> candidate == arena);
        if (!persistent && worlds.isManagedWorld(arena.world)) {
            worlds.deleteWorld(arena.world);
        }
    }

    @Override
    public boolean delete(String name) {
        if (name == null) {
            return false;
        }
        Arena removed = saved.remove(key(name));
        try {
            Files.deleteIfExists(arenaFile(name));
        } catch (IOException exception) {
            plugin.getLogger().log(Level.FINE, "Suppression du fichier d'arene impossible", exception);
        }
        if (removed != null && worlds.isManagedWorld(removed.world) && !busy.contains(removed.world)) {
            worlds.deleteWorld(removed.world);
        }
        return removed != null;
    }

    // ------------------------------------------------------------------
    // Edition en jeu
    // ------------------------------------------------------------------

    @Override
    public Arena createManual(String name, ThemeId theme, GameModeType mode, World world, String author) {
        Arena arena = new Arena();
        arena.name = name == null || name.isBlank() ? "arene-" + counter.incrementAndGet() : name;
        arena.world = world != null ? world.getName() : "bw_editor_" + slug(arena.name);
        arena.theme = (theme == null ? ThemeId.MEDIEVAL : theme).name();
        arena.mode = (mode == null ? GameModeType.SOLO : mode).name();
        arena.source = "manual";
        arena.metadata.put("author", author == null ? "admin" : author);
        int y = world != null ? world.getSpawnLocation().getBlockY() : worlds.spawnY();
        arena.center = new SerializableLocation(arena.world, 0.5, y, 0.5, 180f, 0f);
        arena.spectator = new SerializableLocation(arena.world, 0.5, y + 25, 0.5, 90f, 60f);
        arena.minX = -220;
        arena.maxX = 220;
        arena.minZ = -220;
        arena.maxZ = 220;
        arena.minY = Math.max(-60, y - 80);
        arena.maxY = y + 80;
        return register(arena);
    }

    @Override
    public void setTeamSpawn(Arena arena, TeamColor team, Location location) {
        if (arena == null || team == null || location == null) {
            return;
        }
        ArenaTeam arenaTeam = arena.teamOrCreate(team);
        arenaTeam.spawn = SerializableLocation.of(location);
        save(arena);
    }

    @Override
    public void setTeamBed(Arena arena, TeamColor team, Location location) {
        if (arena == null || team == null || location == null) {
            return;
        }
        ArenaTeam arenaTeam = arena.teamOrCreate(team);
        arenaTeam.bed = new SerializableLocation(location.getWorld().getName(),
                location.getBlockX() + 0.5, location.getBlockY(), location.getBlockZ() + 0.5,
                location.getYaw(), 0f);
        save(arena);
    }

    @Override
    public void setCenter(Arena arena, Location location) {
        if (arena == null || location == null) {
            return;
        }
        arena.center = SerializableLocation.of(location);
        save(arena);
    }

    @Override
    public void setSpectator(Arena arena, Location location) {
        if (arena == null || location == null) {
            return;
        }
        arena.spectator = SerializableLocation.of(location);
        save(arena);
    }

    @Override
    public void setBounds(Arena arena, Location first, Location second) {
        if (arena == null || first == null || second == null) {
            return;
        }
        arena.minX = Math.min(first.getBlockX(), second.getBlockX());
        arena.maxX = Math.max(first.getBlockX(), second.getBlockX());
        arena.minY = Math.min(first.getBlockY(), second.getBlockY());
        arena.maxY = Math.max(first.getBlockY(), second.getBlockY());
        arena.minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        arena.maxZ = Math.max(first.getBlockZ(), second.getBlockZ());
        save(arena);
    }

    @Override
    public void addGenerator(Arena arena, GeneratorType type, Location location, TeamColor team) {
        if (arena == null || type == null || location == null) {
            return;
        }
        GeneratorPoint point = new GeneratorPoint(type, SerializableLocation.of(location),
                team == null ? null : team.name());
        if (team == null) {
            arena.generators.add(point);
        } else {
            arena.teamOrCreate(team).generators.add(point);
        }
        save(arena);
    }

    @Override
    public boolean removeGenerator(Arena arena, Location location) {
        if (arena == null || location == null) {
            return false;
        }
        boolean removed = arena.generators.removeIf(point -> point.location != null
                && point.location.blockX() == location.getBlockX()
                && point.location.blockY() == location.getBlockY()
                && point.location.blockZ() == location.getBlockZ());
        for (ArenaTeam team : arena.teams) {
            removed |= team.generators.removeIf(point -> point.location != null
                    && point.location.blockX() == location.getBlockX()
                    && point.location.blockY() == location.getBlockY()
                    && point.location.blockZ() == location.getBlockZ());
        }
        if (removed) {
            save(arena);
        }
        return removed;
    }

    @Override
    public World createEditingWorld(String name) {
        String worldName = name == null || name.isBlank()
                ? "bw_editor_" + counter.incrementAndGet()
                : "bw_editor_" + slug(name);
        return worlds.createVoidWorld(worldName);
    }

    // ------------------------------------------------------------------

    @Override
    public int loadedWorlds() {
        int count = 0;
        for (World world : Bukkit.getWorlds()) {
            if (worlds.isManagedWorld(world.getName()) || active.containsKey(world.getName())) {
                count++;
            }
        }
        return count;
    }

    @Override
    public void cleanupOrphans() {
        worlds.cleanupOrphans(protectedWorlds());
    }

    @Override
    public void shutdown() {
        for (Arena arena : new ArrayList<>(active.values())) {
            release(arena);
        }
        active.clear();
        busy.clear();
        for (Arena arena : saved.values()) {
            save(arena);
        }
    }

    private Arena deepCopy(Arena arena) {
        if (arena == null) {
            return null;
        }
        return JsonFile.GSON.fromJson(JsonFile.GSON.toJson(arena), Arena.class);
    }

    public MapServiceImpl mapService() {
        return maps instanceof MapServiceImpl impl ? impl : null;
    }

    public Map<String, Arena> reservedWorlds() {
        Map<String, Arena> copy = new LinkedHashMap<>();
        for (String world : busy) {
            Arena arena = active.get(world);
            if (arena != null) {
                copy.put(world, arena);
            }
        }
        return copy;
    }
}
