package fr.chiasse.bedwars.challenges;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Définit les pools de défis et leur sélection déterministe par période.
 */
public final class ChallengeRegistry {

    public record Template(String id, String metric, String display, String description,
                           int target, long xp, long coins, Material icon) {
    }

    public static final List<Template> DAILY_POOL = List.of(
            new Template("bed_1", "bed_break", "Briseur de lits", "Détruire 1 lit ennemi.", 1, 150, 80, Material.RED_BED),
            new Template("win_1", "win", "Première de la journée", "Remporter 1 partie.", 1, 200, 100, Material.GOLDEN_APPLE),
            new Template("kill_5", "kill", "Chasseur", "Éliminer 5 adversaires.", 5, 180, 90, Material.IRON_SWORD),
            new Template("resource_32", "resource", "Collectionneur", "Collecter 32 ressources.", 32, 120, 60, Material.IRON_INGOT),
            new Template("final_2", "final_kill", "Exécuteur", "Réaliser 2 éliminations finales.", 2, 220, 110, Material.DIAMOND_SWORD),
            new Template("games_3", "games", "Habitué", "Jouer 3 parties.", 3, 100, 50, Material.CLOCK),
            new Template("party_1", "party_game", "Esprit d'équipe", "Jouer 1 partie en party.", 1, 160, 80, Material.SHIELD)
    );

    public static final List<Template> WEEKLY_POOL = List.of(
            new Template("beds_10", "bed_break", "Démolisseur", "Détruire 10 lits.", 10, 900, 450, Material.DIAMOND_PICKAXE),
            new Template("wins_5", "win", "Série hebdomadaire", "Remporter 5 parties.", 5, 1000, 500, Material.NETHER_STAR),
            new Template("kills_40", "kill", "Machine à tuer", "Éliminer 40 adversaires.", 40, 850, 420, Material.DIAMOND_SWORD),
            new Template("resource_300", "resource", "Économe", "Collecter 300 ressources.", 300, 700, 350, Material.GOLD_INGOT),
            new Template("final_15", "final_kill", "Juge final", "Réaliser 15 éliminations finales.", 15, 950, 480, Material.EMERALD)
    );

    private ChallengeRegistry() {
    }

    public static List<Challenge> daily(String periodKey, int count) {
        return select(DAILY_POOL, count, periodKey, false);
    }

    public static List<Challenge> weekly(String periodKey, int count) {
        return select(WEEKLY_POOL, count, periodKey, true);
    }

    private static List<Challenge> select(List<Template> pool, int count, String periodKey, boolean weekly) {
        List<Template> copy = new ArrayList<>(pool);
        long seed = (periodKey + (weekly ? "|w" : "|d")).hashCode() * 31L + 17L;
        Collections.shuffle(copy, new Random(seed));
        List<Challenge> result = new ArrayList<>();
        for (int i = 0; i < Math.min(count, copy.size()); i++) {
            Template template = copy.get(i);
            result.add(new Challenge(template.id(), template.metric(), template.display(), template.description(),
                    template.target(), template.xp(), template.coins(), weekly, template.icon(), periodKey));
        }
        return result;
    }
}
