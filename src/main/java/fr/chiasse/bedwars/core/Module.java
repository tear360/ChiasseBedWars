package fr.chiasse.bedwars.core;

/**
 * Un module autonome du plugin. Tous les modules peuvent etre desactives
 * individuellement via modules.<id>.enabled dans config.yml.
 */
public interface Module {

    /** Cle de configuration, par exemple "replays". */
    String id();

    /** Demarre le module. */
    void start();

    /** Arrete le module et libere ses ressources. */
    default void stop() {
    }

    /** Appele apres l'arret de tous les modules pour les nettoyages finaux. */
    default void shutdown() {
    }
}
