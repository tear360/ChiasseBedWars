package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Recompense quotidienne avec serie de jours consecutifs.
 */
public final class DailyRewards {

    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;
    private static final long STREAK_WINDOW = 48L * 60L * 60L * 1000L;

    private final ChiasseBedWars plugin;
    private final LobbyServiceImpl lobby;
    private final Map<UUID, Long> lastPrompt = new HashMap<>();

    public DailyRewards(ChiasseBedWars plugin, LobbyServiceImpl lobby) {
        this.plugin = plugin;
        this.lobby = lobby;
    }

    public boolean canClaim(Player player) {
        if (!Services.ready()) {
            return false;
        }
        PlayerProfile profile = Services.api().profiles().get(player.getUniqueId(), player.getName());
        return System.currentTimeMillis() - profile.lastDailyReward >= DAY_MILLIS;
    }

    public long remaining(Player player) {
        if (!Services.ready()) {
            return 0;
        }
        PlayerProfile profile = Services.api().profiles().get(player.getUniqueId(), player.getName());
        long delta = DAY_MILLIS - (System.currentTimeMillis() - profile.lastDailyReward);
        return Math.max(0, delta / 1000);
    }

    public boolean claim(Player player) {
        if (!canClaim(player)) {
            long seconds = remaining(player);
            plugin.messages().sendRaw(player, "&6Récompense &8» &7Déjà réclamée. Reviens dans &e"
                    + TimeUtil.duration(seconds) + "&7.");
            return false;
        }
        BwApi api = Services.api();
        PlayerProfile profile = api.profiles().get(player.getUniqueId(), player.getName());
        long now = System.currentTimeMillis();
        if (now - profile.lastDailyReward <= STREAK_WINDOW) {
            profile.dailyStreak++;
        } else {
            profile.dailyStreak = 1;
        }
        long coins = plugin.config().longValue("lobby.daily-rewards.coins", 100);
        long xp = plugin.config().longValue("lobby.daily-rewards.xp", 250);
        long bonus = Math.min(7, Math.max(0, profile.dailyStreak - 1)) * 20L;
        profile.coins += coins + bonus;
        profile.xp += xp;
        profile.lastDailyReward = now;
        profile.dirty = true;
        api.profiles().markDirty(profile);

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
        player.spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1, 0), 40, 0.6, 0.8, 0.6, 0.1);
        plugin.messages().sendRaw(player, "&6Récompense &8» &a+" + (coins + bonus) + " pièces &7et &b+" + xp
                + " XP &7(série de &e" + profile.dailyStreak + " jour(s)&7)");
        lobby.sidebar().update(player);
        return true;
    }

    public void open(Player player) {
        new DailyRewardsMenu(plugin, this).open(player);
    }

    public void tick() {
        if (!Services.ready()) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!lobby.inLobby(player) || !canClaim(player)) {
                continue;
            }
            long now = System.currentTimeMillis();
            if (now - lastPrompt.getOrDefault(player.getUniqueId(), 0L) < 300_000L) {
                continue;
            }
            lastPrompt.put(player.getUniqueId(), now);
            player.sendActionBar(fr.chiasse.bedwars.util.Text.c("&6Récompense quotidienne &8» &eDisponible ! &7(coffre au spawn)"));
        }
    }

    public void forget(UUID player) {
        lastPrompt.remove(player);
    }
}
