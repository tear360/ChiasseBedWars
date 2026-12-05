# API d'extensions

Le plugin expose une API publique (`fr.chiasse.bedwars.api`) permettant d'ajouter des
fonctionnalités dans des JAR séparés, sans modifier le plugin.

---

## 1. Où et comment sont chargées les extensions

- Dossier : `plugins/ChiasseBedWars/extensions/*.jar`
- Descripteur obligatoire dans le JAR : `META-INF/chiasse-extension.properties`

```properties
main=fr.example.monextension.MonExtension
name=MonExtension
version=1.0
```

- `main` : classe publique, constructeur sans argument, implémentant `BwExtension`.
- `name` / `version` : affichés dans les logs.
- Chargement au démarrage du plugin, après le démarrage de tous les modules.
- Un JAR invalide est ignoré avec un message clair ; les autres extensions continuent de
  charger. Le compte est journalisé : `Extensions chargées : 1/1`.
- `onDisable()` est appelé à l'arrêt du plugin.

---

## 2. Point d'entrée

```java
package fr.example.monextension;

import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.api.BwExtension;

import java.util.List;

public final class MonExtension implements BwExtension {

    @Override
    public String name() {
        return "MonExtension";
    }

    @Override
    public String version() {
        return "1.0";
    }

    @Override
    public List<String> depends() {
        return List.of(); // noms d'autres extensions à charger avant celle-ci
    }

    @Override
    public void onEnable(BwApi api) {
        api.plugin().getLogger().info("MonExtension active");
    }

    @Override
    public void onDisable() {
    }
}
```

### Compilation

Compilez contre le JAR du plugin (ou l'artefact `paper-api` + le JAR) et **n'embarquez pas**
`fr.chiasse.bedwars` dans votre JAR :

```bash
javac -cp ChiasseBedWars-1.0.0.jar -d build src/fr/example/monextension/*.java
```

Créez le JAR avec le descripteur :

```text
mon-extension.jar
├── META-INF/chiasse-extension.properties
└── fr/example/monextension/MonExtension.class
```

---

## 3. La façade `BwApi`

| Méthode | Service | Usage |
|---|---|---|
| `plugin()` | `ChiasseBedWars` | Accès Bukkit/logger/plugin |
| `config()` | `BwConfig` | Lecture de la configuration |
| `messages()` | `Messages` | Messages localisés |
| `tasks()` | `Tasks` | Planification sync/async |
| `profiles()` | `ProfileStore` | Profils joueurs |
| `menus()` | `MenuManager` | Ouverture de GUI |
| `arenas()` | `ArenaService` | Arènes, mondes, instanciation |
| `maps()` | `MapService` | Génération, validation, templates |
| `queues()` | `QueueService` | Files d'attente |
| `games()` | `GameService` | Parties actives (`active()`, `byPlayer()`, `stop()`) |
| `parties()` | `PartyService` | Parties de joueurs |
| `stats()` | `StatsService` | Statistiques, classements, saison |
| `social()` | `SocialService` | Amis |
| `replays()` | `ReplayService` | Replays |
| `bugs()` | `BugService` | Signalements |
| `metrics()` | `MetricsService` | Métriques, erreurs |
| `killEffects()` | `KillEffectService` | Effets d'élimination |
| `cosmetics()` | `CosmeticsService` | Cosmétiques |
| `victory()` | `VictoryService` | Animations de victoire |
| `challenges()` | `ChallengeService` | Défis |
| `training()` | `TrainingService` | Entraînement |
| `admin()` | `AdminService` | Panneau admin |
| `lobby()` | `LobbyService` | Lobby |
| `extensions()` | `ExtensionManager` | Extensions chargées |
| `moduleEnabled(String)` | `boolean` | Module actif et démarré |

Un service peut être `null` si son module est désactivé ou a échoué au démarrage :
testez toujours avant usage.

---

## 4. Exemples

### 4.1 Lister les parties en cours

```java
api.games().active().forEach(game -> {
    api.plugin().getLogger().info(game.id() + " → " + game.state());
});
```

### 4.2 Lire les statistiques d'un joueur

```java
PlayerProfile profile = api.stats().profile(uuid);
int wins = profile.stats.wins;
int rating = profile.rated.rating;
```

### 4.3 Créer un rapport de bug programmatique

```java
BugReport report = api.bugs().submit(
        uuid, playerName, "Le générateur d'or ne produit plus", "contexte");
api.bugs().setStatus(report.id, BugReport.Status.ACCEPTED, "MonExtension", "confirmé");
```

### 4.4 Générer et valider une map

```java
Arena arena = api.maps().generateRandom(ThemeId.MEDIEVAL, GameModeType.SOLO);
if (arena != null && api.maps().validate(arena)) {
    api.maps().saveTemplate("medieval-solo", arena);
}
```

### 4.5 Écouter les événements du plugin

```java
api.plugin().getServer().getPluginManager().registerEvents(
        new Listener() {
            @EventHandler
            public void onGameEnd(GameEndEvent event) { /* ... */ }
        },
        api.plugin());
```

Les événements sont dans `fr.chiasse.bedwars.api.event`.

---

## 5. Bonnes pratiques

- Ne bloquez pas le thread principal : utilisez `api.tasks()` pour différer ou passer en
  asynchrone, et revenez sur le thread Bukkit pour toute manipulation de monde/joueur.
- Les blocs ne se posent que sur le thread principal.
- Ne modifiez pas les fichiers de données pendant que le serveur tourne : passez par les
  services (`bugs()`, `stats()`, `maps()`) qui gèrent la concurrence.
- Respectez les permissions du plugin pour toute commande que vous ajoutez.
- Versionnez votre API cible : le contrat actuel est la version `1.0.0` du plugin.
