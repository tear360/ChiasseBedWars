package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu principal du panneau d'administration.
 */
public final class AdminPanelMenu extends Menu {

    private final AdminServiceImpl service;

    public AdminPanelMenu(AdminServiceImpl service) {
        super(service.plugin(), "&8&lAdministration", 6);
        this.service = service;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.panel.title");
    }

    @Override
    public void build(Player viewer) {
        ChiasseBedWars plugin = service.plugin();

        set(4, Items.make(Material.NETHER_STAR, tr(viewer, "gui.admin.panel.header.name"),
                List.of(
                        tr(viewer, "gui.admin.panel.header.description"),
                        "",
                        tr(viewer, "gui.admin.panel.header.games", "count", service.activeGames()),
                        tr(viewer, "gui.admin.panel.header.arenas", "count", service.arenaCount()),
                        tr(viewer, "gui.admin.panel.header.worlds", "count", service.loadedWorlds()),
                        tr(viewer, "gui.admin.panel.header.queue", "count", service.waitingPlayers()),
                        tr(viewer, "gui.admin.panel.header.bugs", "count", service.openBugs()),
                        tr(viewer, "gui.admin.panel.header.errors", "count", service.errorCount()))));

        set(10, Items.make(Material.COMPASS, tr(viewer, "gui.admin.panel.games.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.games.lore.1"),
                                tr(viewer, "gui.admin.panel.games.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.games.count", "count", service.activeGames()),
                                tr(viewer, "gui.admin.panel.games.click"))),
                (player, click) -> service.openGames(player));

        set(12, Items.make(Material.GRASS_BLOCK, tr(viewer, "gui.admin.panel.worlds.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.worlds.lore.1"),
                                tr(viewer, "gui.admin.panel.worlds.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.worlds.count", "count", service.loadedWorlds()),
                                tr(viewer, "gui.admin.panel.worlds.click"))),
                (player, click) -> service.openWorlds(player));

        set(14, Items.make(Material.HOPPER, tr(viewer, "gui.admin.panel.queues.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.queues.lore.1"),
                                "",
                                tr(viewer, "gui.admin.panel.queues.count", "count", service.waitingPlayers()),
                                tr(viewer, "gui.admin.panel.queues.click"))),
                (player, click) -> service.openQueues(player));

        set(16, Items.make(Material.BRICKS, tr(viewer, "gui.admin.panel.arenas.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.arenas.lore.1"),
                                tr(viewer, "gui.admin.panel.arenas.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.arenas.count", "count", service.arenaCount()),
                                tr(viewer, "gui.admin.panel.arenas.click"))),
                (player, click) -> service.open(player, new ArenasMenu(service, 0)));

        set(19, Items.make(Material.MAP, tr(viewer, "gui.admin.panel.generate.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.generate.lore.1"),
                                tr(viewer, "gui.admin.panel.generate.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.generate.click"))),
                (player, click) -> service.open(player, new GenerateMapMenu(service, null, null)));

        set(21, Items.make(Material.REDSTONE, tr(viewer, "gui.admin.panel.generators.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.generators.lore.1"),
                                tr(viewer, "gui.admin.panel.generators.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.generators.click"))),
                (player, click) -> service.openGenerators(player));

        set(23, Items.make(Material.IRON_DOOR, tr(viewer, "gui.admin.panel.private.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.private.lore.1"),
                                tr(viewer, "gui.admin.panel.private.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.private.count", "count", service.privateGames()),
                                tr(viewer, "gui.admin.panel.private.click"))),
                (player, click) -> service.open(player, new PrivateGamesMenu(service, 0)));

        int open = 0;
        int accepted = 0;
        int resolved = 0;
        try {
            if (service.bugs() != null) {
                open = service.bugs().count(BugReport.Status.OPEN);
                accepted = service.bugs().count(BugReport.Status.ACCEPTED);
                resolved = service.bugs().count(BugReport.Status.RESOLVED);
            }
        } catch (Exception ignored) {
            // module desactive
        }
        List<String> bugLore = new ArrayList<>();
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.lore.1"));
        bugLore.add("");
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.open", "count", open));
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.accepted", "count", accepted));
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.resolved", "count", resolved));
        bugLore.add("");
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.lore.2"));
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.file"));
        bugLore.add(tr(viewer, "gui.admin.panel.bugs.click"));
        set(25, Items.make(Material.PAPER, tr(viewer, "gui.admin.panel.bugs.name"), bugLore),
                (player, click) -> service.openBugPanel(player));

        set(28, Items.make(Material.BARRIER, tr(viewer, "gui.admin.panel.errors.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.errors.lore.1"),
                                tr(viewer, "gui.admin.panel.errors.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.errors.count", "count", service.errorCount()),
                                tr(viewer, "gui.admin.panel.errors.click"))),
                (player, click) -> service.openErrors(player));

        set(30, Items.make(Material.CLOCK, tr(viewer, "gui.admin.panel.performance.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.performance.lore.1"),
                                tr(viewer, "gui.admin.panel.performance.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.performance.click"))),
                (player, click) -> service.openPerformance(player));

        set(32, Items.make(Material.REDSTONE_TORCH,
                        tr(viewer, service.debug() ? "gui.admin.panel.debug.on" : "gui.admin.panel.debug.off"),
                        List.of(
                                tr(viewer, "gui.admin.panel.debug.lore.1"),
                                tr(viewer, "gui.admin.panel.debug.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.debug.click"))),
                (player, click) -> {
                    service.toggleDebug(player);
                    refresh(player);
                });

        set(34, Items.make(Material.RECOVERY_COMPASS, tr(viewer, "gui.admin.panel.replays.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.replays.lore.1"),
                                tr(viewer, "gui.admin.panel.replays.click"))),
                (player, click) -> {
                    if (service.replays() == null) {
                        plugin.messages().send(player, "admin.unavailable", "feature", "replays");
                        return;
                    }
                    player.closeInventory();
                    service.replays().openMenu(player);
                });

        set(38, Items.make(Material.BOOK, tr(viewer, "gui.admin.panel.status.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.status.lore.1"),
                                tr(viewer, "gui.admin.panel.status.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.status.click"))),
                (player, click) -> {
                    player.closeInventory();
                    service.sendStatus(player);
                });

        set(40, Items.make(Material.CHEST, tr(viewer, "gui.admin.panel.save.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.save.lore.1"),
                                tr(viewer, "gui.admin.panel.save.lore.2"),
                                "",
                                tr(viewer, "gui.admin.panel.save.click"))),
                (player, click) -> {
                    player.closeInventory();
                    service.saveEverything(player);
                });

        set(42, Items.make(Material.KNOWLEDGE_BOOK, tr(viewer, "gui.admin.panel.reload.name"),
                        List.of(
                                tr(viewer, "gui.admin.panel.reload.lore.1"),
                                "",
                                tr(viewer, "gui.admin.panel.reload.click"))),
                (player, click) -> service.reloadConfig(player));

        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
    }
}
