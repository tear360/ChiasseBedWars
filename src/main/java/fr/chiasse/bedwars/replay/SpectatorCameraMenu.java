package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Sélection du mode caméra et de la vitesse de déplacement.
 */
public final class SpectatorCameraMenu extends Menu {

    private final ReplayServiceImpl service;
    private final ReplayPlayer player;

    public SpectatorCameraMenu(ReplayServiceImpl service, ChiasseBedWars plugin, ReplayPlayer player) {
        super(plugin, "&8Replay", 3);
        this.service = service;
        this.player = player;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.replay.camera.title");
    }

    @Override
    public void build(Player viewer) {
        SpectatorCamera camera = player.camera();
        SpectatorCamera.Mode current = player.session().camera();
        String selected = tr(viewer, "gui.replay.camera.selected");
        String activate = tr(viewer, "gui.replay.camera.activate");

        set(10, Items.make(Material.ENDER_EYE, tr(viewer, "gui.replay.camera.free.name"),
                        tr(viewer, "gui.replay.camera.free.lore"),
                        current == SpectatorCamera.Mode.FREE ? selected : activate),
                p -> {
                    player.setCamera(SpectatorCamera.Mode.FREE);
                    refresh(p);
                });
        set(11, Items.make(Material.PLAYER_HEAD, tr(viewer, "gui.replay.camera.follow.name"),
                        tr(viewer, "gui.replay.camera.follow.lore"),
                        current == SpectatorCamera.Mode.FOLLOW ? selected : activate),
                p -> {
                    player.setCamera(SpectatorCamera.Mode.FOLLOW);
                    refresh(p);
                });
        set(12, Items.make(Material.SPYGLASS, tr(viewer, "gui.replay.camera.first.name"),
                        trLore(viewer, "gui.replay.camera.first.lore")),
                p -> {
                    if (p.isSneaking()) {
                        player.nextCameraTarget();
                    } else {
                        player.setCamera(SpectatorCamera.Mode.FIRST_PERSON);
                    }
                    refresh(p);
                });
        set(13, Items.make(Material.ARMOR_STAND, tr(viewer, "gui.replay.camera.third.name"),
                        tr(viewer, "gui.replay.camera.third.lore"),
                        current == SpectatorCamera.Mode.THIRD_PERSON ? selected : activate),
                p -> {
                    player.setCamera(SpectatorCamera.Mode.THIRD_PERSON);
                    refresh(p);
                });

        String speed = String.format("%.1f", camera.speed(viewer));
        set(15, Items.make(Material.FEATHER, tr(viewer, "gui.replay.camera.speed-minus"),
                tr(viewer, "gui.replay.camera.speed", "speed", speed)), p -> {
            camera.setSpeed(p, Math.max(0.2, camera.speed(p) - 0.2));
            refresh(p);
        });
        set(16, Items.make(Material.SUGAR, tr(viewer, "gui.replay.camera.speed-plus"),
                tr(viewer, "gui.replay.camera.speed", "speed", speed)), p -> {
            camera.setSpeed(p, Math.min(4.0, camera.speed(p) + 0.2));
            refresh(p);
        });

        set(22, Items.make(Material.ARROW, tr(viewer, "gui.replay.camera.back")),
                p -> new ReplayControlsMenu(service, plugin, player).open(p));

        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
    }
}
