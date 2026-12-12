package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Une partie BlockSumo : huit iles, de la laine qui s'effrite, cinq vies et
 * des pouvoirs sur l'ile centrale.
 */
public final class BlockSumoSession {

    public enum State {
        LOBBY, PLAYING, ENDING, STOPPED
    }

    private final ChiasseBedWars plugin;
    private final BlockSumoModule module;
    private final BlockSumoArena arena;
    private final BlockSumoConfig config;
    private final BlockSumoSessions sessions;
    private final Random random = new Random();

    private final Map<UUID, BlockSumoPlayer> players = new LinkedHashMap<>();
    private final Map<Block, BukkitTask> woolTasks = new LinkedHashMap<>();

    private State state = State.LOBBY;
    private long lobbyEnd;
    private long gameEnd;
    private long nextPowerAt;
    private BukkitTask task;
    private boolean finishing;

    public BlockSumoSession(ChiasseBedWars plugin, BlockSumoModule module, BlockSumoArena arena,
                            BlockSumoConfig config, BlockSumoSessions sessions) {
        this.plugin = plugin;
        this.module = module;
        this.arena = arena;
        this.config = config;
        this.sessions = sessions;
    }

    // ------------------------------------------------------------------
    // Traductions
    // ------------------------------------------------------------------

    private String text(Player player, String key, Object... placeholders) {
        if (player == null) {
            return plugin.messages().get(key, placeholders);
        }
        return plugin.messages().get(plugin.messages().languageOf(player), key, placeholders);
    }

    private void send(Player player, String key, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.sendMessage(fr.chiasse.bedwars.util.Text.c(text(player, key, placeholders)));
    }

    private void showTitle(Player player, String titleKey, String subtitleKey, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.showTitle(net.kyori.adventure.title.Title.title(
                fr.chiasse.bedwars.util.Text.c(text(player, titleKey, placeholders)),
                fr.chiasse.bedwars.util.Text.c(text(player, subtitleKey, placeholders))));
    }

    private void actionBar(Player player, String key, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.sendActionBar(fr.chiasse.bedwars.util.Text.c(text(player, key, placeholders)));
    }

    private void broadcastKey(String key, Object... placeholders) {
        for (BlockSumoPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                send(player, key, placeholders);
            }
        }
    }

    // ------------------------------------------------------------------
    // Cycle de partie
    // ------------------------------------------------------------------

    /** Ouvre la salle d'attente : les joueurs sont places sur leurs iles. */
    public void start(Collection<UUID> candidates) {
        state = State.LOBBY;
        lobbyEnd = 0;
        for (UUID uuid : candidates) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                join(player);
                welcome(player);
            }
        }
        if (players.isEmpty()) {
            stop("bsumo.reason.not-enough-players");
            return;
        }
        updateWaitingTimer(0);
        task = plugin.tasks().timerSeconds(1, 1, this::tick);
        plugin.getLogger().info("BlockSumo: salle d'attente ouverte (" + players.size()
                + " joueur(s), " + config.waitSeconds() + "s a 2 joueurs).");
    }

    /** Message d'entree dans la salle d'attente. */
    public void welcome(Player player) {
        if (player == null || !players.containsKey(player.getUniqueId())) {
            return;
        }
        showTitle(player, "bsumo.start.title", "bsumo.waiting.subtitle",
                "count", players.size(), "max", config.maxPlayers(),
                "lives", config.lives());
        send(player, "bsumo.waiting.joined", "count", players.size(),
                "max", config.maxPlayers());
        send(player, "bsumo.waiting.message", "lives", config.lives(),
                "min", config.minPlayers(), "seconds", config.waitSeconds(),
                "step", config.waitStepSeconds());
    }

    /** Recalcule le compte a rebours de la salle d'attente. */
    private void updateWaitingTimer(int delta) {
        if (state != State.LOBBY) {
            return;
        }
        int size = players.size();
        if (size >= config.maxPlayers()) {
            begin();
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
        begin();
        return state == State.PLAYING;
    }

    private void tick() {
        if (state == State.STOPPED || state == State.ENDING) {
            return;
        }
        long now = System.currentTimeMillis();
        if (state == State.LOBBY) {
            if (lobbyEnd == 0) {
                for (BlockSumoPlayer bp : players.values()) {
                    Player player = Bukkit.getPlayer(bp.uuid());
                    if (player != null) {
                        actionBar(player, "bsumo.waiting.actionbar",
                                "count", players.size(), "max", config.maxPlayers());
                    }
                }
                return;
            }
            long remaining = Math.max(0, (lobbyEnd - now + 999) / 1000);
            for (BlockSumoPlayer bp : players.values()) {
                Player player = Bukkit.getPlayer(bp.uuid());
                if (player != null) {
                    actionBar(player, "bsumo.waiting.countdown", "seconds", remaining,
                            "count", players.size(), "max", config.maxPlayers(),
                            "lives", config.lives());
                }
            }
            if (remaining <= 0) {
                begin();
            }
            return;
        }
        if (state != State.PLAYING) {
            return;
        }
        checkVoidAndBounds();
        if (state != State.PLAYING) {
            return;
        }
        if (now >= nextPowerAt) {
            spawnPower();
            nextPowerAt = now + config.powerIntervalSeconds() * 1000L;
        }
        int alive = aliveCount();
        for (BlockSumoPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null && bp.alive()) {
                actionBar(player, "bsumo.lives.actionbar",
                        "lives", bp.lives(), "max", config.lives(), "players", alive);
            }
        }
        if (now >= gameEnd) {
            finish(mostLives());
            return;
        }
        checkEnd();
    }

    private void begin() {
        if (state != State.LOBBY) {
            return;
        }
        state = State.PLAYING;
        gameEnd = System.currentTimeMillis() + config.maxGameMinutes() * 60_000L;
        nextPowerAt = System.currentTimeMillis() + config.powerIntervalSeconds() * 1000L;
        for (BlockSumoPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                player.setInvulnerable(false);
                player.setFallDistance(0);
                giveKit(player);
                playSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.2f);
                showTitle(player, "bsumo.go.title", "bsumo.go.subtitle",
                        "lives", bp.lives());
            }
        }
        spawnPower();
    }

    private void giveKit(Player player) {
        player.getInventory().addItem(woolItem(player), shears(player));
        player.getInventory().setHeldItemSlot(0);
    }

    /** Rend de la laine et des cisailles sans ecraser un pouvoir en main. */
    private void ensureKit(Player player) {
        boolean wool = false;
        boolean shears = false;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack == null) {
                continue;
            }
            if (stack.getType().name().endsWith("_WOOL")) {
                wool = true;
            } else if (stack.getType() == Material.SHEARS) {
                shears = true;
            }
        }
        if (!wool) {
            player.getInventory().addItem(woolItem(player));
        }
        if (!shears) {
            player.getInventory().addItem(shears(player));
        }
    }

    private ItemStack woolItem(Player player) {
        return fr.chiasse.bedwars.util.Items.make(Material.WHITE_WOOL, config.woolAmount(),
                text(player, "bsumo.wool.name"),
                List.of(text(player, "bsumo.wool.lore1", "seconds", config.woolLifetimeSeconds()),
                        text(player, "bsumo.wool.lore2")));
    }

    private ItemStack shears(Player player) {
        ItemStack stack = fr.chiasse.bedwars.util.Items.make(Material.SHEARS,
                text(player, "bsumo.shears.name"),
                List.of(text(player, "bsumo.shears.lore1"), text(player, "bsumo.shears.lore2")));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setUnbreakable(true);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    // ------------------------------------------------------------------
    // Joueurs
    // ------------------------------------------------------------------

    public boolean join(Player player) {
        if (player == null || state != State.LOBBY || players.containsKey(player.getUniqueId())) {
            return false;
        }
        if (players.size() >= config.maxPlayers()) {
            send(player, "bsumo.full");
            return false;
        }
        int island = freeIsland();
        if (island < 0) {
            send(player, "bsumo.full");
            return false;
        }
        BlockSumoPlayer bp = new BlockSumoPlayer(player.getUniqueId(), player.getName(),
                island, config.lives());
        bp.saveInventory(player);
        players.put(player.getUniqueId(), bp);

        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setGameMode(org.bukkit.GameMode.SURVIVAL);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.setInvulnerable(true);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        player.teleport(arena.spawn(island));
        player.setInvulnerable(true);
        updateWaitingTimer(1);
        return true;
    }

    private int freeIsland() {
        for (int island = 0; island < arena.players(); island++) {
            final int candidate = island;
            boolean used = players.values().stream().anyMatch(bp -> bp.island() == candidate);
            if (!used) {
                return island;
            }
        }
        return -1;
    }

    public void removePlayer(UUID uuid, boolean quit) {
        BlockSumoPlayer bp = players.get(uuid);
        if (bp == null) {
            return;
        }
        Player player = Bukkit.getPlayer(uuid);
        if (state == State.LOBBY) {
            players.remove(uuid);
            if (player != null) {
                bp.restore(player);
                sendToLobby(player);
            }
            if (players.isEmpty()) {
                stop("bsumo.reason.not-enough-players");
            } else {
                updateWaitingTimer(-1);
            }
            return;
        }
        if (state == State.PLAYING && bp.alive()) {
            eliminate(bp, quit ? "bsumo.reason.disconnect" : "bsumo.reason.abandon");
        }
        players.remove(uuid);
        if (player != null) {
            bp.restore(player);
            sendToLobby(player);
        }
    }

    private void sendToLobby(Player player) {
        if (plugin.core() != null && plugin.core().lobby() != null) {
            plugin.core().lobby().send(player);
        }
    }

    // ------------------------------------------------------------------
    // Laine
    // ------------------------------------------------------------------

    /** Enregistre une laine posee : elle disparait toute seule. */
    public void registerWool(Player player, Block block) {
        if (state != State.PLAYING || block == null || woolTasks.containsKey(block)) {
            return;
        }
        BukkitTask removal = plugin.tasks().later(config.woolLifetimeSeconds() * 20L,
                () -> expireWool(block));
        woolTasks.put(block, removal);
        actionBar(player, "bsumo.wool.placed", "seconds", config.woolLifetimeSeconds());
    }

    private void expireWool(Block block) {
        woolTasks.remove(block);
        if (block.getType() != Material.WHITE_WOOL && !isWool(block.getType())) {
            return;
        }
        World world = block.getWorld();
        block.setType(Material.AIR, false);
        if (world != null) {
            world.spawnParticle(org.bukkit.Particle.CLOUD, block.getLocation().add(0.5, 0.5, 0.5),
                    8, 0.25, 0.25, 0.25, 0.01);
        }
    }

    private static boolean isWool(Material material) {
        return material != null && material.name().endsWith("_WOOL");
    }

    public boolean isPlacedWool(Block block) {
        return block != null && woolTasks.containsKey(block);
    }

    public void breakWool(Block block) {
        BukkitTask removal = woolTasks.remove(block);
        if (removal != null) {
            removal.cancel();
        }
        block.setType(Material.AIR, false);
    }

    /** Detruit la laine autour d'un point d'explosion. */
    private void destroyWool(Location center, double radius) {
        if (center == null || center.getWorld() == null) {
            return;
        }
        double limit = radius * radius;
        for (Block block : new ArrayList<>(woolTasks.keySet())) {
            if (block.getWorld() != null && block.getWorld().equals(center.getWorld())
                    && block.getLocation().add(0.5, 0.5, 0.5).distanceSquared(center) <= limit) {
                breakWool(block);
            }
        }
    }

    private void clearWool() {
        for (BukkitTask removal : new ArrayList<>(woolTasks.values())) {
            removal.cancel();
        }
        for (Block block : new ArrayList<>(woolTasks.keySet())) {
            if (block.getType() != Material.AIR) {
                block.setType(Material.AIR, false);
            }
        }
        woolTasks.clear();
    }

    // ------------------------------------------------------------------
    // Vies et limites
    // ------------------------------------------------------------------

    private void checkVoidAndBounds() {
        for (BlockSumoPlayer bp : new ArrayList<>(players.values())) {
            if (!bp.alive()) {
                continue;
            }
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player == null) {
                continue;
            }
            Location location = player.getLocation();
            if (location.getY() < BlockSumoArena.VOID_Y) {
                loseLife(bp, "bsumo.reason.void");
                continue;
            }
            if (!arena.withinHorizontal(location)) {
                returnToIsland(player, false);
            } else if (location.getY() > arena.maxHeight()) {
                returnToIsland(player, true);
            }
        }
    }

    /** Ramene un joueur hors limites sur son ile, avec un message. */
    public void returnToIsland(Player player, boolean height) {
        if (player == null) {
            return;
        }
        BlockSumoPlayer bp = players.get(player.getUniqueId());
        if (bp == null) {
            return;
        }
        player.teleport(arena.spawn(bp.island()));
        player.setFallDistance(0);
        actionBar(player, height ? "bsumo.bounds.height" : "bsumo.bounds.zone");
    }

    /** Mort vanilla (ne devrait pas arriver, les degats sont annules). */
    public void onDeath(Player player) {
        if (player == null || state != State.PLAYING) {
            return;
        }
        BlockSumoPlayer bp = players.get(player.getUniqueId());
        if (bp == null || !bp.alive()) {
            return;
        }
        loseLife(bp, "bsumo.reason.death");
    }

    public void loseLife(BlockSumoPlayer bp, String reasonKey) {
        if (bp == null || !bp.alive() || state != State.PLAYING) {
            return;
        }
        bp.lives(bp.lives() - 1);
        Player player = Bukkit.getPlayer(bp.uuid());
        if (bp.lives() <= 0) {
            eliminate(bp, reasonKey);
            return;
        }
        if (player != null) {
            player.teleport(arena.spawn(bp.island()));
            player.setFallDistance(0);
            player.setFireTicks(0);
            player.setHealth(20.0);
            ensureKit(player);
            playSound(player, Sound.ENTITY_PLAYER_HURT, 0.8f);
            showTitle(player, "bsumo.life.lost.title", "bsumo.life.lost.subtitle",
                    "lives", bp.lives(), "max", config.lives());
            send(player, "bsumo.life.lost.message", "lives", bp.lives(), "max", config.lives());
            actionBar(player, "bsumo.lives.actionbar", "lives", bp.lives(),
                    "max", config.lives(), "players", aliveCount());
        }
    }

    private void eliminate(BlockSumoPlayer bp, String reasonKey) {
        if (bp == null || !bp.alive()) {
            return;
        }
        bp.alive(false);
        bp.spectator(true);
        Player player = Bukkit.getPlayer(bp.uuid());
        if (player != null) {
            player.getInventory().clear();
            player.getInventory().setArmorContents(null);
            player.setFireTicks(0);
            player.setFallDistance(0);
            player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
            player.setGameMode(org.bukkit.GameMode.SPECTATOR);
            player.teleport(arena.spectator());
            showTitle(player, "bsumo.eliminated.title", "bsumo.eliminated.subtitle");
        }
        if ("bsumo.reason.abandon".equals(reasonKey) || "bsumo.reason.disconnect".equals(reasonKey)) {
            broadcastKey("bsumo.player.left", "player", bp.name());
        } else {
            broadcastKey("bsumo.player.eliminated", "player", bp.name());
        }
        checkEnd();
    }

    private int aliveCount() {
        int alive = 0;
        for (BlockSumoPlayer bp : players.values()) {
            if (bp.alive()) {
                alive++;
            }
        }
        return alive;
    }

    /** Meilleur survivant ; null en cas d'egalite (match nul). */
    private BlockSumoPlayer mostLives() {
        BlockSumoPlayer best = null;
        boolean tie = false;
        for (BlockSumoPlayer bp : players.values()) {
            if (!bp.alive()) {
                continue;
            }
            if (best == null || bp.lives() > best.lives()) {
                best = bp;
                tie = false;
            } else if (bp.lives() == best.lives()) {
                tie = true;
            }
        }
        return tie ? null : best;
    }

    private void checkEnd() {
        if (state != State.PLAYING || finishing) {
            return;
        }
        BlockSumoPlayer winner = null;
        int alive = 0;
        for (BlockSumoPlayer bp : players.values()) {
            if (bp.alive()) {
                alive++;
                winner = bp;
            }
        }
        if (alive <= 1) {
            finish(winner);
        }
    }

    private void finish(BlockSumoPlayer winner) {
        if (state == State.ENDING || state == State.STOPPED || finishing) {
            return;
        }
        finishing = true;
        state = State.ENDING;
        for (BlockSumoPlayer bp : players.values()) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player == null) {
                continue;
            }
            send(player, "bsumo.separator.header");
            if (winner == null) {
                send(player, "bsumo.draw.message");
            } else {
                send(player, "bsumo.win.message", "player", winner.name(),
                        "lives", winner.lives());
            }
            send(player, "bsumo.separator.footer");
            showTitle(player,
                    winner == null ? "bsumo.draw.title" : "bsumo.win.title",
                    "bsumo.win.subtitle",
                    "player", winner == null ? "" : winner.name());
            playSound(player, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        }
        plugin.tasks().laterSeconds(5, () -> stop("bsumo.reason.finished"));
    }

    public void stop(String reasonKey) {
        if (state == State.STOPPED) {
            return;
        }
        state = State.STOPPED;
        finishing = true;
        if (task != null) {
            task.cancel();
            task = null;
        }
        clearWool();
        arena.clearPowers();
        for (BlockSumoPlayer bp : new ArrayList<>(players.values())) {
            Player player = Bukkit.getPlayer(bp.uuid());
            if (player != null) {
                bp.restore(player);
                sendToLobby(player);
                send(player, "bsumo.stop", "reason", reason(player, reasonKey));
            }
        }
        players.clear();
        sessions.remove(this);
    }

    private String reason(Player player, String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return plugin.messages().hasTranslation(plugin.messages().languageOf(player), value)
                ? text(player, value)
                : value;
    }

    // ------------------------------------------------------------------
    // Pouvoirs
    // ------------------------------------------------------------------

    private void spawnPower() {
        if (state != State.PLAYING) {
            return;
        }
        if (powerItems().size() >= config.maxPowers()) {
            return;
        }
        BlockSumoPower power = BlockSumoPower.random(random);
        Location pad = arena.randomPad();
        ItemStack stack = powerItem(power);
        Item item = arena.world().dropItem(pad, stack);
        item.setPickupDelay(0);
        item.setGlowing(true);
        item.setPersistent(false);
        item.getPersistentDataContainer().set(BlockSumoKeys.POWER_ITEM,
                PersistentDataType.BYTE, (byte) 1);
        arena.world().spawnParticle(org.bukkit.Particle.END_ROD, pad, 12, 0.2, 0.3, 0.2, 0.01);
        arena.world().playSound(pad, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.4f);
    }

    private ItemStack powerItem(BlockSumoPower power) {
        ItemStack stack = fr.chiasse.bedwars.util.Items.make(power.material(),
                plugin.messages().get(power.nameKey()),
                List.of(plugin.messages().get(power.descKey()),
                        plugin.messages().get("bsumo.power.usage")));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(BlockSumoKeys.POWER,
                    PersistentDataType.STRING, power.id());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private List<Item> powerItems() {
        List<Item> items = new ArrayList<>();
        if (arena.world() == null) {
            return items;
        }
        for (Item item : arena.world().getEntitiesByClass(Item.class)) {
            if (item.getPersistentDataContainer().has(BlockSumoKeys.POWER_ITEM,
                    PersistentDataType.BYTE)) {
                items.add(item);
            }
        }
        return items;
    }

    /** Utilise un pouvoir. Renvoie false si l'objet n'en est pas un. */
    public boolean usePower(Player player, ItemStack item) {
        if (player == null || item == null || !item.hasItemMeta() || state != State.PLAYING) {
            return false;
        }
        BlockSumoPlayer bp = players.get(player.getUniqueId());
        if (bp == null || !bp.alive()) {
            return false;
        }
        String value = item.getItemMeta().getPersistentDataContainer()
                .get(BlockSumoKeys.POWER, PersistentDataType.STRING);
        BlockSumoPower power = BlockSumoPower.parse(value);
        if (power == null) {
            return false;
        }
        boolean used = switch (power) {
            case TRIDENT -> launch(player, "trident", Trident.class, 2.4);
            case SNOWBALL -> launch(player, "snowball", Snowball.class, 1.9);
            case EGG -> swap(player);
            case WIND -> wind(player);
        };
        if (used) {
            consume(player, item);
        }
        return used;
    }

    private <T extends Projectile> boolean launch(Player player, String id, Class<T> type, double speed) {
        Vector direction = player.getLocation().getDirection().normalize().multiply(speed);
        T projectile = player.launchProjectile(type, direction);
        projectile.setPersistent(false);
        projectile.getPersistentDataContainer().set(BlockSumoKeys.PROJECTILE,
                PersistentDataType.STRING, id);
        playSound(player, Sound.ENTITY_SNOWBALL_THROW, 0.8f);
        return true;
    }

    private boolean swap(Player player) {
        List<Player> targets = new ArrayList<>();
        for (BlockSumoPlayer bp : players.values()) {
            if (!bp.alive() || bp.uuid().equals(player.getUniqueId())) {
                continue;
            }
            Player other = Bukkit.getPlayer(bp.uuid());
            if (other != null && other.getWorld().equals(player.getWorld())) {
                targets.add(other);
            }
        }
        if (targets.isEmpty()) {
            send(player, "bsumo.power.no-target");
            return false;
        }
        Player target = targets.get(random.nextInt(targets.size()));
        Location mine = player.getLocation().clone();
        Location theirs = target.getLocation().clone();
        player.teleport(theirs);
        target.teleport(mine);
        playSound(player, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f);
        playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f);
        arena.world().spawnParticle(org.bukkit.Particle.PORTAL, mine, 30, 0.4, 0.8, 0.4);
        arena.world().spawnParticle(org.bukkit.Particle.PORTAL, theirs, 30, 0.4, 0.8, 0.4);
        send(player, "bsumo.power.swapped", "player", target.getName());
        send(target, "bsumo.power.swapped", "player", player.getName());
        return true;
    }

    private boolean wind(Player player) {
        Location center = player.getLocation().clone();
        int pushed = 0;
        for (BlockSumoPlayer bp : players.values()) {
            if (!bp.alive() || bp.uuid().equals(player.getUniqueId())) {
                continue;
            }
            Player other = Bukkit.getPlayer(bp.uuid());
            if (other == null || !other.getWorld().equals(player.getWorld())) {
                continue;
            }
            if (other.getLocation().distanceSquared(center) > 36) {
                continue;
            }
            Vector away = other.getLocation().toVector().subtract(center.toVector());
            if (away.lengthSquared() < 0.01) {
                away = new Vector(0, 1, 0);
            }
            away.normalize().multiply(1.7).setY(0.55);
            other.setVelocity(away);
            pushed++;
        }
        arena.world().spawnParticle(org.bukkit.Particle.CLOUD, center.clone().add(0, 1, 0),
                40, 1.4, 0.6, 1.4, 0.05);
        playSound(player, Sound.ITEM_TRIDENT_RIPTIDE_1, 1.0f);
        send(player, "bsumo.power.wind.count", "count", pushed);
        return true;
    }

    private void consume(Player player, ItemStack item) {
        int amount = item.getAmount();
        if (amount <= 1) {
            player.getInventory().removeItem(item);
        } else {
            item.setAmount(amount - 1);
        }
    }

    /** Explosion du trident : souffle les joueurs et detruit la laine. */
    public void explode(Projectile projectile) {
        if (projectile == null || state != State.PLAYING) {
            return;
        }
        Location center = projectile.getLocation().clone();
        World world = center.getWorld();
        if (world != null) {
            world.spawnParticle(org.bukkit.Particle.EXPLOSION_EMITTER, center, 1);
            world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2.5f, 1.0f);
        }
        for (BlockSumoPlayer bp : players.values()) {
            if (!bp.alive()) {
                continue;
            }
            Player other = Bukkit.getPlayer(bp.uuid());
            if (other == null || !other.getWorld().equals(center.getWorld())) {
                continue;
            }
            double distance = other.getLocation().distanceSquared(center);
            if (distance > 4.5 * 4.5) {
                continue;
            }
            Vector away = other.getLocation().toVector().subtract(center.toVector());
            if (away.lengthSquared() < 0.01) {
                away = new Vector(0, 1, 0);
            }
            double strength = 1.35 * (1.0 - Math.min(1.0, Math.sqrt(distance) / 4.5)) + 0.45;
            away.normalize().multiply(strength).setY(0.65);
            other.setVelocity(away);
        }
        destroyWool(center, 3.2);
        projectile.remove();
    }

    /** Recul d'une boule de neige. */
    public void snowballHit(Projectile projectile, Player victim) {
        if (projectile == null || victim == null) {
            return;
        }
        Vector direction = projectile.getVelocity().clone();
        if (direction.lengthSquared() < 0.01) {
            direction = victim.getLocation().getDirection().clone();
        }
        direction.normalize().multiply(1.8).setY(0.6);
        victim.setVelocity(direction);
        playSound(victim, Sound.ENTITY_PLAYER_HURT, 0.7f);
        victim.getWorld().spawnParticle(org.bukkit.Particle.CRIT, victim.getLocation().add(0, 1, 0),
                12, 0.3, 0.4, 0.3, 0.1);
        projectile.remove();
    }

    private void playSound(Player player, Sound sound, float volume) {
        if (player != null) {
            player.playSound(player.getLocation(), sound, volume, 1.0f);
        }
    }

    // ------------------------------------------------------------------
    // Acces
    // ------------------------------------------------------------------

    public State state() {
        return state;
    }

    public boolean alive(UUID uuid) {
        BlockSumoPlayer bp = players.get(uuid);
        return bp != null && bp.alive();
    }

    public BlockSumoPlayer player(UUID uuid) {
        return players.get(uuid);
    }

    public Collection<BlockSumoPlayer> players() {
        return new ArrayList<>(players.values());
    }

    public int size() {
        return players.size();
    }

    public BlockSumoArena arena() {
        return arena;
    }

    public int aliveCountPublic() {
        return aliveCount();
    }
}
