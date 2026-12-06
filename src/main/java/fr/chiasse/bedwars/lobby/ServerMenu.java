package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * Raccourcis et informations serveur (remplace aussi le menu "parties privées").
 */
public final class ServerMenu extends LobbyMenu {

    private final boolean privateMode;

    public ServerMenu(ChiasseBedWars plugin, boolean privateMode) {
        super(plugin, privateMode ? "&8» &dParties privées" : "&8» &bServeur", 5);
        this.privateMode = privateMode;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, privateMode ? "gui.lobby.server.private-title" : "gui.lobby.server.title");
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        set(4, privateMode
                ? Items.make(Material.PINK_BED, tr(viewer, "gui.lobby.server.private.name"),
                        trLore(viewer, "gui.lobby.server.private.lore"))
                : UiItems.make(UiIcon.SERVER, tr(viewer, "gui.lobby.server.name"),
                        trLore(viewer, "gui.lobby.server.lore",
                                "players", plugin.getServer().getOnlinePlayers().size(),
                                "games", api() == null ? 0 : api().games().count())));

        set(11, UiItems.make(UiIcon.QUEUE, tr(viewer, "gui.lobby.server.queues.name"),
                trLore(viewer, "gui.lobby.server.queues.lore")),
                player -> new QueueMenu(plugin).open(player));
        set(13, UiItems.make(UiIcon.COSMETICS, tr(viewer, "gui.lobby.server.cosmetics.name"),
                trLore(viewer, "gui.lobby.server.cosmetics.lore")),
                player -> withApi(player, api -> api.cosmetics().openMenu(player)));
        set(15, UiItems.make(UiIcon.STATS, tr(viewer, "gui.lobby.server.stats.name"),
                trLore(viewer, "gui.lobby.server.stats.lore")), player -> withApi(player,
                api -> api.stats().openMenu(player, api.profiles().get(player.getUniqueId(), player.getName()))));
        set(20, Items.make(Material.PLAYER_HEAD, tr(viewer, "gui.lobby.server.friends.name"),
                trLore(viewer, "gui.lobby.server.friends.lore")),
                player -> withApi(player, api -> api.social().openMenu(player)));
        set(22, UiItems.make(UiIcon.TRAINING, tr(viewer, "gui.lobby.server.training.name"),
                trLore(viewer, "gui.lobby.server.training.lore")),
                player -> withApi(player, api -> api.training().openMenu(player)));
        set(24, UiItems.make(UiIcon.REPLAYS, tr(viewer, "gui.lobby.server.replays.name"),
                trLore(viewer, "gui.lobby.server.replays.lore")),
                player -> withApi(player, api -> api.replays().openMenu(player)));
        set(29, UiItems.make(UiIcon.LEADERBOARD, tr(viewer, "gui.lobby.server.leaderboard.name"),
                trLore(viewer, "gui.lobby.server.leaderboard.lore")),
                player -> new LeaderboardMenu(plugin, 0).open(player));
        set(31, UiItems.make(UiIcon.VOTE, tr(viewer, "gui.lobby.server.vote.name"),
                trLore(viewer, "gui.lobby.server.vote.lore")),
                player -> new QueueMenu(plugin).open(player));
        set(33, Items.make(Material.REDSTONE_TORCH, tr(viewer, "gui.lobby.server.bug.name"),
                trLore(viewer, "gui.lobby.server.bug.lore")));
        addClose(40, viewer);
    }

    private BwApi api() {
        return Services.ready() ? Services.api() : null;
    }

    private void withApi(Player player, Consumer<BwApi> action) {
        BwApi api = api();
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
