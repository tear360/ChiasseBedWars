#!/usr/bin/env python3
"""Contrôle croisé : clés de messages littérales utilisées par le code Java
et présence dans messages_fr.yml (référence). Sert à repérer les libellés
non traduits ou les clés oubliées après un refactor."""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "src" / "main" / "java"
FR = ROOT / "src" / "main" / "resources" / "lang" / "messages_fr.yml"

key_re = re.compile(r'"([a-z][a-z0-9_]*\.[a-z0-9_.\-]+)"')
yaml_re = re.compile(r'^([a-zA-Z0-9_.\-]+):', re.M)

keys = set(yaml_re.findall(FR.read_text(encoding="utf-8")))
used = {}
for path in JAVA.rglob("*.java"):
    text = path.read_text(encoding="utf-8", errors="replace")
    for match in key_re.finditer(text):
        used.setdefault(match.group(1), set()).add(path.relative_to(ROOT).as_posix())

# Les clés construites par concaténation ne sont pas littérales : on ignore
# les familles dynamiques connues.
DYNAMIC = ("gui.theme.", "gui.bugs.status.", "gui.replay.mode.", "gui.stats.title-name.", "gui.npc.")

missing = []
for key, files in sorted(used.items()):
    if key in keys or key.startswith(DYNAMIC):
        continue
    # suffixe .name/.description d'une famille dynamique
    if any(key.startswith(p) for p in DYNAMIC):
        continue
    missing.append((key, sorted(files)))

print(f"clés YAML (fr) : {len(keys)}")
print(f"clés littérales utilisées : {len(used)}")
print(f"clés absentes : {len(missing)}")
for key, files in missing:
    print(f"  {key}  <- {', '.join(files)}")
sys.exit(1 if missing else 0)
