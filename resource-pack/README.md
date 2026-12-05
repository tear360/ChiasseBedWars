# Chiasse Resource Pack

Resource pack officiel de **ChiasseBedWars / SheepWars** : dix moutons en modèles 3D
originaux, leurs textures et leurs sons d'impact.

| | |
|---|---|
| Version Minecraft | **1.21.4** (`pack_format` 46) |
| Taille du ZIP | ~152 Ko (45 entrées) |
| Modèles | 10 moutons, 12 à 20 cuboïdes chacun |
| Textures | 20 PNG 64×64 (art original, générées par script) |
| Sons | 11 fichiers Ogg Vorbis |
| Dépendance client | aucune (pack vanilla, pas de mod) |

## Téléchargement et installation

1. Récupérer `ChiasseResourcePack.zip` (release GitHub ou `dist/` après build).
2. Le déposer dans `plugins/ChiasseBedWars/resource-pack/` **ou** l'héberger (voir plus bas).
3. Renseigner l'URL et le SHA-1 dans `plugins/ChiasseBedWars/resource-pack.yml`.
4. Redémarrer le serveur : les joueurs reçoivent le pack à la connexion.

## Comment les moutons sont rendus

Un resource pack vanilla **ne peut pas remplacer la géométrie d'une entité** (le modèle
d'un mouton vanilla est codé dans le client). Le plugin contourne la limite proprement :

- le mouton en vol est une entité **`ItemDisplay`** qui porte un item
  `minecraft:sheep_spawn_egg` avec `minecraft:custom_model_data` ;
- la hitbox, la trajectoire, les collisions et les capacités sont gérées côté serveur ;
- le client n'affiche que le modèle 3D fourni par ce pack.

Sans le pack, les moutons restent parfaitement jouables : ils apparaissent simplement
comme des œufs d'apparition de mouton.

### Mapping `custom_model_data`

Défini dans `assets/minecraft/items/sheep_spawn_egg.json` (format 1.21.4 :
`range_dispatch` sur `minecraft:custom_model_data`, index 0 — les anciens `overrides`
n'existent plus depuis 1.21.4).

| CMD | Id | Mouton | Modèle | Éléments distinctifs |
|---:|---|---|---|---|
| 1001 | `explosive` | Explosif | `chiasse:sw_explosive` | mèche, étincelle, lunettes |
| 1002 | `poison` | Empoisonné | `chiasse:sw_poison` | bulles, bave toxique |
| 1003 | `slowing` | Ralentissant | `chiasse:sw_slowing` | gouttes visqueuses, gel |
| 1004 | `healer` | Soigneur | `chiasse:sw_healer` | halo en anneau, croix |
| 1005 | `flame` | Enflammé | `chiasse:sw_flame` | flammes, braise |
| 1006 | `ice` | Glace | `chiasse:sw_ice` | cristaux, pics |
| 1007 | `repulsor` | Répulseur | `chiasse:sw_repulsor` | deux anneaux d'onde, noyau |
| 1008 | `protector` | Protecteur | `chiasse:sw_protector` | bouclier, plaque, heaume |
| 1009 | `lightning` | Foudre | `chiasse:sw_lightning` | éclairs, étincelles |
| 1010 | `teleporter` | Téléporteur | `chiasse:sw_teleporter` | cadre de portail, éclat |

## Structure

```text
resource-pack/
├── pack.mcmeta                        # pack_format 46, description
├── pack.png                           # icône 128×128
├── assets/
│   ├── minecraft/
│   │   ├── items/sheep_spawn_egg.json # range_dispatch CMD 1001..1010
│   │   ├── sounds.json                # chiasse.sheep.* (11 événements)
│   │   └── sounds/chiasse/sheep/*.ogg
│   └── chiasse/
│       ├── models/sw_<id>.json        # modèles 3D
│       └── textures/item/sw_<id>.png  # textures (+ _detail.png)
└── SOURCES/                           # sources éditables (hors ZIP)
    ├── generate_assets.py             # modèles + textures + pack.meta
    ├── generate_sounds.py             # sons + sounds.json
    ├── preview_models.py              # rendu isométrique de contrôle
    ├── models/  textures/  sounds/
    ├── subtitles_fr.json              # sous-titres à fusionner
    └── preview.png
```

## Build

```bash
python resource-pack/SOURCES/generate_assets.py   # (re)génère modèles + textures
python resource-pack/SOURCES/generate_sounds.py   # (re)génère les sons
python tools/build_resource_pack.py               # valide puis écrit dist/
```

`tools/build_resource_pack.py` :

- vérifie `pack.mcmeta` (`pack_format` 46), `pack.png`, la définition d'item, les 10 modèles,
  les 20 textures, `sounds.json` et les 11 `.ogg` ;
- contrôle que chaque `uv` tient dans la texture référencée, que chaque face pointe vers une
  texture déclarée et que chaque son existe ;
- écrit `dist/ChiasseResourcePack.zip` puis `dist/ChiasseResourcePack.sha1`.

Le build échoue si un JSON est invalide ou si une référence est cassée.

## Édition

Voir [`SOURCES/README.md`](SOURCES/README.md) : les modèles sont des JSON de cuboïdes
ouvrables dans Blockbench (format *Java Block/Item Model*), les textures sont des PNG
64×64 régénérables par script.

## Hébergement

Le pack doit être servi en **HTTPS** avec un `Content-Type: application/zip` correct.

- **GitHub Releases** : joindre le ZIP à la release, utiliser l'URL de l'asset
  (`https://github.com/<owner>/<repo>/releases/download/<tag>/ChiasseResourcePack.zip`).
- **Bucket S3/R2/MinIO** : upload du ZIP, URL publique ou signée longue durée.
- **Serveur web** : n'importe quel serveur statique (`nginx`, `caddy`) avec le ZIP à la
  racine.

Calcul du SHA-1 :

```bash
sha1sum dist/ChiasseResourcePack.zip        # Linux
certutil -hashfile dist\ChiasseResourcePack.zip SHA1   # Windows
```

Le SHA-1 doit correspondre exactement à `dist/ChiasseResourcePack.sha1` ; sinon les clients
refusent le pack.

## Limites connues

- **Géométrie des entités vanilla impossible** : d'où `ItemDisplay` + hitbox serveur.
- `pack_format` 46 = **1.21.4 uniquement** (`supported_formats` restreint). Un client
  1.21.5+ affichera le pack comme incompatible.
- Les modèles sont des modèles d'items : pas d'os ni d'animations squelettiques. Les
  animations (vol, rotation, apparition) sont produites côté serveur par la transformation
  de l'`ItemDisplay`.
- Les sous-titres utilisent les clés `chiasse.subtitle.*` : aucun fichier de langue n'est
  fourni (un `en_us.json` de pack remplacerait tout le fichier vanilla). Fusionner
  `SOURCES/subtitles_fr.json` dans le pack de langue du serveur si besoin.
- Le pack ne contient pas de police, de ciel ni de sons d'ambiance : uniquement les
  moutons.

## Crédits

Modèles, textures et sons générés pour ChiasseBedWars (compte GitHub `tear360`).
Reproduction et redistribution soumises à l'accord de l'auteur.
