package fr.chiasse.bedwars.model;

/**
 * Template de map sauvegardé, réutilisable pour les parties futures.
 */
public class MapTemplate {

    public String name;
    public String theme = ThemeId.MEDIEVAL.name();
    public String mode = GameModeType.SOLO.name();
    public long seed;
    public int variant;
    public long createdAt = System.currentTimeMillis();
    public long lastPlayed;
    public int plays;
    public String author = "generateur";
    public String description = "";
    public Arena arena;
    public String sourceWorld;
    public boolean favorite;

    public MapTemplate() {
    }

    public MapTemplate(String name, Arena arena) {
        this.name = name;
        this.arena = arena;
        this.theme = arena.theme;
        this.mode = arena.mode;
        this.seed = arena.seed;
        this.variant = arena.variant;
        this.sourceWorld = arena.world;
    }

    public ThemeId themeId() {
        return ThemeId.parse(theme);
    }

    public GameModeType gameMode() {
        return GameModeType.parse(mode);
    }
}
