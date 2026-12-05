package fr.chiasse.bedwars.metrics;

import com.google.gson.Gson;
import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.MetricsService;
import fr.chiasse.bedwars.api.event.GameEndEvent;
import fr.chiasse.bedwars.api.event.GameStartEvent;
import fr.chiasse.bedwars.api.event.MapGeneratedEvent;
import fr.chiasse.bedwars.core.Module;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.DoubleAdder;
import java.util.concurrent.atomic.LongAdder;
import java.util.logging.Level;

/**
 * Observabilité du plugin : compteurs, gauges, temps d'operation, erreurs avec
 * alertes, journal structure JSONL et rapport /bw status.
 */
public final class MetricsServiceImpl implements MetricsService {

    private static final int SAMPLE_CAPACITY = 256;
    private static final int RECENT_ERRORS_CAPACITY = 20;
    private static final Gson GSON = JsonFile.GSON;

    private final ChiasseBedWars plugin;
    private final long startedAt = System.currentTimeMillis();
    private final Map<String, LongAdder> counters = new ConcurrentHashMap<>();
    private final Map<String, DoubleAdder> gauges = new ConcurrentHashMap<>();
    private final Map<String, Timing> timings = new ConcurrentHashMap<>();
    private final LongAdder errors = new LongAdder();
    private final Deque<Long> errorTimestamps = new ConcurrentLinkedDeque<>();
    private final Deque<String> recentErrors = new ConcurrentLinkedDeque<>();
    private final Deque<String> logQueue = new ConcurrentLinkedDeque<>();
    private final Path logFile;
    private final ScheduledExecutorService logWriter;
    private final MetricsListener listener = new MetricsListener();
    private BukkitTask sampler;
    private volatile long lastAlert;
    private volatile Listener registered;
    private volatile String recoveryReport = "non execute";

    public MetricsServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.logFile = plugin.getDataFolder().toPath().resolve("logs").resolve("events.jsonl");
        try {
            Files.createDirectories(logFile.getParent());
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Impossible de creer le dossier logs", exception);
        }
        this.logWriter = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ChiasseBW-MetricsLog");
            thread.setDaemon(true);
            return thread;
        });
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    public void start() {
        registered = listener;
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        long interval = Math.max(5, plugin.config().integer("metrics.log-interval-seconds", 60)) * 20L;
        sampler = plugin.tasks().timer(interval, interval, this::sample);
        logWriter.scheduleWithFixedDelay(this::drainLog, 2, 2, TimeUnit.SECONDS);
        info("metrics", "Observabilite demarree (intervalle " + interval / 20 + "s).");
    }

    public void stop() {
        if (sampler != null) {
            sampler.cancel();
            sampler = null;
        }
        flush();
        logWriter.shutdown();
        try {
            if (!logWriter.awaitTermination(5, TimeUnit.SECONDS)) {
                logWriter.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        if (registered != null) {
            HandlerList.unregisterAll(registered);
            registered = null;
        }
    }

    public void setRecoveryReport(String report) {
        this.recoveryReport = report == null ? "aucun" : report;
    }

    public String recoveryReport() {
        return recoveryReport;
    }

    private void sample() {
        Runtime runtime = Runtime.getRuntime();
        long used = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
        gauge("memory.used", used);
        gauge("players.online", Bukkit.getOnlinePlayers().size());
        gauge("worlds.loaded", Bukkit.getWorlds().size());
        double[] tps = Bukkit.getTPS();
        if (tps.length > 0) {
            gauge("tps", tps[0]);
        }
        if (Services.ready()) {
            try {
                gauge("games.active", Services.api().games().active().size());
            } catch (Exception ignored) {
                // module de jeu indisponible
            }
            try {
                gauge("queue.waiting", Services.api().queues().totalWaiting());
            } catch (Exception ignored) {
                // files indisponibles
            }
        }
        info("sample", String.format("players=%d worlds=%d memMb=%d tps=%.2f",
                Bukkit.getOnlinePlayers().size(), Bukkit.getWorlds().size(), used, tps.length > 0 ? tps[0] : 0));
    }

    // ------------------------------------------------------------------
    // API MetricsService
    // ------------------------------------------------------------------

    @Override
    public void timing(String metric, long millis) {
        if (metric == null || millis < 0) {
            return;
        }
        timings.computeIfAbsent(metric, key -> new Timing()).add(millis);
    }

    @Override
    public void counter(String metric, long delta) {
        if (metric == null) {
            return;
        }
        counters.computeIfAbsent(metric, key -> new LongAdder()).add(delta);
    }

    @Override
    public void gauge(String metric, double value) {
        if (metric == null) {
            return;
        }
        gauges.computeIfAbsent(metric, key -> new DoubleAdder()).reset();
        gauges.get(metric).add(value);
    }

    @Override
    public void error(String context, Throwable throwable) {
        errors.increment();
        long now = System.currentTimeMillis();
        errorTimestamps.addLast(now);
        long windowMs = Math.max(1, plugin.config().integer("metrics.error-alert-window-seconds", 60)) * 1000L;
        while (!errorTimestamps.isEmpty() && now - errorTimestamps.peekFirst() > windowMs) {
            errorTimestamps.pollFirst();
        }
        String summary = formatError(context, throwable);
        recentErrors.addFirst(summary);
        while (recentErrors.size() > RECENT_ERRORS_CAPACITY) {
            recentErrors.pollLast();
        }
        plugin.getLogger().log(Level.WARNING, "[erreur] " + summary, throwable);
        info("error", summary);

        int threshold = Math.max(1, plugin.config().integer("metrics.error-alert-threshold", 5));
        if (errorTimestamps.size() >= threshold && now - lastAlert > windowMs) {
            lastAlert = now;
            String alert = "ALERTE : " + errorTimestamps.size() + " erreurs en "
                    + (windowMs / 1000) + "s (derniere : " + context + ")";
            plugin.getLogger().log(Level.SEVERE, alert);
            info("alert", alert);
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.hasPermission("chiasse.bedwars.admin")) {
                    player.sendMessage(Text.c("&4[ALERTE] &c" + alert));
                }
            }
        }
    }

    @Override
    public void info(String category, String message) {
        if (message == null) {
            return;
        }
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("ts", System.currentTimeMillis());
        entry.put("level", "INFO");
        entry.put("category", category == null ? "general" : category);
        entry.put("message", message);
        if (logQueue.size() > 5000) {
            return;
        }
        logQueue.addLast(GSON.toJson(entry));
    }

    @Override
    public Map<String, Object> snapshot() {
        Map<String, Object> map = new LinkedHashMap<>();
        long uptime = (System.currentTimeMillis() - startedAt) / 1000;
        map.put("uptime", uptime);

        double[] tps = Bukkit.getTPS();
        List<Double> tpsList = new ArrayList<>();
        for (double value : tps) {
            tpsList.add(Math.round(value * 100.0) / 100.0);
        }
        map.put("tps", tpsList);

        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
        long maxMb = runtime.maxMemory() / (1024L * 1024L);
        long freeMb = runtime.freeMemory() / (1024L * 1024L);
        map.put("memory.used", usedMb);
        map.put("memory.max", maxMb);
        map.put("memory.free", freeMb);

        map.put("worlds", Bukkit.getWorlds().size());
        map.put("players", Bukkit.getOnlinePlayers().size());

        int games = 0;
        int queue = 0;
        int arenas = 0;
        if (Services.ready()) {
            try {
                games = Services.api().games().active().size();
            } catch (Exception ignored) {
                // indisponible
            }
            try {
                queue = Services.api().queues().totalWaiting();
            } catch (Exception ignored) {
                // indisponible
            }
            try {
                arenas = Services.api().arenas().all().size();
            } catch (Exception ignored) {
                // indisponible
            }
        }
        map.put("games", games);
        map.put("queue", queue);
        map.put("arenas", arenas);

        Timing mapgen = timings.get("mapgen");
        Timing gameDuration = timings.get("game.duration");
        map.put("mapgen.avg", mapgen == null ? 0.0 : mapgen.average());
        map.put("mapgen.count", mapgen == null ? 0L : mapgen.count());
        map.put("game.avg", gameDuration == null ? 0.0 : gameDuration.average() / 1000.0);
        map.put("game.count", gameDuration == null ? 0L : gameDuration.count());

        map.put("errors", errors.sum());
        map.put("errors.recent", new ArrayList<>(recentErrors));

        Map<String, Long> counterView = new LinkedHashMap<>();
        counters.forEach((key, value) -> counterView.put(key, value.sum()));
        map.put("counters", counterView);

        Map<String, Double> gaugeView = new LinkedHashMap<>();
        gauges.forEach((key, value) -> gaugeView.put(key, value.sum()));
        map.put("gauges", gaugeView);

        Map<String, Map<String, Object>> timingView = new LinkedHashMap<>();
        timings.forEach((key, value) -> {
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("count", value.count());
            stats.put("avg", value.average());
            stats.put("min", value.min());
            stats.put("max", value.max());
            stats.put("p95", value.percentile(0.95));
            timingView.put(key, stats);
        });
        map.put("timings", timingView);

        Collection<Module> modules = plugin.modules().modules();
        int active = 0;
        List<String> inactive = new ArrayList<>();
        for (Module module : modules) {
            if (plugin.modules().isStarted(module.id())) {
                active++;
            } else {
                inactive.add(module.id());
            }
        }
        map.put("modules.active", active);
        map.put("modules.total", modules.size());
        map.put("modules.inactive", inactive);
        map.put("recovery", recoveryReport);
        return map;
    }

    @Override
    public void sendStatus(CommandSender sender) {
        Map<String, Object> data = snapshot();
        sender.sendMessage(Text.c("&8&m----------&r &c&lChiasseBedWars &7- &fStatut &8&m----------"));
        sender.sendMessage(Text.c("&7Uptime : &f" + formatUptime(asLong(data.get("uptime")))));
        List<?> tps = (List<?>) data.get("tps");
        if (tps != null && tps.size() >= 3) {
            sender.sendMessage(Text.c("&7TPS : " + colorTps(asDouble(tps.get(0))) + " &7/ "
                    + colorTps(asDouble(tps.get(1))) + " &7/ " + colorTps(asDouble(tps.get(2)))));
        }
        sender.sendMessage(Text.c("&7Memoire : &f" + asLong(data.get("memory.used")) + " Mo &7/ &f"
                + asLong(data.get("memory.max")) + " Mo"));
        sender.sendMessage(Text.c("&7Mondes : &f" + asLong(data.get("worlds"))
                + " &7| Arenes : &f" + asLong(data.get("arenas"))
                + " &7| Parties : &f" + asLong(data.get("games"))
                + " &7| Joueurs : &f" + asLong(data.get("players"))
                + " &7| File : &f" + asLong(data.get("queue"))));
        sender.sendMessage(Text.c("&7Generation moyenne : &f"
                + String.format("%.0f ms", asDouble(data.get("mapgen.avg")))
                + " &7| Duree moyenne de partie : &f"
                + String.format("%s", formatDuration(asDouble(data.get("game.avg"))))));
        sender.sendMessage(Text.c("&7Erreurs : &f" + asLong(data.get("errors"))
                + " &7| Modules : &a" + asLong(data.get("modules.active")) + " &7/ &f" + asLong(data.get("modules.total"))));
        Object inactive = data.get("modules.inactive");
        if (inactive instanceof List<?> list && !list.isEmpty()) {
            sender.sendMessage(Text.c("&7Modules inactifs : &8" + join(list)));
        }
        sender.sendMessage(Text.c("&7Bugs : &f" + bugSummary()));
        sender.sendMessage(Text.c("&7Recuperation : &8" + data.get("recovery")));
        sender.sendMessage(Text.c("&8&m--------------------------------------------"));
    }

    private String bugSummary() {
        if (!Services.ready()) {
            return "indisponible";
        }
        try {
            return Services.api().bugs().count(fr.chiasse.bedwars.model.BugReport.Status.OPEN) + " nouveau(x), "
                    + Services.api().bugs().count(fr.chiasse.bedwars.model.BugReport.Status.ACCEPTED) + " accepte(s)";
        } catch (Exception exception) {
            return "desactive";
        }
    }

    @Override
    public void flush() {
        drainLog();
    }

    @Override
    public void shutdown() {
        stop();
    }

    // ------------------------------------------------------------------
    // Outils
    // ------------------------------------------------------------------

    private void drainLog() {
        if (logQueue.isEmpty()) {
            return;
        }
        StringBuilder batch = new StringBuilder();
        int count = 0;
        String line;
        while (count < 500 && (line = logQueue.pollFirst()) != null) {
            batch.append(line).append('\n');
            count++;
        }
        if (batch.length() == 0) {
            return;
        }
        try {
            Files.writeString(logFile, batch.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.FINE, "Ecriture du journal structure impossible", exception);
        }
    }

    private static String formatError(String context, Throwable throwable) {
        String base = context == null ? "erreur" : context;
        if (throwable == null) {
            return base;
        }
        String message = throwable.getMessage();
        return base + " : " + throwable.getClass().getSimpleName()
                + (message == null ? "" : " (" + message + ")");
    }

    private static String colorTps(double tps) {
        String color = tps >= 19.0 ? "&a" : tps >= 15.0 ? "&e" : "&c";
        return color + String.format("%.2f", tps);
    }

    private static String formatUptime(long seconds) {
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        if (days > 0) {
            return days + "j " + hours + "h " + minutes + "m";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }

    private static String formatDuration(double seconds) {
        if (seconds <= 0) {
            return "-";
        }
        long total = Math.round(seconds);
        return String.format("%d:%02d", total / 60, total % 60);
    }

    private static String join(List<?> list) {
        StringBuilder sb = new StringBuilder();
        for (Object value : list) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(value);
        }
        return sb.toString();
    }

    private static long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static double asDouble(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }

    // ------------------------------------------------------------------
    // Listener interne
    // ------------------------------------------------------------------

    private final class MetricsListener implements Listener {

        @EventHandler(priority = EventPriority.MONITOR)
        public void onMapGenerated(MapGeneratedEvent event) {
            timing("mapgen", event.durationMs());
            counter("maps.generated", 1);
            if (!event.valid()) {
                counter("maps.invalid", 1);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onGameStart(GameStartEvent event) {
            counter("games.started", 1);
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onGameEnd(GameEndEvent event) {
            counter("games.finished", 1);
            if (event.summary() != null) {
                timing("game.duration", Math.max(0, event.summary().durationSeconds() * 1000L));
            }
        }
    }

    /** Statistiques glissantes d'une metrique de temps. */
    public static final class Timing {

        private final long[] samples = new long[SAMPLE_CAPACITY];
        private int cursor;
        private int filled;
        private long count;
        private long total;
        private long min = Long.MAX_VALUE;
        private long max;

        public synchronized void add(long millis) {
            samples[cursor] = millis;
            cursor = (cursor + 1) % SAMPLE_CAPACITY;
            if (filled < SAMPLE_CAPACITY) {
                filled++;
            }
            count++;
            total += millis;
            min = Math.min(min, millis);
            max = Math.max(max, millis);
        }

        public synchronized long count() {
            return count;
        }

        public synchronized double average() {
            return count == 0 ? 0 : (double) total / count;
        }

        public synchronized long min() {
            return count == 0 ? 0 : min;
        }

        public synchronized long max() {
            return max;
        }

        public synchronized long percentile(double percentile) {
            if (filled == 0) {
                return 0;
            }
            long[] copy = new long[filled];
            System.arraycopy(samples, 0, copy, 0, filled);
            java.util.Arrays.sort(copy);
            int index = (int) Math.round(percentile * (filled - 1));
            return copy[Math.max(0, Math.min(filled - 1, index))];
        }
    }

    /** Instantane lisible pour les menus admin. */
    public Map<String, Object> menuSnapshot() {
        return snapshot();
    }

    /** Nombre d'erreurs dans la fenetre d'alerte courante. */
    public int recentErrorWindowCount() {
        return errorTimestamps.size();
    }

    public String logFilePath() {
        return logFile.toAbsolutePath().toString();
    }

    public long uptimeSeconds() {
        return (System.currentTimeMillis() - startedAt) / 1000;
    }

    public ArrayDeque<String> recentErrorsCopy() {
        return new ArrayDeque<>(recentErrors);
    }
}
