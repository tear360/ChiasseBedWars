package fr.chiasse.bedwars.queue;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Module des files d'attente.
 */
public final class QueueModule implements Module, Listener {

    private final ChiasseBedWars plugin;
    private final QueueServiceImpl service;

    public QueueModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.service = new QueueServiceImpl(plugin);
    }

    @Override
    public String id() {
        return "queues";
    }

    public QueueServiceImpl service() {
        return service;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(service.messageDefaults());
        Bukkit.getPluginManager().registerEvents(this, plugin);
        service.start();
    }

    @Override
    public void stop() {
        service.shutdown();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.leave(event.getPlayer().getUniqueId());
    }
}
