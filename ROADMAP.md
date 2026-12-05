# Feuille de route

État actuel : version 1.1.0, plateforme à deux modes (BedWars + SheepWars), vérifiée par
compilation et par serveur de test, sans client Minecraft.

---

## 1. Priorité haute — vérification en jeu

| Étape | Pourquoi |
|---|---|
| Session complète avec 2 clients (connexion, file, map, combat, mort, victoire) | Valider ce que la simulation serveur ne couvre pas |
| Contrôle du resource pack en jeu (échelle, position, netteté, sons) | Le rendu `ItemDisplay` n'a jamais été vu |
| Parcours des GUI (menu principal, encyclopédie, stats, admin) | Clics, rafraîchissements, fermetures |
| Replay joué en jeu | Vérifier la scène réduite et les trajectoires |

## 2. Priorité haute — robustesse

- **Génération hors tick** : appliquer l'option B de `docs/PERFORMANCE.md` (blueprint async
  + pose par lots de 2 ms/tick) à `SwMapGenerator`.
- **Reconnexion** : réserver la place d'un joueur déconnecté pendant 60 s au lieu de
  l'éliminer.
- **Tests unitaires** : extraire la géométrie de validation, la courbe d'XP et le tirage
  pondéré dans des classes testables, ajouter JUnit + surefire.
- **Parties privées complètes** : choix de la map, des règles, du nombre de moutons, de la
  fréquence de distribution, des vies, de la durée.

## 3. Priorité moyenne — contenu

- **Variantes** : exposer `RAPID` et `CHAOS` dans les files et les parties privées
  (l'intervalle de distribution existe déjà).
- **Défis et succès SheepWars** : brancher le module défis sur `SwStats`.
- **Cosmétiques** : trainer de lancement (clé `sheepwars.cosmetics.trails` déjà lue),
  effets d'impact, sons alternatifs, boutique commune aux deux modes.
- **Éditeur d'arène en jeu** : définir spawns, limites, laines et pads sur place, puis
  sauvegarder sans passer par `arena.json`.
- **Rotation des maps** : appliquer `sheep-maps.yml` (`rotation.avoid-last`).
- **Plus de variantes de moutons neutres** et de laines magiques configurables.

## 4. Priorité moyenne — architecture

- Extraire `GameSession`, `GameArena`, `GameQueue`, `GamePlayer`, `GameStatistics` dans le
  Core et faire implémenter ces interfaces par BedWars et SheepWars.
- Panneau d'administration unifié (un onglet par mode) réutilisant `AdminService`.
- Replays : format commun, lecteur unique, mode « suivre un mouton ».

## 5. Priorité basse — finition

- Traduire les libellés d'items construits en ligne (GUI SheepWars et BedWars).
- Support Folia (hors périmètre actuel).
- Statistiques multi-serveurs (base de données) — actuellement JSON local.
- Site de documentation généré depuis `docs/`.

---

## 6. Ce qui n'est pas prévu

- Modification de la géométrie des entités vanilla par resource pack (impossible en
  vanilla) : le rendu restera `ItemDisplay` + hitbox serveur.
- Remplacement de BedWars par SheepWars : les deux modes restent indépendants.
