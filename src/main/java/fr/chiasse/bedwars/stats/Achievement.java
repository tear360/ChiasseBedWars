package fr.chiasse.bedwars.stats;

import org.bukkit.Material;

/**
 * Succès permanents du joueur.
 */
public class Achievement {

    public final String id;
    public final String display;
    public final String description;
    public final long xp;
    public final long coins;
    public final Material icon;
    public final boolean rare;

    public Achievement(String id, String display, String description, long xp, long coins, Material icon, boolean rare) {
        this.id = id;
        this.display = display;
        this.description = description;
        this.xp = xp;
        this.coins = coins;
        this.icon = icon;
        this.rare = rare;
    }
}
