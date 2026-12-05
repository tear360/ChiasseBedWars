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
        super(plugin, "&8» &eDéfis &8· &7" + service.dailyKey(), 6);
        this.service = service;
        this.profile = profile;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, " ");

        set(4, Items.make(Material.WRITABLE_BOOK, "&eDéfis du jour",
                "&7Période : &f" + service.dailyKey(),
                "&7Les défis quotidiens se réinitialisent chaque jour.",
                "&7Récompenses à récupérer automatiquement."));

        int slot = 10;
        for (Challenge challenge : service.dailyChallenges()) {
            set(slot++, icon(challenge, "&e"));
        }

        set(22, Items.make(Material.CLOCK, "&6Défis de la semaine",
                "&7Période : &f" + service.weeklyKey(),
                "&7Défis plus difficiles, récompenses plus fortes."));

        slot = 28;
        for (Challenge challenge : service.weeklyChallenges()) {
            set(slot++, icon(challenge, "&6"));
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

        set(49, Items.make(Material.BOOK, "&aProgression",
                "&7Défis terminés : &a" + done + "&7/&f" + (service.dailyChallenges().size() + service.weeklyChallenges().size()),
                "&7Les récompenses sont attribuées automatiquement."));
        set(45, Items.make(Material.ARROW, "&7Retour"), player -> plugin.menus().back(player));
        set(53, Items.make(Material.BARRIER, "&cFermer"), player -> player.closeInventory());
    }

    private org.bukkit.inventory.ItemStack icon(Challenge challenge, String color) {
        int progress = challenge.progress(profile);
        boolean done = challenge.completed(profile);
        List<String> lore = new ArrayList<>();
        lore.add("&7" + challenge.description);
        lore.add("&7Catégorie : &f" + challenge.periodLabel());
        lore.add("&7Progression : " + (done ? "&a" : "&e") + progress + "&7/&f" + challenge.target);
        lore.add(bar(challenge.percent(profile), done));
        lore.add("&7Récompense : &b+" + challenge.xp + " XP &7/ &6+" + challenge.coins + " pièces");
        lore.add(done ? "&a✔ Terminé" : "&eEn cours");
        Material material = done ? Material.LIME_DYE : challenge.icon;
        return Items.make(material, color + (done ? "&m" : "") + challenge.display, lore);
    }

    private String bar(int percent, boolean done) {
        int length = 20;
        int filled = Math.round(percent / 100f * length);
        return (done ? "&a" : "&b") + "|".repeat(filled) + "&7" + "|".repeat(Math.max(0, length - filled))
                + " &f" + percent + "%";
    }
}
