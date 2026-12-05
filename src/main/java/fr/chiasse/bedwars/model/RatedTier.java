package fr.chiasse.bedwars.model;

/**
 * Divisions du classement compétitif.
 */
public enum RatedTier {

    BRONZE("Bronze", 0, "&c", "&c"),
    ARGENT("Argent", 900, "&7", "&7"),
    OR("Or", 1050, "&6", "&6"),
    PLATINE("Platine", 1200, "&b", "&b"),
    DIAMANT("Diamant", 1350, "&3", "&3"),
    EMERAUDE("Émeraude", 1500, "&a", "&a"),
    MAITRE("Maître", 1650, "&d", "&d"),
    GRAND_MAITRE("Grand Maître", 1800, "&4", "&4&l");

    private final String display;
    private final int minRating;
    private final String color;
    private final String boldColor;

    RatedTier(String display, int minRating, String color, String boldColor) {
        this.display = display;
        this.minRating = minRating;
        this.color = color;
        this.boldColor = boldColor;
    }

    public String display() {
        return display;
    }

    public int minRating() {
        return minRating;
    }

    public String color() {
        return color;
    }

    public String colored() {
        return color + display;
    }

    public String badge() {
        return boldColor + "[" + display + "]";
    }

    public static RatedTier of(int rating) {
        RatedTier result = BRONZE;
        for (RatedTier tier : values()) {
            if (rating >= tier.minRating) {
                result = tier;
            }
        }
        return result;
    }

    public RatedTier next() {
        RatedTier[] all = values();
        int index = ordinal() + 1;
        return index < all.length ? all[index] : null;
    }
}
