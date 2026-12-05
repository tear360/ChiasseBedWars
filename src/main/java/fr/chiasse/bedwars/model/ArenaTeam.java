package fr.chiasse.bedwars.model;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Équipe statique d'une arène : spawn, lit et générateurs.
 */
public class ArenaTeam {

    public String color = TeamColor.RED.name();
    public SerializableLocation spawn;
    public SerializableLocation bed;
    public SerializableLocation bedFacing;
    public List<GeneratorPoint> generators = new ArrayList<>();
    public int shopRadius = 10;

    public ArenaTeam() {
    }

    public ArenaTeam(TeamColor color, SerializableLocation spawn) {
        this.color = color.name();
        this.spawn = spawn;
    }

    public TeamColor teamColor() {
        return TeamColor.parse(color);
    }

    public Location spawnLocation(World fallback) {
        return spawn == null ? null : spawn.toLocation(fallback);
    }

    public Location bedLocation(World fallback) {
        return bed == null ? null : bed.toLocation(fallback);
    }
}
