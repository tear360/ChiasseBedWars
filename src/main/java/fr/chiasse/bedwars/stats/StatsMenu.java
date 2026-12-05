package fr.chiasse.bedwars.stats;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.RatedTier;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fiche de statistiques d'un joueur.
 */
public final class StatsMenu extends Menu {

    private final StatsServiceImpl stats;
    private final PlayerProfile target;

    public StatsMenu(ChiasseBedWars plugin, StatsServiceImpl stats, PlayerProfile target) {
        super(plugin, "&8» &eStatistiques &8· &f" + (target == null ? "?" : target.nameOrUnknown()), 6);
        this.stats = stats;
        this.target = target;
    }

    @Override
    public void build(Player viewer) {
        if (target == null) {
            set(22, Items.make(Material.BARRIER, "&cProfil introuvable"));
            return;
        }
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");

        UUID id = target.id();
        List<String> headLore = new ArrayList<>();
        headLore.add("&7Titre : " + Titles.display(target.title));
        headLore.add("&7Niveau &e" + target.level + " &8(" + ProgressionUtil.formatCoins(target.xp) + " XP)");
        headLore.add("&7Progression : " + ProgressionUtil.progressBar(target, 20));
        headLore.add("&7Encore &b" + ProgressionUtil.formatCoins(ProgressionUtil.xpToNextLevel(target)) + " XP &7pour le niveau " + (target.level + 1));
        headLore.add("&7Pièces : &6" + ProgressionUtil.formatCoins(target.coins));
        headLore.add("");
        headLore.add("&7Temps de jeu : &f" + TimeUtil.duration(target.stats.playtimeSeconds));
        set(4, Items.head(id, "&e" + target.nameOrUnknown(), headLore));

        set(19, Items.make(Material.GOLDEN_APPLE, "&6Victoires",
                "&7Parties jouées : &f" + target.stats.games,
                "&7Victoires : &a" + target.stats.wins,
                "&7Défaites : &c" + target.stats.losses,
                "&7Taux de victoire : &e" + String.format("%.1f", target.stats.winRate()) + "%"));
        set(20, Items.make(Material.IRON_SWORD, "&cCombat",
                "&7Éliminations : &f" + target.stats.kills,
                "&7Morts : &f" + target.stats.deaths,
                "&7Ratio K/D : &e" + String.format("%.2f", target.stats.kd()),
                "&7Éliminations finales : &f" + target.stats.finalKills));
        set(21, Items.make(Material.RED_BED, "&dLits",
                "&7Lits détruits : &f" + target.stats.bedsBroken,
                "&7Lits perdus : &f" + target.stats.bedsLost,
                "&7Ressources collectées : &f" + target.stats.resourcesCollected));
        set(22, Items.make(Material.DIAMOND, "&bRessources &7& Classement",
                "&7Points classés : &f" + target.rated.rating,
                "&7Division : " + RatedTier.of(target.rated.rating).colored(),
                "&7Saison : &f" + target.rated.season,
                "&7Placement : &f" + target.rated.placementGames + " partie(s) restante(s)",
                "&7Bilan classé : &a" + target.rated.wins + "V &c" + target.rated.losses + "D"));
        set(23, Items.make(Material.BLAZE_POWDER, "&6Séries",
                "&7Série actuelle : &e" + target.stats.currentWinStreak,
                "&7Meilleure série : &6" + target.stats.bestWinStreak));
        set(24, Items.make(Material.CLOCK, "&7Divers",
                "&7Dégâts infligés : &f" + target.stats.damageDealt,
                "&7Blocs placés : &f" + target.stats.blocksPlaced,
                "&7Succès : &f" + target.achievements.size() + "&7/&f" + AchievementRegistry.ALL.size()));

        set(48, Items.make(Material.NETHER_STAR, "&6Classements",
                "&7Voir les meilleurs joueurs."), player -> openLeaderboard(player));
        set(49, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
        set(50, Items.make(Material.BOOK, "&aSuccès",
                "&7Consulter les succès débloqués.",
                "&a" + target.achievements.size() + " &7débloqués"), player -> openAchievements(player));
        set(45, Items.make(Material.ARROW, "&7Retour"), player -> plugin.menus().back(player));
    }

    private void openLeaderboard(Player player) {
        new LeaderboardMenu(plugin, stats).open(player);
    }

    private void openAchievements(Player player) {
        new AchievementsMenu(plugin, target).open(player);
    }
}
