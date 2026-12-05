package fr.chiasse.bedwars.sheepwars.sheep;

/**
 * Capacite declenchee par un mouton a l'impact.
 *
 * Ajouter un mouton = ajouter un SheepType, une entree dans le registre de
 * capacites et sa configuration. Aucune classe du systeme principal ne doit
 * etre modifiee.
 */
public interface SheepAbility {

    /** Identifiant du type de mouton pris en charge. */
    String id();

    void impact(SwImpact impact);
}
