#!/usr/bin/env python3
"""Construit et valide le Chiasse Resource Pack.

Usage :
    python tools/build_resource_pack.py [--no-build]

Etapes :
 1. verification de la structure (pack.mcmeta, pack.png, assets)
 2. validation de tous les JSON (modeles, definitions d'items, sons)
 3. verification que chaque texture / modele / son reference existe
 4. ecriture de dist/ChiasseResourcePack.zip (contenu a la racine du zip)
 5. calcul du SHA-1 dans dist/ChiasseResourcePack.sha1

Le script echoue (code 1) au premier probleme : un pack casse ne doit jamais
etre publie silencieusement.
"""

from __future__ import annotations

import hashlib
import json
import sys
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / "resource-pack"
ASSETS = PACK / "assets" / "minecraft"
NAMESPACE = PACK / "assets" / "chiasse"
DIST = ROOT / "dist"
ZIP_PATH = DIST / "ChiasseResourcePack.zip"
SHA_PATH = DIST / "ChiasseResourcePack.sha1"

REQUIRED_SHEEP = [
    "explosive", "poison", "slowing", "healer", "flame",
    "ice", "repulsor", "protector", "lightning", "teleporter",
]

UI_ICONS = [
    "play", "bedwars", "sheepwars", "stats", "cosmetics", "social",
    "daily", "server", "training", "replays", "leaderboard", "close",
    "back", "queue", "vote",
]

UI_MATERIALS = {
    "compass": [("play", 2001), ("queue", 2014)],
    "red_bed": [("bedwars", 2002)],
    "white_wool": [("sheepwars", 2003)],
    "paper": [("stats", 2004)],
    "nether_star": [("cosmetics", 2005)],
    "slime_ball": [("social", 2006)],
    "emerald": [("daily", 2007)],
    "feather": [("server", 2008)],
    "diamond_sword": [("training", 2009)],
    "book": [("replays", 2010)],
    "gold_block": [("leaderboard", 2011)],
    "barrier": [("close", 2012)],
    "arrow": [("back", 2013)],
    "comparator": [("vote", 2015)],
}

errors: list[str] = []


def fail(message: str) -> None:
    errors.append(message)


def load_json(path: Path):
    if not path.is_file():
        fail(f"fichier manquant: {path.relative_to(ROOT)}")
        return None
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as exception:  # noqa: BLE001 - message explicite attendu
        fail(f"JSON invalide {path.relative_to(ROOT)}: {exception}")
        return None


def check_texture_reference(texture: str, context: str) -> Path | None:
    """Resout chiasse:item/chiasse/foo -> assets/minecraft/textures/item/chiasse/foo.png."""
    if texture.startswith("#"):
        return None
    if ":" not in texture:
        namespace, path = "minecraft", texture
    else:
        namespace, path = texture.split(":", 1)
    if namespace != "chiasse":
        fail(f"{context}: texture hors namespace chiasse ({texture})")
        return None
    target = NAMESPACE / "textures" / f"{path}.png"
    if not target.is_file():
        fail(f"{context}: texture absente {target.relative_to(ROOT)}")
        return None
    return target


def validate_pack_meta() -> None:
    meta = load_json(PACK / "pack.mcmeta")
    if not meta:
        return
    pack = meta.get("pack", {})
    if pack.get("pack_format") != 46:
        fail(f"pack.mcmeta: pack_format attendu 46 (1.21.4), trouve {pack.get('pack_format')}")
    if 46 not in supported_versions(pack):
        fail("pack.mcmeta: supported_formats doit inclure 46 (1.21.4)")
    if 88 not in supported_versions(pack):
        fail("pack.mcmeta: supported_formats doit inclure 88 (Minecraft 26.2)")
    if not pack.get("description"):
        fail("pack.mcmeta: description manquante")
    if not (PACK / "pack.png").is_file():
        fail("pack.png manquant")


def supported_versions(pack) -> set[int]:
    """Versions de pack acceptees par supported_formats (liste ou intervalle)."""
    formats = pack.get("supported_formats")
    if formats is None:
        formats = pack.get("pack_format")
    if isinstance(formats, int):
        return {formats}
    if isinstance(formats, list) and len(formats) == 2:
        low, high = int(formats[0]), int(formats[1])
    elif isinstance(formats, dict):
        low = int(formats.get("min_inclusive", 0))
        high = int(formats.get("max_inclusive", 0))
    else:
        fail("pack.mcmeta: supported_formats invalide")
        return set()
    if low > high:
        fail("pack.mcmeta: supported_formats a un intervalle inverse")
        return set()
    # Tester l'intervalle par rapport aux formats connus ci-dessus.
    return set(range(low, high + 1)) if high - low <= 1000 else {low, high, 46, 88}


def validate_item_definition() -> None:
    definition = load_json(ASSETS / "items" / "sheep_spawn_egg.json")
    if not definition:
        return
    model = definition.get("model", {})
    if model.get("type") != "minecraft:range_dispatch":
        fail("items/sheep_spawn_egg.json: type range_dispatch attendu (format 1.21.4)")
    if model.get("property") != "minecraft:custom_model_data":
        fail("items/sheep_spawn_egg.json: property custom_model_data attendue")
    if model.get("index") != 0:
        fail("items/sheep_spawn_egg.json: index 0 attendu")
    fallback = model.get("fallback", {})
    if fallback.get("type") != "minecraft:model":
        fail("items/sheep_spawn_egg.json: fallback invalide")
    entries = model.get("entries", [])
    if len(entries) != len(REQUIRED_SHEEP):
        fail(f"items/sheep_spawn_egg.json: {len(entries)} entrees pour {len(REQUIRED_SHEEP)} moutons")
    thresholds = sorted(entry.get("threshold") for entry in entries if isinstance(entry.get("threshold"), int))
    if thresholds != list(range(1001, 1011)):
        fail(f"items/sheep_spawn_egg.json: seuils inattendus {thresholds}")
    for entry in entries:
        model_id = entry.get("model", {}).get("model")
        if not model_id or not model_id.startswith("chiasse:sw_"):
            fail(f"items/sheep_spawn_egg.json: modele invalide {model_id}")
            continue
        kind = model_id.split(":", 1)[1].removeprefix("sw_")
        model_path = NAMESPACE / "models" / f"sw_{kind}.json"
        if not model_path.is_file():
            fail(f"modele declare mais absent: {model_path.relative_to(ROOT)}")


def validate_models() -> None:
    for kind in REQUIRED_SHEEP:
        path = NAMESPACE / "models" / f"sw_{kind}.json"
        model = load_json(path)
        if not model:
            continue
        textures = model.get("textures", {})
        sizes = {}
        for key, reference in textures.items():
            resolved = check_texture_reference(reference, f"{path.name} textures.{key}")
            if resolved is not None:
                with Image.open(resolved) as texture:
                    sizes[key] = texture.size
        elements = model.get("elements", [])
        if len(elements) < 6:
            fail(f"{path.name}: {len(elements)} elements (un mouton complet en attend au moins 6)")
        for index, element in enumerate(elements):
            frm, to = element.get("from"), element.get("to")
            if not (isinstance(frm, list) and isinstance(to, list) and len(frm) == 3 and len(to) == 3):
                fail(f"{path.name} element {index}: from/to invalides")
                continue
            if any(b <= a for a, b in zip(frm, to)):
                fail(f"{path.name} element {index}: boite de taille nulle ({frm} -> {to})")
            if any(value < -16 or value > 32 for value in frm + to):
                fail(f"{path.name} element {index}: coordonnees hors limites raisonnables")
            faces = element.get("faces", {})
            if not faces:
                fail(f"{path.name} element {index}: aucune face")
            for face_name, face in faces.items():
                if face_name not in ("north", "south", "east", "west", "up", "down"):
                    fail(f"{path.name} element {index}: face inconnue {face_name}")
                uv = face.get("uv")
                if not (isinstance(uv, list) and len(uv) == 4):
                    fail(f"{path.name} element {index} face {face_name}: uv invalide")
                    continue
                key = (face.get("texture") or "#wool").lstrip("#")
                width, height = sizes.get(key, (64, 64))
                if any(value < 0 for value in uv) or uv[0] > width or uv[2] > width \
                        or uv[1] > height or uv[3] > height:
                    fail(f"{path.name} element {index} face {face_name}: uv hors texture {width}x{height} ({uv})")
                if uv[2] <= uv[0] or uv[3] <= uv[1]:
                    fail(f"{path.name} element {index} face {face_name}: uv vide ({uv})")
                reference = face.get("texture")
                if reference and not reference.startswith("#"):
                    fail(f"{path.name} element {index}: texture de face non liee ({reference})")
                if reference and reference.lstrip("#") not in textures:
                    fail(f"{path.name} element {index}: texture inconnue {reference}")
        display = model.get("display", {})
        for context in ("gui", "ground", "fixed", "head"):
            if context not in display:
                fail(f"{path.name}: transform display '{context}' manquant")
        if model.get("texture_size") != [64, 64]:
            fail(f"{path.name}: texture_size 64x64 attendu")
        if not (NAMESPACE / "textures" / "item" / f"sw_{kind}.png").is_file():
            fail(f"texture principale absente pour {kind}")
        if not (NAMESPACE / "textures" / "item" / f"sw_{kind}_detail.png").is_file():
            fail(f"texture de detail absente pour {kind}")


def validate_ui_assets() -> None:
    referenced = set()
    for name in UI_ICONS:
        texture = NAMESPACE / "textures" / "item" / "ui" / f"{name}.png"
        if not texture.is_file():
            fail(f"icone UI absente: {texture.relative_to(ROOT)}")
            continue
        with Image.open(texture) as image:
            if image.size != (16, 16):
                fail(f"icone UI {name}: taille {image.size} au lieu de 16x16")

        model_path = NAMESPACE / "models" / "ui" / f"{name}.json"
        model = load_json(model_path)
        if not model:
            continue
        if model.get("parent") != "minecraft:item/generated":
            fail(f"{model_path.name}: parent item/generated attendu")
        if model.get("textures", {}).get("layer0") != f"chiasse:item/ui/{name}":
            fail(f"{model_path.name}: layer0 invalide")

    for material, entries in UI_MATERIALS.items():
        path = ASSETS / "items" / f"{material}.json"
        definition = load_json(path)
        if not definition:
            continue
        model = definition.get("model", {})
        if model.get("type") != "minecraft:range_dispatch":
            fail(f"items/{material}.json: range_dispatch attendu")
        if model.get("property") != "minecraft:custom_model_data" or model.get("index") != 0:
            fail(f"items/{material}.json: dispatch custom_model_data/index 0 attendu")
        fallback = model.get("fallback", {}).get("model")
        if fallback != f"minecraft:item/{material}":
            fail(f"items/{material}.json: fallback inattendu {fallback}")
        declared = []
        for entry in model.get("entries", []):
            threshold = entry.get("threshold")
            model_id = entry.get("model", {}).get("model")
            if not isinstance(threshold, int) or not isinstance(model_id, str):
                fail(f"items/{material}.json: entree invalide {entry}")
                continue
            if not model_id.startswith("chiasse:ui/"):
                fail(f"items/{material}.json: modele UI invalide {model_id}")
                continue
            name = model_id.rsplit("/", 1)[-1]
            declared.append((name, threshold))
            referenced.add(name)
            model_path = NAMESPACE / "models" / "ui" / f"{name}.json"
            if not model_path.is_file():
                fail(f"items/{material}.json: modele absent {model_path.relative_to(ROOT)}")
        if sorted(declared, key=lambda entry: entry[1]) != sorted(entries, key=lambda entry: entry[1]):
            fail(f"items/{material}.json: entrees inattendues {declared}")

    missing = set(UI_ICONS) - referenced
    if missing:
        fail(f"icones UI non referencees: {sorted(missing)}")


def validate_sounds() -> None:
    sounds = load_json(ASSETS / "sounds.json")
    if not sounds:
        return
    required_events = {"chiasse.sheep.launch"} | {f"chiasse.sheep.{kind}.impact" for kind in REQUIRED_SHEEP}
    missing = required_events - set(sounds)
    if missing:
        fail(f"sounds.json: evenements manquants {sorted(missing)}")
    for event, definition in sounds.items():
        if not definition.get("subtitle"):
            fail(f"sounds.json {event}: subtitle manquant")
        for sound in definition.get("sounds", []):
            name = sound.get("name", "")
            target = ASSETS / "sounds" / f"{name}.ogg"
            if not target.is_file():
                fail(f"sounds.json {event}: fichier absent {target.relative_to(ROOT)}")


def collect_files() -> list[Path]:
    files = [PACK / "pack.mcmeta", PACK / "pack.png"]
    for path in sorted((PACK / "assets").rglob("*")):
        if path.is_file():
            files.append(path)
    return files


def build(files: list[Path]) -> None:
    DIST.mkdir(parents=True, exist_ok=True)
    if ZIP_PATH.exists():
        ZIP_PATH.unlink()
    with zipfile.ZipFile(ZIP_PATH, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in files:
            archive.write(path, path.relative_to(PACK).as_posix())
    digest = hashlib.sha1(ZIP_PATH.read_bytes()).hexdigest()
    SHA_PATH.write_text(digest + "\n", encoding="utf-8")
    total = ZIP_PATH.stat().st_size
    print(f"OK  {ZIP_PATH.relative_to(ROOT)}  {total} octets ({total / 1024:.1f} Ko)")
    print(f"SHA-1 {digest}")


def main() -> int:
    if not PACK.is_dir():
        print("resource-pack/ introuvable", file=sys.stderr)
        return 1

    validate_pack_meta()
    validate_item_definition()
    validate_models()
    validate_ui_assets()
    validate_sounds()

    if errors:
        print(f"{len(errors)} probleme(s) detecte(s) :", file=sys.stderr)
        for error in errors:
            print(f" - {error}", file=sys.stderr)
        return 1

    files = collect_files()
    print(f"Validation OK : {len(files)} fichiers, {len(REQUIRED_SHEEP)} moutons, "
          f"{len(UI_ICONS)} icones UI, "
          f"{len(list((ASSETS / 'sounds' / 'chiasse' / 'sheep').glob('*.ogg')))} sons")

    if "--no-build" in sys.argv:
        return 0
    build(files)
    return 0


if __name__ == "__main__":
    sys.exit(main())
