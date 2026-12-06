package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Interactions sociales du lobby : emotes, easter eggs, raccourcis de party.
 */
public final class LobbySocial {

    public static final List<String> EMOTES = List.of(
            "GG", "Bien joué !", "Aide-moi !", "Salut !", "Rire", "Merci !", "Bonne chance !", "Bienvenue !");


    private final ChiasseBedWars plugin;
    private final LobbyServiceImpl lobby;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public LobbySocial(ChiasseBedWars plugin, LobbyServiceImpl lobby) {
        this.plugin = plugin;
        this.lobby = lobby;
    }

    public void open(Player player) {
        new LobbySocialMenu(plugin, this).open(player);
    }

    public void emote(Player player, int index) {
        if (index < 0 || index >= EMOTES.size()) {
            return;
        }
        long now = System.currentTimeMillis();
        long last = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < 1500L) {
            return;
        }
        cooldowns.put(player.getUniqueId(), now);
        broadcast(player, index);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, 0.5f, 1.4f);
        player.getWorld().spawnParticle(Particle.NOTE, player.getLocation().add(0, 2.2, 0), 6, 0.3, 0.1, 0.3, 1);
        player.closeInventory();
    }

    /** Diffuse l'emote traduite dans la langue de chaque destinataire. */
    private void broadcast(Player source, int index) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getWorld().equals(source.getWorld())
                    && player.getLocation().distanceSquared(source.getLocation()) <= 900) {
                player.sendMessage(plugin.messages().get(plugin.messages().languageOf(player),
                        "gui.lobby.emote." + index + ".message", "player", source.getName()));
            }
        }
    }

    public boolean handleEgg(Player player, Block block) {
        if (block == null) {
            return false;
        }
        for (int i = 0; i < LobbyLayout.EASTER_EGGS.length; i++) {
            int[] egg = LobbyLayout.EASTER_EGGS[i];
            if (block.getX() == egg[0] && block.getY() == egg[1] && block.getZ() == egg[2]) {
                if (!Services.ready()) {
                    return true;
                }
                BwApi api = Services.api();
                PlayerProfile profile = api.profiles().get(player.getUniqueId(), player.getName());
                String key = "easter_egg_" + i;
                if (profile.trainingRecords.containsKey(key)) {
                    plugin.messages().send(player, "lobby.egg-already");
                    return true;
                }
                profile.trainingRecords.put(key, System.currentTimeMillis());
                profile.coins += 75;
                profile.xp += 100;
                profile.dirty = true;
                api.profiles().markDirty(profile);
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.2f);
                player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,
                        block.getLocation().add(0.5, 1, 0.5), 30, 0.4, 0.4, 0.4, 0.15);
                plugin.messages().sendRaw(player, plugin.messages().get(
                        plugin.messages().languageOf(player), "gui.lobby.social.secret-found"));
                if (lobby.sidebar() != null) {
                    lobby.sidebar().update(player);
                }
                return true;
            }
        }
        return false;
    }

    public boolean isEgg(Block block) {
        for (int[] egg : LobbyLayout.EASTER_EGGS) {
            if (block.getX() == egg[0] && block.getY() == egg[1] && block.getZ() == egg[2]) {
                return true;
            }
        }
        return false;
    }

    public void inviteOnlineFriends(Player player) {
        if (!Services.ready()) {
            plugin.messages().send(player, "general.disabled");
            return;
        }
        BwApi api = Services.api();
        List<UUID> friends = api.social().friends(player.getUniqueId());
        int invited = 0;
        for (UUID id : friends) {
            Player friend = plugin.getServer().getPlayer(id);
            if (friend != null && !friend.equals(player)) {
                api.parties().invite(player, friend);
                invited++;
            }
        }
        if (invited == 0) {
            plugin.messages().send(player, "gui.lobby.social.no-friends");
        } else {
            plugin.messages().send(player, "gui.lobby.social.invited", "count", invited);
        }
    }

    public void teleportToParty(Player player) {
        if (!Services.ready()) {
            plugin.messages().send(player, "general.disabled");
            return;
        }
        try {
            Services.api().parties().teleportToParty(player);
        } catch (Exception exception) {
            plugin.messages().send(player, "lobby.party-none");
        }
    }

    public void openDaily(Player player) {
        lobby.dailyRewards().open(player);
    }

    public void onQuit(Player player) {
        cooldowns.remove(player.getUniqueId());
    }

    public void joinEffect(Player player) {
        Location location = player.getLocation();
        player.getWorld().spawnParticle(Particle.CLOUD, location.clone().add(0, 0.2, 0), 20, 0.4, 0.1, 0.4, 0.05);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, location.clone().add(0, 1.2, 0), 12, 0.4, 0.4, 0.4, 0.05);
    }
}
