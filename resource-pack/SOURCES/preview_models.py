#!/usr/bin/env python3
"""Apercu hors-ligne des modeles (projection isometrique + echantillonnage UV).

Outil de developpement : rend une planche de controle des 10 moutons pour
verifier les proportions et l'alignement des UV sans lancer Minecraft.
"""

from __future__ import annotations

import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "assets" / "minecraft"
NAMESPACE = ROOT / "assets" / "chiasse"
MODELS = NAMESPACE / "models"
TEXTURES = NAMESPACE / "textures" / "item"
OUT = ROOT / "SOURCES" / "preview.png"

SHEEP = [
    "explosive", "poison", "slowing", "healer", "flame",
    "ice", "repulsor", "protector", "lightning", "teleporter",
]

SCALE = 13.0
CELL_W, CELL_H = 240, 260
VIEW = (1.0, 1.0, 1.0)


def project(point):
    x, y, z = point
    sx = (x - z) * math.cos(math.radians(30)) * SCALE
    sy = ((x + z) * math.sin(math.radians(30)) - y) * SCALE
    return sx, sy


def face_vertices(frm, to, face):
    x1, y1, z1 = frm
    x2, y2, z2 = to
    if face == "up":
        return [(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)]
    if face == "down":
        return [(x1, y1, z1), (x1, y1, z2), (x2, y1, z2), (x2, y1, z1)]
    if face == "east":
        return [(x2, y1, z1), (x2, y1, z2), (x2, y2, z2), (x2, y2, z1)]
    if face == "west":
        return [(x1, y1, z1), (x1, y2, z1), (x1, y2, z2), (x1, y1, z2)]
    if face == "south":
        return [(x1, y1, z2), (x2, y1, z2), (x2, y2, z2), (x1, y2, z2)]
    if face == "north":
        return [(x1, y1, z1), (x1, y2, z1), (x2, y2, z1), (x2, y1, z1)]
    return []


def face_visible(face):
    return face in ("east", "up", "south")


def sample(texture: Image.Image, uv):
    u1, v1, u2, v2 = uv
    box = (max(0, int(u1)), max(0, int(v1)), min(texture.width, int(u2)), min(texture.height, int(v2)))
    if box[2] <= box[0] or box[3] <= box[1]:
        return (255, 0, 255, 255)
    region = texture.crop(box).convert("RGBA")
    pixels = [pixel for pixel in region.getdata() if pixel[3] > 20]
    if not pixels:
        return (128, 128, 128, 255)
    count = len(pixels)
    return (
        sum(pixel[0] for pixel in pixels) // count,
        sum(pixel[1] for pixel in pixels) // count,
        sum(pixel[2] for pixel in pixels) // count,
        255,
    )


def render(kind: str) -> Image.Image:
    model = json.loads((MODELS / f"sw_{kind}.json").read_text(encoding="utf-8"))
    textures = {}
    for key, reference in model["textures"].items():
        if reference.startswith("#"):
            continue
        namespace, path = reference.split(":", 1)
        base = NAMESPACE if namespace == "chiasse" else ASSETS
        path = base / "textures" / (path + ".png")
        textures[key] = Image.open(path).convert("RGBA")

    canvas = Image.new("RGBA", (CELL_W, CELL_H), (26, 24, 34, 255))
    draw = ImageDraw.Draw(canvas, "RGBA")

    elements = []
    for element in model["elements"]:
        depth = element["to"][0] + element["to"][2] + element["to"][1] * 0.01
        elements.append((depth, element))
    elements.sort(key=lambda item: item[0])

    origin = (CELL_W / 2, CELL_H * 0.68)
    for _depth, element in elements:
        for face, data in element["faces"].items():
            if not face_visible(face):
                continue
            uv = data["uv"]
            texture = textures.get(data["texture"].lstrip("#"))
            color = sample(texture, uv) if texture else (255, 0, 255, 255)
            factor = {"up": 1.12, "east": 0.86, "south": 0.72}.get(face, 0.9)
            shaded = (
                min(255, int(color[0] * factor)),
                min(255, int(color[1] * factor)),
                min(255, int(color[2] * factor)),
                255,
            )
            points = []
            for vertex in face_vertices(element["from"], element["to"], face):
                sx, sy = project(vertex)
                points.append((origin[0] + sx, origin[1] + sy))
            draw.polygon(points, fill=shaded, outline=(18, 16, 24, 255))

    label = kind.upper()
    draw.rectangle((0, 0, CELL_W - 1, 22), fill=(18, 16, 26, 220))
    draw.text((8, 6), label, fill=(240, 230, 200, 255))
    return canvas


def main():
    cols = 5
    rows = 2
    sheet = Image.new("RGBA", (CELL_W * cols, CELL_H * rows), (12, 12, 18, 255))
    for index, kind in enumerate(SHEEP):
        cell = render(kind)
        sheet.paste(cell, ((index % cols) * CELL_W, (index // cols) * CELL_H))
    sheet.save(OUT)
    print(f"OK {OUT.relative_to(ROOT)} ({sheet.width}x{sheet.height})")


if __name__ == "__main__":
    main()
