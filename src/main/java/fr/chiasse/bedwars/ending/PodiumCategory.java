package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.core.Messages;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Catégorie du podium : un intitulé, une icône et une mesure sur les résultats.
 * La liste utilisée par la cérémonie est configurable.
 *
 * <p>Les textes affichés passent par les clés {@code gui.ending.category.<clé>.*}
 * afin d'être traduits dans la langue de chaque spectateur ; {@link #title()} et
 * {@link #unit()} restent les libellés français de secours.</p>
 */
public final class PodiumCategory {

    private final String key;
    private final String title;
    private final String iconName;
    private final Material icon;
    private final ToIntFunction<PlayerResult> metric;
    private final String unit;

    public PodiumCategory(String key, String title, Material icon, ToIntFunction<PlayerResult> metric, String unit) {
        this.key = key;
        this.title = title;
        this.iconName = title;
        this.icon = icon;
        this.metric = metric;
        this.unit = unit;
    }

    public String key() {
        return key;
    }

    public String title() {
        return title;
    }

    /** Clé de traduction de l'intitulé de la catégorie. */
    public String titleKey() {
        return "gui.ending.category." + key + ".title";
    }

    /** Clé de traduction de l'unité affichée. */
    public String unitKey() {
        return "gui.ending.category." + key + ".unit";
    }

    public String iconName() {
        return iconName;
    }

    public Material icon() {
        return icon;
    }

    public String unit() {
        return unit;
    }

    public int value(PlayerResult result) {
        return result == null ? 0 : metric.applyAsInt(result);
    }

    public PlayerResult best(GameSummary summary) {
        if (summary == null || summary.players == null || summary.players.isEmpty()) {
            return null;
        }
        PlayerResult best = null;
        int bestValue = Integer.MIN_VALUE;
        for (PlayerResult result : summary.players) {
            if (result == null || !result.participated) {
                continue;
            }
            int value = metric.applyAsInt(result);
            if (best == null || value > bestValue) {
                best = result;
                bestValue = value;
            }
        }
        return best;
    }

    /** Lore traduite dans la langue demandée. */
    public List<String> lore(GameSummary summary, Messages messages, Language language) {
        List<String> lore = new ArrayList<>();
        PlayerResult best = best(summary);
        if (best == null || value(best) <= 0) {
            lore.add(messages.get(language, "gui.ending.category.none"));
            lore.add(messages.get(language, "gui.ending.category.dash"));
            return lore;
        }
        lore.add(messages.get(language, "gui.ending.category.player",
                "player", best.name == null
                        ? messages.get(language, "gui.ending.category.unknown")
                        : best.name));
        lore.add(messages.get(language, "gui.ending.category.value",
                "unit", messages.get(language, unitKey()),
                "value", value(best)));
        if (best.team != null) {
            lore.add(messages.get(language, "gui.common.team",
                    "team", fr.chiasse.bedwars.model.TeamColor.parse(best.team).colored()));
        }
        return lore;
    }

    public static List<PodiumCategory> defaults() {
        List<PodiumCategory> categories = new ArrayList<>();
        categories.add(new PodiumCategory("best_player", "Meilleur joueur", Material.DIAMOND_SWORD,
                PlayerResult::score, "Score"));
        categories.add(new PodiumCategory("beds", "Lits détruits", Material.RED_BED,
                result -> result.bedsBroken, "Lits"));
        categories.add(new PodiumCategory("kills", "Éliminations", Material.IRON_SWORD,
                result -> result.kills, "Éliminations"));
        categories.add(new PodiumCategory("resources", "Ressources", Material.DIAMOND,
                result -> result.resources, "Ressources"));
        return categories;
    }
}
