package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.model.SerializableLocation;

/**
 * Ile d'equipe ou ile centrale : centre, rayon et point d'apparition.
 * Le rayon est exprime en blocs (disque).
 */
public class SwIsland {

    public String color = "RED";
    public SerializableLocation center;
    public SerializableLocation spawn;
    public int radius = 12;
    public int coverHeight = 2;

    public SwIsland() {
    }

    public SwIsland(String color, SerializableLocation center, SerializableLocation spawn, int radius) {
        this.color = color;
        this.center = center;
        this.spawn = spawn;
        this.radius = radius;
    }
}
