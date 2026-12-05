package fr.chiasse.bedwars.social;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Interface de guilde.
 */
public final class GuildMenu extends Menu {

    private final GuildServiceImpl service;
    private final Guild guild;
    private final PlayerProfile profile;

    public GuildMenu(ChiasseBedWars plugin, GuildServiceImpl service, Guild guild, PlayerProfile profile) {
        super(plugin, "&8» &bGuilde &8· &f" + (guild == null ? "Aucune" : guild.name), 6);
        this.service = service;
        this.guild = guild;
        this.profile = profile;
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLUE_STAINED_GLASS_PANE, " ");

        if (guild == null) {
            set(22, Items.make(Material.WHITE_BANNER, "&7Aucune guilde",
                    "&7Crée ta guilde avec &e/guild create <nom> <tag>",
                    "&7ou rejoins-en une avec &e/guild accept <tag>."));
            set(49, Items.make(Material.BARRIER, "&cFermer"), p -> p.closeInventory());
            return;
        }

        GuildServiceImpl.Collective stats = service.collective(guild);
        set(4, Items.make(Material.SHIELD, "&b" + guild.name + " &8[" + guild.tag + "]",
                "&7Chef : &f" + service.nameOf(parse(guild.leader)),
                "&7Membres : &f" + guild.size() + "&7/&f" + plugin.config().integer("social.guilds.max-members", 40),
                "&7Créée : &f" + TimeUtil.date(guild.createdAt),
                "&7Victoires cumulées : &a" + stats.wins(),
                "&7Éliminations cumulées : &c" + stats.kills(),
                "&7Lits cumulés : &d" + stats.beds(),
                "&7Classement moyen : &6" + stats.avgRating() + " pts"));

        int slot = 9;
        for (UUID member : guild.memberIds()) {
            if (slot >= 45) {
                break;
            }
            Player online = Bukkit.getPlayer(member);
            String status = online == null ? "&8Hors ligne" : "&aEn ligne";
            List<String> lore = new ArrayList<>();
            lore.add("&7Rang : " + guild.rankColored(member));
            lore.add("&7Statut : " + status);
            lore.add("");
            boolean isLeader = guild.isLeader(viewer.getUniqueId());
            if (isLeader && !guild.isLeader(member)) {
                lore.add("&aClic gauche &7» promouvoir officier");
                lore.add("&cClic droit &7» exclure");
            }
            set(slot++, Items.head(member, "&f" + service.nameOf(member), lore), (player, click) -> {
                if (!guild.isLeader(player.getUniqueId())) {
                    return;
                }
                if (click.isRightClick()) {
                    service.kick(player, service.nameOf(member));
                } else {
                    service.promote(player, service.nameOf(member));
                }
                refresh(player);
            });
        }

        set(48, Items.make(Material.BARRIER, "&cQuitter la guilde",
                "&7Tu perdras ton rang actuel."), player -> {
            player.closeInventory();
            service.leave(player);
        });
        set(50, Items.make(Material.BOOK, "&eClassement des guildes",
                "&7Voir les meilleures guildes."), player -> {
            player.closeInventory();
            service.top(player);
        });
        set(53, Items.make(Material.ARROW, "&7Fermer"), p -> p.closeInventory());
    }

    private UUID parse(String raw) {
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }
}
