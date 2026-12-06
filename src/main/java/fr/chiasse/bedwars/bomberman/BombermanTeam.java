package fr.chiasse.bedwars.bomberman;

import org.bukkit.Material;

import java.util.List;

/**
 * Les quatre cellules de depart de Bomberman.
 *
 * Les coordonnees sont partagees par le builder d'arene, les menus et la
 * documentation de la map.
 */
public enum BombermanTeam {

    RED("Rouge", "&c", Material.RED_CONCRETE, Material.RED_STAINED_GLASS, Material.RED_WOOL,
            List.of(new Cell(-9, -9), new Cell(-5, -9))),
    BLUE("Bleu", "&9", Material.BLUE_CONCRETE, Material.BLUE_STAINED_GLASS, Material.BLUE_WOOL,
            List.of(new Cell(9, -9), new Cell(5, -9))),
    PURPLE("Violet", "&5", Material.PURPLE_CONCRETE, Material.PURPLE_STAINED_GLASS, Material.PURPLE_WOOL,
            List.of(new Cell(-9, 8), new Cell(-5, 8))),
    ORANGE("Orange", "&6", Material.ORANGE_CONCRETE, Material.ORANGE_STAINED_GLASS, Material.ORANGE_WOOL,
            List.of(new Cell(9, 8), new Cell(5, 8)));

    /** Coordonnees x/z d'une cellule de lobby. */
    public record Cell(int x, int z) {
    }

    private final String display;
    private final String colorCode;
    private final Material concrete;
    private final Material glass;
    private final Material wool;
    private final List<Cell> cells;

    BombermanTeam(String display, String colorCode, Material concrete, Material glass,
                  Material wool, List<Cell> cells) {
        this.display = display;
        this.colorCode = colorCode;
        this.concrete = concrete;
        this.glass = glass;
        this.wool = wool;
        this.cells = cells;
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

    public Material concrete() {
        return concrete;
    }

    public Material glass() {
        return glass;
    }

    public Material wool() {
        return wool;
    }

    public List<Cell> cells() {
        return cells;
    }

    public Cell cell(int index) {
        return cells.get(Math.max(0, Math.min(cells.size() - 1, index)));
    }

    public static BombermanTeam parse(String value) {
        if (value == null) {
            return null;
        }
        for (BombermanTeam team : values()) {
            if (team.name().equalsIgnoreCase(value) || team.display.equalsIgnoreCase(value)) {
                return team;
            }
        }
        return null;
    }
}
