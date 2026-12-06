package fr.chiasse.bedwars.arena;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Creation, copie et suppression des mondes d'arene.
 * Toutes les operations sont defensives : elles ne doivent jamais lancer
 * d'exception vers les modules appelants.
 */
public final class WorldService {

    private static volatile WorldService instance;

    private final ChiasseBedWars plugin;
    private final Set<String> created = ConcurrentHashMap.newKeySet();

    private WorldService(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public static WorldService of(ChiasseBedWars plugin) {
        WorldService current = instance;
        if (current == null) {
            synchronized (WorldService.class) {
                current = instance;
                if (current == null) {
                    current = new WorldService(plugin);
                    instance = current;
                }
            }
        }
        return current;
    }

    public int spawnY() {
        return plugin.config().integer("mapgen.island-height", 70) + 1;
    }

    public String prefix() {
        return "bw_arena_";
    }

    // ------------------------------------------------------------------
    // Creation
    // ------------------------------------------------------------------

    public World createVoidWorld(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        World existing = Bukkit.getWorld(name);
        if (existing != null) {
            return existing;
        }
        try {
            // keepSpawnInMemory a ete supprime de l'API Paper en 26.1 :
            // l'appeler fait echouer la creation du monde (NoSuchMethodError).
            WorldCreator creator = new WorldCreator(name)
                    .generator(new EmptyChunkGenerator(spawnY()))
                    .environment(World.Environment.NORMAL)
                    .type(WorldType.NORMAL)
                    .generateStructures(false);
            World world = creator.createWorld();
            if (world == null) {
                plugin.getLogger().warning("Creation du monde impossible: " + name);
                return null;
            }
            configure(world);
            created.add(world.getName());
            return world;
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Creation du monde " + name + " impossible", throwable);
            return null;
        }
    }

    public void configure(World world) {
        try {
            world.setAutoSave(false);
            world.setDifficulty(Difficulty.PEACEFUL);
            world.setTime(6000);
            world.setStorm(false);
            world.setThundering(false);
            world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            world.setGameRule(GameRule.DO_FIRE_TICK, false);
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            world.setGameRule(GameRule.KEEP_INVENTORY, true);
            world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
            world.setGameRule(GameRule.NATURAL_REGENERATION, true);
            world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, false);
            world.setGameRule(GameRule.MOB_GRIEFING, false);
            world.setGameRule(GameRule.DO_TRADER_SPAWNING, false);
            world.setGameRule(GameRule.DO_PATROL_SPAWNING, false);
            world.getWorldBorder().setCenter(0, 0);
            world.getWorldBorder().setSize(700);
            world.setSpawnLocation(0, spawnY(), 0);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.WARNING, "Configuration partielle du monde " + world.getName(), throwable);
        }
    }

    // ------------------------------------------------------------------
    // Copie / suppression
    // ------------------------------------------------------------------

    /**
     * Dossier disque d'un monde. Depuis 26.1, Paper range les mondes de
     * plugin dans world/dimensions/minecraft/&lt;nom&gt; : getWorldContainer()
     * + nom ne pointe plus dessus.
     */
    public Path worldFolder(String name) {
        if (name == null || name.isBlank()) {
            return Bukkit.getWorldContainer().toPath().resolve(String.valueOf(name));
        }
        World world = Bukkit.getWorld(name);
        if (world != null) {
            try {
                return world.getWorldFolder().toPath();
            } catch (Throwable ignored) {
                // repli sur les chemins calcules ci-dessous
            }
        }
        Path legacy = Bukkit.getWorldContainer().toPath().resolve(name);
        if (Files.isDirectory(legacy)) {
            return legacy;
        }
        Path dimension = dimensionFolder(name);
        if (Files.isDirectory(dimension)) {
            return dimension;
        }
        // Nouveau monde : utiliser le dossier de la version courante.
        return usesDimensionStorage() ? dimension : legacy;
    }

    /**
     * Depuis 26.1 le monde principal contient dimensions/minecraft : c'est
     * la que Paper cree et cherche les mondes de plugin.
     */
    private boolean usesDimensionStorage() {
        java.util.List<World> worlds = Bukkit.getWorlds();
        if (worlds.isEmpty()) {
            return false;
        }
        try {
            return Files.isDirectory(worlds.get(0).getWorldFolder().toPath().resolve("dimensions"));
        } catch (Throwable throwable) {
            return false;
        }
    }

    /** Dossier des mondes custom (world/dimensions/minecraft) depuis 26.1. */
    private Path dimensionRoot() {
        Path base;
        java.util.List<World> worlds = Bukkit.getWorlds();
        if (!worlds.isEmpty()) {
            try {
                base = worlds.get(0).getWorldFolder().toPath();
            } catch (Throwable throwable) {
                base = Bukkit.getWorldContainer().toPath().resolve(worlds.get(0).getName());
            }
        } else {
            base = Bukkit.getWorldContainer().toPath().resolve("world");
        }
        return base.resolve("dimensions").resolve("minecraft");
    }

    private Path dimensionFolder(String name) {
        return dimensionRoot().resolve(name);
    }

    public boolean copyWorld(String sourceName, String targetName) {
        if (sourceName == null || targetName == null || sourceName.equals(targetName)) {
            return false;
        }
        Path source = worldFolder(sourceName);
        if (!Files.isDirectory(source)) {
            return false;
        }
        World sourceWorld = Bukkit.getWorld(sourceName);
        if (sourceWorld != null) {
            try {
                sourceWorld.save();
            } catch (Throwable ignored) {
                // le monde reste copiable a partir des fichiers existants
            }
        }
        return copyWorldTo(sourceName, worldFolder(targetName));
    }

    public boolean copyWorldTo(String sourceName, Path target) {
        Path source = worldFolder(sourceName);
        if (!Files.isDirectory(source) || target == null) {
            return false;
        }
        World sourceWorld = Bukkit.getWorld(sourceName);
        if (sourceWorld != null) {
            try {
                sourceWorld.save();
            } catch (Throwable ignored) {
                // copie best effort
            }
        }
        try {
            deleteDirectory(target);
            copyDirectory(source, target);
            return Files.isDirectory(target);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.WARNING, "Copie du monde " + sourceName + " impossible", throwable);
            return false;
        }
    }

    public boolean exists(String name) {
        return name != null && Files.isDirectory(worldFolder(name));
    }

    public boolean deleteWorld(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        if (!isManagedWorld(name) && !created.contains(name)) {
            plugin.getLogger().warning("Refus de supprimer un monde non gere: " + name);
            return false;
        }
        World world = Bukkit.getWorld(name);
        if (world != null) {
            Location fallback = Bukkit.getWorlds().isEmpty() ? null
                    : Bukkit.getWorlds().get(0).getSpawnLocation();
            for (Player player : new ArrayList<>(world.getPlayers())) {
                if (fallback != null && fallback.getWorld() != null && !fallback.getWorld().equals(world)) {
                    player.teleport(fallback);
                }
            }
            try {
                world.setAutoSave(false);
                if (!Bukkit.unloadWorld(world, false)) {
                    plugin.getLogger().warning("Dechargement impossible du monde " + name);
                }
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING, "Dechargement du monde " + name + " impossible", throwable);
            }
        }
        Path folder = worldFolder(name);
        boolean deleted = deleteDirectory(folder);
        if (!deleted) {
            // Windows peut verrouiller brievement les fichiers de session
            for (int attempt = 0; attempt < 3 && !deleted; attempt++) {
                try {
                    Thread.sleep(150L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
                deleted = deleteDirectory(folder);
            }
        }
        created.remove(name);
        if (!deleted) {
            plugin.getLogger().warning("Dossier du monde non supprime: " + folder);
        }
        return deleted;
    }

    public boolean isManagedWorld(String name) {
        return name != null && name.startsWith(prefix());
    }

    public List<String> loadedManagedWorlds() {
        List<String> names = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            if (isManagedWorld(world.getName()) || created.contains(world.getName())) {
                names.add(world.getName());
            }
        }
        return names;
    }

    /** Supprime les mondes d'arene orphelins laisses par un crash. */
    public int cleanupOrphans(Set<String> protectedWorlds) {
        int removed = 0;
        Path container = Bukkit.getWorldContainer().toPath();
        List<Path> roots = new ArrayList<>();
        roots.add(container);
        Path dimensions = dimensionRoot();
        if (!dimensions.equals(container)) {
            roots.add(dimensions);
        }
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> stream = Files.list(root)) {
                List<Path> candidates = stream
                        .filter(Files::isDirectory)
                        .filter(path -> path.getFileName().toString().startsWith(prefix()))
                        .toList();
                for (Path candidate : candidates) {
                    String name = candidate.getFileName().toString();
                    if (protectedWorlds != null && protectedWorlds.contains(name)) {
                        continue;
                    }
                    plugin.getLogger().info("Nettoyage du monde orphelin " + name);
                    if (deleteWorld(name)) {
                        removed++;
                    }
                }
            } catch (IOException exception) {
                plugin.getLogger().log(Level.WARNING, "Nettoyage des mondes impossible", exception);
            }
        }
        return removed;
    }

    // ------------------------------------------------------------------
    // Blocs
    // ------------------------------------------------------------------

    public void setBlock(World world, int x, int y, int z, BlockData data) {
        place(world, x, y, z, data);
    }

    /** Ecriture de bloc sans physique, tolerante aux erreurs. */
    public static void place(World world, int x, int y, int z, BlockData data) {
        if (world == null || data == null) {
            return;
        }
        try {
            world.getBlockAt(x, y, z).setBlockData(data, false);
        } catch (Throwable ignored) {
            // hors limites ou chunk non charge
        }
    }

    public void setBlock(World world, int x, int y, int z, org.bukkit.Material material) {
        if (material == null || material.isAir()) {
            return;
        }
        setBlock(world, x, y, z, material.createBlockData());
    }

    public void fill(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockData data) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    setBlock(world, x, y, z, data);
                }
            }
        }
    }

    public void clearRegion(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        BlockData air = org.bukkit.Material.AIR.createBlockData();
        fill(world, minX, minY, minZ, maxX, maxY, maxZ, air);
    }

    // ------------------------------------------------------------------
    // Fichiers
    // ------------------------------------------------------------------

    public boolean deleteDirectory(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return true;
        }
        try (Stream<Path> walk = Files.walk(directory)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // fichier verrouille : retente plus tard
                }
            });
        } catch (IOException exception) {
            return false;
        }
        return !Files.exists(directory);
    }

    public void copyDirectory(Path source, Path target) throws IOException {
        Files.createDirectories(target);
        try (Stream<Path> walk = Files.walk(source)) {
            for (Path path : walk.toList()) {
                Path relative = source.relativize(path);
                if (relative.toString().isEmpty()) {
                    continue;
                }
                String fileName = relative.getFileName().toString();
                if (fileName.equals("session.lock") || fileName.startsWith("session.lock")) {
                    continue;
                }
                Path destination = target.resolve(relative.toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.createDirectories(destination.getParent());
                    copyFile(path, destination);
                }
            }
        }
    }

    private void copyFile(Path source, Path target) throws IOException {
        try (InputStream input = Files.newInputStream(source);
             OutputStream output = Files.newOutputStream(target)) {
            input.transferTo(output);
        }
        try {
            Files.setLastModifiedTime(target, Files.getLastModifiedTime(source));
        } catch (IOException ignored) {
            // pas bloquant
        }
    }

    public boolean moveDirectory(Path source, Path target) {
        if (source == null || target == null || !Files.isDirectory(source)) {
            return false;
        }
        try {
            deleteDirectory(target);
            Files.createDirectories(target.getParent());
            try {
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveFailure) {
                copyDirectory(source, target);
                deleteDirectory(source);
            }
            return Files.isDirectory(target);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Deplacement de " + source + " impossible", exception);
            return false;
        }
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }
}
