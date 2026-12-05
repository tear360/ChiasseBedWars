package fr.chiasse.bedwars.core;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.TimeUnit;

/**
 * Petit utilitaire de planification avec suivi des taches pour un arret propre.
 */
public final class Tasks {

    private final Plugin plugin;

    public Tasks(Plugin plugin) {
        this.plugin = plugin;
    }

    public BukkitTask run(Runnable runnable) {
        if (!plugin.isEnabled()) {
            return null;
        }
        return Bukkit.getScheduler().runTask(plugin, runnable);
    }

    public BukkitTask later(long ticks, Runnable runnable) {
        if (!plugin.isEnabled()) {
            return null;
        }
        return Bukkit.getScheduler().runTaskLater(plugin, runnable, Math.max(0, ticks));
    }

    public BukkitTask laterSeconds(double seconds, Runnable runnable) {
        return later((long) Math.max(1, seconds * 20), runnable);
    }

    public BukkitTask timer(long delayTicks, long periodTicks, Runnable runnable) {
        if (!plugin.isEnabled()) {
            return null;
        }
        return Bukkit.getScheduler().runTaskTimer(plugin, runnable, Math.max(0, delayTicks), Math.max(1, periodTicks));
    }

    public BukkitTask timerSeconds(double delay, double period, Runnable runnable) {
        return timer((long) (delay * 20), (long) Math.max(1, period * 20), runnable);
    }

    public void async(Runnable runnable) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, runnable);
    }

    public void asyncDelayed(long millis, Runnable runnable) {
        Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, runnable, Math.max(1, millis / 50));
    }

    public static double secondsUntil(long epochMillis) {
        return Math.max(0, TimeUnit.MILLISECONDS.toSeconds(epochMillis - System.currentTimeMillis()));
    }
}
