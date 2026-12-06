package fr.chiasse.bedwars.gamemode;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Registre des modes de jeu. Les modules s'enregistrent au demarrage ; le
 * lobby et les commandes passent par ce registre plutot que par des classes
 * concretes.
 */
public final class GameModeManager {

    private final ChiasseBedWars plugin;
    private final Map<String, GameMode> modes = new LinkedHashMap<>();

    public GameModeManager(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void register(GameMode mode) {
        if (mode == null || mode.id() == null) {
            return;
        }
        modes.put(mode.id().toLowerCase(Locale.ROOT), mode);
        plugin.getLogger().info("Mode de jeu enregistre: " + mode.id());
    }

    public void unregister(String id) {
        if (id != null) {
            modes.remove(id.toLowerCase(Locale.ROOT));
        }
    }

    public Optional<GameMode> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(modes.get(id.toLowerCase(Locale.ROOT)));
    }

    public Collection<GameMode> modes() {
        return modes.values();
    }

    public void openSelector(Player player) {
        if (player == null) {
            return;
        }
        if (new GameModeDialog(plugin).open(player)) {
            return;
        }
        try {
            new GameModeMenu(plugin).open(player);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.WARNING, "Selecteur de modes indisponible", throwable);
        }
    }

    public void shutdown() {
        modes.clear();
    }
}
