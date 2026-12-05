package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.model.GeneratorType;
import fr.chiasse.bedwars.model.TeamColor;
import fr.chiasse.bedwars.util.Rand;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Evenements dynamiques : boosts de generateurs, pluies de ressources,
 * reapparition acceleree, destruction automatique des lits, mort subite.
 */
public final class GameEvents {

    private static final List<String> POOL = List.of(
            "generator_boost", "diamond_surge", "emerald_surge",
            "resource_drop", "fast_respawn", "special_resources"
    );

    private final Game game;
    private final Random random = new Random();
    private String activeKey;
    private String activeDisplay;
    private long activeUntil;
    private long nextAt;
    private boolean suddenDeath;
    private long lastSuddenDamage;

    GameEvents(Game game) {
        this.game = game;
    }

    void start() {
        nextAt = System.currentTimeMillis() + 45_000L;
    }

    public String activeKey() {
        return activeKey;
    }

    public boolean suddenDeath() {
        return suddenDeath;
    }

    public void enableSuddenDeath() {
        if (suddenDeath) {
            return;
        }
        suddenDeath = true;
        game.announce("&4&lMORT SUBITE &7: les lits ne protègent plus, dégâts continus !", Sound.ENTITY_WITHER_SPAWN);
        activeDisplay = "&4Mort subite";
        game.logReplay("event", "sudden_death");
    }

    public long nextEventIn() {
        if (!game.settings().eventsEnabled) {
            return -1;
        }
        return Math.max(0, (nextAt - System.currentTimeMillis()) / 1000);
    }

    public String line() {
        if (suddenDeath) {
            return "&4Mort subite";
        }
        if (activeKey == null) {
            return null;
        }
        long seconds = Math.max(0, (activeUntil - System.currentTimeMillis()) / 1000);
        return "&d" + activeDisplay + " &7(" + seconds + "s)";
    }

    public double generatorMultiplier() {
        if ("generator_boost".equals(activeKey)) {
            return 2.0;
        }
        return 1.0;
    }

    public double generatorMultiplier(GeneratorType type) {
        if ("diamond_surge".equals(activeKey) && type == GeneratorType.DIAMOND) {
            return 3.0;
        }
        if ("emerald_surge".equals(activeKey) && type == GeneratorType.EMERALD) {
            return 3.0;
        }
        return generatorMultiplier();
    }

    public int respawnBonus() {
        return "fast_respawn".equals(activeKey) ? -3 : 0;
    }

    public void tick() {
        if (!game.settings().eventsEnabled) {
            return;
        }
        long now = System.currentTimeMillis();
        if (activeKey != null && now >= activeUntil) {
            endActive();
        }
        if (now >= nextAt && game.running()) {
            triggerRandom();
        }
        if (suddenDeath && game.state() == fr.chiasse.bedwars.model.GameState.DEATHMATCH
                && now - lastSuddenDamage > 5000) {
            lastSuddenDamage = now;
            applySuddenDeathDamage();
        }
    }

    private void triggerRandom() {
        List<String> candidates = new ArrayList<>(POOL);
        if (game.settings().enabledEvents != null && !game.settings().enabledEvents.isEmpty()) {
            candidates.retainAll(game.settings().enabledEvents);
        }
        if (candidates.isEmpty()) {
            candidates.addAll(POOL);
        }
        String key = candidates.get(random.nextInt(candidates.size()));
        trigger(key);
        nextAt = System.currentTimeMillis() + 60_000L + random.nextInt(30_000);
    }

    public void trigger(String key) {
        if (key == null) {
            return;
        }
        long duration = 45_000L;
        switch (key.toLowerCase(Locale.ROOT)) {
            case "generator_boost" -> {
                activeKey = "generator_boost";
                activeDisplay = "Générateurs x2";
                activeUntil = System.currentTimeMillis() + duration;
                game.announce("&b&lÉVÉNEMENT &7: les générateurs produisent &f2x &7plus vite pendant 45s !",
                        Sound.BLOCK_BEACON_ACTIVATE);
            }
            case "diamond_surge" -> {
                activeKey = "diamond_surge";
                activeDisplay = "Diamants x3";
                activeUntil = System.currentTimeMillis() + 60_000L;
                game.announce("&b&lÉVÉNEMENT &7: les générateurs de &bdiamants &7sont boostés !",
                        Sound.BLOCK_AMETHYST_BLOCK_CHIME);
            }
            case "emerald_surge" -> {
                activeKey = "emerald_surge";
                activeDisplay = "Émeraudes x3";
                activeUntil = System.currentTimeMillis() + 60_000L;
                game.announce("&a&lÉVÉNEMENT &7: les générateurs d'&aémeraudes &7sont boostés !",
                        Sound.BLOCK_AMETHYST_BLOCK_CHIME);
            }
            case "resource_drop" -> {
                game.announce("&6&lÉVÉNEMENT &7: une pluie de ressources tombe au centre !",
                        Sound.ENTITY_PLAYER_LEVELUP);
                dropAtCenter(Material.IRON_INGOT, 12);
                dropAtCenter(Material.GOLD_INGOT, 6);
                dropAtCenter(Material.DIAMOND, 2);
            }
            case "special_resources" -> {
                game.announce("&d&lÉVÉNEMENT &7: ressources spéciales au centre !",
                        Sound.ENTITY_FIREWORK_ROCKET_LAUNCH);
                dropAtCenter(Material.EMERALD, 3);
                dropAtCenter(Material.GOLDEN_APPLE, 2);
            }
            case "fast_respawn" -> {
                activeKey = "fast_respawn";
                activeDisplay = "Réapparition rapide";
                activeUntil = System.currentTimeMillis() + 60_000L;
                game.announce("&a&lÉVÉNEMENT &7: réapparition accélérée pendant 60s !",
                        Sound.ENTITY_ENDERMAN_TELEPORT);
            }
            case "auto_bed_destroy" -> {
                game.destroyAllBeds("Événement : destruction automatique des lits");
            }
            case "sudden_death" -> enableSuddenDeath();
            default -> {
                return;
            }
        }
        if (activeKey != null) {
            game.logReplay("event", activeKey);
        }
    }

    private void endActive() {
        activeKey = null;
        activeDisplay = null;
        game.announce("&7L'événement est terminé.", Sound.BLOCK_NOTE_BLOCK_BASS);
    }

    private void dropAtCenter(Material material, int amount) {
        Location center = game.center();
        if (center == null) {
            return;
        }
        World world = center.getWorld();
        if (world == null) {
            return;
        }
        for (int i = 0; i < amount; i++) {
            double dx = Rand.between(-3.0, 3.0);
            double dz = Rand.between(-3.0, 3.0);
            world.dropItemNaturally(center.clone().add(dx, 2.0, dz), new ItemStack(material, 1));
        }
    }

    private void applySuddenDeathDamage() {
        for (GamePlayer gp : game.allPlayers()) {
            Player player = org.bukkit.Bukkit.getPlayer(gp.uuid());
            if (player == null || !gp.alive() || gp.spectator()) {
                continue;
            }
            double health = player.getHealth();
            if (health > 2.0) {
                player.damage(1.0);
                player.sendActionBar(fr.chiasse.bedwars.util.Text.c("&4Mort subite ! &cTrouve un abri"));
            }
        }
    }

    public void reset() {
        activeKey = null;
        activeDisplay = null;
        suddenDeath = false;
    }

    public List<String> pool() {
        return POOL;
    }

    public TeamColor randomTeam() {
        List<GameTeam> teams = new ArrayList<>(game.teams().values());
        return teams.isEmpty() ? null : teams.get(random.nextInt(teams.size())).color();
    }
}
