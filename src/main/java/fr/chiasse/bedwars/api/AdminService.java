package fr.chiasse.bedwars.api;

import org.bukkit.entity.Player;

/**
 * Panneau d'administration en jeu.
 */
public interface AdminService {

    void openPanel(Player viewer);

    void openGames(Player viewer);

    void openWorlds(Player viewer);

    void openQueues(Player viewer);

    void openGenerators(Player viewer);

    void openErrors(Player viewer);

    void openPerformance(Player viewer);

    void toggleDebug(Player viewer);

    boolean debug();

    void shutdown();
}
