package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hologrammes multi-lignes en TextDisplay, avec rotation de contenu.
 */
public final class HologramManager {

    private static final double LINE_SPACING = 0.28;

    private final ChiasseBedWars plugin;
    private final World world;
    private final Map<String, List<TextDisplay>> holograms = new LinkedHashMap<>();
    private final Map<String, Location> anchors = new HashMap<>();
    private final List<String> announcements = new ArrayList<>();
    private int rotationIndex;

    public HologramManager(ChiasseBedWars plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        List<String> configured = plugin.config().stringList("lobby.announcements");
        if (configured != null && !configured.isEmpty()) {
            announcements.addAll(configured);
        } else {
            announcements.add("&eBienvenue sur &cChiasseBedWars &e!");
            announcements.add("&7Rejoins une file avec la &eboussole&7.");
            announcements.add("&7Vote pour ta map avant le lancement.");
            announcements.add("&7Utilise &e/bugreport <bug> &7pour signaler un problème.");
            announcements.add("&7Gagne de l'XP et débloque des cosmétiques.");
        }
    }

    public void create(String id, Location base, List<String> lines) {
        remove(id);
        anchors.put(id, base.clone());
        List<TextDisplay> displays = new ArrayList<>();
        Location cursor = base.clone();
        for (int i = 0; i < lines.size(); i++) {
            final int index = i;
            TextDisplay display = world.spawn(cursor, TextDisplay.class, entity -> {
                entity.setBillboard(Display.Billboard.CENTER);
                entity.setSeeThrough(true);
                entity.setShadowed(false);
                entity.setDefaultBackground(false);
                entity.setBackgroundColor(Color.fromARGB(0x38000000));
                entity.setPersistent(true);
                entity.setInvulnerable(true);
                entity.setGravity(false);
                entity.setViewRange(1.4f);
                entity.text(Text.c(lines.get(index)));
            });
            displays.add(display);
            cursor = cursor.clone().add(0, -LINE_SPACING, 0);
        }
        holograms.put(id, displays);
    }

    public void setLines(String id, List<String> lines) {
        List<TextDisplay> displays = holograms.get(id);
        if (displays == null) {
            return;
        }
        for (int i = 0; i < displays.size(); i++) {
            TextDisplay display = displays.get(i);
            if (display == null || !display.isValid()) {
                continue;
            }
            display.text(Text.c(i < lines.size() ? lines.get(i) : " "));
        }
    }

    public void remove(String id) {
        List<TextDisplay> displays = holograms.remove(id);
        anchors.remove(id);
        if (displays != null) {
            for (TextDisplay display : displays) {
                if (display != null) {
                    display.remove();
                }
            }
        }
    }

    public void removeAll() {
        for (String id : new ArrayList<>(holograms.keySet())) {
            remove(id);
        }
    }

    /** Contenu principal du lobby, rafraichi regulierement. */
    public void refreshMain() {
        BwApi api = Services.ready() ? Services.api() : null;
        int online = plugin.getServer().getOnlinePlayers().size();
        int waiting = api == null || api.queues() == null ? 0 : api.queues().totalWaiting();
        int games = api == null || api.games() == null ? 0 : api.games().count();
        int maps = api == null || api.maps() == null ? 0 : api.maps().templates().size();

        List<String> lines = new ArrayList<>();
        lines.add("&c&lCHIASSE &f&lBEDWARS");
        lines.add("&7Le BedWars nouvelle génération");
        lines.add("");
        lines.add("&fJoueurs en ligne &8» &a" + online);
        lines.add("&fEn attente &8» &e" + waiting);
        lines.add("&fParties en cours &8» &c" + games);
        lines.add("&fMaps disponibles &8» &b" + maps);
        if (!holograms.containsKey("main")) {
            create("main", new Location(world, 0.5, LobbyLayout.FLOOR_Y + 6.5, 0.5), lines);
        } else {
            setLines("main", lines);
        }
    }

    public void refreshLeaderboard() {
        BwApi api = Services.ready() ? Services.api() : null;
        List<String> lines = new ArrayList<>();
        lines.add("&6&lTOP JOUEURS");
        if (api == null || api.stats() == null) {
            lines.add("&7Indisponible");
        } else {
            List<PlayerProfile> top = api.stats().leaderboard("wins", 5);
            if (top.isEmpty()) {
                lines.add("&7Aucune partie jouée");
            } else {
                for (int i = 0; i < top.size(); i++) {
                    PlayerProfile profile = top.get(i);
                    lines.add("&e#" + (i + 1) + " &f" + profile.nameOrUnknown() + " &8- &a"
                            + profile.stats.wins + " victoires");
                }
            }
        }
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

        String announcementText = announcements.isEmpty()
                ? "&7Bienvenue sur ChiasseBedWars !"
                : announcements.get(rotationIndex % announcements.size());
        List<String> announcement = new ArrayList<>();
        announcement.add("&e&lANNONCES");
        announcement.add(announcementText);
        if (!holograms.containsKey("announcements")) {
            create("announcements", new Location(world, -6.5, LobbyLayout.FLOOR_Y + 5.2, 10.5), announcement);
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
            List<String> lines = new ArrayList<>();
            lines.add("&d&lTON PROFIL");
            lines.add("&fNiveau &8» &e" + profile.level);
            lines.add("&fVictoires &8» &a" + profile.stats.wins);
            lines.add("&fKills &8» &c" + profile.stats.kills);
            lines.add("&fLits détruits &8» &b" + profile.stats.bedsBroken);
            if (!holograms.containsKey("personal")) {
                create("personal", new Location(world, 6.5, LobbyLayout.FLOOR_Y + 5.2, 10.5), lines);
            } else {
                setLines("personal", lines);
            }
        }
        rotationIndex++;
    }

    public List<String> announcements() {
        return announcements;
    }

    public Map<String, List<TextDisplay>> all() {
        return holograms;
    }
}
