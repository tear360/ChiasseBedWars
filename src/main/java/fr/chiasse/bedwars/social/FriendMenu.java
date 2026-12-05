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
 * Interface du système d'amis.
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
            lore.add("&7Souhaite t'ajouter en ami.");
            lore.add("&aClic gauche &7» accepter");
            lore.add("&cClic droit &7» refuser");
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
            set(4, Items.make(Material.BELL, "&7Aucune demande en attente",
                    "&7Les nouvelles demandes apparaîtront ici."));
        }

        int friendSlot = 9;
        for (UUID friend : profile.friendIds()) {
            if (friendSlot >= 45) {
                break;
            }
            Player online = Bukkit.getPlayer(friend);
            boolean inGame = service.inGame(friend);
            String status = online == null ? "&8Hors ligne" : inGame ? "&eEn partie" : "&aEn ligne";
            List<String> lore = new ArrayList<>();
            lore.add("&7Statut : " + status);
            lore.add("&7Niveau : &f" + plugin.profiles().get(friend, null).level);
            lore.add("");
            lore.add("&aClic gauche &7» inviter en party");
            lore.add("&cClic droit &7» retirer de mes amis");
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
            set(22, Items.make(Material.PLAYER_HEAD, "&7Aucun ami",
                    "&7Utilise &e/friend add <joueur> &7pour commencer."));
        }

        set(48, Items.make(Material.NAME_TAG, "&aAjouter un ami",
                "&7Commande : &e/friend add <joueur>",
                "&7Maximum : &f" + plugin.config().integer("social.friends.max", 100)));
        set(49, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
        set(50, Items.make(Material.BOOK, "&eMes statistiques",
                "&7Consulter ma fiche de joueur."), player -> plugin.menus().back(player));
    }

    private UUID parse(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }

}
