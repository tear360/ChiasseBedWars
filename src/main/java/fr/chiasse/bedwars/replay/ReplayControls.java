package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Items de contrôle affichés dans la hotbar pendant un replay.
 */
public final class ReplayControls {

    public static final NamespacedKey KEY = Objects.requireNonNull(
            NamespacedKey.fromString("chiassebedwars:replay_action"), "replay_action key");

    public static final String PAUSE = "pause";
    public static final String SPEED = "speed";
    public static final String CAMERA = "camera";
    public static final String TIMELINE = "timeline";
    public static final String QUIT = "quit";

    private ReplayControls() {
    }

    public static ItemStack item(String action, Material material, String name, String... lore) {
        ItemStack stack = Items.make(material, name, lore);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, action);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String actionOf(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
    }

    /** Hotbar traduite dans la langue du joueur (langue par défaut si null). */
    public static ItemStack[] hotbar(Player viewer) {
        return new ItemStack[]{
                item(PAUSE, Material.CLOCK, text(viewer, "gui.replay.hotbar.pause.name"),
                        text(viewer, "gui.replay.hotbar.pause.lore")),
                item(SPEED, Material.COMPARATOR, text(viewer, "gui.replay.hotbar.speed.name"),
                        text(viewer, "gui.replay.hotbar.speed.lore")),
                item(CAMERA, Material.SPYGLASS, text(viewer, "gui.replay.hotbar.camera.name"),
                        text(viewer, "gui.replay.hotbar.camera.lore")),
                item(TIMELINE, Material.BOOK, text(viewer, "gui.replay.hotbar.timeline.name"),
                        text(viewer, "gui.replay.hotbar.timeline.lore")),
                item(QUIT, Material.BARRIER, text(viewer, "gui.replay.hotbar.quit.name"),
                        text(viewer, "gui.replay.hotbar.quit.lore"))
        };
    }

    /** Variante sans spectateur : langue par défaut du serveur. */
    public static ItemStack[] hotbar() {
        return hotbar(null);
    }

    public static List<String> controlLore(Player viewer) {
        return lore(viewer, "gui.replay.hotbar.help");
    }

    public static List<String> controlLore() {
        return controlLore(null);
    }

    private static Language language(Player viewer) {
        ChiasseBedWars plugin = ChiasseBedWars.get();
        if (plugin == null || plugin.messages() == null) {
            return Language.FR;
        }
        return viewer == null ? plugin.messages().defaultLanguage() : plugin.messages().languageOf(viewer);
    }

    private static String text(Player viewer, String key) {
        ChiasseBedWars plugin = ChiasseBedWars.get();
        if (plugin == null || plugin.messages() == null) {
            return key;
        }
        return plugin.messages().get(language(viewer), key);
    }

    private static List<String> lore(Player viewer, String key) {
        ChiasseBedWars plugin = ChiasseBedWars.get();
        if (plugin == null || plugin.messages() == null) {
            return List.of(key);
        }
        return new ArrayList<>(plugin.messages().lore(language(viewer), key));
    }
}
