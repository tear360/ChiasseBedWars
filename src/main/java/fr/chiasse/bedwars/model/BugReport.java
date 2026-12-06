package fr.chiasse.bedwars.model;

import java.util.UUID;

/**
 * Rapport de bug envoyé par un joueur via /bugreport.
 */
public class BugReport {

    public enum Status {
        OPEN("Nouveau", "&e"),
        ACCEPTED("Accepté", "&a"),
        RESOLVED("Résolu", "&b"),
        REJECTED("Refusé", "&c");

        private final String display;
        private final String color;

        Status(String display, String color) {
            this.display = display;
            this.color = color;
        }

        public String display() {
            return display;
        }

        public String colored() {
            return color + display;
        }
    }

    public String id;
    public String author;
    public String authorName;
    public String message;
    public String context;
    public long createdAt = System.currentTimeMillis();
    public long updatedAt;
    public String status = Status.OPEN.name();
    public String handledBy;
    public String adminNote = "";
    public String serverVersion = "";

    public BugReport() {
    }

    public BugReport(String id, UUID author, String authorName, String message, String context) {
        this.id = id;
        this.author = author == null ? null : author.toString();
        this.authorName = authorName;
        this.message = message;
        this.context = context;
    }

    public Status statusEnum() {
        try {
            return Status.valueOf(status);
        } catch (IllegalArgumentException exception) {
            return Status.OPEN;
        }
    }

    public void setStatus(Status newStatus) {
        this.status = newStatus.name();
        this.updatedAt = System.currentTimeMillis();
    }

    public UUID authorId() {
        try {
            return author == null ? null : UUID.fromString(author);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
