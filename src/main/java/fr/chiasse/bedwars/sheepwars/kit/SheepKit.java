package fr.chiasse.bedwars.sheepwars.kit;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;

/**
 * Kits de SheepWars, repris du plugin open source killax-d/SheepWars
 * (GPLv3) : meme liste de kits, memes progres 1 a 5. Le code est reecrit,
 * seul le gameplay est repris.
 */
public enum SheepKit {

    ARCHER("archer", "sw.kit.archer"),
    BONUS_SHEEP("bonus-sheep", "sw.kit.bonus_sheep"),
    HARDNESS_SHEEP("hardness-sheep", "sw.kit.hardness_sheep"),
    MOBILITY("mobility", "sw.kit.mobility"),
    PYROMAN("pyroman", "sw.kit.pyroman"),
    SUPPORT("support", "sw.kit.support"),
    SWORDSMAN("swordsman", "sw.kit.swordsman");

    private final String id;
    private final String key;

    SheepKit(String id, String key) {
        this.id = id;
        this.key = key;
    }

    public String id() {
        return id;
    }

    public String messageKey() {
        return key;
    }

    public static SheepKit parse(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.toLowerCase(Locale.ROOT).trim();
        for (SheepKit kit : values()) {
            if (kit.id.equals(value) || kit.name().equalsIgnoreCase(value)) {
                return kit;
            }
        }
        return null;
    }

    /**
     * Applique le materiel et les effets du kit. Le niveau va de 1 a 5.
     */
    public void apply(ChiasseBedWars plugin, Player player, int level, SheepDefinition sheep) {
        int lvl = Math.max(1, Math.min(5, level));
        switch (this) {
            case ARCHER -> {
                ItemStack bow = new ItemStack(Material.BOW);
                enchant(bow, Enchantment.PUNCH, lvl >= 5 ? 2 : 1);
                if (lvl >= 3) {
                    enchant(bow, Enchantment.POWER, 1);
                }
                player.getInventory().setItem(0, bow);
                player.getInventory().setItem(1, new ItemStack(Material.ARROW, 16 + 8 * lvl));
                effect(player, PotionEffectType.SPEED, 20 * 60 * 10, Math.min(1, lvl / 3));
            }
            case BONUS_SHEEP -> {
                int extra = lvl;
                ItemStack stack = SheepItems.create(plugin, sheep, extra,
                        plugin.messages().languageOf(player));
                player.getInventory().addItem(stack);
                effect(player, PotionEffectType.ABSORPTION, 20 * 60 * 10, lvl >= 4 ? 1 : 0);
            }
            case HARDNESS_SHEEP -> {
                effect(player, PotionEffectType.ABSORPTION, 20 * 60 * 10, Math.min(3, lvl / 2 + 1));
                ItemStack legs = new ItemStack(lvl >= 4 ? Material.IRON_LEGGINGS : Material.LEATHER_LEGGINGS);
                if (lvl >= 3) {
                    enchant(legs, Enchantment.PROTECTION, 1);
                }
                player.getInventory().setLeggings(legs);
            }
            case MOBILITY -> {
                ItemStack boots = new ItemStack(Material.LEATHER_BOOTS);
                enchant(boots, Enchantment.FEATHER_FALLING, Math.min(4, lvl));
                player.getInventory().setBoots(boots);
                effect(player, PotionEffectType.SPEED, 20 * 60 * 10, lvl >= 4 ? 1 : 0);
            }
            case PYROMAN -> {
                ItemStack chest = new ItemStack(Material.GOLDEN_CHESTPLATE);
                enchant(chest, Enchantment.FIRE_PROTECTION, Math.min(4, lvl));
                player.getInventory().setChestplate(chest);
                ItemStack sword = new ItemStack(Material.STONE_SWORD);
                if (lvl >= 2) {
                    enchant(sword, Enchantment.FIRE_ASPECT, lvl >= 5 ? 2 : 1);
                }
                player.getInventory().setItem(8, sword);
                effect(player, PotionEffectType.FIRE_RESISTANCE, 20 * 60 * 10, 0);
                effect(player, PotionEffectType.ABSORPTION, 20 * 60 * 10, 0);
            }
            case SUPPORT -> {
                ItemStack stack = SheepItems.create(plugin, sheep, 2,
                        plugin.messages().languageOf(player));
                player.getInventory().addItem(stack);
                effect(player, PotionEffectType.REGENERATION, 20 * 20, 0);
                effect(player, PotionEffectType.ABSORPTION, 20 * 60 * 10, 0);
            }
            case SWORDSMAN -> {
                ItemStack sword = new ItemStack(lvl >= 4 ? Material.STONE_SWORD : Material.WOODEN_SWORD);
                enchant(sword, Enchantment.SHARPNESS, lvl >= 3 ? (lvl >= 5 ? 3 : 2) : 1);
                if (lvl >= 2) {
                    enchant(sword, Enchantment.KNOCKBACK, lvl >= 5 ? 2 : 1);
                }
                player.getInventory().setItem(8, sword);
                effect(player, PotionEffectType.SPEED, 20 * 60 * 10, 0);
                if (lvl >= 3) {
                    effect(player, PotionEffectType.ABSORPTION, 20 * 60 * 10, 0);
                }
            }
            default -> {
            }
        }
    }

    private static void enchant(ItemStack stack, Enchantment enchantment, int level) {
        if (level <= 0) {
            return;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.addEnchant(enchantment, level, true);
        stack.setItemMeta(meta);
    }

    private static void effect(Player player, PotionEffectType type, int ticks, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, ticks, Math.max(0, amplifier), true, false));
    }

    /** Langue utilisee pour nommer le kit dans les menus. */
    public String display(ChiasseBedWars plugin, Language language) {
        return plugin.messages().get(language == null ? plugin.messages().defaultLanguage() : language, key);
    }
}
