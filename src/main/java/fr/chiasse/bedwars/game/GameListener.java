package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.model.GameState;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Ecouteur unique du module de jeu : redirige chaque evenement vers la partie
 * concernee et applique les protections.
 */
public final class GameListener implements Listener {

    private final GameServiceImpl service;

    public GameListener(GameServiceImpl service) {
        this.service = service;
    }

    private Game game(Player player) {
        return player == null ? null : service.gameOf(player.getUniqueId());
    }

    // ------------------------------------------------------------------
    // Construction
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Game game = game(player);
        if (game == null) {
            return;
        }
        if (!game.state().active()) {
            event.setCancelled(true);
            return;
        }
        Block block = event.getBlockPlaced();
        Location location = block.getLocation();
        if (game.world() != null && !block.getWorld().getName().equals(game.world().getName())) {
            event.setCancelled(true);
            return;
        }
        if (!game.inArena(location)) {
            event.setCancelled(true);
            player.sendActionBar(Text.c("&cHors de l'arène !"));
            return;
        }
        if (!game.validBuildHeight(location)) {
            event.setCancelled(true);
            player.sendActionBar(Text.c("&cHauteur maximale atteinte."));
            return;
        }
        if (game.generatorProtected(block)) {
            event.setCancelled(true);
            player.sendActionBar(Text.c("&cTu ne peux pas construire sur un générateur."));
            return;
        }
        game.buildGuard().mark(block);
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp != null) {
            gp.addBlock();
        }
        game.logReplay("block_place", block.getType().name());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Game game = game(player);
        if (game == null) {
            return;
        }
        if (!game.state().active()) {
            event.setCancelled(true);
            return;
        }
        Block block = event.getBlock();
        if (game.world() != null && !block.getWorld().getName().equals(game.world().getName())) {
            event.setCancelled(true);
            return;
        }
        TeamColor bedOwner = game.bedOwner(block);
        if (bedOwner != null) {
            event.setCancelled(true);
            GamePlayer gp = game.player(player.getUniqueId());
            if (gp == null) {
                return;
            }
            if (gp.team() == bedOwner) {
                player.sendActionBar(Text.c("&cC'est ton propre lit !"));
                return;
            }
            GameTeam team = game.team(bedOwner);
            if (team != null && team.bedAlive()) {
                game.destroyBed(team, player);
            }
            return;
        }
        if (!game.buildGuard().isPlaced(block)) {
            event.setCancelled(true);
            player.sendActionBar(Text.c("&cCe bloc est protégé."));
            return;
        }
        if (game.generatorProtected(block)) {
            event.setCancelled(true);
            return;
        }
        game.buildGuard().unmark(block);
        game.logReplay("block_break", block.getType().name());
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        Game game = service.gameInWorld(event.getLocation().getWorld());
        if (game == null) {
            return;
        }
        event.blockList().removeIf(block -> game.bedOwner(block) != null
                || game.generatorProtected(block)
                || !game.buildGuard().isPlaced(block));
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        Game game = service.gameInWorld(event.getBlock().getWorld());
        if (game == null) {
            return;
        }
        event.blockList().removeIf(block -> game.bedOwner(block) != null
                || game.generatorProtected(block)
                || !game.buildGuard().isPlaced(block));
    }

    // ------------------------------------------------------------------
    // Combat
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Game game = game(player);
        if (game != null) {
            game.combat().handleDamage(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Game game = game(event.getEntity());
        if (game != null) {
            game.combat().handleDeath(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        Game game = game(event.getPlayer());
        if (game != null) {
            game.combat().handleRespawn(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onVoidDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.VOID) {
            return;
        }
        if (event.getEntity() instanceof Player player) {
            Game game = game(player);
            if (game != null && game.state().active()) {
                game.combat().voidDeath(player);
            }
        }
    }

    // ------------------------------------------------------------------
    // Interactions et deplacements
    // ------------------------------------------------------------------

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Game game = game(player);
        if (game == null) {
            return;
        }
        ItemStack item = event.getItem();
        if (item != null && (event.getAction() == Action.RIGHT_CLICK_AIR
                || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            Material type = item.getType();
            if (type == Material.COMPASS) {
                event.setCancelled(true);
                game.openShop(player);
                player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.7f, 1.1f);
                return;
            }
            if (type == Material.NETHER_STAR) {
                event.setCancelled(true);
                game.openUpgrades(player);
                return;
            }
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && !game.state().active()) {
            event.setCancelled(true);
        }
        if (event.getAction() == Action.PHYSICAL) {
            return;
        }
        if (!game.state().active() && item != null && (item.getType() == Material.ENDER_PEARL
                || item.getType() == Material.WATER_BUCKET || item.getType() == Material.TNT)) {
            event.setCancelled(true);
            return;
        }
        if (game.state().active() && item != null && (item.getType() == Material.ENDER_PEARL
                || item.getType() == Material.TNT || item.getType() == Material.FIREWORK_ROCKET)) {
            game.logReplay("item_use", item.getType().name());
        }
    }

    @EventHandler
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager villager)) {
            return;
        }
        PersistentDataContainer data = villager.getPersistentDataContainer();
        String kind = data.get(fr.chiasse.bedwars.NamespacedKeys.GAME_NPC,
                PersistentDataType.STRING);
        if (kind == null) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        Game game = game(player);
        if (game == null) {
            return;
        }
        TeamColor owner = game.npcTeam(villager);
        GamePlayer gp = game.player(player.getUniqueId());
        if (owner != null && (gp == null || gp.team() != owner)) {
            player.sendActionBar(Text.c("&cCette boutique appartient à une autre équipe."));
            return;
        }
        if (kind.equals("upgrade")) {
            game.openUpgrades(player);
        } else {
            game.openShop(player);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.6f, 1.2f);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Game game = game(player);
        if (game == null) {
            return;
        }
        if (!game.state().active()) {
            return;
        }
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp == null || gp.spectator()) {
            return;
        }
        int voidY = game.plugin().config().integer("gameplay.void-kill-y", 0);
        if (event.getTo().getY() < voidY && gp.alive()) {
            game.combat().voidDeath(player);
            return;
        }
        if (gp.alive()) {
            game.checkTrap(player);
        }
        Location teamSpawn = gp.alive() && game.teamOf(player.getUniqueId()) != null
                ? game.teamOf(player.getUniqueId()).spawn() : null;
        if (gp.alive()) {
            // Limite de hauteur : empeche de grimper a l'infini au-dessus de l'arene.
            int maxY = game.plugin().config().integer("gameplay.max-build-height", 200);
            if (event.getTo().getY() > maxY) {
                if (teamSpawn != null) {
                    player.teleport(teamSpawn);
                    player.setFallDistance(0);
                    player.sendActionBar(Text.c(game.plugin().messages().get(
                            game.plugin().messages().languageOf(player), "bw.bounds.height")));
                }
                return;
            }
            // Limite horizontale : filet de securite si l'arene n'a pas de bornes.
            Location center = game.center();
            if (center != null && center.getWorld() != null
                    && center.getWorld().equals(event.getTo().getWorld())) {
                int maxDistance = Math.max(64, game.plugin().config().integer(
                        "gameplay.max-horizontal-distance", 220));
                if (event.getTo().distanceSquared(center) > (double) maxDistance * maxDistance) {
                    if (teamSpawn != null) {
                        player.teleport(teamSpawn);
                        player.setFallDistance(0);
                        player.sendActionBar(Text.c(game.plugin().messages().get(
                                game.plugin().messages().languageOf(player), "bw.bounds.zone")));
                    }
                    return;
                }
            }
        }
        if (gp.alive() && !game.inArena(event.getTo())) {
            Location spawn = game.teamOf(player.getUniqueId()) == null
                    ? null : game.teamOf(player.getUniqueId()).spawn();
            if (spawn != null) {
                player.teleport(spawn);
                player.sendActionBar(Text.c("&cTu as quitté l'arène, retour au spawn."));
            }
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                && event.getCause() != PlayerTeleportEvent.TeleportCause.CHORUS_FRUIT) {
            return;
        }
        Game game = game(event.getPlayer());
        if (game != null && event.getTo() != null && !game.inArena(event.getTo())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Text.c("&cTéléportation hors de l'arène bloquée."));
        }
    }

    @EventHandler
    public void onFlight(PlayerToggleFlightEvent event) {
        Game game = game(event.getPlayer());
        if (game != null && game.state().active() && event.getPlayer().getGameMode() != GameMode.SPECTATOR) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Game game = game(event.getPlayer());
        if (game == null) {
            return;
        }
        if (!game.state().active()) {
            event.setCancelled(true);
        }
    }

    @SuppressWarnings("deprecation")
    @EventHandler
    public void onPickup(PlayerPickupItemEvent event) {
        Game game = game(event.getPlayer());
        if (game == null) {
            return;
        }
        GamePlayer gp = game.player(event.getPlayer().getUniqueId());
        if (gp == null) {
            return;
        }
        Material type = event.getItem().getItemStack().getType();
        if (type == Material.IRON_INGOT || type == Material.GOLD_INGOT
                || type == Material.DIAMOND || type == Material.EMERALD) {
            gp.addResource(event.getItem().getItemStack().getAmount());
        }
    }

    // ------------------------------------------------------------------
    // Connexion
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        service.handleQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        service.handleJoin(event.getPlayer());
    }
}
