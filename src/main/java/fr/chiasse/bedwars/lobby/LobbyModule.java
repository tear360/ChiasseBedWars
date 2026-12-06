package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.LobbyService;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

import java.util.Map;

/**
 * Module lobby : monde, PNJ, hologrammes, parcours et interfaces.
 */
public final class LobbyModule implements Module {

    private final ChiasseBedWars plugin;
    private LobbyServiceImpl service;
    private LobbyListener listener;

    public LobbyModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "lobby";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("lobby.queue-left", "&7Tu as quitté la file d'attente."),
                Map.entry("lobby.npc-idle", "&7Ce PNJ n'a rien à te proposer pour le moment."),
                Map.entry("lobby.guild-hint", "&aGuilde &8» &7Utilise les commandes de guilde pour continuer."),
                Map.entry("lobby.parkour-hint", "&bParcours &8» &7Marche sur la &eplaque de pression &7pour lancer le chrono."),
                Map.entry("lobby.egg-already", "&dSecret &8» &7Déjà trouvé."),
                Map.entry("lobby.party-none", "&7Tu n'as pas de party active."),
                Map.entry("lobby.menu-unavailable", "&cCette interface est indisponible."),
                Map.entry("lobby.join", "&8» &7Bienvenue &e{player}&7 !")
        ));
        service = new LobbyServiceImpl(plugin);
        service.start();
        listener = new LobbyListener(plugin, service);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
    }

    @Override
    public void stop() {
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        if (service != null) {
            service.stop();
        }
    }

    @Override
    public void shutdown() {
        if (service != null) {
            service.shutdown();
            service = null;
        }
    }

    public LobbyService service() {
        return service;
    }

    public LobbyServiceImpl impl() {
        return service;
    }
}
