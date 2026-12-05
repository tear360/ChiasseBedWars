package fr.chiasse.bedwars.queue;

import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * File d'attente d'un couple (mode, variante), avec compte a rebours.
 */
public final class GameQueue {

    private final GameModeType mode;
    private final GameVariant variant;
    private final Map<UUID, QueueEntry> entries = new LinkedHashMap<>();
    private long countdownEndsAt;
    private int lastAnnouncedSecond = -1;
    private GameSettings settings;

    public GameQueue(GameModeType mode, GameVariant variant) {
        this.mode = mode;
        this.variant = variant;
    }

    public GameModeType mode() {
        return mode;
    }

    public GameVariant variant() {
        return variant;
    }

    public String key() {
        return mode.name() + ":" + variant.name();
    }

    public GameSettings settings() {
        return settings;
    }

    public void settings(GameSettings settings) {
        this.settings = settings;
    }

    public void add(QueueEntry entry) {
        entries.put(entry.player(), entry);
    }

    public boolean remove(UUID player) {
        return entries.remove(player) != null;
    }

    public boolean contains(UUID player) {
        return entries.containsKey(player);
    }

    public int size() {
        return entries.size();
    }

    public List<QueueEntry> entries() {
        return new ArrayList<>(entries.values());
    }

    public List<UUID> players() {
        return new ArrayList<>(entries.keySet());
    }

    public long oldestJoin() {
        long oldest = System.currentTimeMillis();
        for (QueueEntry entry : entries.values()) {
            oldest = Math.min(oldest, entry.joinedAt());
        }
        return oldest;
    }

    public long longestWaitSeconds() {
        long seconds = 0;
        for (QueueEntry entry : entries.values()) {
            seconds = Math.max(seconds, entry.waitSeconds());
        }
        return seconds;
    }

    public long countdownEndsAt() {
        return countdownEndsAt;
    }

    public boolean countingDown() {
        return countdownEndsAt > 0;
    }

    public long countdownSecondsLeft() {
        if (countdownEndsAt <= 0) {
            return 0;
        }
        return Math.max(0, (countdownEndsAt - System.currentTimeMillis() + 999) / 1000);
    }

    public void startCountdown(long durationMs) {
        this.countdownEndsAt = System.currentTimeMillis() + Math.max(1000, durationMs);
        this.lastAnnouncedSecond = -1;
    }

    public void resetCountdown() {
        this.countdownEndsAt = 0;
        this.lastAnnouncedSecond = -1;
    }

    public int lastAnnouncedSecond() {
        return lastAnnouncedSecond;
    }

    public void lastAnnouncedSecond(int second) {
        this.lastAnnouncedSecond = second;
    }

    public boolean countdownExpired() {
        return countdownEndsAt > 0 && System.currentTimeMillis() >= countdownEndsAt;
    }
}
