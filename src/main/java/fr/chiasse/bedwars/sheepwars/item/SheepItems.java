package fr.chiasse.bedwars.sheepwars.item;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Items de moutons : un oeuf de mouton avec un custom model data propre a
 * chaque type (rendu 3D par le resource pack) et l'identifiant du type stocke
 * dans le conteneur persistant.
 */
public final class SheepItems {

    private static final String KEY_NAME = "sw_sheep";

    private SheepItems() {
    }

    public static NamespacedKey key(ChiasseBedWars plugin) {
        return new NamespacedKey(plugin, KEY_NAME);
    }

    public static ItemStack create(ChiasseBedWars plugin, SheepDefinition definition, int amount, Language language) {
        if (definition == null) {
            return new ItemStack(Material.AIR);
        }
        Language lang = language == null ? plugin.messages().defaultLanguage() : language;
        List<String> lore = new ArrayList<>();
        lore.add("&7" + plugin.messages().get(lang, definition.type().messageKey() + ".desc"));
        lore.add("&8&m                        ");
        lore.add(plugin.messages().get(lang, "gui.sheepwars.item.ability",
                "value", plugin.messages().get(lang, definition.type().messageKey() + ".ability")));
        lore.add(plugin.messages().get(lang, "gui.sheepwars.item.stats",
                "radius", String.format(java.util.Locale.ROOT, "%.1f", definition.radius()),
                "damage", String.format(java.util.Locale.ROOT, "%.1f", definition.damage())));
        lore.add(plugin.messages().get(lang, "gui.sheepwars.item.cooldown",
                "seconds", definition.cooldownTicks() / 20)
                + (definition.bowOnly() ? plugin.messages().get(lang, "gui.sheepwars.item.cooldown-bow") : ""));
        lore.add(plugin.messages().get(lang, "gui.sheepwars.item.rarity",
                "value", definition.rarity().colored()));
        lore.add(" ");
        lore.add("&e" + plugin.messages().get(lang, definition.bowOnly() ? "sw.item.shoot" : "sw.item.throw"));

        ItemStack stack = Items.make(Material.SHEEP_SPAWN_EGG, amount, rarityName(plugin, lang, definition), lore);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(definition.customModelData());
            meta.getPersistentDataContainer().set(key(plugin), PersistentDataType.STRING, definition.id());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private static String rarityName(ChiasseBedWars plugin, Language language, SheepDefinition definition) {
        return definition.rarity().color() + "&l" + plugin.messages().get(language, definition.type().messageKey() + ".name")
                + " &8x" + definition.amountPerThrow();
    }

    /** Identifiant du type de mouton porte par l'item, ou null. */
    public static String typeOf(ChiasseBedWars plugin, ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR || !stack.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(key(plugin), PersistentDataType.STRING);
    }

    public static boolean isSheepItem(ChiasseBedWars plugin, ItemStack stack) {
        return typeOf(plugin, stack) != null;
    }

    public static int countSheep(ChiasseBedWars plugin, org.bukkit.entity.Player player) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (isSheepItem(plugin, stack)) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    public static String coloredName(ChiasseBedWars plugin, SheepDefinition definition) {
        return Text.color(definition.rarity().color() + definition.display());
    }
}
