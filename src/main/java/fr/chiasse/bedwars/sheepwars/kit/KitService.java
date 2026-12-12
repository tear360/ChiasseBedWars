package fr.chiasse.bedwars.sheepwars.kit;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Choix de kit par joueur. Le kit s'applique a chaque entree en partie.
 */
public final class KitService {

    private final ChiasseBedWars plugin;
    private final Map<UUID, SheepKit> choices = new ConcurrentHashMap<>();

    public KitService(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public SheepKit kitOf(UUID uuid) {
        return choices.getOrDefault(uuid, SheepKit.ARCHER);
    }

    public void choose(Player player, SheepKit kit) {
        if (player == null || kit == null) {
            return;
        }
        choices.put(player.getUniqueId(), kit);
    }

    public void forget(UUID uuid) {
        if (uuid != null) {
            choices.remove(uuid);
        }
    }

    public int level() {
        return Math.max(1, Math.min(5, plugin.config().integer("sheepwars.kit-level", 1)));
    }

    /** Applique le kit choisi au joueur qui entre en partie. */
    public void apply(Player player, SheepDefinition sheep) {
        if (player == null) {
            return;
        }
        kitOf(player.getUniqueId()).apply(plugin, player, level(), sheep);
    }
}
