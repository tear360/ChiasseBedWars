# Journal des versions

## 1.1.2 — 2026-12-06

Corrections issues des rapports de bugs du 6 décembre, plus une commande de langue
directement accessible.

### Nouveau

- **Commande `/language`** (alias `/lang`, `/langue`) : sans argument elle ouvre le menu des
  six langues, avec un code (`fr`, `en`, `de`, `es`, `it`, `ru`) elle change la langue du
  joueur et l'enregistre dans son profil ; lancée depuis la console, elle change la langue
  par défaut du serveur. `/bw language` reste disponible à l'identique.

### Corrigé

- **Messages manquants** : 38 clés utilisées par le code (`bw.bug.created`, `bw.arena.help`,
  `admin.editor.*`, `bw.party.*`, `bw.replay.*`, `bw.shop.hint`…) n'existaient dans aucun
  fichier de langue et s'affichaient `<message manquant: …>`. 15 sont remplacées par les clés
  existantes (`bugs.submitted`, `arena.*`, `map.*`, `game.left`, `replay.not-found`) et 23
  sont ajoutées aux six langues. Plus aucune clé utilisée n'est absente.
- **Parcours du lobby** : la dernière plateforme culminait 2 blocs au-dessus de la précédente
  (saut impossible) ; elle est ramenée à 1 bloc et la balise d'arrivée n'occupe plus l'espace
  du joueur.
- **Hotbar du lobby** : 9 items → 5 (Jouer, Cosmétiques, Social, Quotidien, Serveur). Amis,
  entraînement, replays et classements restent accessibles depuis le menu Serveur.
- **Connexion moins bavarde** : sidebar réduite de 11 à 7 lignes et message d'accueil
  remplacé par une consigne directe (« Ouvre la boussole pour choisir un mode »).

## 1.1.1 — 2026-12-06

Génération de maps SheepWars hors du thread principal et activation des clés de
configuration jusqu'ici ignorées.

### Nouveau / corrigé

- **Génération hors thread principal** : `SwMapGenerator` calcule un plan pur en asynchrone,
  fait générer les chunks touchés par le chunk system, puis pose les blocs par tranches de
  12 ms par tick. Mesure sur le serveur de test : 3 431 ms au total hors thread principal
  (659 ms de pose sur 13 ticks, 6 097 blocs), aucun `Can't keep up` — contre 7 310 ms
  bloquantes auparavant.
- **Mondes sans préchargement de spawn** : `WorldCreator.keepSpawnInMemory(false)` supprime
  le préchargement de plusieurs centaines de chunks à la création.
- **`neutral-sheep.interval`** : les moutons neutres apparaissent périodiquement sur un pad
  libre jusqu'à `neutral-sheep.max` ; `neutral-sheep.respawn` ne sert plus qu'après une
  capture. La partie démarre avec un mouton neutre au lieu de remplir tous les pads.
- **`scoreboard-interval-ticks`** : scoreboard et tablist rafraîchis à cette fréquence, avec
  mise à jour immédiate à l'arrivée, à la mort et en fin de partie.
- **`cosmetics.trails`** : traînée de lancement appliquée aux moutons, choisie avec
  `/sw cosmetics <traînée>` et validée contre la liste de `sheepwars.yml`.
- **Variantes `RAPID` et `CHAOS`** : sélectionnables avec `/sw join <format> <variante>` et
  `/sw private <format> [map] <variante>` ; la file retient la variante de chaque joueur et
  lance celle de la majorité.
- **`maps.variants`** : nombre de dispositions structurelles par thème, choisie par la seed
  (rotation des îles et nombre d'îles secondaires).
- **Tests** : 4 tests sur les variantes (`SheepVariantTest`), 18 tests JUnit au total.

### Limites

- Toujours aucune vérification avec un client Minecraft : GUI, combat, cosmétiques et
  scoreboard ne sont pas vus en jeu.

## 1.1.0 — 2026-12-05

Ajout du mode **SheepWars** et passage à une plateforme multi-jeux.

### Nouveau

- **Architecture multi-jeux** : registre `GameModeManager`, façade `GameMode`, sélecteur de
  modes dans le lobby (item boussole). BedWars et SheepWars sont enregistrés côte à côte,
  sans dépendance de l'un à l'autre.
- **Mode SheepWars complet** (`modules.sheepwars`) : files 1v1 → 8v8, compte à rebours,
  distribution de moutons, île centrale neutre, laines magiques, élimination par le vide,
  victoire d'équipe, retour lobby et suppression du monde.
- **10 moutons** aux capacités distinctes (explosif, poison, ralentissant, soigneur,
  enflammé, glace, répulseur, protecteur, foudre, téléporteur), lancement à la main ou à
  l'arc, physique et collisions serveur, rareté et équilibrage par YAML.
- **Maps SheepWars** : génération procédurale par thèmes (îles symétriques, île centrale,
  îles secondaires, laines, pads neutres), validation géométrique et matérielle, templates
  (`sheepwars-maps/`), instanciation en monde isolé `bw_sw_…`, nettoyage des orphelins.
- **Interfaces** : menu principal, files, encyclopédie des moutons, statistiques,
  administration en jeu.
- **Statistiques séparées** avec XP, niveaux, précision, laines et moutons neutres ;
  `/sw stats`, `/sw top`.
- **Replays SheepWars** JSON (lancements, impacts, morts, bonus) et lecture sur scène
  réduite.
- **Resource pack Chiasse** : 10 modèles 3D, 20 textures, 11 sons, `pack_format` 46,
  construction et SHA-1 via `tools/build_resource_pack.py`.
- **Commandes** `/sw` (joueur + admin) et permissions `chiasse.bedwars.sheepwars.*`.
- **Traductions** : 81 clés SheepWars × 6 langues (308 clés au total par langue).
- Documentation : `docs/SHEEPWARS.md`, `SHEEPWARS_ADMIN.md`, `SHEEPWARS_MAPS.md`,
  `SHEEPWARS_RESOURCE_PACK.md`, `GAME_MODES.md`, `IMPLEMENTATION_STATUS.md`, `ROADMAP.md`.

### Corrections

- Sauvegarde des templates SheepWars : le monde est déchargé avant la copie, sinon des
  régions (chunks négatifs) manquaient dans le template — spawn au-dessus du vide détecté
  par le validateur et corrigé.
- Préfixe des mondes SheepWars séparé (`bw_sw_`) pour que le nettoyage des arènes BedWars ne
  supprime pas une instance SheepWars en cours de génération.
- Moutons neutres réellement instanciés au démarrage de la partie.

### Limites

- Aucune vérification avec un client Minecraft : GUI, combat, replays et rendu du pack ne
  sont pas testés en jeu (voir `IMPLEMENTATION_STATUS.md`).
- Génération de maps SheepWars synchrone (2,2–3,5 s).
- Interfaces `GameSession`/`GameArena`/`GameQueue` non extraites dans le Core.

## 1.0.0 — 2026-12-05

Première version publique de ChiasseBedWars.

### Contenu

- **18 modules** activables indépendamment : metrics, progression, challenges, social,
  guildes, mapgen, arenas, replays, rewards, gameplay, party, matchmaking, queues,
  private-games, lobby, training, bugreports, admin.
- **Génération procédurale** de maps : 9 thèmes, 3 variantes, seed déterministe,
  validation automatique (accessibilité spawn → centre, lits, générateurs, symétrie),
  templates, rotation et votes.
- **Gameplay complet** : lits, générateurs, boutique, améliorations, mort subite,
  reconnexion, spectateur, kill effects, animations de victoire.
- **Classement** : MMR, parties de placement, tiers, saisons avec reset doux.
- **Social** : amis, guildes, défis quotidiens et hebdomadaires.
- **Entraînement** : bridge, parkour, PvP, cassage de lit, duels, records.
- **Replays** avec caméra spectateur, favoris et expiration.
- **Bugs** : `/bugreport`, tri par GUI admin, export `bugs-accepted.txt`.
- **Administration** : panneau GUI (parties, arènes, files, mondes, générateurs,
  performance, erreurs, joueurs, bugs), `/bw status`, mode debug.
- **Langues** : français (défaut), anglais, allemand, espagnol, italien, russe ;
  menu `/bw language`, traductions surchargeables (`lang/messages_<code>.yml`).
- **API d'extensions** : `BwApi`, JAR chargés depuis `extensions/`.
- Documentation : architecture, administration, configuration, langues, performances,
  extensions.

### Corrections notables avant publication

- Ponts rasterisés comme segments épais : plus de trous aux angles de 45° (toutes les
  équipes atteignent le centre ; validation 8/8 chemins).
- Génération : préchargement limité aux chunks utiles, `BlockData` réutilisés, écritures
  d'air inutiles supprimées (2 à 6 s au lieu de 13 s + watchdog).

### Limites connues

- Génération sur le thread principal : pré-générer et figer en templates.
- Pas de base de données (stockage JSON, serveur unique).
- Folia non supporté.
- Interactions en jeu (GUI, combat) non testées avec un client Minecraft.
