package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GeneratorPoint;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Map editor en jeu : spawns, lits, centre, limites et generateurs.
 * Toutes les positions sont prises depuis la position du joueur.
 */
public final class MapEditorMenu extends Menu {

    private final AdminServiceImpl service;
    private final Arena arena;
    private Location corner1;

    public MapEditorMenu(AdminServiceImpl service, Arena arena) {
        super(service.plugin(), "&8Editeur &7- &f" + arena.name, 6);
        this.service = service;
        this.arena = arena;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.editor.title", "name", arena.name);
    }

    @Override
    public void build(Player viewer) {
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.common.world", "world", arena.world));
        lore.add(tr(viewer, "gui.admin.editor.lore.theme-mode",
                "theme", arena.themeId().colored(), "mode", arena.gameMode().display()));
        lore.add(tr(viewer, "gui.admin.editor.lore.teams", "count", arena.teams.size()));
        lore.add(tr(viewer, "gui.admin.editor.lore.generators", "count", arena.generators.size()));
        lore.add(tr(viewer, "gui.admin.editor.lore.limits",
                "min", arena.minX + "," + arena.minY + "," + arena.minZ,
                "max", arena.maxX + "," + arena.maxY + "," + arena.maxZ));
        lore.add("");
        lore.add(tr(viewer, "gui.admin.editor.lore.hint.1"));
        lore.add(tr(viewer, "gui.admin.editor.lore.hint.2"));
        set(4, Items.make(Material.BOOK, "&e" + arena.name, lore));

        TeamColor[] teams = TeamColor.values();
        int[] slots = {19, 20, 21, 22, 23, 24, 25, 26};
        for (int i = 0; i < teams.length; i++) {
            TeamColor team = teams[i];
            boolean configured = arena.team(team).isPresent();
            List<String> teamLore = new ArrayList<>();
            teamLore.add(tr(viewer, configured
                    ? "gui.admin.editor.team.configured" : "gui.admin.editor.team.not-configured"));
            arena.team(team).ifPresent(arenaTeam -> {
                if (arenaTeam.spawn != null) {
                    teamLore.add(tr(viewer, "gui.admin.editor.team.spawn", "position",
                            arenaTeam.spawn.blockX() + "," + arenaTeam.spawn.blockY()
                                    + "," + arenaTeam.spawn.blockZ()));
                }
                if (arenaTeam.bed != null) {
                    teamLore.add(tr(viewer, "gui.admin.editor.team.bed", "position",
                            arenaTeam.bed.blockX() + "," + arenaTeam.bed.blockY()
                                    + "," + arenaTeam.bed.blockZ()));
                }
                teamLore.add(tr(viewer, "gui.admin.editor.team.generators",
                        "count", arenaTeam.generators.size()));
            });
            teamLore.add("");
            teamLore.add(tr(viewer, "gui.admin.editor.team.click", "team", team.colored()));
            set(slots[i], Items.make(team.wool(), tr(viewer, "gui.admin.editor.team.name",
                            "team", team.colored()), teamLore),
                    (player, click) -> service.open(player, new TeamEditorMenu(service, arena, team)));
        }

        set(11, Items.make(Material.COMPASS, tr(viewer, "gui.admin.editor.center.name"),
                        List.of(
                                tr(viewer, "gui.admin.editor.center.lore.1"),
                                tr(viewer, "gui.admin.editor.center.lore.2"),
                                tr(viewer, "gui.admin.editor.center.click"))),
                (player, click) -> {
                    setCenter(player);
                    refresh(player);
                });

        set(13, Items.make(Material.ENDER_EYE, tr(viewer, "gui.admin.editor.spectator.name"),
                        List.of(
                                tr(viewer, "gui.admin.editor.spectator.lore"),
                                tr(viewer, "gui.admin.editor.spectator.click"))),
                (player, click) -> {
                    setSpectator(player);
                    refresh(player);
                });

        set(15, Items.make(Material.OAK_FENCE, tr(viewer, "gui.admin.editor.bounds.name"),
                        List.of(
                                tr(viewer, corner1 == null
                                        ? "gui.admin.editor.bounds.state.1" : "gui.admin.editor.bounds.state.2"),
                                tr(viewer, "gui.admin.editor.bounds.click"))),
                (player, click) -> {
                    defineBounds(player);
                    refresh(player);
                });

        set(29, Items.make(Material.HOPPER, tr(viewer, "gui.admin.editor.add-generator.name"),
                        List.of(
                                tr(viewer, "gui.admin.editor.add-generator.lore.1"),
                                tr(viewer, "gui.admin.editor.add-generator.lore.2"),
                                tr(viewer, "gui.admin.editor.add-generator.click"))),
                (player, click) -> service.open(player,
                        new GeneratorTypeMenu(service, arena, player.getLocation(), null)));

        set(31, Items.make(Material.BARRIER, tr(viewer, "gui.admin.editor.remove-generator.name"),
                        List.of(
                                tr(viewer, "gui.admin.editor.remove-generator.lore"),
                                tr(viewer, "gui.admin.editor.remove-generator.click"))),
                (player, click) -> {
                    removeNearestGenerator(player);
                    refresh(player);
                });

        set(33, Items.make(Material.EMERALD, tr(viewer, "gui.admin.editor.save.name"),
                        List.of(
                                tr(viewer, "gui.admin.editor.save.lore.1"),
                                tr(viewer, "gui.admin.editor.save.lore.2"),
                                tr(viewer, "gui.admin.editor.save.click"))),
                (player, click) -> {
                    save(player);
                    plugin.messages().send(player, "admin.arena-saved", "name", arena.name);
                });

        set(40, Items.make(Material.ARROW, tr(viewer, "gui.admin.editor.back")), (player, click) ->
                service.open(player, new ArenasMenu(service, 0)));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void setCenter(Player player) {
        try {
            if (service.arenas() == null) {
                plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                return;
            }
            service.arenas().setCenter(arena, player.getLocation());
            save(player);
            plugin.messages().send(player, "arena.center-set");
        } catch (Exception exception) {
            service.error(player, "admin.editor.center", exception);
        }
    }

    private void setSpectator(Player player) {
        try {
            if (service.arenas() == null) {
                plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                return;
            }
            service.arenas().setSpectator(arena, player.getLocation());
            save(player);
            plugin.messages().send(player, "admin.editor.spectator-set");
        } catch (Exception exception) {
            service.error(player, "admin.editor.spectator", exception);
        }
    }

    private void defineBounds(Player player) {
        try {
            if (service.arenas() == null) {
                plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                return;
            }
            Location here = player.getLocation();
            if (corner1 == null) {
                corner1 = here;
                plugin.messages().send(player, "admin.editor.corner1");
                return;
            }
            service.arenas().setBounds(arena, corner1, here);
            corner1 = null;
            save(player);
            plugin.messages().send(player, "admin.editor.bounds-set");
        } catch (Exception exception) {
            service.error(player, "admin.editor.bounds", exception);
        }
    }

    private void removeNearestGenerator(Player player) {
        try {
            if (service.arenas() == null) {
                plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                return;
            }
            Location here = player.getLocation();
            GeneratorPoint nearest = null;
            Location nearestLocation = null;
            double best = 36.0;
            for (GeneratorPoint generator : arena.generators) {
                Location location = generator.toLocation(arena.bukkitWorld());
                if (location == null || location.getWorld() != here.getWorld()) {
                    continue;
                }
                double distance = location.distanceSquared(here);
                if (distance <= best) {
                    best = distance;
                    nearest = generator;
                    nearestLocation = location;
                }
            }
            if (nearest == null) {
                plugin.messages().send(player, "admin.editor.no-generator-near");
                return;
            }
            boolean removed = service.arenas().removeGenerator(arena, nearestLocation);
            if (removed) {
                save(player);
                plugin.messages().send(player, "arena.generator-removed");
            } else {
                plugin.messages().send(player, "admin.editor.no-generator-near");
            }
        } catch (Exception exception) {
            service.error(player, "admin.editor.remove-generator", exception);
        }
    }

    private void save(Player player) {
        try {
            if (service.arenas() != null) {
                service.arenas().save(arena);
            }
        } catch (Exception exception) {
            service.error(player, "admin.editor.save", exception);
        }
    }
}
