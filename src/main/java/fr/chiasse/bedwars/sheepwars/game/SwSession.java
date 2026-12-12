package fr.chiasse.bedwars.sheepwars.game;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.model.SerializableLocation;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.sheepwars.SheepWarsConfig;
import fr.chiasse.bedwars.sheepwars.SwContext;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.sheepwars.magic.MagicWools;
import fr.chiasse.bedwars.sheepwars.map.SwArena;
import fr.chiasse.bedwars.sheepwars.map.SwIsland;
import fr.chiasse.bedwars.sheepwars.neutral.NeutralSheep;
import fr.chiasse.bedwars.sheepwars.replay.SwReplays;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import fr.chiasse.bedwars.sheepwars.stats.SwProgress;
import fr.chiasse.bedwars.sheepwars.stats.SwStats;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Une partie SheepWars : equipes, compte a rebours, distribution des moutons,
 * elimination, victoire et nettoyage complet du monde isole.
 */
public final class SwSession {

    public enum State {
        WAITING("En attente"),
        COUNTDOWN("Demarrage"),
        PLAYING("En cours"),
        ENDING("Fin de partie"),
        STOPPED("Terminee");

        private final String display;

        State(String display) {
            this.display = display;
        }

        public String display() {
            return display;
        }
    }

    private final SwContext context;
    private final ChiasseBedWars plugin;
    private fr.chiasse.bedwars.sheepwars.boost.SwBoosters boosters;
    private final String id;
    private final SwArena arena;
    private final SheepWarsConfig.Variant variant;
    private final int teamSize;
    private final Random random = new Random();
    private final Map<UUID, SwPlayer> players = new LinkedHashMap<>();
    private final Map<TeamColor, SwTeam> teams = new EnumMap<>(TeamColor.class);
    private final Map<Location, BlockData> temporary = new HashMap<>();
    private final Map<Location, Long> temporaryUntil = new HashMap<>();
    private final SwScoreboard scoreboard;
    private final MagicWools magicWools;
    private final NeutralSheep neutralSheep;
    private final long createdAt = System.currentTimeMillis();

    private State state = State.WAITING;
    private long countdownEnd;
    private long playStart;
    private long endsAt;
    private long lastDistribution;
    private long lastCountdownTick;
    private int taskId = -1;
    private boolean cleaning;
    private long lastScoreboardAt;

    public SwSession(SwContext context, String id, SwArena arena,
                     SheepWarsConfig.Variant variant, int teamSize) {
        this.context = context;
        this.plugin = context.plugin;
        this.id = id;
        this.arena = arena;
        this.variant = variant == null ? SheepWarsConfig.Variant.CLASSIC : variant;
        this.teamSize = Math.max(1, teamSize);
        this.scoreboard = new SwScoreboard(this);
        this.magicWools = new MagicWools(this);
        this.neutralSheep = new NeutralSheep(this);
        for (SwIsland island : arena.islands) {
            TeamColor color = TeamColor.parse(island.color);
            teams.put(color, new SwTeam(color));
        }
        if (teams.isEmpty()) {
            teams.put(TeamColor.RED, new SwTeam(TeamColor.RED));
            teams.put(TeamColor.BLUE, new SwTeam(TeamColor.BLUE));
        }
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    public void beginCountdown() {
        if (state != State.WAITING) {
            return;
        }
        state = State.COUNTDOWN;
        countdownEnd = System.currentTimeMillis() + context.config.countdownSeconds() * 1000L;
        broadcast("sw.countdown", "seconds", context.config.countdownSeconds());
        for (Player player : onlinePlayers()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.2f);
        }
        startTask();
    }

    /** Demarrage immediat (tests admin et simulations). */
    public void startNow() {
        startTask();
        beginPlay();
    }

    private void beginPlay() {
        state = State.PLAYING;
        playStart = System.currentTimeMillis();
        endsAt = playStart + context.config.maxGameMinutes() * 60_000L;
        lastDistribution = playStart;
        for (Player player : onlinePlayers()) {
            player.sendTitle(Text.strip("&b&lGO !"), Text.strip("&7Lance tes moutons, fais tomber les autres."),
                    5, 30, 10);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.4f);
        }
        for (SwPlayer player : players.values()) {
            if (player.alive()) {
                grantSheep(player, 3, false);
            }
        }
        magicWools.refillAll();
        neutralSheep.refillAll();
        if (boosters == null) {
            boosters = new fr.chiasse.bedwars.sheepwars.boost.SwBoosters(context,
                    arena.bukkitWorld() == null ? "" : arena.bukkitWorld().getName());
        }
        boosters.start();
        broadcast("sw.start");
        updateAllNow();
    }

    private void startTask() {
        if (taskId != -1) {
            return;
        }
        taskId = plugin.tasks().timerSeconds(1, 1, this::tickSecond).getTaskId();
    }

    /** Appele chaque seconde. */
    public void tickSecond() {
        if (state == State.STOPPED) {
            return;
        }
        long now = System.currentTimeMillis();
        if (state == State.COUNTDOWN) {
            long remaining = (countdownEnd - now + 999) / 1000;
            if (remaining <= 0) {
                beginPlay();
                return;
            }
            if (remaining != lastCountdownTick && (remaining <= 5 || remaining % 5 == 0)) {
                lastCountdownTick = remaining;
                broadcast("sw.countdown-tick", "seconds", remaining);
                for (Player player : onlinePlayers()) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f,
                            remaining <= 5 ? 1.6f : 1.0f);
                }
            }
            updateAll();
            return;
        }
        if (state != State.PLAYING) {
            return;
        }
        handleVoid();
        handleBounds();
        int interval = context.config.distributionInterval(variant);
        if (now - lastDistribution >= interval * 1000L) {
            lastDistribution = now;
            distribute();
        }
        neutralSheep.tick(now);
        magicWools.tick(now);
        context.replays.snapshot(this);
        restoreTemporary(now);
        if (now >= endsAt) {
            endByTime();
            return;
        }
        if (aliveTeams() <= 1) {
            finishGame();
            return;
        }
        updateAll();
    }

    private void handleVoid() {
        int limit = arena.minY + 4;
        for (Player player : onlinePlayers()) {
            if (player.getLocation().getY() < limit && !isSpectator(player.getUniqueId())) {
                onDeath(player, null);
            }
        }
    }

    /**
     * Empeche de partir a l'infini dans le vide : au-dela de la hauteur
     * maximale ou de la marge autour de la carte, retour sur son ile.
     */
    private void handleBounds() {
        int maxBuild = context.config().maxBuildHeight();
        int margin = context.config().boundsMargin();
        boolean hasHeight = arena.maxY > arena.minY;
        boolean hasBounds = arena.maxX > arena.minX && arena.maxZ > arena.minZ;
        if (!hasHeight && !hasBounds) {
            return;
        }
        int maxY = hasHeight ? arena.maxY + maxBuild : Integer.MAX_VALUE;
        for (Player player : onlinePlayers()) {
            if (isSpectator(player.getUniqueId())) {
                continue;
            }
            SwPlayer swPlayer = players.get(player.getUniqueId());
            if (swPlayer == null) {
                continue;
            }
            Location location = player.getLocation();
            boolean tooHigh = location.getY() > maxY;
            boolean outside = hasBounds
                    && (location.getX() < arena.minX - margin
                    || location.getX() > arena.maxX + margin
                    || location.getZ() < arena.minZ - margin
                    || location.getZ() > arena.maxZ + margin);
            if (!tooHigh && !outside) {
                continue;
            }
            teleportToSpawn(player, swPlayer);
            player.setFallDistance(0);
            player.sendActionBar(Text.c(plugin.messages().get(
                    plugin.messages().languageOf(player),
                    tooHigh ? "sw.bounds.height" : "sw.bounds.zone")));
        }
    }

    private void distribute() {
        int amount = Math.max(1, context.config().sheepPerDistribution() * variant.sheepMultiplier());
        for (SwPlayer player : players.values()) {
            if (!player.alive()) {
                continue;
            }
            Player online = Bukkit.getPlayer(player.uuid());
            if (online != null) {
                grantSheep(player, amount, false);
            }
        }
    }

    // ------------------------------------------------------------------
    // Joueurs
    // ------------------------------------------------------------------

    public boolean join(Player player) {
        if (player == null || players.size() >= maxPlayers() || state == State.ENDING
                || state == State.STOPPED) {
            return false;
        }
        if (players.containsKey(player.getUniqueId())) {
            return false;
        }
        SwTeam team = smallestTeam();
        SwPlayer swPlayer = new SwPlayer(player.getUniqueId(), player.getName(), team.color());
        swPlayer.saveInventory(player);
        players.put(player.getUniqueId(), swPlayer);
        team.add(player.getUniqueId());
        teleportToSpawn(player, swPlayer);
        prepare(player, swPlayer);
        messageTo(player, "sw.join", "map", arena.name);
        updateAllNow();
        if (players.size() >= maxPlayers() && state == State.WAITING) {
            beginCountdown();
        }
        return true;
    }

    private SwTeam smallestTeam() {
        SwTeam best = null;
        for (SwTeam team : teams.values()) {
            if (best == null || team.size() < best.size()) {
                best = team;
            }
        }
        if (best == null) {
            best = new SwTeam(TeamColor.RED);
            teams.put(best.color(), best);
        }
        return best;
    }

    private void prepare(Player player, SwPlayer swPlayer) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        player.setAllowFlight(false);
        player.setFlying(false);
        TeamColor color = swPlayer.team();

        ItemStack bow = new ItemStack(Material.BOW);
        ItemMeta bowMeta = bow.getItemMeta();
        if (bowMeta != null) {
            bowMeta.addEnchant(Enchantment.UNBREAKING, 3, true);
            bow.setItemMeta(bowMeta);
        }
        player.getInventory().setItem(0, bow);
        player.getInventory().setItem(1, new ItemStack(Material.ARROW, context.config().startingArrows()));
        player.getInventory().setItem(2, new ItemStack(color.wool(), 16));
        player.getInventory().setItem(8, new ItemStack(Material.WOODEN_SWORD));
        player.getInventory().setChestplate(new ItemStack(Material.LEATHER_CHESTPLATE));
        player.getInventory().setLeggings(new ItemStack(Material.LEATHER_LEGGINGS));
        player.getInventory().setBoots(new ItemStack(Material.LEATHER_BOOTS));
        // Kit choisi avec /sw kit : il remplace l'equipement de base.
        context.kits.apply(player, context.registry.random(random, context.config.allowedSheep()));

        scoreboard.apply(player);
        player.sendPlayerListHeaderAndFooter(Text.c("&b&lCHIASSE SHEEPWARS"),
                Text.c("&7" + arena.name + " &8| &7" + state.display()));
    }

    private void teleportToSpawn(Player player, SwPlayer swPlayer) {
        SwIsland island = arena.island(swPlayer.team().name());
        Location spawn = island == null || island.spawn == null ? null : island.spawn.toLocation(arena.bukkitWorld());
        if (spawn == null) {
            spawn = arena.spectatorLocation();
        }
        if (spawn != null) {
            player.teleport(spawn);
        }
    }

    public void removePlayer(UUID uuid, boolean quit) {
        SwPlayer player = players.get(uuid);
        if (player == null) {
            return;
        }
        if (state == State.PLAYING && player.alive()) {
            eliminate(player, quit ? "deconnexion" : "depart");
        }
        players.remove(uuid);
        SwTeam team = teams.get(player.team());
        if (team != null) {
            team.members().remove(uuid);
        }
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            scoreboard.clear(online);
            player.restore(online);
            online.setGameMode(GameMode.SURVIVAL);
            sendToLobby(online);
        }
    }

    public void onDeath(Player victim, Player killer) {
        SwPlayer swVictim = players.get(victim.getUniqueId());
        if (swVictim == null || !swVictim.alive()) {
            return;
        }
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            SwPlayer swKiller = players.get(killer.getUniqueId());
            if (swKiller != null && !isAlly(swKiller, victim)) {
                swKiller.addKill();
                swKiller.recordSheepKill();
                killer.sendMessage(plugin.messages().get(plugin.messages().languageOf(killer),
                        "sw.kill", "victim", victim.getName()));
                context.replays.recordKill(this, swKiller, victim);
            }
        }
        eliminate(swVictim, killer == null ? "vide" : "combat");
        victim.setHealth(victim.getMaxHealth());
        victim.setGameMode(GameMode.SPECTATOR);
        victim.teleport(spectatorLocation());
        swVictim.spectator(true);
        scoreboard.update(victim);
        context.replays.recordDeath(this, swVictim, killer == null ? null : killer.getUniqueId());
        updateAllNow();
    }

    private void eliminate(SwPlayer player, String reason) {
        if (!player.alive()) {
            return;
        }
        player.alive(false);
        player.addDeath();
        Player online = Bukkit.getPlayer(player.uuid());
        SwTeam team = teams.get(player.team());
        if (online != null) {
            online.sendMessage(plugin.messages().get(plugin.messages().languageOf(online),
                    "sw.eliminated", "reason", reason));
            online.playSound(online.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
        }
        if (team != null && aliveIn(team) == 0) {
            team.eliminated(true);
            broadcast("sw.team-out", "team", team.colored());
        }
        if (aliveTeams() <= 1) {
            finishGame();
        }
    }

    private void endByTime() {
        SwTeam best = null;
        int bestCount = -1;
        boolean tie = false;
        for (SwTeam team : teams.values()) {
            int alive = aliveIn(team);
            if (alive > bestCount) {
                bestCount = alive;
                best = team;
                tie = false;
            } else if (alive == bestCount && alive > 0) {
                tie = true;
            }
        }
        broadcast("sw.time-up");
        finishGame(tie ? null : best, bestCount <= 0 || tie);
    }

    // ------------------------------------------------------------------
    // Fin
    // ------------------------------------------------------------------

    private void finishGame() {
        SwTeam winner = null;
        for (SwTeam team : teams.values()) {
            if (!team.eliminated() && aliveIn(team) > 0) {
                if (winner != null) {
                    return;
                }
                winner = team;
            }
        }
        finishGame(winner, winner == null);
    }

    private void finishGame(SwTeam winner, boolean draw) {
        if (state == State.ENDING || state == State.STOPPED) {
            return;
        }
        state = State.ENDING;
        broadcast(draw ? "sw.draw" : "sw.win",
                "team", winner == null ? "-" : winner.colored());
        for (Player player : onlinePlayers()) {
            if (draw) {
                player.sendTitle(Text.strip("&7Match nul"), Text.strip("&7Aucune equipe survivante"),
                        5, 50, 10);
                continue;
            }
            boolean won = winner != null && winner.members().contains(player.getUniqueId());
            player.sendTitle(Text.strip(won ? "&b&lVICTOIRE" : "&c&lDEFAITE"),
                    Text.strip(won ? "&fTon equipe a domine les cieux." : "&7Une autre equipe a gagne."),
                    5, 60, 15);
            player.playSound(player.getLocation(),
                    won ? Sound.ENTITY_PLAYER_LEVELUP : Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            if (won) {
                fireworks(player.getLocation());
            }
        }
        saveStats(winner, draw);
        context.replays.recordEnd(this, winner == null ? null : winner.color(), draw);
        updateAllNow();
        plugin.tasks().laterSeconds(8, () -> stop("fin de partie"));
    }

    private void fireworks(Location location) {
        try {
            org.bukkit.entity.Firework firework = location.getWorld().spawn(location,
                    org.bukkit.entity.Firework.class);
            org.bukkit.inventory.meta.FireworkMeta meta = firework.getFireworkMeta();
            meta.setPower(1);
            meta.addEffect(org.bukkit.FireworkEffect.builder()
                    .withColor(org.bukkit.Color.AQUA, org.bukkit.Color.WHITE)
                    .with(org.bukkit.FireworkEffect.Type.BALL_LARGE)
                    .withTrail().withFlicker().build());
            firework.setFireworkMeta(meta);
        } catch (Throwable ignored) {
            // effet non bloquant
        }
    }

    private void saveStats(SwTeam winner, boolean draw) {
        long seconds = playStart <= 0 ? 0 : (System.currentTimeMillis() - playStart) / 1000L;
        for (SwPlayer player : players.values()) {
            PlayerProfile profile = plugin.profiles().get(player.uuid(), player.name());
            if (profile == null) {
                continue;
            }
            if (profile.sheepwars == null) {
                profile.sheepwars = new SwStats();
            }
            SwStats stats = profile.sheepwars;
            boolean won = !draw && winner != null && winner.members().contains(player.uuid());
            int levelBefore = stats.level();
            stats.recordGame(won, seconds);
            stats.kills += player.kills();
            stats.deaths += player.deaths();
            stats.sheepLaunched += player.sheepLaunched();
            stats.sheepHit += player.sheepHit();
            stats.sheepKills += player.sheepKills();
            stats.bonusCollected += player.bonus();
            stats.magicWools += player.magicWools();
            stats.neutralCaptured += player.neutralCaptured();
            stats.xp += SwProgress.gameXp(won, player.kills(), player.sheepHit(), player.bonus());
            plugin.profiles().markDirty(profile);
            Player online = Bukkit.getPlayer(player.uuid());
            if (online != null && stats.level() > levelBefore) {
                online.sendMessage(plugin.messages().get(plugin.messages().languageOf(online),
                        "sw.level-up", "level", stats.level()));
                online.playSound(online.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            }
        }
    }

    /** Arrete la partie et nettoie tout (monde, entites, blocs, joueurs). */
    public void stop(String reason) {
        if (cleaning) {
            return;
        }
        cleaning = true;
        state = State.STOPPED;
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = -1;
        }
        if (boosters != null) {
            boosters.stop();
        }
        context.projectiles.removeSession(this);
        magicWools.clear();
        neutralSheep.clear();
        restoreAllTemporary();
        for (SwPlayer player : new ArrayList<>(players.values())) {
            Player online = Bukkit.getPlayer(player.uuid());
            if (online != null) {
                scoreboard.clear(online);
                player.restore(online);
                online.setGameMode(GameMode.SURVIVAL);
                online.setAllowFlight(false);
                online.setFlying(false);
                sendToLobby(online);
                online.sendMessage(plugin.messages().get(plugin.messages().languageOf(online),
                        "sw.stopped", "reason", reason));
            }
        }
        scoreboard.clearAll();
        players.clear();
        teams.clear();
        String world = arena.world;
        if (!plugin.isEnabled()) {
            // arret du serveur : les taches planifiees ne tourneront plus
            context.projectiles.purgeWorld(Bukkit.getWorld(world));
            WorldService.of(plugin).deleteWorld(world);
        } else {
            plugin.tasks().laterSeconds(2, () -> {
                context.projectiles.purgeWorld(Bukkit.getWorld(world));
                WorldService.of(plugin).deleteWorld(world);
            });
        }
        if (context.sessions != null) {
            context.sessions.remove(this);
        }
        plugin.getLogger().info("SheepWars: partie " + id + " terminee (" + reason + ").");
    }

    private void sendToLobby(Player player) {
        try {
            if (plugin.core() != null && plugin.core().lobby() != null) {
                plugin.core().lobby().send(player);
                return;
            }
        } catch (Throwable ignored) {
            // lobby indisponible : teleportation directe
        }
        org.bukkit.World lobby = Bukkit.getWorld(plugin.config().string("lobby.world", "bw_lobby"));
        if (lobby != null) {
            player.teleport(lobby.getSpawnLocation());
        }
    }

    // ------------------------------------------------------------------
    // Moutons
    // ------------------------------------------------------------------

    public void grantSheep(SwPlayer player, int count, boolean bonus) {
        Player online = Bukkit.getPlayer(player.uuid());
        if (online == null || !online.isOnline()) {
            return;
        }
        int current = SheepItems.countSheep(plugin, online);
        int allowed = Math.max(0, context.config().maxSheepPerPlayer() - current);
        int toGive = Math.min(count, allowed);
        if (toGive <= 0) {
            messageTo(online, "sw.sheep.full");
            return;
        }
        for (int i = 0; i < toGive; i++) {
            SheepDefinition definition = context.registry.random(random, context.config().allowedSheep());
            if (definition == null) {
                return;
            }
            ItemStack item = SheepItems.create(plugin, definition, definition.amountPerThrow(),
                    plugin.messages().languageOf(online));
            Map<Integer, ItemStack> leftover = online.getInventory().addItem(item);
            if (!leftover.isEmpty()) {
                online.getWorld().dropItemNaturally(online.getLocation(), item);
                messageTo(online, "sw.sheep.dropped");
            }
        }
        online.playSound(online.getLocation(), Sound.ENTITY_SHEEP_AMBIENT, 0.7f, 1.3f);
        messageTo(online, bonus ? "sw.sheep.bonus" : "sw.sheep.received", "count", toGive);
    }

    public int sheepLimit() {
        return context.config().maxSheepPerPlayer();
    }

    // ------------------------------------------------------------------
    // Blocs temporaires
    // ------------------------------------------------------------------

    public void placeTemporary(Location location, BlockData data, int ticks) {
        if (location == null || data == null || location.getWorld() == null) {
            return;
        }
        org.bukkit.block.Block block = location.getBlock();
        Location key = block.getLocation();
        temporary.putIfAbsent(key, block.getBlockData());
        block.setBlockData(data, false);
        temporaryUntil.put(key, System.currentTimeMillis() + ticks * 50L);
    }

    private void restoreTemporary(long now) {
        if (temporary.isEmpty()) {
            return;
        }
        for (Map.Entry<Location, Long> entry : new ArrayList<>(temporaryUntil.entrySet())) {
            if (entry.getValue() > now) {
                continue;
            }
            BlockData data = temporary.remove(entry.getKey());
            temporaryUntil.remove(entry.getKey());
            if (data != null) {
                entry.getKey().getBlock().setBlockData(data, false);
            }
        }
    }

    private void restoreAllTemporary() {
        for (Map.Entry<Location, BlockData> entry : temporary.entrySet()) {
            try {
                entry.getKey().getBlock().setBlockData(entry.getValue(), false);
            } catch (Throwable ignored) {
                // monde deja decharge
            }
        }
        temporary.clear();
        temporaryUntil.clear();
    }

    // ------------------------------------------------------------------
    // Acces
    // ------------------------------------------------------------------

    public String id() {
        return id;
    }

    public SwContext context() {
        return context;
    }

    public SheepWarsConfig config() {
        return context.config;
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public SwArena arena() {
        return arena;
    }

    public SheepWarsConfig.Variant variant() {
        return variant;
    }

    public int teamSize() {
        return teamSize;
    }

    public int maxPlayers() {
        return teamSize * Math.max(2, arena.teamCount());
    }

    public State state() {
        return state;
    }

    public Map<UUID, SwPlayer> players() {
        return players;
    }

    public Map<TeamColor, SwTeam> teams() {
        return teams;
    }

    public SwPlayer player(UUID uuid) {
        return players.get(uuid);
    }

    public SwTeam team(TeamColor color) {
        return teams.get(color);
    }

    public boolean isAlly(SwPlayer player, Player other) {
        if (player == null || other == null) {
            return false;
        }
        SwPlayer target = players.get(other.getUniqueId());
        return target != null && target.team() == player.team();
    }

    public boolean isSpectator(UUID uuid) {
        SwPlayer player = players.get(uuid);
        return player == null || player.spectator() || !player.alive();
    }

    public int aliveIn(SwTeam team) {
        int alive = 0;
        for (UUID uuid : team.members()) {
            SwPlayer player = players.get(uuid);
            if (player != null && player.alive()) {
                alive++;
            }
        }
        return alive;
    }

    public int aliveTeams() {
        int alive = 0;
        for (SwTeam team : teams.values()) {
            if (!team.eliminated() && aliveIn(team) > 0) {
                alive++;
            }
        }
        return alive;
    }

    public int alivePlayers() {
        int alive = 0;
        for (SwPlayer player : players.values()) {
            if (player.alive()) {
                alive++;
            }
        }
        return alive;
    }

    public Location spectatorLocation() {
        return arena.spectatorLocation();
    }

    public int magicWoolCount() {
        return magicWools.remaining();
    }

    public MagicWools magicWools() {
        return magicWools;
    }

    public NeutralSheep neutralSheep() {
        return neutralSheep;
    }

    public SwReplays replays() {
        return context.replays;
    }

    public int activeSheep() {
        return context.projectiles.count(this);
    }

    public List<Player> onlinePlayers() {
        List<Player> online = new ArrayList<>();
        for (UUID uuid : players.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                online.add(player);
            }
        }
        return online;
    }

    public String clock() {
        long now = System.currentTimeMillis();
        long elapsed = playStart <= 0 ? 0 : (now - playStart) / 1000L;
        long remaining = endsAt <= 0 ? context.config().maxGameMinutes() * 60L
                : Math.max(0, (endsAt - now) / 1000L);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", elapsed / 60, elapsed % 60)
                + " &8/ &7" + String.format(java.util.Locale.ROOT, "%02d:%02d", remaining / 60, remaining % 60);
    }

    public int nextDistributionIn() {
        if (state != State.PLAYING) {
            return context.config().distributionInterval(variant);
        }
        long elapsed = (System.currentTimeMillis() - lastDistribution) / 1000L;
        return (int) Math.max(0, context.config().distributionInterval(variant) - elapsed);
    }

    public long createdAt() {
        return createdAt;
    }

    /** Mise a jour limitee par `scoreboard-interval-ticks` (anti-spam). */
    public void updateAll() {
        if (!context.config().scoreboardEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        long interval = Math.max(50L, context.config().scoreboardIntervalTicks() * 50L);
        if (now - lastScoreboardAt < interval) {
            return;
        }
        lastScoreboardAt = now;
        renderScoreboards();
    }

    /** Mise a jour immediate (arrivee, elimination, fin de partie). */
    public void updateAllNow() {
        if (!context.config().scoreboardEnabled()) {
            return;
        }
        lastScoreboardAt = System.currentTimeMillis();
        renderScoreboards();
    }

    private void renderScoreboards() {
        for (Player player : onlinePlayers()) {
            scoreboard.update(player);
            scoreboard.applyTab(player);
        }
    }

    public void broadcast(String key, Object... placeholders) {
        for (Player player : onlinePlayers()) {
            player.sendMessage(plugin.messages().get(plugin.messages().languageOf(player), key, placeholders));
        }
        if (context.config() != null) {
            plugin.getLogger().info("[SW " + id + "] " + Text.strip(plugin.messages().get(key, placeholders)));
        }
    }

    public void messageTo(Player player, String key, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.sendMessage(plugin.messages().get(plugin.messages().languageOf(player), key, placeholders));
    }

    /** Tire un mouton au hasard, utilise par les blocs et les moutons neutres. */
    public SheepDefinition randomSheep() {
        return context.registry.random(random, context.config().allowedSheep());
    }

    /** Ajoute une vitesse de depart (bonus laine jaune, neutre...). */
    public void boost(Player player, PotionEffectType type, int ticks, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, ticks, amplifier, false, true, true));
    }

    /** Position sure du centre (utilisee par les moutons neutres). */
    public Location neutralPad(int index) {
        if (arena.neutralSpawns.isEmpty()) {
            return null;
        }
        SerializableLocation spawn = arena.neutralSpawns.get(Math.floorMod(index, arena.neutralSpawns.size()));
        return spawn.toLocation(arena.bukkitWorld());
    }

    public Collection<SwPlayer> allPlayers() {
        return players.values();
    }
}
