package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.model.BugReport;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Publié à la création ou au changement de statut d'un rapport de bug.
 */
public class BugReportEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final BugReport report;
    private final BugReport.Status previous;

    public BugReportEvent(BugReport report, BugReport.Status previous) {
        this.report = report;
        this.previous = previous;
    }

    public BugReport report() {
        return report;
    }

    public BugReport.Status previousStatus() {
        return previous;
    }

    public boolean created() {
        return previous == null;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
