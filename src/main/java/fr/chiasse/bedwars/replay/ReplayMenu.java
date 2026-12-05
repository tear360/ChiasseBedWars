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
        super(plugin, "&8Replays &7- &f" + label(filter), 6);
        this.service = service;
        this.filter = filter == null ? "all" : filter;
        this.page = Math.max(0, page);
    }

    public static String label(String filter) {
        return switch (filter == null ? "all" : filter.toLowerCase()) {
            case "wins" -> "Mes victoires";
            case "losses" -> "Mes défaites";
            case "favorites" -> "Favoris";
            default -> "Mes dernières parties";
        };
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
            ItemStack item = Items.make(icon(meta), "&b" + mapName(meta), lore(meta, favorite));
            set(i, item, (player, click) -> handle(player, meta, click));
        }

        set(45, Items.make(Material.ARROW, "&ePage précédente",
                "&7Page &f" + (page + 1) + "&7/&f" + (maxPage + 1)), (player, click) -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(48, Items.make(Material.HOPPER, "&dFiltre",
                "&7Actuel : &f" + label(filter),
                "&7Clique pour changer de filtre"), player -> {
            filter = nextFilter(filter);
            page = 0;
            new ReplayMenu(service, plugin, filter, 0).open(player);
        });
        set(49, Items.make(Material.COMPASS, "&bRafraîchir",
                "&7Recharge la liste des replays"), p -> refresh(p));
        set(50, Items.make(Material.BOOK, "&fTotal",
                "&7Replays affichés : &f" + all.size(),
                "&7Taille du stockage : &f" + (totalSize() / 1024) + " Ko"));
        set(51, Items.make(Material.ARROW, "&ePage suivante",
                "&7Page &f" + (page + 1) + "&7/&f" + (maxPage + 1)), (player, click) -> {
            if (page < maxPage) {
                page++;
                refresh(player);
            }
        });
        set(53, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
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

    private String mapName(ReplayMeta meta) {
        String theme;
        try {
            theme = ThemeId.parse(meta.theme).display();
        } catch (Exception exception) {
            theme = meta.theme == null ? "Map inconnue" : meta.theme;
        }
        return (meta.arena == null ? theme : meta.arena) + " &8- &7" + theme;
    }

    private List<String> lore(ReplayMeta meta, boolean favorite) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Date : &f" + TimeUtil.date(meta.endedAt));
        lore.add("&7Durée : &f" + TimeUtil.duration(meta.durationSeconds()));
        lore.add("&7Mode : &f" + modeName(meta.mode) + " &8(" + (meta.variant == null ? "NORMAL" : meta.variant) + ")");
        lore.add("&7Joueurs : &f" + meta.playerCount);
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
            lore.add("&7Participants : &f" + names);
        }
        lore.add("&7Équipe gagnante : &f" + (meta.winnerTeam == null ? "aucune" : meta.winnerTeam));
        lore.add("&7Évènements : &f" + meta.eventCount);
        lore.add("&7Poids : &f" + (meta.sizeBytes / 1024) + " Ko");
        lore.add(favorite ? "&d★ Favori" : "&7☆ Non favori");
        lore.add("");
        lore.add("&eClic gauche &7: visionner");
        lore.add("&eClic droit &7: " + (favorite ? "retirer des favoris" : "ajouter aux favoris"));
        lore.add("&cMaj + clic gauche &7: supprimer");
        return lore;
    }

    private String modeName(String mode) {
        try {
            return GameModeType.parse(mode).display();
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
