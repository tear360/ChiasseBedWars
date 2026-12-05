package fr.chiasse.bedwars.sheepwars.game;

import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Scoreboard et TabList d'une partie SheepWars. Chaque joueur recoit son
 * propre tableau : il ne voit jamais une autre partie.
 */
final class SwScoreboard {

    private final SwSession session;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private final Map<UUID, List<String>> rendered = new HashMap<>();

    SwScoreboard(SwSession session) {
        this.session = session;
    }

    void apply(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("chiasse_sw", Criteria.DUMMY,
                Text.strip("&b&lSHEEPWARS"));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        for (SwTeam team : session.teams().values()) {
            Team sidebar = board.registerNewTeam("sw_" + team.color().name().toLowerCase());
            sidebar.setPrefix(Text.strip(team.colored()));
            sidebar.setColor(team.color().chatColor());
        }
        player.setScoreboard(board);
        boards.put(player.getUniqueId(), board);
        rendered.remove(player.getUniqueId());
        update(player);
    }

    void update(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null) {
            if (!session.config().scoreboardEnabled()) {
                return;
            }
            apply(player);
            return;
        }
        Objective objective = board.getObjective("chiasse_sw");
        if (objective == null) {
            apply(player);
            return;
        }
        List<String> lines = lines(player);
        for (String old : rendered.getOrDefault(player.getUniqueId(), List.of())) {
            try {
                board.resetScores(old);
            } catch (IllegalArgumentException ignored) {
                // entree deja retiree
            }
        }
        List<String> used = new ArrayList<>();
        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String entry = shorten(lines.get(i) + "§" + Integer.toHexString((i + 1) % 16));
            objective.getScore(entry).setScore(score--);
            used.add(entry);
        }
        rendered.put(player.getUniqueId(), used);
    }

    private String shorten(String entry) {
        return entry.length() > 64 ? entry.substring(0, 64) : entry;
    }

    private List<String> lines(Player player) {
        List<String> lines = new ArrayList<>();
        SwPlayer self = session.player(player.getUniqueId());
        lines.add("&7&m------------------");
        lines.add("&fMap &8: &b" + session.arena().name);
        lines.add("&fMode &8: &b" + session.variant().display() + " &8(" + session.teamSize() + "v" + session.teamSize() + ")");
        lines.add("&fTemps &8: &b" + session.clock());
        lines.add("&7 ");
        if (self != null && self.team() != null) {
            lines.add("&fEquipe &8: " + self.team().colored());
        }
        int alive = 0;
        for (SwTeam team : session.teams().values()) {
            if (team.eliminated()) {
                continue;
            }
            alive++;
            if (alive > 4) {
                continue;
            }
            lines.add(" " + team.colored() + " &7" + session.aliveIn(team) + "/" + team.size());
        }
        lines.add("&7 ");
        lines.add("&fMoutons &8: &b" + (self == null ? 0 : self.sheepLaunched()));
        lines.add("&fProchain lot &8: &b" + session.nextDistributionIn() + "s");
        if (session.magicWoolCount() > 0) {
            lines.add("&fLaines &8: &b" + session.magicWoolCount());
        }
        lines.add("&7&m------------------");
        return lines;
    }

    void applyTab(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        SwPlayer self = session.player(player.getUniqueId());
        if (self != null && self.team() != null) {
            player.playerListName(Text.c(self.team().colorCode() + player.getName()));
        }
        String header = "&b&lCHIASSE &f&lSHEEPWARS\n&7" + session.arena().name
                + " &8| &7" + session.state().name();
        String footer = "&7Vivants &8: &f" + session.alivePlayers()
                + " &8| &7Equipes &8: &f" + session.aliveTeams();
        player.sendPlayerListHeaderAndFooter(Text.c(header), Text.c(footer));
    }

    void clear(Player player) {
        if (player == null) {
            return;
        }
        boards.remove(player.getUniqueId());
        rendered.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        player.playerListName(Text.c("&f" + player.getName()));
        player.sendPlayerListHeaderAndFooter(Text.c(""), Text.c(""));
    }

    void clearAll() {
        for (UUID uuid : new ArrayList<>(boards.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                clear(player);
            }
        }
        boards.clear();
        rendered.clear();
    }
}
