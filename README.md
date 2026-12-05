# ChiasseBedWars

**Plugin BedWars complet pour Paper 1.21.4** : maps procédurales validées automatiquement,
lobby vivant, files et matchmaking classé, fin de partie spectaculaire, replays, défis,
amis/guildes, entraînement, administration en jeu, API d'extensions et **6 langues**.

Un seul JAR, aucune dépendance externe, aucun serveur de base de données à installer :
tout est stocké en JSON dans le dossier du plugin.

[![Dernière version](https://img.shields.io/github/v/release/tear360/ChiasseBedWars?label=t%C3%A9l%C3%A9charger)](https://github.com/tear360/ChiasseBedWars/releases/latest)
[![Paper](https://img.shields.io/badge/Paper-1.21.4-blue)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-21-orange)](https://adoptium.net)

---

## Téléchargement

Récupérez `ChiasseBedWars-1.0.0.jar` dans la [dernière release](https://github.com/tear360/ChiasseBedWars/releases/latest).

| Prérequis | Version |
|---|---|
| Serveur | **Paper 1.21.4** (testé build 232) |
| Java | **21** |
| Base de données | aucune |

```text
plugins/
└── ChiasseBedWars-1.0.0.jar
```

1. Copier le JAR dans `plugins/`.
2. Redémarrer le serveur.
3. Vérifier avec `/bw status` (modules, TPS, mondes, mémoire).
4. Générer quelques maps et les figer en templates (voir ci-dessous).

---

## Fonctionnalités

- **Maps procédurales** — 9 thèmes (médiéval, futuriste, nature, volcanique, céleste,
  industriel, désertique, aquatique, spatial), 3 variantes de forme, génération déterministe
  par seed, **validation automatique** (spawns, lits, générateurs, accessibilité du centre,
  symétrie des îles), templates réutilisables, rotation et votes.
- **Boucle de jeu** — files par mode, matchmaking classé (MMR, placement, fenêtre
  évolutive), parties, parties privées, reconnexion, spectateur, anti-stomp.
- **Gameplay** — lits, générateurs fer/or/diamant/émeraude, boutique, améliorations,
  mort subite, protection de spawn, kill effects et animations de victoire.
- **Progression** — statistiques complètes, niveaux, pièces, classements, saisons classées.
- **Social** — amis, guildes (rôles, invitations, top), défis quotidiens/hebdomadaires.
- **Entraînement** — bridge, parkour, PvP, cassage de lit, duels, records.
- **Replays** — enregistrement périodique, lecture avec caméra spectateur, favoris,
  expiration et limites de taille.
- **Signalement de bugs** — `/bugreport`, tri par GUI admin et export texte des bugs
  acceptés.
- **Administration** — panneau GUI complet (parties, arènes, files, mondes, générateurs,
  performance, erreurs, joueurs, bugs).
- **Langues** — français (défaut), anglais, allemand, espagnol, italien, russe ; choix par
  joueur et traductions surchargeables.
- **API d'extensions** — services exposés via `BwApi`, JAR chargés depuis
  `plugins/ChiasseBedWars/extensions/`.

---

## Commandes

| Commande | Description |
|---|---|
| `/bw join <solo\|duo\|trio\|squad> [classé]` | Rejoindre une file |
| `/bw leave` | Quitter la file ou la partie |
| `/bw vote [thème]` | Voter pour la prochaine map |
| `/bw stats [joueur]` · `/bw top [wins\|kills\|beds\|rating]` | Statistiques et classements |
| `/bw party …` · `/bw guild …` · `/friend …` | Social |
| `/bw challenges` · `/bw cosmetics` · `/bw season` | Défis, cosmétiques, saison |
| `/bw train …` · `/bw replay …` · `/bw private` | Entraînement, replays, parties privées |
| `/bw language [fr\|en\|de\|es\|it\|ru]` | Choisir sa langue (menu sans argument) |
| `/bugreport <description>` | Signaler un bug |

Commandes d'administration (`chiasse.bedwars.admin`) : `/bw admin`, `/bw status`,
`/bw debug`, `/bw bugs`, `/bw arena …`, `/bw map …`.

---

## Maps : générer puis figer en template

```text
/bw map generate medieval solo     # génère et valide une arène 8 équipes
/bw map validate <arène>           # rapport détaillé (chemins, distances)
/bw map save <nom> <arène>         # fige l'arène en template réutilisable
```

En jeu, les parties utilisent en priorité les templates (copie de monde, aucune
régénération). La génération procédurale prend 2 à 6 secondes sur le thread principal :
à lancer hors heures de pointe. Les options pour la sortir du tick courant sont décrites
dans [docs/PERFORMANCE.md](docs/PERFORMANCE.md).

---

## Langues

Six langues livrées : `fr` (défaut), `en`, `de`, `es`, `it`, `ru`.

```yaml
# config.yml
language: fr
```

```text
/bw language        # menu de sélection
/bw language en     # changement direct, enregistré dans le profil
```

Les fichiers `plugins/ChiasseBedWars/lang/messages_<code>.yml` peuvent être édités sans
recompiler ; une clé non traduite retombe sur le français. Guide complet :
[docs/LANGUAGES.md](docs/LANGUAGES.md).

---

## Bugs

```text
/bugreport Le générateur d'or de l'équipe bleue ne produit plus rien
```

Le joueur reçoit un identifiant (`#bd425e7b`). Les administrateurs trient avec `/bw bugs`
(GUI : accepter/refuser) ; chaque bug accepté est ajouté à
`plugins/ChiasseBedWars/bugs/bugs-accepted.txt`, fichier texte récupérable directement sur
le serveur.

---

## Compilation

```bash
# Java 21 + Maven
mvn -B -DskipTests package
# → target/ChiasseBedWars-1.0.0.jar
```

Le JAR de release est également disponible dans `dist/` après un build local.

---

## Documentation

| Document | Contenu |
|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, ordre de démarrage, flux d'une partie, stockage |
| [docs/ADMINISTRATION.md](docs/ADMINISTRATION.md) | Panneau admin, commandes, maps, bugs, diagnostics |
| [docs/CONFIGURATION.md](docs/CONFIGURATION.md) | Toutes les clés de `config.yml` |
| [docs/LANGUAGES.md](docs/LANGUAGES.md) | Langues, fichiers de traduction, surcharge |
| [docs/PERFORMANCE.md](docs/PERFORMANCE.md) | Génération de maps hors thread principal |
| [docs/EXTENSIONS.md](docs/EXTENSIONS.md) | API `BwApi`, chargement d'extensions, exemples |

---

## Vérifications

Testé sur un serveur Paper 1.21.4 (build 232, 2 Go) :

- démarrage propre, **18 modules actifs**, commandes enregistrées ;
- génération de maps sur 6 thèmes et les 4 modes, validées (chemin spawn → centre présent
  pour toutes les équipes, distances symétriques) ;
- pipeline de bugs (création, acceptation, export texte) et chargement d'une extension
  externe ;
- bascule de langue en anglais/russe/français, 227 clés identiques dans les 6 langues.

**Non vérifié** : les interactions en jeu (GUI, combat, boutique, lecture de replays) n'ont
pas été testées avec un client Minecraft — seulement compilées et pilotées par commandes
console.

---

## Limites connues

- La génération de maps s'exécute sur le thread principal (quelques secondes) : pré-générez
  et figez vos maps en templates.
- Stockage JSON : adapté à un serveur unique, pas de synchronisation multi-serveurs.
- Folia non supporté.
- Les libellés d'items de certaines GUI construites en ligne restent en français.

---

## Licence

Projet interne `chiasse.fr` — auteur : **Chiasse** (compte GitHub `tear360`).
Aucune licence open source n'est fournie pour l'instant : contactez l'auteur avant toute
réutilisation ou redistribution.
