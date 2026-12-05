package fr.chiasse.bedwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Suivi des menus ouverts et navigation arrière.
 */
public final class MenuManager {

    private final ChiasseBedWars plugin;
    private final Map<UUID, Menu> open = new HashMap<>();
    private final Map<UUID, Deque<Function<Player, Menu>>> history = new HashMap<>();

    public MenuManager(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void track(Player player, Menu menu) {
        open.put(player.getUniqueId(), menu);
    }

    public Menu current(Player player) {
        return open.get(player.getUniqueId());
    }

    public void forget(Player player) {
        open.remove(player.getUniqueId());
    }

    public void open(Player player, Menu menu) {
        open(player, menu, true);
    }

    /** Ouvre un menu en mémorisant le précédent pour la navigation retour. */
    public void open(Player player, Menu menu, boolean remember) {
        Menu previous = open.get(player.getUniqueId());
        if (remember && previous != null && previous != menu) {
            history.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>())
                    .push(view -> previous);
        }
        menu.open(player);
    }

    public void back(Player player) {
        Deque<Function<Player, Menu>> stack = history.get(player.getUniqueId());
        if (stack == null || stack.isEmpty()) {
            player.closeInventory();
            return;
        }
        Function<Player, Menu> factory = stack.pop();
        Menu menu = factory.apply(player);
        if (menu != null) {
            open.put(player.getUniqueId(), menu);
            menu.open(player);
        }
    }

    public void clear(Player player) {
        history.remove(player.getUniqueId());
        open.remove(player.getUniqueId());
    }
}
