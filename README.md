# ChiasseGames

**ChiasseGames** (anciennement ChiasseBedWars) est la plateforme qui réunit les deux
mini-jeux du serveur. Le JAR, le plugin et le dossier de données sont désormais nommés
`ChiasseGames` ; les commandes `/bw` et `/sw` restent disponibles.

**Plateforme de mini-jeux Minecraft pour Paper 26.2** : deux modes complets derrière un
même lobby, des maps procédurales validées automatiquement, un matchmaking classé, des
replays, une administration en jeu, six langues et un resource pack maison.

| Mode | Principe |
|---|---|
| **BedWars** | Détruire les lits, protéger le sien, dernière équipe debout (solo → squad, classé) |
| **SheepWars** | Îles flottantes, moutons explosifs et projectiles vivants, faire tomber l'adversaire dans le vide (1v1 à 8v8) |

Un seul JAR, aucune dépendance externe, aucune base de données : tout est stocké en JSON
dans le dossier du plugin.

[![Dernière version](https://img.shields.io/github/v/release/tear360/ChiasseBedWars?label=t%C3%A9l%C3%A9charger)](https://github.com/tear360/ChiasseBedWars/releases/latest)
[![Paper](https://img.shields.io/badge/Paper-26.2-blue)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-25-orange)](https://adoptium.net)

---

## Téléchargement et installation

Récupérez `ChiasseGames-2.1.0.jar` (et, en option,
`ChiasseResourcePack.zip` pour les moutons 3D) dans la
[dernière release](https://github.com/tear360/ChiasseBedWars/releases/latest).

| Prérequis | Version |
|---|---|
| Serveur | **Paper 26.2** (testé build 135) |
| Java | **25** |
| Base de données | aucune |

```text
plugins/
└── ChiasseGames-2.1.0.jar
```

1. Copier le JAR dans `plugins/`.
2. Redémarrer le serveur.
3. Vérifier avec `/games`, `/bw status` et `/sw status`.
4. Générer et figer quelques maps pour chaque mode (voir plus bas).

> **Migration** : au premier démarrage, le contenu de `plugins/ChiasseBedWars` (config,
> rangs, profils, arènes, langues, replays…) est copié vers `plugins/ChiasseGames` sans
> écraser les fichiers déjà présents. L'ancien JAR peut ensuite être supprimé.

---

## Deux modes, un lobby

Le lobby possède un **sélecteur de modes** (item boussole) : BedWars ou SheepWars. Chaque
mode a ses files, ses maps, ses statistiques et ses interfaces ; le lobby, les profils, les
menus, les permissions et les traductions sont partagés.

```text
Lobby → boussole → [ BedWars ] [ SheepWars ]
                         │            │
                    files 1v1-4v4   files 1v1-8v8
                    classé + MMR    moutons + laines magiques
```

Architecture et ajout d'un troisième mode : [docs/GAME_MODES.md](docs/GAME_MODES.md).

---

## Fonctionnalités BedWars

- **Maps procédurales** — 9 thèmes, 3 variantes, seed déterministe, validation automatique
  (spawns, lits, générateurs, accessibilité du centre, symétrie), templates, rotation, votes.
- **Boucle de jeu** — files par mode, matchmaking classé (MMR, placement, fenêtre évolutive),
  parties privées, reconnexion, spectateur, anti-stomp.
- **Gameplay** — lits, générateurs fer/or/diamant/émeraude, boutique, améliorations, mort
  subite, protection de spawn, kill effects, animations de victoire.
- **Progression** — statistiques, niveaux, pièces, classements, saisons classées.
- **Social** — amis, guildes, défis quotidiens et hebdomadaires.
- **Entraînement** — bridge, parkour, PvP, cassage de lit, duels, records.
- **Replays** — enregistrement périodique, lecture avec caméra spectateur.
- **Bugs** — `/bugreport`, tri par GUI admin, export texte.

## Fonctionnalités SheepWars

- **10 moutons** aux capacités distinctes : explosif, poison, ralentissant, soigneur,
  enflammé, glace, répulseur, protecteur, foudre, téléporteur — rareté, trajectoire, rayon,
  dégâts, durée et recharge configurables.
- **Lancement main ou arc**, physique propre, collisions blocs/joueurs, plafond de projectiles.
- **Distribution automatique** toutes les 20 s, inventaire limité, moutons bonus.
- **Île centrale** avec moutons neutres à récupérer (moutons supplémentaires ou bonus).
- **Laines magiques** (6 couleurs) qui donnent force, régénération, résistance, vitesse,
  moutons ou un bonus aléatoire, avec réapparition.
- **Maps dédiées** : îles d'équipes symétriques, île centrale, îles secondaires, thèmes
  céleste/volcanique/médiéval/spatial/aquatique/nature (+3), validation et templates.
- **Statistiques séparées** : XP, niveau, éliminations, moutons lancés/touchés, précision,
  laines, neutres, classement.
- **Replays** JSON des lancements, impacts, morts et bonus.
- **Resource pack** : 10 modèles 3D, 20 textures, 11 sons et 15 icônes d'interface
  (`Chiasse Resource Pack`).

---

## Commandes

### Plateforme

| Commande | Description |
|---|---|
| `/games` · `/games list` | Menu des mini-jeux · état des modes et des files |
| `/games join <bedwars\|sheepwars>` | Connexion rapide (BedWars Solo, SheepWars 4v4) |
| `/games leave` | Quitter la file ou la partie en cours |

### BedWars

| Commande | Description |
|---|---|
| `/bw join <solo\|duo\|trio\|squad> [classé]` | Rejoindre une file |
| `/bw leave` · `/bw vote [thème]` | Quitter · voter pour la map |
| `/bw stats [joueur]` · `/bw top …` | Statistiques et classements |
| `/bw party …` · `/bw guild …` · `/friend …` | Social |
| `/bw train …` · `/bw replay …` · `/bw private` | Entraînement, replays, parties privées |
| `/language [fr\|en\|de\|es\|it\|ru]` | Choisir sa langue (`/bw language` marche aussi) |
| `/bugreport <description>` | Signaler un bug |
| `/rank [info\|list\|set\|reload]` | Rangs et permissions |

### SheepWars

| Commande | Description |
|---|---|
| `/sw` · `/sw menu` | Menu du mode |
| `/sw join <1v1\|2v2\|3v3\|4v4\|5v5\|8v8>` · `/sw leave` | File et sortie |
| `/sw stats [joueur]` · `/sw top [wins\|kills\|sheep\|xp]` | Statistiques et classement |
| `/sw replay <list\|play\|stop>` · `/sw private [format] [map]` | Replays · parties privées |
| `/sw arena <list\|generate\|validate\|save\|test\|delete\|tp>` | Maps (admin) |
| `/sw sheep <list\|give\|test>` | Moutons (admin) |
| `/sw status` · `/sw debug` · `/sw debug simulate` · `/sw reload` | Diagnostic (admin) |

---

## Rangs et permissions

Les rangs sont définis dans `plugins/ChiasseGames/ranks.yml` : préfixe de tablist,
poids et permissions Bukkit. Le rang du joueur est stocké dans son profil et appliqué à
chaque connexion.

| Commande | Effet |
|---|---|
| `/rank` · `/rank info [joueur]` | Voir son rang |
| `/rank list` | Lister les rangs (poids, permissions) |
| `/rank set <joueur> <rang>` | Attribuer un rang (admin) |
| `/rank reload` | Recharger `ranks.yml` |

Rangs fournis : `default`, `vip`, `media`, `mvp`, `admin`. Détails et nœuds de
permissions : [docs/RANKS.md](docs/RANKS.md).

---

## Tester en jeu (bot headless)

`tools/mcbot` contient un client Minecraft protocolaire (Paper 26.2, hors-ligne)
qui rejoint le serveur comme un joueur, lit le chat, les titres et la tablist, et
exécute des scénarios (`cmd`, `expect`, `click`…). Il sert à tester le plugin
sans client Minecraft : voir [docs/TEST_BOT.md](docs/TEST_BOT.md).

---

## Maps : générer puis figer en template

### BedWars

```text
/bw map generate medieval solo
/bw map validate <arène>
/bw map save <nom> <arène>
```

### SheepWars

```text
/sw arena generate celeste 2        # thème, format, validation immédiate
/sw arena validate                  # rapport : symétrie, spawns, laines, pads
/sw arena save celeste-1            # fige le monde + arena.json en template
/sw arena test celeste-1            # instancie et revalide le monde copié
```

La génération procédurale se fait hors du thread principal : plan calculé en asynchrone,
chunks générés par le chunk system, puis pose des blocs par tranches de 12 ms par tick
(~0,7 s de pose pour 6 097 blocs, aucun `Can't keep up`). Les parties utilisent ensuite les
templates (copie de monde, aucune régénération). Détails SheepWars :
[docs/SHEEPWARS_MAPS.md](docs/SHEEPWARS_MAPS.md).

---

## Resource pack (moutons 3D et icônes d'interface)

Le pack est **facultatif** : sans lui, les moutons apparaissent comme des œufs
d'apparition, les icônes UI reprennent leur matériau vanilla et le gameplay est identique.
Les menus principaux disposent aussi de **dialogs Paper avec boutons** (`/games` et le
menu Serveur), avec retour possible vers les menus en coffre.

```bash
python tools/generate_ui_assets.py
python tools/build_resource_pack.py
# dist/ChiasseResourcePack.zip + dist/ChiasseResourcePack.sha1
```

```yaml
# plugins/ChiasseGames/resource-pack.yml
resource-pack:
  enabled: true
  required: false
  # Joindre le ZIP de dist/ à cette release avant d'activer l'envoi.
  url: "https://github.com/tear360/ChiasseBedWars/releases/download/v2.1.0/ChiasseResourcePack.zip"
  sha1: "8ce2cd032245c95bab559d3e8680bb4000527b73"
```

Le plugin n'héberge pas le pack : il l'envoie aux joueurs depuis l'URL fournie.
Voir [docs/SHEEPWARS_RESOURCE_PACK.md](docs/SHEEPWARS_RESOURCE_PACK.md).

---

## Langues

Six langues : `fr` (défaut), `en`, `de`, `es`, `it`, `ru`.

```yaml
# config.yml
language: fr
```

```text
/language           # menu de sélection
/language en        # changement direct, enregistré dans le profil
```

308 clés traduites par langue, dont 81 pour SheepWars ; surchargeables dans
`plugins/ChiasseGames/lang/messages_<code>.yml`. Guide :
[docs/LANGUAGES.md](docs/LANGUAGES.md).

---

## Compilation

```bash
# Java 25 + Maven (l'API Paper 26.2 est compilée en Java 25)
mvn -B -DskipTests package
# → target/ChiasseGames-2.1.0.jar
```

Le JAR de release est copié dans `dist/` après un build local.

---

## Documentation

| Document | Contenu |
|---|---|
| [docs/GAME_MODES.md](docs/GAME_MODES.md) | Architecture multi-jeux, façade `GameMode`, ajout d'un mode |
| [docs/SHEEPWARS.md](docs/SHEEPWARS.md) | Mode SheepWars : moutons, capacités, parties, stats, configuration |
| [docs/SHEEPWARS_ADMIN.md](docs/SHEEPWARS_ADMIN.md) | Commandes et menu d'administration SheepWars |
| [docs/SHEEPWARS_MAPS.md](docs/SHEEPWARS_MAPS.md) | Génération, validation, templates SheepWars |
| [docs/SHEEPWARS_RESOURCE_PACK.md](docs/SHEEPWARS_RESOURCE_PACK.md) | Pack, hébergement, SHA-1, dépannage |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, ordre de démarrage, flux d'une partie BedWars |
| [docs/ADMINISTRATION.md](docs/ADMINISTRATION.md) | Panneau admin, maps, bugs, diagnostics |
| [docs/CONFIGURATION.md](docs/CONFIGURATION.md) | Clés de `config.yml` |
| [docs/RANKS.md](docs/RANKS.md) | Rangs, préfixes et permissions |
| [docs/TEST_BOT.md](docs/TEST_BOT.md) | Tester en jeu avec un bot headless |
| [docs/LANGUAGES.md](docs/LANGUAGES.md) | Langues, fichiers, surcharge |
| [docs/PERFORMANCE.md](docs/PERFORMANCE.md) | Génération hors thread principal |
| [docs/EXTENSIONS.md](docs/EXTENSIONS.md) | API `BwApi`, extensions |
| [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md) | Ce qui est fait, partiel ou non fait |
| [ROADMAP.md](ROADMAP.md) | Prochaines étapes |

---

## Vérifications

Serveur Paper 1.21.4 (build 232, 2 Go), décembre 2026 :

- démarrage propre, **19 modules actifs** (dont `sheepwars`), modes `bedwars` et
  `sheepwars` enregistrés dans le sélecteur ;
- BedWars : génération de maps sur 6 thèmes et 4 modes, chemins spawn → centre pour toutes
  les équipes, distances symétriques ; pipeline de bugs ; chargement d'une extension ;
- SheepWars : map générée et validée (2 équipes à 38 blocs du centre, 3,4 s au total hors
  thread principal dont 0,7 s de pose, aucun `Can't keep up`), sauvegardée en template puis
  ré-instanciée VALIDE, simulation des 10 moutons (`10 lances, 1 neutre, 11 laines`,
  0 exception) ;
- langues : 308 clés identiques dans les 6 fichiers ; bascule fr/en/ru vérifiée ;
- resource pack : build validé (89 entrées, 10 modèles, 15 icônes UI, 11 sons), SHA-1
  `8ce2cd032245c95bab559d3e8680bb4000527b73`.

**Non vérifié** : aucune session avec un client Minecraft réel — GUI, combat, mort,
victoire, replays et rendu du pack ne sont pas testés en jeu. Voir
[IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md).

---

## Limites connues

- Génération SheepWars hors thread principal mais toujours coûteuse (~3 s au total) :
  pré-générez et figez vos maps pour les heures de pointe.
- Stockage JSON : serveur unique, pas de synchronisation multi-serveurs.
- Folia non supporté.
- Pas de reconnexion en cours de partie SheepWars ; une déconnexion vaut élimination.
- Défis, succès et cosmétiques SheepWars ne sont pas encore branchés sur les modules
  BedWars correspondants.
- Le resource pack n'est pas hébergé par le plugin ; sans URL, les joueurs voient les œufs
  et les icônes UI en matériaux vanilla.
- Les libellés d'items de certaines GUI construites en ligne restent en français.

---

## Licence

Projet interne `chiasse.fr` — auteur : **Chiasse** (compte GitHub `tear360`).
Aucune licence open source n'est fournie pour l'instant : contactez l'auteur avant toute
réutilisation ou redistribution.
