package fr.chiasse.bedwars.api.event;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;

/**
 * Petit utilitaire de publication d'évènements.
 */
public final class BwEvents {

    private BwEvents() {
    }

    public static <T extends Event> T call(T event) {
        Bukkit.getPluginManager().callEvent(event);
        return event;
    }
}
