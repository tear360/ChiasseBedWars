package fr.chiasse.bedwars.sheepwars;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;

/**
 * Configuration du mode SheepWars (sheepwars.yml + fichiers annexes).
 * Toutes les valeurs ont un defaut raisonnable : le mode demarre meme avec un
 * fichier incomplet.
 */
public final class SheepWarsConfig {

    private final ChiasseBedWars plugin;

    private boolean enabled;
    private int teams;
    private int playersPerTeam;
    private int minPlayers;
    private int countdownSeconds;
    private int maxGameMinutes;
    private int distributionIntervalSeconds;
    private int sheepPerDistribution;
    private int maxSheepPerPlayer;
    private int maxActiveSheepPerGame;
    private int startingArrows;
    private int boosterSeconds;
    private boolean neutralEnabled;
    private int neutralIntervalSeconds;
    private int neutralMax;
    private int neutralRespawnSeconds;
    private boolean magicWoolEnabled;
    private int magicWoolRespawnSeconds;
    private int islandRadius;
    private int islandDistance;
    private int centerRadius;
    private int islandHeight;
    private int secondaryIslands;
    private int mapVariants;
    private int maxDistance;
    private int maxBuildHeight;
    private int boundsMargin;
    private int lifetimeTicks;
    private boolean replayEnabled;
    private boolean scoreboardEnabled;
    private int scoreboardIntervalTicks;
    private final Set<String> allowedSheep = new LinkedHashSet<>();
    private final List<String> trails = new ArrayList<>();
    private boolean resourcePackEnabled;
    private boolean resourcePackRequired;
    private String resourcePackUrl;
    private String resourcePackSha1;
    private String resourcePackPrompt;
    private int rapidDistribution;
    private int chaosDistribution;

    public SheepWarsConfig(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "sheepwars.yml");
        if (!file.isFile()) {
            plugin.saveResource("sheepwars.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        enabled = yaml.getBoolean("sheepwars.enabled", true);
        teams = Math.max(2, yaml.getInt("sheepwars.teams", 2));
        playersPerTeam = Math.max(1, yaml.getInt("sheepwars.players-per-team", 4));
        minPlayers = Math.max(2, yaml.getInt("sheepwars.min-players", 2));
        countdownSeconds = Math.max(3, yaml.getInt("sheepwars.countdown", 15));
        maxGameMinutes = Math.max(2, yaml.getInt("sheepwars.max-game-minutes", 20));
        distributionIntervalSeconds = Math.max(5, yaml.getInt("sheepwars.sheep-distribution-interval", 20));
        sheepPerDistribution = Math.max(1, yaml.getInt("sheepwars.sheep-per-distribution", 1));
        maxSheepPerPlayer = Math.max(1, yaml.getInt("sheepwars.max-sheep-per-player", 8));
        maxActiveSheepPerGame = Math.max(4, yaml.getInt("sheepwars.max-active-sheep-per-game", 40));
        startingArrows = Math.max(0, yaml.getInt("sheepwars.starting-arrows", 16));
        boosterSeconds = Math.max(0, yaml.getInt("sheepwars.booster-seconds", 75));
        neutralEnabled = yaml.getBoolean("sheepwars.neutral-sheep.enabled", true);
        neutralIntervalSeconds = Math.max(5, yaml.getInt("sheepwars.neutral-sheep.interval", 30));
        neutralMax = Math.max(1, yaml.getInt("sheepwars.neutral-sheep.max", 6));
        neutralRespawnSeconds = Math.max(5, yaml.getInt("sheepwars.neutral-sheep.respawn", 30));
        magicWoolEnabled = yaml.getBoolean("sheepwars.magic-wool.enabled", true);
        magicWoolRespawnSeconds = Math.max(5, yaml.getInt("sheepwars.magic-wool.respawn", 45));
        islandRadius = Math.max(5, yaml.getInt("sheepwars.maps.island-radius", 12));
        islandDistance = Math.max(24, yaml.getInt("sheepwars.maps.island-distance", 76));
        centerRadius = Math.max(6, yaml.getInt("sheepwars.maps.center-radius", 14));
        islandHeight = yaml.getInt("sheepwars.maps.island-height", 72);
        secondaryIslands = Math.max(0, yaml.getInt("sheepwars.maps.secondary-islands", 4));
        mapVariants = Math.max(1, yaml.getInt("sheepwars.maps.variants", 3));
        maxDistance = Math.max(20, yaml.getInt("sheepwars.sheep.max-distance", 80));
        maxBuildHeight = Math.max(0, yaml.getInt("sheepwars.max-build-height", 60));
        boundsMargin = Math.max(8, yaml.getInt("sheepwars.bounds-margin", 64));
        lifetimeTicks = Math.max(20, yaml.getInt("sheepwars.sheep.lifetime-ticks", 120));
        replayEnabled = yaml.getBoolean("sheepwars.replay-enabled", true);
        scoreboardEnabled = yaml.getBoolean("sheepwars.scoreboard-enabled", true);
        scoreboardIntervalTicks = Math.max(10, yaml.getInt("sheepwars.scoreboard-interval-ticks", 20));
        rapidDistribution = yaml.getInt("sheepwars.variants.rapid-distribution-interval", 12);
        chaosDistribution = yaml.getInt("sheepwars.variants.chaos-distribution-interval", 10);
        allowedSheep.clear();
        List<String> allowed = yaml.getStringList("sheepwars.allowed-sheep");
        if (allowed.isEmpty()) {
            allowedSheep.add("*");
        } else {
            for (String id : allowed) {
                allowedSheep.add(id.toLowerCase(Locale.ROOT).trim());
            }
        }
        trails.clear();
        trails.addAll(yaml.getStringList("sheepwars.cosmetics.trails"));
        if (trails.isEmpty()) {
            trails.addAll(List.of("NONE", "FLAME", "HEART", "NOTE", "SPARK", "CLOUD",
                    "SNOWFLAKE", "END_ROD"));
        }

        File pack = new File(plugin.getDataFolder(), "resource-pack.yml");
        if (!pack.isFile()) {
            plugin.saveResource("resource-pack.yml", false);
        }
        YamlConfiguration packYaml = YamlConfiguration.loadConfiguration(pack);
        resourcePackEnabled = packYaml.getBoolean("resource-pack.enabled", false);
        resourcePackRequired = packYaml.getBoolean("resource-pack.required", false);
        resourcePackUrl = packYaml.getString("resource-pack.url", "");
        resourcePackSha1 = packYaml.getString("resource-pack.sha1", "");
        resourcePackPrompt = packYaml.getString("resource-pack.prompt", "&eChiasse Resource Pack &7: moutons 3D SheepWars");
        if (resourcePackEnabled && (resourcePackUrl == null || resourcePackUrl.isBlank())) {
            plugin.getLogger().log(Level.INFO,
                    "SheepWars: resource-pack.yml sans URL, le pack ne sera pas envoye.");
            resourcePackEnabled = false;
        }
    }

    public boolean allowSheep(String id) {
        return allowedSheep.contains("*") || allowedSheep.contains(id.toLowerCase(Locale.ROOT));
    }

    public int distributionInterval(Variant variant) {
        return switch (variant) {
            case RAPID -> Math.max(5, rapidDistribution);
            case CHAOS -> Math.max(4, chaosDistribution);
            default -> distributionIntervalSeconds;
        };
    }

    /** Variantes de partie proposees par la file et les parties privees. */
    public enum Variant {
        CLASSIC("Classique", 1),
        RAPID("Rapide", 1),
        CHAOS("Chaos", 2);

        private final String display;
        private final int sheepMultiplier;

        Variant(String display, int sheepMultiplier) {
            this.display = display;
            this.sheepMultiplier = sheepMultiplier;
        }

        public String display() {
            return display;
        }

        public int sheepMultiplier() {
            return sheepMultiplier;
        }

        public static Variant parse(String input) {
            if (input == null) {
                return CLASSIC;
            }
            for (Variant variant : values()) {
                if (variant.name().equalsIgnoreCase(input) || variant.display.equalsIgnoreCase(input)) {
                    return variant;
                }
            }
            return CLASSIC;
        }
    }

    public boolean enabled() {
        return enabled;
    }

    public int teams() {
        return teams;
    }

    public int playersPerTeam() {
        return playersPerTeam;
    }

    public int minPlayers() {
        return minPlayers;
    }

    public int countdownSeconds() {
        return countdownSeconds;
    }

    public int maxGameMinutes() {
        return maxGameMinutes;
    }

    public int sheepPerDistribution() {
        return sheepPerDistribution;
    }

    public int maxSheepPerPlayer() {
        return maxSheepPerPlayer;
    }

    public int maxActiveSheepPerGame() {
        return maxActiveSheepPerGame;
    }

    public int boosterSeconds() {
        return boosterSeconds;
    }

    public int startingArrows() {
        return startingArrows;
    }

    public boolean neutralEnabled() {
        return neutralEnabled;
    }

    public int neutralIntervalSeconds() {
        return neutralIntervalSeconds;
    }

    public int neutralMax() {
        return neutralMax;
    }

    public int neutralRespawnSeconds() {
        return neutralRespawnSeconds;
    }

    public boolean magicWoolEnabled() {
        return magicWoolEnabled;
    }

    public int magicWoolRespawnSeconds() {
        return magicWoolRespawnSeconds;
    }

    public int islandRadius() {
        return islandRadius;
    }

    public int islandDistance() {
        return islandDistance;
    }

    public int centerRadius() {
        return centerRadius;
    }

    public int islandHeight() {
        return islandHeight;
    }

    public int secondaryIslands() {
        return secondaryIslands;
    }

    public int mapVariants() {
        return mapVariants;
    }

    public int maxDistance() {
        return maxDistance;
    }

    public int maxBuildHeight() {
        return maxBuildHeight;
    }

    public int boundsMargin() {
        return boundsMargin;
    }

    public int lifetimeTicks() {
        return lifetimeTicks;
    }

    public boolean replayEnabled() {
        return replayEnabled;
    }

    public boolean scoreboardEnabled() {
        return scoreboardEnabled;
    }

    public int scoreboardIntervalTicks() {
        return scoreboardIntervalTicks;
    }

    public Set<String> allowedSheep() {
        return Set.copyOf(allowedSheep);
    }

    public List<String> trails() {
        return List.copyOf(trails);
    }

    public boolean resourcePackEnabled() {
        return resourcePackEnabled;
    }

    public boolean resourcePackRequired() {
        return resourcePackRequired;
    }

    public String resourcePackUrl() {
        return resourcePackUrl;
    }

    public String resourcePackSha1() {
        return resourcePackSha1;
    }

    public String resourcePackPrompt() {
        return resourcePackPrompt;
    }
}
