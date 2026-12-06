package fr.chiasse.bedwars.social;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Interface du système d'amis, traduite dans la langue du spectateur.
 */
public final class FriendMenu extends Menu {

    private final FriendServiceImpl service;
    private final PlayerProfile profile;

    public FriendMenu(ChiasseBedWars plugin, FriendServiceImpl service, PlayerProfile profile) {
        super(plugin, "&8» &bAmis &8· &f" + profile.nameOrUnknown(), 6);
        this.service = service;
        this.profile = profile;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.social.friends.title", "player", profile.nameOrUnknown());
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.CYAN_STAINED_GLASS_PANE, " ");

        List<UUID> requests = new ArrayList<>();
        for (String raw : profile.friendRequestsIn) {
            UUID id = parse(raw);
            if (id != null) {
                requests.add(id);
            }
        }
        int slot = 0;
        for (UUID request : requests) {
            if (slot >= 9) {
                break;
            }
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.social.friends.request-lore"));
            lore.add(tr(viewer, "gui.social.friends.accept"));
            lore.add(tr(viewer, "gui.social.friends.deny"));
            set(slot++, Items.head(request, "&e" + service.nameOf(request), lore), (player, click) -> {
                if (click.isRightClick()) {
                    service.deny(player, service.nameOf(request));
                } else {
                    service.accept(player, service.nameOf(request));
                }
                refresh(player);
            });
        }
        if (requests.isEmpty()) {
            set(4, Items.make(Material.BELL, tr(viewer, "gui.social.friends.no-requests"),
                    tr(viewer, "gui.social.friends.no-requests-lore")));
        }

        int friendSlot = 9;
        for (UUID friend : profile.friendIds()) {
            if (friendSlot >= 45) {
                break;
            }
            Player online = Bukkit.getPlayer(friend);
            boolean inGame = service.inGame(friend);
            String status = online == null
                    ? tr(viewer, "gui.social.friends.offline")
                    : inGame ? tr(viewer, "gui.social.friends.in-game") : tr(viewer, "gui.social.friends.online");
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.common.status", "status", status));
            lore.add(tr(viewer, "gui.common.level",
                    "level", plugin.profiles().get(friend, null).level));
            lore.add("");
            lore.add(tr(viewer, "gui.social.friends.invite-party"));
            lore.add(tr(viewer, "gui.social.friends.remove-friend"));
            set(friendSlot++, Items.head(friend, "&f" + service.nameOf(friend), lore), (player, click) -> {
                if (click.isRightClick()) {
                    service.removeFriend(player.getUniqueId(), friend);
                    plugin.messages().send(player, "friends.removed", "player", service.nameOf(friend));
                    refresh(player);
                } else {
                    service.inviteToParty(player, friend);
                }
            });
        }
        if (profile.friends.isEmpty()) {
            set(22, Items.make(Material.PLAYER_HEAD, tr(viewer, "gui.social.friends.none"),
                    tr(viewer, "gui.social.friends.none-lore")));
        }

        set(48, Items.make(Material.NAME_TAG, tr(viewer, "gui.social.friends.add"),
                tr(viewer, "gui.social.friends.add-lore"),
                tr(viewer, "gui.social.friends.add-max",
                        "max", plugin.config().integer("social.friends.max", 100))));
        set(49, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
        set(50, Items.make(Material.BOOK, tr(viewer, "gui.social.friends.stats"),
                tr(viewer, "gui.social.friends.stats-lore")), player -> plugin.menus().back(player));
    }

    private UUID parse(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }

}
