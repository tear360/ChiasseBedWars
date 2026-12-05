package fr.chiasse.bedwars.data;

import fr.chiasse.bedwars.model.VictoryAnimation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Préférences individuelles (animations activables indépendamment).
 */
public class PlayerSettings {

    public boolean killEffectsEnabled = true;
    public boolean particlesEnabled = true;
    public boolean fireworksEnabled = true;
    public boolean soundsEnabled = true;
    public boolean scoreboardEnabled = true;
    public boolean chatMessages = true;
    public boolean partyInvites = true;
    public boolean friendRequests = true;
    public boolean lobbyAnnouncements = true;
    public boolean spectatorCamera = true;
    /** Code de la langue choisie (fr, en, de, es, it, ru) ; vide = langue du serveur. */
    public String language = "";
    public Map<String, Boolean> animationToggles = new LinkedHashMap<>();

    public boolean animation(VictoryAnimation animation) {
        Boolean value = animationToggles.get(animation.name());
        return value == null ? animation.defaultEnabled() : value;
    }

    public void setAnimation(VictoryAnimation animation, boolean enabled) {
        animationToggles.put(animation.name(), enabled);
    }
}
