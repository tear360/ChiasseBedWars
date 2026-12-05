package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Classements du lobby (victoires, kills, lits, classement).
 */
public final class LeaderboardMenu extends LobbyMenu {

    private static final String[] METRICS = {"wins", "kills", "bedsBroken", "rating"};
    private static final Material[] ICONS = {Material.GOLD_BLOCK, Material.IRON_SWORD, Material.RED_BED, Material.EMERALD};
    private static final String[] LABELS = {"Victoires", "Éliminations", "Lits détruits", "Classement"};

    private int metricIndex;

    public LeaderboardMenu(ChiasseBedWars plugin, int metricIndex) {
        super(plugin, "&8» &6Classements", 6);
        this.metricIndex = Math.max(0, Math.min(METRICS.length - 1, metricIndex));
    }

    @Override
    public void build(Player viewer) {
        drawFrame();
        BwApi api = Services.ready() ? Services.api() : null;
        for (int i = 0; i < METRICS.length; i++) {
            final int index = i;
            set(45 + i * 2, Items.make(ICONS[i], (i == metricIndex ? "&e&l" : "&7") + LABELS[i],
                    List.of(i == metricIndex ? "&aAffiché actuellement" : "&7Clique pour afficher")), player -> {
                metricIndex = index;
                refresh(player);
            });
        }
        if (api == null) {
            set(22, Items.make(Material.BARRIER, "&cStatistiques indisponibles"));
            addClose(53);
            return;
        }
        List<PlayerProfile> top = api.stats().leaderboard(METRICS[metricIndex], 10);
        if (top.isEmpty()) {
            set(22, Items.make(Material.COBWEB, "&7Aucune donnée",
                    List.of("&7Joue une partie pour apparaître ici.")));
        }
        int slot = 10;
        for (int i = 0; i < top.size() && slot < 44; i++) {
            PlayerProfile profile = top.get(i);
            int value = api.stats().value(profile, METRICS[metricIndex]);
            String name = (i == 0 ? "&6" : i == 1 ? "&f" : i == 2 ? "&c" : "&7") + "#" + (i + 1) + " &f" + profile.nameOrUnknown();
            set(slot, Items.head(profile.id(), name,
                    List.of("&7" + LABELS[metricIndex] + " : &e" + value,
                            "&7Niveau : &e" + profile.level,
                            "&7Division : " + profile.rated.tier().colored())));
            slot++;
            if (slot % 9 == 6) {
                slot += 3;
            }
        }
        set(49, Items.make(Material.PAPER, "&fTa position",
                List.of("&7Ta valeur : &e" + api.stats().value(
                        api.profiles().get(viewer.getUniqueId(), viewer.getName()), METRICS[metricIndex]))));
        addClose(53);
    }
}
