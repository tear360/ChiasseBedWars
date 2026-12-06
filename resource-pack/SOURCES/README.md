# Sources du Chiasse Resource Pack

Ce dossier contient les fichiers **éditables** du pack. Il n'est pas inclus dans le ZIP
distribué (`tools/build_resource_pack.py` ne prend que `pack.mcmeta`, `pack.png` et
`assets/`), mais il est versionné pour pouvoir régénérer et modifier les modèles.

## Contenu

| Fichier | Rôle |
|---|---|
| `generate_assets.py` | Génère `pack.mcmeta`, `pack.png`, la définition d'item, les 10 modèles et les 20 textures |
| `../../tools/generate_ui_assets.py` | Génère les 15 icônes UI, leurs modèles et les 14 définitions d'items |
| `generate_sounds.py` | Synthétise les 11 sons Ogg avec ffmpeg et écrit `sounds.json` |
| `preview_models.py` | Rendu isométrique de contrôle (`preview.png`) avec échantillonnage des UV |
| `models/sw_<id>.json` | Copie éditable des modèles |
| `textures/sw_<id>.png`, `sw_<id>_detail.png` | Copie éditable des textures |
| `sounds/*.ogg` | Copie des sons générés |
| `sheep-mapping.json` | Mapping CMD / id / modèle / texture |
| `subtitles_fr.json` | Clés de sous-titres à fusionner dans un pack de langue |

## Modifier un modèle dans Blockbench

1. Ouvrir Blockbench → **Nouveau projet** → *Java Block/Item Model*.
2. `Fichier → Importer → Modèle` et choisir `models/sw_explosive.json`.
3. Le modèle s'ouvre avec ses cuboïdes et ses textures (les chemins
   `chiasse:item/sw_explosive` doivent être importés manuellement :
   `Fichier → Importer → Texture`, choisir `textures/sw_explosive.png` puis la renommer
   `sw_explosive` ; idem pour `sw_explosive_detail`).
4. Éditer les cuboïdes, les UV et les transformations d'affichage.
5. `Fichier → Exporter → Modèle Java Block/Item` vers `models/sw_<id>.json`.
6. **Ne pas** modifier `pack.mcmeta` à la main : il est régénéré par le script.
7. Relancer le build :

```bash
python tools/generate_ui_assets.py   # si les icônes UI changent
python tools/build_resource_pack.py
```

### Repères de modélisation

- Espace item : `0..16` sur chaque axe, `y` vers le haut, `x` vers l'avant du mouton.
- Le visage est dessiné dans la région `(24,16)-(32,24)` de la texture principale et mappé
  sur la face **est** de la tête (`"east": [24, 16, 32, 24]`).
- Atlas principal (64×64) : corps `(0,0)`, tête `(0,16)`, visage `(24,16)`, pattes `(0,32)`,
  oreilles `(0,40)`, queue `(0,48)`.
- Atlas de détail (32×32) : quatre cellules de 16×16 — `(0,0)`, `(16,0)`, `(0,16)`,
  `(16,16)`. Les panneaux fins utilisent `flat=True` (toutes les faces sur une cellule).
- Les éléments très fins ont une épaisseur minimale de 0,6 pour rester visibles.
- Les rotations d'éléments sont limitées à un axe et à des angles multiples de 22,5°.

## Modifier une texture

Deux options :

1. **Éditer le PNG** (`textures/sw_<id>.png`) puis relancer
   `python resource-pack/SOURCES/generate_assets.py` — attention, le script réécrit les
   textures : préférez l'option 2 ou modifiez la palette dans le script.
2. **Modifier la palette / le dessin procédural** dans `generate_assets.py`
   (tableau `SHEEP`, fonctions `draw_face`, `draw_wool_details`, `draw_detail_atlas`) puis
   régénérer.

Les textures sont du pixel art 64×64 avec un léger lissage (`ImageFilter.SMOOTH`) : les
contours restent nets, sans aplat uniforme.

## Vérifier le rendu sans Minecraft

```bash
python resource-pack/SOURCES/preview_models.py
```

`preview.png` rend les 10 modèles en projection isométrique, avec la couleur moyenne de
chaque rectangle UV : une face mal mappée apparaît en gris (transparente) ou en magenta
(rectangle dégénéré). C'est le contrôle le plus rapide avant de tester en jeu.

## Sons

`generate_sounds.py` synthétise chaque son avec `aevalsrc` (aucun sample externe) :

| Événement | Fichier | Durée |
|---|---|---|
| `chiasse.sheep.launch` | `launch.ogg` | 0,55 s |
| `chiasse.sheep.<id>.impact` | `<id>_impact.ogg` | 0,80 à 1,20 s |

Les expressions évitent les virgules (séparateur de filtres ffmpeg) et utilisent
`floor()` au lieu de `mod()`. Pour changer un timbre, modifier la recette dans `RECIPES`
puis relancer le script.

## Sous-titres

`sounds.json` déclare des clés `chiasse.subtitle.*` sans fournir de fichier de langue :
un `assets/minecraft/lang/en_us.json` de pack **remplacerait** entièrement le fichier
vanilla. Fusionner `subtitles_fr.json` dans le pack de langue du serveur (ou dans un pack
de traduction séparé) si les sous-titres doivent être lisibles.
