package fr.chiasse.bedwars.sheepwars.boost;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.sheepwars.SwContext;
import fr.chiasse.bedwars.sheepwars.sheep.SheepDefinition;
import fr.chiasse.bedwars.sheepwars.item.SheepItems;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Boosters aleatoires pendant la guerre, comme dans le plugin SheepWars
 * open source (killax-d/SheepWars) : un bonus tombe toutes les X secondes
 * sur un joueur vivant au hasard.
 */
public final class SwBoosters {

    private final ChiasseBedWars plugin;
    private final SwContext context;
    private final String worldName;
    private final Random random = new Random();
    private BukkitTask task;
    private long lastGrantAt;

    public SwBoosters(SwContext context, String worldName) {
        this.context = context;
        this.plugin = context.plugin;
        this.worldName = worldName == null ? "" : worldName;
    }

    /** Demarre la pluie de boosters, si le delai est positif. */
    public void start() {
        stop();
        int seconds = context.config.boosterSeconds();
        if (seconds <= 0) {
            return;
        }
        task = plugin.tasks().timerSeconds(seconds, seconds, this::grant);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** Donne un booster a un joueur vivant au hasard. */
    private void grant() {
        List<Player> candidates = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == org.bukkit.GameMode.SURVIVAL && player.getWorld() != null
                    && player.getWorld().getName().equals(worldName)) {
                candidates.add(player);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        Player target = candidates.get(random.nextInt(candidates.size()));
        String boost = give(target);
        if (boost == null) {
            return;
        }
        lastGrantAt = System.currentTimeMillis();
        Language language = plugin.messages().languageOf(target);
        String name = plugin.messages().get(language, "sw.boost." + boost);
        String line = plugin.messages().get(language, "sw.boost.announce",
                "player", target.getName(), "boost", name);
        for (Player viewer : candidates) {
            viewer.sendMessage(Text.c(line));
        }
    }

    private String give(Player player) {
        int pick = random.nextInt(5);
        switch (pick) {
            case 1 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * 60, 2, true, false));
                return "shield";
            }
            case 2 -> {
                player.getInventory().addItem(new ItemStack(Material.ARROW, 16));
                return "arrows";
            }
            case 3 -> {
                SheepDefinition sheep = context.registry.random(random, context.config.allowedSheep());
                if (sheep == null) {
                    return null;
                }
                player.getInventory().addItem(SheepItems.create(plugin, sheep, 2,
                        plugin.messages().languageOf(player)));
                return "sheep";
            }
            case 4 -> {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 8.0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 5, 1, true, false));
                return "heal";
            }
            default -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 20, 1, true, false));
                return "speed";
            }
        }
    }

    public long lastGrantAt() {
        return lastGrantAt;
    }
}
