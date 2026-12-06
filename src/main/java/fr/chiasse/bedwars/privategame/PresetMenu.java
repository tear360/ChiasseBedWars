package fr.chiasse.bedwars.privategame;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gestion des presets de configuration : chargement, suppression, sauvegarde.
 */
public final class PresetMenu extends Menu {

    private final PrivateGameService service;
    private final PrivateGameService.Session session;

    public PresetMenu(ChiasseBedWars plugin, PrivateGameService service,
                      PrivateGameService.Session session) {
        super(plugin, plugin.messages().raw("private.preset-menu"), 6);
        this.service = service;
        this.session = session;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "private.preset-menu");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, " ");
        Map<String, GameSettings> presets = service.presets().list(viewer.getUniqueId());
        int slot = 0;
        for (Map.Entry<String, GameSettings> entry : presets.entrySet()) {
            if (slot >= 45) {
                break;
            }
            GameSettings settings = entry.getValue();
            List<String> lore = trLore(viewer, "gui.private.preset.lore",
                    "teams", settings.teamCount,
                    "size", settings.teamSize,
                    "multiplier", settings.generatorMultiplier,
                    "seconds", settings.respawnSeconds,
                    "events", tr(viewer, settings.eventsEnabled ? "gui.common.yes" : "gui.common.no"),
                    "theme", tr(viewer, "gui.theme."
                            + fr.chiasse.bedwars.model.ThemeId.parse(settings.theme).key() + ".name"));
            set(slot, Items.make(Material.PAPER, "&f" + entry.getKey(), lore), (player, click) -> {
                if (click.isRightClick()) {
                    if (service.presets().delete(player.getUniqueId(), entry.getKey())) {
                        plugin.messages().send(player, "private.preset-deleted", "name", entry.getKey());
                    }
                    refresh(player);
                    return;
                }
                GameSettings loaded = service.presets().get(player.getUniqueId(), entry.getKey());
                if (loaded == null) {
                    return;
                }
                session.settings.teamSize = loaded.teamSize;
                session.settings.teamCount = loaded.teamCount;
                session.settings.generatorMultiplier = loaded.generatorMultiplier;
                session.settings.respawnSeconds = loaded.respawnSeconds;
                session.settings.startingCountdownSeconds = loaded.startingCountdownSeconds;
                session.settings.maxDurationMinutes = loaded.maxDurationMinutes;
                session.settings.eventsEnabled = loaded.eventsEnabled;
                session.settings.upgradesEnabled = loaded.upgradesEnabled;
                session.settings.suddenDeath = loaded.suddenDeath;
                session.settings.keepInventory = loaded.keepInventory;
                session.settings.theme = loaded.theme;
                plugin.messages().send(player, "private.preset-loaded", "name", entry.getKey());
                new PrivateGameMenu(plugin, service, session).open(player);
            });
            slot++;
        }
        if (presets.isEmpty()) {
            set(22, Items.make(Material.PAPER, tr(viewer, "gui.private.preset.empty.name"),
                    trLore(viewer, "gui.private.preset.empty.lore")));
        }

        set(49, Items.make(Material.EMERALD, tr(viewer, "gui.private.preset.save.name"),
                trLore(viewer, "gui.private.preset.save.lore")), player -> {
            String name = service.presets().nextName(player.getUniqueId());
            if (name == null) {
                plugin.messages().send(player, "private.preset-full");
                return;
            }
            if (service.presets().save(player.getUniqueId(), name, session.settings)) {
                plugin.messages().send(player, "private.preset-saved", "name", name);
            } else {
                plugin.messages().send(player, "private.preset-full");
            }
            refresh(player);
        });

        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.back")),
                player -> new PrivateGameMenu(plugin, service, session).open(player));
    }
}
