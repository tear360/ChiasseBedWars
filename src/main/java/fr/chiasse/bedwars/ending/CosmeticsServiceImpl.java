package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.CosmeticsService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.KillEffectType;
import fr.chiasse.bedwars.model.VictoryAnimation;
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

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sélection et application des cosmetiques (effets d'élimination, animations de
 * victoire, trails, titres).
 */
public final class CosmeticsServiceImpl implements CosmeticsService {

    private final ChiasseBedWars plugin;
    private final KillEffectServiceImpl killEffects;
    private final Set<String> trailIds = new LinkedHashSet<>(java.util.List.of(
            "NONE", "FLAME", "HEART", "NOTE", "SPARK", "CLOUD"));
    private final Map<UUID, Long> lastPreview = new ConcurrentHashMap<>();

    public CosmeticsServiceImpl(ChiasseBedWars plugin, KillEffectServiceImpl killEffects) {
        this.plugin = plugin;
        this.killEffects = killEffects;
    }

    @Override
    public void openMenu(Player viewer) {
        if (viewer == null) {
            return;
        }
        new CosmeticsMenu(plugin, this, viewer.getUniqueId()).open(viewer);
    }

    @Override
    public KillEffectType killEffect(UUID player) {
        PlayerProfile profile = profile(player);
        return profile == null ? KillEffectType.NONE : profile.cosmetics.killEffectType();
    }

    @Override
    public void playVictoryAnimation(Player player, GameSummary summary) {
        if (player == null || player.getWorld() == null) {
            return;
        }
        PlayerProfile profile = profile(player.getUniqueId());
        if (profile == null) {
            return;
        }
        VictoryAnimation animation = profile.cosmetics.victoryAnimationType();
        if (!profile.settings.animation(animation)) {
            return;
        }
        Location location = player.getLocation().add(0, 1, 0);
        World world = player.getWorld();
        try {
            if (animation == VictoryAnimation.FIREWORKS && profile.settings.fireworksEnabled) {
                Firework firework = world.spawn(location, Firework.class);
                FireworkMeta meta = firework.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder().withColor(Color.YELLOW).with(FireworkEffect.Type.STAR)
                        .flicker(true).trail(true).build());
                meta.setPower(0);
                firework.setFireworkMeta(meta);
                firework.detonate();
            } else {
                world.spawnParticle(Particle.HAPPY_VILLAGER, location, 30, 1.0, 1.0, 1.0, 0.02);
                world.spawnParticle(Particle.END_ROD, location, 15, 0.8, 0.8, 0.8, 0.02);
            }
            if (profile.settings.soundsEnabled) {
                player.playSound(location, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.3f);
            }
        } catch (Exception exception) {
            plugin.getLogger().fine("Animation de victoire indisponible : " + exception.getMessage());
        }
    }

    @Override
    public boolean unlocked(UUID player, String cosmeticId) {
        return killEffects.unlocked(player, cosmeticId);
    }

    @Override
    public boolean unlock(UUID player, String cosmeticId) {
        PlayerProfile profile = profile(player);
        if (profile == null || cosmeticId == null || profile.cosmetics.unlocked(cosmeticId)) {
            return false;
        }
        profile.cosmetics.unlock(cosmeticId);
        dirty(profile);
        Player online = player == null ? null : org.bukkit.Bukkit.getPlayer(player);
        if (online != null) {
            plugin.messages().send(online, "cosmetics.unlocked", "name", cosmeticId);
        }
        return true;
    }

    // ---- actions du menu ----

    public boolean selectKillEffect(UUID player, KillEffectType type) {
        PlayerProfile profile = profile(player);
        if (profile == null || type == null) {
            return false;
        }
        if (!killEffects.unlocked(player, "kill_effect:" + type.name())) {
            return false;
        }
        profile.cosmetics.killEffect = type.name();
        dirty(profile);
        return true;
    }

    public boolean selectVictoryAnimation(UUID player, VictoryAnimation animation) {
        PlayerProfile profile = profile(player);
        if (profile == null || animation == null) {
            return false;
        }
        profile.cosmetics.victoryAnimation = animation.name();
        dirty(profile);
        return true;
    }

    public boolean toggleAnimation(UUID player, VictoryAnimation animation) {
        PlayerProfile profile = profile(player);
        if (profile == null || animation == null) {
            return false;
        }
        boolean current = profile.settings.animation(animation);
        profile.settings.setAnimation(animation, !current);
        dirty(profile);
        return !current;
    }

    public boolean selectTrail(UUID player, String trail) {
        PlayerProfile profile = profile(player);
        if (profile == null || trail == null || !trailIds.contains(trail)) {
            return false;
        }
        profile.cosmetics.particleTrail = trail;
        dirty(profile);
        return true;
    }

    public Set<String> trails() {
        return trailIds;
    }

    public void preview(Player viewer, KillEffectType type) {
        if (viewer == null || type == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastPreview.get(viewer.getUniqueId());
        if (last != null && now - last < 1200) {
            return;
        }
        lastPreview.put(viewer.getUniqueId(), now);
        killEffects.playAt(viewer.getLocation(), type, true);
    }

    public PlayerProfile profile(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            return api == null || api.profiles() == null ? null : api.profiles().get(uuid);
        } catch (Exception exception) {
            return null;
        }
    }

    private void dirty(PlayerProfile profile) {
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            if (api != null && api.profiles() != null) {
                api.profiles().markDirty(profile);
                api.profiles().save(profile);
            }
        } catch (Exception ignored) {
            // persistance indisponible
        }
    }
}
