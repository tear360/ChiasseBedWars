package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.core.Messages;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hologrammes multi-lignes en TextDisplay, avec rotation de contenu.
 *
 * <p>Un hologramme est créé en une variante par langue du serveur. Chaque joueur
 * ne voit que la variante de sa langue : les autres lui sont masquées avec
 * {@code Player#hideEntity}, ce qui permet un affichage réellement traduit sans
 * dupliquer la logique métier.</p>
 */
public final class HologramManager {

    private static final double LINE_SPACING = 0.28;

    private final ChiasseBedWars plugin;
    private final World world;
    private final Map<String, Map<Language, List<TextDisplay>>> holograms = new LinkedHashMap<>();
    private final Map<String, Location> anchors = new HashMap<>();
    private final List<String> announcements = new ArrayList<>();
    private int rotationIndex;

    public HologramManager(ChiasseBedWars plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        List<String> configured = plugin.config().stringList("lobby.announcements");
        if (configured != null && !configured.isEmpty()) {
            announcements.addAll(configured);
        }
    }

    private Messages messages() {
        return plugin.messages();
    }

    private Language fallbackLanguage() {
        return messages().defaultLanguage();
    }

    private List<String> linesFor(Map<Language, List<String>> lines, Language language) {
        List<String> localized = lines.get(language);
        if (localized != null) {
            return localized;
        }
        List<String> fallback = lines.get(fallbackLanguage());
        return fallback == null ? List.of() : fallback;
    }

    /** Crée (ou remplace) un hologramme avec une variante par langue. */
    public void create(String id, Location base, Map<Language, List<String>> lines) {
        remove(id);
        anchors.put(id, base.clone());
        Map<Language, List<TextDisplay>> byLanguage = new EnumMap<>(Language.class);
        for (Language language : Language.values()) {
            List<String> text = linesFor(lines, language);
            List<TextDisplay> displays = new ArrayList<>();
            Location cursor = base.clone();
            for (int i = 0; i < text.size(); i++) {
                final String line = text.get(i);
                TextDisplay display = world.spawn(cursor, TextDisplay.class, entity -> {
                    // Personne ne voit la variante par defaut : seul le joueur
                    // dont la langue correspond la recoit via showEntity.
                    entity.setVisibleByDefault(false);
                    entity.setBillboard(Display.Billboard.CENTER);
                    entity.setSeeThrough(true);
                    entity.setShadowed(false);
                    entity.setDefaultBackground(false);
                    entity.setBackgroundColor(Color.fromARGB(0x38000000));
                    entity.setPersistent(true);
                    entity.setInvulnerable(true);
                    entity.setGravity(false);
                    entity.setViewRange(1.4f);
                    entity.text(Text.c(line));
                });
                displays.add(display);
                cursor = cursor.clone().add(0, -LINE_SPACING, 0);
            }
            byLanguage.put(language, displays);
        }
        holograms.put(id, byLanguage);
        applyVisibilityAll();
    }

    /** Met à jour le contenu de chaque variante de langue. */
    public void setLines(String id, Map<Language, List<String>> lines) {
        Map<Language, List<TextDisplay>> byLanguage = holograms.get(id);
        if (byLanguage == null) {
            return;
        }
        for (Map.Entry<Language, List<TextDisplay>> entry : byLanguage.entrySet()) {
            List<String> text = linesFor(lines, entry.getKey());
            List<TextDisplay> displays = entry.getValue();
            for (int i = 0; i < displays.size(); i++) {
                TextDisplay display = displays.get(i);
                if (display == null || !display.isValid()) {
                    continue;
                }
                String line = i < text.size() ? text.get(i) : " ";
                display.text(Text.c(line));
            }
        }
    }

    /** Adapte les hologrammes visibles à la langue du joueur. */
    public void applyVisibility(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        Language language = messages().languageOf(player);
        for (Map<Language, List<TextDisplay>> byLanguage : holograms.values()) {
            for (Map.Entry<Language, List<TextDisplay>> entry : byLanguage.entrySet()) {
                boolean visible = entry.getKey() == language;
                for (TextDisplay display : entry.getValue()) {
                    if (display == null || !display.isValid()) {
                        continue;
                    }
                    if (visible) {
                        player.showEntity(plugin, display);
                    } else {
                        player.hideEntity(plugin, display);
                    }
                }
            }
        }
    }

    public void applyVisibilityAll() {
        for (Player player : world.getPlayers()) {
            applyVisibility(player);
        }
    }

    public void remove(String id) {
        Map<Language, List<TextDisplay>> byLanguage = holograms.remove(id);
        anchors.remove(id);
        if (byLanguage != null) {
            for (List<TextDisplay> displays : byLanguage.values()) {
                for (TextDisplay display : displays) {
                    if (display != null) {
                        display.remove();
                    }
                }
            }
        }
    }

    public void removeAll() {
        for (String id : new ArrayList<>(holograms.keySet())) {
            remove(id);
        }
    }

    /**
     * Supprime les TextDisplay restes dans le monde apres un arret brutal.
     * Le monde du lobby est dedie : aucun autre hologramme ne doit y survivre.
     */
    public void purgeLegacy() {
        for (org.bukkit.entity.Entity entity : new ArrayList<>(world.getEntities())) {
            if (entity instanceof TextDisplay) {
                entity.remove();
            }
        }
    }

    /** Toutes les files : BedWars, SheepWars, BlockSumo et Bomberman. */
    private int waitingEverywhere(BwApi api) {
        int total = api == null || api.queues() == null ? 0 : api.queues().totalWaiting();
        if (plugin.blockSumo() != null) {
            total += plugin.blockSumo().waiting();
        }
        if (plugin.bomberman() != null) {
            total += plugin.bomberman().waiting();
        }
        if (plugin.sheepWars() != null) {
            total += plugin.sheepWars().waiting();
        }
        return total;
    }

    /** Contenu principal du lobby, rafraichi regulierement. */
    public void refreshMain() {
        BwApi api = Services.ready() ? Services.api() : null;
        int online = plugin.getServer().getOnlinePlayers().size();
        int waiting = waitingEverywhere(api);
        int games = api == null || api.games() == null ? 0 : api.games().count();
        int maps = api == null || api.maps() == null ? 0 : api.maps().templates().size();

        Map<Language, List<String>> lines = localized(language -> {
            Messages msg = messages();
            List<String> list = new ArrayList<>();
            list.add(msg.get(language, "gui.hologram.main.title"));
            list.add(msg.get(language, "gui.hologram.main.subtitle"));
            list.add("");
            list.add(msg.get(language, "gui.hologram.main.online", "count", online));
            list.add(msg.get(language, "gui.hologram.main.waiting", "count", waiting));
            list.add(msg.get(language, "gui.hologram.main.games", "count", games));
            list.add(msg.get(language, "gui.hologram.main.maps", "count", maps));
            return list;
        });
        if (!holograms.containsKey("main")) {
            create("main", new Location(world, 0.5, LobbyLayout.FLOOR_Y + 9.5, 0.5), lines);
        } else {
            setLines("main", lines);
        }

        // Repères de la place : accueil au-dessus du spawn et nom au-dessus de
        // la porte sud (la seule des quatre portes qui porte un nom).
        if (!holograms.containsKey("spawn")) {
            create("spawn", new Location(world, 0.5, LobbyLayout.FLOOR_Y + 4.2, 0.5), localized(language -> List.of(
                    messages().get(language, "gui.hologram.spawn.title"),
                    messages().get(language, "gui.hologram.spawn.subtitle"))));
        }
        if (!holograms.containsKey("castle-gate")) {
            create("castle-gate", new Location(world, 0.5, LobbyLayout.FLOOR_Y + 5.5,
                            LobbyLayout.GATE_DISTANCE + 0.5), localized(language -> List.of(
                    messages().get(language, "gui.hologram.gate.title"),
                    messages().get(language, "gui.hologram.gate.subtitle"))));
        }
    }

    public void refreshLeaderboard() {
        BwApi api = Services.ready() ? Services.api() : null;
        List<PlayerProfile> top = api == null || api.stats() == null ? List.of() : api.stats().leaderboard("wins", 5);
        Map<Language, List<String>> lines = localized(language -> {
            Messages msg = messages();
            List<String> list = new ArrayList<>();
            list.add(msg.get(language, "gui.hologram.leaderboard.title"));
            if (api == null || api.stats() == null) {
                list.add(msg.get(language, "gui.hologram.leaderboard.unavailable"));
            } else if (top.isEmpty()) {
                list.add(msg.get(language, "gui.hologram.leaderboard.empty"));
            } else {
                for (int i = 0; i < top.size(); i++) {
                    PlayerProfile profile = top.get(i);
                    list.add(msg.get(language, "gui.hologram.leaderboard.entry",
                            "rank", i + 1,
                            "player", profile.nameOrUnknown(),
                            "wins", profile.stats.wins));
                }
            }
            return list;
        });
        if (!holograms.containsKey("leaderboard")) {
            create("leaderboard", new Location(world, LobbyLayout.PODIUM_ISLAND[0] + 0.5,
                    LobbyLayout.FLOOR_Y + 6, LobbyLayout.PODIUM_ISLAND[1] + 0.5), lines);
        } else {
            setLines("leaderboard", lines);
        }
    }

    /** Rotation des annonces et des tops. */
    public void rotate() {
        refreshMain();
        refreshLeaderboard();

        String configured = announcements.isEmpty()
                ? null
                : announcements.get(rotationIndex % announcements.size());
        Map<Language, List<String>> announcement = localized(language -> {
            Messages msg = messages();
            String text = configured;
            if (text == null) {
                text = msg.get(language, "gui.hologram.announcements."
                        + (rotationIndex % 5 + 1));
            }
            return List.of(msg.get(language, "gui.hologram.announcements.title"), text);
        });
        if (!holograms.containsKey("announcements")) {
            create("announcements", new Location(world, -9.5, LobbyLayout.FLOOR_Y + 4.2, 11.5), announcement);
        } else {
            setLines("announcements", announcement);
        }

        Player viewer = null;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getWorld().equals(world)) {
                viewer = player;
                break;
            }
        }
        if (viewer != null && Services.ready()) {
            PlayerProfile profile = Services.api().profiles().get(viewer.getUniqueId(), viewer.getName());
            Map<Language, List<String>> personal = localized(language -> {
                Messages msg = messages();
                List<String> list = new ArrayList<>();
                list.add(msg.get(language, "gui.hologram.personal.title"));
                list.add(msg.get(language, "gui.hologram.personal.level", "level", profile.level));
                list.add(msg.get(language, "gui.hologram.personal.wins", "wins", profile.stats.wins));
                list.add(msg.get(language, "gui.hologram.personal.kills", "kills", profile.stats.kills));
                list.add(msg.get(language, "gui.hologram.personal.beds", "beds", profile.stats.bedsBroken));
                return list;
            });
            if (!holograms.containsKey("personal")) {
                create("personal", new Location(world, 9.5, LobbyLayout.FLOOR_Y + 4.2, 11.5), personal);
            } else {
                setLines("personal", personal);
            }
        }
        rotationIndex++;
        applyVisibilityAll();
    }

    private Map<Language, List<String>> localized(java.util.function.Function<Language, List<String>> factory) {
        Map<Language, List<String>> lines = new EnumMap<>(Language.class);
        for (Language language : Language.values()) {
            lines.put(language, factory.apply(language));
        }
        return lines;
    }

    public List<String> announcements() {
        return announcements;
    }

    public Map<String, Map<Language, List<TextDisplay>>> all() {
        return holograms;
    }
}
