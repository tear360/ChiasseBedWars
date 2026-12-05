package fr.chiasse.bedwars.data;

import fr.chiasse.bedwars.model.KillEffectType;
import fr.chiasse.bedwars.model.VictoryAnimation;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Cosmetiques débloqués et selectionnés par le joueur.
 */
public class Cosmetics {

    public String killEffect = KillEffectType.NONE.name();
    public String victoryAnimation = VictoryAnimation.PARTICLES.name();
    public String particleTrail = "NONE";
    public String banner = "NONE";
    public String title = "NONE";
    public String badge = "NONE";
    public Set<String> unlocked = new LinkedHashSet<>();

    public KillEffectType killEffectType() {
        return KillEffectType.parse(killEffect);
    }

    public VictoryAnimation victoryAnimationType() {
        return VictoryAnimation.parse(victoryAnimation);
    }

    public boolean unlocked(String cosmeticId) {
        return unlocked.contains(cosmeticId);
    }

    public void unlock(String cosmeticId) {
        unlocked.add(cosmeticId);
    }
}
