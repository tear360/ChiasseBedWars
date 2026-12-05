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
    public void build(Player viewer) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Theme : " + arena.themeId().colored());
        lore.add("&7Mode : &f" + arena.gameMode().display());
        lore.add("&7Monde : &f" + arena.world);
        lore.add("&7Source : &f" + arena.source);
        if (arena.templateName != null) {
            lore.add("&7Template : &f" + arena.templateName);
        }
        lore.add("&7Seed : &f" + arena.seed + " &7| Variante : &f" + arena.variant);
        lore.add("&7Equipes : &f" + arena.teams.size() + " &7| Generateurs : &f" + arena.generators.size());
        lore.add("&7Limites : &f" + arena.minX + "," + arena.minY + "," + arena.minZ
                + " &7-> &f" + arena.maxX + "," + arena.maxY + "," + arena.maxZ);
        lore.add("&7Creee : &f" + TimeUtil.date(arena.createdAt));
        lore.add("&7Active : " + (arena.enabled ? "&aoui" : "&cnon"));
        set(4, Items.make(Material.GRASS_BLOCK, "&e" + arena.name, lore));

        set(19, Items.make(Material.ENDER_PEARL, "&aSe teleporter sur l'arene",
                        "&7Teleportation au centre de la map.",
                        "&eClique"),
                (player, click) -> {
                    player.closeInventory();
                    service.teleportToArena(player, arena);
                });

        set(21, Items.make(Material.WRITABLE_BOOK, "&bMap editor en jeu",
                        "&7Modifier les spawns, lits, generateurs",
                        "&7et limites directement en jeu.",
                        "",
                        "&eClique pour ouvrir l'editeur"),
                (player, click) -> service.open(player, new MapEditorMenu(service, arena)));

        set(23, Items.make(Material.REDSTONE, "&6Generateurs",
                        "&7Voir les generateurs de cette arene.",
                        "&f" + arena.generators.size() + " &7generateur(s)",
                        "&eClique pour ouvrir"),
                (player, click) -> service.open(player, new GeneratorListMenu(service, arena.name, 0)));

        set(25, Items.make(Material.EMERALD, "&aSauvegarder l'arene",
                        "&7Ecrit les modifications sur le disque.",
                        "&eClique pour sauvegarder"),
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

        set(31, Items.make(Material.TNT, "&cSupprimer l'arene",
                        "&7Supprime l'arene et son monde",
                        "&7si elle n'est pas utilisee.",
                        "",
                        "&cAction irreversible",
                        "&eClique pour confirmer"),
                (player, click) -> service.open(player, new ConfirmMenu(plugin,
                        "Supprimer l'arene " + arena.name + " (monde " + arena.world + ").",
                        () -> {
                            service.deleteArena(player, arena);
                            service.open(player, new ArenasMenu(service, 0));
                        },
                        () -> service.open(player, new ArenaDetailMenu(service, arena)))));

        set(40, Items.make(Material.ARROW, "&7Retour aux arenes"), (player, click) ->
                service.open(player, new ArenasMenu(service, 0)));
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
