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

/**
 * Liste paginee des rapports de bugs avec filtres de statut.
 */
public final class BugListMenu extends Menu {

    private static final int PER_PAGE = 45;

    private final BugServiceImpl service;
    private BugReport.Status filter;
    private int page;

    public BugListMenu(BugServiceImpl service, ChiasseBedWars plugin, BugReport.Status filter, int page) {
        super(plugin, "&8Bugs &7- &f" + label(filter), 6);
        this.service = service;
        this.filter = filter;
        this.page = Math.max(0, page);
    }

    private static String label(BugReport.Status filter) {
        return filter == null ? "Tous" : filter.display();
    }

    @Override
    public void build(Player viewer) {
        List<BugReport> all = service.list(filter);
        int maxPage = Math.max(0, (all.size() - 1) / PER_PAGE);
        page = Math.min(page, maxPage);
        int start = page * PER_PAGE;

        for (int i = 0; i < PER_PAGE && start + i < all.size(); i++) {
            BugReport report = all.get(start + i);
            set(i, item(report), (player, click) ->
                    new BugDetailMenu(service, plugin, report.id, filter, page).open(player));
        }
        if (all.isEmpty()) {
            set(22, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Aucun rapport",
                    "&7Les joueurs peuvent en creer avec &f/bugreport <bug>&7."));
        }

        set(45, Items.make(Material.ARROW, "&ePage precedente",
                "&7Page &f" + (page + 1) + "&7/&f" + (maxPage + 1)), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.ARROW, "&ePage suivante"), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });

        setFilter(46, BugReport.Status.OPEN, Material.YELLOW_DYE);
        setFilter(47, BugReport.Status.ACCEPTED, Material.LIME_DYE);
        setFilter(48, BugReport.Status.REJECTED, Material.RED_DYE);
        setFilter(50, null, Material.PAPER);

        set(51, Items.make(Material.WRITABLE_BOOK, "&6Fichier des bugs acceptes",
                        "&7Ouvre le fichier texte genere",
                        "&7avec les bugs acceptes.",
                        "",
                        "&eClique pour recevoir le lien"),
                (player, click) -> {
                    player.closeInventory();
                    service.sendAcceptedFileLink(player);
                });

        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private void setFilter(int slot, BugReport.Status status, Material material) {
        set(slot, filterButton(status, material), (player, click) ->
                new BugListMenu(service, plugin, status, 0).open(player));
    }

    private ItemStack filterButton(BugReport.Status status, Material material) {
        boolean active = filter == status;
        String name = (active ? "&a> " : "&7") + label(status) + " &8(" + service.count(status) + ")";
        List<String> lore = new ArrayList<>();
        lore.add("&7Afficher les rapports : &f" + label(status).toLowerCase());
        if (active) {
            lore.add("&aFiltre actif");
        }
        ItemStack item = Items.make(material, name, lore);
        return active ? Items.glow(item) : item;
    }

    private ItemStack item(BugReport report) {
        Material material = switch (report.statusEnum()) {
            case ACCEPTED -> Material.LIME_DYE;
            case REJECTED -> Material.RED_DYE;
            default -> Material.PAPER;
        };
        List<String> lore = new ArrayList<>();
        lore.add("&7Par &f" + report.authorName + " &7- &f" + TimeUtil.date(report.createdAt));
        lore.add("&7Statut : " + report.statusEnum().colored());
        lore.add("");
        lore.addAll(preview(report.message, 4));
        if (report.handledBy != null && !report.handledBy.isBlank()) {
            lore.add("");
            lore.add("&7Traite par &f" + report.handledBy);
        }
        lore.add("");
        lore.add("&eClique pour ouvrir le rapport");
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
