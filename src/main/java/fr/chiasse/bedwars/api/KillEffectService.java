package fr.chiasse.bedwars.api;

import org.bukkit.entity.Player;

/**
 * Effets d'élimination cosmétiques.
 */
public interface KillEffectService {

    void play(Player killer, Player victim);

    void playAt(org.bukkit.Location location, fr.chiasse.bedwars.model.KillEffectType effect, boolean sounds);
}
