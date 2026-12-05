package fr.chiasse.bedwars.social;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import fr.chiasse.bedwars.data.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;

/**
 * Module du système d'amis.
 */
public final class SocialModule implements Module, Listener {

    private final ChiasseBedWars plugin;
    private FriendServiceImpl service;

    public SocialModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "social";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("friends.limit", "&cTu as atteint la limite de &f{max} &camis."),
                Map.entry("friends.already", "&e{player} &7est déjà dans tes amis."),
                Map.entry("friends.already-sent", "&eUne demande a déjà été envoyée à &f{player}&e."),
                Map.entry("friends.sent", "&aDemande d'ami envoyée à &f{player}&a."),
                Map.entry("friends.request-received", "&e{player} &7t'a envoyé une demande d'ami !"),
                Map.entry("friends.no-request", "&cAucune demande de &f{player}&c."),
                Map.entry("friends.accepted", "&aTu es maintenant ami avec &f{player}&a !"),
                Map.entry("friends.accepted-other", "&e{player} &aa accepté ta demande d'ami !"),
                Map.entry("friends.denied", "&7Demande de &f{player} &7refusée."),
                Map.entry("friends.not-friend", "&f{player} &cn'est pas dans tes amis."),
                Map.entry("friends.removed", "&7Tu as retiré &f{player} &7de tes amis."),
                Map.entry("friends.blocked", "&cCe joueur n'accepte pas les demandes."),
                Map.entry("friends.offline-target", "&cCe joueur est hors ligne."),
                Map.entry("friends.usage-add", "&cUsage : &e/friend add <joueur>"),
                Map.entry("friends.usage-remove", "&cUsage : &e/friend remove <joueur>"),
                Map.entry("friends.usage-accept", "&cUsage : &e/friend accept <joueur>"),
                Map.entry("friends.usage-deny", "&cUsage : &e/friend deny <joueur>"),
                Map.entry("friends.pending-count", "&e{count} &7demande(s) d'ami en attente. &7&o(/friend list)"),
                Map.entry("friends.online-count", "&a{count} &7ami(s) en ligne.")
        ));
        service = new FriendServiceImpl(plugin);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        plugin.getLogger().info("Systeme d'amis initialise");
    }

    @Override
    public void stop() {
        if (service != null) {
            service.shutdown();
        }
    }

    public FriendServiceImpl service() {
        return service;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (service == null) {
            return;
        }
        UUID id = event.getPlayer().getUniqueId();
        plugin.tasks().later(40, () -> {
            if (!event.getPlayer().isOnline()) {
                return;
            }
            PlayerProfile profile = plugin.profiles().get(id, event.getPlayer().getName());
            if (!profile.friendRequestsIn.isEmpty()) {
                plugin.messages().send(event.getPlayer(), "friends.pending-count", "count", profile.friendRequestsIn.size());
            }
            int online = 0;
            for (UUID friend : profile.friendIds()) {
                if (Bukkit.getPlayer(friend) != null) {
                    online++;
                }
            }
            if (online > 0) {
                plugin.messages().send(event.getPlayer(), "friends.online-count", "count", online);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (service != null) {
            plugin.profiles().saveAndUnload(event.getPlayer().getUniqueId());
        }
    }
}
