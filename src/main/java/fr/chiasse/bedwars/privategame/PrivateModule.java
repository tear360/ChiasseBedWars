package fr.chiasse.bedwars.privategame;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Module des parties privees et des presets.
 */
public final class PrivateModule implements Module, Listener {

    private final ChiasseBedWars plugin;
    private final PrivateGameService service;

    public PrivateModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.service = new PrivateGameService(plugin);
    }

    @Override
    public String id() {
        return "private-games";
    }

    public PrivateGameService service() {
        return service;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(service.messageDefaults());
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.onQuit(event.getPlayer().getUniqueId());
    }
}
