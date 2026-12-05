package fr.chiasse.bedwars.api;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Gestion des parties (groupes de joueurs).
 */
public interface PartyService {

    Optional<PartyView> partyOf(UUID player);

    Collection<PartyView> all();

    PartyView create(Player leader);

    void invite(Player inviter, Player target);

    boolean accept(Player player);

    void deny(Player player);

    void leave(UUID player);

    void kick(Player leader, UUID target);

    void disband(UUID leader);

    void transfer(Player leader, UUID target);

    void chat(Player sender, String message);

    void teleportToParty(Player player);

    /** True si les deux joueurs sont dans la meme party. */
    boolean sameParty(UUID first, UUID second);

    void shutdown();
}
