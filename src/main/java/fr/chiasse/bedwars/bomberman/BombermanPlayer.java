package fr.chiasse.bedwars.bomberman;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Etat et inventaire d'un joueur pendant une partie Bomberman.
 */
public final class BombermanPlayer {

    private final UUID uuid;
    private final String name;
    private BombermanTeam team;
    private int cell;
    private boolean alive = true;
    private boolean spectator;
    private int kills;
    private int deaths;
    private int bombsPlaced;
    private int bonusesCollected;

    private ItemStack[] inventory;
    private ItemStack[] armor;
    private GameMode gameMode;
    private Location returnLocation;
    private double health;
    private int food;
    private float exp;
    private int level;

    public BombermanPlayer(UUID uuid, String name, BombermanTeam team, int cell) {
        this.uuid = uuid;
        this.name = name;
        this.team = team;
        this.cell = cell;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public BombermanTeam team() {
        return team;
    }

    public void team(BombermanTeam team) {
        this.team = team;
    }

    public int cell() {
        return cell;
    }

    public void cell(int cell) {
        this.cell = cell;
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

    public int bombsPlaced() {
        return bombsPlaced;
    }

    public void addBomb() {
        bombsPlaced++;
    }

    public int bonusesCollected() {
        return bonusesCollected;
    }

    public void addBonus() {
        bonusesCollected++;
    }

    public void saveInventory(Player player) {
        if (player == null) {
            return;
        }
        inventory = player.getInventory().getContents().clone();
        armor = player.getInventory().getArmorContents().clone();
        gameMode = player.getGameMode();
        returnLocation = player.getLocation().clone();
        health = player.getHealth();
        food = player.getFoodLevel();
        exp = player.getExp();
        level = player.getLevel();
    }

    public void restore(Player player) {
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
        if (returnLocation != null && returnLocation.getWorld() != null) {
            player.teleport(returnLocation);
        }
        player.setHealth(Math.max(1.0, Math.min(player.getMaxHealth(), health)));
        player.setFoodLevel(food);
        player.setExp(exp);
        player.setLevel(level);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.setInvulnerable(false);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
    }
}
