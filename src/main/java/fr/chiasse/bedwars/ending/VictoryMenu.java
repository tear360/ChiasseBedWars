package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Écran de résultats détaillé : podium, statistiques, récompenses et actions.
 */
public final class VictoryMenu extends Menu {

    private static final int PAGE_SIZE = 18;
    private static final int LIST_START = 27;

    private final VictoryServiceImpl service;
    private final GameSummary summary;
    private final String gameId;
    private final UUID viewerId;
    private int page;

    public VictoryMenu(ChiasseBedWars plugin, VictoryServiceImpl service, GameSummary summary,
                       String gameId, UUID viewerId) {
        super(plugin, "&8Résultats de la partie", 6);
        this.service = service;
        this.summary = summary;
        this.gameId = gameId;
        this.viewerId = viewerId;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, "&8");

        set(4, header());
        set(8, Items.make(Material.BARRIER, "&cFermer", "&7Clique pour retourner au lobby"),
                player -> player.closeInventory());

        int[] categorySlots = {10, 12, 14, 16};
        List<PodiumCategory> categories = service.activeCategories();
        for (int i = 0; i < categories.size() && i < categorySlots.length; i++) {
            PodiumCategory category = categories.get(i);
            set(categorySlots[i], Items.make(category.icon(),
                    "&6&l" + category.title(), category.lore(summary)));
        }

        set(20, Items.make(Material.CLOCK, "&e&lDurée",
                "&7Temps de jeu : &f" + TimeUtil.duration(summary.durationSeconds()),
                "&7Fin : &f" + endReason(summary.endReason)));
        set(22, Items.make(Material.MAP, "&b&lCarte",
                "&7Arène : &f" + summary.arena,
                "&7Thème : " + summary.themeId().colored(),
                "&7Mode : &f" + summary.gameMode().display(),
                "&7Variante : " + summary.gameVariant().colored()));
        set(24, rewards());

        buildPlayerList(viewer);

        set(45, Items.make(Material.ARROW, "&7Page précédente"), player -> {
            if (page > 0) {
                page--;
                refresh(player);
            }
        });
        set(46, Items.make(Material.ARROW, "&7Page suivante"), player -> {
            if ((page + 1) * PAGE_SIZE < summary.players.size()) {
                page++;
                refresh(player);
            }
        });
        set(47, Items.make(Material.LIME_CONCRETE, "&a&lRejouer",
                "&7Relancer une partie en " + summary.gameMode().display(),
                "&7dans la file d'attente."), this::replay);
        set(48, Items.make(Material.BOOK, "&d&lReplay",
                "&7Revoir cette partie",
                "&7(parties enregistrées uniquement)."), player -> {
            player.closeInventory();
            BwApi api = api();
            if (api != null && api.replays() != null) {
                api.replays().openMenu(player);
            }
        });
        set(49, Items.make(Material.ENDER_PEARL, "&b&lRetour au lobby",
                "&7Quitter l'écran de résultats."), player -> {
            player.closeInventory();
            BwApi api = api();
            if (api != null && api.lobby() != null) {
                api.lobby().send(player);
            }
        });
        set(53, Items.make(Material.PAPER, "&7Page &f" + (page + 1) + "&7/&f" + pages(),
                "&7" + summary.players.size() + " joueur(s)"));
    }

    private ItemStack header() {
        TeamColor color = summary.winnerTeam == null ? null : TeamColor.parse(summary.winnerTeam);
        Material icon = color == null ? Material.WHITE_BANNER : color.banner();
        List<String> lore = new ArrayList<>();
        lore.add(color == null ? "&7Aucune équipe gagnante" : "&7Équipe gagnante : " + color.colored());
        lore.add("&7Durée : &f" + TimeUtil.duration(summary.durationSeconds()));
        lore.add("&7Arène : &f" + summary.arena);
        if (summary.ranked) {
            lore.add("&6Partie classée &7- saison &f" + summary.season);
        }
        lore.add("&8 ");
        lore.add("&7Joueurs : &f" + summary.players.size());
        return Items.make(icon, "&6&lVICTOIRE &8- &f" + summary.arena, lore);
    }

    private ItemStack rewards() {
        PlayerResult mine = summary.result(viewerId);
        PlayerProfile profile = profile(viewerId);
        List<String> lore = new ArrayList<>();
        long xp = mine == null ? 0 : mine.xpEarned;
        long coins = mine == null ? 0 : mine.coinsEarned;
        lore.add("&7XP gagnée : &b+" + xp);
        lore.add("&7Pièces gagnées : &6+" + coins);
        if (profile != null) {
            lore.add("&7Niveau actuel : &e" + profile.level);
            lore.add("&7XP totale : &f" + profile.xp);
            lore.add("&7Pièces : &6" + profile.coins);
            if (summary.ranked) {
                lore.add("&7Classement : " + profile.rated.tier().colored()
                        + " &8(&f" + profile.rated.rating + "&8)");
            }
            int active = 0;
            BwApi api = api();
            if (api != null && api.challenges() != null) {
                try {
                    active += api.challenges().activeDaily(viewerId).size();
                    active += api.challenges().activeWeekly(viewerId).size();
                } catch (Exception ignored) {
                    // defis indisponibles
                }
            }
            lore.add("&7Défis actifs : &f" + active + " &8(/challenges)");
            lore.add("&7Succès : &f" + profile.achievements.size());
        }
        return Items.make(Material.EXPERIENCE_BOTTLE, "&a&lRécompenses",
                lore.toArray(new String[0]));
    }

    private void buildPlayerList(Player viewer) {
        List<PlayerResult> results = new ArrayList<>(summary.players);
        results.sort((a, b) -> Integer.compare(b.score(), a.score()));
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = start + i;
            int slot = LIST_START + i;
            if (index >= results.size()) {
                set(slot, Items.make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&8"));
                continue;
            }
            PlayerResult result = results.get(index);
            TeamColor color = result.team == null ? null : TeamColor.parse(result.team);
            List<String> lore = new ArrayList<>();
            lore.add(color == null ? "&7Équipe : &f—" : "&7Équipe : " + color.colored());
            lore.add("&7Éliminations : &f" + result.kills
                    + " &8(&7finales : &f" + result.finalKills + "&8)");
            lore.add("&7Morts : &f" + result.deaths + " &8• &7K/D : &f"
                    + String.format("%.2f", result.kd()));
            lore.add("&7Lits détruits : &f" + result.bedsBroken);
            lore.add("&7Ressources : &f" + result.resources);
            lore.add("&7Dégâts : &f" + result.damageDealt);
            lore.add("&7Blocs posés : &f" + result.blocksPlaced);
            lore.add("&7XP : &b+" + result.xpEarned + " &8• &7Pièces : &6+" + result.coinsEarned);
            lore.add(result.winner ? "&a&lVICTOIRE" : "&c&lDÉFAITE");
            String name = (result.winner ? "&a✔ " : "&c✘ ")
                    + (color == null ? "&f" : color.colorCode()) + (result.name == null ? "Inconnu" : result.name);
            set(slot, Items.head(result.uuid, name, lore));
        }
        if (viewer != null && results.isEmpty()) {
            set(LIST_START + 4, Items.make(Material.BARRIER, "&7Aucun joueur"));
        }
    }

    private void replay(Player player) {
        player.closeInventory();
        queueAgain(player, 0);
    }

    /**
     * La partie libere ses joueurs quelques secondes apres la fin : on attend
     * qu'elle soit terminee avant de relancer une file, sinon le nettoyage de
     * fin de partie renverrait le joueur au lobby en pleine recherche.
     */
    private void queueAgain(Player player, int attempt) {
        BwApi api = api();
        if (api == null || api.queues() == null || player == null || !player.isOnline()) {
            return;
        }
        boolean stillInGame = api.games() != null && api.games().byPlayer(player.getUniqueId()).isPresent();
        if (stillInGame) {
            if (attempt >= 12) {
                plugin.messages().send(player, "victory.requeue-later");
                return;
            }
            plugin.tasks().later(20, () -> queueAgain(player, attempt + 1));
            return;
        }
        GameModeType mode = summary.gameMode();
        GameSettings settings = GameSettings.defaults(mode);
        api.queues().join(player, mode, summary.gameVariant(), settings);
    }

    private int pages() {
        return Math.max(1, (int) Math.ceil(summary.players.size() / (double) PAGE_SIZE));
    }

    private String endReason(String reason) {
        if (reason == null) {
            return "élimination";
        }
        return switch (reason.toLowerCase()) {
            case "elimination" -> "élimination";
            case "sudden_death", "deathmatch" -> "mort subite";
            case "timeout", "time" -> "temps écoulé";
            case "stop", "admin" -> "arrêt administrateur";
            case "draw" -> "match nul";
            default -> reason;
        };
    }

    private BwApi api() {
        try {
            return Services.ready() ? Services.api() : null;
        } catch (Exception exception) {
            return null;
        }
    }

    private PlayerProfile profile(UUID uuid) {
        BwApi api = api();
        if (api == null || api.profiles() == null) {
            return null;
        }
        try {
            return api.profiles().get(uuid);
        } catch (Exception exception) {
            return null;
        }
    }

    public String gameId() {
        return gameId;
    }

    public VictoryServiceImpl service() {
        return service;
    }
}
