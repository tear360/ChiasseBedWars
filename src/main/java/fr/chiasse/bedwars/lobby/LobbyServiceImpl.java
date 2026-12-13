package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.GameHandle;
import fr.chiasse.bedwars.api.LobbyService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Coeur du lobby : monde, installation, teleportation et boucle de vie.
 */
public final class LobbyServiceImpl implements LobbyService {

    private final ChiasseBedWars plugin;
    private final String worldName;
    private final double voidY;
    private final boolean buildOnStart;
    private final List<BukkitTask> tasks = new ArrayList<>();
    /** Evite le double accueil (retour de partie + respawn dans la meme seconde). */
    private final java.util.Map<java.util.UUID, Long> lastWelcome = new java.util.HashMap<>();

    private World world;
    private Location spawn;
    private NpcManager npcs;
    private HologramManager holograms;
    private CosmeticsShowcase showcase;
    private ParkourManager parkour;
    private DailyRewards dailyRewards;
    private LobbySocial social;
    private LobbySidebar sidebar;
    private boolean started;

    public LobbyServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.worldName = plugin.config().string("lobby.world", "bw_lobby");
        this.voidY = plugin.config().decimal("lobby.void-y", 40);
        this.buildOnStart = plugin.config().bool("lobby.build-on-start", true);
    }

    public void start() {
        if (started) {
            return;
        }
        if (buildOnStart) {
            purgeObsoleteLayout();
        }
        world = Bukkit.getWorld(worldName);
        if (world == null) {
            try {
                world = new WorldCreator(worldName)
                        .generator(new VoidGenerator())
                        .environment(World.Environment.NORMAL)
                        .generateStructures(false)
                        .createWorld();
            } catch (Exception exception) {
                plugin.getLogger().log(Level.SEVERE, "Impossible de creer le monde du lobby " + worldName, exception);
                return;
            }
        }
        if (world == null) {
            plugin.getLogger().severe("Monde du lobby introuvable : " + worldName);
            return;
        }
        configureWorld();

        double x = plugin.config().decimal("lobby.spawn.x", LobbyLayout.SPAWN_X);
        double y = plugin.config().decimal("lobby.spawn.y", LobbyLayout.SPAWN_Y);
        double z = plugin.config().decimal("lobby.spawn.z", LobbyLayout.SPAWN_Z);
        float yaw = (float) plugin.config().decimal("lobby.spawn.yaw", 0);
        float pitch = (float) plugin.config().decimal("lobby.spawn.pitch", 0);
        spawn = new Location(world, x, y, z, yaw, pitch);
        world.setSpawnLocation(spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ());

        boolean built = isBuilt();
        if (built && world.getBlockAt(0, LobbyLayout.FLOOR_Y, 0).getType() == Material.AIR) {
            // Le monde a ete vide ou recree : l'etat ne suffit plus.
            built = false;
        }
        int layoutVersion = layoutVersion();
        if (buildOnStart && (!built || layoutVersion < LobbyLayout.LAYOUT_VERSION)) {
            new LobbyBuilder(world).build();
            markBuilt();
        }
        // Migration douce : les lobbys deja construits recoivent quand meme
        // la plaque de pression du parcours.
        new LobbyBuilder(world).ensureParkourStartPlate();

        sidebar = new LobbySidebar(plugin);
        holograms = new HologramManager(plugin, world);
        npcs = new NpcManager(plugin, world);
        parkour = new ParkourManager(plugin, this);
        dailyRewards = new DailyRewards(plugin, this);
        social = new LobbySocial(plugin, this);

        // Les hologrammes precedents peuvent avoir survecu a un arret brutal.
        holograms.purgeLegacy();
        npcs.spawnDefaults();
        showcase = new CosmeticsShowcase(plugin, world);
        showcase.build();
        holograms.refreshMain();
        holograms.refreshLeaderboard();
        holograms.rotate();

        tasks.add(plugin.tasks().timer(20, 20, sidebar::tick));
        tasks.add(plugin.tasks().timer(20, 20, npcs::tickLook));
        tasks.add(plugin.tasks().timer(10, 10, this::tickTrails));
        tasks.add(plugin.tasks().timer(40, 40, npcs::tickCounters));
        tasks.add(plugin.tasks().timer(100, 100, holograms::rotate));
        tasks.add(plugin.tasks().timer(20, 20, parkour::tick));
        tasks.add(plugin.tasks().timer(20, 20, dailyRewards::tick));

        started = true;
        plugin.getLogger().info("Lobby pret : " + worldName + " (" + world.getLoadedChunks().length + " chunks)");
    }

    private void configureWorld() {
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setTime(6000);
        world.setStorm(false);
        world.setThundering(false);
        world.setWeatherDuration(Integer.MAX_VALUE);
        world.setAutoSave(true);
        world.setKeepSpawnInMemory(true);
        world.getWorldBorder().setCenter(0, 0);
        world.getWorldBorder().setSize(420);

        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_FIRE_TICK, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setGameRule(GameRule.DO_ENTITY_DROPS, false);
        world.setGameRule(GameRule.FALL_DAMAGE, false);
        world.setGameRule(GameRule.DO_INSOMNIA, false);
        world.setGameRule(GameRule.DISABLE_RAIDS, true);
        world.setGameRule(GameRule.NATURAL_REGENERATION, true);
        world.setGameRule(GameRule.SHOW_DEATH_MESSAGES, false);
        world.setGameRule(GameRule.DO_PATROL_SPAWNING, false);
        world.setGameRule(GameRule.DO_TRADER_SPAWNING, false);
        world.setGameRule(GameRule.MOB_GRIEFING, false);
        world.setGameRule(GameRule.RANDOM_TICK_SPEED, 0);
        world.setGameRule(GameRule.SPAWN_RADIUS, 0);
    }

    private File stateFile() {
        return new File(plugin.getDataFolder(), "lobby-state.yml");
    }

    /**
     * Le generateur ne nettoie pas les anciens blocs : quand la disposition a
     * change, on efface les fichiers de region du monde (monde non charge) pour
     * repartir d'un vide parfait avant la reconstruction complete.
     */
    private void purgeObsoleteLayout() {
        if (Bukkit.getWorld(worldName) != null) {
            return;
        }
        int current = layoutVersion();
        if (current >= LobbyLayout.LAYOUT_VERSION) {
            return;
        }
        File folder = lobbyWorldFolder();
        if (!folder.isDirectory()) {
            return;
        }
        plugin.getLogger().info("Lobby : ancien monde dans " + folder.getPath());
        for (String part : new String[]{"region", "entities", "poi"}) {
            deleteTree(new File(folder, part));
        }
        deleteTree(stateFile());
        plugin.getLogger().info("Lobby version " + current + " remplace par la version "
                + LobbyLayout.LAYOUT_VERSION + " : reconstruction complete.");
    }

    /**
     * Dossier disque du monde du lobby. Depuis Paper 26.1 les mondes crees par
     * un plugin vivent dans world/dimensions/minecraft/&lt;nom&gt; ; les versions
     * precedentes utilisaient la racine du serveur. On retient le dossier qui
     * contient vraiment des regions.
     */
    private File lobbyWorldFolder() {
        File container = Bukkit.getWorldContainer();
        File legacy = new File(container, worldName);
        File[] children = container.listFiles();
        if (children != null) {
            for (File child : children) {
                if (!child.isDirectory() || child.equals(legacy)) {
                    continue;
                }
                File nested = new File(child, "dimensions/minecraft/" + worldName);
                if (new File(nested, "region").isDirectory()) {
                    return nested;
                }
            }
        }
        return legacy;
    }

    private void deleteTree(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        if (!file.delete()) {
            plugin.getLogger().warning("Impossible de supprimer " + file.getPath());
        }
    }

    private boolean isBuilt() {
        File file = stateFile();
        if (!file.exists()) {
            return world.getBlockAt(0, LobbyLayout.FLOOR_Y, 0).getType() != Material.AIR;
        }
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        return configuration.getBoolean("built", false);
    }

    private int layoutVersion() {
        File file = stateFile();
        if (!file.exists()) {
            return 0;
        }
        return YamlConfiguration.loadConfiguration(file)
                .getInt("layout-version", 1);
    }

    private void markBuilt() {
        try {
            YamlConfiguration configuration = new YamlConfiguration();
            configuration.set("built", true);
            configuration.set("layout-version", LobbyLayout.LAYOUT_VERSION);
            configuration.set("built-at", System.currentTimeMillis());
            configuration.save(stateFile());
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Impossible d'enregistrer l'etat du lobby", exception);
        }
    }

    @Override
    public void send(Player player) {
        if (player == null) {
            return;
        }
        if (!Bukkit.isPrimaryThread()) {
            plugin.tasks().run(() -> send(player));
            return;
        }
        if (!started || world == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastWelcome.getOrDefault(player.getUniqueId(), 0L) < 800L) {
            return;
        }
        lastWelcome.put(player.getUniqueId(), now);
        BwApi api = Services.ready() ? Services.api() : null;
        if (api != null && api.games() != null) {
            Optional<GameHandle> game = api.games().byPlayer(player.getUniqueId());
            if (game.isPresent() && game.get().running()) {
                return;
            }
        }
        if (api != null && api.training() != null && api.training().inTraining(player.getUniqueId())) {
            api.training().leave(player.getUniqueId());
        }

        parkour.quit(player);
        player.teleport(spawn);
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setFallDistance(0);
        player.setFireTicks(0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setExhaustion(0f);
        player.setExp(0f);
        player.setLevel(0);
        player.setTotalExperience(0);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
        player.setHealth(Math.min(20.0, player.getMaxHealth()));
        LobbyItems.give(player);
        sidebar.apply(player);

        player.setPlayerListHeaderFooter(
                Text.color("&6&lCHIASSEGAMES\n&7Château du lobby"),
                Text.color("&eplay.chiasse.fr"));

        if (api != null && api.moduleEnabled("lobby") && api.profiles() != null) {
            PlayerProfile profile = api.profiles().get(player.getUniqueId(), player.getName());
            if (profile.settings.lobbyAnnouncements) {
                player.showTitle(Title.title(
                        Text.c("&6&lCHIASSEGAMES"),
                        Text.c("&f&lLE CHÂTEAU DES JEUX &7· &eBienvenue " + player.getName()),
                        Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(2), Duration.ofMillis(500))));
                api.messages().sendRaw(player, "&8» &7Bienvenue &e" + player.getName()
                        + "&7 ! Ouvre la &eboussole &7pour choisir un mode.");
            }
            if (profile.settings.particlesEnabled) {
                joinParticles(player);
            }
            if (profile.settings.soundsEnabled) {
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.3f);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.4f, 2.0f);
            }
        }
    }

    private void joinParticles(Player player) {
        Location center = player.getLocation();
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2 * i / 32;
            double x = Math.cos(angle) * 1.3;
            double z = Math.sin(angle) * 1.3;
            player.getWorld().spawnParticle(Particle.END_ROD, center.clone().add(x, 0.2, z), 1, 0, 0.02, 0, 0);
        }
    }

    @Override
    public boolean inLobby(Player player) {
        return world != null && player != null && player.getWorld() != null
                && player.getWorld().getName().equals(world.getName());
    }

    @Override
    public void build() {
        if (world == null) {
            return;
        }
        new LobbyBuilder(world).build();
        markBuilt();
        if (npcs != null) {
            npcs.removeAll();
            npcs.spawnDefaults();
        }
        if (showcase != null) {
            showcase.removeAll();
            showcase.build();
        }
        if (holograms != null) {
            holograms.removeAll();
            holograms.refreshMain();
            holograms.refreshLeaderboard();
            holograms.rotate();
        }
        plugin.getLogger().info("Lobby reconstruit.");
    }

    @Override
    public World world() {
        return world;
    }

    @Override
    public void refresh() {
        if (!started) {
            return;
        }
        if (npcs != null) {
            npcs.tickCounters();
        }
        if (holograms != null) {
            holograms.rotate();
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (inLobby(player)) {
                LobbyItems.give(player);
                if (sidebar != null) {
                    sidebar.apply(player);
                }
            }
        }
    }

    public void stop() {
        for (BukkitTask task : tasks) {
            if (task != null) {
                task.cancel();
            }
        }
        tasks.clear();
        if (npcs != null) {
            npcs.removeAll();
        }
        if (holograms != null) {
            holograms.removeAll();
        }
        if (showcase != null) {
            showcase.removeAll();
        }
        started = false;
    }

    @Override
    public void shutdown() {
        stop();
        if (world != null) {
            for (Player player : new ArrayList<>(world.getPlayers())) {
                World fallback = Bukkit.getWorlds().stream()
                        .filter(other -> !other.equals(world))
                        .findFirst().orElse(null);
                if (fallback != null) {
                    player.teleport(fallback.getSpawnLocation());
                }
            }
            world.save();
            Bukkit.unloadWorld(world, true);
            world = null;
        }
    }

    // ------------------------------------------------------------- accesseurs

    public Location spawnLocation() {
        return spawn == null ? null : spawn.clone();
    }

    public double voidY() {
        return voidY;
    }

    public NpcManager npcs() {
        return npcs;
    }

    public HologramManager holograms() {
        return holograms;
    }

    public ParkourManager parkour() {
        return parkour;
    }

    public DailyRewards dailyRewards() {
        return dailyRewards;
    }

    public LobbySocial social() {
        return social;
    }

    public LobbySidebar sidebar() {
        return sidebar;
    }

    public boolean started() {
        return started;
    }

    public String worldName() {
        return worldName;
    }

    public boolean nearSpawn(Player player) {
        return inLobby(player) && player.getLocation().distanceSquared(spawn) < 4096;
    }

    /** Trainees cosmetiques des joueurs dans le lobby. */
    private void tickTrails() {
        if (!Services.ready() || Services.api().profiles() == null) {
            return;
        }
        for (Player player : world.getPlayers()) {
            PlayerProfile profile = Services.api().profiles().get(player.getUniqueId(), player.getName());
            if (!profile.settings.particlesEnabled) {
                continue;
            }
            String trail = profile.cosmetics.particleTrail == null ? "NONE" : profile.cosmetics.particleTrail.toUpperCase();
            if (trail.equals("NONE") || trail.isBlank()) {
                continue;
            }
            Particle particle = switch (trail) {
                case "FLAME" -> Particle.FLAME;
                case "HEART" -> Particle.HEART;
                case "NOTE" -> Particle.NOTE;
                case "CLOUD" -> Particle.CLOUD;
                case "SPARK" -> Particle.END_ROD;
                case "SOUL" -> Particle.SOUL;
                default -> null;
            };
            if (particle != null) {
                player.getWorld().spawnParticle(particle, player.getLocation().add(0, 0.1, 0), 2, 0.2, 0.05, 0.2, 0.01);
            }
        }
    }

    public CosmeticsShowcase showcase() {
        return showcase;
    }

    public void giveLobbyItems(Player player) {
        LobbyItems.give(player);
    }

    public ItemStack placeholder(String id) {
        return Items.make(Material.STONE, LobbyItems.coloredName(id));
    }
}
