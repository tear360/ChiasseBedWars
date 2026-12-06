#!/usr/bin/env python3
"""Extrait les messages par defaut (FR) des modules Java vers lang/messages_fr.yml.

Les modules enregistrent leurs messages via
    messages.registerDefaults(Map.ofEntries(Map.entry("cle", "texte"), ...))
Ce script relit ces appels et produit un YAML trie, source de verite pour les
traductions (lang/messages_<code>.yml).

Usage : python3 .tools/extract_messages.py
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "src" / "main" / "java"
TARGET = ROOT / "src" / "main" / "resources" / "lang" / "messages_fr.yml"

ESCAPES = {"n": "\n", "t": "\t", "r": "\r", '"': '"', "\\": "\\", "'": "'"}


def parse_string(text, index):
    """Lit un litteral Java "..." a partir de index. Retourne (valeur, index suivant)."""
    if index >= len(text) or text[index] != '"':
        raise ValueError("litteral attendu a l'index %d" % index)
    index += 1
    out = []
    while index < len(text):
        char = text[index]
        if char == "\\":
            nxt = text[index + 1]
            out.append(ESCAPES.get(nxt, nxt))
            index += 2
            continue
        if char == '"':
            return "".join(out), index + 1
        out.append(char)
        index += 1
    raise ValueError("chaine non terminee")


def skip_ws(text, index):
    while index < len(text) and text[index] in " \t\r\n":
        index += 1
    return index


def parse_value(text, index):
    """Valeur Java : "..." (+ "...")* ou String.join("sep", "a", "b"...)."""
    index = skip_ws(text, index)
    if text.startswith("String.join(", index):
        index = skip_ws(text, index + len("String.join("))
        separator, index = parse_string(text, index)
        parts = []
        while True:
            index = skip_ws(text, index)
            if index < len(text) and text[index] == ",":
                index = skip_ws(text, index + 1)
            if index >= len(text) or text[index] == ")":
                index += 1
                break
            part, index = parse_string(text, index)
            parts.append(part)
        return separator.join(parts), index
    value = ""
    while True:
        index = skip_ws(text, index)
        part, index = parse_string(text, index)
        value += part
        index = skip_ws(text, index)
        if index < len(text) and text[index] == "+":
            index += 1
            continue
        break
    return value, index


def parse_entry(text, index):
    """Parse Map.entry("cle", "valeur" [+ "suite"...])."""
    key, index = parse_string(text, index)
    index = skip_ws(text, index)
    if index >= len(text) or text[index] != ",":
        raise ValueError("virgule attendue pour " + key)
    value, index = parse_value(text, index + 1)
    return key, value, index


def yaml_quote(value):
    escaped = value.replace("\\", "\\\\").replace('"', '\\"')
    escaped = escaped.replace("\n", "\\n").replace("\t", "\\t")
    return '"' + escaped + '"'


def main():
    messages = {}
    for path in sorted(SOURCE.rglob("*.java")):
        text = path.read_text(encoding="utf-8")
        for match in re.finditer(r'Map\.entry\(\s*"', text):
            start = match.end() - 1
            try:
                key, value, _ = parse_entry(text, start)
            except ValueError as error:
                print("ignore (%s): %s" % (path.name, error), file=sys.stderr)
                continue
            if key in messages and messages[key] != value:
                print("conflit sur %s (garde %s)" % (key, path.name), file=sys.stderr)
                continue
            messages[key] = value

    # Conserve les cles presentes uniquement dans le fichier (interface, GUI,
    # hologrammes) : elles ne viennent pas des appels registerDefaults.
    if TARGET.is_file():
        for line in TARGET.read_text(encoding="utf-8").splitlines():
            if not line or line.lstrip().startswith("#"):
                continue
            key, separator, raw = line.partition(": ")
            key = key.strip()
            if separator and key and key not in messages:
                messages[key] = raw.strip()

    TARGET.parent.mkdir(parents=True, exist_ok=True)
    lines = [
        "# ChiasseBedWars - messages francais (langue de reference).",
        "# Genere par .tools/extract_messages.py : ne pas editer a la main,",
        "# utiliser lang/messages_<code>.yml pour une surcharge par langue.",
        "",
    ]
    for key in sorted(messages):
        lines.append("%s: %s" % (key, yaml_quote(messages[key])))
    TARGET.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("%d messages ecrits dans %s" % (len(messages), TARGET))


if __name__ == "__main__":
    main()
