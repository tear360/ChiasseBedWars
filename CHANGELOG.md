# Journal des versions

## 2.0.2 — 2026-12-06

### Modifié

- **Départ du parcours du lobby** : le point de départ est maintenant matérialisé par une
  **plaque de pression dorée** posée sur un socle lumineux, bien visible depuis le lobby.
  Le chrono démarre lorsque le joueur marche sur la plaque ; un repli par proximité reste
  actif pour les lobbys qui n'ont pas encore été reconstruits.
- Textes d'aide du parcours mis à jour dans les six langues.

## 2.0.1 — 2026-12-06

### Corrigé

- **Générateurs BedWars** : les générateurs de fer et d'or des équipes sont maintenant
  chargés par la partie (ils étaient stockés dans `ArenaTeam.generators` et jamais lus) ;
  les générateurs diamant/émeraude du centre sont vérifiés et complétés si absents.
- **Villageois** : les villageois **Boutique** et **Améliorations** apparaissent près du
  spawn de chaque équipe et ouvrent les menus au clic droit (les ennemis ne peuvent pas
  les utiliser).
- **Scoreboard** : les codes couleur sont traduits (plus de `&7&m---` affiché en clair) et
  les lignes sont rendues via des équipes de scoreboard stables, ce qui supprime les
  lignes fantômes lors des mises à jour.
- **Construction** : poser des blocs dans le spawn ennemi est de nouveau autorisé.
- **Maps générées** : plus aucun pont entre les îles d'équipe et l'île centrale ; les maps
  générées par une ancienne version sont ignorées puis régénérées automatiquement.

## 2.0.0 — 2026-12-06

### Plateforme deux mini-jeux

- Le plugin devient **ChiasseGames** et n'est plus centré sur le BedWars : BedWars et
  SheepWars sont les deux modes d'une même plateforme, servis par un seul JAR.
- Nouvelle commande hub **`/games`** (alias `jeux`, `play`, `minigames`) : menu des modes,
  `list` (joueurs en jeu et en file), `join <bedwars|sheepwars>` et `leave`.
- Nouveau préfixe de chat `[ChiasseGames]`, titre du lobby, sous-titre d'accueil et titres
  de menus mis à jour ; textes traduits dans les six langues.
- **Migration automatique** : au premier démarrage, `plugins/ChiasseBedWars` est copié vers
  `plugins/ChiasseGames` (sans écrasement). Le nom du plugin devient `ChiasseGames`, la
  version passe à 2.0.0 et le JAR est produit sous `ChiasseGames-2.0.0.jar`.
- Les commandes `/bw` et `/sw` restent les commandes de leur mode ; l'espace de permissions
  `chiasse.bedwars.*` est conservé pour ne pas casser les configurations existantes.

### Corrigé

- `/games join bedwars` rejoint directement la file Solo (au lieu d'ouvrir le menu).
- Les messages d'aide de `/games` affichent le texte traduit et non la clé `games.usage`.

## 1.2.0 — 2026-12-06

### Compatibilité

- Cible **Paper 26.2** : compilation contre `paper-api` 26.2 (build 135), `api-version: '26.2'`,
  build avec JDK 25. Adaptations API 26.2 : `Material.CHAIN` → `Material.IRON_CHAIN` et
  `ClickEvent.openFile(...)` (Adventure 5).

### Nouveau

- **Sous-titre de file** : en rejoignant une file, un titre rappelle le mode de jeu et le
  nombre de joueurs (BedWars : mode + variante ; SheepWars : format `1v1`…`8v8`), et le
  compteur se met à jour quand un joueur rejoint ou quitte.
- **Bot de test** : `tools/mcbot` (client headless 26.2) pour tester le plugin en jeu
  (chat, titres, tablist, commandes, menus) ; documentation dans `docs/TEST_BOT.md`.
- **Rangs et permissions** : `ranks.yml` définit des rangs (préfixe de tablist, poids,
  permissions Bukkit), attribués avec `/rank set <joueur> <rang>` et stockés dans le profil
  du joueur. Rangs fournis : `default`, `vip`, `media`, `mvp`, `admin`. `/rank list`, `/rank
  info [joueur]` et `/rank reload` complètent la commande ; les permissions sont appliquées
  à chaque connexion via des `PermissionAttachment`, donc `hasPermission()` fonctionne sans
  plugin externe. Documentation : `docs/RANKS.md`.

### Corrigé

- Les codes couleur passés en paramètre de message (`&a`, `&7`…) ne s'affichent plus en
  clair (« Recherche lancée : &aSolo », « (defaut) »).
- `/bw leave` en file d'attente affiche « Tu as quitté la file d'attente » au lieu de
  « Tu as quitté la partie ».
- Titre du menu des modes : la clé `modes.title` manquante est enregistrée par défaut.

## 1.1.3 — 2026-12-06

Compatibilité Paper 26.2 (Minecraft 26.2) : les arènes BedWars et les maps SheepWars se
génèrent à nouveau.

### Corrigé

- **Mondes d'arène impossibles à créer** : `WorldCreator.keepSpawnInMemory` a été supprimé de
  l'API Paper en 26.1. L'appel levait un `NoSuchMethodError` avalé par la création de monde,
  d'où « Impossible de préparer une arène » en BedWars, une file SheepWars sans map et le
  monde d'entraînement indisponible. L'appel est retiré (les spawn chunks n'existent plus
  depuis 1.21.9, il ne servait plus à rien).
- **Nouveaux mondes au mauvais endroit** : depuis 26.1 Paper range les mondes de plugin dans
  `world/dimensions/minecraft/`. Les copies de maps (templates BedWars, arènes SheepWars) et
  les suppressions passaient encore par `getWorldContainer()/nom`. Le dossier est maintenant
  résolu via `World#getWorldFolder()` et, pour un monde neuf, au chemin de dimensions de la
  version courante.
- **File SheepWars** : elle ne relance plus une génération à chaque seconde quand aucune map
  n'est disponible (nouvelle tentative après 5 s) et journalise la raison.
- **Diagnostic arène** : quand aucune arène n'est disponible, le rapport de validation de la
  dernière génération est écrit dans la console.
- **Resource pack** : `pack.mcmeta` déclare une plage de formats (46 → 999) au lieu du seul
  format 1.21.4 ; Minecraft 26.2 (format 88) ne rejette donc plus le pack. Le script de build
  vérifie que 46 et 88 sont couverts.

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
