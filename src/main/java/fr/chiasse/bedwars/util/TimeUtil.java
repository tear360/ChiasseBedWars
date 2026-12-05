package fr.chiasse.bedwars.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Formatage de durées et de dates.
 */
public final class TimeUtil {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private TimeUtil() {
    }

    public static String duration(long seconds) {
        if (seconds < 0) {
            seconds = 0;
        }
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) {
            return h + "h " + m + "m " + s + "s";
        }
        if (m > 0) {
            return m + "m " + s + "s";
        }
        return s + "s";
    }

    public static String clock(long seconds) {
        long m = Math.max(0, seconds) / 60;
        long s = Math.max(0, seconds) % 60;
        return String.format("%02d:%02d", m, s);
    }

    public static String date(long epochMillis) {
        return DATE.format(Instant.ofEpochMilli(epochMillis));
    }

    public static String ago(long epochMillis) {
        long diff = Math.max(0, System.currentTimeMillis() - epochMillis) / 1000;
        if (diff < 60) {
            return "il y a " + diff + "s";
        }
        if (diff < 3600) {
            return "il y a " + (diff / 60) + "m";
        }
        if (diff < 86400) {
            return "il y a " + (diff / 3600) + "h";
        }
        return "il y a " + (diff / 86400) + "j";
    }
}
