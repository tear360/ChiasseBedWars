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
        super(plugin, "&8Replay &7- &fCaméra", 3);
        this.service = service;
        this.player = player;
    }

    @Override
    public void build(Player viewer) {
        SpectatorCamera camera = player.camera();
        SpectatorCamera.Mode current = player.session().camera();

        set(10, Items.make(Material.ENDER_EYE, "&aCaméra libre",
                        "&7Vol libre autour de la scène",
                        current == SpectatorCamera.Mode.FREE ? "&a✔ Sélectionné" : "&7Clique pour activer"),
                p -> {
                    player.setCamera(SpectatorCamera.Mode.FREE);
                    refresh(p);
                });
        set(11, Items.make(Material.PLAYER_HEAD, "&bSuivi de joueur",
                        "&7La caméra suit un joueur",
                        current == SpectatorCamera.Mode.FOLLOW ? "&a✔ Sélectionné" : "&7Clique pour activer"),
                p -> {
                    player.setCamera(SpectatorCamera.Mode.FOLLOW);
                    refresh(p);
                });
        set(12, Items.make(Material.SPYGLASS, "&ePremière personne",
                        "&7Vue à la première personne",
                        "&7Clic : activer, Maj : cible suivante"),
                p -> {
                    if (p.isSneaking()) {
                        player.nextCameraTarget();
                    } else {
                        player.setCamera(SpectatorCamera.Mode.FIRST_PERSON);
                    }
                    refresh(p);
                });
        set(13, Items.make(Material.ARMOR_STAND, "&dTroisième personne",
                        "&7Vue extérieure autour de la scène",
                        current == SpectatorCamera.Mode.THIRD_PERSON ? "&a✔ Sélectionné" : "&7Clique pour activer"),
                p -> {
                    player.setCamera(SpectatorCamera.Mode.THIRD_PERSON);
                    refresh(p);
                });

        set(15, Items.make(Material.FEATHER, "&fVitesse -",
                "&7Actuelle : &f" + String.format("%.1f", camera.speed(viewer)) + "x"), p -> {
            camera.setSpeed(p, Math.max(0.2, camera.speed(p) - 0.2));
            refresh(p);
        });
        set(16, Items.make(Material.SUGAR, "&fVitesse +",
                "&7Actuelle : &f" + String.format("%.1f", camera.speed(viewer)) + "x"), p -> {
            camera.setSpeed(p, Math.min(4.0, camera.speed(p) + 0.2));
            refresh(p);
        });

        set(22, Items.make(Material.ARROW, "&7Retour aux contrôles"),
                p -> new ReplayControlsMenu(service, plugin, player).open(p));

        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
    }
}
