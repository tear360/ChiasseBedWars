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
 * Interface de guilde, traduite dans la langue du spectateur.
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
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.guild.title",
                "guild", guild == null ? tr(viewer, "gui.guild.none") : guild.name);
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLUE_STAINED_GLASS_PANE, " ");

        if (guild == null) {
            set(22, Items.make(Material.WHITE_BANNER, tr(viewer, "gui.guild.no-guild"),
                    tr(viewer, "gui.guild.no-guild-lore1"),
                    tr(viewer, "gui.guild.no-guild-lore2")));
            set(49, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), p -> p.closeInventory());
            return;
        }

        GuildServiceImpl.Collective stats = service.collective(guild);
        set(4, Items.make(Material.SHIELD, "&b" + guild.name + " &8[" + guild.tag + "]",
                tr(viewer, "gui.guild.leader", "player", service.nameOf(parse(guild.leader))),
                tr(viewer, "gui.guild.members",
                        "count", guild.size(),
                        "max", plugin.config().integer("social.guilds.max-members", 40)),
                tr(viewer, "gui.guild.created", "date", TimeUtil.date(guild.createdAt)),
                tr(viewer, "gui.guild.wins", "wins", stats.wins()),
                tr(viewer, "gui.guild.kills", "kills", stats.kills()),
                tr(viewer, "gui.guild.beds", "beds", stats.beds()),
                tr(viewer, "gui.guild.rating", "rating", stats.avgRating())));

        int slot = 9;
        for (UUID member : guild.memberIds()) {
            if (slot >= 45) {
                break;
            }
            Player online = Bukkit.getPlayer(member);
            String status = online == null
                    ? tr(viewer, "gui.social.friends.offline")
                    : tr(viewer, "gui.social.friends.online");
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.guild.rank", "rank", guild.rankColored(member)));
            lore.add(tr(viewer, "gui.common.status", "status", status));
            lore.add("");
            boolean isLeader = guild.isLeader(viewer.getUniqueId());
            if (isLeader && !guild.isLeader(member)) {
                lore.add(tr(viewer, "gui.guild.promote"));
                lore.add(tr(viewer, "gui.guild.kick"));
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

        set(48, Items.make(Material.BARRIER, tr(viewer, "gui.guild.leave"),
                tr(viewer, "gui.guild.leave-lore")), player -> {
            player.closeInventory();
            service.leave(player);
        });
        set(50, Items.make(Material.BOOK, tr(viewer, "gui.guild.top"),
                tr(viewer, "gui.guild.top-lore")), player -> {
            player.closeInventory();
            service.top(player);
        });
        set(53, Items.make(Material.ARROW, tr(viewer, "gui.common.close")), p -> p.closeInventory());
    }

    private UUID parse(String raw) {
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (Exception exception) {
            return null;
        }
    }
}
