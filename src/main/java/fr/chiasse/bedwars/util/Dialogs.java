package fr.chiasse.bedwars.util;

import fr.chiasse.bedwars.ChiasseBedWars;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.function.Consumer;

/**
 * Petits helpers pour les dialogs : boutons colorés et callbacks sûrs.
 */
public final class Dialogs {

    private static final int BUTTON_WIDTH = 150;

    private static final ClickCallback.Options OPTIONS = ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(15))
            .build();

    private Dialogs() {
    }

    public static ActionButton button(String label, String tooltip, DialogAction action) {
        return ActionButton.builder(Text.c(label))
                .tooltip(tooltip == null ? null : Text.c(tooltip))
                .width(BUTTON_WIDTH)
                .action(action)
                .build();
    }

    public static DialogAction action(ChiasseBedWars plugin, Consumer<Player> action) {
        return DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player player)) {
                return;
            }
            player.closeDialog();
            if (!player.isOnline()) {
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    action.accept(player);
                }
            });
        }, OPTIONS);
    }

    public static DialogAction close() {
        return DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player player) {
                player.closeDialog();
            }
        }, OPTIONS);
    }
}
