package fr.chiasse.bedwars.matchmaking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Matchmaking classique : regroupe les joueurs en respectant les parties,
 * remplit les equipes sans depasser la taille maximale.
 */
public final class ClassicMatchmaker {

    public List<UUID> select(List<Candidate> candidates, int minPlayers, int maxPlayers) {
        Map<String, List<Candidate>> groups = new LinkedHashMap<>();
        int solo = 0;
        for (Candidate candidate : candidates) {
            String key = candidate.partyId() == null ? "solo-" + (solo++) : "party-" + candidate.partyId();
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(candidate);
        }
        List<List<Candidate>> ordered = new ArrayList<>(groups.values());
        ordered.sort(Comparator.comparingInt((List<Candidate> list) -> list.size()).reversed());

        List<UUID> selected = new ArrayList<>();
        for (List<Candidate> group : ordered) {
            if (selected.size() + group.size() > maxPlayers) {
                continue;
            }
            for (Candidate candidate : group) {
                selected.add(candidate.player());
            }
            if (selected.size() >= maxPlayers) {
                break;
            }
        }
        if (selected.size() < minPlayers) {
            return List.of();
        }
        return selected;
    }
}
