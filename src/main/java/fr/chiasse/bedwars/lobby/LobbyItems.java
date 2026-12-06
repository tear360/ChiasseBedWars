package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * Items de la hotbar du lobby et leur identification.
 */
public final class LobbyItems {

    public static final String QUEUE = "queue";
    public static final String COSMETICS = "cosmetics";
    public static final String DAILY = "daily";
    public static final String SOCIAL = "social";
    public static final String SERVER = "server";

    private LobbyItems() {
    }

    public static NamespacedKey key() {
        return new NamespacedKey(ChiasseBedWars.get(), "lobby_item");
    }

    public static ItemStack item(String id, Material material, String name, List<String> lore) {
        ItemStack stack = Items.make(material, name, lore);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(key(), PersistentDataType.STRING, id);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String idOf(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(key(), PersistentDataType.STRING);
    }

    public static boolean isLobbyItem(ItemStack stack) {
        return idOf(stack) != null;
    }

    public static void give(Player player) {
        player.getInventory().clear();
        player.getInventory().setItem(0, item(QUEUE, Material.COMPASS, "&e&lJouer",
                List.of("&7Choisis ton mode et lance-toi.", "&7Clic droit pour ouvrir.")));
        player.getInventory().setItem(2, item(COSMETICS, Material.NETHER_STAR, "&d&lCosmétiques",
                List.of("&7Effets d'élimination et", "&7traînées de particules.")));
        player.getInventory().setItem(4, item(SOCIAL, Material.SLIME_BALL, "&a&lSocial",
                List.of("&7Émotes, amis et party.", "&7Clic droit pour ouvrir.")));
        player.getInventory().setItem(6, item(DAILY, Material.EMERALD, "&6&lQuotidien",
                List.of("&7Ta série actuelle et tes gains", "&7du jour.")));
        player.getInventory().setItem(8, item(SERVER, Material.FEATHER, "&b&lServeur",
                List.of("&7Stats, classements, replays,", "&7entraînement et infos.")));
        player.getInventory().setHeldItemSlot(0);
    }

    public static String nameOf(String id) {
        return switch (id) {
            case QUEUE -> "Files d'attente";
            case COSMETICS -> "Cosmétiques";
            case DAILY -> "Récompense quotidienne";
            case SOCIAL -> "Social";
            case SERVER -> "Serveur";
            default -> "Lobby";
        };
    }

    public static String coloredName(String id) {
        return Text.color("&e" + nameOf(id));
    }
}
