package fr.chiasse.bedwars.sheepwars.magic;

import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.game.SwTeam;
import fr.chiasse.bedwars.sheepwars.map.SwMagicWoolSpot;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Laines magiques d'une partie : un bloc = un bonus d'equipe, avec
 * reapparition, effets visuels et messages.
 */
public final class MagicWools {

    private final SwSession session;
    private final Random random = new Random();
    private final Map<Location, Long> respawnAt = new HashMap<>();
    private final Map<Location, SwMagicWoolSpot> spots = new HashMap<>();
    private final Map<Location, Boolean> active = new HashMap<>();

    public MagicWools(SwSession session) {
        this.session = session;
        for (SwMagicWoolSpot spot : session.arena().magicWools) {
            Location location = spot.location == null ? null : spot.location.toLocation(session.arena().bukkitWorld());
            if (location == null) {
                continue;
            }
            spots.put(location.getBlock().getLocation(), spot);
            active.put(location.getBlock().getLocation(), true);
        }
    }

    public void refillAll() {
        if (!session.config().magicWoolEnabled()) {
            return;
        }
        for (Map.Entry<Location, SwMagicWoolSpot> entry : spots.entrySet()) {
            place(entry.getKey(), entry.getValue());
            active.put(entry.getKey(), true);
            respawnAt.remove(entry.getKey());
        }
    }

    public void tick(long now) {
        if (!session.config().magicWoolEnabled()) {
            return;
        }
        for (Map.Entry<Location, Long> entry : new ArrayList<>(respawnAt.entrySet())) {
            if (entry.getValue() > now) {
                continue;
            }
            Location location = entry.getKey();
            SwMagicWoolSpot spot = spots.get(location);
            respawnAt.remove(location);
            if (spot == null) {
                continue;
            }
            place(location, spot);
            active.put(location, true);
            spawnRing(location, Particle.END_ROD);
            location.getWorld().playSound(location, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 1.4f);
        }
    }

    /** Active la laine la plus proche du point d'impact, si elle est disponible. */
    public boolean tryActivate(Location at, SwPlayer activator) {
        if (!session.config().magicWoolEnabled() || at == null || activator == null) {
            return false;
        }
        Location best = null;
        double bestDistance = 2.6;
        for (Map.Entry<Location, SwMagicWoolSpot> entry : spots.entrySet()) {
            if (!Boolean.TRUE.equals(active.get(entry.getKey()))) {
                continue;
            }
            Location location = entry.getKey().clone().add(0.5, 0.5, 0.5);
            if (location.getWorld() != at.getWorld()) {
                continue;
            }
            double distance = location.distance(at);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entry.getKey();
            }
        }
        if (best == null) {
            return false;
        }
        return activate(best, activator);
    }

    public boolean activate(Location block, SwPlayer activator) {
        Location key = block.getBlock().getLocation();
        SwMagicWoolSpot spot = spots.get(key);
        if (spot == null || !Boolean.TRUE.equals(active.get(key))) {
            return false;
        }
        String bonus = normalize(spot.bonus);
        if (bonus.equals("WHITE")) {
            bonus = randomBonus();
        }
        active.put(key, false);
        block.getBlock().setType(org.bukkit.Material.AIR, false);
        respawnAt.put(key, System.currentTimeMillis()
                + Math.max(5, spot.respawnSeconds) * 1000L);
        apply(bonus, activator);
        activator.addMagicWool();
        PlayerProfile profile = session.plugin().profiles().get(activator.uuid(), activator.name());
        if (profile != null) {
            session.plugin().profiles().markDirty(profile);
        }
        session.replays().recordMagicWool(session, activator, bonus);
        spawnRing(block.clone().add(0.5, 0.5, 0.5), Particle.FLAME);
        block.getWorld().playSound(block, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.3f);
        return true;
    }

    private void apply(String bonus, SwPlayer activator) {
        SwTeam team = teamOf(activator);
        String key = "sw.magic." + bonus.toLowerCase();
        for (Player member : teamMembers(team)) {
            switch (bonus) {
                case "RED" -> member.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        PotionEffectType.STRENGTH, 300, 0, false, true, true));
                case "GREEN" -> member.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        PotionEffectType.REGENERATION, 200, 1, false, true, true));
                case "BLUE" -> member.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        PotionEffectType.RESISTANCE, 240, 1, false, true, true));
                case "YELLOW" -> member.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        PotionEffectType.SPEED, 300, 1, false, true, true));
                case "PURPLE" -> {
                    SwPlayer swMember = session.player(member.getUniqueId());
                    if (swMember != null) {
                        session.grantSheep(swMember, 2, true);
                    }
                }
                default -> {
                }
            }
            session.messageTo(member, key);
            member.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, member.getLocation(), 16, 0.5, 0.6, 0.5, 0.02);
        }
        SwTeam self = team;
        if (self != null) {
            session.broadcast("sw.magic.team", "team", self.colored(),
                    "bonus", session.plugin().messages().get(key));
        }
    }

    private SwTeam teamOf(SwPlayer player) {
        return session.teams().get(player.team());
    }

    private java.util.List<Player> teamMembers(SwTeam team) {
        java.util.List<Player> members = new ArrayList<>();
        if (team == null) {
            return members;
        }
        for (java.util.UUID uuid : team.members()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                members.add(player);
            }
        }
        return members;
    }

    private String randomBonus() {
        String[] values = {"RED", "GREEN", "BLUE", "YELLOW", "PURPLE"};
        return values[random.nextInt(values.length)];
    }

    private static String normalize(String bonus) {
        if (bonus == null) {
            return "WHITE";
        }
        String upper = bonus.toUpperCase();
        return switch (upper) {
            case "RED", "GREEN", "BLUE", "YELLOW", "PURPLE", "WHITE" -> upper;
            default -> "WHITE";
        };
    }

    private void place(Location location, SwMagicWoolSpot spot) {
        try {
            location.getBlock().setBlockData(
                    SwMapGenerator.woolMaterial(spot.bonus).createBlockData(), false);
        } catch (Throwable ignored) {
            // chunk decharge
        }
    }

    private void spawnRing(Location location, Particle particle) {
        try {
            location.getWorld().spawnParticle(particle, location, 30, 0.7, 0.7, 0.7, 0.05);
        } catch (Throwable ignored) {
            // particule indisponible
        }
    }

    public int remaining() {
        int count = 0;
        for (Boolean value : active.values()) {
            if (Boolean.TRUE.equals(value)) {
                count++;
            }
        }
        return count;
    }

    public int total() {
        return spots.size();
    }

    public void clear() {
        for (Location location : spots.keySet()) {
            try {
                location.getBlock().setType(org.bukkit.Material.AIR, false);
            } catch (Throwable ignored) {
                // monde deja decharge
            }
        }
        active.clear();
        respawnAt.clear();
    }
}
