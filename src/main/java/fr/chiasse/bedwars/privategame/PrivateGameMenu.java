package fr.chiasse.bedwars.privategame;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.ThemeId;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu de configuration d'une partie privee : equipes, generateurs, respawn,
 * evenements, theme et presets.
 */
public final class PrivateGameMenu extends Menu {

    private final PrivateGameService service;
    private final PrivateGameService.Session session;

    public PrivateGameMenu(ChiasseBedWars plugin, PrivateGameService service,
                           PrivateGameService.Session session) {
        super(plugin, plugin.messages().raw("private.menu-title"), 6);
        this.service = service;
        this.session = session;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "private.menu-title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        GameSettings settings = session.settings;

        // Equipes
        set(10, Items.make(Material.RED_STAINED_GLASS_PANE, tr(viewer, "gui.private.teams.minus")),
                player -> adjustTeams(player, -1));
        set(11, Items.make(Material.RED_BANNER,
                tr(viewer, "gui.private.teams.value", "count", settings.teamCount),
                trLore(viewer, "gui.private.teams.lore", "max", settings.maxPlayers())));
        set(12, Items.make(Material.LIME_STAINED_GLASS_PANE, tr(viewer, "gui.private.teams.plus")),
                player -> adjustTeams(player, 1));

        // Taille d'equipe
        set(19, Items.make(Material.RED_STAINED_GLASS_PANE, tr(viewer, "gui.private.size.minus")),
                player -> adjustSize(player, -1));
        set(20, Items.make(Material.PLAYER_HEAD,
                tr(viewer, "gui.private.size.value", "count", settings.teamSize),
                trLore(viewer, "gui.private.size.lore", "mode", settings.inferredMode().colored())));
        set(21, Items.make(Material.LIME_STAINED_GLASS_PANE, tr(viewer, "gui.private.size.plus")),
                player -> adjustSize(player, 1));

        // Multiplicateur de generateurs
        set(28, Items.make(Material.RED_STAINED_GLASS_PANE, tr(viewer, "gui.private.generators.minus")),
                player -> adjustGenerator(player, -0.25));
        set(29, Items.make(Material.HOPPER,
                tr(viewer, "gui.private.generators.value", "multiplier", format(settings.generatorMultiplier)),
                trLore(viewer, "gui.private.generators.lore")));
        set(30, Items.make(Material.LIME_STAINED_GLASS_PANE, tr(viewer, "gui.private.generators.plus")),
                player -> adjustGenerator(player, 0.25));

        // Respawn
        set(37, Items.make(Material.RED_STAINED_GLASS_PANE, tr(viewer, "gui.private.respawn.minus")),
                player -> adjustRespawn(player, -1));
        set(38, Items.make(Material.CLOCK,
                tr(viewer, "gui.private.respawn.value", "seconds", settings.respawnSeconds),
                trLore(viewer, "gui.private.respawn.lore")));
        set(39, Items.make(Material.LIME_STAINED_GLASS_PANE, tr(viewer, "gui.private.respawn.plus")),
                player -> adjustRespawn(player, 1));

        // Compte a rebours
        set(14, Items.make(Material.RED_STAINED_GLASS_PANE, tr(viewer, "gui.private.countdown.minus")),
                player -> adjustCountdown(player, -5));
        set(15, Items.make(Material.ENDER_EYE,
                tr(viewer, "gui.private.countdown.value", "seconds", settings.startingCountdownSeconds),
                trLore(viewer, "gui.private.countdown.lore")));
        set(16, Items.make(Material.LIME_STAINED_GLASS_PANE, tr(viewer, "gui.private.countdown.plus")),
                player -> adjustCountdown(player, 5));

        // Duree max
        set(32, Items.make(Material.BOOK,
                tr(viewer, "gui.private.duration.value", "minutes", settings.maxDurationMinutes),
                trLore(viewer, "gui.private.duration.lore")),
                (player, click) -> {
                    boolean left = click.isLeftClick();
                    settings.maxDurationMinutes = clamp(settings.maxDurationMinutes + (left ? -5 : 5), 10, 90);
                    refresh(player);
                });

        // Toggles
        set(23, toggleItem(viewer, "gui.private.toggle.events", settings.eventsEnabled),
                player -> {
                    settings.eventsEnabled = !settings.eventsEnabled;
                    refresh(player);
                });
        set(24, toggleItem(viewer, "gui.private.toggle.upgrades", settings.upgradesEnabled),
                player -> {
                    settings.upgradesEnabled = !settings.upgradesEnabled;
                    refresh(player);
                });
        set(25, toggleItem(viewer, "gui.private.toggle.sudden-death", settings.suddenDeath),
                player -> {
                    settings.suddenDeath = !settings.suddenDeath;
                    refresh(player);
                });
        set(26, toggleItem(viewer, "gui.private.toggle.keep-inventory", settings.keepInventory),
                player -> {
                    settings.keepInventory = !settings.keepInventory;
                    refresh(player);
                });

        // Theme
        ThemeId theme = ThemeId.parse(settings.theme);
        set(41, Items.make(themeIcon(theme),
                tr(viewer, "gui.private.theme.value", "theme", themeName(viewer, theme)),
                trLore(viewer, "gui.private.theme.lore",
                        "description", "&7" + themeDescription(viewer, theme))),
                player -> {
                    ThemeId[] themes = ThemeId.values();
                    ThemeId next = themes[(theme.ordinal() + 1) % themes.length];
                    settings.theme = next.name();
                    refresh(player);
                });

        // Joueurs invites
        set(40, Items.make(Material.WRITABLE_BOOK,
                tr(viewer, "gui.private.invited.value", "count", session.invited.size()),
                trLore(viewer, "gui.private.invited.lore", "max", settings.maxPlayers())));

        // Presets
        set(43, Items.make(Material.CHEST, tr(viewer, "gui.private.presets.value"),
                trLore(viewer, "gui.private.presets.lore")),
                player -> new PresetMenu(plugin, service, session).open(player));

        set(45, Items.make(Material.BARRIER, tr(viewer, "gui.private.disband.name"),
                trLore(viewer, "gui.private.disband.lore")),
                player -> {
                    service.disband(player.getUniqueId());
                    player.closeInventory();
                    plugin.messages().send(player, "private.disbanded");
                });

        set(49, Items.glow(Items.make(Material.NETHER_STAR, tr(viewer, "gui.private.start.name"),
                trLore(viewer, "gui.private.start.lore",
                        "teams", settings.teamCount,
                        "size", settings.teamSize,
                        "multiplier", format(settings.generatorMultiplier),
                        "theme", themeName(viewer, theme)))),
                player -> {
                    if (service.start(player)) {
                        player.closeInventory();
                    }
                });
    }

    private String themeName(Player viewer, ThemeId theme) {
        return tr(viewer, "gui.theme." + theme.key() + ".name");
    }

    private String themeDescription(Player viewer, ThemeId theme) {
        return tr(viewer, "gui.theme." + theme.key() + ".description");
    }

    private void adjustTeams(Player player, int delta) {
        GameSettings settings = session.settings;
        GameSettings fresh = settings.copy();
        fresh.teamCount = clamp(fresh.teamCount + delta, 2, 8);
        applySettings(fresh);
        refresh(player);
    }

    private void adjustSize(Player player, int delta) {
        GameSettings fresh = session.settings.copy();
        fresh.teamSize = clamp(fresh.teamSize + delta, 1, 4);
        applySettings(fresh);
        refresh(player);
    }

    private void adjustGenerator(Player player, double delta) {
        GameSettings fresh = session.settings.copy();
        fresh.generatorMultiplier = Math.round(clamp(fresh.generatorMultiplier + delta, 0.25, 3.0) * 100.0) / 100.0;
        applySettings(fresh);
        refresh(player);
    }

    private void adjustRespawn(Player player, int delta) {
        GameSettings fresh = session.settings.copy();
        fresh.respawnSeconds = clamp(fresh.respawnSeconds + delta, 1, 15);
        applySettings(fresh);
        refresh(player);
    }

    private void adjustCountdown(Player player, int delta) {
        GameSettings fresh = session.settings.copy();
        fresh.startingCountdownSeconds = clamp(fresh.startingCountdownSeconds + delta, 5, 60);
        applySettings(fresh);
        refresh(player);
    }

    private void applySettings(GameSettings fresh) {
        session.settings.teamCount = fresh.teamCount;
        session.settings.teamSize = fresh.teamSize;
        session.settings.generatorMultiplier = fresh.generatorMultiplier;
        session.settings.respawnSeconds = fresh.respawnSeconds;
        session.settings.startingCountdownSeconds = fresh.startingCountdownSeconds;
        session.settings.maxDurationMinutes = fresh.maxDurationMinutes;
        session.settings.eventsEnabled = fresh.eventsEnabled;
        session.settings.upgradesEnabled = fresh.upgradesEnabled;
        session.settings.suddenDeath = fresh.suddenDeath;
        session.settings.keepInventory = fresh.keepInventory;
    }

    private ItemStack toggleItem(Player viewer, String labelKey, boolean enabled) {
        List<String> lore = new ArrayList<>();
        lore.add(tr(viewer, "gui.private.toggle.state",
                "state", tr(viewer, enabled ? "gui.common.enabled" : "gui.common.disabled")));
        lore.add("");
        lore.add(tr(viewer, "gui.private.toggle.hint"));
        return Items.make(enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                tr(viewer, labelKey), lore);
    }

    private Material themeIcon(ThemeId theme) {
        return switch (theme) {
            case MEDIEVAL -> Material.STONE_BRICKS;
            case FUTURISTE -> Material.SEA_LANTERN;
            case NATURE -> Material.OAK_LOG;
            case VOLCANIQUE -> Material.MAGMA_BLOCK;
            case CELESTE -> Material.WHITE_WOOL;
            case INDUSTRIEL -> Material.IRON_BLOCK;
            case DESERTIQUE -> Material.SANDSTONE;
            case AQUATIQUE -> Material.PRISMARINE;
            case SPATIAL -> Material.PURPUR_BLOCK;
        };
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
