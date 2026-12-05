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
            lore.add("&7Theme : " + arena.themeId().colored());
            lore.add("&7Mode : &f" + arena.gameMode().display());
            lore.add("&7Monde : &f" + arena.world);
            lore.add("&7Source : &f" + arena.source);
            lore.add("&7Equipes : &f" + arena.teams.size() + " &7| Generateurs : &f" + arena.generators.size());
            lore.add("&7Seed : &f" + arena.seed + " &7| Variante : &f" + arena.variant);
            lore.add("&7Active : " + (arena.enabled ? "&aoui" : "&cnon"));
            lore.add("");
            lore.add("&eClique pour gerer cette arene");
            set(i, Items.make(arena.enabled ? Material.GRASS_BLOCK : Material.DIRT,
                    "&f" + arena.name, lore), (player, click) ->
                    service.open(player, new ArenaDetailMenu(service, arena)));
        }

        if (arenas.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Aucune arene",
                    "&7Genere une map ou cree une arene vide."));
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
        set(48, Items.make(Material.EMERALD_BLOCK, "&aCreer une arene vide",
                        "&7Cree un monde d'edition et une arene",
                        "&7que tu pourras construire a la main.",
                        "",
                        "&eClique pour creer"),
                (player, click) -> {
                    player.closeInventory();
                    service.createArena(player);
                });
        set(50, Items.make(Material.MAP, "&bGenerer une map",
                        "&7Generation procedurale par theme.",
                        "",
                        "&eClique pour choisir le theme"),
                (player, click) -> service.open(player, new GenerateMapMenu(service, null, null)));
        set(47, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(51, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        set(53, Items.make(Material.ARROW, "&7Retour"), (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
