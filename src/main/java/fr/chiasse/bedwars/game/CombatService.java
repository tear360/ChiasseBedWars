package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.event.PlayerKillEvent;
import fr.chiasse.bedwars.model.GameState;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gestion du combat : attribution des degats, morts, reapparitions,
 * elimination definitive et effets d'elimination.
 */
public final class CombatService {

    private final Game game;

    CombatService(Game game) {
        this.game = game;
    }

    public void handleDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        GamePlayer victimState = game.player(victim.getUniqueId());
        if (victimState == null) {
            return;
        }
        if (!game.state().active()) {
            event.setCancelled(true);
            return;
        }
        if (victimState.spectator() || victimState.eliminated()) {
            event.setCancelled(true);
            return;
        }
        Player attacker = resolveAttacker(event);
        if (attacker == null || attacker.equals(victim)) {
            victimState.lastDamager(attacker == null ? null : attacker.getUniqueId());
            return;
        }
        GamePlayer attackerState = game.player(attacker.getUniqueId());
        if (attackerState == null || attackerState.spectator()) {
            event.setCancelled(true);
            return;
        }
        if (attackerState.team() != null && attackerState.team() == victimState.team()
                && !game.settings().friendlyFire) {
            event.setCancelled(true);
            attacker.sendActionBar(Text.c(game.message(attacker, "gui.game.combat.friendly-fire")));
            return;
        }
        attackerState.addDamage((int) Math.ceil(event.getFinalDamage()));
        victimState.lastDamager(attacker.getUniqueId());
        if (event.getFinalDamage() > 0) {
            victim.getWorld().spawnParticle(org.bukkit.Particle.CRIT, victim.getLocation().add(0, 1, 0),
                    (int) Math.min(8, event.getFinalDamage()), 0.3, 0.3, 0.3, 0.1);
        }
    }

    private Player resolveAttacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            return player;
        }
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    public void handleDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        GamePlayer gp = game.player(victim.getUniqueId());
        if (gp == null) {
            return;
        }
        event.setDeathMessage(null);
        event.setDroppedExp(0);
        if (!game.settings().keepInventory) {
            event.getDrops().clear();
        }
        event.setKeepInventory(true);

        TeamColor teamColor = gp.team();
        GameTeam team = game.team(teamColor);
        boolean finalKill = team == null || !team.bedAlive();
        Player killer = resolveKiller(gp);

        if (!game.settings().keepInventory) {
            victim.getInventory().clear();
        }

        gp.addDeath();
        gp.alive(false);

        if (killer != null && !killer.equals(victim)) {
            GamePlayer killerState = game.player(killer.getUniqueId());
            if (killerState != null) {
                killerState.addKill(finalKill);
                if (team != null) {
                    team.addKill();
                }
                String victimName = teamColor == null ? "&f" + victim.getName()
                        : teamColor.colorCode() + victim.getName();
                game.broadcastKey(finalKill ? "gui.game.combat.kill-final" : "gui.game.combat.kill",
                        "killer", killer.getName(), "victim", victimName);
                int streak = killerState.killStreak();
                if (streak >= 3) {
                    game.broadcastKey("gui.game.combat.streak",
                            "killer", killer.getName(), "streak", streak);
                }
                killer.sendActionBar(Text.c(game.message(killer,
                        finalKill ? "gui.game.combat.actionbar-final" : "gui.game.combat.actionbar-kill",
                        "victim", victim.getName())));
                playKillEffect(killer, victim);
                try {
                    Bukkit.getPluginManager().callEvent(new PlayerKillEvent(game, killer.getUniqueId(),
                            victim.getUniqueId(), finalKill));
                } catch (Exception ignored) {
                    // evenement non bloquant
                }
            }
        } else {
            game.broadcastKey("gui.game.combat.died", "victim", victim.getName());
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("victim", victim.getName());
        data.put("killer", killer == null ? null : killer.getName());
        data.put("final", finalKill);
        data.put("team", teamColor == null ? null : teamColor.name());
        game.logReplay("kill", data);

        if (finalKill) {
            eliminate(victim, gp, killer);
        } else {
            int reduction = game.startedAt() <= 0 ? 0 : (int) ((System.currentTimeMillis() - game.startedAt()) / 480_000L);
            int seconds = Math.max(2, game.settings().respawnSeconds + game.events().respawnBonus() - reduction);
            gp.respawnAt(System.currentTimeMillis() + seconds * 1000L);
            game.sendKey(victim, "gui.game.combat.respawn", "seconds", seconds);
            game.plugin().tasks().later(1L, () -> {
                if (victim.isOnline()) {
                    victim.spigot().respawn();
                }
            });
        }
        game.checkEnd();
    }

    private Player resolveKiller(GamePlayer gp) {
        if (!gp.recentDamager()) {
            return null;
        }
        Player killer = Bukkit.getPlayer(gp.lastDamager());
        if (killer == null || killer.equals(Bukkit.getPlayer(gp.uuid()))) {
            return null;
        }
        return killer;
    }

    private void eliminate(Player victim, GamePlayer gp, Player killer) {
        gp.eliminated(true);
        gp.spectator(true);
        gp.alive(false);
        gp.respawnAt(0);
        GameTeam team = game.team(gp.team());
        game.sendKey(victim, "gui.game.combat.eliminated");
        if (team != null) {
            boolean anyAlive = false;
            for (UUID member : team.members()) {
                GamePlayer other = game.player(member);
                if (other != null && !other.eliminated()) {
                    anyAlive = true;
                    break;
                }
            }
            if (!anyAlive) {
                team.eliminated(true);
                game.broadcastKey("gui.game.combat.team-eliminated", "team", team.colored());
                game.plugin().tasks().later(20L, game::checkEnd);
            }
        }
        if (killer != null) {
            killer.playSound(killer.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.4f);
        }
        game.plugin().tasks().later(1L, () -> {
            if (victim.isOnline()) {
                victim.spigot().respawn();
            }
        });
    }

    public void handleRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp == null) {
            return;
        }
        if (gp.eliminated()) {
            player.setGameMode(GameMode.SPECTATOR);
            Location spectator = game.arena().spectatorLocation();
            if (spectator != null) {
                event.setRespawnLocation(spectator);
            }
            game.plugin().tasks().later(1L, () -> player.setGameMode(GameMode.SPECTATOR));
            return;
        }
        GameTeam team = game.team(gp.team());
        if (team != null && team.spawn() != null) {
            event.setRespawnLocation(team.spawn());
            game.plugin().tasks().later(1L, () -> {
                if (!player.isOnline()) {
                    return;
                }
                player.teleport(team.spawn());
                player.setGameMode(GameMode.SPECTATOR);
                player.setInvulnerable(true);
                player.sendActionBar(Text.c(game.message(player, "gui.game.combat.respawning")));
            });
        }
    }

    public void voidDeath(Player player) {
        GamePlayer gp = game.player(player.getUniqueId());
        if (gp == null || !gp.alive() || gp.spectator() || !game.state().active()) {
            return;
        }
        player.setHealth(0);
    }

    private void playKillEffect(Player killer, Player victim) {
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            if (api == null || api.killEffects() == null) {
                return;
            }
            boolean enabled = api.profiles().get(killer.getUniqueId()).settings.killEffectsEnabled;
            if (enabled) {
                api.killEffects().play(killer, victim);
            }
        } catch (Exception ignored) {
            // cosmetiques indisponibles
        }
    }

    /** Retour au jeu apres une reconnexion : restaure l'inventaire et la position. */
    public void restore(Player player, GamePlayer gp) {
        if (player == null || gp == null) {
            return;
        }
        gp.restoreSnapshot(player);
        player.setGameMode(GameMode.SURVIVAL);
        player.setInvulnerable(true);
        game.plugin().tasks().laterSeconds(2, () -> {
            if (player.isOnline()) {
                player.setInvulnerable(false);
            }
        });
        game.scoreboard().apply(player);
        game.sendKey(player, "gui.game.combat.reconnected");
    }

    public boolean stateAllowsCombat() {
        return game.state() == GameState.RUNNING || game.state() == GameState.DEATHMATCH;
    }
}
