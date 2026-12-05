package fr.chiasse.bedwars.challenges;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;

import java.util.Map;

/**
 * Module des défis quotidiens et hebdomadaires.
 */
public final class ChallengesModule implements Module {

    private final ChiasseBedWars plugin;
    private ChallengeServiceImpl service;

    public ChallengesModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "challenges";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("challenges.none", "&7Aucun défi actif pour le moment."),
                Map.entry("challenges.header", "&8&m----------&r &eDéfis &8&m----------"),
                Map.entry("challenges.reset", "&7Réinitialisation : &f{when}")
        ));
        service = new ChallengeServiceImpl(plugin);
        service.startScheduler();
        plugin.getLogger().info("Defis initialises (" + service.dailyChallenges().size() + " quotidiens, "
                + service.weeklyChallenges().size() + " hebdomadaires)");
    }

    @Override
    public void stop() {
        if (service != null) {
            service.stopScheduler();
            service.saveAll();
        }
    }

    public ChallengeServiceImpl service() {
        return service;
    }
}
