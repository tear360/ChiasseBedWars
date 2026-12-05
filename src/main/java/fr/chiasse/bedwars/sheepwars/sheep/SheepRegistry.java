package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;

/**
 * Charge sheep-types.yml et expose les definitions effectives.
 * Les valeurs absentes du fichier retombent sur les defauts du catalogue.
 */
public final class SheepRegistry {

    private final ChiasseBedWars plugin;
    private final Map<String, SheepDefinition> definitions = new LinkedHashMap<>();

    public SheepRegistry(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void load() {
        definitions.clear();
        File file = new File(plugin.getDataFolder(), "sheep-types.yml");
        if (!file.isFile()) {
            plugin.saveResource("sheep-types.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (SheepType type : SheepType.values()) {
            definitions.put(type.id(), read(type, yaml.getConfigurationSection("sheep." + type.id())));
        }
        plugin.getLogger().info("SheepWars: " + definitions.size() + " moutons configures.");
    }

    private SheepDefinition read(SheepType type, org.bukkit.configuration.ConfigurationSection section) {
        Rarity rarity = Rarity.parse(section == null ? null : section.getString("rarity"), type.rarity());
        double power = rarity.power();
        return new SheepDefinition(
                type,
                section == null || section.getBoolean("enabled", true),
                rarity,
                section == null ? type.customModelData() : section.getInt("model-data", type.customModelData()),
                section == null ? type.speed() : section.getDouble("speed", type.speed()),
                section == null ? type.gravity() : section.getDouble("gravity", type.gravity()),
                (section == null ? type.radius() : section.getDouble("radius", type.radius())),
                section == null ? type.durationTicks() : section.getInt("duration-ticks", type.durationTicks()),
                (section == null ? type.damage() : section.getDouble("damage", type.damage())) / power,
                section == null ? type.cooldownTicks() : section.getInt("cooldown-ticks", type.cooldownTicks()),
                section == null ? type.weight() : section.getInt("weight", type.weight()),
                section == null ? 1 : section.getInt("amount-per-throw", 1),
                section == null ? 70.0 : section.getDouble("max-distance", 70.0),
                section == null ? type.durationTicks() : section.getInt("lifetime-ticks", type.durationTicks()),
                section != null && section.getBoolean("bow-only", false),
                section == null ? type.particleName()
                        : section.getString("particle", type.particleName()),
                section == null ? type.soundName()
                        : section.getString("sound", type.soundName()),
                section == null ? (type.id().equals("repulsor") ? 2.2 : 1.1)
                        : section.getDouble("knockback", 1.1));
    }

    public SheepDefinition get(String id) {
        SheepType type = SheepType.parse(id);
        return type == null ? null : definitions.get(type.id());
    }

    public Collection<SheepDefinition> all() {
        return List.copyOf(definitions.values());
    }

    public List<SheepDefinition> enabled() {
        List<SheepDefinition> list = new ArrayList<>();
        for (SheepDefinition definition : definitions.values()) {
            if (definition.enabled()) {
                list.add(definition);
            }
        }
        return list;
    }

    /** Tirage pondere par rarete parmi les moutons autorises. */
    public SheepDefinition random(Random random, Collection<String> allowed) {
        List<SheepDefinition> pool = new ArrayList<>();
        int total = 0;
        for (SheepDefinition definition : enabled()) {
            if (allowed != null && !allowed.isEmpty() && !allowed.contains(definition.id())) {
                continue;
            }
            pool.add(definition);
            total += Math.max(1, definition.weight());
        }
        if (pool.isEmpty()) {
            return enabled().isEmpty() ? null : enabled().get(0);
        }
        int roll = random.nextInt(Math.max(1, total));
        for (SheepDefinition definition : pool) {
            roll -= Math.max(1, definition.weight());
            if (roll < 0) {
                return definition;
            }
        }
        return pool.get(pool.size() - 1);
    }

    public int size() {
        return definitions.size();
    }
}
