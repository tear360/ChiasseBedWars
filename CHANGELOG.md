# Journal des versions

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
