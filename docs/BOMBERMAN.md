# Bomberman — ChiasseGames

Mode de jeu TNT / cobblestone pour 2 à 8 joueurs, intégré à la plateforme
ChiasseGames à côté de BedWars et SheepWars.

- Commande joueur : `/bm` (alias `/bomberman`, `/bomb`).
- Menu des modes : `/games` → **Bomberman**.
- Permission de jeu : `chiasse.bedwars.bomberman.play` (true par défaut).
- Permission admin : `chiasse.bedwars.bomberman.admin` (op).

Le plugin construit lui-même le monde `bw_bomberman`. **Aucun command block
n'est nécessaire pour jouer avec le plugin** ; les command blocks et le
datapack fournis plus bas servent de version « map vanilla » et de référence
des commandes.

---

## 1. Configuration serveur

Dans `server.properties` :

```properties
enable-command-block=true
spawn-animals=false
spawn-monsters=false
difficulty=1
gamemode=0
online-mode=false   # uniquement pour un serveur de test local
```

Le plugin force déjà dans son monde :

- difficulté `NORMAL` (pour autoriser les creepers alliés) ;
- `doMobSpawning=false`, `mobGriefing=false`, `keepInventory=true` ;
- `fallDamage=false`, `doFireTick=false`, `doEntityDrops=false` ;
- heure fixe et météo claire.

La configuration du mode est dans `plugins/ChiasseGames/bomberman.yml` :

```yaml
bomberman:
  enabled: true
  min-players: 2
  max-players: 8
  max-per-team: 2
  countdown: 20          # attente dans la file
  lobby-seconds: 12      # attente dans les cellules
  max-game-minutes: 8
  fuse-ticks: 80         # 4 secondes
  explosion-radius: 3
  max-active-bombs: 2
  tnt-amount: 16
  bonus-chance: 0.16
  friendly-fire: false
  world: bw_bomberman
```

---

## 2. Structure de la map

Monde : `bw_bomberman`, monde vide (`EmptyChunkGenerator`) généré au démarrage
du module. Toutes les coordonnées sont en blocs, origine au centre de l'arène.

### 2.1 Vue en coupe

```text
 y=82  ┌──────────────────────────────────────────────┐
       │  lobby : plateforme smooth_stone y=79        │
 y=80  │  cellules 3x3, murs en verre coloré          │
 y=79  │  sol des cellules = trappes en chêne          │
       │        colonnes de chute 3x3                  │
 y=66  │        (air)                                  │
 y=65  │  grille de cobblestone (damier)               │
 y=64  │  bedrock plein 25x25                          │
 y=63  └──────────────────────────────────────────────┘
```

### 2.2 Arène

| Élément | Coordonnées / dimensions |
|---|---|
| Sol indestructible | `x=-12..12`, `z=-12..12`, `y=64`, bedrock plein |
| Bordure | 1 bloc d'épaisseur sur le périmètre, bedrock `y=65..67` |
| Grille jouable | `x=-10..10`, `z=-10..10`, piliers de cobblestone en `y=65` |
| Damier | pilier si `x` et `z` sont pairs (un bloc sur deux) |
| Caisses bonus | certains piliers remplacés par un coffre, ~16 % |
| Plafond / lobby | plateforme `smooth_stone` `y=79`, 25x25 |
| Éclairage | `sea_lantern` sous la plateforme, `y=78` |

La grille fait **21 × 21 blocs utiles** (x/z de -10 à 10), entourée de la
bordure bedrock. Il y a 121 emplacements de piliers possibles ; les colonnes
de chute des cellules sont laissées vides.

Vue du dessus (`.` = sol bedrock, `#` = pilier/caisse, `C` = cellule) :

```text
      -12                0                +12
 -12  B B B B B B B B B B B B B B B B B B B B B B B B B
      B . . . . . . . . . . . . . . . . . . . . . . . B
      B . C . . . . . . . . . . . . . . . . . C . . . B
      B . . # . # . # . # . # . # . # . # . # . . . . B
      B . . . . . . . . . . . . . . . . . . . . . . . B
      B . . # . # . # . # . # . # . # . # . # . . . . B
      B . . . . . . . . . . . . . . . . . . . . . . . B
      B . . # . # . # . # . # . # . # . # . # . . . . B
      B . . . . . . . . . . . . . . . . . . . . . . . B
      B . C . . . . . . . . . . . . . . . . . C . . . B
      B . . . . . . . . . . . . . . . . . . . . . . . B
      B B B B B B B B B B B B B B B B B B B B B B B B B
```

`B` = bedrock, `#` = cobblestone ou coffre bonus, `C` = colonne de chute
(3×3). Les coordonnées exactes des piliers sont toutes les positions
`(x,z)` avec `x` et `z` pairs dans `[-10,10]`, sauf les zones de chute.

### 2.3 Cellules et trappes

Chaque équipe a **deux cellules** de 3×3, pour un maximum de 8 joueurs
(2 joueurs × 4 équipes).

| Équipe | Couleur | Cellule 1 | Cellule 2 |
|---|---|---|---|
| Rouge | `red` | `(-9, -9)` | `(-5, -9)` |
| Bleue | `blue` | `(9, -9)` | `(5, -9)` |
| Violette | `purple` | `(-9, 8)` | `(-5, 8)` |
| Orange | `orange` | `(9, 8)` | `(5, 8)` |

Pour chaque cellule de centre `(cx,cz)` :

- sol `y=79` : 9 trappes `oak_trapdoor` (3×3), fermées au départ ;
- pourtour `y=78` : béton coloré (support), centre laissé vide ;
- murs `y=80` et `y=81` : verre coloré sur le périmètre, intérieur 1×1 ;
- colonne de chute : air dans `x=cx-1..cx+1`, `z=cz-1..cz+1`,
  `y=66..78` ;
- atterrissage : air en `y=65..66` sur les 3×3, puis bedrock `y=64` ;
- téléportation du joueur : `(cx+0.5, 80, cz+0.5)`, face au centre.

À l'ouverture, les 9 trappes s'ouvrent ; le joueur tombe dans l'arène. Le
plugin téléporte de sécurité les retardataires après 2,2 s.

### 2.4 Mobilier du lobby

| Bloc | Position | Rôle |
|---|---|---|
| Coffre | `(0, 80, 10)` | 16 TNT + 4 leviers (décoratif) |
| Bouton START | `(0, 80, 8)` | ouvre les trappes immédiatement |
| Plateforme | `y=79`, `x/z=-12..12` | sol du lobby |
| Trappes | 8 cellules 3×3, `y=79` | chute vers l'arène |

Le coffre ne peut pas être ouvert par un joueur en partie : le listener
l'annule et indique qu'il faut faire exploser les caisses de l'arène. Les
leviers sont présents pour respecter la map demandée ; le plugin n'en a pas
besoin pour le choix d'équipe (la boussole le fait).

---

## 3. Déroulement d'une partie

1. `/bm join` ajoute le joueur à la file (2 à 8 joueurs).
2. La file démarre quand elle est pleine, ou après 20 s si elle contient au
   moins 2 joueurs.
3. Les joueurs sont répartis automatiquement dans les 4 équipes, puis
   téléportés dans une cellule. Ils peuvent faire un **clic droit sur le sol
   de leur cellule** avec la boussole pour changer d'équipe (2 joueurs maximum
   par équipe).
4. Après 12 s, les trappes s'ouvrent : titre **CHUTE !**.
5. Après 2,2 s de chute, titre **GO !** et distribution de la TNT.
6. Dernière équipe (ou dernier survivant) = vainqueur. Le nom est affiché
   dans le chat et le titre.

Un joueur éliminé passe en **spectateur** et ne peut pas revenir dans
l'arène. La partie s'arrête aussi après 8 minutes (match nul si plusieurs
équipes survivent).

---

## 4. Mécaniques

| Mécanique | Valeur plugin |
|---|---|
| TNT reçue | 16 par joueur |
| Pose | clic droit sur le sol avec de la TNT |
| Mèche | 80 ticks = **4 s** |
| Rayon | **3 blocs** (sphère) |
| Blocs détruits | cobblestone et coffres bonus uniquement |
| Sol | bedrock : jamais détruit |
| Dégâts | élimination directe des joueurs dans le rayon |
| Poseur | immunisé contre sa propre TNT |
| Coéquipiers | immunisés si `friendly-fire: false` |
| Maximum | **2 bombes actives par joueur** |
| Explosion en chaîne | non : les bombes ne s'activent pas entre elles |

La bombe est un `BlockDisplay` de TNT (aucune entité TNT vanilla), avec
particules de fumée pendant la mèche et une explosion serveur contrôlée. Le
joueur peut poser une bombe sur le bedrock, sur le côté d'un pilier ou
au-dessus d'un pilier.

### Protections

- Impossibilité de casser/poser des blocs dans l'arène.
- Chute dans le vide impossible : bedrock sous toute l'arène.
- Dégâts vanilla annulés ; seules les explosions Bomberman éliminent.
- Objets non jetables, faim bloquée, inventaire restauré à la fin.
- Un creeper allié ne peut pas exploser sur son poseur.

---

## 5. Bonus

Les caisses sont des coffres cachés dans certains piliers (probabilité
`bonus-chance`, 16 % par défaut). Une explosion dans le rayon détruit la
caisse et applique le bonus au poseur de la TNT.

| Bonus | Effet plugin | Équivalent commande vanilla |
|---|---|---|
| Émeraude | `SLOWNESS` 5 s, amplification 1, ennemis dans 10 blocs | `/effect give @a[distance=..10] slowness 5 1` |
| Obsidienne | `BLINDNESS` 5 s, ennemis dans 10 blocs | `/effect give @a[distance=..10] blindness 5 0` |
| Or | `SPEED` 5 s, amplification 1 | `/effect give @s speed 5 1` |
| Téléporteur | téléportation vers un point libre aléatoire de l'arène | `/tp @s <x> 65 <z>` avec coordonnées aléatoires |
| Protecteur | `RESISTANCE` 5 s, amplification 4 | `/effect give @s resistance 5 4` |
| Creeper | creeper allié qui cible l'ennemi le plus proche | `/summon creeper ~ ~ ~ {NoAI:0,Owner:<joueur>}` |
| Méga-Creeper | creeper chargé, rayon 6 | `/summon creeper ~ ~ ~ {ExplosionRadius:6,powered:1b}` |

Le creeper du plugin porte l'UUID de son propriétaire et son équipe dans son
PDC : il cible un ennemi, et son explosion est interceptée par
`ExplosionPrimeEvent` pour utiliser les mêmes règles que la TNT (propriétaire
et coéquipiers protégés, blocs limités). Le Méga-Creeper a un rayon de 6 et
est chargé.

---

## 6. Command blocks (version map vanilla, optionnelle)

Le plugin **n'utilise pas** ces command blocks. Ils sont fournis pour une map
vanilla ou pour reproduire la logique sans le JAR. Placer une salle de
service cachée sous la plateforme, par exemple une rangée de command blocks
en `y=75`, `z=0`, et relier le bouton START `(0,80,8)` par de la redstone
jusqu'au premier bloc.

| Bloc | Position | Type | Commande | Logique |
|---|---|---|---|---|
| CB0 | `(0,75,0)` | impulse, needs redstone | `function bomberman:start` | reçu quand le bouton START est pressé |
| CB1 | `(1,75,0)` | chain, conditional | `function bomberman:open_traps` | ouvre les 8 cellules |
| CB2 | `(2,75,0)` | chain, conditional | `function bomberman:give_tnt` | donne la TNT après la chute |
| CB3 | `(3,75,0)` | chain, conditional | `function bomberman:begin` | titre GO et nettoyage de la résistance |

Les commandes de bonus sont dans le datapack
(`bomberman:bonus/emerald`, etc.). Pour une map sans plugin, le plus simple
est de remplacer une caisse par un bloc de commande qui exécute la fonction
du bonus quand elle est détruite, ou de donner le bonus via la loot table
`bomberman:bonus_crate`.

### Logique de la chaîne START

```text
Bouton (0,80,8)
   │ redstone
   ▼
CB0 impulse : function bomberman:start
   ├─ titre BOMBERMAN
   ├─ donne 16 TNT
   ├─ ouvre les trappes
   └─ schedule function bomberman:begin 2s
        └─ CB3 / begin : titre GO
```

---

## 7. Datapack fourni

Dossier : `datapack/bomberman/`.

```text
datapack/bomberman/
├── pack.mcmeta
└── data/
    ├── bomberman/
    │   ├── function/
    │   │   ├── build_arena.mcfunction
    │   │   ├── start.mcfunction
    │   │   ├── begin.mcfunction
    │   │   ├── open_traps.mcfunction
    │   │   ├── give_tnt.mcfunction
    │   │   ├── load.mcfunction
    │   │   ├── tick.mcfunction
    │   │   ├── command_blocks.mcfunction
    │   │   └── bonus/
    │   │       ├── emerald.mcfunction
    │   │       ├── obsidian.mcfunction
    │   │       ├── gold.mcfunction
    │   │       ├── teleporter.mcfunction
    │   │       ├── protector.mcfunction
    │   │       ├── creeper.mcfunction
    │   │       └── mega_creeper.mcfunction
    │   └── loot_table/
    │       └── bonus_crate.json
    └── minecraft/tags/function/
        ├── load.json
        └── tick.json
```

`pack.mcmeta` cible le format de datapack **107.1** (Minecraft 26.2).

### Installation

1. Copier le dossier `datapack/bomberman` dans
   `<monde>/datapacks/bomberman`.
2. Redémarrer le serveur ou exécuter `/reload`.
3. Construire la map : `/function bomberman:build_arena`.
4. Tester le départ : `/function bomberman:start`.
5. Vérifier les fonctions : `/function bomberman:bonus/emerald`, etc.

Le datapack est **indépendant du plugin** : il ne faut pas l'installer sur le
serveur qui utilise déjà le mode Bomberman du JAR, sous peine de dupliquer la
map. Il est destiné à une map vanilla ou à une archive de map.

### Limites de la version datapack

- Le ciblage « propriétaire » du creeper n'est pas natif : le datapack pose
  seulement un tag `bmb_creeper`, alors que le plugin stocke l'UUID et
  l'équipe.
- Le choix d'équipe, les files, les statistiques et la restauration
  d'inventaire sont gérés par le plugin, pas par le datapack.
- Les commandes de bonus sont des équivalents vanilla ; le plugin applique
  les effets directement en Java.

---

## 8. Tests effectués

Avec le serveur Paper 26.2 local et deux bots headless :

- `/bm join` : file 1/8 puis 2/8, compte à rebours affiché ;
- lancement automatique à 2 joueurs ;
- cellules Rouge et Bleue, titre **CHUTE !**, ouverture des trappes ;
- titre **GO !** et distribution de TNT ;
- clic droit sur le sol : deux bombes posées, troisième refusée avec
  « Maximum de 2 bombes actives » ;
- clic droit sur le sol / une trappe avec la boussole : menu **Choisir mon
  équipe**, clic sur une autre couleur, message « Equipe : ... » ;
- aucun ERROR/Exception dans `logs/latest.log`.

Le rendu visuel (textures, couleurs des cellules, animation de chute) n'a pas
pu être vérifié sans client Minecraft graphique ; le serveur et les paquets
de chat/titres ont été vérifiés.
