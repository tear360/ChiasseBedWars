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
            lore.add(upgrade.description());
            lore.add("");
            lore.add("&7Niveau actuel: &f" + (level == 0 ? "Aucun" : Upgrades.roman(level)));
            if (maxed) {
                lore.add("&aNiveau maximum atteint");
            } else {
                ShopCatalog.Currency currency = Upgrades.currency(upgrade, next);
                int price = Upgrades.price(upgrade, next);
                lore.add("&7Suivant: &f" + Upgrades.roman(next));
                lore.add("&7Prix: " + currency.colored() + " x" + price);
                lore.add("");
                lore.add("&eClique pour améliorer");
            }
            ItemStack icon = Items.make(upgrade.icon(),
                    (maxed ? "&a" : "&b") + upgrade.name() + " &7" + (level == 0 ? "" : Upgrades.roman(level)),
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
        set(22, Items.make(Material.ARROW, "&7Retour à la boutique"),
                player -> new ShopMenu(game, ShopCatalog.category("blocks")).open(player));
    }

    private void buy(Player player, GameTeam team, Upgrades.Upgrade upgrade, int nextLevel, boolean maxed) {
        if (maxed) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return;
        }
        if (!game.plugin().config().module("gameplay") || !game.settings().upgradesEnabled) {
            player.sendMessage(Text.c("&cLes améliorations sont désactivées dans cette partie."));
            return;
        }
        ShopCatalog.Currency currency = Upgrades.currency(upgrade, nextLevel);
        int price = Upgrades.price(upgrade, nextLevel);
        if (ShopMenu.count(player, currency.material()) < price) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            player.sendMessage(Text.c("&cIl te manque des " + currency.display() + "."));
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
                    online.sendMessage(Text.c("&a&lAMÉLIORATION &7: " + upgrade.name()
                            + " &f" + Upgrades.roman(nextLevel) + " &7pour votre équipe !"));
                }
            }
        }
        game.announceTeam(team.color(), "&b" + upgrade.name() + " &f" + Upgrades.roman(nextLevel)
                + " &7acheté !", Sound.ENTITY_PLAYER_LEVELUP);
        game.logReplay("upgrade", upgrade.key() + ":" + nextLevel);
        refresh(player);
    }
}
