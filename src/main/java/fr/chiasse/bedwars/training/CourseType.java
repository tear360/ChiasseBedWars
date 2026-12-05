package fr.chiasse.bedwars.training;

import org.bukkit.Material;

/**
 * Les parcours d'entraînement disponibles.
 */
public enum CourseType {

    BRIDGE("bridge", "Pose de blocs", "Traverse le vide en posant des blocs le plus vite possible.",
            Material.SANDSTONE, 180, true),
    PARKOUR("parkour", "Parcours", "Enchaîne les sauts et les checkpoints sans tomber.",
            Material.LEATHER_BOOTS, 240, true),
    BED("bed", "Destruction de lit", "Casse la défense puis le lit protégé le plus vite possible.",
            Material.RED_BED, 180, true),
    PVP("pvp", "Combat PvP", "Élimine les mannequins d'entraînement.",
            Material.IRON_SWORD, 180, true),
    DUEL("duel_wins", "Arène de duel", "Affronte un autre joueur en 1v1, sans classement.",
            Material.DIAMOND_SWORD, 180, false);

    private final String key;
    private final String display;
    private final String description;
    private final Material icon;
    private final int durationSeconds;
    private final boolean timeBased;

    CourseType(String key, String display, String description, Material icon, int durationSeconds, boolean timeBased) {
        this.key = key;
        this.display = display;
        this.description = description;
        this.icon = icon;
        this.durationSeconds = durationSeconds;
        this.timeBased = timeBased;
    }

    public String key() {
        return key;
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

    public int durationSeconds() {
        return durationSeconds;
    }

    public boolean timeBased() {
        return timeBased;
    }

    public String recordLabel() {
        return timeBased ? "Meilleur temps" : "Total";
    }

    public static CourseType parse(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        for (CourseType type : values()) {
            if (type.name().equalsIgnoreCase(input)
                    || type.key.equalsIgnoreCase(input)
                    || type.display.equalsIgnoreCase(input)) {
                return type;
            }
        }
        if (input.equalsIgnoreCase("duel")) {
            return DUEL;
        }
        if (input.equalsIgnoreCase("bridging")) {
            return BRIDGE;
        }
        return null;
    }

    public static String formatMillis(long millis) {
        if (millis <= 0) {
            return "—";
        }
        long seconds = millis / 1000;
        long hundredths = (millis % 1000) / 10;
        if (seconds >= 60) {
            return String.format("%dm %02ds %02d", seconds / 60, seconds % 60, hundredths);
        }
        return String.format("%d.%02ds", seconds, hundredths);
    }

    public static String formatValue(String key, long value) {
        if ("duel_wins".equals(key) || "pvp_kills".equals(key)) {
            return value + "×";
        }
        return formatMillis(value);
    }
}
