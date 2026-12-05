package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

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

    public static ItemStack[] hotbar() {
        return new ItemStack[]{
                item(PAUSE, Material.CLOCK, "&eLecture / Pause", "&7Clique pour mettre en pause"),
                item(SPEED, Material.COMPARATOR, "&bVitesse",
                        "&7Clique pour changer la vitesse",
                        "&7Disponible : 0.5x, 1x, 2x, 4x"),
                item(CAMERA, Material.SPYGLASS, "&aCaméra",
                        "&7Caméra libre, suivi de joueur",
                        "&7et changements de perspective"),
                item(TIMELINE, Material.BOOK, "&dChronologie",
                        "&7Se déplacer dans le temps",
                        "&7Reculer et avancer"),
                item(QUIT, Material.BARRIER, "&cQuitter le replay",
                        "&7Retour au lobby")
        };
    }

    public static List<String> controlLore() {
        return List.of(
                "&8Replay ChiasseBedWars",
                "&7Clic gauche : lecture / pause",
                "&7Clic droit : menu de contrôle"
        );
    }
}
