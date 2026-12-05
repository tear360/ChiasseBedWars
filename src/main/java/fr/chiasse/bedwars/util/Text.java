package fr.chiasse.bedwars.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;

/**
 * Helpers de texte : codes couleurs classiques, conversion en Component.
 */
public final class Text {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private Text() {
    }

    public static String color(String input) {
        if (input == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static Component c(String input) {
        return LEGACY.deserialize(color(input));
    }

    public static List<Component> c(List<String> lines) {
        List<Component> out = new ArrayList<>();
        if (lines != null) {
            for (String line : lines) {
                out.add(c(line));
            }
        }
        return out;
    }

    public static String strip(String input) {
        return ChatColor.stripColor(color(input));
    }

    public static void send(CommandSender sender, String message) {
        if (sender != null && message != null && !message.isEmpty()) {
            sender.sendMessage(c(message));
        }
    }

    public static String bar(double fraction, int length, String filled, String empty) {
        int clamped = (int) Math.round(Math.max(0, Math.min(1, fraction)) * length);
        StringBuilder sb = new StringBuilder();
        sb.append(filled);
        sb.append("|".repeat(clamped));
        sb.append(empty);
        sb.append("|".repeat(Math.max(0, length - clamped)));
        return sb.toString();
    }

    public static String pad(String input, int width) {
        String plain = strip(input);
        if (plain.length() >= width) {
            return plain.substring(0, width);
        }
        return plain + " ".repeat(width - plain.length());
    }

    public static String capitalize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(input.charAt(0)) + input.substring(1).toLowerCase();
    }
}
