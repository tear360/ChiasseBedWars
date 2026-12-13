package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.model.GameModeType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;

/**
 * Construction du lobby : une place de ville octogonale posee sur un plateau.
 *
 * <p>Plan vu de dessus (FLOOR_Y = 65, +x = est, +z = sud) :</p>
 *
 * <pre>
 *                        NORD (-z)
 *        [SOLO] [DUO] [TRIO] [SQUAD]  portiques des modes      z -43
 *              \    |    |    /
 *   ferme  ╔════════════════════════════════╗  serre
 *   (+ oeuf)║        parvis nord             ║
 *          ║   ┌────────────────────────┐   ║
 *   scene  ║   │   place pavee, bord 31│   ║  podium
 *   cosme. ║   │  ┌──────────────────┐  │   ║  (+ classement)
 *     O    ║   │  │  coeur 16        │  │   ║     E
 *     u    ║   │  │  fontaine  spawn │  │   ║     s
 *     e    ║   │  └──────────────────┘  │   ║     t
 *     s    ║   │   anneau routier 24-31 │   ║
 *     t    ║   └────────────────────────┘   ║
 *          ║        parvis sud              ║
 *          ╚════════════════════════════════╝
 *                  porte sud            parcours (sud-est)
 *                        SUD (+z)
 * </pre>
 *
 * <p>Le plateau est entoure d'un parapet haut : aucune chute possible. Chaque
 * quartier est relie a la place par une avenue de 7 blocs et par l'anneau
 * routier, donc par deux chemins. Aucun couloir sans issue : les portiques de
 * mode sont des facades vitrees, pas des impasses.</p>
 *
 * <p>Palette : pierre taillee, dalles et briques d'ardoise, ardoise polie,
 * planches et buches de sapin, herbe. Accents : or, lanterne de mer, vitres
 * colorees des quatre modes, tapi rouge.</p>
 */
public final class LobbyBuilder {

    private static final Material ROAD = Material.DEEPSLATE_TILES;
    private static final Material PAVE = Material.STONE_BRICKS;
    private static final Material PLAZA = Material.POLISHED_DEEPSLATE;
    private static final Material DARK = Material.DEEPSLATE_BRICKS;
    private static final Material WOOD = Material.SPRUCE_PLANKS;
    private static final Material LOG = Material.SPRUCE_LOG;
    private static final Material GRASS = Material.GRASS_BLOCK;
    private static final Material GOLD = Material.GOLD_BLOCK;
    private static final Material LIGHT = Material.SEA_LANTERN;

    /** Chemins de 5 blocs de large hors des zones pavees : minX, minZ, maxX, maxZ. */
    private static final int[][] PATHS = {
            {-46, -34, -22, -30},
            {34, -26, 38, -10},
            {-42, 10, -38, 34},
            {-38, 32, -26, 36},
            {22, 38, 30, 42}
    };

    /** Arbres de la ceinture verte : x, z. */
    private static final int[][] TREES = {
            {-48, -38}, {-46, -26}, {-48, -12}, {-46, 12}, {-48, 26}, {-46, 38},
            {-28, 48}, {-12, 46}, {6, 48}, {22, 46}, {48, 28}, {46, -8},
            {48, -18}, {48, -32}, {38, -44}, {26, -48}, {12, -46}, {-4, -46},
            {-18, -48}, {-30, -46}, {-36, 48}, {36, 48}
    };

    /** Nuages decoratifs : x, z. */
    private static final int[][] CLOUDS = {
            {-44, 58}, {54, 16}, {6, -58}, {-58, -10}
    };

    private final World world;

    public LobbyBuilder(World world) {
        this.world = world;
    }

    public void build() {
        terrain();
        floors();
        parapet();
        plaza();
        cityGates();
        modePortals();
        eastSquare();
        westSquare();
        southSquare();
        farmhouse();
        greenhouse();
        bandstand();
        belt();
        npcPedestals();
        parkour();
        dailyChest();
        easterEggs();
        clouds();
        decorativeVillagers();
    }

    // ---------------------------------------------------------------- terrain

    /** Plateau plein, epaisseur de 3 blocs, puis falaise etagee vers le vide. */
    private void terrain() {
        int half = LobbyLayout.TERRACE_HALF;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (!onTerrace(x, z)) {
                    continue;
                }
                set(x, LobbyLayout.FLOOR_Y, z, PAVE);
                set(x, LobbyLayout.FLOOR_Y - 1, z, DARK);
                set(x, LobbyLayout.FLOOR_Y - 2, z, DARK);
            }
        }
        for (int step = 1; step <= 8; step++) {
            int y = LobbyLayout.FLOOR_Y - 2 - step;
            Material material = step <= 3 ? DARK : ROAD;
            int halfStep = half - step;
            for (int x = -halfStep; x <= halfStep; x++) {
                for (int z = -halfStep; z <= halfStep; z++) {
                    if (!insideOctagon(x, z, step)) {
                        continue;
                    }
                    if (insideOctagon(x - 1, z, step) && insideOctagon(x + 1, z, step)
                            && insideOctagon(x, z - 1, step) && insideOctagon(x, z + 1, step)) {
                        continue;
                    }
                    set(x, y, z, material);
                }
            }
        }
    }

    /** Sol jouable : une seule surface continue par colonne du plateau. */
    private void floors() {
        int half = LobbyLayout.TERRACE_HALF;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (!onTerrace(x, z)) {
                    continue;
                }
                Material material = surface(x, z);
                if (material != GRASS && isPaved(x, z)
                        && Math.floorMod(x, 12) == 6 && Math.floorMod(z, 12) == 6) {
                    material = LIGHT;
                }
                set(x, LobbyLayout.FLOOR_Y, z, material);
            }
        }
    }

    private Material surface(int x, int z) {
        if (inCenter(x, z)) {
            return inRing(x, z) ? ROAD : PLAZA;
        }
        if (inAvenue(x, z)) {
            return ROAD;
        }
        if (inZone(x, z)) {
            return PAVE;
        }
        if (inPath(x, z)) {
            return WOOD;
        }
        return GRASS;
    }

    private boolean isPaved(int x, int z) {
        return inCenter(x, z) || inAvenue(x, z) || inZone(x, z);
    }

    /** Mur de 2 blocs + merlons sur tout le pourtour : on ne peut pas tomber. */
    private void parapet() {
        int half = LobbyLayout.TERRACE_HALF;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (!onTerrace(x, z) || !onEdge(x, z)) {
                    continue;
                }
                set(x, LobbyLayout.FLOOR_Y + 1, z, DARK);
                set(x, LobbyLayout.FLOOR_Y + 2, z, DARK);
                if (Math.floorMod(x + z, 2) == 0) {
                    set(x, LobbyLayout.FLOOR_Y + 3, z, ROAD);
                }
            }
        }
    }

    private boolean onEdge(int x, int z) {
        return !onTerrace(x + 1, z) || !onTerrace(x - 1, z)
                || !onTerrace(x, z + 1) || !onTerrace(x, z - 1);
    }

    // ------------------------------------------------------------------ place

    private void plaza() {
        disc(0, 0, LobbyLayout.FLOOR_Y, 5, PLAZA);
        ring(0, 0, LobbyLayout.FLOOR_Y, 5, GOLD);
        ring(0, 0, LobbyLayout.FLOOR_Y, 4, Material.RED_CARPET);
        set(0, LobbyLayout.FLOOR_Y, 0, LIGHT);

        // Quatre rayons dores vers les quatre portes.
        for (int i = 6; i <= LobbyLayout.PLAZA_HALF; i++) {
            set(i, LobbyLayout.FLOOR_Y, 0, GOLD);
            set(-i, LobbyLayout.FLOOR_Y, 0, GOLD);
            set(0, LobbyLayout.FLOOR_Y, i, GOLD);
            set(0, LobbyLayout.FLOOR_Y, -i, GOLD);
        }

        fountain(0, -10);

        for (int[] kiosk : new int[][]{{-9, 11}, {9, 11}}) {
            kiosk(kiosk[0], kiosk[1]);
        }
        for (int[] spot : new int[][]{{-13, -5}, {13, -5}, {-13, 5}, {13, 5},
                {-5, -13}, {5, -13}, {-5, 13}, {5, 13}}) {
            lampPost(spot[0], spot[1]);
        }
    }

    /** Fontaine ronde, 2 blocs de haut : repère central du nord de la place. */
    private void fountain(int cx, int cz) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                int distance = x * x + z * z;
                if (distance > 16) {
                    continue;
                }
                set(cx + x, LobbyLayout.FLOOR_Y, cz + z, ROAD);
                if (distance <= 4) {
                    set(cx + x, LobbyLayout.FLOOR_Y, cz + z, Material.WATER);
                } else if (distance > 9) {
                    set(cx + x, LobbyLayout.FLOOR_Y + 1, cz + z, DARK);
                }
            }
        }
        for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 3; y++) {
            set(cx, y, cz, DARK);
        }
        set(cx, LobbyLayout.FLOOR_Y + 4, cz, LIGHT);
        for (int[] corner : new int[][]{{-4, 0}, {4, 0}, {0, -4}, {0, 4}}) {
            set(cx + corner[0], LobbyLayout.FLOOR_Y + 1, cz + corner[1], DARK);
            set(cx + corner[0], LobbyLayout.FLOOR_Y + 2, cz + corner[1], LIGHT);
        }
    }

    /** Petit socle eclaire : support des hologrammes d'annonces et de profil. */
    private void kiosk(int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(cx + dx, LobbyLayout.FLOOR_Y + 1, cz + dz, PAVE);
            }
        }
        set(cx, LobbyLayout.FLOOR_Y + 2, cz, LOG);
        set(cx, LobbyLayout.FLOOR_Y + 3, cz, Material.LANTERN);
    }

    private void lampPost(int x, int z) {
        for (int i = 1; i <= 3; i++) {
            set(x, LobbyLayout.FLOOR_Y + i, z, LOG);
        }
        set(x, LobbyLayout.FLOOR_Y + 4, z, Material.LANTERN);
    }

    /**
     * Quatre portes de ville identiques, une par sortie de la place. Les piliers
     * laissent une ouverture de 9 blocs : on passe sans jamais s'arreter.
     */
    private void cityGates() {
        for (int[] direction : new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
            cityGate(direction[0], direction[1]);
        }
    }

    private void cityGate(int dx, int dz) {
        int cx = dx * LobbyLayout.GATE_DISTANCE;
        int cz = dz * LobbyLayout.GATE_DISTANCE;
        int px = -dz;
        int pz = dx;
        for (int side = -6; side <= 6; side++) {
            int x = cx + px * side;
            int z = cz + pz * side;
            set(x, LobbyLayout.FLOOR_Y + 8, z, DARK);
            set(x, LobbyLayout.FLOOR_Y + 7, z, PAVE);
            if (Math.abs(side) >= 5) {
                for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 7; y++) {
                    set(x, y, z, PAVE);
                }
                set(x, LobbyLayout.FLOOR_Y + 1, z, DARK);
                set(x, LobbyLayout.FLOOR_Y + 6, z, Material.RED_BANNER);
            }
        }
        for (int side : new int[]{-3, 0, 3}) {
            set(cx + px * side, LobbyLayout.FLOOR_Y + 6, cz + pz * side, LIGHT);
        }
        set(cx, LobbyLayout.FLOOR_Y + 9, cz, GOLD);
    }

    /** Facades des quatre modes au nord : arche vitree, pas de couloir ferme. */
    private void modePortals() {
        GameModeType[] modes = GameModeType.values();
        for (int i = 0; i < LobbyLayout.MODE_GATES_X.length; i++) {
            int cx = LobbyLayout.MODE_GATES_X[i];
            GameModeType mode = modes[Math.min(i, modes.length - 1)];
            Material glass = switch (mode) {
                case SOLO -> Material.LIME_STAINED_GLASS;
                case DUO -> Material.LIGHT_BLUE_STAINED_GLASS;
                case TRIO -> Material.YELLOW_STAINED_GLASS;
                case SQUAD -> Material.PINK_STAINED_GLASS;
            };
            int z = LobbyLayout.MODE_GATE_Z;
            for (int side = -4; side <= 4; side++) {
                int x = cx + side;
                set(x, LobbyLayout.FLOOR_Y, z, ROAD);
                set(x, LobbyLayout.FLOOR_Y + 8, z, DARK);
                if (Math.abs(side) >= 3) {
                    for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 7; y++) {
                        set(x, y, z, PAVE);
                    }
                    set(x, LobbyLayout.FLOOR_Y + 1, z, DARK);
                } else {
                    for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 5; y++) {
                        set(x, y, z, glass);
                    }
                }
            }
            set(cx, LobbyLayout.FLOOR_Y + 9, z, GOLD);
            set(cx - 3, LobbyLayout.FLOOR_Y + 6, z, LIGHT);
            set(cx + 3, LobbyLayout.FLOOR_Y + 6, z, LIGHT);
            set(cx, LobbyLayout.FLOOR_Y + 1, z - 1, Material.RED_CARPET);
            for (int side : new int[]{-5, 5}) {
                set(cx + side, LobbyLayout.FLOOR_Y + 1, z - 1, LOG);
                set(cx + side, LobbyLayout.FLOOR_Y + 2, z - 1, Material.LANTERN);
            }
        }
    }

    // -------------------------------------------------------------- quartiers

    /** Est : podium a trois marches devant le mur des heros. */
    private void eastSquare() {
        int cx = LobbyLayout.PODIUM_ISLAND[0];
        int cz = LobbyLayout.PODIUM_ISLAND[1];
        for (int z = -4; z <= 4; z++) {
            for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 6; y++) {
                set(cx + 3, y, cz + z, PAVE);
            }
            set(cx + 3, LobbyLayout.FLOOR_Y + 7, cz + z, DARK);
        }
        set(cx + 3, LobbyLayout.FLOOR_Y + 5, cz, GOLD);
        for (int z : new int[]{-3, 3}) {
            set(cx + 3, LobbyLayout.FLOOR_Y + 3, cz + z, LIGHT);
            set(cx + 3, LobbyLayout.FLOOR_Y + 4, cz + z, Material.RED_BANNER);
        }
        box(cx - 1, LobbyLayout.FLOOR_Y + 1, cz - 1,
                cx + 1, LobbyLayout.FLOOR_Y + 3, cz + 1, GOLD);
        box(cx - 1, LobbyLayout.FLOOR_Y + 1, cz + 2,
                cx + 1, LobbyLayout.FLOOR_Y + 2, cz + 4, Material.IRON_BLOCK);
        box(cx - 1, LobbyLayout.FLOOR_Y + 1, cz - 4,
                cx + 1, LobbyLayout.FLOOR_Y + 2, cz - 2, Material.COPPER_BLOCK);
        set(cx, LobbyLayout.FLOOR_Y + 4, cz, LIGHT);
        lampPost(cx - 4, cz - 5);
        lampPost(cx - 4, cz + 5);
    }

    /** Ouest : scene des cosmetiques, fermee par quatre montants lumineux. */
    private void westSquare() {
        int cx = LobbyLayout.SHOWCASE_ISLAND[0];
        int cz = LobbyLayout.SHOWCASE_ISLAND[1];
        box(cx - 4, LobbyLayout.FLOOR_Y + 1, cz - 2,
                cx + 4, LobbyLayout.FLOOR_Y + 2, cz + 2, WOOD);
        for (int x = cx - 4; x <= cx + 4; x++) {
            set(x, LobbyLayout.FLOOR_Y + 1, cz - 2, DARK);
            set(x, LobbyLayout.FLOOR_Y + 1, cz + 2, DARK);
            set(x, LobbyLayout.FLOOR_Y + 2, cz - 2, DARK);
            set(x, LobbyLayout.FLOOR_Y + 2, cz + 2, DARK);
        }
        for (int z = cz - 2; z <= cz + 2; z++) {
            set(cx + 5, LobbyLayout.FLOOR_Y + 1, z, DARK);
        }
        for (int[] post : new int[][]{{cx - 4, cz - 2}, {cx - 4, cz + 2},
                {cx + 4, cz - 2}, {cx + 4, cz + 2}}) {
            for (int i = 0; i < 3; i++) {
                set(post[0], LobbyLayout.FLOOR_Y + 3 + i, post[1], LOG);
            }
            set(post[0], LobbyLayout.FLOOR_Y + 6, post[1], Material.LANTERN);
        }
        set(cx, LobbyLayout.FLOOR_Y + 2, cz - 2, GOLD);
        set(cx, LobbyLayout.FLOOR_Y + 2, cz + 2, GOLD);
    }

    /** Sud : deux pavillons ouverts pour l'entrainement et les guildes. */
    private void southSquare() {
        pavilion(LobbyLayout.TRAINING_NPC[0], LobbyLayout.TRAINING_NPC[1]);
        pavilion(LobbyLayout.GUILD_NPC[0], LobbyLayout.GUILD_NPC[1]);
        for (int[] spot : new int[][]{{0, 40}, {-20, 34}, {20, 34}}) {
            lampPost(spot[0], spot[1]);
        }
    }

    private void pavilion(int cx, int cz) {
        npcPedestal(cx, cz, PAVE, LIGHT);
        for (int[] corner : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 6; y++) {
                set(cx + corner[0], y, cz + corner[1], LOG);
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) == 3 || Math.abs(z) == 3) {
                    set(cx + x, LobbyLayout.FLOOR_Y + 7, cz + z, DARK);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                set(cx + x, LobbyLayout.FLOOR_Y + 8, cz + z, WOOD);
            }
        }
        set(cx, LobbyLayout.FLOOR_Y + 7, cz, LIGHT);
    }

    // -------------------------------------------------------------- batiments

    /** Ferme du nord-ouest : murs de sapin, porte au sud, fenetres sur 4 faces. */
    private void farmhouse() {
        int cx = -38;
        int cz = -40;
        for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
                set(cx + x, LobbyLayout.FLOOR_Y, cz + z, WOOD);
            }
        }
        for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 4; y++) {
            for (int x = -5; x <= 5; x++) {
                for (int z = -4; z <= 4; z++) {
                    boolean wall = Math.abs(x) == 5 || Math.abs(z) == 4;
                    if (!wall) {
                        continue;
                    }
                    boolean door = z == 4 && (x == 0 || x == 1) && y <= LobbyLayout.FLOOR_Y + 2;
                    boolean window = y >= LobbyLayout.FLOOR_Y + 2 && y <= LobbyLayout.FLOOR_Y + 3
                            && ((Math.abs(x) == 5 && Math.abs(z) == 2)
                            || (Math.abs(z) == 4 && Math.abs(x) == 2));
                    set(cx + x, y, cz + z,
                            door ? Material.AIR : window ? Material.GLASS_PANE : WOOD);
                }
            }
        }
        // Toit plein en trois gradins : aucun trou au-dessus de la piece.
        for (int layer = 0; layer <= 2; layer++) {
            int minX = -5 + layer;
            int minZ = -4 + layer;
            int y = LobbyLayout.FLOOR_Y + 5 + layer;
            for (int x = minX; x <= -minX; x++) {
                for (int z = minZ; z <= -minZ; z++) {
                    set(cx + x, y, cz + z, DARK);
                }
            }
        }
        set(cx, LobbyLayout.FLOOR_Y, cz, LIGHT);
        set(cx, LobbyLayout.FLOOR_Y + 8, cz, Material.LANTERN);
        set(cx - 6, LobbyLayout.FLOOR_Y + 1, cz + 4, Material.HAY_BLOCK);
        set(cx - 7, LobbyLayout.FLOOR_Y + 1, cz + 3, Material.HAY_BLOCK);
    }

    /** Serre du nord-est : parois et toit de verre, porte au sud. */
    private void greenhouse() {
        int cx = 36;
        int cz = -28;
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                set(cx + x, LobbyLayout.FLOOR_Y, cz + z, GRASS);
            }
        }
        for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 3; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -2; z <= 2; z++) {
                    boolean wall = Math.abs(x) == 3 || Math.abs(z) == 2;
                    if (!wall) {
                        continue;
                    }
                    boolean door = z == 2 && x == 0 && y <= LobbyLayout.FLOOR_Y + 2;
                    set(cx + x, y, cz + z, door ? Material.AIR : Material.GLASS);
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                set(cx + x, LobbyLayout.FLOOR_Y + 4, cz + z, Material.GLASS);
            }
        }
        set(cx, LobbyLayout.FLOOR_Y + 5, cz, Material.GLASS);
        set(cx - 2, LobbyLayout.FLOOR_Y + 1, cz - 1, Material.SHORT_GRASS);
        set(cx + 2, LobbyLayout.FLOOR_Y + 1, cz - 1, Material.POPPY);
        set(cx + 1, LobbyLayout.FLOOR_Y + 1, cz + 1, Material.AZURE_BLUET);
        set(cx, LobbyLayout.FLOOR_Y + 4, cz, LIGHT);
    }

    /** Kiosque a musique du sud-ouest : octogone ouvert, toit et lanterne. */
    private void bandstand() {
        int cx = -38;
        int cz = 34;
        disc(cx, cz, LobbyLayout.FLOOR_Y, 3, PLAZA);
        ring(cx, cz, LobbyLayout.FLOOR_Y, 3, DARK);
        for (int[] corner : new int[][]{{-3, -3}, {-3, 3}, {3, -3}, {3, 3}}) {
            for (int y = LobbyLayout.FLOOR_Y + 1; y <= LobbyLayout.FLOOR_Y + 5; y++) {
                set(cx + corner[0], y, cz + corner[1], LOG);
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) + Math.abs(z) <= 6) {
                    set(cx + x, LobbyLayout.FLOOR_Y + 6, cz + z, DARK);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) + Math.abs(z) <= 3) {
                    set(cx + x, LobbyLayout.FLOOR_Y + 7, cz + z, WOOD);
                }
            }
        }
        set(cx, LobbyLayout.FLOOR_Y + 5, cz, LIGHT);
        set(cx, LobbyLayout.FLOOR_Y + 8, cz, GOLD);
    }

    // ---------------------------------------------------------------- ceinture

    /** Arbres, fleurs et lampadaires de la ceinture verte. */
    private void belt() {
        Material[] logs = {Material.OAK_LOG, Material.BIRCH_LOG, Material.SPRUCE_LOG};
        Material[] leaves = {Material.OAK_LEAVES, Material.BIRCH_LEAVES, Material.SPRUCE_LEAVES};
        int index = 0;
        for (int[] spot : TREES) {
            int x = spot[0];
            int z = spot[1];
            if (!onTerrace(x, z) || surface(x, z) != GRASS || !air(x, z)) {
                continue;
            }
            tree(x, LobbyLayout.FLOOR_Y, z, logs[index % logs.length], leaves[index % leaves.length]);
            index++;
        }
        Material[] flowers = {Material.SHORT_GRASS, Material.POPPY,
                Material.DANDELION, Material.AZURE_BLUET};
        int half = LobbyLayout.TERRACE_HALF;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (!onTerrace(x, z) || surface(x, z) != GRASS) {
                    continue;
                }
                if (Math.floorMod(x * 7 + z * 13, 23) != 0 || !air(x, z)) {
                    continue;
                }
                set(x, LobbyLayout.FLOOR_Y + 1, z,
                        flowers[Math.floorMod(x * 3 + z * 5, flowers.length)]);
            }
        }
        for (int[] spot : new int[][]{{-30, -36}, {-24, 34}, {30, 34}, {36, 10}, {0, 46}}) {
            if (!air(spot[0], spot[1])) {
                continue;
            }
            lampPost(spot[0], spot[1]);
        }
    }

    private boolean air(int x, int z) {
        Block block = world.getBlockAt(x, LobbyLayout.FLOOR_Y + 1, z);
        return block.getType().isAir();
    }

    // --------------------------------------------------------------- PNJ, jeu

    private void npcPedestals() {
        for (int[] column : LobbyLayout.MODE_NPC_POSITIONS) {
            npcPedestal(column[0], column[1], ROAD, DARK);
        }
        for (int[] column : new int[][]{
                LobbyLayout.PRIVATE_NPC, LobbyLayout.LEADERBOARD_NPC,
                LobbyLayout.STATS_NPC, LobbyLayout.COSMETICS_NPC,
                LobbyLayout.TRAINING_NPC, LobbyLayout.GUILD_NPC}) {
            npcPedestal(column[0], column[1], PAVE, LIGHT);
        }
    }

    /** Socle en deux etages : le PNJ se tient au-dessus, a FLOOR_Y + 3. */
    private void npcPedestal(int x, int z, Material base, Material top) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(x + dx, LobbyLayout.FLOOR_Y + 1, z + dz, base);
            }
        }
        set(x, LobbyLayout.FLOOR_Y + 2, z, top);
        set(x - 1, LobbyLayout.FLOOR_Y + 2, z, base);
        set(x + 1, LobbyLayout.FLOOR_Y + 2, z, base);
        set(x, LobbyLayout.FLOOR_Y + 2, z - 1, base);
        set(x, LobbyLayout.FLOOR_Y + 2, z + 1, base);
    }

    /** Ajoute la plaque de depart meme sur un lobby deja construit. */
    public void ensureParkourStartPlate() {
        int[] point = LobbyLayout.PARKOUR.get(0);
        set(point[0], point[2], point[1], LIGHT);
        set(point[0], point[2] + 1, point[1], Material.LIGHT_WEIGHTED_PRESSURE_PLATE);
    }

    /** Dix pads de 3x3, ecart de 2 blocs, une marche de montee par saut. */
    private void parkour() {
        for (int i = 0; i < LobbyLayout.PARKOUR.size(); i++) {
            int[] point = LobbyLayout.PARKOUR.get(i);
            Material material = i == LobbyLayout.PARKOUR.size() - 1 ? GOLD : PAVE;
            disc(point[0], point[1], point[2], 1, material);
            ring(point[0], point[1], point[2], 1, DARK);
            set(point[0], point[2] - 1, point[1], LIGHT);
            if (i == 0) {
                set(point[0], point[2], point[1], LIGHT);
                set(point[0], point[2] + 1, point[1], Material.LIGHT_WEIGHTED_PRESSURE_PLATE);
            }
            if (i == LobbyLayout.PARKOUR.size() - 1) {
                set(point[0], point[2], point[1], Material.BEACON);
            }
        }
    }

    private void dailyChest() {
        int x = LobbyLayout.DAILY_CHEST[0];
        int z = LobbyLayout.DAILY_CHEST[1];
        set(x, LobbyLayout.FLOOR_Y, z, WOOD);
        set(x, LobbyLayout.FLOOR_Y + 1, z - 1, Material.CHISELED_QUARTZ_BLOCK);
        set(x, LobbyLayout.FLOOR_Y + 1, z + 1, Material.CHISELED_QUARTZ_BLOCK);
        set(x, LobbyLayout.FLOOR_Y + 2, z - 1, LIGHT);
        set(x, LobbyLayout.FLOOR_Y + 2, z + 1, LIGHT);
        set(x, LobbyLayout.FLOOR_Y + 1, z, Material.CHEST);
        pillar(x - 2, z, LobbyLayout.FLOOR_Y + 1, 2, WOOD, Material.EMERALD_BLOCK);
        pillar(x + 2, z, LobbyLayout.FLOOR_Y + 1, 2, WOOD, Material.EMERALD_BLOCK);
    }

    private void easterEggs() {
        for (int[] egg : LobbyLayout.EASTER_EGGS) {
            set(egg[0], egg[1], egg[2], Material.BARREL);
            set(egg[0], egg[1] + 1, egg[2], Material.AIR);
        }
    }

    private void clouds() {
        for (int index = 0; index < CLOUDS.length; index++) {
            int cx = CLOUDS[index][0];
            int cz = CLOUDS[index][1];
            int radius = 4 + index % 3;
            disc(cx, cz, LobbyLayout.CLOUD_Y, radius, Material.WHITE_WOOL);
            disc(cx, cz, LobbyLayout.CLOUD_Y - 1, Math.max(2, radius - 2), Material.WHITE_WOOL);
        }
    }

    /** Villageois decoratifs, immobiles et sans interaction. */
    private void decorativeVillagers() {
        NamespacedKey key = new NamespacedKey("chiasse", "lobby_decor");
        for (Entity entity : new ArrayList<>(world.getEntities())) {
            if (entity.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) {
                entity.remove();
            }
        }
        spawnDecorVillager(key, -38.5, -32.5, Villager.Profession.FARMER);
        spawnDecorVillager(key, 35.5, -14.5, Villager.Profession.LIBRARIAN);
        spawnDecorVillager(key, -36.5, 29.5, Villager.Profession.CLERIC);
    }

    private void spawnDecorVillager(NamespacedKey key, double x, double z,
                                    Villager.Profession profession) {
        Location location = new Location(world, x, LobbyLayout.FLOOR_Y + 1, z);
        Villager villager = world.spawn(location, Villager.class, entity -> {
            entity.setAI(false);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            entity.setPersistent(true);
            entity.setCollidable(false);
            entity.setProfession(profession);
            entity.setVillagerType(Villager.Type.PLAINS);
            entity.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
        if (villager == null) {
            return;
        }
        villager.setRotation(0f, 0f);
    }

    // ----------------------------------------------------------------- formes

    private static boolean insideOctagon(int x, int z, int step) {
        int half = LobbyLayout.TERRACE_HALF - step;
        int chamfer = LobbyLayout.TERRACE_CHAMFER - 2 * step;
        return Math.abs(x) <= half && Math.abs(z) <= half
                && Math.abs(x) + Math.abs(z) <= chamfer;
    }

    private static boolean onTerrace(int x, int z) {
        return Math.abs(x) <= LobbyLayout.TERRACE_HALF && Math.abs(z) <= LobbyLayout.TERRACE_HALF
                && Math.abs(x) + Math.abs(z) <= LobbyLayout.TERRACE_CHAMFER;
    }

    /** Distance octogonale : cotes droits a {@code d}, coins coupes a 45 degres. */
    private static double octagon(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return Math.max(Math.max(ax, az), (ax + az) * 0.70710678);
    }

    /** Tout le centre est pave jusqu'a l'anneau : la place ne flotte pas sur l'herbe. */
    private static boolean inCenter(int x, int z) {
        return octagon(x, z) <= LobbyLayout.RING_OUTER;
    }

    private static boolean inRing(int x, int z) {
        double distance = octagon(x, z);
        return distance > LobbyLayout.RING_INNER - 1 && distance <= LobbyLayout.RING_OUTER;
    }

    private static boolean inAvenue(int x, int z) {
        return (Math.abs(z) <= LobbyLayout.AVENUE_HALF && Math.abs(x) <= LobbyLayout.ZONE_OUTER)
                || (Math.abs(x) <= LobbyLayout.AVENUE_HALF && Math.abs(z) <= LobbyLayout.ZONE_OUTER);
    }

    private static boolean inZone(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (az > LobbyLayout.RING_OUTER && az <= LobbyLayout.ZONE_OUTER && ax <= 22) {
            return true;
        }
        return ax > LobbyLayout.RING_OUTER && ax <= LobbyLayout.ZONE_OUTER && az <= 10;
    }

    private static boolean inPath(int x, int z) {
        for (int[] path : PATHS) {
            if (x >= path[0] && x <= path[2] && z >= path[1] && z <= path[3]) {
                return true;
            }
        }
        return false;
    }

    // ----------------------------------------------------------------- blocs

    private void set(int x, int y, int z, Material material) {
        if (x < -200 || x > 200 || z < -200 || z > 200 || y < 0 || y > 200) {
            return;
        }
        Block block = world.getBlockAt(x, y, z);
        block.setType(material, false);
    }

    private void disc(int cx, int cz, int y, int radius, Material material) {
        int squared = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= squared) {
                    set(cx + x, y, cz + z, material);
                }
            }
        }
    }

    private void ring(int cx, int cz, int y, int radius, Material material) {
        int outer = radius * radius;
        int inner = (radius - 1) * (radius - 1);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distance = x * x + z * z;
                if (distance <= outer && distance > inner) {
                    set(cx + x, y, cz + z, material);
                }
            }
        }
    }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, material);
                }
            }
        }
    }

    private void pillar(int x, int z, int y0, int height, Material base, Material top) {
        for (int i = 0; i < height; i++) {
            set(x, y0 + i, z, base);
        }
        set(x, y0 + height, z, top);
    }

    private void tree(int x, int y, int z, Material log, Material leaves) {
        for (int i = 0; i < 4; i++) {
            set(x, y + i, z, log);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 3; dy <= 5; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 4) <= 3) {
                        set(x + dx, y + dy, z + dz, leaves);
                    }
                }
            }
        }
    }
}
