package fr.chiasse.bedwars.api;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Amis et interactions sociales.
 */
public interface SocialService {

    void openMenu(Player viewer);

    boolean areFriends(UUID first, UUID second);

    void addFriend(UUID first, UUID second);

    void removeFriend(UUID first, UUID second);

    List<UUID> friends(UUID player);

    /** Envoie une invitation de party depuis le menu des amis. */
    void inviteToParty(Player inviter, UUID target);

    void shutdown();
}
