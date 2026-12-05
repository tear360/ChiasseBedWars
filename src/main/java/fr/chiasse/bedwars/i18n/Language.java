package fr.chiasse.bedwars.i18n;

import org.bukkit.Material;

import java.util.List;
import java.util.Locale;

/**
 * Langues proposées par le plugin. Le français est la langue de référence et la
 * langue par défaut ; les autres langues peuvent être choisies par le serveur
 * (config.yml) ou par chaque joueur (/bw language ou le menu des langues).
 */
public enum Language {

    FR("fr", "Français", "France", "&6"),
    EN("en", "English", "United Kingdom", "&9"),
    DE("de", "Deutsch", "Germany", "&8"),
    ES("es", "Español", "Spain", "&e"),
    IT("it", "Italiano", "Italy", "&a"),
    RU("ru", "Русский", "Russia", "&c");

    private final String code;
    private final String display;
    private final String country;
    private final String color;

    Language(String code, String display, String country, String color) {
        this.code = code;
        this.display = display;
        this.country = country;
        this.color = color;
    }

    /** Code court utilisé pour les fichiers de traduction (fr, en, de...). */
    public String code() {
        return code;
    }

    /** Nom natif de la langue. */
    public String display() {
        return display;
    }

    public String colored() {
        return color + display;
    }

    /** Pays associé, utile pour les icônes ou les infobulles. */
    public String country() {
        return country;
    }

    public Material icon() {
        return Material.BOOK;
    }

    public static List<String> codes() {
        return List.of("fr", "en", "de", "es", "it", "ru");
    }

    /** Résout une langue par code, nom ou nom natif. */
    public static Language parse(String input) {
        return parse(input, null);
    }

    public static Language parse(String input, Language fallback) {
        if (input == null || input.isBlank()) {
            return fallback;
        }
        String cleaned = input.trim();
        for (Language language : values()) {
            if (language.code.equalsIgnoreCase(cleaned)
                    || language.name().equalsIgnoreCase(cleaned)
                    || language.display.equalsIgnoreCase(cleaned)) {
                return language;
            }
        }
        return fallback;
    }

    /** Résolution depuis la locale système (fr_FR, en_US, de_DE...). */
    public static Language ofLocale(Locale locale) {
        if (locale == null) {
            return FR;
        }
        return parse(locale.getLanguage(), FR);
    }
}
