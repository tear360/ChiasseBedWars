# Journal des versions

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
