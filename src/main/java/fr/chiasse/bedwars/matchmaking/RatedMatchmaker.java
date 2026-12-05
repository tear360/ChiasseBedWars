package fr.chiasse.bedwars.matchmaking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Matchmaking classe : fenetre de MMR qui s'elargit progressivement avec
 * le temps d'attente, et selection du groupe le plus equilibre.
 */
public final class RatedMatchmaker {

    public List<UUID> select(List<Candidate> candidates, int minPlayers, int maxPlayers,
                             int windowStart, int windowMax, double growPerSecond) {
        if (candidates.size() < minPlayers) {
            return List.of();
        }
        List<Candidate> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparingInt(Candidate::rating));

        long waited = 0;
        for (Candidate candidate : sorted) {
            waited = Math.max(waited, candidate.waitSeconds());
        }
        int window = (int) Math.min(windowMax, windowStart + waited * growPerSecond);

        List<Candidate> best = List.of();
        int bestSpread = Integer.MAX_VALUE;
        for (int start = 0; start < sorted.size(); start++) {
            int baseRating = sorted.get(start).rating();
            List<Candidate> slice = new ArrayList<>();
            for (int index = start; index < sorted.size(); index++) {
                Candidate candidate = sorted.get(index);
                if (candidate.rating() - baseRating > window) {
                    break;
                }
                slice.add(candidate);
                if (slice.size() > maxPlayers) {
                    break;
                }
            }
            if (slice.size() < minPlayers) {
                continue;
            }
            if (!partySafe(slice)) {
                continue;
            }
            int spread = slice.get(slice.size() - 1).rating() - slice.get(0).rating();
            int size = Math.min(slice.size(), maxPlayers);
            if (size > best.size() || (size == best.size() && spread < bestSpread)) {
                best = new ArrayList<>(slice.subList(0, size));
                bestSpread = spread;
            }
        }
        if (best.isEmpty()) {
            return List.of();
        }
        List<UUID> players = new ArrayList<>();
        for (Candidate candidate : best) {
            players.add(candidate.player());
        }
        return players;
    }

    /** Refuse une selection composee d'une seule et meme party (partie truquee). */
    private boolean partySafe(List<Candidate> slice) {
        Set<String> parties = new HashSet<>();
        for (Candidate candidate : slice) {
            parties.add(candidate.partyId() == null ? "solo-" + candidate.player() : candidate.partyId());
        }
        return parties.size() >= 2;
    }
}
