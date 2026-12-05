package fr.chiasse.bedwars.services;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.AdminService;
import fr.chiasse.bedwars.api.ArenaService;
import fr.chiasse.bedwars.api.BugService;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.ChallengeService;
import fr.chiasse.bedwars.api.CosmeticsService;
import fr.chiasse.bedwars.api.ExtensionManager;
import fr.chiasse.bedwars.api.GameService;
import fr.chiasse.bedwars.api.KillEffectService;
import fr.chiasse.bedwars.api.LobbyService;
import fr.chiasse.bedwars.api.MapService;
import fr.chiasse.bedwars.api.MetricsService;
import fr.chiasse.bedwars.api.PartyService;
import fr.chiasse.bedwars.api.QueueService;
import fr.chiasse.bedwars.api.ReplayService;
import fr.chiasse.bedwars.api.SocialService;
import fr.chiasse.bedwars.api.StatsService;
import fr.chiasse.bedwars.api.TrainingService;
import fr.chiasse.bedwars.api.VictoryService;
import fr.chiasse.bedwars.core.BwConfig;
import fr.chiasse.bedwars.core.Messages;
import fr.chiasse.bedwars.core.Tasks;
import fr.chiasse.bedwars.data.ProfileStore;
import fr.chiasse.bedwars.menu.MenuManager;

/**
 * Implementation de la façade. Les services sont injectes au démarrage des modules,
 * ce qui évite toute dépendance circulaire entre packages.
 */
public final class CoreApi implements BwApi {

    private final ChiasseBedWars plugin;

    private ArenaService arenas;
    private MapService maps;
    private QueueService queues;
    private GameService games;
    private PartyService parties;
    private StatsService stats;
    private SocialService social;
    private ReplayService replays;
    private BugService bugs;
    private MetricsService metrics;
    private KillEffectService killEffects;
    private CosmeticsService cosmetics;
    private ChallengeService challenges;
    private TrainingService training;
    private AdminService admin;
    private LobbyService lobby;
    private VictoryService victory;
    private ExtensionManager extensions;

    public CoreApi(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public ChiasseBedWars plugin() {
        return plugin;
    }

    @Override
    public BwConfig config() {
        return plugin.config();
    }

    @Override
    public Messages messages() {
        return plugin.messages();
    }

    @Override
    public Tasks tasks() {
        return plugin.tasks();
    }

    @Override
    public ProfileStore profiles() {
        return plugin.profiles();
    }

    @Override
    public MenuManager menus() {
        return plugin.menus();
    }

    @Override
    public ArenaService arenas() {
        return arenas;
    }

    public void arenas(ArenaService service) {
        this.arenas = service;
    }

    @Override
    public MapService maps() {
        return maps;
    }

    public void maps(MapService service) {
        this.maps = service;
    }

    @Override
    public QueueService queues() {
        return queues;
    }

    public void queues(QueueService service) {
        this.queues = service;
    }

    @Override
    public GameService games() {
        return games;
    }

    public void games(GameService service) {
        this.games = service;
    }

    @Override
    public PartyService parties() {
        return parties;
    }

    public void parties(PartyService service) {
        this.parties = service;
    }

    @Override
    public StatsService stats() {
        return stats;
    }

    public void stats(StatsService service) {
        this.stats = service;
    }

    @Override
    public SocialService social() {
        return social;
    }

    public void social(SocialService service) {
        this.social = service;
    }

    @Override
    public ReplayService replays() {
        return replays;
    }

    public void replays(ReplayService service) {
        this.replays = service;
    }

    @Override
    public BugService bugs() {
        return bugs;
    }

    public void bugs(BugService service) {
        this.bugs = service;
    }

    @Override
    public MetricsService metrics() {
        return metrics;
    }

    public void metrics(MetricsService service) {
        this.metrics = service;
    }

    @Override
    public KillEffectService killEffects() {
        return killEffects;
    }

    public void killEffects(KillEffectService service) {
        this.killEffects = service;
    }

    @Override
    public CosmeticsService cosmetics() {
        return cosmetics;
    }

    public void cosmetics(CosmeticsService service) {
        this.cosmetics = service;
    }

    @Override
    public ChallengeService challenges() {
        return challenges;
    }

    public void challenges(ChallengeService service) {
        this.challenges = service;
    }

    @Override
    public TrainingService training() {
        return training;
    }

    public void training(TrainingService service) {
        this.training = service;
    }

    @Override
    public AdminService admin() {
        return admin;
    }

    public void admin(AdminService service) {
        this.admin = service;
    }

    @Override
    public LobbyService lobby() {
        return lobby;
    }

    public void lobby(LobbyService service) {
        this.lobby = service;
    }

    @Override
    public VictoryService victory() {
        return victory;
    }

    public void victory(VictoryService service) {
        this.victory = service;
    }

    @Override
    public ExtensionManager extensions() {
        return extensions;
    }

    public void extensions(ExtensionManager manager) {
        this.extensions = manager;
    }

    @Override
    public boolean moduleEnabled(String moduleId) {
        return plugin.modules() != null && plugin.modules().isStarted(moduleId);
    }

    /** Libellé lisible de l'état d'un module. */
    public String describeModule(String moduleId) {
        if (!plugin.config().module(moduleId)) {
            return "désactivé";
        }
        return plugin.modules().isStarted(moduleId) ? "actif" : "non démarré";
    }
}
