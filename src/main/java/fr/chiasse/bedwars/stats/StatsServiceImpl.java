package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.ChallengeService;
import fr.chiasse.bedwars.api.PartyService;
import fr.chiasse.bedwars.api.StatsService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.data.PlayerStats;
import fr.chiasse.bedwars.data.RatedData;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.model.RatedTier;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Application des résultats de partie, progression et classements.
 */
public final class StatsServiceImpl implements StatsService {

    private final ChiasseBedWars plugin;
    private final SeasonService seasons;
    private final Map<String, List<PlayerProfile>> topCache = new ConcurrentHashMap<>();
    private final Set<String> refreshing = new HashSet<>();
    private BukkitTask refreshTask;
    private BukkitTask seasonTask;

    public StatsServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.seasons = new SeasonService(plugin);
    }

    public void startScheduler() {
        refreshTask = plugin.tasks().timerSeconds(5, 60, () -> {
            for (String metric : metrics()) {
                refreshAsync(metric);
            }
        });
        seasonTask = plugin.tasks().timerSeconds(30, 300, this::checkSeason);
        plugin.tasks().async(this::checkSeason);
    }

    public void stopScheduler() {
        if (refreshTask != null) {
            refreshTask.cancel();
        }
        if (seasonTask != null) {
            seasonTask.cancel();
        }
    }

    public SeasonService seasons() {
        return seasons;
    }

    @Override
    public PlayerProfile profile(UUID player) {
        if (player == null) {
            return null;
        }
        Player online = Bukkit.getPlayer(player);
        return plugin.profiles().get(player, online == null ? null : online.getName());
    }

    @Override
    public PlayerStats stats(UUID player) {
        PlayerProfile profile = profile(player);
        return profile == null ? new PlayerStats() : profile.stats;
    }

    @Override
    public void applyResult(GameSummary summary) {
        if (summary == null || summary.players == null) {
            return;
        }
        for (PlayerResult result : summary.players) {
            if (result.uuid == null) {
                continue;
            }
            PlayerProfile profile = profile(result.uuid);
            if (result.name != null && !result.name.isBlank()) {
                profile.name = result.name;
            }
            long minutes = Math.max(1, result.playtimeSeconds / 60);
            long xp = 0;
            long coins = 0;
            if (result.participated) {
                xp = 50 + result.kills * 10L + result.bedsBroken * 40L + result.finalKills * 20L
                        + (result.winner ? 150 : 0) + minutes * 2;
                coins = 25 + result.kills * 5L + result.bedsBroken * 20L + result.finalKills * 10L
                        + (result.winner ? 75 : 0) + result.resources / 8;
                if (result.winner) {
                    profile.stats.recordWin();
                } else {
                    profile.stats.recordLoss();
                }
                profile.stats.kills += result.kills;
                profile.stats.deaths += result.deaths;
                profile.stats.finalKills += result.finalKills;
                profile.stats.bedsBroken += result.bedsBroken;
                profile.stats.resourcesCollected += result.resources;
                profile.stats.damageDealt += result.damageDealt;
                profile.stats.blocksPlaced += result.blocksPlaced;
                profile.stats.playtimeSeconds += result.playtimeSeconds;
                profile.totalPlayTimeSeconds += result.playtimeSeconds;
                progressChallenges(result);
            }
            result.xpEarned = xp;
            result.coinsEarned = coins;
            if (xp > 0 || coins > 0) {
                ProgressionUtil.grant(plugin, profile, xp, coins);
            }
            plugin.profiles().markDirty(profile);
            plugin.profiles().save(profile);
        }

        if (summary.ranked) {
            applyRated(summary);
        }

        for (PlayerResult result : summary.players) {
            if (result.uuid == null) {
                continue;
            }
            PlayerProfile profile = profile(result.uuid);
            AchievementRegistry.check(plugin, profile, summary);
            plugin.profiles().markDirty(profile);
            plugin.profiles().save(profile);
        }

        topCache.clear();
        if (Services.ready() && Services.api().metrics() != null) {
            try {
                Services.api().metrics().counter("stats.games_applied", 1);
            } catch (RuntimeException ignored) {
                // module metriques desactive
            }
        }
    }

    private void progressChallenges(PlayerResult result) {
        ChallengeService challenges = challengeService();
        if (challenges == null) {
            return;
        }
        UUID id = result.uuid;
        if (result.kills > 0) {
            challenges.progress(id, "kill", result.kills);
        }
        if (result.finalKills > 0) {
            challenges.progress(id, "final_kill", result.finalKills);
        }
        if (result.bedsBroken > 0) {
            challenges.progress(id, "bed_break", result.bedsBroken);
        }
        if (result.resources > 0) {
            challenges.progress(id, "resource", result.resources);
        }
        if (result.winner) {
            challenges.progress(id, "win", 1);
        }
        challenges.progress(id, "games", 1);
        PartyService parties = partyService();
        if (parties != null && parties.partyOf(id).isPresent()) {
            challenges.progress(id, "party_game", 1);
        }
    }

    @Override
    public void applyRated(GameSummary summary) {
        if (summary == null) {
            return;
        }
        List<PlayerResult> winners = new ArrayList<>();
        List<PlayerResult> losers = new ArrayList<>();
        for (PlayerResult result : summary.players) {
            if (result.uuid == null || !result.participated) {
                continue;
            }
            if (result.winner) {
                winners.add(result);
            } else {
                losers.add(result);
            }
        }
        if (winners.isEmpty() || losers.isEmpty()) {
            return;
        }
        double avgWinners = EloService.averageRating(winners, this::rating);
        double avgLosers = EloService.averageRating(losers, this::rating);
        double expectedWinners = EloService.expected(avgWinners, avgLosers);
        int k = plugin.config().integer("matchmaking.rated.elo-k", 32);
        int season = seasons.currentSeason();

        for (PlayerResult result : winners) {
            updateRating(profile(result.uuid), true, expectedWinners, k, season);
        }
        for (PlayerResult result : losers) {
            updateRating(profile(result.uuid), false, expectedWinners, k, season);
        }
        topCache.clear();
    }

    private void updateRating(PlayerProfile profile, boolean won, double expected, int k, int season) {
        if (profile == null) {
            return;
        }
        RatedData data = profile.rated;
        int factor = EloService.forPlacement(k, data.placementGames > 0, data.placementGames);
        int delta = EloService.delta(factor, expected, won);
        data.rating = Math.max(0, data.rating + delta);
        data.peakRating = Math.max(data.peakRating, data.rating);
        data.season = season;
        if (won) {
            data.wins++;
            data.seasonWins++;
        } else {
            data.losses++;
            data.seasonLosses++;
        }
        if (data.placementGames > 0) {
            data.placementGames--;
        }
        profile.cosmetics.unlock("badge:" + data.tier().name());
        plugin.profiles().markDirty(profile);
        plugin.profiles().save(profile);

        Player online = Bukkit.getPlayer(profile.id());
        if (online != null && delta != 0) {
            String color = delta > 0 ? "&a+" : "&c";
            online.sendMessage(fr.chiasse.bedwars.util.Text.c(
                    "&8[&6Classé&8] &7Points : " + color + delta + " &8(&7" + data.rating
                            + " &8» " + data.tier().colored() + "&8)"));
        }
    }

    @Override
    public int rating(UUID player) {
        PlayerProfile profile = profile(player);
        return profile == null ? seasons.startingRating() : profile.rated.rating;
    }

    @Override
    public int season() {
        return seasons.currentSeason();
    }

    @Override
    public void checkSeason() {
        if (!seasons.needsRotation()) {
            return;
        }
        int next = seasons.advance();
        softResetSeason(next);
        plugin.getLogger().info("Saison " + next + " demarree : classements reinitialises (facteur "
                + seasons.softResetFactor() + ").");
        Bukkit.getOnlinePlayers().forEach(player -> plugin.messages().sendRaw(player,
                "&6&lNOUVELLE SAISON &7» &fSaison " + next + " &7! Les classements ont été réinitialisés."));
    }

    @Override
    public void softResetSeason(int newSeason) {
        int start = seasons.startingRating();
        double factor = seasons.softResetFactor();
        int placement = seasons.placementGames();
        for (PlayerProfile profile : plugin.profiles().scanAll()) {
            RatedData data = profile.rated;
            int reset = start + (int) Math.round((data.rating - start) * factor);
            data.rating = Math.max(0, reset);
            data.peakRating = data.rating;
            data.season = Math.max(1, newSeason);
            data.seasonWins = 0;
            data.seasonLosses = 0;
            data.placementGames = placement;
            data.seasonRewardClaimed = 0;
            plugin.profiles().markDirty(profile);
            plugin.profiles().save(profile);
        }
        topCache.clear();
        seasons.forceSeason(newSeason, System.currentTimeMillis());
    }

    @Override
    public List<PlayerProfile> leaderboard(String metric, int limit) {
        String key = metric == null ? "wins" : metric.toLowerCase(Locale.ROOT);
        List<PlayerProfile> cached = topCache.get(key);
        if (cached == null) {
            // Calcul immediat sur les profils deja en memoire, puis rafraichissement disque asynchrone
            // pour ne jamais bloquer le thread principal.
            cached = computeFromLoaded(key);
            topCache.put(key, cached);
            refreshAsync(key);
        }
        int max = Math.max(0, Math.min(limit, cached.size()));
        return new ArrayList<>(cached.subList(0, max));
    }

    private List<PlayerProfile> computeFromLoaded(String metric) {
        List<PlayerProfile> all = new ArrayList<>(plugin.profiles().loaded());
        all.removeIf(profile -> profile.stats.games <= 0 && profile.rated.wins + profile.rated.losses <= 0);
        all.sort(Comparator.comparingInt((PlayerProfile profile) -> value(profile, metric)).reversed());
        return all.size() > 100 ? new ArrayList<>(all.subList(0, 100)) : all;
    }

    private List<PlayerProfile> compute(String metric, int limit) {
        List<PlayerProfile> all = new ArrayList<>(plugin.profiles().scanAll());
        all.removeIf(profile -> profile.stats.games <= 0 && profile.rated.wins + profile.rated.losses <= 0);
        all.sort(Comparator.comparingInt((PlayerProfile profile) -> value(profile, metric)).reversed());
        if (all.size() > limit) {
            return new ArrayList<>(all.subList(0, limit));
        }
        return all;
    }

    private void refreshAsync(String metric) {
        if (!refreshing.add(metric)) {
            return;
        }
        plugin.tasks().async(() -> {
            try {
                topCache.put(metric, compute(metric, 100));
            } finally {
                refreshing.remove(metric);
            }
        });
    }

    @Override
    public int value(PlayerProfile profile, String metric) {
        if (profile == null) {
            return 0;
        }
        return switch (metric == null ? "" : metric.toLowerCase(Locale.ROOT)) {
            case "kills" -> profile.stats.kills;
            case "deaths" -> profile.stats.deaths;
            case "beds" -> profile.stats.bedsBroken;
            case "rating" -> profile.rated.rating;
            case "level" -> profile.level;
            case "xp" -> (int) Math.min(Integer.MAX_VALUE, profile.xp);
            case "kd" -> (int) Math.round(profile.stats.kd() * 100);
            case "wlr" -> (int) Math.round(profile.stats.winRate());
            case "finalkills" -> profile.stats.finalKills;
            case "streak" -> profile.stats.bestWinStreak;
            default -> profile.stats.wins;
        };
    }

    @Override
    public String metricDisplay(String metric) {
        return switch (metric == null ? "" : metric.toLowerCase(Locale.ROOT)) {
            case "kills" -> "Éliminations";
            case "deaths" -> "Morts";
            case "beds" -> "Lits détruits";
            case "rating" -> "Points classés";
            case "level" -> "Niveau";
            case "xp" -> "XP";
            case "kd" -> "Ratio K/D";
            case "wlr" -> "Taux de victoire";
            case "finalkills" -> "Éliminations finales";
            case "streak" -> "Meilleure série";
            default -> "Victoires";
        };
    }

    @Override
    public List<String> metrics() {
        return List.of("wins", "kills", "beds", "rating", "level", "finalkills", "streak");
    }

    /** Valeur formatée pour l'affichage (K/D et % sont multipliés par 100). */
    public String formattedValue(PlayerProfile profile, String metric) {
        String key = metric.toLowerCase(Locale.ROOT);
        int raw = value(profile, metric);
        if (key.equals("kd") || key.equals("wlr")) {
            return String.format(Locale.ROOT, "%.2f", raw / 100.0);
        }
        return String.valueOf(raw);
    }

    public String tierName(PlayerProfile profile) {
        RatedTier tier = RatedTier.of(profile.rated.rating);
        return tier.colored();
    }

    @Override
    public void openMenu(Player viewer, PlayerProfile target) {
        if (viewer == null) {
            return;
        }
        PlayerProfile resolved = target == null ? profile(viewer.getUniqueId()) : target;
        new StatsMenu(plugin, this, resolved).open(viewer);
    }

    @Override
    public void saveAll() {
        plugin.profiles().flush();
    }

    private ChallengeService challengeService() {
        if (!Services.ready()) {
            return null;
        }
        BwApi api = Services.api();
        if (!api.moduleEnabled("challenges")) {
            return null;
        }
        try {
            return api.challenges();
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private PartyService partyService() {
        if (!Services.ready()) {
            return null;
        }
        BwApi api = Services.api();
        if (!api.moduleEnabled("party")) {
            return null;
        }
        try {
            return api.parties();
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
