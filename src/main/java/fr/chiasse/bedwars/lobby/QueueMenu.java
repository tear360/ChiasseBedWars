package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Menu principal des files d'attente, avec compteurs en direct et vote de map.
 */
public final class QueueMenu extends LobbyMenu {

    private static final int[] MODE_SLOTS = {10, 12, 14, 16};
    private static final int[] VOTE_SLOTS = {28, 29, 30, 31, 32, 33, 34, 35, 36};

    private BukkitTask refreshTask;

    public QueueMenu(ChiasseBedWars plugin) {
        super(plugin, "&8» &eFiles d'attente", 5);
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        BwApi api = Services.ready() ? Services.api() : null;
        if (api == null) {
            set(22, Items.make(Material.BARRIER, "&cIndisponible"));
            addClose(40);
            return;
        }
        Map<GameModeType, Integer> counts = api.queues().counts();
        GameModeType[] modes = GameModeType.values();
        for (int i = 0; i < modes.length; i++) {
            GameModeType mode = modes[i];
            int waiting = counts.getOrDefault(mode, 0);
            int min = Math.max(2, mode.teamSize() * 2);
            boolean inQueue = api.queues().inQueue(viewer.getUniqueId());
            List<String> lore = new ArrayList<>();
            lore.add("&7Équipes : &f" + mode.teams() + " &7de &f" + mode.teamSize() + " joueur(s)");
            lore.add("&7En attente : " + (waiting > 0 ? "&a" + waiting : "&c0") + " &8/ &7min. &e" + min);
            lore.add("");
            if (inQueue) {
                lore.add("&eTu es déjà dans une file.");
                lore.add("&7Clic pour la quitter.");
            } else {
                lore.add("&aClic pour rejoindre la file.");
            }
            ItemStack item = Items.make(mode.icon(), mode.colored() + " &f&l" + mode.display().toUpperCase(), lore);
            if (waiting >= min) {
                Items.glow(item);
            }
            set(MODE_SLOTS[i], item, player -> {
                if (api.queues().inQueue(player.getUniqueId())) {
                    api.queues().leave(player);
                    plugin.messages().send(player, "lobby.queue-left");
                } else {
                    api.queues().join(player, mode, GameVariant.NORMAL, GameSettings.defaults(mode));
                }
                refresh(player);
            });
        }

        // Vote de map
        List<ThemeId> themes = new ArrayList<>(List.of(ThemeId.values()));
        Map<ThemeId, Integer> votes = api.maps().votes();
        int voters = api.maps().voterCount();
        for (int i = 0; i < themes.size() && i < VOTE_SLOTS.length; i++) {
            ThemeId theme = themes.get(i);
            int count = votes.getOrDefault(theme, 0);
            List<String> lore = new ArrayList<>();
            lore.add("&7" + theme.description());
            lore.add("");
            lore.add("&fVotes : &e" + count + " &8/ &7" + Math.max(1, voters));
            lore.add("&7Clic pour voter pour ce thème.");
            set(VOTE_SLOTS[i], Items.make(glass(theme), theme.colored() + " &f" + theme.display(), lore), player -> {
                api.maps().vote(player.getUniqueId(), theme);
                plugin.messages().sendRaw(player, "&eVote &8» &7Ton vote pour " + theme.colored() + " &7a été enregistré.");
                refresh(player);
            });
        }

        set(22, Items.make(Material.EMERALD, "&a&lLancer la recherche",
                List.of("&7Clique sur un mode pour rejoindre",
                        "&7sa file d'attente.",
                        "",
                        "&fTotal en attente : &e" + api.queues().totalWaiting())), player -> refresh(player));

        set(24, Items.make(Material.COMPARATOR, "&b&lVotes de map",
                List.of("&7Votants : &f" + voters,
                        "&7Thème en tête : &f" + api.maps().winningTheme().map(ThemeId::colored).orElse("&7aucun"),
                        "",
                        "&7Les votes sont réinitialisés",
                        "&7à chaque lancement de partie.")));

        set(40, Items.make(Material.BARRIER, "&cQuitter la file", List.of("&7Sort de la file d'attente.")),
                player -> {
                    if (api.queues().inQueue(player.getUniqueId())) {
                        api.queues().leave(player);
                        plugin.messages().send(player, "lobby.queue-left");
                    } else {
                        plugin.messages().sendRaw(player, "&7Tu n'es dans aucune file.");
                    }
                    refresh(player);
                });
        addClose(44);

        if (refreshTask == null) {
            refreshTask = plugin.tasks().timer(20, 20, () -> {
                if (viewer.isOnline() && plugin.menus().current(viewer) == this) {
                    refresh(viewer);
                } else {
                    cancelRefresh();
                }
            });
        }
    }

    private Material glass(ThemeId theme) {
        return switch (theme) {
            case MEDIEVAL -> Material.ORANGE_STAINED_GLASS_PANE;
            case FUTURISTE -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
            case NATURE -> Material.LIME_STAINED_GLASS_PANE;
            case VOLCANIQUE -> Material.RED_STAINED_GLASS_PANE;
            case CELESTE -> Material.WHITE_STAINED_GLASS_PANE;
            case INDUSTRIEL -> Material.GRAY_STAINED_GLASS_PANE;
            case DESERTIQUE -> Material.YELLOW_STAINED_GLASS_PANE;
            case AQUATIQUE -> Material.CYAN_STAINED_GLASS_PANE;
            case SPATIAL -> Material.PURPLE_STAINED_GLASS_PANE;
        };
    }

    private void cancelRefresh() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    @Override
    public void closed(Player player) {
        cancelRefresh();
        plugin.menus().forget(player);
        super.closed(player);
    }

    public static String waitingLabel(BwApi api, GameModeType mode) {
        int waiting = api.queues().size(mode, GameVariant.NORMAL);
        return waiting > 0 ? "&a" + waiting : "&c0";
    }

    public static String waitTime(BwApi api, Player player) {
        long seconds = api.queues().waitSeconds(player.getUniqueId());
        return seconds <= 0 ? "—" : TimeUtil.duration(seconds);
    }

    public static String colored(String input) {
        return Text.color(input);
    }
}
