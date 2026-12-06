package fr.chiasse.bedwars.privategame;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.PartyView;
import fr.chiasse.bedwars.model.Arena;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.services.Services;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Parties privees : configuration libre, invitations et lancement sans
 * matchmaking.
 */
public final class PrivateGameService {

    /** Etat d'une partie privee en preparation. */
    public static final class Session {

        public final UUID owner;
        public final GameSettings settings;
        public final Set<UUID> invited = new LinkedHashSet<>();
        public final long createdAt = System.currentTimeMillis();
        public String gameId;
        public boolean started;

        Session(UUID owner, GameSettings settings) {
            this.owner = owner;
            this.settings = settings;
        }

        public Set<UUID> invited() {
            return invited;
        }
    }

    private final ChiasseBedWars plugin;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> pendingInvites = new ConcurrentHashMap<>();
    private final PresetStore presets;

    public PrivateGameService(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.presets = new PresetStore(plugin);
    }

    public PresetStore presets() {
        return presets;
    }

    public Session session(UUID owner) {
        return owner == null ? null : sessions.get(owner);
    }

    public Session create(Player owner, GameSettings settings) {
        if (owner == null) {
            return null;
        }
        GameSettings base = settings == null
                ? GameSettings.defaults(GameModeType.SOLO) : settings.copy();
        Session session = new Session(owner.getUniqueId(), base);
        sessions.put(owner.getUniqueId(), session);
        plugin.messages().send(owner, "private.created");
        return session;
    }

    public void openMenu(Player player) {
        if (player == null) {
            return;
        }
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            session = create(player, GameSettings.defaults(GameModeType.SOLO));
        }
        if (session == null) {
            return;
        }
        new PrivateGameMenu(plugin, this, session).open(player);
    }

    public void invite(Player owner, Player target) {
        if (owner == null || target == null) {
            return;
        }
        Session session = sessions.get(owner.getUniqueId());
        if (session == null) {
            session = create(owner, GameSettings.defaults(GameModeType.SOLO));
        }
        if (session == null) {
            return;
        }
        if (target.getUniqueId().equals(owner.getUniqueId())) {
            plugin.messages().send(owner, "private.self-invite");
            return;
        }
        if (session.invited.contains(target.getUniqueId())) {
            plugin.messages().send(owner, "private.already-invited", "player", target.getName());
            return;
        }
        session.invited.add(target.getUniqueId());
        pendingInvites.put(target.getUniqueId(), owner.getUniqueId());
        plugin.messages().send(owner, "private.invite-sent", "player", target.getName());
        plugin.messages().send(target, "private.invite-received", "player", owner.getName());
        plugin.messages().sendRaw(target, plugin.messages().get(
                plugin.messages().languageOf(target), "gui.private.invite-hint"));
    }

    public boolean accept(Player target) {
        if (target == null) {
            return false;
        }
        UUID owner = pendingInvites.remove(target.getUniqueId());
        if (owner == null) {
            plugin.messages().send(target, "private.no-invite");
            return false;
        }
        Session session = sessions.get(owner);
        if (session == null) {
            plugin.messages().send(target, "private.session-gone");
            return false;
        }
        if (!session.invited.contains(target.getUniqueId())) {
            session.invited.add(target.getUniqueId());
        }
        Player ownerPlayer = Bukkit.getPlayer(owner);
        if (ownerPlayer != null) {
            plugin.messages().send(ownerPlayer, "private.invite-accepted", "player", target.getName());
        }
        plugin.messages().send(target, "private.accepted");
        return true;
    }

    public void deny(Player target) {
        if (target == null) {
            return;
        }
        UUID owner = pendingInvites.remove(target.getUniqueId());
        plugin.messages().send(target, "private.denied");
        if (owner != null) {
            Player ownerPlayer = Bukkit.getPlayer(owner);
            if (ownerPlayer != null) {
                plugin.messages().send(ownerPlayer, "private.invite-denied", "player", target.getName());
            }
        }
    }

    public boolean start(Player owner) {
        if (owner == null) {
            return false;
        }
        Session session = sessions.get(owner.getUniqueId());
        if (session == null) {
            plugin.messages().send(owner, "private.no-session");
            return false;
        }
        if (session.started) {
            plugin.messages().send(owner, "private.already-started");
            return false;
        }
        BwApi api = api();
        if (api == null || api.games() == null || api.arenas() == null) {
            plugin.messages().send(owner, "general.disabled");
            return false;
        }
        Set<UUID> players = new LinkedHashSet<>();
        players.add(owner.getUniqueId());
        if (api.parties() != null) {
            PartyView party = api.parties().partyOf(owner.getUniqueId()).orElse(null);
            if (party != null) {
                players.addAll(party.members());
            }
        }
        players.addAll(session.invited);
        players.removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
        if (players.size() < 2) {
            plugin.messages().send(owner, "private.need-players");
            return false;
        }
        GameSettings settings = session.settings.copy();
        GameModeType mode = settings.inferredMode();
        ThemeId theme = ThemeId.parse(settings.theme);
        settings.theme = theme.name();
        Arena arena;
        try {
            arena = api.arenas().allocate(mode, theme, settings.arena, settings).orElse(null);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Partie privee : allocation impossible: " + throwable.getMessage());
            arena = null;
        }
        if (arena == null) {
            plugin.messages().send(owner, "private.no-arena", "theme", theme.display());
            return false;
        }
        try {
            var game = api.games().create(arena, mode, GameVariant.PRIVATE, settings, players);
            session.started = true;
            session.gameId = game == null ? null : game.id();
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Partie privee : creation impossible: " + throwable.getMessage());
            try {
                api.arenas().release(arena);
            } catch (Throwable ignored) {
                // rien
            }
            plugin.messages().send(owner, "private.start-failed");
            return false;
        }
        for (UUID uuid : players) {
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                plugin.messages().send(online, "private.started", "map", arena.name);
            }
        }
        return true;
    }

    public void disband(UUID owner) {
        Session session = sessions.remove(owner);
        if (session != null) {
            pendingInvites.entrySet().removeIf(entry -> entry.getValue().equals(owner));
        }
    }

    public void onQuit(UUID player) {
        pendingInvites.remove(player);
        Session session = sessions.get(player);
        if (session != null && session.owner.equals(player) && !session.started) {
            sessions.remove(player);
        }
    }

    private BwApi api() {
        try {
            return Services.ready() ? Services.api() : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public Map<String, String> messageDefaults() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("private.created", "&aPartie privée créée. Configure-la puis lance-la.");
        map.put("private.no-session", "&cTu n'as pas de partie privée. &7/bw private");
        map.put("private.already-started", "&cCette partie privée est déjà lancée.");
        map.put("private.self-invite", "&cTu es déjà dans la partie.");
        map.put("private.already-invited", "&f{player} &cest déjà invité.");
        map.put("private.invite-sent", "&7Invitation privée envoyée à &f{player}&7.");
        map.put("private.invite-received", "&e{player} &7t'invite dans sa partie privée.");
        map.put("private.no-invite", "&cAucune invitation privée en attente.");
        map.put("private.session-gone", "&cCette partie privée n'existe plus.");
        map.put("private.accepted", "&aInvitation acceptée. Attends le lancement.");
        map.put("private.denied", "&7Invitation refusée.");
        map.put("private.invite-accepted", "&f{player} &aa rejoint ta partie privée.");
        map.put("private.invite-denied", "&f{player} &7a refusé ton invitation.");
        map.put("private.need-players", "&cIl faut au moins 2 joueurs pour lancer.");
        map.put("private.no-arena", "&cImpossible de préparer une arène &f{theme}&c.");
        map.put("private.start-failed", "&cLe lancement de la partie a échoué.");
        map.put("private.started", "&aPartie privée lancée sur &f{map}&a !");
        map.put("private.menu-title", "&8» &dPartie privée");
        map.put("private.preset-saved", "&aPreset &f{name} &asauvegardé.");
        map.put("private.preset-loaded", "&aPreset &f{name} &achargé.");
        map.put("private.preset-deleted", "&7Preset &f{name} &7supprimé.");
        map.put("private.preset-full", "&cNombre maximum de presets atteint.");
        map.put("private.preset-menu", "&8» &dMes presets");
        map.put("private.disbanded", "&7Partie privée fermée.");
        return map;
    }
}
