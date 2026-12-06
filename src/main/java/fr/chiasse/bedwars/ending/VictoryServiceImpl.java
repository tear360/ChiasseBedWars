package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.VictoryService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.model.VictoryAnimation;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cinématique de fin de partie : annonce, titres, particules, feux d'artifice,
 * podium physique puis écran de résultats détaillé.
 */
public final class VictoryServiceImpl implements VictoryService {

    private final ChiasseBedWars plugin;
    private final Map<String, Presentation> presentations = new ConcurrentHashMap<>();
    private final Map<UUID, String> playerGames = new ConcurrentHashMap<>();
    private final Set<BukkitTask> tasks = ConcurrentHashMap.newKeySet();
    private List<PodiumCategory> categories = PodiumCategory.defaults();

    public VictoryServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public void setCategories(List<PodiumCategory> categories) {
        if (categories != null && !categories.isEmpty()) {
            this.categories = new ArrayList<>(categories);
        }
    }

    public List<PodiumCategory> categories() {
        return categories;
    }

    @Override
    public void present(GameSummary summary, Collection<UUID> participants) {
        if (summary == null) {
            return;
        }
        String gameId = summary.gameId == null ? "game-" + System.currentTimeMillis() : summary.gameId;
        Set<UUID> online = new LinkedHashSet<>();
        if (participants != null) {
            for (UUID uuid : participants) {
                if (uuid != null && Bukkit.getPlayer(uuid) != null) {
                    online.add(uuid);
                }
            }
        }
        if (online.isEmpty()) {
            return;
        }
        Presentation presentation = new Presentation(gameId, summary, online, plugin);
        presentations.put(gameId, presentation);
        for (UUID uuid : online) {
            playerGames.put(uuid, gameId);
        }

        for (UUID uuid : online) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.setInvulnerable(true);
                player.setFireTicks(0);
            }
        }
        announce(summary, online);
        applyTitles(summary, online);
        playSounds(summary, online);

        schedule(presentation, 5, () -> playParticles(presentation));
        schedule(presentation, 10, () -> playFireworks(presentation));
        schedule(presentation, 25, () -> playParticles(presentation));
        schedule(presentation, 40, () -> playFireworks(presentation));
        schedule(presentation, 45, () -> buildPodium(presentation));
        schedule(presentation, 80, () -> openResults(presentation));
        schedule(presentation, 20 * 60, () -> expire(presentation));
    }

    private void announce(GameSummary summary, Collection<UUID> participants) {
        String message = Text.color("&8&m                                                ");
        StringBuilder winnersLine = new StringBuilder();
        for (PlayerResult result : summary.players) {
            if (result.winner && result.name != null) {
                if (winnersLine.length() > 0) {
                    winnersLine.append("&7, ");
                }
                winnersLine.append("&f").append(result.name);
            }
        }
        for (UUID uuid : participants) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) {
                continue;
            }
            Language language = plugin.messages().languageOf(player);
            String line = summary.winnerTeam == null
                    ? plugin.messages().get(language, "gui.ending.announce.draw")
                    : plugin.messages().get(language, "gui.ending.announce.winner",
                            "team", TeamColor.parse(summary.winnerTeam).colored());
            String sub = plugin.messages().get(language, "gui.ending.announce.sub",
                    "arena", summary.arena,
                    "mode", summary.gameMode().display(),
                    "duration", summary.durationSeconds());
            player.sendMessage(message);
            player.sendMessage(line);
            player.sendMessage(sub);
            if (winnersLine.length() > 0) {
                player.sendMessage(plugin.messages().get(language, "gui.ending.announce.winners",
                        "names", winnersLine.toString()));
            }
            player.sendMessage(message);
        }
    }

    private void applyTitles(GameSummary summary, Collection<UUID> participants) {
        scheduleLater(20, () -> {
            for (UUID uuid : participants) {
                Player player = Bukkit.getPlayer(uuid);
                if (player == null || !animationEnabled(player, VictoryAnimation.TITLES)) {
                    continue;
                }
                Language language = plugin.messages().languageOf(player);
                String title;
                String subtitle;
                if (summary.winnerTeam == null) {
                    title = plugin.messages().get(language, "gui.ending.title.draw");
                    subtitle = plugin.messages().get(language, "gui.ending.title.draw-sub");
                } else {
                    TeamColor color = TeamColor.parse(summary.winnerTeam);
                    title = plugin.messages().get(language, "gui.ending.title.win",
                            "color", color.colorCode());
                    PlayerResult mvp = categories.get(0).best(summary);
                    subtitle = plugin.messages().get(language, "gui.ending.title.win-sub",
                            "team", color.colored())
                            + (mvp == null ? "" : plugin.messages().get(language, "gui.ending.title.mvp",
                            "name", mvp.name));
                }
                player.sendTitle(Text.color(title), Text.color(subtitle), 10, 60, 20);
            }
        });
    }

    private void playSounds(GameSummary summary, Collection<UUID> participants) {
        for (UUID uuid : participants) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !animationEnabled(player, VictoryAnimation.SOUNDS)) {
                continue;
            }
            PlayerProfile profile = profile(uuid);
            if (profile != null && !profile.settings.soundsEnabled) {
                continue;
            }
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
            if (summary.winnerTeam != null && summary.result(uuid) != null && summary.result(uuid).winner) {
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            }
        }
    }

    private void playParticles(Presentation presentation) {
        if (presentation.finished) {
            return;
        }
        List<UUID> targets = winners(presentation.summary);
        if (targets.isEmpty()) {
            targets = new ArrayList<>(presentation.participants);
        }
        for (UUID uuid : targets) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !animationEnabled(player, VictoryAnimation.PARTICLES)) {
                continue;
            }
            Location location = player.getLocation().add(0, 1, 0);
            World world = location.getWorld();
            if (world == null) {
                continue;
            }
            try {
                world.spawnParticle(Particle.HAPPY_VILLAGER, location, 35, 1.4, 1.2, 1.4, 0.02);
                world.spawnParticle(Particle.END_ROD, location, 18, 1.0, 1.0, 1.0, 0.03);
                world.spawnParticle(Particle.FIREWORK, location, 20, 1.2, 1.2, 1.2, 0.05);
            } catch (Exception exception) {
                plugin.getLogger().fine("Particules de victoire indisponibles : " + exception.getMessage());
            }
        }
    }

    private void playFireworks(Presentation presentation) {
        if (presentation.finished) {
            return;
        }
        List<UUID> targets = winners(presentation.summary);
        if (targets.isEmpty()) {
            return;
        }
        for (UUID uuid : targets) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !animationEnabled(player, VictoryAnimation.FIREWORKS)) {
                continue;
            }
            PlayerProfile profile = profile(uuid);
            if (profile != null && !profile.settings.fireworksEnabled) {
                continue;
            }
            Location location = player.getLocation().add(0, 2, 0);
            World world = location.getWorld();
            if (world == null) {
                continue;
            }
            try {
                Firework firework = world.spawn(location, Firework.class);
                FireworkMeta meta = firework.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder()
                        .withColor(randomColor())
                        .withFade(randomColor())
                        .with(randomType())
                        .trail(true)
                        .flicker(true)
                        .build());
                meta.setPower(0);
                firework.setFireworkMeta(meta);
                firework.detonate();
                player.playSound(location, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8f, 1.1f);
            } catch (Exception exception) {
                plugin.getLogger().fine("Feu d'artifice indisponible : " + exception.getMessage());
            }
        }
    }

    private Color randomColor() {
        Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA, Color.FUCHSIA, Color.WHITE};
        return colors[(int) (Math.random() * colors.length)];
    }

    private FireworkEffect.Type randomType() {
        FireworkEffect.Type[] types = {
                FireworkEffect.Type.BALL, FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.STAR,
                FireworkEffect.Type.BURST
        };
        return types[(int) (Math.random() * types.length)];
    }

    private void buildPodium(Presentation presentation) {
        if (presentation.finished || presentation.podium.built()) {
            return;
        }
        boolean anyEnabled = false;
        for (UUID uuid : presentation.participants) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && animationEnabled(player, VictoryAnimation.PODIUM)) {
                anyEnabled = true;
                break;
            }
        }
        if (!anyEnabled) {
            return;
        }
        Location anchor = null;
        for (UUID uuid : presentation.participants) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.getWorld() != null) {
                anchor = player.getLocation();
                break;
            }
        }
        if (anchor == null) {
            return;
        }
        presentation.podium.build(anchor.getWorld(), anchor, presentation.summary, activeCategories());
    }

    private void openResults(Presentation presentation) {
        if (presentation.finished) {
            return;
        }
        for (UUID uuid : presentation.participants) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) {
                continue;
            }
            VictoryMenu menu = new VictoryMenu(plugin, this, presentation.summary, presentation.gameId, uuid);
            menu.onClose(closed -> dismiss(presentation.gameId, closed.getUniqueId()));
            menu.open(player);
        }
    }

    private void expire(Presentation presentation) {
        if (presentation.finished) {
            return;
        }
        for (UUID uuid : new ArrayList<>(presentation.participants)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                VictoryMenu current = plugin.menus().current(player) instanceof VictoryMenu menu ? menu : null;
                if (current != null) {
                    player.closeInventory();
                }
                sendToLobby(player);
            }
        }
        finish(presentation);
    }

    /** Appelé quand un joueur ferme l'écran de résultats. */
    public void dismiss(String gameId, UUID player) {
        Presentation presentation = presentations.get(gameId);
        if (presentation == null) {
            return;
        }
        presentation.dismissed.add(player);
        Player online = Bukkit.getPlayer(player);
        if (online != null) {
            scheduleLater(2, () -> sendToLobby(online));
        }
        // Un joueur qui a clique sur Rejouer ne doit pas etre renvoye au lobby
        // apres avoir rejoint la file.
        boolean allDone = true;
        for (UUID uuid : presentation.participants) {
            if (!presentation.dismissed.contains(uuid) && Bukkit.getPlayer(uuid) != null) {
                allDone = false;
                break;
            }
        }
        if (allDone) {
            scheduleLater(20, () -> finish(presentation));
        }
    }

    /** Appelé à la déconnexion d'un joueur. */
    public void onQuit(UUID player) {
        if (player == null) {
            return;
        }
        String gameId = playerGames.get(player);
        if (gameId == null) {
            return;
        }
        Presentation presentation = presentations.get(gameId);
        if (presentation == null) {
            playerGames.remove(player);
            return;
        }
        presentation.participants.remove(player);
        presentation.dismissed.remove(player);
        if (presentation.participants.isEmpty()) {
            finish(presentation);
        }
    }

    private void sendToLobby(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            if (api == null || api.lobby() == null) {
                return;
            }
            if (api.queues() != null && api.queues().inQueue(player.getUniqueId())) {
                return;
            }
            if (api.games() != null && api.games().byPlayer(player.getUniqueId()).isPresent()) {
                return;
            }
            if (!api.lobby().inLobby(player)) {
                api.lobby().send(player);
            }
        } catch (Exception ignored) {
            // lobby indisponible
        }
    }

    private void finish(Presentation presentation) {
        if (presentation.finished) {
            return;
        }
        presentation.finished = true;
        presentation.podium.remove();
        for (BukkitTask task : presentation.tasks) {
            if (task != null) {
                task.cancel();
            }
        }
        presentation.tasks.clear();
        presentations.remove(presentation.gameId, presentation);
        for (UUID uuid : presentation.participants) {
            playerGames.remove(uuid, presentation.gameId);
        }
    }

    @Override
    public void abort(String gameId) {
        Presentation presentation = gameId == null ? null : presentations.get(gameId);
        if (presentation != null) {
            finish(presentation);
        }
    }

    @Override
    public boolean presenting(UUID player) {
        if (player == null) {
            return false;
        }
        String gameId = playerGames.get(player);
        if (gameId == null) {
            return false;
        }
        Presentation presentation = presentations.get(gameId);
        return presentation != null && !presentation.finished;
    }

    @Override
    public void shutdown() {
        for (Presentation presentation : new ArrayList<>(presentations.values())) {
            finish(presentation);
        }
        presentations.clear();
        playerGames.clear();
        for (BukkitTask task : tasks) {
            if (task != null) {
                task.cancel();
            }
        }
        tasks.clear();
    }

    // ------------------------------------------------------------------
    // helpers

    public List<PodiumCategory> activeCategories() {
        List<String> configured = plugin.config().stringList("victory.podium.categories");
        if (configured == null || configured.isEmpty()) {
            return categories;
        }
        List<PodiumCategory> filtered = new ArrayList<>();
        for (PodiumCategory category : categories) {
            if (configured.contains(category.key())) {
                filtered.add(category);
            }
        }
        return filtered.isEmpty() ? categories : filtered;
    }

    private List<UUID> winners(GameSummary summary) {
        List<UUID> ids = new ArrayList<>();
        if (summary == null) {
            return ids;
        }
        for (PlayerResult result : summary.players) {
            if (result.winner && result.uuid != null) {
                ids.add(result.uuid);
            }
        }
        return ids;
    }

    private boolean animationEnabled(Player player, VictoryAnimation animation) {
        boolean global = plugin.config().bool("victory.animations." + animation.key(), animation.defaultEnabled());
        if (!global) {
            return false;
        }
        PlayerProfile profile = profile(player.getUniqueId());
        return profile == null || profile.settings.animation(animation);
    }

    private PlayerProfile profile(UUID uuid) {
        try {
            BwApi api = Services.ready() ? Services.api() : null;
            return api == null || api.profiles() == null ? null : api.profiles().get(uuid);
        } catch (Exception exception) {
            return null;
        }
    }

    private void schedule(Presentation presentation, long ticks, Runnable runnable) {
        BukkitTask task = plugin.tasks().later(ticks, runnable);
        if (task != null) {
            presentation.tasks.add(task);
            tasks.add(task);
        }
    }

    private void scheduleLater(long ticks, Runnable runnable) {
        BukkitTask task = plugin.tasks().later(ticks, runnable);
        if (task != null) {
            tasks.add(task);
        }
    }

    private static final class Presentation {
        private final String gameId;
        private final GameSummary summary;
        private final Set<UUID> participants;
        private final Set<UUID> dismissed = new HashSet<>();
        private final PodiumBuilder podium;
        private final List<BukkitTask> tasks = new ArrayList<>();
        private boolean finished;

        private Presentation(String gameId, GameSummary summary, Set<UUID> participants, ChiasseBedWars plugin) {
            this.gameId = gameId;
            this.summary = summary;
            this.participants = new LinkedHashSet<>(participants);
            this.podium = new PodiumBuilder(plugin);
        }
    }
}
