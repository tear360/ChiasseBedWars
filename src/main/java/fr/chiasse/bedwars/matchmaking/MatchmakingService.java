package fr.chiasse.bedwars.matchmaking;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.model.GameVariant;

import java.util.List;
import java.util.UUID;

/**
 * Choisit l'algorithme approprie selon la variante de partie.
 */
public final class MatchmakingService {

    private final ChiasseBedWars plugin;
    private final ClassicMatchmaker classic = new ClassicMatchmaker();
    private final RatedMatchmaker rated = new RatedMatchmaker();

    public MatchmakingService(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public List<UUID> select(GameVariant variant, List<Candidate> candidates, int minPlayers, int maxPlayers) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        if (variant == GameVariant.RATED) {
            int start = plugin.config().integer("matchmaking.rated.window-start", 80);
            int max = plugin.config().integer("matchmaking.rated.window-max", 600);
            double grow = plugin.config().decimal("matchmaking.rated.window-grow-per-second", 15);
            return rated.select(candidates, minPlayers, maxPlayers, start, max, grow);
        }
        return classic.select(candidates, minPlayers, maxPlayers);
    }

    /** Fenetre actuelle pour l'affichage (secondes d'attente). */
    public int currentWindow(long waitSeconds) {
        int start = plugin.config().integer("matchmaking.rated.window-start", 80);
        int max = plugin.config().integer("matchmaking.rated.window-max", 600);
        double grow = plugin.config().decimal("matchmaking.rated.window-grow-per-second", 15);
        return (int) Math.min(max, start + waitSeconds * grow);
    }
}
