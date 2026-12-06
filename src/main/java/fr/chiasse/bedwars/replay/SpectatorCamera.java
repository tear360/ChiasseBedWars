package fr.chiasse.bedwars.replay;

import net.kyori.adventure.text.Component;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Caméra spectateur réutilisable : caméra libre, suivi de joueur et
 * changements de perspective. Utilisée par les replays et par les
 * spectateurs de parties.
 */
public final class SpectatorCamera {

    public enum Mode {
        FREE("Caméra libre"),
        FOLLOW("Suivi de joueur"),
        FIRST_PERSON("Première personne"),
        THIRD_PERSON("Troisième personne");

        private final String display;

        Mode(String display) {
            this.display = display;
        }

        public String display() {
            return display;
        }

        public Mode next() {
            Mode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    private final Map<UUID, Double> speeds = new HashMap<>();
    private final Map<UUID, UUID> targets = new HashMap<>();

    /** Passe le joueur en caméra libre (spectateur). */
    public void free(Player player) {
        if (player == null) {
            return;
        }
        player.setGameMode(GameMode.SPECTATOR);
        player.setSpectatorTarget(null);
        player.setAllowFlight(true);
        player.setFlying(true);
        targets.remove(player.getUniqueId());
        applySpeed(player);
        player.sendActionBar(Text.c(tr(player, "gui.replay.camera.action.free")));
    }

    /** Suit une entité (joueur ou PNJ de replay). */
    public boolean follow(Player player, UUID targetId) {
        if (player == null || targetId == null) {
            return false;
        }
        Entity entity = player.getWorld().getEntities().stream()
                .filter(candidate -> candidate.getUniqueId().equals(targetId))
                .findFirst()
                .orElse(null);
        if (entity == null) {
            player.sendActionBar(Text.c(tr(player, "gui.replay.camera.action.target-missing")));
            return false;
        }
        player.setGameMode(GameMode.SPECTATOR);
        player.setSpectatorTarget(entity);
        targets.put(player.getUniqueId(), targetId);
        player.sendActionBar(Text.c(tr(player, "gui.replay.camera.action.following", "name", entity.getName())));
        return true;
    }

    public boolean follow(Player player, Entity entity) {
        if (player == null || entity == null) {
            return false;
        }
        player.setGameMode(GameMode.SPECTATOR);
        player.setSpectatorTarget(entity);
        targets.put(player.getUniqueId(), entity.getUniqueId());
        return true;
    }

    /** Cible suivante dans une collection d'identifiants. */
    public UUID nextTarget(Player player, Collection<UUID> candidates) {
        if (player == null || candidates == null || candidates.isEmpty()) {
            return null;
        }
        List<UUID> list = List.copyOf(candidates);
        UUID current = targets.get(player.getUniqueId());
        int index = current == null ? -1 : indexOf(list, current);
        UUID next = list.get((index + 1) % list.size());
        targets.put(player.getUniqueId(), next);
        follow(player, next);
        return next;
    }

    private int indexOf(List<UUID> list, UUID value) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).equals(value)) {
                return i;
            }
        }
        return -1;
    }

    /** Vitesse de déplacement, 1.0 = vitesse spectateur par défaut. */
    public void setSpeed(Player player, double multiplier) {
        if (player == null) {
            return;
        }
        speeds.put(player.getUniqueId(), Math.max(0.2, Math.min(4.0, multiplier)));
        applySpeed(player);
        player.sendActionBar(Text.c(tr(player, "gui.replay.camera.action.speed",
                "speed", String.format("%.1f", multiplier))));
    }

    public double speed(Player player) {
        return speeds.getOrDefault(player.getUniqueId(), 1.0);
    }

    private void applySpeed(Player player) {
        float base = 0.05f;
        float value = (float) (base * speeds.getOrDefault(player.getUniqueId(), 1.0));
        player.setFlySpeed(Math.max(-1f, Math.min(1f, value)));
        player.setWalkSpeed(Math.max(-1f, Math.min(1f, value)));
    }

    public Mode modeOf(Player player) {
        if (player == null) {
            return Mode.FREE;
        }
        if (player.getGameMode() != GameMode.SPECTATOR) {
            return Mode.FREE;
        }
        Entity target = player.getSpectatorTarget();
        if (target == null) {
            return Mode.FREE;
        }
        return Mode.FOLLOW;
    }

    public void firstPerson(Player player) {
        if (player == null) {
            return;
        }
        player.setGameMode(GameMode.SPECTATOR);
        Entity target = player.getSpectatorTarget();
        if (target != null) {
            player.setSpectatorTarget(target);
        }
        player.sendActionBar(Text.c(tr(player, "gui.replay.camera.action.first")));
    }

    public void thirdPerson(Player player) {
        if (player == null) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setSpectatorTarget(null);
        }
        player.setAllowFlight(true);
        player.setFlying(true);
        player.sendActionBar(Text.c(tr(player, "gui.replay.camera.action.third")));
    }

    /** Quitte le mode spectateur. */
    public void release(Player player) {
        if (player == null) {
            return;
        }
        player.setSpectatorTarget(null);
        targets.remove(player.getUniqueId());
        speeds.remove(player.getUniqueId());
    }

    public UUID target(UUID viewer) {
        return targets.get(viewer);
    }

    public void clear() {
        speeds.clear();
        targets.clear();
    }

    public Component modeLabel(Mode mode) {
        return Text.c(tr(null, "gui.replay.camera.action.label", "mode", mode.display()));
    }

    /** Texte traduit dans la langue du joueur (langue par defaut si null). */
    private static String tr(Player player, String key, Object... placeholders) {
        fr.chiasse.bedwars.ChiasseBedWars plugin = fr.chiasse.bedwars.ChiasseBedWars.get();
        if (plugin == null || plugin.messages() == null) {
            return key;
        }
        fr.chiasse.bedwars.i18n.Language language = player == null
                ? plugin.messages().defaultLanguage()
                : plugin.messages().languageOf(player);
        return plugin.messages().get(language, key, placeholders);
    }
}
