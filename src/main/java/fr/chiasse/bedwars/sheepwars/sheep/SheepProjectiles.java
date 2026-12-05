package fr.chiasse.bedwars.sheepwars.sheep;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.sheepwars.game.SwPlayer;
import fr.chiasse.bedwars.sheepwars.game.SwSession;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registre central des moutons en vol : une seule tache de tick pour toutes
 * les parties, un plafond par partie et un nettoyage garanti a la fin.
 */
public final class SheepProjectiles {

    private final ChiasseBedWars plugin;
    private final Map<SwSession, List<SheepProjectile>> active = new HashMap<>();

    public SheepProjectiles(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    public SheepProjectile launch(SwSession session, SwPlayer owner, SheepDefinition definition,
                                  Location start, Vector velocity) {
        if (session == null || definition == null || start == null || start.getWorld() == null) {
            return null;
        }
        int limit = session.config().maxActiveSheepPerGame();
        if (count(session) >= limit) {
            return null;
        }
        try {
            ItemDisplay display = (ItemDisplay) start.getWorld().spawnEntity(start, EntityType.ITEM_DISPLAY);
            SheepProjectile projectile = new SheepProjectile(session, owner, definition, display, start, velocity);
            projectile.appear();
            active.computeIfAbsent(session, key -> new ArrayList<>()).add(projectile);
            return projectile;
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Impossible de creer un mouton en vol: " + throwable.getMessage());
            return null;
        }
    }

    static ItemStack model(SheepDefinition definition) {
        return SheepItems.create(ChiasseBedWars.get(), definition, 1,
                ChiasseBedWars.get().messages().defaultLanguage());
    }

    /** Appele chaque tick par le module. */
    public void tickAll() {
        if (active.isEmpty()) {
            return;
        }
        for (Map.Entry<SwSession, List<SheepProjectile>> entry : new ArrayList<>(active.entrySet())) {
            List<SheepProjectile> list = entry.getValue();
            for (int i = list.size() - 1; i >= 0; i--) {
                SheepProjectile projectile = list.get(i);
                try {
                    if (!projectile.tick()) {
                        list.remove(i);
                    }
                } catch (Throwable throwable) {
                    plugin.getLogger().warning("Tick de mouton en echec: " + throwable.getMessage());
                    projectile.remove();
                    list.remove(i);
                }
            }
            if (list.isEmpty()) {
                active.remove(entry.getKey());
            }
        }
    }

    public int count(SwSession session) {
        List<SheepProjectile> list = active.get(session);
        return list == null ? 0 : list.size();
    }

    public int total() {
        int total = 0;
        for (List<SheepProjectile> list : active.values()) {
            total += list.size();
        }
        return total;
    }

    public void removeSession(SwSession session) {
        List<SheepProjectile> list = active.remove(session);
        if (list == null) {
            return;
        }
        for (SheepProjectile projectile : list) {
            projectile.despawn();
        }
    }

    /** Nettoie les entites orphelines d'un monde supprime. */
    public void purgeWorld(org.bukkit.World world) {
        if (world == null) {
            return;
        }
        for (Map.Entry<SwSession, List<SheepProjectile>> entry : new ArrayList<>(active.entrySet())) {
            if (entry.getKey().arena().world != null && entry.getKey().arena().world.equals(world.getName())) {
                removeSession(entry.getKey());
            }
        }
    }

    public void shutdown() {
        for (List<SheepProjectile> list : new ArrayList<>(active.values())) {
            for (SheepProjectile projectile : list) {
                projectile.despawn();
            }
        }
        active.clear();
    }
}
