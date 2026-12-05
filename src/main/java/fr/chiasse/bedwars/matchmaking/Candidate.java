package fr.chiasse.bedwars.matchmaking;

import java.util.UUID;

/**
 * Candidat au matchmaking, sans dependance vers le module de queue.
 */
public record Candidate(UUID player, String partyId, int rating, long joinedAt) {

    public long waitSeconds() {
        return Math.max(0, (System.currentTimeMillis() - joinedAt) / 1000);
    }
}
