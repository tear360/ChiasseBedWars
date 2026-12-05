package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu principal du panneau d'administration.
 */
public final class AdminPanelMenu extends Menu {

    private final AdminServiceImpl service;

    public AdminPanelMenu(AdminServiceImpl service) {
        super(service.plugin(), "&8&lAdministration", 6);
        this.service = service;
    }

    @Override
    public void build(Player viewer) {
        ChiasseBedWars plugin = service.plugin();

        set(4, Items.make(Material.NETHER_STAR, "&c&lChiasseBedWars &7- &fAdministration",
                        "&7Gestion complete du serveur en jeu.",
                        "",
                        "&7Parties : &f" + service.activeGames(),
                        "&7Arenes : &f" + service.arenaCount(),
                        "&7Mondes : &f" + service.loadedWorlds(),
                        "&7File d'attente : &f" + service.waitingPlayers() + " joueur(s)",
                        "&7Bugs ouverts : &f" + service.openBugs(),
                        "&7Erreurs : &f" + service.errorCount()));

        set(10, Items.make(Material.COMPASS, "&eParties actives",
                        "&7Voir et superviser les parties",
                        "&7en cours sur le serveur.",
                        "",
                        "&f" + service.activeGames() + " &7partie(s) active(s)",
                        "&eClique pour ouvrir"),
                (player, click) -> service.openGames(player));

        set(12, Items.make(Material.GRASS_BLOCK, "&aMondes charges",
                        "&7Lister les mondes, voir les",
                        "&7joueurs et nettoyer les temporaires.",
                        "",
                        "&f" + service.loadedWorlds() + " &7monde(s)",
                        "&eClique pour ouvrir"),
                (player, click) -> service.openWorlds(player));

        set(14, Items.make(Material.HOPPER, "&6Files d'attente",
                        "&7Compteurs par mode et variante.",
                        "",
                        "&f" + service.waitingPlayers() + " &7joueur(s) en attente",
                        "&eClique pour ouvrir"),
                (player, click) -> service.openQueues(player));

        set(16, Items.make(Material.BRICKS, "&6Arenes",
                        "&7Creer, supprimer, editer une arene",
                        "&7et gerer la map editor.",
                        "",
                        "&f" + service.arenaCount() + " &7arene(s)",
                        "&eClique pour ouvrir"),
                (player, click) -> service.open(player, new ArenasMenu(service, 0)));

        set(19, Items.make(Material.MAP, "&bGenerer une map",
                        "&7Generation procedurale validee",
                        "&7selon le theme et le mode.",
                        "",
                        "&eClique pour choisir un theme"),
                (player, click) -> service.open(player, new GenerateMapMenu(service, null, null)));

        set(21, Items.make(Material.REDSTONE, "&cGenerateurs",
                        "&7Inspecter les generateurs",
                        "&7des arenes et des parties.",
                        "",
                        "&eClique pour ouvrir"),
                (player, click) -> service.openGenerators(player));

        set(23, Items.make(Material.IRON_DOOR, "&dParties privees",
                        "&7Superviser les parties privees",
                        "&7et les arreter si besoin.",
                        "",
                        "&f" + service.privateGames() + " &7partie(s) privee(s)",
                        "&eClique pour ouvrir"),
                (player, click) -> service.open(player, new PrivateGamesMenu(service, 0)));

        int open = 0;
        int accepted = 0;
        try {
            if (service.bugs() != null) {
                open = service.bugs().count(BugReport.Status.OPEN);
                accepted = service.bugs().count(BugReport.Status.ACCEPTED);
            }
        } catch (Exception ignored) {
            // module desactive
        }
        List<String> bugLore = new ArrayList<>();
        bugLore.add("&7Trier les signalements des joueurs.");
        bugLore.add("");
        bugLore.add("&eNouveaux : &f" + open);
        bugLore.add("&aAcceptes : &f" + accepted);
        bugLore.add("");
        bugLore.add("&7Les bugs acceptes alimentent");
        bugLore.add("&fbugs-accepted.txt");
        bugLore.add("&eClique pour ouvrir");
        set(25, Items.make(Material.PAPER, "&eSignalements de bugs", bugLore),
                (player, click) -> service.openBugPanel(player));

        set(28, Items.make(Material.BARRIER, "&cErreurs du plugin",
                        "&7Consulter les dernieres erreurs",
                        "&7et les alertes repetees.",
                        "",
                        "&f" + service.errorCount() + " &7erreur(s) au total",
                        "&eClique pour ouvrir"),
                (player, click) -> service.openErrors(player));

        set(30, Items.make(Material.CLOCK, "&bPerformance",
                        "&7TPS, memoire, temps de generation,",
                        "&7duree moyenne des parties.",
                        "",
                        "&eClique pour ouvrir"),
                (player, click) -> service.openPerformance(player));

        set(32, Items.make(Material.REDSTONE_TORCH, service.debug() ? "&aMode debug : ACTIF" : "&7Mode debug : inactif",
                        "&7Diffuse les evenements BedWars",
                        "&7aux administrateurs en jeu.",
                        "",
                        "&eClique pour basculer"),
                (player, click) -> {
                    service.toggleDebug(player);
                    refresh(player);
                });

        set(34, Items.make(Material.RECOVERY_COMPASS, "&dReplays",
                        "&7Consulter les replays enregistres.",
                        "&eClique pour ouvrir"),
                (player, click) -> {
                    if (service.replays() == null) {
                        plugin.messages().send(player, "admin.unavailable", "feature", "replays");
                        return;
                    }
                    player.closeInventory();
                    service.replays().openMenu(player);
                });

        set(38, Items.make(Material.BOOK, "&fStatut du serveur (/bw status)",
                        "&7Rapport complet : uptime, TPS,",
                        "&7memoire, modules, bugs.",
                        "",
                        "&eClique pour afficher"),
                (player, click) -> {
                    player.closeInventory();
                    service.sendStatus(player);
                });

        set(40, Items.make(Material.CHEST, "&aSauvegarder les donnees",
                        "&7Force l'ecriture des profils",
                        "&7et des arenes sur le disque.",
                        "",
                        "&eClique pour sauvegarder"),
                (player, click) -> {
                    player.closeInventory();
                    service.saveEverything(player);
                });

        set(42, Items.make(Material.KNOWLEDGE_BOOK, "&eRecharger la configuration",
                        "&7Recharge config.yml et messages.yml.",
                        "",
                        "&eClique pour recharger"),
                (player, click) -> service.reloadConfig(player));

        set(49, Items.make(Material.ARROW, "&7Fermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
    }
}
