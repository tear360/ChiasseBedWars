package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu principal Bomberman.
 */
public final class BombermanMenu extends Menu {

    private final BombermanModule module;

    public BombermanMenu(BombermanModule module) {
        super(module.plugin(), "&8Bomberman", 3);
        this.module = module;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.bomberman.menu.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
        List<String> intro = new ArrayList<>();
        intro.add(tr(viewer, "gui.bomberman.menu.intro.line1"));
        intro.add(tr(viewer, "gui.bomberman.menu.intro.line2"));
        intro.add(tr(viewer, "gui.bomberman.menu.intro.line3"));
        intro.add(" ");
        intro.add(tr(viewer, "gui.bomberman.menu.intro.teams"));
        set(4, Items.make(Material.TNT, tr(viewer, "gui.bomberman.menu.intro.name"), intro));

        boolean queued = module.inQueue(viewer);
        boolean playing = module.inGame(viewer);
        List<String> actionLore = new ArrayList<>();
        if (queued) {
            actionLore.add(tr(viewer, "gui.bomberman.menu.action.in-queue",
                    "count", module.waiting()));
        } else if (playing) {
            actionLore.add(tr(viewer, "gui.bomberman.menu.action.in-game.line1"));
            actionLore.add(tr(viewer, "gui.bomberman.menu.action.in-game.line2"));
        } else {
            actionLore.add(tr(viewer, "gui.bomberman.menu.action.idle.queue",
                    "count", module.waiting()));
            actionLore.add(tr(viewer, "gui.bomberman.menu.action.idle.minimum",
                    "count", module.config().minPlayers()));
            actionLore.add(tr(viewer, "gui.bomberman.menu.action.idle.click"));
        }
        set(11, Items.make(queued || playing ? Material.BARRIER : Material.LIME_CONCRETE,
                queued
                        ? tr(viewer, "gui.bomberman.menu.action.leave-queue")
                        : playing
                        ? tr(viewer, "gui.bomberman.menu.action.leave-game")
                        : tr(viewer, "gui.bomberman.menu.action.join"),
                actionLore), player -> {
            if (queued || playing) {
                module.leave(player);
            } else {
                module.join(player);
            }
            player.closeInventory();
        });

        List<String> rules = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            rules.add(tr(viewer, "gui.bomberman.menu.rules.line" + i));
        }
        set(15, Items.make(Material.CLOCK, tr(viewer, "gui.bomberman.menu.rules.name"), rules));

        List<String> teams = new ArrayList<>();
        teams.add(tr(viewer, "gui.bomberman.menu.teams.line1"));
        teams.add(tr(viewer, "gui.bomberman.menu.teams.line2"));
        teams.add(tr(viewer, "gui.bomberman.menu.teams.line3"));
        teams.add(tr(viewer, "gui.bomberman.menu.teams.line4"));
        set(22, Items.make(Material.RED_CONCRETE, tr(viewer, "gui.bomberman.menu.teams.name"), teams));

        set(26, Items.make(Material.ARROW, tr(viewer, "gui.common.close")),
                player -> player.closeInventory());
    }
}
