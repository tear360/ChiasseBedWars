package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.model.ThemeId;
import org.bukkit.Material;

import java.util.List;

/**
 * Palette et ambiance d'un theme de map.
 */
public class ThemeDefinition {

    private final ThemeId id;
    private final Material surface;
    private final Material secondary;
    private final Material filler;
    private final Material accent;
    private final Material bridge;
    private final Material glass;
    private final Material light;
    private final Material decoration;
    private final List<String> structureNotes;

    public ThemeDefinition(ThemeId id, Material surface, Material secondary, Material filler,
                           Material accent, Material bridge, Material glass, Material light,
                           Material decoration, List<String> structureNotes) {
        this.id = id;
        this.surface = surface;
        this.secondary = secondary;
        this.filler = filler;
        this.accent = accent;
        this.bridge = bridge;
        this.glass = glass;
        this.light = light;
        this.decoration = decoration;
        this.structureNotes = structureNotes;
    }

    public ThemeId id() {
        return id;
    }

    public Material surface() {
        return surface;
    }

    public Material secondary() {
        return secondary;
    }

    public Material filler() {
        return filler;
    }

    public Material accent() {
        return accent;
    }

    public Material bridge() {
        return bridge;
    }

    public Material glass() {
        return glass;
    }

    public Material light() {
        return light;
    }

    public Material decoration() {
        return decoration;
    }

    public List<String> structureNotes() {
        return structureNotes;
    }
}
