package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.ReplayMeta;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Enregistrement, indexation et lecture des replays.
 */
public interface ReplayService {

    boolean enabled();

    ReplayRecorder start(String gameId, Map<String, Object> metadata);

    void finish(ReplayRecorder recorder, GameSummary summary);

    List<ReplayMeta> listFor(UUID player, String filter, int limit);

    List<ReplayMeta> recent(int limit);

    void openMenu(Player viewer);

    boolean play(Player viewer, String replayId);

    void stop(Player viewer);

    boolean playing(UUID viewer);

    void setFavorite(UUID player, String replayId, boolean favorite);

    boolean delete(UUID owner, String replayId);

    void purgeExpired();

    void shutdown();
}
