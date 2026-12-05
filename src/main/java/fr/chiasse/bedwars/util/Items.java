package fr.chiasse.bedwars.util;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Arrays;

/**
 * Fabrication d'items d'interface.
 */
public final class Items {

    private Items() {
    }

    public static ItemStack make(Material material, String name, String... lore) {
        return make(material, 1, name, Arrays.asList(lore));
    }

    public static ItemStack make(Material material, String name, List<String> lore) {
        return make(material, 1, name, lore);
    }

    public static ItemStack make(Material material, int amount, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material == null ? Material.STONE : material, Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.displayName(Text.c(name));
            }
            if (lore != null && !lore.isEmpty()) {
                meta.lore(Text.c(lore));
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack named(Material material, String name) {
        return make(material, name);
    }

    public static ItemStack amount(Material material, int amount) {
        return new ItemStack(material, Math.max(1, amount));
    }

    public static ItemStack glow(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack head(UUID uuid, String name, List<String> lore) {
        ItemStack stack = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof SkullMeta skull && uuid != null) {
            skull.setOwningPlayer(org.bukkit.Bukkit.getOfflinePlayer(uuid));
            if (name != null) {
                skull.displayName(Text.c(name));
            }
            if (lore != null) {
                skull.lore(Text.c(lore));
            }
            stack.setItemMeta(skull);
        }
        return stack;
    }

    public static void giveOrDrop(org.bukkit.entity.Player player, ItemStack... items) {
        if (player == null) {
            return;
        }
        for (ItemStack item : items) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            player.getInventory().addItem(item).forEach((index, leftover) ->
                    player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        }
    }

    public static boolean empty(ItemStack stack) {
        return stack == null || stack.getType() == Material.AIR;
    }

    public static List<String> lines(String... lines) {
        return new ArrayList<>(Arrays.asList(lines));
    }
}
