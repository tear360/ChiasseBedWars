package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Supervision des files d'attente.
 */
public final class QueuesMenu extends Menu {

    private final AdminServiceImpl service;

    public QueuesMenu(AdminServiceImpl service) {
        super(service.plugin(), "&8Files d'attente", 5);
        this.service = service;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.queues.title");
    }

    @Override
    public void build(Player viewer) {
        int total = 0;
        int slot = 10;
        for (GameModeType mode : GameModeType.values()) {
            for (GameVariant variant : new GameVariant[]{GameVariant.NORMAL, GameVariant.RATED}) {
                int count = safeSize(mode, variant);
                total += count;
                List<String> lore = new ArrayList<>();
                lore.add(tr(viewer, "gui.admin.queues.lore.queue",
                        "mode", mode.display(), "variant", variant.colored()));
                lore.add(tr(viewer, "gui.admin.queues.lore.waiting", "count", count));
                lore.add(tr(viewer, "gui.admin.queues.lore.team-size",
                        "size", mode.teamSize(), "teams", mode.teams()));
                lore.add(tr(viewer, "gui.admin.queues.lore.capacity", "count", mode.maxPlayers()));
                set(slot++, Items.make(variant == GameVariant.RATED ? Material.GOLD_INGOT : mode.icon(),
                        "&e" + mode.display() + " &7- " + variant.display(), lore));
            }
        }

        set(4, Items.make(Material.HOPPER, tr(viewer, "gui.admin.queues.header.title"),
                tr(viewer, "gui.admin.queues.header.total", "count", total),
                tr(viewer, "gui.admin.queues.header.games", "count", service.activeGames()),
                tr(viewer, "gui.admin.queues.header.online",
                        "count", org.bukkit.Bukkit.getOnlinePlayers().size())));

        set(31, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(39, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        set(41, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private int safeSize(GameModeType mode, GameVariant variant) {
        try {
            return service.queues() == null ? 0 : service.queues().size(mode, variant);
        } catch (Exception exception) {
            return 0;
        }
    }
}
