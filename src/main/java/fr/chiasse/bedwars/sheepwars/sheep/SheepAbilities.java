package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registre des capacites. Chaque mouton a une capacite isolee : en ajouter un
 * ne demande aucune modification du systeme de vol, de collision ou de
 * distribution.
 */
public final class SheepAbilities {

    private static final Map<String, SheepAbility> ABILITIES = new HashMap<>();

    static {
        register(new Explosive());
        register(new Poison());
        register(new Slowing());
        register(new Healer());
        register(new Flame());
        register(new Ice());
        register(new Repulsor());
        register(new Protector());
        register(new Lightning());
        register(new Teleporter());
    }

    private SheepAbilities() {
    }

    private static void register(SheepAbility ability) {
        ABILITIES.put(ability.id(), ability);
    }

    public static SheepAbility get(String id) {
        SheepAbility ability = ABILITIES.get(id);
        if (ability == null) {
            throw new IllegalStateException("Aucune capacite enregistree pour " + id);
        }
        return ability;
    }

    public static boolean exists(String id) {
        return ABILITIES.containsKey(id);
    }

    public static int count() {
        return ABILITIES.size();
    }

    // ------------------------------------------------------------------
    // Helpers partages
    // ------------------------------------------------------------------

    static List<Player> nearby(SwSession session, Location center, double radius) {
        List<Player> found = new ArrayList<>();
        for (Player player : session.onlinePlayers()) {
            if (!player.isOnline() || player.isDead()) {
                continue;
            }
            if (player.getLocation().distanceSquared(center) <= radius * radius) {
                found.add(player);
            }
        }
        return found;
    }

    static void damage(SwImpact impact, Player target, double amount) {
        Player owner = impact.owner();
        if (owner != null && owner.isOnline()) {
            target.damage(amount, owner);
        } else {
            target.damage(amount);
        }
        if (impact.thrower() != null) {
            impact.thrower().recordHit();
        }
    }

    static void knockback(SwImpact impact, Player target, double power, double up) {
        Location center = impact.location();
        Vector direction = target.getLocation().toVector().subtract(center.toVector());
        if (direction.lengthSquared() < 0.01) {
            direction = new Vector(0, 0, 1);
        }
        direction.normalize().multiply(power).setY(up);
        target.setVelocity(direction);
    }

    static void effect(Player player, PotionEffectType type, int ticks, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, ticks, amplifier, false, true, true));
    }

    static void particles(Location location, Particle particle, int count, double spread) {
        try {
            location.getWorld().spawnParticle(particle, location, count, spread, spread, spread, 0.02);
        } catch (Throwable ignored) {
            // particule indisponible
        }
    }

    // ------------------------------------------------------------------
    // Capacites
    // ------------------------------------------------------------------

    private static final class Explosive implements SheepAbility {
        @Override
        public String id() {
            return "explosive";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            double radius = impact.definition().radius();
            for (Player enemy : nearby(impact.session(), at, radius)) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                double distance = enemy.getLocation().distance(at);
                double falloff = Math.max(0.2, 1.0 - distance / radius);
                damage(impact, enemy, impact.definition().damage() * falloff);
                knockback(impact, enemy, 0.9 * falloff + 0.4, 0.55 + 0.25 * falloff);
            }
            particles(at, Particle.EXPLOSION, 4, 0.8);
            particles(at, Particle.LAVA, 18, 0.6);
            at.getWorld().playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.0f);
            impact.session().broadcast("sw.impact.explosive",
                    "player", impact.thrower() == null ? "?" : impact.thrower().name());
        }
    }

    private static final class Poison implements SheepAbility {
        @Override
        public String id() {
            return "poison";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            for (Player enemy : nearby(impact.session(), at, impact.definition().radius())) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                effect(enemy, PotionEffectType.POISON, impact.definition().durationTicks(), 1);
                effect(enemy, PotionEffectType.NAUSEA, 100, 0);
                damage(impact, enemy, impact.definition().damage());
                particles(enemy.getLocation(), Particle.ITEM_SLIME, 16, 0.4);
            }
            particles(at, Particle.ITEM_SLIME, 30, 1.2);
            at.getWorld().playSound(at, Sound.BLOCK_BREWING_STAND_BREW, 1.0f, 0.7f);
        }
    }

    private static final class Slowing implements SheepAbility {
        @Override
        public String id() {
            return "slowing";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            for (Player enemy : nearby(impact.session(), at, impact.definition().radius())) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                effect(enemy, PotionEffectType.SLOWNESS, impact.definition().durationTicks(), 1);
                particles(enemy.getLocation(), Particle.SNOWFLAKE, 14, 0.4);
            }
            particles(at, Particle.SNOWFLAKE, 24, 1.2);
            at.getWorld().playSound(at, Sound.ENTITY_SLIME_SQUISH, 1.0f, 0.6f);
        }
    }

    private static final class Healer implements SheepAbility {
        @Override
        public String id() {
            return "healer";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            boolean healed = false;
            for (Player ally : nearby(impact.session(), at, impact.definition().radius())) {
                if (!impact.session().isAlly(impact.thrower(), ally)) {
                    continue;
                }
                ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + 6.0));
                effect(ally, PotionEffectType.REGENERATION, 100, 0);
                particles(ally.getLocation(), Particle.HEART, 10, 0.4);
                impact.session().messageTo(ally, "sw.ability.healed");
                healed = true;
            }
            if (impact.thrower() != null && !healed) {
                impact.thrower().addBonus();
            }
            particles(at, Particle.HEART, 20, 1.0);
            at.getWorld().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.4f);
        }
    }

    private static final class Flame implements SheepAbility {
        @Override
        public String id() {
            return "flame";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            for (Player enemy : nearby(impact.session(), at, impact.definition().radius())) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                enemy.setFireTicks(Math.max(enemy.getFireTicks(), 80));
                damage(impact, enemy, impact.definition().damage());
                knockback(impact, enemy, 0.35, 0.25);
            }
            particles(at, Particle.FLAME, 40, 1.1);
            particles(at, Particle.LAVA, 8, 0.6);
            at.getWorld().playSound(at, Sound.ITEM_FIRECHARGE_USE, 1.0f, 0.9f);
        }
    }

    private static final class Ice implements SheepAbility {
        @Override
        public String id() {
            return "ice";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            for (Player enemy : nearby(impact.session(), at, impact.definition().radius())) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                effect(enemy, PotionEffectType.SLOWNESS, impact.definition().durationTicks(), 2);
                enemy.setFreezeTicks(Math.max(enemy.getFreezeTicks(), 120));
                particles(enemy.getLocation(), Particle.SNOWFLAKE, 20, 0.5);
            }
            // zone glissante temporaire (restauree automatiquement)
            BlockData ice = Material.ICE.createBlockData();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz > 6) {
                        continue;
                    }
                    Block block = at.getBlock().getRelative(dx, 0, dz);
                    if (block.getType().isAir()) {
                        continue;
                    }
                    Location location = block.getLocation().add(0, 1, 0);
                    if (!location.getBlock().getType().isAir()) {
                        continue;
                    }
                    impact.session().placeTemporary(location, ice, 140);
                }
            }
            particles(at, Particle.SNOWFLAKE, 40, 1.4);
            at.getWorld().playSound(at, Sound.BLOCK_GLASS_BREAK, 1.0f, 1.2f);
        }
    }

    private static final class Repulsor implements SheepAbility {
        @Override
        public String id() {
            return "repulsor";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            for (Player enemy : nearby(impact.session(), at, impact.definition().radius())) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                knockback(impact, enemy, impact.definition().knockback() + 0.6, 0.75);
                effect(enemy, PotionEffectType.LEVITATION, 12, 0);
            }
            particles(at, Particle.DRAGON_BREATH, 50, 1.6);
            particles(at, Particle.CLOUD, 30, 1.8);
            at.getWorld().playSound(at, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1.2f, 0.7f);
        }
    }

    private static final class Protector implements SheepAbility {
        @Override
        public String id() {
            return "protector";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            for (Player ally : nearby(impact.session(), at, impact.definition().radius() + 2)) {
                if (!impact.session().isAlly(impact.thrower(), ally)) {
                    continue;
                }
                effect(ally, PotionEffectType.RESISTANCE, impact.definition().durationTicks(), 1);
                effect(ally, PotionEffectType.ABSORPTION, impact.definition().durationTicks(), 1);
                effect(ally, PotionEffectType.REGENERATION, 80, 0);
                particles(ally.getLocation(), Particle.TOTEM_OF_UNDYING, 12, 0.5);
                impact.session().messageTo(ally, "sw.ability.protected");
            }
            particles(at, Particle.TOTEM_OF_UNDYING, 36, 1.5);
            at.getWorld().playSound(at, Sound.BLOCK_ANVIL_LAND, 0.8f, 1.6f);
        }
    }

    private static final class Lightning implements SheepAbility {
        @Override
        public String id() {
            return "lightning";
        }

        @Override
        public void impact(SwImpact impact) {
            Location at = impact.location();
            try {
                at.getWorld().strikeLightningEffect(at);
            } catch (Throwable ignored) {
                // effet visuel seulement
            }
            for (Player enemy : nearby(impact.session(), at, impact.definition().radius())) {
                if (impact.session().isAlly(impact.thrower(), enemy)) {
                    continue;
                }
                damage(impact, enemy, impact.definition().damage());
                effect(enemy, PotionEffectType.NAUSEA, 60, 0);
                knockback(impact, enemy, 0.5, 0.45);
                particles(enemy.getLocation(), Particle.ELECTRIC_SPARK, 24, 0.5);
            }
            particles(at, Particle.ELECTRIC_SPARK, 60, 1.2);
            at.getWorld().playSound(at, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.8f, 1.3f);
        }
    }

    private static final class Teleporter implements SheepAbility {
        @Override
        public String id() {
            return "teleporter";
        }

        @Override
        public void impact(SwImpact impact) {
            SwPlayer thrower = impact.thrower();
            Player owner = impact.owner();
            Location at = impact.location();
            if (thrower == null || owner == null) {
                return;
            }
            Location safe = safeSpot(impact.session(), at);
            if (safe == null) {
                impact.session().messageTo(owner, "sw.ability.teleport-blocked");
                return;
            }
            particles(owner.getLocation(), Particle.END_ROD, 24, 0.6);
            owner.teleport(safe);
            owner.setFallDistance(0);
            particles(safe, Particle.END_ROD, 30, 0.7);
            safe.getWorld().playSound(safe, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.1f);
            impact.session().messageTo(owner, "sw.ability.teleported");
        }

        private Location safeSpot(SwSession session, Location at) {
            Location best = null;
            for (int dx = 0; dx <= 2 && best == null; dx++) {
                for (int dz = -dx; dz <= dx && best == null; dz++) {
                    for (int dy = 1; dy >= -2; dy--) {
                        Location candidate = at.clone().add(dx, dy, dz);
                        if (!session.arena().contains(session.arena().world, candidate.getBlockX(),
                                candidate.getBlockY(), candidate.getBlockZ())) {
                            continue;
                        }
                        if (!candidate.getBlock().getType().isAir()
                                || !candidate.clone().add(0, 1, 0).getBlock().getType().isAir()) {
                            continue;
                        }
                        if (!candidate.getBlock().getRelative(0, -1, 0).getType().isSolid()) {
                            continue;
                        }
                        best = candidate.add(0.5, 0, 0.5);
                        break;
                    }
                }
            }
            return best;
        }
    }
}
