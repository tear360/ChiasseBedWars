package fr.chiasse.bedwars.mapgen;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.ArenaTeam;
import fr.chiasse.bedwars.model.GeneratorPoint;
import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validation automatique d'une arene : accessibilite, lits, spawns,
 * generateurs, symetrie des distances. Une map invalide n'est jamais proposee.
 */
public final class MapValidator {

    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final ChiasseBedWars plugin;

    public MapValidator(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public ValidationResult validate(Arena arena) {
        return validate(arena, plugin.config().integer("mapgen.validation.max-team-distance-diff", 8));
    }

    public ValidationResult validate(Arena arena, int maxDistanceDiff) {
        ValidationResult result = new ValidationResult();
        if (arena == null) {
            result.error("arene nulle");
            return result;
        }
        World world = arena.bukkitWorld();
        if (world == null) {
            result.error("monde introuvable: " + arena.world);
            return result;
        }
        if (arena.teams == null || arena.teams.size() < 2) {
            result.error("moins de 2 equipes");
            return result;
        }

        boolean requireBeds = plugin.config().bool("mapgen.validation.require-beds", true);
        boolean requireGenerators = plugin.config().bool("mapgen.validation.require-generators", true);
        boolean requirePath = plugin.config().bool("mapgen.validation.min-center-path", true);

        Set<TeamColor> seen = new HashSet<>();
        List<Double> distances = new ArrayList<>();
        Location center = arena.centerLocation();
        if (center == null) {
            result.error("centre absent");
            return result;
        }
        result.note("centre: " + center.getBlockX() + "," + center.getBlockY() + "," + center.getBlockZ());

        for (ArenaTeam team : arena.teams) {
            TeamColor color = team.teamColor();
            if (!seen.add(color)) {
                result.error("couleur d'equipe dupliquee: " + color.name());
            }
            if (team.spawn == null) {
                result.error("spawn manquant pour " + color.name());
                continue;
            }
            Location spawn = team.spawn.toLocation(world);
            if (spawn == null) {
                result.error("spawn hors monde pour " + color.name());
                continue;
            }
            int sx = spawn.getBlockX();
            int sy = spawn.getBlockY();
            int sz = spawn.getBlockZ();

            Material feet = world.getBlockAt(sx, sy, sz).getType();
            Material head = world.getBlockAt(sx, sy + 1, sz).getType();
            Material below = world.getBlockAt(sx, sy - 1, sz).getType();
            if (feet.isSolid() || head.isSolid()) {
                result.error("spawn obstrue pour " + color.name() + " (" + sx + "," + sy + "," + sz + ")");
            }
            if (!below.isSolid()) {
                result.error("spawn sans sol pour " + color.name());
            }
            if (sy < world.getMinHeight() || sy > world.getMaxHeight() - 4) {
                result.error("spawn hors limites verticales pour " + color.name());
            }

            if (requireBeds) {
                if (team.bed == null) {
                    result.error("lit manquant pour " + color.name());
                } else {
                    Location bed = team.bed.toLocation(world);
                    if (bed == null) {
                        result.error("lit hors monde pour " + color.name());
                    } else {
                        Block bedBlock = world.getBlockAt(bed.getBlockX(), bed.getBlockY(), bed.getBlockZ());
                        if (!bedBlock.getType().name().endsWith("_BED")) {
                            result.error("bloc de lit invalide pour " + color.name() + ": " + bedBlock.getType());
                        } else {
                            if (world.getBlockAt(bedBlock.getX(), bedBlock.getY() + 1, bedBlock.getZ())
                                    .getType().isSolid()) {
                                result.error("lit recouvert pour " + color.name());
                            }
                            if (!world.getBlockAt(bedBlock.getX(), bedBlock.getY() - 1, bedBlock.getZ())
                                    .getType().isSolid()) {
                                result.error("lit sans support pour " + color.name());
                            }
                        }
                    }
                }
            }

            if (requireGenerators) {
                if (team.generators == null
                        || team.generators.stream().noneMatch(gen -> gen.type == GeneratorType.IRON)) {
                    result.error("generateur de fer manquant pour " + color.name());
                }
                if (team.generators == null
                        || team.generators.stream().noneMatch(gen -> gen.type == GeneratorType.GOLD)) {
                    result.error("generateur d'or manquant pour " + color.name());
                }
                if (team.generators != null) {
                    for (GeneratorPoint generator : team.generators) {
                        validateGenerator(world, generator, color.name(), result);
                    }
                }
            }

            distances.add(Math.hypot(spawn.getX() - center.getX(), spawn.getZ() - center.getZ()));

            if (requirePath) {
                int reachable = floodFill(world, sx, sy, sz, center.getBlockX(), center.getBlockZ(),
                        arena, result);
                if (reachable < 0) {
                    result.error("centre inaccessible depuis " + color.name());
                } else {
                    result.note("chemin " + color.name() + " -> centre: " + reachable + " blocs");
                }
            }
        }

        if (requireGenerators && arena.generators != null) {
            boolean diamond = arena.generators.stream().anyMatch(gen -> gen.type == GeneratorType.DIAMOND);
            boolean emerald = arena.generators.stream().anyMatch(gen -> gen.type == GeneratorType.EMERALD);
            if (!diamond) {
                result.error("generateur de diamant central manquant");
            }
            if (!emerald) {
                result.error("generateur d'emeraude central manquant");
            }
            for (GeneratorPoint generator : arena.generators) {
                validateGenerator(world, generator, "centre", result);
            }
        } else if (requireGenerators) {
            result.error("aucun generateur central");
        }

        if (distances.size() >= 2) {
            double min = distances.stream().mapToDouble(Double::doubleValue).min().orElse(0);
            double max = distances.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            result.note(String.format("distances au centre: min %.1f / max %.1f", min, max));
            if (max - min > maxDistanceDiff) {
                result.error(String.format("iles desequilibrees: ecart de %.1f blocs (max %d)",
                        max - min, maxDistanceDiff));
            }
        }

        if (arena.teams.size() != arena.gameMode().teams()) {
            result.warn("nombre d'equipes (" + arena.teams.size() + ") different du mode "
                    + arena.gameMode().name() + " (" + arena.gameMode().teams() + ")");
        }

        return result;
    }

    private void validateGenerator(World world, GeneratorPoint generator, String owner, ValidationResult result) {
        if (generator == null || generator.location == null) {
            result.error("generateur sans position (" + owner + ")");
            return;
        }
        Location location = generator.location.toLocation(world);
        if (location == null) {
            result.error("generateur hors monde (" + owner + ")");
            return;
        }
        Block block = location.getBlock();
        if (block.getType().isSolid()) {
            result.error("generateur obstrue (" + owner + " / " + generator.type + ")");
        }
        if (!block.getRelative(0, -1, 0).getType().isSolid()) {
            result.error("generateur sans support (" + owner + " / " + generator.type + ")");
        }
    }

    /**
     * Parcours en largeur sur les cases praticables, depuis le spawn jusqu'au centre.
     * Retourne la longueur du chemin, ou -1 si le centre est inatteignable.
     */
    private int floodFill(World world, int startX, int startY, int startZ, int goalX, int goalZ,
                          Arena arena, ValidationResult result) {
        int minX = Math.max(arena.minX, goalX - 140);
        int maxX = Math.min(arena.maxX, goalX + 140);
        int minZ = Math.max(arena.minZ, goalZ - 140);
        int maxZ = Math.min(arena.maxZ, goalZ + 140);
        int minY = Math.max(world.getMinHeight(), startY - 12);
        int maxY = Math.min(world.getMaxHeight() - 3, startY + 12);

        if (minX > maxX || minZ > maxZ) {
            return -1;
        }

        int sizeX = maxX - minX + 1;
        int sizeZ = maxZ - minZ + 1;
        int sizeY = maxY - minY + 1;
        boolean[][][] visited = new boolean[sizeX][sizeY][sizeZ];
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY, startZ, 0});
        visited[startX - minX][startY - minY][startZ - minZ] = true;
        int visits = 0;
        int limit = 600_000;

        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            visits++;
            if (visits > limit) {
                result.warn("validation interrompue (trop de blocs) depuis " + startX + "," + startZ);
                return -1;
            }
            int x = current[0];
            int y = current[1];
            int z = current[2];
            int depth = current[3];
            if (Math.hypot(x - goalX, z - goalZ) <= 8.0) {
                return depth;
            }
            for (int[] direction : DIRECTIONS) {
                int nx = x + direction[0];
                int nz = z + direction[1];
                if (nx < minX || nx > maxX || nz < minZ || nz > maxZ) {
                    continue;
                }
                for (int ny : new int[]{y, y - 1, y + 1}) {
                    if (ny < minY || ny > maxY) {
                        continue;
                    }
                    int ix = nx - minX;
                    int iy = ny - minY;
                    int iz = nz - minZ;
                    if (visited[ix][iy][iz]) {
                        continue;
                    }
                    if (!walkable(world, nx, ny, nz)) {
                        continue;
                    }
                    visited[ix][iy][iz] = true;
                    queue.add(new int[]{nx, ny, nz, depth + 1});
                }
            }
        }
        return -1;
    }

    private boolean walkable(World world, int x, int y, int z) {
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Block ground = world.getBlockAt(x, y - 1, z);
        return !feet.getType().isSolid() && !head.getType().isSolid() && ground.getType().isSolid();
    }
}
