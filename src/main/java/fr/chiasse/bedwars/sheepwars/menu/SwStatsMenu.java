package fr.chiasse.bedwars.sheepwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.sheepwars.stats.SwProgress;
import fr.chiasse.bedwars.sheepwars.stats.SwStats;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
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
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
        PlayerProfile profile = module.plugin().profiles().get(viewer.getUniqueId(), viewer.getName());
        SwStats stats = profile.sheepwars == null ? new SwStats() : profile.sheepwars;
        set(4, Items.head(viewer.getUniqueId(), "&b&l" + viewer.getName(), List.of(
                "&fNiveau &b" + stats.level() + " &8| &fXP &b" + stats.xp,
                "&8" + Math.round(SwProgress.progress(stats.xp) * 100) + "% vers le niveau suivant")));

        set(19, stat(Material.EMERALD, "&aVictoires", stats.wins,
                "&7Winrate &f" + format(stats.winRate()) + "%"));
        set(20, stat(Material.REDSTONE, "&cDefaites", stats.losses,
                "&7Parties &f" + stats.games));
        set(21, stat(Material.IRON_SWORD, "&fEliminations", stats.kills,
                "&7Morts &f" + stats.deaths + " &8| &7K/D &f" + String.format(Locale.ROOT, "%.2f", stats.kd())));
        set(22, stat(Material.SHEEP_SPAWN_EGG, "&bMoutons lances", stats.sheepLaunched,
                "&7Touches &f" + stats.sheepHit + " &8| &7Precision &f" + format(stats.accuracy()) + "%"));
        set(23, stat(Material.PURPLE_WOOL, "&dLaines magiques", stats.magicWools,
                "&7Moutons neutres &f" + stats.neutralCaptured));
        set(24, stat(Material.CAKE, "&6Bonus recuperes", stats.bonusCollected,
                "&7Temps de jeu &f" + (stats.playtimeSeconds / 60) + " min"));
        set(40, Items.make(Material.ARROW, "&7Retour"), player -> {
            player.closeInventory();
            module.openMenu(player);
        });
    }

    private ItemStack stat(Material material, String name, int value, String lore) {
        return Items.make(material, name + " &8: &b" + value, List.of(lore));
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
