package fr.chiasse.bedwars.api;

import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Lobby vivant : monde, téléportation et construction.
 */
public interface LobbyService {

    void send(Player player);

    boolean inLobby(Player player);

    void build();

    World world();

    void refresh();

    void shutdown();
}
