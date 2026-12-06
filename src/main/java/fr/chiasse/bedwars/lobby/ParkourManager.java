package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Parcours du lobby : chronometre, checkpoints et recompense quotidienne.
 */
public final class ParkourManager {

    public static final String BEST_KEY = "lobby_parkour_best";
    public static final String REWARD_KEY = "lobby_parkour_reward_day";

    private final ChiasseBedWars plugin;
    private final LobbyServiceImpl lobby;
    private final boolean enabled;
    private final long rewardCoins;
    private final Map<UUID, Run> runs = new HashMap<>();

    public ParkourManager(ChiasseBedWars plugin, LobbyServiceImpl lobby) {
        this.plugin = plugin;
        this.lobby = lobby;
        this.enabled = plugin.config().bool("lobby.parkour.enabled", true);
        this.rewardCoins = plugin.config().longValue("lobby.parkour.reward-coins", 50);
    }

    private static final class Run {
        int checkpoint;
        long startedAt;
        boolean finished;
    }

    public void onMove(Player player, Location to) {
        if (!enabled || lobby.world() == null || !player.getWorld().equals(lobby.world())) {
            return;
        }
        if (to.getY() < lobby.voidY()) {
            if (runs.containsKey(player.getUniqueId())) {
                reset(player, true);
            }
            player.teleport(lobby.spawnLocation());
            return;
        }
        Run run = runs.get(player.getUniqueId());
        if (run == null) {
            if (onStartPlate(player)) {
                start(player);
            }
            return;
        }
        if (run.finished) {
            return;
        }
        int next = run.checkpoint + 1;
        if (next < LobbyLayout.PARKOUR.size() && near(player, next, 1.7)) {
            run.checkpoint = next;
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.8f);
            if (next == LobbyLayout.PARKOUR.size() - 1) {
                finish(player, run);
            }
        }
    }

    /** Le chrono ne part que sur la plaque de pression du depart. */
    private boolean onStartPlate(Player player) {
        Location plate = LobbyLayout.parkourStartPlate(lobby.world());
        if (plate == null) {
            return false;
        }
        org.bukkit.block.Block block = plate.getBlock();
        if (!block.getType().name().endsWith("_PRESSURE_PLATE")) {
            // Ancien lobby pas encore reconstruit : on garde le declenchement
            // par proximite pour ne pas bloquer le parcours.
            return near(player, 0, 1.6);
        }
        Location location = player.getLocation();
        return Math.abs(location.getBlockX() - plate.getBlockX()) <= 1
                && Math.abs(location.getBlockZ() - plate.getBlockZ()) <= 1
                && location.getY() >= plate.getBlockY()
                && location.getY() <= plate.getBlockY() + 1.1;
    }

    private boolean near(Player player, int index, double radius) {
        Location target = LobbyLayout.parkourPlatform(lobby.world(), index);
        if (target == null) {
            return false;
        }
        Location location = player.getLocation();
        if (Math.abs(location.getY() - target.getY()) > 2.2) {
            return false;
        }
        double dx = location.getX() - target.getX();
        double dz = location.getZ() - target.getZ();
        return dx * dx + dz * dz <= radius * radius;
    }

    public void start(Player player) {
        Run run = new Run();
        run.startedAt = System.currentTimeMillis();
        run.checkpoint = 0;
        runs.put(player.getUniqueId(), run);
        plugin.messages().sendRaw(player, "&bParcours &8» &7Go ! Le chrono démarre.");
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.6f);
    }

    private void finish(Player player, Run run) {
        run.finished = true;
        long millis = System.currentTimeMillis() - run.startedAt;
        runs.remove(player.getUniqueId());
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
        player.spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 60, 0.5, 1, 0.5, 0.2);
        plugin.messages().sendRaw(player, "&bParcours &8» &aTerminé en &f" + format(millis) + "&a !");

        BwApi api = Services.ready() ? Services.api() : null;
        if (api == null) {
            player.teleport(lobby.spawnLocation());
            return;
        }
        PlayerProfile profile = api.profiles().get(player.getUniqueId(), player.getName());
        long best = profile.trainingRecords.getOrDefault(BEST_KEY, Long.MAX_VALUE);
        if (millis < best) {
            profile.trainingRecords.put(BEST_KEY, millis);
            plugin.messages().sendRaw(player, "&bParcours &8» &eNouveau record personnel !");
        }
        long today = LocalDate.now().toEpochDay();
        long lastRewardDay = profile.trainingRecords.getOrDefault(REWARD_KEY + "_date", 0L);
        if (lastRewardDay != today) {
            long xp = Math.max(50, rewardCoins * 2);
            profile.coins += rewardCoins;
            profile.xp += xp;
            profile.trainingRecords.put(REWARD_KEY + "_date", today);
            plugin.messages().sendRaw(player, "&6Récompense &8» &a+" + rewardCoins + " pièces &7et &b+" + xp + " XP");
        }
        profile.dirty = true;
        api.profiles().markDirty(profile);
        player.teleport(lobby.spawnLocation());
    }

    public void reset(Player player, boolean teleport) {
        runs.remove(player.getUniqueId());
        if (teleport) {
            player.teleport(LobbyLayout.parkourPlatform(lobby.world(), 0));
            plugin.messages().sendRaw(player, "&bParcours &8» &7Retour au départ.");
        }
    }

    public void quit(Player player) {
        runs.remove(player.getUniqueId());
    }

    public void tick() {
        if (!enabled || runs.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Run> entry : new HashMap<>(runs).entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null) {
                runs.remove(entry.getKey());
                continue;
            }
            Run run = entry.getValue();
            if (run.finished) {
                continue;
            }
            long elapsed = System.currentTimeMillis() - run.startedAt;
            player.sendActionBar(Text.c("&bParcours &8» &f" + (run.checkpoint + 1) + "&7/"
                    + LobbyLayout.PARKOUR.size() + " &8· &a" + format(elapsed)
                    + " &8· &7Record &e" + best(player)));
        }
    }

    private String best(Player player) {
        if (!Services.ready()) {
            return "—";
        }
        PlayerProfile profile = Services.api().profiles().get(player.getUniqueId(), player.getName());
        Long best = profile.trainingRecords.get(BEST_KEY);
        return best == null || best <= 0 ? "—" : format(best);
    }

    public static String format(long millis) {
        long seconds = millis / 1000;
        long centis = (millis % 1000) / 10;
        return TimeUtil.clock(seconds) + "." + String.format("%02d", centis);
    }

    public boolean active(UUID player) {
        return runs.containsKey(player);
    }
}
