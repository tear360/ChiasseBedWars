package fr.chiasse.bedwars.game;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Catalogue de la boutique : categories, articles et prix.
 */
public final class ShopCatalog {

    public enum Currency {
        IRON(Material.IRON_INGOT, "Fer", "&f"),
        GOLD(Material.GOLD_INGOT, "Or", "&6"),
        DIAMOND(Material.DIAMOND, "Diamant", "&b"),
        EMERALD(Material.EMERALD, "Émeraude", "&a");

        private final Material material;
        private final String display;
        private final String color;

        Currency(Material material, String display, String color) {
            this.material = material;
            this.display = display;
            this.color = color;
        }

        public Material material() {
            return material;
        }

        public String display() {
            return display;
        }

        public String colored() {
            return color + display;
        }

        /** Cle de traduction du nom de la monnaie. */
        public String nameKey() {
            return "gui.shop.currency." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Entry(String id, String name, Material material, int amount, Currency currency,
                        int price, String action, String argument, List<String> lore) {

        /** Cle de traduction du nom de l'article. */
        public String nameKey() {
            return "gui.shop.entry." + id + ".name";
        }

        /** Cle de traduction de la premiere ligne de description. */
        public String loreKey() {
            return "gui.shop.entry." + id + ".lore";
        }
    }

    public record Category(String id, String name, Material icon, List<Entry> entries) {

        /** Cle de traduction du nom de la categorie. */
        public String nameKey() {
            return "gui.shop.category." + id + ".name";
        }
    }

    private static List<Category> categories;

    private ShopCatalog() {
    }

    private static Entry entry(String id, String name, Material material, int amount, Currency currency,
                              int price, String action, String argument, String... lore) {
        return new Entry(id, name, material, amount, currency, price, action, argument, List.of(lore));
    }

    public static List<Category> categories() {
        if (categories == null) {
            categories = build();
        }
        return categories;
    }

    public static Category category(String id) {
        for (Category category : categories()) {
            if (category.id().equalsIgnoreCase(id)) {
                return category;
            }
        }
        return categories().get(0);
    }

    public static Entry find(String id) {
        for (Category category : categories()) {
            for (Entry entry : category.entries()) {
                if (entry.id().equalsIgnoreCase(id)) {
                    return entry;
                }
            }
        }
        return null;
    }

    private static List<Category> build() {
        List<Category> list = new ArrayList<>();

        List<Entry> blocks = new ArrayList<>();
        blocks.add(entry("wool", "&fLaine d'équipe", Material.WHITE_WOOL, 16, Currency.IRON, 4, "wool", "", "&7Blocs de construction"));
        blocks.add(entry("glass", "&fVerre", Material.GLASS, 12, Currency.IRON, 12, "item", "", "&7Protège sans bloquer la vue"));
        blocks.add(entry("wood", "&6Planches", Material.OAK_PLANKS, 16, Currency.GOLD, 4, "item", "", "&7Résistant aux explosions"));
        blocks.add(entry("endstone", "&ePierre de l'End", Material.END_STONE, 12, Currency.IRON, 24, "item", "", "&7Très résistante"));
        blocks.add(entry("obsidian", "&5Obsidienne", Material.OBSIDIAN, 4, Currency.EMERALD, 4, "item", "", "&7Protection ultime du lit"));
        blocks.add(entry("ladder", "&fÉchelles", Material.LADDER, 16, Currency.IRON, 4, "item", "", "&7Escalade rapide"));
        list.add(new Category("blocks", "Blocs", Material.WHITE_WOOL, blocks));

        List<Entry> weapons = new ArrayList<>();
        weapons.add(entry("stone_sword", "&7Épée en pierre", Material.STONE_SWORD, 1, Currency.IRON, 10, "sword", "stone"));
        weapons.add(entry("iron_sword", "&fÉpée en fer", Material.IRON_SWORD, 1, Currency.GOLD, 7, "sword", "iron"));
        weapons.add(entry("diamond_sword", "&bÉpée en diamant", Material.DIAMOND_SWORD, 1, Currency.EMERALD, 4, "sword", "diamond"));
        weapons.add(entry("knockback_stick", "&6Bâton repousseur", Material.STICK, 1, Currency.GOLD, 5, "knockback", ""));
        list.add(new Category("weapons", "Armes", Material.IRON_SWORD, weapons));

        List<Entry> armor = new ArrayList<>();
        armor.add(entry("leather_armor", "&6Armure en cuir", Material.LEATHER_CHESTPLATE, 1, Currency.IRON, 20, "armor", "leather"));
        armor.add(entry("iron_armor", "&fArmure en fer", Material.IRON_CHESTPLATE, 1, Currency.GOLD, 12, "armor", "iron"));
        armor.add(entry("diamond_armor", "&bArmure en diamant", Material.DIAMOND_CHESTPLATE, 1, Currency.EMERALD, 6, "armor", "diamond"));
        list.add(new Category("armor", "Armure", Material.DIAMOND_CHESTPLATE, armor));

        List<Entry> tools = new ArrayList<>();
        tools.add(entry("iron_pickaxe", "&fPioche en fer", Material.IRON_PICKAXE, 1, Currency.IRON, 10, "pickaxe", "iron"));
        tools.add(entry("diamond_pickaxe", "&bPioche en diamant", Material.DIAMOND_PICKAXE, 1, Currency.EMERALD, 3, "pickaxe", "diamond"));
        tools.add(entry("iron_axe", "&fHache en fer", Material.IRON_AXE, 1, Currency.IRON, 10, "axe", "iron"));
        tools.add(entry("shears", "&fCisailles", Material.SHEARS, 1, Currency.IRON, 20, "shears", ""));
        list.add(new Category("tools", "Outils", Material.IRON_PICKAXE, tools));

        List<Entry> ranged = new ArrayList<>();
        ranged.add(entry("bow", "&6Arc", Material.BOW, 1, Currency.GOLD, 12, "bow", ""));
        ranged.add(entry("arrows", "&fFlèches", Material.ARROW, 8, Currency.GOLD, 2, "item", ""));
        ranged.add(entry("power_bow", "&6Arc (Puissance I)", Material.BOW, 1, Currency.GOLD, 24, "bow_power", ""));
        list.add(new Category("ranged", "Distance", Material.BOW, ranged));

        List<Entry> potions = new ArrayList<>();
        potions.add(entry("speed_potion", "&bPotion de vitesse", Material.POTION, 1, Currency.EMERALD, 1, "potion", "speed"));
        potions.add(entry("jump_potion", "&aPotion de saut", Material.POTION, 1, Currency.EMERALD, 1, "potion", "jump"));
        potions.add(entry("invisibility_potion", "&7Potion d'invisibilité", Material.POTION, 1, Currency.EMERALD, 2, "potion", "invisibility"));
        list.add(new Category("potions", "Potions", Material.POTION, potions));

        List<Entry> utility = new ArrayList<>();
        utility.add(entry("golden_apple", "&6Pomme dorée", Material.GOLDEN_APPLE, 1, Currency.GOLD, 3, "item", ""));
        utility.add(entry("tnt", "&cTNT", Material.TNT, 1, Currency.GOLD, 8, "item", ""));
        utility.add(entry("ender_pearl", "&5Perle de l'End", Material.ENDER_PEARL, 1, Currency.EMERALD, 4, "item", ""));
        utility.add(entry("water_bucket", "&bSeau d'eau", Material.WATER_BUCKET, 1, Currency.GOLD, 3, "item", ""));
        list.add(new Category("utility", "Utilitaires", Material.TNT, utility));

        List<Entry> upgrades = new ArrayList<>();
        upgrades.add(entry("team_upgrades", "&bAméliorations d'équipe", Material.NETHER_STAR, 1, Currency.DIAMOND, 0, "upgrades", ""));
        list.add(new Category("upgrades", "Améliorations", Material.NETHER_STAR, upgrades));

        return list;
    }
}
