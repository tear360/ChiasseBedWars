package fr.chiasse.bedwars.social;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Guilde persistée en JSON.
 */
public class Guild {

    public String id;
    public String name;
    public String tag;
    public String leader;
    public String description = "";
    public long createdAt = System.currentTimeMillis();
    public List<String> officers = new ArrayList<>();
    public List<String> members = new ArrayList<>();
    public Map<String, Long> invites = new LinkedHashMap<>();

    public Guild() {
    }

    public Guild(String id, String name, String tag, String leader) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.leader = leader;
    }

    public List<UUID> memberIds() {
        List<UUID> ids = new ArrayList<>();
        for (String raw : members) {
            try {
                ids.add(UUID.fromString(raw));
            } catch (IllegalArgumentException ignored) {
                // ignore
            }
        }
        return ids;
    }

    public int size() {
        return members.size();
    }

    public boolean isMember(UUID player) {
        return player != null && members.contains(player.toString());
    }

    public boolean isLeader(UUID player) {
        return player != null && player.toString().equals(leader);
    }

    public boolean isOfficer(UUID player) {
        return player != null && officers.contains(player.toString());
    }

    public String rankOf(UUID player) {
        if (isLeader(player)) {
            return "CHEF";
        }
        if (isOfficer(player)) {
            return "OFFICIER";
        }
        if (isMember(player)) {
            return "MEMBRE";
        }
        return null;
    }

    public String rankColored(UUID player) {
        String rank = rankOf(player);
        if (rank == null) {
            return "&7Aucun";
        }
        return switch (rank) {
            case "CHEF" -> "&6Chef";
            case "OFFICIER" -> "&eOfficier";
            default -> "&aMembre";
        };
    }

    public boolean inviteValid(UUID player) {
        Long expiry = invites.get(player.toString());
        return expiry != null && expiry > System.currentTimeMillis();
    }

    public void invite(UUID player, long millis) {
        invites.put(player.toString(), System.currentTimeMillis() + millis);
    }

    public String display() {
        return "&8[&b" + tag + "&8] &f" + name;
    }
}
