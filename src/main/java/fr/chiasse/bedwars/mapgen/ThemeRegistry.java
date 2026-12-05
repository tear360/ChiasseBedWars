package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.model.ThemeId;
import org.bukkit.Material;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Palettes completes des neuf themes disponibles.
 */
public final class ThemeRegistry {

    private static final ThemeRegistry INSTANCE = new ThemeRegistry();

    private final Map<ThemeId, ThemeDefinition> themes = new EnumMap<>(ThemeId.class);

    private ThemeRegistry() {
        register(new ThemeDefinition(ThemeId.MEDIEVAL,
                Material.GRASS_BLOCK, Material.STONE_BRICKS, Material.DIRT,
                Material.POLISHED_ANDESITE, Material.STONE_BRICKS, Material.GRAY_STAINED_GLASS,
                Material.LANTERN, Material.OAK_LOG,
                List.of("tours de pierre", "maisons a colombages", "ponts fortifies")));
        register(new ThemeDefinition(ThemeId.FUTURISTE,
                Material.POLISHED_BLACKSTONE, Material.LIGHT_GRAY_CONCRETE, Material.DEEPSLATE_TILES,
                Material.CYAN_CONCRETE, Material.SMOOTH_STONE, Material.CYAN_STAINED_GLASS,
                Material.SEA_LANTERN, Material.COPPER_BLOCK,
                List.of("pylones lumineux", "plaques metalliques", "domes de verre")));
        register(new ThemeDefinition(ThemeId.NATURE,
                Material.GRASS_BLOCK, Material.MOSS_BLOCK, Material.DIRT,
                Material.OAK_LEAVES, Material.MOSSY_COBBLESTONE, Material.LIME_STAINED_GLASS,
                Material.GLOWSTONE, Material.OAK_LOG,
                List.of("arbres geants", "cascades", "buissons fleuris")));
        register(new ThemeDefinition(ThemeId.VOLCANIQUE,
                Material.BLACKSTONE, Material.POLISHED_BLACKSTONE, Material.BASALT,
                Material.CRIMSON_NYLIUM, Material.POLISHED_BASALT, Material.RED_STAINED_GLASS,
                Material.SHROOMLIGHT, Material.MAGMA_BLOCK,
                List.of("piliers de basalte", "roches noires", "cristaux ardents")));
        register(new ThemeDefinition(ThemeId.CELESTE,
                Material.SMOOTH_QUARTZ, Material.QUARTZ_BLOCK, Material.WHITE_WOOL,
                Material.LIGHT_BLUE_CONCRETE, Material.QUARTZ_BRICKS, Material.WHITE_STAINED_GLASS,
                Material.SEA_LANTERN, Material.QUARTZ_PILLAR,
                List.of("iles flottantes", "nuages", "temples suspendus")));
        register(new ThemeDefinition(ThemeId.INDUSTRIEL,
                Material.SMOOTH_STONE, Material.DEEPSLATE_BRICKS, Material.COBBLESTONE,
                Material.COPPER_BLOCK, Material.ANDESITE, Material.GRAY_STAINED_GLASS,
                Material.REDSTONE_LAMP, Material.HOPPER,
                List.of("usines", "tuyaux", "cheminees")));
        register(new ThemeDefinition(ThemeId.DESERTIQUE,
                Material.SANDSTONE, Material.SMOOTH_SANDSTONE, Material.SAND,
                Material.CHISELED_SANDSTONE, Material.CUT_SANDSTONE, Material.YELLOW_STAINED_GLASS,
                Material.LANTERN, Material.TERRACOTTA,
                List.of("pyramides", "ruines", "temples de sable")));
        register(new ThemeDefinition(ThemeId.AQUATIQUE,
                Material.PRISMARINE, Material.DARK_PRISMARINE, Material.SAND,
                Material.TUBE_CORAL_BLOCK, Material.PRISMARINE_BRICKS, Material.CYAN_STAINED_GLASS,
                Material.SEA_LANTERN, Material.BRAIN_CORAL_BLOCK,
                List.of("recifs de corail", "iles tropicales", "structures sous-marines")));
        register(new ThemeDefinition(ThemeId.SPATIAL,
                Material.POLISHED_BLACKSTONE_BRICKS, Material.DARK_PRISMARINE, Material.OBSIDIAN,
                Material.PURPLE_CONCRETE, Material.POLISHED_DEEPSLATE, Material.PURPLE_STAINED_GLASS,
                Material.END_ROD, Material.IRON_BLOCK,
                List.of("stations orbitales", "panneaux solaires", "couloirs pressurises")));
    }

    private void register(ThemeDefinition definition) {
        themes.put(definition.id(), definition);
    }

    public static ThemeRegistry get() {
        return INSTANCE;
    }

    public ThemeDefinition of(ThemeId id) {
        ThemeDefinition definition = themes.get(id == null ? ThemeId.MEDIEVAL : id);
        return definition != null ? definition : themes.get(ThemeId.MEDIEVAL);
    }

    public List<ThemeId> all() {
        return List.copyOf(themes.keySet());
    }
}
