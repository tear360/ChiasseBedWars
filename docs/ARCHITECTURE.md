# Architecture

Ce document décrit l'organisation interne du plugin, l'ordre de démarrage, le flux d'une
partie et les points d'extension.

---

## 1. Principes

1. **Aucune dépendance circulaire entre packages.** Les modules ne se parlent pas
   directement : ils passent par la façade `BwApi` (`fr.chiasse.bedwars.api`) ou par les
   événements Bukkit du plugin (`api.event`).
2. **Modules indépendants.** Chaque fonctionnalité est un `Module` avec un identifiant
   correspondant à `modules.<id>.enabled`. Un module désactivé n'enregistre ni commande
   ni listener et ne fournit pas son service (`api.<service>()` renvoie `null`).
3. **Pas de dépendance externe.** Gson est fourni par Paper ; le JAR ne contient que le
   plugin.
4. **Échecs isolés.** Le démarrage d'un module ne doit jamais empêcher les autres de
   démarrer : `ModuleManager.start(module)` capture les exceptions, journalise et renvoie
   `false`.

---

## 2. Composants centraux

| Composant | Rôle |
|---|---|
| `ChiasseBedWars` | Classe principale : charge la configuration, crée la façade `CoreApi`, démarre les modules dans l'ordre, enregistre commandes et listeners, vide les profils à l'arrêt |
| `core.Module` / `core.ModuleManager` | Cycle de vie (`start`/`stop`), identifiants, état |
| `core.BwConfig` | Lecture typée de `config.yml` (`bool`, `integer`, `double`, `string`, listes) |
| `core.Messages` | Messages localisés : 6 langues, résolution par joueur, repli sur le français |
| `i18n.Language` / `i18n.LanguageMenu` | Langues disponibles, menu de sélection, choix enregistré dans le profil |
| `core.Tasks` | Planification Bukkit centralisée (sync, différé, répété, async) |
| `services.CoreApi` | Implémentation de `BwApi` : références vers chaque service, injectées au fil du démarrage |
| `services.Services` | Localisateur statique (`Services.api()`) utilisé par les commandes |
| `services.ExtensionManagerImpl` | Chargement des extensions (`extensions/*.jar`) |
| `data.ProfileStore` | Profils joueurs, chargement/sauvegarde JSON atomique et asynchrone |
| `menu.Menu` / `MenuListener` / `MenuManager` | Framework de GUI (inventaires, clics, fermeture) |
| `gamemode.GameModeManager` | Registre des modes de jeu, ID/alias, sélecteur du lobby (`GameModeMenu`) |
| `gamemode.GameMode` | Façade d'un mode : id, nom, item, permission, état, entrée (`join`) |
| `gamemode.BedWarsGameMode` | Adaptateur BedWars : délègue aux `QueueService`/`QueueMenu` existants, sans les modifier |
| `sheepwars.SheepWarsModule` | Module `sheepwars` : config, moutons, arenas, parties, menus, commandes, resource pack |

---

## 3. Ordre de démarrage

```text
onEnable
 ├─ configuration, messages, tâches, profils, menus
 ├─ wireModules() : dans cet ordre
 │    sheepwars → metrics → progression → challenges → social → guilds
 │    mapgen → arenas → replays → rewards → gameplay
 │    party → matchmaking → queues → private-games
 │    lobby → training → bugreports → admin
 ├─ gamemodes : BedWars puis SheepWars (sélecteur du lobby)
 ├─ CommandRegistrar (commandes déclarées dans plugin.yml)
 ├─ listeners globaux
 └─ extensions.loadAll()

onDisable
 ├─ extensions.unloadAll()
 ├─ modules (ordre inverse)
 ├─ sauvegarde des profils (flush)
 └─ arrêt des tâches
```

Chaque module reçoit la façade `BwApi` et publie son service dans `CoreApi` s'il démarre.
Les modules suivants peuvent donc compter sur la présence des précédents ; l'absence d'un
service (module désactivé ou en échec) est toujours testée avant usage.

---

## 4. Flux d'une partie

```text
Joueur
  │ /bw join <mode> [classé]
  ▼
QueueService  ──►  MatchmakingService  ──►  ArenaService
  file par mode      équilibrage/MMR         choix de l'arène :
                                            1. arène demandée
                                            2. template sauvegardé
                                            3. arène enregistrée du bon mode
                                            4. génération procédurale
  ▼
GameService (gameplay)
  téléportation → compte à rebours → protection de spawn
  générateurs → boutique → améliorations → lits → respawn → mort subite
  │
  ├─ ReplayService (instantanés périodiques)
  ├─ MetricsService (événements, erreurs)
  ▼
fin de partie
  ├─ VictoryService (écran de victoire, podium, animations)
  ├─ StatsService (statistiques, XP, pièces, MMR)
  ├─ ChallengeService (progression des défis)
  └─ ReplayService (clôture du replay)
  ▼
retour au lobby
```

---

## 5. Arènes et mondes

- `Arena` décrit tout ce dont le gameplay a besoin : monde, bounds, centre, spectateur,
  équipes (spawn, lit, générateurs, rayon de boutique), générateurs centraux, mode, thème,
  seed, variante, métadonnées.
- `ArenaService` gère le cycle de vie : création, réservation (une arène ne sert qu'à une
  partie à la fois), instanciation (copie du monde pour les templates), libération,
  suppression, nettoyage des mondes orphelins.
- `WorldService` crée les mondes vides (`EmptyChunkGenerator`), copie/supprime les dossiers
  de monde, configure les gamerules et fournit `place(...)` pour la pose de blocs sans
  physique.
- `MapService` génère et valide les maps, gère les templates, la rotation et les votes.

---

## 6. Données

- `JsonFile` : lecture/écriture atomique (écriture dans un fichier temporaire puis
  remplacement), tolérante aux fichiers absents ou corrompus.
- `ProfileStore` : cache mémoire des `PlayerProfile`, chargement à la demande,
  sauvegarde asynchrone et `flush()` à l'arrêt.
- `PlayerProfile` regroupe `PlayerStats`, `RatedData`, `Cosmetics`, `PlayerSettings`.
- Les autres modules ont leurs propres fichiers (`arenas/`, `maps/`, `guilds/`,
  `replays/`, `bugs/`, `season.json`, `map-rotation.json`, `map-votes.json`,
  `lobby-state.yml`).

---

## 7. Événements

`api.event` contient les événements du plugin (génération de map, démarrage/fin de partie,
victoire, signalement de bug, etc.). Ils sont émis sur le thread Bukkit approprié
(`Bukkit.isPrimaryThread()` vérifié avant de planifier).

---

## 8. Extensions

- `ExtensionManagerImpl` parcourt `plugins/ChiasseBedWars/extensions/*.jar`, lit
  `META-INF/chiasse-extension.properties` (`main`, `name`, `version`), instancie la classe
  et appelle `onEnable(BwApi)`.
- Un JAR invalide est ignoré avec un message clair ; les autres extensions continuent de
  se charger.
- `onDisable()` est appelé au déchargement du plugin.

Voir [EXTENSIONS.md](EXTENSIONS.md).

---

## 9. Langues

- `Messages` charge `lang/messages_<code>.yml` (embarqué puis surcharge du dossier de
données) pour chaque langue de `Language` (fr, en, de, es, it, ru).
- Chaque envoi résout la langue du destinataire (`PlayerProfile.settings.language`), sinon
la langue par défaut de `config.yml`.
- Une clé absente d'une traduction retombe sur le français, puis sur les défauts
enregistrés par les modules : aucun message manquant à l'écran.
- Le français reste la langue de référence : `lang/messages_fr.yml` est généré depuis le
code par `tools/extract_messages.py`.

Détails : [LANGUAGES.md](LANGUAGES.md).

## 10. Performance

- Aucune boucle par tick sur les joueurs hors besoin : scoreboard/tablist mis à jour par
  intervalle configurable.
- Générateurs et tâches planifiés via `Tasks` ; les calculs lourds (sauvegarde, export de
  bugs, écriture de replays) sont asynchrones.
- Génération de maps : préchargement ciblé des chunks réellement utilisés, pose de blocs
  par lots avec `BlockData` réutilisés, timings journalisés par étape.
- Métriques internes (`metrics.log-interval-seconds`), alertes si le nombre d'erreurs
  dépasse un seuil dans une fenêtre donnée.

---

## 11. Tests et vérification

Il n'y a pas de suite de tests automatisés dans ce dépôt : la validation se fait par
compilation Maven (`mvn -B -DskipTests package`) et par exécution du JAR sur un serveur
Paper de test (démarrage, `/bw status`, génération/validation de maps, pipeline de bugs,
chargement d'extensions). Les interactions nécessitant un client Minecraft ne sont pas
couvertes automatiquement.
