package fr.chiasse.bedwars.social;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.SocialService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Amis, demandes et statuts.
 */
public final class FriendServiceImpl implements SocialService {

    private final ChiasseBedWars plugin;

    public FriendServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public void openMenu(Player viewer) {
        if (viewer == null) {
            return;
        }
        new FriendMenu(plugin, this, plugin.profiles().get(viewer.getUniqueId(), viewer.getName())).open(viewer);
    }

    @Override
    public boolean areFriends(UUID first, UUID second) {
        if (first == null || second == null || first.equals(second)) {
            return false;
        }
        PlayerProfile profile = plugin.profiles().findLoaded(first);
        if (profile == null) {
            profile = plugin.profiles().get(first, null);
        }
        return profile != null && profile.isFriend(second);
    }

    @Override
    public void addFriend(UUID first, UUID second) {
        if (first == null || second == null || first.equals(second)) {
            return;
        }
        PlayerProfile a = plugin.profiles().get(first, nameOf(first));
        PlayerProfile b = plugin.profiles().get(second, nameOf(second));
        a.friends.add(second.toString());
        b.friends.add(first.toString());
        a.friendRequestsIn.remove(second.toString());
        a.friendRequestsOut.remove(second.toString());
        b.friendRequestsIn.remove(first.toString());
        b.friendRequestsOut.remove(first.toString());
        plugin.profiles().markDirty(a);
        plugin.profiles().markDirty(b);
        plugin.profiles().save(a);
        plugin.profiles().save(b);
    }

    @Override
    public void removeFriend(UUID first, UUID second) {
        if (first == null || second == null) {
            return;
        }
        PlayerProfile a = plugin.profiles().get(first, null);
        PlayerProfile b = plugin.profiles().get(second, null);
        a.friends.remove(second.toString());
        b.friends.remove(first.toString());
        plugin.profiles().markDirty(a);
        plugin.profiles().markDirty(b);
        plugin.profiles().save(a);
        plugin.profiles().save(b);
    }

    @Override
    public List<UUID> friends(UUID player) {
        PlayerProfile profile = player == null ? null : plugin.profiles().get(player, null);
        return profile == null ? List.of() : profile.friendIds();
    }

    @Override
    public void inviteToParty(Player inviter, UUID target) {
        if (inviter == null || target == null) {
            return;
        }
        Player online = Bukkit.getPlayer(target);
        if (online == null) {
            plugin.messages().send(inviter, "friends.offline-target");
            return;
        }
        BwApi api = api();
        if (api == null || !api.moduleEnabled("party") || api.parties() == null) {
            plugin.messages().send(inviter, "general.disabled");
            return;
        }
        api.parties().invite(inviter, online);
    }

    @Override
    public void shutdown() {
        plugin.profiles().flush();
    }

    // ---------- commandes ----------

    /** Traite /friend … ; renvoie false si le sous-commande est inconnue. */
    public boolean handleCommand(Player player, String[] args) {
        if (args.length == 0) {
            sendHelp(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add", "ajouter", "invite" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "friends.usage-add");
                    return true;
                }
                request(player, args[1]);
                return true;
            }
            case "remove", "retirer", "delete" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "friends.usage-remove");
                    return true;
                }
                remove(player, args[1]);
                return true;
            }
            case "accept", "accepter" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "friends.usage-accept");
                    return true;
                }
                accept(player, args[1]);
                return true;
            }
            case "deny", "refuse", "refuser" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "friends.usage-deny");
                    return true;
                }
                deny(player, args[1]);
                return true;
            }
            case "list", "liste" -> {
                list(player);
                return true;
            }
            case "menu" -> {
                openMenu(player);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    public void request(Player player, String targetName) {
        PlayerProfile self = plugin.profiles().get(player.getUniqueId(), player.getName());
        UUID targetId = resolve(targetName);
        if (targetId == null || targetId.equals(player.getUniqueId())) {
            plugin.messages().send(player, "general.unknown-player", "player", targetName);
            return;
        }
        int max = plugin.config().integer("social.friends.max", 100);
        if (self.friends.size() >= max) {
            plugin.messages().send(player, "friends.limit", "max", max);
            return;
        }
        if (self.isFriend(targetId)) {
            plugin.messages().send(player, "friends.already", "player", targetName);
            return;
        }
        PlayerProfile target = plugin.profiles().get(targetId, targetName);
        if (target.blocked.contains(player.getUniqueId().toString())) {
            plugin.messages().send(player, "friends.blocked");
            return;
        }
        if (self.friendRequestsOut.contains(targetId.toString())) {
            plugin.messages().send(player, "friends.already-sent", "player", target.nameOrUnknown());
            return;
        }
        if (self.friendRequestsIn.contains(targetId.toString())) {
            accept(player, target.nameOrUnknown());
            return;
        }
        self.friendRequestsOut.add(targetId.toString());
        target.friendRequestsIn.add(player.getUniqueId().toString());
        plugin.profiles().markDirty(self);
        plugin.profiles().markDirty(target);
        plugin.profiles().save(self);
        plugin.profiles().save(target);

        plugin.messages().send(player, "friends.sent", "player", target.nameOrUnknown());
        Player online = Bukkit.getPlayer(targetId);
        if (online != null) {
            plugin.messages().send(online, "friends.request-received", "player", player.getName());
            plugin.messages().sendRaw(online, "&7Accepte avec &a/friend accept " + player.getName());
            online.playSound(online.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.4f);
        }
    }

    public void accept(Player player, String targetName) {
        PlayerProfile self = plugin.profiles().get(player.getUniqueId(), player.getName());
        UUID targetId = resolve(targetName);
        if (targetId == null || !self.friendRequestsIn.contains(targetId.toString())) {
            plugin.messages().send(player, "friends.no-request", "player", targetName);
            return;
        }
        addFriend(player.getUniqueId(), targetId);
        plugin.messages().send(player, "friends.accepted", "player", nameOf(targetId));
        Player online = Bukkit.getPlayer(targetId);
        if (online != null) {
            plugin.messages().send(online, "friends.accepted-other", "player", player.getName());
            online.playSound(online.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.6f);
        }
    }

    public void deny(Player player, String targetName) {
        PlayerProfile self = plugin.profiles().get(player.getUniqueId(), player.getName());
        UUID targetId = resolve(targetName);
        if (targetId == null || !self.friendRequestsIn.remove(targetId.toString())) {
            plugin.messages().send(player, "friends.no-request", "player", targetName);
            return;
        }
        PlayerProfile target = plugin.profiles().get(targetId, targetName);
        target.friendRequestsOut.remove(player.getUniqueId().toString());
        plugin.profiles().markDirty(self);
        plugin.profiles().markDirty(target);
        plugin.profiles().save(self);
        plugin.profiles().save(target);
        plugin.messages().send(player, "friends.denied", "player", target.nameOrUnknown());
    }

    public void remove(Player player, String targetName) {
        UUID targetId = resolve(targetName);
        if (targetId == null) {
            plugin.messages().send(player, "general.unknown-player", "player", targetName);
            return;
        }
        if (!areFriends(player.getUniqueId(), targetId)) {
            plugin.messages().send(player, "friends.not-friend", "player", targetName);
            return;
        }
        removeFriend(player.getUniqueId(), targetId);
        plugin.messages().send(player, "friends.removed", "player", nameOf(targetId));
    }

    @SuppressWarnings("deprecation")
    public void list(Player player) {
        PlayerProfile self = plugin.profiles().get(player.getUniqueId(), player.getName());
        plugin.messages().sendRaw(player, "&8&m------&r &bAmis &8&m------");
        if (self.friends.isEmpty() && self.friendRequestsIn.isEmpty()) {
            plugin.messages().sendRaw(player, "&7Aucun ami pour le moment. &e/friend add <joueur>");
            return;
        }
        for (String raw : self.friends) {
            UUID id = parse(raw);
            if (id == null) {
                continue;
            }
            Player online = Bukkit.getPlayer(id);
            String status = online == null ? "&8[Hors ligne]" : inGame(id) ? "&e[En partie]" : "&a[En ligne]";
            plugin.messages().sendRaw(player, " &7• &f" + nameOf(id) + " " + status);
        }
        if (!self.friendRequestsIn.isEmpty()) {
            plugin.messages().sendRaw(player, "&eDemandes reçues :");
            for (String raw : self.friendRequestsIn) {
                UUID id = parse(raw);
                if (id != null) {
                    plugin.messages().sendRaw(player, " &7• &e" + nameOf(id) + " &7(&a/friend accept " + nameOf(id) + "&7)");
                }
            }
        }
    }

    // ---------- utilitaires ----------

    public boolean online(UUID player) {
        return player != null && Bukkit.getPlayer(player) != null;
    }

    public boolean inGame(UUID player) {
        BwApi api = api();
        if (api == null || !api.moduleEnabled("gameplay")) {
            return false;
        }
        try {
            return api.games() != null && api.games().byPlayer(player).isPresent();
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public String nameOf(UUID uuid) {
        if (uuid == null) {
            return "Inconnu";
        }
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return online.getName();
        }
        PlayerProfile profile = plugin.profiles().findLoaded(uuid);
        if (profile != null && profile.name != null) {
            return profile.name;
        }
        return Bukkit.getOfflinePlayer(uuid).getName() == null ? "Inconnu" : Bukkit.getOfflinePlayer(uuid).getName();
    }

    @SuppressWarnings("deprecation")
    public UUID resolve(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Player exact = Bukkit.getPlayerExact(name);
        if (exact != null) {
            return exact.getUniqueId();
        }
        for (PlayerProfile profile : plugin.profiles().loaded()) {
            if (profile.name != null && profile.name.equalsIgnoreCase(name)) {
                return profile.id();
            }
        }
        var offline = Bukkit.getOfflinePlayer(name);
        if (offline != null && (offline.hasPlayedBefore() || offline.isOnline())) {
            return offline.getUniqueId();
        }
        return null;
    }

    private UUID parse(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }

    private void sendHelp(Player player) {
        plugin.messages().sendRaw(player, "&8&m------&r &bAmis &8&m------");
        plugin.messages().sendRaw(player, "&e/friend add <joueur> &7- envoyer une demande");
        plugin.messages().sendRaw(player, "&e/friend accept <joueur> &7- accepter");
        plugin.messages().sendRaw(player, "&e/friend deny <joueur> &7- refuser");
        plugin.messages().sendRaw(player, "&e/friend remove <joueur> &7- retirer un ami");
        plugin.messages().sendRaw(player, "&e/friend list &7- liste et statuts");
        plugin.messages().sendRaw(player, "&e/friend menu &7- interface graphique");
    }

    private BwApi api() {
        return Services.ready() ? Services.api() : null;
    }
}
