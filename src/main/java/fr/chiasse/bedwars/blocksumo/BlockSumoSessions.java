package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Registre des parties BlockSumo (une arene, donc une partie a la fois).
 */
public final class BlockSumoSessions {

    private final ChiasseBedWars plugin;
    private final BlockSumoModule module;
    private final BlockSumoArena arena;
    private final BlockSumoConfig config;
    private final Map<UUID, BlockSumoSession> byPlayer = new LinkedHashMap<>();
    private BlockSumoSession active;

    public BlockSumoSessions(ChiasseBedWars plugin, BlockSumoModule module,
                             BlockSumoArena arena, BlockSumoConfig config) {
        this.plugin = plugin;
        this.module = module;
        this.arena = arena;
        this.config = config;
    }

    public BlockSumoSession start(Collection<UUID> candidates) {
        if (active != null && active.state() != BlockSumoSession.State.STOPPED) {
            return null;
        }
        List<UUID> valid = new ArrayList<>();
        for (UUID uuid : candidates) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline() && byPlayer.get(uuid) == null) {
                valid.add(uuid);
            }
            if (valid.size() >= config.maxPlayers()) {
                break;
            }
        }
        if (valid.isEmpty()) {
            return null;
        }
        arena.clearPowers();
        BlockSumoSession session = new BlockSumoSession(plugin, module, arena, config, this);
        active = session;
        for (UUID uuid : valid) {
            byPlayer.put(uuid, session);
        }
        session.start(valid);
        if (session.state() == BlockSumoSession.State.STOPPED) {
            active = null;
            byPlayer.clear();
            return session;
        }
        return session;
    }

    /**
     * Rejoint la salle d'attente, ou l'ouvre si aucune partie n'est en cours.
     * Renvoie null si une manche est deja lancee.
     */
    public BlockSumoSession joinWaiting(Player player) {
        if (player == null) {
            return null;
        }
        BlockSumoSession session = active;
        if (session != null && session.state() != BlockSumoSession.State.STOPPED) {
            if (session.state() != BlockSumoSession.State.LOBBY) {
                return null;
            }
            if (byPlayer.get(player.getUniqueId()) == null) {
                byPlayer.put(player.getUniqueId(), session);
                session.join(player);
                session.welcome(player);
            }
            return session;
        }
        session = new BlockSumoSession(plugin, module, arena, config, this);
        active = session;
        byPlayer.put(player.getUniqueId(), session);
        session.start(List.of(player.getUniqueId()));
        if (session.state() == BlockSumoSession.State.STOPPED) {
            active = null;
            byPlayer.clear();
            return null;
        }
        return session;
    }

    /** Joueurs presents dans la salle d'attente (partie pas encore lancee). */
    public int waitingCount() {
        return active != null && active.state() == BlockSumoSession.State.LOBBY
                ? active.size() : 0;
    }

    /** Demarrage force depuis la salle d'attente. */
    public boolean forceStart() {
        return active != null && active.forceStart();
    }

    public BlockSumoSession byPlayer(UUID uuid) {
        BlockSumoSession session = byPlayer.get(uuid);
        if (session != null && session.state() == BlockSumoSession.State.STOPPED) {
            byPlayer.remove(uuid);
            return null;
        }
        return session;
    }

    public BlockSumoSession byWorld(World world) {
        if (world == null || arena.world() == null) {
            return null;
        }
        return world.getName().equals(arena.world().getName()) ? active : null;
    }

    public BlockSumoSession active() {
        return active;
    }

    public int playing() {
        return active == null ? 0 : active.aliveCountPublic();
    }

    public void remove(BlockSumoSession session) {
        if (session == null) {
            return;
        }
        byPlayer.entrySet().removeIf(entry -> entry.getValue() == session);
        if (active == session) {
            active = null;
        }
    }

    public void shutdown() {
        if (active != null) {
            active.stop("bsumo.reason.stopped");
        }
        byPlayer.clear();
        active = null;
    }
}
