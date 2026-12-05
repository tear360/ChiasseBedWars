package fr.chiasse.bedwars.training;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestion des duels d'entraînement (jamais classés).
 */
public final class DuelManager {

    private static final long REQUEST_TTL = 60_000L;
    private static final long COUNTDOWN_MS = 3_000L;
    private static final long DUEL_TTL = 300_000L;

    private final ChiasseBedWars plugin;
    private final TrainingServiceImpl service;
    private final Map<UUID, Request> requests = new ConcurrentHashMap<>();
    private final Map<UUID, Duel> active = new ConcurrentHashMap<>();

    public DuelManager(ChiasseBedWars plugin, TrainingServiceImpl service) {
        this.plugin = plugin;
        this.service = service;
    }

    private record Request(UUID challenger, DuelKit kit, long expiresAt) {
    }

    private static final class Duel {
        private final UUID first;
        private final UUID second;
        private final long startedAt;

        private Duel(UUID first, UUID second) {
            this.first = first;
            this.second = second;
            this.startedAt = System.currentTimeMillis();
        }
    }

    public void request(Player challenger, Player target) {
        request(challenger, target, DuelKit.SWORD);
    }

    public void request(Player challenger, Player target, DuelKit kit) {
        if (challenger == null || target == null || challenger.equals(target)) {
            return;
        }
        if (inDuel(challenger.getUniqueId()) || inDuel(target.getUniqueId())) {
            plugin.messages().send(challenger, "training.duel-busy");
            return;
        }
        requests.put(target.getUniqueId(), new Request(challenger.getUniqueId(),
                kit == null ? DuelKit.SWORD : kit, System.currentTimeMillis() + REQUEST_TTL));
        plugin.messages().send(challenger, "training.duel-sent", "player", target.getName());
        plugin.messages().send(target, "training.duel-received", "player", challenger.getName());
        target.playSound(target.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.6f);
        target.sendMessage(Text.c("&a/train &7» &f/train accept &7pour accepter le duel."));
    }

    public boolean accept(Player target) {
        Request request = requests.remove(target.getUniqueId());
        if (request == null || request.expiresAt < System.currentTimeMillis()) {
            plugin.messages().send(target, "training.duel-none");
            return false;
        }
        Player challenger = Bukkit.getPlayer(request.challenger);
        if (challenger == null || !challenger.isOnline()) {
            plugin.messages().send(target, "training.duel-offline");
            return false;
        }
        if (inDuel(target.getUniqueId()) || inDuel(challenger.getUniqueId())) {
            plugin.messages().send(target, "training.duel-busy");
            return false;
        }
        Duel duel = new Duel(challenger.getUniqueId(), target.getUniqueId());
        active.put(challenger.getUniqueId(), duel);
        active.put(target.getUniqueId(), duel);
        service.startDuel(challenger, target, request.kit);
        return true;
    }

    public void deny(Player target) {
        Request request = requests.remove(target.getUniqueId());
        if (request == null) {
            plugin.messages().send(target, "training.duel-none");
            return;
        }
        Player challenger = Bukkit.getPlayer(request.challenger);
        if (challenger != null) {
            plugin.messages().send(challenger, "training.duel-denied", "player", target.getName());
        }
        plugin.messages().send(target, "training.duel-denied-self");
    }

    public boolean inDuel(UUID player) {
        return player != null && active.containsKey(player);
    }

    public UUID opponent(UUID player) {
        Duel duel = player == null ? null : active.get(player);
        if (duel == null) {
            return null;
        }
        return duel.first.equals(player) ? duel.second : duel.first;
    }

    /** Vrai si les dégâts entre ces deux joueurs sont autorisés (duel en cours). */
    public boolean canDamage(Player attacker, Player victim) {
        if (attacker == null || victim == null) {
            return false;
        }
        Duel duel = active.get(attacker.getUniqueId());
        if (duel == null || !duel.equals(active.get(victim.getUniqueId()))) {
            return false;
        }
        if (System.currentTimeMillis() - duel.startedAt < COUNTDOWN_MS) {
            return false;
        }
        if (System.currentTimeMillis() - duel.startedAt > DUEL_TTL) {
            end(attacker.getUniqueId());
            return false;
        }
        return true;
    }

    public void handleDeath(Player victim) {
        UUID victimId = victim.getUniqueId();
        Duel duel = active.get(victimId);
        if (duel == null) {
            return;
        }
        UUID winnerId = duel.first.equals(victimId) ? duel.second : duel.first;
        active.remove(duel.first);
        active.remove(duel.second);
        service.endDuel(winnerId, victimId);
    }

    /** Termine un duel (deconnexion, sortie, etc.). */
    public void end(UUID player) {
        Duel duel = player == null ? null : active.remove(player);
        if (duel == null) {
            return;
        }
        active.remove(duel.first);
        active.remove(duel.second);
        UUID other = duel.first.equals(player) ? duel.second : duel.first;
        Player otherPlayer = Bukkit.getPlayer(other);
        if (otherPlayer != null) {
            plugin.messages().send(otherPlayer, "training.duel-cancelled");
            service.leave(other);
        }
    }

    public void stop() {
        for (UUID id : new java.util.ArrayList<>(active.keySet())) {
            end(id);
        }
        active.clear();
        requests.clear();
    }

    public int activeCount() {
        return active.size() / 2;
    }
}
