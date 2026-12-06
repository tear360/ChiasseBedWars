# SheepWars

SheepWars est le second mode de jeu de la plateforme ChiasseBedWars. Deux équipes
s'affrontent sur des îles flottantes séparées par le vide : pas de lit, pas de mine, pas de
pont à construire. La seule ressource, ce sont les **moutons** — des projectiles vivants aux
capacités spéciales qu'on lance à la main ou à l'arc pour faire tomber l'adversaire.

Le mode est un module indépendant (`modules.sheepwars.enabled`) et partage avec BedWars le
lobby, les profils, les menus, les permissions et les traductions. Ses parties, maps, files,
statistiques et interfaces lui sont propres.

---

## 1. Boucle de jeu

```text
Lobby (boussole → sélecteur de modes → SheepWars)
  │ /sw join 4v4   (ou clic sur un format dans le menu)
  ▼
File SheepWars (formats 1v1, 2v2, 3v3, 4v4, 5v5, 8v8)
  │ partie complète (2 × format) ou 45 s d'attente avec au moins min-players
  ▼
Map : template instancié, ou génération procédurale si aucun template
  ▼
Compte à rebours 15 s → 3 moutons + arc + 16 flèches + 16 laines + épée en bois
  ▼
Combat : distribution toutes les 20 s, moutons neutres au centre, laines magiques
  ▼
Mort = élimination (spectateur) → dernière équipe = victoire
  ▼
Écran de victoire, statistiques sauvegardées, replay écrit, monde supprimé, retour lobby
```

Une partie dure 20 minutes au maximum (`sheepwars.max-game-minutes`) ; à l'expiration, le
plus grand nombre de survivants l'emporte, une égalité donne un match nul.

---

## 2. Les moutons

Dix moutons sont livrés. Chaque type a sa trajectoire, son rayon, ses dégâts, sa durée, sa
recharge, sa rareté et son modèle 3D.

| Id | Nom | Rareté | Effet à l'impact |
|---|---|---|---|
| `explosive` | Mouton explosif | Rare | Explosion serveur (sans casser la map), dégâts dégressifs et projection vers le vide |
| `poison` | Mouton empoisonné | Rare | Poison II + nausée, dégâts directs, particules vertes |
| `slowing` | Mouton ralentissant | Commune | Lenteur II sur la zone, particules bleues |
| `healer` | Mouton soigneur | Commune | Soigne les alliés proches (+6 PV) et applique Régénération |
| `flame` | Mouton enflammé | Commune | Enflamme 4 s, dégâts et légère projection |
| `ice` | Mouton de glace | Épique | Lenteur II, gel, et zone de glace temporaire (7 s) qui se restaure seule |
| `repulsor` | Mouton répulseur | Rare | Onde de choc : forte projection + lévitation courte |
| `protector` | Mouton protecteur | Épique | Résistance II + Absorption II + Régénération pour les alliés |
| `lightning` | Mouton foudre | Légendaire | Éclair visuel, dégâts de zone, nausée et projection |
| `teleporter` | Mouton téléporteur | Épique | Téléporte le lanceur sur un point d'arrivée sûr proche de l'impact (jamais hors map) |

Détails d'équilibrage (valeurs par défaut) : `sheep-types.yml`.

```yaml
sheep:
  lightning:
    rarity: LEGENDARY
    speed: 1.70          # blocs/tick au lancement
    gravity: 0.04
    radius: 9.0          # rayon d'effet
    damage: 7.0          # dégâts de base (points de vie)
    duration-ticks: 60
    cooldown-ticks: 60
    weight: 20           # poids de tirage dans la distribution
```

### Lancement

- **À la main** : clic droit avec le mouton en main. Direction du regard, vitesse et gravité
  du type.
- **À l'arc** : mouton en **main gauche**, arc en main droite, tir. Le mouton suit la
  direction de la flèche avec une vitesse majorée.
- Certains types peuvent être réservés à l'arc (`bow-only: true`).
- Chaque type a sa recharge (`cooldown-ticks`) ; un plafond de moutons simultanés protège le
  serveur (`max-active-sheep-per-game`).
- Un inventaire plein fait tomber le mouton au sol au lieu de le perdre.

Le rendu utilise un `ItemDisplay` portant un œuf de mouton avec un `custom_model_data`
propre au type (1001 à 1010) : le resource pack fournit le modèle 3D. La collision, elle, est
calculée côté serveur (blocs + joueurs), indépendamment du modèle.

---

## 3. Distribution, île centrale et laines magiques

### Distribution automatique

- Toutes les `20 s` (`sheep-distribution-interval`), chaque joueur vivant reçoit
  `sheep-per-distribution` mouton(s) tirés au hasard selon leur `weight` (un poids par type,
  dans `sheep-types.yml`).
- Maximum `8` moutons portés (`max-sheep-per-player`) ; au-delà, le tirage est ignoré et le
  joueur est prévenu.
- Le scoreboard affiche le temps restant avant le prochain lot.
- Les types autorisés se restreignent dans `sheepwars.allowed-sheep` (`"*"` = tous).

### Moutons neutres

L'île centrale fait apparaître des moutons pacifiques (nommés, lumineux) sur quatre pads.
Un clic droit les récupère :

- 60 % : un ou deux moutons supplémentaires ;
- 40 % : bonus temporaire (Vitesse ou Régénération).

Ils réapparaissent après `neutral-sheep.respawn` secondes, dans la limite de
`neutral-sheep.max`. Le centre est donc un objectif stratégique, mais accessible aux deux
équipes en même temps (aucun avantage de position : les îles sont symétriques).

### Laines magiques

Chaque map contient des laines colorées, posées à la génération. Un impact de mouton (ou un
clic droit) les active pour l'équipe du joueur, puis le bloc disparaît et réapparaît après
`magic-wool.respawn` secondes.

| Laine | Bonus |
|---|---|
| Rouge | Force (15 s) |
| Verte | Régénération II (10 s) |
| Bleue | Résistance II (12 s) |
| Jaune | Vitesse II (15 s) |
| Violette | 2 moutons bonus pour chaque équipier vivant |
| Blanche | Bonus aléatoire parmi les cinq |

Chaque activation est annoncée à l'équipe et en partie, avec particules et son.

---

## 4. Combat et élimination

- Pas de Destroy de lit, pas de boutique BedWars, pas de minage : la map est protégée
  (cassage/pose refusés, explosions sans dégâts de terrain).
- Le **vide** élimine : sous `minY + 4` de l'arène, le joueur meurt.
- Une mort (combat ou vide) élimine définitivement : le joueur passe en spectateur et suit
  la partie. Aucune réapparition, aucune reconnexion en cours de partie.
- Le tir allié est désactivé ; les capacités de soin/protection affectent les alliés.
- Dernière équipe avec au moins un survivant = victoire ; égalité au temps écoulé = match
  nul.

---

## 5. Scoreboard, TabList et fin de partie

Le scoreboard latéral (par joueur, jamais partagé entre parties) affiche : map, mode et
format, temps écoulé/restant, équipe, survivants par équipe, moutons lancés, prochain lot,
laines actives. La TabList regroupe les joueurs par couleur d'équipe.

La fin de partie enchaîne : titre de victoire/défaite, sons, feu d'artifice pour l'équipe
gagnante, sauvegarde des statistiques et du replay, retour au lobby après 8 secondes,
suppression du monde.

---

## 6. Statistiques et progression

Les statistiques SheepWars sont **séparées** de celles de BedWars (champ `sheepwars` du
profil) :

| Champ | Détail |
|---|---|
| `games`, `wins`, `losses` | Parties, victoires, défaites |
| `kills`, `deaths` | Éliminations et morts |
| `sheepLaunched`, `sheepHit` | Moutons lancés, moutons ayant touché |
| `sheepKills` | Éliminations attribuées au joueur pendant la partie (mouton ou combat) |
| `bonusCollected`, `magicWools`, `neutralCaptured` | Bonus, laines, moutons neutres |
| `playtimeSeconds`, `xp` | Temps de jeu et XP |

L'XP donne un niveau (`SwProgress`) : `40 + 120 (victoire) + 25 × éliminations + 6 × tirs
touchés + 4 × bonus`. Consultable avec `/sw stats`, `/sw top`, ou le menu Statistiques.

---

## 7. Commandes

| Commande | Description |
|---|---|
| `/sw` · `/sw menu` | Menu SheepWars (formats, encyclopédie, stats, admin) |
| `/sw join <1v1\|2v2\|3v3\|4v4\|5v5\|8v8>` | Rejoindre une file |
| `/sw leave` | Quitter la file ou la partie |
| `/sw stats [joueur]` | Statistiques SheepWars |
| `/sw top [wins\|kills\|sheep\|xp]` | Classement SheepWars |
| `/sw replay <list\|play <id>\|stop>` | Replays |
| `/sw private [format] [map]` | Partie privée (avec sa party) |
| `/sw arena …` | Administration des maps (voir [SHEEPWARS_ADMIN.md](SHEEPWARS_ADMIN.md)) |
| `/sw sheep <list\|give\|test>` | Catalogue et test des moutons |
| `/sw status` · `/sw debug` | État du mode, sessions, files, moutons en vol |
| `/sw debug simulate` | Test de fumée : lance les dix moutons sans joueur |

Permissions : `chiasse.bedwars.sheepwars.play` (défaut), `…private` (défaut), `…admin` (op).

---

## 8. Configuration

| Fichier | Rôle |
|---|---|
| `sheepwars.yml` | Équilibrage général : équipes, compte à rebours, distribution, neutres, laines, dimensions de map, variantes |
| `sheep-types.yml` | Un bloc par mouton : trajectoire, dégâts, rayon, durée, recharge, poids, rareté |
| `sheep-maps.yml` | Dossier des templates, préfixe des mondes, thèmes, rotation |
| `resource-pack.yml` | Envoi du Chiasse Resource Pack (URL + SHA-1) |

Le module lui-même s'active dans `config.yml` :

```yaml
modules:
  sheepwars:
    enabled: true
```

Toutes les clés de `sheepwars.yml` sont exploitées :

- `neutral-sheep.interval` : toutes les N secondes, un mouton neutre apparaît sur un pad
  libre du centre, jusqu'à `neutral-sheep.max` ; `neutral-sheep.respawn` ne s'applique
  qu'après la capture d'un mouton. Une partie démarre avec **un** mouton neutre.
- `scoreboard-interval-ticks` : fréquence de rafraîchissement du scoreboard et de la
  tablist ; l'arrivée d'un joueur, une mort et la fin de partie forcent une mise à jour
  immédiate.
- `cosmetics.trails` : traînées autorisées, choisies par le joueur avec
  `/sw cosmetics <traînée>` (liste identique à celle du menu `/cosmetics` BedWars).
- `variants.*` : `RAPID` réduit l'intervalle de distribution, `CHAOS` le réduit encore et
  double les lots. Variante choisie avec `/sw join <format> <variante>` ou
  `/sw private <format> [map] <variante>` ; en file, chaque joueur garde sa variante et
  celle de la majorité est lancée.
- `maps.variants` : nombre de dispositions structurelles par thème, choisie par la seed
  (rotation des îles et nombre d'îles secondaires).

---

## 9. Resource pack

Les modèles 3D viennent du **Chiasse Resource Pack** (`resource-pack/`, `pack_format` 46) :
10 modèles, 20 textures, 11 sons et 15 icônes d'interface, construits en ZIP par
`python tools/build_resource_pack.py`. Le pack est facultatif : sans lui, les moutons
apparaissent comme des œufs d'apparition et le gameplay est identique.

Installation, hébergement et SHA-1 : [SHEEPWARS_RESOURCE_PACK.md](SHEEPWARS_RESOURCE_PACK.md).

---

## 10. Performance

- Une seule tâche de tick pour **tous** les moutons en vol (`SheepProjectiles.tickAll`),
  plafond par partie, nettoyage à la fin.
- Les sessions avancent au rythme d'une seconde (`tickSecond`) : pas de scoreboard ni de
  distribution par tick.
- Une seule tâche pour toutes les files (1 s) ; une seule pour l'écriture des replays
  (asynchrone).
- Chaque partie a son monde (`bw_sw_…`), supprimé à la fin ; les mondes orphelins sont
  nettoyés au démarrage du plugin.
- Les effets ne peuvent toucher que les joueurs de la même session : un mouton ne peut pas
  affecter une autre partie, même dans le même monde.

La **génération de map ne bloque plus le thread principal** : `SwMapGenerator.plan` calcule
la géométrie en asynchrone, les chunks touchés sont générés par le chunk system
(`getChunkAtAsync`), puis les blocs sont posés par tranches de 12 ms par tick (garde-fou à
600 ticks). Mesure sur le serveur de test : **3 431 ms au total hors thread principal**,
dont 659 ms de pose sur 13 ticks pour 6 097 blocs, aucun `Can't keep up`. Le monde est créé
sans préchargement du spawn. Les templates restent recommandés en production pour éviter
même ce coût asynchrone (voir [SHEEPWARS_MAPS.md](SHEEPWARS_MAPS.md)).

---

## 11. Vérifications effectuées

Sur le serveur de test Paper 1.21.4 (build 232, 2 Go) :

- démarrage : **19 modules** actifs, dont `sheepwars` (172 ms), modes `sheepwars` et
  `bedwars` enregistrés dans le sélecteur ;
- génération `sw arena generate celeste 2 12345` : map `SW MAP VALIDE`, 2 équipes à 38
  blocs du centre, 3 431 ms au total hors thread principal (659 ms de pose sur 13 ticks),
  aucun `Can't keep up` ;
- sauvegarde en template (`sw arena save celeste2`) puis ré-instanciation :
  `SW MAP VALIDE` sur le monde isolé `bw_sw_celeste2_1` ;
- `sw debug simulate` : `10 moutons lances, 1 neutres, 11 laines actives`, 0 exception ;
- commandes `sw status`, `sw sheep list`, `sw arena list`, `sw arena test` : sorties
  conformes ;
- traductions : 308 clés identiques dans les 6 langues, dont 81 clés `sw.*`.

**Non vérifié** : aucune session avec un vrai client Minecraft (connexion, GUI, clics,
combat, mort, victoire, replay joué, resource pack affiché). Les tests portent sur le
démarrage, la génération/validation/sauvegarde des maps et la simulation serveur des
moutons. Voir [IMPLEMENTATION_STATUS.md](../IMPLEMENTATION_STATUS.md).
