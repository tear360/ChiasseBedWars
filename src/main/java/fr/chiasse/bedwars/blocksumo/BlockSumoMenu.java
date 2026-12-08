package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu principal BlockSumo.
 */
public final class BlockSumoMenu extends Menu {

    private final BlockSumoModule module;

    public BlockSumoMenu(BlockSumoModule module) {
        super(module.plugin(), "&8BlockSumo", 3);
        this.module = module;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.blocksumo.menu.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        List<String> intro = new ArrayList<>();
        intro.add(tr(viewer, "gui.blocksumo.menu.intro.line1"));
        intro.add(tr(viewer, "gui.blocksumo.menu.intro.line2"));
        intro.add(tr(viewer, "gui.blocksumo.menu.intro.line3"));
        intro.add(" ");
        intro.add(tr(viewer, "gui.blocksumo.menu.intro.lives", "lives", module.config().lives()));
        set(4, Items.make(Material.WHITE_WOOL, tr(viewer, "gui.blocksumo.menu.intro.name"), intro));

        boolean queued = module.inQueue(viewer);
        boolean playing = module.inGame(viewer);
        List<String> actionLore = new ArrayList<>();
        if (queued) {
            actionLore.add(tr(viewer, "gui.blocksumo.menu.action.in-queue", "count", module.waiting()));
        } else if (playing) {
            actionLore.add(tr(viewer, "gui.blocksumo.menu.action.in-game.line1"));
            actionLore.add(tr(viewer, "gui.blocksumo.menu.action.in-game.line2"));
        } else {
            actionLore.add(tr(viewer, "gui.blocksumo.menu.action.idle.queue", "count", module.waiting()));
            actionLore.add(tr(viewer, "gui.blocksumo.menu.action.idle.minimum",
                    "count", module.config().minPlayers()));
            actionLore.add(tr(viewer, "gui.blocksumo.menu.action.idle.click"));
        }
        set(11, Items.make(queued || playing ? Material.BARRIER : Material.LIME_CONCRETE,
                queued
                        ? tr(viewer, "gui.blocksumo.menu.action.leave-queue")
                        : playing
                        ? tr(viewer, "gui.blocksumo.menu.action.leave-game")
                        : tr(viewer, "gui.blocksumo.menu.action.join"),
                actionLore), player -> {
            if (queued || playing) {
                module.leave(player);
            } else {
                module.join(player);
            }
            player.closeInventory();
        });

        List<String> rules = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            rules.add(tr(viewer, "gui.blocksumo.menu.rules.line" + i,
                    "lives", module.config().lives(),
                    "seconds", module.config().woolLifetimeSeconds()));
        }
        set(15, Items.make(Material.CLOCK, tr(viewer, "gui.blocksumo.menu.rules.name"), rules));

        List<String> powers = new ArrayList<>();
        for (BlockSumoPower power : BlockSumoPower.values()) {
            powers.add(tr(viewer, power.nameKey()));
            powers.add(tr(viewer, power.descKey()));
        }
        set(22, Items.make(Material.ENDER_EYE, tr(viewer, "gui.blocksumo.menu.powers.name"), powers));

        set(26, Items.make(Material.ARROW, tr(viewer, "gui.common.close")),
                player -> player.closeInventory());
    }
}
