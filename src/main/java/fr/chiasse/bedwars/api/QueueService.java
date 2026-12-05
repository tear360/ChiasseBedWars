package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Files d'attente et matchmaking.
 */
public interface QueueService {

    void join(Player player, GameModeType mode, GameVariant variant, GameSettings settings);

    void leave(Player player);

    void leave(UUID player);

    boolean inQueue(UUID player);

    int size(GameModeType mode, GameVariant variant);

    int totalWaiting();

    Collection<UUID> waiting(UUID player);

    Map<GameModeType, Integer> counts();

    long waitSeconds(UUID player);

    void openMenu(Player player);

    void shutdown();
}
