#!/usr/bin/env python3
"""Genere les sons d'impact des moutons (Ogg Vorbis) et sounds.json.

Chaque son est synthetise avec ffmpeg (aevalsrc) : pas de dependance a des
samples externes, tout est reproductible depuis ce script.
"""

from __future__ import annotations

import json
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOUNDS = ROOT / "assets" / "minecraft" / "sounds" / "chiasse" / "sheep"
SOURCES = ROOT / "SOURCES" / "sounds"

# Expression ffmpeg (t = temps en secondes, random(0) dans [0,1[).
RECIPES = {
    "launch": (
        "0.55*(random(0)*2-1)*exp(-7*t)+0.25*sin(2*PI*(700-500*t)*t)*exp(-9*t)",
        0.55,
    ),
    "explosive": (
        "0.85*sin(2*PI*52*t)*exp(-7*t)+0.5*(random(0)*2-1)*exp(-16*t)"
        "+0.25*sin(2*PI*110*t)*exp(-4*t)",
        1.10,
    ),
    "poison": (
        "0.35*sin(2*PI*(320+90*sin(28*t))*t)*exp(-3.2*t)"
        "+0.22*(random(0)*2-1)*exp(-9*t)*sin(2*PI*6*t)",
        1.00,
    ),
    "slowing": (
        "0.45*sin(2*PI*(620-420*t)*t)*exp(-3.4*t)+0.12*(random(0)*2-1)*exp(-6*t)",
        0.90,
    ),
    "healer": (
        "0.22*(sin(2*PI*523*t)+sin(2*PI*659*t)+sin(2*PI*784*t))*exp(-2.6*t)"
        "*(1-exp(-14*t))",
        1.20,
    ),
    "flame": (
        "0.5*(random(0)*2-1)*exp(-5*t)+0.28*sin(2*PI*180*t)*exp(-6*t)"
        "+0.18*(random(0)*2-1)*sin(2*PI*11*t)*exp(-4*t)",
        0.85,
    ),
    "ice": (
        "0.32*sin(2*PI*1180*t)*exp(-3.6*t)+0.2*sin(2*PI*1560*t)*exp(-5*t)"
        "+0.22*(random(0)*2-1)*exp(-22*t)",
        0.95,
    ),
    "repulsor": (
        "0.75*sin(2*PI*(70+40*exp(-5*t))*t)*exp(-3.4*t)"
        "+0.3*(random(0)*2-1)*exp(-10*t)",
        0.95,
    ),
    "protector": (
        "0.2*(sin(2*PI*220*t)+sin(2*PI*330*t)+sin(2*PI*440*t))*exp(-2.2*t)"
        "*(1-exp(-10*t))",
        1.05,
    ),
    "lightning": (
        "0.7*(random(0)*2-1)*exp(-9*(t-0.07*floor(t/0.07)))+0.3*sin(2*PI*90*t)*exp(-4*t)"
        "+0.2*(random(0)*2-1)*exp(-30*t)",
        0.80,
    ),
    "teleporter": (
        "0.4*sin(2*PI*(180+1300*t)*t)*exp(-2.8*t)"
        "+0.25*(random(0)*2-1)*exp(-8*t)*sin(2*PI*40*t)",
        0.85,
    ),
}


def ffmpeg() -> str:
    binary = shutil.which("ffmpeg")
    if not binary:
        sys.exit("ffmpeg introuvable dans le PATH")
    return binary


def synth(binary: str, expression: str, duration: float, target: Path):
    command = [
        binary, "-hide_banner", "-loglevel", "error", "-y",
        "-f", "lavfi",
        "-i", f"aevalsrc={expression}:d={duration}:s=44100",
        "-af", "afade=t=out:st=" + str(max(0.0, duration - 0.12)) + ":d=0.12,volume=0.9",
        "-c:a", "libvorbis", "-q:a", "4", "-ac", "1", "-ar", "44100",
        str(target),
    ]
    result = subprocess.run(command, capture_output=True, text=True)
    if result.returncode != 0:
        sys.exit(f"ffmpeg a echoue pour {target.name}: {result.stderr.strip()[:400]}")


def main():
    binary = ffmpeg()
    SOUNDS.mkdir(parents=True, exist_ok=True)
    SOURCES.mkdir(parents=True, exist_ok=True)

    mapping = json.loads((SOURCES.parent / "sheep-mapping.json").read_text(encoding="utf-8"))
    events = {}

    for event, (expression, duration) in RECIPES.items():
        if event == "launch":
            filename = "launch.ogg"
            event_key = "chiasse.sheep.launch"
            subtitle = "chiasse.subtitle.sheep.launch"
        else:
            filename = f"{event}_impact.ogg"
            event_key = f"chiasse.sheep.{event}.impact"
            subtitle = f"chiasse.subtitle.sheep.{event}"
        target = SOUNDS / filename
        synth(binary, expression, duration, target)
        shutil.copy2(target, SOURCES / filename)
        events[event_key] = {
            "subtitle": subtitle,
            "sounds": [{
                "name": f"chiasse/sheep/{filename[:-4]}",
                "stream": False,
                "attenuation_distance": 32 if event != "launch" else 24,
            }],
        }

    sounds_json = ROOT / "assets" / "minecraft" / "sounds.json"
    sounds_json.write_text(json.dumps(events, indent=2) + "\n", encoding="utf-8")

    # les ids de moutons couverts doivent correspondre au mapping
    covered = {name.split(".")[2] for name in events if name.endswith(".impact")}
    expected = {entry["id"] for entry in mapping}
    missing = expected - covered
    if missing:
        sys.exit(f"sons manquants pour: {sorted(missing)}")
    print(f"OK: {len(events)} evenements sonores, {len(list(SOUNDS.glob('*.ogg')))} fichiers ogg")


if __name__ == "__main__":
    main()
