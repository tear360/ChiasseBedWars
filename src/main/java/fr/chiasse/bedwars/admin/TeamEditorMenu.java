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
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.team-editor.title", "team", team.colored());
    }

    @Override
    public void build(Player viewer) {
        ArenaTeam arenaTeam = arena.team(team).orElse(null);
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.common.team", "team", team.colored()));
        if (arenaTeam == null) {
            lore.add(tr(viewer, "gui.admin.team-editor.lore.no-config"));
        } else {
            lore.add(tr(viewer, "gui.admin.team-editor.lore.spawn", "value",
                    arenaTeam.spawn == null
                            ? tr(viewer, "gui.admin.team-editor.spawn.none")
                            : "&f" + arenaTeam.spawn.blockX() + "," + arenaTeam.spawn.blockY()
                            + "," + arenaTeam.spawn.blockZ()));
            lore.add(tr(viewer, "gui.admin.team-editor.lore.bed", "value",
                    arenaTeam.bed == null
                            ? tr(viewer, "gui.admin.team-editor.bed.none")
                            : "&f" + arenaTeam.bed.blockX() + "," + arenaTeam.bed.blockY()
                            + "," + arenaTeam.bed.blockZ()));
            lore.add(tr(viewer, "gui.admin.team-editor.lore.generators",
                    "count", arenaTeam.generators.size()));
        }
        set(4, Items.make(team.wool(), tr(viewer, "gui.admin.team-editor.header", "team", team.colored()), lore));

        set(20, Items.make(Material.RED_BED, tr(viewer, "gui.admin.team-editor.spawn.name"),
                        tr(viewer, "gui.admin.team-editor.spawn.lore1"),
                        tr(viewer, "gui.admin.team-editor.spawn.lore2")),
                (player, click) -> {
                    try {
                        if (service.arenas() == null) {
                            plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                            return;
                        }
                        service.arenas().setTeamSpawn(arena, team, player.getLocation());
                        service.arenas().save(arena);
                        plugin.messages().send(player, "arena.spawn-set", "team", team.colored());
                        refresh(player);
                    } catch (Exception exception) {
                        service.error(player, "admin.editor.team-spawn", exception);
                    }
                });

        set(22, Items.make(Material.RED_BED, tr(viewer, "gui.admin.team-editor.bed.name"),
                        tr(viewer, "gui.admin.team-editor.bed.lore1"),
                        tr(viewer, "gui.admin.team-editor.bed.lore2")),
                (player, click) -> {
                    try {
                        if (service.arenas() == null) {
                            plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                            return;
                        }
                        service.arenas().setTeamBed(arena, team, player.getLocation());
                        service.arenas().save(arena);
                        plugin.messages().send(player, "arena.bed-set", "team", team.colored());
                        refresh(player);
                    } catch (Exception exception) {
                        service.error(player, "admin.editor.team-bed", exception);
                    }
                });

        set(24, generatorButton(viewer, GeneratorType.IRON),
                (player, click) -> addGenerator(player, GeneratorType.IRON));
        set(26, generatorButton(viewer, GeneratorType.GOLD),
                (player, click) -> addGenerator(player, GeneratorType.GOLD));
        set(28, generatorButton(viewer, GeneratorType.DIAMOND),
                (player, click) -> addGenerator(player, GeneratorType.DIAMOND));
        set(30, generatorButton(viewer, GeneratorType.EMERALD),
                (player, click) -> addGenerator(player, GeneratorType.EMERALD));

        set(40, Items.make(Material.ENDER_PEARL, tr(viewer, "gui.admin.team-editor.teleport.name"),
                        tr(viewer, "gui.admin.team-editor.teleport.lore1"),
                        tr(viewer, "gui.admin.team-editor.teleport.lore2")),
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

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.admin.team-editor.back")), (player, click) ->
                service.open(player, new MapEditorMenu(service, arena)));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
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
            plugin.messages().send(player, "arena.generator-added", "type", type.colored());
            refresh(player);
        } catch (Exception exception) {
            service.error(player, "admin.editor.add-generator", exception);
        }
    }

    private org.bukkit.inventory.ItemStack generatorButton(Player viewer, GeneratorType type) {
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.admin.team-editor.generator.lore1", "type", type.display()));
        lore.add(tr(viewer, "gui.admin.team-editor.generator.lore2"));
        lore.add("");
        lore.add(tr(viewer, "gui.admin.team-editor.generator.click"));
        Material icon = type.material();
        return Items.make(icon, tr(viewer, "gui.admin.team-editor.generator.name", "type", type.colored()), lore);
    }
}
