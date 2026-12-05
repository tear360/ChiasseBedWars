package fr.chiasse.bedwars.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Métadonnées indexées d'un replay.
 */
public class ReplayMeta {

    public String id;
    public String gameId;
    public String arena;
    public String theme;
    public String mode;
    public String variant;
    public String winnerTeam;
    public long startedAt;
    public long endedAt;
    public int formatVersion = 1;
    public long sizeBytes;
    public int eventCount;
    public int playerCount;
    public List<String> playerNames = new ArrayList<>();
    public List<String> playerIds = new ArrayList<>();
    public List<String> winners = new ArrayList<>();
    public boolean wonByOwner;
    public boolean corrupted;

    public ReplayMeta() {
    }

    public long durationSeconds() {
        return Math.max(0, (endedAt - startedAt) / 1000);
    }

    public boolean involves(UUID player) {
        return player != null && playerIds.contains(player.toString());
    }

    public ThemeId themeId() {
        return ThemeId.parse(theme);
    }
}
