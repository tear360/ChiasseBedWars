package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Lancement d'un mouton : a la main (clic droit) ou a l'arc. Le vecteur de
 * depart, la gravite et la duree de vie viennent de la configuration du type.
 */
public final class SheepLauncher {

    private SheepLauncher() {
    }

    public static boolean throwByHand(SwSession session, Player player, ItemStack stack) {
        return launch(session, player, stack, false, player.getEyeLocation().getDirection());
    }

    public static boolean shoot(SwSession session, Player player, ItemStack stack, Vector direction) {
        return launch(session, player, stack, true, direction);
    }

    private static boolean launch(SwSession session, Player player, ItemStack stack, boolean bow,
                                  Vector direction) {
        if (session == null || player == null || stack == null) {
            return false;
        }
        String id = SheepItems.typeOf(session.plugin(), stack);
        SheepDefinition definition = session.context().registry.get(id);
        if (definition == null) {
            return false;
        }
        if (session.state() != SwSession.State.PLAYING) {
            session.messageTo(player, "sw.not-playing");
            return false;
        }
        SwPlayer swPlayer = session.player(player.getUniqueId());
        if (swPlayer == null || !swPlayer.alive()) {
            return false;
        }
        if (definition.bowOnly() && !bow) {
            session.messageTo(player, "sw.sheep.bow-only");
            return false;
        }
        long cooldown = definition.cooldownTicks() * 50L;
        long since = System.currentTimeMillis() - swPlayer.lastLaunchAt();
        if (since < cooldown) {
            session.messageTo(player, "sw.sheep.cooldown",
                    "seconds", String.format(java.util.Locale.ROOT, "%.1f", (cooldown - since) / 1000.0));
            return false;
        }
        Location origin = player.getEyeLocation().add(direction.clone().normalize().multiply(0.9));
        Vector velocity = direction.clone().normalize().multiply(definition.speed());
        if (bow) {
            velocity.multiply(1.35);
        }
        velocity.add(player.getVelocity().multiply(0.35));
        SheepProjectile projectile = session.context().projectiles.launch(session, swPlayer, definition, origin, velocity);
        if (projectile == null) {
            session.messageTo(player, "sw.sheep.limit");
            return false;
        }
        stack.setAmount(stack.getAmount() - 1);
        swPlayer.recordLaunch(definition.id());
        session.replays().recordLaunch(session, swPlayer, definition, origin, velocity);
        player.playSound(player.getLocation(), Sound.ENTITY_SHEEP_AMBIENT, 0.9f, 1.5f);
        return true;
    }
}
