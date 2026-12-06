package fr.chiasse.bedwars.bomberman;

import org.bukkit.Material;

import java.util.List;
import java.util.Random;

/**
 * Bonus caches dans les caisses de cobblestone de l'arene.
 */
public enum BombermanBonus {

    EMERALD("Émeraude", Material.EMERALD, 20, "Ralentit les ennemis proches"),
    OBSIDIAN("Obsidienne", Material.OBSIDIAN, 16, "Aveugle les ennemis proches"),
    GOLD("Or", Material.GOLD_INGOT, 20, "Vitesse pendant 5 secondes"),
    TELEPORTER("Téléporteur", Material.ENDER_PEARL, 14, "Téléportation aléatoire"),
    PROTECTOR("Protecteur", Material.SHIELD, 14, "Résistance pendant 5 secondes"),
    CREEPER("Creeper", Material.CREEPER_HEAD, 10, "Un creeper allié"),
    MEGA_CREEPER("Méga-Creeper", Material.FIRE_CHARGE, 6, "Un creeper chargé");

    private final String display;
    private final Material icon;
    private final int weight;
    private final String description;

    BombermanBonus(String display, Material icon, int weight, String description) {
        this.display = display;
        this.icon = icon;
        this.weight = weight;
        this.description = description;
    }

    public String display() {
        return display;
    }

    public Material icon() {
        return icon;
    }

    public int weight() {
        return weight;
    }

    public String description() {
        return description;
    }

    public static BombermanBonus random(Random random) {
        int total = 0;
        for (BombermanBonus bonus : values()) {
            total += bonus.weight;
        }
        int roll = random.nextInt(Math.max(1, total));
        for (BombermanBonus bonus : values()) {
            roll -= bonus.weight;
            if (roll < 0) {
                return bonus;
            }
        }
        return EMERALD;
    }

    public static List<BombermanBonus> all() {
        return List.of(values());
    }
}
