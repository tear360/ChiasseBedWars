package fr.chiasse.bedwars.sheepwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.sheepwars.stats.SwProgress;
import fr.chiasse.bedwars.sheepwars.stats.SwStats;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Statistiques SheepWars d'un joueur, separees de celles de BedWars.
 */
public final class SwStatsMenu extends Menu {

    private final SheepWarsModule module;

    public SwStatsMenu(SheepWarsModule module) {
        super(module.plugin(), module.plugin().messages().get("sw.menu.stats"), 5);
        this.module = module;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "sw.menu.stats");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
        PlayerProfile profile = module.plugin().profiles().get(viewer.getUniqueId(), viewer.getName());
        SwStats stats = profile.sheepwars == null ? new SwStats() : profile.sheepwars;
        set(4, Items.head(viewer.getUniqueId(), "&b&l" + viewer.getName(), List.of(
                tr(viewer, "gui.sheepwars.stats.level", "level", stats.level(), "xp", stats.xp),
                tr(viewer, "gui.sheepwars.stats.progress",
                        "percent", Math.round(SwProgress.progress(stats.xp) * 100)))));

        set(19, stat(viewer, Material.EMERALD, "wins", stats.wins,
                tr(viewer, "gui.sheepwars.stats.wins.lore",
                        "rate", format(stats.winRate()))));
        set(20, stat(viewer, Material.REDSTONE, "losses", stats.losses,
                tr(viewer, "gui.sheepwars.stats.losses.lore", "games", stats.games)));
        set(21, stat(viewer, Material.IRON_SWORD, "kills", stats.kills,
                tr(viewer, "gui.sheepwars.stats.kills.lore",
                        "deaths", stats.deaths,
                        "kd", String.format(Locale.ROOT, "%.2f", stats.kd()))));
        set(22, stat(viewer, Material.SHEEP_SPAWN_EGG, "sheep", stats.sheepLaunched,
                tr(viewer, "gui.sheepwars.stats.sheep.lore",
                        "hits", stats.sheepHit,
                        "accuracy", format(stats.accuracy()))));
        set(23, stat(viewer, Material.PURPLE_WOOL, "wools", stats.magicWools,
                tr(viewer, "gui.sheepwars.stats.wools.lore", "neutral", stats.neutralCaptured)));
        set(24, stat(viewer, Material.CAKE, "bonus", stats.bonusCollected,
                tr(viewer, "gui.sheepwars.stats.bonus.lore",
                        "minutes", stats.playtimeSeconds / 60)));
        set(40, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player -> {
            player.closeInventory();
            module.openMenu(player);
        });
    }

    private ItemStack stat(Player viewer, Material material, String id, int value, String lore) {
        return Items.make(material,
                tr(viewer, "gui.sheepwars.stats." + id + ".name", "value", value),
                List.of(lore));
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
