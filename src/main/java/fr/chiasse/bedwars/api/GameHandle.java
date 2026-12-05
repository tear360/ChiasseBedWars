package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameState;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.ThemeId;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Vue d'une partie depuis l'extérieur du module de jeu.
 */
public interface GameHandle {

    String id();

    GameState state();

    String arenaName();

    String mapName();

    ThemeId theme();

    GameModeType mode();

    GameVariant variant();

    boolean ranked();

    boolean running();

    boolean joinable();

    int maxPlayers();

    int playerCount();

    int aliveTeams();

    List<UUID> players();

    List<UUID> spectators();

    boolean contains(UUID player);

    boolean isSpectator(UUID player);

    /** Ajoute un joueur (ou un spectateur) ; false si la partie refuse. */
    boolean addPlayer(UUID player, boolean spectator);

    /** Retire un joueur (quitter, deconnexion, kick). */
    void removePlayer(UUID player, boolean quit);

    void forceStop(String reason);

    long startedAt();

    Map<String, Object> snapshot();
}
