package fr.chiasse.bedwars.sheepwars.menu;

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
    protected String titleFor(Player viewer) {
        return tr(viewer, "sw.menu.admin");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.RED_STAINED_GLASS_PANE, " ");
        set(10, Items.make(Material.GRASS_BLOCK, tr(viewer, "gui.sheepwars.admin.generate.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.generate.lore1"),
                        tr(viewer, "gui.sheepwars.admin.generate.lore2"))), player -> {
            player.closeInventory();
            generate(player);
        });
        set(11, Items.make(Material.COMPARATOR, tr(viewer, "gui.sheepwars.admin.validate.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.validate.lore"))), player -> {
            player.closeInventory();
            SwArena arena = module.arenas().lastGenerated();
            if (arena == null) {
                player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.no-map")));
                return;
            }
            for (String line : module.validator().validate(arena).report().split("\n")) {
                player.sendMessage(Text.c("&f" + line));
            }
        });
        set(12, Items.make(Material.EMERALD_BLOCK, tr(viewer, "gui.sheepwars.admin.freeze.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.freeze.lore1"),
                        tr(viewer, "gui.sheepwars.admin.freeze.lore2"))), player -> {
            player.closeInventory();
            SwArena arena = module.arenas().lastGenerated();
            if (arena == null) {
                player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.no-map")));
                return;
            }
            SwMapValidator.Result result = module.validator().validate(arena);
            if (!result.valid()) {
                player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.map-invalid",
                        "report", result.report())));
                return;
            }
            String name = "sw-" + arena.theme.toLowerCase(Locale.ROOT) + "-" + (arena.seed & 0xffff);
            SwArena saved = module.arenas().saveTemplate(name, arena);
            if (saved == null) {
                player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.save-failed")));
                return;
            }
            module.arenas().forgetGenerated(arena.name);
            fr.chiasse.bedwars.arena.WorldService.of(module.plugin()).deleteWorld(arena.world);
            player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.template-saved",
                    "name", saved.name)));
        });
        set(13, Items.make(Material.MAP, tr(viewer, "gui.sheepwars.admin.templates.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.templates.lore",
                        "count", module.arenas().templates().size()))), player -> {
            player.closeInventory();
            for (SwArena arena : module.arenas().templates()) {
                player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.templates.line",
                        "name", arena.name, "theme", arena.theme, "teams", arena.teamCount())));
            }
        });
        set(14, Items.make(Material.SHEEP_SPAWN_EGG, tr(viewer, "gui.sheepwars.admin.encyclopedia.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.encyclopedia.lore"))), player -> {
            player.closeInventory();
            module.openEncyclopedia(player);
        });
        set(15, Items.make(Material.REPEATER, tr(viewer, "gui.sheepwars.admin.reload.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.reload.lore1"),
                        tr(viewer, "gui.sheepwars.admin.reload.lore2"))), player -> {
            player.closeInventory();
            module.reload();
            player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.reload.done")));
        });
        set(16, Items.make(Material.BOOK, tr(viewer, "gui.sheepwars.admin.status.name"),
                List.of(tr(viewer, "gui.sheepwars.admin.status.lore"))), player -> {
            player.closeInventory();
            status(player);
        });
        set(31, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player -> {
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
        player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.generating")));
        module.generator().generateAsync(theme, module.config(), seed, 0, world).thenAccept(arena -> {
            if (arena == null) {
                player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.generate-failed")));
                return;
            }
            module.arenas().track(arena);
            long millis = System.currentTimeMillis() - start;
            SwMapValidator.Result result = module.validator().validate(arena);
            player.sendMessage(Text.c(tr(player, "gui.sheepwars.admin.generated",
                    "name", arena.name, "ms", millis, "theme", theme,
                    "teams", arena.teamCount(), "wools", arena.magicWools.size())));
            player.sendMessage(Text.c(tr(player, result.valid()
                    ? "gui.sheepwars.admin.validation-ok"
                    : "gui.sheepwars.admin.validation-failed")));
            if (!result.valid()) {
                for (String line : result.report().split("\n")) {
                    player.sendMessage(Text.c("&7" + line));
                }
            }
        });
    }

    private void status(Player player) {
        List<String> lines = new ArrayList<>();
        lines.add(tr(player, "gui.sheepwars.admin.status.line1",
                "sessions", module.sessions().count(), "players", module.sessions().playing()));
        lines.add(tr(player, "gui.sheepwars.admin.status.line2",
                "queues", module.queues().total(), "sheep", module.projectiles().total()));
        lines.add(tr(player, "gui.sheepwars.admin.status.line3",
                "templates", module.arenas().templates().size(), "sheep", module.registry().size()));
        lines.add(tr(player, "gui.sheepwars.admin.status.pack", "status", module.resourcePack().status()));
        for (String line : lines) {
            player.sendMessage(Text.c(line));
        }
        for (String line : module.sessions().describe()) {
            player.sendMessage(Text.c("&8- &7" + line));
        }
    }
}
