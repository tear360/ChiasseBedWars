package fr.chiasse.bedwars.bomberman;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Regles cote evenements : pose de TNT, protections, degats, trappes et
 * nettoyage des deconnexions.
 */
public final class BombermanListener implements Listener {

    private final BombermanModule module;

    public BombermanListener(BombermanModule module) {
        this.module = module;
    }

    private BombermanSession sessionOf(Player player) {
        return player == null || module.sessions() == null
                ? null : module.sessions().byPlayer(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() == EquipmentSlot.OFF_HAND) {
            return;
        }
        Player player = event.getPlayer();
        BombermanSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR) {
            item = player.getInventory().getItemInMainHand();
        }
        Action action = event.getAction();
        if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            if (session.arena().isStartButton(event.getClickedBlock())) {
                event.setCancelled(true);
                session.drop();
                return;
            }
            if (session.arena().isBonusChest(event.getClickedBlock())) {
                event.setCancelled(true);
                player.sendMessage(fr.chiasse.bedwars.util.Text.c(module.plugin().messages().get(
                        module.plugin().messages().languageOf(player), "bmb.bonus-chest")));
                return;
            }
        }
        if (item != null && isTeamSelector(item)
                && (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            module.openTeamMenu(player);
            return;
        }
        if (item != null && item.getType() == Material.TNT && action == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            session.placeBomb(player, event.getClickedBlock(), event.getBlockFace());
        }
    }

    private boolean isTeamSelector(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer()
                .has(BombermanKeys.TEAM_SELECTOR, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && sessionOf(player) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        BombermanSession session = sessionOf(player);
        if (session == null) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.deathMessage(null);
        session.onDeath(player);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        BombermanSession session = sessionOf(event.getPlayer());
        if (session == null) {
            return;
        }
        Location spectator = session.arena().spectatorLocation();
        if (spectator != null) {
            event.setRespawnLocation(spectator);
        }
        module.plugin().tasks().later(1, () ->
                event.getPlayer().setGameMode(GameMode.SPECTATOR));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (module.queues() != null) {
            module.queues().leave(player.getUniqueId(), false);
        }
        BombermanSession session = sessionOf(player);
        if (session != null) {
            session.removePlayer(player.getUniqueId(), true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (sessionOf(event.getPlayer()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (sessionOf(event.getPlayer()) != null) {
            event.setCancelled(true);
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

    /** Un creeper allie commence sa meche : on remplace l'explosion vanilla. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrime(ExplosionPrimeEvent event) {
        if (!(event.getEntity() instanceof Creeper creeper)) {
            return;
        }
        if (!creeper.getPersistentDataContainer().has(BombermanKeys.CREEPER_OWNER,
                PersistentDataType.STRING)) {
            return;
        }
        BombermanSession session = module.sessions() == null
                ? null : module.sessions().byWorld(creeper.getWorld());
        if (session == null) {
            return;
        }
        event.setCancelled(true);
        event.setFire(false);
        session.creeperExplode(creeper);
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
