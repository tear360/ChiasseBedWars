#!/usr/bin/env python3
"""Ajoute les cles du systeme de langues aux fichiers de traduction.

Usage : python3 .tools/add_language_keys.py
Idempotent : les cles deja presentes sont remplacees, pas dupliquees.
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANG = ROOT / "src" / "main" / "resources" / "lang"

HELP_FR = [
    "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
    "&e/bw join <solo|duo|trio|squad> [classé] &8- &7rejoindre une file",
    "&e/bw leave &8- &7quitter la file ou la partie",
    "&e/bw vote [thème] &8- &7voter pour la map",
    "&e/bw stats [joueur] &8- &7statistiques",
    "&e/bw top [wins|kills|beds|rating] &8- &7classement",
    "&e/bw challenges &8- &7défis quotidiens et hebdomadaires",
    "&e/bw cosmetics &8- &7effets d'élimination et animations",
    "&e/bw friends | /friend &8- &7amis",
    "&e/bw party &8- &7gérer sa party",
    "&e/bw guild &8- &7gérer sa guilde",
    "&e/bw private &8- &7partie privée / presets",
    "&e/bw train &8- &7mode entraînement",
    "&e/bw replay &8- &7voir ses replays",
    "&e/bw season &8- &7saison classée en cours",
    "&e/bw language &8- &7choisir sa langue",
    "&e/bugreport <bug> &8- &7signaler un bug",
]

HELP_EN = [
    "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
    "&e/bw join <solo|duo|trio|squad> [ranked] &8- &7join a queue",
    "&e/bw leave &8- &7leave the queue or the game",
    "&e/bw vote [theme] &8- &7vote for the map",
    "&e/bw stats [player] &8- &7statistics",
    "&e/bw top [wins|kills|beds|rating] &8- &7leaderboard",
    "&e/bw challenges &8- &7daily and weekly challenges",
    "&e/bw cosmetics &8- &7kill effects and victory animations",
    "&e/bw friends | /friend &8- &7friends",
    "&e/bw party &8- &7manage your party",
    "&e/bw guild &8- &7manage your guild",
    "&e/bw private &8- &7private game / presets",
    "&e/bw train &8- &7training mode",
    "&e/bw replay &8- &7watch your replays",
    "&e/bw season &8- &7current ranked season",
    "&e/bw language &8- &7choose your language",
    "&e/bugreport <bug> &8- &7report a bug",
]

HELP_DE = [
    "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
    "&e/bw join <solo|duo|trio|squad> [ranked] &8- &7einer Warteschlange beitreten",
    "&e/bw leave &8- &7Warteschlange oder Spiel verlassen",
    "&e/bw vote [thema] &8- &7für die Map abstimmen",
    "&e/bw stats [spieler] &8- &7Statistiken",
    "&e/bw top [wins|kills|beds|rating] &8- &7Rangliste",
    "&e/bw challenges &8- &7tägliche und wöchentliche Herausforderungen",
    "&e/bw cosmetics &8- &7Kill-Effekte und Siegesanimationen",
    "&e/bw friends | /friend &8- &7Freunde",
    "&e/bw party &8- &7Party verwalten",
    "&e/bw guild &8- &7Gilde verwalten",
    "&e/bw private &8- &7privates Spiel / Presets",
    "&e/bw train &8- &7Trainingsmodus",
    "&e/bw replay &8- &7Replays ansehen",
    "&e/bw season &8- &7aktuelle Ranglistensaison",
    "&e/bw language &8- &7Sprache wählen",
    "&e/bugreport <bug> &8- &7einen Bug melden",
]

HELP_ES = [
    "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
    "&e/bw join <solo|duo|trio|squad> [ranked] &8- &7entrar en una cola",
    "&e/bw leave &8- &7salir de la cola o de la partida",
    "&e/bw vote [tema] &8- &7votar por el mapa",
    "&e/bw stats [jugador] &8- &7estadísticas",
    "&e/bw top [wins|kills|beds|rating] &8- &7clasificación",
    "&e/bw challenges &8- &7desafíos diarios y semanales",
    "&e/bw cosmetics &8- &7efectos de eliminación y animaciones de victoria",
    "&e/bw friends | /friend &8- &7amigos",
    "&e/bw party &8- &7gestionar tu party",
    "&e/bw guild &8- &7gestionar tu guild",
    "&e/bw private &8- &7partida privada / presets",
    "&e/bw train &8- &7modo entrenamiento",
    "&e/bw replay &8- &7ver tus replays",
    "&e/bw season &8- &7temporada clasificatoria actual",
    "&e/bw language &8- &7elegir tu idioma",
    "&e/bugreport <bug> &8- &7reportar un bug",
]

HELP_IT = [
    "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
    "&e/bw join <solo|duo|trio|squad> [ranked] &8- &7entrare in coda",
    "&e/bw leave &8- &7uscire dalla coda o dalla partita",
    "&e/bw vote [tema] &8- &7votare per la mappa",
    "&e/bw stats [giocatore] &8- &7statistiche",
    "&e/bw top [wins|kills|beds|rating] &8- &7classifica",
    "&e/bw challenges &8- &7sfide giornaliere e settimanali",
    "&e/bw cosmetics &8- &7effetti di eliminazione e animazioni di vittoria",
    "&e/bw friends | /friend &8- &7amici",
    "&e/bw party &8- &7gestire la tua party",
    "&e/bw guild &8- &7gestire la tua gilda",
    "&e/bw private &8- &7partita privata / preset",
    "&e/bw train &8- &7modalità allenamento",
    "&e/bw replay &8- &7vedere i tuoi replay",
    "&e/bw season &8- &7stagione classificata attuale",
    "&e/bw language &8- &7scegli la tua lingua",
    "&e/bugreport <bug> &8- &7segnalare un bug",
]

HELP_RU = [
    "&8&m----------&r &c&lChiasse&f&lBW &8&m----------",
    "&e/bw join <solo|duo|trio|squad> [ranked] &8- &7войти в очередь",
    "&e/bw leave &8- &7покинуть очередь или игру",
    "&e/bw vote [тема] &8- &7голосовать за карту",
    "&e/bw stats [игрок] &8- &7статистика",
    "&e/bw top [wins|kills|beds|rating] &8- &7таблица лидеров",
    "&e/bw challenges &8- &7ежедневные и еженедельные испытания",
    "&e/bw cosmetics &8- &7эффекты убийства и анимации победы",
    "&e/bw friends | /friend &8- &7друзья",
    "&e/bw party &8- &7управление группой",
    "&e/bw guild &8- &7управление гильдией",
    "&e/bw private &8- &7приватная игра / пресеты",
    "&e/bw train &8- &7режим тренировки",
    "&e/bw replay &8- &7смотреть повторы",
    "&e/bw season &8- &7текущий рейтинговый сезон",
    "&e/bw language &8- &7выбрать язык",
    "&e/bugreport <bug> &8- &7сообщить об ошибке",
]

HELP_ADMIN = ("&cAdmin &8: &e/bw admin&7, &e/bw status&7, &e/bw bugs&7, "
              "&e/bw arena&7, &e/bw map&7, &e/bw debug")

TRANSLATIONS = {
    "en": {
        "language.menu-title": "&8&lLanguages &7- &cChiasseBedWars",
        "language.current": "&aCurrent language",
        "language.click": "&eClick to play in this language",
        "language.server-default": "&7Server default language: &f{language}",
        "language.set": "&aLanguage set: &f{language}",
        "language.set-server": "&aServer default language: &f{language}",
        "language.unknown": "&cUnknown language: &f{code}&c. Choices: &ffr, en, de, es, it, ru",
        "language.help": "&e/bw language [fr|en|de|es|it|ru] &8- &7choose your language",
        "bw.help": "\n".join(HELP_EN),
        "bw.help-admin": HELP_ADMIN,
    },
    "de": {
        "language.menu-title": "&8&lSprachen &7- &cChiasseBedWars",
        "language.current": "&aAktuelle Sprache",
        "language.click": "&eKlicke, um in dieser Sprache zu spielen",
        "language.server-default": "&7Standardserversprache: &f{language}",
        "language.set": "&aSprache festgelegt: &f{language}",
        "language.set-server": "&aStandardserversprache: &f{language}",
        "language.unknown": "&cUnbekannte Sprache: &f{code}&c. Auswahl: &ffr, en, de, es, it, ru",
        "language.help": "&e/bw language [fr|en|de|es|it|ru] &8- &7Sprache wählen",
        "bw.help": "\n".join(HELP_DE),
        "bw.help-admin": HELP_ADMIN,
    },
    "es": {
        "language.menu-title": "&8&lIdiomas &7- &cChiasseBedWars",
        "language.current": "&aIdioma actual",
        "language.click": "&eHaz clic para jugar en este idioma",
        "language.server-default": "&7Idioma predeterminado del servidor: &f{language}",
        "language.set": "&aIdioma establecido: &f{language}",
        "language.set-server": "&aIdioma predeterminado del servidor: &f{language}",
        "language.unknown": "&cIdioma desconocido: &f{code}&c. Opciones: &ffr, en, de, es, it, ru",
        "language.help": "&e/bw language [fr|en|de|es|it|ru] &8- &7elegir tu idioma",
        "bw.help": "\n".join(HELP_ES),
        "bw.help-admin": HELP_ADMIN,
    },
    "it": {
        "language.menu-title": "&8&lLingue &7- &cChiasseBedWars",
        "language.current": "&aLingua attuale",
        "language.click": "&eClicca per giocare in questa lingua",
        "language.server-default": "&7Lingua predefinita del server: &f{language}",
        "language.set": "&aLingua impostata: &f{language}",
        "language.set-server": "&aLingua predefinita del server: &f{language}",
        "language.unknown": "&cLingua sconosciuta: &f{code}&c. Scelte: &ffr, en, de, es, it, ru",
        "language.help": "&e/bw language [fr|en|de|es|it|ru] &8- &7scegli la tua lingua",
        "bw.help": "\n".join(HELP_IT),
        "bw.help-admin": HELP_ADMIN,
    },
    "ru": {
        "language.menu-title": "&8&lЯзыки &7- &cChiasseBedWars",
        "language.current": "&aТекущий язык",
        "language.click": "&eНажмите, чтобы играть на этом языке",
        "language.server-default": "&7Язык сервера по умолчанию: &f{language}",
        "language.set": "&aЯзык установлен: &f{language}",
        "language.set-server": "&aЯзык сервера по умолчанию: &f{language}",
        "language.unknown": "&cНеизвестный язык: &f{code}&c. Варианты: &ffr, en, de, es, it, ru",
        "language.help": "&e/bw language [fr|en|de|es|it|ru] &8- &7выбрать язык",
        "bw.help": "\n".join(HELP_RU),
        "bw.help-admin": HELP_ADMIN,
    },
}


def quote(value):
    escaped = value.replace("\\", "\\\\").replace('"', '\\"')
    escaped = escaped.replace("\n", "\\n").replace("\t", "\\t")
    return '"' + escaped + '"'


def parse_file(path):
    entries = {}
    order = []
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#") or ":" not in line:
            continue
        key, _, value = line.partition(":")
        key = key.strip()
        value = value.strip()
        if key in entries or not key:
            continue
        entries[key] = value
        order.append(key)
    return entries, order


def main():
    for code, values in TRANSLATIONS.items():
        path = LANG / ("messages_%s.yml" % code)
        entries, order = parse_file(path)
        merged = {}
        for key in order:
            merged[key] = entries[key] if key not in values else quote(values[key])
        for key, value in values.items():
            if key not in merged:
                merged[key] = quote(value)
        lines = ['%s: %s' % (key, merged[key]) for key in sorted(merged)]
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")
        print("%s: %d cles (dont %d ajoutees)" % (
            path.name, len(lines), sum(1 for key in values if key not in entries)))


if __name__ == "__main__":
    main()
