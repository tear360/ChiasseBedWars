package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.ReplayMeta;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Menu de consultation des replays : dernières parties, victoires,
 * défaites et favoris.
 */
public final class ReplayMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final ReplayServiceImpl service;
    private String filter;
    private int page;
    private String pendingDelete;
    private long pendingDeleteAt;

    public ReplayMenu(ReplayServiceImpl service, ChiasseBedWars plugin, String filter, int page) {
        super(plugin, "&8Replays", 6);
        this.service = service;
        this.filter = filter == null ? "all" : filter;
        this.page = Math.max(0, page);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.replay.menu.title", "filter", label(viewer, filter));
    }

    public static String label(Player viewer, String filter) {
        String key = switch (filter == null ? "all" : filter.toLowerCase()) {
            case "wins" -> "gui.replay.filter.wins";
            case "losses" -> "gui.replay.filter.losses";
            case "favorites" -> "gui.replay.filter.favorites";
            default -> "gui.replay.filter.all";
        };
        ChiasseBedWars plugin = ChiasseBedWars.get();
        return plugin.messages().get(plugin.messages().languageOf(viewer), key);
    }

    @Override
    public void build(Player viewer) {
        UUID uuid = viewer.getUniqueId();
        List<ReplayMeta> all = service.listFor(uuid, filter, 0);
        int maxPage = Math.max(0, (all.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;

        for (int i = 0; i < PER_PAGE && start + i < all.size(); i++) {
            ReplayMeta meta = all.get(start + i);
            boolean favorite = service.isFavorite(uuid, meta.id);
            ItemStack item = Items.make(icon(meta), "&b" + mapName(viewer, meta), lore(viewer, meta, favorite));
            set(i, item, (player, click) -> handle(player, meta, click));
        }

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous"),
                tr(viewer, "gui.common.page", "page", page + 1, "pages", maxPage + 1)), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(48, Items.make(Material.HOPPER, tr(viewer, "gui.replay.button.filter.name"),
                trLore(viewer, "gui.replay.button.filter.lore", "filter", label(viewer, filter))), player -> {
            filter = nextFilter(filter);
            page = 0;
            new ReplayMenu(service, plugin, filter, 0).open(player);
        });
        set(49, Items.make(Material.COMPASS, tr(viewer, "gui.replay.button.refresh.name"),
                tr(viewer, "gui.replay.button.refresh.lore")), p -> refresh(p));
        set(50, Items.make(Material.BOOK, tr(viewer, "gui.replay.button.total.name"),
                trLore(viewer, "gui.replay.button.total.lore",
                        "count", all.size(), "size", totalSize() / 1024)));
        set(51, Items.make(Material.ARROW, tr(viewer, "gui.common.next"),
                tr(viewer, "gui.common.page", "page", page + 1, "pages", maxPage + 1)), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void handle(Player player, ReplayMeta meta, ClickType click) {
        if (click.isShiftClick() && click.isLeftClick()) {
            long now = System.currentTimeMillis();
            if (pendingDelete != null && pendingDelete.equals(meta.id) && now - pendingDeleteAt < 6000) {
                if (service.delete(player.getUniqueId(), meta.id)) {
                    plugin.messages().send(player, "replay.deleted");
                } else {
                    plugin.messages().send(player, "replay.delete-denied");
                }
                pendingDelete = null;
                refresh(player);
            } else {
                pendingDelete = meta.id;
                pendingDeleteAt = now;
                plugin.messages().send(player, "replay.delete-confirm");
            }
            return;
        }
        if (click.isRightClick()) {
            boolean favorite = !service.isFavorite(player.getUniqueId(), meta.id);
            service.setFavorite(player.getUniqueId(), meta.id, favorite);
            plugin.messages().send(player, favorite ? "replay.favorite-added" : "replay.favorite-removed");
            refresh(player);
            return;
        }
        if (meta.corrupted) {
            plugin.messages().send(player, "replay.corrupted");
            return;
        }
        player.closeInventory();
        service.play(player, meta.id);
    }

    private Material icon(ReplayMeta meta) {
        if (meta.corrupted) {
            return Material.BARRIER;
        }
        if (meta.wonByOwner) {
            return Material.FILLED_MAP;
        }
        return Material.MAP;
    }

    private String mapName(Player viewer, ReplayMeta meta) {
        String theme;
        try {
            theme = themeName(viewer, meta.theme);
        } catch (Exception exception) {
            theme = tr(viewer, "gui.replay.unknown-map");
        }
        return (meta.arena == null ? theme : meta.arena) + " &8- &7" + theme;
    }

    /** Nom du theme traduit s'il existe, sinon libelle d'origine. */
    private String themeName(Player viewer, String rawTheme) {
        if (rawTheme == null) {
            return tr(viewer, "gui.replay.unknown-map");
        }
        ThemeId theme;
        try {
            theme = ThemeId.parse(rawTheme);
        } catch (Exception exception) {
            return rawTheme;
        }
        String key = "gui.theme." + theme.key() + ".name";
        if (plugin.messages().hasTranslation(plugin.messages().languageOf(viewer), key)) {
            return plugin.messages().get(plugin.messages().languageOf(viewer), key);
        }
        return theme.display();
    }

    private List<String> lore(Player viewer, ReplayMeta meta, boolean favorite) {
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.replay.lore.date", "date", TimeUtil.date(meta.endedAt)));
        lore.add(tr(viewer, "gui.common.duration", "duration", TimeUtil.duration(meta.durationSeconds())));
        lore.add(tr(viewer, "gui.replay.lore.mode", "mode", modeName(viewer, meta.mode),
                "variant", meta.variant == null ? "NORMAL" : meta.variant));
        lore.add(tr(viewer, "gui.common.players", "count", meta.playerCount));
        if (!meta.playerNames.isEmpty()) {
            StringBuilder names = new StringBuilder();
            int limit = Math.min(6, meta.playerNames.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) {
                    names.append("&7, &f");
                }
                names.append(meta.playerNames.get(i));
            }
            if (meta.playerNames.size() > limit) {
                names.append("&7...");
            }
            lore.add(tr(viewer, "gui.replay.lore.participants", "names", names));
        }
        lore.add(meta.winnerTeam == null
                ? tr(viewer, "gui.replay.lore.winner-none")
                : tr(viewer, "gui.replay.lore.winner", "team", meta.winnerTeam));
        lore.add(tr(viewer, "gui.replay.lore.events", "count", meta.eventCount));
        lore.add(tr(viewer, "gui.replay.lore.size", "size", meta.sizeBytes / 1024));
        lore.add(favorite ? tr(viewer, "gui.replay.lore.favorite") : tr(viewer, "gui.replay.lore.not-favorite"));
        lore.add("");
        lore.add(tr(viewer, "gui.replay.lore.left-click"));
        lore.add(tr(viewer, favorite ? "gui.replay.lore.right-click-remove" : "gui.replay.lore.right-click-add"));
        lore.add(tr(viewer, "gui.replay.lore.shift-click"));
        return lore;
    }

    private String modeName(Player viewer, String mode) {
        try {
            GameModeType type = GameModeType.parse(mode);
            return tr(viewer, "gui.replay.mode." + type.key());
        } catch (Exception exception) {
            return mode == null ? "?" : mode;
        }
    }

    private long totalSize() {
        long total = 0;
        for (ReplayMeta meta : service.indexView().values()) {
            total += meta.sizeBytes;
        }
        return total;
    }

    private String nextFilter(String current) {
        return switch (current == null ? "all" : current.toLowerCase()) {
            case "all" -> "wins";
            case "wins" -> "losses";
            case "losses" -> "favorites";
            default -> "all";
        };
    }
}
