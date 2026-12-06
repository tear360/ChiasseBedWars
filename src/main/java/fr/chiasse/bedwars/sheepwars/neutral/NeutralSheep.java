package fr.chiasse.bedwars.sheepwars.neutral;

import fr.chiasse.bedwars.NamespacedKeys;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Moutons neutres de l'ile centrale : pacifiques, recuperables, ils donnent un
 * mouton supplementaire ou un bonus temporaire puis reapparaissent.
 */
public final class NeutralSheep {

    private final SwSession session;
    private final Random random = new Random();
    private final List<Sheep> entities = new ArrayList<>();
    private final Map<Integer, Long> respawnAt = new HashMap<>();
    private final Map<Integer, UUID> padOccupant = new HashMap<>();
    private long lastSpawnAt;

    public NeutralSheep(SwSession session) {
        this.session = session;
    }

    public void refillAll() {
        if (!session.config().neutralEnabled()) {
            return;
        }
        lastSpawnAt = System.currentTimeMillis();
        // Un seul mouton au depart : les autres apparaissent au rythme de
        // `neutral-sheep.interval`, ce qui rend le centre progressivement
        // attractif au lieu d'etre sature des la premiere seconde.
        if (session.config().neutralMax() > 0) {
            int first = freePad();
            if (first >= 0) {
                spawn(first);
            }
        }
    }

    public void tick(long now) {
        if (!session.config().neutralEnabled()) {
            return;
        }
        entities.removeIf(entity -> !entity.isValid());
        padOccupant.entrySet().removeIf(entry -> {
            Sheep sheep = sheep(entry.getValue());
            return sheep == null || !sheep.isValid();
        });
        // Apparition periodique : un pad libre toutes les `interval` secondes,
        // sans jamais depasser `max` moutons neutres simultanes.
        long interval = session.config().neutralIntervalSeconds() * 1000L;
        if (now - lastSpawnAt >= interval && entities.size() < session.config().neutralMax()) {
            int free = freePad();
            if (free >= 0 && spawn(free)) {
                lastSpawnAt = now;
            }
        }
        for (Map.Entry<Integer, Long> entry : new ArrayList<>(respawnAt.entrySet())) {
            if (entry.getValue() > now) {
                continue;
            }
            respawnAt.remove(entry.getKey());
            if (entities.size() >= session.config().neutralMax()) {
                continue;
            }
            spawn(entry.getKey());
        }
    }

    private int freePad() {
        int pads = session.arena().neutralSpawns.size();
        for (int i = 0; i < pads; i++) {
            if (!padOccupant.containsKey(i)) {
                return i;
            }
        }
        return -1;
    }

    private Sheep sheep(UUID uuid) {
        for (Sheep entity : entities) {
            if (entity.getUniqueId().equals(uuid)) {
                return entity;
            }
        }
        return null;
    }

    private boolean spawn(int pad) {
        Location location = session.neutralPad(pad);
        if (location == null || location.getWorld() == null || padOccupant.containsKey(pad)) {
            return false;
        }
        Location target = location.clone().add(0, 0.6, 0);
        try {
            Sheep sheep = location.getWorld().spawn(target, Sheep.class);
            sheep.setColor(randomColor());
            sheep.setAdult();
            sheep.setAI(true);
            sheep.setSilent(true);
            sheep.setGlowing(true);
            sheep.setCustomName(Text.strip("&f&lMouton neutre &7- &eclic droit"));
            sheep.setCustomNameVisible(true);
            sheep.setPersistent(false);
            sheep.setRemoveWhenFarAway(false);
            sheep.setBreed(false);
            sheep.getPersistentDataContainer().set(NamespacedKeys.SW_NEUTRAL, PersistentDataType.STRING,
                    String.valueOf(pad));
            entities.add(sheep);
            padOccupant.put(pad, sheep.getUniqueId());
            location.getWorld().spawnParticle(Particle.CLOUD, target, 12, 0.4, 0.4, 0.4, 0.02);
            return true;
        } catch (Throwable throwable) {
            session.plugin().getLogger().warning("Mouton neutre impossible: " + throwable.getMessage());
            return false;
        }
    }

    private DyeColor randomColor() {
        DyeColor[] colors = {DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.PINK, DyeColor.YELLOW};
        return colors[random.nextInt(colors.length)];
    }

    /** Recuperation par clic droit ; renvoie true si l'entite etait un mouton neutre. */
    public boolean capture(Player player, org.bukkit.entity.Entity entity) {
        if (!(entity instanceof Sheep sheep) || !sheep.getPersistentDataContainer()
                .has(NamespacedKeys.SW_NEUTRAL, PersistentDataType.STRING)) {
            return false;
        }
        SwPlayer swPlayer = session.player(player.getUniqueId());
        if (swPlayer == null || !swPlayer.alive() || session.state() != SwSession.State.PLAYING) {
            return false;
        }
        if (!session.players().containsKey(player.getUniqueId())) {
            return false;
        }
        String raw = sheep.getPersistentDataContainer().get(NamespacedKeys.SW_NEUTRAL, PersistentDataType.STRING);
        int pad = 0;
        try {
            pad = Integer.parseInt(raw == null ? "0" : raw);
        } catch (NumberFormatException ignored) {
            // pad inconnu : on prend le premier
        }
        entities.remove(sheep);
        padOccupant.remove(pad, sheep.getUniqueId());
        sheep.remove();
        swPlayer.addNeutral();
        respawnAt.put(pad, System.currentTimeMillis() + session.config().neutralRespawnSeconds() * 1000L);

        if (random.nextDouble() < 0.6) {
            session.grantSheep(swPlayer, 1 + random.nextInt(2), true);
        } else {
            PotionEffectType type = random.nextBoolean() ? PotionEffectType.SPEED : PotionEffectType.REGENERATION;
            session.boost(player, type, 200, 0);
            session.messageTo(player, "sw.neutral.bonus");
        }
        session.replays().recordNeutral(session, swPlayer, "capture");
        player.playSound(player.getLocation(), Sound.ENTITY_SHEEP_SHEAR, 1f, 1.2f);
        player.getWorld().spawnParticle(Particle.HEART, player.getLocation(), 10, 0.4, 0.6, 0.4, 0.02);
        return true;
    }

    public int count() {
        entities.removeIf(entity -> !entity.isValid());
        return entities.size();
    }

    public void clear() {
        for (Sheep sheep : entities) {
            if (sheep.isValid()) {
                sheep.remove();
            }
        }
        entities.clear();
        padOccupant.clear();
        respawnAt.clear();
    }

}
