package fr.chiasse.bedwars.ranks;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Attribue un rang aux joueurs et transforme ses permissions en attachments
 * Bukkit : les commandes et menus du plugin (et des autres plugins) voient
 * ensuite les noeuds normalement via hasPermission().
 */
public final class RankService {

    private final ChiasseBedWars plugin;
    private final RankStore store;
    private final Map<UUID, List<PermissionAttachment>> attachments = new ConcurrentHashMap<>();

    public RankService(ChiasseBedWars plugin, RankStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public RankStore store() {
        return store;
    }

    public Rank rankOf(Player player) {
        return player == null ? store.defaultRank()
                : rankOf(player.getUniqueId(), player.getName());
    }

    public Rank rankOf(UUID id, String name) {
        if (id == null || plugin.profiles() == null) {
            return store.defaultRank();
        }
        try {
            PlayerProfile profile = plugin.profiles().get(id, name);
            Rank rank = profile == null || profile.rank == null ? null : store.byId(profile.rank);
            return rank == null ? store.defaultRank() : rank;
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.FINE, "Rang illisible pour " + name, throwable);
            return store.defaultRank();
        }
    }

    /** Change le rang (joueur en ligne ou hors ligne). */
    public boolean setRank(UUID id, String name, String rankId) {
        Rank rank = store.byId(rankId);
        if (rank == null || id == null || plugin.profiles() == null) {
            return false;
        }
        PlayerProfile profile = plugin.profiles().get(id, name);
        if (profile == null) {
            return false;
        }
        profile.rank = rank.id();
        plugin.profiles().save(profile);
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            apply(online);
        }
        return true;
    }

    /** Applique le rang courant : permissions, prefixe tablist et nametag. */
    public void apply(Player player) {
        if (player == null) {
            return;
        }
        clear(player);
        Rank rank = rankOf(player);
        List<PermissionAttachment> granted = new ArrayList<>();
        for (String node : rank.permissions()) {
            try {
                PermissionAttachment attachment = player.addAttachment(plugin, node, true);
                if (attachment != null) {
                    granted.add(attachment);
                }
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.FINE, "Permission refusee : " + node, throwable);
            }
        }
        if (!granted.isEmpty()) {
            attachments.put(player.getUniqueId(), granted);
        }
        try {
            player.playerListName(Text.c(rank.prefixFor(player.getName())));
            player.displayName(Text.c(rank.prefixFor(player.getName())));
        } catch (Throwable ignored) {
            // affichage non bloquant
        }
    }

    /** Retire les permissions accordees et restaure le pseudo. */
    public void clear(Player player) {
        if (player == null) {
            return;
        }
        List<PermissionAttachment> previous = attachments.remove(player.getUniqueId());
        if (previous != null) {
            for (PermissionAttachment attachment : previous) {
                try {
                    player.removeAttachment(attachment);
                } catch (Throwable ignored) {
                    // attachement deja invalide
                }
            }
        }
        try {
            player.playerListName(Text.c(player.getName()));
            player.displayName(Text.c(player.getName()));
        } catch (Throwable ignored) {
            // joueur deja deconnecte
        }
    }

    /** Recharge ranks.yml puis reapplique les rangs aux joueurs connectes. */
    public void reload() {
        store.load();
        for (Player player : Bukkit.getOnlinePlayers()) {
            apply(player);
        }
    }
}
