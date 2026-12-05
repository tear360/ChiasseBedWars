package fr.chiasse.bedwars.model;

/**
 * Animations de victoire, activables/désactivables individuellement.
 */
public enum VictoryAnimation {

    PARTICLES("Particules", "particles", true),
    FIREWORKS("Feux d'artifice", "fireworks", true),
    PODIUM("Podium", "podium", true),
    SOUNDS("Sons de victoire", "sounds", true),
    TITLES("Titres à l'écran", "titles", true),
    CUSTOM("Effet personnalisé", "custom", false);

    private final String display;
    private final String key;
    private final boolean defaultEnabled;

    VictoryAnimation(String display, String key, boolean defaultEnabled) {
        this.display = display;
        this.key = key;
        this.defaultEnabled = defaultEnabled;
    }

    public String display() {
        return display;
    }

    public String key() {
        return key;
    }

    public boolean defaultEnabled() {
        return defaultEnabled;
    }

    public static VictoryAnimation parse(String input) {
        if (input == null) {
            return PARTICLES;
        }
        for (VictoryAnimation animation : values()) {
            if (animation.name().equalsIgnoreCase(input) || animation.key.equalsIgnoreCase(input)) {
                return animation;
            }
        }
        return PARTICLES;
    }
}
