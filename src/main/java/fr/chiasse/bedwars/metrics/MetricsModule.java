package fr.chiasse.bedwars.metrics;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import fr.chiasse.bedwars.services.Services;

import java.util.Map;
import java.util.logging.Level;

/**
 * Module d'observabilite (id: metrics) : mesures, journal structure,
 * alertes et recuperation apres crash.
 */
public final class MetricsModule implements Module {

    private final ChiasseBedWars plugin;
    private MetricsServiceImpl service;
    private RecoveryService recovery;

    public MetricsModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "metrics";
    }

    public MetricsServiceImpl service() {
        return service;
    }

    public RecoveryService recovery() {
        return recovery;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("metrics.disabled", "&cLe module de metriques est desactive."),
                Map.entry("metrics.recovered", "&aRecuperation : &f{report}"),
                Map.entry("metrics.recovery-none", "&7Aucune ressource temporaire a nettoyer."),
                Map.entry("metrics.debug-on", "&aMode debug &factive&a : les evenements de partie te seront envoyes."),
                Map.entry("metrics.debug-off", "&7Mode debug &fdesactive&7."),
                Map.entry("metrics.saved", "&aDonnees sauvegardees (&f{count}&a profils).")
        ));
        try {
            service = new MetricsServiceImpl(plugin);
            service.start();
            recovery = new RecoveryService(plugin);
            plugin.tasks().later(20L * 5, () -> {
                try {
                    RecoveryService.RecoveryReport report = recovery.run();
                    service.setRecoveryReport(report.message());
                    if (report.replayWorldsDeleted() > 0 || report.filesDeleted() > 0) {
                        plugin.messages().send(org.bukkit.Bukkit.getConsoleSender(),
                                "metrics.recovered", "report", report.message());
                    }
                } catch (Throwable throwable) {
                    plugin.getLogger().log(Level.WARNING, "Recuperation impossible", throwable);
                    service.error("recovery", throwable);
                }
            });
            plugin.getLogger().info("Observabilite active (journal: logs/events.jsonl).");
        } catch (Exception exception) {
            plugin.getLogger().log(Level.SEVERE, "Demarrage du module metrics impossible", exception);
        }
    }

    @Override
    public void stop() {
        if (service != null) {
            service.stop();
            service = null;
        }
    }

    public String statusLine() {
        if (service == null) {
            return "desactive";
        }
        return "uptime " + service.uptimeSeconds() + "s, erreurs " + service.snapshot().get("errors");
    }
}
