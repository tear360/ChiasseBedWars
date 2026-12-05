package fr.chiasse.bedwars.sheepwars.game;

import fr.chiasse.bedwars.model.TeamColor;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Equipe SheepWars : couleur, membres et etat d'elimination.
 */
public final class SwTeam {

    private final TeamColor color;
    private final Set<UUID> members = new LinkedHashSet<>();
    private boolean eliminated;

    public SwTeam(TeamColor color) {
        this.color = color;
    }

    public TeamColor color() {
        return color;
    }

    public Set<UUID> members() {
        return members;
    }

    public void add(UUID player) {
        members.add(player);
    }

    public int size() {
        return members.size();
    }

    public boolean eliminated() {
        return eliminated;
    }

    public void eliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public String colored() {
        return color.colorCode() + color.display();
    }
}
