package fr.chiasse.bedwars.bomberman;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * File d'attente Bomberman : 2 a 8 joueurs, lancement lorsque la file est
 * pleine ou apres le compte a rebours.
 */
public final class BombermanQueue {

    private final BombermanModule module;
    private final Set<UUID> queue = new LinkedHashSet<>();
    private long countdownEnd;
    private boolean starting;

    public BombermanQueue(BombermanModule module) {
        this.module = module;
    }

    public boolean join(Player player) {
        if (player == null || !module.available()) {
            return false;
        }
        if (module.sessions().byPlayer(player.getUniqueId()) != null) {
            player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                    "&cTu es deja dans une partie Bomberman."));
            return false;
        }
        if (queue.contains(player.getUniqueId())) {
            player.sendMessage(fr.chiasse.bedwars.util.Text.c("&7Tu es deja dans la file."));
            return false;
        }
        queue.add(player.getUniqueId());
        if (queue.size() == 1) {
            countdownEnd = System.currentTimeMillis()
                    + module.config().countdownSeconds() * 1000L;
        }
        player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                "&cBomberman &8» &fFile rejointe. &7" + queue.size() + "/"
                        + module.config().maxPlayers() + " joueurs."));
        player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                "&7La partie demarre a " + module.config().minPlayers()
                        + " joueurs, ou quand la file est pleine."));
        player.showTitle(net.kyori.adventure.title.Title.title(
                fr.chiasse.bedwars.util.Text.c("&c&lBOMBERMAN"),
                fr.chiasse.bedwars.util.Text.c("&fFile &7" + queue.size() + "&8/&7"
                        + module.config().maxPlayers())));
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.4f);
        if (queue.size() >= module.config().maxPlayers()) {
            startGame();
        }
        return true;
    }

    public void leave(UUID uuid, boolean message) {
        if (uuid == null || !queue.remove(uuid)) {
            return;
        }
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && message) {
            player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                    "&cBomberman &8» &7File quittee."));
        }
        if (queue.isEmpty()) {
            countdownEnd = 0;
        }
    }

    public void tick() {
        if (queue.isEmpty()) {
            return;
        }
        queue.removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
        if (queue.isEmpty()) {
            countdownEnd = 0;
            return;
        }
        BombermanSession active = module.sessions().active();
        if (active != null && active.state() != BombermanSession.State.STOPPED) {
            for (UUID uuid : queue) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) {
                    player.sendActionBar(fr.chiasse.bedwars.util.Text.c(
                            "&cBomberman &8» &7Une partie est en cours. File : &f"
                                    + queue.size() + "/" + module.config().maxPlayers()));
                }
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (queue.size() >= module.config().maxPlayers()) {
            startGame();
            return;
        }
        if (countdownEnd == 0) {
            countdownEnd = now + module.config().countdownSeconds() * 1000L;
        }
        long remaining = Math.max(0, (countdownEnd - now + 999) / 1000);
        for (UUID uuid : queue) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.sendActionBar(fr.chiasse.bedwars.util.Text.c(
                        "&cBomberman &8» &f" + queue.size() + "/" + module.config().maxPlayers()
                                + " joueurs &8- &7Depart dans &e" + remaining + "s"));
            }
        }
        if (now >= countdownEnd) {
            if (queue.size() >= module.config().minPlayers()) {
                startGame();
            } else {
                countdownEnd = now + 5000L;
            }
        }
    }

    public boolean startNow() {
        if (queue.size() < module.config().minPlayers()) {
            return false;
        }
        startGame();
        return true;
    }

    private void startGame() {
        if (starting) {
            return;
        }
        starting = true;
        try {
            List<UUID> selected = new ArrayList<>();
            int max = module.config().maxPlayers();
            for (UUID uuid : queue) {
                if (selected.size() >= max) {
                    break;
                }
                if (Bukkit.getPlayer(uuid) != null) {
                    selected.add(uuid);
                }
            }
            if (selected.size() < module.config().minPlayers()) {
                countdownEnd = System.currentTimeMillis() + 5000L;
                return;
            }
            for (UUID uuid : selected) {
                queue.remove(uuid);
            }
            BombermanSession session = module.sessions().start(selected);
            if (session == null) {
                for (UUID uuid : selected) {
                    queue.add(uuid);
                }
                countdownEnd = System.currentTimeMillis() + 5000L;
                for (UUID uuid : selected) {
                    Player player = Bukkit.getPlayer(uuid);
                    if (player != null) {
                        player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                                "&cBomberman &8» &7Impossible de lancer la partie, nouvelle tentative."));
                    }
                }
                return;
            }
            countdownEnd = 0;
            for (UUID uuid : queue) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) {
                    player.sendMessage(fr.chiasse.bedwars.util.Text.c(
                            "&cBomberman &8» &7La partie a demarre, tu restes dans la file."));
                }
            }
        } finally {
            starting = false;
        }
    }

    public boolean inQueue(UUID uuid) {
        return queue.contains(uuid);
    }

    public int total() {
        return queue.size();
    }

    public void shutdown() {
        queue.clear();
        countdownEnd = 0;
    }
}
