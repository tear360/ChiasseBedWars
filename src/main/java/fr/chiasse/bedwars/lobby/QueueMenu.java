package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import fr.chiasse.bedwars.util.UiIcon;
import fr.chiasse.bedwars.util.UiItems;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.lobby.queue.title");
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        BwApi api = Services.ready() ? Services.api() : null;
        if (api == null) {
            set(22, UiItems.make(UiIcon.CLOSE, tr(viewer, "gui.lobby.queue.unavailable")));
            addClose(40, viewer);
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
            lore.add(tr(viewer, "gui.lobby.queue.mode.teams",
                    "teams", mode.teams(), "size", mode.teamSize()));
            lore.add(tr(viewer, "gui.lobby.queue.mode.waiting",
                    "waiting", waiting, "min", min));
            lore.add("");
            if (inQueue) {
                lore.add(tr(viewer, "gui.lobby.queue.mode.in-queue"));
                lore.add(tr(viewer, "gui.lobby.queue.mode.leave"));
            } else {
                lore.add(tr(viewer, "gui.lobby.queue.mode.join"));
            }
            ItemStack item = Items.make(mode.icon(), mode.colored() + " &f&l"
                    + modeName(viewer, mode).toUpperCase(java.util.Locale.ROOT), lore);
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
            String themeId = theme.name().toLowerCase(Locale.ROOT);
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.lobby.theme." + themeId + ".description"));
            lore.add("");
            lore.add(tr(viewer, "gui.lobby.queue.vote.count", "votes", count, "voters", Math.max(1, voters)));
            lore.add(tr(viewer, "gui.lobby.queue.vote.click"));
            set(VOTE_SLOTS[i], Items.make(glass(theme),
                    theme.colored() + " &f" + tr(viewer, "gui.lobby.theme." + themeId + ".name"), lore), player -> {
                api.maps().vote(player.getUniqueId(), theme);
                Language language = plugin.messages().languageOf(player);
                plugin.messages().sendRaw(player, plugin.messages().get(language,
                        "gui.lobby.queue.vote.confirmed", "theme", theme.colored()));
                refresh(player);
            });
        }

        set(22, UiItems.make(UiIcon.PLAY, tr(viewer, "gui.lobby.queue.play.name"),
                trLore(viewer, "gui.lobby.queue.play.lore",
                        "waiting", api.queues().totalWaiting())), player -> refresh(player));

        set(24, UiItems.make(UiIcon.VOTE, tr(viewer, "gui.lobby.queue.votes.name"),
                trLore(viewer, "gui.lobby.queue.votes.lore",
                        "voters", voters,
                        "theme", api.maps().winningTheme()
                                .map(theme -> tr(viewer, "gui.lobby.theme."
                                        + theme.name().toLowerCase(Locale.ROOT) + ".name"))
                                .orElse(tr(viewer, "gui.lobby.queue.votes.none")))));

        set(40, UiItems.make(UiIcon.CLOSE, tr(viewer, "gui.lobby.queue.leave.name"),
                trLore(viewer, "gui.lobby.queue.leave.lore")), player -> {
            if (api.queues().inQueue(player.getUniqueId())) {
                api.queues().leave(player);
                plugin.messages().send(player, "lobby.queue-left");
            } else {
                plugin.messages().sendRaw(player,
                        plugin.messages().get(plugin.messages().languageOf(player),
                                "gui.lobby.queue.not-in-queue"));
            }
            refresh(player);
        });
        addClose(44, viewer);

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
