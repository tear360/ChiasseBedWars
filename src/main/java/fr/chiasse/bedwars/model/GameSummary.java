package fr.chiasse.bedwars.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Bilan complet d'une partie, partagé entre fin de partie, statistiques et replays.
 */
public class GameSummary {

    public String gameId;
    public String arena;
    public String theme;
    public String mode;
    public String variant;
    public String winnerTeam;
    public String endReason = "elimination";
    public long startedAt;
    public long endedAt;
    public boolean ranked;
    public int season;
    public List<PlayerResult> players = new ArrayList<>();

    public GameSummary() {
    }

    public long durationSeconds() {
        return Math.max(0, (endedAt - startedAt) / 1000);
    }

    public List<PlayerResult> winners() {
        List<PlayerResult> result = new ArrayList<>();
        for (PlayerResult player : players) {
            if (player.winner) {
                result.add(player);
            }
        }
        return result;
    }

    public PlayerResult result(UUID uuid) {
        for (PlayerResult player : players) {
            if (player.uuid != null && player.uuid.equals(uuid)) {
                return player;
            }
        }
        return null;
    }

    public PlayerResult bestBy(java.util.function.ToIntFunction<PlayerResult> metric) {
        PlayerResult best = null;
        int bestValue = Integer.MIN_VALUE;
        for (PlayerResult player : players) {
            int value = metric.applyAsInt(player);
            if (best == null || value > bestValue) {
                best = player;
                bestValue = value;
            }
        }
        return best;
    }

    public ThemeId themeId() {
        return ThemeId.parse(theme);
    }

    public GameModeType gameMode() {
        return GameModeType.parse(mode);
    }

    public GameVariant gameVariant() {
        return GameVariant.parse(variant);
    }
}
