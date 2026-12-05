package fr.chiasse.bedwars.admin;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Consultation des dernieres erreurs du plugin et des alertes.
 */
public final class ErrorsMenu extends Menu {

    private final AdminServiceImpl service;

    public ErrorsMenu(AdminServiceImpl service) {
        super(service.plugin(), "&8Erreurs du plugin", 6);
        this.service = service;
    }

    @Override
    public void build(Player viewer) {
        Map<String, Object> snapshot = service.metricsSnapshot();
        Object totalObject = snapshot.get("errors");
        long total = totalObject instanceof Number number ? number.longValue() : 0L;

        set(4, Items.make(Material.BARRIER, "&cErreurs du plugin",
                "&7Total depuis le demarrage : &f" + total,
                "&7Les erreurs repetees declenchent",
                "&7une alerte aux administrateurs.",
                "",
                "&7Journal : &flogs/events.jsonl"));

        List<String> recent = new ArrayList<>();
        Object recentObject = snapshot.get("errors.recent");
        if (recentObject instanceof List<?> list) {
            for (Object entry : list) {
                recent.add(String.valueOf(entry));
            }
        }

        if (recent.isEmpty()) {
            set(22, Items.make(Material.LIME_STAINED_GLASS_PANE, "&aAucune erreur recente",
                    "&7Tout va bien."));
        } else {
            int slot = 9;
            for (int i = 0; i < recent.size() && slot < 45; i++) {
                String line = recent.get(i);
                List<String> lore = new ArrayList<>();
                for (String piece : wrap(line, 48)) {
                    lore.add("&7" + piece);
                }
                lore.add("");
                lore.add("&8Erreur #" + (i + 1));
                set(slot++, Items.make(Material.REDSTONE_TORCH, "&c" + shorten(line, 34), lore));
            }
        }

        set(45, Items.make(Material.COMPASS, "&aRafraichir"), (player, click) -> refresh(player));
        set(49, Items.make(Material.BOOK, "&fStatut complet", "&7Affiche /bw status dans le chat."),
                (player, click) -> {
                    player.closeInventory();
                    service.sendStatus(player);
                });
        set(53, Items.make(Material.BARRIER, "&cFermer"), (player, click) -> player.closeInventory());
        set(48, Items.make(Material.ARROW, "&7Retour"), (player, click) -> plugin.menus().back(player));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    private static String shorten(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }

    private static List<String> wrap(String value, int width) {
        List<String> lines = new ArrayList<>();
        if (value == null) {
            return lines;
        }
        String remaining = value;
        while (remaining.length() > width && lines.size() < 5) {
            int cut = remaining.lastIndexOf(' ', width);
            if (cut <= 0) {
                cut = width;
            }
            lines.add(remaining.substring(0, cut));
            remaining = remaining.substring(cut).trim();
        }
        if (!remaining.isEmpty()) {
            lines.add(remaining);
        }
        return lines;
    }

    @SuppressWarnings("unused")
    private static ItemStack unused(ItemStack stack) {
        return stack;
    }
}
