package fr.chiasse.bedwars.sheepwars.game;

import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Etat d'un joueur dans une partie SheepWars.
 */
public final class SwPlayer {

    private final UUID uuid;
    private final String name;
    private TeamColor team;
    private boolean alive = true;
    private boolean spectator;
    private boolean disconnected;

    private int kills;
    private int deaths;
    private int sheepLaunched;
    private int sheepHit;
    private int sheepKills;
    private int bonus;
    private int magicWools;
    private int neutralCaptured;

    private long joinedAt = System.currentTimeMillis();
    private long lastLaunchAt;
    private String lastSheep;

    private ItemStack[] inventory;
    private ItemStack[] armor;
    private GameMode gameMode;
    private double health = 20.0;
    private int food = 20;
    private float exp;
    private int level;
    private SerializableLocation returnLocation;

    public SwPlayer(UUID uuid, String name, TeamColor team) {
        this.uuid = uuid;
        this.name = name;
        this.team = team;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public TeamColor team() {
        return team;
    }

    public void team(TeamColor team) {
        this.team = team;
    }

    public boolean alive() {
        return alive;
    }

    public void alive(boolean alive) {
        this.alive = alive;
    }

    public boolean spectator() {
        return spectator;
    }

    public void spectator(boolean spectator) {
        this.spectator = spectator;
    }

    public boolean disconnected() {
        return disconnected;
    }

    public void disconnected(boolean disconnected) {
        this.disconnected = disconnected;
    }

    public int kills() {
        return kills;
    }

    public void addKill() {
        kills++;
    }

    public int deaths() {
        return deaths;
    }

    public void addDeath() {
        deaths++;
    }

    public int sheepLaunched() {
        return sheepLaunched;
    }

    public int sheepHit() {
        return sheepHit;
    }

    public void recordLaunch(String sheepId) {
        sheepLaunched++;
        lastSheep = sheepId;
        lastLaunchAt = System.currentTimeMillis();
    }

    public void recordHit() {
        sheepHit++;
    }

    public void recordSheepKill() {
        sheepKills++;
    }

    public int sheepKills() {
        return sheepKills;
    }

    public int bonus() {
        return bonus;
    }

    public void addBonus() {
        bonus++;
    }

    public int magicWools() {
        return magicWools;
    }

    public void addMagicWool() {
        magicWools++;
    }

    public int neutralCaptured() {
        return neutralCaptured;
    }

    public void addNeutral() {
        neutralCaptured++;
    }

    public long lastLaunchAt() {
        return lastLaunchAt;
    }

    public String lastSheep() {
        return lastSheep;
    }

    public long playtimeSeconds() {
        return Math.max(0, (System.currentTimeMillis() - joinedAt) / 1000L);
    }

    public void saveInventory(org.bukkit.entity.Player player) {
        if (player == null) {
            return;
        }
        inventory = player.getInventory().getContents().clone();
        armor = player.getInventory().getArmorContents().clone();
        gameMode = player.getGameMode();
        health = player.getHealth();
        food = player.getFoodLevel();
        exp = player.getExp();
        level = player.getLevel();
        returnLocation = SerializableLocation.of(player.getLocation());
    }

    public void restore(org.bukkit.entity.Player player) {
        if (player == null) {
            return;
        }
        if (inventory != null) {
            player.getInventory().setContents(inventory);
        }
        if (armor != null) {
            player.getInventory().setArmorContents(armor);
        }
        if (gameMode != null) {
            player.setGameMode(gameMode);
        }
        if (returnLocation != null) {
            Location location = returnLocation.toLocation();
            if (location != null) {
                player.teleport(location);
            }
        }
        player.setHealth(Math.min(20.0, Math.max(1.0, health)));
        player.setFoodLevel(food);
        player.setExp(exp);
        player.setLevel(level);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
    }

    public void resetCombat() {
        alive = true;
        spectator = false;
        kills = 0;
        deaths = 0;
        sheepLaunched = 0;
        sheepHit = 0;
        sheepKills = 0;
        bonus = 0;
        magicWools = 0;
        neutralCaptured = 0;
        joinedAt = System.currentTimeMillis();
    }

    public SerializableLocation returnLocation() {
        return returnLocation;
    }
}
