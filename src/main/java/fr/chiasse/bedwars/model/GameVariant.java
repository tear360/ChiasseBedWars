package fr.chiasse.bedwars.model;

/**
 * Variantes de partie.
 */
public enum GameVariant {

    NORMAL("Partie classique", "&a"),
    RATED("Partie classée", "&6"),
    PRIVATE("Partie privée", "&d"),
    TRAINING("Entraînement", "&b");

    private final String display;
    private final String color;

    GameVariant(String display, String color) {
        this.display = display;
        this.color = color;
    }

    public String display() {
        return display;
    }

    public String colored() {
        return color + display;
    }

    public boolean ranked() {
        return this == RATED;
    }

    public static GameVariant parse(String input) {
        if (input == null) {
            return NORMAL;
        }
        for (GameVariant variant : values()) {
            if (variant.name().equalsIgnoreCase(input)) {
                return variant;
            }
        }
        return NORMAL;
    }
}
