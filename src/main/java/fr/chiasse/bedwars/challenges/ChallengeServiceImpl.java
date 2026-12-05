package fr.chiasse.bedwars.challenges;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.ChallengeService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.stats.ProgressionUtil;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Suivi des défis quotidiens et hebdomadaires.
 */
public final class ChallengeServiceImpl implements ChallengeService {

    private final ChiasseBedWars plugin;
    private List<Challenge> daily = List.of();
    private List<Challenge> weekly = List.of();
    private String dailyKey = "";
    private String weeklyKey = "";
    private BukkitTask rotationTask;

    public ChallengeServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        reload();
    }

    public void startScheduler() {
        rotationTask = plugin.tasks().timerSeconds(30, 60, this::checkRotation);
    }

    public void stopScheduler() {
        if (rotationTask != null) {
            rotationTask.cancel();
        }
    }

    private String computeDailyKey() {
        return LocalDate.now().toString();
    }

    private String computeWeeklyKey() {
        LocalDate now = LocalDate.now();
        int week = now.get(WeekFields.ISO.weekOfWeekBasedYear());
        int year = now.get(WeekFields.ISO.weekBasedYear());
        return year + "-W" + String.format(Locale.ROOT, "%02d", week);
    }

    public void reload() {
        dailyKey = computeDailyKey();
        weeklyKey = computeWeeklyKey();
        int dailyCount = Math.max(1, plugin.config().integer("challenges.daily-count", 3));
        int weeklyCount = Math.max(1, plugin.config().integer("challenges.weekly-count", 2));
        daily = ChallengeRegistry.daily(dailyKey, dailyCount);
        weekly = ChallengeRegistry.weekly(weeklyKey, weeklyCount);
    }

    public List<Challenge> dailyChallenges() {
        return daily;
    }

    public List<Challenge> weeklyChallenges() {
        return weekly;
    }

    @Override
    public void progress(UUID player, String challengeKey, int amount) {
        if (player == null || challengeKey == null || amount <= 0) {
            return;
        }
        PlayerProfile profile = plugin.profiles().get(player, null);
        if (profile == null) {
            return;
        }
        boolean changed = false;
        for (Challenge challenge : allActive()) {
            if (!challenge.metric.equalsIgnoreCase(challengeKey) || challenge.completed(profile)) {
                continue;
            }
            String key = challenge.storageKey();
            int current = profile.challengeProgress.getOrDefault(key, 0);
            int updated = Math.min(challenge.target, current + amount);
            if (updated == current) {
                continue;
            }
            profile.challengeProgress.put(key, updated);
            changed = true;
            if (updated >= challenge.target) {
                complete(profile, challenge);
            }
        }
        if (changed) {
            plugin.profiles().markDirty(profile);
        }
    }

    private List<Challenge> allActive() {
        List<Challenge> all = new ArrayList<>(daily);
        all.addAll(weekly);
        return all;
    }

    private void complete(PlayerProfile profile, Challenge challenge) {
        String key = challenge.storageKey();
        if (!profile.completedChallenges.add(key)) {
            return;
        }
        ProgressionUtil.grant(plugin, profile, challenge.xp, challenge.coins);
        plugin.profiles().markDirty(profile);
        Player player = profile.uuid == null ? null : Bukkit.getPlayer(UUID.fromString(profile.uuid));
        if (player != null) {
            player.sendMessage(Text.c("&8&m--------------------------------"));
            player.sendMessage(Text.c("&a&lDÉFI TERMINÉ &8» &f" + challenge.display));
            player.sendMessage(Text.c("&7" + challenge.description));
            player.sendMessage(Text.c("&7Récompense : &b+" + challenge.xp + " XP &7et &6+" + challenge.coins + " pièces"));
            player.sendMessage(Text.c("&8&m--------------------------------"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
        plugin.profiles().save(profile);
    }

    @Override
    public void openMenu(Player viewer) {
        if (viewer == null) {
            return;
        }
        new ChallengesMenu(plugin, this, plugin.profiles().get(viewer.getUniqueId(), viewer.getName())).open(viewer);
    }

    @Override
    public List<String> activeDaily(UUID player) {
        return describe(player, daily);
    }

    @Override
    public List<String> activeWeekly(UUID player) {
        return describe(player, weekly);
    }

    private List<String> describe(UUID player, List<Challenge> challenges) {
        PlayerProfile profile = player == null ? null : plugin.profiles().get(player, null);
        List<String> lines = new ArrayList<>();
        for (Challenge challenge : challenges) {
            int progress = profile == null ? 0 : challenge.progress(profile);
            boolean done = profile != null && challenge.completed(profile);
            lines.add((done ? "&a✔ " : "&e• ") + challenge.display + " &7(" + progress + "/" + challenge.target + ")");
        }
        return lines;
    }

    @Override
    public void checkRotation() {
        String today = computeDailyKey();
        String week = computeWeeklyKey();
        if (!today.equals(dailyKey) || !week.equals(weeklyKey)) {
            reload();
            pruneOldProgress();
            plugin.getLogger().info("Nouveaux défis : " + daily.size() + " quotidiens, " + weekly.size() + " hebdomadaires.");
            Bukkit.getOnlinePlayers().forEach(player -> {
                plugin.messages().sendRaw(player, "&e&lNouveaux défis disponibles ! &7&o(/bw defis)");
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
            });
        }
    }

    /** Supprime les compteurs de périodes précédentes pour ne pas gonfler les profils. */
    private void pruneOldProgress() {
        for (PlayerProfile profile : plugin.profiles().loaded()) {
            java.util.Iterator<String> iterator = profile.challengeProgress.keySet().iterator();
            boolean changed = false;
            while (iterator.hasNext()) {
                String key = iterator.next();
                boolean currentDaily = key.startsWith("d:" + dailyKey + ":");
                boolean currentWeekly = key.startsWith("w:" + weeklyKey + ":");
                if (!currentDaily && !currentWeekly) {
                    iterator.remove();
                    changed = true;
                }
            }
            if (changed) {
                plugin.profiles().markDirty(profile);
            }
        }
    }

    @Override
    public void saveAll() {
        plugin.profiles().flush();
    }

    public String dailyKey() {
        return dailyKey;
    }

    public String weeklyKey() {
        return weeklyKey;
    }
}
