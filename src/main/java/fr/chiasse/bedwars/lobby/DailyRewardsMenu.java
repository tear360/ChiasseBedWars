package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Interface de la recompense quotidienne.
 */
public final class DailyRewardsMenu extends LobbyMenu {

    private final DailyRewards rewards;

    public DailyRewardsMenu(ChiasseBedWars plugin, DailyRewards rewards) {
        super(plugin, "&8» &6Récompense quotidienne", 4);
        this.rewards = rewards;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.lobby.daily.title");
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        PlayerProfile profile = Services.ready()
                ? Services.api().profiles().get(viewer.getUniqueId(), viewer.getName())
                : new PlayerProfile(viewer.getUniqueId(), viewer.getName());

        long coins = plugin.config().longValue("lobby.daily-rewards.coins", 100);
        long xp = plugin.config().longValue("lobby.daily-rewards.xp", 250);
        boolean canClaim = rewards.canClaim(viewer);

        set(4, Items.make(Material.CLOCK, tr(viewer, "gui.lobby.daily.streak.name"),
                List.of(tr(viewer, "gui.lobby.daily.streak.days", "days", profile.dailyStreak),
                        tr(viewer, "gui.lobby.daily.streak.hint.1"),
                        tr(viewer, "gui.lobby.daily.streak.hint.2"),
                        tr(viewer, "gui.lobby.daily.streak.last",
                                "date", TimeUtil.ago(profile.lastDailyReward)))));

        var rewardItem = Items.make(Material.EMERALD,
                tr(viewer, canClaim ? "gui.lobby.daily.claim.name" : "gui.lobby.daily.claimed.name"),
                trLore(viewer, canClaim ? "gui.lobby.daily.claim.lore" : "gui.lobby.daily.claimed.lore",
                        "coins", coins, "xp", xp,
                        "time", TimeUtil.duration(rewards.remaining(viewer))));
        if (canClaim) {
            Items.glow(rewardItem);
        }
        set(13, rewardItem, player -> {
            if (rewards.claim(player)) {
                refresh(player);
            }
        });

        set(22, Items.make(Material.CHEST, tr(viewer, "gui.lobby.daily.chest.name"),
                trLore(viewer, "gui.lobby.daily.chest.lore")));
        set(26, Items.make(Material.BOOK, tr(viewer, "gui.lobby.daily.next.name"),
                trLore(viewer, "gui.lobby.daily.next.lore")));
        addClose(31, viewer);
    }
}
