package fr.chiasse.bedwars.sheepwars;

import fr.chiasse.bedwars.NamespacedKeys;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.sheepwars.sheep.SheepLauncher;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * Regles SheepWars cote evenements : lancement, protections, morts, neutres et
 * nettoyage a la deconnexion.
 */
public final class SheepWarsListener implements Listener {

    private final SheepWarsModule module;

    public SheepWarsListener(SheepWarsModule module) {
        this.module = module;
    }

    private SwSession sessionOf(Player player) {
        return module.sessions() == null ? null : module.sessions().byPlayer(player.getUniqueId());
    }

    // ------------------------------------------------------------------
    // Lancement
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() == EquipmentSlot.OFF_HAND) {
            return;
        }
        SwSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        ItemStack item = event.getItem();
        if (item != null && SheepItems.isSheepItem(module.plugin(), item)
                && (event.getAction() == Action.RIGHT_CLICK_AIR
                || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
                SwPlayer swPlayer = session.player(player.getUniqueId());
                if (session.magicWools().tryActivate(event.getClickedBlock().getLocation().add(0.5, 0.5, 0.5),
                        swPlayer)) {
                    return;
                }
            }
            SheepLauncher.throwByHand(session, player, item);
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                && event.getClickedBlock().getType().name().endsWith("_WOOL")) {
            SwPlayer swPlayer = session.player(player.getUniqueId());
            if (swPlayer != null && session.magicWools().tryActivate(
                    event.getClickedBlock().getLocation().add(0.5, 0.5, 0.5), swPlayer)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        SwSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (SheepItems.isSheepItem(module.plugin(), offhand)) {
            event.setCancelled(true);
            Vector direction = event.getProjectile().getVelocity().clone();
            SheepLauncher.shoot(session, player, offhand, direction);
            if (event.getProjectile().isValid()) {
                event.getProjectile().remove();
            }
        }
    }

    // ------------------------------------------------------------------
    // Combat et mort
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        SwSession session = sessionOf(victim);
        if (session == null) {
            return;
        }
        SwPlayer swVictim = session.player(victim.getUniqueId());
        if (event.getDamager() instanceof Player attacker) {
            SwPlayer swAttacker = session.player(attacker.getUniqueId());
            if (swVictim != null && swAttacker != null && swVictim.team() == swAttacker.team()) {
                event.setCancelled(true);
                return;
            }
        }
        if (swVictim != null && !swVictim.alive()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        SwSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        event.setDroppedExp(0);
        event.getDrops().clear();
        event.deathMessage(null);
        Player killer = player.getKiller();
        session.onDeath(player, killer);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        SwSession session = sessionOf(event.getPlayer());
        if (session == null) {
            return;
        }
        Location spectator = session.spectatorLocation();
        if (spectator != null) {
            event.setRespawnLocation(spectator);
        }
        module.plugin().tasks().later(1, () -> event.getPlayer().setGameMode(GameMode.SPECTATOR));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (module.queues() != null) {
            module.queues().leave(player.getUniqueId(), false);
        }
        SwSession session = sessionOf(player);
        if (session != null) {
            session.removePlayer(player.getUniqueId(), true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (module.resourcePack() != null && module.resourcePack().enabled()) {
            module.plugin().tasks().laterSeconds(1.5, () -> {
                if (event.getPlayer().isOnline()) {
                    module.resourcePack().send(event.getPlayer());
                }
            });
        }
    }

    // ------------------------------------------------------------------
    // Protection de la map
    // ------------------------------------------------------------------

    private boolean inSheepWarsWorld(org.bukkit.World world) {
        return world != null && module.sessions() != null && module.sessions().byWorld(world) != null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!inSheepWarsWorld(event.getBlock().getWorld())) {
            return;
        }
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE
                && player.hasPermission("chiasse.bedwars.sheepwars.admin")) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!inSheepWarsWorld(event.getBlock().getWorld())) {
            return;
        }
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE
                && event.getPlayer().hasPermission("chiasse.bedwars.sheepwars.admin")) {
            return;
        }
        if (event.getBlock().getType().name().endsWith("_WOOL")) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (sessionOf(event.getPlayer()) != null
                && SheepItems.isSheepItem(module.plugin(), event.getItemDrop().getItemStack())) {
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
        if (inSheepWarsWorld(event.getLocation().getWorld())) {
            event.blockList().clear();
        }
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        if (inSheepWarsWorld(event.getBlock().getWorld())) {
            event.blockList().clear();
        }
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent event) {
        if (!inSheepWarsWorld(event.getLocation().getWorld())) {
            return;
        }
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM
                || event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.COMMAND) {
            return;
        }
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
                || event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CHUNK_GEN) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Moutons neutres
    // ------------------------------------------------------------------

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        SwSession session = sessionOf(event.getPlayer());
        if (session == null) {
            return;
        }
        if (event.getRightClicked().getPersistentDataContainer()
                .has(NamespacedKeys.SW_NEUTRAL, PersistentDataType.STRING)) {
            event.setCancelled(true);
            session.neutralSheep().capture(event.getPlayer(), event.getRightClicked());
        }
    }

    /** Utilitaire expose pour les tests manuels. */
    public static Location front(Player player, double distance) {
        return player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(distance));
    }

    /** Couleur de laine a partir d'un nom de bonus (utilise par l'editeur). */
    public static org.bukkit.Material wool(String bonus) {
        return SwMapGenerator.woolMaterial(bonus);
    }
}
