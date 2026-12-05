package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Scoreboard lateral du lobby, rafraichi une fois par seconde.
 */
public final class LobbySidebar {

    private static final String OBJECTIVE = "chiasse_lobby";

    private final ChiasseBedWars plugin;

    public LobbySidebar(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void apply(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective(OBJECTIVE, Criteria.DUMMY, Text.c("&c&lCHIASSE &f&lBEDWARS"));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        List<String> lines = new ArrayList<>();
        lines.add("&7&m---------------------");
        lines.add("&fNiveau &8» &e{level}");
        lines.add("&fPièces &8» &6{coins}");
        lines.add("&fVictoires &8» &a{wins}");
        lines.add("&fKills &8» &c{kills}");
        lines.add("");
        lines.add("&fEn ligne &8» &a{online}");
        lines.add("&fEn attente &8» &e{queue}");
        lines.add("&fParties &8» &c{games}");
        lines.add("&7&m---------------------");
        lines.add("&eplay.chiasse.fr");

        for (int i = 0; i < lines.size(); i++) {
            String entry = uniqueEntry(i);
            Team team = board.registerNewTeam("line_" + i);
            team.addEntry(entry);
            objective.getScore(entry).setScore(lines.size() - i);
        }
        player.setScoreboard(board);
        update(player);
    }

    public void update(Player player) {
        Scoreboard board = player.getScoreboard();
        Objective objective = board.getObjective(OBJECTIVE);
        if (objective == null) {
            return;
        }
        BwApi api = Services.ready() ? Services.api() : null;
        PlayerProfile profile = api != null ? api.profiles().get(player.getUniqueId(), player.getName()) : null;

        int level = profile == null ? 1 : profile.level;
        long coins = profile == null ? 0 : profile.coins;
        int wins = profile == null ? 0 : profile.stats.wins;
        int kills = profile == null ? 0 : profile.stats.kills;
        int online = Bukkit.getOnlinePlayers().size();
        int queue = api == null || api.queues() == null ? 0 : api.queues().totalWaiting();
        int games = api == null || api.games() == null ? 0 : api.games().count();

        setLine(board, 0, "&7&m---------------------");
        setLine(board, 1, "&fNiveau &8» &e" + level);
        setLine(board, 2, "&fPièces &8» &6" + coins);
        setLine(board, 3, "&fVictoires &8» &a" + wins);
        setLine(board, 4, "&fKills &8» &c" + kills);
        setLine(board, 5, "");
        setLine(board, 6, "&fEn ligne &8» &a" + online);
        setLine(board, 7, "&fEn attente &8» &e" + queue);
        setLine(board, 8, "&fParties &8» &c" + games);
        setLine(board, 9, "&7&m---------------------");
        setLine(board, 10, "&eplay.chiasse.fr");
    }

    private void setLine(Scoreboard board, int index, String text) {
        Team team = board.getTeam("line_" + index);
        if (team != null) {
            team.prefix(Text.c(text));
        }
    }

    private String uniqueEntry(int index) {
        return "§" + Integer.toHexString(index % 16) + "§r";
    }

    public void clear(Player player) {
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    public void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getScoreboard().getObjective(OBJECTIVE) != null) {
                update(player);
            }
        }
    }
}
