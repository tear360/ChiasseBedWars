package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.TrainingService;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Gestion du mode entraînement : parcours, chronos, records et duels.
 * Les statistiques compétitives ne sont jamais modifiées par ce module.
 */
public final class TrainingServiceImpl implements TrainingService {

    public static final String WORLD_NAME = "bw_training";

    private final ChiasseBedWars plugin;
    private final WorldService worlds;
    private final TrainingBuilder builder;
    private final DuelManager duels;
    private final Map<UUID, TrainingSession> sessions = new ConcurrentHashMap<>();
    private final AtomicBoolean scanning = new AtomicBoolean(false);

    private TrainingMap map;
    private World world;
    private BukkitTask ticker;
    private BukkitTask cacheTask;
    private volatile List<PlayerProfile> cache = List.of();
    private volatile long cacheAt;

    public TrainingServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.worlds = WorldService.of(plugin);
        this.builder = new TrainingBuilder(plugin);
        this.duels = new DuelManager(plugin, this);
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    public void start() {
        try {
            world = worlds.createVoidWorld(WORLD_NAME);
            if (world == null) {
                plugin.getLogger().severe("Monde d'entrainement indisponible.");
                return;
            }
            map = builder.build(world);
            ticker = plugin.tasks().timer(20L, 20L, this::tick);
            cacheTask = plugin.tasks().timer(200L, 1200L, () -> refreshCache(false));
            refreshCache(false);
            plugin.getLogger().info("Monde d'entrainement pret (" + WORLD_NAME + ").");
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Initialisation de l'entrainement impossible", throwable);
        }
    }

    public void stop() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        if (cacheTask != null) {
            cacheTask.cancel();
            cacheTask = null;
        }
        duels.stop();
    }

    @Override
    public void shutdown() {
        stop();
        for (UUID id : new ArrayList<>(sessions.keySet())) {
            leave(id);
        }
        sessions.clear();
        if (world != null) {
            builder.clearEntities(world);
        }
        map = null;
    }

    public TrainingMap map() {
        return map;
    }

    public World world() {
        return world;
    }

    public DuelManager duels() {
        return duels;
    }

    public TrainingSession session(UUID player) {
        return player == null ? null : sessions.get(player);
    }

    public Collection<TrainingSession> sessions() {
        return sessions.values();
    }

    // ------------------------------------------------------------------
    // Sessions
    // ------------------------------------------------------------------

    @Override
    public void openMenu(Player viewer) {
        if (viewer == null) {
            return;
        }
        new TrainingMenu(plugin, this).open(viewer);
    }

    @Override
    public boolean inTraining(UUID player) {
        return player != null && sessions.containsKey(player);
    }

    @Override
    public void startSession(Player player, String course) {
        if (player == null) {
            return;
        }
        CourseType type = CourseType.parse(course);
        if (type == null) {
            plugin.messages().send(player, "training.unknown-course", "course", String.valueOf(course));
            openMenu(player);
            return;
        }
        if (type == CourseType.DUEL) {
            new DuelMenu(plugin, this, duels).open(player);
            return;
        }
        if (map == null) {
            plugin.messages().send(player, "training.unavailable");
            return;
        }
        cancelSession(player.getUniqueId(), true);

        TrainingSession session = new TrainingSession(player.getUniqueId(), type);
        session.target(type == CourseType.PVP
                ? Math.max(1, plugin.config().integer("training.pvp-dummies", 3))
                : 1);
        sessions.put(player.getUniqueId(), session);

        player.closeInventory();
        TrainingKits.give(player, type, plugin);
        player.setFallDistance(0f);

        Location spawn = map.spawnFor(type);
        if (spawn != null) {
            player.teleport(spawn);
        }

        switch (type) {
            case BRIDGE -> {
                builder.clearBridgeArea(world, map);
                plugin.messages().send(player, "training.bridge-start");
            }
            case BED -> {
                builder.resetBed(world, map);
                plugin.messages().send(player, "training.bed-start");
            }
            case PVP -> {
                cleanupDummies(null);
                session.start();
                spawnDummies(player, session.target());
                plugin.messages().send(player, "training.pvp-start", "count", session.target());
            }
            case PARKOUR -> {
                session.start();
                session.checkpoint(0);
                plugin.messages().send(player, "training.parkour-start");
            }
            default -> {
            }
        }
        player.sendTitle(Text.color("&b&l" + type.display()), Text.color("&7" + type.description()), 5, 40, 10);
    }

    private void cancelSession(UUID id, boolean notify) {
        TrainingSession previous = sessions.remove(id);
        if (previous == null) {
            return;
        }
        Player player = Bukkit.getPlayer(id);
        if (previous.type() == CourseType.PVP) {
            cleanupDummies(id);
        }
        if (previous.type() == CourseType.BED && world != null) {
            builder.resetBed(world, map);
        }
        if (notify && player != null && previous.started() && !previous.finished()) {
            plugin.messages().send(player, "training.cancelled");
        }
    }

    @Override
    public void leave(UUID id) {
        TrainingSession session = sessions.remove(id);
        Player player = id == null ? null : Bukkit.getPlayer(id);
        if (session != null) {
            if (session.type() == CourseType.PVP) {
                cleanupDummies(id);
            }
            if (session.type() == CourseType.BED && world != null) {
                builder.resetBed(world, map);
            }
        }
        duels.end(id);
        if (player != null) {
            TrainingKits.clear(player);
            player.setGameMode(GameMode.ADVENTURE);
            sendToLobby(player);
        }
    }

    /** Nettoyage lors d'une deconnexion, sans teleportation. */
    public void handleQuit(UUID id) {
        TrainingSession session = sessions.remove(id);
        if (session != null) {
            if (session.type() == CourseType.PVP) {
                cleanupDummies(id);
            }
            if (session.type() == CourseType.BED && world != null) {
                builder.resetBed(world, map);
            }
        }
        duels.end(id);
    }

    private void sendToLobby(Player player) {
        try {
            if (Services.ready() && Services.api().lobby() != null) {
                Services.api().lobby().send(player);
                return;
            }
        } catch (Throwable ignored) {
            // repli ci-dessous
        }
        World fallback = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        if (fallback != null) {
            player.teleport(fallback.getSpawnLocation());
        }
    }

    // ------------------------------------------------------------------
    // Boucle de jeu
    // ------------------------------------------------------------------

    private void tick() {
        if (map == null || world == null) {
            return;
        }
        for (TrainingSession session : new ArrayList<>(sessions.values())) {
            Player player = session.bukkit();
            if (player == null) {
                continue;
            }
            if (!player.getWorld().equals(world)) {
                continue;
            }
            if (session.finished()) {
                continue;
            }

            if (player.getLocation().getY() < map.baseY() - 8) {
                handleFall(player, session);
                continue;
            }

            if (session.timedOut()) {
                expire(player, session);
                continue;
            }

            updateActionBar(player, session);
        }
    }

    private void updateActionBar(Player player, TrainingSession session) {
        String message;
        if (!session.started()) {
            message = session.type() == CourseType.BRIDGE
                    ? "&ePose ton premier bloc pour lancer le chrono"
                    : "&eCasse un premier bloc pour lancer le chrono";
        } else {
            String time = CourseType.formatMillis(session.elapsed());
            switch (session.type()) {
                case PARKOUR -> message = "&7Temps &e" + time
                        + " &8| &7Checkpoints &b" + session.checkpoint() + "&7/&b"
                        + Math.max(1, map.parkourCheckpoints.size());
                case PVP -> message = "&7Temps &e" + time
                        + " &8| &7Mannequins &c" + session.progress() + "&7/&c" + session.target();
                default -> message = "&7Temps &e" + time;
            }
        }
        if (!message.equals(session.lastDisplay())) {
            session.lastDisplay(message);
            player.sendActionBar(Text.c(message));
        }
    }

    private void handleFall(Player player, TrainingSession session) {
        if (session.type() == CourseType.PARKOUR) {
            Location target = map.checkpoint(Math.max(0, session.checkpoint() - 1));
            if (session.checkpoint() <= 0) {
                target = map.resolve(map.parkourStart);
            }
            if (target != null) {
                player.teleport(target);
            }
            player.setFallDistance(0f);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.8f);
            plugin.messages().send(player, "training.parkour-fall");
            return;
        }
        Location spawn = map.spawnFor(session.type());
        if (spawn != null) {
            player.teleport(spawn);
        }
        player.setFallDistance(0f);
        if (session.started() && !session.finished()) {
            plugin.messages().send(player, "training.fall");
        }
    }

    private void expire(Player player, TrainingSession session) {
        session.finish();
        plugin.messages().send(player, "training.timeout", "seconds", session.type().durationSeconds());
        player.sendTitle(Text.color("&c&lTemps écoulé"), Text.color("&7" + session.type().display()), 5, 40, 10);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 0.9f);
        TrainingKits.give(player, session.type(), plugin);
        Location spawn = map.spawnFor(session.type());
        if (spawn != null) {
            player.teleport(spawn);
        }
        if (session.type() == CourseType.PVP) {
            cleanupDummies(player.getUniqueId());
        }
    }

    // ------------------------------------------------------------------
    // Progression des parcours
    // ------------------------------------------------------------------

    /** Appelé par le listener : détection des checkpoints du parkour. */
    public void checkParkour(Player player, TrainingSession session) {
        if (map == null || session == null || session.finished()) {
            return;
        }
        Location location = player.getLocation();
        if (map.inParkourFinish(location)) {
            complete(player, session);
            return;
        }
        List<SerializableLocation> checkpoints = map.parkourCheckpoints;
        for (int i = 0; i < checkpoints.size(); i++) {
            Location checkpoint = checkpoints.get(i).toLocation(world);
            if (checkpoint == null || !checkpoint.getWorld().equals(location.getWorld())) {
                continue;
            }
            if (location.distanceSquared(checkpoint) > 9) {
                continue;
            }
            if (i + 1 > session.checkpoint()) {
                session.checkpoint(i + 1);
                player.playSound(location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
                player.spawnParticle(Particle.END_ROD, location.clone().add(0, 1, 0), 12, 0.3, 0.4, 0.3, 0.02);
                plugin.messages().send(player, "training.checkpoint", "index", i + 1,
                        "total", checkpoints.size());
            }
        }
    }

    /** Appelé par le listener lors d'une pose de bloc. */
    public void onBlockPlaced(Player player, Block block) {
        TrainingSession session = session(player.getUniqueId());
        if (session == null || session.finished()) {
            return;
        }
        session.start();
        session.trackBlock(block.getLocation());
    }

    /** Appelé par le listener : destruction de lit terminée. */
    public void onBedBroken(Player player, TrainingSession session) {
        if (session == null || session.finished()) {
            return;
        }
        session.start();
        complete(player, session);
    }

    /** Appelé par le listener lorsqu'un mannequin est éliminé. */
    public void onDummyKilled(Player player, TrainingSession session) {
        if (session == null || session.finished()) {
            return;
        }
        session.progress(session.progress() + 1);
        record(player, "pvp_kills", 1);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.8f, 1.2f);
        player.spawnParticle(Particle.CRIT, player.getLocation().add(0, 1, 0), 8, 0.3, 0.3, 0.3, 0.1);
        if (session.progress() >= session.target()) {
            complete(player, session);
        } else {
            plugin.messages().send(player, "training.pvp-progress",
                    "left", session.target() - session.progress());
        }
    }

    public void complete(Player player, TrainingSession session) {
        if (session == null || session.finished()) {
            return;
        }
        session.finish();
        long elapsed = session.elapsed();
        boolean best = recordValue(player, session.type(), elapsed);

        Location location = player.getLocation();
        player.playSound(location, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        player.spawnParticle(Particle.FIREWORK, location.clone().add(0, 1, 0), 40, 0.6, 0.8, 0.6, 0.08);
        player.sendTitle(Text.color(best ? "&6&lNOUVEAU RECORD !" : "&a&lTerminé !"),
                Text.color("&7" + CourseType.formatMillis(elapsed)), 5, 60, 15);

        plugin.messages().send(player, "training.completed",
                "course", session.type().display(),
                "time", CourseType.formatMillis(elapsed),
                "best", best ? "&aOui" : "&7Non");

        awardCoins(player);
        TrainingKits.give(player, session.type(), plugin);
        if (session.type() == CourseType.PVP) {
            cleanupDummies(player.getUniqueId());
        }
        if (session.type() == CourseType.BED && world != null) {
            builder.resetBed(world, map);
        }
    }

    public void fail(Player player, TrainingSession session, String reason) {
        if (session == null || session.finished()) {
            return;
        }
        session.finish();
        plugin.messages().send(player, "training.failed", "reason", reason);
        TrainingKits.give(player, session.type(), plugin);
        Location spawn = map == null ? null : map.spawnFor(session.type());
        if (spawn != null) {
            player.teleport(spawn);
        }
    }

    private void awardCoins(Player player) {
        int amount = plugin.config().integer("training.reward-coins", 0);
        if (amount <= 0) {
            return;
        }
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
        profile.coins += amount;
        profile.dirty = true;
        plugin.profiles().save(profile);
    }

    // ------------------------------------------------------------------
    // Duels
    // ------------------------------------------------------------------

    public void startDuel(Player first, Player second) {
        startDuel(first, second, DuelKit.SWORD);
    }

    public void startDuel(Player first, Player second, DuelKit kit) {
        if (first == null || second == null || map == null) {
            return;
        }
        cancelSession(first.getUniqueId(), false);
        cancelSession(second.getUniqueId(), false);

        TrainingSession sessionA = new TrainingSession(first.getUniqueId(), CourseType.DUEL);
        TrainingSession sessionB = new TrainingSession(second.getUniqueId(), CourseType.DUEL);
        sessionA.start();
        sessionB.start();
        sessions.put(first.getUniqueId(), sessionA);
        sessions.put(second.getUniqueId(), sessionB);

        TrainingKits.giveDuelKit(first, kit, plugin);
        TrainingKits.giveDuelKit(second, kit, plugin);
        Location spawnA = map.resolve(map.duelSpawnA);
        Location spawnB = map.resolve(map.duelSpawnB);
        if (spawnA != null) {
            first.teleport(spawnA);
        }
        if (spawnB != null) {
            second.teleport(spawnB);
        }
        String kitName = (kit == null ? DuelKit.SWORD : kit).display();
        first.sendTitle(Text.color("&d&lDUEL"), Text.color("&7Kit &f" + kitName), 5, 40, 10);
        second.sendTitle(Text.color("&d&lDUEL"), Text.color("&7Kit &f" + kitName), 5, 40, 10);
        first.playSound(first.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.4f, 1.6f);
        second.playSound(second.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.4f, 1.6f);
        plugin.messages().send(first, "training.duel-start", "opponent", second.getName());
        plugin.messages().send(second, "training.duel-start", "opponent", first.getName());
    }

    public void endDuel(UUID winner, UUID loser) {
        Player winnerPlayer = winner == null ? null : Bukkit.getPlayer(winner);
        Player loserPlayer = loser == null ? null : Bukkit.getPlayer(loser);
        sessions.remove(winner);
        sessions.remove(loser);
        if (winnerPlayer != null) {
            record(winnerPlayer, "duel", 1);
            winnerPlayer.sendTitle(Text.color("&a&lVICTOIRE"), Text.color("&7Duel remporté"), 5, 50, 10);
            winnerPlayer.playSound(winnerPlayer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            plugin.messages().send(winnerPlayer, "training.duel-win");
            TrainingKits.clear(winnerPlayer);
            winnerPlayer.setGameMode(GameMode.ADVENTURE);
            Location spawn = map == null ? null : map.resolve(map.duelSpawnA);
            if (spawn != null) {
                winnerPlayer.teleport(spawn);
            }
        }
        if (loserPlayer != null) {
            loserPlayer.sendTitle(Text.color("&c&lDÉFAITE"), Text.color("&7Duel perdu"), 5, 50, 10);
            loserPlayer.playSound(loserPlayer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
            plugin.messages().send(loserPlayer, "training.duel-lose");
            TrainingKits.clear(loserPlayer);
            loserPlayer.setGameMode(GameMode.ADVENTURE);
            Location spawn = map == null ? null : map.resolve(map.duelSpawnB);
            if (spawn != null) {
                loserPlayer.teleport(spawn);
            }
        }
    }

    // ------------------------------------------------------------------
    // Records
    // ------------------------------------------------------------------

    @Override
    public void record(Player player, String course, long millis) {
        CourseType type = CourseType.parse(course);
        if (player == null) {
            return;
        }
        if (type == null) {
            // clé libre (pvp_kills, duel_wins...)
            PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
            profile.trainingRecords.merge(course, Math.max(1, millis), Long::sum);
            profile.dirty = true;
            plugin.profiles().save(profile);
            return;
        }
        recordValue(player, type, millis);
    }

    private boolean recordValue(Player player, CourseType type, long value) {
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
        if (type.timeBased()) {
            Long previous = profile.trainingRecords.get(type.key());
            boolean best = previous == null || value < previous;
            if (best) {
                profile.trainingRecords.put(type.key(), value);
                profile.dirty = true;
                plugin.profiles().save(profile);
            }
            refreshCache(false);
            return best;
        }
        profile.trainingRecords.merge(type.key(), Math.max(1, value), Long::sum);
        profile.dirty = true;
        plugin.profiles().save(profile);
        refreshCache(false);
        return false;
    }

    public boolean canDamage(Player attacker, Player victim) {
        return duels().canDamage(attacker, victim);
    }

    @Override
    public Map<String, Long> records(UUID player) {
        if (player == null) {
            return Map.of();
        }
        PlayerProfile profile = plugin.profiles().get(player, null);
        return new LinkedHashMap<>(profile.trainingRecords);
    }

    @Override
    public List<Map.Entry<String, Long>> leaderboard(String course, int limit) {
        CourseType type = CourseType.parse(course);
        String key = type == null ? course : type.key();
        boolean ascending = type == null || type.timeBased();
        List<PlayerProfile> snapshot = cache;
        if (snapshot.isEmpty()) {
            refreshCache(false);
            snapshot = cache;
        }
        Comparator<Map.Entry<String, Long>> comparator = Map.Entry.comparingByValue();
        if (!ascending) {
            comparator = comparator.reversed();
        }
        List<Map.Entry<String, Long>> entries = new ArrayList<>();
        for (PlayerProfile profile : snapshot) {
            Long value = profile.trainingRecords.get(key);
            if (value == null || value <= 0) {
                continue;
            }
            entries.add(Map.entry(profile.nameOrUnknown(), value));
        }
        entries.sort(comparator);
        int max = Math.min(Math.max(0, limit), entries.size());
        return new ArrayList<>(entries.subList(0, max));
    }

    private void refreshCache(boolean blocking) {
        if (!scanning.compareAndSet(false, true)) {
            return;
        }
        Runnable job = () -> {
            try {
                cache = plugin.profiles().scanAll();
                cacheAt = System.currentTimeMillis();
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.FINE, "Scan des records impossible", throwable);
            } finally {
                scanning.set(false);
            }
        };
        if (blocking) {
            job.run();
        } else if (System.currentTimeMillis() - cacheAt > 15_000L) {
            plugin.tasks().async(job);
        } else {
            scanning.set(false);
        }
    }

    public long cacheAge() {
        return System.currentTimeMillis() - cacheAt;
    }

    // ------------------------------------------------------------------
    // Mannequins
    // ------------------------------------------------------------------

    private void spawnDummies(Player owner, int count) {
        if (world == null || map == null) {
            return;
        }
        Location center = map.resolve(map.pvpSpawn);
        if (center == null) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2 / count) * i;
            Location spawn = center.clone().add(Math.cos(angle) * 5.5, 0, Math.sin(angle) * 5.5);
            spawn.setYaw((float) Math.toDegrees(angle) + 180f);
            try {
                Entity entity = world.spawnEntity(spawn, EntityType.ZOMBIE);
                if (entity instanceof Zombie zombie) {
                    zombie.setCustomName(Text.color("&cMannequin " + (i + 1)));
                    zombie.setCustomNameVisible(true);
                    zombie.setMaxHealth(20.0);
                    zombie.setHealth(20.0);
                    zombie.setRemoveWhenFarAway(false);
                    zombie.setShouldBurnInDay(false);
                    zombie.setAI(false);
                    zombie.getEquipment().setHelmet(new ItemStack(Material.LEATHER_HELMET));
                    zombie.getEquipment().setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
                    zombie.getPersistentDataContainer().set(TrainingKits.dummyKey(plugin),
                            PersistentDataType.STRING, owner.getUniqueId().toString());
                }
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.FINE, "Spawn du mannequin impossible", throwable);
            }
        }
    }

    private void cleanupDummies(UUID owner) {
        if (world == null) {
            return;
        }
        String ownerId = owner == null ? null : owner.toString();
        for (Entity entity : new ArrayList<>(world.getEntities())) {
            if (!(entity instanceof LivingEntity) || entity instanceof Player) {
                continue;
            }
            String marker = entity.getPersistentDataContainer()
                    .get(TrainingKits.dummyKey(plugin), PersistentDataType.STRING);
            if (marker == null) {
                continue;
            }
            if (ownerId == null || ownerId.equals(marker)) {
                entity.remove();
            }
        }
    }

    public String recordKey(CourseType type) {
        return type == null ? "" : type.key();
    }
}
