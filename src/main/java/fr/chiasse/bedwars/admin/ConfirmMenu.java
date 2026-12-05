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
    private final Runnable onConfirm;
    private final Runnable onCancel;

    public ConfirmMenu(ChiasseBedWars plugin, String description, Runnable onConfirm, Runnable onCancel) {
        super(plugin, "&8Confirmation", 3);
        this.description = description;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    public void build(Player viewer) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + description);
        lore.add("");
        lore.add("&cCette action est irreversible.");
        set(13, Items.make(Material.PAPER, "&eConfirmation demandee", lore));

        set(11, Items.make(Material.LIME_CONCRETE, "&aConfirmer", "&7Executer l'action."),
                (player, click) -> {
                    player.closeInventory();
                    if (onConfirm != null) {
                        onConfirm.run();
                    }
                });

        set(15, Items.make(Material.RED_CONCRETE, "&cAnnuler", "&7Retour sans rien changer."),
                (player, click) -> {
                    player.closeInventory();
                    if (onCancel != null) {
                        onCancel.run();
                    }
                });

        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
