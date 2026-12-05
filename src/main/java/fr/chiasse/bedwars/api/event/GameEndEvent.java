package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.model.GameSummary;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Publié à la fin d'une partie, avant l'application des statistiques.
 */
public class GameEndEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final GameHandle game;
    private final GameSummary summary;

    public GameEndEvent(GameHandle game, GameSummary summary) {
        this.game = game;
        this.summary = summary;
    }

    public GameHandle game() {
        return game;
    }

    public GameSummary summary() {
        return summary;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
