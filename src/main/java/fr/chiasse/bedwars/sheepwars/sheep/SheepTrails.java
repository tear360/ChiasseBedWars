package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Cosmetiques SheepWars : trainee de lancement des moutons.
 *
 * La trainee choisie dans le profil (menu /cosmetics ou /sw cosmetics) est
 * appliquee uniquement si elle est autorisee par sheepwars.yml
 * (`cosmetics.trails`). Purement visuel : aucune influence sur les capacites.
 */
public final class SheepTrails {

    public static final String NONE = "NONE";

    private SheepTrails() {
    }

    /** Particule correspondant a une trainee, ou null pour NONE / inconnue. */
    public static Particle particleOf(String id) {
        if (id == null || id.isBlank() || id.equalsIgnoreCase(NONE)) {
            return null;
        }
        try {
            return switch (id.trim().toUpperCase(Locale.ROOT)) {
                case "FLAME" -> Particle.FLAME;
                case "HEART" -> Particle.HEART;
                case "NOTE" -> Particle.NOTE;
                case "SPARK" -> Particle.ELECTRIC_SPARK;
                case "CLOUD" -> Particle.CLOUD;
                case "SNOWFLAKE" -> Particle.SNOWFLAKE;
                case "END_ROD" -> Particle.END_ROD;
                default -> null;
            };
        } catch (Throwable throwable) {
            return null;
        }
    }

    /** Trainees proposees par la configuration du mode. */
    public static List<String> configured(SwSession session) {
        List<String> result = new ArrayList<>();
        for (String raw : session.config().trails()) {
            if (raw == null) {
                continue;
            }
            String id = raw.trim().toUpperCase(Locale.ROOT);
            if (id.isEmpty() || result.contains(id)) {
                continue;
            }
            if (id.equals(NONE) || particleOf(id) != null) {
                result.add(id);
            }
        }
        if (result.isEmpty()) {
            result.add(NONE);
        }
        return result;
    }

    /** Trainee effectivement appliquee au porteur d'un mouton. */
    public static String selected(SwSession session, SwPlayer owner) {
        if (session == null || owner == null) {
            return NONE;
        }
        try {
            PlayerProfile profile = session.plugin().profiles().get(owner.uuid(), owner.name());
            if (profile == null || profile.cosmetics == null || profile.cosmetics.particleTrail == null) {
                return NONE;
            }
            String id = profile.cosmetics.particleTrail.trim().toUpperCase(Locale.ROOT);
            if (id.isEmpty() || id.equals(NONE)) {
                return NONE;
            }
            for (String allowed : session.config().trails()) {
                if (allowed != null && allowed.trim().equalsIgnoreCase(id)) {
                    return id;
                }
            }
        } catch (Throwable ignored) {
            // profil indisponible : pas de trainee
        }
        return NONE;
    }

    /** Enregistre la trainee choisie ; renvoie false si elle n'est pas autorisee. */
    public static boolean select(SwSession session, Player player, String raw) {
        if (session == null || player == null || raw == null) {
            return false;
        }
        String id = raw.trim().toUpperCase(Locale.ROOT);
        boolean allowed = false;
        for (String candidate : session.config().trails()) {
            if (candidate != null && candidate.trim().equalsIgnoreCase(id)) {
                allowed = true;
                break;
            }
        }
        if (!allowed || (!id.equals(NONE) && particleOf(id) == null)) {
            return false;
        }
        PlayerProfile profile = session.plugin().profiles().get(player.getUniqueId(), player.getName());
        if (profile == null || profile.cosmetics == null) {
            return false;
        }
        profile.cosmetics.particleTrail = id;
        session.plugin().profiles().markDirty(profile);
        return true;
    }
}
