package fr.chiasse.bedwars.bugs;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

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
        super(plugin, "&8Bug", 6);
        this.service = service;
        this.reportId = reportId;
        this.backFilter = backFilter;
        this.backPage = backPage;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.bugs.detail.title", "id", reportId);
    }

    @Override
    public void build(Player viewer) {
        BugReport report = service.byId(reportId);
        if (report == null) {
            set(22, Items.make(Material.BARRIER, tr(viewer, "gui.bugs.detail.missing.name"),
                    tr(viewer, "gui.bugs.detail.missing.lore")));
            set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), (player, click) ->
                    new BugListMenu(service, plugin, backFilter, backPage).open(player));
            fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
            return;
        }

        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.bugs.detail.author", "name", report.authorName));
        lore.add(tr(viewer, "gui.bugs.detail.date", "date", TimeUtil.date(report.createdAt)));
        lore.add(tr(viewer, "gui.bugs.entry.status",
                "status", BugListMenu.statusName(viewer, report.statusEnum())));
        if (report.handledBy != null && !report.handledBy.isBlank()) {
            lore.add(tr(viewer, "gui.bugs.detail.handled-by", "name", report.handledBy));
        }
        lore.add("");
        lore.add(tr(viewer, "gui.bugs.detail.message"));
        for (String line : safe(report.message)) {
            lore.add("&f" + line);
        }
        if (report.context != null && !report.context.isBlank()) {
            lore.add("");
            lore.add(tr(viewer, "gui.bugs.detail.context"));
            for (String line : safe(report.context)) {
                lore.add("&8" + line);
            }
        }
        if (report.adminNote != null && !report.adminNote.isBlank()) {
            lore.add("");
            lore.add(tr(viewer, "gui.bugs.detail.note", "note", report.adminNote));
        }
        if (report.serverVersion != null && !report.serverVersion.isBlank()) {
            lore.add("");
            lore.add("&8" + report.serverVersion);
        }
        set(13, Items.make(Material.WRITABLE_BOOK,
                tr(viewer, "gui.bugs.detail.report", "id", report.id), lore));

        boolean acceptPending = pending == BugReport.Status.ACCEPTED && confirmValid();
        boolean resolvePending = pending == BugReport.Status.RESOLVED && confirmValid();
        boolean rejectPending = pending == BugReport.Status.REJECTED && confirmValid();

        set(20, Items.make(acceptPending ? Material.LIME_CONCRETE : Material.LIME_WOOL,
                        acceptPending
                                ? tr(viewer, "gui.bugs.action.accept-confirm")
                                : tr(viewer, "gui.bugs.action.accept"),
                        trLore(viewer, acceptPending
                                ? "gui.bugs.action.accept-confirm-lore"
                                : "gui.bugs.action.accept-lore")),
                (player, click) -> change(player, report, BugReport.Status.ACCEPTED));

        set(22, Items.make(resolvePending ? Material.CYAN_CONCRETE : Material.CYAN_WOOL,
                        resolvePending
                                ? tr(viewer, "gui.bugs.action.resolve-confirm")
                                : tr(viewer, "gui.bugs.action.resolve"),
                        trLore(viewer, resolvePending
                                ? "gui.bugs.action.resolve-confirm-lore"
                                : "gui.bugs.action.resolve-lore")),
                (player, click) -> change(player, report, BugReport.Status.RESOLVED));

        set(24, Items.make(rejectPending ? Material.RED_CONCRETE : Material.RED_WOOL,
                        rejectPending
                                ? tr(viewer, "gui.bugs.action.reject-confirm")
                                : tr(viewer, "gui.bugs.action.reject"),
                        trLore(viewer, rejectPending
                                ? "gui.bugs.action.reject-confirm-lore"
                                : "gui.bugs.action.reject-lore")),
                (player, click) -> change(player, report, BugReport.Status.REJECTED));

        if (report.statusEnum() != BugReport.Status.OPEN) {
            set(30, Items.make(Material.ORANGE_WOOL, tr(viewer, "gui.bugs.action.reopen"),
                            tr(viewer, "gui.bugs.action.reopen-lore")),
                    (player, click) -> change(player, report, BugReport.Status.OPEN));
        }

        set(32, Items.make(Material.WRITABLE_BOOK, tr(viewer, "gui.bugs.action.file"),
                        trLore(viewer, "gui.bugs.action.file-lore")),
                (player, click) -> {
                    player.closeInventory();
                    service.sendAcceptedFileLink(player);
                });

        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), (player, click) ->
                new BugListMenu(service, plugin, backFilter, backPage).open(player));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void change(Player player, BugReport report, BugReport.Status target) {
        String status = BugListMenu.statusName(player, target);
        if (report.statusEnum() == target) {
            plugin.messages().send(player, "bugs.already-status", "status", status);
            refresh(player);
            return;
        }
        if (pending != target || !confirmValid()) {
            pending = target;
            pendingAt = System.currentTimeMillis();
            plugin.messages().send(player, "bugs.confirm", "status", status);
            refresh(player);
            return;
        }
        pending = null;
        boolean ok = service.setStatus(report.id, target, player.getName(), null);
        if (ok) {
            plugin.messages().send(player, "bugs.status-updated", "status", status);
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
