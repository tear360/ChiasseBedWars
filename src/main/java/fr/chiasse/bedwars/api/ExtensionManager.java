package fr.chiasse.bedwars.api;

import java.util.List;

/**
 * Chargement et cycle de vie des extensions.
 */
public interface ExtensionManager {

    void loadAll();

    void unloadAll();

    List<String> names();

    int count();

    BwApi api();
}
