# Génération de maps hors du thread principal

Ce document explique pourquoi la génération bloque aujourd'hui, ce qui a déjà été
optimisé, et les trois façons de la sortir du thread principal — avec le détail
d'implémentation pour chacune.

État actuel : BedWars génère encore sur le thread principal (**2,2 s à 3,8 s** pour une
arène complète, dont ~1 à 1,8 s de chargement de chunks et ~0,2 à 0,5 s de pose de blocs),
acceptable pour une commande d'administration. L'option B est **implémentée pour SheepWars**
(`SwMapGenerator`) : 3 431 ms au total hors thread principal, 659 ms de pose réparties sur
13 ticks, aucun `Can't keep up` sur le serveur de test.

---

## 1. Pourquoi un simple `runTaskAsynchronously` ne fonctionne pas

```java
// NE PAS FAIRE
plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> generator.generate(...));
```

Tout ce que fait `MapGenerator` passe par l'API Bukkit :

- `WorldCreator#createWorld` doit être appelé sur le thread principal ;
- `World#getChunkAt` et `World#getBlockAt(...).setBlockData(...)` ne sont pas thread-safe ;
- le chunk system de Paper a besoin des ticks du thread principal pour faire progresser
  les chargements. Un `getChunkAtAsync(...).join()` sur le thread principal **interbloque**
  (testé : le serveur reste bloqué jusqu'au watchdog).

Il faut donc découper le travail selon *qui* a le droit de le faire :

| Étape | Thread autorisé | Coût |
|---|---|---|
| Calcul de la map (positions, matériaux, métadonnées) | n'importe quel thread | négligeable (quelques ms) |
| Création du monde | thread principal | ~1 s (préchargement de spawn) |
| Chargement/génération des chunks | chunk system (asynchrone) | ~1 à 1,8 s |
| Pose des blocs | thread principal | ~0,2 à 0,5 s |
| Validation (lecture de blocs) | thread principal | ~40 ms |

Tout le reste (horodatage, sauvegarde JSON, copie de monde) est déjà asynchrone ou
négligeable.

---

## 2. Option A — Pré-générer et figer en templates (déjà en place, recommandée)

C'est la solution sans code supplémentaire :

```text
/bw map generate <thème> <mode>     # hors heures de pointe
/bw map save <nom> <arène>          # fige la map en template
```

En jeu, `ArenaService` instancie ensuite les templates par **copie de dossier de monde**
(rapide, pas de génération), et la génération procédurale ne sert que de secours.

C'est la seule option qui ne coûte *rien* pendant une partie. Elle doit rester la
stratégie par défaut d'un serveur en production.

---

## 3. Option B — Planification asynchrone + application par lots (tick budget)

Objectif : ne jamais dépasser ~2 ms de travail par tick sur le thread principal.

### 3.1 Découpage

1. **Plan (thread async)** : `MapGenerator` ne pose plus de blocs, il produit un
   `MapBlueprint` immuable :

   ```java
   public final class MapBlueprint {
       public final List<Placement> blocks;   // (x, y, z, BlockData)
       public final Arena arena;              // métadonnées, équipes, générateurs
   }
   ```

   Les calculs (formes d'îles, ponts, décorations) sont déjà purement mathématiques :
   ils peuvent tourner sur un worker sans toucher au monde.

2. **Création du monde (thread principal)** : `WorldService.createVoidWorld(...)` puis
   demande de chargement des chunks utiles **sans bloquer** :

   ```java
   List<CompletableFuture<Chunk>> loads = new ArrayList<>();
   for (long key : chunks) {
       loads.add(world.getChunkAtAsync((int) (key >> 32), (int) key, true));
   }
   CompletableFuture.allOf(loads.toArray(new CompletableFuture[0]))
           .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> apply(blueprint)));
   ```

   `thenRun` sans `runTask` exécuterait la suite sur un thread du chunk system : le
   `runTask` est indispensable pour revenir sur le thread principal.

3. **Application par lots (thread principal)** : une tâche répétée consomme le blueprint
   avec un budget de temps par tick :

   ```java
   new BukkitRunnable() {
       private int index = 0;
       @Override public void run() {
           long deadline = System.nanoTime() + 2_000_000L; // 2 ms
           while (index < blueprint.blocks.size() && System.nanoTime() < deadline) {
               Placement p = blueprint.blocks.get(index++);
               world.getBlockAt(p.x, p.y, p.z).setBlockData(p.data, false);
           }
           if (index >= blueprint.blocks.size()) {
               cancel();
               validateAndPublish(blueprint.arena); // puis complete(future)
           }
       }
   }.runTaskTimer(plugin, 1L, 1L);
   ```

4. **API** : exposer `CompletableFuture<Arena> generateAsync(...)` dans `MapService` et
   faire attendre la commande (`/bw map generate`) en affichant la progression. Les
   appelants synchrones (`ArenaService`, `AdminService`) passent par la future et créent
   la partie à la complétion.

### 3.2 Coût réel

Avec 2 ms/tick, ~60 000 blocs se posent en 30 à 60 ticks (1,5 à 3 s) sans jamais dépasser
le budget d'un tick : plus de watchdog, plus de « Can't keep up ». La map arrive un peu
plus tard, mais le serveur reste fluide.

### 3.3 Points d'attention

- Une arène en cours de construction doit être marquée `building` et refusée par les
  files d'attente tant que la future n'est pas terminée.
- Si le serveur s'arrête en cours de construction, le monde partiel doit être supprimé
  au démarrage (`WorldService.cleanupOrphans` s'en charge déjà pour `bw_arena_*`).
- La validation doit tourner **après** la dernière pose de bloc (même tick).

---

## 4. Option C — Générer dans le `ChunkGenerator` (vraiment hors thread)

Paper génère les chunks sur ses threads de travail. En déplaçant la construction de la
map dans un `ChunkGenerator` personnalisé, la quasi-totalité du travail (calcul + pose des
blocs) se fait **pendant la génération des chunks**, donc hors du thread principal.

```java
public final class ArenaChunkGenerator extends ChunkGenerator {

    private final MapBlueprint blueprint; // ou (seed, thème, mode) + calcul déterministe

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        for (Placement p : blueprint.inChunk(chunkX, chunkZ)) {
            data.setBlock(p.x & 15, p.y, p.z & 15, p.data);
        }
    }
}
```

Puis `WorldCreator.generator(new ArenaChunkGenerator(...))` et un chargement des chunks
utiles ; le chunk system fait le reste en parallèle.

Avantages : coût côté thread principal réduit à la création du monde et à la validation.
Limites :

- le générateur doit être **déterministe et sans état partagé** (il est appelé en
  parallèle sur plusieurs chunks) ;
- il faut conserver le blueprint ou la seed pour retrouver les métadonnées (spawns, lits,
  générateurs) — c'est déjà le cas puisque tout dérive de la seed ;
- `WorldCreator` ne permet pas de changer de générateur à chaud : un monde par map ;
- les entités (PNJ) et les blocs dépendant de voisins (lits, portes) doivent être posés
  après coup, sur le thread principal.

C'est l'architecture la plus performante, mais la plus intrusive : elle suppose de
réécrire `MapGenerator` en « calcul pur » puis « écriture via ChunkData ».

---

## 5. Comparaison

| Approche | Blocage du thread principal | Effort | Recommandation |
|---|---|---|---|
| A. Templates pré-générés | aucun en jeu | nul (déjà là) | **par défaut en production** |
| B. Plan async + lots de 2 ms | ≤ 2 ms/tick | moyen | bon compromis si génération à la demande |
| C. `ChunkGenerator` | ~création + validation | élevé | si génération fréquente à grande échelle |

BedWars utilise toujours `generate` synchrone (2 à 4 s), suffisant pour `/bw map generate`
et `/bw map save`. SheepWars applique l'option B : `SwMapGenerator.plan` calcule la
géométrie hors thread principal, les chunks touchés sont générés via `getChunkAtAsync`
(sans `join`, qui deadlockerait le thread principal), puis `place` pose les blocs par
tranches de `SLICE_MILLIS` (12 ms) par tick, avec un garde-fou à 600 ticks.

---

## 6. Ce qui a déjà été optimisé

- Préchargement limité aux chunks réellement utilisés (disques des îles + couloirs de
  ponts, test segment/rectangle exact) au lieu de toute la zone englobante.
- `BlockData` créés une fois par matériau (au lieu d'un par bloc), écritures d'air
  inutiles supprimées.
- Timings par étape mesurés pendant la mise au point, instrumentation retirée depuis ;
  la durée globale reste journalisée par `MapServiceImpl` (« Map … générée en … ms »).
- Ponts rasterisés comme segment épais, ce qui supprime les trous diagonaux sans coût
  supplémentaire notable.
