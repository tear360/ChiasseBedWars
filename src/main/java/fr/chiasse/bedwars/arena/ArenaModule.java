package fr.chiasse.bedwars.arena;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import fr.chiasse.bedwars.mapgen.MapServiceImpl;
import fr.chiasse.bedwars.mapgen.MapgenModule;

import java.util.Map;

/**
 * Module des arènes et des mondes.
 */
public final class ArenaModule implements Module {

    private final ChiasseBedWars plugin;
    private WorldService worlds;
    private MapServiceImpl mapService;
    private boolean ownsMapService;
    private ArenaServiceImpl service;

    public ArenaModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public ArenaServiceImpl service() {
        return service;
    }

    @Override
    public String id() {
        return "arenas";
    }

    @Override
    public void start() {
        worlds = WorldService.of(plugin);
        mapService = MapgenModule.get();
        ownsMapService = false;
        if (mapService == null) {
            // le module mapgen est desactive : on garde la generation disponible
            mapService = new MapServiceImpl(plugin, worlds);
            mapService.start();
            ownsMapService = true;
        }
        service = new ArenaServiceImpl(plugin, worlds, mapService);
        service.start();

        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("arena.not-found", "&cArène introuvable: &f{name}"),
                Map.entry("arena.created", "&aArène &f{name} &acréée (monde &f{world}&a)."),
                Map.entry("arena.saved", "&aArène &f{name} &asauvegardée."),
                Map.entry("arena.deleted", "&cArène &f{name} &csupprimée."),
                Map.entry("arena.allocated", "&7Arène réservée: &f{name} &7({world})"),
                Map.entry("arena.released", "&7Arène libérée: &f{name}"),
                Map.entry("arena.none", "&cAucune arène disponible."),
                Map.entry("arena.spawn-set", "&aSpawn &f{team} &adéfini."),
                Map.entry("arena.bed-set", "&aLit &f{team} &adéfini."),
                Map.entry("arena.center-set", "&aCentre de l'arène défini."),
                Map.entry("arena.generator-added", "&aGénérateur &f{type} &aajouté."),
                Map.entry("arena.generator-removed", "&aGénérateur supprimé."),
                Map.entry("arena.editing-world", "&aMonde d'édition &f{world} &acréé."),
                Map.entry("arena.cleanup", "&7Nettoyage: &f{count} &7monde(s) orphelin(s) supprimé(s).")
        ));
    }

    @Override
    public void stop() {
        if (service != null) {
            service.shutdown();
        }
        if (ownsMapService && mapService != null) {
            mapService.shutdown();
        }
        service = null;
        mapService = null;
    }
}
