package fr.chiasse.bedwars.core;

import fr.chiasse.bedwars.ChiasseBedWars;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Cycle de vie ordonne des modules, avec activation par configuration.
 */
public final class ModuleManager {

    private final ChiasseBedWars plugin;
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final List<Module> started = new ArrayList<>();

    public ModuleManager(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void register(Module module) {
        modules.put(module.id(), module);
    }

    /**
     * Demarre un module dans l'ordre choisi par l'appelant.
     * @return true si le module est actif
     */
    public boolean start(Module module) {
        modules.put(module.id(), module);
        if (!plugin.config().module(module.id())) {
            plugin.getLogger().info("Module desactive par configuration: " + module.id());
            return false;
        }
        try {
            long start = System.nanoTime();
            module.start();
            started.add(module);
            long ms = (System.nanoTime() - start) / 1_000_000;
            plugin.getLogger().info("Module demarre: " + module.id() + " (" + ms + " ms)");
            return true;
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Impossible de demarrer le module " + module.id(), throwable);
            return false;
        }
    }

    public void startAll() {
        for (Map.Entry<String, Module> entry : modules.entrySet()) {
            String id = entry.getKey();
            Module module = entry.getValue();
            if (!plugin.config().module(id)) {
                plugin.getLogger().info("Module desactive par configuration: " + id);
                continue;
            }
            try {
                long start = System.nanoTime();
                module.start();
                started.add(module);
                long ms = (System.nanoTime() - start) / 1_000_000;
                plugin.getLogger().info("Module demarre: " + id + " (" + ms + " ms)");
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.SEVERE, "Impossible de demarrer le module " + id, throwable);
            }
        }
    }

    public void stopAll() {
        for (int i = started.size() - 1; i >= 0; i--) {
            Module module = started.get(i);
            try {
                module.stop();
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING, "Erreur a l'arret du module " + module.id(), throwable);
            }
        }
        for (int i = started.size() - 1; i >= 0; i--) {
            Module module = started.get(i);
            try {
                module.shutdown();
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING, "Erreur au nettoyage du module " + module.id(), throwable);
            }
        }
        started.clear();
    }

    public boolean isStarted(String id) {
        for (Module module : started) {
            if (module.id().equals(id)) {
                return true;
            }
        }
        return false;
    }

    public Collection<Module> modules() {
        return modules.values();
    }

    public int activeCount() {
        return started.size();
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(String id) {
        return (T) modules.get(id);
    }
}
