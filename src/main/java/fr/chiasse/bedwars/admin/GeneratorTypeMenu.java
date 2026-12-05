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
    public void build(Player viewer) {
        String where = location == null ? "position inconnue"
                : location.getBlockX() + "," + location.getBlockY() + "," + location.getBlockZ();
        set(4, Items.make(org.bukkit.Material.PAPER, "&ePosition : &f" + where,
                "&7Equipe : " + (team == null ? "&7centre" : team.colored()),
                "&7Choisis la ressource produite."));

        set(10, button(GeneratorType.IRON), (player, click) -> add(player, GeneratorType.IRON));
        set(12, button(GeneratorType.GOLD), (player, click) -> add(player, GeneratorType.GOLD));
        set(14, button(GeneratorType.DIAMOND), (player, click) -> add(player, GeneratorType.DIAMOND));
        set(16, button(GeneratorType.EMERALD), (player, click) -> add(player, GeneratorType.EMERALD));

        set(22, Items.make(org.bukkit.Material.ARROW, "&7Retour"), (player, click) ->
                service.open(player, new MapEditorMenu(service, arena)));
        fillEmpty(org.bukkit.Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private org.bukkit.inventory.ItemStack button(GeneratorType type) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Ressource : " + type.colored());
        lore.add("&7Intervalle de base : &f" + type.baseSeconds() + "s");
        lore.add("&7Equipe : " + (team == null ? "&7centre" : team.colored()));
        lore.add("");
        lore.add("&eClique pour ajouter ici");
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
            plugin.messages().send(player, "admin.editor.generator-added",
                    "type", type.colored(), "team", team == null ? "&7centre" : team.colored());
            service.open(player, new MapEditorMenu(service, arena));
        } catch (Exception exception) {
            service.error(player, "admin.editor.add-generator", exception);
        }
    }
}
