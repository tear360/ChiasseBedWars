package fr.chiasse.bedwars.model;

/**
 * Cycle de vie d'une partie.
 */
public enum GameState {

    WAITING("En attente", "&a"),
    STARTING("Démarrage", "&e"),
    RUNNING("En cours", "&c"),
    DEATHMATCH("Mort subite", "&4"),
    ENDING("Fin de partie", "&6"),
    RESETTING("Réinitialisation", "&7"),
    STOPPED("Arrêtée", "&8");

    private final String display;
    private final String color;

    GameState(String display, String color) {
        this.display = display;
        this.color = color;
    }

    public String display() {
        return display;
    }

    public String colored() {
        return color + display;
    }

    public boolean active() {
        return this == RUNNING || this == DEATHMATCH;
    }

    public boolean joinable() {
        return this == WAITING || this == STARTING;
    }
}
