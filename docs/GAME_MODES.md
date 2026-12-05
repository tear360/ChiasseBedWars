# Architecture multi-jeux

ChiasseBedWars héberge plusieurs modes de jeu derrière une façade commune. Ce document
décrit ce qui est partagé, ce qui est propre à chaque mode, et comment ajouter un troisième
mode sans toucher aux deux premiers.

---

## 1. Ce qui est partagé (Core)

| Domaine | Composant | Utilisé par |
|---|---|---|
| Lobby et mondes | `LobbyService`, `WorldService` | BedWars, SheepWars |
| Profils et stockage | `ProfileStore`, `PlayerProfile`, `JsonFile` | Les deux (blocs de stats séparés) |
| Menus | `menu.Menu`, `MenuManager`, `MenuListener` | Toutes les GUI |
| Langues | `Messages`, `Language`, `lang/messages_<code>.yml` | Tous les textes |
| Permissions | `plugin.yml` | Les deux modes |
| Tâches | `core.Tasks` | Planification des parties |
| Sélecteur de modes | `gamemode.GameModeManager`, `GameModeMenu` | Lobby |
| Social | party, amis, guildes | Files SheepWars (party), menus BedWars |
| Administration | `AdminService`, panneau admin | BedWars (le panneau SheepWars est `/sw`) |
| Replays | Dossier et principe ; formats séparés | BedWars (`replays/`), SheepWars (`sheepwars-replays/`) |

---

## 2. La façade `GameMode`

```java
public interface GameMode {
    String id();                 // "bedwars" / "sheepwars"
    String display();            // nom affiché
    String description();        // texte du sélecteur
    Material icon();             // icône
    boolean available();         // module actif ?
    void openMenu(Player player);
    void quickJoin(Player player);
    void leave(Player player);
    int playing();               // joueurs en partie
    int waiting();               // joueurs en file
}
```

`GameModeManager` conserve les modes dans une `LinkedHashMap` (ordre d'affichage stable),
expose `register`, `unregister`, `find(id)`, `modes()` et `openSelector(player)`.
`GameModeMenu` lit ce registre : il n'a aucune référence à BedWars ni à SheepWars.

Adaptateurs livrés :

- `gamemode.BedWarsGameMode` : délègue à `QueueService`/`GameService` existants (aucun
  changement de comportement) ;
- `sheepwars.SheepWarsGameMode` : délègue au `SheepWarsModule`.

Le lobby ouvre le sélecteur avec l'item boussole (`LobbyItems.QUEUE` →
`GameModeManager.openSelector`). BedWars est accessible en un clic de plus ; son menu de
files est inchangé.

---

## 3. Cycle d'enregistrement

```text
onEnable
 ├─ new GameModeManager(plugin)
 ├─ wireModules()
 │    ├─ … modules BedWars …
 │    └─ new SheepWarsModule(plugin).start()
 │         └─ gamemodes.register(new SheepWarsGameMode(module))
 └─ gamemodes.register(new BedWarsGameMode(plugin))

onDisable
 ├─ modules.stopAll()        → SheepWarsModule.stop() → unregister("sheepwars")
 └─ gamemodes.shutdown()
```

Un mode dont le module est désactivé (`modules.<id>.enabled: false`) n'est pas enregistré :
il n'apparaît pas dans le sélecteur, et `available()` n'est jamais sollicité.

---

## 4. Ce qui est propre à chaque mode

| Domaine | BedWars | SheepWars |
|---|---|---|
| Partie | `Game` (lits, générateurs, boutique) | `SwSession` (îles, moutons, laines) |
| Arène | `model.Arena` | `sheepwars.map.SwArena` |
| Map | `MapGenerator` + `MapValidator` | `SwMapGenerator` + `SwMapValidator` |
| Stockage des maps | `maps/<nom>/` | `sheepwars-maps/<nom>/` |
| Files | `QueueService` (SOLO/DUO/TRIO/SQUAD, classé) | `SwQueues` (1v1, 2v2, 3v3, 4v4, 5v5, 8v8 ; classique) |
| Statistiques | `PlayerStats` + `RatedData` | `SwStats` (champ `sheepwars`) |
| Replays | `ReplayService` (instantanés) | `SwReplays` (événements JSON) |
| Interfaces | menus BedWars | `SwMenu`, `SwSheepMenu`, `SwStatsMenu`, `SwAdminMenu` |
| Fin de partie | `VictoryService`, podium | titres, sons, feu d'artifice, stats |

Aucune classe SheepWars n'importe une classe de jeu BedWars, et inversement. Le seul point
de contact est le registre de modes et les services du Core.

### État actuel de la factorisation

Seule la façade `GameMode` est réellement commune. Les interfaces `GameSession`,
`GameArena`, `GameQueue`, `GamePlayer` et `GameStatistics` existent **conceptuellement**
dans chaque mode mais ne sont pas encore extraites dans le Core : BedWars et SheepWars ont
chacun leurs classes. C'est volontaire pour cette version (ne rien casser côté BedWars) ;
l'extraction est un chantier identifié dans [ROADMAP.md](../ROADMAP.md).

---

## 5. Ajouter un troisième mode

1. Créer un package `fr.chiasse.bedwars.<mode>` avec un `Module` (`id()` = nom du mode) :
   `start()` démarre les services, `stop()` nettoie parties, mondes et tâches.
2. Implémenter `GameMode` dans une classe dédiée (délégation au module).
3. Ajouter `modules.<mode>.enabled` dans `config.yml` et les fichiers de configuration du
   mode (séparés du `config.yml` global).
4. Enregistrer le mode dans `SheepWarsModule`-style : `plugin.gamemodes().register(...)`
   à la fin de `start()`, `unregister(...)` dans `stop()`.
5. Ajouter la commande dans `plugin.yml` + un exécuteur enregistré dans
   `CommandRegistrar`, avec ses permissions.
6. Réutiliser : `ProfileStore` (nouveau bloc de stats), `Menu`, `Messages` (nouvelles clés
   `mymode.*` avec défauts enregistrés), `WorldService` (monde `bw_<mode>_…`), `Tasks`.
7. Isoler les données : chaque mode possède son dossier de maps, ses replays, ses fichiers.
8. Tests minimum : démarrage, génération/validation d'une map, simulation serveur d'une
   partie sans joueur, absence d'exception au `/reload`.

Règles à respecter :

- un mode ne dépend jamais d'un autre mode ;
- les parties de deux modes ne partagent jamais un monde ;
- les effets d'un mode ne filtrant que ses propres joueurs ;
- les noms de mondes préfixés (`bw_sw_`, `bw_arena_`) pour que les nettoyages ne se
  marchent pas dessus.
