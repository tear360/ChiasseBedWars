package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.api.ArenaService;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mondes charges : joueurs, type, teleportation et nettoyage des temporaires.
 */
public final class WorldsMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final AdminServiceImpl service;
    private int page;

    public WorldsMenu(AdminServiceImpl service, int page) {
        super(service.plugin(), "&8Mondes charges", 6);
        this.service = service;
        this.page = Math.max(0, page);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.worlds.title");
    }

    @Override
    public void build(Player viewer) {
        List<World> worlds = new ArrayList<>(Bukkit.getWorlds());
        int maxPage = Math.max(0, (worlds.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;

        for (int i = 0; i < PER_PAGE && start + i < worlds.size(); i++) {
            World world = worlds.get(start + i);
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.common.players", "count", world.getPlayers().size()));
            lore.add(tr(viewer, "gui.admin.worlds.lore.environment", "value", world.getEnvironment()));
            lore.add(tr(viewer, "gui.admin.worlds.lore.difficulty", "value", world.getDifficulty()));
            lore.add(tr(viewer, "gui.admin.worlds.lore.pvp", "value",
                    world.getPVP() ? tr(viewer, "gui.common.yes") : tr(viewer, "gui.common.no")));
            lore.add(tr(viewer, "gui.admin.worlds.lore.entities", "count", world.getEntities().size()));
            boolean temporary = isTemporary(world.getName());
            if (temporary) {
                lore.add(tr(viewer, "gui.admin.worlds.lore.temporary"));
            }
            lore.add("");
            lore.add(tr(viewer, "gui.admin.worlds.lore.click"));
            if (temporary && world.getPlayers().isEmpty()) {
                lore.add(tr(viewer, "gui.admin.worlds.lore.delete"));
            }
            set(i, Items.make(temporary ? Material.DIRT : Material.GRASS_BLOCK,
                            "&f" + world.getName(), lore),
                    (player, click) -> {
                        if (click.isRightClick() && temporary) {
                            deleteWorld(player, world);
                            return;
                        }
                        player.closeInventory();
                        player.teleport(world.getSpawnLocation());
                        plugin.messages().send(player, "admin.world-teleport", "world", world.getName());
                    });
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
        set(47, Items.make(Material.COMPASS, tr(viewer, "gui.common.refresh")),
                (player, click) -> refresh(player));
        set(48, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        set(51, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void deleteWorld(Player player, World world) {
        try {
            ArenaService arenas = service.arenas();
            Arena arena = null;
            if (arenas != null) {
                for (Arena candidate : arenas.all()) {
                    if (world.getName().equals(candidate.world)) {
                        arena = candidate;
                        break;
                    }
                }
            }
            if (arena == null) {
                plugin.messages().send(player, "admin.world-not-managed");
                return;
            }
            if (!world.getPlayers().isEmpty()) {
                plugin.messages().send(player, "admin.world-occupied");
                return;
            }
            Arena target = arena;
            service.open(player, new ConfirmMenu(plugin,
                    tr(player, "gui.admin.worlds.confirm", "world", world.getName()),
                    () -> {
                        try {
                            service.arenas().release(target);
                            plugin.messages().send(player, "admin.world-deleted", "world", world.getName());
                        } catch (Exception exception) {
                            service.error(player, "admin.world.delete", exception);
                        }
                        service.open(player, new WorldsMenu(service, page));
                    },
                    () -> service.open(player, new WorldsMenu(service, page))));
        } catch (Exception exception) {
            service.error(player, "admin.world.delete", exception);
        }
    }

    private static boolean isTemporary(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.startsWith("bw_arena_") || lower.startsWith("bw_replay_");
    }
}
