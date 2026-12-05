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
    public void build(Player viewer) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Monde : &f" + arena.world);
        lore.add("&7Theme : " + arena.themeId().colored() + " &7| Mode : &f" + arena.gameMode().display());
        lore.add("&7Equipes configurees : &f" + arena.teams.size());
        lore.add("&7Generateurs : &f" + arena.generators.size());
        lore.add("&7Limites : &f" + arena.minX + "," + arena.minY + "," + arena.minZ
                + " -> " + arena.maxX + "," + arena.maxY + "," + arena.maxZ);
        lore.add("");
        lore.add("&7Place-toi puis clique sur une action.");
        lore.add("&7Sauvegarde a la fin pour conserver.");
        set(4, Items.make(Material.BOOK, "&e" + arena.name, lore));

        TeamColor[] teams = TeamColor.values();
        int[] slots = {19, 20, 21, 22, 23, 24, 25, 26};
        for (int i = 0; i < teams.length; i++) {
            TeamColor team = teams[i];
            boolean configured = arena.team(team).isPresent();
            List<String> teamLore = new ArrayList<>();
            teamLore.add(configured ? "&aEquipe configuree" : "&7Equipe non configuree");
            arena.team(team).ifPresent(arenaTeam -> {
                if (arenaTeam.spawn != null) {
                    teamLore.add("&7Spawn : &f" + arenaTeam.spawn.blockX() + "," + arenaTeam.spawn.blockY()
                            + "," + arenaTeam.spawn.blockZ());
                }
                if (arenaTeam.bed != null) {
                    teamLore.add("&7Lit : &f" + arenaTeam.bed.blockX() + "," + arenaTeam.bed.blockY()
                            + "," + arenaTeam.bed.blockZ());
                }
                teamLore.add("&7Generateurs : &f" + arenaTeam.generators.size());
            });
            teamLore.add("");
            teamLore.add("&eClique pour editer " + team.colored());
            set(slots[i], Items.make(team.wool(), team.colored() + " &7- equipe", teamLore),
                    (player, click) -> service.open(player, new TeamEditorMenu(service, arena, team)));
        }

        set(11, Items.make(Material.COMPASS, "&bDefinir le centre (ici)",
                        "&7Le centre sert de repere pour",
                        "&7l'ile centrale et les replays.",
                        "&eClique ici"),
                (player, click) -> {
                    setCenter(player);
                    refresh(player);
                });

        set(13, Items.make(Material.ENDER_EYE, "&dDefinir le point spectateur (ici)",
                        "&7Position d'arrivee des spectateurs.",
                        "&eClique ici"),
                (player, click) -> {
                    setSpectator(player);
                    refresh(player);
                });

        set(15, Items.make(Material.OAK_FENCE, "&6Limites de l'arene",
                        corner1 == null
                                ? "&7Etape 1 : clique ici pour le coin 1."
                                : "&aCoin 1 enregistre. Clique pour le coin 2.",
                        "&eClique ici"),
                (player, click) -> {
                    defineBounds(player);
                    refresh(player);
                });

        set(29, Items.make(Material.HOPPER, "&eAjouter un generateur (ici)",
                        "&7Choisis ensuite le type de ressource.",
                        "&7Sans equipe = generateur central.",
                        "&eClique ici"),
                (player, click) -> service.open(player,
                        new GeneratorTypeMenu(service, arena, player.getLocation(), null)));

        set(31, Items.make(Material.BARRIER, "&cSupprimer le generateur le plus proche",
                        "&7Rayon de 6 blocs autour de toi.",
                        "&eClique ici"),
                (player, click) -> {
                    removeNearestGenerator(player);
                    refresh(player);
                });

        set(33, Items.make(Material.EMERALD, "&aSauvegarder l'arene",
                        "&7Ecrit les changements et met a jour",
                        "&7la liste des arenes.",
                        "&eClique pour sauvegarder"),
                (player, click) -> {
                    save(player);
                    plugin.messages().send(player, "admin.arena-saved", "name", arena.name);
                });

        set(40, Items.make(Material.ARROW, "&7Retour aux arenes"), (player, click) ->
                service.open(player, new ArenasMenu(service, 0)));
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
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
            plugin.messages().send(player, "admin.editor.center-set");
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
                plugin.messages().send(player, "admin.editor.generator-removed",
                        "type", nearest.type.display());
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
