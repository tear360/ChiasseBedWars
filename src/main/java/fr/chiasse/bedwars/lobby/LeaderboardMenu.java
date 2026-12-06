package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Classements du lobby (victoires, kills, lits, classement).
 */
public final class LeaderboardMenu extends LobbyMenu {

    private static final String[] METRICS = {"wins", "kills", "bedsBroken", "rating"};
    private static final String[] METRIC_KEYS = {
            "gui.lobby.leaderboard.metric.wins",
            "gui.lobby.leaderboard.metric.kills",
            "gui.lobby.leaderboard.metric.beds",
            "gui.lobby.leaderboard.metric.rating"
    };
    private static final Material[] ICONS = {Material.GOLD_BLOCK, Material.IRON_SWORD, Material.RED_BED, Material.EMERALD};

    private int metricIndex;

    public LeaderboardMenu(ChiasseBedWars plugin, int metricIndex) {
        super(plugin, "&8» &6Classements", 6);
        this.metricIndex = Math.max(0, Math.min(METRICS.length - 1, metricIndex));
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.lobby.leaderboard.title");
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        BwApi api = Services.ready() ? Services.api() : null;
        for (int i = 0; i < METRICS.length; i++) {
            final int index = i;
            set(45 + i * 2, Items.make(ICONS[i],
                    (i == metricIndex ? "&e&l" : "&7") + tr(viewer, METRIC_KEYS[i]),
                    List.of(tr(viewer, i == metricIndex
                            ? "gui.lobby.leaderboard.metric.current"
                            : "gui.lobby.leaderboard.metric.click"))), player -> {
                metricIndex = index;
                refresh(player);
            });
        }
        if (api == null) {
            set(22, Items.make(Material.BARRIER, tr(viewer, "gui.lobby.leaderboard.unavailable")));
            addClose(53, viewer);
            return;
        }
        List<PlayerProfile> top = api.stats().leaderboard(METRICS[metricIndex], 10);
        if (top.isEmpty()) {
            set(22, Items.make(Material.COBWEB, tr(viewer, "gui.lobby.leaderboard.empty.name"),
                    trLore(viewer, "gui.lobby.leaderboard.empty.lore")));
        }
        int slot = 10;
        for (int i = 0; i < top.size() && slot < 44; i++) {
            PlayerProfile profile = top.get(i);
            int value = api.stats().value(profile, METRICS[metricIndex]);
            String name = (i == 0 ? "&6" : i == 1 ? "&f" : i == 2 ? "&c" : "&7") + "#" + (i + 1) + " &f" + profile.nameOrUnknown();
            set(slot, Items.head(profile.id(), name,
                    List.of(tr(viewer, "gui.lobby.leaderboard.entry.value",
                                    "metric", tr(viewer, METRIC_KEYS[metricIndex]), "value", value),
                            tr(viewer, "gui.common.level", "level", profile.level),
                            tr(viewer, "gui.lobby.leaderboard.entry.division",
                                    "division", profile.rated.tier().colored()))));
            slot++;
            if (slot % 9 == 6) {
                slot += 3;
            }
        }
        set(49, Items.make(Material.PAPER, tr(viewer, "gui.lobby.leaderboard.self.name"),
                List.of(tr(viewer, "gui.lobby.leaderboard.self.value", "value", api.stats().value(
                        api.profiles().get(viewer.getUniqueId(), viewer.getName()), METRICS[metricIndex])))));
        addClose(53, viewer);
    }
}
