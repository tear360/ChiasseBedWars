package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.services.Services;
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
 * Menu serveur en dialog : accès rapide aux stats, classements, entraînement,
 * replays et cosmétiques, avec un retour vers le menu complet en coffre.
 */
public final class ServerDialog {

    private final ChiasseBedWars plugin;

    public ServerDialog(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public boolean open(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        BwApi api = Services.ready() ? Services.api() : null;
        try {
            List<DialogBody> body = new ArrayList<>();
            body.add(DialogBody.item(
                    UiItems.make(UiIcon.SERVER, "&b&lChiasseGames",
                            List.of("&7Serveur, stats et entraînement.")),
                    DialogBody.plainMessage(Text.c("&b&lCHIASSE GAMES")),
                    false,
                    false,
                    32,
                    32
            ));
            body.add(DialogBody.plainMessage(Text.c(
                    "&fJoueurs connectés : &a" + plugin.getServer().getOnlinePlayers().size()
                            + "\n&fParties en cours : &c" + (api == null ? 0 : api.games().count())
                            + "\n\n&7Choisis une option ci-dessous.")));

            List<ActionButton> actions = new ArrayList<>();
            if (api != null) {
                actions.add(Dialogs.button(
                        "&f&lSTATISTIQUES",
                        "&7Tes performances et ton profil.",
                        Dialogs.action(plugin, viewer -> withApi(viewer,
                                live -> live.stats().openMenu(viewer,
                                        live.profiles().get(viewer.getUniqueId(), viewer.getName()))))
                ));
                actions.add(Dialogs.button(
                        "&6&lCLASSEMENTS",
                        "&7Top joueurs et divisions.",
                        Dialogs.action(plugin, viewer -> new LeaderboardMenu(plugin, 0).open(viewer))
                ));
                actions.add(Dialogs.button(
                        "&b&lENTRAÎNEMENT",
                        "&7Bridging, PvP et lits.",
                        Dialogs.action(plugin, viewer -> withApi(viewer, live -> live.training().openMenu(viewer)))
                ));
                actions.add(Dialogs.button(
                        "&9&lREPLAYS",
                        "&7Revoyez vos parties.",
                        Dialogs.action(plugin, viewer -> withApi(viewer, live -> live.replays().openMenu(viewer)))
                ));
                actions.add(Dialogs.button(
                        "&d&lCOSMÉTIQUES",
                        "&7Effets et animations.",
                        Dialogs.action(plugin, viewer -> withApi(viewer, live -> live.cosmetics().openMenu(viewer)))
                ));
            } else {
                body.add(DialogBody.plainMessage(Text.c("&cServices indisponibles pour le moment.")));
            }

            actions.add(Dialogs.button(
                    "&7&lPLUS D'OPTIONS",
                    "&7Ouvre le menu serveur complet.",
                    Dialogs.action(plugin, viewer -> new ServerMenu(plugin, false).open(viewer))
            ));

            ActionButton close = ActionButton.builder(Text.c("&c&lFERMER"))
                    .tooltip(Text.c("&7Ferme ce menu."))
                    .width(150)
                    .action(Dialogs.close())
                    .build();

            DialogBase base = DialogBase.builder(Text.c("&b&lPARAMÈTRES &8» &fChiasseGames"))
                    .externalTitle(Text.c("&bParamètres"))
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
                        "Dialog serveur indisponible pour " + player.getName(), throwable);
            }
            return false;
        }
    }

    private void withApi(Player player, java.util.function.Consumer<BwApi> action) {
        BwApi api = Services.ready() ? Services.api() : null;
        if (api == null) {
            plugin.messages().send(player, "general.disabled");
            return;
        }
        try {
            action.accept(api);
        } catch (Exception exception) {
            plugin.messages().send(player, "general.error");
        }
    }
}
