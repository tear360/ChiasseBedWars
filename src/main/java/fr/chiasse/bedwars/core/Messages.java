package fr.chiasse.bedwars.core;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Messages localisés. Chaque module enregistre ses valeurs par défaut (français,
 * langue de référence). Les traductions sont chargées depuis les fichiers
 * lang/messages_<code>.yml embarqués dans le JAR, surchargés par les fichiers du
 * dossier plugins/ChiasseBedWars/lang/. Une clé absente d'une traduction retombe
 * sur le français, puis sur le message manquant.
 *
 * <p>La langue par défaut est config.yml (language:). Chaque joueur peut choisir
 * la sienne avec /language ou le menu des langues ; ce choix est enregistré
 * dans son profil et s'applique immédiatement.</p>
 */
public final class Messages {

    private final ChiasseBedWars plugin;
    private final Map<String, String> defaults = new ConcurrentHashMap<>();
    private final Map<Language, Map<String, String>> bundles = new ConcurrentHashMap<>();
    private volatile String prefix = "&8[&c&lChiasse&f&lGames&8] &r";
    private volatile Language defaultLanguage = Language.FR;

    public Messages(ChiasseBedWars plugin) {
        this.plugin = plugin;
        registerDefaults(Map.ofEntries(
                Map.entry("prefix", "&8[&c&lChiasse&f&lGames&8] &r"),
                Map.entry("general.no-permission", "&cTu n'as pas la permission."),
                Map.entry("general.player-only", "&cCommande réservée aux joueurs."),
                Map.entry("general.unknown-player", "&cJoueur introuvable : &f{player}"),
                Map.entry("general.unknown-command", "&cCommande inconnue. &7/bw help"),
                Map.entry("general.disabled", "&cCette fonctionnalité est désactivée."),
                Map.entry("general.cooldown", "&cDoucement ! Attends encore &f{seconds}s&c."),
                Map.entry("general.confirm", "&eClique à nouveau pour confirmer."),
                Map.entry("general.loading", "&7Chargement..."),
                Map.entry("general.error", "&cUne erreur est survenue. L'incident a été journalisé."),
                Map.entry("modes.title", "&8Modes de jeu"),
                Map.entry("general.back", "&7Retour"),
                Map.entry("general.close", "&cFermer"),
                Map.entry("general.yes", "&aOui"),
                Map.entry("general.no", "&cNon"),
                Map.entry("general.none", "&7Aucun"),
                Map.entry("language.menu-title", "&8&lLangues &7- &cChiasseGames"),
                Map.entry("language.current", "&aLangue actuelle"),
                Map.entry("language.click", "&eClique pour jouer dans cette langue"),
                Map.entry("language.server-default", "&7Langue par défaut du serveur : &f{language}"),
                Map.entry("language.set", "&aLangue définie : &f{language}"),
                Map.entry("language.set-server", "&aLangue par défaut du serveur : &f{language}"),
                Map.entry("language.unknown", "&cLangue inconnue : &f{code}&c. Choix : &ffr, en, de, es, it, ru"),
                Map.entry("language.help", "&e/language [fr|en|de|es|it|ru] &8- &7choisir sa langue"),
                Map.entry("bw.help", String.join("\n",
                        "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
                        "&e/bw join <solo|duo|trio|squad> [classé] &8- &7rejoindre une file",
                        "&e/bw leave &8- &7quitter la file ou la partie",
                        "&e/bw vote [thème] &8- &7voter pour la map",
                        "&e/bw stats [joueur] &8- &7statistiques",
                        "&e/bw top [wins|kills|beds|rating] &8- &7classement",
                        "&e/bw challenges &8- &7défis quotidiens et hebdomadaires",
                        "&e/bw cosmetics &8- &7effets d'élimination et animations",
                        "&e/bw friends | /friend &8- &7amis",
                        "&e/bw party &8- &7gérer sa party",
                        "&e/bw guild &8- &7gérer sa guilde",
                        "&e/bw private &8- &7partie privée / presets",
                        "&e/bw train &8- &7mode entraînement",
                        "&e/bw replay &8- &7voir ses replays",
                        "&e/bw season &8- &7saison classée en cours",
                        "&e/language &8- &7choisir sa langue",
                        "&e/bugreport <bug> &8- &7signaler un bug")),
                Map.entry("bw.help-admin",
                        "&cAdmin &8: &e/bw admin&7, &e/bw status&7, &e/bw bugs&7, &e/bw arena&7, &e/bw map&7, &e/bw debug")
        ));
        reload();
    }

    public void registerDefaults(Map<String, String> values) {
        defaults.putAll(values);
    }

    public void reload() {
        defaultLanguage = Language.parse(plugin.config().string("language", "fr"), Language.FR);
        FileConfiguration file = plugin.config().rawMessages();
        String custom = file != null ? file.getString("prefix", null) : null;
        prefix = Text.color(custom != null ? custom : defaults.getOrDefault("prefix", ""));
        bundles.clear();
        for (Language language : Language.values()) {
            bundles.put(language, loadBundle(language));
        }
    }

    /** Charge le fichier embarqué puis sa surcharge éventuelle dans le dossier de données. */
    private Map<String, String> loadBundle(Language language) {
        Map<String, String> values = new LinkedHashMap<>();
        String name = "lang/messages_" + language.code() + ".yml";
        if (plugin.getResource(name) != null) {
            try (InputStream stream = plugin.getResource(name)) {
                readInto(values, stream);
            } catch (IOException exception) {
                plugin.getLogger().warning("Traduction illisible : " + name + " (" + exception.getMessage() + ")");
            }
            // Copie initiale pour permettre la surcharge sans écraser les modifications.
            File copy = new File(plugin.getDataFolder(), name);
            if (!copy.isFile()) {
                try {
                    plugin.saveResource(name, false);
                } catch (IllegalArgumentException ignored) {
                    // ressource absente : sans conséquence
                }
            }
        }
        File override = new File(plugin.getDataFolder(), name);
        if (override.isFile()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(override);
            readInto(values, yaml);
        }
        return values;
    }

    private static void readInto(Map<String, String> values, InputStream stream) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                new InputStreamReader(stream, StandardCharsets.UTF_8));
        readInto(values, yaml);
    }

    private static void readInto(Map<String, String> values, YamlConfiguration yaml) {
        for (String key : yaml.getKeys(true)) {
            String value = yaml.isString(key) ? yaml.getString(key) : null;
            if (value != null) {
                values.put(key, value);
            }
        }
    }

    public Language defaultLanguage() {
        return defaultLanguage;
    }

    public List<Language> languages() {
        return List.of(Language.values());
    }

    public boolean hasTranslation(Language language, String key) {
        Map<String, String> bundle = bundles.get(language);
        return bundle != null && bundle.containsKey(key);
    }

    public String prefix() {
        return prefix;
    }

    /** Traduction si elle existe, sinon le libelle fourni par l'appelant. */
    public String translatedOr(Language language, String key, String fallback) {
        return hasTranslation(language, key) ? get(language, key) : fallback;
    }

    /** Nom du mode de jeu traduit (repli sur le libelle de l'enum). */
    public String modeName(Language language, GameModeType mode) {
        if (mode == null) {
            return "";
        }
        return translatedOr(language, "gui.mode." + mode.name().toLowerCase(Locale.ROOT), mode.display());
    }

    // ------------------------------------------------------------------
    // Résolution
    // ------------------------------------------------------------------

    public String raw(String key) {
        return raw(defaultLanguage, key);
    }

    public String raw(Language language, String key) {
        Language target = language == null ? defaultLanguage : language;
        if (target == defaultLanguage) {
            FileConfiguration file = plugin.config().rawMessages();
            String legacy = file != null && file.isString(key) ? file.getString(key) : null;
            if (legacy != null) {
                return Text.color(legacy);
            }
        }
        Map<String, String> bundle = bundles.get(target);
        String translated = bundle != null ? bundle.get(key) : null;
        if (translated != null) {
            return Text.color(translated);
        }
        if (target != defaultLanguage) {
            return raw(defaultLanguage, key);
        }
        String value = defaults.get(key);
        if (value == null) {
            return "&c<message manquant: " + key + ">";
        }
        return Text.color(value);
    }

    public String get(String key, Object... placeholders) {
        return get(defaultLanguage, key, placeholders);
    }

    public String get(Language language, String key, Object... placeholders) {
        return apply(raw(language, key), placeholders);
    }

    public String prefixed(String key, Object... placeholders) {
        return prefix + get(key, placeholders);
    }

    public String prefixed(Language language, String key, Object... placeholders) {
        return prefix + get(language, key, placeholders);
    }

    private static String apply(String value, Object... placeholders) {
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            String name = String.valueOf(placeholders[i]);
            String replacement = placeholders[i + 1] == null ? "" : String.valueOf(placeholders[i + 1]);
            value = value.replace("{" + name + "}", replacement);
            value = value.replace("%" + name + "%", replacement);
        }
        // Les valeurs peuvent contenir des codes couleur (&a, &7...) : on les
        // traduit apres substitution, sinon ils s'affichent en clair.
        return Text.color(value);
    }

    // ------------------------------------------------------------------
    // Envois
    // ------------------------------------------------------------------

    public Language languageOf(CommandSender sender) {
        if (sender instanceof Player player) {
            return languageOf(player.getUniqueId(), player.getName());
        }
        return defaultLanguage;
    }

    public Language languageOf(UUID id, String name) {
        if (id == null) {
            return defaultLanguage;
        }
        try {
            if (plugin.profiles() == null) {
                return defaultLanguage;
            }
            PlayerProfile profile = plugin.profiles().get(id, name);
            if (profile == null || profile.settings == null || profile.settings.language == null
                    || profile.settings.language.isBlank()) {
                return defaultLanguage;
            }
            Language chosen = Language.parse(profile.settings.language, null);
            return chosen == null ? defaultLanguage : chosen;
        } catch (Throwable ignored) {
            return defaultLanguage;
        }
    }

    public void send(CommandSender to, String key, Object... placeholders) {
        if (to == null) {
            return;
        }
        send(languageOf(to), to, key, placeholders);
    }

    public void send(Language language, CommandSender to, String key, Object... placeholders) {
        if (to == null) {
            return;
        }
        String message = get(language, key, placeholders);
        if (message.isBlank()) {
            return;
        }
        to.sendMessage(prefix + message);
    }

    public void sendRaw(CommandSender to, String message, Object... placeholders) {
        if (to == null) {
            return;
        }
        String msg = Text.color(message);
        to.sendMessage(apply(msg, placeholders));
    }

    public void sendList(CommandSender to, String key) {
        if (to == null) {
            return;
        }
        Language language = languageOf(to);
        for (String line : raw(language, key).split("\\n")) {
            to.sendMessage(Text.color(line));
        }
    }

    public List<String> lore(String key, Object... placeholders) {
        List<String> out = new ArrayList<>();
        for (String line : get(key, placeholders).split("\\n")) {
            out.add(line);
        }
        return out;
    }

    public List<String> lore(Language language, String key, Object... placeholders) {
        List<String> out = new ArrayList<>();
        for (String line : get(language, key, placeholders).split("\\n")) {
            out.add(line);
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Choix de langue
    // ------------------------------------------------------------------

    /** Enregistre la langue d'un joueur et confirme dans cette langue. */
    public void setLanguage(Player player, Language language) {
        if (player == null || language == null) {
            return;
        }
        boolean saved = false;
        try {
            if (plugin.profiles() != null) {
                PlayerProfile profile = plugin.profiles().get(player.getUniqueId(), player.getName());
                if (profile != null) {
                    profile.settings.language = language.code();
                    plugin.profiles().save(profile);
                    saved = true;
                }
            }
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Langue non sauvegardée pour " + player.getName()
                    + " : " + throwable.getMessage());
        }
        if (saved) {
            send(language, player, "language.set", "language", language.display());
            refreshLobbyBar(player);
        } else {
            send(language, player, "general.error");
        }
    }

    /** Redonne la hotbar du lobby pour que ses noms suivent la nouvelle langue. */
    private void refreshLobbyBar(Player player) {
        try {
            if (plugin.core() != null && plugin.core().lobby() != null
                    && plugin.core().lobby().inLobby(player)) {
                fr.chiasse.bedwars.lobby.LobbyItems.give(player);
            }
        } catch (Throwable throwable) {
            plugin.getLogger().fine("Hotbar non rafraichie pour " + player.getName()
                    + " : " + throwable.getMessage());
        }
    }

    /** Change la langue par défaut du serveur et l'écrit dans config.yml. */
    public boolean setDefaultLanguage(Language language) {
        if (language == null) {
            return false;
        }
        try {
            plugin.config().root().set("language", language.code());
            plugin.saveConfig();
            reload();
            return true;
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Langue par défaut non enregistrée : " + throwable.getMessage());
            return false;
        }
    }

    public static String lower(String input) {
        return input == null ? "" : input.toLowerCase(Locale.ROOT);
    }
}
