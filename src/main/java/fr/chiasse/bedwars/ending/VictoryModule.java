package fr.chiasse.bedwars.ending;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;

import java.util.Map;

/**
 * Module de fin de partie : cérémonie de victoire, podium, effets d'élimination
 * et menu de cosmetiques.
 */
public final class VictoryModule implements Module {

    private final ChiasseBedWars plugin;
    private final KillEffectServiceImpl killEffects;
    private final CosmeticsServiceImpl cosmetics;
    private final VictoryServiceImpl victory;
    private EndingListener listener;

    public VictoryModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.killEffects = new KillEffectServiceImpl(plugin);
        this.cosmetics = new CosmeticsServiceImpl(plugin, killEffects);
        this.victory = new VictoryServiceImpl(plugin);
    }

    @Override
    public String id() {
        return "rewards";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("victory.winner", "&6&lVICTOIRE &7- {team} &fremporte la partie !"),
                Map.entry("victory.draw", "&7&lMATCH NUL &7- aucun survivant."),
                Map.entry("victory.results", "&7Résultats dans &f{seconds}s&7..."),
                Map.entry("victory.podium.category", "&6{category} &7- &f{player} &8(&e{value}&8)"),
                Map.entry("victory.requeue-later", "&eLa partie se termine encore, réessaie dans un instant avec &f/bw join&e."),
                Map.entry("cosmetics.unlocked", "&aCosmétique débloqué : &f{name}"),
                Map.entry("cosmetics.locked", "&cCosmétique verrouillé &7- niveau &f{level} requis."),
                Map.entry("cosmetics.selected", "&aCosmétique sélectionné : &f{name}"),
                Map.entry("cosmetics.enabled", "&aAnimation activée : &f{name}"),
                Map.entry("cosmetics.disabled", "&7Animation désactivée : &f{name}")
        ));
        listener = new EndingListener(victory);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        plugin.getLogger().info("Module de fin de partie pret (podium, effets d'elimination, cosmetiques).");
    }

    @Override
    public void stop() {
        victory.shutdown();
        killEffects.cleanup();
    }

    @Override
    public void shutdown() {
        stop();
    }

    public VictoryServiceImpl victoryService() {
        return victory;
    }

    public KillEffectServiceImpl killEffectService() {
        return killEffects;
    }

    public CosmeticsServiceImpl cosmeticsService() {
        return cosmetics;
    }
}
