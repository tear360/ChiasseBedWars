package fr.chiasse.bedwars.sheepwars;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import fr.chiasse.bedwars.core.Module;
import fr.chiasse.bedwars.gamemode.GameMode;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.game.SwSessions;
import fr.chiasse.bedwars.sheepwars.map.SwArenaStore;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import fr.chiasse.bedwars.sheepwars.map.SwMapValidator;
import fr.chiasse.bedwars.sheepwars.queue.SwQueues;
import fr.chiasse.bedwars.sheepwars.replay.SwReplays;
import fr.chiasse.bedwars.sheepwars.sheep.SheepProjectiles;
import fr.chiasse.bedwars.sheepwars.sheep.SheepRegistry;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module SheepWars : deuxieme mode de jeu de la plateforme.
 *
 * Il partage le lobby, les profils, les menus, les permissions et les
 * traductions du Core, mais possede ses parties, ses maps, ses files, ses
 * statistiques et ses interfaces.
 */
public final class SheepWarsModule implements Module {

    private final ChiasseBedWars plugin;
    private SheepWarsConfig config;
    private SheepRegistry registry;
    private SwArenaStore arenas;
    private SheepProjectiles projectiles;
    private SwReplays replays;
    private SwSessions sessions;
    private SwQueues queues;
    private SwMapValidator validator;
    private SwMapGenerator generator;
    private ResourcePackService resourcePack;
    private SwContext context;
    private GameMode gameMode;
    private SheepWarsListener listener;
    private int projectileTask = -1;
    private int queueTask = -1;

    public SheepWarsModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "sheepwars";
    }

    @Override
    public void start() {
        config = new SheepWarsConfig(plugin);
        config.load();
        registerMessages();
        registry = new SheepRegistry(plugin);
        registry.load();
        arenas = new SwArenaStore(plugin, WorldService.of(plugin));
        arenas.cleanupOrphans();
        arenas.start();
        projectiles = new SheepProjectiles(plugin);
        replays = new SwReplays(plugin, registry);
        replays.start();
        validator = new SwMapValidator(plugin);
        generator = new SwMapGenerator(plugin, WorldService.of(plugin));
        context = new SwContext(plugin, config, registry, arenas, projectiles, replays,
                generator, validator);
        sessions = new SwSessions(context);
        context.sessions = sessions;
        queues = new SwQueues(context);
        context.queues = queues;
        resourcePack = new ResourcePackService(plugin, config);

        listener = new SheepWarsListener(this);
        Bukkit.getPluginManager().registerEvents(listener, plugin);

        projectileTask = plugin.tasks().timer(1, 1, projectiles::tickAll).getTaskId();
        queueTask = plugin.tasks().timerSeconds(1, 1, queues::tick).getTaskId();

        gameMode = new SheepWarsGameMode(this);
        plugin.gamemodes().register(gameMode);
        plugin.getLogger().info("SheepWars actif: " + registry.size() + " moutons, "
                + arenas.templates().size() + " maps, formats " + queues.formats());
    }

    private void registerMessages() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("sw.join", "&bSheepWars &8» &fTu rejoins &b{map}&f.");
        values.put("sw.start", "&bSheepWars &8» &fLa partie commence ! Lance tes moutons.");
        values.put("sw.countdown", "&bSheepWars &8» &fDemarrage dans &b{seconds}s&f.");
        values.put("sw.countdown-tick", "&bSheepWars &8» &f{seconds}...");
        values.put("sw.win", "&bSheepWars &8» &fVictoire de l'equipe {team}&f !");
        values.put("sw.draw", "&bSheepWars &8» &7Match nul.");
        values.put("sw.time-up", "&bSheepWars &8» &eTemps ecoule, classement aux survivants.");
        values.put("sw.eliminated", "&cElimine &8(&7{reason}&8). &7Tu passes en spectateur.");
        values.put("sw.team-out", "&bSheepWars &8» &fL'equipe {team} &fest eliminee.");
        values.put("sw.kill", "&bSheepWars &8» &fTu elimines &b{victim}&f.");
        values.put("sw.stopped", "&bSheepWars &8» &7Partie terminee ({reason}).");
        values.put("sw.level-up", "&bSheepWars &8» &eNiveau &6{level} &eattein !");
        values.put("sw.not-playing", "&cCette action n'est possible qu'en partie.");
        values.put("sw.sheep.received", "&b+{count} mouton(s)");
        values.put("sw.sheep.bonus", "&d+{count} mouton(s) bonus !");
        values.put("sw.sheep.dropped", "&eInventaire plein : le mouton tombe au sol.");
        values.put("sw.sheep.full", "&cTu portes deja le maximum de moutons.");
        values.put("sw.sheep.limit", "&cTrop de moutons en vol, attends un instant.");
        values.put("sw.sheep.cooldown", "&cRecharge : &e{seconds}s");
        values.put("sw.sheep.bow-only", "&cCe mouton doit etre tire a l'arc.");
        values.put("sw.item.throw", "&eClic droit pour lancer.");
        values.put("sw.item.shoot", "&eTire-le a l'arc (ou main gauche + arc).");
        values.put("sw.impact.explosive", "&c{player} &fa fait exploser un mouton !");
        values.put("sw.ability.healed", "&aSoigne par un mouton soigneur.");
        values.put("sw.ability.protected", "&bProtege par un mouton protecteur.");
        values.put("sw.ability.teleported", "&dTeleporte par ton mouton.");
        values.put("sw.ability.teleport-blocked", "&cAucun point d'arrivee sur pour ce mouton.");
        values.put("sw.magic.red", "&cBonus de flammes pour ton equipe.");
        values.put("sw.magic.green", "&aRegeneration pour ton equipe.");
        values.put("sw.magic.blue", "&bProtection temporaire pour ton equipe.");
        values.put("sw.magic.yellow", "&eVitesse pour ton equipe.");
        values.put("sw.magic.purple", "&dMoutons bonus pour ton equipe.");
        values.put("sw.magic.white", "&fBonus aleatoire !");
        values.put("sw.magic.team", "&b{team} &fa active la laine magique &8(&f{bonus}&8)&f.");
        values.put("sw.neutral.bonus", "&aBonus recupere sur l'ile centrale !");
        values.put("sw.queue.joined", "&bSheepWars &8» &fFile &b{format}&f, en attente...");
        values.put("sw.queue.title", "&b&lSheepWars");
        values.put("sw.queue.subtitle", "&fFile &b{format} &8- &7{count}&8/&7{needed} joueur(s)");
        values.put("sw.queue.left", "&bSheepWars &8» &7File quittee.");
        values.put("sw.replay.start", "&bReplay &8» &f{map}&7 (scene reduite).");
        values.put("sw.replay.end", "&bReplay &8» &7Termine.");
        values.put("sw.cmd.help", "&bSheepWars &8: &f/sw join <1v1..8v8>&7, &f/sw leave&7, &f/sw stats&7, &f/sw top&7, &f/sw replay&7, &f/sw private&7, &f/sw admin");
        values.put("sw.cmd.unknown", "&cSous-commande inconnue. &7/sw help");
        values.put("sw.cmd.no-perm", "&cTu n'as pas la permission.");
        values.put("sw.cmd.only-player", "&cCommande reservee aux joueurs.");
        values.put("sw.cmd.disabled", "&cSheepWars est desactive sur ce serveur.");
        values.put("sw.cmd.reloaded", "&aSheepWars recharge : &f{sheep} moutons, {maps} maps.");
        values.put("sw.menu.title", "&8SheepWars");
        values.put("sw.menu.encyclopedia", "&d&lEncyclopedie des moutons");
        values.put("sw.menu.stats", "&b&lStatistiques SheepWars");
        values.put("sw.menu.admin", "&c&lAdministration SheepWars");
        values.put("sw.menu.formats", "&b&lFiles SheepWars");
        values.put("sw.status.header", "&b&lSheepWars &7- etat du mode");
        for (fr.chiasse.bedwars.sheepwars.sheep.SheepType type
                : fr.chiasse.bedwars.sheepwars.sheep.SheepType.values()) {
            values.put("sw.sheep." + type.id() + ".name", type.display());
            values.put("sw.sheep." + type.id() + ".desc",
                    "Un mouton " + type.display().toLowerCase(java.util.Locale.ROOT) + ".");
            values.put("sw.sheep." + type.id() + ".ability", "Capacite speciale a l'impact.");
        }
        plugin.messages().registerDefaults(values);
    }

    public void reload() {
        config.load();
        registry.load();
        plugin.messages().reload();
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    public void join(Player player, int teamSize) {
        join(player, teamSize, SheepWarsConfig.Variant.CLASSIC);
    }

    public void join(Player player, int teamSize, SheepWarsConfig.Variant variant) {
        if (!queues.join(player, teamSize, variant)) {
            plugin.messages().send(player, "sw.not-playing");
        }
    }

    public void leave(Player player) {
        queues.leave(player.getUniqueId(), true);
        SwSession session = sessions.byPlayer(player.getUniqueId());
        if (session != null) {
            session.removePlayer(player.getUniqueId(), false);
        }
    }

    /** Vrai si le joueur attend dans une file SheepWars. */
    /** Service des kits (choix du joueur, application en partie). */
    public fr.chiasse.bedwars.sheepwars.kit.KitService kits() {
        return context.kits;
    }

    /** Joueurs en file d'attente, tous formats confondus. */
    public int waiting() {
        return queues == null ? 0 : queues.total();
    }

    public boolean inQueue(Player player) {
        return player != null && queues != null && queues.inQueue(player.getUniqueId());
    }

    /** Vrai si le joueur est dans une partie SheepWars. */
    public boolean inGame(Player player) {
        return player != null && sessions != null && sessions.byPlayer(player.getUniqueId()) != null;
    }

    public void openMenu(Player player) {
        new fr.chiasse.bedwars.sheepwars.menu.SwMenu(this).open(player);
    }

    public void openEncyclopedia(Player player) {
        new fr.chiasse.bedwars.sheepwars.menu.SwSheepMenu(this).open(player);
    }

    public void openStats(Player player) {
        new fr.chiasse.bedwars.sheepwars.menu.SwStatsMenu(this).open(player);
    }

    public void openAdmin(Player player) {
        new fr.chiasse.bedwars.sheepwars.menu.SwAdminMenu(this).open(player);
    }

    // ------------------------------------------------------------------
    // Acces
    // ------------------------------------------------------------------

    public ChiasseBedWars plugin() {
        return plugin;
    }

    public SheepWarsConfig config() {
        return config;
    }

    public SheepRegistry registry() {
        return registry;
    }

    public SwArenaStore arenas() {
        return arenas;
    }

    public SwSessions sessions() {
        return sessions;
    }

    public SwQueues queues() {
        return queues;
    }

    public SwReplays replays() {
        return replays;
    }

    public SheepProjectiles projectiles() {
        return projectiles;
    }

    public SwMapValidator validator() {
        return validator;
    }

    public SwMapGenerator generator() {
        return generator;
    }

    public ResourcePackService resourcePack() {
        return resourcePack;
    }

    public SwContext context() {
        return context;
    }

    public GameMode gameMode() {
        return gameMode;
    }

    @Override
    public void stop() {
        if (queues != null) {
            queues.leaveAll();
        }
        if (sessions != null) {
            sessions.shutdown("arret du serveur");
        }
        if (projectiles != null) {
            projectiles.shutdown();
        }
        if (replays != null) {
            replays.shutdown();
        }
        if (projectileTask != -1) {
            Bukkit.getScheduler().cancelTask(projectileTask);
            projectileTask = -1;
        }
        if (queueTask != -1) {
            Bukkit.getScheduler().cancelTask(queueTask);
            queueTask = -1;
        }
        if (gameMode != null) {
            plugin.gamemodes().unregister(gameMode.id());
        }
    }
}
