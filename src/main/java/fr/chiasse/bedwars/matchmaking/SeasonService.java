package fr.chiasse.bedwars.matchmaking;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.RatedTier;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Saisons competitives : numerotation, reinitialisation partielle du
 * classement en debut de saison et recompenses exclusives.
 */
public final class SeasonService {

    private final ChiasseBedWars plugin;
    private final Path file;
    private int season = 1;
    private long startedAt = System.currentTimeMillis();

    public SeasonService(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("season.json");
        load();
    }

    @SuppressWarnings("unchecked")
    private void load() {
        Map<String, Object> raw = JsonFile.read(file, JsonFile.MAP_TYPE, HashMap::new);
        if (raw != null) {
            Object storedSeason = raw.get("season");
            Object storedStart = raw.get("startedAt");
            if (storedSeason instanceof Number number) {
                season = number.intValue();
            }
            if (storedStart instanceof Number number) {
                startedAt = number.longValue();
            }
        }
        if (startedAt <= 0) {
            startedAt = System.currentTimeMillis();
        }
        save();
    }

    private void save() {
        Map<String, Object> data = new HashMap<>();
        data.put("season", season);
        data.put("startedAt", startedAt);
        try {
            JsonFile.write(file, data);
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Sauvegarde de la saison impossible", exception);
        }
    }

    public int season() {
        return season;
    }

    public long startedAt() {
        return startedAt;
    }

    private long lengthMs() {
        int days = Math.max(1, plugin.config().integer("rated.season-length-days", 60));
        return days * 86_400_000L;
    }

    public long endsAt() {
        return startedAt + lengthMs();
    }

    public long daysLeft() {
        return Math.max(0, (endsAt() - System.currentTimeMillis()) / 86_400_000L);
    }

    /** Verifie si la saison doit tourner et applique le reset partiel. */
    public void check() {
        if (System.currentTimeMillis() < endsAt()) {
            return;
        }
        int newSeason = season + 1;
        announceEnd();
        season = newSeason;
        startedAt = System.currentTimeMillis();
        save();
        BwApi api = api();
        if (api != null && api.stats() != null) {
            try {
                api.stats().softResetSeason(newSeason);
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.SEVERE, "Reset de saison impossible", throwable);
            }
        }
        announceStart();
    }

    private void announceEnd() {
        String message = org.bukkit.ChatColor.translateAlternateColorCodes('&',
                "&8&m--------------------------------\n&6&lFin de la saison " + season + " !\n"
                        + "&7Les classements sont réinitialisés partiellement.\n"
                        + "&8&m--------------------------------");
        broadcast(message);
    }

    private void announceStart() {
        String message = org.bukkit.ChatColor.translateAlternateColorCodes('&',
                "&8&m--------------------------------\n&a&lSaison " + season + " commence !\n"
                        + "&7Bonne chance pour atteindre le &4&lGrand Maître&7.\n"
                        + "&8&m--------------------------------");
        broadcast(message);
    }

    private void broadcast(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
        }
        plugin.getLogger().info("Saison " + season + " - " + message.replaceAll("§.", ""));
    }

    /** Recompense de fin de saison, une fois par saison et par joueur. */
    public boolean claim(Player player) {
        if (player == null) {
            return false;
        }
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
        if (profile.rated.seasonRewardClaimed == season) {
            plugin.messages().send(player, "season.already-claimed");
            return false;
        }
        RatedTier tier = profile.rated.tier();
        long coins = Math.max(100, 150L * (tier.ordinal() + 1));
        long xp = Math.max(250, 400L * (tier.ordinal() + 1));
        profile.coins += coins;
        profile.xp += xp;
        profile.rated.seasonRewardClaimed = season;
        plugin.profiles().markDirty(profile);
        plugin.profiles().save(profile);
        plugin.messages().send(player, "season.reward", "tier", tier.colored(),
                "coins", coins, "xp", xp);
        return true;
    }

    public String tierRewardSummary() {
        StringBuilder builder = new StringBuilder();
        for (RatedTier tier : RatedTier.values()) {
            long coins = Math.max(100, 150L * (tier.ordinal() + 1));
            builder.append(tier.colored()).append(" &7: &f").append(coins).append(" pièces\n");
        }
        return builder.toString();
    }

    private BwApi api() {
        try {
            return Services.ready() ? Services.api() : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public Map<String, String> messageDefaults() {
        Map<String, String> map = new java.util.LinkedHashMap<>();
        map.put("season.already-claimed", "&cTu as déjà récupéré ta récompense de saison.");
        map.put("season.reward", "&6Récompense de saison {tier}&6 : &f{coins} pièces &7et &f{xp} XP&6.");
        map.put("season.info", "&7Saison &f{season} &7- fin dans &f{days} jours.");
        return map;
    }
}
