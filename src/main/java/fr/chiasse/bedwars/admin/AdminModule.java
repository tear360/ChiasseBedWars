package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;

import java.util.Map;
import java.util.logging.Level;

/**
 * Module du panneau d'administration (id: admin). Absent de config.yml :
 * considere comme active par defaut.
 */
public final class AdminModule implements Module {

    private final ChiasseBedWars plugin;
    private AdminServiceImpl service;

    public AdminModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "admin";
    }

    public AdminServiceImpl service() {
        return service;
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("admin.menu-title", "&8&lAdministration &7- &cChiasseBedWars"),
                Map.entry("admin.unavailable", "&cLa fonctionnalite &f{feature} &cn'est pas disponible (module desactive)."),
                Map.entry("admin.action-failed", "&cAction impossible : &f{error}"),
                Map.entry("admin.world-error", "&cMonde introuvable : &f{world}"),
                Map.entry("admin.arena-created", "&aArene &f{name} &acreee. Tu es dans son monde d'edition."),
                Map.entry("admin.arena-deleted", "&cArene &f{name} &csupprimee."),
                Map.entry("admin.arena-saved", "&aArene &f{name} &asauvegardee."),
                Map.entry("admin.arenas-saved", "&a{count} arene(s) sauvegardee(s)."),
                Map.entry("admin.generating", "&7Generation d'une map &f{theme}&7..."),
                Map.entry("admin.generated",
                        "&aMap &f{name} &agenereree et enregistree en &f{ms} ms &7({teams} equipes)."),
                Map.entry("admin.generation-failed", "&cGeneration invalide, map rejetee : &7{report}"),
                Map.entry("admin.teleported-game", "&7Teleportation en spectateur sur &f{arena}&7."),
                Map.entry("admin.game-stopped", "&cPartie &f{arena} &carretee."),
                Map.entry("admin.world-teleport", "&7Teleportation dans &f{world}&7."),
                Map.entry("admin.world-not-managed", "&cCe monde n'est gere par aucune arene."),
                Map.entry("admin.config-reloaded", "&aConfiguration rechargee."),
                Map.entry("admin.confirm-title", "&8Confirmer l'action"),
                Map.entry("admin.confirm-yes", "&aConfirmer"),
                Map.entry("admin.confirm-no", "&cAnnuler"),
                Map.entry("admin.confirm-hint", "&eCette action est irreversible."),
                Map.entry("admin.player-offline", "&cLe joueur &f{player} &cn'est plus en ligne."),
                Map.entry("admin.no-games", "&7Aucune partie active pour le moment."),
                Map.entry("admin.no-arenas", "&7Aucune arene enregistree. Genere une map ou cree une arene."),
                Map.entry("admin.no-generators", "&7Aucun generateur enregistre."),
                Map.entry("admin.no-errors", "&7Aucune erreur recente."),
                Map.entry("admin.no-private", "&7Aucune partie privee active."),
                Map.entry("admin.debug-header", "&8[debug] &7{message}")
        ));
        try {
            service = new AdminServiceImpl(plugin);
            service.start();
            plugin.getLogger().info("Panneau d'administration pret (" + service.summary() + ").");
        } catch (Exception exception) {
            plugin.getLogger().log(Level.SEVERE, "Demarrage du module admin impossible", exception);
        }
    }

    @Override
    public void stop() {
        if (service != null) {
            service.shutdown();
            service = null;
        }
    }
}
