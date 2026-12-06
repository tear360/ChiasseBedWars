package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * Choix de l'equipe depuis une cellule du lobby.
 */
public final class BombermanTeamMenu extends Menu {

    private final BombermanSession session;

    public BombermanTeamMenu(BombermanSession session) {
        super(session.plugin(), "&8Choisir mon equipe", 3);
        this.session = session;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.bomberman.team.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
        int[] slots = {10, 12, 14, 16};
        BombermanTeam[] teams = BombermanTeam.values();
        for (int i = 0; i < teams.length; i++) {
            BombermanTeam team = teams[i];
            int count = session.teamCount(team);
            set(slots[i], Items.make(team.concrete(),
                    "&l" + tr(viewer, "bmb.team." + team.name().toLowerCase(Locale.ROOT)),
                    List.of(tr(viewer, "gui.bomberman.team.players", "count", count),
                            " ",
                            count >= 2
                                    ? tr(viewer, "gui.bomberman.team.full")
                                    : tr(viewer, "gui.bomberman.team.click"))),
                    player -> {
                        if (session.chooseTeam(player, team)) {
                            player.closeInventory();
                        } else {
                            refresh(player);
                        }
                    });
        }
        set(22, Items.make(Material.ARROW, tr(viewer, "gui.common.close")),
                player -> player.closeInventory());
    }
}
