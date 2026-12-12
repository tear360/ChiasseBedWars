package fr.chiasse.bedwars.social;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.JsonFile;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Création et gestion des guildes.
 */
public final class GuildServiceImpl {

    public record Collective(int members, int wins, int kills, int beds, int avgRating) {
    }

    private static final Pattern NAME = Pattern.compile("^[A-Za-zÀ-ÿ0-9 _-]{3,20}$");
    private static final Pattern TAG = Pattern.compile("^[A-Za-z0-9]{3,5}$");
    private static final long INVITE_MILLIS = 5 * 60_000L;

    private final ChiasseBedWars plugin;
    private final Path directory;
    private final Map<String, Guild> guilds = new LinkedHashMap<>();

    public GuildServiceImpl(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.directory = plugin.getDataFolder().toPath().resolve("guilds");
        loadAll();
    }

    public void loadAll() {
        guilds.clear();
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Impossible de creer le dossier des guildes", exception);
            return;
        }
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(path -> {
                Guild guild = JsonFile.read(path, Guild.class, () -> null);
                if (guild != null && guild.id != null) {
                    guilds.put(guild.id, guild);
                }
            });
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Lecture des guildes impossible", exception);
        }
        plugin.getLogger().info("Guildes chargees : " + guilds.size());
    }

    public void saveAll() {
        for (Guild guild : guilds.values()) {
            save(guild);
        }
    }

    public void save(Guild guild) {
        if (guild == null || guild.id == null) {
            return;
        }
        try {
            Files.createDirectories(directory);
            JsonFile.write(directory.resolve(guild.id + ".json"), guild);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Sauvegarde de la guilde " + guild.name + " impossible", exception);
        }
    }

    public Guild byId(String id) {
        return id == null ? null : guilds.get(id);
    }

    public Guild byNameOrTag(String input) {
        if (input == null) {
            return null;
        }
        for (Guild guild : guilds.values()) {
            if (guild.name.equalsIgnoreCase(input) || guild.tag.equalsIgnoreCase(input)) {
                return guild;
            }
        }
        return null;
    }

    public Guild ofPlayer(UUID player) {
        PlayerProfile profile = player == null ? null : plugin.profiles().get(player, null);
        if (profile == null || profile.guildId == null) {
            return null;
        }
        return byId(profile.guildId);
    }

    public List<Guild> all() {
        return new ArrayList<>(guilds.values());
    }

    // ---------- operations ----------

    public void create(Player player, String name, String tag) {
        if (player == null) {
            return;
        }
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
        if (profile.guildId != null && byId(profile.guildId) != null) {
            plugin.messages().send(player, "guilds.already-member");
            return;
        }
        if (name == null || !NAME.matcher(name).matches()) {
            plugin.messages().send(player, "guilds.bad-name");
            return;
        }
        if (tag == null || !TAG.matcher(tag).matches()) {
            plugin.messages().send(player, "guilds.bad-tag");
            return;
        }
        if (byNameOrTag(name) != null || byNameOrTag(tag) != null) {
            plugin.messages().send(player, "guilds.name-taken");
            return;
        }
        int cost = plugin.config().integer("social.guilds.create-cost", 500);
        if (profile.coins < cost) {
            plugin.messages().send(player, "guilds.cost", "cost", cost, "coins", profile.coins);
            return;
        }
        profile.coins -= cost;
        plugin.profiles().markDirty(profile);
        plugin.profiles().save(profile);

        Guild guild = new Guild(UUID.randomUUID().toString().substring(0, 8), name, tag.toUpperCase(Locale.ROOT),
                player.getUniqueId().toString());
        guild.members.add(player.getUniqueId().toString());
        guilds.put(guild.id, guild);
        profile.guildId = guild.id;
        profile.guildRank = "CHEF";
        plugin.profiles().markDirty(profile);
        plugin.profiles().save(profile);
        save(guild);

        plugin.messages().send(player, "guilds.created", "name", name, "tag", guild.tag, "cost", cost);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
    }

    public void invite(Player player, String targetName) {
        Guild guild = ofPlayer(player.getUniqueId());
        if (guild == null) {
            plugin.messages().send(player, "guilds.not-in-guild");
            return;
        }
        if (!guild.isLeader(player.getUniqueId()) && !guild.isOfficer(player.getUniqueId())) {
            plugin.messages().send(player, "guilds.no-permission");
            return;
        }
        UUID targetId = resolve(targetName);
        if (targetId == null) {
            plugin.messages().send(player, "general.unknown-player", "player", targetName);
            return;
        }
        if (guild.isMember(targetId)) {
            plugin.messages().send(player, "guilds.already-in");
            return;
        }
        int max = plugin.config().integer("social.guilds.max-members", 40);
        if (guild.size() >= max) {
            plugin.messages().send(player, "guilds.full", "max", max);
            return;
        }
        PlayerProfile targetProfile = plugin.profiles().get(targetId, targetName);
        if (targetProfile.guildId != null && byId(targetProfile.guildId) != null) {
            plugin.messages().send(player, "guilds.target-guild");
            return;
        }
        guild.invite(targetId, INVITE_MILLIS);
        save(guild);
        plugin.messages().send(player, "guilds.invited", "player", targetProfile.nameOrUnknown(), "tag", guild.tag);
        Player online = Bukkit.getPlayer(targetId);
        if (online != null) {
            plugin.messages().send(online, "guilds.invite-received", "guild", guild.name, "tag", guild.tag);
            plugin.messages().sendRaw(online, "&7Accepte avec &e/guild accept " + guild.tag);
            online.playSound(online.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);
        }
    }

    public void accept(Player player, String tag) {
        if (player == null) {
            return;
        }
        Guild guild = byNameOrTag(tag);
        if (guild == null) {
            plugin.messages().send(player, "guilds.unknown", "guild", tag);
            return;
        }
        if (!guild.inviteValid(player.getUniqueId())) {
            plugin.messages().send(player, "guilds.no-invite");
            return;
        }
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
        if (profile.guildId != null && byId(profile.guildId) != null) {
            plugin.messages().send(player, "guilds.already-member");
            return;
        }
        int max = plugin.config().integer("social.guilds.max-members", 40);
        if (guild.size() >= max) {
            plugin.messages().send(player, "guilds.full", "max", max);
            return;
        }
        guild.invites.remove(player.getUniqueId().toString());
        guild.members.add(player.getUniqueId().toString());
        profile.guildId = guild.id;
        profile.guildRank = "MEMBRE";
        plugin.profiles().markDirty(profile);
        plugin.profiles().save(profile);
        save(guild);

        plugin.messages().send(player, "guilds.joined", "guild", guild.name, "tag", guild.tag);
        broadcast(guild, "&8[&b" + guild.tag + "&8] &a" + player.getName() + " &7a rejoint la guilde !");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
    }

    public void deny(Player player, String tag) {
        Guild guild = byNameOrTag(tag);
        if (guild == null) {
            plugin.messages().send(player, "guilds.unknown", "guild", tag);
            return;
        }
        guild.invites.remove(player.getUniqueId().toString());
        save(guild);
        plugin.messages().send(player, "guilds.denied", "guild", guild.name);
    }

    public void kick(Player player, String targetName) {
        Guild guild = ofPlayer(player.getUniqueId());
        if (guild == null) {
            plugin.messages().send(player, "guilds.not-in-guild");
            return;
        }
        if (!guild.isLeader(player.getUniqueId()) && !guild.isOfficer(player.getUniqueId())) {
            plugin.messages().send(player, "guilds.no-permission");
            return;
        }
        UUID targetId = resolve(targetName);
        if (targetId == null || !guild.isMember(targetId)) {
            plugin.messages().send(player, "guilds.target-not-member");
            return;
        }
        if (guild.isLeader(targetId)) {
            plugin.messages().send(player, "guilds.cannot-kick-leader");
            return;
        }
        if (!guild.isLeader(player.getUniqueId()) && guild.isOfficer(targetId)) {
            plugin.messages().send(player, "guilds.cannot-kick-officer");
            return;
        }
        removeMember(guild, targetId, "guilds.kicked", player.getName());
    }

    public void promote(Player player, String targetName) {
        changeRank(player, targetName, true);
    }

    public void demote(Player player, String targetName) {
        changeRank(player, targetName, false);
    }

    private void changeRank(Player player, String targetName, boolean promote) {
        Guild guild = ofPlayer(player.getUniqueId());
        if (guild == null) {
            plugin.messages().send(player, "guilds.not-in-guild");
            return;
        }
        if (!guild.isLeader(player.getUniqueId())) {
            plugin.messages().send(player, "guilds.no-permission");
            return;
        }
        UUID targetId = resolve(targetName);
        if (targetId == null || !guild.isMember(targetId) || guild.isLeader(targetId)) {
            plugin.messages().send(player, "guilds.target-not-member");
            return;
        }
        PlayerProfile targetProfile = plugin.profiles().get(targetId, targetName);
        if (promote) {
            if (!guild.officers.contains(targetId.toString())) {
                guild.officers.add(targetId.toString());
            }
            targetProfile.guildRank = "OFFICIER";
            plugin.messages().send(player, "guilds.promoted", "player", targetProfile.nameOrUnknown());
            broadcast(guild, "&8[&b" + guild.tag + "&8] &e" + targetProfile.nameOrUnknown() + " &7est promu officier.");
        } else {
            guild.officers.remove(targetId.toString());
            targetProfile.guildRank = "MEMBRE";
            plugin.messages().send(player, "guilds.demoted", "player", targetProfile.nameOrUnknown());
        }
        plugin.profiles().markDirty(targetProfile);
        plugin.profiles().save(targetProfile);
        save(guild);
    }

    public void leave(Player player) {
        Guild guild = ofPlayer(player.getUniqueId());
        if (guild == null) {
            plugin.messages().send(player, "guilds.not-in-guild");
            return;
        }
        if (guild.isLeader(player.getUniqueId())) {
            UUID successor = null;
            if (!guild.officers.isEmpty()) {
                successor = parse(guild.officers.get(0));
            }
            if (successor == null && guild.members.size() > 1) {
                for (String raw : guild.members) {
                    UUID candidate = parse(raw);
                    if (candidate != null && !candidate.equals(player.getUniqueId())) {
                        successor = candidate;
                        break;
                    }
                }
            }
            if (successor == null) {
                disband(guild, player.getName());
                return;
            }
            guild.leader = successor.toString();
            guild.officers.remove(successor.toString());
            PlayerProfile successorProfile = plugin.profiles().get(successor, null);
            successorProfile.guildRank = "CHEF";
            plugin.profiles().markDirty(successorProfile);
            plugin.profiles().save(successorProfile);
            broadcast(guild, "&8[&b" + guild.tag + "&8] &e" + nameOf(successor) + " &7devient chef de guilde.");
        }
        removeMember(guild, player.getUniqueId(), "guilds.left", player.getName());
        plugin.messages().send(player, "guilds.left-self", "guild", guild.name);
    }

    private void removeMember(Guild guild, UUID targetId, String messageKey, String actor) {
        guild.members.remove(targetId.toString());
        guild.officers.remove(targetId.toString());
        PlayerProfile profile = plugin.profiles().get(targetId, null);
        profile.guildId = null;
        profile.guildRank = null;
        plugin.profiles().markDirty(profile);
        plugin.profiles().save(profile);
        save(guild);
        Player online = Bukkit.getPlayer(targetId);
        if (online != null) {
            plugin.messages().send(online, messageKey, "guild", guild.name, "player", actor);
        }
        broadcast(guild, "&8[&b" + guild.tag + "&8] &c" + nameOf(targetId) + " &7a quitté la guilde.");
    }

    public void disband(Player player) {
        Guild guild = ofPlayer(player.getUniqueId());
        if (guild == null) {
            plugin.messages().send(player, "guilds.not-in-guild");
            return;
        }
        if (!guild.isLeader(player.getUniqueId())) {
            plugin.messages().send(player, "guilds.no-permission");
            return;
        }
        disband(guild, player.getName());
    }

    private void disband(Guild guild, String actor) {
        for (String raw : new ArrayList<>(guild.members)) {
            UUID id = parse(raw);
            if (id == null) {
                continue;
            }
            PlayerProfile profile = plugin.profiles().get(id, null);
            profile.guildId = null;
            profile.guildRank = null;
            plugin.profiles().markDirty(profile);
            plugin.profiles().save(profile);
            Player online = Bukkit.getPlayer(id);
            if (online != null) {
                plugin.messages().send(online, "guilds.disbanded", "guild", guild.name);
            }
        }
        guilds.remove(guild.id);
        try {
            Files.deleteIfExists(directory.resolve(guild.id + ".json"));
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Suppression de la guilde impossible", exception);
        }
        plugin.getLogger().info("Guilde " + guild.name + " dissoute par " + actor);
    }

    public void chat(Player player, String message) {
        Guild guild = ofPlayer(player.getUniqueId());
        if (guild == null) {
            plugin.messages().send(player, "guilds.not-in-guild");
            return;
        }
        String prefix = "&8[&b" + guild.tag + "&8] &f" + player.getName() + "&7: &f" + message;
        for (UUID id : guild.memberIds()) {
            Player online = Bukkit.getPlayer(id);
            if (online != null) {
                online.sendMessage(Text.c(prefix));
            }
        }
    }

    public void broadcast(Guild guild, String message) {
        for (UUID id : guild.memberIds()) {
            Player online = Bukkit.getPlayer(id);
            if (online != null) {
                online.sendMessage(Text.c(message));
            }
        }
    }

    public void info(Player player, String input) {
        boolean own = input == null || input.isBlank();
        Guild guild = own ? ofPlayer(player.getUniqueId()) : byNameOrTag(input);
        if (guild == null) {
            if (own) {
                plugin.messages().send(player, "guilds.not-in-guild");
            } else {
                plugin.messages().send(player, "guilds.unknown", "guild", input);
            }
            return;
        }
        Collective stats = collective(guild);
        plugin.messages().sendRaw(player, "&8&m------&r &bGuilde &8&m------");
        plugin.messages().sendRaw(player, "&fNom : &b" + guild.name + " &8(&b" + guild.tag + "&8)");
        plugin.messages().sendRaw(player, "&7Chef : &f" + nameOf(parse(guild.leader)));
        plugin.messages().sendRaw(player, "&7Membres : &f" + guild.size() + "&7/&f"
                + plugin.config().integer("social.guilds.max-members", 40));
        plugin.messages().sendRaw(player, "&7Créée : &f" + TimeUtil.date(guild.createdAt));
        plugin.messages().sendRaw(player, "&7Victoires cumulées : &a" + stats.wins()
                + " &8· &7Kills : &c" + stats.kills() + " &8· &7Lits : &d" + stats.beds());
        plugin.messages().sendRaw(player, "&7Classement moyen : &6" + stats.avgRating() + " pts");
        if (!guild.description.isBlank()) {
            plugin.messages().sendRaw(player, "&7" + guild.description);
        }
    }

    public Collective collective(Guild guild) {
        int wins = 0;
        int kills = 0;
        int beds = 0;
        int ratingSum = 0;
        int count = 0;
        for (UUID id : guild.memberIds()) {
            PlayerProfile profile = plugin.profiles().get(id, null);
            if (profile == null) {
                continue;
            }
            wins += profile.stats.wins;
            kills += profile.stats.kills;
            beds += profile.stats.bedsBroken;
            ratingSum += profile.rated.rating;
            count++;
        }
        return new Collective(guild.size(), wins, kills, beds, count == 0 ? 0 : ratingSum / count);
    }

    public void top(Player player) {
        List<Guild> sorted = new ArrayList<>(guilds.values());
        sorted.sort(Comparator.comparingInt((Guild guild) -> collective(guild).wins()).reversed());
        plugin.messages().sendRaw(player, "&8&m------&r &bTop guildes &8&m------");
        int index = 1;
        for (Guild guild : sorted) {
            if (index > 10) {
                break;
            }
            Collective stats = collective(guild);
            String color = index == 1 ? "&6" : index == 2 ? "&7" : index == 3 ? "&c" : "&f";
            plugin.messages().sendRaw(player, color + "#" + index + " &b[" + guild.tag + "] &f" + guild.name
                    + " &7- &a" + stats.wins() + " victoires &8· &7" + guild.size() + " membres");
            index++;
        }
        if (sorted.isEmpty()) {
            plugin.messages().sendRaw(player, "&7Aucune guilde pour le moment.");
        }
    }

    public void openMenu(Player player) {
        if (player == null) {
            return;
        }
        Guild guild = ofPlayer(player.getUniqueId());
        new GuildMenu(plugin, this, guild, plugin.profiles().get(player.getUniqueId(), player.getName())).open(player);
    }

    // ---------- commandes ----------

    public boolean handleCommand(Player player, String[] args) {
        if (args.length == 0) {
            openMenu(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create", "creer", "créer" -> {
                if (args.length < 3) {
                    plugin.messages().send(player, "guilds.usage-create");
                    return true;
                }
                create(player, args[1], args[2]);
                return true;
            }
            case "invite", "inviter" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-invite");
                    return true;
                }
                invite(player, args[1]);
                return true;
            }
            case "accept", "join", "rejoindre" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-accept");
                    return true;
                }
                accept(player, args[1]);
                return true;
            }
            case "deny", "refuse", "refuser" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-accept");
                    return true;
                }
                deny(player, args[1]);
                return true;
            }
            case "kick", "exclure" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-kick");
                    return true;
                }
                kick(player, args[1]);
                return true;
            }
            case "promote", "promouvoir" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-kick");
                    return true;
                }
                promote(player, args[1]);
                return true;
            }
            case "demote", "retrograder" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-kick");
                    return true;
                }
                demote(player, args[1]);
                return true;
            }
            case "leave", "quitter" -> {
                leave(player);
                return true;
            }
            case "disband", "dissoudre" -> {
                disband(player);
                return true;
            }
            case "info", "menu" -> {
                if (sub.equals("menu")) {
                    openMenu(player);
                } else {
                    info(player, args.length > 1 ? args[1] : null);
                }
                return true;
            }
            case "top", "classement" -> {
                top(player);
                return true;
            }
            case "chat", "c" -> {
                if (args.length < 2) {
                    plugin.messages().send(player, "guilds.usage-chat");
                    return true;
                }
                chat(player, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @SuppressWarnings("deprecation")
    public UUID resolve(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Player exact = Bukkit.getPlayerExact(name);
        if (exact != null) {
            return exact.getUniqueId();
        }
        for (PlayerProfile profile : plugin.profiles().loaded()) {
            if (profile.name != null && profile.name.equalsIgnoreCase(name)) {
                return profile.id();
            }
        }
        var offline = Bukkit.getOfflinePlayer(name);
        if (offline != null && (offline.hasPlayedBefore() || offline.isOnline())) {
            return offline.getUniqueId();
        }
        return null;
    }

    public String nameOf(UUID id) {
        if (id == null) {
            return "Inconnu";
        }
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            return online.getName();
        }
        PlayerProfile profile = plugin.profiles().findLoaded(id);
        if (profile != null && profile.name != null) {
            return profile.name;
        }
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name == null ? "Inconnu" : name;
    }

    private UUID parse(String raw) {
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }

}
