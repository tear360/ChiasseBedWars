package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.AdminService;
import fr.chiasse.bedwars.api.ArenaService;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.BugService;
import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.api.GameService;
import fr.chiasse.bedwars.api.MapService;
import fr.chiasse.bedwars.api.MetricsService;
import fr.chiasse.bedwars.api.QueueService;
import fr.chiasse.bedwars.api.ReplayService;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;

import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/**
 * Panneau d'administration en jeu : supervision des parties, mondes, arenes,
 * generateurs, erreurs et performance, plus mode debug.
 */
public final class AdminServiceImpl implements AdminService {

    private final ChiasseBedWars plugin;
    private volatile boolean debug;
    private AdminDebugListener debugListener;

    public AdminServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.debug = plugin.config().debug();
    }

    public void start() {
        debugListener = new AdminDebugListener(this);
        PluginManager manager = Bukkit.getPluginManager();
        manager.registerEvents(debugListener, plugin);
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }

    // ------------------------------------------------------------------
    // Acces aux services (toujours null-safe)
    // ------------------------------------------------------------------

    private BwApi api() {
        return Services.ready() ? Services.api() : null;
    }

    public GameService games() {
        BwApi api = api();
        return api == null ? null : api.games();
    }

    public ArenaService arenas() {
        BwApi api = api();
        return api == null ? null : api.arenas();
    }

    public MapService maps() {
        BwApi api = api();
        return api == null ? null : api.maps();
    }

    public QueueService queues() {
        BwApi api = api();
        return api == null ? null : api.queues();
    }

    public BugService bugs() {
        BwApi api = api();
        return api == null ? null : api.bugs();
    }

    public ReplayService replays() {
        BwApi api = api();
        return api == null ? null : api.replays();
    }

    public MetricsService metrics() {
        BwApi api = api();
        return api == null ? null : api.metrics();
    }

    public Map<String, Object> metricsSnapshot() {
        MetricsService service = metrics();
        if (service == null) {
            return Map.of();
        }
        try {
            return service.snapshot();
        } catch (Exception exception) {
            return Map.of();
        }
    }

    // ------------------------------------------------------------------
    // Compteurs sures
    // ------------------------------------------------------------------

    public int activeGames() {
        try {
            GameService service = games();
            return service == null ? 0 : service.active().size();
        } catch (Exception exception) {
            return 0;
        }
    }

    public int arenaCount() {
        try {
            ArenaService service = arenas();
            return service == null ? 0 : service.all().size();
        } catch (Exception exception) {
            return 0;
        }
    }

    public int waitingPlayers() {
        try {
            QueueService service = queues();
            return service == null ? 0 : service.totalWaiting();
        } catch (Exception exception) {
            return 0;
        }
    }

    public int openBugs() {
        try {
            BugService service = bugs();
            return service == null ? 0 : service.count(BugReport.Status.OPEN);
        } catch (Exception exception) {
            return 0;
        }
    }

    public long errorCount() {
        Object value = metricsSnapshot().get("errors");
        return value instanceof Number number ? number.longValue() : 0L;
    }

    public int loadedWorlds() {
        return Bukkit.getWorlds().size();
    }

    public int privateGames() {
        int count = 0;
        try {
            GameService service = games();
            if (service != null) {
                for (GameHandle game : service.active()) {
                    if (game.variant() == fr.chiasse.bedwars.model.GameVariant.PRIVATE) {
                        count++;
                    }
                }
            }
        } catch (Exception ignored) {
            // indisponible
        }
        return count;
    }

    // ------------------------------------------------------------------
    // Utilitaires UI
    // ------------------------------------------------------------------

    public void open(Player player, Menu menu) {
        if (player == null || menu == null) {
            return;
        }
        plugin.menus().open(player, menu);
    }

    public boolean allowed(Player player) {
        return player != null && player.hasPermission("chiasse.bedwars.admin");
    }

    private boolean guard(Player player) {
        if (!allowed(player)) {
            plugin.messages().send(player, "general.no-permission");
            return false;
        }
        return true;
    }

    public void error(Player player, String context, Throwable throwable) {
        MetricsService service = metrics();
        if (service != null) {
            service.error(context, throwable);
        } else {
            plugin.getLogger().log(Level.WARNING, context, throwable);
        }
        plugin.messages().send(player, "admin.action-failed", "error",
                throwable == null ? "inconnue" : String.valueOf(throwable.getMessage()));
    }

    // ------------------------------------------------------------------
    // Action : arenes / maps
    // ------------------------------------------------------------------

    /** Cree une arene vide dans un monde d'edition et ouvre l'editeur. */
    public void createArena(Player admin) {
        if (!guard(admin)) {
            return;
        }
        ArenaService service = arenas();
        if (service == null) {
            plugin.messages().send(admin, "admin.unavailable", "feature", "arenes");
            return;
        }
        try {
            String name = "arene_" + (service.all().size() + 1) + "_" + (System.currentTimeMillis() % 10000);
            World world = service.createEditingWorld(name);
            if (world == null) {
                plugin.messages().send(admin, "admin.world-error", "world", name);
                return;
            }
            Arena arena = service.createManual(name, ThemeId.MEDIEVAL, GameModeType.SOLO, world, admin.getName());
            service.save(arena);
            admin.teleport(world.getSpawnLocation().clone().add(0.5, 1, 0.5));
            admin.setGameMode(GameMode.CREATIVE);
            plugin.messages().send(admin, "admin.arena-created", "name", arena.name);
            open(admin, new MapEditorMenu(this, arena));
        } catch (Exception exception) {
            error(admin, "admin.create-arena", exception);
        }
    }

    /** Genere une map, l'enregistre et teleporte l'admin dessus. */
    public void generateArena(Player admin, ThemeId theme, GameModeType mode) {
        if (!guard(admin)) {
            return;
        }
        MapService mapService = maps();
        ArenaService arenaService = arenas();
        if (mapService == null || arenaService == null) {
            plugin.messages().send(admin, "admin.unavailable", "feature", "mapgen");
            return;
        }
        admin.closeInventory();
        plugin.messages().send(admin, "admin.generating", "theme", theme.display());
        plugin.tasks().later(2, () -> {
            try {
                long start = System.nanoTime();
                Arena arena = mapService.generateRandom(theme, mode);
                long millis = (System.nanoTime() - start) / 1_000_000L;
                MetricsService metrics = metrics();
                if (metrics != null) {
                    metrics.timing("mapgen.admin", millis);
                }
                if (arena == null) {
                    String report = mapService.lastValidationReport();
                    plugin.messages().send(admin, "admin.generation-failed",
                            "report", report == null ? "validation impossible" : shorten(report, 220));
                    return;
                }
                arenaService.register(arena);
                arenaService.save(arena);
                Location center = arena.centerLocation();
                if (center != null) {
                    admin.teleport(center.clone().add(0, 4, 0));
                }
                plugin.messages().send(admin, "admin.generated",
                        "name", arena.name, "ms", millis, "teams", arena.teams.size());
            } catch (Exception exception) {
                error(admin, "admin.generate-arena", exception);
            }
        });
    }

    public void deleteArena(Player admin, Arena arena) {
        if (!guard(admin) || arena == null) {
            return;
        }
        ArenaService service = arenas();
        if (service == null) {
            plugin.messages().send(admin, "admin.unavailable", "feature", "arenes");
            return;
        }
        try {
            service.delete(arena.name);
            plugin.messages().send(admin, "admin.arena-deleted", "name", arena.name);
        } catch (Exception exception) {
            error(admin, "admin.delete-arena", exception);
        }
    }

    public void teleportToArena(Player admin, Arena arena) {
        if (arena == null) {
            return;
        }
        Location target = arena.centerLocation();
        if (target == null) {
            plugin.messages().send(admin, "admin.world-error", "world", String.valueOf(arena.world));
            return;
        }
        admin.teleport(target.clone().add(0, 4, 0));
    }

    public void teleportToGame(Player admin, GameHandle game) {
        if (admin == null || game == null) {
            return;
        }
        ArenaService service = arenas();
        Arena arena = service == null ? null : service.byName(game.arenaName()).orElse(null);
        Location target = arena == null ? null : arena.spectatorLocation();
        if (target == null) {
            plugin.messages().send(admin, "admin.world-error", "world", game.arenaName());
            return;
        }
        admin.setGameMode(GameMode.SPECTATOR);
        admin.teleport(target);
        plugin.messages().send(admin, "admin.teleported-game", "arena", game.arenaName());
    }

    public void stopGame(Player admin, GameHandle game) {
        if (game == null) {
            return;
        }
        GameService service = games();
        if (service == null) {
            plugin.messages().send(admin, "admin.unavailable", "feature", "parties");
            return;
        }
        try {
            service.stop(game, "arrete par " + (admin == null ? "console" : admin.getName()));
            plugin.messages().send(admin, "admin.game-stopped", "arena", game.arenaName());
        } catch (Exception exception) {
            error(admin, "admin.stop-game", exception);
        }
    }

    // ------------------------------------------------------------------
    // AdminService
    // ------------------------------------------------------------------

    @Override
    public void openPanel(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new AdminPanelMenu(this));
    }

    @Override
    public void openGames(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new ActiveGamesMenu(this, 0));
    }

    @Override
    public void openWorlds(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new WorldsMenu(this, 0));
    }

    @Override
    public void openQueues(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new QueuesMenu(this));
    }

    @Override
    public void openGenerators(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new GeneratorListMenu(this, null, 0));
    }

    @Override
    public void openErrors(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new ErrorsMenu(this));
    }

    @Override
    public void openPerformance(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        open(viewer, new PerformanceMenu(this));
    }

    @Override
    public void toggleDebug(Player viewer) {
        if (!guard(viewer)) {
            return;
        }
        debug = !debug;
        plugin.messages().send(viewer, debug ? "metrics.debug-on" : "metrics.debug-off");
        MetricsService metrics = metrics();
        if (metrics != null) {
            metrics.info("admin", "Mode debug " + (debug ? "active" : "desactive") + " par " + viewer.getName());
        }
    }

    @Override
    public boolean debug() {
        return debug;
    }

    @Override
    public void shutdown() {
        debug = false;
    }

    // ------------------------------------------------------------------
    // Divers
    // ------------------------------------------------------------------

    public void saveEverything(Player admin) {
        plugin.profiles().flush();
        ArenaService service = arenas();
        int saved = 0;
        if (service != null) {
            for (Arena arena : service.all()) {
                service.save(arena);
                saved++;
            }
        }
        plugin.messages().send(admin, "metrics.saved", "count", plugin.profiles().loaded().size());
        plugin.messages().send(admin, "admin.arenas-saved", "count", saved);
    }

    public void openBugPanel(Player admin) {
        BugService service = bugs();
        if (service == null) {
            plugin.messages().send(admin, "admin.unavailable", "feature", "bugs");
            return;
        }
        service.openPanel(admin, null);
    }

    public void sendStatus(Player admin) {
        MetricsService service = metrics();
        if (service == null) {
            plugin.messages().send(admin, "admin.unavailable", "feature", "metrics");
            return;
        }
        service.sendStatus(admin);
    }

    public void reloadConfig(Player admin) {
        try {
            plugin.config().reload();
            plugin.messages().reload();
            plugin.messages().send(admin, "admin.config-reloaded");
        } catch (Exception exception) {
            error(admin, "admin.reload-config", exception);
        }
    }

    private static String shorten(String input, int max) {
        if (input == null) {
            return "";
        }
        String flat = input.replace('\n', ' ').replace('\r', ' ').trim();
        return flat.length() <= max ? flat : flat.substring(0, max - 1) + "…";
    }

    public String summary() {
        return String.format(Locale.ROOT, "%d partie(s), %d arene(s), %d monde(s), %d en file, %d bug(s) ouvert(s)",
                activeGames(), arenaCount(), loadedWorlds(), waitingPlayers(), openBugs());
    }
}
