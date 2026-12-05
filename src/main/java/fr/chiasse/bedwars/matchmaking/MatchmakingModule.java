package fr.chiasse.bedwars.matchmaking;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.scheduler.BukkitTask;

/**
 * Module de matchmaking : entretient la fenetre de recherche classe et fait
 * tourner les saisons.
 */
public final class MatchmakingModule implements Module {

    private final ChiasseBedWars plugin;
    private final MatchmakingService matchmaking;
    private final SeasonService seasonService;
    private BukkitTask windowTask;
    private long lastSeasonCheck;

    public MatchmakingModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.matchmaking = new MatchmakingService(plugin);
        this.seasonService = new SeasonService(plugin);
    }

    @Override
    public String id() {
        return "matchmaking";
    }

    public MatchmakingService service() {
        return matchmaking;
    }

    public SeasonService seasons() {
        return seasonService;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(seasonService.messageDefaults());
        lastSeasonCheck = System.currentTimeMillis();
        windowTask = plugin.tasks().timer(20L, 20L, this::tick);
    }

    private void tick() {
        if (System.currentTimeMillis() - lastSeasonCheck > 60_000L) {
            lastSeasonCheck = System.currentTimeMillis();
            seasonService.check();
        }
    }

    @Override
    public void stop() {
        if (windowTask != null) {
            windowTask.cancel();
            windowTask = null;
        }
    }
}
