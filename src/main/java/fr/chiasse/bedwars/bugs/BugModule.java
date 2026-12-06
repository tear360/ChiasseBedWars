package fr.chiasse.bedwars.bugs;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import fr.chiasse.bedwars.model.BugReport;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/**
 * Module des signalements de bugs (id: bugreports).
 */
public final class BugModule implements Module {

    private final ChiasseBedWars plugin;
    private BugServiceImpl service;
    private BukkitTask purgeTask;

    public BugModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "bugreports";
    }

    public BugServiceImpl service() {
        return service;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("bugs.disabled", "&cLe signalement de bugs est desactive."),
                Map.entry("bugs.usage", "&cUsage : &f/bugreport <description du bug>"),
                Map.entry("bugs.submitted",
                        "&aMerci ! Ton signalement &f#{id} &aa bien ete transmis aux administrateurs."),
                Map.entry("bugs.rejected", "&cSignalement refuse : &f{error}"),
                Map.entry("bugs.cooldown", "&cPatiente encore &f{seconds}s&c avant un nouveau signalement."),
                Map.entry("bugs.notify-accepted", "&aTon signalement &f#{id} &aa ete accepte par un administrateur."),
                Map.entry("bugs.notify-resolved", "&bTon signalement &f#{id} &ba ete marque comme resolu."),
                Map.entry("bugs.notify-rejected", "&cTon signalement &f#{id} &ca ete refuse."),
                Map.entry("bugs.notify-open", "&eTon signalement &f#{id} &eest de nouveau en attente."),
                Map.entry("bugs.already-status", "&7Ce rapport est deja au statut &f{status}&7."),
                Map.entry("bugs.confirm", "&eClique a nouveau pour confirmer : &f{status}&e."),
                Map.entry("bugs.status-updated", "&aStatut mis a jour : &f{status}&a."),
                Map.entry("bugs.status-error", "&cEchec du changement de statut : &f{error}"),
                Map.entry("bugs.none", "&7Aucun signalement."),
                Map.entry("bugs.admin-hint", "&7Les admins peuvent trier les bugs avec &f/bw admin bugs&7.")
        ));
        try {
            service = new BugServiceImpl(plugin);
            plugin.getLogger().info("Signalements de bugs actifs (" + service.statusSummary() + ").");
            purgeTask = plugin.tasks().timer(20L * 60 * 30, 20L * 60 * 60 * 6, () -> {
                try {
                    int removed = service.purgeOldRejected();
                    if (removed > 0) {
                        plugin.getLogger().info("Bugs refuses purges: " + removed);
                    }
                } catch (Exception exception) {
                    plugin.getLogger().log(Level.WARNING, "Purge des bugs refuses impossible", exception);
                }
            });
        } catch (Exception exception) {
            plugin.getLogger().log(Level.SEVERE, "Demarrage du module bugreports impossible", exception);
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

    /** Resume lisible pour /bw status. */
    public String summary() {
        if (service == null) {
            return "desactive";
        }
        return String.format(Locale.ROOT, "%d nouveau(x) / %d accepte(s) / %d resolu(s) / %d refuse(s)",
                service.count(BugReport.Status.OPEN),
                service.count(BugReport.Status.ACCEPTED),
                service.count(BugReport.Status.RESOLVED),
                service.count(BugReport.Status.REJECTED));
    }
}
