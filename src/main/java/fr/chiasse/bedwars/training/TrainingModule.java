package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.TrainingService;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;

import java.util.Map;

/**
 * Module d'entraînement : parcours chronométrés, duels et records.
 * totalement indépendant du matchmaking et des statistiques compétitives.
 */
public final class TrainingModule implements Module {

    private final ChiasseBedWars plugin;
    private TrainingServiceImpl service;
    private TrainingListener listener;

    public TrainingModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "training";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("training.unknown-course", "&cParcours inconnu : &f{course}&c."),
                Map.entry("training.unavailable", "&cLe monde d'entraînement n'est pas disponible."),
                Map.entry("training.bridge-start", "&bPose ton premier bloc pour lancer le chrono !"),
                Map.entry("training.bed-start", "&bCasse un premier bloc pour lancer le chrono !"),
                Map.entry("training.pvp-start", "&bÉlimine les &c{count} &bmannequins le plus vite possible !"),
                Map.entry("training.parkour-start", "&bAtteins la plateforme dorée en un minimum de temps !"),
                Map.entry("training.cancelled", "&7Session d'entraînement annulée."),
                Map.entry("training.checkpoint", "&bCheckpoint &f{index}&7/&f{total}"),
                Map.entry("training.timeout", "&cTemps écoulé (&f{seconds}s&c)."),
                Map.entry("training.completed", "&aParcours &f{course} &aterminé en &e{time}&a. Record : {best}"),
                Map.entry("training.failed", "&cParcours échoué : &7{reason}"),
                Map.entry("training.fall", "&cTu es tombé ! Retour au départ."),
                Map.entry("training.parkour-fall", "&cChute ! Retour au dernier checkpoint."),
                Map.entry("training.pvp-progress", "&7Encore &c{left} &7mannequin(s)."),
                Map.entry("training.duel-start", "&dDuel contre &f{opponent}&d !"),
                Map.entry("training.duel-win", "&a&lDuel remporté ! &7+1 victoire d'entraînement."),
                Map.entry("training.duel-lose", "&cDuel perdu. Retente ta chance !"),
                Map.entry("training.duel-busy", "&cL'un des joueurs est déjà en duel."),
                Map.entry("training.duel-sent", "&dInvitation de duel envoyée à &f{player}&d."),
                Map.entry("training.duel-received", "&d&l{player} &dte défie en duel !"),
                Map.entry("training.duel-none", "&cAucune invitation de duel en attente."),
                Map.entry("training.duel-offline", "&cCe joueur n'est plus connecté."),
                Map.entry("training.duel-denied", "&c{player} a refusé le duel."),
                Map.entry("training.duel-denied-self", "&7Duel refusé."),
                Map.entry("training.duel-cancelled", "&7Duel annulé (adversaire déconnecté).")
        ));
        service = new TrainingServiceImpl(plugin);
        service.start();
        listener = new TrainingListener(plugin, service);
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

    public TrainingService service() {
        return service;
    }

    public TrainingServiceImpl impl() {
        return service;
    }
}
