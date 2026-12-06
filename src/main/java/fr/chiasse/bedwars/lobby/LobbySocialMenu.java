package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Menu social : emotes et raccourcis de party.
 */
public final class LobbySocialMenu extends LobbyMenu {

    private static final Material[] EMOTE_ICONS = {
            Material.DIAMOND, Material.GOLD_INGOT, Material.RED_DYE, Material.OAK_SIGN,
            Material.PUMPKIN, Material.APPLE, Material.FEATHER, Material.CAKE
    };

    private final LobbySocial social;

    public LobbySocialMenu(ChiasseBedWars plugin, LobbySocial social) {
        super(plugin, "&8» &aSocial", 5);
        this.social = social;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.lobby.social.title");
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        for (int i = 0; i < LobbySocial.EMOTES.size(); i++) {
            final int index = i;
            set(10 + i, Items.make(EMOTE_ICONS[i % EMOTE_ICONS.length],
                    tr(viewer, "gui.lobby.emote." + index + ".name"),
                    trLore(viewer, "gui.lobby.emote.lore")),
                    player -> social.emote(player, index));
        }
        set(28, Items.make(Material.PLAYER_HEAD, tr(viewer, "gui.lobby.social.invite.name"),
                trLore(viewer, "gui.lobby.social.invite.lore")),
                social::inviteOnlineFriends);
        set(30, Items.make(Material.ENDER_PEARL, tr(viewer, "gui.lobby.social.party.name"),
                trLore(viewer, "gui.lobby.social.party.lore")),
                social::teleportToParty);
        set(32, Items.make(Material.LEATHER_BOOTS, tr(viewer, "gui.lobby.social.parkour.name"),
                trLore(viewer, "gui.lobby.social.parkour.lore")),
                player -> plugin.messages().sendRaw(player, tr(player, "gui.lobby.social.parkour.hint")));
        set(34, Items.make(Material.BELL, tr(viewer, "gui.lobby.social.reward.name"),
                trLore(viewer, "gui.lobby.social.reward.lore")),
                player -> {
                    player.closeInventory();
                    social.openDaily(player);
                });
        addClose(40, viewer);
    }
}
