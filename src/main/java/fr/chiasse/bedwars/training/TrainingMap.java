package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.util.Cuboid;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Points d'entrée et zones des parcours dans le monde d'entraînement.
 */
public final class TrainingMap {

    private final World world;
    private final String theme = "training";
    private final int baseY = 100;

    public SerializableLocation hub;
    public SerializableLocation bridgeStart;
    public SerializableLocation parkourStart;
    public SerializableLocation bedStart;
    public SerializableLocation pvpSpawn;
    public SerializableLocation duelSpawnA;
    public SerializableLocation duelSpawnB;

    public final List<SerializableLocation> parkourCheckpoints = new ArrayList<>();

    public Cuboid bridgeZone;
    public Cuboid bridgeFinish;
    public Cuboid parkourFinish;
    public Cuboid bedReset;
    public Cuboid pvpZone;
    public Cuboid duelZone;

    public TrainingMap(World world) {
        this.world = world;
    }

    public World world() {
        return world;
    }

    public String worldName() {
        return world == null ? "bw_training" : world.getName();
    }

    public int baseY() {
        return baseY;
    }

    public String theme() {
        return theme;
    }

    public Location resolve(SerializableLocation location) {
        return location == null ? null : location.toLocation(world);
    }

    public Location hubLocation() {
        return resolve(hub);
    }

    public Location checkpoint(int index) {
        if (parkourCheckpoints.isEmpty()) {
            return resolve(parkourStart);
        }
        int clamped = Math.max(0, Math.min(parkourCheckpoints.size() - 1, index));
        return resolve(parkourCheckpoints.get(clamped));
    }

    public Location spawnFor(CourseType type) {
        return switch (type) {
            case BRIDGE -> resolve(bridgeStart);
            case PARKOUR -> resolve(parkourStart);
            case BED -> resolve(bedStart);
            case PVP -> resolve(pvpSpawn);
            case DUEL -> resolve(duelSpawnA);
        };
    }

    public boolean inBridgeFinish(Location location) {
        return bridgeFinish != null && bridgeFinish.contains(location);
    }

    public boolean inParkourFinish(Location location) {
        return parkourFinish != null && parkourFinish.contains(location);
    }

    public boolean inPvpZone(Location location) {
        return pvpZone != null && pvpZone.contains(location);
    }

    public boolean inDuelZone(Location location) {
        return duelZone != null && duelZone.contains(location);
    }

    public boolean inBridgeZone(Location location) {
        return bridgeZone != null && bridgeZone.contains(location);
    }
}
