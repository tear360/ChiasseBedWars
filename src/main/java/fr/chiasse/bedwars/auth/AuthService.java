package fr.chiasse.bedwars.auth;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Mode crack : /register puis /login, gel du joueur tant qu'il n'est pas
 * authentifie, et connexion automatique des comptes premium.
 */
public final class AuthService {

    private final ChiasseBedWars plugin;
    private final AuthStore store;
    private final PremiumResolver premiums;

    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();
    private final Set<UUID> authenticated = ConcurrentHashMap.newKeySet();
    private final Set<UUID> premiumSessions = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Attempt> attempts = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> timeouts = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastNotice = new ConcurrentHashMap<>();

    private record Attempt(int count, long last) {
    }

    public AuthService(ChiasseBedWars plugin, AuthStore store, PremiumResolver premiums) {
        this.plugin = plugin;
        this.store = store;
        this.premiums = premiums;
    }

    // ------------------------------------------------------------------
    // Configuration
    // ------------------------------------------------------------------

    public boolean enabled() {
        return plugin.config().bool("auth.enabled", false);
    }

    public boolean autoLogin() {
        return plugin.config().bool("auth.premium-auto-login", true);
    }

    public String detection() {
        return plugin.config().string("auth.premium-detection", "mojang");
    }

    private int minLength() {
        return Math.max(4, plugin.config().integer("auth.min-password-length", 6));
    }

    private int maxLength() {
        return Math.max(minLength(), plugin.config().integer("auth.max-password-length", 64));
    }

    private int timeoutSeconds() {
        return Math.max(0, plugin.config().integer("auth.login-timeout-seconds", 60));
    }

    private int maxAttempts() {
        return Math.max(0, plugin.config().integer("auth.max-attempts", 5));
    }

    private long cooldownMillis() {
        return Math.max(0, plugin.config().integer("auth.attempt-cooldown-seconds", 2)) * 1000L;
    }

    public AuthStore store() {
        return store;
    }

    // ------------------------------------------------------------------
    // Etat des joueurs
    // ------------------------------------------------------------------

    public boolean isPending(UUID id) {
        return id != null && pending.contains(id);
    }

    public boolean isAuthenticated(UUID id) {
        return id != null && authenticated.contains(id);
    }

    /** Appele depuis AsyncPlayerPreLoginEvent (thread asynchrone). */
    public void preparePremium(String name, UUID id) {
        if (id == null || !enabled() || !autoLogin()) {
            return;
        }
        if (!"off".equalsIgnoreCase(detection()) && premiums.isPremium(name, id, detection())) {
            premiumSessions.add(id);
            if (plugin.config().debug()) {
                plugin.getLogger().info("Auth: " + name + " reconnu premium, connexion automatique.");
            }
        }
    }

    /** Appele a la connexion : authentifie les premiums ou lance le gel. */
    public void join(Player player) {
        if (player == null) {
            return;
        }
        UUID id = player.getUniqueId();
        if (!enabled()) {
            authenticated.add(id);
            return;
        }
        if (premiumSessions.remove(id)) {
            authenticated.add(id);
            plugin.messages().send(player, "auth.premium-auto");
            return;
        }
        if (authenticated.contains(id)) {
            return;
        }
        begin(player);
    }

    private void begin(Player player) {
        UUID id = player.getUniqueId();
        pending.add(id);
        attempts.remove(id);
        try {
            player.setInvulnerable(true);
            if (plugin.config().bool("auth.blind", true)) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS,
                        Integer.MAX_VALUE, 0, false, false, false));
            }
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.FINE, "Auth: effets de gel indisponibles", throwable);
        }
        plugin.messages().sendList(player, "auth.required");
        if (plugin.config().bool("auth.title", true)) {
            try {
                player.showTitle(net.kyori.adventure.title.Title.title(
                        Text.c(plugin.messages().get("auth.title")),
                        Text.c(plugin.messages().get("auth.subtitle"))));
            } catch (Throwable ignored) {
                // titre non bloquant
            }
        }
        int seconds = timeoutSeconds();
        if (seconds <= 0) {
            return;
        }
        BukkitTask task = plugin.tasks().laterSeconds(seconds, () -> {
            timeouts.remove(id);
            if (pending.contains(id) && player.isOnline()) {
                player.kick(Text.c(plugin.messages().get("auth.timeout")));
            }
        });
        if (task != null) {
            timeouts.put(id, task);
        }
    }

    private void authenticate(Player player, String messageKey) {
        UUID id = player.getUniqueId();
        pending.remove(id);
        authenticated.add(id);
        attempts.remove(id);
        lastNotice.remove(id);
        BukkitTask task = timeouts.remove(id);
        if (task != null) {
            task.cancel();
        }
        try {
            player.setInvulnerable(false);
            player.removePotionEffect(PotionEffectType.BLINDNESS);
        } catch (Throwable ignored) {
            // deja deconnecte
        }
        plugin.messages().send(player, messageKey);
    }

    /** Message court et limite pour expliquer pourquoi une action est bloquee. */
    public void notifyBlocked(Player player) {
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long previous = lastNotice.get(id);
        if (previous != null && now - previous < 1500L) {
            return;
        }
        lastNotice.put(id, now);
        plugin.messages().send(player, "auth.login-required");
    }

    // ------------------------------------------------------------------
    // Commandes
    // ------------------------------------------------------------------

    public void register(Player player, String password, String confirmation) {
        if (!enabled()) {
            plugin.messages().send(player, "auth.disabled");
            return;
        }
        if (isAuthenticated(player.getUniqueId())) {
            plugin.messages().send(player, "auth.already-authenticated");
            return;
        }
        if (store.registered(player.getName())) {
            plugin.messages().send(player, "auth.already-registered");
            return;
        }
        if (password == null || confirmation == null) {
            plugin.messages().send(player, "auth.register.usage");
            return;
        }
        if (password.length() < minLength()) {
            plugin.messages().send(player, "auth.password-short", "min", minLength());
            return;
        }
        if (password.length() > maxLength()) {
            plugin.messages().send(player, "auth.password-long", "max", maxLength());
            return;
        }
        if (!password.equals(confirmation)) {
            plugin.messages().send(player, "auth.password-mismatch");
            return;
        }
        String name = player.getName();
        UUID id = player.getUniqueId();
        int iterations = Math.max(10_000, plugin.config().integer("auth.iterations",
                PasswordHasher.DEFAULT_ITERATIONS));
        plugin.tasks().async(() -> {
            PasswordHasher.Hashed hashed;
            try {
                hashed = PasswordHasher.hash(password, iterations);
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.SEVERE, "Auth: hachage impossible pour " + name, throwable);
                plugin.tasks().run(() -> {
                    if (player.isOnline()) {
                        plugin.messages().send(player, "general.error");
                    }
                });
                return;
            }
            plugin.tasks().run(() -> {
                if (!player.isOnline()) {
                    return;
                }
                AuthAccount account = new AuthAccount();
                account.name = name;
                account.uuid = id.toString();
                account.salt = hashed.salt();
                account.hash = hashed.hash();
                account.iterations = hashed.iterations();
                account.registeredAt = System.currentTimeMillis();
                account.lastLogin = account.registeredAt;
                store.put(account);
                plugin.getLogger().info("Auth: compte cree pour " + name + ".");
                authenticate(player, "auth.registered");
            });
        });
    }

    public void login(Player player, String password) {
        if (!enabled()) {
            plugin.messages().send(player, "auth.disabled");
            return;
        }
        if (isAuthenticated(player.getUniqueId())) {
            plugin.messages().send(player, "auth.already-authenticated");
            return;
        }
        AuthAccount account = store.get(player.getName());
        if (account == null || !account.hasPassword()) {
            plugin.messages().send(player, "auth.not-registered");
            return;
        }
        if (password == null || password.isBlank()) {
            plugin.messages().send(player, "auth.login.usage");
            return;
        }
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Attempt previous = attempts.get(id);
        if (previous != null && cooldownMillis() > 0 && now - previous.last() < cooldownMillis()) {
            long left = Math.max(1, (cooldownMillis() - (now - previous.last()) + 999) / 1000);
            plugin.messages().send(player, "auth.cooldown", "seconds", left);
            return;
        }
        plugin.tasks().async(() -> {
            boolean valid = PasswordHasher.verify(password, account.salt, account.hash, account.iterations);
            plugin.tasks().run(() -> {
                if (!player.isOnline()) {
                    return;
                }
                if (valid) {
                    account.uuid = id.toString();
                    store.touch(account);
                    authenticate(player, "auth.logged-in");
                    return;
                }
                int count = attempts.merge(id, new Attempt(1, System.currentTimeMillis()),
                        (oldAttempt, added) -> new Attempt(oldAttempt.count() + added.count(),
                                System.currentTimeMillis())).count();
                int max = maxAttempts();
                if (max > 0 && count >= max) {
                    attempts.remove(id);
                    pending.remove(id);
                    BukkitTask task = timeouts.remove(id);
                    if (task != null) {
                        task.cancel();
                    }
                    player.kick(Text.c(plugin.messages().get("auth.too-many-attempts")));
                    return;
                }
                plugin.messages().send(player, "auth.wrong-password",
                        "attempts", max > 0 ? Math.max(0, max - count) : "∞");
            });
        });
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    public void quit(Player player) {
        if (player == null) {
            return;
        }
        UUID id = player.getUniqueId();
        pending.remove(id);
        authenticated.remove(id);
        premiumSessions.remove(id);
        attempts.remove(id);
        lastNotice.remove(id);
        BukkitTask task = timeouts.remove(id);
        if (task != null) {
            task.cancel();
        }
    }

    public void shutdown() {
        timeouts.values().forEach(BukkitTask::cancel);
        timeouts.clear();
        pending.clear();
        authenticated.clear();
        premiumSessions.clear();
        attempts.clear();
        lastNotice.clear();
        premiums.clear();
        store.shutdown();
    }
}
