package fr.chiasse.bedwars.bugs;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.BugReport;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Liste paginee des rapports de bugs avec filtres de statut.
 */
public final class BugListMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final BugServiceImpl service;
    private BugReport.Status filter;
    private int page;

    public BugListMenu(BugServiceImpl service, ChiasseBedWars plugin, BugReport.Status filter, int page) {
        super(plugin, "&8Bugs", 6);
        this.service = service;
        this.filter = filter;
        this.page = Math.max(0, page);
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.bugs.list.title", "filter", label(viewer, filter));
    }

    private String label(Player viewer, BugReport.Status filter) {
        if (filter == null) {
            return tr(viewer, "gui.bugs.filter.all");
        }
        return statusName(viewer, filter);
    }

    static String statusName(Player viewer, BugReport.Status status) {
        if (status == null) {
            ChiasseBedWars plugin = ChiasseBedWars.get();
            return plugin.messages().get(plugin.messages().languageOf(viewer), "gui.bugs.filter.all");
        }
        ChiasseBedWars plugin = ChiasseBedWars.get();
        return plugin.messages().get(plugin.messages().languageOf(viewer),
                "gui.bugs.status." + status.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public void build(Player viewer) {
        List<BugReport> all = service.list(filter);
        int maxPage = Math.max(0, (all.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;

        for (int i = 0; i < PER_PAGE && start + i < all.size(); i++) {
            BugReport report = all.get(start + i);
            set(i, item(viewer, report), (player, click) ->
                    new BugDetailMenu(service, plugin, report.id, filter, page).open(player));
        }
        if (all.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    tr(viewer, "gui.bugs.empty.name"), tr(viewer, "gui.bugs.empty.lore")));
        }

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous"),
                tr(viewer, "gui.common.page", "page", page + 1, "pages", maxPage + 1)), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.next")), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });

        setFilter(viewer, 46, BugReport.Status.OPEN, Material.YELLOW_DYE);
        setFilter(viewer, 47, BugReport.Status.ACCEPTED, Material.LIME_DYE);
        setFilter(viewer, 48, BugReport.Status.REJECTED, Material.RED_DYE);
        setFilter(viewer, 51, BugReport.Status.RESOLVED, Material.LIGHT_BLUE_DYE);
        setFilter(viewer, 50, null, Material.PAPER);

        set(52, Items.make(Material.WRITABLE_BOOK, tr(viewer, "gui.bugs.file.name"),
                        trLore(viewer, "gui.bugs.file.lore")),
                (player, click) -> {
                    player.closeInventory();
                    service.sendAcceptedFileLink(player);
                });

        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")),
                (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void setFilter(Player viewer, int slot, BugReport.Status status, Material material) {
        set(slot, filterButton(viewer, status, material), (player, click) ->
                new BugListMenu(service, plugin, status, 0).open(player));
    }

    private ItemStack filterButton(Player viewer, BugReport.Status status, Material material) {
        boolean active = filter == status;
        String label = label(viewer, status);
        String name = (active ? "&a> " : "&7") + label + " &8(" + service.count(status) + ")";
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.bugs.filter.entry", "filter", Text.strip(label).toLowerCase()));
        if (active) {
            lore.add(tr(viewer, "gui.bugs.filter.active"));
        }
        ItemStack item = Items.make(material, name, lore);
        return active ? Items.glow(item) : item;
    }

    private ItemStack item(Player viewer, BugReport report) {
        Material material = switch (report.statusEnum()) {
            case ACCEPTED -> Material.LIME_DYE;
            case RESOLVED -> Material.LIGHT_BLUE_DYE;
            case REJECTED -> Material.RED_DYE;
            default -> Material.PAPER;
        };
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.bugs.entry.author",
                "author", report.authorName, "date", TimeUtil.date(report.createdAt)));
        lore.add(tr(viewer, "gui.bugs.entry.status", "status", statusName(viewer, report.statusEnum())));
        lore.add("");
        lore.addAll(preview(report.message, 4));
        if (report.handledBy != null && !report.handledBy.isBlank()) {
            lore.add("");
            lore.add(tr(viewer, "gui.bugs.entry.handled", "name", report.handledBy));
        }
        lore.add("");
        lore.add(tr(viewer, "gui.bugs.entry.open"));
        return Items.make(material, "&f#" + report.id + " &8- &7" + truncate(report.message, 32), lore);
    }

    private static List<String> preview(String message, int maxLines) {
        List<String> lines = new ArrayList<>();
        if (message == null) {
            return lines;
        }
        String[] split = message.split("\n");
        for (int i = 0; i < split.length && i < maxLines; i++) {
            lines.add("&7" + truncate(split[i], 48));
        }
        if (split.length > maxLines) {
            lines.add("&8...");
        }
        return lines;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        String plain = Text.strip(value);
        return plain.length() <= max ? plain : plain.substring(0, max - 1) + "…";
    }
}
