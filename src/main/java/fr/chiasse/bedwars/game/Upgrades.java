package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.game.ShopCatalog.Currency;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/**
 * Ameliorations d'equipe (aiguisage, protection, hate, forge, piege).
 */
public final class Upgrades {

    public record Upgrade(String key, String name, Material icon, int maxLevel,
                          List<Integer> diamondCosts, List<Integer> emeraldCosts, String description) {

        /** Cle de traduction du nom de l'amelioration. */
        public String nameKey() {
            return "gui.shop.upgrade." + key + ".name";
        }

        /** Cle de traduction de la description de l'amelioration. */
        public String descriptionKey() {
            return "gui.shop.upgrade." + key + ".description";
        }
    }

    public static final List<Upgrade> ALL = List.of(
            new Upgrade("sharpness", "&cAiguisage", Material.IRON_SWORD, 2,
                    List.of(2, 4), List.of(), "&7Épées plus tranchantes pour toute l'équipe"),
            new Upgrade("protection", "&bProtection", Material.IRON_CHESTPLATE, 3,
                    List.of(2, 4, 6), List.of(), "&7Réduit les dégâts subis par l'équipe"),
            new Upgrade("haste", "&eCélérité", Material.GOLDEN_PICKAXE, 2,
                    List.of(2, 4), List.of(), "&7Casse les blocs plus vite"),
            new Upgrade("forge", "&6Forge", Material.FURNACE, 3,
                    List.of(2, 4, 6), List.of(), "&7Générateurs d'équipe plus rapides"),
            new Upgrade("trap", "&5Piège", Material.TRIPWIRE_HOOK, 1,
                    List.of(), List.of(1), "&7Alerte et affaiblit les intrus")
    );

    private Upgrades() {
    }

    public static Upgrade byKey(String key) {
        for (Upgrade upgrade : ALL) {
            if (upgrade.key().equalsIgnoreCase(key)) {
                return upgrade;
            }
        }
        return null;
    }

    public static int price(Upgrade upgrade, int nextLevel) {
        int index = Math.max(0, nextLevel - 1);
        if (index < upgrade.diamondCosts().size()) {
            return upgrade.diamondCosts().get(index);
        }
        if (index < upgrade.emeraldCosts().size()) {
            return upgrade.emeraldCosts().get(index);
        }
        return 0;
    }

    public static Currency currency(Upgrade upgrade, int nextLevel) {
        int index = Math.max(0, nextLevel - 1);
        if (index < upgrade.diamondCosts().size()) {
            return Currency.DIAMOND;
        }
        return Currency.EMERALD;
    }

    public static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }

    /** Applique les ameliorations a l'equipement et aux effets d'un joueur. */
    public static void apply(Player player, GameTeam team) {
        if (player == null || team == null) {
            return;
        }
        int protection = team.upgrade("protection");
        int sharpness = team.upgrade("sharpness");
        int haste = team.upgrade("haste");

        ItemStack[] armor = player.getInventory().getArmorContents();
        for (ItemStack piece : armor) {
            if (piece == null || piece.getType() == Material.AIR) {
                continue;
            }
            ItemMeta meta = piece.getItemMeta();
            if (meta == null) {
                continue;
            }
            meta.removeEnchant(Enchantment.PROTECTION);
            if (protection > 0) {
                meta.addEnchant(Enchantment.PROTECTION, protection, true);
            }
            piece.setItemMeta(meta);
        }
        player.getInventory().setArmorContents(armor);

        if (sharpness > 0) {
            for (ItemStack item : player.getInventory().getContents()) {
                if (item == null) {
                    continue;
                }
                String type = item.getType().name();
                if (type.endsWith("_SWORD")) {
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        meta.removeEnchant(Enchantment.SHARPNESS);
                        meta.addEnchant(Enchantment.SHARPNESS, sharpness, true);
                        item.setItemMeta(meta);
                    }
                }
            }
        }
        if (haste > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 72_000, haste - 1, true, false, false));
        }
    }

    public static void clearHaste(Player player) {
        if (player != null) {
            player.removePotionEffect(PotionEffectType.HASTE);
        }
    }
}
