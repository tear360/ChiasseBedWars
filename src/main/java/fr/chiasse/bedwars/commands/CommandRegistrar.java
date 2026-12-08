package fr.chiasse.bedwars.commands;

import fr.chiasse.bedwars.ChiasseBedWars;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

/**
 * Installe les executeurs de commandes déclarés dans plugin.yml.
 */
public final class CommandRegistrar {

    private CommandRegistrar() {
    }

    public static void register(ChiasseBedWars plugin) {
        BwCommand bw = new BwCommand(plugin);
        bind(plugin, "bw", bw);
        bind(plugin, "games", new GamesCommand(plugin));
        bind(plugin, "bugreport", new BugReportCommand(plugin));
        bind(plugin, "friend", new FriendCommand(plugin));
        bind(plugin, "party", new PartyCommand(plugin));
        bind(plugin, "guild", new GuildCommand(plugin));
        bind(plugin, "stats", new StatsCommand(plugin));
        bind(plugin, "queue", new QueueCommand(plugin));
        bind(plugin, "start", new StartCommand(plugin));
        bind(plugin, "replay", new ReplayCommand(plugin));
        bind(plugin, "train", new TrainCommand(plugin));
        bind(plugin, "cosmetics", new CosmeticsCommand(plugin));
        bind(plugin, "language", new LanguageCommand(plugin));
        if (plugin.sheepWars() != null) {
            bind(plugin, "sw", new fr.chiasse.bedwars.sheepwars.command.SwCommand(plugin, plugin.sheepWars()));
        }
        if (plugin.bomberman() != null) {
            bind(plugin, "bomberman", new fr.chiasse.bedwars.bomberman.BombermanCommand(plugin));
        }
        if (plugin.blockSumo() != null) {
            bind(plugin, "blocksumo", new fr.chiasse.bedwars.blocksumo.BlockSumoCommand(plugin));
        }
        if (plugin.auth() != null && plugin.auth().service() != null) {
            fr.chiasse.bedwars.auth.AuthCommand auth =
                    new fr.chiasse.bedwars.auth.AuthCommand(plugin, plugin.auth().service());
            bind(plugin, "register", auth);
            bind(plugin, "login", auth);
        }
        if (plugin.ranks() != null && plugin.ranks().service() != null) {
            bind(plugin, "rank", new fr.chiasse.bedwars.ranks.RankCommand(plugin, plugin.ranks().service()));
        }
    }

    private static void bind(ChiasseBedWars plugin, String name, Object executor) {
        PluginCommand command = plugin.getCommand(name);
        if (command == null) {
            plugin.getLogger().warning("Commande absente de plugin.yml : " + name);
            return;
        }
        if (executor instanceof CommandExecutor commandExecutor) {
            command.setExecutor(commandExecutor);
        }
        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }
}
