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
    public void build(Player viewer) {
        drawFrame();
        for (int i = 0; i < LobbySocial.EMOTES.size(); i++) {
            final int index = i;
            set(10 + i, Items.make(EMOTE_ICONS[i % EMOTE_ICONS.length],
                    "&e&l" + LobbySocial.EMOTES.get(i),
                    List.of("&7Envoie cette émote dans le", "&7chat local du lobby.")),
                    player -> social.emote(player, index));
        }
        set(28, Items.make(Material.PLAYER_HEAD, "&a&lInviter mes amis",
                List.of("&7Envoie une invitation de party", "&7à tous tes amis en ligne.")),
                social::inviteOnlineFriends);
        set(30, Items.make(Material.ENDER_PEARL, "&b&lRejoindre ma party",
                List.of("&7Téléporte-toi vers ton chef", "&7de party.")),
                social::teleportToParty);
        set(32, Items.make(Material.LEATHER_BOOTS, "&e&lParcours",
                List.of("&7Retourne au départ du", "&7parcours du lobby.")),
                player -> plugin.messages().sendRaw(player, "&bParcours &8» &7Le départ se trouve au nord."));
        set(34, Items.make(Material.BELL, "&6&lRécompense",
                List.of("&7Ouvre le coffre quotidien.")),
                player -> {
                    player.closeInventory();
                    social.openDaily(player);
                });
        addClose(40);
    }
}
