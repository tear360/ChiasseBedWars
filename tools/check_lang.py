#!/usr/bin/env python3
"""Verifie que les fichiers lang/messages_<code>.yml ont exactement les memes cles
que lang/messages_fr.yml, dans le meme ordre, avec des valeurs bien quotees."""
import re
import sys
from pathlib import Path

LANG_DIR = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "lang"
BACKSLASH = chr(92)
QUOTE = chr(34)


def unescaped_quotes(inner):
    count = 0
    index = 0
    while index < len(inner):
        if inner[index] == BACKSLASH:
            index += 2
            continue
        if inner[index] == QUOTE:
            count += 1
        index += 1
    return count


def read_keys(path):
    entries = []
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.lstrip().startswith("#"):
            continue
        match = re.match(r"^([A-Za-z0-9_.\-]+): (\".*\")$", line)
        if not match:
            entries.append(("BAD LINE", line[:100]))
            continue
        key, value = match.group(1), match.group(2)
        if unescaped_quotes(value[1:-1]) > 0:
            entries.append(("BAD QUOTES", line[:100]))
            continue
        entries.append((key, "ok"))
    return entries


def main():
    reference = read_keys(LANG_DIR / "messages_fr.yml")
    reference_keys = [entry[0] for entry in reference]
    bad_reference = [entry for entry in reference if entry[1] != "ok"]
    print("fr: %d entrees, %d ligne(s) invalide(s)" % (len(reference), len(bad_reference)))
    for entry in bad_reference[:10]:
        print("  fr invalide:", entry)

    codes = sys.argv[1:] or ["en", "de", "es", "it", "ru"]
    failed = False
    # Une cle qui est aussi le prefixe d'une autre est convertie en section par
    # Bukkit : sa valeur est perdue en jeu. On refuse ce cas.
    collisions = sorted(key for key in reference_keys
                        if any(other.startswith(key + ".") for other in reference_keys))
    if collisions:
        failed = True
        print("collisions de prefixe :", collisions)
    for code in codes:
        path = LANG_DIR / ("messages_%s.yml" % code)
        if not path.is_file():
            print("%s: fichier absent" % code)
            failed = True
            continue
        entries = read_keys(path)
        keys = [entry[0] for entry in entries]
        bad = [entry for entry in entries if entry[1] != "ok"]
        missing = [key for key in reference_keys if key not in keys]
        extra = [key for key in keys if key not in reference_keys]
        same_order = keys == reference_keys
        if bad or missing or extra or not same_order or len(entries) != len(reference):
            failed = True
        print("%s: %d entrees | invalides=%d manquantes=%d en trop=%d meme ordre=%s"
              % (code, len(entries), len(bad), len(missing), len(extra), same_order))
        for entry in bad[:5]:
            print("  invalide:", entry)
        if missing:
            print("  manquantes:", missing[:10])
        if extra:
            print("  en trop:", extra[:10])
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
