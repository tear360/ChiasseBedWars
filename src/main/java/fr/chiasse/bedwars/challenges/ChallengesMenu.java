package fr.chiasse.bedwars.challenges;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Interface des défis quotidiens et hebdomadaires.
 */
public final class ChallengesMenu extends Menu {

    private final ChallengeServiceImpl service;
    private final PlayerProfile profile;

    public ChallengesMenu(ChiasseBedWars plugin, ChallengeServiceImpl service, PlayerProfile profile) {
        super(plugin, "&8» &eDéfis", 6);
        this.service = service;
        this.profile = profile;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.challenges.title", "period", service.dailyKey());
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");

        set(4, Items.make(Material.WRITABLE_BOOK, tr(viewer, "gui.challenges.daily-title"), List.of(
                tr(viewer, "gui.challenges.period-line", "period", service.dailyKey()),
                tr(viewer, "gui.challenges.daily-note"),
                tr(viewer, "gui.challenges.auto-rewards"))));

        int slot = 10;
        for (Challenge challenge : service.dailyChallenges()) {
            set(slot++, icon(viewer, challenge, "&e"));
        }

        set(22, Items.make(Material.CLOCK, tr(viewer, "gui.challenges.weekly-title"), List.of(
                tr(viewer, "gui.challenges.period-line", "period", service.weeklyKey()),
                tr(viewer, "gui.challenges.weekly-note"))));

        slot = 28;
        for (Challenge challenge : service.weeklyChallenges()) {
            set(slot++, icon(viewer, challenge, "&6"));
        }

        int done = 0;
        for (Challenge challenge : service.dailyChallenges()) {
            if (challenge.completed(profile)) {
                done++;
            }
        }
        for (Challenge challenge : service.weeklyChallenges()) {
            if (challenge.completed(profile)) {
                done++;
            }
        }

        set(49, Items.make(Material.BOOK, tr(viewer, "gui.challenges.progress-title"), List.of(
                tr(viewer, "gui.challenges.progress",
                        "done", done,
                        "total", service.dailyChallenges().size() + service.weeklyChallenges().size()),
                tr(viewer, "gui.challenges.progress-note"))));
        set(45, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player -> plugin.menus().back(player));
        set(53, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), player -> player.closeInventory());
    }

    private org.bukkit.inventory.ItemStack icon(Player viewer, Challenge challenge, String color) {
        int progress = challenge.progress(profile);
        boolean done = challenge.completed(profile);
        List<String> lore = new ArrayList<>();
        lore.add("&7" + tr(viewer, "gui.challenges." + challenge.id + ".description"));
        lore.add(tr(viewer, "gui.challenges.category", "category",
                tr(viewer, challenge.weekly ? "gui.challenges.period.weekly" : "gui.challenges.period.daily")));
        lore.add(tr(viewer, "gui.challenges.progress-line",
                "color", done ? "&a" : "&e",
                "progress", progress,
                "target", challenge.target));
        lore.add(bar(challenge.percent(profile), done));
        lore.add(tr(viewer, "gui.challenges.reward",
                "xp", challenge.xp, "coins", challenge.coins));
        lore.add(done ? tr(viewer, "gui.challenges.done") : tr(viewer, "gui.challenges.in-progress"));
        Material material = done ? Material.LIME_DYE : challenge.icon;
        return Items.make(material, color + (done ? "&m" : "")
                + tr(viewer, "gui.challenges." + challenge.id + ".name"), lore);
    }

    private String bar(int percent, boolean done) {
        int length = 20;
        int filled = Math.round(percent / 100f * length);
        return (done ? "&a" : "&b") + "|".repeat(filled) + "&7" + "|".repeat(Math.max(0, length - filled))
                + " &f" + percent + "%";
    }
}
