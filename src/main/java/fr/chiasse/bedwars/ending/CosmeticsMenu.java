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

        // Guide : une seule ligne d'explication visible en haut du menu.
        set(0, Items.make(Material.BOOK, tr(viewer, "gui.cosmetics.guide-title"),
                java.util.Arrays.asList(tr(viewer, "gui.cosmetics.guide").split("\\n"))));

        // Section 1 : effets d'elimination (12 entrees, en-tete puis 2 rangees).
        set(9, sectionHeader(viewer, Material.IRON_SWORD, "gui.cosmetics.kill-effect",
                "gui.cosmetics.left-select", "gui.cosmetics.right-preview2"));
        KillEffectType selected = profile == null ? KillEffectType.NONE : profile.cosmetics.killEffectType();
        int slot = 10;
        for (KillEffectType type : KillEffectType.values()) {
            boolean unlocked = service.unlocked(owner, "kill_effect:" + type.name());
            boolean active = type == selected;
            List<String> lore = new ArrayList<>();
            if (type == KillEffectType.NONE) {
                lore.add(tr(viewer, "gui.cosmetics.kill-effect-none"));
            }
            if (!unlocked) {
                if (!lore.isEmpty()) {
                    lore.add("&8 ");
                }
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

        // Section 2 : animations de victoire (en-tete puis 6 entrees).
        set(27, sectionHeader(viewer, Material.FIREWORK_ROCKET, "gui.cosmetics.animation",
                "gui.cosmetics.toggle"));
        int animationSlot = 28;
        for (VictoryAnimation animation : VictoryAnimation.values()) {
            boolean enabled = profile == null || profile.settings.animation(animation);
            List<String> lore = new ArrayList<>();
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

        // Section 3 : trainees du lobby (en-tete puis 6 entrees).
        set(36, sectionHeader(viewer, Material.FEATHER, "gui.cosmetics.trails",
                "gui.cosmetics.trail-select"));
        int trailSlot = 37;
        String trail = profile == null ? "NONE" : profile.cosmetics.particleTrail;
        for (String id : service.trails()) {
            boolean active = id.equalsIgnoreCase(trail);
            List<String> lore = new ArrayList<>();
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

    /** En-tete de section : icone + intitule + aides, sans action au clic. */
    private ItemStack sectionHeader(Player viewer, Material icon, String titleKey, String... loreKeys) {
        List<String> lore = new ArrayList<>();
        for (String loreKey : loreKeys) {
            lore.add(tr(viewer, loreKey));
        }
        return Items.make(icon, tr(viewer, titleKey), lore);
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
