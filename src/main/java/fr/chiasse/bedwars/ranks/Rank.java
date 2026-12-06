package fr.chiasse.bedwars.ranks;

import java.util.List;

/**
 * Rang defini dans ranks.yml.
 *
 * @param id          identifiant en minuscules (/rank set joueur vip)
 * @param display     nom affiche (codes couleur autorises)
 * @param prefix      prefixe de tablist (codes couleur autorises)
 * @param weight      priorite : plus grand = plus haut
 * @param defaultRank rang attribue aux joueurs sans rang
 * @param permissions noeuds de permission accordes (jokers acceptes)
 */
public record Rank(String id, String display, String prefix, int weight,
                   boolean defaultRank, List<String> permissions) {

    public Rank {
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
        display = display == null || display.isBlank() ? id : display;
        prefix = prefix == null ? "" : prefix;
    }

    public String prefixFor(String playerName) {
        return prefix + (playerName == null ? "" : playerName);
    }
}
