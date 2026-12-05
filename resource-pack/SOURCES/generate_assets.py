#!/usr/bin/env python3
"""Genere les modeles 3D, les textures et le pack.mcmeta du Chiasse Resource Pack.

Format cible : Minecraft Java 1.21.4 (pack_format 46).

En 1.21.4 les anciens "overrides" de assets/minecraft/models/item/*.json ont
disparu : le modele d'un item est choisi par une definition dans
assets/minecraft/items/<item>.json, via un noeud range_dispatch sur
minecraft:custom_model_data (index 0).

Chaque mouton est rendu par une entite ItemDisplay cote plugin ; le modele
ci-dessous est donc un vrai modele d'item 3D en cuboides (elements).
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "assets" / "minecraft"       # definitions d'items, sons
NAMESPACE = ROOT / "assets" / "chiasse"      # modeles et textures du pack
SOURCES = ROOT / "SOURCES"

# ---------------------------------------------------------------------------
# Palette / identite visuelle de chaque mouton
# ---------------------------------------------------------------------------

SHEEP = [
    # id, custom_model_data, nom, palette
    ("explosive", 1001, "Mouton explosif", {
        "wool": (43, 43, 43), "wool_dark": (24, 24, 26), "wool_light": (74, 74, 78),
        "accent": (255, 138, 32), "accent_dark": (170, 62, 12), "eye": (255, 196, 64),
        "detail": (198, 60, 30), "metal": (92, 92, 98),
    }),
    ("poison", 1002, "Mouton empoisonne", {
        "wool": (76, 122, 42), "wool_dark": (43, 74, 24), "wool_light": (125, 220, 58),
        "accent": (168, 255, 92), "accent_dark": (79, 140, 30), "eye": (214, 255, 120),
        "detail": (58, 38, 92), "metal": (120, 160, 90),
    }),
    ("slowing", 1003, "Mouton ralentissant", {
        "wool": (111, 168, 220), "wool_dark": (58, 104, 148), "wool_light": (176, 216, 250),
        "accent": (159, 211, 255), "accent_dark": (74, 132, 180), "eye": (222, 246, 255),
        "detail": (235, 250, 255), "metal": (140, 190, 230),
    }),
    ("healer", 1004, "Mouton soigneur", {
        "wool": (244, 244, 244), "wool_dark": (198, 198, 202), "wool_light": (255, 255, 255),
        "accent": (255, 217, 102), "accent_dark": (214, 160, 40), "eye": (120, 220, 180),
        "detail": (255, 92, 138), "metal": (255, 228, 150),
    }),
    ("flame", 1005, "Mouton enflamme", {
        "wool": (179, 58, 26), "wool_dark": (94, 26, 12), "wool_light": (255, 140, 26),
        "accent": (255, 210, 63), "accent_dark": (198, 74, 10), "eye": (255, 244, 160),
        "detail": (255, 96, 20), "metal": (120, 60, 30),
    }),
    ("ice", 1006, "Mouton de glace", {
        "wool": (191, 233, 255), "wool_dark": (118, 178, 214), "wool_light": (234, 249, 255),
        "accent": (127, 227, 255), "accent_dark": (64, 150, 196), "eye": (86, 200, 240),
        "detail": (255, 255, 255), "metal": (150, 210, 240),
    }),
    ("repulsor", 1007, "Mouton repulseur", {
        "wool": (106, 58, 179), "wool_dark": (62, 30, 110), "wool_light": (168, 118, 240),
        "accent": (201, 162, 255), "accent_dark": (120, 74, 200), "eye": (235, 214, 255),
        "detail": (224, 200, 255), "metal": (150, 110, 210),
    }),
    ("protector", 1008, "Mouton protecteur", {
        "wool": (240, 224, 176), "wool_dark": (192, 170, 118), "wool_light": (255, 245, 214),
        "accent": (212, 175, 55), "accent_dark": (150, 118, 30), "eye": (90, 160, 220),
        "detail": (236, 240, 244), "metal": (212, 175, 55),
    }),
    ("lightning", 1009, "Mouton foudre", {
        "wool": (245, 212, 66), "wool_dark": (178, 140, 20), "wool_light": (255, 242, 122),
        "accent": (255, 255, 168), "accent_dark": (210, 160, 20), "eye": (255, 255, 255),
        "detail": (255, 250, 200), "metal": (180, 150, 40),
    }),
    ("teleporter", 1010, "Mouton teleporteur", {
        "wool": (75, 31, 107), "wool_dark": (42, 16, 64), "wool_light": (126, 62, 168),
        "accent": (138, 255, 193), "accent_dark": (58, 168, 132), "eye": (176, 124, 255),
        "detail": (200, 150, 255), "metal": (90, 60, 120),
    }),
]

# Regions de l'atlas principal (64x64).
# Chaque zone doit contenir le depliage complet du cuboid :
#   largeur = 2 * (largeur + profondeur), hauteur = profondeur + hauteur.
# Corps (10 x 6 x 9) -> 38 x 15, tete (4,3 x 6 x 6,4) -> 21 x 13, etc.
REGIONS = {
    "body": (0, 0, 38, 15),
    "head": (0, 16, 22, 13),
    "face": (24, 16, 8, 8),
    "legs": (0, 32, 10, 8),
    "ears": (0, 40, 10, 4),
    "tail": (0, 48, 8, 4),
    "muzzle": (24, 16, 8, 8),
}

DETAIL_SIZE = 32
DETAIL_CELLS = {
    "primary": (0, 0),
    "secondary": (16, 0),
    "tertiary": (0, 16),
    "quaternary": (16, 16),
}


# ---------------------------------------------------------------------------
# Utilitaires couleur
# ---------------------------------------------------------------------------

def clamp(value: int) -> int:
    return max(0, min(255, value))


def shade(color, factor: float):
    return tuple(clamp(int(channel * factor)) for channel in color)


def mix(first, second, ratio: float):
    return tuple(clamp(int(a + (b - a) * ratio)) for a, b in zip(first, second))


def jitter(rng: random.Random, color, amount: int = 12):
    return tuple(clamp(channel + rng.randint(-amount, amount)) for channel in color)


# ---------------------------------------------------------------------------
# Textures
# ---------------------------------------------------------------------------

def fill_rect(draw: ImageDraw.ImageDraw, box, color):
    draw.rectangle(box, fill=color + (255,) if len(color) == 3 else color)


def wool_pattern(img: Image.Image, box, palette, rng: random.Random, stitches=True):
    """Remplit une zone avec une laine texturee (bruit + meches + coutures)."""
    x, y, w, h = box
    draw = ImageDraw.Draw(img)
    fill_rect(draw, (x, y, x + w - 1, y + h - 1), palette["wool"])
    for _ in range(max(28, (w * h) // 4)):
        px = rng.randint(x, x + w - 1)
        py = rng.randint(y, y + h - 1)
        draw.point((px, py), fill=jitter(rng, palette["wool_light"], 16) + (255,))
    # meches verticales legeres
    for _ in range(max(6, w // 4)):
        px = rng.randint(x, x + w - 1)
        py = rng.randint(y, y + h - 6)
        length = rng.randint(2, 5)
        draw.line((px, py, px, py + length), fill=jitter(rng, palette["wool_dark"], 8) + (255,))
    if stitches:
        # couture en haut et en bas, comme un rembourrage
        for px in range(x, x + w, 4):
            draw.point((px, y), fill=palette["wool_dark"] + (255,))
            draw.point((px, y + h - 1), fill=palette["wool_dark"] + (255,))


def draw_face(img: Image.Image, palette, kind: str, rng: random.Random):
    """Dessine le visage dans la region face (8x8)."""
    x, y, w, h = REGIONS["face"]
    draw = ImageDraw.Draw(img)
    fill_rect(draw, (x, y, x + w - 1, y + h - 1), palette["wool_light"])
    eye = palette["eye"]
    dark = palette["wool_dark"]
    # tete de mouton : chanfreins sombres
    draw.rectangle((x, y, x + w - 1, y + 1), fill=palette["wool"] + (255,))

    if kind == "explosive":
        # lunettes de soudeur
        draw.rectangle((x + 1, y + 2, x + 6, y + 4), fill=(28, 32, 40, 255))
        draw.point((x + 2, y + 3), fill=(120, 220, 255, 255))
        draw.point((x + 5, y + 3), fill=(120, 220, 255, 255))
        draw.line((x + 1, y + 4, x + 6, y + 4), fill=palette["metal"] + (255,))
        draw.line((x + 2, y + 6, x + 5, y + 6), fill=(20, 20, 20, 255))
        draw.point((x + 3, y + 6), fill=palette["accent"] + (255,))
    elif kind == "poison":
        draw.point((x + 2, y + 3), fill=eye + (255,))
        draw.point((x + 5, y + 3), fill=eye + (255,))
        draw.line((x + 2, y + 6, x + 5, y + 6), fill=(30, 60, 20, 255))
        # bave toxique
        draw.point((x + 3, y + 7), fill=palette["accent"] + (255,))
        draw.point((x + 4, y + 7), fill=palette["accent"] + (255,))
    elif kind == "slowing":
        draw.rectangle((x + 2, y + 2, x + 3, y + 4), fill=eye + (255,))
        draw.rectangle((x + 5, y + 2, x + 6, y + 4), fill=eye + (255,))
        draw.line((x + 3, y + 6, x + 4, y + 6), fill=(40, 70, 100, 255))
        # goutte qui coule
        draw.point((x + 6, y + 7), fill=palette["accent"] + (255,))
    elif kind == "healer":
        draw.point((x + 2, y + 3), fill=(70, 140, 110, 255))
        draw.point((x + 5, y + 3), fill=(70, 140, 110, 255))
        draw.line((x + 2, y + 6, x + 5, y + 6), fill=(120, 90, 90, 255))
        draw.rectangle((x + 1, y + 1, x + 6, y + 1), fill=palette["accent"] + (255,))
    elif kind == "flame":
        draw.rectangle((x + 2, y + 2, x + 3, y + 4), fill=eye + (255,))
        draw.rectangle((x + 5, y + 2, x + 6, y + 4), fill=eye + (255,))
        draw.line((x + 3, y + 6, x + 5, y + 5), fill=(255, 230, 150, 255))
        draw.point((x + 1, y + 5), fill=palette["accent"] + (255,))
        draw.point((x + 7, y + 5), fill=palette["accent"] + (255,))
    elif kind == "ice":
        draw.rectangle((x + 2, y + 2, x + 3, y + 5), fill=eye + (255,))
        draw.rectangle((x + 5, y + 2, x + 6, y + 5), fill=eye + (255,))
        draw.line((x + 2, y + 6, x + 6, y + 6), fill=(210, 245, 255, 255))
        draw.point((x + 1, y + 1), fill=(255, 255, 255, 255))
    elif kind == "repulsor":
        draw.ellipse((x + 1, y + 2, x + 3, y + 4), fill=eye + (255,))
        draw.ellipse((x + 4, y + 2, x + 6, y + 4), fill=eye + (255,))
        draw.arc((x + 1, y + 5, x + 6, y + 7), 200, 340, fill=palette["accent"] + (255,))
    elif kind == "protector":
        draw.rectangle((x + 1, y + 2, x + 6, y + 4), fill=palette["accent"] + (255,))
        draw.point((x + 2, y + 3), fill=(60, 100, 150, 255))
        draw.point((x + 5, y + 3), fill=(60, 100, 150, 255))
        draw.line((x + 2, y + 6, x + 5, y + 6), fill=(140, 120, 70, 255))
    elif kind == "lightning":
        draw.line((x + 1, y + 3, x + 4, y + 2), fill=(255, 255, 255, 255))
        draw.line((x + 7, y + 3, x + 4, y + 2), fill=(255, 255, 255, 255))
        draw.point((x + 4, y + 3), fill=(255, 255, 200, 255))
        draw.line((x + 2, y + 6, x + 5, y + 6), fill=(120, 90, 10, 255))
        draw.point((x + 3, y + 7), fill=palette["accent"] + (255,))
    elif kind == "teleporter":
        draw.rectangle((x + 2, y + 2, x + 3, y + 4), fill=(160, 255, 200, 255))
        draw.rectangle((x + 5, y + 2, x + 6, y + 4), fill=(160, 255, 200, 255))
        draw.line((x + 3, y + 6, x + 5, y + 6), fill=(140, 90, 200, 255))
        draw.point((x + 1, y + 5), fill=palette["detail"] + (255,))
        draw.point((x + 7, y + 6), fill=palette["accent"] + (255,))
    else:
        draw.point((x + 2, y + 3), fill=eye + (255,))
        draw.point((x + 5, y + 3), fill=eye + (255,))
        draw.line((x + 2, y + 6, x + 5, y + 6), fill=dark + (255,))

    # oreilles / contours
    draw.point((x, y), fill=palette["wool_dark"] + (255,))
    draw.point((x + w - 1, y + h - 1), fill=palette["wool_dark"] + (255,))


def draw_wool_details(img: Image.Image, palette, kind: str, rng: random.Random):
    """Details specifiques poses sur la region corps."""
    x, y, w, h = REGIONS["body"]
    draw = ImageDraw.Draw(img)
    if kind == "flame":
        for _ in range(14):
            px = rng.randint(x, x + w - 2)
            py = rng.randint(y, y + h - 2)
            draw.point((px, py), fill=palette["accent"] + (255,))
            if rng.random() < 0.5:
                draw.point((px + 1, py), fill=palette["detail"] + (255,))
    elif kind == "ice":
        for _ in range(10):
            px = rng.randint(x, x + w - 3)
            py = rng.randint(y, y + h - 3)
            draw.line((px, py, px + 2, py + 2), fill=palette["detail"] + (255,))
    elif kind == "poison":
        for _ in range(12):
            px = rng.randint(x, x + w - 2)
            py = rng.randint(y, y + h - 2)
            draw.point((px, py), fill=palette["detail"] + (255,))
    elif kind == "lightning":
        for _ in range(6):
            px = rng.randint(x, x + w - 4)
            py = rng.randint(y, y + h - 3)
            draw.line((px, py, px + 1, py + 1, px, py + 2, px + 2, py + 3),
                      fill=palette["accent"] + (255,))
    elif kind == "protector":
        draw.rectangle((x + 2, y + 2, x + w - 3, y + 3), fill=palette["metal"] + (255,))
        draw.rectangle((x + 2, y + h - 4, x + w - 3, y + h - 3), fill=palette["metal"] + (255,))
    elif kind == "repulsor":
        draw.arc((x + 2, y + 2, x + w - 3, y + h - 3), 20, 160, fill=palette["accent"] + (255,))
        draw.arc((x + 4, y + 4, x + w - 5, y + h - 5), 200, 340, fill=palette["detail"] + (255,))
    elif kind == "explosive":
        draw.line((x + 3, y + 3, x + w - 4, y + h - 4), fill=palette["detail"] + (255,))
        draw.line((x + 3, y + h - 4, x + w - 4, y + 3), fill=palette["detail"] + (255,))
    elif kind == "healer":
        draw.rectangle((x + w // 2 - 1, y + 3, x + w // 2 + 1, y + h - 3), fill=palette["detail"] + (255,))
        draw.rectangle((x + w // 3, y + h // 2 - 1, x + w - w // 3, y + h // 2 + 1), fill=palette["detail"] + (255,))
    elif kind == "teleporter":
        for _ in range(8):
            px = rng.randint(x, x + w - 2)
            py = rng.randint(y, y + h - 2)
            draw.point((px, py), fill=palette["accent"] + (255,))


def draw_detail_atlas(path: Path, palette, kind: str, rng: random.Random):
    """Atlas 32x32 (4 cellules de 16x16) pour les elements thematiques."""
    img = Image.new("RGBA", (DETAIL_SIZE, DETAIL_SIZE), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    cells = {name: (x, y, 16, 16) for name, (x, y) in DETAIL_CELLS.items()}

    def cell(name):
        x, y, w, h = cells[name]
        return x, y, w, h

    for name in cells:
        x, y, w, h = cell(name)
        base = palette.get("metal") if name in ("primary", "secondary") else palette["detail"]
        fill_rect(draw, (x, y, x + w - 1, y + h - 1), shade(base, 0.85))
        # bord chanfreine
        draw.rectangle((x, y, x + w - 1, y + h - 1), outline=shade(base, 0.55) + (255,))
        draw.line((x, y, x + w - 1, y), fill=shade(base, 1.15) + (255,))

    if kind == "explosive":
        # primary : corps de bombe
        x, y, _, _ = cell("primary")
        draw.ellipse((x + 2, y + 3, x + 13, y + 14), fill=(22, 22, 24, 255))
        draw.ellipse((x + 4, y + 5, x + 9, y + 9), fill=(60, 60, 64, 255))
        draw.line((x + 8, y + 3, x + 11, y), fill=(120, 84, 40, 255))
        draw.point((x + 11, y), fill=palette["accent"] + (255,))
        draw.point((x + 12, y + 1), fill=(255, 240, 150, 255))
        # secondary : meche
        x, y, _, _ = cell("secondary")
        draw.line((x + 3, y + 13, x + 8, y + 8, x + 6, y + 4, x + 11, y + 2),
                  fill=(150, 104, 54, 255), width=2)
        draw.point((x + 11, y + 2), fill=palette["accent"] + (255,))
        draw.point((x + 12, y + 1), fill=(255, 246, 180, 255))
    elif kind == "poison":
        x, y, _, _ = cell("primary")
        for _ in range(10):
            px = rng.randint(x + 2, x + 13)
            py = rng.randint(y + 2, y + 13)
            r = rng.randint(1, 2)
            draw.ellipse((px - r, py - r, px + r, py + r), fill=palette["accent"] + (255,))
            draw.point((px - 1, py - 1), fill=(230, 255, 210, 255))
        x, y, _, _ = cell("secondary")
        draw.polygon([(x + 8, y + 2), (x + 12, y + 10), (x + 4, y + 10)], fill=shade(palette["detail"], 0.8) + (255,))
        draw.point((x + 6, y + 6), fill=(20, 40, 10, 255))
        draw.point((x + 10, y + 6), fill=(20, 40, 10, 255))
    elif kind == "slowing":
        x, y, _, _ = cell("primary")
        draw.ellipse((x + 3, y + 3, x + 12, y + 12), fill=palette["accent"] + (200,))
        draw.ellipse((x + 5, y + 5, x + 9, y + 8), fill=(240, 252, 255, 230))
        x, y, _, _ = cell("secondary")
        for offset in (2, 6, 10):
            draw.line((x + offset, y + 2, x + offset, y + 9), fill=palette["detail"] + (220,))
            draw.point((x + offset, y + 10), fill=palette["detail"] + (180,))
    elif kind == "healer":
        x, y, _, _ = cell("primary")
        draw.rectangle((x + 6, y + 2, x + 9, y + 13), fill=palette["detail"] + (255,))
        draw.rectangle((x + 2, y + 5, x + 13, y + 9), fill=palette["detail"] + (255,))
        draw.rectangle((x + 7, y + 3, x + 8, y + 12), fill=(255, 200, 220, 255))
        x, y, _, _ = cell("secondary")
        draw.ellipse((x + 2, y + 2, x + 13, y + 13), outline=palette["accent"] + (255,), width=2)
        draw.ellipse((x + 5, y + 5, x + 10, y + 10), fill=(255, 250, 220, 120))
    elif kind == "flame":
        x, y, _, _ = cell("primary")
        for _ in range(8):
            px = rng.randint(x + 3, x + 12)
            draw.line((px, y + 13, px + rng.randint(-2, 2), y + 4), fill=palette["accent"] + (255,))
        draw.ellipse((x + 4, y + 7, x + 11, y + 14), fill=palette["detail"] + (255,))
        draw.ellipse((x + 6, y + 9, x + 9, y + 13), fill=(255, 240, 170, 255))
        x, y, _, _ = cell("secondary")
        draw.line((x + 2, y + 2, x + 12, y + 12), fill=(255, 180, 60, 255), width=2)
        draw.line((x + 12, y + 2, x + 2, y + 12), fill=(150, 40, 10, 255))
    elif kind == "ice":
        x, y, _, _ = cell("primary")
        draw.polygon([(x + 8, y + 1), (x + 13, y + 8), (x + 8, y + 15), (x + 3, y + 8)],
                     fill=palette["accent"] + (220,))
        draw.line((x + 8, y + 3, x + 8, y + 13), fill=(255, 255, 255, 255))
        draw.line((x + 4, y + 8, x + 12, y + 8), fill=(230, 250, 255, 255))
        x, y, _, _ = cell("secondary")
        draw.polygon([(x + 4, y + 14), (x + 8, y + 2), (x + 11, y + 14)], fill=palette["detail"] + (235,))
        draw.line((x + 8, y + 4, x + 8, y + 12), fill=(210, 245, 255, 255))
    elif kind == "repulsor":
        x, y, _, _ = cell("primary")
        for radius in (3, 6):
            draw.ellipse((x + 8 - radius, y + 8 - radius, x + 8 + radius, y + 8 + radius),
                         outline=palette["accent"] + (240 - radius * 20,), width=1)
        draw.ellipse((x + 6, y + 6, x + 10, y + 10), fill=palette["detail"] + (255,))
        x, y, _, _ = cell("secondary")
        draw.arc((x + 1, y + 3, x + 14, y + 14), 200, 340, fill=palette["accent"] + (255,), width=2)
        draw.arc((x + 3, y + 6, x + 12, y + 14), 200, 340, fill=palette["detail"] + (255,))
    elif kind == "protector":
        x, y, _, _ = cell("primary")
        draw.polygon([(x + 8, y + 1), (x + 13, y + 4), (x + 12, y + 11), (x + 8, y + 15),
                      (x + 4, y + 11), (x + 3, y + 4)], fill=palette["detail"] + (255,))
        draw.polygon([(x + 8, y + 3), (x + 11, y + 5), (x + 10, y + 10), (x + 8, y + 12),
                      (x + 6, y + 10), (x + 5, y + 5)], fill=(228, 232, 240, 255))
        draw.line((x + 8, y + 5, x + 8, y + 10), fill=palette["accent"] + (255,))
        x, y, _, _ = cell("secondary")
        draw.rectangle((x + 2, y + 4, x + 13, y + 11), fill=palette["accent"] + (255,))
        draw.rectangle((x + 4, y + 6, x + 11, y + 9), fill=shade(palette["accent"], 0.7) + (255,))
    elif kind == "lightning":
        x, y, _, _ = cell("primary")
        draw.polygon([(x + 9, y + 1), (x + 4, y + 8), (x + 7, y + 8), (x + 5, y + 15),
                      (x + 12, y + 6), (x + 9, y + 6), (x + 11, y + 1)], fill=(255, 255, 220, 255))
        x, y, _, _ = cell("secondary")
        draw.line((x + 2, y + 12, x + 6, y + 8, x + 4, y + 4, x + 9, y + 2), fill=palette["accent"] + (255,), width=2)
        draw.line((x + 7, y + 13, x + 11, y + 9, x + 9, y + 5, x + 13, y + 3), fill=(255, 255, 240, 255))
    elif kind == "teleporter":
        x, y, _, _ = cell("primary")
        draw.ellipse((x + 2, y + 2, x + 13, y + 13), fill=shade(palette["wool_dark"], 0.8) + (255,))
        draw.ellipse((x + 4, y + 4, x + 11, y + 11), fill=palette["accent"] + (190,))
        draw.ellipse((x + 6, y + 6, x + 9, y + 9), fill=(240, 255, 240, 240))
        x, y, _, _ = cell("secondary")
        for _ in range(12):
            px = rng.randint(x + 1, x + 14)
            py = rng.randint(y + 1, y + 14)
            draw.point((px, py), fill=palette["detail"] + (rng.randint(140, 255),))
    else:
        pass

    img.save(path)


def draw_ears_and_legs(img: Image.Image, palette, rng: random.Random):
    draw = ImageDraw.Draw(img)
    for name in ("legs", "ears", "tail"):
        x, y, w, h = REGIONS[name]
        fill_rect(draw, (x, y, x + w - 1, y + h - 1), shade(palette["wool_dark"], 1.05))
        for _ in range(20):
            px = rng.randint(x, x + w - 1)
            py = rng.randint(y, y + h - 1)
            draw.point((px, py), fill=jitter(rng, palette["wool"], 14) + (255,))
        draw.rectangle((x, y, x + w - 1, y + h - 1), outline=palette["wool_dark"] + (255,))


def main_texture(path: Path, palette, kind: str, seed: int):
    rng = random.Random(seed)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    wool_pattern(img, REGIONS["body"], palette, rng)
    draw_wool_details(img, palette, kind, rng)
    wool_pattern(img, REGIONS["head"], {**palette, "wool": shade(palette["wool"], 1.06)}, rng, stitches=False)
    draw_face(img, palette, kind, rng)
    draw_ears_and_legs(img, palette, rng)
    # leger lissage des coutures (rendu moins "pixel brut")
    img = img.filter(ImageFilter.SMOOTH)
    img.save(path)


# ---------------------------------------------------------------------------
# Modeles 3D
# ---------------------------------------------------------------------------

def box_uv(u: int, v: int, w: float, h: float, d: float):
    """UV classique d'un cuboid (w x h x d) place a (u, v) dans l'atlas.

    Les dimensions sont arrondies au pixel superieur : une face de taille nulle
    produirait un rectangle UV vide et un rendu invisible.
    """
    u, v = int(u), int(v)
    w, h, d = max(1, math.ceil(w)), max(1, math.ceil(h)), max(1, math.ceil(d))
    return {
        "up": [u + d, v, u + d + w, v + d],
        "down": [u + d + w, v, u + d + 2 * w, v + d],
        "east": [u, v + d, u + d, v + d + h],
        "north": [u + d, v + d, u + d + w, v + d + h],
        "west": [u + d + w, v + d, u + d + w + d, v + d + h],
        "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
    }


def element(name, frm, to, uv, texture="#wool", rotation=None, face_override=None, flat=False,
            face_uv=None):
    """Construit un element de modele depuis une boite et une zone UV.

    flat=True mappe toutes les faces sur une seule cellule 16x16 de l'atlas de
    detail : indispensable pour les plaques et panneaux fins, dont le depliage
    classique deborderait de la cellule.
    """
    width = to[0] - frm[0]
    height = to[1] - frm[1]
    depth = to[2] - frm[2]
    if flat:
        u, v = int(uv[0]), int(uv[1])
        rects = {face: [u, v, u + 16, v + 16]
                 for face in ("up", "down", "east", "north", "west", "south")}
    else:
        rects = box_uv(*uv, width, height, depth)
    faces = {}
    for face, rect in rects.items():
        tex = texture
        if face_override and face in face_override:
            tex = face_override[face]
        if face_uv and face in face_uv:
            rect = list(face_uv[face])
        faces[face] = {"uv": rect, "texture": tex}
    result = {
        "from": [round(value, 3) for value in frm],
        "to": [round(value, 3) for value in to],
        "faces": faces,
    }
    if rotation:
        result["rotation"] = rotation
    return result


def base_sheep():
    """Corps, tete, oreilles, pattes et queue d'un mouton blocky."""
    elements = []
    elements.append(element("corps", [2.5, 5, 3.5], [12.5, 11, 12.5], (0, 0)))
    elements.append(element("tete", [12.5, 6.8, 4.8], [16.8, 12.8, 11.2], (0, 16),
                            face_override={"east": "#face"},
                            face_uv={"east": [24, 16, 32, 24]}))
    # petit museau : ne doit pas masquer le visage dessine sur la face avant
    elements.append(element("museau", [16.8, 8.8, 7.4], [17.3, 10, 8.6], (24, 16), texture="#face",
                            face_uv={"east": [26, 18, 30, 22]}))
    elements.append(element("oreille_gauche", [12.8, 12.8, 4.2], [16.2, 14.6, 5.4], (0, 40), texture="#legs"))
    elements.append(element("oreille_droite", [12.8, 12.8, 10.6], [16.2, 14.6, 11.8], (0, 40), texture="#legs"))
    for index, (x, z) in enumerate(((3.2, 4.2), (9.8, 4.2), (3.2, 9.8), (9.8, 9.8))):
        elements.append(element(f"patte_{index + 1}", [x, 0.4, z], [x + 2.4, 5, z + 2.4], (0, 32), texture="#legs"))
    elements.append(element("queue", [1.2, 8.2, 7.4], [2.8, 9.8, 9.6], (0, 48), texture="#legs"))
    return elements


def extras(kind: str):
    """Elements distinctifs de chaque mouton (texture #detail)."""
    out = []
    if kind == "explosive":
        # bombe : meche, etincelle et deux verres de lunettes (pas une visiere pleine)
        out.append(element("meche", [7.2, 10.9, 7.2], [8.2, 14.6, 8.2], (0, 0), texture="#detail"))
        out.append(element("etincelle", [6.9, 14.4, 6.9], [8.6, 16.2, 8.6], (16, 0), texture="#detail"))
        out.append(element("verre_gauche", [16.9, 9.9, 6.4], [17.3, 11.3, 7.8], (0, 0), texture="#detail"))
        out.append(element("verre_droit", [16.9, 9.9, 8.2], [17.3, 11.3, 9.6], (0, 0), texture="#detail"))
        out.append(element("sangle", [12.6, 11.4, 5.4], [17.0, 12.2, 10.6], (16, 0), texture="#detail", flat=True))
    elif kind == "poison":
        out.append(element("bulle_1", [4.8, 10.8, 5.6], [7.2, 13.2, 8], (0, 0), texture="#detail"))
        out.append(element("bulle_2", [9, 10.8, 9], [10.8, 12.6, 10.8], (0, 0), texture="#detail"))
        out.append(element("bave", [4.4, 3.8, 5], [6.8, 5.2, 7.4], (16, 0), texture="#detail",
                           rotation={"origin": [5.6, 5.2, 6.2], "axis": "x", "angle": 22.5, "rescale": False}))
    elif kind == "slowing":
        out.append(element("goutte_1", [4.8, 3.6, 5.8], [6.4, 5.4, 7.4], (0, 0), texture="#detail"))
        out.append(element("goutte_2", [9.2, 3.6, 8.4], [10.8, 5.6, 10], (0, 0), texture="#detail"))
        out.append(element("gel", [2.8, 10.9, 3.8], [12.2, 11.7, 12.2], (16, 0), texture="#detail", flat=True))
    elif kind == "healer":
        out.append(element("halo_avant", [11.4, 14.9, 4.8], [17.4, 15.6, 5.7], (0, 0), texture="#detail", flat=True))
        out.append(element("halo_arriere", [11.4, 14.9, 10.3], [17.4, 15.6, 11.2], (0, 0), texture="#detail", flat=True))
        out.append(element("halo_gauche", [11.4, 14.9, 4.8], [12.3, 15.6, 11.2], (0, 0), texture="#detail", flat=True))
        out.append(element("halo_droit", [16.5, 14.9, 4.8], [17.4, 15.6, 11.2], (16, 0), texture="#detail"))
        out.append(element("croix_v", [6.6, 8.6, 3.2], [8.4, 11.8, 3.9], (16, 0), texture="#detail"))
        out.append(element("croix_h", [5.2, 9.8, 3.2], [9.8, 11.2, 3.9], (16, 0), texture="#detail"))
    elif kind == "flame":
        out.append(element("flamme_1", [4.6, 10.9, 5.2], [6.8, 13.8, 7.4], (0, 0), texture="#detail",
                           rotation={"origin": [5.7, 10.9, 6.3], "axis": "z", "angle": 22.5, "rescale": False}))
        out.append(element("flamme_2", [7.8, 10.9, 7.8], [10, 14.4, 10], (0, 0), texture="#detail",
                           rotation={"origin": [8.9, 10.9, 8.9], "axis": "z", "angle": -22.5, "rescale": False}))
        out.append(element("braise", [9.8, 10.5, 4.8], [11.6, 11.5, 6.6], (16, 0), texture="#detail"))
    elif kind == "ice":
        out.append(element("cristal_1", [3.8, 10.9, 4.8], [6.2, 14.8, 7.2], (0, 0), texture="#detail",
                           rotation={"origin": [5, 10.9, 6], "axis": "z", "angle": 22.5, "rescale": False}))
        out.append(element("cristal_2", [8.2, 10.9, 8.2], [10.6, 15.2, 10.6], (0, 0), texture="#detail",
                           rotation={"origin": [9.4, 10.9, 9.4], "axis": "z", "angle": -22.5, "rescale": False}))
        out.append(element("cristal_3", [6.4, 10.9, 9.2], [8, 13.2, 10.8], (16, 0), texture="#detail"))
        out.append(element("cristal_4", [4.2, 10.9, 8.8], [5.6, 12.6, 10.2], (16, 0), texture="#detail"))
    elif kind == "repulsor":
        # anneaux creux : 4 barres par anneau, poses autour du corps
        for ring_index, (y, cell) in enumerate(((6.6, (0, 0)), (9.4, (16, 0)))):
            out.append(element(f"anneau_{ring_index}_avant", [2.2, y, 3.1], [12.9, y + 0.6, 3.8],
                               cell, texture="#detail", flat=True))
            out.append(element(f"anneau_{ring_index}_arriere", [2.2, y, 12.2], [12.9, y + 0.6, 12.9],
                               cell, texture="#detail", flat=True))
            out.append(element(f"anneau_{ring_index}_gauche", [2.2, y, 3.1], [2.8, y + 0.6, 12.9],
                               cell, texture="#detail", flat=True))
            out.append(element(f"anneau_{ring_index}_droite", [12.3, y, 3.1], [12.9, y + 0.6, 12.9],
                               cell, texture="#detail", flat=True))
        out.append(element("noyau", [6.6, 11, 6.6], [8.6, 12.8, 8.6], (0, 0), texture="#detail"))
    elif kind == "protector":
        out.append(element("bouclier", [2.8, 6.2, 3.2], [3.8, 10.2, 5.2], (0, 0), texture="#detail"))
        out.append(element("plaque", [3.8, 10.6, 4.6], [11.4, 11.6, 11.4], (16, 0), texture="#detail", flat=True))
        out.append(element("heaume", [12.4, 12.8, 5.2], [16.6, 14, 10.8], (16, 0), texture="#detail", flat=True))
        out.append(element("epauliere", [12, 8.4, 3.6], [13.2, 10.6, 4.6], (0, 0), texture="#detail"))
    elif kind == "lightning":
        out.append(element("eclair_1", [5.4, 10.9, 6.6], [7.2, 14.8, 7.6], (0, 0), texture="#detail",
                           rotation={"origin": [6.3, 10.9, 7.1], "axis": "z", "angle": 22.5, "rescale": False}))
        out.append(element("eclair_2", [8.6, 10.9, 8.4], [10.4, 14.2, 9.4], (0, 0), texture="#detail",
                           rotation={"origin": [9.5, 10.9, 8.9], "axis": "z", "angle": -22.5, "rescale": False}))
        out.append(element("etincelle", [10.4, 10.6, 5], [12, 11.6, 6.6], (16, 0), texture="#detail"))
    elif kind == "teleporter":
        out.append(element("portail_haut", [2.4, 10.6, 6], [12.6, 11.4, 10.2], (0, 0), texture="#detail", flat=True))
        out.append(element("portail_bas", [2.4, 5.8, 6], [12.6, 6.6, 10.2], (0, 0), texture="#detail", flat=True))
        out.append(element("portail_gauche", [2.4, 6.6, 6], [3.2, 11.4, 10.2], (16, 0), texture="#detail"))
        out.append(element("portail_droit", [12.2, 6.6, 6], [13, 11.4, 10.2], (16, 0), texture="#detail"))
        out.append(element("eclat", [6.8, 11, 7], [8.8, 12.6, 9], (16, 0), texture="#detail"))
    return out


def display_transforms():
    return {
        "gui": {"rotation": [25, 215, 0], "translation": [0, 1.5, 0], "scale": [0.7, 0.7, 0.7]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3.5, 0], "scale": [0.3, 0.3, 0.3]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
        "head": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
        "thirdperson_righthand": {"rotation": [10, 205, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
        "firstperson_righthand": {"rotation": [0, 205, 0], "translation": [1.13, 3.2, 1.13], "scale": [0.45, 0.45, 0.45]},
    }


def model_json(kind: str):
    return {
        "credit": "Chiasse Resource Pack - modele original",
        "texture_size": [64, 64],
        "textures": {
            "particle": f"chiasse:item/sw_{kind}",
            "wool": f"chiasse:item/sw_{kind}",
            "face": f"chiasse:item/sw_{kind}",
            "legs": f"chiasse:item/sw_{kind}",
            "detail": f"chiasse:item/sw_{kind}_detail",
        },
        "elements": base_sheep() + extras(kind),
        "display": display_transforms(),
        "gui_light": "front",
    }


# ---------------------------------------------------------------------------
# pack.mcmeta / pack.png / definitions d'items (format 1.21.4)
# ---------------------------------------------------------------------------

def write_pack_meta():
    meta = {
        "pack": {
            "pack_format": 46,
            "supported_formats": [46, 46],
            "description": "Chiasse Resource Pack - moutons 3D de SheepWars",
        }
    }
    (ROOT / "pack.mcmeta").write_text(json.dumps(meta, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def write_pack_icon():
    size = 128
    img = Image.new("RGBA", (size, size), (18, 16, 26, 255))
    draw = ImageDraw.Draw(img)
    for y in range(size):
        ratio = y / size
        draw.line((0, y, size, y), fill=(int(24 + 40 * ratio), int(18 + 22 * ratio), int(44 + 60 * ratio), 255))
    # laine stylisee + tete de mouton
    for index, palette in enumerate((SHEEP[0][3], SHEEP[7][3], SHEEP[9][3])):
        offset = 14 + index * 34
        draw.rounded_rectangle((offset, 52, offset + 30, 80), radius=7, fill=palette["wool"] + (255,),
                               outline=palette["wool_dark"] + (255,))
        draw.rounded_rectangle((offset + 8, 60, offset + 22, 74), radius=4, fill=palette["wool_light"] + (255,))
        draw.point((offset + 12, 65), fill=palette["eye"] + (255,))
        draw.point((offset + 18, 65), fill=palette["eye"] + (255,))
        draw.point((offset + 15, 70), fill=palette["wool_dark"] + (255,))
    draw.text((10, 12), "CHIASSE", fill=(255, 214, 64, 255))
    draw.text((10, 96), "SHEEPWARS", fill=(230, 230, 240, 255))
    img.save(ROOT / "pack.png")


def write_item_definition():
    entries = []
    for kind, cmd, _name, _palette in SHEEP:
        entries.append({
            "threshold": cmd,
            "model": {"type": "minecraft:model", "model": f"chiasse:sw_{kind}"},
        })
    definition = {
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:custom_model_data",
            "index": 0,
            "fallback": {"type": "minecraft:model", "model": "minecraft:item/sheep_spawn_egg"},
            "entries": entries,
        }
    }
    path = ASSETS / "items" / "sheep_spawn_egg.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(definition, indent=2) + "\n", encoding="utf-8")


def main():
    model_dir = NAMESPACE / "models"
    texture_dir = NAMESPACE / "textures" / "item"
    source_models = SOURCES / "models"
    source_textures = SOURCES / "textures"
    for directory in (model_dir, texture_dir, source_models, source_textures):
        directory.mkdir(parents=True, exist_ok=True)

    for index, (kind, cmd, name, palette) in enumerate(SHEEP):
        model = model_json(kind)
        (model_dir / f"sw_{kind}.json").write_text(
            json.dumps(model, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        (source_models / f"sw_{kind}.json").write_text(
            json.dumps(model, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

        main_texture(texture_dir / f"sw_{kind}.png", palette, kind, seed=1000 + index)
        draw_detail_atlas(texture_dir / f"sw_{kind}_detail.png", palette, kind, random.Random(2000 + index))
        # copies editables
        Image.open(texture_dir / f"sw_{kind}.png").save(source_textures / f"sw_{kind}.png")
        Image.open(texture_dir / f"sw_{kind}_detail.png").save(source_textures / f"sw_{kind}_detail.png")

    write_pack_meta()
    write_pack_icon()
    write_item_definition()
    (SOURCES / "sheep-mapping.json").write_text(json.dumps([
        {"id": kind, "custom_model_data": cmd, "name": name,
         "model": f"chiasse:sw_{kind}",
         "texture": f"chiasse:textures/item/sw_{kind}.png"}
        for kind, cmd, name, _palette in SHEEP
    ], indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"OK: {len(SHEEP)} modeles, {len(SHEEP) * 2} textures, pack.mcmeta 1.21.4 (46)")


if __name__ == "__main__":
    main()
