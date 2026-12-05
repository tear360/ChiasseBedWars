package fr.chiasse.bedwars.util;

import java.util.List;
import java.util.Random;

/**
 * Aleatoire partage, utilisable pour les generations reproductibles.
 */
public final class Rand {

    private static final Random SHARED = new Random();

    private Rand() {
    }

    public static Random shared() {
        return SHARED;
    }

    public static int between(int min, int max) {
        return min + SHARED.nextInt(Math.max(1, max - min + 1));
    }

    public static double between(double min, double max) {
        return min + SHARED.nextDouble() * (max - min);
    }

    public static boolean chance(double probability) {
        return SHARED.nextDouble() < probability;
    }

    public static <T> T pick(List<T> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(SHARED.nextInt(list.size()));
    }

    public static <T> T pick(T[] array) {
        if (array == null || array.length == 0) {
            return null;
        }
        return array[SHARED.nextInt(array.length)];
    }
}
