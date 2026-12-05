package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Items;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Vitrine des cosmetiques : mannequins cliquables sur l'ile dediee.
 */
public final class CosmeticsShowcase {

    private static final String[] LABELS = {
            "&d&lEffets d'élimination",
            "&6&lAnimations de victoire",
            "&b&lTraînées de particules",
            "&e&lTitres & Badges"
    };

    private static final Material[] ICONS = {
            Material.NETHER_STAR, Material.FIREWORK_ROCKET, Material.ENDER_PEARL, Material.NAME_TAG
    };

    private final ChiasseBedWars plugin;
    private final World world;
    private final NamespacedKey key;
    private final List<java.util.UUID> stands = new ArrayList<>();

    public CosmeticsShowcase(ChiasseBedWars plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        this.key = new NamespacedKey(plugin, "showcase");
    }

    public void build() {
        removeAll();
        int cx = LobbyLayout.SHOWCASE_ISLAND[0];
        int cz = LobbyLayout.SHOWCASE_ISLAND[1];
        for (int i = 0; i < LABELS.length; i++) {
            Location location = new Location(world, cx - 3 + i * 2 + 0.5, LobbyLayout.FLOOR_Y + 3, cz + 0.5);
            location.getChunk().load();
            final int index = i;
            ArmorStand stand = world.spawn(location, ArmorStand.class, entity -> {
                entity.setBasePlate(false);
                entity.setArms(true);
                entity.setGravity(false);
                entity.setInvulnerable(true);
                entity.setSilent(true);
                entity.setPersistent(true);
                entity.setCustomNameVisible(true);
                entity.customName(Text.c(LABELS[index]));
                entity.setSmall(true);
                entity.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, index);
                EntityEquipment equipment = entity.getEquipment();
                if (equipment != null) {
                    equipment.setHelmet(Items.head(null, LABELS[index], List.of()));
                    equipment.setItemInMainHand(new ItemStack(ICONS[index]));
                }
            });
            stands.add(stand.getUniqueId());
        }
    }

    public boolean handle(Player player, Entity entity) {
        if (entity == null) {
            return false;
        }
        Integer index = entity.getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        if (index == null) {
            return false;
        }
        if (!Services.ready()) {
            plugin.messages().send(player, "general.disabled");
            return true;
        }
        try {
            Services.api().cosmetics().openMenu(player);
        } catch (Exception exception) {
            plugin.messages().send(player, "general.disabled");
        }
        return true;
    }

    public void removeAll() {
        for (java.util.UUID id : new ArrayList<>(stands)) {
            Entity entity = plugin.getServer().getEntity(id);
            if (entity != null) {
                entity.remove();
            }
        }
        stands.clear();
    }

    public static Color glowColor() {
        return Color.fromRGB(255, 105, 180);
    }
}
