package fr.chiasse.bedwars.sheepwars.sheep;

import org.bukkit.ChatColor;

/**
 * Rarete d'un mouton : purement cosmetique pour l'affichage, mais utilisee
 * comme poids dans la distribution (les legendaires sont plus rares).
 */
public enum Rarity {

    COMMON("Commune", "&7", ChatColor.GRAY, 60, 1.0),
    RARE("Rare", "&b", ChatColor.AQUA, 25, 1.15),
    EPIC("Epique", "&d", ChatColor.LIGHT_PURPLE, 12, 1.3),
    LEGENDARY("Legendaire", "&6", ChatColor.GOLD, 3, 1.55);

    private final String display;
    private final String color;
    private final ChatColor chatColor;
    private final int weight;
    private final double power;

    Rarity(String display, String color, ChatColor chatColor, int weight, double power) {
        this.display = display;
        this.color = color;
        this.chatColor = chatColor;
        this.weight = weight;
        this.power = power;
    }

    public String display() {
        return display;
    }

    public String color() {
        return color;
    }

    public String colored() {
        return color + display;
    }

    public ChatColor chatColor() {
        return chatColor;
    }

    /** Poids de tirage (plus grand = plus frequent). */
    public int weight() {
        return weight;
    }

    /** Multiplicateur d'intensite applique aux capacites. */
    public double power() {
        return power;
    }

    public static Rarity parse(String input, Rarity fallback) {
        if (input == null) {
            return fallback;
        }
        for (Rarity rarity : values()) {
            if (rarity.name().equalsIgnoreCase(input) || rarity.display.equalsIgnoreCase(input)) {
                return rarity;
            }
        }
        return fallback;
    }
}
