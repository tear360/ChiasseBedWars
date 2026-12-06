package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Choix du type de generateur a ajouter a la position courante.
 */
public final class GeneratorTypeMenu extends Menu {

    private final AdminServiceImpl service;
    private final Arena arena;
    private final Location location;
    private final TeamColor team;

    public GeneratorTypeMenu(AdminServiceImpl service, Arena arena, Location location, TeamColor team) {
        super(service.plugin(), "&8Ajouter un generateur", 3);
        this.service = service;
        this.arena = arena;
        this.location = location == null ? null : location.clone();
        this.team = team;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.generator-type.title");
    }

    @Override
    public void build(Player viewer) {
        String where = location == null
                ? tr(viewer, "gui.admin.generator-type.unknown-position")
                : location.getBlockX() + "," + location.getBlockY() + "," + location.getBlockZ();
        set(4, Items.make(org.bukkit.Material.PAPER,
                tr(viewer, "gui.admin.generator-type.header", "where", where),
                tr(viewer, "gui.common.team", "team",
                        team == null ? tr(viewer, "gui.admin.generators.center") : team.colored()),
                tr(viewer, "gui.admin.generator-type.lore.hint")));

        set(10, button(viewer, GeneratorType.IRON), (player, click) -> add(player, GeneratorType.IRON));
        set(12, button(viewer, GeneratorType.GOLD), (player, click) -> add(player, GeneratorType.GOLD));
        set(14, button(viewer, GeneratorType.DIAMOND), (player, click) -> add(player, GeneratorType.DIAMOND));
        set(16, button(viewer, GeneratorType.EMERALD), (player, click) -> add(player, GeneratorType.EMERALD));

        set(22, Items.make(org.bukkit.Material.ARROW, tr(viewer, "gui.common.back")), (player, click) ->
                service.open(player, new MapEditorMenu(service, arena)));
        fillEmpty(org.bukkit.Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private org.bukkit.inventory.ItemStack button(Player viewer, GeneratorType type) {
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.admin.generator-type.button.resource", "type", type.colored()));
        lore.add(tr(viewer, "gui.admin.generator-type.button.interval", "seconds", type.baseSeconds()));
        lore.add(tr(viewer, "gui.common.team", "team",
                team == null ? tr(viewer, "gui.admin.generators.center") : team.colored()));
        lore.add("");
        lore.add(tr(viewer, "gui.admin.generator-type.button.click"));
        return Items.make(type.material(), "&f" + type.display(), lore);
    }

    private void add(Player player, GeneratorType type) {
        try {
            if (service.arenas() == null) {
                plugin.messages().send(player, "admin.unavailable", "feature", "arenes");
                return;
            }
            if (location == null) {
                plugin.messages().send(player, "admin.editor.no-location");
                return;
            }
            service.arenas().addGenerator(arena, type, location, team);
            service.arenas().save(arena);
            plugin.messages().send(player, "arena.generator-added", "type", type.colored());
            service.open(player, new MapEditorMenu(service, arena));
        } catch (Exception exception) {
            service.error(player, "admin.editor.add-generator", exception);
        }
    }
}
