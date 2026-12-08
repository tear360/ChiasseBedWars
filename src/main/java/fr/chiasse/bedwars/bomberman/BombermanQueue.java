package fr.chiasse.bedwars.bomberman;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Salle d'attente Bomberman.
 *
 * Il n'y a plus de file separee : rejoindre le mode place directement le
 * joueur dans sa cellule, avec les autres. La session gere le compte a
 * rebours (80 s a 2 joueurs, -10 s par joueur supplementaire).
 */
public final class BombermanQueue {

    private final BombermanModule module;

    public BombermanQueue(BombermanModule module) {
        this.module = module;
    }

    private Component text(Player player, String key, Object... placeholders) {
        return fr.chiasse.bedwars.util.Text.c(module.plugin().messages().get(
                module.plugin().messages().languageOf(player), key, placeholders));
    }

    private void send(Player player, String key, Object... placeholders) {
        if (player != null) {
            player.sendMessage(text(player, key, placeholders));
        }
    }

    public boolean join(Player player) {
        if (player == null || !module.available()) {
            return false;
        }
        if (module.sessions().byPlayer(player.getUniqueId()) != null) {
            send(player, "bmb.queue.already-game");
            return false;
        }
        BombermanSession session = module.sessions().joinWaiting(player);
        if (session == null) {
            send(player, "bmb.waiting.busy");
            return false;
        }
        return true;
    }

    public void leave(UUID uuid, boolean message) {
        if (uuid == null) {
            return;
        }
        BombermanSession session = module.sessions().byPlayer(uuid);
        if (session == null) {
            return;
        }
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && message) {
            send(player, "bmb.leave");
        }
        session.removePlayer(uuid, false);
    }

    /** La salle d'attente vit dans la session : rien a faire chaque seconde. */
    public void tick() {
    }

    public boolean startNow() {
        return module.forceStart(null);
    }

    public boolean inQueue(UUID uuid) {
        BombermanSession session = module.sessions() == null ? null
                : module.sessions().byPlayer(uuid);
        return session != null && session.state() == BombermanSession.State.LOBBY;
    }

    public int total() {
        return module.sessions() == null ? 0 : module.sessions().waitingCount();
    }

    public void shutdown() {
    }
}
