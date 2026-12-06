package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Confirmation en deux etapes pour toute action dangereuse.
 */
public final class ConfirmMenu extends Menu {

    private final String description;
    private final String descriptionKey;
    private final Object[] descriptionPlaceholders;
    private final Runnable onConfirm;
    private final Runnable onCancel;

    public ConfirmMenu(ChiasseBedWars plugin, String description, Runnable onConfirm, Runnable onCancel) {
        super(plugin, "&8Confirmation", 3);
        this.description = description;
        this.descriptionKey = null;
        this.descriptionPlaceholders = null;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    /**
     * Confirmation dont la description est traduite dans la langue du spectateur.
     */
    public ConfirmMenu(ChiasseBedWars plugin, String descriptionKey, Object[] descriptionPlaceholders,
                       Runnable onConfirm, Runnable onCancel) {
        super(plugin, "&8Confirmation", 3);
        this.description = null;
        this.descriptionKey = descriptionKey;
        this.descriptionPlaceholders = descriptionPlaceholders;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.admin.confirm.title");
    }

    @Override
    public void build(Player viewer) {
        List<String> lore = new ArrayList<>();
        lore.add(descriptionKey != null
                ? tr(viewer, descriptionKey, descriptionPlaceholders)
                : "&7" + description);
        lore.add("");
        lore.add(tr(viewer, "gui.admin.confirm.irreversible"));
        set(13, Items.make(Material.PAPER, tr(viewer, "gui.admin.confirm.requested"), lore));

        set(11, Items.make(Material.LIME_CONCRETE, tr(viewer, "gui.common.confirm"),
                        tr(viewer, "gui.admin.confirm.confirm-lore")),
                (player, click) -> {
                    player.closeInventory();
                    if (onConfirm != null) {
                        onConfirm.run();
                    }
                });

        set(15, Items.make(Material.RED_CONCRETE, tr(viewer, "gui.common.cancel"),
                        tr(viewer, "gui.admin.confirm.cancel-lore")),
                (player, click) -> {
                    player.closeInventory();
                    if (onCancel != null) {
                        onCancel.run();
                    }
                });

        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
