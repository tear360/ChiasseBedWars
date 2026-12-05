package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.MapTemplate;
import fr.chiasse.bedwars.model.ThemeId;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Génération, validation, templates et vote de maps.
 */
public interface MapService {

    /** Génère une arène complète (monde inclus) pour un thème et une seed. */
    Arena generate(ThemeId theme, GameModeType mode, long seed);

    /** Génération avec seed aléatoire mais reproductible via le retour de l'arène. */
    Arena generateRandom(ThemeId theme, GameModeType mode);

    /** Dernier rapport de validation (texte lisible). */
    String lastValidationReport();

    /** Validation complète d'une arène existante. */
    boolean validate(Arena arena);

    // ---- templates ----
    MapTemplate saveTemplate(String name, Arena arena);

    Collection<MapTemplate> templates();

    Optional<MapTemplate> template(String name);

    Arena instantiate(MapTemplate template, String instanceName);

    boolean deleteTemplate(String name);

    void updateTemplate(MapTemplate template);

    // ---- rotation ----
    ThemeId nextRotationTheme();

    void recordPlayed(ThemeId theme);

    Map<ThemeId, Long> lastPlayed();

    // ---- vote ----
    void vote(UUID player, ThemeId theme);

    Map<ThemeId, Integer> votes();

    Optional<ThemeId> winningTheme();

    void resetVotes();

    int voterCount();

    void shutdown();
}
