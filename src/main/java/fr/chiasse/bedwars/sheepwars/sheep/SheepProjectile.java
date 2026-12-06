package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Un mouton en vol : entite ItemDisplay (rendu 3D par le resource pack),
 * trajectoire physique, collision avec les blocs et les joueurs de la partie.
 * Aucun bloc n'est detruit : seules les capacites du plugin agissent.
 */
public final class SheepProjectile {

    private final SwSession session;
    private final SwPlayer owner;
    private final SheepDefinition definition;
    private final ItemDisplay display;
    private final Vector velocity;
    private final double gravity;
    private final double maxDistance;
    private final Particle trailParticle;

    private Location location;
    private double travelled;
    private int ticks;
    private boolean alive = true;

    SheepProjectile(SwSession session, SwPlayer owner, SheepDefinition definition, ItemDisplay display,
                    Location start, Vector velocity) {
        this.session = session;
        this.owner = owner;
        this.definition = definition;
        this.display = display;
        this.location = start.clone();
        this.velocity = velocity.clone();
        this.gravity = definition.gravity();
        this.maxDistance = Math.min(definition.maxDistance(), session.config().maxDistance());
        this.trailParticle = SheepTrails.particleOf(SheepTrails.selected(session, owner));
        display.teleport(start);
        display.setItemStack(SheepProjectiles.model(definition));
        display.setTransformation(new Transformation(new Vector3f(0f, 0f, 0f),
                new Quaternionf(), new Vector3f(1.35f, 1.35f, 1.35f), new Quaternionf()));
        display.setBillboard(org.bukkit.entity.Display.Billboard.FIXED);
        applyRotation();
    }

    public SwSession session() {
        return session;
    }

    public SwPlayer owner() {
        return owner;
    }

    public SheepDefinition definition() {
        return definition;
    }

    public Location location() {
        return location.clone();
    }

    public boolean alive() {
        return alive;
    }

    /** Avance le projectile d'un tick ; renvoie false si l'entite a disparu. */
    public boolean tick() {
        if (!alive || display == null || !display.isValid()) {
            alive = false;
            return false;
        }
        ticks++;
        velocity.setY(velocity.getY() - gravity);
        double length = velocity.length();
        if (length > 4.5) {
            velocity.normalize().multiply(4.5);
            length = 4.5;
        }
        int steps = Math.max(1, (int) Math.ceil(length / 0.3));
        Vector step = velocity.clone().multiply(1.0 / steps);
        for (int i = 0; i < steps && alive; i++) {
            Location next = location.clone().add(step);
            travelled += step.length();
            List<Player> touched = playersAt(next);
            if (!touched.isEmpty() && !onlyOwner(touched)) {
                location = next;
                impact(touched);
                return false;
            }
            if (next.getBlock().getType().isSolid()) {
                impact(touched);
                return false;
            }
            location = next;
        }
        display.teleport(location);
        applyRotation();
        if (ticks % 2 == 0) {
            trail();
        }
        boolean expired = ticks >= Math.min(definition.lifetimeTicks(), 200)
                || travelled >= maxDistance
                || location.getY() < session.arena().minY - 4;
        if (expired) {
            impact(List.of());
            return false;
        }
        return true;
    }

    private boolean onlyOwner(List<Player> players) {
        if (players.size() != 1) {
            return false;
        }
        Player player = players.get(0);
        return owner != null && owner.uuid().equals(player.getUniqueId());
    }

    private List<Player> playersAt(Location point) {
        List<Player> list = new ArrayList<>();
        for (Player player : session.onlinePlayers()) {
            if (!player.isOnline() || player.isDead()) {
                continue;
            }
            Location eyes = player.getLocation().add(0, 0.9, 0);
            if (eyes.distanceSquared(point) <= 1.65 * 1.65) {
                list.add(player);
            }
        }
        return list;
    }

    private void applyRotation() {
        Vector direction = velocity.clone();
        if (direction.lengthSquared() < 1.0E-4) {
            return;
        }
        direction.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.getX(), direction.getZ()));
        float pitch = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -direction.getY()))));
        display.setRotation(yaw, pitch);
    }

    private void trail() {
        try {
            location.getWorld().spawnParticle(definition.particle(), location, 2, 0.12, 0.12, 0.12, 0.01);
            if (trailParticle != null) {
                location.getWorld().spawnParticle(trailParticle, location, 1, 0.08, 0.08, 0.08, 0.01);
            }
        } catch (Throwable ignored) {
            // particule indisponible
        }
    }

    private void impact(List<Player> touched) {
        if (!alive) {
            return;
        }
        alive = false;
        Location at = location.clone();
        try {
            SheepAbilities.get(definition.id()).impact(new SwImpact(session, owner, definition, at, touched, this));
        } catch (Throwable throwable) {
            session.plugin().getLogger().warning("Capacite " + definition.id() + " en echec: " + throwable);
        }
        try {
            at.getWorld().playSound(at, definition.sound(), 1.1f, 1.0f);
            at.getWorld().spawnParticle(definition.particle(), at, 24, 0.4, 0.4, 0.4, 0.08);
        } catch (Throwable ignored) {
            // effet non bloquant
        }
        session.replays().recordImpact(session, owner, definition, at, touched);
        remove();
    }

    public void remove() {
        alive = false;
        if (display != null && display.isValid()) {
            display.remove();
        }
    }

    public UUID entityId() {
        return display == null ? null : display.getUniqueId();
    }

    static ItemStack itemFor(SheepDefinition definition) {
        return SheepProjectiles.model(definition);
    }

    void despawn() {
        alive = false;
        if (display != null && display.isValid()) {
            display.remove();
        }
    }

    /** Petite animation d'apparition. */
    void appear() {
        try {
            location.getWorld().playSound(location, Sound.ENTITY_SHEEP_AMBIENT, 0.6f, 1.4f);
            location.getWorld().spawnParticle(Particle.CLOUD, location, 8, 0.2, 0.2, 0.2, 0.02);
        } catch (Throwable ignored) {
            // effet non bloquant
        }
    }
}
