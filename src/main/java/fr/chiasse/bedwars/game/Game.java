package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.NamespacedKeys;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.api.ReplayRecorder;
import fr.chiasse.bedwars.api.event.BedBreakEvent;
import fr.chiasse.bedwars.api.event.GameEndEvent;
import fr.chiasse.bedwars.api.event.GameStartEvent;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameState;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.GeneratorPoint;
import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Une partie de BedWars : etats, equipes, generateurs, lits, fin de partie.
 */
public final class Game implements GameHandle {

    private final ChiasseBedWars plugin;
    private final GameServiceImpl service;
    private final String id;
    private final Arena arena;
    private final World world;
    private final GameModeType mode;
    private final GameVariant variant;
    private final GameSettings settings;
    private final long createdAt = System.currentTimeMillis();

    private final Map<TeamColor, GameTeam> teams = new LinkedHashMap<>();
    private final Map<UUID, GamePlayer> players = new LinkedHashMap<>();
    private final Set<UUID> spectators = new LinkedHashSet<>();
    private final List<GameGenerator> generators = new ArrayList<>();
    private final Set<String> generatorProtection = new LinkedHashSet<>();
    private final List<Villager> npcs = new ArrayList<>();
    private final Map<String, TeamColor> bedBlocks = new HashMap<>();
    private final BuildGuard buildGuard = new BuildGuard();
    private final Map<UUID, Long> purchaseCooldowns = new HashMap<>();
    private final GameScoreboard scoreboard;
    private final GameEvents events;
    private final CombatService combat;

    private GameState state = GameState.WAITING;
    private long startedAt;
    private long endedAt;
    private int countdown;
    private TeamColor winner;
    private BukkitTask task;
    private BukkitTask cleanupTask;
    private ReplayRecorder replay;
    private boolean bedsDestroyed;
    private long bedsDestroyAt;
    private long lastReconnectSweep;

    Game(GameServiceImpl service, ChiasseBedWars plugin, String id, Arena arena,
         GameModeType mode, GameVariant variant, GameSettings settings) {
        this.service = service;
        this.plugin = plugin;
        this.id = id;
        this.arena = arena;
        this.mode = mode;
        this.variant = variant;
        this.settings = settings;
        this.world = arena.bukkitWorld();
        this.scoreboard = new GameScoreboard(this);
        this.events = new GameEvents(this);
        this.combat = new CombatService(this);
        setupTeams();
        closeUnusedIslands();
        setupGenerators();
        collectBedBlocks();
        if (settings.autoDestroyBedsMinutes > 0) {
            bedsDestroyAt = System.currentTimeMillis() + settings.autoDestroyBedsMinutes * 60_000L;
        }
    }

    // ------------------------------------------------------------------
    // Initialisation
    // ------------------------------------------------------------------

    private void setupTeams() {
        int wanted = Math.max(1, Math.min(8, settings.teamCount));
        if (!arena.teams.isEmpty()) {
            wanted = Math.min(wanted, arena.teams.size());
        }
        // Iles utilisees : on les repartit sur tout l'anneau. Deux joueurs
        // prennent donc deux iles opposees, jamais deux voisines.
        List<ArenaTeam> chosen = new ArrayList<>();
        if (!arena.teams.isEmpty()) {
            for (int i = 0; i < wanted; i++) {
                int index = (int) ((long) i * arena.teams.size() / wanted);
                ArenaTeam candidate = arena.teams.get(Math.min(index, arena.teams.size() - 1));
                if (!chosen.contains(candidate)) {
                    chosen.add(candidate);
                }
            }
            wanted = chosen.size();
        }
        List<TeamColor> colors = TeamColor.balanced(wanted);
        for (int i = 0; i < wanted; i++) {
            TeamColor color = colors.get(i);
            ArenaTeam arenaTeam = null;
            if (!chosen.isEmpty()) {
                arenaTeam = chosen.get(i);
                if (arenaTeam.color != null) {
                    try {
                        color = TeamColor.valueOf(arenaTeam.color.toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ignored) {
                        // couleur inconnue : on garde la couleur equilibree
                    }
                }
            }
            Location spawn = arenaTeam != null ? arenaTeam.spawnLocation(world) : null;
            if (spawn == null) {
                spawn = fallbackSpawn(i, wanted);
            }
            GameTeam team = new GameTeam(color, spawn);
            if (arenaTeam != null) {
                team.bed(arenaTeam.bedLocation(world));
            }
            if (team.bed() == null && arena.teamBeds) {
                team.bed(spawn == null ? null : spawn.clone().add(3, 0, 0));
            }
            team.bedAlive(arena.teamBeds && team.bed() != null);
            teams.put(color, team);
        }
    }

    /**
     * Iles sans joueur : on retire les lits, sinon la carte affiche des lits
     * fantomes et les joueurs croient qu'il y a des adversaires partout.
     */
    private void closeUnusedIslands() {
        if (world == null) {
            return;
        }
        int closed = 0;
        for (ArenaTeam arenaTeam : arena.teams) {
            TeamColor color = arenaTeam == null ? null : arenaTeam.teamColor();
            if (color != null && teams.containsKey(color)) {
                continue;
            }
            Location bed = arenaTeam == null ? null : arenaTeam.bedLocation(world);
            if (bed == null) {
                continue;
            }
            closed++;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Block block = world.getBlockAt(bed.getBlockX() + dx,
                                bed.getBlockY() + dy, bed.getBlockZ() + dz);
                        if (block.getType().name().endsWith("_BED")) {
                            block.setType(Material.AIR, false);
                        }
                    }
                }
            }
        }
        if (closed > 0) {
            plugin.getLogger().info("Iles fermees: " + closed + " (" + teams.size()
                    + " equipe(s) pour " + settings.teamCount + ")");
        }
        double minGap = Double.MAX_VALUE;
        List<Location> beds = new ArrayList<>();
        for (GameTeam team : teams.values()) {
            if (team.bed() != null) {
                beds.add(team.bed());
            }
        }
        for (int i = 0; i < beds.size(); i++) {
            for (int j = i + 1; j < beds.size(); j++) {
                minGap = Math.min(minGap, beds.get(i).distance(beds.get(j)));
            }
        }
        if (minGap != Double.MAX_VALUE) {
            plugin.getLogger().info(String.format("Ecart minimal entre deux lits : %.1f blocs", minGap));
        }
    }

    private Location fallbackSpawn(int index, int total) {
        Location center = arena.centerLocation();
        if (center == null) {
            center = world == null ? null : world.getSpawnLocation();
        }
        if (center == null) {
            return null;
        }
        double radius = Math.max(30, (arena.maxX - arena.minX) / 3.0);
        double angle = (2 * Math.PI / Math.max(1, total)) * index;
        Location spawn = center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
        spawn.setY(Math.max(spawn.getY(), world != null ? world.getMinHeight() + 5 : spawn.getY()));
        return spawn;
    }

    private void setupGenerators() {
        if (world == null) {
            return;
        }
        Set<String> loaded = new LinkedHashSet<>();
        // Generateurs centraux (diamant / emeraude).
        for (GeneratorPoint point : arena.generators) {
            addGenerator(point, null, loaded);
        }
        // Les generateurs d'equipe sont stockes dans ArenaTeam, pas dans
        // Arena.generators : sans cette boucle, le fer et l'or n'apparaissaient
        // jamais en jeu.
        for (ArenaTeam arenaTeam : arena.teams) {
            if (arenaTeam == null || arenaTeam.generators == null) {
                continue;
            }
            TeamColor color = arenaTeam.teamColor();
            if (color != null && !teams.containsKey(color)) {
                continue; // ile fermee : pas de generateur fantome
            }
            for (GeneratorPoint point : arenaTeam.generators) {
                addGenerator(point, color, loaded);
            }
        }
        // Filet de securite pour les anciennes arenes / maps manuelles.
        for (GameTeam team : teams.values()) {
            ensureGenerator(team, GeneratorType.IRON, loaded, 3);
            ensureGenerator(team, GeneratorType.GOLD, loaded, -3);
        }
        ensureCenterGenerator(GeneratorType.DIAMOND, loaded);
        ensureCenterGenerator(GeneratorType.EMERALD, loaded);
    }

    private void addGenerator(GeneratorPoint point, TeamColor fallbackTeam, Set<String> loaded) {
        if (point == null) {
            return;
        }
        Location location = point.toLocation(world);
        if (location == null) {
            return;
        }
        TeamColor team = point.team == null || point.team.isBlank()
                ? fallbackTeam : TeamColor.parse(point.team);
        String descriptor = (team == null ? "center" : team.name()) + ":" + point.type.name();
        if (!loaded.add(descriptor + "@" + BuildGuard.key(location))) {
            return;
        }
        generators.add(new GameGenerator(this, point.type, location, team));
        generatorProtection.add(BuildGuard.key(location));
    }

    private boolean hasGenerator(TeamColor team, GeneratorType type) {
        for (GameGenerator generator : generators) {
            if (generator.type() == type && generator.team() == team) {
                return true;
            }
        }
        return false;
    }

    private void ensureGenerator(GameTeam team, GeneratorType type, Set<String> loaded, int side) {
        if (team == null || team.spawn() == null || hasGenerator(team.color(), type)) {
            return;
        }
        Location location = generatorSpot(team.spawn(), side);
        if (location == null) {
            return;
        }
        prepareGeneratorBlock(location, team.color());
        GeneratorPoint point = new GeneratorPoint(type,
                fr.chiasse.bedwars.model.SerializableLocation.of(location), team.color().name());
        addGenerator(point, team.color(), loaded);
    }

    private void ensureCenterGenerator(GeneratorType type, Set<String> loaded) {
        if (hasGenerator(null, type)) {
            return;
        }
        Location center = arena.centerLocation();
        if (center == null) {
            return;
        }
        Location location = center.clone().add(type == GeneratorType.DIAMOND ? 2 : -2, 0, 0);
        prepareGeneratorBlock(location, null);
        GeneratorPoint point = new GeneratorPoint(type,
                fr.chiasse.bedwars.model.SerializableLocation.of(location), null);
        addGenerator(point, null, loaded);
    }

    private Location generatorSpot(Location spawn, int side) {
        Location center = arena.centerLocation();
        Vector direction = center == null ? new Vector(0, 0, 1)
                : center.toVector().subtract(spawn.toVector()).setY(0);
        if (direction.lengthSquared() < 0.01) {
            direction = new Vector(0, 0, 1);
        }
        direction.normalize();
        Vector perpendicular = new Vector(-direction.getZ(), 0, direction.getX());
        Location target = spawn.clone().add(perpendicular.multiply(side));
        target.setY(spawn.getY());
        for (int radius = 0; radius <= 2; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Location candidate = target.clone().add(dx, 0, dz);
                    if (candidate.getBlock().getType().isAir()
                            && candidate.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) {
                        return candidate;
                    }
                }
            }
        }
        return target;
    }

    private void prepareGeneratorBlock(Location location, TeamColor team) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        Block ground = location.clone().subtract(0, 1, 0).getBlock();
        if (!ground.getType().isSolid()) {
            ground.setType(team == null ? Material.SMOOTH_STONE : team.wool(), false);
        }
        location.getBlock().setType(Material.AIR, false);
        location.clone().add(0, 1, 0).getBlock().setType(Material.AIR, false);
    }

    /** Repere les deux blocs de chaque lit d'equipe. */
    private void collectBedBlocks() {
        for (GameTeam team : teams.values()) {
            Location bed = team.bed();
            if (bed == null || bed.getWorld() == null) {
                continue;
            }
            Block block = bed.getBlock();
            List<Block> found = new ArrayList<>();
            if (block.getType().name().endsWith("_BED")) {
                found.add(block);
                if (block.getBlockData() instanceof Bed data) {
                    BlockFace facing = data.getFacing();
                    if (!data.getPart().name().equals("HEAD")) {
                        Block head = block.getRelative(facing);
                        if (head.getType() == block.getType()) {
                            found.add(head);
                        }
                    } else {
                        Block foot = block.getRelative(facing.getOppositeFace());
                        if (foot.getType() == block.getType()) {
                            found.add(foot);
                        }
                    }
                }
            }
            if (found.isEmpty()) {
                for (int dx = -2; dx <= 2 && found.isEmpty(); dx++) {
                    for (int dy = -1; dy <= 1 && found.isEmpty(); dy++) {
                        for (int dz = -2; dz <= 2 && found.isEmpty(); dz++) {
                            Block candidate = block.getRelative(dx, dy, dz);
                            if (candidate.getType().name().endsWith("_BED")) {
                                found.add(candidate);
                            }
                        }
                    }
                }
            }
            for (Block bedBlock : found) {
                String key = BuildGuard.key(bedBlock);
                team.bedBlocks().add(key);
                bedBlocks.put(key, team.color());
            }
            if (!found.isEmpty()) {
                team.bed(found.get(0).getLocation());
            }
        }
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    void begin() {
        if (world == null) {
            plugin.getLogger().warning("Partie " + id + " annulee : monde introuvable.");
            state = GameState.STOPPED;
            try {
                BwApi api = api();
                if (api != null && api.arenas() != null) {
                    api.arenas().release(arena);
                }
            } catch (Exception ignored) {
                // liberation best-effort
            }
            service.remove(this);
            return;
        }
        ensureSpawnPlatforms();
        rebalanceTeams();
        spawnNpcs();
        plugin.getLogger().info("Partie " + id + " : " + generators.size()
                + " generateur(s), " + npcs.size() + " villageois.");
        for (GameGenerator generator : generators) {
            generator.start();
        }
        events.start();
        applyTeams();
        startReplay();
        countdown = Math.max(3, settings.startingCountdownSeconds);
        state = GameState.STARTING;
        if (task != null) {
            task.cancel();
            task = null;
        }
        task = plugin.tasks().timer(0L, 20L, this::tick);
        broadcastKey("gui.game.start.countdown", "seconds", countdown);
    }

    private void ensureSpawnPlatforms() {
        for (GameTeam team : teams.values()) {
            Location spawn = team.spawn();
            if (spawn == null || world == null) {
                continue;
            }
            Block below = spawn.clone().subtract(0, 1, 0).getBlock();
            if (below.getType() == Material.AIR) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        Block block = below.getRelative(dx, 0, dz);
                        if (block.getType() == Material.AIR) {
                            block.setType(team.color().wool(), false);
                        }
                    }
                }
            }
            spawn.setY(spawn.getY() + 0.1);
        }
    }

    /**
     * Repartit les joueurs en gardant les membres d'une party dans la meme
     * equipe, puis equilibre les tailles.
     */
    void rebalanceTeams() {
        for (GameTeam team : teams.values()) {
            team.members().clear();
        }
        List<List<GamePlayer>> groups = new ArrayList<>();
        for (GamePlayer gp : players.values()) {
            List<GamePlayer> target = null;
            for (List<GamePlayer> group : groups) {
                if (sameParty(group.get(0), gp)) {
                    target = group;
                    break;
                }
            }
            if (target == null) {
                target = new ArrayList<>();
                groups.add(target);
            }
            target.add(gp);
        }
        groups.sort((a, b) -> Integer.compare(b.size(), a.size()));
        List<GameTeam> ordered = new ArrayList<>(teams.values());
        int maxSize = Math.max(1, settings.teamSize);
        for (List<GamePlayer> group : groups) {
            ordered.sort((a, b) -> Integer.compare(a.size(), b.size()));
            GameTeam best = null;
            for (GameTeam team : ordered) {
                if (team.size() + group.size() <= maxSize) {
                    best = team;
                    break;
                }
            }
            if (best == null) {
                for (GameTeam team : ordered) {
                    if (team.size() < maxSize) {
                        best = team;
                        break;
                    }
                }
            }
            if (best == null) {
                best = ordered.get(0);
            }
            for (GamePlayer gp : group) {
                if (best.size() >= maxSize && best.members().isEmpty()) {
                    break;
                }
                best.addMember(gp.uuid());
                gp.team(best.color());
            }
        }
    }

    private boolean sameParty(GamePlayer first, GamePlayer second) {
        if (first == null || second == null || first.uuid().equals(second.uuid())) {
            return true;
        }
        try {
            BwApi api = api();
            if (api == null || api.parties() == null) {
                return false;
            }
            return api.parties().sameParty(first.uuid(), second.uuid());
        } catch (Exception ignored) {
            return false;
        }
    }

    private void applyTeams() {
        for (UUID uuid : new ArrayList<>(players.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) {
                continue;
            }
            GameTeam team = teamOf(uuid);
            Location target = team != null && team.spawn() != null ? team.spawn() : arena.spectatorLocation();
            if (target != null) {
                player.teleport(target);
            }
            player.setGameMode(GameMode.ADVENTURE);
            scoreboard.apply(player);
        }
    }

    private void start() {
        if (state != GameState.STARTING) {
            return;
        }
        state = GameState.RUNNING;
        startedAt = System.currentTimeMillis();
        for (GamePlayer gp : new ArrayList<>(players.values())) {
            Player player = Bukkit.getPlayer(gp.uuid());
            if (player == null) {
                continue;
            }
            spawnPlayer(player, gp, true);
        }
        broadcastKey("gui.game.start.go");
        playSoundAll(Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1.2f);
        for (Player player : onlinePlayers()) {
            player.sendTitle(message(player, "gui.game.start.title"),
                    message(player, "gui.game.start.subtitle"), 10, 40, 10);
        }
        Bukkit.getPluginManager().callEvent(new GameStartEvent(this));
        logReplay("game_start", mode.name() + ":" + arena.theme);
    }

    private void tick() {
        if (state == GameState.STARTING) {
            countdown--;
            if (countdown == 30 || countdown == 20 || countdown == 15 || countdown == 10
                    || countdown == 5 || countdown == 3 || countdown == 2 || countdown == 1) {
                broadcastKey("gui.game.countdown", "seconds", countdown);
                playSoundAll(Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1f);
            }
            if (countdown <= 0) {
                start();
            }
            return;
        }
        if (!state.active()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (GameGenerator generator : generators) {
            generator.tick(1.0);
        }
        tickRespawns(now);
        events.tick();
        if (now - lastReconnectSweep > 5000) {
            lastReconnectSweep = now;
            sweepDisconnected(now);
        }
        if (!bedsDestroyed && bedsDestroyAt > 0 && now >= bedsDestroyAt) {
            bedsDestroyed = true;
            destroyAllBeds("Destruction automatique des lits");
        }
        if (settings.suddenDeath && settings.deathmatchMinutes > 0 && state == GameState.RUNNING
                && now - startedAt > settings.deathmatchMinutes * 60_000L) {
            state = GameState.DEATHMATCH;
            events.enableSuddenDeath();
            broadcastKey("gui.game.sudden-death");
        }
        if (settings.maxDurationMinutes > 0 && now - startedAt > settings.maxDurationMinutes * 60_000L) {
            endByScore("temps écoulé");
            return;
        }
        scoreboard.updateAll();
        recordReplayPositions();
        checkEnd();
    }

    private void tickRespawns(long now) {
        for (GamePlayer gp : new ArrayList<>(players.values())) {
            if (gp.spectator() || gp.eliminated() || gp.alive() || gp.respawnAt() <= 0) {
                continue;
            }
            if (now < gp.respawnAt()) {
                Player player = Bukkit.getPlayer(gp.uuid());
                if (player != null) {
                    long seconds = Math.max(0, (gp.respawnAt() - now + 999) / 1000);
                    player.sendActionBar(Text.c(message(player, "gui.game.respawn.countdown",
                            "seconds", seconds)));
                }
                continue;
            }
            Player player = Bukkit.getPlayer(gp.uuid());
            if (player == null) {
                continue;
            }
            gp.respawnAt(0);
            GameTeam team = teamOf(gp.uuid());
            player.setGameMode(GameMode.SURVIVAL);
            if (team != null && team.spawn() != null) {
                player.teleport(team.spawn());
            }
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            player.setFireTicks(0);
            player.setInvulnerable(true);
            plugin.tasks().laterSeconds(Math.max(0, plugin.config().decimal(
                    "gameplay.respawn-invulnerability-seconds", 2.0)), () -> {
                if (player.isOnline()) {
                    player.setInvulnerable(false);
                }
            });
            giveKit(player, gp);
            gp.alive(true);
            gp.spectator(false);
            player.sendTitle(message(player, "gui.game.respawn.title"),
                    message(player, "gui.game.respawn.subtitle"), 5, 30, 10);
        }
    }

    private void sweepDisconnected(long now) {
        long window = plugin.config().seconds("gameplay.reconnect-window-seconds", 180) * 1000L;
        for (GamePlayer gp : new ArrayList<>(players.values())) {
            if (!gp.disconnected()) {
                continue;
            }
            if (now - gp.disconnectedAt() > window) {
                gp.abandoned(true);
                gp.eliminated(true);
                gp.spectator(true);
                gp.disconnectedAt(0);
                broadcastKey("gui.game.abandoned", "player", gp.name());
                checkEnd();
            }
        }
    }

    // ------------------------------------------------------------------
    // Joueurs
    // ------------------------------------------------------------------

    private void spawnPlayer(Player player, GamePlayer gp, boolean fresh) {
        GameTeam team = teamOf(gp.uuid());
        if (team != null && team.spawn() != null) {
            player.teleport(team.spawn());
        }
        player.setGameMode(GameMode.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        player.setSaturation(20f);
        if (fresh) {
            player.getInventory().clear();
        }
        giveKit(player, gp);
        scoreboard.apply(player);
        player.setInvulnerable(true);
        plugin.tasks().laterSeconds(Math.max(0, plugin.config().decimal(
                "gameplay.respawn-invulnerability-seconds", 2.0)), () -> {
            if (player.isOnline()) {
                player.setInvulnerable(false);
            }
        });
    }

    void giveKit(Player player, GamePlayer gp) {
        if (player == null) {
            return;
        }
        TeamColor color = gp.team() == null ? TeamColor.RED : gp.team();
        ItemStack[] armor = new ItemStack[4];
        Material[] types = {Material.LEATHER_BOOTS, Material.LEATHER_LEGGINGS,
                Material.LEATHER_CHESTPLATE, Material.LEATHER_HELMET};
        for (int i = 0; i < types.length; i++) {
            ItemStack piece = new ItemStack(types[i]);
            if (piece.getItemMeta() instanceof LeatherArmorMeta meta) {
                Color rgb = color.dye().getColor();
                meta.setColor(rgb);
                piece.setItemMeta(meta);
            }
            armor[i] = piece;
        }
        ItemStack[] current = player.getInventory().getArmorContents();
        ItemStack[] updated = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            boolean keep = current != null && i < current.length && current[i] != null
                    && current[i].getType() != Material.AIR;
            updated[i] = keep ? current[i] : armor[i];
        }
        player.getInventory().setArmorContents(updated);
        ItemStack hand = player.getInventory().getItem(0);
        if (hand == null || !hand.getType().name().endsWith("_SWORD")) {
            player.getInventory().setItem(0, new ItemStack(Material.WOODEN_SWORD));
        }
        if (player.getInventory().getItem(1) == null) {
            player.getInventory().setItem(1, new ItemStack(color.wool(), 16));
        }
        player.getInventory().setItem(8, Items.make(Material.COMPASS,
                message(player, "gui.game.item.shop"),
                message(player, "gui.game.item.shop-lore")));
        player.getInventory().setItem(7, Items.make(Material.NETHER_STAR,
                message(player, "gui.game.item.upgrades"),
                message(player, "gui.game.item.upgrades-lore")));
        Upgrades.apply(player, teamOf(gp.uuid()));
    }

    void addPlayerToGame(Player player, boolean spectatorJoin) {
        UUID uuid = player.getUniqueId();
        if (players.containsKey(uuid)) {
            return;
        }
        if (spectatorJoin || state.active() || state == GameState.ENDING) {
            spectators.add(uuid);
            player.setGameMode(GameMode.SPECTATOR);
            Location location = arena.spectatorLocation();
            if (location != null) {
                player.teleport(location);
            }
            sendKey(player, "gui.game.spectator-join");
            return;
        }
        GamePlayer gp = new GamePlayer(uuid, player.getName());
        players.put(uuid, gp);
        assignTeam(gp);
        player.setGameMode(GameMode.ADVENTURE);
        Location spawn = teamOf(uuid) != null ? teamOf(uuid).spawn() : arena.spectatorLocation();
        if (spawn != null) {
            player.teleport(spawn);
        }
        player.getInventory().clear();
        if (state == GameState.WAITING || state == GameState.STARTING) {
            sendKey(player, "gui.game.joined");
        }
        scoreboard.apply(player);
        checkStartConditions();
    }

    private void checkStartConditions() {
        if (state != GameState.WAITING || task != null) {
            return;
        }
        int min = Math.max(1, plugin.config().integer("gameplay.min-players", 2));
        if (players.size() >= min) {
            state = GameState.STARTING;
            countdown = Math.max(3, settings.startingCountdownSeconds);
            task = plugin.tasks().timer(0L, 20L, this::tick);
            broadcastKey("gui.game.enough-players", "seconds", countdown);
        }
    }

    private void assignTeam(GamePlayer gp) {
        List<GameTeam> ordered = new ArrayList<>(teams.values());
        ordered.sort((a, b) -> Integer.compare(a.size(), b.size()));
        int maxSize = Math.max(1, settings.teamSize);
        for (GameTeam team : ordered) {
            if (team.size() < maxSize) {
                team.addMember(gp.uuid());
                gp.team(team.color());
                return;
            }
        }
        GameTeam fallback = ordered.isEmpty() ? null : ordered.get(0);
        if (fallback != null) {
            fallback.addMember(gp.uuid());
            gp.team(fallback.color());
        }
    }

    private void removeInternal(UUID uuid, boolean quit) {
        GamePlayer gp = players.get(uuid);
        if (gp == null) {
            if (spectators.remove(uuid)) {
                Player spectator = Bukkit.getPlayer(uuid);
                if (spectator != null) {
                    scoreboard.clear(spectator);
                    spectator.setGameMode(GameMode.SURVIVAL);
                    sendToLobby(spectator);
                }
            }
            return;
        }
        if (quit && state.active() && !gp.eliminated() && !gp.spectator()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                gp.snapshot(player);
            }
            gp.disconnectedAt(System.currentTimeMillis());
            gp.alive(false);
            broadcastKey("gui.game.disconnected", "player", gp.name());
            return;
        }
        GameTeam team = teamOf(uuid);
        if (team != null) {
            team.removeMember(uuid);
        }
        players.remove(uuid);
        spectators.remove(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            scoreboard.clear(player);
            player.setGameMode(GameMode.SURVIVAL);
            player.getInventory().clear();
            player.setHealth(Math.min(20.0, player.getMaxHealth()));
            player.setInvulnerable(false);
            sendToLobby(player);
        }
        checkEnd();
    }

    /** Reconnexion d'un joueur deconnecte pendant la partie. */
    public boolean reconnect(Player player) {
        if (player == null) {
            return false;
        }
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp == null || gp.eliminated()) {
            return false;
        }
        if (!gp.disconnected()) {
            combat.restore(player, gp);
            return true;
        }
        if (!state.active()) {
            return false;
        }
        long window = plugin.config().seconds("gameplay.reconnect-window-seconds", 180) * 1000L;
        if (System.currentTimeMillis() - gp.disconnectedAt() > window) {
            gp.abandoned(true);
            gp.eliminated(true);
            gp.spectator(true);
            gp.disconnectedAt(0);
            checkEnd();
            return false;
        }
        gp.disconnectedAt(0);
        gp.alive(!gp.spectator());
        combat.restore(player, gp);
        broadcastKey("gui.game.reconnected", "player", player.getName());
        return true;
    }

    private void sendToLobby(Player player) {
        try {
            BwApi api = api();
            if (api != null && api.lobby() != null) {
                api.lobby().send(player);
                return;
            }
        } catch (Exception ignored) {
            // lobby indisponible
        }
        if (!Bukkit.getWorlds().isEmpty()) {
            player.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
        }
    }

    // ------------------------------------------------------------------
    // Fin de partie
    // ------------------------------------------------------------------

    void checkEnd() {
        if (!state.active() || endedAt > 0) {
            return;
        }
        List<GameTeam> alive = new ArrayList<>();
        for (GameTeam team : teams.values()) {
            if (teamAlive(team)) {
                alive.add(team);
            }
        }
        if (alive.size() <= 1) {
            end(alive.isEmpty() ? null : alive.get(0).color(), "elimination");
        }
    }

    void endByScore(String reason) {
        TeamColor best = null;
        int bestScore = Integer.MIN_VALUE;
        for (GameTeam team : teams.values()) {
            int score = 0;
            for (UUID member : team.members()) {
                GamePlayer gp = players.get(member);
                if (gp == null) {
                    continue;
                }
                score += gp.kills() * 3 + gp.bedsBroken() * 5 + (gp.alive() ? 10 : 0);
            }
            if (team.bedAlive()) {
                score += 15;
            }
            if (score > bestScore) {
                bestScore = score;
                best = team.color();
            }
        }
        end(best, reason);
    }

    void end(TeamColor winnerTeam, String reason) {
        if (state == GameState.ENDING || state == GameState.STOPPED) {
            return;
        }
        this.winner = winnerTeam;
        this.state = GameState.ENDING;
        this.endedAt = System.currentTimeMillis();
        if (task != null) {
            task.cancel();
            task = null;
        }
        GameSummary summary = buildSummary(reason);
        for (GamePlayer gp : players.values()) {
            Player player = Bukkit.getPlayer(gp.uuid());
            if (player == null) {
                continue;
            }
            boolean won = gp.team() != null && gp.team() == winnerTeam;
            player.sendTitle(
                    message(player, won ? "gui.game.end.victory-title" : "gui.game.end.defeat-title"),
                    message(player, won ? "gui.game.end.victory-subtitle" : "gui.game.end.defeat-subtitle"),
                    10, 70, 20);
            player.playSound(player.getLocation(), won ? Sound.UI_TOAST_CHALLENGE_COMPLETE
                    : Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            player.setInvulnerable(true);
            scoreboard.clear(player);
        }
        Bukkit.getPluginManager().callEvent(new GameEndEvent(this, summary));
        logReplay("game_end", winnerTeam == null ? "draw" : winnerTeam.name());
        try {
            BwApi api = api();
            if (api != null && api.stats() != null) {
                api.stats().applyResult(summary);
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Application des statistiques impossible : " + exception.getMessage());
        }
        try {
            BwApi api = api();
            if (api != null && api.victory() != null) {
                api.victory().present(summary, new ArrayList<>(players.keySet()));
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Presentation de victoire indisponible : " + exception.getMessage());
        }
        finishReplay(summary);
        cleanupTask = plugin.tasks().laterSeconds(12, this::cleanup);
    }

    private GameSummary buildSummary(String reason) {
        GameSummary summary = new GameSummary();
        summary.gameId = id;
        summary.arena = arena.name;
        summary.theme = arena.theme;
        summary.mode = mode.name();
        summary.variant = variant.name();
        summary.winnerTeam = winner == null ? null : winner.name();
        summary.endReason = reason;
        summary.startedAt = startedAt <= 0 ? System.currentTimeMillis() : startedAt;
        summary.endedAt = System.currentTimeMillis();
        summary.ranked = variant == GameVariant.RATED;
        try {
            BwApi api = api();
            summary.season = api == null || api.stats() == null ? 1 : api.stats().season();
        } catch (Exception ignored) {
            summary.season = 1;
        }
        for (GamePlayer gp : players.values()) {
            PlayerResult result = new PlayerResult(gp.uuid(), gp.name(),
                    gp.team() == null ? null : gp.team().name());
            result.winner = gp.team() != null && gp.team() == winner;
            result.kills = gp.kills();
            result.deaths = gp.deaths();
            result.finalKills = gp.finalKills();
            result.bedsBroken = gp.bedsBroken();
            result.resources = gp.resources();
            result.damageDealt = gp.damageDealt();
            result.blocksPlaced = gp.blocksPlaced();
            result.playtimeSeconds = gp.playtimeSeconds();
            result.placement = result.winner ? 1 : 2;
            summary.players.add(result);
        }
        return summary;
    }

    private void cleanup() {
        removeNpcs();
        for (GameGenerator generator : generators) {
            generator.stop();
        }
        if (world != null) {
            for (Entity entity : new ArrayList<>(world.getEntities())) {
                if (entity instanceof Item || entity instanceof ArmorStand) {
                    entity.remove();
                }
            }
        }
        for (UUID uuid : new ArrayList<>(players.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                scoreboard.clear(player);
                player.setGameMode(GameMode.SURVIVAL);
                player.getInventory().clear();
                player.setInvulnerable(false);
                player.setHealth(Math.min(20.0, player.getMaxHealth()));
                player.setFireTicks(0);
                sendToLobby(player);
            }
        }
        for (UUID uuid : new ArrayList<>(spectators)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                scoreboard.clear(player);
                player.setGameMode(GameMode.SURVIVAL);
                sendToLobby(player);
            }
        }
        state = GameState.STOPPED;
        if (task != null) {
            task.cancel();
            task = null;
        }
        buildGuard.clear();
        players.clear();
        spectators.clear();
        try {
            BwApi api = api();
            if (api != null && api.arenas() != null) {
                api.arenas().release(arena);
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Liberation de l'arene impossible : " + exception.getMessage());
        }
        service.remove(this);
    }

    // ------------------------------------------------------------------
    // Lits
    // ------------------------------------------------------------------

    void destroyBed(GameTeam team, Player breaker) {
        if (team == null || !team.bedAlive()) {
            return;
        }
        team.bedAlive(false);
        for (String key : new ArrayList<>(team.bedBlocks())) {
            bedBlocks.remove(key);
            String[] parts = key.split(":");
            if (parts.length == 4) {
                try {
                    World bedWorld = Bukkit.getWorld(parts[0]);
                    if (bedWorld != null) {
                        Block block = bedWorld.getBlockAt(Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                        block.setType(Material.AIR, false);
                        bedWorld.spawnParticle(Particle.EXPLOSION, block.getLocation().add(0.5, 0.5, 0.5), 6, 0.3, 0.3, 0.3, 0);
                    }
                } catch (NumberFormatException ignored) {
                    // cle invalide
                }
            }
        }
        team.bedBlocks().clear();
        if (breaker != null) {
            GamePlayer gp = players.get(breaker.getUniqueId());
            if (gp != null) {
                gp.addBed();
            }
            broadcastKey("gui.game.bed.broadcast", "team", team.colored(), "player", breaker.getName());
            playSoundAll(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f, 1.2f);
            for (Player player : onlinePlayers()) {
                player.sendTitle(message(player, "gui.game.bed.title"),
                        message(player, "gui.game.bed.subtitle", "team", team.colored()), 5, 40, 10);
            }
            try {
                Bukkit.getPluginManager().callEvent(new BedBreakEvent(this, breaker.getUniqueId(), team.color()));
            } catch (Exception ignored) {
                // evenement non bloquant
            }
            logReplay("bed_break", team.color().name() + ":" + breaker.getName());
        }
        GamePlayer victim = null;
        for (UUID member : team.members()) {
            GamePlayer candidate = players.get(member);
            if (candidate != null && !candidate.eliminated()) {
                victim = candidate;
                break;
            }
        }
        if (victim != null) {
            Player player = Bukkit.getPlayer(victim.uuid());
            if (player != null) {
                sendKey(player, "gui.game.bed.own-destroyed");
            }
        }
    }

    void destroyAllBeds(String reason) {
        for (GameTeam team : teams.values()) {
            if (team.bedAlive()) {
                team.bedAlive(false);
                for (String key : new ArrayList<>(team.bedBlocks())) {
                    bedBlocks.remove(key);
                    String[] parts = key.split(":");
                    if (parts.length == 4) {
                        try {
                            World bedWorld = Bukkit.getWorld(parts[0]);
                            if (bedWorld != null) {
                                bedWorld.getBlockAt(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                                        Integer.parseInt(parts[3])).setType(Material.AIR, false);
                            }
                        } catch (NumberFormatException ignored) {
                            // ignore
                        }
                    }
                }
                team.bedBlocks().clear();
            }
        }
        broadcastKey("gui.game.bed.all-destroyed");
        playSoundAll(Sound.ENTITY_ENDER_DRAGON_GROWL, 0.8f, 0.8f);
        logReplay("beds_destroyed", reason);
    }

    TeamColor bedOwner(Block block) {
        if (block == null) {
            return null;
        }
        return bedBlocks.get(BuildGuard.key(block));
    }

    // ------------------------------------------------------------------
    // Acces et utilitaires
    // ------------------------------------------------------------------

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public GameSettings settings() {
        return settings;
    }

    public GameEvents events() {
        return events;
    }

    public GameScoreboard scoreboard() {
        return scoreboard;
    }

    public CombatService combat() {
        return combat;
    }

    public BuildGuard buildGuard() {
        return buildGuard;
    }

    public World world() {
        return world;
    }

    public Arena arena() {
        return arena;
    }

    public GamePlayer player(UUID uuid) {
        return players.get(uuid);
    }

    public List<GamePlayer> allPlayers() {
        return new ArrayList<>(players.values());
    }

    public Map<TeamColor, GameTeam> teams() {
        return teams;
    }

    public GameTeam team(TeamColor color) {
        return color == null ? null : teams.get(color);
    }

    public GameTeam teamOf(UUID uuid) {
        GamePlayer gp = players.get(uuid);
        return gp == null || gp.team() == null ? null : teams.get(gp.team());
    }

    public boolean teamAlive(GameTeam team) {
        if (team == null) {
            return false;
        }
        for (UUID member : team.members()) {
            GamePlayer gp = players.get(member);
            if (gp != null && !gp.eliminated() && !gp.abandoned()) {
                return true;
            }
        }
        return false;
    }

    public int teamUpgrade(TeamColor color, String key) {
        GameTeam team = teams.get(color);
        return team == null ? 0 : team.upgrade(key);
    }

    public double generatorSpeedMultiplier(GeneratorType type) {
        return events.generatorMultiplier(type);
    }

    public int generatorCap() {
        return Math.max(8, plugin.config().integer("gameplay.generator.max-per-type", 48));
    }

    public double configuredGeneratorSeconds(GeneratorType type) {
        return plugin.config().decimal("gameplay.generator." + type.configKey(), type.baseSeconds());
    }

    public Location center() {
        return arena.centerLocation();
    }

    public String clock() {
        long seconds = startedAt <= 0 ? 0 : (System.currentTimeMillis() - startedAt) / 1000;
        return TimeUtil.clock(seconds);
    }

    public boolean canPurchase(Player player) {
        long now = System.currentTimeMillis();
        Long last = purchaseCooldowns.get(player.getUniqueId());
        if (last != null && now - last < 150) {
            return false;
        }
        purchaseCooldowns.put(player.getUniqueId(), now);
        return true;
    }

    public void announce(String message, Sound sound) {
        broadcast(message);
        playSoundAll(sound, 0.9f, 1f);
    }

    public void announceTeam(TeamColor color, String message, Sound sound) {
        GameTeam team = teams.get(color);
        if (team == null) {
            return;
        }
        for (UUID member : team.members()) {
            Player player = Bukkit.getPlayer(member);
            if (player != null) {
                player.sendMessage(Text.c("&8[&cBW&8] &r" + message));
                if (sound != null) {
                    player.playSound(player.getLocation(), sound, 0.9f, 1f);
                }
            }
        }
    }

    public void broadcast(String message) {
        for (Player player : onlinePlayers()) {
            player.sendMessage(Text.c("&8[&cBW&8] &r" + message));
        }
    }

    /** Message traduit pour un joueur donne. */
    public String message(Player player, String key, Object... placeholders) {
        return plugin.messages().get(plugin.messages().languageOf(player), key, placeholders);
    }

    /** Envoie un message cle a un joueur, dans sa langue. */
    public void sendKey(Player player, String key, Object... placeholders) {
        if (player != null) {
            player.sendMessage(Text.c("&8[&cBW&8] &r" + message(player, key, placeholders)));
        }
    }

    /** Diffusion traduite : chaque destinataire recoit sa langue. */
    public void broadcastKey(String key, Object... placeholders) {
        for (Player player : onlinePlayers()) {
            player.sendMessage(Text.c("&8[&cBW&8] &r" + message(player, key, placeholders)));
        }
    }

    public void announceKey(String key, Sound sound, Object... placeholders) {
        broadcastKey(key, placeholders);
        playSoundAll(sound, 0.9f, 1f);
    }

    public void announceTeamKey(TeamColor color, String key, Sound sound, Object... placeholders) {
        GameTeam team = teams.get(color);
        if (team == null) {
            return;
        }
        for (UUID member : team.members()) {
            Player player = Bukkit.getPlayer(member);
            if (player == null) {
                continue;
            }
            player.sendMessage(Text.c("&8[&cBW&8] &r" + message(player, key, placeholders)));
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 0.9f, 1f);
            }
        }
    }

    private void playSoundAll(Sound sound, float volume, float pitch) {
        if (sound == null) {
            return;
        }
        for (Player player : onlinePlayers()) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    private List<Player> onlinePlayers() {
        List<Player> online = new ArrayList<>();
        for (UUID uuid : players.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                online.add(player);
            }
        }
        for (UUID uuid : spectators) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                online.add(player);
            }
        }
        return online;
    }

    private BwApi api() {
        return Services.ready() ? Services.api() : null;
    }

    // ------------------------------------------------------------------
    // Replay
    // ------------------------------------------------------------------

    private void startReplay() {
        try {
            BwApi api = api();
            if (api == null || api.replays() == null || !api.replays().enabled()) {
                return;
            }
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("arena", arena.name);
            metadata.put("theme", arena.theme);
            metadata.put("mode", mode.name());
            metadata.put("variant", variant.name());
            metadata.put("startedAt", System.currentTimeMillis());
            List<String> names = new ArrayList<>();
            List<String> ids = new ArrayList<>();
            for (GamePlayer gp : players.values()) {
                names.add(gp.name());
                ids.add(gp.uuid().toString());
            }
            metadata.put("playerNames", names);
            metadata.put("playerIds", ids);
            replay = api.replays().start(id, metadata);
        } catch (Exception exception) {
            replay = null;
        }
    }

    public void logReplay(String type, String value) {
        if (replay == null || !replay.active()) {
            return;
        }
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("value", value);
            data.put("at", System.currentTimeMillis());
            replay.log(type, data);
        } catch (Exception ignored) {
            // jamais bloquant
        }
    }

    public void logReplay(String type, Map<String, Object> data) {
        if (replay == null || !replay.active()) {
            return;
        }
        try {
            replay.log(type, data);
        } catch (Exception ignored) {
            // ignore
        }
    }

    private void recordReplayPositions() {
        if (replay == null || !replay.active()) {
            return;
        }
        try {
            for (GamePlayer gp : players.values()) {
                Player player = Bukkit.getPlayer(gp.uuid());
                if (player != null) {
                    replay.position(gp.uuid(), player.getLocation());
                }
            }
        } catch (Exception ignored) {
            // ignore
        }
    }

    private void finishReplay(GameSummary summary) {
        try {
            BwApi api = api();
            if (api != null && replay != null) {
                api.replays().finish(replay, summary);
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Finalisation du replay impossible : " + exception.getMessage());
        } finally {
            replay = null;
        }
    }

    // ------------------------------------------------------------------
    // GameHandle
    // ------------------------------------------------------------------

    @Override
    public String id() {
        return id;
    }

    @Override
    public GameState state() {
        return state;
    }

    @Override
    public String arenaName() {
        return arena.name;
    }

    @Override
    public String mapName() {
        return arena.name;
    }

    @Override
    public ThemeId theme() {
        return arena.themeId();
    }

    @Override
    public GameModeType mode() {
        return mode;
    }

    @Override
    public GameVariant variant() {
        return variant;
    }

    @Override
    public boolean ranked() {
        return variant == GameVariant.RATED;
    }

    @Override
    public boolean running() {
        return state.active();
    }

    @Override
    public boolean joinable() {
        return state.joinable() && players.size() < Math.max(1, settings.maxPlayers());
    }

    @Override
    public int maxPlayers() {
        return Math.max(1, settings.maxPlayers() > 0 ? settings.maxPlayers() : arena.maxPlayers());
    }

    @Override
    public int playerCount() {
        return players.size();
    }

    @Override
    public int aliveTeams() {
        int count = 0;
        for (GameTeam team : teams.values()) {
            if (teamAlive(team)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public List<UUID> players() {
        return new ArrayList<>(players.keySet());
    }

    @Override
    public List<UUID> spectators() {
        return new ArrayList<>(spectators);
    }

    @Override
    public boolean contains(UUID player) {
        return players.containsKey(player) || spectators.contains(player);
    }

    @Override
    public boolean isSpectator(UUID player) {
        if (spectators.contains(player)) {
            return true;
        }
        GamePlayer gp = players.get(player);
        return gp != null && gp.spectator();
    }

    @Override
    public boolean addPlayer(UUID uuid, boolean spectator) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) {
            return false;
        }
        if (state == GameState.STOPPED) {
            return false;
        }
        addPlayerToGame(player, spectator);
        return true;
    }

    @Override
    public void removePlayer(UUID uuid, boolean quit) {
        removeInternal(uuid, quit);
    }

    @Override
    public void forceStop(String reason) {
        endByScore(reason == null ? "arrêt administrateur" : reason);
    }

    @Override
    public long startedAt() {
        return startedAt;
    }

    @Override
    public Map<String, Object> snapshot() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("arena", arena.name);
        map.put("theme", arena.theme);
        map.put("mode", mode.name());
        map.put("variant", variant.name());
        map.put("state", state.name());
        map.put("players", players.size());
        map.put("spectators", spectators.size());
        map.put("aliveTeams", aliveTeams());
        map.put("clock", clock());
        List<String> teamsSnapshot = new ArrayList<>();
        for (GameTeam team : teams.values()) {
            teamsSnapshot.add(team.color().name() + ":" + team.size() + ":" + (team.bedAlive() ? "bed" : "nobed")
                    + ":" + (teamAlive(team) ? "alive" : "out"));
        }
        map.put("teams", teamsSnapshot);
        List<String> playerNames = new ArrayList<>();
        for (GamePlayer gp : players.values()) {
            playerNames.add(gp.name() + ":" + (gp.team() == null ? "?" : gp.team().name())
                    + ":" + (gp.alive() ? "alive" : gp.spectator() ? "spec" : "dead"));
        }
        map.put("playerList", playerNames);
        return map;
    }

    public int generatorCount() {
        return generators.size();
    }

    public List<GameGenerator> generators() {
        return generators;
    }

    public boolean generatorProtected(Block block) {
        if (block == null) {
            return false;
        }
        String key = BuildGuard.key(block);
        if (generatorProtection.contains(key)) {
            return true;
        }
        for (GameGenerator generator : generators) {
            Location location = generator.location();
            if (location.getWorld() == block.getWorld()
                    && location.distanceSquared(block.getLocation().add(0.5, 0.5, 0.5)) <= 6.0) {
                return true;
            }
        }
        return false;
    }

    public boolean inArena(Location location) {
        if (location == null || location.getWorld() == null || world == null) {
            return false;
        }
        if (!location.getWorld().getName().equals(world.getName())) {
            return false;
        }
        if (arena.maxX == arena.minX || arena.maxY == arena.minY) {
            Location center = center();
            return center != null && location.distanceSquared(center) < 150 * 150;
        }
        return arena.contains(location.getWorld().getName(), location.getBlockX(), location.getBlockY(),
                location.getBlockZ());
    }

    public boolean validBuildHeight(Location location) {
        if (location == null) {
            return false;
        }
        int max = plugin.config().integer("gameplay.max-build-height", 200);
        return location.getBlockY() <= max;
    }

    /** Villageois de boutique de l'equipe, ou null si l'entite n'en est pas un. */
    public TeamColor npcTeam(Villager villager) {
        if (villager == null) {
            return null;
        }
        String team = villager.getPersistentDataContainer()
                .get(NamespacedKeys.GAME_NPC_TEAM, PersistentDataType.STRING);
        return team == null ? null : TeamColor.parse(team);
    }

    private void spawnNpcs() {
        removeNpcs();
        if (world == null) {
            return;
        }
        for (GameTeam team : teams.values()) {
            Location spawn = team.spawn();
            if (spawn == null) {
                continue;
            }
            Location center = arena.centerLocation();
            Vector direction = center == null ? new Vector(0, 0, 1)
                    : center.toVector().subtract(spawn.toVector()).setY(0);
            if (direction.lengthSquared() < 0.01) {
                direction = new Vector(0, 0, 1);
            }
            direction.normalize();
            Vector perpendicular = new Vector(-direction.getZ(), 0, direction.getX());
            spawnNpc(team, spawn.clone().add(perpendicular.clone().multiply(2)), "shop",
                    plugin.messages().get("gui.game.npc.shop"));
            spawnNpc(team, spawn.clone().add(perpendicular.clone().multiply(-2)), "upgrade",
                    plugin.messages().get("gui.game.npc.upgrade"));
        }
    }

    private void spawnNpc(GameTeam team, Location base, String kind, String name) {
        Location location = npcSpot(base);
        if (location == null) {
            return;
        }
        try {
            Villager villager = world.spawn(location, Villager.class, entity -> {
                entity.setAI(false);
                entity.setSilent(true);
                entity.setInvulnerable(true);
                entity.setPersistent(false);
                entity.setCollidable(false);
                entity.setRemoveWhenFarAway(false);
                entity.setProfession(Villager.Profession.NONE);
                entity.setCustomNameVisible(true);
                entity.customName(Text.c(name));
                entity.getPersistentDataContainer().set(NamespacedKeys.GAME_NPC,
                        PersistentDataType.STRING, kind);
                entity.getPersistentDataContainer().set(NamespacedKeys.GAME_NPC_TEAM,
                        PersistentDataType.STRING, team.color().name());
            });
            npcs.add(villager);
        } catch (Exception exception) {
            plugin.getLogger().log(java.util.logging.Level.WARNING,
                    "Villageois de boutique impossible a creer pour " + team.color(), exception);
        }
    }

    private Location npcSpot(Location base) {
        if (base == null || base.getWorld() == null) {
            return null;
        }
        for (int radius = 0; radius <= 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Location candidate = base.clone().add(dx, 0, dz);
                    if (candidate.getBlock().getType().isAir()
                            && candidate.getBlock().getRelative(0, 1, 0).getType().isAir()
                            && candidate.getBlock().getRelative(0, -1, 0).getType().isSolid()) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    private void removeNpcs() {
        for (Villager villager : npcs) {
            if (villager != null && villager.isValid()) {
                villager.remove();
            }
        }
        npcs.clear();
    }

    /** Declenche le piege d'equipe si un ennemi entre dans la base. */
    public void checkTrap(Player player) {
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp == null || gp.team() == null || !gp.alive() || gp.spectator()) {
            return;
        }
        for (GameTeam team : teams.values()) {
            if (team.color() == gp.team() || team.upgrade("trap") <= 0 || team.spawn() == null) {
                continue;
            }
            if (team.spawn().getWorld() != player.getWorld()) {
                continue;
            }
            if (team.spawn().distanceSquared(player.getLocation()) > 49) {
                continue;
            }
            team.upgrade("trap", 0);
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.WEAKNESS, 120, 0, true, true, true));
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.SLOWNESS, 80, 1, true, true, true));
            player.sendActionBar(Text.c(message(player, "gui.game.trap.triggered")));
            announceTeamKey(team.color(), "gui.game.trap.announce", Sound.BLOCK_TRIPWIRE_CLICK_ON,
                    "player", player.getName());
            logReplay("trap", team.color().name());
            return;
        }
    }

    public void openShop(Player player) {
        new ShopMenu(this, ShopCatalog.category("blocks")).open(player);
    }

    public void openUpgrades(Player player) {
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp == null || gp.team() == null) {
            return;
        }
        new UpgradeMenu(this, gp.team()).open(player);
    }

    public GameModeType modeType() {
        return mode;
    }

    public Arena arenaRef() {
        return arena;
    }

    public TeamColor winner() {
        return winner;
    }

    public long createdAt() {
        return createdAt;
    }

    public Optional<Player> online(UUID uuid) {
        return Optional.ofNullable(Bukkit.getPlayer(uuid));
    }

    public Vector safeVelocity() {
        return new Vector(0, 0, 0);
    }
}
