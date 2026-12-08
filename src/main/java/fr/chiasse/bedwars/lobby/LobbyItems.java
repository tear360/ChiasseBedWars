package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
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

    public static ItemStack item(String id, UiIcon icon, String name, List<String> lore) {
        ItemStack stack = UiItems.make(icon, name, lore);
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
        ChiasseBedWars plugin = ChiasseBedWars.get();
        Language language = plugin.messages().languageOf(player);
        player.getInventory().clear();
        player.getInventory().setItem(0, item(QUEUE, UiIcon.PLAY,
                plugin.messages().get(language, "gui.lobby.items.play.name"),
                plugin.messages().lore(language, "gui.lobby.items.play.lore")));
        player.getInventory().setItem(2, item(COSMETICS, UiIcon.COSMETICS,
                plugin.messages().get(language, "gui.lobby.items.cosmetics.name"),
                plugin.messages().lore(language, "gui.lobby.items.cosmetics.lore")));
        player.getInventory().setItem(4, item(SOCIAL, UiIcon.SOCIAL,
                plugin.messages().get(language, "gui.lobby.items.social.name"),
                plugin.messages().lore(language, "gui.lobby.items.social.lore")));
        player.getInventory().setItem(6, item(DAILY, UiIcon.DAILY,
                plugin.messages().get(language, "gui.lobby.items.daily.name"),
                plugin.messages().lore(language, "gui.lobby.items.daily.lore")));
        player.getInventory().setItem(8, item(SERVER, UiIcon.SETTINGS,
                plugin.messages().get(language, "gui.lobby.items.server.name"),
                plugin.messages().lore(language, "gui.lobby.items.server.lore")));
        player.getInventory().setHeldItemSlot(0);
    }

    /** Nom traduit de l'item, dans la langue par defaut du serveur. */
    public static String nameOf(String id) {
        ChiasseBedWars plugin = ChiasseBedWars.get();
        String key = switch (id) {
            case QUEUE -> "gui.lobby.items.queue.name";
            case COSMETICS -> "gui.lobby.items.cosmetics.label";
            case DAILY -> "gui.lobby.items.daily.label";
            case SOCIAL -> "gui.lobby.items.social.label";
            case SERVER -> "gui.lobby.items.server.label";
            default -> "gui.lobby.items.lobby.label";
        };
        return plugin.messages().get(key);
    }

    public static String coloredName(String id) {
        return Text.color("&e" + nameOf(id));
    }
}
