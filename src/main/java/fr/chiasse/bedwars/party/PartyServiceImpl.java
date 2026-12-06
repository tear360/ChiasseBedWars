package fr.chiasse.bedwars.party;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.PartyService;
import fr.chiasse.bedwars.api.PartyView;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementation complete du systeme de party : invitations, promotion du chef,
 * chat, teleportation et nettoyage des invitations expirees.
 */
public final class PartyServiceImpl implements PartyService {

    private static final long INVITE_LIFETIME_MS = 60_000L;
    private static final long DISCONNECT_GRACE_MS = 120_000L;

    private final ChiasseBedWars plugin;
    private final Map<String, Party> parties = new ConcurrentHashMap<>();
    private final Map<UUID, Party> byMember = new ConcurrentHashMap<>();
    private final Map<UUID, Invite> invites = new ConcurrentHashMap<>();
    private final Map<UUID, Long> disconnected = new ConcurrentHashMap<>();

    public PartyServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    private record Invite(String partyId, UUID inviter, long expiresAt) {
    }

    private int maxSize() {
        return Math.max(2, plugin.config().integer("party.max-size", 8));
    }

    @Override
    public Optional<PartyView> partyOf(UUID player) {
        if (player == null) {
            return Optional.empty();
        }
        Party party = byMember.get(player);
        return party == null ? Optional.empty() : Optional.of(party);
    }

    @Override
    public Collection<PartyView> all() {
        return new ArrayList<>(parties.values());
    }

    public Party party(UUID player) {
        return player == null ? null : byMember.get(player);
    }

    @Override
    public PartyView create(Player leader) {
        if (leader == null) {
            return null;
        }
        Party existing = byMember.get(leader.getUniqueId());
        if (existing != null) {
            plugin.messages().send(leader, "party.already-in", "party", existing.displayName());
            return existing;
        }
        String id = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        Party party = new Party(id, leader.getUniqueId());
        parties.put(id, party);
        byMember.put(leader.getUniqueId(), party);
        plugin.messages().send(leader, "party.created");
        return party;
    }

    @Override
    public void invite(Player inviter, Player target) {
        if (inviter == null || target == null) {
            return;
        }
        if (inviter.getUniqueId().equals(target.getUniqueId())) {
            plugin.messages().send(inviter, "party.self-invite");
            return;
        }
        Party party = byMember.get(inviter.getUniqueId());
        if (party == null) {
            plugin.messages().send(inviter, "party.not-in-party");
            return;
        }
        if (!party.isLeader(inviter.getUniqueId())) {
            plugin.messages().send(inviter, "party.only-leader");
            return;
        }
        if (party.size() >= maxSize()) {
            plugin.messages().send(inviter, "party.full", "max", maxSize());
            return;
        }
        if (byMember.containsKey(target.getUniqueId())) {
            plugin.messages().send(inviter, "party.target-already", "player", target.getName());
            return;
        }
        boolean accepts = plugin.profiles().get(target.getUniqueId(), target.getName()).settings.partyInvites;
        if (!accepts) {
            plugin.messages().send(inviter, "party.target-invites-off", "player", target.getName());
            return;
        }
        invites.put(target.getUniqueId(), new Invite(party.id(), inviter.getUniqueId(),
                System.currentTimeMillis() + INVITE_LIFETIME_MS));
        plugin.messages().send(inviter, "party.invite-sent", "player", target.getName());
        plugin.messages().send(target, "party.invite-received", "player", inviter.getName());
        plugin.messages().sendRaw(target, plugin.messages().get(
                plugin.messages().languageOf(target), "gui.party.invite-hint"));
        clickSound(target);
    }

    @Override
    public boolean accept(Player player) {
        if (player == null) {
            return false;
        }
        Invite invite = invites.remove(player.getUniqueId());
        if (invite == null || invite.expiresAt() < System.currentTimeMillis()) {
            plugin.messages().send(player, "party.no-invite");
            return false;
        }
        Party party = parties.get(invite.partyId());
        if (party == null) {
            plugin.messages().send(player, "party.no-longer-exists");
            return false;
        }
        if (party.size() >= maxSize()) {
            plugin.messages().send(player, "party.full", "max", maxSize());
            return false;
        }
        if (byMember.containsKey(player.getUniqueId())) {
            plugin.messages().send(player, "party.already-in", "party", party.displayName());
            return false;
        }
        if (!party.add(player.getUniqueId())) {
            return false;
        }
        byMember.put(player.getUniqueId(), party);
        broadcast(party, "party.member-joined", "player", player.getName());
        clickSound(player);
        return true;
    }

    @Override
    public void deny(Player player) {
        if (player == null) {
            return;
        }
        Invite invite = invites.remove(player.getUniqueId());
        if (invite == null) {
            plugin.messages().send(player, "party.no-invite");
            return;
        }
        plugin.messages().send(player, "party.invite-denied-self");
        Player inviter = Bukkit.getPlayer(invite.inviter());
        if (inviter != null) {
            plugin.messages().send(inviter, "party.invite-denied", "player", player.getName());
        }
    }

    @Override
    public void leave(UUID player) {
        if (player == null) {
            return;
        }
        Party party = byMember.remove(player);
        if (party == null) {
            return;
        }
        disconnected.remove(player);
        boolean wasLeader = party.isLeader(player);
        party.remove(player);
        Player bukkitPlayer = Bukkit.getPlayer(player);
        if (party.members().isEmpty()) {
            parties.remove(party.id());
            return;
        }
        if (wasLeader) {
            UUID newLeader = party.leader();
            broadcast(party, "party.new-leader", "player", name(newLeader));
        }
        broadcast(party, "party.member-left", "player", bukkitPlayer != null ? bukkitPlayer.getName() : name(player));
        if (bukkitPlayer != null) {
            plugin.messages().send(bukkitPlayer, "party.left");
        }
    }

    @Override
    public void kick(Player leader, UUID target) {
        if (leader == null || target == null) {
            return;
        }
        Party party = byMember.get(leader.getUniqueId());
        if (party == null) {
            plugin.messages().send(leader, "party.not-in-party");
            return;
        }
        if (!party.isLeader(leader.getUniqueId())) {
            plugin.messages().send(leader, "party.only-leader");
            return;
        }
        if (!party.isMember(target)) {
            plugin.messages().send(leader, "party.target-not-member");
            return;
        }
        party.remove(target);
        byMember.remove(target);
        disconnected.remove(target);
        Player kicked = Bukkit.getPlayer(target);
        if (kicked != null) {
            plugin.messages().send(kicked, "party.kicked");
        }
        broadcast(party, "party.member-kicked", "player", name(target));
        if (party.members().isEmpty()) {
            parties.remove(party.id());
        }
    }

    @Override
    public void disband(UUID leader) {
        if (leader == null) {
            return;
        }
        Party party = byMember.get(leader);
        if (party == null) {
            return;
        }
        parties.remove(party.id());
        for (UUID member : party.members()) {
            byMember.remove(member);
            disconnected.remove(member);
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                plugin.messages().send(online, "party.disbanded");
            }
        }
    }

    @Override
    public void transfer(Player leader, UUID target) {
        if (leader == null || target == null) {
            return;
        }
        Party party = byMember.get(leader.getUniqueId());
        if (party == null || !party.isLeader(leader.getUniqueId())) {
            plugin.messages().send(leader, "party.only-leader");
            return;
        }
        if (!party.isMember(target)) {
            plugin.messages().send(leader, "party.target-not-member");
            return;
        }
        party.setLeader(target);
        broadcast(party, "party.new-leader", "player", name(target));
    }

    @Override
    public void chat(Player sender, String message) {
        if (sender == null || message == null || message.isBlank()) {
            return;
        }
        Party party = byMember.get(sender.getUniqueId());
        if (party == null) {
            plugin.messages().send(sender, "party.not-in-party");
            return;
        }
        for (UUID member : party.members()) {
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                online.sendMessage(plugin.messages().get(
                        plugin.messages().languageOf(online), "gui.party.chat.line",
                        "player", sender.getName(), "message", message));
            }
        }
    }

    @Override
    public void teleportToParty(Player player) {
        if (player == null) {
            return;
        }
        Party party = byMember.get(player.getUniqueId());
        if (party == null) {
            plugin.messages().send(player, "party.not-in-party");
            return;
        }
        if (party.size() <= 1) {
            plugin.messages().send(player, "party.alone");
            return;
        }
        Player leader = Bukkit.getPlayer(party.leader());
        if (leader == null) {
            plugin.messages().send(player, "party.leader-offline");
            return;
        }
        if (player.getUniqueId().equals(leader.getUniqueId())) {
            int teleported = 0;
            for (UUID member : party.members()) {
                Player online = Bukkit.getPlayer(member);
                if (online != null && !online.equals(player)) {
                    online.teleport(player.getLocation());
                    plugin.messages().send(online, "party.teleported-to-leader");
                    teleported++;
                }
            }
            plugin.messages().send(player, "party.teleported-count", "count", teleported);
            return;
        }
        player.teleport(leader.getLocation());
        plugin.messages().send(player, "party.teleported", "player", leader.getName());
    }

    @Override
    public boolean sameParty(UUID first, UUID second) {
        Party party = byMember.get(first);
        return party != null && party.isMember(second);
    }

    public Optional<PartyView> partyById(String id) {
        Party party = parties.get(id);
        return party == null ? Optional.empty() : Optional.of(party);
    }

    public boolean isInvited(UUID player) {
        Invite invite = invites.get(player);
        return invite != null && invite.expiresAt() > System.currentTimeMillis();
    }

    /** Appele a la deconnexion : grace de 2 minutes pour se reconnecter. */
    public void onDisconnect(UUID player) {
        if (player == null || !byMember.containsKey(player)) {
            return;
        }
        long stamp = System.currentTimeMillis();
        disconnected.put(player, stamp);
        plugin.tasks().laterSeconds(DISCONNECT_GRACE_MS / 1000.0, () -> {
            Long at = disconnected.get(player);
            if (at == null || at != stamp || Bukkit.getPlayer(player) != null) {
                return;
            }
            disconnected.remove(player);
            leave(player);
        });
    }

    public void onReconnect(UUID player) {
        disconnected.remove(player);
    }

    /** Nettoyage periodique des invitations expirees. */
    public void cleanup() {
        long now = System.currentTimeMillis();
        invites.entrySet().removeIf(entry -> entry.getValue().expiresAt() < now);
        for (Party party : parties.values()) {
            if (party.members().isEmpty()) {
                parties.remove(party.id());
            }
        }
    }

    /** Rejoindre une party ouverte sans invitation. */
    public boolean joinOpen(Player player) {
        for (Party party : parties.values()) {
            if (party.isOpen() && party.size() < maxSize()) {
                if (party.add(player.getUniqueId())) {
                    byMember.put(player.getUniqueId(), party);
                    broadcast(party, "party.member-joined", "player", player.getName());
                    return true;
                }
            }
        }
        plugin.messages().send(player, "party.no-open-party");
        return false;
    }

    public List<Party> parties() {
        return new ArrayList<>(parties.values());
    }

    private void broadcast(Party party, String key, Object... placeholders) {
        for (UUID member : party.members()) {
            Player online = Bukkit.getPlayer(member);
            if (online != null) {
                plugin.messages().send(online, key, placeholders);
            }
        }
    }

    private String name(UUID id) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            return online.getName();
        }
        var profile = plugin.profiles().get(id);
        return profile == null ? plugin.messages().get("gui.party.unknown-player")
                : profile.nameOrUnknown();
    }

    private void clickSound(Player player) {
        try {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.4f);
        } catch (Throwable ignored) {
            // son indisponible selon la version
        }
    }

    public void shutdown() {
        for (Party party : new ArrayList<>(parties.values())) {
            for (UUID member : party.members()) {
                Player online = Bukkit.getPlayer(member);
                if (online != null) {
                    plugin.messages().send(online, "party.disbanded");
                }
            }
        }
        parties.clear();
        byMember.clear();
        invites.clear();
        disconnected.clear();
    }

    public Map<String, String> messageDefaults() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("party.created", "&aParty créée. &7/party invite <joueur>");
        map.put("party.not-in-party", "&cTu n'es dans aucune party.");
        map.put("party.already-in", "&cTu es déjà dans &f{party}&c.");
        map.put("party.only-leader", "&cSeul le chef de la party peut faire ça.");
        map.put("party.full", "&cLa party est pleine (&f{max}&c joueurs).");
        map.put("party.self-invite", "&cTu ne peux pas t'inviter toi-même.");
        map.put("party.target-already", "&f{player} &cest déjà dans une party.");
        map.put("party.target-invites-off", "&f{player} &cne reçoit pas d'invitations.");
        map.put("party.invite-sent", "&7Invitation envoyée à &f{player}&7.");
        map.put("party.invite-received", "&e{player} &7t'invite dans sa party.");
        map.put("party.no-invite", "&cAucune invitation en attente.");
        map.put("party.no-longer-exists", "&cCette party n'existe plus.");
        map.put("party.member-joined", "&a{player} &7a rejoint la party.");
        map.put("party.member-left", "&7{player} &ea quitté la party.");
        map.put("party.member-kicked", "&7{player} &ca été expulsé de la party.");
        map.put("party.new-leader", "&6{player} &eest le nouveau chef de la party.");
        map.put("party.left", "&7Tu as quitté la party.");
        map.put("party.kicked", "&cTu as été expulsé de la party.");
        map.put("party.disbanded", "&cLa party a été dissoute.");
        map.put("party.invite-denied-self", "&7Invitation refusée.");
        map.put("party.invite-denied", "&f{player} &7a refusé l'invitation.");
        map.put("party.target-not-member", "&cCe joueur n'est pas dans ta party.");
        map.put("party.teleported", "&aTéléporté vers &f{player}&a.");
        map.put("party.teleported-to-leader", "&7Tu as été téléporté vers le chef de la party.");
        map.put("party.teleported-count", "&a{count} &7membre(s) téléporté(s) vers toi.");
        map.put("party.alone", "&7Tu es seul dans la party.");
        map.put("party.leader-offline", "&cLe chef de la party est hors ligne.");
        map.put("party.no-open-party", "&7Aucune party ouverte disponible.");
        return map;
    }
}
