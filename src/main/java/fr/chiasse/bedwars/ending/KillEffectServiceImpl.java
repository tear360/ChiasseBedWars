package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.KillEffectService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.KillEffectType;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Animations jouées lorsqu'un joueur élimine quelqu'un. Chaque effet est borné
 * en particules et en durée pour ne pas impacter les performances.
 */
public final class KillEffectServiceImpl implements KillEffectService {

    private final ChiasseBedWars plugin;
    private final Set<BukkitTask> tasks = ConcurrentHashMap.newKeySet();

    public KillEffectServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public void play(Player killer, Player victim) {
        if (victim == null) {
            return;
        }
        PlayerProfile profile = killer == null ? null : profile(killer.getUniqueId());
        KillEffectType effect = profile == null ? KillEffectType.NONE : profile.cosmetics.killEffectType();
        boolean sounds = profile == null || profile.settings.soundsEnabled;
        if (profile != null && !profile.settings.killEffectsEnabled) {
            return;
        }
        if (profile != null && !unlocked(killer.getUniqueId(), "kill_effect:" + effect.name())) {
            effect = KillEffectType.NONE;
        }
        playAt(victim.getLocation(), effect, sounds);
    }

    @Override
    public void playAt(Location location, KillEffectType effect, boolean sounds) {
        if (location == null || effect == null || effect == KillEffectType.NONE) {
            return;
        }
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        Location center = location.clone().add(0, 1, 0);
        try {
            switch (effect) {
                case LIGHTNING -> {
                    world.strikeLightningEffect(location);
                    burst(world, Particle.ELECTRIC_SPARK, center, 25, 0.6);
                    if (sounds) {
                        play(world, location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1.2f);
                    }
                }
                case BLOOD -> {
                    world.spawnParticle(Particle.DUST, center, 30, 0.5, 0.6, 0.5, 0.02,
                            new Particle.DustOptions(Color.fromRGB(150, 10, 10), 1.4f));
                    burst(world, Particle.CRIT, center, 12, 0.4);
                    if (sounds) {
                        play(world, location, Sound.ENTITY_PLAYER_HURT, 0.7f, 0.6f);
                    }
                }
                case FIREWORK -> {
                    firework(world, center, Color.FUCHSIA);
                    if (sounds) {
                        play(world, location, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8f, 1.1f);
                    }
                }
                case SOULS -> {
                    repeating(world, center, Particle.SOUL, 3, 8);
                    if (sounds) {
                        play(world, location, Sound.PARTICLE_SOUL_ESCAPE, 0.8f, 0.7f);
                    }
                }
                case SNOW -> {
                    burst(world, Particle.SNOWFLAKE, center, 40, 1.0);
                    if (sounds) {
                        play(world, location, Sound.BLOCK_SNOW_BREAK, 0.9f, 1.1f);
                    }
                }
                case TORNADO -> tornado(world, center);
                case HEARTS -> {
                    burst(world, Particle.HEART, center, 18, 0.7);
                    if (sounds) {
                        play(world, location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.6f);
                    }
                }
                case MELODY -> {
                    burst(world, Particle.NOTE, center, 20, 0.8);
                    if (sounds) {
                        for (int i = 0; i < 3; i++) {
                            final float pitch = 1.0f + i * 0.25f;
                            plugin.tasks().later(i * 4L, () ->
                                    play(world, location, Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, pitch));
                        }
                    }
                }
                case FLAME -> {
                    column(world, center, Particle.FLAME);
                    if (sounds) {
                        play(world, location, Sound.ITEM_FIRECHARGE_USE, 0.8f, 1.0f);
                    }
                }
                case VOID -> {
                    burst(world, Particle.PORTAL, center, 35, 1.0);
                    burst(world, Particle.END_ROD, center, 10, 0.5);
                    if (sounds) {
                        play(world, location, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 0.6f);
                    }
                }
                case TOTEM -> {
                    burst(world, Particle.TOTEM_OF_UNDYING, center, 30, 0.9);
                    if (sounds) {
                        play(world, location, Sound.ITEM_TOTEM_USE, 0.7f, 1.2f);
                    }
                }
                default -> {
                }
            }
        } catch (Exception exception) {
            plugin.getLogger().fine("Effet d'élimination " + effect + " indisponible : " + exception.getMessage());
        }
    }

    private void burst(World world, Particle particle, Location location, int count, double spread) {
        world.spawnParticle(particle, location, count, spread, spread, spread, 0.02);
    }

    private void repeating(World world, Location location, Particle particle, int iterations, int perTick) {
        for (int i = 0; i < iterations; i++) {
            final int step = i;
            BukkitTask task = plugin.tasks().later(i * 6L, () ->
                    world.spawnParticle(particle, location.clone().add(0, step * 0.4, 0),
                            perTick, 0.5, 0.3, 0.5, 0.01));
            track(task);
        }
    }

    private void column(World world, Location location, Particle particle) {
        for (int i = 0; i < 6; i++) {
            final int step = i;
            BukkitTask task = plugin.tasks().later(i * 2L, () ->
                    world.spawnParticle(particle, location.clone().add(0, step * 0.5, 0),
                            8, 0.35, 0.1, 0.35, 0.01));
            track(task);
        }
    }

    private void tornado(World world, Location location) {
        for (int step = 0; step < 8; step++) {
            final int index = step;
            BukkitTask task = plugin.tasks().later(step * 2L, () -> {
                double angle = index * 0.8;
                double radius = 0.4 + index * 0.12;
                for (int arm = 0; arm < 3; arm++) {
                    double a = angle + arm * (2 * Math.PI / 3);
                    Location point = location.clone().add(Math.cos(a) * radius, index * 0.25, Math.sin(a) * radius);
                    world.spawnParticle(Particle.CLOUD, point, 4, 0.05, 0.05, 0.05, 0.02);
                }
            });
            track(task);
        }
        BukkitTask sound = plugin.tasks().later(2, () ->
                play(world, location, Sound.ENTITY_BREEZE_WIND_BURST, 0.6f, 1.4f));
        track(sound);
    }

    private void firework(World world, Location location, Color color) {
        try {
            Firework firework = world.spawn(location, Firework.class);
            FireworkMeta meta = firework.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .withColor(color)
                    .withFade(Color.AQUA)
                    .with(FireworkEffect.Type.BALL)
                    .trail(true)
                    .build());
            meta.setPower(0);
            firework.setFireworkMeta(meta);
            firework.detonate();
        } catch (Exception exception) {
            burst(world, Particle.FIREWORK, location, 25, 0.8);
        }
    }

    private void play(World world, Location location, Sound sound, float volume, float pitch) {
        if (world == null || location == null) {
            return;
        }
        world.playSound(location, sound, volume, pitch);
    }

    private void track(BukkitTask task) {
        if (task != null) {
            tasks.add(task);
        }
    }

    private PlayerProfile profile(UUID uuid) {
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            return api == null || api.profiles() == null ? null : api.profiles().get(uuid);
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * Un effet est disponible si le joueur l'a débloqué ou si son niveau atteint
     * le palier requis.
     */
    public boolean unlocked(UUID uuid, String cosmeticId) {
        PlayerProfile profile = uuid == null ? null : profile(uuid);
        if (profile == null) {
            return false;
        }
        if (profile.cosmetics.unlocked(cosmeticId)) {
            return true;
        }
        if (cosmeticId.startsWith("kill_effect:")) {
            KillEffectType type = KillEffectType.parse(cosmeticId.substring("kill_effect:".length()));
            return profile.level >= type.requiredLevel();
        }
        return false;
    }

    public void cleanup() {
        for (BukkitTask task : tasks) {
            if (task != null) {
                task.cancel();
            }
        }
        tasks.clear();
    }
}
