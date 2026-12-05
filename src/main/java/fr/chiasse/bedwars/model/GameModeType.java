package fr.chiasse.bedwars.model;

import org.bukkit.Material;

/**
 * Modes de jeu : taille d'équipe et nombre d'équipes.
 */
public enum GameModeType {

    SOLO("Solo", 1, 8, Material.IRON_SWORD, "&a"),
    DUO("Duo", 2, 8, Material.IRON_CHESTPLATE, "&b"),
    TRIO("Trio", 3, 4, Material.GOLDEN_SWORD, "&e"),
    SQUAD("Squad", 4, 4, Material.DIAMOND_SWORD, "&d");

    private final String display;
    private final int teamSize;
    private final int teams;
    private final Material icon;
    private final String color;

    GameModeType(String display, int teamSize, int teams, Material icon, String color) {
        this.display = display;
        this.teamSize = teamSize;
        this.teams = teams;
        this.icon = icon;
        this.color = color;
    }

    public String display() {
        return display;
    }

    public int teamSize() {
        return teamSize;
    }

    public int teams() {
        return teams;
    }

    public int maxPlayers() {
        return teamSize * teams;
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

    public String key() {
        return name().toLowerCase();
    }

    public static GameModeType parse(String input) {
        if (input == null) {
            return SOLO;
        }
        for (GameModeType type : values()) {
            if (type.name().equalsIgnoreCase(input) || type.display.equalsIgnoreCase(input)) {
                return type;
            }
        }
        return SOLO;
    }
}
