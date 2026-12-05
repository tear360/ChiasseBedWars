package fr.chiasse.bedwars.model;

/**
 * Thèmes visuels du générateur de maps.
 */
public enum ThemeId {

    MEDIEVAL("Médiéval", "Châteaux, tours de pierre et villages fortifiés.", "&6"),
    FUTURISTE("Futuriste", "Structures métalliques, néons et plateformes technologiques.", "&b"),
    NATURE("Nature", "Arbres géants, cascades et îles végétales.", "&a"),
    VOLCANIQUE("Volcanique", "Lave, roches noires et forteresses de basalte.", "&c"),
    CELESTE("Céleste", "Îles flottantes, nuages et temples suspendus.", "&f"),
    INDUSTRIEL("Industriel", "Usines, tuyaux et structures mécaniques.", "&7"),
    DESERTIQUE("Désertique", "Temples, ruines et pyramides de sable.", "&e"),
    AQUATIQUE("Aquatique", "Coraux, structures sous-marines et îles tropicales.", "&3"),
    SPATIAL("Spatial", "Stations spatiales et constructions futuristes.", "&5");

    private final String display;
    private final String description;
    private final String color;

    ThemeId(String display, String description, String color) {
        this.display = display;
        this.description = description;
        this.color = color;
    }

    public String display() {
        return display;
    }

    public String description() {
        return description;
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

    public static ThemeId parse(String input) {
        if (input == null) {
            return MEDIEVAL;
        }
        for (ThemeId theme : values()) {
            if (theme.name().equalsIgnoreCase(input) || theme.display.equalsIgnoreCase(input)) {
                return theme;
            }
        }
        return MEDIEVAL;
    }
}
