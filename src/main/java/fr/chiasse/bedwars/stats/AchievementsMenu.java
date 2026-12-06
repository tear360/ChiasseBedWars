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
        super(plugin, "&8» &aSuccès", 6);
        this.target = target;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.stats.achievements.title",
                "player", target == null ? tr(viewer, "gui.common.unknown") : target.nameOrUnknown());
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
            lore.add("&7" + tr(viewer, "gui.stats.achievement." + achievement.id + ".description"));
            lore.add("");
            lore.add(unlocked ? tr(viewer, "gui.stats.achievement.unlocked")
                    : tr(viewer, "gui.stats.achievement.locked"));
            if (achievement.xp > 0) {
                lore.add(tr(viewer, "gui.stats.achievement.reward",
                        "xp", achievement.xp, "coins", achievement.coins));
            }
            if (achievement.rare) {
                lore.add(tr(viewer, "gui.stats.achievement.rare"));
            }
            Material material = unlocked ? achievement.icon : Material.GRAY_DYE;
            set(slot++, Items.make(material, (unlocked ? "&a" : "&c")
                    + tr(viewer, "gui.stats.achievement." + achievement.id + ".name"), lore));
        }
        int unlockedCount = target == null ? 0 : target.achievements.size();
        set(49, Items.make(Material.BOOK, tr(viewer, "gui.stats.achievement.progress-title"), List.of(
                tr(viewer, "gui.stats.achievement.progress",
                        "count", unlockedCount, "total", AchievementRegistry.ALL.size()))));
        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player -> plugin.menus().back(player));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
    }
}
