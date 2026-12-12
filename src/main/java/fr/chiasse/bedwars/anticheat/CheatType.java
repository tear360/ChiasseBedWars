package fr.chiasse.bedwars.anticheat;

/**
 * Controles anti-triche. Chaque type porte le nom affiche au staff et indique
 * s'il doit replacer le joueur a sa derniere position sure (setback).
 */
public enum CheatType {

    FLY("fly", "Fly", true),
    SPEED("speed", "Speed", true),
    TIMER("timer", "Timer", true),
    NOFALL("nofall", "NoFall", true),
    REACH("reach", "Reach", false),
    AUTOCLICKER("autoclicker", "AutoClicker", false),
    FASTPLACE("fastplace", "FastPlace", false),
    FASTBREAK("fastbreak", "FastBreak", false);

    private final String key;
    private final String display;
    private final boolean setback;

    CheatType(String key, String display, boolean setback) {
        this.key = key;
        this.display = display;
        this.setback = setback;
    }

    /** Cle utilisee dans anticheat.yml. */
    public String key() {
        return key;
    }

    /** Nom lisible dans les alertes staff. */
    public String display() {
        return display;
    }

    public boolean setback() {
        return setback;
    }
}
