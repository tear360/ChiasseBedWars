package fr.chiasse.bedwars.sheepwars.map;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Validation geometrique (et, quand le monde est charge, materielle) d'une
 * arene SheepWars. Aucune map cassee ne doit pouvoir entrer en rotation.
 */
public final class SwMapValidator {

    private final ChiasseBedWars plugin;
    private volatile String lastReport = "aucune validation";

    public SwMapValidator(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public Result validate(SwArena arena) {
        List<String> notes = new ArrayList<>();
        boolean valid = true;

        if (arena == null) {
            return new Result(false, "arene nulle", List.of());
        }
        if (arena.world == null || arena.world.isBlank()) {
            valid = false;
            notes.add("monde absent");
        }
        if (arena.islands.size() < 2) {
            valid = false;
            notes.add("moins de deux iles d'equipes");
        }
        if (arena.center == null) {
            valid = false;
            notes.add("ile centrale absente");
        } else if (arena.center.radius < 6) {
            valid = false;
            notes.add("ile centrale trop petite (" + arena.center.radius + ")");
        }

        int minRadius = Integer.MAX_VALUE;
        for (SwIsland island : arena.islands) {
            minRadius = Math.min(minRadius, island.radius);
            if (island.spawn == null) {
                valid = false;
                notes.add("spawn manquant pour " + island.color);
                continue;
            }
            if (island.radius < 6) {
                valid = false;
                notes.add("ile " + island.color + " trop petite (" + island.radius + ")");
            }
        }

        double reference = -1;
        for (SwIsland island : arena.islands) {
            if (island.spawn == null || arena.center == null || arena.center.spawn == null) {
                continue;
            }
            double distance = distance(island.spawn, arena.center.spawn);
            if (reference < 0) {
                reference = distance;
            } else if (Math.abs(distance - reference) > 8.0) {
                valid = false;
                notes.add("distance desequilibree : " + island.color + " a " + Math.round(distance)
                        + " blocs du centre (reference " + Math.round(reference) + ")");
            }
            notes.add(island.color + " : " + Math.round(distance) + " blocs du centre");
        }
        if (reference > 0 && reference < minRadius * 2.0) {
            valid = false;
            notes.add("iles trop proches : " + Math.round(reference) + " blocs");
        }

        if (arena.magicWools.size() < 3) {
            valid = false;
            notes.add("moins de trois laines magiques");
        }
        for (SwMagicWoolSpot wool : arena.magicWools) {
            if (wool.location == null) {
                valid = false;
                notes.add("laine magique sans position");
                continue;
            }
            if (!arena.contains(arena.world, (int) wool.location.x, (int) wool.location.y,
                    (int) wool.location.z)) {
                valid = false;
                notes.add("laine " + wool.bonus + " hors des limites");
            }
        }

        if (arena.neutralSpawns.size() < 2) {
            valid = false;
            notes.add("moins de deux pads a moutons neutres");
        }
        for (fr.chiasse.bedwars.model.SerializableLocation spawn : arena.neutralSpawns) {
            if (arena.center != null && arena.center.spawn != null
                    && distance(spawn, arena.center.spawn) > arena.center.radius + 4) {
                notes.add("pad neutre eloigne du centre");
            }
        }

        World world = arena.bukkitWorld();
        if (world != null) {
            for (SwIsland island : arena.allIslands()) {
                if (island.spawn == null) {
                    continue;
                }
                Location location = island.spawn.toLocation(world);
                if (location == null) {
                    continue;
                }
                Block below = location.getBlock().getRelative(0, -1, 0);
                if (below.getType().isAir()) {
                    valid = false;
                    notes.add("spawn " + island.color + " au-dessus du vide");
                }
            }
            int solidWools = 0;
            for (SwMagicWoolSpot wool : arena.magicWools) {
                Location location = wool.location == null ? null : wool.location.toLocation(world);
                if (location == null) {
                    continue;
                }
                Block block = location.getBlock();
                if (block.getType() == SwMapGenerator.woolMaterial(wool.bonus)) {
                    solidWools++;
                }
            }
            if (solidWools == 0 && !arena.magicWools.isEmpty()) {
                valid = false;
                notes.add("aucune laine magique posee dans le monde");
            }
            int neutralGround = 0;
            for (fr.chiasse.bedwars.model.SerializableLocation spawn : arena.neutralSpawns) {
                Location location = spawn.toLocation(world);
                if (location != null && !location.getBlock().getRelative(0, -1, 0).getType().isAir()) {
                    neutralGround++;
                }
            }
            if (neutralGround < arena.neutralSpawns.size()) {
                notes.add((arena.neutralSpawns.size() - neutralGround) + " pad(s) neutre(s) sans sol");
            }
        } else {
            notes.add("monde non charge : validation geometrique seule");
        }

        if (arena.minX >= arena.maxX || arena.minZ >= arena.maxZ) {
            valid = false;
            notes.add("limites invalides");
        }

        StringBuilder report = new StringBuilder();
        report.append(valid ? "SW MAP VALIDE" : "SW MAP INVALIDE").append(" - ").append(arena.name)
                .append(" (").append(arena.islands.size()).append(" equipes, monde ")
                .append(arena.world == null ? "?" : arena.world).append(")");
        for (String note : notes) {
            report.append("\n  - ").append(note);
        }
        lastReport = report.toString();
        return new Result(valid, lastReport, notes);
    }

    private static double distance(fr.chiasse.bedwars.model.SerializableLocation first,
                                   fr.chiasse.bedwars.model.SerializableLocation second) {
        double dx = first.x - second.x;
        double dy = first.y - second.y;
        double dz = first.z - second.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public String lastReport() {
        return lastReport;
    }

    public record Result(boolean valid, String report, List<String> notes) {
    }
}
