package fr.chiasse.bedwars.model;

import org.bukkit.Material;

/**
 * Ressources produites par les générateurs.
 */
public enum GeneratorType {

    IRON("Fer", Material.IRON_INGOT, "&f", "iron-seconds", 2.0),
    GOLD("Or", Material.GOLD_INGOT, "&6", "gold-seconds", 8.0),
    DIAMOND("Diamant", Material.DIAMOND, "&b", "diamond-seconds", 30.0),
    EMERALD("Émeraude", Material.EMERALD, "&a", "emerald-seconds", 60.0);

    private final String display;
    private final Material material;
    private final String color;
    private final String configKey;
    private final double baseSeconds;

    GeneratorType(String display, Material material, String color, String configKey, double baseSeconds) {
        this.display = display;
        this.material = material;
        this.color = color;
        this.configKey = configKey;
        this.baseSeconds = baseSeconds;
    }

    public String display() {
        return display;
    }

    public Material material() {
        return material;
    }

    public String color() {
        return color;
    }

    public String colored() {
        return color + display;
    }

    public String configKey() {
        return configKey;
    }

    public double baseSeconds() {
        return baseSeconds;
    }

    public boolean teamGenerator() {
        return this == IRON || this == GOLD;
    }

    public static GeneratorType parse(String input) {
        if (input == null) {
            return IRON;
        }
        for (GeneratorType type : values()) {
            if (type.name().equalsIgnoreCase(input)) {
                return type;
            }
        }
        return IRON;
    }
}
