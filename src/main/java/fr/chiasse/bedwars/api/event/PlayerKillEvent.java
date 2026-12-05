package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.api.GameHandle;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Publié à chaque élimination dans une partie.
 */
public class PlayerKillEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final GameHandle game;
    private final UUID killer;
    private final UUID victim;
    private final boolean finalKill;

    public PlayerKillEvent(GameHandle game, UUID killer, UUID victim, boolean finalKill) {
        this.game = game;
        this.killer = killer;
        this.victim = victim;
        this.finalKill = finalKill;
    }

    public GameHandle game() {
        return game;
    }

    public UUID killer() {
        return killer;
    }

    public UUID victim() {
        return victim;
    }

    public boolean finalKill() {
        return finalKill;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
