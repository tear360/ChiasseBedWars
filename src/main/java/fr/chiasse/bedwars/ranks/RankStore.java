package fr.chiasse.bedwars.ranks;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Chargement de plugins/ChiasseBedWars/ranks.yml.
 *
 * Le fichier est copie depuis le JAR au premier demarrage puis recharge par
 * /rank reload. Un rang de secours est fourni si le fichier est vide ou
 * invalide, pour que le serveur reste jouable.
 */
public final class RankStore {

    private static final Rank FALLBACK = new Rank("default", "&7Joueur", "&7", 0, true,
            List.of("chiasse.bedwars.play"));

    private final Path file;
    private final Logger logger;
    private volatile Map<String, Rank> ranks = Map.of();
    private volatile Rank defaultRank = FALLBACK;
    private volatile List<Rank> sorted = List.of();

    public RankStore(ChiasseBedWars plugin) {
        this(prepare(plugin), plugin.getLogger());
    }

    /** Copie ranks.yml depuis le JAR avant le premier chargement. */
    private static Path prepare(ChiasseBedWars plugin) {
        Path path = plugin.getDataFolder().toPath().resolve("ranks.yml");
        if (!Files.isRegularFile(path)) {
            try {
                plugin.saveResource("ranks.yml", false);
            } catch (IllegalArgumentException ignored) {
                // ressource absente : le rang de secours prend le relais
            }
        }
        return path;
    }

    RankStore(Path file, Logger logger) {
        this.file = file;
        this.logger = logger;
        load();
    }

    /** Relit ranks.yml (rechargement a chaud). */
    public synchronized void load() {
        Map<String, Rank> loaded = new LinkedHashMap<>();
        if (Files.isRegularFile(file)) {
            try {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
                ConfigurationSection section = yaml.getConfigurationSection("ranks");
                if (section != null) {
                    for (String rawId : section.getKeys(false)) {
                        ConfigurationSection entry = section.getConfigurationSection(rawId);
                        if (entry == null) {
                            continue;
                        }
                        String id = rawId.toLowerCase(Locale.ROOT);
                        if (id.isBlank()) {
                            continue;
                        }
                        List<String> permissions = new ArrayList<>();
                        for (String node : entry.getStringList("permissions")) {
                            if (node != null && !node.isBlank()) {
                                permissions.add(node.trim());
                            }
                        }
                        loaded.put(id, new Rank(id,
                                entry.getString("display", id),
                                entry.getString("prefix", ""),
                                entry.getInt("weight", 0),
                                entry.getBoolean("default", false),
                                permissions));
                    }
                }
            } catch (Throwable throwable) {
                logger.log(Level.WARNING, "Rangs: ranks.yml illisible, rang par defaut utilise", throwable);
            }
        }
        if (loaded.isEmpty()) {
            logger.warning("Rangs: aucun rang valide dans ranks.yml, rang de secours utilise.");
            loaded.put(FALLBACK.id(), FALLBACK);
        }
        Rank fallback = null;
        for (Rank rank : loaded.values()) {
            if (rank.defaultRank()) {
                fallback = rank;
                break;
            }
        }
        if (fallback == null) {
            fallback = loaded.values().stream()
                    .min(Comparator.comparingInt(Rank::weight))
                    .orElse(FALLBACK);
        }
        List<Rank> order = new ArrayList<>(loaded.values());
        order.sort(Comparator.comparingInt(Rank::weight).reversed()
                .thenComparing(Rank::id));
        this.ranks = Map.copyOf(loaded);
        this.defaultRank = fallback;
        this.sorted = List.copyOf(order);
        logger.info("Rangs: " + loaded.size() + " rang(s), defaut " + fallback.id() + ".");
    }

    public Rank byId(String id) {
        if (id == null) {
            return null;
        }
        return ranks.get(id.toLowerCase(Locale.ROOT));
    }

    public Rank defaultRank() {
        return defaultRank;
    }

    public List<Rank> all() {
        return sorted;
    }

    public List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (Rank rank : sorted) {
            ids.add(rank.id());
        }
        return ids;
    }

    public Path file() {
        return file;
    }
}
