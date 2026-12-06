package fr.chiasse.bedwars.ranks;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module des rangs : definitions dans ranks.yml, attribution dans le profil
 * du joueur, permissions appliquees via des attachments Bukkit.
 */
public final class RankModule implements Module {

    private final ChiasseBedWars plugin;
    private RankStore store;
    private RankService service;

    public RankModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "ranks";
    }

    @Override
    public void start() {
        registerMessages();
        store = new RankStore(plugin);
        service = new RankService(plugin, store);
        Bukkit.getPluginManager().registerEvents(new RankListener(service), plugin);
        for (var player : Bukkit.getOnlinePlayers()) {
            service.apply(player);
        }
    }

    private void registerMessages() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("rank.usage", String.join("\n",
                "&8&m----------&r &6&lRangs&r &8&m----------",
                "&e/rank &8- &7voir son rang",
                "&e/rank info <joueur> &8- &7rang d'un joueur",
                "&e/rank list &8- &7lister les rangs",
                "&e/rank set <joueur> <rang> &8- &7attribuer un rang",
                "&e/rank reload &8- &7recharger ranks.yml"));
        values.put("rank.usage-target", "&e/rank info <joueur>");
        values.put("rank.set-usage", "&e/rank set <joueur> <rang>");
        values.put("rank.info", "&fRang de &e{player} &8» &f{rank} &7({id}, {permissions} permission(s))");
        values.put("rank.list-header", "&8» &6Rangs &7({count})");
        values.put("rank.list-line", "&7- &f{id} &8» &f{display} &7- poids {weight}, {permissions} perm(s){default}");
        values.put("rank.set", "&aRang de &f{player} &adéfini : &f{rank}&a.");
        values.put("rank.unknown", "&cRang inconnu : &f{rank}&c. Choix : &f{ranks}");
        values.put("rank.player-unknown", "&cJoueur introuvable ou jamais connecté : &f{player}");
        values.put("rank.reloaded", "&aRangs rechargés : &f{count} rang(s).");
        plugin.messages().registerDefaults(values);
    }

    public RankService service() {
        return service;
    }

    public RankStore store() {
        return store;
    }

    @Override
    public void stop() {
        service = null;
        store = null;
    }
}
