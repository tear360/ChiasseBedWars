package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.api.GameService;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameState;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Registre des parties et gestion des reconnexions.
 */
public final class GameServiceImpl implements GameService {

    private final ChiasseBedWars plugin;
    private final Map<String, Game> games = new ConcurrentHashMap<>();
    private final AtomicInteger counter = new AtomicInteger();

    public GameServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public GameHandle create(Arena arena, GameModeType mode, GameVariant variant, GameSettings settings,
                             Collection<UUID> players) {
        if (arena == null || arena.bukkitWorld() == null) {
            plugin.getLogger().warning("Creation de partie impossible : arene ou monde invalide.");
            return null;
        }
        GameSettings effective = settings == null ? GameSettings.defaults(mode) : settings.copy();
        // Une partie de 2 joueurs ne doit pas ouvrir 8 iles vides : on limite le
        // nombre d'equipes au nombre de joueurs presents.
        if (players != null && !players.isEmpty()) {
            int perTeam = Math.max(1, effective.teamSize);
            int teamsNeeded = Math.max(2, (players.size() + perTeam - 1) / perTeam);
            effective.teamCount = Math.min(effective.teamCount, teamsNeeded);
        }
        String id = "bw-" + counter.incrementAndGet() + "-" + Integer.toHexString((int) (System.nanoTime() & 0xffff));
        Game game = new Game(this, plugin, id, arena, mode, variant, effective);
        games.put(id, game);
        if (players != null) {
            for (UUID uuid : players) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) {
                    game.addPlayerToGame(player, false);
                }
            }
        }
        game.begin();
        return game;
    }

    @Override
    public Optional<GameHandle> byPlayer(UUID player) {
        Game game = gameOf(player);
        return game == null ? Optional.empty() : Optional.of(game);
    }

    @Override
    public Optional<GameHandle> byId(String id) {
        return Optional.ofNullable(games.get(id));
    }

    @Override
    public Collection<GameHandle> active() {
        List<GameHandle> list = new ArrayList<>();
        for (Game game : games.values()) {
            if (game.state().active() || game.state() == GameState.STARTING
                    || game.state() == GameState.WAITING) {
                list.add(game);
            }
        }
        return list;
    }

    @Override
    public Collection<GameHandle> all() {
        return new ArrayList<>(games.values());
    }

    @Override
    public boolean join(UUID player, GameHandle handle) {
        if (!(handle instanceof Game game)) {
            return false;
        }
        Player online = Bukkit.getPlayer(player);
        if (online == null) {
            return false;
        }
        if (game.state() == GameState.STOPPED || game.state() == GameState.RESETTING) {
            return false;
        }
        Game current = gameOf(player);
        if (current != null && current != game) {
            return false;
        }
        boolean spectator = game.state().active() || game.state() == GameState.ENDING;
        game.addPlayerToGame(online, spectator);
        return true;
    }

    @Override
    public void leave(UUID player) {
        Game game = gameOf(player);
        if (game != null) {
            game.removePlayer(player, false);
        }
    }

    @Override
    public void stop(GameHandle game, String reason) {
        if (game instanceof Game instance) {
            instance.forceStop(reason);
        }
    }

    @Override
    public void stopAll(String reason) {
        for (Game game : new ArrayList<>(games.values())) {
            game.forceStop(reason);
        }
    }

    @Override
    public int count() {
        return games.size();
    }

    @Override
    public void shutdown() {
        stopAll("arrêt du serveur");
        games.clear();
    }

    public Game gameOf(UUID player) {
        if (player == null) {
            return null;
        }
        for (Game game : games.values()) {
            if (game.contains(player)) {
                return game;
            }
        }
        return null;
    }

    public Game gameInWorld(World world) {
        if (world == null) {
            return null;
        }
        for (Game game : games.values()) {
            if (game.world() != null && game.world().getName().equals(world.getName())) {
                return game;
            }
        }
        return null;
    }

    void remove(Game game) {
        games.remove(game.id());
    }

    public Collection<Game> rawGames() {
        return new ArrayList<>(games.values());
    }

    /** Appele a la deconnexion : la place est reservee pour une reconnexion. */
    public void handleQuit(Player player) {
        Game game = gameOf(player.getUniqueId());
        if (game == null) {
            return;
        }
        if (game.state().active() && !game.isSpectator(player.getUniqueId())) {
            game.removePlayer(player.getUniqueId(), true);
        } else {
            game.removePlayer(player.getUniqueId(), false);
        }
    }

    /** Appele a la connexion : restaure la partie si elle est toujours active. */
    public void handleJoin(Player player) {
        Game game = gameOf(player.getUniqueId());
        if (game == null) {
            return;
        }
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp == null || !gp.disconnected()) {
            if (gp != null && game.state().active()) {
                game.combat().restore(player, gp);
                player.sendMessage(Text.c("&aTu es toujours dans ta partie."));
            }
            return;
        }
        boolean restored = game.reconnect(player);
        if (!restored) {
            player.sendMessage(Text.c("&cTa partie n'est plus disponible."));
            game.removePlayer(player.getUniqueId(), false);
        }
    }

    public Map<String, Object> status() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("games", games.size());
        int players = 0;
        for (Game game : games.values()) {
            players += game.playerCount();
        }
        map.put("players", players);
        return map;
    }
}
