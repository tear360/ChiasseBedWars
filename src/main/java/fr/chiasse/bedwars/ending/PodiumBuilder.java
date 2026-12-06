package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Petit podium (3 marches) construit près de la zone de fin de partie, avec
 * des hologrammes par catégorie. Tous les blocs modifiés sont sauvegardés et
 * restaurés à la fin de la cérémonie.
 */
public final class PodiumBuilder {

    private final ChiasseBedWars plugin;
    private final Map<Location, BlockData> previous = new LinkedHashMap<>();
    private final List<TextDisplay> holograms = new ArrayList<>();
    private boolean built;

    public PodiumBuilder(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public boolean built() {
        return built;
    }

    /**
     * Construit le podium à partir d'un point d'ancrage (position d'un joueur).
     * Ne fait rien si le monde est invalide.
     */
    public void build(World world, Location anchor, GameSummary summary, List<PodiumCategory> categories) {
        if (built || world == null || anchor == null || summary == null) {
            return;
        }
        int baseX = anchor.getBlockX() + 6;
        int baseY = Math.max(world.getMinHeight() + 4, anchor.getBlockY());
        int baseZ = anchor.getBlockZ() + 6;

        // Trois marches descendantes : 1er, 2e, 3e.
        buildStep(world, baseX, baseY, baseZ, 3, Material.GOLD_BLOCK, Material.SMOOTH_QUARTZ);
        buildStep(world, baseX + 5, baseY, baseZ, 2, Material.IRON_BLOCK, Material.SMOOTH_QUARTZ);
        buildStep(world, baseX + 10, baseY, baseZ, 1, Material.COPPER_BLOCK, Material.SMOOTH_QUARTZ);

        Language language = plugin.messages().defaultLanguage();
        String winnerName = winnerName(language, summary);
        TeamColor winnerColor = TeamColor.parse(summary.winnerTeam);
        spawnHologram(world, new Location(world, baseX + 1.5, baseY + 4.2, baseZ + 1.5),
                plugin.messages().get(language, "gui.ending.podium.first", "winner", winnerName));
        spawnHologram(world, new Location(world, baseX + 6.5, baseY + 3.2, baseZ + 1.5),
                plugin.messages().get(language, "gui.ending.podium.second", "team",
                        winnerColor == null
                                ? plugin.messages().get(language, "gui.ending.podium.none")
                                : winnerColor.colored()));
        spawnHologram(world, new Location(world, baseX + 11.5, baseY + 2.2, baseZ + 1.5),
                plugin.messages().get(language, "gui.ending.podium.third"));

        int index = 0;
        for (PodiumCategory category : categories) {
            PlayerResult best = category.best(summary);
            String name = best == null || best.name == null
                    ? plugin.messages().get(language, "gui.ending.podium.none")
                    : best.name;
            int value = category.value(best);
            spawnHologram(world,
                    new Location(world, baseX + index * 4 + 1.5, baseY + 6.0, baseZ + 1.5),
                    plugin.messages().get(language, "gui.ending.podium.category",
                            "title", plugin.messages().get(language, category.titleKey()),
                            "name", name,
                            "unit", plugin.messages().get(language, category.unitKey()),
                            "value", value));
            index++;
        }
        built = true;
    }

    private void buildStep(World world, int x, int y, int z, int height, Material top, Material base) {
        for (int dx = 0; dx < 3; dx++) {
            for (int dz = 0; dz < 3; dz++) {
                for (int dy = 0; dy < height; dy++) {
                    Material material = dy == height - 1 ? top : base;
                    set(world, x + dx, y + dy, z + dz, material);
                }
            }
        }
    }

    private void set(World world, int x, int y, int z, Material material) {
        Location location = new Location(world, x, y, z);
        previous.putIfAbsent(location, location.getBlock().getBlockData().clone());
        location.getBlock().setBlockData(material.createBlockData(), false);
    }

    private void spawnHologram(World world, Location location, String text) {
        try {
            TextDisplay display = world.spawn(location, TextDisplay.class, entity -> {
                entity.text(Text.c(text));
                entity.setBillboard(Display.Billboard.CENTER);
                entity.setSeeThrough(true);
                entity.setShadowed(true);
                entity.setDefaultBackground(false);
                entity.setAlignment(TextDisplay.TextAlignment.CENTER);
                entity.setPersistent(false);
            });
            holograms.add(display);
        } catch (Exception exception) {
            plugin.getLogger().fine("Hologramme de podium indisponible : " + exception.getMessage());
        }
    }

    private String winnerName(Language language, GameSummary summary) {
        if (summary.winnerTeam == null) {
            return plugin.messages().get(language, "gui.ending.podium.draw");
        }
        return plugin.messages().get(language, "gui.ending.podium.winner",
                "team", TeamColor.parse(summary.winnerTeam).colored());
    }

    /** Retire les hologrammes et restaure les blocs. */
    public void remove() {
        for (TextDisplay display : holograms) {
            if (display != null && display.isValid()) {
                display.remove();
            }
        }
        holograms.clear();
        for (Map.Entry<Location, BlockData> entry : previous.entrySet()) {
            try {
                Location location = entry.getKey();
                if (location.getWorld() != null && location.getWorld().isChunkLoaded(
                        location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
                    location.getBlock().setBlockData(entry.getValue(), false);
                }
            } catch (Exception ignored) {
                // monde deja decharge
            }
        }
        previous.clear();
        built = false;
    }
}
