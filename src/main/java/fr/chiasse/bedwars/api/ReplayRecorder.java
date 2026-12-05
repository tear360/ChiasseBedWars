package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.GameSummary;
import org.bukkit.Location;

import java.util.Map;
import java.util.UUID;

/**
 * Enregistreur d'évènements pour une partie. Les appels sont volontairement
 * peu couteux : tout le travail lourd est fait à la fin, hors du thread principal.
 */
public interface ReplayRecorder {

    String gameId();

    boolean active();

    /** Evenement nomme, sérialisé plus tard. */
    void log(String type, Map<String, Object> data);

    /** Position d'un joueur (appelée à intervalle de snapshot). */
    void position(UUID player, Location location);

    /** Changement d'état simple (vie, inventaire, équipe...). */
    void snapshot(UUID player, String type, Map<String, Object> data);

    void finish(GameSummary summary);

    void abort(String reason);

    long sizeEstimate();
}
