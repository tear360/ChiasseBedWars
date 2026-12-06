package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.ArenaService;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Liste des arenes avec creation, generation et suppression.
 */
public final class ArenasMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final AdminServiceImpl service;
    private int page;

    public ArenasMenu(AdminServiceImpl service, int page) {
        super(service.plugin(), "&8Arenes", 6);
        this.service = service;
        this.page = Math.max(0, page);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.arenas.title");
    }

    @Override
    public void build(Player viewer) {
        List<Arena> arenas = new ArrayList<>();
        try {
            ArenaService arenaService = service.arenas();
            if (arenaService != null) {
                arenas.addAll(arenaService.all());
            }
        } catch (Exception exception) {
            service.error(viewer, "admin.arenas.list", exception);
        }
        arenas.sort(Comparator.comparing(arena -> arena.name == null ? "" : arena.name));

        int maxPage = Math.max(0, (arenas.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < arenas.size(); i++) {
            Arena arena = arenas.get(start + i);
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.common.theme", "theme", arena.themeId().colored()));
            lore.add(tr(viewer, "gui.common.mode", "mode", arena.gameMode().display()));
            lore.add(tr(viewer, "gui.common.world", "world", arena.world));
            lore.add(tr(viewer, "gui.admin.arenas.lore.source", "source", arena.source));
            lore.add(tr(viewer, "gui.admin.arenas.lore.counts",
                    "teams", arena.teams.size(), "generators", arena.generators.size()));
            lore.add(tr(viewer, "gui.admin.arenas.lore.seed",
                    "seed", arena.seed, "variant", arena.variant));
            lore.add(tr(viewer, arena.enabled
                    ? "gui.admin.arenas.lore.enabled" : "gui.admin.arenas.lore.disabled"));
            lore.add("");
            lore.add(tr(viewer, "gui.admin.arenas.lore.click"));
            set(i, Items.make(arena.enabled ? Material.GRASS_BLOCK : Material.DIRT,
                    "&f" + arena.name, lore), (player, click) ->
                    service.open(player, new ArenaDetailMenu(service, arena)));
        }

        if (arenas.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    tr(viewer, "gui.admin.arenas.empty.name"),
                    tr(viewer, "gui.admin.arenas.empty.lore")));
        }

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous")), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.next")), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(48, Items.make(Material.EMERALD_BLOCK, tr(viewer, "gui.admin.arenas.create.name"),
                        List.of(
                                tr(viewer, "gui.admin.arenas.create.lore.1"),
                                tr(viewer, "gui.admin.arenas.create.lore.2"),
                                "",
                                tr(viewer, "gui.admin.arenas.create.click"))),
                (player, click) -> {
                    player.closeInventory();
                    service.createArena(player);
                });
        set(50, Items.make(Material.MAP, tr(viewer, "gui.admin.arenas.generate.name"),
                        List.of(
                                tr(viewer, "gui.admin.arenas.generate.lore"),
                                "",
                                tr(viewer, "gui.admin.arenas.generate.click"))),
                (player, click) -> service.open(player, new GenerateMapMenu(service, null, null)));
        set(47, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(51, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
