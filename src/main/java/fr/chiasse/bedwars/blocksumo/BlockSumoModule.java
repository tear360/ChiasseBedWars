package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module BlockSumo : arene dans le ciel, file, parties, menu et commande.
 */
public final class BlockSumoModule implements Module {

    private final ChiasseBedWars plugin;
    private BlockSumoConfig config;
    private BlockSumoArena arena;
    private BlockSumoSessions sessions;
    private BlockSumoQueue queues;
    private BlockSumoListener listener;
    private BlockSumoGameMode gameMode;
    private BukkitTask queueTask;

    public BlockSumoModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "blocksumo";
    }

    @Override
    public void start() {
        config = new BlockSumoConfig(plugin);
        config.load();
        if (!config.enabled()) {
            plugin.getLogger().info("BlockSumo desactive dans blocksumo.yml.");
            return;
        }
        registerMessages();
        arena = new BlockSumoArena(plugin, config);
        if (!arena.build()) {
            throw new IllegalStateException("Impossible de construire le monde BlockSumo");
        }
        sessions = new BlockSumoSessions(plugin, this, arena, config);
        queues = new BlockSumoQueue(this);
        listener = new BlockSumoListener(this);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        queueTask = plugin.tasks().timerSeconds(1, 1, queues::tick);
        gameMode = new BlockSumoGameMode(this);
        plugin.gamemodes().register(gameMode);
        plugin.getLogger().info("BlockSumo actif : arene " + config.worldName()
                + ", " + config.lives() + " vies, laine " + config.woolLifetimeSeconds() + "s.");
    }

    @Override
    public void stop() {
        if (queueTask != null) {
            queueTask.cancel();
            queueTask = null;
        }
        if (queues != null) {
            queues.shutdown();
        }
        if (sessions != null) {
            sessions.shutdown();
        }
        if (gameMode != null) {
            plugin.gamemodes().unregister(gameMode.id());
        }
    }

    private void registerMessages() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("bsumo.disabled", "&dBlockSumo &8» &cCe mode est desactive.");
        values.put("bsumo.full", "&cLa partie est pleine.");
        values.put("bsumo.not-playing", "&cTu n'es pas dans une partie BlockSumo.");
        values.put("bsumo.start.title", "&d&lBLOCKSUMO");
        values.put("bsumo.start.subtitle", "&f{seconds}s avant le depart &8- &c{lives} vies");
        values.put("bsumo.start.message", "&7Pose de la laine pour rejoindre les autres iles, "
                + "elle s'effrite en quelques secondes. &c{lives} vies&7.");
        values.put("bsumo.countdown", "&eDepart dans &c{seconds}s &8- &c{lives} vies");
        values.put("bsumo.go.title", "&a&lGO !");
        values.put("bsumo.go.subtitle", "&7Pousse les autres dans le vide.");
        values.put("bsumo.life.lost.message", "&cVie perdue ! &7Il te reste &c{lives}&7/&c{max}&7 vie(s).");
        values.put("bsumo.life.lost.title", "&c&lVIE PERDUE");
        values.put("bsumo.life.lost.subtitle", "&7Il te reste &c{lives} &7vie(s)");
        values.put("bsumo.lives.actionbar", "&c{lives}&7/&c{max} vies &8| &7{players} joueur(s)");
        values.put("bsumo.eliminated.title", "&c&lELIMINE");
        values.put("bsumo.eliminated.subtitle", "&7Tu passes en spectateur.");
        values.put("bsumo.player.eliminated", "&dBlockSumo &8» &f{player} &7n'a plus de vie.");
        values.put("bsumo.win.title", "&d&lVICTOIRE");
        values.put("bsumo.win.subtitle", "&7Dernier survivant : &f{player}");
        values.put("bsumo.win.message", "&dBlockSumo &8» &6{player} &fremporte la partie avec "
                + "&c{lives} &fvie(s) !");
        values.put("bsumo.draw.message", "&dBlockSumo &8» &eMatch nul.");
        values.put("bsumo.draw.title", "&e&lMATCH NUL");
        values.put("bsumo.separator.header", "&8&m---------------- &d&lBLOCKSUMO &8&m----------------");
        values.put("bsumo.separator.footer", "&8&m--------------------------------------------");
        values.put("bsumo.stop", "&dBlockSumo &8» &7Partie terminee &8(&f{reason}&8).");
        values.put("bsumo.reason.finished", "termine");
        values.put("bsumo.reason.not-enough-players", "pas assez de joueurs");
        values.put("bsumo.reason.disconnect", "deconnexion");
        values.put("bsumo.reason.abandon", "abandon");
        values.put("bsumo.reason.void", "chute dans le vide");
        values.put("bsumo.reason.death", "mort");
        values.put("bsumo.reason.stopped", "arret du serveur");
        values.put("bsumo.wool.name", "&f&lLaine de BlockSumo");
        values.put("bsumo.wool.lore1", "&7Disparait toute seule au bout de &f{seconds}s&7.");
        values.put("bsumo.wool.lore2", "&8Pose tes ponts, puis avance vite.");
        values.put("bsumo.wool.placed", "&7Cette laine disparait dans &f{seconds}s&7.");
        values.put("bsumo.shears.name", "&f&lCisailles");
        values.put("bsumo.shears.lore1", "&7Casse la laine instantanement,");
        values.put("bsumo.shears.lore2", "&7la tienne comme celle des autres.");
        values.put("bsumo.power.usage", "&eClic droit pour utiliser.");
        values.put("bsumo.power.trident.name", "&b&lTrident explosif");
        values.put("bsumo.power.trident.desc", "&7Lance un trident qui explose a l'impact.");
        values.put("bsumo.power.egg.name", "&e&lOeuf d'echange");
        values.put("bsumo.power.egg.desc", "&7Echange ta position avec un autre joueur.");
        values.put("bsumo.power.snowball.name", "&f&lBoule de neige");
        values.put("bsumo.power.snowball.desc", "&7Projette un joueur tres loin.");
        values.put("bsumo.power.wind.name", "&a&lCharge de vent");
        values.put("bsumo.power.wind.desc", "&7Repousse tous les joueurs proches.");
        values.put("bsumo.power.swapped", "&dEchange &8» &fTu as change de place avec &d{player}&f !");
        values.put("bsumo.power.no-target", "&7Aucun autre joueur a echanger.");
        values.put("bsumo.power.wind.count", "&aCharge de vent &8» &f{count} joueur(s) repousses.");
        values.put("bsumo.bounds.height", "&cLimite de hauteur : retour sur ton ile.");
        values.put("bsumo.bounds.zone", "&cLimite de l'arene : retour sur ton ile.");
        values.put("bsumo.queue.already", "&7Tu es deja dans la file BlockSumo.");
        values.put("bsumo.queue.already-game", "&cTu es deja dans une partie BlockSumo.");
        values.put("bsumo.queue.joined", "&dBlockSumo &8» &fFile rejointe. &7{count}/{max} joueurs.");
        values.put("bsumo.queue.hint", "&7La partie demarre a &f{minimum} &7joueurs.");
        values.put("bsumo.queue.countdown", "&eDepart dans &c{seconds}s &8- &7{count}/{max}");
        values.put("bsumo.queue.title", "&d&lBLOCKSUMO");
        values.put("bsumo.queue.subtitle", "&fFile &d{count}&8/&7{max} joueurs");
        values.put("bsumo.queue.left", "&dBlockSumo &8» &7File quittee.");
        values.put("bsumo.queue.running", "&dBlockSumo &8» &7Une partie est en cours, tu restes dans la file.");
        values.put("bsumo.queue.retry", "&cLa partie n'a pas pu demarrer, tu restes dans la file.");
        values.put("bsumo.queue.not-enough", "&cFile insuffisante : {current}/{minimum}.");
        values.put("bsumo.cmd.disabled", "&cBlockSumo est desactive.");
        values.put("bsumo.cmd.only-player", "&cCommande reservee aux joueurs.");
        values.put("bsumo.cmd.no-perm", "&cTu n'as pas la permission.");
        values.put("bsumo.cmd.started", "&aPartie BlockSumo lancee.");
        values.put("bsumo.cmd.status", "&d&lBlockSumo &7- file : &f{queue}&7, en jeu : &f{playing}");
        values.put("bsumo.cmd.help", "&dBlockSumo &8: &f/bsumo join&7, &f/bsumo leave&7, "
                + "&f/bsumo menu&7, &f/bsumo start&7, &f/bsumo status");
        plugin.messages().registerDefaults(values);
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    private void send(Player player, String key, Object... placeholders) {
        if (player == null) {
            return;
        }
        player.sendMessage(fr.chiasse.bedwars.util.Text.c(plugin.messages().get(
                plugin.messages().languageOf(player), key, placeholders)));
    }

    public void join(Player player) {
        if (!available()) {
            send(player, "bsumo.cmd.disabled");
            return;
        }
        queues.join(player);
    }

    public void leave(Player player) {
        if (player == null) {
            return;
        }
        if (queues != null) {
            queues.leave(player.getUniqueId(), true);
        }
        if (sessions != null) {
            BlockSumoSession session = sessions.byPlayer(player.getUniqueId());
            if (session != null) {
                session.removePlayer(player.getUniqueId(), false);
            }
        }
    }

    public void openMenu(Player player) {
        new BlockSumoMenu(this).open(player);
    }

    public boolean forceStart(Player player) {
        if (sessions == null) {
            return false;
        }
        boolean started = sessions.forceStart();
        if (!started && player != null) {
            send(player, "bsumo.queue.not-enough", "current", waiting(),
                    "minimum", config.minPlayers());
        }
        return started;
    }

    public boolean available() {
        return config != null && config.enabled();
    }

    public boolean inQueue(Player player) {
        return player != null && queues != null && queues.inQueue(player.getUniqueId());
    }

    public boolean inGame(Player player) {
        return player != null && sessions != null && sessions.byPlayer(player.getUniqueId()) != null;
    }

    public int playing() {
        return sessions == null ? 0 : sessions.playing();
    }

    public int waiting() {
        return sessions == null ? 0 : sessions.waitingCount();
    }

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public BlockSumoConfig config() {
        return config;
    }

    public BlockSumoArena arena() {
        return arena;
    }

    public BlockSumoSessions sessions() {
        return sessions;
    }

    public BlockSumoQueue queues() {
        return queues;
    }
}
