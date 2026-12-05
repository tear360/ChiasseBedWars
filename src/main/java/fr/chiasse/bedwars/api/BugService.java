package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.BugReport;
import org.bukkit.entity.Player;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * Signalement et tri des bugs.
 */
public interface BugService {

    BugReport submit(UUID author, String authorName, String message, String context);

    List<BugReport> list(BugReport.Status filter);

    BugReport byId(String id);

    boolean setStatus(String id, BugReport.Status status, String adminName, String note);

    void openPanel(Player viewer);

    void openPanel(Player viewer, BugReport.Status filter);

    Path acceptedFile();

    int count(BugReport.Status status);

    String lastError();

    void shutdown();
}
