package fr.chiasse.bedwars.game;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;

import java.util.Map;

/**
 * Module de jeu : enregistre l'ecouteur et expose le service de parties.
 */
public final class GameModule implements Module {

    private final ChiasseBedWars plugin;
    private final GameServiceImpl service;
    private GameListener listener;

    public GameModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.service = new GameServiceImpl(plugin);
    }

    @Override
    public String id() {
        return "gameplay";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("game.joined", "&aTu as rejoint la partie &f{arena}&a."),
                Map.entry("game.left", "&7Tu as quitté la partie."),
                Map.entry("game.full", "&cCette partie est complète."),
                Map.entry("game.not-running", "&cCette partie n'est pas en cours."),
                Map.entry("game.countdown", "&eDépart dans &f{seconds}s"),
                Map.entry("game.bed-destroyed", "&c&lLIT DÉTRUIT &7: {team}"),
                Map.entry("game.eliminated", "&c&lÉQUIPE ÉLIMINÉE &7: {team}"),
                Map.entry("game.spectator", "&7Tu es spectateur de cette partie."),
                Map.entry("game.reconnect", "&a&lRECONNEXION &7- tu as retrouvé ta partie."),
                Map.entry("game.reconnect-expired", "&cTa partie n'est plus disponible."),
                Map.entry("game.protected-block", "&cCe bloc est protégé."),
                Map.entry("game.outside-arena", "&cTu es hors de l'arène.")
        ));
        listener = new GameListener(service);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        plugin.getLogger().info("Module de jeu pret (boutique, lits, generateurs, combat, evenements).");
    }

    @Override
    public void stop() {
        service.shutdown();
    }

    @Override
    public void shutdown() {
        service.shutdown();
    }

    public GameServiceImpl service() {
        return service;
    }
}
