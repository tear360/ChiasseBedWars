package fr.chiasse.bedwars.training;

import org.bukkit.Material;

/**
 * Kits proposés avant un duel d'entraînement.
 */
public enum DuelKit {

    SWORD("Épée", "Épée en fer, armure de cuir, pommes dorées.", Material.IRON_SWORD),
    ARCHER("Archer", "Arc power, 24 flèches et épée en bois.", Material.BOW),
    TANK("Tank", "Hache en fer, armure de fer, bouclier et pommes dorées.", Material.IRON_CHESTPLATE);

    private final String display;
    private final String description;
    private final Material icon;

    DuelKit(String display, String description, Material icon) {
        this.display = display;
        this.description = description;
        this.icon = icon;
    }

    public String display() {
        return display;
    }

    public String description() {
        return description;
    }

    public Material icon() {
        return icon;
    }

    public static DuelKit parse(String input) {
        if (input == null) {
            return SWORD;
        }
        for (DuelKit kit : values()) {
            if (kit.name().equalsIgnoreCase(input)) {
                return kit;
            }
        }
        return SWORD;
    }
}
