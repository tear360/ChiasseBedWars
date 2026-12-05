package fr.chiasse.bedwars.api;

import org.bukkit.command.CommandSender;

import java.util.Map;

/**
 * Métriques, journaux structurés et alertes.
 */
public interface MetricsService {

    void timing(String metric, long millis);

    void counter(String metric, long delta);

    void gauge(String metric, double value);

    void error(String context, Throwable throwable);

    void info(String category, String message);

    Map<String, Object> snapshot();

    void sendStatus(CommandSender sender);

    void flush();

    void shutdown();
}
