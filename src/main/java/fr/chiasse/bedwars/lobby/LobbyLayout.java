package fr.chiasse.bedwars.lobby;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.List;

/**
 * Coordonnees fixes du lobby (une seule source de verite pour tous les sous-systemes).
 *
 * <p>Le lobby est une place de ville octogonale posee sur un plateau : place
 * centrale, anneau routier, quatre avenues et quatre quartiers de PNJ. Toutes
 * les positions de PNJ, d'hologramme et de parcours sont derivees d'ici.</p>
 */
public final class LobbyLayout {

    public static final int FLOOR_Y = 65;
    public static final int SPAWN_Y = 66;

    /** Version de la disposition du lobby, utilisee pour migrer les anciens mondes. */
    public static final int LAYOUT_VERSION = 4;

    /** Plateau octogonal : |x| et |z| <= TERRACE_HALF, |x| + |z| <= TERRACE_CHAMFER. */
    public static final int TERRACE_HALF = 52;
    public static final int TERRACE_CHAMFER = 88;

    /** Place centrale octogonale. */
    public static final int PLAZA_HALF = 16;
    public static final int PLAZA_CHAMFER = 22;

    /** Anneau routier : max(|x|, |z|) entre RING_INNER et RING_OUTER. */
    public static final int RING_INNER = 24;
    public static final int RING_OUTER = 31;

    /** Demi-largeur des quatre avenues (7 blocs de large). */
    public static final int AVENUE_HALF = 3;

    /** Limite des quartiers de PNJ autour de l'anneau. */
    public static final int ZONE_OUTER = 44;

    /** Distance des quatre portes de la place depuis le centre. */
    public static final int GATE_DISTANCE = 15;

    /** Portiques des modes : rangee du nord. */
    public static final int MODE_GATE_Z = -43;
    public static final int[] MODE_GATES_X = {-18, -6, 6, 18};

    public static final int CLOUD_Y = 104;

    public static final double SPAWN_X = 0.5;
    public static final double SPAWN_Z = 0.5;

    /** Colonnes des quatre PNJ de file : x, z. */
    public static final int[][] MODE_NPC_POSITIONS = {
            {-18, -36}, {-6, -36}, {6, -36}, {18, -36}
    };

    public static final int[] PRIVATE_NPC = {36, 7};
    public static final int[] LEADERBOARD_NPC = {36, -7};
    public static final int[] STATS_NPC = {-36, -7};
    public static final int[] COSMETICS_NPC = {-36, 7};
    public static final int[] TRAINING_NPC = {-12, 36};
    public static final int[] GUILD_NPC = {12, 36};

    public static final int[] DAILY_CHEST = {24, 34};

    /** Scene des cosmetiques (bout de l'avenue ouest) et podium (avenue est). */
    public static final int[] SHOWCASE_ISLAND = {-38, 0};
    public static final int[] PODIUM_ISLAND = {38, 0};

    /** Parcours : x, z, y du bloc de plateforme. */
    public static final List<int[]> PARKOUR = List.of(
            new int[]{28, 40, 65},
            new int[]{33, 40, 66},
            new int[]{33, 35, 67},
            new int[]{38, 35, 68},
            new int[]{38, 40, 69},
            new int[]{43, 40, 70},
            new int[]{43, 35, 71},
            new int[]{43, 30, 72},
            new int[]{38, 30, 73},
            new int[]{33, 30, 74}
    );

    /** Blocs cachets pour les easter eggs : x, y, z. */
    public static final int[][] EASTER_EGGS = {
            {-24, 66, -46},
            {44, 66, -34},
            {-42, 66, 42}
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
