package fr.chiasse.bedwars.model;

import org.bukkit.Material;

/**
 * Effets d'élimination cosmétiques, choisis par chaque joueur.
 */
public enum KillEffectType {

    NONE("Aucun", 0, Material.BARRIER, "&7"),
    LIGHTNING("Foudre", 0, Material.LIGHTNING_ROD, "&e"),
    BLOOD("Éclat sanglant", 1, Material.REDSTONE, "&c"),
    FIREWORK("Feu d'artifice", 2, Material.FIREWORK_ROCKET, "&d"),
    SOULS("Âmes tourmentées", 3, Material.SOUL_TORCH, "&3"),
    SNOW("Tempête de neige", 4, Material.SNOWBALL, "&f"),
    TORNADO("Tornade", 5, Material.FEATHER, "&b"),
    HEARTS("Pluie de coeurs", 6, Material.POPPY, "&d"),
    MELODY("Mélodie", 7, Material.NOTE_BLOCK, "&a"),
    FLAME("Colonne de feu", 8, Material.BLAZE_POWDER, "&6"),
    VOID("Écho du vide", 10, Material.ENDER_PEARL, "&5"),
    TOTEM("Bénédiction", 12, Material.TOTEM_OF_UNDYING, "&e");

    private final String display;
    private final int requiredLevel;
    private final Material icon;
    private final String color;

    KillEffectType(String display, int requiredLevel, Material icon, String color) {
        this.display = display;
        this.requiredLevel = requiredLevel;
        this.icon = icon;
        this.color = color;
    }

    public String display() {
        return display;
    }

    public int requiredLevel() {
        return requiredLevel;
    }

    public Material icon() {
        return icon;
    }

    public String color() {
        return color;
    }

    public String colored() {
        return color + display;
    }

    public static KillEffectType parse(String input) {
        if (input == null) {
            return NONE;
        }
        for (KillEffectType type : values()) {
            if (type.name().equalsIgnoreCase(input)) {
                return type;
            }
        }
        return NONE;
    }
}
