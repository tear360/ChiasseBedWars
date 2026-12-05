package fr.chiasse.bedwars.party;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Module party : cycle de vie, nettoyage et gestion des deconnexions.
 */
public final class PartyModule implements Module, Listener {

    private final ChiasseBedWars plugin;
    private final PartyServiceImpl service;
    private BukkitTask cleanupTask;

    public PartyModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.service = new PartyServiceImpl(plugin);
    }

    @Override
    public String id() {
        return "party";
    }

    public PartyServiceImpl service() {
        return service;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(service.messageDefaults());
        Bukkit.getPluginManager().registerEvents(this, plugin);
        cleanupTask = plugin.tasks().timerSeconds(10, 10, service::cleanup);
    }

    @Override
    public void stop() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
        service.shutdown();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.onDisconnect(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        service.onReconnect(event.getPlayer().getUniqueId());
    }
}
