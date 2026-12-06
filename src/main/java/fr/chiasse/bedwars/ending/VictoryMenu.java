package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Écran de résultats détaillé : podium, statistiques, récompenses et actions.
 * Tous les libellés passent par les clés de traduction, dans la langue du
 * spectateur.
 */
public final class VictoryMenu extends Menu {

    private static final int PAGE_SIZE = 18;
    private static final int LIST_START = 27;

    private final VictoryServiceImpl service;
    private final GameSummary summary;
    private final String gameId;
    private final UUID viewerId;
    private int page;

    public VictoryMenu(ChiasseBedWars plugin, VictoryServiceImpl service, GameSummary summary,
                       String gameId, UUID viewerId) {
        super(plugin, "&8Résultats de la partie", 6);
        this.service = service;
        this.summary = summary;
        this.gameId = gameId;
        this.viewerId = viewerId;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.ending.results.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, "&8");
        Language language = plugin.messages().languageOf(viewer);

        set(4, header(viewer));
        set(8, Items.make(Material.BARRIER, tr(viewer, "gui.common.close"),
                tr(viewer, "gui.ending.results.close-lore")),
                player -> player.closeInventory());

        int[] categorySlots = {10, 12, 14, 16};
        List<PodiumCategory> categories = service.activeCategories();
        for (int i = 0; i < categories.size() && i < categorySlots.length; i++) {
            PodiumCategory category = categories.get(i);
            set(categorySlots[i], Items.make(category.icon(),
                    "&6&l" + plugin.messages().get(language, category.titleKey()),
                    category.lore(summary, plugin.messages(), language)));
        }

        set(20, Items.make(Material.CLOCK, tr(viewer, "gui.ending.results.duration-name"),
                tr(viewer, "gui.ending.results.duration-lore",
                        "duration", TimeUtil.duration(summary.durationSeconds())),
                tr(viewer, "gui.ending.results.end-lore", "reason", endReason(viewer, summary.endReason))));
        set(22, Items.make(Material.MAP, tr(viewer, "gui.ending.results.map-name"),
                tr(viewer, "gui.common.arena", "arena", summary.arena),
                tr(viewer, "gui.common.theme", "theme", summary.themeId().colored()),
                tr(viewer, "gui.common.mode", "mode", summary.gameMode().display()),
                tr(viewer, "gui.ending.results.map-variant", "variant", summary.gameVariant().colored())));
        set(24, rewards(viewer));

        buildPlayerList(viewer);

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous")), player -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(46, Items.make(Material.ARROW, tr(viewer, "gui.common.next")), player -> {
            if ((page + 1) * PAGE_SIZE < summary.players.size()) {
                page++;
                refresh(player);
            }
        });
        set(47, Items.make(Material.LIME_CONCRETE, tr(viewer, "gui.ending.results.replay-name"),
                tr(viewer, "gui.ending.results.replay-lore1", "mode", summary.gameMode().display()),
                tr(viewer, "gui.ending.results.replay-lore2")), this::replay);
        set(48, Items.make(Material.BOOK, tr(viewer, "gui.ending.results.replayview-name"),
                tr(viewer, "gui.ending.results.replayview-lore1"),
                tr(viewer, "gui.ending.results.replayview-lore2")), player -> {
            player.closeInventory();
            BwApi api = api();
            if (api != null && api.replays() != null) {
                api.replays().openMenu(player);
            }
        });
        set(49, Items.make(Material.ENDER_PEARL, tr(viewer, "gui.ending.results.lobby-name"),
                tr(viewer, "gui.ending.results.lobby-lore")), player -> {
            player.closeInventory();
            BwApi api = api();
            if (api != null && api.lobby() != null) {
                api.lobby().send(player);
            }
        });
        set(53, Items.make(Material.PAPER,
                tr(viewer, "gui.common.page", "page", page + 1, "pages", pages()),
                tr(viewer, "gui.ending.results.page-lore", "count", summary.players.size())));
    }

    private ItemStack header(Player viewer) {
        TeamColor color = summary.winnerTeam == null ? null : TeamColor.parse(summary.winnerTeam);
        Material icon = color == null ? Material.WHITE_BANNER : color.banner();
        List<String> lore = new ArrayList<>();
        lore.add(color == null
                ? tr(viewer, "gui.ending.results.no-winner")
                : tr(viewer, "gui.ending.results.winner-team", "team", color.colored()));
        lore.add(tr(viewer, "gui.common.duration", "duration", TimeUtil.duration(summary.durationSeconds())));
        lore.add(tr(viewer, "gui.common.arena", "arena", summary.arena));
        if (summary.ranked) {
            lore.add(tr(viewer, "gui.ending.results.ranked", "season", summary.season));
        }
        lore.add("&8 ");
        lore.add(tr(viewer, "gui.common.players", "count", summary.players.size()));
        return Items.make(icon, tr(viewer, "gui.ending.results.header", "arena", summary.arena), lore);
    }

    private ItemStack rewards(Player viewer) {
        PlayerResult mine = summary.result(viewerId);
        PlayerProfile profile = profile(viewerId);
        List<String> lore = new ArrayList<>();
        long xp = mine == null ? 0 : mine.xpEarned;
        long coins = mine == null ? 0 : mine.coinsEarned;
        lore.add(tr(viewer, "gui.ending.results.xp-earned", "xp", xp));
        lore.add(tr(viewer, "gui.ending.results.coins-earned", "coins", coins));
        if (profile != null) {
            lore.add(tr(viewer, "gui.ending.results.current-level", "level", profile.level));
            lore.add(tr(viewer, "gui.ending.results.total-xp", "xp", profile.xp));
            lore.add(tr(viewer, "gui.common.coins", "coins", profile.coins));
            if (summary.ranked) {
                lore.add(tr(viewer, "gui.ending.results.rating",
                        "tier", profile.rated.tier().colored(), "rating", profile.rated.rating));
            }
            int active = 0;
            BwApi api = api();
            if (api != null && api.challenges() != null) {
                try {
                    active += api.challenges().activeDaily(viewerId).size();
                    active += api.challenges().activeWeekly(viewerId).size();
                } catch (Exception ignored) {
                    // defis indisponibles
                }
            }
            lore.add(tr(viewer, "gui.ending.results.active-challenges", "count", active));
            lore.add(tr(viewer, "gui.ending.results.achievements", "count", profile.achievements.size()));
        }
        return Items.make(Material.EXPERIENCE_BOTTLE, tr(viewer, "gui.ending.results.rewards-name"),
                lore.toArray(new String[0]));
    }

    private void buildPlayerList(Player viewer) {
        List<PlayerResult> results = new ArrayList<>(summary.players);
        results.sort((a, b) -> Integer.compare(b.score(), a.score()));
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = start + i;
            int slot = LIST_START + i;
            if (index >= results.size()) {
                set(slot, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&8"));
                continue;
            }
            PlayerResult result = results.get(index);
            TeamColor color = result.team == null ? null : TeamColor.parse(result.team);
            List<String> lore = new ArrayList<>();
            lore.add(color == null
                    ? tr(viewer, "gui.ending.results.player-team-none")
                    : tr(viewer, "gui.common.team", "team", color.colored()));
            lore.add(tr(viewer, "gui.ending.results.player-kills",
                    "kills", result.kills, "finalKills", result.finalKills));
            lore.add(tr(viewer, "gui.ending.results.player-deaths",
                    "deaths", result.deaths, "kd", String.format("%.2f", result.kd())));
            lore.add(tr(viewer, "gui.common.beds", "beds", result.bedsBroken));
            lore.add(tr(viewer, "gui.ending.results.player-resources", "resources", result.resources));
            lore.add(tr(viewer, "gui.ending.results.player-damage", "damage", result.damageDealt));
            lore.add(tr(viewer, "gui.ending.results.player-blocks", "blocks", result.blocksPlaced));
            lore.add(tr(viewer, "gui.ending.results.player-rewards",
                    "xp", result.xpEarned, "coins", result.coinsEarned));
            lore.add(tr(viewer, result.winner ? "gui.common.victory" : "gui.common.defeat"));
            String name = (result.winner ? "&a✔ " : "&c✘ ")
                    + (color == null ? "&f" : color.colorCode())
                    + (result.name == null ? tr(viewer, "gui.common.unknown") : result.name);
            set(slot, Items.head(result.uuid, name, lore));
        }
        if (viewer != null && results.isEmpty()) {
            set(LIST_START + 4, Items.make(Material.BARRIER, tr(viewer, "gui.ending.results.none")));
        }
    }

    private void replay(Player player) {
        player.closeInventory();
        queueAgain(player, 0);
    }

    /**
     * La partie libere ses joueurs quelques secondes apres la fin : on attend
     * qu'elle soit terminee avant de relancer une file, sinon le nettoyage de
     * fin de partie renverrait le joueur au lobby en pleine recherche.
     */
    private void queueAgain(Player player, int attempt) {
        BwApi api = api();
        if (api == null || api.queues() == null || player == null || !player.isOnline()) {
            return;
        }
        boolean stillInGame = api.games() != null && api.games().byPlayer(player.getUniqueId()).isPresent();
        if (stillInGame) {
            if (attempt >= 12) {
                plugin.messages().send(player, "victory.requeue-later");
                return;
            }
            plugin.tasks().later(20, () -> queueAgain(player, attempt + 1));
            return;
        }
        GameModeType mode = summary.gameMode();
        GameSettings settings = GameSettings.defaults(mode);
        api.queues().join(player, mode, summary.gameVariant(), settings);
    }

    private int pages() {
        return Math.max(1, (int) Math.ceil(summary.players.size() / (double) PAGE_SIZE));
    }

    private String endReason(Player viewer, String reason) {
        if (reason == null) {
            return tr(viewer, "gui.ending.reason.elimination");
        }
        return switch (reason.toLowerCase()) {
            case "elimination" -> tr(viewer, "gui.ending.reason.elimination");
            case "sudden_death", "deathmatch" -> tr(viewer, "gui.ending.reason.sudden-death");
            case "timeout", "time" -> tr(viewer, "gui.ending.reason.timeout");
            case "stop", "admin" -> tr(viewer, "gui.ending.reason.admin");
            case "draw" -> tr(viewer, "gui.ending.reason.draw");
            default -> reason;
        };
    }

    private BwApi api() {
        try {
            return Services.ready() ? Services.api() : null;
        } catch (Exception exception) {
            return null;
        }
    }

    private PlayerProfile profile(UUID uuid) {
        BwApi api = api();
        if (api == null || api.profiles() == null) {
            return null;
        }
        try {
            return api.profiles().get(uuid);
        } catch (Exception exception) {
            return null;
        }
    }

    public String gameId() {
        return gameId;
    }

    public VictoryServiceImpl service() {
        return service;
    }
}
