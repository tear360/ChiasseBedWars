package fr.chiasse.bedwars.core;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;

/**
 * Acces typé et centralisé à la configuration.
 */
public final class BwConfig {

    private final JavaPlugin plugin;
    private FileConfiguration cfg;
    private FileConfiguration raw;

    public BwConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.cfg = plugin.getConfig();
        File messages = new File(plugin.getDataFolder(), "messages.yml");
        this.raw = YamlConfiguration.loadConfiguration(messages);
    }

    public FileConfiguration root() {
        return cfg;
    }

    public boolean module(String id) {
        return cfg.getBoolean("modules." + id + ".enabled", true);
    }

    public boolean debug() {
        return cfg.getBoolean("debug", false);
    }

    public boolean bool(String path, boolean def) {
        return cfg.getBoolean(path, def);
    }

    public int integer(String path, int def) {
        return cfg.getInt(path, def);
    }

    public long longValue(String path, long def) {
        return cfg.getLong(path, def);
    }

    public double decimal(String path, double def) {
        return cfg.getDouble(path, def);
    }

    public String string(String path, String def) {
        return cfg.getString(path, def);
    }

    public List<String> stringList(String path) {
        return cfg.getStringList(path);
    }

    public List<Integer> intList(String path) {
        return cfg.getIntegerList(path);
    }

    /** Duree exprimee en secondes. */
    public long seconds(String path, long def) {
        return cfg.getLong(path, def);
    }

    public FileConfiguration rawMessages() {
        return raw;
    }
}
