package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Une partie Bomberman : lobby, chute, terrain, bombes, bonus et fin.
 */
public final class BombermanSession {

    public enum State {
        LOBBY, DROP, PLAYING, ENDING, STOPPED
    }

    private final ChiasseBedWars plugin;
    private final BombermanModule module;
    private final BombermanArena arena;
    private final BombermanConfig config;
    private final BombermanSessions sessions;

    private final Map<UUID, BombermanPlayer> players = new LinkedHashMap<>();
    private final Map<BombermanTeam, Set<UUID>> teams = new EnumMap<>(BombermanTeam.class);
    private final Map<UUID, Integer> activeBombs = new HashMap<>();
    private final Map<BombermanArena.GridPos, Bomb> bombs = new LinkedHashMap<>();
    private final List<Creeper> creepers = new ArrayList<>();
    private final Map<Creeper, BukkitTask> creeperTasks = new LinkedHashMap<>();

    private State state = State.LOBBY;
    private long lobbyEnd;
    private long dropEnd;
    private long gameEnd;
    private BukkitTask task;
    private boolean finishing;

    private record Bomb(UUID owner, BombermanTeam team, Location location, BlockDisplay display) {
    }

    public BombermanSession(ChiasseBedWars plugin, BombermanModule module, BombermanArena arena,
                            BombermanConfig config, BombermanSessions sessions) {
        this.plugin = plugin;
        this.module = module;
        this.arena = arena;
        this.config = config;
        this.sessions = sessions;
        for (BombermanTeam team : BombermanTeam.values()) {
            teams.put(team, new LinkedHashSet<>());
        }
    }

    // ------------------------------------------------------------------
    // Traductions
    // ------------------------------------------------------------------

    /** Message traduit dans la langue du joueur. */
    private String text(Player player, String key, Object... placeholders) {
        return plugin.messages().get(plugin.messages().languageOf(player), key, placeholders);
    }

    /** Envoie un message traduit au joueur (sans prefixe, comme avant). */
    private void send(Player player, String key, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.sendMessage(fr.chiasse.bedwars.util.Text.c(text(player, key, placeholders)));
    }

    /** Titre et sous-titre traduits dans la langue du joueur. */
    private void showTitle(Player player, String titleKey, String subtitleKey, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.showTitle(net.kyori.adventure.title.Title.title(
                fr.chiasse.bedwars.util.Text.c(text(player, titleKey, placeholders)),
                fr.chiasse.bedwars.util.Text.c(text(player, subtitleKey, placeholders))));
    }

    /** Meme message pour tous les participants, chacun dans sa langue. */
    private void broadcastKey(String key, Object... placeholders) {
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                send(player, key, placeholders);
            }
        }
    }

    /** Annonce d'elimination traduite pour chaque destinataire. */
    private void broadcastElimination(String name, String reasonKey) {
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                send(player, "bmb.player.eliminated", "player", name,
                        "reason", reason(player, reasonKey));
            }
        }
    }

    /** Annonce d'equipe eliminee traduite pour chaque destinataire. */
    private void broadcastTeamEliminated(BombermanTeam team) {
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                send(player, "bmb.team.eliminated", "team", teamName(player, team));
            }
        }
    }

    /** Nom d'equipe traduit et colore. */
    private String teamName(Player player, BombermanTeam team) {
        if (team == null) {
            return "";
        }
        return text(player, "bmb.team." + team.name().toLowerCase(java.util.Locale.ROOT));
    }

    /**
     * Libelle de raison : une cle connue est traduite, un texte brut
     * (arret serveur, commande) est renvoye tel quel.
     */
    private String reason(Player player, String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return plugin.messages().hasTranslation(plugin.messages().languageOf(player), value)
                ? text(player, value)
                : value;
    }

    /** Ouvre la salle d'attente : les joueurs sont places dans leurs cellules. */
    public void start(Collection<UUID> candidates) {
        state = State.LOBBY;
        lobbyEnd = 0;
        arena.closeTrapdoors();
        for (UUID uuid : candidates) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                join(player, true);
            }
        }
        if (players.isEmpty()) {
            stop("bmb.reason.not-enough-players");
            return;
        }
        updateWaitingTimer(0);
        task = plugin.tasks().timerSeconds(1, 1, this::tick);
        plugin.getLogger().info("Bomberman: salle d'attente ouverte (" + players.size()
                + " joueur(s), " + config.waitSeconds() + "s a 2 joueurs).");
    }

    // ------------------------------------------------------------------
    // Boucle de partie
    // ------------------------------------------------------------------

    private void tick() {
        if (state == State.STOPPED || state == State.ENDING) {
            return;
        }
        long now = System.currentTimeMillis();
        if (state == State.LOBBY) {
            if (lobbyEnd == 0) {
                for (BombermanPlayer bp : players.values()) {
                    Player player = Bukkit.getPlayer(bp.uuid());
                    if (player != null) {
                        player.sendActionBar(fr.chiasse.bedwars.util.Text.c(text(player,
                                "bmb.waiting.actionbar", "count", players.size(),
                                "max", config.maxPlayers())));
                    }
                }
                return;
            }
            long remaining = Math.max(0, (lobbyEnd - now + 999) / 1000);
            for (BombermanPlayer bp : players.values()) {
                Player player = Bukkit.getPlayer(bp.uuid());
                if (player != null) {
                    player.sendActionBar(fr.chiasse.bedwars.util.Text.c(text(player,
                            "bmb.waiting.countdown", "seconds", remaining,
                            "count", players.size(), "max", config.maxPlayers())));
                }
            }
            if (remaining <= 0) {
                drop();
            }
            return;
        }
        if (state == State.DROP) {
            for (BombermanPlayer bp : players.values()) {
                Player player = Bukkit.getPlayer(bp.uuid());
                if (player != null && player.getLocation().getY() > 70) {
                    player.teleport(arena.arenaSpawn(bp.team(), bp.cell()));
                    player.setFallDistance(0);
                }
            }
            if (now >= dropEnd) {
                beginPlay();
            }
            return;
        }
        if (state == State.PLAYING) {
            for (Bomb bomb : new ArrayList<>(bombs.values())) {
                World world = bomb.location().getWorld();
                if (world != null) {
                    world.spawnParticle(Particle.SMOKE, bomb.location().clone().add(0, 1.0, 0),
                            4, 0.18, 0.18, 0.18, 0.0);
                }
            }
            if (now >= gameEnd) {
                finish(null);
            }
        }
    }

    /** Ouvre les trappes et lance la chute. */
    public void drop() {
        if (state != State.LOBBY) {
            return;
        }
        if (teamsAlive() < 2) {
            stop("bmb.reason.two-teams");
            return;
        }
        state = State.DROP;
        dropEnd = System.currentTimeMillis() + 2200L;
        arena.openTrapdoors();
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                player.setInvulnerable(true);
                player.setFallDistance(0);
                player.playSound(player.getLocation(), Sound.BLOCK_IRON_TRAPDOOR_OPEN, 1.0f, 0.8f);
                showTitle(player, "bmb.drop.title", "bmb.drop.subtitle");
            }
        }
    }

    private void beginPlay() {
        if (state != State.DROP) {
            return;
        }
        state = State.PLAYING;
        gameEnd = System.currentTimeMillis() + config.maxGameMinutes() * 60_000L;
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                if (player.getLocation().getY() > 70) {
                    player.teleport(arena.arenaSpawn(bp.team(), bp.cell()));
                }
                player.setInvulnerable(false);
                player.setFallDistance(0);
                giveTnt(player);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.6f);
                showTitle(player, "bmb.go.title", "bmb.go.subtitle");
            }
        }
    }

    // ------------------------------------------------------------------
    // Joueurs et equipes
    // ------------------------------------------------------------------

    public void join(Player player, boolean announce) {
        if (player == null || state != State.LOBBY || players.containsKey(player.getUniqueId())) {
            return;
        }
        if (players.size() >= config.maxPlayers()) {
            send(player, "bmb.join.full");
            return;
        }
        BombermanTeam team = smallestTeam();
        int cell = freeCell(team);
        if (cell < 0) {
            send(player, "bmb.join.no-cell");
            return;
        }
        BombermanPlayer bp = new BombermanPlayer(player.getUniqueId(), player.getName(), team, cell);
        bp.saveInventory(player);
        players.put(player.getUniqueId(), bp);
        teams.get(team).add(player.getUniqueId());

        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setGameMode(GameMode.SURVIVAL);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.setInvulnerable(true);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        player.teleport(arena.cellSpawn(team, cell));
        giveCellItems(player, team);
        if (announce) {
            send(player, "bmb.join.team", "team", teamName(player, team));
            welcome(player);
        }
        updateWaitingTimer(1);
    }

    /** Message d'entree dans la salle d'attente. */
    private void welcome(Player player) {
        BombermanPlayer bp = players.get(player.getUniqueId());
        if (bp == null) {
            return;
        }
        showTitle(player, "bmb.lobby.title", "bmb.lobby.subtitle");
        send(player, "bmb.lobby.header");
        send(player, "bmb.lobby.cell", "team", teamName(player, bp.team()));
        send(player, "bmb.waiting.joined", "count", players.size(), "max", config.maxPlayers());
        send(player, "bmb.waiting.hint", "min", config.minPlayers(),
                "seconds", config.waitSeconds(), "step", config.waitStepSeconds());
        send(player, "bmb.lobby.tnt-hint", "max", config.maxActiveBombs());
        send(player, "bmb.lobby.footer");
    }

    /** Recalcule le compte a rebours de la salle d'attente. */
    private void updateWaitingTimer(int delta) {
        if (state != State.LOBBY) {
            return;
        }
        int size = players.size();
        if (size >= config.maxPlayers()) {
            drop();
            return;
        }
        if (size < config.minPlayers()) {
            lobbyEnd = 0;
            return;
        }
        long now = System.currentTimeMillis();
        long wait = config.waitSeconds() * 1000L;
        if (lobbyEnd == 0) {
            lobbyEnd = now + wait;
        } else if (delta > 0) {
            lobbyEnd = Math.max(now + 5000L,
                    lobbyEnd - config.waitStepSeconds() * 1000L);
        } else if (delta < 0) {
            lobbyEnd = Math.min(now + wait,
                    lobbyEnd + config.waitStepSeconds() * 1000L);
        }
    }

    /** Demarrage force (rang VIP/admin) : lance la partie sans attendre. */
    public boolean forceStart() {
        if (state != State.LOBBY || players.size() < config.minPlayers()) {
            return false;
        }
        drop();
        return state != State.LOBBY;
    }

    public boolean chooseTeam(Player player, BombermanTeam target) {
        if (player == null || target == null || state != State.LOBBY) {
            return false;
        }
        BombermanPlayer bp = players.get(player.getUniqueId());
        if (bp == null) {
            return false;
        }
        if (bp.team() == target) {
            send(player, "bmb.team.same");
            return false;
        }
        if (teams.get(target).size() >= config.maxPerTeam()) {
            send(player, "bmb.team.full");
            return false;
        }
        int activeAfter = 0;
        for (BombermanTeam team : BombermanTeam.values()) {
            int size = teams.get(team).size();
            if (team == bp.team()) {
                size--;
            }
            if (team == target) {
                size++;
            }
            if (size > 0) {
                activeAfter++;
            }
        }
        if (activeAfter < 2 && players.size() >= 2) {
            send(player, "bmb.team.keep-two");
            return false;
        }
        int cell = freeCell(target);
        if (cell < 0) {
            send(player, "bmb.team.full");
            return false;
        }
        teams.get(bp.team()).remove(player.getUniqueId());
        bp.team(target);
        bp.cell(cell);
        teams.get(target).add(player.getUniqueId());
        player.teleport(arena.cellSpawn(target, cell));
        giveCellItems(player, target);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.5f);
        send(player, "bmb.team.changed", "team", teamName(player, target));
        return true;
    }

    private BombermanTeam smallestTeam() {
        BombermanTeam best = BombermanTeam.RED;
        int bestSize = Integer.MAX_VALUE;
        for (BombermanTeam team : BombermanTeam.values()) {
            int size = teams.get(team).size();
            if (size < bestSize && size < config.maxPerTeam()) {
                best = team;
                bestSize = size;
            }
        }
        return best;
    }

    private int freeCell(BombermanTeam team) {
        Set<Integer> used = new LinkedHashSet<>();
        for (UUID uuid : teams.get(team)) {
            BombermanPlayer bp = players.get(uuid);
            if (bp != null) {
                used.add(bp.cell());
            }
        }
        for (int i = 0; i < team.cells().size(); i++) {
            if (!used.contains(i)) {
                return i;
            }
        }
        return -1;
    }

    private void giveCellItems(Player player, BombermanTeam team) {
        ItemStack selector = fr.chiasse.bedwars.util.Items.make(Material.COMPASS,
                text(player, "bmb.cell.selector.name"),
                List.of(text(player, "bmb.cell.selector.lore1", "team", teamName(player, team)),
                        text(player, "bmb.cell.selector.lore2"),
                        text(player, "bmb.cell.selector.lore3")));
        ItemMeta meta = selector.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(BombermanKeys.TEAM_SELECTOR,
                    PersistentDataType.BYTE, (byte) 1);
            selector.setItemMeta(meta);
        }
        player.getInventory().setItem(8, selector);
        player.getInventory().setItem(0, new ItemStack(Material.TNT, config.tntAmount()));
        player.getInventory().setHeldItemSlot(8);
    }

    private void giveTnt(Player player) {
        ItemStack tnt = fr.chiasse.bedwars.util.Items.make(Material.TNT, config.tntAmount(),
                text(player, "bmb.tnt.name"),
                List.of(text(player, "bmb.tnt.lore1"),
                        text(player, "bmb.tnt.lore2", "seconds", config.fuseTicks() / 20.0),
                        text(player, "bmb.tnt.lore3", "max", config.maxActiveBombs()),
                        text(player, "bmb.tnt.lore4")));
        player.getInventory().setItem(0, tnt);
        player.getInventory().setHeldItemSlot(0);
        player.setInvulnerable(false);
    }

    public void removePlayer(UUID uuid, boolean quit) {
        BombermanPlayer bp = players.get(uuid);
        if (bp == null) {
            return;
        }
        if (state == State.LOBBY || state == State.DROP) {
            boolean waiting = state == State.LOBBY;
            teams.get(bp.team()).remove(uuid);
            players.remove(uuid);
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                bp.restore(player);
                sendToLobby(player);
            }
            if (waiting) {
                if (players.isEmpty()) {
                    stop("bmb.reason.not-enough-players");
                } else {
                    updateWaitingTimer(-1);
                }
            } else if (players.size() < config.minPlayers()) {
                stop("bmb.reason.not-enough-players");
            }
            return;
        }
        if (state == State.PLAYING && bp.alive()) {
            eliminate(bp, null, quit ? "bmb.reason.disconnect" : "bmb.reason.abandon");
            return;
        }
        teams.get(bp.team()).remove(uuid);
        players.remove(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            bp.restore(player);
            sendToLobby(player);
        }
    }

    private void sendToLobby(Player player) {
        if (player == null) {
            return;
        }
        if (plugin.core() != null && plugin.core().lobby() != null) {
            plugin.core().lobby().send(player);
        }
    }

    // ------------------------------------------------------------------
    // Bombes
    // ------------------------------------------------------------------

    public void placeBomb(Player player, Block clicked, BlockFace face) {
        if (player == null || state != State.PLAYING) {
            return;
        }
        BombermanPlayer bp = players.get(player.getUniqueId());
        if (bp == null || !bp.alive()) {
            return;
        }
        if (player.getInventory().getItemInMainHand().getType() != Material.TNT) {
            return;
        }
        if (activeBombs.getOrDefault(player.getUniqueId(), 0) >= config.maxActiveBombs()) {
            send(player, "bmb.bomb.limit", "max", config.maxActiveBombs());
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.8f);
            return;
        }
        Block spot = arena.bombSpot(clicked, face);
        if (spot == null) {
            send(player, "bmb.bomb.floor");
            return;
        }
        BombermanArena.GridPos pos = new BombermanArena.GridPos(spot.getX(), spot.getY(), spot.getZ());
        if (bombs.containsKey(pos)) {
            send(player, "bmb.bomb.occupied");
            return;
        }
        Location location = new Location(arena.world(), spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        BlockDisplay display = arena.world().spawn(location, BlockDisplay.class, entity -> {
            entity.setBlock(Material.TNT.createBlockData());
            entity.setPersistent(false);
            entity.setInvulnerable(true);
            entity.setGravity(false);
            entity.setSilent(true);
            entity.setTransformation(new Transformation(
                    new Vector3f(-0.5f, 0f, -0.5f),
                    new Quaternionf(),
                    new Vector3f(1f, 1f, 1f),
                    new Quaternionf()));
            entity.getPersistentDataContainer().set(BombermanKeys.BOMB,
                    PersistentDataType.BYTE, (byte) 1);
        });
        Bomb bomb = new Bomb(player.getUniqueId(), bp.team(), location, display);
        bombs.put(pos, bomb);
        activeBombs.merge(player.getUniqueId(), 1, Integer::sum);
        bp.addBomb();
        player.playSound(location, Sound.ENTITY_TNT_PRIMED, 1.0f, 1.0f);
        plugin.tasks().later(config.fuseTicks(), () -> detonate(bomb, pos));
    }

    private void detonate(Bomb bomb, BombermanArena.GridPos pos) {
        if (bomb != null && bomb.display() != null && bomb.display().isValid()) {
            bomb.display().remove();
        }
        bombs.remove(pos);
        if (bomb != null) {
            activeBombs.computeIfPresent(bomb.owner(), (uuid, count) -> Math.max(0, count - 1));
        }
        if (state != State.PLAYING || bomb == null) {
            return;
        }
        Location center = bomb.location().clone().add(0, 0.5, 0);
        World world = center.getWorld();
        if (world == null) {
            return;
        }
        world.spawnParticle(Particle.EXPLOSION_EMITTER, center, 1);
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 3.0f, 1.0f);
        List<BombermanBonus> found = arena.destroyAround(center, config.explosionRadius());
        for (BombermanBonus bonus : found) {
            Player owner = Bukkit.getPlayer(bomb.owner());
            if (owner != null) {
                applyBonus(owner, bonus);
            }
        }
        damagePlayers(center, bomb.owner(), bomb.team(), config.explosionRadius());
    }

    private void damagePlayers(Location center, UUID owner, BombermanTeam ownerTeam, int radius) {
        if (center == null || center.getWorld() == null) {
            return;
        }
        double limit = (radius + 1.3) * (radius + 1.3);
        for (BombermanPlayer bp : new ArrayList<>(players.values())) {
            if (!bp.alive() || bp.uuid().equals(owner)) {
                continue;
            }
            if (!config.friendlyFire() && bp.team() == ownerTeam) {
                continue;
            }
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player == null || !player.getWorld().equals(center.getWorld())) {
                continue;
            }
            if (player.getLocation().distanceSquared(center) <= limit) {
                eliminate(bp, owner, "TNT");
            }
        }
    }

    // ------------------------------------------------------------------
    // Bonus
    // ------------------------------------------------------------------

    private void applyBonus(Player player, BombermanBonus bonus) {
        BombermanPlayer bp = players.get(player.getUniqueId());
        if (bp == null || !bp.alive()) {
            return;
        }
        bp.addBonus();
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.7f);
        String bonusKey = "bmb.bonus." + bonus.name().toLowerCase(java.util.Locale.ROOT);
        send(player, "bmb.bonus.line",
                "name", text(player, bonusKey + ".name"),
                "description", text(player, bonusKey + ".desc"));
        switch (bonus) {
            case EMERALD -> {
                for (Player enemy : enemiesOf(bp)) {
                    if (enemy.getLocation().distanceSquared(player.getLocation()) <= 100) {
                        enemy.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1));
                    }
                }
            }
            case OBSIDIAN -> {
                for (Player enemy : enemiesOf(bp)) {
                    if (enemy.getLocation().distanceSquared(player.getLocation()) <= 100) {
                        enemy.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0));
                    }
                }
            }
            case GOLD -> player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 1));
            case TELEPORTER -> {
                player.teleport(arena.randomSafeSpot());
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation(), 25, 0.4, 0.8, 0.4);
            }
            case PROTECTOR -> player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 4));
            case CREEPER -> spawnCreeper(player, bp.team(), false);
            case MEGA_CREEPER -> spawnCreeper(player, bp.team(), true);
        }
    }

    private List<Player> enemiesOf(BombermanPlayer owner) {
        List<Player> result = new ArrayList<>();
        for (BombermanPlayer bp : players.values()) {
            if (bp.alive() && bp.team() != owner.team()) {
                Player player = Bukkit.getPlayer(bp.uuid());
                if (player != null) {
                    result.add(player);
                }
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Creeper allie
    // ------------------------------------------------------------------

    private void spawnCreeper(Player owner, BombermanTeam team, boolean mega) {
        Creeper creeper = owner.getWorld().spawn(owner.getLocation().add(0, 1, 0), Creeper.class);
        creeper.setPowered(mega);
        creeper.setExplosionRadius(mega ? 6 : 3);
        creeper.setMaxFuseTicks(mega ? 45 : 70);
        creeper.setPersistent(false);
        creeper.setCustomName(fr.chiasse.bedwars.util.Text.color(text(owner,
                mega ? "bmb.creeper.name-mega" : "bmb.creeper.name",
                "color", team.colorCode(), "owner", owner.getName())));
        creeper.setCustomNameVisible(true);
        creeper.getPersistentDataContainer().set(BombermanKeys.CREEPER_OWNER,
                PersistentDataType.STRING, owner.getUniqueId().toString());
        creeper.getPersistentDataContainer().set(BombermanKeys.CREEPER_TEAM,
                PersistentDataType.STRING, team.name());
        creeper.getPersistentDataContainer().set(BombermanKeys.CREEPER_RADIUS,
                PersistentDataType.INTEGER, mega ? 6 : 3);
        creeper.setTarget(nearestEnemy(owner, team));
        creepers.add(creeper);
        // Relance la cible regulierement : le creeper reste allie et cherche
        // l'ennemi le plus proche au lieu d'attaquer son poseur.
        BukkitTask creeperTask = plugin.tasks().timerSeconds(1, 2, () -> {
            if (creeper.isValid() && !creeper.isDead()) {
                Player enemy = nearestEnemy(owner, team);
                if (enemy != null) {
                    creeper.setTarget(enemy);
                }
            }
        });
        if (creeperTask != null) {
            creeperTasks.put(creeper, creeperTask);
        }
        owner.getWorld().spawnParticle(Particle.CLOUD, creeper.getLocation(), 20, 0.4, 0.4, 0.4);
        owner.playSound(owner.getLocation(), Sound.ENTITY_CREEPER_PRIMED, 0.7f, 1.2f);
    }

    private Player nearestEnemy(Player owner, BombermanTeam team) {
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player online : arena.world().getPlayers()) {
            if (online.equals(owner)) {
                continue;
            }
            BombermanPlayer bp = players.get(online.getUniqueId());
            if (bp == null || !bp.alive() || bp.team() == team) {
                continue;
            }
            double distance = online.getLocation().distanceSquared(owner.getLocation());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = online;
            }
        }
        return best;
    }

    /** Appele par le listener quand un creeper marque declenche sa meche. */
    public void creeperExplode(Creeper creeper) {
        if (creeper == null) {
            return;
        }
        String ownerValue = creeper.getPersistentDataContainer().get(
                BombermanKeys.CREEPER_OWNER, PersistentDataType.STRING);
        UUID owner = null;
        try {
            owner = ownerValue == null ? null : UUID.fromString(ownerValue);
        } catch (IllegalArgumentException ignored) {
            // creeper sans proprietaire valide
        }
        int radius = creeper.getPersistentDataContainer().getOrDefault(
                BombermanKeys.CREEPER_RADIUS, PersistentDataType.INTEGER, 3);
        String teamValue = creeper.getPersistentDataContainer().get(
                BombermanKeys.CREEPER_TEAM, PersistentDataType.STRING);
        BombermanTeam team = teamValue == null ? null : BombermanTeam.parse(teamValue);
        Location location = creeper.getLocation().clone();
        BukkitTask creeperTask = creeperTasks.remove(creeper);
        if (creeperTask != null) {
            creeperTask.cancel();
        }
        creeper.remove();
        creepers.remove(creeper);
        if (state != State.PLAYING) {
            return;
        }
        if (location.getWorld() != null) {
            location.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, location, 1);
            location.getWorld().playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 2.5f, 1.0f);
        }
        arena.destroyAround(location, radius);
        damagePlayers(location, owner, team, radius);
    }

    /** Mort vanilla (commande, degat non annule) : meme chemin que l'explosion. */
    public void onDeath(Player player) {
        if (player == null || state != State.PLAYING) {
            return;
        }
        BombermanPlayer bp = players.get(player.getUniqueId());
        if (bp == null || !bp.alive()) {
            return;
        }
        Player killer = player.getKiller();
        eliminate(bp, killer == null ? null : killer.getUniqueId(), "bmb.reason.death");
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public void clearCreepers() {
        for (BukkitTask task : new ArrayList<>(creeperTasks.values())) {
            task.cancel();
        }
        creeperTasks.clear();
        for (Creeper creeper : new ArrayList<>(creepers)) {
            if (creeper.isValid()) {
                creeper.remove();
            }
        }
        creepers.clear();
        for (Entity entity : new ArrayList<>(arena.world().getEntities())) {
            if (entity instanceof Creeper creeper && creeper.getPersistentDataContainer()
                    .has(BombermanKeys.CREEPER_OWNER, PersistentDataType.STRING)) {
                creeper.remove();
            }
        }
    }

    // ------------------------------------------------------------------
    // Elimination et fin
    // ------------------------------------------------------------------

    private void eliminate(BombermanPlayer bp, UUID killerId, String reason) {
        if (bp == null || !bp.alive()) {
            return;
        }
        bp.alive(false);
        bp.spectator(true);
        bp.addDeath();
        Player player = Bukkit.getPlayer(bp.uuid());
        if (player != null) {
            player.getInventory().clear();
            player.getInventory().setArmorContents(null);
            player.setFireTicks(0);
            player.setFallDistance(0);
            player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(arena.spectatorLocation());
            player.sendTitle(fr.chiasse.bedwars.util.Text.color(text(player, "bmb.eliminated.title")),
                    fr.chiasse.bedwars.util.Text.color(text(player, "bmb.eliminated.subtitle",
                            "reason", reason(player, reason))), 5, 50, 10);
        }
        Player killer = killerId == null ? null : Bukkit.getPlayer(killerId);
        if (killer != null && !killer.getUniqueId().equals(bp.uuid())) {
            BombermanPlayer killerPlayer = players.get(killer.getUniqueId());
            if (killerPlayer != null) {
                killerPlayer.addKill();
                send(killer, "bmb.kill", "victim", bp.name(), "reason", reason(killer, reason));
            }
        }
        broadcastElimination(bp.name(), reason);
        BombermanTeam team = bp.team();
        boolean teamAlive = teams.get(team).stream()
                .map(players::get)
                .anyMatch(member -> member != null && member.alive());
        if (!teamAlive) {
            broadcastTeamEliminated(team);
        }
        checkEnd();
    }

    private int teamsAlive() {
        int count = 0;
        for (BombermanTeam team : BombermanTeam.values()) {
            boolean alive = teams.get(team).stream()
                    .map(players::get)
                    .anyMatch(member -> member != null && member.alive());
            if (alive) {
                count++;
            }
        }
        return count;
    }

    private void checkEnd() {
        if (state != State.PLAYING || finishing) {
            return;
        }
        BombermanTeam winner = null;
        int alive = 0;
        for (BombermanTeam team : BombermanTeam.values()) {
            boolean hasAlive = teams.get(team).stream()
                    .map(players::get)
                    .anyMatch(member -> member != null && member.alive());
            if (hasAlive) {
                alive++;
                winner = team;
            }
        }
        if (alive <= 1) {
            finish(winner);
        }
    }

    private void finish(BombermanTeam winner) {
        if (state == State.ENDING || state == State.STOPPED || finishing) {
            return;
        }
        finishing = true;
        state = State.ENDING;
        Player winnerPlayer = null;
        for (BombermanPlayer bp : players.values()) {
            if (bp.alive()) {
                winnerPlayer = Bukkit.getPlayer(bp.uuid());
                break;
            }
        }
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player == null) {
                continue;
            }
            send(player, "bmb.lobby.header");
            if (winner == null) {
                send(player, "bmb.finish.draw");
            } else if (winnerPlayer == null) {
                send(player, "bmb.finish.winner", "team", teamName(player, winner));
            } else {
                send(player, "bmb.finish.winner-name", "team", teamName(player, winner),
                        "player", winnerPlayer.getName());
            }
            send(player, "bmb.lobby.footer");
            showTitle(player,
                    winner == null ? "bmb.finish.title-draw" : "bmb.finish.title-win",
                    "bmb.finish.subtitle",
                    "team", winner == null ? "" : text(player,
                            "bmb.team-name." + winner.name().toLowerCase(java.util.Locale.ROOT)));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
        plugin.tasks().laterSeconds(5, () -> stop("bmb.reason.finished"));
    }

    public void stop(String reason) {
        if (state == State.STOPPED) {
            return;
        }
        state = State.STOPPED;
        finishing = true;
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Bomb bomb : new ArrayList<>(bombs.values())) {
            if (bomb.display() != null && bomb.display().isValid()) {
                bomb.display().remove();
            }
        }
        bombs.clear();
        activeBombs.clear();
        clearCreepers();
        arena.closeTrapdoors();
        for (BombermanPlayer bp : new ArrayList<>(players.values())) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                bp.restore(player);
                sendToLobby(player);
                send(player, "bmb.stop", "reason", reason(player, reason));
            }
        }
        players.clear();
        teams.values().forEach(Set::clear);
        arena.resetField();
        sessions.remove(this);
    }

    private void broadcast(String message) {
        for (BombermanPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                player.sendMessage(fr.chiasse.bedwars.util.Text.c(message));
            }
        }
    }

    // ------------------------------------------------------------------
    // Acces
    // ------------------------------------------------------------------

    public State state() {
        return state;
    }

    public boolean alive(UUID uuid) {
        BombermanPlayer bp = players.get(uuid);
        return bp != null && bp.alive();
    }

    public BombermanPlayer player(UUID uuid) {
        return players.get(uuid);
    }

    public Collection<BombermanPlayer> players() {
        return new ArrayList<>(players.values());
    }

    public int size() {
        return players.size();
    }

    public BombermanArena arena() {
        return arena;
    }

    public BombermanTeam teamOf(UUID uuid) {
        BombermanPlayer bp = players.get(uuid);
        return bp == null ? null : bp.team();
    }

    public int teamCount(BombermanTeam team) {
        return teams.get(team).size();
    }

    public int aliveCount() {
        int count = 0;
        for (BombermanPlayer bp : players.values()) {
            if (bp.alive()) {
                count++;
            }
        }
        return count;
    }
}
