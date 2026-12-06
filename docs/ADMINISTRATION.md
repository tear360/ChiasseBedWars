# Administration

Tout se pilote en jeu, avec la permission `chiasse.bedwars.admin` (et les sous-permissions
`admin.bugs`, `admin.map`, `admin.debug`).

---

## 1. Panneau principal

```text
/bw admin
```

Inventaire d'administration avec accès à :

| Menu | Contenu |
|---|---|
| **Parties actives** | Liste des parties, état, mode, arène, joueurs ; détail par partie |
| **Détail d'une partie** | Équipes, lits restants, générateurs, joueurs, actions (arrêter, téléporter) |
| **Arènes** | Liste, détail, téléportation vers le monde d'édition |
| **Détail d'une arène** | Équipes, spawns, lits, générateurs, métadonnées |
| **Éditeur de map** | Génération, équipes, générateurs, validation, sauvegarde |
| **Générateurs** | Liste par arène, par type (fer, or, diamant, émeraude) |
| **Files** | Contenu des files par mode, joueurs en attente |
| **Mondes** | Mondes gérés, chargés, suppression des mondes orphelins |
| **Parties privées** | Parties privées en cours et invitations |
| **Joueurs** | Joueurs connectés, téléportation, statistiques |
| **Performance** | TPS, mémoire, entités, chunks, durée des ticks |
| **Erreurs** | Erreurs récentes, alertes (`metrics.error-alert-threshold`) |
| **Bugs** | Rapports ouverts/acceptés/résolus/refusés, détail, changement de statut |
| **Confirmations** | Toute action destructive passe par un menu de confirmation |

La navigation se fait au clic ; les menus se rafraîchissent pour refléter l'état courant.

---

## 2. Commandes d'administration

```text
/bw status                    # modules, TPS, mémoire, mondes, files, bugs ouverts
/bw debug                     # bascule les diagnostics (surbrillance, infos de partie)
/bw arena list                # arènes connues
/bw arena tp <nom>            # se téléporter dans le monde d'une arène
/bw arena create <nom> [thème] [mode]
/bw arena delete <nom>
/bw arena generate <thème> <mode>
/bw map list                  # arènes + templates
/bw map generate <thème> <mode>
/bw map save <nom> <arène>    # fige une arène en template réutilisable
/bw map validate <arène>      # rapport détaillé de validation
/bw map delete <nom>
/bw bugs [open|accepted|resolved|rejected|export]
```

---

## 3. Gestion des maps

### 3.1 Préparer un pool de maps

1. `/bw map generate <thème> <mode>` pour chaque combinaison utile
   (au minimum un thème par mode).
2. Vérifier le message de validation et, en cas de doute, `/bw map validate <arène>`.
3. `/bw map save <arène> <nom>` pour figer la map en template.
4. Recommencer pour obtenir plusieurs maps par mode (la rotation et les votes évitent la
   répétition).

Les templates sont **instanciés par copie de monde** : jouer un template ne modifie pas le
modèle, ce qui garantit une map identique à chaque partie et évite toute régénération.

### 3.2 Rapport de validation

```text
MAP VALIDE (0 erreur(s), 0 avertissement(s))
  - centre: 0,70,0
  - chemin RED -> centre: 74 blocs
  - chemin BLUE -> centre: 74 blocs
  ...
  - distances au centre: min 65,0 / max 65,0
  - duree de validation: 412 ms
```

En cas d'échec, le rapport liste précisément les problèmes (spawn obstrué, lit manquant,
générateur absent, centre inaccessible, îles déséquilibrées…). L'arène est alors supprimée
et une nouvelle tentative est lancée avec une seed dérivée (3 tentatives au total).

### 3.3 Éditeur en jeu

```text
/bw arena create ma-map medieval solo
/bw arena tp ma-map
```

Vous construisez dans un monde vide dédié (`bw_edit_…`), puis vous éditez l'arène depuis le
panneau admin (équipes, spawns, lits, générateurs, bounds, métadonnées) avant de la
sauvegarder en template.

---

## 4. Bugs

### 4.1 Côté joueur

```text
/bugreport Le générateur d'or de l'équipe bleue ne produit plus rien
```

Le joueur reçoit un identifiant (`#bd425e7b`). Le contexte (serveur, monde, position, mode)
est joint automatiquement. Validations : longueur, anti-spam, nombre de rapports ouverts.

### 4.2 Côté administrateur

```text
/bw bugs            # GUI des bugs ouverts
/bw bugs accepted   # bugs acceptés
/bw bugs resolved   # bugs résolus
/bw bugs rejected   # bugs refusés
/bw bugs export     # réécrit/rouvre le fichier texte
```

Depuis le GUI : ouvrir un bug, lire le message et le contexte, **accepter**, **marquer
comme résolu**, **refuser** (avec note), revenir à la liste.

Un bug **résolu** reste conservé dans l'historique JSON, mais il est retiré du fichier
texte des bugs acceptés.

### 4.3 Fichier texte des bugs acceptés

Chemin : `plugins/ChiasseBedWars/bugs/bugs-accepted.txt`

Il est réécrit à chaque changement de statut : il contient toujours l'ensemble des bugs
acceptés, prêts à être transmis (FTP, panel, copier-coller). Les bugs résolus et refusés
n'y figurent pas. Format :

```text
=== Bug #bd425e7b — 05/12/2026 17:12 ===
Auteur   : Steve (uuid)
Serveur  : Paper 1.21.4 (build 232) / monde bw_arena_... / position 12,71,-4
Message  : Le générateur d'or de l'équipe bleue ne produit plus rien
Contexte : mode=SOLO theme=MEDIEVAL partie=...
Statut   : ACCEPTED par Admin
Note     : confirmé, correctif prévu
```

Le fichier est récupérable directement sur le disque du serveur, sans commande.

---

## 5. Mondes

- Mondes gérés : `bw_arena_*` (et mondes d'édition `bw_edit_*`), plus le lobby
  (`lobby.world`) et `bw_training`.
- **Ne supprimez jamais un monde à la main** pendant que le serveur tourne : passez par
  `/bw arena delete` ou le menu Mondes, qui décharge proprement avant de supprimer.
- Au démarrage, les mondes d'arène orphelins (laissés par un crash) sont nettoyés.
- Un monde d'arène ne doit pas être modifié à la main : il est recréé à partir du template.

---

## 6. Diagnostic et performance

```text
/bw status
```

Affiche : modules actifs, TPS, mémoire utilisée/max, nombre de mondes, files, parties,
bugs ouverts. Le menu **Performance** ajoute les entités, chunks chargés et durées de tick.

- Journal d'événements : `logs/events.jsonl` (une ligne JSON par événement, si
  `metrics.structured-log: true`).
- Alertes d'erreurs : au-delà de `metrics.error-alert-threshold` erreurs dans
  `metrics.error-alert-window-seconds`, une alerte est émise aux administrateurs.
- Mode debug : `/bw debug` (surbrillance des zones, informations de partie).

### Génération de maps

La génération est une opération lourde (création d'un monde complet, 2 à 6 s selon la
température du cache de chunks). À faire hors heures de pointe, puis figer en template
(`/bw map save`). Elle reste sur le thread principal pour BedWars ; SheepWars la fait
tourner hors tick (plan async, chunks préchargés, pose par tranches), voir
[PERFORMANCE.md](PERFORMANCE.md).

### Langue du serveur

```text
/language en         # change la langue par défaut (console) et l'écrit dans config.yml
```

Les joueurs choisissent leur langue avec `/language` (menu) ou `/language <code>`.
`/bw language` reste disponible à l'identique.
Voir [LANGUAGES.md](LANGUAGES.md).

---

## 7. Permissions

Voir la section « Permissions » du [README](../README.md#6-permissions).
Rappel : `chiasse.bedwars.admin` (op) pour le panneau, `admin.bugs` pour les bugs,
`admin.map` pour les maps, `admin.debug` pour le mode debug.
