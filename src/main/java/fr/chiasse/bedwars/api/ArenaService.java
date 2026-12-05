package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.ThemeId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Gestion des mondes et des arènes. Le module de jeu se contente de demander
 * une arène prête à jouer et la libère à la fin.
 */
public interface ArenaService {

    Collection<Arena> all();

    Optional<Arena> byName(String name);

    List<Arena> templates(GameModeType mode, ThemeId theme);

    /**
     * Reserve une arène jouable dans son propre monde : template sauvegardé,
     * arène manuelle, ou génération procédurale si nécessaire.
     */
    Optional<Arena> allocate(GameModeType mode, ThemeId theme, String preferredArena, GameSettings settings);

    /** Libère l'arène : monde temporaire déchargé et supprimé. */
    void release(Arena arena);

    void save(Arena arena);

    boolean delete(String name);

    Arena register(Arena arena);

    // ---- edition en jeu (map editor) ----
    Arena createManual(String name, ThemeId theme, GameModeType mode, org.bukkit.World world, String author);

    void setTeamSpawn(Arena arena, fr.chiasse.bedwars.model.TeamColor team, org.bukkit.Location location);

    void setTeamBed(Arena arena, fr.chiasse.bedwars.model.TeamColor team, org.bukkit.Location location);

    void setCenter(Arena arena, org.bukkit.Location location);

    void setSpectator(Arena arena, org.bukkit.Location location);

    void setBounds(Arena arena, org.bukkit.Location first, org.bukkit.Location second);

    void addGenerator(Arena arena, fr.chiasse.bedwars.model.GeneratorType type, org.bukkit.Location location, fr.chiasse.bedwars.model.TeamColor team);

    boolean removeGenerator(Arena arena, org.bukkit.Location location);

    /** Cree un monde vide pour l'edition. */
    org.bukkit.World createEditingWorld(String name);

    int loadedWorlds();

    void cleanupOrphans();

    void shutdown();
}
