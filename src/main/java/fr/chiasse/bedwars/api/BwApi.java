package fr.chiasse.bedwars.api;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.BwConfig;
import fr.chiasse.bedwars.core.Messages;
import fr.chiasse.bedwars.core.Tasks;
import fr.chiasse.bedwars.data.ProfileStore;
import fr.chiasse.bedwars.menu.MenuManager;

/**
 * Façade interne du plugin. Tous les modules et les extensions passent par elle :
 * aucune dépendance circulaire entre packages.
 */
public interface BwApi {

    ChiasseBedWars plugin();

    BwConfig config();

    Messages messages();

    Tasks tasks();

    ProfileStore profiles();

    MenuManager menus();

    ArenaService arenas();

    MapService maps();

    QueueService queues();

    GameService games();

    PartyService parties();

    StatsService stats();

    SocialService social();

    ReplayService replays();

    BugService bugs();

    MetricsService metrics();

    KillEffectService killEffects();

    CosmeticsService cosmetics();

    VictoryService victory();

    ChallengeService challenges();

    TrainingService training();

    AdminService admin();

    LobbyService lobby();

    ExtensionManager extensions();

    /** Vrai si le module est active par la configuration ET a demarre. */
    boolean moduleEnabled(String moduleId);
}
