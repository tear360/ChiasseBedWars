package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * Regles cote evenements : pose et casse de laine, pouvoirs, recul, vies et
 * limites de l'arene.
 */
public final class BlockSumoListener implements Listener {

    private final BlockSumoModule module;

    public BlockSumoListener(BlockSumoModule module) {
        this.module = module;
    }

    private BlockSumoSession sessionOf(Player player) {
        return player == null || module.sessions() == null
                ? null : module.sessions().byPlayer(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() == EquipmentSlot.OFF_HAND) {
            return;
        }
        BlockSumoSession session = sessionOf(event.getPlayer());
        if (session == null) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR) {
            return;
        }
        Action action = event.getAction();
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            if (session.usePower(event.getPlayer(), item)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        BlockSumoSession session = sessionOf(event.getPlayer());
        if (session == null) {
            return;
        }
        ItemStack item = event.getItemInHand();
        if (session.state() != BlockSumoSession.State.PLAYING
                || !session.alive(event.getPlayer().getUniqueId())
                || item == null || !item.getType().name().endsWith("_WOOL")) {
            event.setCancelled(true);
            return;
        }
        session.registerWool(event.getPlayer(), event.getBlockPlaced());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        BlockSumoSession session = sessionOf(event.getPlayer());
        if (session == null) {
            return;
        }
        if (session.isPlacedWool(event.getBlock())) {
            session.breakWool(event.getBlock());
            event.setDropItems(false);
            event.getPlayer().playSound(event.getBlock().getLocation(),
                    Sound.BLOCK_WOOL_BREAK, 1.0f, 1.0f);
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && sessionOf(player) != null) {
            event.setCancelled(true);
        }
    }

    /**
     * Le sumo ne retire pas de coeurs : les coups poussent seulement.
     * Le recul est applique a la main puisque les degats sont annules.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)
                || !(event.getDamager() instanceof Player attacker)) {
            return;
        }
        BlockSumoSession session = sessionOf(victim);
        if (session == null || session.state() != BlockSumoSession.State.PLAYING
                || !session.alive(victim.getUniqueId())) {
            return;
        }
        if (sessionOf(attacker) != session) {
            return;
        }
        Vector direction = victim.getLocation().toVector()
                .subtract(attacker.getLocation().toVector());
        if (direction.lengthSquared() < 0.01) {
            direction = attacker.getLocation().getDirection().clone();
        }
        direction.normalize().multiply(0.9).setY(0.38);
        victim.setVelocity(direction);
        victim.playSound(victim.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.7f, 1.1f);
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        String id = projectile.getPersistentDataContainer()
                .get(BlockSumoKeys.PROJECTILE, PersistentDataType.STRING);
        if (id == null) {
            return;
        }
        BlockSumoSession session = module.sessions().byWorld(projectile.getWorld());
        if (session == null || session.state() != BlockSumoSession.State.PLAYING) {
            projectile.remove();
            return;
        }
        if (id.equals("trident")) {
            session.explode(projectile);
        } else if (id.equals("snowball")) {
            if (event.getHitEntity() instanceof Player victim && session.alive(victim.getUniqueId())) {
                session.snowballHit(projectile, victim);
            } else {
                projectile.remove();
            }
        } else {
            projectile.remove();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        BlockSumoSession session = sessionOf(event.getEntity());
        if (session == null) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.deathMessage(null);
        session.onDeath(event.getEntity());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        BlockSumoSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        BlockSumoPlayer bp = session.player(player.getUniqueId());
        if (bp == null) {
            return;
        }
        if (bp.alive()) {
            event.setRespawnLocation(session.arena().spawn(bp.island()));
            module.plugin().tasks().later(1, () -> player.setGameMode(GameMode.SURVIVAL));
        } else {
            event.setRespawnLocation(session.arena().spectator());
            module.plugin().tasks().later(1, () -> player.setGameMode(GameMode.SPECTATOR));
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        BlockSumoSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        if (session.state() != BlockSumoSession.State.PLAYING) {
            // Salle d'attente : un joueur qui sort de son ile retombe sur son ile.
            if (to.getY() < BlockSumoArena.VOID_Y || !session.arena().withinHorizontal(to)) {
                session.returnToIsland(player, false);
            }
            return;
        }
        if (!session.alive(player.getUniqueId())) {
            return;
        }
        if (to.getY() < BlockSumoArena.VOID_Y) {
            session.loseLife(session.player(player.getUniqueId()), "bsumo.reason.void");
            return;
        }
        if (!session.arena().withinHorizontal(to)) {
            session.returnToIsland(player, false);
        } else if (to.getY() > session.arena().maxHeight()) {
            session.returnToIsland(player, true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (module.queues() != null) {
            module.queues().leave(player.getUniqueId(), false);
        }
        BlockSumoSession session = sessionOf(player);
        if (session != null) {
            session.removePlayer(player.getUniqueId(), true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (sessionOf(event.getPlayer()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && sessionOf(player) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        if (module.arena() != null && module.arena().isArenaWorld(event.getLocation().getWorld())) {
            event.blockList().clear();
        }
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        if (module.arena() != null && module.arena().isArenaWorld(event.getBlock().getWorld())) {
            event.blockList().clear();
        }
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent event) {
        if (module.arena() == null || !module.arena().isArenaWorld(event.getLocation().getWorld())) {
            return;
        }
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM) {
            event.setCancelled(true);
        }
    }
}
