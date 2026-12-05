package fr.chiasse.bedwars.gamemode;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.queue.QueueMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Adaptateur BedWars du registre multi-jeux. Il ne fait que deleguer aux
 * services existants : le comportement de BedWars reste inchange.
 */
public final class BedWarsGameMode implements GameMode {

    private final ChiasseBedWars plugin;

    public BedWarsGameMode(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "bedwars";
    }

    @Override
    public String display() {
        return "BedWars";
    }

    @Override
    public String description() {
        return "Detruis les lits, protege le tien et sois la derniere equipe debout.";
    }

    @Override
    public Material icon() {
        return Material.RED_BED;
    }

    @Override
    public boolean available() {
        return plugin.modules().isStarted("queues");
    }

    @Override
    public void openMenu(Player player) {
        new QueueMenu(plugin).open(player);
    }

    @Override
    public void quickJoin(Player player) {
        new QueueMenu(plugin).open(player);
    }

    @Override
    public void leave(Player player) {
        plugin.core().queues().leave(player.getUniqueId());
    }

    @Override
    public int playing() {
        int total = 0;
        for (fr.chiasse.bedwars.api.GameHandle handle : plugin.core().games().active()) {
            total += handle.playerCount();
        }
        return total;
    }

    @Override
    public int waiting() {
        return plugin.core().queues().totalWaiting();
    }
}
