package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Etat d'un joueur dans une partie : equipe, vie, statistiques et sauvegarde
 * de reconnexion.
 */
public final class GamePlayer {

    private final UUID uuid;
    private String name;
    private TeamColor team;
    private boolean alive = true;
    private boolean spectator;
    private boolean eliminated;
    private long respawnAt;
    private long joinedAt = System.currentTimeMillis();

    private int kills;
    private int finalKills;
    private int deaths;
    private int bedsBroken;
    private int resources;
    private int damageDealt;
    private int blocksPlaced;
    private int killStreak;
    private int bestKillStreak;

    private UUID lastDamager;
    private long lastDamageAt;
    private long disconnectedAt;
    private boolean abandoned;

    private ItemStack[] inventorySnapshot;
    private ItemStack[] armorSnapshot;
    private SerializableLocation locationSnapshot;
    private double healthSnapshot = 20.0;
    private int foodSnapshot = 20;
    private int xpLevelSnapshot;

    GamePlayer(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void name(String name) {
        this.name = name;
    }

    public TeamColor team() {
        return team;
    }

    void team(TeamColor team) {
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

    public boolean eliminated() {
        return eliminated;
    }

    public void eliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public long respawnAt() {
        return respawnAt;
    }

    public void respawnAt(long respawnAt) {
        this.respawnAt = respawnAt;
    }

    public boolean awaitingRespawn() {
        return respawnAt > System.currentTimeMillis();
    }

    public long joinedAt() {
        return joinedAt;
    }

    public int kills() {
        return kills;
    }

    public int finalKills() {
        return finalKills;
    }

    public int deaths() {
        return deaths;
    }

    public int bedsBroken() {
        return bedsBroken;
    }

    public int resources() {
        return resources;
    }

    public int damageDealt() {
        return damageDealt;
    }

    public int blocksPlaced() {
        return blocksPlaced;
    }

    public int killStreak() {
        return killStreak;
    }

    public int bestKillStreak() {
        return bestKillStreak;
    }

    void addKill(boolean finalKill) {
        kills++;
        if (finalKill) {
            finalKills++;
        }
        killStreak++;
        bestKillStreak = Math.max(bestKillStreak, killStreak);
    }

    void addDeath() {
        deaths++;
        killStreak = 0;
    }

    void addBed() {
        bedsBroken++;
    }

    void addDamage(int amount) {
        if (amount > 0) {
            damageDealt += amount;
        }
    }

    void addResource(int amount) {
        if (amount > 0) {
            resources += amount;
        }
    }

    void addBlock() {
        blocksPlaced++;
    }

    public UUID lastDamager() {
        return lastDamager;
    }

    void lastDamager(UUID damager) {
        this.lastDamager = damager;
        this.lastDamageAt = System.currentTimeMillis();
    }

    public boolean recentDamager() {
        return lastDamager != null && System.currentTimeMillis() - lastDamageAt < 12_000;
    }

    public long disconnectedAt() {
        return disconnectedAt;
    }

    public void disconnectedAt(long disconnectedAt) {
        this.disconnectedAt = disconnectedAt;
    }

    public boolean disconnected() {
        return disconnectedAt > 0;
    }

    public boolean abandoned() {
        return abandoned;
    }

    public void abandoned(boolean abandoned) {
        this.abandoned = abandoned;
    }

    void snapshot(org.bukkit.entity.Player player) {
        if (player == null) {
            return;
        }
        inventorySnapshot = cloneContents(player.getInventory().getContents());
        armorSnapshot = cloneContents(player.getInventory().getArmorContents());
        locationSnapshot = SerializableLocation.of(player.getLocation());
        healthSnapshot = Math.max(1.0, player.getHealth());
        foodSnapshot = player.getFoodLevel();
        xpLevelSnapshot = player.getLevel();
    }

    void restoreSnapshot(org.bukkit.entity.Player player) {
        if (player == null) {
            return;
        }
        player.getInventory().clear();
        if (inventorySnapshot != null) {
            player.getInventory().setContents(cloneContents(inventorySnapshot));
        }
        if (armorSnapshot != null) {
            player.getInventory().setArmorContents(cloneContents(armorSnapshot));
        }
        player.setLevel(xpLevelSnapshot);
        player.setFoodLevel(Math.max(1, foodSnapshot));
        double max = player.getMaxHealth();
        player.setHealth(Math.min(max, Math.max(1.0, healthSnapshot)));
        if (locationSnapshot != null) {
            org.bukkit.Location location = locationSnapshot.toLocation(player.getWorld());
            if (location != null) {
                player.teleport(location);
            }
        }
    }

    private static ItemStack[] cloneContents(ItemStack[] source) {
        if (source == null) {
            return new ItemStack[0];
        }
        ItemStack[] copy = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i] == null ? null : source[i].clone();
        }
        return copy;
    }

    public long playtimeSeconds() {
        return Math.max(0, (System.currentTimeMillis() - joinedAt) / 1000);
    }
}
