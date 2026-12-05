package fr.chiasse.bedwars.model;

import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;

import java.util.List;
import java.util.Locale;

/**
 * Couleurs d'équipe utilisées par les arènes et les parties.
 */
public enum TeamColor {

    RED("Rouge", "&c", ChatColor.RED, DyeColor.RED, Material.RED_WOOL, Material.RED_BED,
            Material.RED_STAINED_GLASS, Material.RED_CONCRETE, Material.RED_TERRACOTTA, Material.RED_BANNER),
    BLUE("Bleu", "&9", ChatColor.BLUE, DyeColor.BLUE, Material.BLUE_WOOL, Material.BLUE_BED,
            Material.BLUE_STAINED_GLASS, Material.BLUE_CONCRETE, Material.BLUE_TERRACOTTA, Material.BLUE_BANNER),
    GREEN("Vert", "&a", ChatColor.GREEN, DyeColor.GREEN, Material.GREEN_WOOL, Material.GREEN_BED,
            Material.GREEN_STAINED_GLASS, Material.GREEN_CONCRETE, Material.GREEN_TERRACOTTA, Material.GREEN_BANNER),
    YELLOW("Jaune", "&e", ChatColor.YELLOW, DyeColor.YELLOW, Material.YELLOW_WOOL, Material.YELLOW_BED,
            Material.YELLOW_STAINED_GLASS, Material.YELLOW_CONCRETE, Material.YELLOW_TERRACOTTA, Material.YELLOW_BANNER),
    AQUA("Cyan", "&b", ChatColor.AQUA, DyeColor.LIGHT_BLUE, Material.LIGHT_BLUE_WOOL, Material.LIGHT_BLUE_BED,
            Material.LIGHT_BLUE_STAINED_GLASS, Material.LIGHT_BLUE_CONCRETE, Material.LIGHT_BLUE_TERRACOTTA, Material.LIGHT_BLUE_BANNER),
    WHITE("Blanc", "&f", ChatColor.WHITE, DyeColor.WHITE, Material.WHITE_WOOL, Material.WHITE_BED,
            Material.WHITE_STAINED_GLASS, Material.WHITE_CONCRETE, Material.WHITE_TERRACOTTA, Material.WHITE_BANNER),
    PINK("Rose", "&d", ChatColor.LIGHT_PURPLE, DyeColor.PINK, Material.PINK_WOOL, Material.PINK_BED,
            Material.PINK_STAINED_GLASS, Material.PINK_CONCRETE, Material.PINK_TERRACOTTA, Material.PINK_BANNER),
    GRAY("Gris", "&7", ChatColor.DARK_GRAY, DyeColor.GRAY, Material.GRAY_WOOL, Material.GRAY_BED,
            Material.GRAY_STAINED_GLASS, Material.GRAY_CONCRETE, Material.GRAY_TERRACOTTA, Material.GRAY_BANNER);

    private final String display;
    private final String colorCode;
    private final ChatColor chatColor;
    private final DyeColor dye;
    private final Material wool;
    private final Material bed;
    private final Material glass;
    private final Material concrete;
    private final Material terracotta;
    private final Material banner;

    TeamColor(String display, String colorCode, ChatColor chatColor, DyeColor dye, Material wool, Material bed,
              Material glass, Material concrete, Material terracotta, Material banner) {
        this.display = display;
        this.colorCode = colorCode;
        this.chatColor = chatColor;
        this.dye = dye;
        this.wool = wool;
        this.bed = bed;
        this.glass = glass;
        this.concrete = concrete;
        this.terracotta = terracotta;
        this.banner = banner;
    }

    public String display() {
        return display;
    }

    public String colorCode() {
        return colorCode;
    }

    public String colored() {
        return colorCode + display;
    }

    public ChatColor chatColor() {
        return chatColor;
    }

    public DyeColor dye() {
        return dye;
    }

    public Material wool() {
        return wool;
    }

    public Material bed() {
        return bed;
    }

    public Material glass() {
        return glass;
    }

    public Material concrete() {
        return concrete;
    }

    public Material terracotta() {
        return terracotta;
    }

    public Material banner() {
        return banner;
    }

    public String tag() {
        return colorCode + display.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    public static TeamColor parse(String input) {
        if (input == null) {
            return RED;
        }
        for (TeamColor team : values()) {
            if (team.name().equalsIgnoreCase(input) || team.display.equalsIgnoreCase(input)) {
                return team;
            }
        }
        return RED;
    }

    /** Couleurs disposées de facon équilibrée pour un nombre d'équipes donné. */
    public static List<TeamColor> balanced(int teams) {
        List<TeamColor> order;
        switch (teams) {
            case 1 -> order = List.of(RED);
            case 2 -> order = List.of(RED, BLUE);
            case 3 -> order = List.of(RED, BLUE, GREEN);
            case 4 -> order = List.of(RED, BLUE, GREEN, YELLOW);
            case 5 -> order = List.of(RED, BLUE, GREEN, YELLOW, AQUA);
            case 6 -> order = List.of(RED, BLUE, GREEN, YELLOW, AQUA, PINK);
            case 7 -> order = List.of(RED, BLUE, GREEN, YELLOW, AQUA, PINK, WHITE);
            default -> order = List.of(RED, BLUE, GREEN, YELLOW, AQUA, PINK, WHITE, GRAY);
        }
        return order;
    }
}
