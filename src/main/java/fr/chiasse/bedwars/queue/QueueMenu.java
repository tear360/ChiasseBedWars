package fr.chiasse.bedwars.queue;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.PartyView;
import fr.chiasse.bedwars.api.QueueService;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Menu des files d'attente : un bouton par mode et par variante, avec compteur
 * en temps reel, raccourci de vote de map et bouton quitter.
 */
public final class QueueMenu extends Menu {

    private static final int[] NORMAL_SLOTS = {10, 11, 12, 13};
    private static final int[] RATED_SLOTS = {19, 20, 21, 22};

    private BukkitTask refreshTask;

    public QueueMenu(ChiasseBedWars plugin) {
        super(plugin, plugin.messages().raw("queue.menu-title"), 5);
    }

    public void openLive(Player viewer) {
        open(viewer);
        refreshTask = plugin.tasks().timerSeconds(2, 2, () -> {
            if (!viewer.isOnline() || !showing(viewer)) {
                cancelRefresh();
                return;
            }
            refresh(viewer);
        });
    }

    @Override
    public void closed(Player player) {
        super.closed(player);
        cancelRefresh();
    }

    private void cancelRefresh() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    private boolean showing(Player viewer) {
        try {
            return viewer.getOpenInventory().getTopInventory().getHolder() == this;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private BwApi api() {
        try {
            return Services.ready() ? Services.api() : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        BwApi api = api();
        QueueService service = api == null ? null : api.queues();
        boolean ratedEnabled = plugin.config().module("rated");
        GameModeType[] modes = GameModeType.values();

        for (int index = 0; index < modes.length && index < NORMAL_SLOTS.length; index++) {
            GameModeType mode = modes[index];
            addModeButton(service, viewer, NORMAL_SLOTS[index], mode, GameVariant.NORMAL, false);
            addModeButton(service, viewer, RATED_SLOTS[index], mode, GameVariant.RATED, !ratedEnabled);
        }

        set(31, Items.make(Material.COMPASS, "&eVoter pour une map",
                        List.of("&7Choisis le thème de la prochaine partie.",
                                "&7Les votes sont mis à jour en direct.", "",
                                "&eClique pour ouvrir le vote")),
                player -> {
                    player.closeInventory();
                    new MapVoteMenu(plugin).openLive(player);
                });

        PartyView party = partyOf(viewer);
        if (party != null) {
            List<String> lore = new ArrayList<>();
            lore.add("&7Membres : &f" + party.size());
            lore.add("&7Chef : &f" + name(party.leader()));
            lore.add("");
            lore.add("&7Ta party sera regroupée dans la même équipe.");
            set(29, Items.make(Material.PLAYER_HEAD, "&dTa party", lore));
        } else {
            set(29, Items.make(Material.PLAYER_HEAD, "&dAucune party",
                    List.of("&7Utilise &f/party invite <joueur>",
                            "&7pour jouer à plusieurs.")));
        }

        set(33, Items.make(Material.BARRIER, "&cQuitter la file", List.of("&7Annule ta recherche.")),
                player -> {
                    QueueService queues = queues();
                    if (queues == null) {
                        plugin.messages().send(player, "general.disabled");
                        return;
                    }
                    if (!queues.inQueue(player.getUniqueId())) {
                        plugin.messages().send(player, "queue.not-queued");
                        return;
                    }
                    queues.leave(player);
                    refresh(player);
                });

        int total = service == null ? 0 : service.totalWaiting();
        set(4, Items.make(Material.CLOCK, "&fEn attente : &e" + total,
                List.of("&7Toutes files confondues.",
                        "&7Les parties démarrent automatiquement.")));
    }

    private void addModeButton(QueueService service, Player viewer, int slot, GameModeType mode,
                               GameVariant variant, boolean locked) {
        int count = service == null ? 0 : service.size(mode, variant);
        int min = Math.max(2, Math.min(mode.maxPlayers(), Math.max(
                plugin.config().integer("queue.min-players", 2), mode.teamSize() * 2)));
        int estimate = estimateWait(count, min);
        List<String> lore = new ArrayList<>();
        lore.add("&7Format : &f" + mode.teamSize() + "v" + mode.teamSize()
                + " &8(&f" + mode.teams() + " équipes&8)");
        lore.add("&7En attente : &f" + count + "&7/&f" + min);
        lore.add("&7Temps estimé : &f" + (estimate < 0 ? "—" : estimate + "s"));
        lore.add("");
        if (locked) {
            lore.add("&cDésactivé par la configuration.");
        } else if (service != null && service.inQueue(viewer.getUniqueId())) {
            lore.add("&7Tu es déjà en file.");
            lore.add("&cClique pour quitter ta file");
        } else {
            lore.add("&eClique pour rejoindre");
        }
        String name = "&f" + mode.colored() + " &8» &7" + variant.colored();
        Material icon = variant == GameVariant.RATED ? Material.NETHER_STAR : mode.icon();
        set(slot, Items.glow(Items.make(icon, name, lore)), (player, click) -> {
            if (locked) {
                plugin.messages().send(player, "queue.rated-disabled");
                return;
            }
            QueueService queues = queues();
            if (queues == null) {
                plugin.messages().send(player, "general.disabled");
                return;
            }
            if (queues.inQueue(player.getUniqueId())) {
                queues.leave(player);
            } else {
                queues.join(player, mode, variant, GameSettings.defaults(mode));
            }
            player.closeInventory();
        });
    }

    private int estimateWait(int count, int min) {
        if (count >= min) {
            return Math.max(3, plugin.config().integer("queue.countdown-seconds", 15));
        }
        return count == 0 ? -1 : Math.max(5, (min - count) * 12);
    }

    private QueueService queues() {
        BwApi api = api();
        return api == null ? null : api.queues();
    }

    private PartyView partyOf(Player viewer) {
        BwApi api = api();
        if (api == null || api.parties() == null) {
            return null;
        }
        Optional<PartyView> party = api.parties().partyOf(viewer.getUniqueId());
        return party.orElse(null);
    }

    private String name(java.util.UUID uuid) {
        Player online = Bukkit.getPlayer(uuid);
        return online == null ? "Joueur" : online.getName();
    }
}
