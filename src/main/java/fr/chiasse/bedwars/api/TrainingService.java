package fr.chiasse.bedwars.api;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mode entraînement, indépendant du matchmaking classique.
 */
public interface TrainingService {

    void openMenu(Player viewer);

    boolean inTraining(UUID player);

    void leave(UUID player);

    void startSession(Player player, String course);

    void record(Player player, String course, long millis);

    Map<String, Long> records(UUID player);

    List<Map.Entry<String, Long>> leaderboard(String course, int limit);

    void shutdown();
}
