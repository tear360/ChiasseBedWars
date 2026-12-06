# SheepWars — maps et génération

Les maps SheepWars ne sont pas des maps BedWars sans lits : elles sont conçues pour le vide
et le vol de moutons. Chaque arène est construite autour d'îles séparées, sans pont.

---

## 1. Structure d'une arène

Pour deux équipes (configuration par défaut) :

```text
            île secondaire
                 │
   île ROUGE ────┼──── île BLEUE      (r = 12, à 38 blocs du centre)
        │        │        │
        └── île centrale ──┘          (r = 14, 4 pads neutres)
                 │
            île secondaire
```

- **Îles d'équipes** : disque de 12 blocs de rayon, 5 couches (surface, terre, pierre,
  roche), bordure colorée, couverture de 3 × 3 sur le côté extérieur, lanterne centrale.
- **Île centrale** : disque de 14 blocs, petit temple, balise, 4 pads de moutons neutres et
  2 laines magiques.
- **Îles secondaires** : 4 plateformes de 5 blocs de rayon, à mi-distance, une laine
  magique chacune (couverture et objectifs).
- **Laines magiques** : 2 par île d'équipe (rouge/bleue), 1 par île secondaire, 2 au centre.
- **Spawns** : au centre de chaque île d'équipe, orientés vers le centre de la map.
- **Limites** : `minX/maxX/minZ/maxZ` calculées pour englober toutes les îles + 16 blocs.
- **Spectateur** : au-dessus du centre (`y + 26`).

Toutes les positions sont des `SerializableLocation` : elles sont réécrites quand un
template est instancié dans un nouveau monde.

---

## 2. Génération procédurale

```text
/sw arena generate <theme> [format] [seed]
```

- Thèmes disponibles : `CELESTE`, `VOLCANIQUE`, `MEDIEVAL`, `SPATIAL`, `AQUATIQUE`,
  `NATURE`, `FUTURISTE`, `DESERTIQUE`, `INDUSTRIEL` (palettes de matériaux différentes).
- La seed rend la génération reproductible : même thème + même seed = même map.
- Le monde est créé vide (`EmptyChunkGenerator`), préfixé `bw_sw_`, configuré sans pluie,
  sans mobs naturels, sans feu.
- Durée mesurée : **3 431 ms au total hors thread principal** pour 2 équipes, dont 659 ms
  de pose sur 13 ticks ; aucun `Can't keep up`. Le plan est calculé en asynchrone, les
  chunks sont préchargés par le chunk system et les blocs posés par tranches de 12 ms par
  tick. Générez hors heures de pointe, puis figez en template.
- Le générateur est dans `SwMapGenerator` ; les dimensions viennent de
  `sheepwars.maps` (`island-radius`, `island-distance`, `center-radius`, `island-height`,
  `secondary-islands`).

Les blocs sont posés sans physique (`setBlockData(data, false)`) sur des chunks déjà
générés. Aucune entité n'est créée pendant la génération : les moutons neutres
apparaissent au démarrage de la partie, puis périodiquement (`neutral-sheep.interval`).

---

## 3. Validation

```text
/sw arena validate [map]
```

`SwMapValidator` vérifie :

- au moins 2 îles d'équipes et une île centrale (rayon ≥ 6) ;
- rayon de chaque île ≥ 6 ;
- **symétrie** : chaque île à la même distance du centre (± 8 blocs) ;
- îles ni trop proches (distance > 2 × rayon minimum), ni hors limites ;
- au moins 3 laines magiques, toutes dans les limites de l'arène ;
- au moins 2 pads à moutons neutres, proches du centre ;
- si le monde est chargé : spawn au-dessus d'un bloc solide (pas dans le vide), laines
  réellement posées, pads avec du sol sous eux ;
- limites `minX/maxX/minZ/maxZ` cohérentes.

Rapport type (mesuré) :

```text
SW MAP VALIDE - sw_celeste_1092 (2 equipes, monde bw_sw_celeste_1092_9200)
  - RED : 38 blocs du centre
  - BLUE : 38 blocs du centre
```

Une map invalide est refusée à la sauvegarde : aucun template cassé ne peut entrer en
rotation.

---

## 4. Templates

Un template est un dossier autonome :

```text
plugins/ChiasseBedWars/sheepwars-maps/
└── celeste2/
    ├── arena.json      # îles, spawns, laines, pads, limites, thème, seed
    └── world/          # copie complète du monde (régions, level.dat…)
```

```text
/sw arena save <nom> [map]     # valide puis copie le monde et l'arène
/sw arena list                 # liste les templates et les maps générées en attente
/sw arena delete <nom>         # supprime le template
/sw arena test [map]           # instancie un template et revalide le monde copié
```

Points importants :

- La sauvegarde **décharge le monde** avant de copier le dossier : c'est ce qui garantit
  que toutes les régions (y compris les chunks négatifs) sont écrites. Sans cela, une moitié
  de map peut manquer — bug observé et corrigé pendant le développement.
- Le monde source est supprimé après la sauvegarde s'il s'agit d'une map générée.
- À l'instanciation, le monde est copié vers `bw_sw_<nom>_<n>`, chargé, puis toutes les
  positions de `arena.json` sont réécrites vers ce nouveau monde.
- Le monde d'une partie est supprimé 2 s après la fin (immédiatement à l'arrêt du serveur).
- Les `bw_sw_*` orphelins (crash, arrêt brutal) sont supprimés au démarrage du module.

---

## 5. Rotation et sélection

- Si au moins un template existe, les files en choisissent un au hasard et l'instancient.
- Si aucun template n'existe, la file génère une map aléatoire (thème au hasard) et la
  valide avant de lancer la partie. Une génération invalide est supprimée et la partie est
  annulée proprement.
- `/sw private [format] [map]` accepte un nom de template ou de map générée.
- La rotation « éviter les dernières maps » est prévue dans `sheep-maps.yml`
  (`rotation.avoid-last`) mais n'est pas encore appliquée par le code.

---

## 6. Ajouter une map à la main

1. Construire l'île dans un monde vide (WorldEdit ou créatif).
2. Générer une map procédurale proche, puis remplacer son monde par le vôtre n'est **pas**
   supporté : `arena.json` doit décrire les îles, spawns, laines et pads.
3. Le plus simple reste de générer, puis d'éditer le monde **avant** `/sw arena save`
   (le fichier `arena.json` reste la référence pour les positions logiques).
4. Sauvegarder, puis `/sw arena test <nom>` pour vérifier les collisions de spawn.

Un éditeur d'arène en jeu (spawns, limites, laines, pads) est identifié comme prochaine
étape dans [ROADMAP.md](../ROADMAP.md).
