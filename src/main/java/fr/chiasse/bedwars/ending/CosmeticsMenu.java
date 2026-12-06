package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.PlayerProfile;
import fr.chiasse.bedwars.menu.Menu;
import fr.chiasse.bedwars.model.KillEffectType;
import fr.chiasse.bedwars.model.VictoryAnimation;
import fr.chiasse.bedwars.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Menu de personnalisation : effets d'élimination, animations de victoire,
 * trails et titres. Les libellés sont traduits dans la langue du spectateur.
 */
public final class CosmeticsMenu extends Menu {

    private final CosmeticsServiceImpl service;
    private final UUID owner;

    public CosmeticsMenu(ChiasseBedWars plugin, CosmeticsServiceImpl service, UUID owner) {
        super(plugin, "&8Cosmétiques &7- &fChiasse", 6);
        this.service = service;
        this.owner = owner;
    }

    @Override
    protected String titleFor(Player viewer) {
        return tr(viewer, "gui.cosmetics.title");
    }

    @Override
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, "&8");
        PlayerProfile profile = service.profile(owner);

        List<String> headLore = new ArrayList<>();
        if (profile != null) {
            headLore.add(tr(viewer, "gui.common.level", "level", profile.level));
            headLore.add(tr(viewer, "gui.common.coins", "coins", profile.coins));
            headLore.add(tr(viewer, "gui.common.xp", "xp", profile.xp));
        } else {
            headLore.add(tr(viewer, "gui.cosmetics.profile-unavailable"));
        }
        set(4, Items.head(owner, tr(viewer, "gui.cosmetics.head"), headLore));
        set(8, Items.make(Material.BARRIER, tr(viewer, "gui.common.close")), player -> player.closeInventory());

        KillEffectType selected = profile == null ? KillEffectType.NONE : profile.cosmetics.killEffectType();
        int slot = 9;
        for (KillEffectType type : KillEffectType.values()) {
            boolean unlocked = service.unlocked(owner, "kill_effect:" + type.name());
            boolean active = type == selected;
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, type == KillEffectType.NONE
                    ? "gui.cosmetics.kill-effect-none"
                    : "gui.cosmetics.kill-effect"));
            lore.add("&8 ");
            if (!unlocked) {
                lore.add(tr(viewer, "gui.cosmetics.locked", "level", type.requiredLevel()));
                lore.add(tr(viewer, "gui.cosmetics.your-level",
                        "level", profile == null ? 0 : profile.level));
            } else if (active) {
                lore.add(tr(viewer, "gui.cosmetics.selected"));
                lore.add(tr(viewer, "gui.cosmetics.right-preview"));
            } else {
                lore.add(tr(viewer, "gui.cosmetics.left-select"));
                lore.add(tr(viewer, "gui.cosmetics.right-preview2"));
            }
            ItemStack item = Items.make(unlocked ? type.icon() : Material.GRAY_DYE,
                    (unlocked ? type.color() : "&8") + label(viewer,
                            "gui.cosmetics.kill." + type.name().toLowerCase(java.util.Locale.ROOT),
                            type.display()), lore);
            if (active) {
                Items.glow(item);
            }
            set(slot++, item, (player, click) -> {
                if (click.isRightClick()) {
                    service.preview(player, type);
                    return;
                }
                if (!unlocked) {
                    plugin.messages().send(player, "cosmetics.locked",
                            "level", String.valueOf(type.requiredLevel()));
                    return;
                }
                if (service.selectKillEffect(owner, type)) {
                    plugin.messages().send(player, "cosmetics.selected", "name",
                            label(player, "gui.cosmetics.kill." + type.name().toLowerCase(java.util.Locale.ROOT),
                                    type.display()));
                    refresh(player);
                }
            });
        }

        int animationSlot = 27;
        for (VictoryAnimation animation : VictoryAnimation.values()) {
            boolean enabled = profile == null || profile.settings.animation(animation);
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.cosmetics.animation"));
            lore.add(tr(viewer, enabled ? "gui.cosmetics.enabled" : "gui.cosmetics.disabled"));
            lore.add("&8 ");
            lore.add(tr(viewer, "gui.cosmetics.toggle"));
            ItemStack item = Items.make(enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                    (enabled ? "&a" : "&7") + label(viewer,
                            "gui.cosmetics.anim." + animation.name().toLowerCase(java.util.Locale.ROOT),
                            animation.display()), lore);
            if (enabled) {
                Items.glow(item);
            }
            set(animationSlot++, item, (player, click) -> {
                boolean now = service.toggleAnimation(owner, animation);
                plugin.messages().send(player, now ? "cosmetics.enabled" : "cosmetics.disabled",
                        "name", label(player,
                                "gui.cosmetics.anim." + animation.name().toLowerCase(java.util.Locale.ROOT),
                                animation.display()));
                refresh(player);
            });
        }

        int trailSlot = 36;
        String trail = profile == null ? "NONE" : profile.cosmetics.particleTrail;
        for (String id : service.trails()) {
            boolean active = id.equalsIgnoreCase(trail);
            List<String> lore = new ArrayList<>();
            lore.add(tr(viewer, "gui.cosmetics.trail.lore"));
            lore.add(tr(viewer, active ? "gui.cosmetics.selected" : "gui.cosmetics.trail-select"));
            String name = trailName(viewer, id);
            ItemStack item = Items.make(iconForTrail(id), (active ? "&a" : "&f") + name, lore);
            if (active) {
                Items.glow(item);
            }
            set(trailSlot++, item, player -> {
                if (service.selectTrail(owner, id)) {
                    plugin.messages().send(player, "cosmetics.selected", "name", trailName(player, id));
                    refresh(player);
                }
            });
        }

        set(45, Items.make(Material.NAME_TAG, tr(viewer, "gui.cosmetics.current-title"),
                tr(viewer, "gui.cosmetics.title-value",
                        "title", profile == null || profile.title == null || profile.title.equals("NONE")
                                ? tr(viewer, "gui.cosmetics.no-title") : profile.title),
                tr(viewer, "gui.cosmetics.title-lore")));
        set(46, Items.make(Material.SHIELD, tr(viewer, "gui.cosmetics.badge"),
                "&7" + (profile == null ? "—" : profile.cosmetics.badge),
                tr(viewer, "gui.cosmetics.badge-lore")));
        set(49, Items.make(Material.ARROW, tr(viewer, "gui.common.back")), player ->
                plugin.menus().back(player));
        set(53, Items.make(Material.LIME_STAINED_GLASS_PANE, tr(viewer, "gui.common.close")), player ->
                player.closeInventory());
    }

    private Material iconForTrail(String id) {
        return switch (id) {
            case "FLAME" -> Material.BLAZE_POWDER;
            case "HEART" -> Material.POPPY;
            case "NOTE" -> Material.NOTE_BLOCK;
            case "SPARK" -> Material.REDSTONE;
            case "CLOUD" -> Material.FEATHER;
            default -> Material.BARRIER;
        };
    }

    private String trailName(Player viewer, String id) {
        return switch (id) {
            case "FLAME" -> tr(viewer, "gui.cosmetics.trail.flame");
            case "HEART" -> tr(viewer, "gui.cosmetics.trail.heart");
            case "NOTE" -> tr(viewer, "gui.cosmetics.trail.note");
            case "SPARK" -> tr(viewer, "gui.cosmetics.trail.spark");
            case "CLOUD" -> tr(viewer, "gui.cosmetics.trail.cloud");
            default -> tr(viewer, "gui.cosmetics.trail.none");
        };
    }
}
