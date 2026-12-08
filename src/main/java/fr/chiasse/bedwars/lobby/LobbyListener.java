package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Protection et interactions du lobby.
 */
public final class LobbyListener implements Listener {

    private final ChiasseBedWars plugin;
    private final LobbyServiceImpl lobby;
    private final Map<UUID, Long> npcCooldown = new HashMap<>();

    public LobbyListener(ChiasseBedWars plugin, LobbyServiceImpl lobby) {
        this.plugin = plugin;
        this.lobby = lobby;
    }

    private boolean isAdmin(Player player) {
        return player.hasPermission("chiasse.bedwars.admin");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        event.joinMessage(null);
        Player player = event.getPlayer();
        plugin.tasks().later(2, () -> {
            if (player.isOnline()) {
                lobby.send(player);
                if (lobby.holograms() != null) {
                    lobby.holograms().applyVisibility(player);
                }
                if (lobby.npcs() != null) {
                    lobby.npcs().applyVisibility(player);
                }
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.quitMessage(null);
        Player player = event.getPlayer();
        lobby.parkour().quit(player);
        lobby.social().onQuit(player);
        lobby.dailyRewards().forget(player.getUniqueId());
        plugin.menus().forget(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (lobby.inLobby(event.getPlayer()) && !isAdmin(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (lobby.inLobby(event.getPlayer()) && !isAdmin(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity().getWorld().equals(lobby.world())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getEntity().getWorld().equals(lobby.world())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (event.getEntity().getWorld().equals(lobby.world())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (lobby.inLobby(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (lobby.inLobby(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof Menu) {
            return;
        }
        if (event.getWhoClicked() instanceof Player player && lobby.inLobby(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Menu menu && event.getPlayer() instanceof Player player) {
            menu.closed(player);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!lobby.inLobby(player)) {
            return;
        }
        if (event.getHand() == EquipmentSlot.OFF_HAND) {
            event.setCancelled(true);
            return;
        }
        ItemStack item = event.getItem();
        String itemId = LobbyItems.idOf(item);
        if (itemId != null) {
            event.setCancelled(true);
            openItem(player, itemId);
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        if (isAdmin(player) && player.isSneaking()) {
            return;
        }
        event.setCancelled(true);
        Block block = event.getClickedBlock();
        BwApi api = Services.ready() ? Services.api() : null;
        if (block.getType() == Material.CHEST) {
            int[] chest = LobbyLayout.DAILY_CHEST;
            if (block.getX() == chest[0] && block.getZ() == chest[1]) {
                lobby.dailyRewards().open(player);
                return;
            }
        }
        if (block.getType() == Material.BARREL && lobby.social().handleEgg(player, block)) {
            return;
        }
        if (api != null && block.getType() == Material.BARREL) {
            plugin.messages().sendRaw(player, "&7Ce coffre est vide... pour l'instant.");
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        handleEntityInteract(event.getPlayer(), event.getRightClicked(), event);
    }

    @EventHandler
    public void onInteractAtEntity(org.bukkit.event.player.PlayerInteractAtEntityEvent event) {
        handleEntityInteract(event.getPlayer(), event.getRightClicked(), event);
    }

    private void handleEntityInteract(Player player, Entity entity,
                                      org.bukkit.event.Cancellable event) {
        if (!lobby.inLobby(player)) {
            return;
        }
        if (entity instanceof ArmorStand) {
            event.setCancelled(true);
        }
        long now = System.currentTimeMillis();
        if (now - npcCooldown.getOrDefault(player.getUniqueId(), 0L) < 250L) {
            event.setCancelled(true);
            return;
        }
        npcCooldown.put(player.getUniqueId(), now);
        event.setCancelled(true);
        if (lobby.showcase() != null && lobby.showcase().handle(player, entity)) {
            return;
        }
        if (lobby.npcs() != null) {
            lobby.npcs().handleInteract(player, entity);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (lobby.world() == null || !player.getWorld().equals(lobby.world())) {
            return;
        }
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        if (to.getY() < lobby.voidY()) {
            player.teleport(lobby.spawnLocation());
            lobby.parkour().reset(player, false);
            return;
        }
        if (event.getFrom().getBlockX() == to.getBlockX()
                && event.getFrom().getBlockY() == to.getBlockY()
                && event.getFrom().getBlockZ() == to.getBlockZ()) {
            return;
        }
        lobby.parkour().onMove(player, to);
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getLocation().getWorld() != null
                && event.getLocation().getWorld().equals(lobby.world())
                && (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
                || event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CHUNK_GEN)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onWeather(WeatherChangeEvent event) {
        if (event.getWorld().equals(lobby.world()) && event.toWeatherState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFlow(BlockFromToEvent event) {
        if (event.getBlock().getWorld().equals(lobby.world())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        if (event.getLocation().getWorld().equals(lobby.world())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        if (event.getBlock().getWorld().equals(lobby.world())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucket(PlayerBucketEmptyEvent event) {
        if (lobby.inLobby(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (lobby.inLobby(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (lobby.inLobby(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (lobby.spawnLocation() != null && lobby.world() != null) {
            BwApi api = Services.ready() ? Services.api() : null;
                        if (api == null || api.games().byPlayer(event.getPlayer().getUniqueId()).isEmpty()) {
                event.setRespawnLocation(lobby.spawnLocation());
                plugin.tasks().later(1, () -> {
                    lobby.send(event.getPlayer());
                    applyHologramVisibility(event.getPlayer());
                });
            }
        }
    }

    /** Le changement de monde recree le suivi des entites : on re-applique. */
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.tasks().later(1, () -> applyHologramVisibility(event.getPlayer()));
    }

    private void applyHologramVisibility(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        if (lobby.holograms() != null) {
            lobby.holograms().applyVisibility(player);
        }
        if (lobby.npcs() != null) {
            lobby.npcs().applyVisibility(player);
        }
    }

    private void openItem(Player player, String id) {
        BwApi api = Services.ready() ? Services.api() : null;
        try {
            switch (id) {
                case LobbyItems.QUEUE -> {
                    if (plugin.gamemodes() != null) {
                        plugin.gamemodes().openSelector(player);
                    } else {
                        new QueueMenu(plugin).open(player);
                    }
                }
                case LobbyItems.SERVER -> {
                    if (!new ServerDialog(plugin).open(player)) {
                        new ServerMenu(plugin, false).open(player);
                    }
                }
                case LobbyItems.SOCIAL -> lobby.social().open(player);
                case LobbyItems.DAILY -> lobby.dailyRewards().open(player);
                case LobbyItems.COSMETICS -> {
                    if (api != null) {
                        api.cosmetics().openMenu(player);
                    }
                }
                default -> {
                }
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Menu lobby " + id + " indisponible : " + exception.getMessage());
            plugin.messages().send(player, "general.disabled");
        }
    }
}
