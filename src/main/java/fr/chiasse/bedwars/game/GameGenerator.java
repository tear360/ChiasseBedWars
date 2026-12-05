package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Generateur d'une partie : produit des ressources et affiche un hologramme
 * avec le compte a rebours.
 */
public final class GameGenerator {

    private final Game game;
    private final GeneratorType type;
    private final Location location;
    private final TeamColor team;
    private ArmorStand hologram;
    private double accumulator;
    private int produced;
    private boolean active = true;
    private double lastInterval;

    GameGenerator(Game game, GeneratorType type, Location location, TeamColor team) {
        this.game = game;
        this.type = type;
        this.location = location.clone().add(0.5, 0, 0.5);
        this.team = team;
    }

    public GeneratorType type() {
        return type;
    }

    public Location location() {
        return location;
    }

    public TeamColor team() {
        return team;
    }

    public boolean active() {
        return active;
    }

    public int produced() {
        return produced;
    }

    public void start() {
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        try {
            hologram = world.spawn(location.clone().add(0, 1.7, 0), ArmorStand.class, stand -> {
                stand.setInvisible(true);
                stand.setMarker(true);
                stand.setSmall(true);
                stand.setGravity(false);
                stand.setCustomNameVisible(true);
                stand.setInvulnerable(true);
                stand.setPersistent(false);
                stand.customName(Text.c(name()));
            });
        } catch (Exception ignored) {
            hologram = null;
        }
        updateHologram(intervalSeconds());
    }

    private String name() {
        return type.colored() + " &7- &f0.0s";
    }

    /** Facteur de vitesse lie aux ameliorations d'equipe (Forge). */
    private double teamBonus() {
        if (team == null) {
            return 1.0;
        }
        int forge = game.teamUpgrade(team, "forge");
        return switch (Math.max(0, Math.min(3, forge))) {
            case 1 -> 1.5;
            case 2 -> 2.0;
            case 3 -> 3.0;
            default -> 1.0;
        };
    }

    public double intervalSeconds() {
        double external = game.generatorSpeedMultiplier(type);
        double settingsMultiplier = Math.max(0.1, game.settings().generatorMultiplier);
        double speed = Math.max(0.05, teamBonus() * external * settingsMultiplier);
        double base = game.configuredGeneratorSeconds(type);
        return Math.max(0.5, base / speed);
    }

    public void tick(double deltaSeconds) {
        if (!active) {
            return;
        }
        lastInterval = intervalSeconds();
        accumulator += deltaSeconds;
        int guard = 0;
        while (accumulator >= lastInterval && guard++ < 8) {
            accumulator -= lastInterval;
            dropOne();
        }
        updateHologram(lastInterval - accumulator);
    }

    private void dropOne() {
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        int cap = game.generatorCap();
        if (nearbyItems(world) >= cap) {
            return;
        }
        ItemStack stack = new ItemStack(type.material(), 1);
        Item item = world.dropItem(location.clone().add(0, 0.65, 0), stack);
        item.setCanMobPickup(false);
        item.setPickupDelay(10);
        item.setPersistent(false);
        produced++;
    }

    private int nearbyItems(World world) {
        int count = 0;
        java.util.Collection<Entity> entities = world.getNearbyEntities(location, 3.0, 2.5, 3.0);
        for (Entity entity : entities) {
            if (entity instanceof Item item && item.getItemStack().getType() == type.material()) {
                count += item.getItemStack().getAmount();
            }
        }
        return count;
    }

    public void updateHologram(double remainingSeconds) {
        if (hologram == null || !hologram.isValid()) {
            return;
        }
        String label = type.colored() + " &7- &f" + String.format("%.1f", Math.max(0, remainingSeconds)) + "s";
        hologram.customName(Text.c(label));
    }

    public void forceSpawn(int amount) {
        for (int i = 0; i < amount; i++) {
            dropOne();
        }
    }

    public void stop() {
        active = false;
        if (hologram != null) {
            hologram.remove();
            hologram = null;
        }
    }

    public Material material() {
        return type.material();
    }
}
