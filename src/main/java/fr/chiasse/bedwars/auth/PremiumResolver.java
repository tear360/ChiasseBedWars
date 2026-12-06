package fr.chiasse.bedwars.auth;

import fr.chiasse.bedwars.ChiasseBedWars;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reconnaissance des comptes premium pour la connexion automatique.
 *
 * <ul>
 *   <li>{@code uuid} : UUID v4, fiable uniquement si le serveur voit l'UUID
 *       premium (online-mode ou proxy en ip_forward).</li>
 *   <li>{@code mojang} : le pseudo existe chez Mojang. Fonctionne en mode
 *       crack, mais un pseudo peut etre usurpe : a activer en connaissance
 *       de cause.</li>
 *   <li>{@code off} : jamais de connexion automatique.</li>
 * </ul>
 */
public final class PremiumResolver {

    private static final long PREMIUM_TTL_MS = 30 * 60 * 1000L;
    private static final long UNKNOWN_TTL_MS = 5 * 60 * 1000L;

    private final ChiasseBedWars plugin;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();
    private final Map<String, Cache> cache = new ConcurrentHashMap<>();
    private final AtomicBoolean warned = new AtomicBoolean();

    private record Cache(boolean premium, long at) {
    }

    public PremiumResolver(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public boolean isPremium(String name, UUID uuid, String mode) {
        String strategy = mode == null ? "mojang" : mode.toLowerCase(Locale.ROOT);
        return switch (strategy) {
            case "uuid" -> uuid != null && uuid.version() == 4;
            case "off", "none", "false", "jamais" -> false;
            default -> lookup(name);
        };
    }

    private boolean lookup(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String key = name.toLowerCase(Locale.ROOT);
        Cache cached = cache.get(key);
        if (cached != null) {
            long ttl = cached.premium ? PREMIUM_TTL_MS : UNKNOWN_TTL_MS;
            if (System.currentTimeMillis() - cached.at < ttl) {
                return cached.premium;
            }
        }
        boolean premium = false;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(
                            "https://api.mojang.com/users/profiles/minecraft/"
                                    + URLEncoder.encode(name, StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(2))
                    .header("User-Agent", "ChiasseBedWars")
                    .GET()
                    .build();
            HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());
            premium = response.statusCode() == 200;
            if (!premium && response.statusCode() != 204 && response.statusCode() != 404
                    && warned.compareAndSet(false, true)) {
                plugin.getLogger().warning("Auth: Mojang a repondu " + response.statusCode()
                        + " ; les connexions automatiques premium sont ignorees.");
            }
        } catch (Throwable throwable) {
            if (warned.compareAndSet(false, true)) {
                plugin.getLogger().warning("Auth: verification premium impossible ("
                        + throwable.getMessage() + ") ; detection desactivee pour l'instant.");
            }
        }
        cache.put(key, new Cache(premium, System.currentTimeMillis()));
        return premium;
    }

    public void clear() {
        cache.clear();
    }
}
