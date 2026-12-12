package fr.chiasse.bedwars.anticheat;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

/**
 * Lecture de anticheat.yml. Toutes les valeurs sont chargees une fois au
 * demarrage pour ne rien relire dans les evenements de mouvement.
 */
public final class AntiCheatConfig {

    private final ChiasseBedWars plugin;
    private boolean enabled;
    private boolean debug;
    private Set<String> exemptWorlds;
    private String bypassPermission;
    private String alertPermission;
    private long graceMillis;
    private int kickAfter;
    private int kickAfterCheck;
    private long resetMillis;

    private boolean flyEnabled;
    private int flyAirTicks;
    private boolean speedEnabled;
    private double speedMaxExcess;
    private boolean timerEnabled;
    private int timerMaxMoves;
    private boolean nofallEnabled;
    private int nofallTicks;
    private boolean reachEnabled;
    private double reachMaxAttack;
    private double reachMaxBlock;
    private boolean autoclickerEnabled;
    private int autoclickerMax;
    private boolean fastplaceEnabled;
    private int fastplaceMax;
    private boolean fastbreakEnabled;
    private int fastbreakMax;

    public AntiCheatConfig(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "anticheat.yml");
        if (!file.isFile() && plugin.getResource("anticheat.yml") != null) {
            plugin.saveResource("anticheat.yml", false);
        }
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        enabled = yaml.getBoolean("enabled", true);
        debug = yaml.getBoolean("debug", false);
        exemptWorlds = new HashSet<>(yaml.getStringList("exempt-worlds"));
        bypassPermission = yaml.getString("bypass-permission", "chiasse.anticheat.bypass");
        alertPermission = yaml.getString("alert-permission", "chiasse.anticheat.alerts");
        graceMillis = yaml.getLong("grace-millis", 2500L);
        kickAfter = yaml.getInt("kick-after", 35);
        kickAfterCheck = yaml.getInt("kick-after-check", 18);
        resetMillis = Math.max(1, yaml.getLong("reset-minutes", 10L)) * 60_000L;

        flyEnabled = yaml.getBoolean("checks.fly.enabled", true);
        flyAirTicks = Math.max(8, yaml.getInt("checks.fly.max-air-ticks", 20));
        speedEnabled = yaml.getBoolean("checks.speed.enabled", true);
        speedMaxExcess = Math.max(0.5, yaml.getDouble("checks.speed.max-excess", 2.2));
        timerEnabled = yaml.getBoolean("checks.timer.enabled", true);
        timerMaxMoves = Math.max(10, yaml.getInt("checks.timer.max-moves-per-second", 24));
        nofallEnabled = yaml.getBoolean("checks.nofall.enabled", true);
        nofallTicks = Math.max(3, yaml.getInt("checks.nofall.max-ticks", 8));
        reachEnabled = yaml.getBoolean("checks.reach.enabled", true);
        reachMaxAttack = yaml.getDouble("checks.reach.max-attack", 3.6);
        reachMaxBlock = yaml.getDouble("checks.reach.max-block", 5.6);
        autoclickerEnabled = yaml.getBoolean("checks.autoclicker.enabled", true);
        autoclickerMax = yaml.getInt("checks.autoclicker.max-clicks-per-second", 20);
        fastplaceEnabled = yaml.getBoolean("checks.fastplace.enabled", true);
        fastplaceMax = yaml.getInt("checks.fastplace.max-places-per-second", 9);
        fastbreakEnabled = yaml.getBoolean("checks.fastbreak.enabled", true);
        fastbreakMax = yaml.getInt("checks.fastbreak.max-breaks-per-second", 8);
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean debug() {
        return debug;
    }

    public Set<String> exemptWorlds() {
        return exemptWorlds;
    }

    public String bypassPermission() {
        return bypassPermission;
    }

    public String alertPermission() {
        return alertPermission;
    }

    public long graceMillis() {
        return graceMillis;
    }

    public int kickAfter() {
        return kickAfter;
    }

    public int kickAfterCheck() {
        return kickAfterCheck;
    }

    public long resetMillis() {
        return resetMillis;
    }

    public boolean flyEnabled() {
        return flyEnabled;
    }

    public int flyAirTicks() {
        return flyAirTicks;
    }

    public boolean speedEnabled() {
        return speedEnabled;
    }

    public double speedMaxExcess() {
        return speedMaxExcess;
    }

    public boolean timerEnabled() {
        return timerEnabled;
    }

    public int timerMaxMoves() {
        return timerMaxMoves;
    }

    public boolean nofallEnabled() {
        return nofallEnabled;
    }

    public int nofallTicks() {
        return nofallTicks;
    }

    public boolean reachEnabled() {
        return reachEnabled;
    }

    public double reachMaxAttack() {
        return reachMaxAttack;
    }

    public double reachMaxBlock() {
        return reachMaxBlock;
    }

    public boolean autoclickerEnabled() {
        return autoclickerEnabled;
    }

    public int autoclickerMax() {
        return autoclickerMax;
    }

    public boolean fastplaceEnabled() {
        return fastplaceEnabled;
    }

    public int fastplaceMax() {
        return fastplaceMax;
    }

    public boolean fastbreakEnabled() {
        return fastbreakEnabled;
    }

    public int fastbreakMax() {
        return fastbreakMax;
    }
}
