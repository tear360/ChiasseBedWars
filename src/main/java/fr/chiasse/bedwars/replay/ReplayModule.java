package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.ReplayService;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.logging.Level;

/**
 * Module de replays, activable/desactivable via modules.replays.enabled.
 */
public final class ReplayModule implements Module {

    private final ChiasseBedWars plugin;
    private ReplayServiceImpl service;
    private BukkitTask purgeTask;

    public ReplayModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "replays";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("replay.disabled", "&cLe système de replays est désactivé."),
                Map.entry("replay.not-found", "&cCe replay est introuvable ou a expiré."),
                Map.entry("replay.corrupted", "&cCe replay est corrompu et a été mis de côté."),
                Map.entry("replay.loading", "&7Chargement du replay..."),
                Map.entry("replay.started", "&aReplay lancé sur &f{map}&a. Utilise la hotbar pour contrôler la lecture."),
                Map.entry("replay.stopped", "&7Replay terminé."),
                Map.entry("replay.paused", "&eReplay en pause."),
                Map.entry("replay.resumed", "&aLecture reprise."),
                Map.entry("replay.speed", "&7Vitesse : &f{speed}x"),
                Map.entry("replay.deleted", "&cReplay supprimé."),
                Map.entry("replay.delete-denied", "&cTu ne peux pas supprimer ce replay."),
                Map.entry("replay.delete-confirm", "&eClique à nouveau pour confirmer la suppression."),
                Map.entry("replay.favorite-added", "&dReplay ajouté aux favoris."),
                Map.entry("replay.favorite-removed", "&7Replay retiré des favoris."),
                Map.entry("replay.playback-error", "&cImpossible de lire ce replay (monde indisponible)."),
                Map.entry("replay.in-game", "&cQuitte ta partie avant de visionner un replay."),
                Map.entry("replay.camera-mode", "&7Caméra : &f{mode}"),
                Map.entry("replay.camera-target", "&7Suivi de &f{player}"),
                Map.entry("replay.menu-title", "&8Replays")
        ));
        try {
            service = new ReplayServiceImpl(plugin);
            service.start();
            Bukkit.getPluginManager().registerEvents(new ReplayListener(this), plugin);
            purgeTask = plugin.tasks().timer(20L * 600, 20L * 600, () -> {
                try {
                    service.purgeExpired();
                } catch (Exception exception) {
                    plugin.getLogger().log(Level.WARNING, "Purge des replays impossible", exception);
                }
            });
            plugin.getLogger().info("Replays actifs (module replays).");
        } catch (Exception exception) {
            plugin.getLogger().log(Level.SEVERE, "Demarrage du module replays impossible", exception);
        }
    }

    @Override
    public void stop() {
        if (purgeTask != null) {
            purgeTask.cancel();
            purgeTask = null;
        }
        if (service != null) {
            service.shutdown();
            service = null;
        }
    }

    public ReplayServiceImpl serviceOrNull() {
        return service;
    }

    public ReplayService service() {
        return service;
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }
}
