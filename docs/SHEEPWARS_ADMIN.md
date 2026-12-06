# SheepWars — administration

Tout se pilote avec `/sw` (alias `/sheepwars`) et le menu d'administration en jeu
(`/sw` → bloc `Administration`, permission `chiasse.bedwars.sheepwars.admin`).

---

## 1. Permissions

| Permission | Défaut | Usage |
|---|---|---|
| `chiasse.bedwars.sheepwars.play` | `true` | Jouer : files, stats, menus, encyclopédie |
| `chiasse.bedwars.sheepwars.private` | `true` | `/sw private` |
| `chiasse.bedwars.sheepwars.admin` | `op` | Maps, moutons, test, statut, debug, reload |

---

## 2. Commandes

### Joueur

| Commande | Effet |
|---|---|
| `/sw` · `/sw menu` | Menu principal : formats de file, encyclopédie, stats, replays, admin |
| `/sw join <1v1\|2v2\|3v3\|4v4\|5v5\|8v8> [classique\|rapide\|chaos]` | Rejoindre la file (la party du chef est embarquée) ; variante optionnelle |
| `/sw leave` | Quitter la file ou la partie en cours |
| `/sw stats [joueur]` | Statistiques SheepWars (niveau, XP, winrate, précision…) |
| `/sw top [wins\|kills\|sheep\|xp]` | Top 10 des profils |
| `/sw replay list` · `/sw replay play <id>` · `/sw replay stop` | Replays |
| `/sw private [format] [map] [classique\|rapide\|chaos]` | Partie privée avec sa party ; map = template ou map générée |
| `/sw cosmetics <traînée>` | Traînée de lancement (`NONE`, `FLAME`, `HEART`, `NOTE`, `SPARK`, `CLOUD`, `SNOWFLAKE`, `END_ROD`) |

### Administration des maps

| Commande | Effet |
|---|---|
| `/sw arena list` | Templates + maps générées en attente |
| `/sw arena generate [thème] [format] [seed]` | Génère et valide une map (monde `bw_sw_…`) |
| `/sw arena validate [map]` | Rapport complet de validation |
| `/sw arena save <nom> [map]` | Valide, décharge le monde, copie le template |
| `/sw arena test [map]` | Instancie un template et revalide le monde copié |
| `/sw arena delete <nom>` | Supprime un template (dossier + entrée) |
| `/sw arena tp [map]` | Téléporte au point spectateur de la map |

### Moutons et diagnostic

| Commande | Effet |
|---|---|
| `/sw sheep list` | Catalogue : rareté, rayon, durée, mode de lancement |
| `/sw sheep give <type> [joueur] [n]` | Donne des moutons (test, événement) |
| `/sw sheep test [type]` | Lance un mouton devant soi (nécessite d'être en partie) |
| `/sw status` | Modules, moutons, maps, parties, files, moutons en vol, resource pack |
| `/sw debug` | Détail des sessions (état, joueurs, moutons actifs) |
| `/sw debug simulate` | **Test de fumée** : partie sans joueur, lance les 10 moutons |
| `/sw reload` | Recharge `sheepwars.yml`, `sheep-types.yml`, `resource-pack.yml` et les messages |

`/sw debug simulate` est le contrôle le plus utile après une modification de capacité : il
crée une map, lance chaque type de mouton, vérifie les neutres et les laines, puis supprime
tout. Sortie attendue :

```text
Simulation : 10 moutons lances, 1 neutres, 11 laines actives.
Simulation terminee : 0 moutons encore en vol, etat ENDING
```

---

## 3. Menu d'administration en jeu

| Item | Action |
|---|---|
| Bloc d'herbe | Générer une map (thème aléatoire, validation immédiate) |
| Comparateur | Valider la dernière map générée |
| Bloc d'émeraude | Figer la dernière map en template (`sw-<thème>-<seed>`) |
| Carte | Lister les templates (chat) |
| Œuf de mouton | Encyclopédie (clic = recevoir le mouton) |
| Répéteur | Recharger la configuration |
| Livre | Statut détaillé (sessions, files, pack) |

---

## 4. Mise en production des maps

1. Générer hors heures de pointe : `/sw arena generate celeste 2`.
2. Vérifier le rapport : `SW MAP VALIDE` et distances symétriques.
3. Sauvegarder : `/sw arena save celeste-1`.
4. Contrôler l'instanciation : `/sw arena test celeste-1`.
5. Répéter pour 2–3 thèmes afin que la rotation ne rejoue pas la même map.
6. Laisser les joueurs lancer les files : les templates sont utilisés en priorité.

Sans template, la première partie génère une map à la volée (2–3,5 s de blocage du thread
principal) : ce n'est pas bloquant pour un petit serveur, mais déconseillé en heure de
pointe.

---

## 5. Fichiers de données

```text
plugins/ChiasseBedWars/
├── config.yml                 # modules.sheepwars.enabled
├── sheepwars.yml              # équilibrage général
├── sheep-types.yml            # équilibrage par mouton
├── sheep-maps.yml             # dossier des templates, préfixe des mondes
├── resource-pack.yml          # URL + SHA-1 du pack
├── sheepwars-maps/            # templates (arena.json + world/)
├── sheepwars-replays/         # replays JSON (un fichier par partie)
└── players/<uuid>.json        # profil, dont le bloc "sheepwars" (stats)
```

Les mondes de partie (`bw_sw_*`) vivent à la racine du serveur, pas dans le dossier du
plugin ; ils sont supprimés à la fin de chaque partie.

---

## 6. Diagnostic

### Le mode n'apparaît pas dans le sélecteur

- `modules.sheepwars.enabled` doit être `true` dans `config.yml` ;
- vérifier au démarrage : `SheepWars actif: 10 moutons, …` et `Mode de jeu enregistre: sheepwars` ;
- une erreur de démarrage du module est journalisée en `SEVERE` et n'empêche pas BedWars de
  fonctionner.

### Aucune map ne se lance

- `/sw arena list` : si aucun template, la file tente une génération ; regarder le log
  (`SheepWars: map generee rejetee` ou `aucune map disponible`) ;
- une map invalide est supprimée automatiquement ; corriger les dimensions dans
  `sheepwars.yml` ou utiliser un template valide.

### Les joueurs restent dans la file

- Il faut 2 × format joueurs, ou au moins `min-players` après **45 s** d'attente ;
- une party plus grande que le format est ignorée (elle ne peut pas être coupée en deux) ;
- `/sw debug` montre la taille des files par format.

### Les moutons ne s'affichent pas en 3D

- `resource-pack.yml` : `enabled: true`, URL HTTPS valide, SHA-1 correct ;
- `/sw debug` affiche l'état du pack ;
- sans pack, les moutons restent des œufs : le gameplay est inchangé.

### Le serveur saute des ticks à la génération

- Comportement attendu (2–3,5 s de génération synchrone) ; générer hors pointe et figer en
  template.

### Un monde `bw_sw_…` traîne

- Il est supprimé à la fin de la partie et au redémarrage suivant (`cleanupOrphans`) ;
- ne jamais supprimer à chaud le monde d'une partie en cours.

---

## 7. Sauvegarde

À sauvegarder : `sheepwars-maps/` (templates) et `players/` (stats). Les replays
(`sheepwars-replays/`) sont facultatifs et peuvent être purgés. Les mondes `bw_sw_*` sont
jetables.
