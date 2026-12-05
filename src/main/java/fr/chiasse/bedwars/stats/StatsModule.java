package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;

/**
 * Module de statistiques, XP, niveaux et saisons.
 */
public final class StatsModule implements Module, Listener {

    private final ChiasseBedWars plugin;
    private StatsServiceImpl service;

    public StatsModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "progression";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("stats.header", "&8&m----------&r &eStatistiques &8&m----------"),
                Map.entry("stats.saved", "&aStatistiques sauvegardées."),
                Map.entry("stats.season", "&6Saison &f{season} &7- fin dans &f{days} jours"),
                Map.entry("stats.level-up", "&6Niveau &e{level} &6atteint !")
        ));
        service = new StatsServiceImpl(plugin);
        service.startScheduler();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        plugin.getLogger().info("Progression initialisee (saison " + service.season() + ")");
    }

    @Override
    public void stop() {
        if (service != null) {
            service.stopScheduler();
            service.saveAll();
        }
    }

    public StatsServiceImpl service() {
        return service;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (service == null) {
            return;
        }
        plugin.tasks().async(() -> {
            var profile = plugin.profiles().get(event.getPlayer().getUniqueId(), event.getPlayer().getName());
            plugin.profiles().markDirty(profile);
            Titles.refresh(profile);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (service == null) {
            return;
        }
        plugin.profiles().saveAndUnload(event.getPlayer().getUniqueId());
    }
}
