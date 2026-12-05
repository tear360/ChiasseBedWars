package fr.chiasse.bedwars.queue;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.MapService;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Vote de thème de map, rafraichi chaque seconde pour un resultat en direct.
 */
public final class MapVoteMenu extends Menu {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 21, 22};
    private static final Map<ThemeId, Material> ICONS = new LinkedHashMap<>();

    static {
        ICONS.put(ThemeId.MEDIEVAL, Material.STONE_BRICKS);
        ICONS.put(ThemeId.FUTURISTE, Material.SEA_LANTERN);
        ICONS.put(ThemeId.NATURE, Material.OAK_LOG);
        ICONS.put(ThemeId.VOLCANIQUE, Material.MAGMA_BLOCK);
        ICONS.put(ThemeId.CELESTE, Material.WHITE_WOOL);
        ICONS.put(ThemeId.INDUSTRIEL, Material.IRON_BLOCK);
        ICONS.put(ThemeId.DESERTIQUE, Material.SANDSTONE);
        ICONS.put(ThemeId.AQUATIQUE, Material.PRISMARINE);
        ICONS.put(ThemeId.SPATIAL, Material.PURPUR_BLOCK);
    }

    private BukkitTask refreshTask;

    public MapVoteMenu(ChiasseBedWars plugin) {
        super(plugin, "&8» &eVote de map", 4);
    }

    public void openLive(Player viewer) {
        open(viewer);
        refreshTask = plugin.tasks().timerSeconds(1, 1, () -> {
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

    private MapService maps() {
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            return api == null ? null : api.maps();
        } catch (Throwable throwable) {
            return null;
        }
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        MapService service = maps();
        Map<ThemeId, Integer> votes = service == null ? Map.of() : service.votes();
        Optional<ThemeId> winner = service == null ? Optional.empty() : service.winningTheme();
        int total = 0;
        for (int value : votes.values()) {
            total += value;
        }
        ThemeId[] themes = ThemeId.values();
        for (int index = 0; index < themes.length && index < SLOTS.length; index++) {
            ThemeId theme = themes[index];
            int count = votes.getOrDefault(theme, 0);
            double share = total <= 0 ? 0 : (double) count / total;
            List<String> lore = new ArrayList<>();
            lore.add("&7" + theme.description());
            lore.add("");
            lore.add("&7Votes : &f" + count + " &8(&f" + Math.round(share * 100) + "%&8)");
            lore.add("&7" + Text.bar(share, 14, "&a", "&8") + "&r");
            lore.add("");
            if (winner.isPresent() && winner.get() == theme) {
                lore.add("&6★ Thème en tête");
            }
            lore.add("&eClique pour voter");
            Material icon = ICONS.getOrDefault(theme, Material.GRASS_BLOCK);
            set(SLOTS[index], Items.make(icon, theme.colored(), lore), (player, click) -> {
                MapService mapService = maps();
                if (mapService == null) {
                    plugin.messages().send(player, "general.disabled");
                    return;
                }
                mapService.vote(player.getUniqueId(), theme);
                plugin.messages().send(player, "vote.registered", "theme", theme.colored());
                player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 0.7f, 1.5f);
                refresh(player);
            });
        }
        set(31, Items.make(Material.BOOK, "&fVotes : &e" + total + " &7joueur(s)",
                List.of("&7Le thème le plus voté est utilisé",
                        "&7pour la prochaine partie.",
                        winner.map(theme -> "&7En tête : " + theme.colored()).orElse("&7Aucun vote"))));
        set(27, Items.make(Material.ARROW, "&7Retour"),
                player -> new QueueMenu(plugin).openLive(player));
    }
}
