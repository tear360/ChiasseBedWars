package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Contexte d'un impact : qui a lance quoi, ou, et qui a ete touche.
 */
public final class SwImpact {

    private final SwSession session;
    private final SwPlayer thrower;
    private final SheepDefinition definition;
    private final Location location;
    private final List<Player> hitPlayers;
    private final SheepProjectile projectile;

    public SwImpact(SwSession session, SwPlayer thrower, SheepDefinition definition, Location location,
                    List<Player> hitPlayers, SheepProjectile projectile) {
        this.session = session;
        this.thrower = thrower;
        this.definition = definition;
        this.location = location;
        this.hitPlayers = hitPlayers == null ? List.of() : List.copyOf(hitPlayers);
        this.projectile = projectile;
    }

    public SwSession session() {
        return session;
    }

    public SwPlayer thrower() {
        return thrower;
    }

    public Player owner() {
        return thrower == null ? null : org.bukkit.Bukkit.getPlayer(thrower.uuid());
    }

    public SheepDefinition definition() {
        return definition;
    }

    public Location location() {
        return location;
    }

    public List<Player> hitPlayers() {
        return hitPlayers;
    }

    public SheepProjectile projectile() {
        return projectile;
    }

    public List<Player> enemies() {
        List<Player> enemies = new ArrayList<>();
        for (Player player : hitPlayers) {
            if (!session.isAlly(thrower, player)) {
                enemies.add(player);
            }
        }
        return enemies;
    }

    public List<Player> allies() {
        List<Player> allies = new ArrayList<>();
        for (Player player : hitPlayers) {
            if (session.isAlly(thrower, player)) {
                allies.add(player);
            }
        }
        return allies;
    }
}
