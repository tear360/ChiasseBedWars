package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Detail d'une arene et actions d'administration.
 */
public final class ArenaDetailMenu extends Menu {

    private final AdminServiceImpl service;
    private final Arena arena;

    public ArenaDetailMenu(AdminServiceImpl service, Arena arena) {
        super(service.plugin(), "&8Arene &f" + arena.name, 6);
        this.service = service;
        this.arena = arena;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.arena-detail.title", "name", arena.name);
    }

    @Override
    public void build(Player viewer) {
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.common.theme", "theme", arena.themeId().colored()));
        lore.add(tr(viewer, "gui.common.mode", "mode", arena.gameMode().display()));
        lore.add(tr(viewer, "gui.common.world", "world", arena.world));
        lore.add(tr(viewer, "gui.admin.arena-detail.lore.source", "source", arena.source));
        if (arena.templateName != null) {
            lore.add(tr(viewer, "gui.admin.arena-detail.lore.template", "template", arena.templateName));
        }
        lore.add(tr(viewer, "gui.admin.arena-detail.lore.seed",
                "seed", arena.seed, "variant", arena.variant));
        lore.add(tr(viewer, "gui.admin.arena-detail.lore.counts",
                "teams", arena.teams.size(), "generators", arena.generators.size()));
        lore.add(tr(viewer, "gui.admin.arena-detail.lore.limits",
                "min", arena.minX + "," + arena.minY + "," + arena.minZ,
                "max", arena.maxX + "," + arena.maxY + "," + arena.maxZ));
        lore.add(tr(viewer, "gui.admin.arena-detail.lore.created", "date", TimeUtil.date(arena.createdAt)));
        lore.add(tr(viewer, arena.enabled
                ? "gui.admin.arena-detail.lore.enabled" : "gui.admin.arena-detail.lore.disabled"));
        set(4, Items.make(Material.GRASS_BLOCK, "&e" + arena.name, lore));

        set(19, Items.make(Material.ENDER_PEARL, tr(viewer, "gui.admin.arena-detail.teleport.name"),
                        List.of(
                                tr(viewer, "gui.admin.arena-detail.teleport.lore"),
                                tr(viewer, "gui.admin.arena-detail.teleport.click"))),
                (player, click) -> {
                    player.closeInventory();
                    service.teleportToArena(player, arena);
                });

        set(21, Items.make(Material.WRITABLE_BOOK, tr(viewer, "gui.admin.arena-detail.editor.name"),
                        List.of(
                                tr(viewer, "gui.admin.arena-detail.editor.lore.1"),
                                tr(viewer, "gui.admin.arena-detail.editor.lore.2"),
                                "",
                                tr(viewer, "gui.admin.arena-detail.editor.click"))),
                (player, click) -> service.open(player, new MapEditorMenu(service, arena)));

        set(23, Items.make(Material.REDSTONE, tr(viewer, "gui.admin.arena-detail.generators.name"),
                        List.of(
                                tr(viewer, "gui.admin.arena-detail.generators.lore"),
                                tr(viewer, "gui.admin.arena-detail.generators.count",
                                        "count", arena.generators.size()),
                                tr(viewer, "gui.admin.arena-detail.generators.click"))),
                (player, click) -> service.open(player, new GeneratorListMenu(service, arena.name, 0)));

        set(25, Items.make(Material.EMERALD, tr(viewer, "gui.admin.arena-detail.save.name"),
                        List.of(
                                tr(viewer, "gui.admin.arena-detail.save.lore"),
                                tr(viewer, "gui.admin.arena-detail.save.click"))),
                (player, click) -> {
                    try {
                        if (service.arenas() != null) {
                            service.arenas().save(arena);
                        }
                        plugin.messages().send(player, "admin.arena-saved", "name", arena.name);
                    } catch (Exception exception) {
                        service.error(player, "admin.arena.save", exception);
                    }
                });

        set(31, Items.make(Material.TNT, tr(viewer, "gui.admin.arena-detail.delete.name"),
                        List.of(
                                tr(viewer, "gui.admin.arena-detail.delete.lore.1"),
                                tr(viewer, "gui.admin.arena-detail.delete.lore.2"),
                                "",
                                tr(viewer, "gui.admin.arena-detail.delete.warning"),
                                tr(viewer, "gui.admin.arena-detail.delete.click"))),
                (player, click) -> service.open(player, new ConfirmMenu(plugin,
                        "gui.admin.confirm.delete-arena",
                        new Object[]{"name", arena.name, "world", arena.world},
                        () -> {
                            service.deleteArena(player, arena);
                            service.open(player, new ArenasMenu(service, 0));
                        },
                        () -> service.open(player, new ArenaDetailMenu(service, arena)))));

        set(40, Items.make(Material.ARROW, tr(viewer, "gui.admin.arena-detail.back")), (player, click) ->
                service.open(player, new ArenasMenu(service, 0)));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
