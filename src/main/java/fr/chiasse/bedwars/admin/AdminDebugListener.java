package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.event.BedBreakEvent;
import fr.chiasse.bedwars.api.event.GameEndEvent;
import fr.chiasse.bedwars.api.event.GameStartEvent;
import fr.chiasse.bedwars.api.event.PlayerKillEvent;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Diffuse les evenements importants aux admins lorsque le mode debug est actif.
 */
public final class AdminDebugListener implements Listener {

    private final AdminServiceImpl service;

    public AdminDebugListener(AdminServiceImpl service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGameStart(GameStartEvent event) {
        if (event.game() == null) {
            return;
        }
        broadcast("&aPartie demarree &8| &f" + event.game().arenaName()
                + " &7(" + event.game().mode().display() + ", " + event.game().theme().display() + ")");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGameEnd(GameEndEvent event) {
        if (event.summary() == null) {
            return;
        }
        broadcast("&cPartie terminee &8| &f" + event.summary().arena
                + " &7- gagnant: &e" + (event.summary().winnerTeam == null ? "aucun" : event.summary().winnerTeam)
                + " &7(" + event.summary().durationSeconds() + "s)");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBedBreak(BedBreakEvent event) {
        if (event.game() == null) {
            return;
        }
        broadcast("&6Lit detruit &8| &f" + name(event.breaker())
                + " &7-> equipe " + event.victimTeam().colored());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(PlayerKillEvent event) {
        if (event.game() == null) {
            return;
        }
        broadcast("&4Elimination &8| &f" + name(event.killer()) + " &7-> &f" + name(event.victim())
                + (event.finalKill() ? " &c(finale)" : ""));
    }

    private void broadcast(String message) {
        if (!service.debug()) {
            return;
        }
        String line = Text.color("&8[&cdebug&8] &7" + message);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("chiasse.bedwars.admin")) {
                player.sendMessage(line);
            }
        }
    }

    private static String name(java.util.UUID uuid) {
        if (uuid == null) {
            return "environnement";
        }
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return online.getName();
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        return offline.getName() == null ? uuid.toString().substring(0, 8) : offline.getName();
    }
}
