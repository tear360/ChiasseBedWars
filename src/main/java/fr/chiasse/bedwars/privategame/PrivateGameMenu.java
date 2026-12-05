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
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        GameSettings settings = session.settings;

        // Equipes
        set(10, Items.make(Material.RED_STAINED_GLASS_PANE, "&c- 1 équipe"),
                player -> adjustTeams(player, -1));
        set(11, Items.make(Material.RED_BANNER, "&fÉquipes : &c" + settings.teamCount,
                List.of("&7Entre 2 et 8 équipes.",
                        "&7Joueurs max : &f" + settings.maxPlayers())));
        set(12, Items.make(Material.LIME_STAINED_GLASS_PANE, "&a+ 1 équipe"),
                player -> adjustTeams(player, 1));

        // Taille d'equipe
        set(19, Items.make(Material.RED_STAINED_GLASS_PANE, "&c- 1 joueur/équipe"),
                player -> adjustSize(player, -1));
        set(20, Items.make(Material.PLAYER_HEAD, "&fJoueurs par équipe : &e" + settings.teamSize,
                List.of("&7Entre 1 et 4.",
                        "&7Mode : &f" + settings.inferredMode().colored())));
        set(21, Items.make(Material.LIME_STAINED_GLASS_PANE, "&a+ 1 joueur/équipe"),
                player -> adjustSize(player, 1));

        // Multiplicateur de generateurs
        set(28, Items.make(Material.RED_STAINED_GLASS_PANE, "&c- 0.25x"),
                player -> adjustGenerator(player, -0.25));
        set(29, Items.make(Material.HOPPER, "&fGénérateurs : &e" + format(settings.generatorMultiplier) + "x",
                List.of("&7Vitesse de production des ressources.",
                        "&7Plus la valeur est haute, plus c'est rapide.")));
        set(30, Items.make(Material.LIME_STAINED_GLASS_PANE, "&a+ 0.25x"),
                player -> adjustGenerator(player, 0.25));

        // Respawn
        set(37, Items.make(Material.RED_STAINED_GLASS_PANE, "&c- 1s"),
                player -> adjustRespawn(player, -1));
        set(38, Items.make(Material.CLOCK, "&fRéapparition : &e" + settings.respawnSeconds + "s",
                List.of("&7Délai avant de réapparaître.")));
        set(39, Items.make(Material.LIME_STAINED_GLASS_PANE, "&a+ 1s"),
                player -> adjustRespawn(player, 1));

        // Compte a rebours
        set(14, Items.make(Material.RED_STAINED_GLASS_PANE, "&c- 5s"),
                player -> adjustCountdown(player, -5));
        set(15, Items.make(Material.ENDER_EYE, "&fDémarrage : &e" + settings.startingCountdownSeconds + "s",
                List.of("&7Temps avant le début de la partie.")));
        set(16, Items.make(Material.LIME_STAINED_GLASS_PANE, "&a+ 5s"),
                player -> adjustCountdown(player, 5));

        // Duree max
        set(32, Items.make(Material.BOOK, "&fDurée max : &e" + settings.maxDurationMinutes + " min",
                List.of("&7La partie se termine par mort subite.",
                        "&eClic gauche &7: -5 min",
                        "&eClic droit &7: +5 min")),
                (player, click) -> {
                    boolean left = click.isLeftClick();
                    settings.maxDurationMinutes = clamp(settings.maxDurationMinutes + (left ? -5 : 5), 10, 90);
                    refresh(player);
                });

        // Toggles
        set(23, toggleItem("Événements dynamiques", settings.eventsEnabled),
                player -> {
                    settings.eventsEnabled = !settings.eventsEnabled;
                    refresh(player);
                });
        set(24, toggleItem("Améliorations d'équipe", settings.upgradesEnabled),
                player -> {
                    settings.upgradesEnabled = !settings.upgradesEnabled;
                    refresh(player);
                });
        set(25, toggleItem("Mort subite", settings.suddenDeath),
                player -> {
                    settings.suddenDeath = !settings.suddenDeath;
                    refresh(player);
                });
        set(26, toggleItem("Conserver l'inventaire", settings.keepInventory),
                player -> {
                    settings.keepInventory = !settings.keepInventory;
                    refresh(player);
                });

        // Theme
        ThemeId theme = ThemeId.parse(settings.theme);
        set(41, Items.make(themeIcon(theme), "&fThème : " + theme.colored(),
                List.of("&7" + theme.description(),
                        "",
                        "&eClique pour changer de thème")),
                player -> {
                    ThemeId[] themes = ThemeId.values();
                    ThemeId next = themes[(theme.ordinal() + 1) % themes.length];
                    settings.theme = next.name();
                    refresh(player);
                });

        // Joueurs invites
        set(40, Items.make(Material.WRITABLE_BOOK, "&fInvités : &e" + session.invited.size(),
                List.of("&7/private invite <joueur>",
                        "&7Les membres de ta party sont ajoutés automatiquement.",
                        "&7Joueurs max : &f" + settings.maxPlayers())));

        // Presets
        set(43, Items.make(Material.CHEST, "&dMes presets",
                List.of("&7Sauvegarde et charge tes configurations.",
                        "&eClique pour ouvrir")),
                player -> new PresetMenu(plugin, service, session).open(player));

        set(45, Items.make(Material.BARRIER, "&cFermer la partie privée",
                List.of("&7La configuration sera perdue.")),
                player -> {
                    service.disband(player.getUniqueId());
                    player.closeInventory();
                    plugin.messages().send(player, "private.disbanded");
                });

        set(49, Items.glow(Items.make(Material.NETHER_STAR, "&a&lLANCER LA PARTIE",
                List.of("&7Équipes : &f" + settings.teamCount + " &7x &f" + settings.teamSize,
                        "&7Générateurs : &f" + format(settings.generatorMultiplier) + "x",
                        "&7Thème : " + theme.colored(),
                        "",
                        "&eClique pour démarrer"))),
                player -> {
                    if (service.start(player)) {
                        player.closeInventory();
                    }
                });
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

    private ItemStack toggleItem(String label, boolean enabled) {
        List<String> lore = new ArrayList<>();
        lore.add("&7État : " + (enabled ? "&aActivé" : "&cDésactivé"));
        lore.add("");
        lore.add("&eClique pour basculer");
        return Items.make(enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                "&f" + label, lore);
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
