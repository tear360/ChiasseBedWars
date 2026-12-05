package fr.chiasse.bedwars.services;

import fr.chiasse.bedwars.api.BwApi;

import java.util.Objects;

/**
 * Point d'accès global aux services du plugin, utilisé par les modules
 * et par les extensions tierces.
 */
public final class Services {

    private static volatile BwApi api;

    private Services() {
    }

    public static void install(BwApi instance) {
        api = Objects.requireNonNull(instance, "api");
    }

    public static BwApi api() {
        BwApi current = api;
        if (current == null) {
            throw new IllegalStateException("Le plugin ChiasseBedWars n'est pas encore initialise.");
        }
        return current;
    }

    public static boolean ready() {
        return api != null;
    }

    public static void shutdown() {
        api = null;
    }
}
