package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.api.GameHandle;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Publié quand une partie passe en phase de jeu.
 */
public class GameStartEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final GameHandle game;

    public GameStartEvent(GameHandle game) {
        this.game = game;
    }

    public GameHandle game() {
        return game;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
