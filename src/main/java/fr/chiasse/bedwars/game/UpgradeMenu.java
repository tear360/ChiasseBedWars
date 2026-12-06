package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu des ameliorations d'equipe, achetees en diamants ou emeraudes.
 */
public final class UpgradeMenu extends Menu {

    private final Game game;
    private final TeamColor teamColor;

    public UpgradeMenu(Game game, TeamColor teamColor) {
        super(game.plugin(), "&8Améliorations d'équipe", 3);
        this.game = game;
        this.teamColor = teamColor;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.shop.upgrades.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");
        GameTeam team = game.team(teamColor);
        if (team == null) {
            return;
        }
        int maxTier = game.plugin().config().integer("gameplay.upgrades.max-tier", 3);
        int slot = 10;
        for (Upgrades.Upgrade upgrade : Upgrades.ALL) {
            int level = Math.min(maxTier, team.upgrade(upgrade.key()));
            int next = level + 1;
            boolean maxed = level >= Math.min(maxTier, upgrade.maxLevel());
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, upgrade.descriptionKey()));
            lore.add("");
            lore.add(tr(viewer, "gui.shop.upgrades.current",
                    "level", level == 0 ? tr(viewer, "gui.shop.upgrades.none") : Upgrades.roman(level)));
            if (maxed) {
                lore.add(tr(viewer, "gui.shop.upgrades.maxed"));
            } else {
                ShopCatalog.Currency currency = Upgrades.currency(upgrade, next);
                int price = Upgrades.price(upgrade, next);
                lore.add(tr(viewer, "gui.shop.upgrades.next", "level", Upgrades.roman(next)));
                lore.add(tr(viewer, "gui.shop.price",
                        "currency", tr(viewer, currency.nameKey()), "price", price));
                lore.add("");
                lore.add(tr(viewer, "gui.shop.upgrades.click"));
            }
            ItemStack icon = Items.make(upgrade.icon(),
                    (maxed ? "&a" : "&b") + tr(viewer, upgrade.nameKey())
                            + " &7" + (level == 0 ? "" : Upgrades.roman(level)),
                    lore);
            if (level > 0) {
                Items.glow(icon);
            }
            set(slot, icon, (player, click) -> buy(player, team, upgrade, next, maxed));
            slot++;
            if (slot > 16) {
                break;
            }
        }
        set(22, Items.make(Material.ARROW, tr(viewer, "gui.shop.back")),
                player -> new ShopMenu(game, ShopCatalog.category("blocks")).open(player));
    }

    private void buy(Player player, GameTeam team, Upgrades.Upgrade upgrade, int nextLevel, boolean maxed) {
        if (maxed) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return;
        }
        if (!game.plugin().config().module("gameplay") || !game.settings().upgradesEnabled) {
            player.sendMessage(tr(player, "gui.shop.upgrades.disabled"));
            return;
        }
        ShopCatalog.Currency currency = Upgrades.currency(upgrade, nextLevel);
        int price = Upgrades.price(upgrade, nextLevel);
        if (ShopMenu.count(player, currency.material()) < price) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            player.sendMessage(tr(player, "gui.shop.upgrades.missing",
                    "currency", tr(player, currency.nameKey())));
            return;
        }
        if (!ShopMenu.remove(player, currency.material(), price)) {
            return;
        }
        team.upgrade(upgrade.key(), nextLevel);
        for (GamePlayer member : game.allPlayers()) {
            if (member.team() == team.color()) {
                Player online = org.bukkit.Bukkit.getPlayer(member.uuid());
                if (online != null) {
                    Upgrades.apply(online, team);
                    online.sendMessage(tr(online, "gui.shop.upgrades.bought",
                            "upgrade", tr(online, upgrade.nameKey()),
                            "level", Upgrades.roman(nextLevel)));
                }
            }
        }
        game.announceTeam(team.color(), game.plugin().messages().get("gui.shop.upgrades.bought-team",
                "upgrade", game.plugin().messages().get(upgrade.nameKey()),
                "level", Upgrades.roman(nextLevel)), Sound.ENTITY_PLAYER_LEVELUP);
        game.logReplay("upgrade", upgrade.key() + ":" + nextLevel);
        refresh(player);
    }
}
