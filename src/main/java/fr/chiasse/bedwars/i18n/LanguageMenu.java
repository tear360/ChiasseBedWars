package fr.chiasse.bedwars.i18n;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu de sélection de langue : une entrée par langue, la langue courante est
 * mise en évidence. Le choix est enregistré dans le profil du joueur et
 * s'applique immédiatement à tous les messages du plugin.
 */
public final class LanguageMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15};

    public LanguageMenu(ChiasseBedWars plugin) {
        super(plugin, plugin.messages().get("language.menu-title"), 3);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "language.menu-title");
    }

    @Override
    public void build(Player viewer) {
        Language current = plugin.messages().languageOf(viewer);
        List<Language> languages = List.of(Language.values());
        for (int index = 0; index < languages.size() && index < SLOTS.length; index++) {
            Language language = languages.get(index);
            List<String> lore = new ArrayList<>();
            if (language == current) {
                lore.add(tr(viewer, "language.current"));
            } else {
                lore.add(tr(viewer, "language.click"));
            }
            lore.add(tr(viewer, "language.server-default",
                    "language", plugin.messages().defaultLanguage().display()));
            ItemStack item = Items.make(language.icon(),
                    (language == current ? "&a" : "&f") + language.display(), lore);
            if (language == current) {
                Items.glow(item);
            }
            set(SLOTS[index], item, (player, click) -> {
                plugin.messages().setLanguage(player, language);
                refresh(player);
            });
        }
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
    }
}
