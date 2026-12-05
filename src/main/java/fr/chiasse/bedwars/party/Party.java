package fr.chiasse.bedwars.party;

import fr.chiasse.bedwars.api.PartyView;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Groupe de joueurs. Les membres sont conserves dans l'ordre d'arrivee.
 */
public class Party implements PartyView {

    private final String id;
    private UUID leader;
    private final List<UUID> members = new ArrayList<>();
    private final long createdAt = System.currentTimeMillis();
    private boolean open;

    public Party(String id, UUID leader) {
        this.id = id;
        this.leader = leader;
        this.members.add(leader);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public UUID leader() {
        return leader;
    }

    public void setLeader(UUID leader) {
        this.leader = leader;
    }

    @Override
    public List<UUID> members() {
        return new ArrayList<>(members);
    }

    @Override
    public int size() {
        return members.size();
    }

    @Override
    public boolean isMember(UUID player) {
        return player != null && members.contains(player);
    }

    @Override
    public boolean isLeader(UUID player) {
        return player != null && player.equals(leader);
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    public boolean add(UUID player) {
        if (player == null || members.contains(player)) {
            return false;
        }
        members.add(player);
        return true;
    }

    public boolean remove(UUID player) {
        if (player == null) {
            return false;
        }
        boolean removed = members.remove(player);
        if (removed && player.equals(leader)) {
            leader = members.isEmpty() ? null : members.get(0);
        }
        return removed;
    }

    @Override
    public long createdAt() {
        return createdAt;
    }

    @Override
    public String displayName() {
        return "Party #" + (id.length() > 4 ? id.substring(0, 4) : id);
    }
}
