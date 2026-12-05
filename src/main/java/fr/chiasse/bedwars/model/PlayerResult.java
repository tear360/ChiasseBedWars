package fr.chiasse.bedwars.model;

import java.util.UUID;

/**
 * Résultat individuel d'une partie, utilisé par les stats, les replays et l'écran de fin.
 */
public class PlayerResult {

    public UUID uuid;
    public String name;
    public String team;
    public boolean winner;
    public boolean participated = true;
    public int kills;
    public int deaths;
    public int finalKills;
    public int bedsBroken;
    public int resources;
    public int damageDealt;
    public int blocksPlaced;
    public long playtimeSeconds;
    public long xpEarned;
    public long coinsEarned;
    public int placement = 1;

    public PlayerResult() {
    }

    public PlayerResult(UUID uuid, String name, String team) {
        this.uuid = uuid;
        this.name = name;
        this.team = team;
    }

    public String teamColored() {
        TeamColor color = TeamColor.parse(team);
        return color.colored();
    }

    public double kd() {
        return deaths <= 0 ? kills : (double) kills / deaths;
    }

    public int score() {
        return kills * 2 + finalKills * 5 + bedsBroken * 4 + resources / 4 + (winner ? 10 : 0);
    }
}
