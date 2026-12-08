package fr.chiasse.bedwars.lobby;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.List;

/**
 * Coordonnees fixes du lobby (une seule source de verite pour tous les sous-systemes).
 */
public final class LobbyLayout {

    public static final int FLOOR_Y = 65;
    public static final int SPAWN_Y = 66;
    public static final int ISLAND_RADIUS = 17;

    /** Version de la disposition du lobby, utilisee pour migrer les anciens mondes. */
    public static final int LAYOUT_VERSION = 3;

    /** Campagne autour du chateau. */
    public static final int COUNTRYSIDE_RADIUS = 72;
    public static final int COUNTRYSIDE_GAP = 17;
    public static final int CLOUD_Y = 104;

    /** Emprise du chateau central (le cote nord est decale pour le parkour). */
    public static final int CASTLE_MIN_X = -14;
    public static final int CASTLE_MAX_X = 14;
    public static final int CASTLE_MIN_Z = -15;
    public static final int CASTLE_MAX_Z = 14;
    public static final int CASTLE_PLATFORM_HALF = 17;

    public static final double SPAWN_X = 0.5;
    public static final double SPAWN_Z = 0.5;

    /** Colonnes d'arene jouables : x, z, nom affiche. */
    public static final int[][] MODE_NPC_POSITIONS = {
            {-9, -8}, {-3, -8}, {3, -8}, {9, -8}
    };

    public static final int[] PRIVATE_NPC = {-9, 8};
    public static final int[] LEADERBOARD_NPC = {-3, 8};
    public static final int[] COSMETICS_NPC = {3, 8};
    public static final int[] STATS_NPC = {9, 8};
    public static final int[] TRAINING_NPC = {-11, 0};
    public static final int[] GUILD_NPC = {11, 0};

    public static final int[] DAILY_CHEST = {0, 5};

    public static final int[] SHOWCASE_ISLAND = {26, 0};
    public static final int[] PODIUM_ISLAND = {-26, 0};
    public static final int[] GUILD_ISLAND = {0, 26};

    /** Parcours : x, z, y du bloc de plateforme. */
    public static final List<int[]> PARKOUR = List.of(
            new int[]{-3, -14, 65},
            new int[]{2, -18, 66},
            new int[]{7, -20, 67},
            new int[]{12, -18, 68},
            new int[]{16, -14, 69},
            new int[]{17, -8, 70},
            new int[]{14, -3, 71},
            new int[]{9, 1, 72},
            new int[]{4, 4, 72},
            new int[]{0, 0, 73}
    );

    /** Blocs cachets pour les easter eggs : x, y, z, identifiant. */
    public static final int[][] EASTER_EGGS = {
            {10, 66, 10},
            {-30, 66, -38},
            {30, 66, 30}
    };

    private LobbyLayout() {
    }

    public static Location spawn(World world) {
        return new Location(world, SPAWN_X, SPAWN_Y, SPAWN_Z, 0f, 0f);
    }

    public static Location block(World world, int x, int y, int z) {
        return new Location(world, x + 0.5, y, z + 0.5);
    }

    public static Location npcBase(World world, int[] column) {
        return new Location(world, column[0] + 0.5, FLOOR_Y + 1, column[1] + 0.5);
    }

    public static Location npcStand(World world, int[] column) {
        return new Location(world, column[0] + 0.5, FLOOR_Y + 3, column[1] + 0.5);
    }

    public static Location parkourPlatform(World world, int index) {
        int[] point = PARKOUR.get(Math.max(0, Math.min(PARKOUR.size() - 1, index)));
        return new Location(world, point[0] + 0.5, point[2] + 1, point[1] + 0.5);
    }

    /** Bloc de la plaque de pression qui marque le depart du parcours. */
    public static Location parkourStartPlate(World world) {
        int[] point = PARKOUR.get(0);
        return new Location(world, point[0], point[2] + 1, point[1]);
    }
}
