# Chiasse Resource Pack

Resource pack officiel de **ChiasseGames / SheepWars** : dix moutons en modèles 3D
originaux, leurs textures et leurs sons d'impact, plus **15 icônes colorées** pour les
interfaces et les dialogs du lobby.

| | |
|---|---|
| Version Minecraft | **1.21.4 à 26.2** (`pack_format` 46, `supported_formats` 46–999) |
| Taille du ZIP | ~166 Ko (89 entrées) |
| Modèles | 10 moutons, 12 à 20 cuboïdes chacun ; 15 icônes d'item |
| Textures | 20 PNG 64×64 + 15 PNG 16×16 (art original, générées par script) |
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

## Icônes d'interface

Les icônes des menus et des dialogs utilisent le même principe, avec le matériau
vanilla comme secours si le pack n'est pas installé. Les définitions sont dans
`assets/minecraft/items/<material>.json` et les modèles dans `assets/chiasse/models/ui/`.

| CMD | Icône | Matériau de base | Usage |
|---:|---|---|---|
| 2001 | `play` | boussole | Jouer / lancer une recherche |
| 2002 | `bedwars` | lit rouge | Mode BedWars |
| 2003 | `sheepwars` | laine blanche | Mode SheepWars |
| 2004 | `stats` | papier | Statistiques |
| 2005 | `cosmetics` | étoile du Nether | Cosmétiques |
| 2006 | `social` | boule de slime | Social / amis |
| 2007 | `daily` | émeraude | Récompense quotidienne |
| 2008 | `server` | plume | Menu serveur |
| 2009 | `training` | épée en diamant | Entraînement |
| 2010 | `replays` | livre | Replays |
| 2011 | `leaderboard` | bloc d'or | Classements |
| 2012 | `close` | barrière | Fermer |
| 2013 | `back` | flèche | Retour |
| 2014 | `queue` | boussole | Files d'attente |
| 2015 | `vote` | comparateur | Vote de map |

## Structure

```text
resource-pack/
├── pack.mcmeta                        # pack_format 46, description
├── pack.png                           # icône 128×128
├── assets/
│   ├── minecraft/
│   │   ├── items/sheep_spawn_egg.json # range_dispatch CMD 1001..1010
│   │   ├── items/<material>.json      # icônes UI, CMD 2001..2015
│   │   ├── sounds.json                # chiasse.sheep.* (11 événements)
│   │   └── sounds/chiasse/sheep/*.ogg
│   └── chiasse/
│       ├── models/sw_<id>.json        # modèles 3D
│       ├── models/ui/<icone>.json     # modèles d'items d'interface
│       ├── textures/item/sw_<id>.png  # textures (+ _detail.png)
│       └── textures/item/ui/<icone>.png # icônes 16×16
└── SOURCES/                           # sources éditables (hors ZIP)
    ├── generate_assets.py             # modèles + textures + pack.meta
    ├── ../../tools/generate_ui_assets.py # icônes et définitions UI
    ├── generate_sounds.py             # sons + sounds.json
    ├── preview_models.py              # rendu isométrique de contrôle
    ├── models/  textures/  sounds/
    ├── subtitles_fr.json              # sous-titres à fusionner
    └── preview.png
```

## Build

```bash
python resource-pack/SOURCES/generate_assets.py   # (re)génère modèles + textures
python tools/generate_ui_assets.py                 # icônes et définitions d'items UI
python resource-pack/SOURCES/generate_sounds.py   # (re)génère les sons
python tools/build_resource_pack.py               # valide puis écrit dist/
```

`tools/build_resource_pack.py` :

- vérifie `pack.mcmeta` (`pack_format` 46), `pack.png`, la définition d'item, les 10 modèles,
  les 20 textures, les 15 icônes UI, les 14 définitions d'items, `sounds.json` et les 11 `.ogg` ;
- contrôle que chaque `uv` tient dans la texture référencée, que chaque face pointe vers une
  texture déclarée, que chaque icône a son modèle et que chaque son existe ;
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
- `pack_format` 46 avec `supported_formats` 46–999 : le pack peut être chargé par les
  clients 1.21.4 à 26.2 ; les modèles d'items utilisent le format 1.21.4+.
- Les icônes UI sont des textures d'items 16×16, pas des backgrounds de conteneur :
  Minecraft ne permet pas de remplacer uniquement le fond d'un coffre sans affecter
  tous les coffres du jeu.
- Les modèles sont des modèles d'items : pas d'os ni d'animations squelettiques. Les
  animations (vol, rotation, apparition) sont produites côté serveur par la transformation
  de l'`ItemDisplay`.
- Les sous-titres utilisent les clés `chiasse.subtitle.*` : aucun fichier de langue n'est
  fourni (un `en_us.json` de pack remplacerait tout le fichier vanilla). Fusionner
  `SOURCES/subtitles_fr.json` dans le pack de langue du serveur si besoin.
- Le pack ne contient pas de police, de ciel ni de sons d'ambiance : uniquement les
  moutons et les icônes d'interface.

## Crédits

Modèles, textures et sons générés pour ChiasseBedWars (compte GitHub `tear360`).
Reproduction et redistribution soumises à l'accord de l'auteur.
