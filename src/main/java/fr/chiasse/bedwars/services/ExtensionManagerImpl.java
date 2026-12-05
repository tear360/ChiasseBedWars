package fr.chiasse.bedwars.services;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.BwExtension;
import fr.chiasse.bedwars.api.ExtensionManager;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Charge les extensions depuis plugins/ChiasseBedWars/extensions/*.jar.
 * Chaque jar déclare sa classe principale dans META-INF/chiasse-extension.properties
 * (clé "main"), et éventuellement "name", "version", "depends".
 */
public final class ExtensionManagerImpl implements ExtensionManager {

    private static final String DESCRIPTOR = "META-INF/chiasse-extension.properties";

    private final ChiasseBedWars plugin;
    private final BwApi api;
    private final List<LoadedExtension> loaded = new ArrayList<>();

    public ExtensionManagerImpl(ChiasseBedWars plugin, BwApi api) {
        this.plugin = plugin;
        this.api = api;
    }

    private record LoadedExtension(BwExtension extension, URLClassLoader loader, Path source) {
    }

    @Override
    public void loadAll() {
        Path directory = plugin.getDataFolder().toPath().resolve("extensions");
        try {
            Files.createDirectories(directory);
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Impossible de crear le dossier des extensions", exception);
            return;
        }
        List<Path> jars = new ArrayList<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().toLowerCase().endsWith(".jar"))
                    .sorted()
                    .forEach(jars::add);
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Lecture des extensions impossible", exception);
        }
        if (jars.isEmpty()) {
            return;
        }

        Map<String, Pending> pending = new LinkedHashMap<>();
        for (Path jar : jars) {
            Pending candidate = inspect(jar);
            if (candidate != null) {
                pending.put(candidate.name, candidate);
            }
        }

        List<Pending> ordered = order(pending.values());
        for (Pending candidate : ordered) {
            enable(candidate);
        }
        plugin.getLogger().info("Extensions chargées : " + loaded.size() + "/" + jars.size());
    }

    private record Pending(String name, String version, List<String> depends, Path jar, String mainClass) {
    }

    private Pending inspect(Path jar) {
        try (URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()},
                plugin.getClass().getClassLoader())) {
            try (InputStream input = loader.getResourceAsStream(DESCRIPTOR)) {
                if (input == null) {
                    plugin.getLogger().warning("Extension ignorée (descripteur absent) : " + jar.getFileName());
                    return null;
                }
                Properties properties = new Properties();
                properties.load(input);
                String main = properties.getProperty("main");
                if (main == null || main.isBlank()) {
                    plugin.getLogger().warning("Extension ignorée (classe main absente) : " + jar.getFileName());
                    return null;
                }
                List<String> depends = new ArrayList<>();
                for (String dependency : properties.getProperty("depends", "").split(",")) {
                    if (!dependency.isBlank()) {
                        depends.add(dependency.trim());
                    }
                }
                return new Pending(
                        properties.getProperty("name", jar.getFileName().toString().replace(".jar", "")),
                        properties.getProperty("version", "1.0"),
                        depends, jar, main.trim());
            }
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Descripteur illisible : " + jar.getFileName(), exception);
            return null;
        }
    }

    private List<Pending> order(Iterable<Pending> candidates) {
        List<Pending> remaining = new ArrayList<>();
        candidates.forEach(remaining::add);
        List<Pending> result = new ArrayList<>();
        List<String> done = new ArrayList<>();
        for (int pass = 0; pass < 4 && !remaining.isEmpty(); pass++) {
            for (Pending candidate : new ArrayList<>(remaining)) {
                if (done.containsAll(candidate.depends)) {
                    result.add(candidate);
                    done.add(candidate.name);
                    remaining.remove(candidate);
                }
            }
        }
        if (!remaining.isEmpty()) {
            plugin.getLogger().warning("Extensions avec dépendances non résolues, chargement quand même : "
                    + remaining.stream().map(Pending::name).toList());
            result.addAll(remaining);
        }
        return result;
    }

    private void enable(Pending candidate) {
        try {
            URLClassLoader loader = new URLClassLoader(new URL[]{candidate.jar.toUri().toURL()},
                    plugin.getClass().getClassLoader());
            Class<?> type = Class.forName(candidate.mainClass, true, loader);
            if (!BwExtension.class.isAssignableFrom(type)) {
                plugin.getLogger().warning("Classe main ne implémente pas BwExtension : " + candidate.mainClass);
                loader.close();
                return;
            }
            BwExtension extension = (BwExtension) type.getDeclaredConstructor().newInstance();
            extension.onEnable(api);
            loaded.add(new LoadedExtension(extension, loader, candidate.jar));
            plugin.getLogger().info("Extension active : " + extension.name() + " v" + extension.version());
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Echec du chargement de l'extension " + candidate.name, throwable);
        }
    }

    @Override
    public void unloadAll() {
        for (int i = loaded.size() - 1; i >= 0; i--) {
            LoadedExtension entry = loaded.get(i);
            try {
                entry.extension.onDisable();
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING, "Erreur à l'arrêt de " + entry.extension.name(), throwable);
            }
            try {
                entry.loader.close();
            } catch (Exception ignored) {
                // fermeture best effort
            }
        }
        loaded.clear();
    }

    @Override
    public List<String> names() {
        List<String> names = new ArrayList<>();
        for (LoadedExtension entry : loaded) {
            names.add(entry.extension.name() + " v" + entry.extension.version());
        }
        names.sort(Comparator.naturalOrder());
        return names;
    }

    @Override
    public int count() {
        return loaded.size();
    }

    @Override
    public BwApi api() {
        return api;
    }

    /** Fichiers d'extension présents sur le disque. */
    public List<File> files() {
        List<File> files = new ArrayList<>();
        for (LoadedExtension entry : loaded) {
            files.add(entry.source.toFile());
        }
        return files;
    }
}
