#!/usr/bin/env python3
"""Fusionne translations/*.json dans src/main/resources/lang/messages_<code>.yml.

Chaque fichier JSON contient des entrees de la forme :

    {
      "gui.example.title": {
        "fr": "&8Titre", "en": "&8Title", "de": "&8Titel",
        "es": "&8Titulo", "it": "&8Titolo", "ru": "&8Заголовок"
      }
    }

Les six fichiers YAML sont reecrits tries par cle, dans le meme ordre, en
conservant les valeurs deja presentes. Ecrire \\n dans une valeur JSON produit
un saut de ligne dans le jeu (echappe une seule fois dans le YAML).
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANG = ROOT / "src" / "main" / "resources" / "lang"
TRANS = ROOT / "translations"
CODES = ["fr", "en", "de", "es", "it", "ru"]
KEY_RE = re.compile(r'^([A-Za-z0-9_.\-]+): (".*")$')


def read_file(path):
    header = []
    entries = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        if line.lstrip().startswith("#"):
            header.append(line)
            continue
        match = KEY_RE.match(line)
        if not match:
            raise SystemExit("ligne invalide dans %s : %r" % (path.name, line))
        entries[match.group(1)] = match.group(2)
    return header, entries


def yaml_quote(value):
    value = value.replace('"', '\\"')
    value = value.replace("\r", "")
    value = value.replace("\n", "\\n")
    return '"' + value + '"'


def main():
    if not TRANS.is_dir():
        raise SystemExit("dossier translations/ absent")
    incoming = {}
    for path in sorted(TRANS.glob("*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        for key, values in data.items():
            missing = [code for code in CODES if code not in values]
            if missing:
                raise SystemExit("%s : traductions manquantes pour %s (%s)"
                                 % (path.name, key, ", ".join(missing)))
            if key in incoming and incoming[key] != values:
                raise SystemExit("cle en conflit entre fichiers : " + key)
            incoming[key] = values

    for code in CODES:
        path = LANG / ("messages_%s.yml" % code)
        header, entries = read_file(path)
        for key, values in incoming.items():
            entries[key] = yaml_quote(values[code])
        lines = list(header) + [""]
        lines.extend("%s: %s" % (key, entries[key]) for key in sorted(entries))
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")
        print("%s: %d cles" % (path.name, len(entries)))

    print("%d cles GUI fusionnees depuis %d fichier(s)."
          % (len(incoming), len(list(TRANS.glob("*.json")))))
    return 0


if __name__ == "__main__":
    sys.exit(main())
