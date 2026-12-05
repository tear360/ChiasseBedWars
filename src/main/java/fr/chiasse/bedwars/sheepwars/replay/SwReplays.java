package fr.chiasse.bedwars.sheepwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Replays SheepWars : evenements (lancements, impacts, morts, bonus) et
 * snapshots de positions, sans ecrire a chaque tick.
 *
 * La lecture reconstruit les moutons avec des ItemDisplay sur une scene
 * reduite autour du spectateur : le monde d'origine est detruit apres la
 * partie, un replay ne peut donc pas rejouer la map elle-meme.
 */
public final class SwReplays {

    private final ChiasseBedWars plugin;
    private final fr.chiasse.bedwars.sheepwars.sheep.SheepRegistry registry;
    private final Path directory;
    private final Map<String, Replay> cache = new LinkedHashMap<>();
    private final Map<String, Recorder> active = new HashMap<>();
    private final Map<UUID, Viewer> viewers = new HashMap<>();

    public SwReplays(ChiasseBedWars plugin, fr.chiasse.bedwars.sheepwars.sheep.SheepRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
        this.directory = plugin.getDataFolder().toPath().resolve("sheepwars-replays");
    }

    public void start() {
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Dossier des replays SheepWars inaccessible", exception);
        }
    }

    // ------------------------------------------------------------------
    // Enregistrement
    // ------------------------------------------------------------------

    public void open(SwSession session) {
        active.put(session.id(), new Recorder(session));
    }

    public void recordLaunch(SwSession session, SwPlayer player, SheepDefinition definition,
                             Location origin, Vector velocity) {
        Recorder recorder = recorder(session);
        if (recorder == null || player == null) {
            return;
        }
        Event event = recorder.event("launch", player.uuid(), player.name());
        event.sheep = definition.id();
        event.x = origin.getX();
        event.y = origin.getY();
        event.z = origin.getZ();
        event.toX = origin.getX() + velocity.getX() * 8;
        event.toY = origin.getY() + velocity.getY() * 8;
        event.toZ = origin.getZ() + velocity.getZ() * 8;
        recorder.events.add(event);
    }

    public void recordImpact(SwSession session, SwPlayer thrower, SheepDefinition definition,
                             Location at, List<Player> touched) {
        Recorder recorder = recorder(session);
        if (recorder == null) {
            return;
        }
        Event event = recorder.event("impact", thrower == null ? null : thrower.uuid(),
                thrower == null ? null : thrower.name());
        event.sheep = definition.id();
        event.x = at.getX();
        event.y = at.getY();
        event.z = at.getZ();
        event.team = touched == null ? "0" : String.valueOf(touched.size());
        recorder.events.add(event);
    }

    public void recordKill(SwSession session, SwPlayer killer, Player victim) {
        Recorder recorder = recorder(session);
        if (recorder == null) {
            return;
        }
        Event event = recorder.event("kill", killer.uuid(), killer.name());
        event.target = victim.getName();
        recorder.events.add(event);
    }

    public void recordDeath(SwSession session, SwPlayer victim, UUID killer) {
        Recorder recorder = recorder(session);
        if (recorder == null) {
            return;
        }
        Player player = Bukkit.getPlayer(victim.uuid());
        Event event = recorder.event("death", victim.uuid(), victim.name());
        event.team = victim.team() == null ? null : victim.team().name();
        if (player != null) {
            event.x = player.getLocation().getX();
            event.y = player.getLocation().getY();
            event.z = player.getLocation().getZ();
        }
        recorder.events.add(event);
    }

    public void recordMagicWool(SwSession session, SwPlayer player, String bonus) {
        Recorder recorder = recorder(session);
        if (recorder == null) {
            return;
        }
        Event event = recorder.event("magic", player.uuid(), player.name());
        event.sheep = bonus;
        recorder.events.add(event);
    }

    public void recordNeutral(SwSession session, SwPlayer player, String kind) {
        Recorder recorder = recorder(session);
        if (recorder == null) {
            return;
        }
        Event event = recorder.event("neutral", player.uuid(), player.name());
        event.sheep = kind;
        recorder.events.add(event);
    }

    public void snapshot(SwSession session) {
        Recorder recorder = recorder(session);
        if (recorder == null || recorder.events.size() > 20000) {
            return;
        }
        if (recorder.lastSnapshot != 0 && System.currentTimeMillis() - recorder.lastSnapshot < 900) {
            return;
        }
        recorder.lastSnapshot = System.currentTimeMillis();
        for (Player player : session.onlinePlayers()) {
            Event event = recorder.event("pos", player.getUniqueId(), player.getName());
            event.x = player.getLocation().getX();
            event.y = player.getLocation().getY();
            event.z = player.getLocation().getZ();
            recorder.events.add(event);
        }
    }

    public void recordEnd(SwSession session, TeamColor winner, boolean draw) {
        Recorder recorder = recorder(session);
        if (recorder == null) {
            return;
        }
        Event event = recorder.event("end", null, null);
        event.team = draw ? "DRAW" : (winner == null ? null : winner.name());
        recorder.events.add(event);
        finish(session);
    }

    public void finish(SwSession session) {
        Recorder recorder = active.remove(session.id());
        if (recorder == null) {
            return;
        }
        Replay replay = new Replay();
        replay.id = session.id();
        replay.map = session.arena().name;
        replay.theme = session.arena().theme;
        replay.variant = session.variant().name();
        replay.teamSize = session.teamSize();
        replay.createdAt = recorder.startedAt;
        replay.durationMs = Math.max(1000, System.currentTimeMillis() - recorder.startedAt);
        replay.events = recorder.events;
        replay.spectator = session.arena().spectator;
        if (session.arena().center != null && session.arena().center.spawn != null) {
            replay.centerX = session.arena().center.spawn.x;
            replay.centerY = session.arena().center.spawn.y;
            replay.centerZ = session.arena().center.spawn.z;
        }
        replay.winner = lastWinner(recorder.events);
        replay.players = recorder.players;
        cache.put(replay.id, replay);
        Path file = directory.resolve(replay.id + ".json");
        plugin.tasks().async(() -> {
            try {
                JsonFile.write(file, replay);
            } catch (IOException exception) {
                plugin.getLogger().log(Level.WARNING, "Replay SheepWars non ecrit", exception);
            }
        });
    }

    private static String lastWinner(List<Event> events) {
        for (int i = events.size() - 1; i >= 0; i--) {
            if ("end".equals(events.get(i).type)) {
                return events.get(i).team;
            }
        }
        return null;
    }

    private Recorder recorder(SwSession session) {
        if (session == null || !plugin.config().module("sheepwars")) {
            return null;
        }
        Recorder recorder = active.get(session.id());
        if (recorder == null && session.config().replayEnabled()) {
            recorder = new Recorder(session);
            active.put(session.id(), recorder);
        }
        return recorder;
    }

    // ------------------------------------------------------------------
    // Lecture
    // ------------------------------------------------------------------

    public List<String> list() {
        List<String> ids = new ArrayList<>(cache.keySet());
        if (Files.isDirectory(directory)) {
            try (Stream<Path> stream = Files.list(directory)) {
                stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                        .forEach(path -> {
                            String id = path.getFileName().toString().replace(".json", "");
                            if (!ids.contains(id)) {
                                ids.add(id);
                            }
                        });
            } catch (IOException exception) {
                plugin.getLogger().log(Level.FINE, "Lecture des replays impossible", exception);
            }
        }
        return ids;
    }

    public Replay load(String id) {
        if (id == null) {
            return null;
        }
        Replay replay = cache.get(id);
        if (replay != null) {
            return replay;
        }
        Path file = directory.resolve(id + ".json");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        replay = JsonFile.read(file, Replay.class, () -> null);
        if (replay != null) {
            cache.put(replay.id == null ? id : replay.id, replay);
        }
        return replay;
    }

    public boolean play(Player player, String id) {
        Replay replay = load(id);
        if (replay == null || replay.events == null) {
            return false;
        }
        stop(player);
        Location stage = player.getLocation().clone().add(0, 6, 0);
        Viewer viewer = new Viewer(replay, stage, player.getLocation().clone(), player.getGameMode());
        viewers.put(player.getUniqueId(), viewer);
        viewer.taskId = plugin.tasks().timer(1, 1, () -> tickViewer(player, viewer)).getTaskId();
        player.setGameMode(GameMode.ADVENTURE);
        player.sendMessage(plugin.messages().get(plugin.messages().languageOf(player), "sw.replay.start",
                "map", String.valueOf(replay.map)));
        return true;
    }

    private void tickViewer(Player player, Viewer viewer) {
        if (!player.isOnline()) {
            stop(player);
            return;
        }
        long elapsed = System.currentTimeMillis() - viewer.startedAt;
        double progress = Math.min(1.0, (double) elapsed / viewer.replay.durationMs);
        player.sendActionBar(Text.c("&bReplay &7" + viewer.replay.map + " &8| &f"
                + (int) (progress * 100) + "% &8| &7" + viewer.replay.variant));
        for (Event event : viewer.replay.events) {
            if (!"launch".equals(event.type) || viewer.played.contains(event)) {
                continue;
            }
            if (event.at > elapsed) {
                continue;
            }
            viewer.played.add(event);
            spawnFlight(player, viewer, event);
        }
        if (elapsed >= viewer.replay.durationMs + 4000) {
            player.sendMessage(plugin.messages().get(plugin.messages().languageOf(player), "sw.replay.end"));
            stop(player);
        }
    }

    private void spawnFlight(Player viewer, Viewer state, Event event) {
        ItemStack item = shellItem(event.sheep);
        Location from = stage(state.stage, state.replay, event.x, event.y, event.z);
        Location to = stage(state.stage, state.replay, event.toX, event.toY, event.toZ);
        try {
            ItemDisplay display = (ItemDisplay) from.getWorld().spawnEntity(from, EntityType.ITEM_DISPLAY);
            display.setItemStack(item);
            display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf()));
            state.displays.add(display);
            state.flights.add(new Flight(display, from, to, System.currentTimeMillis(), 700));
            from.getWorld().playSound(from, org.bukkit.Sound.ENTITY_SHEEP_AMBIENT, 0.6f, 1.4f);
        } catch (Throwable ignored) {
            // entite non creee
        }
        for (Flight flight : state.flights) {
            if (!flight.display.isValid()) {
                continue;
            }
            double t = Math.min(1.0, (System.currentTimeMillis() - flight.start) / (double) flight.duration);
            Location point = flight.from.clone().add(flight.to.clone().subtract(flight.from).multiply(t));
            flight.display.teleport(point);
            try {
                point.getWorld().spawnParticle(Particle.END_ROD, point, 1, 0.02, 0.02, 0.02, 0);
            } catch (Throwable ignored) {
                // particule indisponible
            }
        }
        state.flights.removeIf(flight -> !flight.display.isValid());
    }

    private ItemStack shellItem(String sheepId) {
        SheepDefinition definition = registry == null ? null : registry.get(sheepId);
        if (definition == null) {
            return new ItemStack(org.bukkit.Material.SHEEP_SPAWN_EGG);
        }
        return SheepItems.create(plugin, definition, 1, plugin.messages().defaultLanguage());
    }

    private Location stage(Location stage, Replay replay, double x, double y, double z) {
        double ox = replay.centerX;
        double oy = replay.centerY;
        double oz = replay.centerZ;
        return stage.clone().add((x - ox) * 0.22, (y - oy) * 0.22, (z - oz) * 0.22);
    }

    public void stop(Player player) {
        Viewer viewer = viewers.remove(player.getUniqueId());
        if (viewer == null) {
            return;
        }
        Bukkit.getScheduler().cancelTask(viewer.taskId);
        for (ItemDisplay display : viewer.displays) {
            if (display != null && display.isValid()) {
                display.remove();
            }
        }
        for (Flight flight : viewer.flights) {
            if (flight.display != null && flight.display.isValid()) {
                flight.display.remove();
            }
        }
        player.setGameMode(viewer.gameMode);
    }

    public void shutdown() {
        for (UUID uuid : new ArrayList<>(viewers.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                stop(player);
            }
        }
        viewers.clear();
        active.clear();
    }

    public boolean exists(String id) {
        return load(id) != null;
    }

    // ------------------------------------------------------------------
    // Modeles
    // ------------------------------------------------------------------

    public static final class Replay {
        public String id;
        public String map;
        public String theme;
        public String variant;
        public int teamSize;
        public long createdAt;
        public long durationMs;
        public String winner;
        public double centerX;
        public double centerY;
        public double centerZ;
        public SerializableLocation spectator;
        public List<String> players = new ArrayList<>();
        public List<Event> events = new ArrayList<>();
    }

    public static final class Event {
        public long at;
        public String type;
        public String actor;
        public String actorName;
        public String target;
        public String sheep;
        public String team;
        public double x;
        public double y;
        public double z;
        public double toX;
        public double toY;
        public double toZ;
    }

    private static final class Recorder {
        final long startedAt = System.currentTimeMillis();
        final List<Event> events = new ArrayList<>();
        final List<String> players = new ArrayList<>();
        long lastSnapshot;

        Recorder(SwSession session) {
            for (SwPlayer player : session.players().values()) {
                players.add(player.name());
            }
        }

        Event event(String type, UUID actor, String name) {
            Event event = new Event();
            event.type = type;
            event.at = System.currentTimeMillis() - startedAt;
            event.actor = actor == null ? null : actor.toString();
            event.actorName = name;
            return event;
        }
    }

    private static final class Viewer {
        final Replay replay;
        final Location stage;
        final Location returnLocation;
        final GameMode gameMode;
        final long startedAt = System.currentTimeMillis();
        final List<Event> played = new ArrayList<>();
        final List<ItemDisplay> displays = new ArrayList<>();
        final List<Flight> flights = new ArrayList<>();
        int taskId = -1;

        Viewer(Replay replay, Location stage, Location returnLocation, GameMode gameMode) {
            this.replay = replay;
            this.stage = stage;
            this.returnLocation = returnLocation;
            this.gameMode = gameMode == null ? GameMode.SURVIVAL : gameMode;
        }
    }

    private static final class Flight {
        final ItemDisplay display;
        final Location from;
        final Location to;
        final long start;
        final long duration;

        Flight(ItemDisplay display, Location from, Location to, long start, long duration) {
            this.display = display;
            this.from = from;
            this.to = to;
            this.start = start;
            this.duration = duration;
        }
    }
}
