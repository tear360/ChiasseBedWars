package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Generation procedurale : choix du theme et du mode, puis validation.
 */
public final class GenerateMapMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 19, 20, 21, 28, 29, 30};

    private final AdminServiceImpl service;
    private ThemeId selected;
    private GameModeType mode;

    public GenerateMapMenu(AdminServiceImpl service, ThemeId selected, GameModeType mode) {
        super(service.plugin(), "&8Generer une map", 6);
        this.service = service;
        this.selected = selected;
        this.mode = mode == null ? GameModeType.SOLO : mode;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.generate.title");
    }

    @Override
    public void build(Player viewer) {
        ThemeId[] themes = ThemeId.values();
        for (int i = 0; i < themes.length && i < SLOTS.length; i++) {
            ThemeId theme = themes[i];
            boolean active = theme == selected;
            List<String> lore = new ArrayList<>();
            lore.add("&7" + theme.description());
            lore.add("");
            lore.add(tr(viewer, active
                    ? "gui.admin.generate.theme.selected"
                    : "gui.common.click"));
            set(SLOTS[i], active
                            ? Items.glow(Items.make(Material.MAP, theme.colored(), lore))
                            : Items.make(Material.MAP, theme.colored(), lore),
                    (player, click) -> {
                        selected = theme;
                        refresh(player);
                    });
        }

        set(33, Items.make(Material.IRON_SWORD,
                        tr(viewer, "gui.admin.generate.mode.name", "mode", mode.display()),
                        tr(viewer, "gui.admin.generate.mode.lore1"),
                        tr(viewer, "gui.admin.generate.mode.lore2"),
                        "",
                        tr(viewer, "gui.admin.generate.mode.click")),
                (player, click) -> {
                    mode = switch (mode) {
                        case SOLO -> GameModeType.DUO;
                        case DUO -> GameModeType.TRIO;
                        case TRIO -> GameModeType.SQUAD;
                        default -> GameModeType.SOLO;
                    };
                    refresh(player);
                });

        List<String> generateLore = new ArrayList<>();
        generateLore.add(tr(viewer, "gui.common.theme", "theme",
                selected == null
                        ? tr(viewer, "gui.admin.generate.theme.none")
                        : selected.colored()));
        generateLore.add(tr(viewer, "gui.common.mode", "mode", mode.display()));
        generateLore.add("");
        generateLore.add(tr(viewer, "gui.admin.generate.summary.lore1"));
        generateLore.add(tr(viewer, "gui.admin.generate.summary.lore2"));
        generateLore.add("");
        generateLore.add(tr(viewer, selected == null
                ? "gui.admin.generate.theme.choose"
                : "gui.admin.generate.ready"));
        set(40, Items.make(selected == null ? Material.GRAY_CONCRETE : Material.EMERALD_BLOCK,
                        tr(viewer, "gui.admin.generate.name"), generateLore),
                (player, click) -> {
                    if (selected == null) {
                        plugin.messages().send(player, "admin.theme-required");
                        return;
                    }
                    service.generateArena(player, selected, mode);
                });

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                (player, click) -> plugin.menus().back(player));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
