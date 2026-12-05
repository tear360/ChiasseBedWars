package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.model.SerializableLocation;

/**
 * Bloc de laine magique : couleur logique (bonus) et position dans l'arene.
 */
public class SwMagicWoolSpot {

    public String bonus = "RED";
    public SerializableLocation location;
    public int respawnSeconds = 45;
    public transient long respawnAt;

    public SwMagicWoolSpot() {
    }

    public SwMagicWoolSpot(String bonus, SerializableLocation location, int respawnSeconds) {
        this.bonus = bonus;
        this.location = location;
        this.respawnSeconds = respawnSeconds;
    }
}
