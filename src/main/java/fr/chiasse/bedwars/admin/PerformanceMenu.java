package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * TPS, memoire, temps moyens et etat des modules.
 */
public final class PerformanceMenu extends Menu {

    private final AdminServiceImpl service;

    public PerformanceMenu(AdminServiceImpl service) {
        super(service.plugin(), "&8Performance", 5);
        this.service = service;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.performance.title");
    }

    @Override
    public void build(Player viewer) {
        Map<String, Object> snapshot = service.metricsSnapshot();
        long uptime = asLong(snapshot.get("uptime"));
        long used = asLong(snapshot.get("memory.used"));
        long max = asLong(snapshot.get("memory.max"));
        double mapgen = asDouble(snapshot.get("mapgen.avg"));
        long mapgenCount = asLong(snapshot.get("mapgen.count"));
        double gameAvg = asDouble(snapshot.get("game.avg"));
        long gameCount = asLong(snapshot.get("game.count"));
        long errors = asLong(snapshot.get("errors"));

        List<String> tpsLore = new ArrayList<>();
        Object tpsObject = snapshot.get("tps");
        if (tpsObject instanceof List<?> tps) {
            String[] labels = {
                    tr(viewer, "gui.admin.performance.tps.1min"),
                    tr(viewer, "gui.admin.performance.tps.5min"),
                    tr(viewer, "gui.admin.performance.tps.15min")
            };
            for (int i = 0; i < tps.size() && i < labels.length; i++) {
                tpsLore.add(tr(viewer, "gui.admin.performance.tps.line",
                        "window", labels[i], "value", colorTps(asDouble(tps.get(i)))));
            }
        } else {
            tpsLore.add(tr(viewer, "gui.admin.performance.tps.unavailable"));
        }
        tpsLore.add("");
        tpsLore.add(tr(viewer, "gui.admin.performance.tps.uptime", "time", formatUptime(viewer, uptime)));
        set(10, Items.make(Material.CLOCK, tr(viewer, "gui.admin.performance.tps.name"), tpsLore));

        List<String> memoryLore = new ArrayList<>();
        memoryLore.add(tr(viewer, "gui.admin.performance.memory.used", "used", used));
        memoryLore.add(tr(viewer, "gui.admin.performance.memory.max", "max", max));
        memoryLore.add(tr(viewer, "gui.admin.performance.memory.free",
                "free", asLong(snapshot.get("memory.free"))));
        memoryLore.add("");
        memoryLore.add(tr(viewer, "gui.admin.performance.memory.load",
                "percent", max <= 0 ? "?" : String.valueOf(Math.round(used * 100.0 / max))));
        set(12, Items.make(Material.CHEST, tr(viewer, "gui.admin.performance.memory.name"), memoryLore));

        List<String> worldLore = new ArrayList<>();
        worldLore.add(tr(viewer, "gui.admin.performance.load.worlds", "count", asLong(snapshot.get("worlds"))));
        worldLore.add(tr(viewer, "gui.admin.performance.load.arenas", "count", asLong(snapshot.get("arenas"))));
        worldLore.add(tr(viewer, "gui.admin.performance.load.games", "count", asLong(snapshot.get("games"))));
        worldLore.add(tr(viewer, "gui.admin.performance.load.players", "count", asLong(snapshot.get("players"))));
        worldLore.add(tr(viewer, "gui.admin.performance.load.queue", "count", asLong(snapshot.get("queue"))));
        set(14, Items.make(Material.GRASS_BLOCK, tr(viewer, "gui.admin.performance.load.name"), worldLore));

        List<String> timeLore = new ArrayList<>();
        timeLore.add(tr(viewer, "gui.admin.performance.time.mapgen",
                "ms", String.format("%.0f", mapgen)));
        timeLore.add(tr(viewer, "gui.admin.performance.time.maps", "count", mapgenCount));
        timeLore.add(tr(viewer, "gui.admin.performance.time.game", "duration",
                gameAvg <= 0 ? "-" : TimeUtil.duration(Math.round(gameAvg))));
        timeLore.add(tr(viewer, "gui.admin.performance.time.games", "count", gameCount));
        set(16, Items.make(Material.REPEATER, tr(viewer, "gui.admin.performance.time.name"), timeLore));

        List<String> healthLore = new ArrayList<>();
        healthLore.add(tr(viewer, "gui.admin.performance.health.errors", "count", errors));
        healthLore.add(tr(viewer, "gui.admin.performance.health.modules",
                "active", asLong(snapshot.get("modules.active")),
                "total", asLong(snapshot.get("modules.total"))));
        healthLore.add(tr(viewer, "gui.admin.performance.health.recovery",
                "state", snapshot.getOrDefault("recovery",
                        tr(viewer, "gui.admin.performance.health.none"))));
        healthLore.add("");
        healthLore.add(tr(viewer, "gui.admin.performance.health.hint"));
        set(22, Items.make(Material.REDSTONE, tr(viewer, "gui.admin.performance.health.name"), healthLore));

        set(31, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(39, Items.make(Material.BOOK, tr(viewer, "gui.admin.performance.report.name"),
                tr(viewer, "gui.admin.performance.report.lore")),
                (player, click) -> {
                    player.closeInventory();
                    service.sendStatus(player);
                });
        set(41, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private static String colorTps(double tps) {
        String color = tps >= 19.0 ? "&a" : tps >= 15.0 ? "&e" : "&c";
        return color + String.format("%.2f", tps);
    }

    private String formatUptime(Player viewer, long seconds) {
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        if (days > 0) {
            return tr(viewer, "gui.admin.performance.uptime.days",
                    "days", days, "hours", hours);
        }
        if (hours > 0) {
            return tr(viewer, "gui.admin.performance.uptime.hours",
                    "hours", hours, "minutes", minutes);
        }
        return tr(viewer, "gui.admin.performance.uptime.minutes", "minutes", minutes);
    }

    private static long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static double asDouble(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }
}
