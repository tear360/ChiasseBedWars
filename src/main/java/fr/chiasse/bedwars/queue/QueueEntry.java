package fr.chiasse.bedwars.queue;

import java.util.UUID;

/**
 * Un joueur en file d'attente.
 */
public final class QueueEntry {

    private final UUID player;
    private final String partyId;
    private final long joinedAt;
    private final int rating;

    public QueueEntry(UUID player, String partyId, int rating) {
        this.player = player;
        this.partyId = partyId;
        this.rating = rating;
        this.joinedAt = System.currentTimeMillis();
    }

    public UUID player() {
        return player;
    }

    public String partyId() {
        return partyId;
    }

    public long joinedAt() {
        return joinedAt;
    }

    public int rating() {
        return rating;
    }

    public long waitSeconds() {
        return Math.max(0, (System.currentTimeMillis() - joinedAt) / 1000);
    }
}
