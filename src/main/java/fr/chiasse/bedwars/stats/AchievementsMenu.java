package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Liste des succès permanents.
 */
public final class AchievementsMenu extends Menu {

    private final PlayerProfile target;

    public AchievementsMenu(ChiasseBedWars plugin, PlayerProfile target) {
        super(plugin, "&8» &aSuccès &8· &f" + (target == null ? "?" : target.nameOrUnknown()), 6);
        this.target = target;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        int slot = 0;
        for (Achievement achievement : AchievementRegistry.ALL) {
            if (slot >= 45) {
                break;
            }
            boolean unlocked = target != null && target.achievements.contains(achievement.id);
            List<String> lore = new ArrayList<>();
            lore.add("&7" + achievement.description);
            lore.add("");
            lore.add(unlocked ? "&a✔ Débloqué" : "&c✘ Non débloqué");
            if (achievement.xp > 0) {
                lore.add("&7Récompense : &b+" + achievement.xp + " XP &7/ &6+" + achievement.coins + " pièces");
            }
            if (achievement.rare) {
                lore.add("&d★ Succès rare");
            }
            Material material = unlocked ? achievement.icon : Material.GRAY_DYE;
            set(slot++, Items.make(material, (unlocked ? "&a" : "&c") + achievement.display, lore));
        }
        int unlockedCount = target == null ? 0 : target.achievements.size();
        set(49, Items.make(Material.BOOK, "&eProgression",
                "&7Succès débloqués : &a" + unlockedCount + "&7/&f" + AchievementRegistry.ALL.size()));
        set(45, Items.make(Material.ARROW, "&7Retour"), player -> plugin.menus().back(player));
        set(53, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
    }
}
