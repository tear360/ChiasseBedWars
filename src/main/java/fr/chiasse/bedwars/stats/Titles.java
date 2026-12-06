package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.data.PlayerProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * Titres débloquables par niveau, stockés dans les cosmétiques du profil.
 */
public final class Titles {

    public record Title(String name, int level, String color, String description) {
    }

    public static final List<Title> ALL = List.of(
            new Title("Recrue", 1, "&7", "Le point de départ de toute légende."),
            new Title("Soldat", 5, "&f", "Tu sais déjà tenir une épée."),
            new Title("Guerrier", 10, "&a", "Les lits tremblent sur ton passage."),
            new Title("Vétéran", 20, "&e", "Tu as survécu à cent batailles."),
            new Title("Champion", 30, "&6", "Le lobby te connaît par ton nom."),
            new Title("Légende", 50, "&c", "Ton nom résonne dans chaque arène."),
            new Title("Mythe", 75, "&5", "Les nouveaux joueurs racontent ton histoire."),
            new Title("Divinité", 100, "&4&l", "Au-delà du classement.")
    );

    private Titles() {
    }

    public static Title byName(String name) {
        if (name == null) {
            return null;
        }
        for (Title title : ALL) {
            if (title.name().equalsIgnoreCase(name)) {
                return title;
            }
        }
        return null;
    }

    /** Débloque les titres atteints et sélectionne automatiquement le meilleur. */
    public static void refresh(PlayerProfile profile) {
        if (profile == null) {
            return;
        }
        Title best = null;
        for (Title title : ALL) {
            if (profile.level >= title.level()) {
                profile.cosmetics.unlock("title:" + title.name().toLowerCase());
                if (best == null || title.level() >= best.level()) {
                    best = title;
                }
            }
        }
        if (best != null && (profile.title == null || profile.title.equals("NONE"))) {
            profile.title = best.name();
        }
    }

    /** Clé de traduction du titre, stable même si le nom change de langue. */
    public static String key(String name) {
        Title title = byName(name);
        return title == null ? null : "gui.stats.title-name." + title.level();
    }

    public static String display(String name) {
        Title title = byName(name);
        if (title == null) {
            return "&7Aucun";
        }
        return title.color() + title.name();
    }

    public static List<String> available(PlayerProfile profile) {
        List<String> lines = new ArrayList<>();
        for (Title title : ALL) {
            boolean unlocked = profile.cosmetics.unlocked("title:" + title.name().toLowerCase());
            lines.add((unlocked ? "&a" : "&c") + title.name() + " &7(Nv." + title.level() + ")");
        }
        return lines;
    }
}
