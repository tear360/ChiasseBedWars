package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Edition d'une equipe d'arene : spawn, lit et generateurs.
 */
public final class TeamEditorMenu extends Menu {

    private final AdminServiceImpl service;
    private final Arena arena;
    private final TeamColor team;

    public TeamEditorMenu(AdminServiceImpl service, Arena arena, TeamColor team) {
        super(service.plugin(), "&8Editeur &7- " + team.colored(), 6);
        this.service = service;
        this.arena = arena;
        this.team = team;
    }

    @Override
    public void build(Player viewer) {
        ArenaTeam arenaTeam = arena.team(team).orElse(null);
        List<String> lore = new ArrayList<>();
        lore.add("&7Equipe : " + team.colored());
        if (arenaTeam == null) {
            lore.add("&7Aucune configuration enregistree.");
        } else {
            lore.add("&7Spawn : " + (arenaTeam.spawn == null ? "&cnon defini"
                    : "&f" + arenaTeam.spawn.blockX() + "," + arenaTeam.spawn.blockY() + "," + arenaTeam.spawn.blockZ()));
            lore.add("&7Lit : " + (arenaTeam.bed == null ? "&cnon defini"
                    : "&f" + arenaTeam.bed.blockX() + "," + arenaTeam.bed.blockY() + "," + arenaTeam.bed.blockZ()));
            lore.add("&7Generateurs : &f" + arenaTeam.generators.size());
        }
        set(4, Items.make(team.wool(), team.colored() + " &7- configuration", lore));

        set(20, Items.make(Material.RED_BED, "&aSpawn de l'equipe (ici)",
                        "&7Position ou les joueurs apparaissent.",
                        "&eClique ici"),
                (player, click) -> {
                    try {
                        if (service.arenas() == null) {
                            plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                            return;
                        }
                        service.arenas().setTeamSpawn(arena, team, player.getLocation());
                        service.arenas().save(arena);
                        plugin.messages().send(player, "admin.editor.spawn-set", "team", team.colored());
                        refresh(player);
                    } catch (Exception exception) {
                        service.error(player, "admin.editor.team-spawn", exception);
                    }
                });

        set(22, Items.make(Material.RED_BED, "&aLit de l'equipe (ici)",
                        "&7Bloc de lit a proteger.",
                        "&eClique ici"),
                (player, click) -> {
                    try {
                        if (service.arenas() == null) {
                            plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                            return;
                        }
                        service.arenas().setTeamBed(arena, team, player.getLocation());
                        service.arenas().save(arena);
                        plugin.messages().send(player, "admin.editor.bed-set", "team", team.colored());
                        refresh(player);
                    } catch (Exception exception) {
                        service.error(player, "admin.editor.team-bed", exception);
                    }
                });

        set(24, generatorButton(GeneratorType.IRON),
                (player, click) -> addGenerator(player, GeneratorType.IRON));
        set(26, generatorButton(GeneratorType.GOLD),
                (player, click) -> addGenerator(player, GeneratorType.GOLD));
        set(28, generatorButton(GeneratorType.DIAMOND),
                (player, click) -> addGenerator(player, GeneratorType.DIAMOND));
        set(30, generatorButton(GeneratorType.EMERALD),
                (player, click) -> addGenerator(player, GeneratorType.EMERALD));

        set(40, Items.make(Material.ENDER_PEARL, "&bSe teleporter au spawn",
                        "&7Si un spawn est defini.",
                        "&eClique"),
                (player, click) -> {
                    if (arenaTeam == null || arenaTeam.spawn == null) {
                        plugin.messages().send(player, "admin.editor.no-spawn");
                        return;
                    }
                    Location target = arenaTeam.spawn.toLocation(arena.bukkitWorld());
                    if (target == null) {
                        plugin.messages().send(player, "admin.world-error", "world", String.valueOf(arena.world));
                        return;
                    }
                    player.closeInventory();
                    player.teleport(target);
                });

        set(45, Items.make(Material.ARROW, "&7Retour a l'editeur"), (player, click) ->
                service.open(player, new MapEditorMenu(service, arena)));
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void addGenerator(Player player, GeneratorType type) {
        try {
            if (service.arenas() == null) {
                plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                return;
            }
            service.arenas().addGenerator(arena, type, player.getLocation(), team);
            service.arenas().save(arena);
            plugin.messages().send(player, "admin.editor.generator-added",
                    "type", type.colored(), "team", team.colored());
            refresh(player);
        } catch (Exception exception) {
            service.error(player, "admin.editor.add-generator", exception);
        }
    }

    private org.bukkit.inventory.ItemStack generatorButton(GeneratorType type) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Ajoute un generateur &f" + type.display());
        lore.add("&7a ta position pour cette equipe.");
        lore.add("");
        lore.add("&eClique ici");
        Material icon = type.material();
        return Items.make(icon, type.colored() + " &7- generateur d'equipe", lore);
    }
}
