package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.RatedTier;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Classement paginé, par catégorie.
 */
public final class LeaderboardMenu extends Menu {

    private static final int PER_PAGE = 28;

    private final StatsServiceImpl stats;
    private String metric = "wins";
    private int page;

    public LeaderboardMenu(ChiasseBedWars plugin, StatsServiceImpl stats) {
        super(plugin, "&8» &6Classements", 6);
        this.stats = stats;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.stats.leaderboard.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
        List<String> categories = stats.metrics();
        int slot = 0;
        for (String category : categories) {
            if (slot >= 9) {
                break;
            }
            String label = tr(viewer, "gui.stats.metric." + category);
            ItemStack icon = Items.make(iconFor(category),
                    (category.equals(metric) ? "&a&l" : "&7") + label,
                    tr(viewer, "gui.stats.leaderboard.category-lore", "metric", label.toLowerCase()),
                    category.equals(metric) ? tr(viewer, "gui.stats.leaderboard.selected")
                            : tr(viewer, "gui.stats.leaderboard.click"));
            final String key = category;
            set(slot++, icon, player -> {
                metric = key;
                page = 0;
                refresh(player);
            });
        }

        List<PlayerProfile> board = stats.leaderboard(metric, 100);
        int startIndex = page * PER_PAGE;
        int endIndex = Math.min(board.size(), startIndex + PER_PAGE);
        int slotIndex = 9;
        for (int i = startIndex; i < endIndex; i++) {
            PlayerProfile profile = board.get(i);
            int rank = i + 1;
            String rankColor = rank == 1 ? "&6" : rank == 2 ? "&7" : rank == 3 ? "&c" : "&f";
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.stats.leaderboard.metric",
                    "metric", tr(viewer, "gui.stats.metric." + metric),
                    "value", stats.formattedValue(profile, metric)));
            lore.add(tr(viewer, "gui.stats.leaderboard.level",
                    "level", profile.level,
                    "division", RatedTier.of(profile.rated.rating).colored()));
            lore.add(tr(viewer, "gui.stats.leaderboard.record",
                    "wins", profile.stats.wins, "kills", profile.stats.kills));
            ItemStack head = Items.head(parse(profile.uuid), rankColor + "#" + rank + " &f" + profile.nameOrUnknown(), lore);
            set(slotIndex++, head);
        }
        if (board.isEmpty()) {
            set(22, Items.make(Material.GRAY_DYE, tr(viewer, "gui.stats.leaderboard.empty")));
        }

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.previous")), player -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(49, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
        set(53, Items.make(Material.ARROW, tr(viewer, "gui.common.next")), player -> {
            if ((page + 1) * PER_PAGE < board.size()) {
                page++;
                refresh(player);
            }
        });
    }

    private Material iconFor(String metric) {
        return switch (metric) {
            case "kills" -> Material.IRON_SWORD;
            case "beds" -> Material.RED_BED;
            case "rating" -> Material.DIAMOND;
            case "level" -> Material.EXPERIENCE_BOTTLE;
            case "finalkills" -> Material.DIAMOND_SWORD;
            case "streak" -> Material.BLAZE_POWDER;
            default -> Material.GOLDEN_APPLE;
        };
    }

    private UUID parse(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }
}
