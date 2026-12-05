package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.model.TeamColor;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Publié lorsqu'un lit est détruit.
 */
public class BedBreakEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final GameHandle game;
    private final UUID breaker;
    private final TeamColor victimTeam;

    public BedBreakEvent(GameHandle game, UUID breaker, TeamColor victimTeam) {
        this.game = game;
        this.breaker = breaker;
        this.victimTeam = victimTeam;
    }

    public GameHandle game() {
        return game;
    }

    public UUID breaker() {
        return breaker;
    }

    public TeamColor victimTeam() {
        return victimTeam;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
