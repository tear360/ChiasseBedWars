package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GeneratorPoint;

/**
 * Copie profonde d'une arene en reecrivant toutes les references de monde.
 * Indispensable quand un template est instancie : sans cela les positions
 * continueraient de pointer vers le monde source.
 */
public final class ArenaCopy {

    private ArenaCopy() {
    }

    public static Arena deepCopy(Arena source) {
        if (source == null) {
            return null;
        }
        return JsonFile.GSON.fromJson(JsonFile.GSON.toJson(source), Arena.class);
    }

    public static Arena deepCopy(Arena source, String newWorld) {
        Arena copy = deepCopy(source);
        if (copy == null) {
            return null;
        }
        copy.world = newWorld;
        rewriteWorld(copy);
        return copy;
    }

    public static void rewriteWorld(Arena arena) {
        if (arena == null) {
            return;
        }
        String world = arena.world;
        if (arena.center != null) {
            arena.center.world = world;
        }
        if (arena.spectator != null) {
            arena.spectator.world = world;
        }
        if (arena.teams != null) {
            for (ArenaTeam team : arena.teams) {
                if (team.spawn != null) {
                    team.spawn.world = world;
                }
                if (team.bed != null) {
                    team.bed.world = world;
                }
                if (team.bedFacing != null) {
                    team.bedFacing.world = world;
                }
                if (team.generators != null) {
                    for (GeneratorPoint generator : team.generators) {
                        if (generator.location != null) {
                            generator.location.world = world;
                        }
                    }
                }
            }
        }
        if (arena.generators != null) {
            for (GeneratorPoint generator : arena.generators) {
                if (generator.location != null) {
                    generator.location.world = world;
                }
            }
        }
    }
}
