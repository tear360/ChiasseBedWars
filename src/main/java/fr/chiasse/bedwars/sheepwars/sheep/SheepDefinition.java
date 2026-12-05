package fr.chiasse.bedwars.sheepwars.sheep;

import org.bukkit.Particle;
import org.bukkit.Sound;

/**
 * Reglages effectifs d'un mouton (type + surcharge YAML + multiplicateur de
 * rarete). Chaque instance est immuable une fois chargee : les capacites ne
 * modifient jamais la configuration.
 *
 * Particules et sons sont resolus a la demande : une valeur inconnue ou une
 * version differente ne casse jamais le chargement du catalogue.
 */
public final class SheepDefinition {

    private final SheepType type;
    private final boolean enabled;
    private final Rarity rarity;
    private final int customModelData;
    private final double speed;
    private final double gravity;
    private final double radius;
    private final int durationTicks;
    private final double damage;
    private final int cooldownTicks;
    private final int weight;
    private final int amountPerThrow;
    private final double maxDistance;
    private final int lifetimeTicks;
    private final boolean bowOnly;
    private final String particleName;
    private final String soundName;
    private final double knockback;

    public SheepDefinition(SheepType type, boolean enabled, Rarity rarity, int customModelData,
                           double speed, double gravity, double radius, int durationTicks,
                           double damage, int cooldownTicks, int weight, int amountPerThrow,
                           double maxDistance, int lifetimeTicks, boolean bowOnly,
                           String particleName, String soundName, double knockback) {
        this.type = type;
        this.enabled = enabled;
        this.rarity = rarity;
        this.customModelData = customModelData;
        this.speed = speed;
        this.gravity = gravity;
        this.radius = radius;
        this.durationTicks = durationTicks;
        this.damage = damage * rarity.power();
        this.cooldownTicks = cooldownTicks;
        this.weight = weight;
        this.amountPerThrow = Math.max(1, amountPerThrow);
        this.maxDistance = maxDistance;
        this.lifetimeTicks = Math.max(5, lifetimeTicks);
        this.bowOnly = bowOnly;
        this.particleName = particleName;
        this.soundName = soundName;
        this.knockback = knockback;
    }

    public static SheepDefinition defaults(SheepType type) {
        return new SheepDefinition(type, true, type.rarity(), type.customModelData(),
                type.speed(), type.gravity(), type.radius(), type.durationTicks(),
                type.damage(), type.cooldownTicks(), type.weight(), 1,
                70.0, type.durationTicks(), false, type.particleName(), type.soundName(),
                type.id().equals("repulsor") ? 2.2 : 1.1);
    }

    public SheepType type() {
        return type;
    }

    public String id() {
        return type.id();
    }

    public boolean enabled() {
        return enabled;
    }

    public Rarity rarity() {
        return rarity;
    }

    public int customModelData() {
        return customModelData;
    }

    public double speed() {
        return speed;
    }

    public double gravity() {
        return gravity;
    }

    public double radius() {
        return radius;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public double damage() {
        return damage;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public int weight() {
        return weight;
    }

    public int amountPerThrow() {
        return amountPerThrow;
    }

    public double maxDistance() {
        return maxDistance;
    }

    public int lifetimeTicks() {
        return lifetimeTicks;
    }

    public boolean bowOnly() {
        return bowOnly;
    }

    public String particleName() {
        return particleName;
    }

    public String soundName() {
        return soundName;
    }

    /** Particule resolue (CLOUD si le nom est inconnu ou indisponible). */
    public Particle particle() {
        try {
            return Particle.valueOf(particleName == null ? "" : particleName.trim().toUpperCase());
        } catch (Throwable throwable) {
            try {
                return Particle.CLOUD;
            } catch (Throwable ignored) {
                throw new IllegalStateException("Aucune particule disponible", ignored);
            }
        }
    }

    /** Son resolu (ambiance de mouton si le nom est inconnu). */
    public Sound sound() {
        String resolved = soundName == null ? "" : soundName.trim().toUpperCase().replace('.', '_');
        try {
            return Sound.valueOf(resolved);
        } catch (Throwable throwable) {
            try {
                return Sound.ENTITY_SHEEP_AMBIENT;
            } catch (Throwable ignored) {
                throw new IllegalStateException("Aucun son disponible", ignored);
            }
        }
    }

    public double knockback() {
        return knockback;
    }

    public String display() {
        return type.display();
    }
}
