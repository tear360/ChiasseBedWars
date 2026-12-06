#!/usr/bin/env python3
"""Consolide les clés de traduction après la grande passe GUI.

1. Renomme les clés qui étaient aussi préfixes d'une autre clé : Bukkit
   transforme alors la valeur en section et le libellé disparaît en jeu.
2. Supprime les clés mortes.
3. Remplace les doublons stricts (mêmes valeurs dans les six langues) par la
   clé commune gui.common.*.

Le script met à jour translations/*.json ET les YAML, puis réécrit les
références littérales dans le code Java.
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TRANS = ROOT / "translations"
LANG = ROOT / "src" / "main" / "resources" / "lang"
JAVA = ROOT / "src" / "main" / "java"
CODES = ["fr", "en", "de", "es", "it", "ru"]
JSON_KEY_RE = re.compile(r'^(\s*)"([^"]+)":')
YAML_KEY_RE = re.compile(r'^([A-Za-z0-9_.\-]+): ')

RENAMES = {
    "gui.admin.queues.header": "gui.admin.queues.header.title",
    "bmb.bonus": "bmb.bonus.line",
    "gui.cosmetics.trail": "gui.cosmetics.trail.lore",
    "gui.private.disband": "gui.private.disband.name",
    "gui.private.preset.empty": "gui.private.preset.empty.name",
    "gui.private.preset.save": "gui.private.preset.save.name",
    "gui.private.start": "gui.private.start.name",
    "gui.queue.leave": "gui.queue.leave.name",
    "gui.queue.no-party": "gui.queue.no-party.name",
    "gui.queue.vote": "gui.queue.vote.name",
    "gui.sheepwars.sheep.tip": "gui.sheepwars.sheep.tip.line",
    "gui.stats.achievements": "gui.stats.achievements.name",
    "gui.stats.leaderboard": "gui.stats.leaderboard.name",
    "gui.training.action.quit": "gui.training.action.quit.name",
    "gui.training.action.restart": "gui.training.action.restart.name",
    "gui.training.course.no-record": "gui.training.course.no-record.name",
    "gui.training.duel-arena": "gui.training.duel-arena.name",
    "gui.training.duel.none": "gui.training.duel.none.name",
    "gui.training.leave": "gui.training.leave.name",
    "gui.training.lobby": "gui.training.lobby.name",
    "gui.training.play": "gui.training.play.name",
    "gui.training.records": "gui.training.records.name",
    "gui.vote.total": "gui.vote.total.line",
}

DELETE = {"bmb.join"}

MERGES = {
    "gui.admin.active-games.lore.theme": "gui.common.theme",
    "gui.admin.arena-detail.lore.theme": "gui.common.theme",
    "gui.admin.arenas.lore.theme": "gui.common.theme",
    "gui.admin.game-detail.lore.theme": "gui.common.theme",
    "gui.admin.generate.summary.theme": "gui.common.theme",
    "gui.ending.results.map-theme": "gui.common.theme",
    "gui.admin.arena-detail.lore.mode": "gui.common.mode",
    "gui.admin.arenas.lore.mode": "gui.common.mode",
    "gui.admin.generate.summary.mode": "gui.common.mode",
    "gui.admin.private.lore.mode": "gui.common.mode",
    "gui.ending.results.map-mode": "gui.common.mode",
    "gui.admin.generator-type.button.team": "gui.common.team",
    "gui.admin.generator-type.lore.team": "gui.common.team",
    "gui.admin.generators.lore.team": "gui.common.team",
    "gui.admin.team-editor.lore.team": "gui.common.team",
    "gui.ending.category.team": "gui.common.team",
    "gui.admin.active-games.lore.duration": "gui.common.duration",
    "gui.admin.game-detail.lore.duration": "gui.common.duration",
    "gui.admin.private.lore.duration": "gui.common.duration",
    "gui.admin.arena-detail.lore.world": "gui.common.world",
    "gui.admin.arenas.lore.world": "gui.common.world",
    "gui.admin.editor.lore.world": "gui.common.world",
    "gui.admin.generators.lore.arena": "gui.common.arena",
    "gui.ending.results.map-arena": "gui.common.arena",
    "gui.ending.results.coins": "gui.common.coins",
    "gui.stats.coins": "gui.common.coins",
    "gui.admin.worlds.lore.players": "gui.common.players",
    "gui.admin.generate.theme.select": "gui.common.click",
}

REPLACEMENTS = {}
for old, new in RENAMES.items():
    REPLACEMENTS[old] = new
for old, new in MERGES.items():
    REPLACEMENTS[old] = new


def rewrite_java():
    changed = 0
    for path in JAVA.rglob("*.java"):
        text = path.read_text(encoding="utf-8", errors="replace")
        original = text
        for old, new in REPLACEMENTS.items():
            text = text.replace('"%s"' % old, '"%s"' % new)
        if text != original:
            path.write_text(text, encoding="utf-8")
            changed += 1
    print("fichiers Java mis à jour :", changed)


def rewrite_json():
    total = 0
    for path in sorted(TRANS.glob("*.json")):
        lines = path.read_text(encoding="utf-8").splitlines()
        out = []
        for line in lines:
            match = JSON_KEY_RE.match(line)
            if not match:
                out.append(line)
                continue
            key = match.group(2)
            if key in DELETE or key in MERGES:
                total += 1
                continue
            if key in RENAMES:
                out.append(line.replace('"%s":' % key, '"%s":' % RENAMES[key], 1))
                total += 1
                continue
            out.append(line)
        path.write_text("\n".join(out) + "\n", encoding="utf-8")
    print("entrées JSON renommées/supprimées :", total)


def rewrite_yaml():
    for code in CODES:
        path = LANG / ("messages_%s.yml" % code)
        out = []
        for line in path.read_text(encoding="utf-8").splitlines():
            match = YAML_KEY_RE.match(line)
            if not match:
                out.append(line)
                continue
            key = match.group(1)
            if key in DELETE or key in MERGES:
                continue
            if key in RENAMES:
                line = RENAMES[key] + ":" + line[len(key) + 1:]
            out.append(line)
        path.write_text("\n".join(out) + "\n", encoding="utf-8")


def main():
    rewrite_java()
    rewrite_json()
    rewrite_yaml()
    data = {}
    for path in TRANS.glob("*.json"):
        data.update(json.loads(path.read_text(encoding="utf-8")))
    keys = set(data)
    collisions = sorted(k for k in keys if any(o.startswith(k + ".") for o in keys))
    print("clés JSON :", len(keys))
    print("collisions restantes :", collisions if collisions else "aucune")
    return 1 if collisions else 0


if __name__ == "__main__":
    raise SystemExit(main())
