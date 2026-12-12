package fr.chiasse.bedwars.anticheat;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;

/**
 * Geometrie partagee par les controles : support sous les pieds, distance
 * oeil-boite de collision et compensation de latence.
 */
public final class AntiCheatUtil {

    private static final double[] SIDE = {0.0, 0.3, -0.3};
    private static final double[] DEPTH = {0.06, 0.4};

    private AntiCheatUtil() {
    }

    /**
     * Vrai si le joueur est pose sur quelque chose de solide, accroche, dans un
     * liquide, sur une monture, en vol planifie ou sous l'effet de levitation.
     * On ne fait jamais confiance au drapeau onGround du client.
     */
    public static boolean supported(Player player, Location location) {
        if (player.isInsideVehicle() || player.isGliding() || player.isClimbing()
                || player.isInWater() || player.isInLava()
                || player.hasPotionEffect(PotionEffectType.LEVITATION)) {
            return true;
        }
        World world = location.getWorld();
        if (world == null) {
            return true;
        }
        double x = location.getX();
        double y = location.getY();
        double z = location.getZ();
        for (double dx : SIDE) {
            for (double dz : SIDE) {
                int bx = (int) Math.floor(x + dx);
                int bz = (int) Math.floor(z + dz);
                for (double depth : DEPTH) {
                    Block block = world.getBlockAt(bx, (int) Math.floor(y - depth), bz);
                    if (solid(block)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Un bloc qui retient le joueur : plein, dalle, tapis, cloture, toile... */
    public static boolean solid(Block block) {
        Material type = block.getType();
        if (type.isAir() || type == Material.WATER || type == Material.LAVA
                || type == Material.BUBBLE_COLUMN || type == Material.LIGHT) {
            return false;
        }
        return type.isSolid() || !block.isPassable();
    }

    /** Distance entre un point (les yeux) et la boite de collision de l'entite. */
    public static double distanceToBox(Location point, Entity entity) {
        BoundingBox box = entity.getBoundingBox();
        double cx = clamp(point.getX(), box.getMinX(), box.getMaxX());
        double cy = clamp(point.getY(), box.getMinY(), box.getMaxY());
        double cz = clamp(point.getZ(), box.getMinZ(), box.getMaxZ());
        double dx = point.getX() - cx;
        double dy = point.getY() - cy;
        double dz = point.getZ() - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Tolerance supplementaire accordee aux joueurs qui ont du ping. */
    public static double lagCompensation(Player player) {
        return Math.min(0.4, Math.max(0, player.getPing()) / 1000.0 * 0.5);
    }

    public static double horizontal(Location from, Location to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
