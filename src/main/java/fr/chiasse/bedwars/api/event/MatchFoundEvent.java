package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameVariant;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.List;
import java.util.UUID;

/**
 * Publié lorsqu'une partie est trouvée pour un groupe de joueurs.
 */
public class MatchFoundEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final List<UUID> players;
    private final GameModeType mode;
    private final GameVariant variant;

    public MatchFoundEvent(List<UUID> players, GameModeType mode, GameVariant variant) {
        this.players = players;
        this.mode = mode;
        this.variant = variant;
    }

    public List<UUID> players() {
        return players;
    }

    public GameModeType mode() {
        return mode;
    }

    public GameVariant variant() {
        return variant;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
