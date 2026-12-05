package fr.chiasse.bedwars.sheepwars.game;

import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import fr.chiasse.bedwars.sheepwars.SwContext;
import fr.chiasse.bedwars.sheepwars.map.SwArena;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Registre des parties SheepWars actives. Chaque partie possede son monde
 * isole ; un joueur ne peut etre que dans une seule partie.
 */
public final class SwSessions {

    private final SwContext context;
    private final Map<String, SwSession> sessions = new LinkedHashMap<>();
    private final AtomicInteger counter = new AtomicInteger();

    public SwSessions(SwContext context) {
        this.context = context;
    }

    public SwSession create(SwArena arena, SheepWarsConfig.Variant variant, int teamSize) {
        if (arena == null) {
            return null;
        }
        String id = "sw-" + counter.incrementAndGet() + "-"
                + Integer.toHexString((int) (System.nanoTime() & 0xffff));
        SwSession session = new SwSession(context, id, arena, variant, teamSize);
        sessions.put(id, session);
        return session;
    }

    /** Cree une partie et y place les joueurs fournis. */
    public SwSession start(SwArena arena, SheepWarsConfig.Variant variant, int teamSize,
                           Collection<UUID> players) {
        SwSession session = create(arena, variant, teamSize);
        if (session == null) {
            return null;
        }
        for (UUID uuid : players) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                session.join(player);
            }
        }
        if (session.state() == SwSession.State.WAITING) {
            session.beginCountdown();
        }
        return session;
    }

    public SwSession byPlayer(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        for (SwSession session : sessions.values()) {
            if (session.players().containsKey(uuid)) {
                return session;
            }
        }
        return null;
    }

    public SwSession byWorld(String world) {
        if (world == null) {
            return null;
        }
        for (SwSession session : sessions.values()) {
            if (world.equals(session.arena().world)) {
                return session;
            }
        }
        return null;
    }

    public SwSession byWorld(World world) {
        return world == null ? null : byWorld(world.getName());
    }

    public Collection<SwSession> all() {
        return List.copyOf(sessions.values());
    }

    public int count() {
        return sessions.size();
    }

    public int playing() {
        int total = 0;
        for (SwSession session : sessions.values()) {
            if (session.state() == SwSession.State.PLAYING
                    || session.state() == SwSession.State.COUNTDOWN) {
                total += session.players().size();
            }
        }
        return total;
    }

    public int activeGames() {
        int total = 0;
        for (SwSession session : sessions.values()) {
            if (session.state() == SwSession.State.PLAYING) {
                total++;
            }
        }
        return total;
    }

    public void remove(SwSession session) {
        if (session != null) {
            sessions.remove(session.id());
        }
    }

    public void shutdown(String reason) {
        for (SwSession session : new ArrayList<>(sessions.values())) {
            session.stop(reason);
        }
        sessions.clear();
    }

    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (SwSession session : sessions.values()) {
            lines.add(session.id() + " | " + session.arena().name + " | " + session.state().display()
                    + " | " + session.alivePlayers() + "/" + session.players().size()
                    + " | moutons actifs " + session.activeSheep());
        }
        return lines;
    }

    /** Termine la partie d'un joueur, s'il en a une. */
    public boolean quit(UUID uuid) {
        SwSession session = byPlayer(uuid);
        if (session == null) {
            return false;
        }
        session.removePlayer(uuid, true);
        return true;
    }
}
