package fr.chiasse.bedwars.api;

import java.util.List;

/**
 * Point d'entrée d'une extension ChiasseBedWars.
 * Les extensions sont chargées depuis plugins/ChiasseBedWars/extensions/*.jar
 * et déclarent leur classe principale dans META-INF/chiasse-extension.properties.
 */
public interface BwExtension {

    String name();

    String version();

    default List<String> depends() {
        return List.of();
    }

    void onEnable(BwApi api);

    default void onDisable() {
    }
}
