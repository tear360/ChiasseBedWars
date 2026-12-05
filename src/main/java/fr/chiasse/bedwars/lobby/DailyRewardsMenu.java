package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.time.LocalDate;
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
    public void build(Player viewer) {
        drawFrame();
        PlayerProfile profile = Services.ready()
                ? Services.api().profiles().get(viewer.getUniqueId(), viewer.getName())
                : new PlayerProfile(viewer.getUniqueId(), viewer.getName());

        long coins = plugin.config().longValue("lobby.daily-rewards.coins", 100);
        long xp = plugin.config().longValue("lobby.daily-rewards.xp", 250);
        boolean canClaim = rewards.canClaim(viewer);

        set(4, Items.make(Material.CLOCK, "&eSérie de connexion",
                List.of("&7Jours consécutifs : &6" + profile.dailyStreak,
                        "&7Reviens chaque jour pour",
                        "&7augmenter ton bonus (max +120).",
                        "&7Dernière réclamation : &f" + TimeUtil.ago(profile.lastDailyReward))));

        var rewardItem = Items.make(Material.EMERALD, canClaim ? "&a&lRÉCLAMER" : "&cDéjà réclamé",
                List.of("&7Gains du jour :",
                        "&8• &6+" + coins + " pièces",
                        "&8• &b+" + xp + " XP",
                        "",
                        canClaim ? "&aClic pour réclamer." : "&7Disponible dans &e" + TimeUtil.duration(rewards.remaining(viewer))));
        if (canClaim) {
            Items.glow(rewardItem);
        }
        set(13, rewardItem, player -> {
            if (rewards.claim(player)) {
                refresh(player);
            }
        });

        set(22, Items.make(Material.CHEST, "&6Coffre du jour",
                List.of("&7Le coffre au spawn donne aussi",
                        "&7un rappel quand ta récompense est prête.")));
        set(26, Items.make(Material.BOOK, "&fProchains bonus",
                List.of("&7Jour 2 &8» &6+20 pièces",
                        "&7Jour 3 &8» &6+40 pièces",
                        "&7Jour 4 &8» &6+60 pièces",
                        "&7Jour 5 &8» &6+80 pièces",
                        "&7Jour 6 &8» &6+100 pièces",
                        "&7Jour 7 &8» &6+120 pièces")));
        addClose(31);
    }
}
