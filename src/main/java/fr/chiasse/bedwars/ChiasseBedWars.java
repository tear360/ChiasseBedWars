package fr.chiasse.bedwars;

import fr.chiasse.bedwars.admin.AdminModule;
import fr.chiasse.bedwars.arena.ArenaModule;
import fr.chiasse.bedwars.bugs.BugModule;
import fr.chiasse.bedwars.challenges.ChallengesModule;
import fr.chiasse.bedwars.commands.CommandRegistrar;
import fr.chiasse.bedwars.core.BwConfig;
import fr.chiasse.bedwars.core.Messages;
import fr.chiasse.bedwars.core.ModuleManager;
import fr.chiasse.bedwars.core.Tasks;
import fr.chiasse.bedwars.data.ProfileStore;
import fr.chiasse.bedwars.ending.VictoryModule;
import fr.chiasse.bedwars.gamemode.BedWarsGameMode;
import fr.chiasse.bedwars.gamemode.GameModeManager;
import fr.chiasse.bedwars.game.GameModule;
import fr.chiasse.bedwars.lobby.LobbyModule;
import fr.chiasse.bedwars.mapgen.MapgenModule;
import fr.chiasse.bedwars.matchmaking.MatchmakingModule;
import fr.chiasse.bedwars.menu.MenuListener;
import fr.chiasse.bedwars.menu.MenuManager;
import fr.chiasse.bedwars.metrics.MetricsModule;
import fr.chiasse.bedwars.party.PartyModule;
import fr.chiasse.bedwars.privategame.PrivateModule;
import fr.chiasse.bedwars.queue.QueueModule;
import fr.chiasse.bedwars.replay.ReplayModule;
import fr.chiasse.bedwars.services.CoreApi;
import fr.chiasse.bedwars.services.ExtensionManagerImpl;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.social.GuildModule;
import fr.chiasse.bedwars.social.SocialModule;
import fr.chiasse.bedwars.stats.StatsModule;
import fr.chiasse.bedwars.training.TrainingModule;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Point d'entrée du plugin ChiasseBedWars.
 *
 * Les modules sont démarrés dans un ordre de dépendances explicite, puis leurs
 * services sont publiés dans la façade CoreApi. Aucun package ne dépend d'un
 * autre par construction : tout passe par les interfaces de fr.chiasse.bedwars.api.
 */
public final class ChiasseBedWars extends JavaPlugin {

    private static ChiasseBedWars instance;

    private BwConfig config;
    private Messages messages;
    private Tasks tasks;
    private ProfileStore profiles;
    private MenuManager menus;
    private ModuleManager modules;
    private GameModeManager gamemodes;
    private CoreApi core;
    private ExtensionManagerImpl extensions;

    private MetricsModule metricsModule;
    private StatsModule statsModule;
    private ChallengesModule challengesModule;
    private SocialModule socialModule;
    private GuildModule guildModule;
    private MapgenModule mapgenModule;
    private ArenaModule arenaModule;
    private ReplayModule replayModule;
    private VictoryModule victoryModule;
    private GameModule gameModule;
    private PartyModule partyModule;
    private MatchmakingModule matchmakingModule;
    private QueueModule queueModule;
    private PrivateModule privateModule;
    private LobbyModule lobbyModule;
    private TrainingModule trainingModule;
    private BugModule bugModule;
    private AdminModule adminModule;
    private SheepWarsModule sheepWarsModule;

    public static ChiasseBedWars get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        long started = System.nanoTime();

        saveDefaultConfig();
        saveResourceIfMissing("messages.yml");

        config = new BwConfig(this);
        messages = new Messages(this);
        tasks = new Tasks(this);
        profiles = new ProfileStore(this);
        menus = new MenuManager(this);
        modules = new ModuleManager(this);
        gamemodes = new GameModeManager(this);
        core = new CoreApi(this);

        Services.install(core);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);

        wireModules();

        extensions = new ExtensionManagerImpl(this, core);
        core.extensions(extensions);
        extensions.loadAll();

        CommandRegistrar.register(this);

        commands();
        periodicFlush();

        long duration = (System.nanoTime() - started) / 1_000_000;
        getLogger().info("ChiasseBedWars " + getPluginMeta().getVersion() + " pret en " + duration + " ms ("
                + modules.activeCount() + " modules actifs).");
    }

    private void saveResourceIfMissing(String name) {
        java.io.File file = new java.io.File(getDataFolder(), name);
        if (!file.exists() && getResource(name) != null) {
            saveResource(name, false);
        }
    }

    private void wireModules() {
        metricsModule = new MetricsModule(this);
        if (modules.start(metricsModule)) {
            core.metrics(metricsModule.service());
        }

        statsModule = new StatsModule(this);
        if (modules.start(statsModule)) {
            core.stats(statsModule.service());
        }

        challengesModule = new ChallengesModule(this);
        if (modules.start(challengesModule)) {
            core.challenges(challengesModule.service());
        }

        socialModule = new SocialModule(this);
        if (modules.start(socialModule)) {
            core.social(socialModule.service());
        }

        guildModule = new GuildModule(this);
        modules.start(guildModule);

        mapgenModule = new MapgenModule(this);
        if (modules.start(mapgenModule)) {
            core.maps(mapgenModule.service());
        }

        arenaModule = new ArenaModule(this);
        if (modules.start(arenaModule)) {
            core.arenas(arenaModule.service());
        }

        replayModule = new ReplayModule(this);
        if (modules.start(replayModule)) {
            core.replays(replayModule.service());
        }

        victoryModule = new VictoryModule(this);
        if (modules.start(victoryModule)) {
            core.victory(victoryModule.victoryService());
            core.killEffects(victoryModule.killEffectService());
            core.cosmetics(victoryModule.cosmeticsService());
        }

        gameModule = new GameModule(this);
        if (modules.start(gameModule)) {
            core.games(gameModule.service());
        }

        partyModule = new PartyModule(this);
        if (modules.start(partyModule)) {
            core.parties(partyModule.service());
        }

        matchmakingModule = new MatchmakingModule(this);
        modules.start(matchmakingModule);

        queueModule = new QueueModule(this);
        if (modules.start(queueModule)) {
            core.queues(queueModule.service());
        }

        privateModule = new PrivateModule(this);
        modules.start(privateModule);

        lobbyModule = new LobbyModule(this);
        if (modules.start(lobbyModule)) {
            core.lobby(lobbyModule.service());
        }

        trainingModule = new TrainingModule(this);
        if (modules.start(trainingModule)) {
            core.training(trainingModule.service());
        }

        bugModule = new BugModule(this);
        if (modules.start(bugModule)) {
            core.bugs(bugModule.service());
        }

        sheepWarsModule = new SheepWarsModule(this);
        modules.start(sheepWarsModule);

        gamemodes.register(new BedWarsGameMode(this));

        adminModule = new AdminModule(this);
        if (modules.start(adminModule)) {
            core.admin(adminModule.service());
        }
    }

    private void commands() {
        getLogger().info("Commandes enregistrees : /bw, /bugreport, /friend, /party, /guild, /stats, /replay, /train, /cosmetics, /language");
    }

    private void periodicFlush() {
        tasks.timerSeconds(180, 180, () -> {
            if (profiles != null) {
                profiles.flush();
            }
        });
    }

    @Override
    public void onDisable() {
        if (extensions != null) {
            extensions.unloadAll();
        }
        if (modules != null) {
            modules.stopAll();
        }
        if (gamemodes != null) {
            gamemodes.shutdown();
        }
        Services.shutdown();
        if (profiles != null) {
            profiles.shutdown();
        }
        getLogger().info("ChiasseBedWars arrete proprement.");
    }

    public BwConfig config() {
        return config;
    }

    public Messages messages() {
        return messages;
    }

    public Tasks tasks() {
        return tasks;
    }

    public ProfileStore profiles() {
        return profiles;
    }

    public MenuManager menus() {
        return menus;
    }

    public ModuleManager modules() {
        return modules;
    }

    public GameModeManager gamemodes() {
        return gamemodes;
    }

    public SheepWarsModule sheepWars() {
        return sheepWarsModule;
    }

    public CoreApi core() {
        return core;
    }

    public ExtensionManagerImpl extensions() {
        return extensions;
    }

    public StatsModule statsModule() {
        return statsModule;
    }

    public TrainingModule trainingModule() {
        return trainingModule;
    }

    public GuildModule guildModule() {
        return guildModule;
    }

    public PrivateModule privateModule() {
        return privateModule;
    }

    public SocialModule socialModule() {
        return socialModule;
    }

    public BugModule bugModule() {
        return bugModule;
    }
}
