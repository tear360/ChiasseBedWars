package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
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
    public void build(Player viewer) {
        drawFrame();
        set(4, Items.make(privateMode ? Material.PINK_BED : Material.NETHER_STAR,
                privateMode ? "&d&lPARTIES PRIVÉES" : "&b&lCHIASSE GAMES",
                privateMode
                        ? List.of("&7Crée une partie sur mesure :",
                        "&8• &7nombre d'équipes et de joueurs",
                        "&8• &7vitesse des générateurs",
                        "&8• &7règles de réapparition",
                        "&8• &7événements et améliorations",
                        "",
                        "&e/bw private create &7pour commencer")
                        : List.of("&7BedWars & SheepWars, maps",
                        "&7générées à la volée.",
                        "",
                        "&fJoueurs : &a" + plugin.getServer().getOnlinePlayers().size(),
                        "&fParties : &c" + (api() == null ? 0 : api().games().count()))));

        set(11, Items.make(Material.COMPASS, "&e&lFiles d'attente",
                List.of("&7Solo, Duo, Trio, Squad.")), player -> new QueueMenu(plugin).open(player));
        set(13, Items.make(Material.NETHER_STAR, "&d&lCosmétiques",
                List.of("&7Effets et animations.")), player -> withApi(player, api -> api.cosmetics().openMenu(player)));
        set(15, Items.make(Material.PAPER, "&f&lStatistiques",
                List.of("&7Tes performances.")), player -> withApi(player,
                api -> api.stats().openMenu(player, api.profiles().get(player.getUniqueId(), player.getName()))));
        set(20, Items.make(Material.PLAYER_HEAD, "&a&lAmis",
                List.of("&7Liste et invitations.")), player -> withApi(player, api -> api.social().openMenu(player)));
        set(22, Items.make(Material.DIAMOND_SWORD, "&b&lEntraînement",
                List.of("&7Bridging, PvP, lits.")), player -> withApi(player, api -> api.training().openMenu(player)));
        set(24, Items.make(Material.BOOK, "&9&lReplays",
                List.of("&7Revoyez vos parties.")), player -> withApi(player, api -> api.replays().openMenu(player)));
        set(29, Items.make(Material.GOLD_BLOCK, "&6&lClassements",
                List.of("&7Top joueurs et divisions.")), player -> new LeaderboardMenu(plugin, 0).open(player));
        set(31, Items.make(Material.WRITABLE_BOOK, "&e&lVote de map",
                List.of("&7Choisis le thème de la prochaine", "&7génération.")), player -> new QueueMenu(plugin).open(player));
        set(33, Items.make(Material.REDSTONE_TORCH, "&c&lSignaler un bug",
                List.of("&7Utilise &f/bugreport <bug>",
                        "&7pour prévenir l'équipe.")));
        addClose(40);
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
