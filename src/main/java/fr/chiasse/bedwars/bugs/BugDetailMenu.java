package fr.chiasse.bedwars.bugs;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Detail d'un rapport : message complet, contexte, acceptation et refus.
 * Chaque action dangereuse demande une seconde confirmation.
 */
public final class BugDetailMenu extends Menu {

    private static final long CONFIRM_WINDOW_MS = 10_000L;

    private final BugServiceImpl service;
    private final String reportId;
    private final BugReport.Status backFilter;
    private final int backPage;

    private BugReport.Status pending;
    private long pendingAt;

    public BugDetailMenu(BugServiceImpl service, ChiasseBedWars plugin, String reportId,
                         BugReport.Status backFilter, int backPage) {
        super(plugin, "&8Bug &f#" + reportId, 6);
        this.service = service;
        this.reportId = reportId;
        this.backFilter = backFilter;
        this.backPage = backPage;
    }

    @Override
    public void build(Player viewer) {
        BugReport report = service.byId(reportId);
        if (report == null) {
            set(22, Items.make(Material.BARRIER, "&cRapport introuvable",
                    "&7Il a peut-etre ete supprime."));
            set(49, Items.make(Material.ARROW, "&7Retour"), (player, click) ->
                    new BugListMenu(service, plugin, backFilter, backPage).open(player));
            fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
            return;
        }

        List<String> lore = new ArrayList<>();
        lore.add("&7Auteur : &f" + report.authorName);
        lore.add("&7Date : &f" + TimeUtil.date(report.createdAt));
        lore.add("&7Statut : " + report.statusEnum().colored());
        if (report.handledBy != null && !report.handledBy.isBlank()) {
            lore.add("&7Traite par : &f" + report.handledBy);
        }
        lore.add("");
        lore.add("&7Message :");
        for (String line : safe(report.message)) {
            lore.add("&f" + line);
        }
        if (report.context != null && !report.context.isBlank()) {
            lore.add("");
            lore.add("&7Contexte :");
            for (String line : safe(report.context)) {
                lore.add("&8" + line);
            }
        }
        if (report.adminNote != null && !report.adminNote.isBlank()) {
            lore.add("");
            lore.add("&7Note admin : &f" + report.adminNote);
        }
        if (report.serverVersion != null && !report.serverVersion.isBlank()) {
            lore.add("");
            lore.add("&8" + report.serverVersion);
        }
        set(13, Items.make(Material.WRITABLE_BOOK, "&eRapport #" + report.id, lore));

        boolean acceptPending = pending == BugReport.Status.ACCEPTED && confirmValid();
        boolean rejectPending = pending == BugReport.Status.REJECTED && confirmValid();

        set(20, Items.make(acceptPending ? Material.LIME_CONCRETE : Material.LIME_WOOL,
                        acceptPending ? "&aConfirmer l'acceptation" : "&aAccepter ce bug",
                        acceptPending
                                ? List.of("&eClique a nouveau pour confirmer.", "&7Il ira dans le fichier texte.")
                                : List.of("&7Marque le bug comme accepte.", "&7Il sera ajoute au fichier", "&7bugs-accepted.txt.")),
                (player, click) -> change(player, report, BugReport.Status.ACCEPTED));

        set(24, Items.make(rejectPending ? Material.RED_CONCRETE : Material.RED_WOOL,
                        rejectPending ? "&cConfirmer le refus" : "&cRefuser ce bug",
                        rejectPending
                                ? List.of("&eClique a nouveau pour confirmer.")
                                : List.of("&7Marque le bug comme refuse.", "&7Il sera retire du fichier texte.")),
                (player, click) -> change(player, report, BugReport.Status.REJECTED));

        if (report.statusEnum() != BugReport.Status.OPEN) {
            set(30, Items.make(Material.ORANGE_WOOL, "&6Remettre en attente",
                            "&7Repasse le rapport en &enouveau&7."),
                    (player, click) -> change(player, report, BugReport.Status.OPEN));
        }

        set(32, Items.make(Material.WRITABLE_BOOK, "&6Voir le fichier accepte",
                        "&7Envoie un lien cliquable vers", "&7le fichier texte des bugs acceptes."),
                (player, click) -> {
                    player.closeInventory();
                    service.sendAcceptedFileLink(player);
                });

        set(49, Items.make(Material.ARROW, "&7Retour a la liste"), (player, click) ->
                new BugListMenu(service, plugin, backFilter, backPage).open(player));
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void change(Player player, BugReport report, BugReport.Status target) {
        if (report.statusEnum() == target) {
            plugin.messages().send(player, "bugs.already-status", "status", target.display());
            refresh(player);
            return;
        }
        if (pending != target || !confirmValid()) {
            pending = target;
            pendingAt = System.currentTimeMillis();
            plugin.messages().send(player, "bugs.confirm", "status", target.display());
            refresh(player);
            return;
        }
        pending = null;
        boolean ok = service.setStatus(report.id, target, player.getName(), null);
        if (ok) {
            plugin.messages().send(player, "bugs.status-updated", "status", target.display());
        } else {
            plugin.messages().send(player, "bugs.status-error", "error", String.valueOf(service.lastError()));
        }
        refresh(player);
    }

    private boolean confirmValid() {
        return System.currentTimeMillis() - pendingAt <= CONFIRM_WINDOW_MS;
    }

    private static List<String> safe(String message) {
        List<String> lines = new ArrayList<>();
        if (message == null) {
            return lines;
        }
        for (String line : message.split("\n")) {
            lines.add(line.length() > 60 ? line.substring(0, 59) + "…" : line);
        }
        return lines;
    }
}
