package fr.chiasse.bedwars.blocksumo;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Salle d'attente BlockSumo.
 *
 * Rejoindre le mode place directement le joueur sur son ile, avec les
 * autres. La session gere le compte a rebours (80 s a 2 joueurs, -10 s par
 * joueur supplementaire).
 */
public final class BlockSumoQueue {

    private final BlockSumoModule module;

    public BlockSumoQueue(BlockSumoModule module) {
        this.module = module;
    }

    private String text(Player player, String key, Object... placeholders) {
        return module.plugin().messages().get(module.plugin().messages().languageOf(player),
                key, placeholders);
    }

    private void send(Player player, String key, Object... placeholders) {
        if (player != null) {
            player.sendMessage(fr.chiasse.bedwars.util.Text.c(text(player, key, placeholders)));
        }
    }

    public boolean join(Player player) {
        if (player == null || !module.available()) {
            return false;
        }
        if (module.sessions().byPlayer(player.getUniqueId()) != null) {
            send(player, "bsumo.queue.already-game");
            return false;
        }
        BlockSumoSession session = module.sessions().joinWaiting(player);
        if (session == null) {
            send(player, "bsumo.waiting.busy");
            return false;
        }
        return true;
    }

    public void leave(UUID uuid, boolean message) {
        if (uuid == null) {
            return;
        }
        BlockSumoSession session = module.sessions().byPlayer(uuid);
        if (session == null) {
            return;
        }
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && message) {
            send(player, "bsumo.queue.left");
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
        BlockSumoSession session = module.sessions() == null ? null
                : module.sessions().byPlayer(uuid);
        return session != null && session.state() == BlockSumoSession.State.LOBBY;
    }

    public int total() {
        return module.sessions() == null ? 0 : module.sessions().waitingCount();
    }

    public void shutdown() {
    }
}
