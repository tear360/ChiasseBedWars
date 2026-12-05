package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Création, recherche et arrêt des parties.
 */
public interface GameService {

    GameHandle create(Arena arena, GameModeType mode, GameVariant variant, GameSettings settings, Collection<UUID> players);

    Optional<GameHandle> byPlayer(UUID player);

    Optional<GameHandle> byId(String id);

    Collection<GameHandle> active();

    Collection<GameHandle> all();

    /** Rejoint une partie existante (ou la file d'attente de celle-ci). */
    boolean join(UUID player, GameHandle game);

    void leave(UUID player);

    void stop(GameHandle game, String reason);

    void stopAll(String reason);

    int count();

    void shutdown();
}
