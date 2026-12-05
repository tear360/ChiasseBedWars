package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.model.TeamColor;
import org.bukkit.Location;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Equipe en jeu : membres, lit, ameliorations et generateurs.
 */
public final class GameTeam {

    private final TeamColor color;
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Map<String, Integer> upgrades = new ConcurrentHashMap<>();
    private Location spawn;
    private Location bed;
    private final Set<String> bedBlocks = new LinkedHashSet<>();
    private boolean bedAlive = true;
    private boolean eliminated;
    private int kills;

    GameTeam(TeamColor color, Location spawn) {
        this.color = color;
        this.spawn = spawn;
    }

    public TeamColor color() {
        return color;
    }

    public Set<UUID> members() {
        return members;
    }

    public void addMember(UUID uuid) {
        members.add(uuid);
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
    }

    public boolean isMember(UUID uuid) {
        return members.contains(uuid);
    }

    public int size() {
        return members.size();
    }

    public Location spawn() {
        return spawn;
    }

    public void spawn(Location spawn) {
        this.spawn = spawn;
    }

    public Location bed() {
        return bed;
    }

    public void bed(Location bed) {
        this.bed = bed;
    }

    public Set<String> bedBlocks() {
        return bedBlocks;
    }

    public boolean bedAlive() {
        return bedAlive;
    }

    public void bedAlive(boolean bedAlive) {
        this.bedAlive = bedAlive;
    }

    public boolean eliminated() {
        return eliminated;
    }

    public void eliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public int kills() {
        return kills;
    }

    public void addKill() {
        kills++;
    }

    public int upgrade(String key) {
        return upgrades.getOrDefault(key, 0);
    }

    public void upgrade(String key, int level) {
        upgrades.put(key, level);
    }

    public Map<String, Integer> upgrades() {
        return upgrades;
    }

    public String colored() {
        return color.colored();
    }
}
