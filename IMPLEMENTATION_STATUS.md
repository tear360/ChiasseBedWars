# État d'implémentation

Mis à jour le 6 décembre 2026 (version 1.1.1 : génération asynchrone, clés SheepWars
activées, cosmétiques et variantes).

Légende : **Fait** = implémenté et vérifié sur serveur ; **Partiel** = fonctionnel mais
limité ou non vérifié en jeu ; **Non fait** = identifié, pas implémenté.

---

## 1. Plateforme multi-jeux

| Fonctionnalité | État | Preuve / remarque |
|---|---|---|
| Registre de modes (`GameModeManager`) | Fait | `Mode de jeu enregistre: sheepwars` puis `bedwars` au démarrage |
| Sélecteur de modes depuis le lobby | Fait | Item boussole → `GameModeMenu` ; compilation + enregistrement vérifiés |
| BedWars inchangé | Fait | 18 modules BedWars démarrent, commandes `/bw` enregistrées ; aucune classe de gameplay BedWars modifiée (seuls le profil — champ additif —, l'item de lobby et le câblage du plugin changent) |
| Interfaces communes `GameSession`/`GameArena`/`GameQueue` | Non fait | Chaque mode garde ses classes ; seule la façade `GameMode` est partagée (voir `docs/GAME_MODES.md`) |

## 2. SheepWars — cœur

| Fonctionnalité | État | Preuve / remarque |
|---|---|---|
| Module `sheepwars` activable | Fait | `Module demarre: sheepwars (172 ms)`, `SheepWars actif: 10 moutons, …` |
| Compte à rebours, distribution, élimination, victoire | Partiel | Code complet, simulation serveur OK ; aucune partie avec client réel |
| Scoreboard et TabList par joueur | Partiel | Construits par session ; non vus en jeu |
| Retour lobby + suppression du monde | Fait | Log `partie … terminee (simulation)`, monde supprimé |
| Reconnexion en cours de partie | Non fait | Mort = élimination ; déconnexion = retrait de la partie |
| Parties privées | Partiel | `/sw private` + party ; non testé avec joueurs |

## 3. Moutons

| Fonctionnalité | État | Preuve / remarque |
|---|---|---|
| 10 types catalogués | Fait | `sw sheep list` : 10 entrées, raretés et paramètres |
| Capacités (10) | Fait (code) | `SheepAbilities` ; simulation : 10 lancers, 0 exception |
| Lancement main / arc | Partiel | Code + consommation d'item ; non testé en jeu |
| Physique, collisions blocs/joueurs, portée, durée de vie | Fait (code) | Tick centralisé, plafond 40/partie ; simulation sans joueur |
| Modèles 3D | Partiel | 10 modèles + textures + sons construits et validés hors ligne ; rendu non vu en jeu |
| Ajout d'un mouton sans toucher au système | Fait | `SheepType` + `SheepDefinition` + `SheepAbility` + YAML |

## 4. Maps

| Fonctionnalité | État | Preuve / remarque |
|---|---|---|
| Génération procédurale (thèmes, îles, centre, secondaires, laines, pads) | Fait | `Map generee sw_celeste_1092 … 3431 ms`, `SW MAP VALIDE` |
| Validation géométrique + matérielle | Fait | Distances 38/38, spawns solides, laines posées |
| Sauvegarde en template | Fait | `Template celeste2 sauvegarde`, dossier `world/` complet |
| Instanciation isolée | Fait | `SW MAP VALIDE - celeste2 (monde bw_sw_celeste2_1)` |
| Nettoyage des mondes (fin de partie + orphelins) | Fait | `cleanupOrphans` + suppression après partie |
| Éditeur d'arène en jeu | Non fait | Sauvegarde/validation/instanciation seulement |

## 5. Interfaces et contenu

| Fonctionnalité | État | Preuve / remarque |
|---|---|---|
| Menu principal, files, encyclopédie, stats, admin | Fait (code) | Compilés, ouverts par `/sw` ; clics non testés en jeu |
| Statistiques séparées, XP, niveaux, top | Fait | `SwStats` dans le profil, `/sw stats`, `/sw top` |
| Défis / succès / cosmétiques SheepWars | Non fait | Non intégrés aux modules défis/cosmétiques existants |
| Replays SheepWars | Partiel | Enregistrement JSON des événements + lecture sur scène réduite ; non vus en jeu |
| Traductions | Fait | 308 clés × 6 langues dont 81 `sw.*` (`tools/check_lang.py`) |
| Resource pack (pack, modèles, sons, build, SHA-1) | Fait | `dist/ChiasseResourcePack.zip`, SHA-1 `d1eca591…`, 45 entrées |
| Envoi automatique du pack | Fait (code) | `resource-pack.yml` (URL + SHA-1) ; non testé avec client |

## 6. Qualité et exploitation

| Fonctionnalité | État | Preuve / remarque |
|---|---|---|
| Compilation | Fait | `mvn -B package` → `BUILD SUCCESS` (JAR 1.1.1) |
| Démarrage serveur | Fait | 19 modules, `Done (23.131s)` |
| Test de fumée des capacités | Fait | `/sw debug simulate` : 10 moutons, 1 neutre, 11 laines, 0 exception |
| Tests unitaires automatisés | Fait | 18 tests JUnit 5 (`SwProgressTest`, `SwStatsTest`, `SheepCatalogTest`, `SheepVariantTest`) → `mvn test` vert |
| Template de map | Fait | génération VALIDE, sauvegarde, ré-instanciation VALIDE (38/38 blocs, 4 pads) |
| Test avec client Minecraft | Non fait | Aucun client dans l'environnement |
| Génération hors thread principal | Fait | plan async + chunks préchargés + pose par tranches : 3 431 ms au total, 659 ms de pose sur 13 ticks, aucun `Can't keep up` ; map 8v8 non mesurée |

---

## 7. Conclusion

SheepWars est jouable de bout en bout côté serveur : file → map → partie → moutons →
élimination → statistiques → nettoyage. Les zones non vérifiées sont toutes liées à
l'absence de client Minecraft (GUI, combat, rendu du pack) et au choix assumé de ne pas
extraire les interfaces de session dans le Core pour cette version.
