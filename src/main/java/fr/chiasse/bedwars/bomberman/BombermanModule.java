package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module Bomberman : arene, files, parties, menu et commande.
 */
public final class BombermanModule implements Module {

    private final ChiasseBedWars plugin;
    private BombermanConfig config;
    private BombermanArena arena;
    private BombermanSessions sessions;
    private BombermanQueue queues;
    private BombermanListener listener;
    private BombermanGameMode gameMode;
    private BukkitTask queueTask;

    public BombermanModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "bomberman";
    }

    @Override
    public void start() {
        config = new BombermanConfig(plugin);
        config.load();
        if (!config.enabled()) {
            plugin.getLogger().info("Bomberman desactive dans bomberman.yml.");
            return;
        }
        registerMessages();
        arena = new BombermanArena(plugin, config);
        if (!arena.build()) {
            throw new IllegalStateException("Impossible de construire le monde Bomberman");
        }
        sessions = new BombermanSessions(plugin, this, arena, config);
        queues = new BombermanQueue(this);
        listener = new BombermanListener(this);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        queueTask = plugin.tasks().timerSeconds(1, 1, queues::tick);
        gameMode = new BombermanGameMode(this);
        plugin.gamemodes().register(gameMode);
        plugin.getLogger().info("Bomberman actif : arene " + config.worldName()
                + ", equipes rouge/bleu/violet/orange.");
    }

    @Override
    public void stop() {
        if (queueTask != null) {
            queueTask.cancel();
            queueTask = null;
        }
        if (queues != null) {
            queues.shutdown();
        }
        if (sessions != null) {
            sessions.shutdown();
        }
    }

    private void registerMessages() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("bmb.join", "&cBomberman &8» &fFile rejointe.");
        values.put("bmb.leave", "&cBomberman &8» &7File quittee.");
        values.put("bmb.full", "&cLa partie est pleine.");
        values.put("bmb.disabled", "&cBomberman est desactive.");
        values.put("bmb.not-playing", "&cTu n'es pas dans une partie Bomberman.");
        plugin.messages().registerDefaults(values);
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    private void send(Player player, String key, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.sendMessage(fr.chiasse.bedwars.util.Text.c(plugin.messages().get(
                plugin.messages().languageOf(player), key, placeholders)));
    }

    public void join(Player player) {
        if (!available()) {
            send(player, "bmb.disabled");
            return;
        }
        queues.join(player);
    }

    public void leave(Player player) {
        if (player == null) {
            return;
        }
        if (queues != null) {
            queues.leave(player.getUniqueId(), true);
        }
        if (sessions != null) {
            BombermanSession session = sessions.byPlayer(player.getUniqueId());
            if (session != null) {
                session.removePlayer(player.getUniqueId(), false);
            }
        }
    }

    public void openMenu(Player player) {
        new BombermanMenu(this).open(player);
    }

    public void openTeamMenu(Player player) {
        if (player == null || sessions == null) {
            return;
        }
        BombermanSession session = sessions.byPlayer(player.getUniqueId());
        if (session == null || session.state() != BombermanSession.State.LOBBY) {
            send(player, "bmb.team-only-lobby");
            return;
        }
        new BombermanTeamMenu(session).open(player);
    }

    public boolean forceStart(Player player) {
        if (sessions == null) {
            return false;
        }
        boolean started = sessions.forceStart();
        if (!started && player != null) {
            send(player, "bmb.queue.not-enough", "current", waiting(),
                    "minimum", config.minPlayers());
        }
        return started;
    }

    public boolean available() {
        return config != null && config.enabled();
    }

    public boolean inQueue(Player player) {
        return player != null && queues != null && queues.inQueue(player.getUniqueId());
    }

    public boolean inGame(Player player) {
        return player != null && sessions != null && sessions.byPlayer(player.getUniqueId()) != null;
    }

    public int playing() {
        return sessions == null ? 0 : sessions.playing();
    }

    public int waiting() {
        return sessions == null ? 0 : sessions.waitingCount();
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public BombermanConfig config() {
        return config;
    }

    public BombermanArena arena() {
        return arena;
    }

    public BombermanSessions sessions() {
        return sessions;
    }

    public BombermanQueue queues() {
        return queues;
    }
}
