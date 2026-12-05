package fr.chiasse.bedwars.gamemode;

import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Un mode de jeu de la plateforme (BedWars, SheepWars...).
 *
 * Le Core ne connait que cette interface : chaque mode gere ses parties, ses
 * files, ses maps et ses statistiques derriere elle. Un mode ne depend jamais
 * d'un autre mode.
 */
public interface GameMode {

    /** Identifiant stable, minuscule, sans espace (bedwars, sheepwars). */
    String id();

    /** Nom affiche. */
    String display();

    /** Courte description affichee dans le selecteur. */
    String description();

    /** Icone du selecteur. */
    Material icon();

    /** Vrai si le mode est actif (module demarre et configure). */
    boolean available();

    /** Ouvre l'interface principale du mode. */
    void openMenu(Player player);

    /** Rejoint la file par defaut du mode. */
    void quickJoin(Player player);

    /** Quitte la file ou la partie en cours. */
    void leave(Player player);

    /** Nombre de joueurs actuellement dans une partie de ce mode. */
    int playing();

    /** Nombre de joueurs en file d'attente. */
    int waiting();
}
