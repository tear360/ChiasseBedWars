package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Contrôles de lecture : pause, vitesse, déplacement dans le temps,
 * caméra et sortie.
 */
public final class ReplayControlsMenu extends Menu {

    private final ReplayServiceImpl service;
    private final ReplayPlayer player;

    public ReplayControlsMenu(ReplayServiceImpl service, ChiasseBedWars plugin, ReplayPlayer player) {
        super(plugin, "&8Replay &7- &fContrôles", 3);
        this.service = service;
        this.player = player;
    }

    @Override
    public void build(Player viewer) {
        ReplaySession session = player.session();
        long duration = player.durationMs();
        long time = session.timeMs();

        // Chronologie : 9 segments cliquables
        for (int i = 0; i < 9; i++) {
            double startFraction = i / 9.0;
            double endFraction = (i + 1) / 9.0;
            boolean reached = time >= duration * endFraction;
            Material material = reached ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            long target = (long) (duration * endFraction);
            set(i, Items.make(material, "&f" + TimeUtil.clock(target / 1000),
                    "&7Segment &f" + (i + 1) + "&7/&f9",
                    "&eClique pour aller à ce moment"), p -> {
                player.seek(target);
                refresh(p);
            });
        }

        set(10, Items.make(Material.SPECTRAL_ARROW, "&e-30 secondes"), p -> {
            player.seekRelative(-30_000);
            refresh(p);
        });
        set(11, Items.make(Material.ARROW, "&e-5 secondes"), p -> {
            player.seekRelative(-5_000);
            refresh(p);
        });
        set(13, Items.make(session.paused() ? Material.LIME_DYE : Material.RED_DYE,
                session.paused() ? "&aReprendre" : "&cPause",
                "&7Temps : &f" + TimeUtil.clock(time / 1000) + " &7/&f" + TimeUtil.clock(duration / 1000)), p -> {
            player.togglePause();
            refresh(p);
        });
        set(15, Items.make(Material.ARROW, "&e+5 secondes"), p -> {
            player.seekRelative(5_000);
            refresh(p);
        });
        set(16, Items.make(Material.SPECTRAL_ARROW, "&e+30 secondes"), p -> {
            player.seekRelative(30_000);
            refresh(p);
        });

        set(18, Items.make(Material.COMPARATOR, "&bVitesse",
                "&7Actuelle : &f" + String.format("%.1f", session.speed()) + "x",
                "&7Clique pour changer"), p -> {
            player.setSpeed(p.isSneaking() ? 0.5 : session.nextSpeed());
            refresh(p);
        });
        set(20, Items.make(Material.SPYGLASS, "&aCaméra",
                "&7Mode : &f" + player.session().camera().display(),
                "&7Clic : menu caméra",
                "&7Maj + clic : cible suivante"), p -> {
            if (p.isSneaking()) {
                player.nextCameraTarget();
                refresh(p);
            } else {
                new SpectatorCameraMenu(service, plugin, player).open(p);
            }
        });
        set(22, Items.make(Material.BARRIER, "&cQuitter le replay"), p -> {
            p.closeInventory();
            service.stop(p);
        });
        set(26, Items.make(Material.ARROW, "&7Retour à la liste"), p -> {
            new ReplayMenu(service, plugin, "all", 0).open(p);
        });

        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
    }

    public static List<String> progressLore(ReplayPlayer player) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + TimeUtil.clock(player.session().timeMs() / 1000));
        return lore;
    }
}
