package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.menu.Menu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Gère les items de contrôle du replay et protège l'inventaire du spectateur.
 */
public final class ReplayListener implements Listener {

    private final ReplayModule module;

    public ReplayListener(ReplayModule module) {
        this.module = module;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        ReplayServiceImpl service = module.serviceOrNull();
        if (service == null) {
            return;
        }
        Player player = event.getPlayer();
        ReplayPlayer replay = service.session(player.getUniqueId());
        if (replay == null) {
            return;
        }
        String action = ReplayControls.actionOf(event.getItem());
        event.setCancelled(true);
        if (action == null || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK || event.getAction() == Action.RIGHT_CLICK_AIR
                || event.getAction() == Action.LEFT_CLICK_BLOCK || event.getAction() == Action.LEFT_CLICK_AIR) {
            switch (action) {
                case ReplayControls.PAUSE -> {
                    boolean paused = replay.togglePause();
                    module.plugin().messages().send(player, paused ? "replay.paused" : "replay.resumed");
                }
                case ReplayControls.SPEED -> {
                    replay.setSpeed(replay.session().nextSpeed());
                    module.plugin().messages().send(player, "replay.speed",
                            "speed", String.format("%.1f", replay.session().speed()));
                }
                case ReplayControls.CAMERA -> new SpectatorCameraMenu(service, module.plugin(), replay).open(player);
                case ReplayControls.TIMELINE -> new ReplayControlsMenu(service, module.plugin(), replay).open(player);
                case ReplayControls.QUIT -> {
                    player.closeInventory();
                    service.stop(player);
                }
                default -> {
                    // action inconnue : ignoree
                }
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        ReplayServiceImpl service = module.serviceOrNull();
        if (service != null && service.playing(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof Menu) {
            return;
        }
        ReplayServiceImpl service = module.serviceOrNull();
        if (service != null && service.playing(event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ReplayServiceImpl service = module.serviceOrNull();
        if (service != null) {
            service.toStop(event.getPlayer().getUniqueId());
        }
    }
}
