package fr.chiasse.bedwars.model;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Arène jouable : une map instanciée dans un monde dédié.
 * Objet purement sérialisable, partagé entre les modules.
 */
public class Arena {

    public String name;
    public String world;
    public String theme = ThemeId.MEDIEVAL.name();
    public String mode = GameModeType.SOLO.name();
    public String source = "manual";
    public String templateName;
    public long seed;
    public int variant;
    public long createdAt = System.currentTimeMillis();
    public boolean enabled = true;
    public boolean teamBeds = true;

    public SerializableLocation center;
    public SerializableLocation spectator;

    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;

    public List<ArenaTeam> teams = new ArrayList<>();
    public List<GeneratorPoint> generators = new ArrayList<>();
    public Map<String, String> metadata = new LinkedHashMap<>();

    public Map<String, Object> toMap() {
        return fr.chiasse.bedwars.data.JsonFile.GSON.fromJson(
                fr.chiasse.bedwars.data.JsonFile.GSON.toJson(this), Map.class);
    }

    public ThemeId themeId() {
        return ThemeId.parse(theme);
    }

    public GameModeType gameMode() {
        return GameModeType.parse(mode);
    }

    public World bukkitWorld() {
        return world == null ? null : org.bukkit.Bukkit.getWorld(world);
    }

    public Optional<ArenaTeam> team(TeamColor color) {
        if (color == null) {
            return Optional.empty();
        }
        for (ArenaTeam team : teams) {
            if (team.color.equalsIgnoreCase(color.name())) {
                return Optional.of(team);
            }
        }
        return Optional.empty();
    }

    public ArenaTeam teamOrCreate(TeamColor color) {
        return team(color).orElseGet(() -> {
            ArenaTeam created = new ArenaTeam(color, null);
            teams.add(created);
            return created;
        });
    }

    public ArenaTeam teamByIndex(int index) {
        if (index < 0 || index >= teams.size()) {
            return null;
        }
        return teams.get(index);
    }

    public Location centerLocation() {
        World bukkitWorld = bukkitWorld();
        if (center != null) {
            return center.toLocation(bukkitWorld);
        }
        if (bukkitWorld == null) {
            return null;
        }
        return new Location(bukkitWorld, (minX + maxX) / 2.0, (minY + maxY) / 2.0, (minZ + maxZ) / 2.0);
    }

    public Location spectatorLocation() {
        World bukkitWorld = bukkitWorld();
        if (spectator != null) {
            return spectator.toLocation(bukkitWorld);
        }
        Location centerLocation = centerLocation();
        return centerLocation == null ? null : centerLocation.clone().add(0, 25, 0);
    }

    public boolean contains(String worldName, int x, int y, int z) {
        return worldName != null && worldName.equals(world)
                && x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public int teamCount() {
        return teams.size();
    }

    public int maxPlayers() {
        return Math.max(1, gameMode().teamSize()) * Math.max(1, teams.size());
    }

    public String displayName() {
        return name;
    }

    @Override
    public String toString() {
        return "Arena(" + name + ", " + theme + ", " + mode + ", world=" + world + ")";
    }
}
