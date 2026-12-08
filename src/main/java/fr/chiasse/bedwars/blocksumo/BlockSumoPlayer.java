package fr.chiasse.bedwars.blocksumo;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Etat et inventaire d'un joueur pendant une partie BlockSumo.
 */
public final class BlockSumoPlayer {

    private final UUID uuid;
    private final String name;
    private final int island;
    private int lives;
    private boolean alive = true;
    private boolean spectator;

    private ItemStack[] inventory;
    private ItemStack[] armor;
    private GameMode gameMode;
    private Location returnLocation;
    private double health;
    private int food;
    private float exp;
    private int level;

    public BlockSumoPlayer(UUID uuid, String name, int island, int lives) {
        this.uuid = uuid;
        this.name = name;
        this.island = island;
        this.lives = lives;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public int island() {
        return island;
    }

    public int lives() {
        return lives;
    }

    public void lives(int lives) {
        this.lives = Math.max(0, lives);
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
