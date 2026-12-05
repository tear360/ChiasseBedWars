package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.KillEffectType;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Menu et application des cosmetiques.
 */
public interface CosmeticsService {

    void openMenu(Player viewer);

    KillEffectType killEffect(UUID player);

    void playVictoryAnimation(Player player, GameSummary summary);

    boolean unlocked(UUID player, String cosmeticId);

    boolean unlock(UUID player, String cosmeticId);
}
