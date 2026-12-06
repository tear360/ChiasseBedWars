# Configuration (`config.yml`)

`config.yml` est créé au premier lancement. Les valeurs ci-dessous sont les valeurs par
défaut. Un redémarrage est nécessaire après modification : les modules lisent leur
configuration au démarrage.

---

## Général

| Clé | Défaut | Description |
|---|---|---|
| `debug` | `false` | Journalisation détaillée |
| `language` | `fr` | Langue par défaut : `fr`, `en`, `de`, `es`, `it`, `ru` (voir [LANGUAGES.md](LANGUAGES.md)) |

---

## `modules`

Un bloc par module. `enabled: false` désactive complètement le module (commandes
concernées → « fonctionnalité désactivée »).

```yaml
modules:
  lobby: { enabled: true }
  mapgen: { enabled: true }
  arenas: { enabled: true }
  queues: { enabled: true }
  matchmaking: { enabled: true }
  party: { enabled: true }
  private-games: { enabled: true }
  gameplay: { enabled: true }
  scoreboard: { enabled: true }
  tablist: { enabled: true }
  rewards: { enabled: true }
  progression: { enabled: true }
  challenges: { enabled: true }
  social: { enabled: true }
  guilds: { enabled: true }
  training: { enabled: true }
  replays: { enabled: true }
  events: { enabled: true }
  rated: { enabled: true }
  bugreports: { enabled: true }
  metrics: { enabled: true }
  api: { enabled: true }
  sheepwars: { enabled: true }
```

> Les modules réellement démarrés sont journalisés au boot
> (« 19 modules actifs » par défaut) et visibles dans `/bw status`.
> Les réglages SheepWars ont leurs propres fichiers : `sheepwars.yml`,
> `sheep-types.yml`, `sheep-maps.yml`, `resource-pack.yml`
> (voir `docs/SHEEPWARS.md` et `docs/SHEEPWARS_ADMIN.md`).
> `scoreboard`, `tablist`, `events`, `rated` et `api` sont des sous-systèmes activés par
> les modules `gameplay`, `rewards`, `progression` et la façade interne.

---

## `gameplay`

| Clé | Défaut | Description |
|---|---|---|
| `min-players` | `2` | Joueurs minimum pour démarrer |
| `starting-countdown-seconds` | `20` | Compte à rebours de départ |
| `respawn-seconds` | `5` | Délai de réapparition |
| `respawn-invulnerability-seconds` | `2` | Invulnérabilité après respawn |
| `max-game-minutes` | `45` | Durée maximale d'une partie |
| `deathmatch-minutes` | `20` | Moment de passage en mort subite |
| `auto-destroy-beds-minutes` | `0` | Destruction auto des lits (0 = désactivé) |
| `keep-inventory-on-death` | `true` | Conserver l'inventaire à la mort |
| `friendly-fire` | `false` | Dégâts entre coéquipiers |
| `void-kill-y` | `0` | Altitude considérée comme vide |
| `max-build-height` | `200` | Hauteur de construction maximale |
| `protection-radius` | `26` | Rayon de protection autour du spawn d'équipe |
| `team-island-radius` | `20` | Rayon d'île d'équipe utilisé par les placements |
| `center-radius` | `24` | Rayon de l'île centrale |

### `gameplay.generator`

| Clé | Défaut | Description |
|---|---|---|
| `iron-seconds` | `2.0` | Intervalle de production du fer |
| `gold-seconds` | `8.0` | Intervalle de production de l'or |
| `diamond-seconds` | `30.0` | Intervalle de production du diamant |
| `emerald-seconds` | `60.0` | Intervalle de production de l'émeraude |
| `max-per-type` | `48` | Limite d'objets par générateur |

### `gameplay.shop` / `gameplay.upgrades`

| Clé | Défaut | Description |
|---|---|---|
| `shop.rows` | `5` | Taille du menu boutique |
| `upgrades.max-tier` | `3` | Niveau maximal des améliorations d'équipe |

### `gameplay.deathmatch`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Active la mort subite |
| `sudden-death-damage` | `2.0` | Dégâts par intervalle en mort subite |

---

## `queue`

| Clé | Défaut | Description |
|---|---|---|
| `countdown-seconds` | `15` | Compte à rebours une fois la file complète |
| `min-players` | `2` | Minimum de joueurs pour lancer |
| `max-search-seconds` | `180` | Recherche maximale avant abandon |
| `leave-penalty-seconds` | `30` | Pénalité après avoir quitté une file |
| `modes` | `[SOLO, DUO, TRIO, SQUAD]` | Modes ouverts |

---

## `matchmaking`

```yaml
matchmaking:
  rated:
    enabled: true
    placement-games: 5      # parties de placement
    elo-k: 32               # facteur K du MMR
    window-start: 80        # fenêtre initiale de recherche (points)
    window-max: 600         # fenêtre maximale
    window-grow-per-second: 15
    queue-timeout-seconds: 300
  classic:
    enabled: true
    party-balancing: true   # répartit les membres d'une party
```

---

## `rated`

```yaml
rated:
  season-length-days: 60
  soft-reset-factor: 0.5    # 0,5 = on garde 50 % de l'écart à 1000
  starting-rating: 1000
  tiers:
    BRONZE: 0
    ARGENT: 900
    OR: 1050
    PLATINE: 1200
    DIAMANT: 1350
    EMERAUDE: 1500
    MAITRE: 1650
    GRAND_MAITRE: 1800
```

---

## `mapgen`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Module de génération |
| `default-theme` | `MEDIEVAL` | Thème par défaut |
| `variants-per-theme` | `3` | Variantes de forme par thème |
| `center-radius` | `22` | Rayon de l'île centrale |
| `island-radius` | `18` | Rayon des îles d'équipe |
| `island-distance` | `68` | Distance centre → île |
| `island-height` | `70` | Altitude du sol des îles |
| `bed-platform-radius` | `7` | Rayon de la plateforme de lit |
| `max-generation-ms` | `3000` | Seuil indicatif de durée de génération |
| `templates-dir` | `maps` | Sous-dossier des templates |

### `mapgen.rotation`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Rotation automatique |
| `avoid-last` | `3` | Nombre de dernières maps à éviter |

### `mapgen.validation`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Validation automatique |
| `min-center-path` | `false` | Ignoré : les îles sont séparées du centre par le vide |
| `max-team-distance-diff` | `8` | Écart maximal de distance au centre entre équipes |
| `require-beds` | `true` | Exige des lits valides |
| `require-generators` | `true` | Exige les générateurs fer/or et diamant/émeraude |
| `fail-on-warning` | `false` | Rejette aussi en cas d'avertissement |

---

## `lobby`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Module lobby |
| `world` | `bw_lobby` | Nom du monde du lobby |
| `build-on-start` | `true` | Construit le lobby au démarrage |
| `spawn.x/y/z/yaw/pitch` | `0.5 / 66.0 / 0.5 / 0 / 0` | Point d'apparition |
| `void-y` | `40` | Altitude de chute = retour au spawn |

### `lobby.parkour`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Parkour du lobby |
| `reward-coins` | `50` | Pièces à l'arrivée |

### `lobby.daily-rewards`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Récompense de connexion quotidienne |
| `coins` | `100` | Pièces |
| `xp` | `250` | XP |

### `lobby.npcs`

Active/désactive les PNJ du lobby : `solo`, `duo`, `trio`, `squad`, `private`,
`leaderboard`, `cosmetics`, `stats`, `training`, `guild`.

---

## `replays`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Module replays |
| `snapshot-interval-ticks` | `20` | Fréquence d'instantané |
| `max-size-mb` | `512` | Taille totale maximale du dossier |
| `max-replay-mb` | `8` | Taille maximale d'un replay |
| `expire-days` | `14` | Expiration |
| `async-save` | `true` | Sauvegarde asynchrone |
| `compress` | `true` | Compression gzip |
| `disable-below-free-memory-mb` | `400` | Désactive l'enregistrement si mémoire libre faible |

---

## `training`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Module entraînement |
| `bridge-length` | `24` | Longueur du pont d'entraînement |
| `bridge-time-seconds` | `120` | Temps limite bridge |
| `parkour-time-seconds` | `180` | Temps limite parkour |
| `duel-duration-seconds` | `120` | Durée d'un duel |
| `leaderboard-size` | `10` | Taille des classements |

---

## `challenges`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Module défis |
| `daily-count` | `3` | Défis quotidiens |
| `weekly-count` | `2` | Défis hebdomadaires |
| `reset-hour` | `4` | Heure de réinitialisation |
| `timezone` | `Europe/Paris` | Fuseau de référence |

---

## `social`

| Clé | Défaut | Description |
|---|---|---|
| `friends.max` | `100` | Amis maximum |
| `guilds.create-cost` | `500` | Coût de création d'une guilde (pièces) |
| `guilds.max-members` | `40` | Membres maximum |

---

## `bugs`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Module signalements |
| `cooldown-seconds` | `45` | Anti-spam entre deux rapports |
| `min-length` | `8` | Longueur minimale du message |
| `max-length` | `900` | Longueur maximale |
| `max-open-per-player` | `5` | Rapports ouverts maximum par joueur |
| `accepted-file` | `bugs-accepted.txt` | Fichier texte des bugs acceptés |
| `keep-rejected-days` | `30` | Conservation des bugs refusés |

---

## `cosmetics`

| Clé | Défaut | Description |
|---|---|---|
| `default-kill-effect` | `NONE` | Effet d'élimination par défaut |
| `default-victory-animation` | `PARTICLES` | Animation de victoire par défaut |
| `kill-effects-enabled` | `true` | Active les kill effects |

---

## `metrics`

| Clé | Défaut | Description |
|---|---|---|
| `enabled` | `true` | Métriques internes |
| `log-interval-seconds` | `60` | Intervalle de journalisation |
| `error-alert-threshold` | `5` | Seuil d'erreurs pour alerte |
| `error-alert-window-seconds` | `60` | Fenêtre de comptage |
| `structured-log` | `true` | Écrit `logs/events.jsonl` |
