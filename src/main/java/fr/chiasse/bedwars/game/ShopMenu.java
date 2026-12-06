package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

/**
 * Boutique : achat verifie et atomique, aucune duplication possible.
 */
public final class ShopMenu extends Menu {

    private final Game game;
    private final ShopCatalog.Category category;

    public ShopMenu(Game game, ShopCatalog.Category category) {
        super(game.plugin(), "&8Boutique &7- &f" + category.name(), 6);
        this.game = game;
        this.category = category;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.shop.title", "category", tr(viewer, category.nameKey()));
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");

        List<ShopCatalog.Category> categories = ShopCatalog.categories();
        for (int i = 0; i < categories.size() && i < 8; i++) {
            ShopCatalog.Category cat = categories.get(i);
            boolean current = cat.id().equals(category.id());
            ItemStack icon = Items.make(cat.icon(),
                    (current ? "&a&l" : "&f") + tr(viewer, cat.nameKey()),
                    tr(viewer, "gui.shop.category.entries", "count", cat.entries().size()),
                    tr(viewer, current ? "gui.shop.category.open" : "gui.shop.category.click"));
            set(i, icon, (player, click) -> new ShopMenu(game, cat).open(player));
        }
        set(8, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());

        List<ShopCatalog.Entry> entries = category.entries();
        int slot = 9;
        for (ShopCatalog.Entry entry : entries) {
            if (slot >= size()) {
                break;
            }
            ItemStack item = Items.make(entry.material(), entry.amount(),
                    (entry.amount() > 1 ? "&e" + entry.amount() + "x " : "") + tr(viewer, entry.nameKey()),
                    loreFor(viewer, entry));
            set(slot, item, (player, click) -> purchase(player, entry));
            slot++;
        }
    }

    private List<String> loreFor(Player viewer, ShopCatalog.Entry entry) {
        List<String> lore = new ArrayList<>();
        if (!entry.lore().isEmpty()) {
            lore.addAll(trLore(viewer, entry.loreKey()));
        }
        if (entry.action().equals("upgrades")) {
            lore.add(tr(viewer, "gui.shop.entry.upgrades-hint"));
        } else {
            lore.add(tr(viewer, "gui.shop.price",
                    "currency", tr(viewer, entry.currency().nameKey()),
                    "price", entry.price()));
        }
        lore.add("");
        lore.add(tr(viewer, "gui.shop.click-buy"));
        return lore;
    }

    private void purchase(Player player, ShopCatalog.Entry entry) {
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp == null || gp.spectator()) {
            return;
        }
        if (!game.state().active() && game.state() != fr.chiasse.bedwars.model.GameState.STARTING) {
            player.sendMessage(tr(player, "gui.shop.cannot-buy"));
            return;
        }
        if (entry.action().equals("upgrades")) {
            new UpgradeMenu(game, gp.team()).open(player);
            player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8f, 1.2f);
            return;
        }
        if (entry.price() <= 0) {
            return;
        }
        Material currency = entry.currency().material();
        int owned = count(player, currency);
        if (owned < entry.price()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
            player.sendMessage(tr(player, "gui.shop.missing",
                    "amount", entry.price() - owned,
                    "currency", tr(player, entry.currency().nameKey())));
            return;
        }
        if (!game.canPurchase(player)) {
            player.sendMessage(tr(player, "gui.shop.too-fast"));
            return;
        }
        if (!remove(player, currency, entry.price())) {
            player.sendMessage(tr(player, "gui.shop.cancelled"));
            return;
        }
        give(player, gp, entry);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        game.logReplay("purchase", entry.id());
    }

    private void give(Player player, GamePlayer gp, ShopCatalog.Entry entry) {
        TeamColor team = gp.team();
        switch (entry.action()) {
            case "wool" -> Items.giveOrDrop(player, new ItemStack(team.wool(), entry.amount()));
            case "sword" -> Items.giveOrDrop(player, sword(entry.argument(), gp));
            case "knockback" -> {
                ItemStack stick = new ItemStack(Material.STICK);
                ItemMeta meta = stick.getItemMeta();
                if (meta != null) {
                    meta.addEnchant(Enchantment.KNOCKBACK, 1, true);
                    meta.displayName(Text.c(tr(player, "gui.shop.item.knockback-stick")));
                    stick.setItemMeta(meta);
                }
                Items.giveOrDrop(player, stick);
            }
            case "armor" -> equipArmor(player, entry.argument(), team, gp);
            case "pickaxe" -> Items.giveOrDrop(player, tool(Material.valueOf(entry.argument().toUpperCase() + "_PICKAXE"),
                    Enchantment.EFFICIENCY, 2, gp));
            case "axe" -> Items.giveOrDrop(player, tool(Material.valueOf(entry.argument().toUpperCase() + "_AXE"),
                    Enchantment.EFFICIENCY, 2, gp));
            case "shears" -> Items.giveOrDrop(player, tool(Material.SHEARS, Enchantment.EFFICIENCY, 1, gp));
            case "bow" -> Items.giveOrDrop(player, new ItemStack(Material.BOW));
            case "bow_power" -> {
                ItemStack bow = new ItemStack(Material.BOW);
                ItemMeta meta = bow.getItemMeta();
                if (meta != null) {
                    meta.addEnchant(Enchantment.POWER, 1, true);
                    bow.setItemMeta(meta);
                }
                Items.giveOrDrop(player, bow);
            }
            case "potion" -> givePotion(player, entry.argument());
            default -> Items.giveOrDrop(player, new ItemStack(entry.material(), entry.amount()));
        }
    }

    private ItemStack sword(String tier, GamePlayer gp) {
        Material material = switch (tier) {
            case "diamond" -> Material.DIAMOND_SWORD;
            case "iron" -> Material.IRON_SWORD;
            case "stone" -> Material.STONE_SWORD;
            default -> Material.WOODEN_SWORD;
        };
        ItemStack stack = new ItemStack(material);
        int sharpness = gp.team() == null ? 0 : game.teamUpgrade(gp.team(), "sharpness");
        if (sharpness > 0) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.SHARPNESS, sharpness, true);
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    private ItemStack tool(Material material, Enchantment enchantment, int level, GamePlayer gp) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.addEnchant(enchantment, level, true);
            meta.addEnchant(Enchantment.UNBREAKING, 2, true);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private void equipArmor(Player player, String tier, TeamColor team, GamePlayer gp) {
        Material[] pieces = switch (tier) {
            case "diamond" -> new Material[]{Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE,
                    Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS};
            case "iron" -> new Material[]{Material.IRON_HELMET, Material.IRON_CHESTPLATE,
                    Material.IRON_LEGGINGS, Material.IRON_BOOTS};
            default -> new Material[]{Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE,
                    Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS};
        };
        int protection = gp.team() == null ? 0 : game.teamUpgrade(gp.team(), "protection");
        ItemStack[] armor = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            ItemStack piece = new ItemStack(pieces[i]);
            ItemMeta meta = piece.getItemMeta();
            if (meta instanceof LeatherArmorMeta leather && team != null) {
                Color color = team.dye().getColor();
                leather.setColor(color);
            }
            if (meta != null && protection > 0) {
                meta.addEnchant(Enchantment.PROTECTION, protection, true);
            }
            if (meta != null) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                piece.setItemMeta(meta);
            }
            armor[i] = piece;
        }
        player.getInventory().setArmorContents(armor);
    }

    private void givePotion(Player player, String effect) {
        ItemStack potion = new ItemStack(Material.POTION);
        ItemMeta meta = potion.getItemMeta();
        if (meta instanceof PotionMeta potionMeta) {
            switch (effect) {
                case "speed" -> {
                    potionMeta.addCustomEffect(new PotionEffect(PotionEffectType.SPEED, 900, 1), true);
                    potionMeta.displayName(Text.c(tr(player, "gui.shop.item.potion-speed")));
                }
                case "jump" -> {
                    potionMeta.addCustomEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 900, 2), true);
                    potionMeta.displayName(Text.c(tr(player, "gui.shop.item.potion-jump")));
                }
                default -> {
                    potionMeta.addCustomEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 600, 0), true);
                    potionMeta.displayName(Text.c(tr(player, "gui.shop.item.potion-invisibility")));
                }
            }
            potion.setItemMeta(potionMeta);
        }
        Items.giveOrDrop(player, potion);
    }

    static int count(Player player, Material material) {
        int total = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                total += item.getAmount();
            }
        }
        return total;
    }

    static boolean remove(Player player, Material material, int amount) {
        if (amount <= 0) {
            return true;
        }
        if (count(player, material) < amount) {
            return false;
        }
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() != material) {
                continue;
            }
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) {
                contents[i] = null;
            }
        }
        player.getInventory().setContents(contents);
        player.updateInventory();
        return remaining <= 0;
    }
}
