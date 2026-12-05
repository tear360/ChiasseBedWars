package fr.chiasse.bedwars.sheepwars;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Envoi du Chiasse Resource Pack aux joueurs.
 *
 * Le plugin n'heberge rien : sans URL valide dans resource-pack.yml, aucun
 * pack n'est envoye et le jeu reste jouable avec des oeufs de mouton vanilla.
 */
public final class ResourcePackService {

    private final ChiasseBedWars plugin;
    private final SheepWarsConfig config;

    public ResourcePackService(ChiasseBedWars plugin, SheepWarsConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public boolean enabled() {
        return config.resourcePackEnabled() && config.resourcePackUrl() != null
                && !config.resourcePackUrl().isBlank();
    }

    public boolean required() {
        return config.resourcePackRequired();
    }

    public String url() {
        return config.resourcePackUrl();
    }

    public String sha1() {
        return config.resourcePackSha1();
    }

    public String status() {
        if (!enabled()) {
            return "desactive (aucune URL configuree)";
        }
        return (required() ? "obligatoire" : "facultatif") + " -> " + url()
                + (sha1() == null || sha1().isBlank() ? " (sans SHA-1)" : " (SHA-1 " + shortSha() + ")");
    }

    private String shortSha() {
        String sha = config.resourcePackSha1();
        return sha.length() > 12 ? sha.substring(0, 12) + "..." : sha;
    }

    /** Envoie le pack au joueur si la configuration le permet. */
    public boolean send(Player player) {
        if (player == null || !enabled()) {
            return false;
        }
        String sha = config.resourcePackSha1();
        try {
            byte[] hash = sha1Bytes(sha);
            if (hash == null) {
                plugin.getLogger().warning("Resource pack non envoye a " + player.getName()
                        + " : SHA-1 absent ou invalide dans resource-pack.yml");
                return false;
            }
            player.setResourcePack(config.resourcePackUrl(), hash,
                    Text.c(config.resourcePackPrompt()), config.resourcePackRequired());
            if (plugin.config().debug()) {
                plugin.getLogger().info("Resource pack envoye a " + player.getName());
            }
            return true;
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Resource pack non envoye a " + player.getName() + ": "
                    + throwable.getMessage());
            return false;
        }
    }

    /** Convertit un SHA-1 hexadecimal en octets ; null si invalide. */
    public static byte[] sha1Bytes(String sha) {
        if (!validSha1(sha)) {
            return null;
        }
        byte[] bytes = new byte[20];
        for (int i = 0; i < 20; i++) {
            bytes[i] = (byte) Integer.parseInt(sha.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }

    /** Verifie grossierement le format du SHA-1 (40 caracteres hexadecimaux). */
    public static boolean validSha1(String sha) {
        return sha != null && sha.toLowerCase(Locale.ROOT).matches("[0-9a-f]{40}");
    }
}
