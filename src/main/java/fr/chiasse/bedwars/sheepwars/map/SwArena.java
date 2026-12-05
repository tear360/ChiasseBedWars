package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.model.SerializableLocation;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Arene SheepWars : iles d'equipes, ile centrale, iles secondaires, blocs de
 * laine magique et points d'apparition des moutons neutres.
 */
public class SwArena {

    public String name;
    public String world;
    public String theme = "CELESTE";
    public long seed;
    public int variant;
    public int teamSize = 4;
    public boolean enabled = true;
    public String source = "generated";
    public String templateName;
    public long createdAt = System.currentTimeMillis();

    public List<SwIsland> islands = new ArrayList<>();
    public SwIsland center;
    public List<SwMagicWoolSpot> magicWools = new ArrayList<>();
    public List<SerializableLocation> neutralSpawns = new ArrayList<>();
    public List<SerializableLocation> bonusPads = new ArrayList<>();
    public SerializableLocation spectator;

    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;

    public World bukkitWorld() {
        return world == null ? null : org.bukkit.Bukkit.getWorld(world);
    }

    public SwIsland island(String color) {
        if (color == null) {
            return null;
        }
        for (SwIsland island : islands) {
            if (island.color.equalsIgnoreCase(color)) {
                return island;
            }
        }
        return null;
    }

    public Location spectatorLocation() {
        World bukkit = bukkitWorld();
        if (spectator != null) {
            Location location = spectator.toLocation(bukkit);
            if (location != null) {
                return location;
            }
        }
        if (center != null && center.spawn != null) {
            Location location = center.spawn.toLocation(bukkit);
            if (location != null) {
                return location.clone().add(0, 20, 0);
            }
        }
        return bukkit == null ? null : new Location(bukkit, 0, 90, 0);
    }

    public boolean contains(String worldName, int x, int y, int z) {
        return worldName != null && worldName.equals(world)
                && x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public int teamCount() {
        return islands.size();
    }

    public int maxPlayers() {
        return Math.max(1, teamSize) * Math.max(1, islands.size());
    }

    /** Loisirs partages par toutes les iles pour la validation. */
    public List<SwIsland> allIslands() {
        List<SwIsland> all = new ArrayList<>(islands);
        if (center != null) {
            all.add(center);
        }
        return all;
    }
}
