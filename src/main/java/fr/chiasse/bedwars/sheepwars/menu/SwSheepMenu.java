package fr.chiasse.bedwars.sheepwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Encyclopedie : un item par mouton, avec capacite, stats et conseil
 * d'utilisation. Un clic donne le mouton en mode entrainement admin.
 */
public final class SwSheepMenu extends Menu {

    private final SheepWarsModule module;

    public SwSheepMenu(SheepWarsModule module) {
        super(module.plugin(), module.plugin().messages().get("sw.menu.encyclopedia"), 6);
        this.module = module;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "sw.menu.encyclopedia");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.LIGHT_BLUE_STAINED_GLASS_PANE, " ");
        int slot = 10;
        for (SheepDefinition definition : module.registry().all()) {
            set(slot++, item(viewer, definition), player -> {
                if (!player.hasPermission("chiasse.bedwars.sheepwars.admin")) {
                    return;
                }
                player.getInventory().addItem(SheepItems.create(module.plugin(), definition, 1,
                        module.plugin().messages().languageOf(player)));
            });
        }
        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player -> {
            player.closeInventory();
            module.openMenu(player);
        });
    }

    private ItemStack item(Player viewer, SheepDefinition definition) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + tr(viewer, definition.type().messageKey() + ".desc"));
        lore.add("&8&m                        ");
        lore.add(tr(viewer, "gui.sheepwars.sheep.rarity", "value", definition.rarity().colored()));
        lore.add(tr(viewer, "gui.sheepwars.sheep.ability",
                "value", tr(viewer, definition.type().messageKey() + ".ability")));
        lore.add(tr(viewer, "gui.sheepwars.sheep.radius",
                "radius", format(definition.radius()),
                "damage", format(definition.damage())));
        lore.add(tr(viewer, "gui.sheepwars.sheep.duration",
                "duration", definition.durationTicks() / 20,
                "cooldown", definition.cooldownTicks() / 20));
        lore.add(tr(viewer, "gui.sheepwars.sheep.launch",
                "value", tr(viewer, definition.bowOnly()
                        ? "gui.sheepwars.sheep.launch-bow"
                        : "gui.sheepwars.sheep.launch-any")));
        lore.add(" ");
        lore.add(tr(viewer, "gui.sheepwars.sheep.tip.line",
                "value", tr(viewer, "gui.sheepwars.sheep.tip." + definition.id())));
        if (viewer.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            lore.add(tr(viewer, "gui.sheepwars.sheep.admin-click"));
        }
        ItemStack stack = SheepItems.create(module.plugin(), definition, 1,
                module.plugin().messages().languageOf(viewer));
        org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.lore(fr.chiasse.bedwars.util.Text.c(lore));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
