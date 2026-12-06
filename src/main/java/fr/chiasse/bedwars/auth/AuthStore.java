package fr.chiasse.bedwars.auth;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Stockage des comptes du mode crack dans plugins/ChiasseBedWars/auth.yml.
 *
 * Les ecritures passent par une seule thread : le thread principal n'attend
 * jamais le disque. Le fichier est remplace atomiquement.
 */
public final class AuthStore {

    private final java.util.logging.Logger logger;
    private final Path file;
    private final Map<String, AuthAccount> accounts = new ConcurrentHashMap<>();
    private final ExecutorService io;
    private volatile boolean closed;

    public AuthStore(ChiasseBedWars plugin) {
        this(plugin.getDataFolder().toPath(), plugin.getLogger());
    }

    AuthStore(Path directory, java.util.logging.Logger logger) {
        this.logger = logger;
        this.file = directory.resolve("auth.yml");
        this.io = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ChiasseBW-Auth");
            thread.setDaemon(true);
            return thread;
        });
        load();
    }

    public static String key(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }

    public AuthAccount get(String name) {
        String key = key(name);
        return key.isEmpty() ? null : accounts.get(key);
    }

    public boolean registered(String name) {
        AuthAccount account = get(name);
        return account != null && account.hasPassword();
    }

    public int size() {
        return accounts.size();
    }

    /** Enregistre ou remplace le compte et ecrit auth.yml de facon asynchrone. */
    public void put(AuthAccount account) {
        if (account == null || account.name == null || account.name.isBlank()) {
            return;
        }
        accounts.put(key(account.name), account);
        persist();
    }

    public void touch(AuthAccount account) {
        if (account == null) {
            return;
        }
        account.lastLogin = System.currentTimeMillis();
        persist();
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        ConfigurationSection section = yaml.getConfigurationSection("players");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            AuthAccount account = new AuthAccount();
            account.name = entry.getString("name", key);
            account.uuid = entry.getString("uuid", null);
            account.salt = entry.getString("salt", null);
            account.hash = entry.getString("hash", null);
            account.iterations = entry.getInt("iterations", PasswordHasher.DEFAULT_ITERATIONS);
            account.registeredAt = entry.getLong("registered-at", 0L);
            account.lastLogin = entry.getLong("last-login", 0L);
            accounts.put(key(account.name), account);
        }
        logger.info("Auth: " + accounts.size() + " compte(s) charge(s).");
    }

    private void persist() {
        if (closed) {
            return;
        }
        io.execute(this::write);
    }

    private void write() {
        try {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<String, AuthAccount> entry : accounts.entrySet()) {
                AuthAccount account = entry.getValue();
                String base = "players." + entry.getKey() + ".";
                yaml.set(base + "name", account.name);
                yaml.set(base + "uuid", account.uuid);
                yaml.set(base + "salt", account.salt);
                yaml.set(base + "hash", account.hash);
                yaml.set(base + "iterations", account.iterations);
                yaml.set(base + "registered-at", account.registeredAt);
                yaml.set(base + "last-login", account.lastLogin);
            }
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temporary = file.resolveSibling("auth.yml.tmp");
            yaml.save(temporary.toFile());
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailure) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Throwable throwable) {
            logger.log(Level.WARNING, "Auth: ecriture de auth.yml impossible", throwable);
        }
    }

    /** Ecrit une derniere fois puis libere la thread d'ecriture. */
    public void shutdown() {
        if (closed) {
            return;
        }
        io.execute(this::write);
        closed = true;
        io.shutdown();
        try {
            if (!io.awaitTermination(3, TimeUnit.SECONDS)) {
                io.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            io.shutdownNow();
        }
    }

    public File file() {
        return file.toFile();
    }
}
