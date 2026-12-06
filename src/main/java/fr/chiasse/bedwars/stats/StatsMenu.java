package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.RatedTier;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fiche de statistiques d'un joueur.
 */
public final class StatsMenu extends Menu {

    private final StatsServiceImpl stats;
    private final PlayerProfile target;

    public StatsMenu(ChiasseBedWars plugin, StatsServiceImpl stats, PlayerProfile target) {
        super(plugin, "&8» &eStatistiques", 6);
        this.stats = stats;
        this.target = target;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.stats.title",
                "player", target == null ? tr(viewer, "gui.common.unknown") : target.nameOrUnknown());
    }

    @Override
    public void build(Player viewer) {
        if (target == null) {
            set(22, Items.make(Material.BARRIER, tr(viewer, "gui.stats.profile-missing")));
            return;
        }
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");

        UUID id = target.id();
        List<String> headLore = new ArrayList<>();
        headLore.add(tr(viewer, "gui.stats.title-line", "title", titleName(viewer)));
        headLore.add(tr(viewer, "gui.stats.level-line",
                "level", target.level,
                "xp", ProgressionUtil.formatCoins(target.xp)));
        headLore.add(tr(viewer, "gui.stats.progress", "bar", ProgressionUtil.progressBar(target, 20)));
        headLore.add(tr(viewer, "gui.stats.next-level",
                "xp", ProgressionUtil.formatCoins(ProgressionUtil.xpToNextLevel(target)),
                "level", target.level + 1));
        headLore.add(tr(viewer, "gui.common.coins", "coins", ProgressionUtil.formatCoins(target.coins)));
        headLore.add("");
        headLore.add(tr(viewer, "gui.stats.playtime",
                "time", TimeUtil.duration(target.stats.playtimeSeconds)));
        set(4, Items.head(id, "&e" + target.nameOrUnknown(), headLore));

        set(19, Items.make(Material.GOLDEN_APPLE, tr(viewer, "gui.stats.wins.title"), List.of(
                tr(viewer, "gui.stats.wins.played", "count", target.stats.games),
                tr(viewer, "gui.stats.wins.wins", "count", target.stats.wins),
                tr(viewer, "gui.stats.wins.losses", "count", target.stats.losses),
                tr(viewer, "gui.stats.wins.rate", "rate", String.format("%.1f", target.stats.winRate())))));
        set(20, Items.make(Material.IRON_SWORD, tr(viewer, "gui.stats.combat.title"), List.of(
                tr(viewer, "gui.stats.combat.kills", "count", target.stats.kills),
                tr(viewer, "gui.stats.combat.deaths", "count", target.stats.deaths),
                tr(viewer, "gui.stats.combat.kd", "ratio", String.format("%.2f", target.stats.kd())),
                tr(viewer, "gui.stats.combat.final-kills", "count", target.stats.finalKills))));
        set(21, Items.make(Material.RED_BED, tr(viewer, "gui.stats.beds.title"), List.of(
                tr(viewer, "gui.stats.beds.broken", "count", target.stats.bedsBroken),
                tr(viewer, "gui.stats.beds.lost", "count", target.stats.bedsLost),
                tr(viewer, "gui.stats.beds.resources", "count", target.stats.resourcesCollected))));
        set(22, Items.make(Material.DIAMOND, tr(viewer, "gui.stats.rated.title"), List.of(
                tr(viewer, "gui.stats.rated.points", "points", target.rated.rating),
                tr(viewer, "gui.stats.rated.division", "division", RatedTier.of(target.rated.rating).colored()),
                tr(viewer, "gui.stats.rated.season", "season", target.rated.season),
                tr(viewer, "gui.stats.rated.placement", "count", target.rated.placementGames),
                tr(viewer, "gui.stats.rated.record",
                        "wins", target.rated.wins, "losses", target.rated.losses))));
        set(23, Items.make(Material.BLAZE_POWDER, tr(viewer, "gui.stats.streak.title"), List.of(
                tr(viewer, "gui.stats.streak.current", "count", target.stats.currentWinStreak),
                tr(viewer, "gui.stats.streak.best", "count", target.stats.bestWinStreak))));
        set(24, Items.make(Material.CLOCK, tr(viewer, "gui.stats.misc.title"), List.of(
                tr(viewer, "gui.stats.misc.damage", "count", target.stats.damageDealt),
                tr(viewer, "gui.stats.misc.blocks", "count", target.stats.blocksPlaced),
                tr(viewer, "gui.stats.misc.achievements",
                        "count", target.achievements.size(),
                        "total", AchievementRegistry.ALL.size()))));

        set(48, Items.make(Material.NETHER_STAR, tr(viewer, "gui.stats.leaderboard.name"),
                tr(viewer, "gui.stats.leaderboard-lore")), player -> openLeaderboard(player));
        set(49, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
        set(50, Items.make(Material.BOOK, tr(viewer, "gui.stats.achievements.name"), List.of(
                tr(viewer, "gui.stats.achievements-lore"),
                tr(viewer, "gui.stats.achievements-unlocked", "count", target.achievements.size()))),
                player -> openAchievements(player));
        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player -> plugin.menus().back(player));
    }

    private String titleName(Player viewer) {
        String key = Titles.key(target.title);
        if (key == null) {
            return tr(viewer, "gui.common.none");
        }
        return tr(viewer, key);
    }

    private void openLeaderboard(Player player) {
        new LeaderboardMenu(plugin, stats).open(player);
    }

    private void openAchievements(Player player) {
        new AchievementsMenu(plugin, target).open(player);
    }
}
