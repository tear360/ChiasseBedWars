package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Lecture d'un replay pour un spectateur donné : monde dédié, PNJ fantômes,
 * reconstruction des blocs et contrôles de lecture.
 */
public final class ReplayPlayer {

    private static final AtomicLong COUNTER = new AtomicLong();

    private final ReplayServiceImpl service;
    private final ChiasseBedWars plugin;
    private final Player viewer;
    private final ReplayData data;
    private final String replayId;
    private final ReplaySession session;
    private final SpectatorCamera camera = new SpectatorCamera();
    private final long durationMs;

    private final List<ReplayData.Event> blockEvents;
    private final List<ReplayData.Snapshot> snapshots;
    private final Map<String, ArmorStand> ghosts = new LinkedHashMap<>();
    private final Map<Long, int[]> appliedBlocks = new HashMap<>();

    private World world;
    private BukkitTask task;
    private int blockCursor;
    private boolean previousInvulnerable;
    private volatile boolean closed;

    public ReplayPlayer(ReplayServiceImpl service, Player viewer, ReplayData data, String replayId) {
        this.service = service;
        this.plugin = service.plugin();
        this.viewer = viewer;
        this.data = data;
        this.replayId = replayId;
        this.durationMs = effectiveDuration(data);
        this.session = new ReplaySession(viewer.getUniqueId(), replayId, durationMs);
        this.blockEvents = data.blockEvents();
        this.blockEvents.sort(Comparator.comparingLong(event -> event.t));
        this.snapshots = new ArrayList<>(data.snapshots);
        this.snapshots.removeIf(snapshot -> snapshot == null || snapshot.positions == null);
        this.snapshots.sort(Comparator.comparingLong(snapshot -> snapshot.t));
        captureState();
        createWorld();
        spawnGhosts();
    }

    // ------------------------------------------------------------ cycle de vie

    private void captureState() {
        session.previousLocation(viewer.getLocation().clone());
        session.previousMode(viewer.getGameMode());
        session.previousInventory(viewer.getInventory().getContents().clone());
        session.previousFlySpeed(viewer.getFlySpeed());
        session.previousAllowFlight(viewer.getAllowFlight());
        session.previousFlying(viewer.isFlying());
        this.previousInvulnerable = viewer.isInvulnerable();
    }

    private static long effectiveDuration(ReplayData data) {
        long duration = data.durationMs();
        for (ReplayData.Event event : data.events) {
            duration = Math.max(duration, event.t);
        }
        for (ReplayData.Snapshot snapshot : data.snapshots) {
            duration = Math.max(duration, snapshot.t);
        }
        return Math.max(1000, duration);
    }

    private void createWorld() {
        String clean = replayId.replaceAll("[^a-zA-Z0-9]", "");
        if (clean.length() > 10) {
            clean = clean.substring(0, 10);
        }
        if (clean.isEmpty()) {
            clean = "replay";
        }
        String name = "bwreplay_" + clean + "_" + COUNTER.incrementAndGet();
        World existing = Bukkit.getWorld(name);
        if (existing != null) {
            Bukkit.unloadWorld(existing, false);
            deleteDirectory(new File(Bukkit.getWorldContainer(), name).toPath());
        }
        WorldCreator creator = new WorldCreator(name);
        creator.generator(new VoidChunkGenerator());
        creator.generateStructures(false);
        creator.type(WorldType.FLAT);
        creator.environment(World.Environment.NORMAL);
        this.world = creator.createWorld();
        if (world == null) {
            throw new IllegalStateException("Impossible de creer le monde de replay");
        }
        world.setAutoSave(false);
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
        world.setTime(6000);
    }

    private void spawnGhosts() {
        Location origin = new Location(world, 0, 100, 0);
        for (ReplayData.PlayerInfo info : data.players) {
            if (info.uuid == null) {
                continue;
            }
            ReplayData.Pos pos = firstPosition(info.uuid);
            Location spawn = pos != null ? pos.toLocation(world) : origin;
            if (spawn == null) {
                spawn = origin;
            }
            try {
                ArmorStand stand = world.spawn(spawn, ArmorStand.class);
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setSilent(true);
                stand.setBasePlate(false);
                stand.setArms(true);
                stand.setCustomNameVisible(true);
                stand.setPersistent(false);
                stand.setCanPickupItems(false);
                TeamColor color = TeamColor.parse(info.team);
                stand.customName(Text.c(color.colorCode() + "&l" + info.display()));
                ItemStack head = headOf(info);
                if (stand.getEquipment() != null) {
                    stand.getEquipment().setHelmet(head);
                }
                stand.setInvisible(true);
                ghosts.put(info.uuid, stand);
            } catch (Exception exception) {
                plugin.getLogger().log(Level.FINE, "PNJ de replay non cree pour " + info.uuid, exception);
            }
        }
    }

    private ItemStack headOf(ReplayData.PlayerInfo info) {
        try {
            UUID id = UUID.fromString(info.uuid);
            return Items.head(id, "&f" + info.display(), List.of());
        } catch (IllegalArgumentException exception) {
            return new ItemStack(Material.PLAYER_HEAD);
        }
    }

    public void start() {
        viewer.closeInventory();
        // Mode aventure + vol : la hotbar et les contrôles restent visibles
        // (le mode spectateur masquerait l'inventaire).
        viewer.setGameMode(GameMode.ADVENTURE);
        viewer.setAllowFlight(true);
        viewer.setFlying(true);
        viewer.setInvulnerable(true);
        viewer.setFlySpeed(0.08f);
        viewer.setWalkSpeed(0.12f);
        viewer.getInventory().clear();
        ItemStack[] hotbar = ReplayControls.hotbar(viewer);
        for (int i = 0; i < hotbar.length; i++) {
            viewer.getInventory().setItem(i, hotbar[i]);
        }
        Location start = startLocation();
        viewer.teleport(start);
        updateGhosts(0);
        task = plugin.tasks().timer(0, 1, this::tick);
        plugin.messages().send(viewer, "replay.started", "map", data.arena == null ? "?" : data.arena);
    }

    private Location startLocation() {
        for (ReplayData.Snapshot snapshot : snapshots) {
            if (!snapshot.positions.isEmpty()) {
                double x = 0;
                double y = 0;
                double z = 0;
                int count = 0;
                for (ReplayData.Pos pos : snapshot.positions) {
                    x += pos.x;
                    y += pos.y;
                    z += pos.z;
                    count++;
                }
                if (count > 0) {
                    return new Location(world, x / count, y / count + 12, z / count + 20);
                }
            }
        }
        return new Location(world, 0, 100, 20);
    }

    // ---------------------------------------------------------------- tic-tac

    private void tick() {
        if (closed) {
            return;
        }
        if (!viewer.isOnline()) {
            close();
            return;
        }
        long duration = durationMs;
        if (!session.paused()) {
            session.advance((long) (50.0 * session.speed()));
            if (session.timeMs() >= duration) {
                session.timeMs(duration);
                session.paused(true);
            }
        }
        long time = session.timeMs();
        applyBlocks(time);
        updateGhosts(time);
        updateCamera();
        updateActionBar(time, duration);
    }

    /** Applique le mode caméra courant (suivi / première / troisième personne). */
    private void updateCamera() {
        SpectatorCamera.Mode mode = session.camera();
        if (mode == SpectatorCamera.Mode.FREE || mode == null) {
            return;
        }
        String targetId = session.followTarget() == null ? null : session.followTarget().toString();
        if (targetId == null || !ghosts.containsKey(targetId)) {
            targetId = firstGhostId();
            if (targetId == null) {
                return;
            }
            session.followTarget(UUID.fromString(targetId));
        }
        ArmorStand ghost = ghosts.get(targetId);
        if (ghost == null || !ghost.isValid()) {
            return;
        }
        Location base = ghost.getLocation().clone();
        if (mode == SpectatorCamera.Mode.FIRST_PERSON) {
            Location eye = base.clone().add(0, 1.62, 0);
            eye.setYaw(base.getYaw());
            eye.setPitch(base.getPitch());
            viewer.teleport(eye);
            return;
        }
        double distance = mode == SpectatorCamera.Mode.THIRD_PERSON ? 9.0 : 5.0;
        double radians = Math.toRadians(base.getYaw());
        Location cameraLocation = base.clone().add(-Math.sin(radians) * distance, 2.4, Math.cos(radians) * distance);
        Location lookAt = base.clone().add(0, 1.4, 0);
        cameraLocation.setDirection(lookAt.toVector().subtract(cameraLocation.toVector()));
        viewer.teleport(cameraLocation);
    }

    private String firstGhostId() {
        for (String id : ghosts.keySet()) {
            return id;
        }
        return null;
    }

    private void updateActionBar(long time, long duration) {
        if (!viewer.isOnline()) {
            return;
        }
        String state = session.paused() ? "&ePause" : "&aLecture";
        String follow = "";
        UUID target = camera.target(viewer.getUniqueId());
        if (target != null) {
            ReplayData.PlayerInfo info = data.player(target.toString());
            if (info != null) {
                follow = " &8| &7Suit: &f" + info.display();
            }
        }
        viewer.sendActionBar(Text.c("&8[" + state + "&8] &7" + TimeUtil.clock(time / 1000)
                + "&8/&7" + TimeUtil.clock(duration / 1000)
                + " &8| &f" + String.format("%.1f", session.speed()) + "x" + follow));
    }

    // ------------------------------------------------------------- blocs

    private void applyBlocks(long time) {
        while (blockCursor < blockEvents.size() && blockEvents.get(blockCursor).t <= time) {
            applyBlockEvent(blockEvents.get(blockCursor));
            blockCursor++;
        }
    }

    private void applyBlockEvent(ReplayData.Event event) {
        Integer x = intOf(event.data.get("x"));
        Integer y = intOf(event.data.get("y"));
        Integer z = intOf(event.data.get("z"));
        if (x == null || y == null || z == null) {
            return;
        }
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return;
        }
        long key = pack(x, y, z);
        Block block = world.getBlockAt(x, y, z);
        if ("block_place".equals(event.type)) {
            Object raw = event.data.get("material");
            if (raw == null) {
                raw = event.data.get("type");
            }
            if (raw == null) {
                return;
            }
            Material material = Material.matchMaterial(String.valueOf(raw));
            if (material == null || !material.isBlock()) {
                return;
            }
            block.setType(material, false);
            appliedBlocks.put(key, new int[]{x, y, z});
        } else {
            block.setType(Material.AIR, false);
            appliedBlocks.put(key, new int[]{x, y, z});
        }
    }

    private void resetBlocks() {
        for (int[] coordinates : appliedBlocks.values()) {
            world.getBlockAt(coordinates[0], coordinates[1], coordinates[2]).setType(Material.AIR, false);
        }
        appliedBlocks.clear();
        blockCursor = 0;
    }

    private Integer intOf(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    // ------------------------------------------------------------- fantomes

    private void updateGhosts(long time) {
        int index = indexAt(time);
        ReplayData.Snapshot before = index >= 0 ? snapshots.get(index) : null;
        ReplayData.Snapshot after = index + 1 < snapshots.size() ? snapshots.get(index + 1) : null;
        double fraction = 0.0;
        if (before != null && after != null && after.t > before.t) {
            fraction = Math.max(0, Math.min(1, (time - before.t) / (double) (after.t - before.t)));
        }
        for (ReplayData.PlayerInfo info : data.players) {
            ArmorStand stand = ghosts.get(info.uuid);
            if (stand == null || !stand.isValid()) {
                continue;
            }
            ReplayData.Pos a = before == null ? null : before.get(info.uuid);
            ReplayData.Pos b = after == null ? null : after.get(info.uuid);
            if (a == null && b == null) {
                continue;
            }
            double x = interpolate(a == null ? b.x : a.x, b == null ? a.x : b.x, fraction);
            double y = interpolate(a == null ? b.y : a.y, b == null ? a.y : b.y, fraction);
            double z = interpolate(a == null ? b.z : a.z, b == null ? a.z : b.z, fraction);
            float yaw = (float) interpolate(a == null ? b.yaw : a.yaw, b == null ? a.yaw : b.yaw, fraction);
            float pitch = (float) interpolate(a == null ? b.pitch : a.pitch, b == null ? a.pitch : b.pitch, fraction);
            boolean alive = (a == null || a.alive) && (b == null || b.alive);
            if (!alive) {
                stand.teleport(new Location(world, x, world.getMinHeight() - 20, z));
                continue;
            }
            stand.teleport(new Location(world, x, y, z, yaw, pitch));
        }
    }

    private double interpolate(double from, double to, double fraction) {
        return from + (to - from) * fraction;
    }

    private int indexAt(long time) {
        int low = 0;
        int high = snapshots.size() - 1;
        int result = -1;
        while (low <= high) {
            int middle = (low + high) >>> 1;
            if (snapshots.get(middle).t <= time) {
                result = middle;
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return result;
    }

    private ReplayData.Pos firstPosition(String uuid) {
        for (ReplayData.Snapshot snapshot : snapshots) {
            ReplayData.Pos pos = snapshot.get(uuid);
            if (pos != null) {
                return pos;
            }
        }
        return null;
    }

    // ------------------------------------------------------------- contrôles

    public void seek(long targetMs) {
        long duration = durationMs;
        long target = Math.max(0, Math.min(duration, targetMs));
        if (target < session.timeMs()) {
            resetBlocks();
        }
        session.timeMs(target);
        applyBlocks(target);
        updateGhosts(target);
        updateActionBar(target, duration);
    }

    public void seekRelative(long deltaMs) {
        seek(session.timeMs() + deltaMs);
    }

    public boolean togglePause() {
        boolean paused = session.togglePaused();
        if (!paused && session.timeMs() >= durationMs) {
            seek(0);
            session.paused(false);
            updateGhosts(0);
        }
        return paused;
    }

    public void setSpeed(double speed) {
        session.speed(speed);
    }

    public void setCamera(SpectatorCamera.Mode mode) {
        session.camera(mode);
        if (mode == SpectatorCamera.Mode.FREE) {
            session.followTarget(null);
            viewer.sendActionBar(Text.c("&7Caméra libre"));
            return;
        }
        if (session.followTarget() == null) {
            UUID first = firstPlayerId();
            session.followTarget(first);
        }
        plugin.messages().send(viewer, "replay.camera-mode", "mode", mode.display());
    }

    public void nextCameraTarget() {
        List<UUID> ids = playerIds();
        if (ids.isEmpty()) {
            return;
        }
        int index = ids.indexOf(session.followTarget());
        UUID target = ids.get((index + 1) % ids.size());
        session.followTarget(target);
        if (session.camera() == SpectatorCamera.Mode.FREE) {
            session.camera(SpectatorCamera.Mode.FOLLOW);
        }
        ReplayData.PlayerInfo info = data.player(target.toString());
        plugin.messages().send(viewer, "replay.camera-target", "player", info == null ? target.toString() : info.display());
    }

    private UUID firstPlayerId() {
        for (ReplayData.PlayerInfo info : data.players) {
            if (info.uuid == null) {
                continue;
            }
            try {
                return UUID.fromString(info.uuid);
            } catch (IllegalArgumentException ignored) {
                // identifiant invalide
            }
        }
        return null;
    }

    private List<UUID> playerIds() {
        List<UUID> ids = new ArrayList<>();
        for (ReplayData.PlayerInfo info : data.players) {
            if (info.uuid == null) {
                continue;
            }
            try {
                ids.add(UUID.fromString(info.uuid));
            } catch (IllegalArgumentException ignored) {
                // identifiant invalide
            }
        }
        if (ids.isEmpty()) {
            for (ArmorStand stand : ghosts.values()) {
                ids.add(stand.getUniqueId());
            }
        }
        return ids;
    }

    // ------------------------------------------------------------- fermeture

    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (task != null) {
            task.cancel();
        }
        camera.release(viewer);
        viewer.setInvulnerable(previousInvulnerable);
        for (ArmorStand stand : ghosts.values()) {
            if (stand != null && stand.isValid()) {
                stand.remove();
            }
        }
        ghosts.clear();
        viewer.closeInventory();
        restoreViewer();
        String worldName = world == null ? null : world.getName();
        if (world != null) {
            Bukkit.unloadWorld(world, false);
        }
        if (worldName != null) {
            File folder = new File(Bukkit.getWorldContainer(), worldName);
            plugin.tasks().async(() -> deleteDirectory(folder.toPath()));
        }
        service.sessionClosed(viewer.getUniqueId());
        if (viewer.isOnline()) {
            plugin.messages().send(viewer, "replay.stopped");
        }
    }

    private void restoreViewer() {
        if (!viewer.isOnline()) {
            return;
        }
        GameMode mode = session.previousMode();
        if (mode != null) {
            viewer.setGameMode(mode);
        }
        viewer.setAllowFlight(session.previousAllowFlight());
        viewer.setFlying(session.previousFlying());
        viewer.setFlySpeed(session.previousFlySpeed());
        viewer.setWalkSpeed(0.2f);
        viewer.setInvulnerable(previousInvulnerable);
        viewer.getInventory().clear();
        ItemStack[] inventory = session.previousInventory();
        if (inventory != null) {
            for (int i = 0; i < inventory.length && i < viewer.getInventory().getSize(); i++) {
                viewer.getInventory().setItem(i, inventory[i]);
            }
        }
        Location previous = session.previousLocation();
        if (previous != null && previous.getWorld() != null) {
            try {
                viewer.teleport(previous);
            } catch (Exception ignored) {
                // monde deconnecte
            }
        }
    }

    private static void deleteDirectory(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder()).forEach(candidate -> {
                try {
                    Files.deleteIfExists(candidate);
                } catch (IOException ignored) {
                    // verrou Windows : sera nettoye au prochain demarrage
                }
            });
        } catch (IOException ignored) {
            // verrou Windows
        }
    }

    // ------------------------------------------------------------- accesseurs

    public ReplaySession session() {
        return session;
    }

    public ReplayData data() {
        return data;
    }

    public String replayId() {
        return replayId;
    }

    public Player viewer() {
        return viewer;
    }

    public World world() {
        return world;
    }

    public SpectatorCamera camera() {
        return camera;
    }

    public long durationMs() {
        return durationMs;
    }

    public String mapLabel() {
        String theme = data.theme == null ? "?" : data.theme;
        try {
            theme = fr.chiasse.bedwars.model.ThemeId.parse(theme).display();
        } catch (Exception ignored) {
            // thème inconnu
        }
        return theme;
    }

    public String modeLabel() {
        try {
            GameModeType type = GameModeType.parse(data.mode);
            return type.display();
        } catch (Exception exception) {
            return data.mode == null ? "?" : data.mode;
        }
    }
}
