package fr.chiasse.bedwars.lobby;

import org.bukkit.Location;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Definition d'un PNJ du lobby.
 */
public final class LobbyNpc {

    public String id;
    public String displayName;
    public String action;
    public EntityType type = EntityType.MANNEQUIN;
    public Location location;
    public UUID entityId;
    public String headPlayer;
    public String skin = "Steve";
    public List<String> description = new ArrayList<>();

    public LobbyNpc(String id, String displayName, String action, EntityType type, Location location) {
        this.id = id;
        this.displayName = displayName;
        this.action = action;
        this.type = type;
        this.location = location;
    }

    public String counterKey() {
        if (action != null && action.startsWith("queue:")) {
            return action.substring("queue:".length());
        }
        return null;
    }

    public LobbyNpc describe(String... lines) {
        this.description = List.of(lines);
        return this;
    }

    /** Skin de joueur utilise par le mannequin 3D. */
    public LobbyNpc skin(String playerName) {
        this.skin = playerName;
        this.headPlayer = playerName;
        return this;
    }
}
