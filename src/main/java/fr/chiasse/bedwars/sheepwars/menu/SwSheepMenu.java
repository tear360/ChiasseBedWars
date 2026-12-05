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
        set(49, Items.make(Material.ARROW, "&7Retour"), player -> {
            player.closeInventory();
            module.openMenu(player);
        });
    }

    private ItemStack item(Player viewer, SheepDefinition definition) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + module.plugin().messages().get(module.plugin().messages().languageOf(viewer),
                definition.type().messageKey() + ".desc"));
        lore.add("&8&m                        ");
        lore.add("&fRarete &8: " + definition.rarity().colored());
        lore.add("&fCapacite &8: &f" + module.plugin().messages().get(
                module.plugin().messages().languageOf(viewer), definition.type().messageKey() + ".ability"));
        lore.add("&fRayon &8: &b" + String.format(java.util.Locale.ROOT, "%.1f", definition.radius())
                + " &8| &fDegats &8: &c" + String.format(java.util.Locale.ROOT, "%.1f", definition.damage()));
        lore.add("&fDuree &8: &b" + (definition.durationTicks() / 20) + "s"
                + " &8| &fRecharge &8: &b" + (definition.cooldownTicks() / 20) + "s");
        lore.add("&fLancement &8: &b" + (definition.bowOnly() ? "arc" : "main ou arc"));
        lore.add(" ");
        lore.add("&7Conseil : " + conseil(definition));
        if (viewer.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            lore.add("&8Clic : recevoir ce mouton (admin).");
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

    private String conseil(SheepDefinition definition) {
        return switch (definition.id()) {
            case "explosive" -> "vise le bord d'une ile pour projeter l'adversaire dans le vide.";
            case "poison" -> "lance-le sur une zone de rassemblement pour forcer la dispersion.";
            case "slowing" -> "coupe une retraite ou empeche un saut.";
            case "healer" -> "garde-le pour ton equipe : il soigne aussi les alliees proches.";
            case "flame" -> "les degats de feu empechent la regeneration adverse.";
            case "ice" -> "la zone glissante casse les appuis au bord des iles.";
            case "repulsor" -> "une onde de choc au centre peut vider une plateforme.";
            case "protector" -> "lance-le avant un assaut pour absorber les premiers coups.";
            case "lightning" -> "touche plusieurs adversaires et les etourdit.";
            case "teleporter" -> "un saut vers une ile secondaire, jamais dans le vide.";
            default -> "combine-le avec les autres moutons.";
        };
    }
}
