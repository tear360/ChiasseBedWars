#!/usr/bin/env python3
"""Génère les icônes d'interface du Chiasse Resource Pack.

Usage :
    python tools/generate_ui_assets.py

Les PNG sont des textures 16x16 dessinées en pixel art, les modèles sont des
modèles d'item générés et les définitions associent un custom_model_data à
chaque matériau utilisé dans les menus.
"""

from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / "resource-pack"
TEXTURES = PACK / "assets" / "chiasse" / "textures" / "item" / "ui"
MODELS = PACK / "assets" / "chiasse" / "models" / "ui"
ITEM_DEFS = PACK / "assets" / "minecraft" / "items"

# (custom_model_data, matériau de base, icône)
UI_ITEMS = {
    "play": (2001, "compass", "play"),
    "bedwars": (2002, "red_bed", "bedwars"),
    "sheepwars": (2003, "white_wool", "sheepwars"),
    "stats": (2004, "paper", "stats"),
    "cosmetics": (2005, "nether_star", "cosmetics"),
    "social": (2006, "slime_ball", "social"),
    "daily": (2007, "emerald", "daily"),
    "server": (2008, "feather", "server"),
    "training": (2009, "diamond_sword", "training"),
    "replays": (2010, "book", "replays"),
    "leaderboard": (2011, "gold_block", "leaderboard"),
    "close": (2012, "barrier", "close"),
    "back": (2013, "arrow", "back"),
    "queue": (2014, "compass", "queue"),
    "vote": (2015, "comparator", "vote"),
}

# Un matériau peut porter plusieurs icônes.
MATERIAL_ENTRIES = {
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

INK = (20, 23, 34, 255)
HILITE = (255, 255, 255, 54)
SHADOW = (0, 0, 0, 72)
CREAM = (255, 242, 207, 255)
GOLD = (255, 196, 66, 255)
GOLD_DARK = (190, 128, 27, 255)


def tile(background: tuple[int, int, int, int], border: tuple[int, int, int, int]) -> Image.Image:
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((0, 0, 15, 15), radius=3, fill=background, outline=border)
    draw.line((3, 1, 12, 1), fill=HILITE)
    draw.line((2, 14, 13, 14), fill=SHADOW)
    return image


def save_icon(name: str, image: Image.Image) -> None:
    TEXTURES.mkdir(parents=True, exist_ok=True)
    image.save(TEXTURES / f"{name}.png")


def draw_play() -> Image.Image:
    im = tile((20, 126, 122, 255), (9, 66, 72, 255))
    d = ImageDraw.Draw(im)
    d.polygon([(6, 4), (6, 11), (12, 8)], fill=GOLD, outline=GOLD_DARK)
    d.line((6, 4, 6, 11), fill=CREAM)
    return im


def draw_bedwars() -> Image.Image:
    im = tile((42, 53, 107, 255), (22, 27, 67, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((3, 4, 12, 10), fill=(191, 52, 69, 255), outline=(104, 25, 42, 255))
    d.rectangle((3, 3, 5, 10), fill=(230, 74, 91, 255), outline=(104, 25, 42, 255))
    d.rectangle((5, 5, 8, 7), fill=CREAM)
    d.line((5, 8, 10, 8), fill=(255, 214, 213, 255))
    d.line((3, 11, 12, 11), fill=(104, 25, 42, 255))
    return im


def draw_sheepwars() -> Image.Image:
    im = tile((31, 146, 187, 255), (15, 75, 112, 255))
    d = ImageDraw.Draw(im)
    d.ellipse((4, 3, 13, 13), fill=(245, 249, 245, 255), outline=(94, 109, 117, 255))
    d.ellipse((1, 6, 4, 10), fill=(229, 235, 229, 255), outline=(94, 109, 117, 255))
    d.ellipse((12, 6, 15, 10), fill=(229, 235, 229, 255), outline=(94, 109, 117, 255))
    d.rectangle((6, 7, 7, 9), fill=INK)
    d.rectangle((10, 7, 11, 9), fill=INK)
    d.rectangle((8, 10, 9, 11), fill=(107, 186, 175, 255))
    return im


def draw_stats() -> Image.Image:
    im = tile((103, 70, 155, 255), (56, 32, 92, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((3, 10, 5, 13), fill=(102, 220, 180, 255))
    d.rectangle((7, 6, 9, 13), fill=GOLD)
    d.rectangle((11, 3, 13, 13), fill=(255, 126, 116, 255))
    d.line((2, 13, 13, 13), fill=CREAM)
    return im


def draw_cosmetics() -> Image.Image:
    im = tile((151, 60, 126, 255), (92, 30, 78, 255))
    d = ImageDraw.Draw(im)
    d.polygon([(8, 2), (10, 6), (14, 8), (10, 10), (8, 14), (6, 10), (2, 8), (6, 6)], fill=GOLD, outline=GOLD_DARK)
    d.rectangle((8, 7, 8, 9), fill=CREAM)
    d.rectangle((7, 8, 9, 8), fill=CREAM)
    d.rectangle((3, 3, 4, 4), fill=(255, 255, 255, 210))
    d.rectangle((12, 12, 13, 13), fill=(255, 255, 255, 160))
    return im


def draw_social() -> Image.Image:
    im = tile((42, 125, 77, 255), (21, 72, 46, 255))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((2, 3, 10, 9), radius=2, fill=CREAM)
    d.polygon([(4, 8), (4, 12), (7, 9)], fill=CREAM)
    d.rounded_rectangle((7, 7, 14, 12), radius=2, fill=(142, 224, 177, 255))
    d.polygon([(11, 11), (12, 14), (14, 12)], fill=(142, 224, 177, 255))
    d.rectangle((4, 5, 5, 5), fill=(42, 125, 77, 255))
    d.rectangle((7, 5, 8, 5), fill=(42, 125, 77, 255))
    return im


def draw_daily() -> Image.Image:
    im = tile((181, 105, 38, 255), (110, 58, 18, 255))
    d = ImageDraw.Draw(im)
    d.polygon([(8, 2), (13, 6), (11, 12), (8, 14), (5, 12), (3, 6)], fill=(57, 201, 126, 255), outline=(20, 111, 68, 255))
    d.line((5, 6, 8, 12), fill=(168, 245, 198, 255))
    d.line((8, 4, 8, 12), fill=(26, 137, 84, 255))
    d.rectangle((10, 3, 11, 4), fill=CREAM)
    return im


def draw_server() -> Image.Image:
    im = tile((45, 81, 130, 255), (23, 44, 81, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((3, 7, 12, 13), fill=(177, 206, 231, 255), outline=(66, 97, 126, 255))
    d.rectangle((3, 4, 6, 11), fill=CREAM, outline=(66, 97, 126, 255))
    d.rectangle((9, 4, 12, 11), fill=CREAM, outline=(66, 97, 126, 255))
    d.rectangle((3, 3, 4, 4), fill=CREAM)
    d.rectangle((5, 3, 6, 4), fill=CREAM)
    d.rectangle((9, 3, 10, 4), fill=CREAM)
    d.rectangle((11, 3, 12, 4), fill=CREAM)
    d.rectangle((7, 9, 8, 12), fill=(54, 64, 87, 255))
    d.rectangle((3, 12, 12, 13), fill=(54, 64, 87, 255))
    return im


def draw_training() -> Image.Image:
    im = tile((128, 47, 62, 255), (74, 24, 39, 255))
    d = ImageDraw.Draw(im)
    d.line((4, 11, 11, 4), fill=CREAM, width=2)
    d.line((5, 4, 12, 11), fill=(205, 221, 235, 255), width=2)
    d.line((3, 9, 7, 13), fill=GOLD_DARK, width=2)
    d.line((9, 13, 13, 9), fill=GOLD_DARK, width=2)
    d.rectangle((10, 3, 11, 4), fill=GOLD)
    d.rectangle((3, 10, 4, 11), fill=(205, 221, 235, 255))
    return im


def draw_replays() -> Image.Image:
    im = tile((55, 69, 130, 255), (27, 35, 79, 255))
    d = ImageDraw.Draw(im)
    d.ellipse((2, 2, 13, 13), fill=(117, 203, 230, 255), outline=(30, 77, 109, 255))
    d.ellipse((4, 4, 11, 11), fill=(235, 250, 255, 255))
    d.polygon([(7, 5), (7, 10), (10, 7.5)], fill=GOLD_DARK)
    d.rectangle((7, 2, 8, 3), fill=CREAM)
    return im


def draw_leaderboard() -> Image.Image:
    im = tile((120, 89, 36, 255), (73, 51, 17, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((4, 3, 11, 8), fill=GOLD, outline=GOLD_DARK)
    d.arc((1, 3, 5, 8), 90, 270, fill=CREAM, width=1)
    d.arc((10, 3, 14, 8), 270, 90, fill=CREAM, width=1)
    d.rectangle((7, 8, 8, 11), fill=GOLD_DARK)
    d.rectangle((4, 11, 11, 13), fill=(65, 48, 26, 255))
    d.rectangle((5, 4, 6, 5), fill=(255, 233, 152, 255))
    return im


def draw_close() -> Image.Image:
    im = tile((153, 47, 54, 255), (86, 22, 28, 255))
    d = ImageDraw.Draw(im)
    d.line((4, 4, 11, 11), fill=CREAM, width=2)
    d.line((11, 4, 4, 11), fill=CREAM, width=2)
    return im


def draw_back() -> Image.Image:
    im = tile((52, 65, 82, 255), (27, 35, 47, 255))
    d = ImageDraw.Draw(im)
    d.polygon([(4, 8), (9, 4), (9, 6), (12, 6), (12, 10), (9, 10), (9, 12)], fill=(126, 203, 255, 255), outline=(37, 91, 133, 255))
    d.line((4, 8, 8, 8), fill=CREAM)
    return im


def draw_queue() -> Image.Image:
    im = tile((35, 102, 151, 255), (16, 54, 88, 255))
    d = ImageDraw.Draw(im)
    d.ellipse((2, 2, 13, 13), fill=(223, 239, 246, 255), outline=(46, 73, 95, 255))
    d.polygon([(8, 2), (10, 8), (8, 7)], fill=(225, 66, 66, 255))
    d.polygon([(8, 13), (6, 8), (8, 9)], fill=(69, 92, 121, 255))
    d.rectangle((7, 7, 8, 8), fill=GOLD)
    return im


def draw_vote() -> Image.Image:
    im = tile((93, 94, 45, 255), (55, 53, 22, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((3, 2, 12, 13), fill=CREAM, outline=(84, 77, 51, 255))
    d.rectangle((5, 5, 7, 7), fill=(126, 203, 255, 255))
    d.rectangle((5, 8, 7, 9), fill=(126, 203, 255, 255))
    d.line((9, 9, 10, 11), fill=(41, 152, 95, 255), width=2)
    d.line((10, 11, 13, 6), fill=(41, 152, 95, 255), width=2)
    return im


DRAWERS = {
    "play": draw_play,
    "bedwars": draw_bedwars,
    "sheepwars": draw_sheepwars,
    "stats": draw_stats,
    "cosmetics": draw_cosmetics,
    "social": draw_social,
    "daily": draw_daily,
    "server": draw_server,
    "training": draw_training,
    "replays": draw_replays,
    "leaderboard": draw_leaderboard,
    "close": draw_close,
    "back": draw_back,
    "queue": draw_queue,
    "vote": draw_vote,
}


def write_model(name: str) -> None:
    MODELS.mkdir(parents=True, exist_ok=True)
    model = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"chiasse:item/ui/{name}"},
    }
    (MODELS / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


def write_item_def(material: str, entries: list[tuple[str, int]]) -> None:
    ITEM_DEFS.mkdir(parents=True, exist_ok=True)
    definition = {
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "index": 0,
            "fallback": {
                "type": "minecraft:model",
                "model": f"minecraft:item/{material}",
            },
            "entries": [
                {
                    "threshold": threshold,
                    "model": {
                        "type": "minecraft:model",
                        "model": f"chiasse:ui/{name}",
                    },
                }
                for name, threshold in sorted(entries, key=lambda entry: entry[1])
            ],
        }
    }
    (ITEM_DEFS / f"{material}.json").write_text(json.dumps(definition, indent=2) + "\n", encoding="utf-8")


def update_pack_meta() -> None:
    path = PACK / "pack.mcmeta"
    meta = json.loads(path.read_text(encoding="utf-8"))
    meta["pack"]["description"] = "Chiasse Resource Pack - moutons 3D, icones et interfaces"
    path.write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")


def main() -> int:
    for name, drawer in DRAWERS.items():
        image = drawer()
        if image.size != (16, 16):
            raise SystemExit(f"texture {name}: taille {image.size} au lieu de 16x16")
        save_icon(name, image)
        write_model(name)

    for material, entries in MATERIAL_ENTRIES.items():
        write_item_def(material, entries)

    update_pack_meta()
    print(f"OK  {len(DRAWERS)} icones UI, {len(MATERIAL_ENTRIES)} definitions d'items")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
