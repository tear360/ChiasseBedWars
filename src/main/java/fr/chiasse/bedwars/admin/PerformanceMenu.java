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
            String[] labels = {"1 min", "5 min", "15 min"};
            for (int i = 0; i < tps.size() && i < labels.length; i++) {
                tpsLore.add("&7" + labels[i] + " : " + colorTps(asDouble(tps.get(i))));
            }
        } else {
            tpsLore.add("&7Indisponible");
        }
        tpsLore.add("");
        tpsLore.add("&7Uptime : &f" + formatUptime(uptime));
        set(10, Items.make(Material.CLOCK, "&aTPS", tpsLore));

        List<String> memoryLore = new ArrayList<>();
        memoryLore.add("&7Utilisee : &f" + used + " Mo");
        memoryLore.add("&7Allouee max : &f" + max + " Mo");
        memoryLore.add("&7Libre JVM : &f" + asLong(snapshot.get("memory.free")) + " Mo");
        memoryLore.add("");
        memoryLore.add("&7Charge approximative : &f" + (max <= 0 ? "?" : Math.round(used * 100.0 / max) + "%"));
        set(12, Items.make(Material.CHEST, "&bMemoire", memoryLore));

        List<String> worldLore = new ArrayList<>();
        worldLore.add("&7Mondes charges : &f" + asLong(snapshot.get("worlds")));
        worldLore.add("&7Arenes enregistrees : &f" + asLong(snapshot.get("arenas")));
        worldLore.add("&7Parties actives : &f" + asLong(snapshot.get("games")));
        worldLore.add("&7Joueurs connectes : &f" + asLong(snapshot.get("players")));
        worldLore.add("&7En attente : &f" + asLong(snapshot.get("queue")));
        set(14, Items.make(Material.GRASS_BLOCK, "&2Charges", worldLore));

        List<String> timeLore = new ArrayList<>();
        timeLore.add("&7Generation de map moyenne : &f" + String.format("%.0f ms", mapgen));
        timeLore.add("&7Maps mesurees : &f" + mapgenCount);
        timeLore.add("&7Duree moyenne de partie : &f"
                + (gameAvg <= 0 ? "-" : TimeUtil.duration(Math.round(gameAvg))));
        timeLore.add("&7Parties mesurees : &f" + gameCount);
        set(16, Items.make(Material.REPEATER, "&eTemps moyens", timeLore));

        List<String> healthLore = new ArrayList<>();
        healthLore.add("&7Erreurs totales : &f" + errors);
        healthLore.add("&7Modules actifs : &a" + asLong(snapshot.get("modules.active"))
                + " &7/ &f" + asLong(snapshot.get("modules.total")));
        healthLore.add("&7Recuperation : &8" + snapshot.getOrDefault("recovery", "aucune"));
        healthLore.add("");
        healthLore.add("&7Ouvre les erreurs pour le detail.");
        set(22, Items.make(Material.REDSTONE, "&cSante", healthLore));

        set(31, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(39, Items.make(Material.BOOK, "&fRapport complet", "&7Affiche /bw status."),
                (player, click) -> {
                    player.closeInventory();
                    service.sendStatus(player);
                });
        set(41, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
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
            return days + "j " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }

    private static long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static double asDouble(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }
}
