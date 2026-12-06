package fr.chiasse.bedwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Base commune de toutes les interfaces graphiques du plugin.
 * Une instance de menu est destinée à un seul spectateur à la fois.
 */
public abstract class Menu implements InventoryHolder {

    protected final ChiasseBedWars plugin;
    protected final String title;
    protected final int rows;
    private final ItemStack[] contents;
    private final Map<Integer, BiConsumer<Player, ClickType>> handlers = new HashMap<>();
    private Inventory inventory;
    private Consumer<Player> closeHandler;

    protected Menu(ChiasseBedWars plugin, String title, int rows) {
        this.plugin = plugin;
        this.title = title;
        this.rows = Math.max(1, Math.min(6, rows));
        this.contents = new ItemStack[this.rows * 9];
    }

    public abstract void build(Player viewer);

    /**
     * Titre de l'inventaire pour un spectateur donne. Les menus qui affichent
     * un titre traduit surchargent cette methode et utilisent {@link #tr}.
     */
    protected String titleFor(Player viewer) {
        return title;
    }

    /** Message traduit dans la langue du spectateur. */
    protected String tr(Player viewer, String key, Object... placeholders) {
        return plugin.messages().get(plugin.messages().languageOf(viewer), key, placeholders);
    }

    /** Libelle traduit avec repli sur une valeur de l'enum. */
    protected String label(Player viewer, String key, String fallback) {
        return plugin.messages().translatedOr(plugin.messages().languageOf(viewer), key, fallback);
    }

    /** Nom du mode de jeu traduit pour le spectateur. */
    protected String modeName(Player viewer, GameModeType mode) {
        return plugin.messages().modeName(plugin.messages().languageOf(viewer), mode);
    }

    /** Lignes de lore traduites (une ligne par \n). */
    protected java.util.List<String> trLore(Player viewer, String key, Object... placeholders) {
        return plugin.messages().lore(plugin.messages().languageOf(viewer), key, placeholders);
    }

    public final void open(Player viewer) {
        handlers.clear();
        Arrays.fill(contents, null);
        build(viewer);
        inventory = Bukkit.createInventory(this, rows * 9, Text.c(titleFor(viewer)));
        for (int i = 0; i < contents.length; i++) {
            inventory.setItem(i, contents[i]);
        }
        viewer.openInventory(inventory);
        plugin.menus().track(viewer, this);
    }

    public void refresh(Player viewer) {
        if (inventory == null) {
            return;
        }
        handlers.clear();
        Arrays.fill(contents, null);
        build(viewer);
        for (int i = 0; i < contents.length; i++) {
            inventory.setItem(i, contents[i]);
        }
        viewer.updateInventory();
    }

    public void click(Player player, int slot, ClickType clickType) {
        BiConsumer<Player, ClickType> handler = handlers.get(slot);
        if (handler != null) {
            handler.accept(player, clickType);
        }
    }

    public void closed(Player player) {
        if (closeHandler != null) {
            closeHandler.accept(player);
        }
    }

    public Menu onClose(Consumer<Player> handler) {
        this.closeHandler = handler;
        return this;
    }

    protected void set(int slot, ItemStack item) {
        if (slot >= 0 && slot < contents.length) {
            contents[slot] = item;
        }
    }

    protected void set(int slot, ItemStack item, BiConsumer<Player, ClickType> handler) {
        set(slot, item);
        if (handler != null) {
            handlers.put(slot, handler);
        }
    }

    protected void set(int slot, ItemStack item, Consumer<Player> handler) {
        set(slot, item, handler == null ? null : (player, click) -> handler.accept(player));
    }

    protected void border(Material material, String name) {
        ItemStack filler = isBorderlessBottom() ? null : null;
        if (filler == null) {
            ItemStack pane = fr.chiasse.bedwars.util.Items.make(material, name == null ? " " : name);
            for (int slot = 0; slot < contents.length; slot++) {
                if (contents[slot] == null) {
                    contents[slot] = pane;
                }
            }
        }
    }

    protected void fillEmpty(Material material, String name) {
        ItemStack pane = fr.chiasse.bedwars.util.Items.make(material, name == null ? " " : name);
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] == null) {
                contents[slot] = pane;
            }
        }
    }

    protected boolean isBorderlessBottom() {
        return false;
    }

    protected int size() {
        return rows * 9;
    }

    public String title() {
        return title;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
