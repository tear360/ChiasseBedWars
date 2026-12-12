package fr.chiasse.bedwars.anticheat;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Location;

/**
 * Etat anti-triche d'un joueur : position sure, compteurs de mouvement et
 * violations. Reinitialise a la deconnexion.
 */
public final class PlayerData {

    final UUID id;
    Location lastSafe;
    int tick = -1;

    int airTicks;
    int riseTicks;
    int noFallTicks;
    int hoverTicks;
    double sweepY = Double.NaN;
    double speedBalance;

    final long[] moveTimes = new long[64];
    int moveCursor;

    final Map<CheatType, Integer> violations = new EnumMap<>(CheatType.class);
    final Map<CheatType, Long> lastAlert = new EnumMap<>(CheatType.class);
    int total;
    long lastViolation;
    long graceUntil;
    long lastSetback;
    long lastTimerFlag;
    long lastTimerDebug;
    long lastClickFlag;

    final ArrayDeque<Long> attacks = new ArrayDeque<>();
    final ArrayDeque<Long> places = new ArrayDeque<>();
    final ArrayDeque<Long> breaks = new ArrayDeque<>();

    PlayerData(UUID id) {
        this.id = id;
    }

    void resetMotion() {
        tick = -1;
        airTicks = 0;
        riseTicks = 0;
        noFallTicks = 0;
        hoverTicks = 0;
        sweepY = Double.NaN;
        speedBalance = 0;
    }

    /** Vide les compteurs quand le joueur est sain depuis assez longtemps. */
    boolean expired(long now, long resetMillis) {
        return lastViolation > 0 && now - lastViolation > resetMillis;
    }

    void resetViolations() {
        violations.clear();
        total = 0;
    }

    int violation(CheatType type) {
        return violations.getOrDefault(type, 0);
    }

    /** Compte les evenements des {@code window} dernieres millisecondes. */
    static int count(ArrayDeque<Long> times, long now, long window) {
        while (!times.isEmpty() && now - times.peekFirst() > window) {
            times.pollFirst();
        }
        return times.size();
    }

    Set<CheatType> flaggedTypes() {
        return violations.keySet();
    }
}
