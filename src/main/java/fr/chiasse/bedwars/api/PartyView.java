package fr.chiasse.bedwars.api;

import java.util.List;
import java.util.UUID;

/**
 * Vue d'une party, utilisée par le matchmaking, le lobby et les commandes.
 */
public interface PartyView {

    String id();

    UUID leader();

    List<UUID> members();

    int size();

    boolean isMember(UUID player);

    boolean isLeader(UUID player);

    boolean isOpen();

    long createdAt();

    String displayName();
}
