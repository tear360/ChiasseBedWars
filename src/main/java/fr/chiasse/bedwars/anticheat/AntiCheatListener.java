package fr.chiasse.bedwars.anticheat;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;

/**
 * Controles anti-triche branchés sur les evenements Bukkit.
 *
 * <p>Mouvements : Fly/Hover, Speed, Timer, NoFall. Combats et blocs : Reach,
 * AutoClicker, FastPlace, FastBreak. Chaque controle compare le paquet recu a
 * l'etat reel du serveur et non aux valeurs annoncees par le client.</p>
 */
public final class AntiCheatListener implements Listener {

    private static final double EPSILON = 1.0e-4;

    private final AntiCheatModule module;

    public AntiCheatListener(AntiCheatModule module) {
        this.module = module;
    }

    // ------------------------------------------------------------------
    // Mouvements
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location to = event.getTo();
        Location from = event.getFrom();
        if (to == null || from == null || !module.active(player)) {
            return;
        }
        AntiCheatConfig config = module.config();
        PlayerData data = module.data(player);
        long now = System.currentTimeMillis();

        if (now < data.graceUntil) {
            module.trackSafe(player, data, to);
            return;
        }
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        boolean moved = horizontal > EPSILON || Math.abs(dy) > EPSILON;

        // Le Timer se compte avant la limitation a un controle par tick :
        // un client accelere envoie justement plusieurs paquets par tick.
        if (moved && config.timerEnabled()) {
            checkTimer(player, data, now);
        }

        // Un seul controle de mouvement par tick : le client peut envoyer
        // plusieurs paquets (position + rotation).
        int tick = player.getTicksLived();
        if (tick == data.tick) {
            return;
        }
        data.tick = tick;

        // Teleportation, changement de monde ou pic de lag : on repart a zero.
        if (horizontal > 8.0 || Math.abs(dy) > 8.0) {
            data.resetMotion();
            module.trackSafe(player, data, to);
            return;
        }
        if (!moved) {
            module.trackSafe(player, data, to);
            return;
        }
        if (config.flyEnabled()) {
            checkFly(player, data, to, dy);
        }
        if (config.speedEnabled()) {
            checkSpeed(player, data, horizontal);
        }
        if (config.nofallEnabled()) {
            checkNoFall(player, data, dy);
        }
        module.trackSafe(player, data, to);
    }

    /**
     * Fly : le joueur reste en l'air sans support pendant trop de ticks sans
     * perdre d'altitude (vol stationnaire, montee ou glissade).
     */
    private void checkFly(Player player, PlayerData data, Location to, double dy) {
        if (AntiCheatUtil.supported(player, to)) {
            data.airTicks = 0;
            data.riseTicks = 0;
            return;
        }
        data.airTicks++;
        if (dy > -0.03) {
            data.riseTicks++;
        } else {
            data.riseTicks = Math.max(0, data.riseTicks - 2);
        }
        if (data.riseTicks >= module.config().flyAirTicks()) {
            data.riseTicks = 0;
            module.flag(player, data, CheatType.FLY,
                    String.format(Locale.ROOT, "dy=%.3f air=%d", dy, data.airTicks));
        }
    }

    /**
     * Speed : budget de distance horizontale. La tolerance s'accumule quand le
     * joueur depasse la limite et se vide quand il marche normalement, ce qui
     * evite de sanctionner un saut ou un coup de recul isole.
     */
    private void checkSpeed(Player player, PlayerData data, double horizontal) {
        double allowed = maxHorizontal(player);
        data.speedBalance += horizontal - allowed;
        if (data.speedBalance <= 0) {
            data.speedBalance = 0;
            return;
        }
        data.speedBalance = Math.max(0, data.speedBalance - 0.01);
        if (data.speedBalance > module.config().speedMaxExcess()) {
            data.speedBalance = 0;
            module.flag(player, data, CheatType.SPEED,
                    String.format(Locale.ROOT, "%.2f b/t (max %.2f)", horizontal, allowed));
        }
    }

    private double maxHorizontal(Player player) {
        double allowed = player.isSprinting() ? 0.33 : 0.23;
        if (!player.isOnGround()) {
            allowed += 0.05;
        }
        PotionEffect speed = player.getPotionEffect(PotionEffectType.SPEED);
        if (speed != null) {
            allowed += 0.075 * (speed.getAmplifier() + 1);
        }
        PotionEffect jump = player.getPotionEffect(PotionEffectType.JUMP_BOOST);
        if (jump != null) {
            allowed += 0.02 * (jump.getAmplifier() + 1);
        }
        if (player.isInWater() || player.isInLava()) {
            allowed += 0.35;
        }
        if (player.getVelocity().lengthSquared() > 0.5) {
            allowed += 0.6;
        }
        Block below = player.getLocation().subtract(0, 0.2, 0).getBlock();
        Material type = below.getType();
        if (type == Material.ICE || type == Material.PACKED_ICE
                || type == Material.BLUE_ICE || type == Material.FROSTED_ICE) {
            allowed += 0.3;
        } else if (type == Material.SLIME_BLOCK || type == Material.HONEY_BLOCK) {
            allowed += 0.4;
        }
        return allowed;
    }

    /** Timer : trop de paquets de position par seconde. */
    private void checkTimer(Player player, PlayerData data, long now) {
        data.moveTimes[data.moveCursor++ % data.moveTimes.length] = now;
        int count = 0;
        for (long time : data.moveTimes) {
            if (time > 0 && now - time <= 1000L) {
                count++;
            }
        }
        if (module.config().debug() && now - data.lastTimerDebug >= 1000L) {
            data.lastTimerDebug = now;
            module.debug(player.getName() + " timer=" + count + " evt/s");
        }
        if (count > module.config().timerMaxMoves() && now - data.lastTimerFlag > 1200L) {
            data.lastTimerFlag = now;
            module.flag(player, data, CheatType.TIMER, count + " paquets/s");
        }
    }

    /**
     * NoFall : le client annonce onGround alors que le serveur le voit encore
     * descendre. impossible pour un joueur vraiment pose.
     */
    private void checkNoFall(Player player, PlayerData data, double dy) {
        if (!player.isOnGround()) {
            data.noFallTicks = 0;
            return;
        }
        if (dy < -0.06) {
            data.noFallTicks++;
        } else {
            data.noFallTicks = 0;
        }
        if (data.noFallTicks >= module.config().nofallTicks()) {
            data.noFallTicks = 0;
            module.flag(player, data, CheatType.NOFALL, String.format(Locale.ROOT, "dy=%.3f", dy));
        }
    }

    // ------------------------------------------------------------------
    // Combats
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker) || event.getEntity() == attacker) {
            return;
        }
        if (!module.active(attacker)) {
            return;
        }
        AntiCheatConfig config = module.config();
        PlayerData data = module.data(attacker);
        long now = System.currentTimeMillis();
        if (now < data.graceUntil) {
            return;
        }
        if (config.autoclickerEnabled()) {
            data.attacks.addLast(now);
            int clicks = PlayerData.count(data.attacks, now, 1000L);
            if (clicks > config.autoclickerMax() && now - data.lastClickFlag > 1000L) {
                data.lastClickFlag = now;
                module.flag(attacker, data, CheatType.AUTOCLICKER, clicks + " clics/s");
            }
        }
        if (!config.reachEnabled()) {
            return;
        }
        Entity victim = event.getEntity();
        double distance = AntiCheatUtil.distanceToBox(attacker.getEyeLocation(), victim);
        double limit = config.reachMaxAttack() + AntiCheatUtil.lagCompensation(attacker);
        if (distance > limit) {
            event.setCancelled(true);
            module.flag(attacker, data, CheatType.REACH,
                    String.format(Locale.ROOT, "coup a %.2f blocs (max %.2f)", distance, limit));
        }
    }

    // ------------------------------------------------------------------
    // Blocs
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!module.active(player)) {
            return;
        }
        AntiCheatConfig config = module.config();
        PlayerData data = module.data(player);
        long now = System.currentTimeMillis();
        if (now < data.graceUntil) {
            return;
        }
        if (config.reachEnabled()) {
            double distance = eyeToBlock(player, event.getBlockPlaced());
            double limit = config.reachMaxBlock() + AntiCheatUtil.lagCompensation(player);
            if (distance > limit) {
                event.setCancelled(true);
                module.flag(player, data, CheatType.REACH,
                        String.format(Locale.ROOT, "pose a %.2f blocs (max %.2f)", distance, limit));
                return;
            }
        }
        if (config.fastplaceEnabled()) {
            data.places.addLast(now);
            int places = PlayerData.count(data.places, now, 1000L);
            if (places > config.fastplaceMax()) {
                module.flag(player, data, CheatType.FASTPLACE, places + " poses/s");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!module.active(player)) {
            return;
        }
        AntiCheatConfig config = module.config();
        PlayerData data = module.data(player);
        long now = System.currentTimeMillis();
        if (now < data.graceUntil) {
            return;
        }
        if (config.reachEnabled()) {
            double distance = eyeToBlock(player, event.getBlock());
            double limit = config.reachMaxBlock() + 0.2 + AntiCheatUtil.lagCompensation(player);
            if (distance > limit) {
                event.setCancelled(true);
                module.flag(player, data, CheatType.REACH,
                        String.format(Locale.ROOT, "casse a %.2f blocs (max %.2f)", distance, limit));
                return;
            }
        }
        if (config.fastbreakEnabled()) {
            data.breaks.addLast(now);
            int breaks = PlayerData.count(data.breaks, now, 1000L);
            if (breaks > config.fastbreakMax()) {
                module.flag(player, data, CheatType.FASTBREAK, breaks + " casses/s");
            }
        }
    }

    private static double eyeToBlock(Player player, Block block) {
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        return player.getEyeLocation().distance(center);
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    /**
     * Recul, explosion ou propulseur : la vitesse imposee par le serveur ne
     * doit jamais etre prise pour de la triche.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onVictimDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && module.active(player)) {
            PlayerData data = module.data(player);
            data.graceUntil = Math.max(data.graceUntil, System.currentTimeMillis() + 1000L);
            data.speedBalance = 0;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVelocity(PlayerVelocityEvent event) {
        if (event.getVelocity().lengthSquared() <= 0.25 || !module.active(event.getPlayer())) {
            return;
        }
        PlayerData data = module.data(event.getPlayer());
        data.graceUntil = Math.max(data.graceUntil, System.currentTimeMillis() + 1000L);
        data.speedBalance = 0;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        PlayerData data = module.data(event.getPlayer());
        data.graceUntil = System.currentTimeMillis() + module.config().graceMillis();
        data.lastSafe = null;
        data.resetMotion();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        module.forget(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        PlayerData data = module.data(event.getPlayer());
        data.graceUntil = System.currentTimeMillis() + module.config().graceMillis();
        data.lastSafe = null;
        data.resetMotion();
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        // Les corrections de position envoyees par le serveur (cause UNKNOWN)
        // ne doivent pas rendre le joueur intouchable : seul un vrai
        // teleport (plugin, commande, perle, portail...) ouvre une grace.
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.UNKNOWN) {
            module.data(event.getPlayer()).tick = -1;
            return;
        }
        PlayerData data = module.data(event.getPlayer());
        data.graceUntil = Math.max(data.graceUntil, System.currentTimeMillis() + module.config().graceMillis());
        data.lastSafe = null;
        data.resetMotion();
    }
}
