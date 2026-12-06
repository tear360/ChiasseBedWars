package fr.chiasse.bedwars.training;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * Inventaires et objets du mode entraînement.
 */
public final class TrainingKits {

    private TrainingKits() {
    }

    public static NamespacedKey actionKey(org.bukkit.plugin.Plugin plugin) {
        return new NamespacedKey(plugin, "training_action");
    }

    public static NamespacedKey dummyKey(org.bukkit.plugin.Plugin plugin) {
        return new NamespacedKey(plugin, "training_dummy");
    }

    public static void clear(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.setHealth(Math.min(20.0, player.getMaxHealth()));
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        player.setGameMode(GameMode.SURVIVAL);
    }

    public static void give(Player player, CourseType type, org.bukkit.plugin.Plugin plugin) {
        if (type == CourseType.PVP || type == CourseType.DUEL) {
            giveDuelKit(player, DuelKit.SWORD, plugin);
            return;
        }
        clear(player);
        switch (type) {
            case BRIDGE -> {
                player.getInventory().addItem(new ItemStack(Material.SANDSTONE, 64));
                player.getInventory().addItem(new ItemStack(Material.OAK_PLANKS, 64));
            }
            case BED -> {
                player.getInventory().addItem(enchanted(Material.IRON_PICKAXE, Enchantment.EFFICIENCY, 3));
                player.getInventory().addItem(enchanted(Material.IRON_SWORD, Enchantment.SHARPNESS, 1));
            }
            case PARKOUR -> {
                // aucun objet : les sauts suffisent
            }
            default -> {
            }
        }
        addActions(player, plugin);
    }

    public static void giveDuelKit(Player player, DuelKit kit, org.bukkit.plugin.Plugin plugin) {
        clear(player);
        DuelKit selected = kit == null ? DuelKit.SWORD : kit;
        switch (selected) {
            case SWORD -> {
                player.getInventory().addItem(enchanted(Material.IRON_SWORD, Enchantment.SHARPNESS, 1));
                player.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, 2));
                leatherArmor(player);
            }
            case ARCHER -> {
                player.getInventory().addItem(enchanted(Material.BOW, Enchantment.POWER, 1));
                player.getInventory().addItem(new ItemStack(Material.ARROW, 24));
                player.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD));
                leatherArmor(player);
            }
            case TANK -> {
                player.getInventory().addItem(enchanted(Material.IRON_AXE, Enchantment.SHARPNESS, 1));
                player.getInventory().addItem(new ItemStack(Material.SHIELD));
                player.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, 3));
                player.getInventory().setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
                player.getInventory().setLeggings(new ItemStack(Material.IRON_LEGGINGS));
                player.getInventory().setBoots(new ItemStack(Material.IRON_BOOTS));
                player.getInventory().setHelmet(new ItemStack(Material.IRON_HELMET));
            }
        }
        addActions(player, plugin);
    }

    private static void leatherArmor(Player player) {
        player.getInventory().setHelmet(new ItemStack(Material.LEATHER_HELMET));
        player.getInventory().setChestplate(new ItemStack(Material.LEATHER_CHESTPLATE));
        player.getInventory().setLeggings(new ItemStack(Material.LEATHER_LEGGINGS));
        player.getInventory().setBoots(new ItemStack(Material.LEATHER_BOOTS));
    }

    private static void addActions(Player player, org.bukkit.plugin.Plugin plugin) {
        fr.chiasse.bedwars.ChiasseBedWars bedwars = fr.chiasse.bedwars.ChiasseBedWars.get();
        if (bedwars != null && bedwars.messages() != null) {
            fr.chiasse.bedwars.core.Messages messages = bedwars.messages();
            fr.chiasse.bedwars.i18n.Language language = messages.languageOf(player);
            player.getInventory().setItem(8, actionItem(plugin, "quit", Material.BARRIER,
                    messages.get(language, "gui.training.action.quit.name"),
                    List.of(messages.get(language, "gui.training.action.quit.lore"))));
            player.getInventory().setItem(7, actionItem(plugin, "restart", Material.CLOCK,
                    messages.get(language, "gui.training.action.restart.name"),
                    List.of(messages.get(language, "gui.training.action.restart.lore"))));
            return;
        }
        player.getInventory().setItem(8, actionItem(plugin, "quit", Material.BARRIER,
                "&c&lQuitter", List.of("&7Retourne au lobby.")));
        player.getInventory().setItem(7, actionItem(plugin, "restart", Material.CLOCK,
                "&e&lRecommencer", List.of("&7Relance le parcours depuis le début.")));
    }

    public static ItemStack actionItem(org.bukkit.plugin.Plugin plugin, String action, Material material,
                                       String name, List<String> lore) {
        ItemStack stack = fr.chiasse.bedwars.util.Items.make(material, name, lore);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(actionKey(plugin), PersistentDataType.STRING, action);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String action(org.bukkit.plugin.Plugin plugin, ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(actionKey(plugin), PersistentDataType.STRING);
    }

    private static ItemStack enchanted(Material material, Enchantment enchantment, int level) {
        ItemStack stack = new ItemStack(material);
        stack.addUnsafeEnchantment(enchantment, level);
        return stack;
    }
}
