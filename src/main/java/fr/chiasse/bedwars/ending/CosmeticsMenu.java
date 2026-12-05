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
 * trails et titres.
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
    public void build(Player viewer) {
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE, "&8");
        PlayerProfile profile = service.profile(owner);

        List<String> headLore = new ArrayList<>();
        if (profile != null) {
            headLore.add("&7Niveau : &e" + profile.level);
            headLore.add("&7Pièces : &6" + profile.coins);
            headLore.add("&7XP : &f" + profile.xp);
        } else {
            headLore.add("&7Profil indisponible");
        }
        set(4, Items.head(owner, "&6&lCosmétiques", headLore));
        set(8, Items.make(Material.BARRIER, "&cFermer"), player -> player.closeInventory());

        KillEffectType selected = profile == null ? KillEffectType.NONE : profile.cosmetics.killEffectType();
        int slot = 9;
        for (KillEffectType type : KillEffectType.values()) {
            boolean unlocked = service.unlocked(owner, "kill_effect:" + type.name());
            boolean active = type == selected;
            List<String> lore = new ArrayList<>();
            lore.add("&7" + (type == KillEffectType.NONE ? "Aucune animation" : "Animation d'élimination"));
            lore.add("&8 ");
            if (!unlocked) {
                lore.add("&cVerrouillé &7- niveau &f" + type.requiredLevel() + " requis");
                lore.add("&8(ton niveau : &7" + (profile == null ? 0 : profile.level) + "&8)");
            } else if (active) {
                lore.add("&a&lSÉLECTIONNÉ");
                lore.add("&7Clic droit : aperçu");
            } else {
                lore.add("&eClic gauche &7pour sélectionner");
                lore.add("&eClic droit &7pour un aperçu");
            }
            ItemStack item = Items.make(unlocked ? type.icon() : Material.GRAY_DYE,
                    (unlocked ? type.color() : "&8") + type.display(), lore);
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
                    plugin.messages().send(player, "cosmetics.selected", "name", type.display());
                    refresh(player);
                }
            });
        }

        int animationSlot = 27;
        for (VictoryAnimation animation : VictoryAnimation.values()) {
            boolean enabled = profile == null || profile.settings.animation(animation);
            List<String> lore = new ArrayList<>();
            lore.add("&7Animation de fin de partie");
            lore.add(enabled ? "&aActivée" : "&cDésactivée");
            lore.add("&8 ");
            lore.add("&eClic &7pour activer / désactiver");
            ItemStack item = Items.make(enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                    (enabled ? "&a" : "&7") + animation.display(), lore);
            if (enabled) {
                Items.glow(item);
            }
            set(animationSlot++, item, (player, click) -> {
                boolean now = service.toggleAnimation(owner, animation);
                plugin.messages().send(player, now ? "cosmetics.enabled" : "cosmetics.disabled",
                        "name", animation.display());
                refresh(player);
            });
        }

        int trailSlot = 36;
        String trail = profile == null ? "NONE" : profile.cosmetics.particleTrail;
        for (String id : service.trails()) {
            boolean active = id.equalsIgnoreCase(trail);
            List<String> lore = new ArrayList<>();
            lore.add("&7Traînée de particules dans le lobby");
            lore.add(active ? "&a&lSÉLECTIONNÉ" : "&eClic pour sélectionner");
            ItemStack item = Items.make(iconForTrail(id), (active ? "&a" : "&f") + nameForTrail(id), lore);
            if (active) {
                Items.glow(item);
            }
            set(trailSlot++, item, player -> {
                if (service.selectTrail(owner, id)) {
                    plugin.messages().send(player, "cosmetics.selected", "name", nameForTrail(id));
                    refresh(player);
                }
            });
        }

        set(45, Items.make(Material.NAME_TAG, "&e&lTitre actuel",
                "&7" + (profile == null || profile.title == null || profile.title.equals("NONE")
                        ? "Aucun titre" : profile.title),
                "&8Débloqué via les niveaux et succès."));
        set(46, Items.make(Material.SHIELD, "&b&lBadge",
                "&7" + (profile == null ? "—" : profile.cosmetics.badge),
                "&8Débloqué via les événements de saison."));
        set(49, Items.make(Material.ARROW, "&7Retour"), player ->
                plugin.menus().back(player));
        set(53, Items.make(Material.LIME_STAINED_GLASS_PANE, "&aFermer"), player ->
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

    private String nameForTrail(String id) {
        return switch (id) {
            case "FLAME" -> "Traînée de feu";
            case "HEART" -> "Traînée de coeurs";
            case "NOTE" -> "Traînée musicale";
            case "SPARK" -> "Traînée électrique";
            case "CLOUD" -> "Traînée nuageuse";
            default -> "Aucune traînée";
        };
    }
}
