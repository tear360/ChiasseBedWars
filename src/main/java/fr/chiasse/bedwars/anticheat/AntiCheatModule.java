package fr.chiasse.bedwars.anticheat;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.blocksumo.BlockSumoSession;
import fr.chiasse.bedwars.bomberman.BombermanSession;
import fr.chiasse.bedwars.core.Module;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Module anti-triche : detection des mouvements et des combats impossibles,
 * alertes au staff, replacement a la derniere position sure et expulsion des
 * tricheurs recurrents.
 *
 * <p>Les controles ne font jamais confiance au client : le support sous les
 * pieds est calcule cote serveur et les vitesses sont comparees aux limites
 * reelles (sprint, potions, glace, recul, liquides).</p>
 */
public final class AntiCheatModule implements Module {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final ChiasseBedWars plugin;
    private final Map<UUID, PlayerData> players = new ConcurrentHashMap<>();
    private AntiCheatConfig config;
    private AntiCheatListener listener;
    private BukkitTask sweepTask;

    public AntiCheatModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "anticheat";
    }

    @Override
    public void start() {
        config = new AntiCheatConfig(plugin);
        config.load();
        if (!config.enabled()) {
            plugin.getLogger().info("Anti-triche desactive dans anticheat.yml.");
            return;
        }
        listener = new AntiCheatListener(this);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        sweepTask = plugin.tasks().timer(10, 10, this::sweep);
        plugin.getLogger().info("Anti-triche actif : fly, speed, timer, nofall, reach, autoclicker, "
                + "fastplace, fastbreak (expulsion a " + config.kickAfter() + " violations).");
    }

    @Override
    public void stop() {
        if (sweepTask != null) {
            sweepTask.cancel();
            sweepTask = null;
        }
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        players.clear();
    }

    /**
     * Balayage periodique : un client qui se maintient en l'air sans support
     * n'envoie aucun evenement de deplacement, il faut donc le surprendre en
     * comparant l'altitude d'un passage a l'autre.
     */
    private void sweep() {
        if (config == null || !config.enabled() || !config.flyEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = players.get(player.getUniqueId());
            if (data == null) {
                continue;
            }
            Location location = player.getLocation();
            if (now < data.graceUntil || !active(player)) {
                data.hoverTicks = 0;
                data.sweepY = location.getY();
                continue;
            }
            boolean airborne = !player.isOnGround() && !AntiCheatUtil.supported(player, location);
            boolean descending = !Double.isNaN(data.sweepY) && data.sweepY - location.getY() > 0.15;
            data.sweepY = location.getY();
            if (!airborne || descending) {
                data.hoverTicks = 0;
                continue;
            }
            data.hoverTicks++;
            if (data.hoverTicks >= 3) {
                data.hoverTicks = 0;
                flag(player, data, CheatType.FLY, String.format(Locale.ROOT,
                        "stationnaire y=%.2f", location.getY()));
            }
        }
    }

    public AntiCheatConfig config() {
        return config;
    }

    AntiCheatListener listener() {
        return listener;
    }

    PlayerData data(Player player) {
        return players.computeIfAbsent(player.getUniqueId(), PlayerData::new);
    }

    PlayerData existing(Player player) {
        return players.get(player.getUniqueId());
    }

    void forget(UUID id) {
        players.remove(id);
    }

    void debug(String message) {
        plugin.getLogger().info("[AC-debug] " + message);
    }

    /** Le joueur est-il soumis aux controles a cet instant ? */
    boolean active(Player player) {
        if (config == null || !config.enabled() || player == null || !player.isOnline() || player.isDead()) {
            return false;
        }
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return false;
        }
        if (player.getAllowFlight() || player.isFlying() || player.isGliding() || player.isInsideVehicle()) {
            return false;
        }
        if (player.hasPermission(config.bypassPermission())) {
            return false;
        }
        if (config.exemptWorlds().contains(player.getWorld().getName())) {
            return false;
        }
        // File d'attente ou salle d'attente : le joueur ne bouge pas librement.
        if (waitingRoom(player)) {
            return false;
        }
        // Serveur en difficulte : on ne sanctionne pas la latence.
        return Bukkit.getTPS()[0] >= 17.0;
    }

    /** Vrai si le joueur attend une partie (file ou salle d'attente). */
    private boolean waitingRoom(Player player) {
        if (plugin.blockSumo() != null) {
            if (plugin.blockSumo().inQueue(player)) {
                return true;
            }
            var session = plugin.blockSumo().sessions() == null ? null
                    : plugin.blockSumo().sessions().byPlayer(player.getUniqueId());
            if (session != null && session.state() != BlockSumoSession.State.PLAYING) {
                return true;
            }
        }
        if (plugin.bomberman() != null) {
            if (plugin.bomberman().inQueue(player)) {
                return true;
            }
            var session = plugin.bomberman().sessions() == null ? null
                    : plugin.bomberman().sessions().byPlayer(player.getUniqueId());
            if (session != null && session.state() != BombermanSession.State.PLAYING) {
                return true;
            }
        }
        return plugin.sheepWars() != null && plugin.sheepWars().inQueue(player);
    }

    /** Enregistre la derniere position ou le joueur etait vraiment pose. */
    void trackSafe(Player player, PlayerData data, Location location) {
        if (location == null || location.getWorld() == null || player.isInsideVehicle() || player.isGliding()) {
            return;
        }
        if (data.lastSafe != null && data.lastSafe.getWorld() != location.getWorld()) {
            data.lastSafe = null;
        }
        if (AntiCheatUtil.supported(player, location)) {
            data.lastSafe = location.clone();
        }
    }

    /**
     * Enregistre une violation, previent le staff et applique la sanction.
     */
    void flag(Player player, PlayerData data, CheatType type, String detail) {
        long now = System.currentTimeMillis();
        if (data.expired(now, config.resetMillis())) {
            data.resetViolations();
        }
        data.lastViolation = now;
        data.total++;
        int typeViolations = data.violations.merge(type, 1, Integer::sum);

        if (now - data.lastAlert.getOrDefault(type, 0L) >= 1000L) {
            data.lastAlert.put(type, now);
            alert(player, type, typeViolations, detail);
        }
        if (type.setback()) {
            setback(player, data);
        }
        if (data.total >= config.kickAfter() || typeViolations >= config.kickAfterCheck()) {
            kick(player, type, typeViolations);
        }
    }

    private void alert(Player player, CheatType type, int violations, String detail) {
        plugin.getLogger().warning(String.format(Locale.ROOT,
                "[AC] %s %s VL=%d total=%d ping=%dms %s",
                player.getName(), type.key(), violations, data(player).total,
                player.getPing(), detail == null ? "" : detail));
        String message = plugin.messages().get("anticheat.alert",
                "player", player.getName(),
                "check", type.display(),
                "vl", violations,
                "ping", player.getPing());
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (!staff.getUniqueId().equals(player.getUniqueId())
                    && staff.hasPermission(config.alertPermission())) {
                staff.sendMessage(message);
            }
        }
    }

    /** Renvoie le joueur a sa derniere position au sol, sans vitesse residuelle. */
    void setback(Player player, PlayerData data) {
        long now = System.currentTimeMillis();
        if (now - data.lastSetback < 400L) {
            return;
        }
        Location safe = data.lastSafe;
        if (safe == null || safe.getWorld() == null || !safe.getWorld().equals(player.getWorld())) {
            return;
        }
        if (safe.distanceSquared(player.getLocation()) > 225.0) {
            return;
        }
        data.lastSetback = now;
        data.graceUntil = now + 800L;
        data.resetMotion();
        plugin.tasks().later(1, () -> {
            if (!player.isOnline()) {
                return;
            }
            player.teleport(safe);
            player.setFallDistance(0f);
            player.setVelocity(new Vector(0, 0, 0));
        });
    }

    private void kick(Player player, CheatType type, int violations) {
        String message = plugin.messages().get(plugin.messages().languageOf(player),
                "anticheat.kick", "check", type.display(), "vl", violations);
        plugin.getLogger().warning("[AC] " + player.getName() + " exclu (" + type.key()
                + ", VL " + violations + ").");
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission(config.alertPermission())) {
                staff.sendMessage(message);
            }
        }
        player.kick(LEGACY.deserialize(message));
    }

    /** Remise a zero deliberate (commande admin ou reconnexion). */
    public void reset(Player player) {
        PlayerData data = players.get(player.getUniqueId());
        if (data != null) {
            data.resetViolations();
            data.resetMotion();
            data.lastViolation = 0L;
        }
    }
}
