package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.core.Module;

import java.util.Map;

/**
 * Module de generation de maps.
 */
public final class MapgenModule implements Module {

    private static volatile MapServiceImpl instance;

    private final ChiasseBedWars plugin;
    private MapServiceImpl service;

    public MapgenModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public static MapServiceImpl get() {
        return instance;
    }

    public MapServiceImpl service() {
        return service;
    }

    @Override
    public String id() {
        return "mapgen";
    }

    @Override
    public void start() {
        WorldService worlds = WorldService.of(plugin);
        service = new MapServiceImpl(plugin, worlds);
        service.start();
        instance = service;

        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("map.generated", "&aMap générée&7: &f{theme} &7(seed &f{seed}&7, &f{duration}ms&7)"),
                Map.entry("map.generation-failed", "&cGénération de map impossible pour &f{theme}&c."),
                Map.entry("map.invalid", "&cMap invalide, elle ne sera pas proposée aux joueurs."),
                Map.entry("map.saved", "&aTemplate &f{name} &asauvegardé."),
                Map.entry("map.deleted", "&cTemplate &f{name} &csupprimé."),
                Map.entry("map.not-found", "&cTemplate introuvable: &f{name}"),
                Map.entry("map.vote-cast", "&aVote enregistré pour le thème &f{theme}&a."),
                Map.entry("map.vote-winning", "&eThème en tête: &f{theme} &7({votes} votes)"),
                Map.entry("map.rotated", "&7Prochain thème de rotation: &f{theme}"),
                Map.entry("map.validated", "&aMap validée: &f{teams} &aéquipes accessibles.")
        ));
    }

    @Override
    public void stop() {
        if (service != null) {
            service.shutdown();
        }
        if (instance == service) {
            instance = null;
        }
        service = null;
    }
}
