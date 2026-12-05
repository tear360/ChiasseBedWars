package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.GameSummary;

import java.util.Collection;
import java.util.UUID;

/**
 * Cinématique de fin de partie : écran de victoire, podium, récompenses.
 */
public interface VictoryService {

    /** Lance la présentation pour tous les participants de la partie. */
    void present(GameSummary summary, Collection<UUID> participants);

    void abort(String gameId);

    boolean presenting(UUID player);

    void shutdown();
}
