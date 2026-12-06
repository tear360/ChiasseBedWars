package fr.chiasse.bedwars.gamemode;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Dialogs;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/**
 * Sélecteur de mini-jeux sous forme de dialog Paper : des boutons natifs,
 * colorés, avec les icônes du resource pack.
 *
 * Le menu en coffre reste le secours si le client ou le serveur ne peut pas
 * afficher les dialogs.
 */
public final class GameModeDialog {

    private final ChiasseBedWars plugin;

    public GameModeDialog(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public boolean open(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        try {
            List<DialogBody> body = new ArrayList<>();
            body.add(DialogBody.item(
                    UiItems.make(UiIcon.PLAY, "&6&lChiasseGames",
                            List.of("&7Choisis ton mini-jeu.", "&eBonne chance !")),
                    DialogBody.plainMessage(Text.c("&6&lCHIASSEGAMES")),
                    false,
                    false,
                    32,
                    32
            ));
            body.add(DialogBody.plainMessage(Text.c(
                    "&fChoisis ton mode ci-dessous.\n"
                            + "&7Chaque mode a ses propres files et formats.")));

            List<ActionButton> actions = new ArrayList<>();
            int available = 0;
            for (GameMode mode : plugin.gamemodes().modes()) {
                if (!mode.available()) {
                    body.add(DialogBody.plainMessage(Text.c(
                            "&8• &7" + mode.display() + " &8— &cindisponible")));
                    continue;
                }
                available++;
                body.add(DialogBody.plainMessage(Text.c(
                        "&8• &e" + mode.display() + " &7— &f" + mode.playing()
                                + " en jeu &8· &f" + mode.waiting() + " en file")));
                actions.add(Dialogs.button(
                        "&a&lJOUER &8» &f" + mode.display(),
                        "&7Rejoint directement la file principale.",
                        Dialogs.action(plugin, mode::quickJoin)
                ));
                actions.add(Dialogs.button(
                        "&e&lFORMATS &8» &f" + mode.display(),
                        "&7Ouvre les formats et options du mode.",
                        Dialogs.action(plugin, mode::openMenu)
                ));
            }

            if (available == 0) {
                body.add(DialogBody.plainMessage(Text.c(
                        "&cAucun mini-jeu actif pour le moment.")));
            }

            actions.add(Dialogs.button(
                    "&7&lMENUS CLASSIQUES",
                    "&7Ouvre l'ancien sélecteur en coffre.",
                    Dialogs.action(plugin, viewer -> new GameModeMenu(plugin).open(viewer))
            ));

            ActionButton close = ActionButton.builder(Text.c("&c&lFERMER"))
                    .tooltip(Text.c("&7Ferme ce menu."))
                    .width(150)
                    .action(Dialogs.close())
                    .build();

            DialogBase base = DialogBase.builder(Text.c("&6&lCHIASSEGAMES &8» &fChoisis ton mode"))
                    .externalTitle(Text.c("&6ChiasseGames"))
                    .canCloseWithEscape(true)
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.CLOSE)
                    .body(body)
                    .inputs(List.of())
                    .build();

            Dialog dialog = Dialog.create(builder -> builder.empty()
                    .base(base)
                    .type(DialogType.multiAction(actions, close, 2)));

            player.showDialog(dialog);
            return true;
        } catch (Throwable throwable) {
            if (plugin.config() != null && plugin.config().debug()) {
                plugin.getLogger().log(Level.WARNING,
                        "Dialog du sélecteur indisponible pour " + player.getName(), throwable);
            }
            return false;
        }
    }
}
