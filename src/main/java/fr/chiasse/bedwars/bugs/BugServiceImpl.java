package fr.chiasse.bedwars.bugs;

import com.google.gson.reflect.TypeToken;
import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BugService;
import fr.chiasse.bedwars.api.event.BugReportEvent;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Signalements de bugs : validation, persistance JSON, tri par les admins et
 * export des bugs acceptes dans un fichier texte lisible.
 *
 * Le fichier accepte est TOUJOURS regenere a partir de la liste des rapports
 * acceptes : aucune ligne ne peut etre dupliquee, et un rapport qui n'est plus
 * accepte disparait du fichier.
 */
public final class BugServiceImpl implements BugService {

    private static final Type REPORT_LIST = new TypeToken<List<BugReport>>() {
    }.getType();

    private final ChiasseBedWars plugin;
    private final Path directory;
    private final Path reportsFile;
    private final Path acceptedFile;
    private final Map<String, BugReport> reports = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSubmit = new ConcurrentHashMap<>();
    private final ExecutorService io;
    private final AtomicBoolean saveQueued = new AtomicBoolean();
    private volatile String lastError;

    public BugServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.directory = plugin.getDataFolder().toPath().resolve("bugs");
        this.reportsFile = directory.resolve("reports.json");
        this.acceptedFile = directory.resolve(plugin.config().string("bugs.accepted-file", "bugs-accepted.txt"));
        this.io = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ChiasseBW-Bugs");
            thread.setDaemon(true);
            return thread;
        });
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            lastError = "Impossible de creer le dossier bugs: " + exception.getMessage();
            plugin.getLogger().log(Level.WARNING, lastError, exception);
        }
        load();
    }

    // ------------------------------------------------------------------
    // Chargement / sauvegarde
    // ------------------------------------------------------------------

    private void load() {
        List<BugReport> loaded = JsonFile.read(reportsFile, REPORT_LIST, ArrayList::new);
        reports.clear();
        for (BugReport report : loaded) {
            if (report != null && report.id != null) {
                reports.put(report.id, report);
            }
        }
        plugin.getLogger().info("Bugs charges: " + reports.size());
        regenerateAcceptedFile();
    }

    private void persist() {
        if (!saveQueued.compareAndSet(false, true)) {
            return;
        }
        io.execute(() -> {
            saveQueued.set(false);
            try {
                JsonFile.write(reportsFile, sorted(false));
            } catch (Exception exception) {
                lastError = "Sauvegarde des bugs impossible: " + exception.getMessage();
                plugin.getLogger().log(Level.WARNING, lastError, exception);
            }
        });
    }

    private List<BugReport> sorted(boolean oldestFirst) {
        List<BugReport> list = new ArrayList<>(reports.values());
        Comparator<BugReport> byDate = Comparator.comparingLong(report -> report.createdAt);
        list.sort(oldestFirst ? byDate : byDate.reversed());
        return list;
    }

    /**
     * Regenere integralement le fichier texte des bugs acceptes (ecriture atomique).
     * Appele a chaque changement de statut et au demarrage.
     */
    public synchronized void regenerateAcceptedFile() {
        String content = renderAccepted();
        try {
            Files.createDirectories(acceptedFile.getParent());
            Path temp = acceptedFile.resolveSibling(acceptedFile.getFileName() + ".tmp");
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, acceptedFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailure) {
                Files.move(temp, acceptedFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            lastError = "Ecriture de " + acceptedFile.getFileName() + " impossible: " + exception.getMessage();
            plugin.getLogger().log(Level.WARNING, lastError, exception);
        }
    }

    private String renderAccepted() {
        List<BugReport> accepted = new ArrayList<>();
        for (BugReport report : reports.values()) {
            if (report.statusEnum() == BugReport.Status.ACCEPTED) {
                accepted.add(report);
            }
        }
        accepted.sort(Comparator.comparingLong(report -> report.createdAt));

        StringBuilder out = new StringBuilder(512 + accepted.size() * 256);
        out.append("# ChiasseBedWars - rapports de bugs acceptes\n");
        out.append("# Genere le ").append(TimeUtil.date(System.currentTimeMillis()))
                .append(" - ").append(accepted.size()).append(" rapport(s)\n");
        out.append("# Fichier regenere automatiquement a chaque tri. Ne pas editer a la main.\n\n");
        for (BugReport report : accepted) {
            out.append("=== #").append(report.id).append(" ===\n");
            out.append("Date      : ").append(TimeUtil.date(report.createdAt)).append('\n');
            out.append("Auteur    : ").append(report.authorName == null ? "inconnu" : report.authorName);
            if (report.author != null && !report.author.isBlank()) {
                out.append(" (").append(report.author).append(')');
            }
            out.append('\n');
            out.append("Statut    : ").append(report.statusEnum().display());
            if (report.handledBy != null && !report.handledBy.isBlank()) {
                out.append(" par ").append(report.handledBy);
            }
            out.append('\n');
            if (report.serverVersion != null && !report.serverVersion.isBlank()) {
                out.append("Serveur   : ").append(report.serverVersion).append('\n');
            }
            out.append("Message   :\n");
            for (String line : split(report.message)) {
                out.append("  ").append(line).append('\n');
            }
            if (report.context != null && !report.context.isBlank()) {
                out.append("Contexte  :\n");
                for (String line : split(report.context)) {
                    out.append("  ").append(line).append('\n');
                }
            }
            if (report.adminNote != null && !report.adminNote.isBlank()) {
                out.append("Note      : ").append(report.adminNote).append('\n');
            }
            out.append('\n');
        }
        return out.toString();
    }

    private static String[] split(String value) {
        if (value == null) {
            return new String[0];
        }
        return value.replace("\r", "").split("\n", -1);
    }

    // ------------------------------------------------------------------
    // API BugService
    // ------------------------------------------------------------------

    @Override
    public BugReport submit(UUID author, String authorName, String message, String context) {
        lastError = null;
        if (!plugin.config().module("bugreports")) {
            lastError = "Le module de signalement est desactive.";
            return null;
        }
        String clean = sanitize(message);
        int min = plugin.config().integer("bugs.min-length", 8);
        int max = plugin.config().integer("bugs.max-length", 900);
        if (clean.length() < min) {
            lastError = "Message trop court (minimum " + min + " caracteres).";
            return null;
        }
        if (clean.length() > max) {
            clean = clean.substring(0, max);
        }

        long cooldown = plugin.config().integer("bugs.cooldown-seconds", 45);
        Long previous = author == null ? null : lastSubmit.get(author);
        if (previous != null && cooldown > 0) {
            long waited = (System.currentTimeMillis() - previous) / 1000;
            if (waited < cooldown) {
                lastError = "Patiente encore " + (cooldown - waited) + "s avant un nouveau signalement.";
                return null;
            }
        }

        int maxOpen = plugin.config().integer("bugs.max-open-per-player", 5);
        if (author != null && maxOpen > 0) {
            int open = 0;
            for (BugReport report : reports.values()) {
                if (report.statusEnum() == BugReport.Status.OPEN && author.toString().equals(report.author)) {
                    open++;
                }
            }
            if (open >= maxOpen) {
                lastError = "Tu as deja " + open + " signalement(s) en attente.";
                return null;
            }
        }

        String id = UUID.randomUUID().toString().substring(0, 8);
        BugReport report = new BugReport(id, author, authorName, clean, sanitizeContext(context));
        report.serverVersion = Bukkit.getVersion();
        reports.put(id, report);
        if (author != null) {
            lastSubmit.put(author, System.currentTimeMillis());
        }
        persist();
        fire(report, null);
        plugin.getLogger().info("Nouveau bug #" + id + " de " + authorName + ": " + clean);
        return report;
    }

    @Override
    public List<BugReport> list(BugReport.Status filter) {
        List<BugReport> all = new ArrayList<>(reports.values());
        all.sort(Comparator.comparingLong((BugReport report) -> report.createdAt).reversed());
        if (filter == null) {
            return all;
        }
        List<BugReport> filtered = new ArrayList<>();
        for (BugReport report : all) {
            if (report.statusEnum() == filter) {
                filtered.add(report);
            }
        }
        return filtered;
    }

    @Override
    public BugReport byId(String id) {
        return id == null ? null : reports.get(id);
    }

    @Override
    public boolean setStatus(String id, BugReport.Status status, String adminName, String note) {
        lastError = null;
        BugReport report = byId(id);
        if (report == null) {
            lastError = "Rapport introuvable: " + id;
            return false;
        }
        if (status == null) {
            return false;
        }
        BugReport.Status previous = report.statusEnum();
        if (previous == status) {
            regenerateAcceptedFile();
            return true;
        }
        report.setStatus(status);
        report.handledBy = adminName;
        if (note != null && !note.isBlank()) {
            report.adminNote = sanitizeNote(note);
        }
        persist();
        regenerateAcceptedFile();
        fire(report, previous);
        plugin.getLogger().info("Bug #" + id + " " + previous + " -> " + status + " par " + adminName);

        Player author = report.authorId() == null ? null : Bukkit.getPlayer(report.authorId());
        if (author != null && author.isOnline()) {
            String key = switch (status) {
                case ACCEPTED -> "bugs.notify-accepted";
                case RESOLVED -> "bugs.notify-resolved";
                case REJECTED -> "bugs.notify-rejected";
                default -> "bugs.notify-open";
            };
            plugin.messages().send(author, key, "id", report.id);
        }
        return true;
    }

    @Override
    public void openPanel(Player viewer) {
        openPanel(viewer, null);
    }

    @Override
    public void openPanel(Player viewer, BugReport.Status filter) {
        if (viewer == null) {
            return;
        }
        new BugListMenu(this, plugin, filter, 0).open(viewer);
    }

    @Override
    public Path acceptedFile() {
        return acceptedFile;
    }

    @Override
    public int count(BugReport.Status status) {
        if (status == null) {
            return reports.size();
        }
        int count = 0;
        for (BugReport report : reports.values()) {
            if (report.statusEnum() == status) {
                count++;
            }
        }
        return count;
    }

    @Override
    public String lastError() {
        return lastError;
    }

    @Override
    public void shutdown() {
        io.execute(() -> {
            try {
                JsonFile.write(reportsFile, sorted(false));
            } catch (Exception exception) {
                plugin.getLogger().log(Level.WARNING, "Sauvegarde finale des bugs impossible", exception);
            }
        });
        io.shutdown();
        try {
            if (!io.awaitTermination(8, TimeUnit.SECONDS)) {
                io.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------
    // Maintenance
    // ------------------------------------------------------------------

    /** Supprime les rapports refuses plus vieux que la duree de conservation. */
    public int purgeOldRejected() {
        int days = plugin.config().integer("bugs.keep-rejected-days", 30);
        if (days <= 0) {
            return 0;
        }
        long threshold = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
        int removed = 0;
        for (BugReport report : new ArrayList<>(reports.values())) {
            if (report.statusEnum() == BugReport.Status.REJECTED
                    && Math.max(report.createdAt, report.updatedAt) < threshold) {
                reports.remove(report.id);
                removed++;
            }
        }
        if (removed > 0) {
            persist();
            regenerateAcceptedFile();
        }
        return removed;
    }

    /** Envoie un lien cliquable vers le fichier des bugs acceptes. */
    public void sendAcceptedFileLink(Player player) {
        if (player == null) {
            return;
        }
        String path = acceptedFile.toAbsolutePath().toString();
        String count = String.valueOf(count(BugReport.Status.ACCEPTED));
        player.sendMessage(Text.c("&7Fichier des bugs acceptes (&f" + count + "&7) :"));
        player.sendMessage(Text.c("&a&n" + path)
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.openFile(path))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(Text.c("&7Clique pour ouvrir le fichier"))));
    }

    // ------------------------------------------------------------------
    // Outils
    // ------------------------------------------------------------------

    private void fire(BugReport report, BugReport.Status previous) {
        try {
            Event event = new BugReportEvent(report, previous);
            Bukkit.getPluginManager().callEvent(event);
        } catch (Exception exception) {
            plugin.getLogger().log(Level.FINE, "Evenement de bug ignore", exception);
        }
    }

    /** Retire les codes couleur, les caracteres de controle et limite les lignes. */
    private static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        String plain = ChatColor.stripColor(Text.color(input.replace('\r', ' ')));
        plain = plain.replaceAll("[\\p{Cntrl}&&[^\\n]]", "");
        String[] lines = plain.split("\n");
        StringBuilder sb = new StringBuilder();
        int kept = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (kept >= 6) {
                break;
            }
            if (kept > 0) {
                sb.append('\n');
            }
            sb.append(trimmed);
            kept++;
        }
        String result = sb.toString().trim();
        return result.length() > 900 ? result.substring(0, 900) : result;
    }

    private static String sanitizeContext(String context) {
        if (context == null || context.isBlank()) {
            return "";
        }
        String plain = ChatColor.stripColor(Text.color(context.replace("\r", " ")));
        String[] lines = plain.split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length && i < 8; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(line.length() > 300 ? line.substring(0, 300) : line);
        }
        return sb.toString();
    }

    private static String sanitizeNote(String note) {
        String plain = ChatColor.stripColor(Text.color(note.replace('\r', ' '))).trim();
        return plain.length() > 300 ? plain.substring(0, 300) : plain;
    }

    /** Tri rapide pour les menus : nouveaux d'abord. */
    public List<BugReport> displayList(BugReport.Status filter) {
        return list(filter);
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public String pathSummary() {
        return directory.toAbsolutePath().toString();
    }

    public String statusSummary() {
        return String.format(Locale.ROOT, "%d nouveau(x), %d accepte(s), %d refuse(s)",
                count(BugReport.Status.OPEN), count(BugReport.Status.ACCEPTED), count(BugReport.Status.REJECTED));
    }
}
