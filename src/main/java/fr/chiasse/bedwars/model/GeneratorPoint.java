package fr.chiasse.bedwars.model;

import org.bukkit.Location;
import org.bukkit.World;

/**
 * Emplacement d'un générateur dans une arène.
 */
public class GeneratorPoint {

    public GeneratorType type = GeneratorType.IRON;
    public SerializableLocation location;
    public String team;
    public int tier = 1;

    public GeneratorPoint() {
    }

    public GeneratorPoint(GeneratorType type, SerializableLocation location, String team) {
        this.type = type;
        this.location = location;
        this.team = team;
    }

    public GeneratorPoint(GeneratorType type, Location location, TeamColor team) {
        this(type, SerializableLocation.of(location), team == null ? null : team.name());
    }

    public Location toLocation(World fallback) {
        return location == null ? null : location.toLocation(fallback);
    }

    public boolean isCenter() {
        return team == null || team.isBlank();
    }

    public String key() {
        return type.name() + "@" + (location == null ? "?" : location.key());
    }
}
