package fr.chiasse.bedwars.util;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * Items d'interface colorés : le matériau vanilla sert de secours et le
 * custom_model_data sélectionne l'icône du resource pack.
 */
public final class UiItems {

    private UiItems() {
    }

    public static ItemStack make(UiIcon icon, String name, String... lore) {
        return make(icon, name, List.of(lore));
    }

    public static ItemStack make(UiIcon icon, String name, List<String> lore) {
        if (icon == null) {
            return Items.make(null, name, lore);
        }
        return decorate(Items.make(icon.material(), name, lore), icon);
    }

    public static ItemStack makeForMode(String modeId, org.bukkit.Material fallback, String name, List<String> lore) {
        UiIcon icon = switch (modeId == null ? "" : modeId.toLowerCase(java.util.Locale.ROOT)) {
            case "bedwars" -> UiIcon.BEDWARS;
            case "sheepwars" -> UiIcon.SHEEPWARS;
            default -> null;
        };
        return icon == null ? Items.make(fallback, name, lore) : make(icon, name, lore);
    }

    public static ItemStack decorate(ItemStack stack, UiIcon icon) {
        if (stack == null || icon == null || stack.getType() != icon.material()) {
            return stack;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(icon.customModelData());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack decorate(ItemStack stack, String modeId) {
        if ("bedwars".equalsIgnoreCase(modeId)) {
            return decorate(stack, UiIcon.BEDWARS);
        }
        if ("sheepwars".equalsIgnoreCase(modeId)) {
            return decorate(stack, UiIcon.SHEEPWARS);
        }
        return stack;
    }
}
