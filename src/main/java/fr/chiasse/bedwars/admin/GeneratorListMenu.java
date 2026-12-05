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
            String coords = location == null ? "monde indisponible"
                    : location.getBlockX() + "," + location.getBlockY() + "," + location.getBlockZ();
            List<String> lore = new ArrayList<>();
            lore.add("&7Arene : &f" + entry.arena().name);
            lore.add("&7Equipe : " + (generator.isCenter() ? "&7centre"
                    : TeamColor.parse(generator.team).colored()));
            lore.add("&7Type : " + generator.type.colored());
            lore.add("&7Tier : &f" + generator.tier);
            lore.add("&7Position : &f" + coords);
            lore.add("");
            lore.add("&eClique pour te teleporter");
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
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Aucun generateur",
                    "&7Ajoute des generateurs via le map editor."));
        }

        set(45, Items.make(Material.ARROW, "&ePage precedente"), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.ARROW, "&ePage suivante"), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(48, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(50, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, "&7Retour"), (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
