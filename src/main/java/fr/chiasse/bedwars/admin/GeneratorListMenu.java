package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.ArenaService;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GeneratorPoint;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Inspection des generateurs : arene, equipe, type, position, tier.
 * Clic pour se teleporter sur place.
 */
public final class GeneratorListMenu extends Menu {

    private static final int PER_PAGE = 45;

    private record Entry(Arena arena, GeneratorPoint generator) {
    }

    private final AdminServiceImpl service;
    private final String arenaFilter;
    private int page;

    public GeneratorListMenu(AdminServiceImpl service, String arenaFilter, int page) {
        super(service.plugin(), "&8Generateurs" + (arenaFilter == null ? "" : " - " + arenaFilter), 6);
        this.service = service;
        this.arenaFilter = arenaFilter;
        this.page = Math.max(0, page);
    }

    @Override
    protected String titleFor(Player viewer) {
        return arenaFilter == null
                ? tr(viewer, "gui.admin.generators.title")
                : tr(viewer, "gui.admin.generators.title-filtered", "arena", arenaFilter);
    }

    @Override
    public void build(Player viewer) {
        List<Entry> entries = new ArrayList<>();
        try {
            ArenaService arenas = service.arenas();
            if (arenas != null) {
                for (Arena arena : arenas.all()) {
                    if (arenaFilter != null && !arenaFilter.equals(arena.name)) {
                        continue;
                    }
                    for (GeneratorPoint generator : arena.generators) {
                        entries.add(new Entry(arena, generator));
                    }
                    for (ArenaTeam team : arena.teams) {
                        for (GeneratorPoint generator : team.generators) {
                            entries.add(new Entry(arena, generator));
                        }
                    }
                }
            }
        } catch (Exception exception) {
            service.error(viewer, "admin.generators.list", exception);
        }

        int maxPage = Math.max(0, (entries.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < entries.size(); i++) {
            Entry entry = entries.get(start + i);
            GeneratorPoint generator = entry.generator();
            Location location = generator.toLocation(entry.arena().bukkitWorld());
            String coords = location == null
                    ? tr(viewer, "gui.admin.generators.unknown-world")
                    : location.getBlockX() + "," + location.getBlockY() + "," + location.getBlockZ();
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.common.arena", "arena", entry.arena().name));
            lore.add(tr(viewer, "gui.common.team", "team",
                    generator.isCenter()
                            ? tr(viewer, "gui.admin.generators.center")
                            : TeamColor.parse(generator.team).colored()));
            lore.add(tr(viewer, "gui.admin.generators.lore.type", "type", generator.type.colored()));
            lore.add(tr(viewer, "gui.admin.generators.lore.tier", "tier", generator.tier));
            lore.add(tr(viewer, "gui.admin.generators.lore.position", "coords", coords));
            lore.add("");
            lore.add(tr(viewer, "gui.admin.generators.lore.click"));
            set(i, Items.make(generator.type.material(),
                            "&f" + generator.type.display() + " &8- &7" + entry.arena().name, lore),
                    (player, click) -> {
                        if (location == null) {
                            plugin.messages().send(player, "admin.world-error",
                                    "world", String.valueOf(entry.arena().world));
                            return;
                        }
                        player.closeInventory();
                        player.teleport(location.clone().add(0, 2, 0));
                        plugin.messages().send(player, "admin.world-teleport",
                                "world", location.getWorld() == null ? "?" : location.getWorld().getName());
                    });
        }

        if (entries.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    tr(viewer, "gui.admin.generators.empty.name"),
                    tr(viewer, "gui.admin.generators.empty.lore")));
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
        set(48, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(50, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
