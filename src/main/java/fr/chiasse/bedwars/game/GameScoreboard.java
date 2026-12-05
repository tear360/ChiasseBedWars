package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tableau de bord lateral et TabList de chaque joueur.
 */
public final class GameScoreboard {

    private final Game game;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private final Map<UUID, List<String>> rendered = new HashMap<>();

    GameScoreboard(Game game) {
        this.game = game;
    }

    public void apply(Player player) {
        if (player == null) {
            return;
        }
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("chiassebw", Criteria.DUMMY,
                Text.c("&e&lCHIASSE &c&lBEDWARS"));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(board);
        boards.put(player.getUniqueId(), board);
        rendered.remove(player.getUniqueId());
        update(player);
    }

    public void update(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        boolean enabled = game.plugin().config().module("scoreboard")
                && game.plugin().profiles().get(player.getUniqueId()).settings.scoreboardEnabled;
        if (!enabled) {
            if (player.getScoreboard() != Bukkit.getScoreboardManager().getMainScoreboard()) {
                player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
            return;
        }
        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null) {
            apply(player);
            return;
        }
        Objective objective = board.getObjective("chiassebw");
        if (objective == null) {
            apply(player);
            return;
        }
        List<String> lines = lines(player);
        for (String old : rendered.getOrDefault(player.getUniqueId(), List.of())) {
            try {
                board.resetScores(old);
            } catch (Exception ignored) {
                // entree deja retiree
            }
        }
        List<String> used = new ArrayList<>();
        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String suffix = "§" + Integer.toHexString((i + 1) % 16);
            String entry = shorten(lines.get(i) + suffix);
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
        GamePlayer gp = game.player(player.getUniqueId());
        lines.add("&7&m----------------");
        lines.add("&fMap: &e" + game.mapName());
        lines.add("&fTemps: &a" + game.clock());
        String event = game.events().line();
        long next = game.events().nextEventIn();
        if (event != null) {
            lines.add("&f" + event);
        } else if (next >= 0) {
            lines.add("&fÉvénement: &a" + next + "s");
        } else {
            lines.add("&fÉvénement: &7désactivé");
        }
        lines.add("&7 ");
        if (gp != null && gp.team() != null) {
            GameTeam team = game.team(gp.team());
            lines.add("&fÉquipe: " + gp.team().colored());
            if (team != null) {
                lines.add("&fLit: " + (team.bedAlive() ? "&a✔" : "&c✘"));
            }
            lines.add("&fKills: &a" + gp.kills() + " &7| &fFin.: &a" + gp.finalKills());
        }
        lines.add("&fÉquipes:");
        int alive = 0;
        int shown = 0;
        for (GameTeam team : game.teams().values()) {
            if (!game.teamAlive(team)) {
                continue;
            }
            alive++;
            if (shown >= 4) {
                continue;
            }
            String state = team.bedAlive() ? "&a✔" : "&c✘";
            lines.add(" " + team.color().tag() + " &7" + team.size() + " &8- " + state);
            shown++;
        }
        if (alive > shown) {
            lines.add("&7+ " + (alive - shown) + " autre(s)");
        }
        lines.add("&7&m----------------");
        return lines;
    }

    public void updateAll() {
        for (UUID uuid : new ArrayList<>(boards.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                update(player);
                updateTab(player);
            } else {
                boards.remove(uuid);
                rendered.remove(uuid);
            }
        }
    }

    public void updateTab(Player player) {
        if (player == null) {
            return;
        }
        if (!game.plugin().config().module("tablist")) {
            return;
        }
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp != null && gp.team() != null) {
            player.playerListName(Text.c(gp.team().colorCode() + player.getName()));
        }
        String header = "&e&lCHIASSE &c&lBEDWARS\n&7" + game.mapName() + " &8| &7" + game.state().colored();
        String footer = "&7Joueurs: &f" + game.playerCount() + " &8| &7Équipes: &f" + game.aliveTeams();
        player.sendPlayerListHeaderAndFooter(Text.c(header), Text.c(footer));
    }

    public void clear(Player player) {
        if (player == null) {
            return;
        }
        boards.remove(player.getUniqueId());
        rendered.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        player.playerListName(Text.c("&f" + player.getName()));
        player.sendPlayerListHeaderAndFooter(Text.c(""), Text.c(""));
    }

    public void clearAll() {
        for (UUID uuid : new ArrayList<>(boards.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                clear(player);
            }
        }
        boards.clear();
        rendered.clear();
    }

    public Scoreboard board(Player player) {
        return boards.get(player.getUniqueId());
    }
}
