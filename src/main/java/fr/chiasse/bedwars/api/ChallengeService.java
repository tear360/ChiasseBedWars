package fr.chiasse.bedwars.api;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Défis quotidiens/hebdomadaires et succès.
 */
public interface ChallengeService {

    void progress(UUID player, String challengeKey, int amount);

    void openMenu(Player viewer);

    List<String> activeDaily(UUID player);

    List<String> activeWeekly(UUID player);

    void checkRotation();

    void saveAll();
}
