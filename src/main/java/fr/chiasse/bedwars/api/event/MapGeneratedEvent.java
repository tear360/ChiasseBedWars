package fr.chiasse.bedwars.api.event;

import fr.chiasse.bedwars.model.Arena;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Publié après une génération de map (validée ou non).
 */
public class MapGeneratedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Arena arena;
    private final long durationMs;
    private final boolean valid;

    public MapGeneratedEvent(Arena arena, long durationMs, boolean valid) {
        this.arena = arena;
        this.durationMs = durationMs;
        this.valid = valid;
    }

    public Arena arena() {
        return arena;
    }

    public long durationMs() {
        return durationMs;
    }

    public boolean valid() {
        return valid;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
