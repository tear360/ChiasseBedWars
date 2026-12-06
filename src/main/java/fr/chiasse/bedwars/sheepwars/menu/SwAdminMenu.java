package fr.chiasse.bedwars.sheepwars.menu;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.sheepwars.SheepWarsModule;
import fr.chiasse.bedwars.sheepwars.map.SwArena;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import fr.chiasse.bedwars.sheepwars.map.SwMapValidator;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Administration SheepWars en jeu : generation, validation, sauvegarde,
 * statut et rechargement.
 */
public final class SwAdminMenu extends Menu {

    private final SheepWarsModule module;

    public SwAdminMenu(SheepWarsModule module) {
        super(module.plugin(), module.plugin().messages().get("sw.menu.admin"), 5);
        this.module = module;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.RED_STAINED_GLASS_PANE, " ");
        set(10, Items.make(Material.GRASS_BLOCK, "&aGenerer une map",
                List.of("&7Theme aleatoire, validee automatiquement.",
                        "&7Puis /sw arena save <nom>")), player -> {
            player.closeInventory();
            generate(player);
        });
        set(11, Items.make(Material.COMPARATOR, "&eValider la derniere map",
                List.of("&7Rapport complet de validation.")), player -> {
            player.closeInventory();
            SwArena arena = module.arenas().lastGenerated();
            if (arena == null) {
                player.sendMessage(Text.c("&cAucune map generee."));
                return;
            }
            for (String line : module.validator().validate(arena).report().split("\n")) {
                player.sendMessage(Text.c("&f" + line));
            }
        });
        set(12, Items.make(Material.EMERALD_BLOCK, "&aFiger en template",
                List.of("&7Copie le monde et l'arene", "&7dans sheepwars-maps/.")), player -> {
            player.closeInventory();
            SwArena arena = module.arenas().lastGenerated();
            if (arena == null) {
                player.sendMessage(Text.c("&cAucune map generee."));
                return;
            }
            SwMapValidator.Result result = module.validator().validate(arena);
            if (!result.valid()) {
                player.sendMessage(Text.c("&cMap invalide :\n" + result.report()));
                return;
            }
            String name = "sw-" + arena.theme.toLowerCase(Locale.ROOT) + "-" + (arena.seed & 0xffff);
            SwArena saved = module.arenas().saveTemplate(name, arena);
            if (saved == null) {
                player.sendMessage(Text.c("&cSauvegarde impossible."));
                return;
            }
            module.arenas().forgetGenerated(arena.name);
            fr.chiasse.bedwars.arena.WorldService.of(module.plugin()).deleteWorld(arena.world);
            player.sendMessage(Text.c("&aTemplate &f" + saved.name + "&a sauvegarde."));
        });
        set(13, Items.make(Material.MAP, "&bTemplates",
                List.of("&7" + module.arenas().templates().size() + " map(s) figee(s).")), player -> {
            player.closeInventory();
            for (SwArena arena : module.arenas().templates()) {
                player.sendMessage(Text.c("&f- &b" + arena.name + " &7(" + arena.theme + ", "
                        + arena.teamCount() + " equipes)"));
            }
        });
        set(14, Items.make(Material.SHEEP_SPAWN_EGG, "&dEncyclopedie",
                List.of("&7Tester et donner des moutons.")), player -> {
            player.closeInventory();
            module.openEncyclopedia(player);
        });
        set(15, Items.make(Material.REPEATER, "&eRecharger la configuration",
                List.of("&7sheepwars.yml, sheep-types.yml,", "&7resource-pack.yml")), player -> {
            player.closeInventory();
            module.reload();
            player.sendMessage(Text.c("&aConfiguration SheepWars rechargee."));
        });
        set(16, Items.make(Material.BOOK, "&fStatut",
                List.of("&7Sessions, files, moutons, pack.")), player -> {
            player.closeInventory();
            status(player);
        });
        set(31, Items.make(Material.ARROW, "&7Retour"), player -> {
            player.closeInventory();
            module.openMenu(player);
        });
    }

    private void generate(Player player) {
        List<ThemeId> themes = SwMapGenerator.sheepThemes();
        ThemeId theme = themes.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(themes.size()));
        long seed = System.nanoTime();
        String world = SwMapGenerator.worldName(theme, seed) + "_a" + (System.nanoTime() % 10000);
        long start = System.currentTimeMillis();
        player.sendMessage(Text.c("&7Generation asynchrone..."));
        module.generator().generateAsync(theme, module.config(), seed, 0, world).thenAccept(arena -> {
            if (arena == null) {
                player.sendMessage(Text.c("&cGeneration impossible."));
                return;
            }
            module.arenas().track(arena);
            long millis = System.currentTimeMillis() - start;
            SwMapValidator.Result result = module.validator().validate(arena);
            player.sendMessage(Text.c("&aMap &f" + arena.name + "&a generee en &f" + millis + " ms &7("
                    + theme + ", " + arena.teamCount() + " equipes, " + arena.magicWools.size()
                    + " laines, hors thread principal)"));
            player.sendMessage(Text.c(result.valid() ? "&aValidation OK" : "&cValidation en echec"));
            if (!result.valid()) {
                for (String line : result.report().split("\n")) {
                    player.sendMessage(Text.c("&7" + line));
                }
            }
        });
    }

    private void status(Player player) {
        List<String> lines = new ArrayList<>();
        lines.add("&fSessions &8: &b" + module.sessions().count()
                + " &8| &fJoueurs &8: &b" + module.sessions().playing());
        lines.add("&fFiles &8: &b" + module.queues().total()
                + " &8| &fMoutons en vol &8: &b" + module.projectiles().total());
        lines.add("&fTemplates &8: &b" + module.arenas().templates().size()
                + " &8| &fMoutons &8: &b" + module.registry().size());
        lines.add("&fPack &8: &7" + module.resourcePack().status());
        for (String line : lines) {
            player.sendMessage(Text.c(line));
        }
        for (String line : module.sessions().describe()) {
            player.sendMessage(Text.c("&8- &7" + line));
        }
    }
}
