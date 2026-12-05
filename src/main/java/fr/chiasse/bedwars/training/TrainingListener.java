package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Protections, détection de progression et règles du mode entraînement.
 */
public final class TrainingListener implements Listener {

    private final ChiasseBedWars plugin;
    private final TrainingServiceImpl service;

    public TrainingListener(ChiasseBedWars plugin, TrainingServiceImpl service) {
        this.plugin = plugin;
        this.service = service;
    }

    private boolean inTraining(World world) {
        return world != null && service.world() != null && world.equals(service.world());
    }

    private boolean inTraining(Location location) {
        return location != null && inTraining(location.getWorld());
    }

    // ------------------------------------------------------------------
    // Blocs
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlock();
        if (!inTraining(block.getWorld())) {
            return;
        }
        Player player = event.getPlayer();
        TrainingSession session = service.session(player.getUniqueId());
        if (session == null || session.finished() || service.map() == null) {
            event.setCancelled(true);
            return;
        }
        if (session.type() != CourseType.BRIDGE) {
            event.setCancelled(true);
            return;
        }
        if (!service.map().inBridgeZone(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        service.onBlockPlaced(player, block);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!inTraining(block.getWorld())) {
            return;
        }
        Player player = event.getPlayer();
        TrainingSession session = service.session(player.getUniqueId());
        if (session == null) {
            event.setCancelled(true);
            return;
        }
        Location location = block.getLocation();
        if (session.type() == CourseType.BED
                && service.map() != null
                && service.map().bedReset != null
                && service.map().bedReset.contains(location)) {
            session.start();
            if (block.getType() == Material.RED_BED) {
                event.setDropItems(false);
                plugin.tasks().later(1L, () -> {
                    if (player.isOnline()) {
                        service.onBedBroken(player, session);
                    }
                });
            }
            return;
        }
        if (session.ownsBlock(location)) {
            session.placedBlocks().remove(TrainingSession.key(location));
            event.setDropItems(false);
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onExplode(EntityExplodeEvent event) {
        if (inTraining(event.getLocation().getWorld())) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onIgnite(BlockIgniteEvent event) {
        if (inTraining(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBurn(BlockBurnEvent event) {
        if (inTraining(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFlow(BlockFromToEvent event) {
        if (inTraining(event.getBlock().getWorld())) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Déplacements / progression
    // ------------------------------------------------------------------

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (!inTraining(to)) {
            return;
        }
        Location from = event.getFrom();
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }
        TrainingSession session = service.session(event.getPlayer().getUniqueId());
        if (session == null || session.finished()) {
            return;
        }
        if (session.type() == CourseType.PARKOUR) {
            service.checkParkour(event.getPlayer(), session);
        } else if (session.type() == CourseType.BRIDGE
                && service.map() != null
                && service.map().inBridgeFinish(to)) {
            service.complete(event.getPlayer(), session);
        }
    }

    // ------------------------------------------------------------------
    // Dégâts / mort
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (inTraining(player.getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        if (!inTraining(victim.getWorld())) {
            return;
        }
        Player attacker = resolveAttacker(event.getDamager());
        if (attacker != null && service.duels().canDamage(attacker, victim)) {
            return;
        }
        event.setCancelled(true);
    }

    private Player resolveAttacker(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof Projectile projectile) {
            Projectile source = projectile;
            if (source.getShooter() instanceof Player shooter) {
                return shooter;
            }
        }
        return null;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        if (!inTraining(zombie.getWorld())) {
            return;
        }
        String marker = zombie.getPersistentDataContainer()
                .get(TrainingKits.dummyKey(plugin), PersistentDataType.STRING);
        if (marker == null) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        Player killer = zombie.getKiller();
        if (killer == null || !marker.equals(killer.getUniqueId().toString())) {
            return;
        }
        TrainingSession session = service.session(killer.getUniqueId());
        if (session != null && session.type() == CourseType.PVP) {
            service.onDummyKilled(killer, session);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!inTraining(player.getWorld())) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.setKeepInventory(true);
        event.setKeepLevel(true);
        if (service.duels().inDuel(player.getUniqueId())) {
            service.duels().handleDeath(player);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (!inTraining(event.getPlayer().getWorld())) {
            return;
        }
        TrainingMap map = service.map();
        if (map == null) {
            return;
        }
        TrainingSession session = service.session(event.getPlayer().getUniqueId());
        Location location = session == null ? map.hubLocation() : map.spawnFor(session.type());
        if (location != null) {
            event.setRespawnLocation(location);
        }
    }

    // ------------------------------------------------------------------
    // Interactions
    // ------------------------------------------------------------------

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!inTraining(player.getWorld())) {
            return;
        }
        String action = TrainingKits.action(plugin, event.getItem());
        if (action == null) {
            return;
        }
        event.setCancelled(true);
        if ("quit".equals(action)) {
            service.leave(player.getUniqueId());
        } else if ("restart".equals(action)) {
            TrainingSession session = service.session(player.getUniqueId());
            service.startSession(player, session == null ? CourseType.BRIDGE.name() : session.type().name());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!inTraining(player.getWorld())) {
            return;
        }
        if (event.getInventory().getHolder() instanceof Menu) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (inTraining(event.getPlayer().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (inTraining(event.getPlayer().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && inTraining(player.getWorld())) {
            event.setCancelled(true);
            player.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (service.inTraining(event.getPlayer().getUniqueId())) {
            service.handleQuit(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        if (!inTraining(event.getPlayer().getWorld())) {
            return;
        }
        if (!service.inTraining(event.getPlayer().getUniqueId())) {
            TrainingMap map = service.map();
            if (map != null && map.hubLocation() != null) {
                event.getPlayer().teleport(map.hubLocation());
            }
        }
    }

    /** Résumé lisible de l'état du module, utilisé par /bw status. */
    public String status() {
        return "Entraînement: " + service.sessions().size() + " session(s), "
                + service.duels().activeCount() + " duel(s), "
                + (Bukkit.getWorld(TrainingServiceImpl.WORLD_NAME) != null ? "monde chargé" : "monde absent");
    }
}
