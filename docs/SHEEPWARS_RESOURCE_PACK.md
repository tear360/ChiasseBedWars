# SheepWars — Resource pack

Le mode SheepWars affiche ses moutons avec des modèles 3D fournis par le **Chiasse
Resource Pack**. Ce document couvre l'installation, l'hébergement, la vérification
d'intégrité et le dépannage. Le détail des modèles et de leur édition se trouve dans
[`resource-pack/README.md`](../resource-pack/README.md).

## 1. Ce que contient le pack

| Élément | Détail |
|---|---|
| Format | Minecraft **1.21.4 → 26.2** — `pack_format` 46, `supported_formats` 46–999 |
| Fichier | `ChiasseResourcePack.zip` (~166 Ko, 89 entrées) |
| Modèles | 10 moutons (`assets/chiasse/models/sw_<id>.json`), 15 icônes UI |
| Textures | 20 PNG 64×64 + 15 PNG 16×16 (`assets/chiasse/textures/item/`) |
| Sons | 11 Ogg Vorbis (`chiasse.sheep.*`) |
| Définitions d'items | `sheep_spawn_egg.json` (CMD 1001–1010) et 14 matériaux UI (CMD 2001–2015) |
| Mod client | aucun |

Le pack ne remplace aucune texture vanilla : il ajoute les modèles des moutons, les icônes
des interfaces et leurs sons. Sans pack, les items UI gardent leur matériau vanilla.

## 2. Comment le rendu fonctionne

Un resource pack vanilla ne peut pas modifier la géométrie d'une entité vanilla. Le plugin
utilise donc :

1. une entité **`ItemDisplay`** par mouton en vol (modèle 3D du pack, échelle et rotation
   animées côté serveur) ;
2. une **hitbox serveur** indépendante (sphère/boîte) pour les collisions avec les joueurs,
   les blocs et les autres moutons ;
3. des particules et des sons côté serveur pour le lancement, le vol et l'impact.

Conséquences :

- sans pack, le jeu reste identique côté règles : les moutons apparaissent comme des œufs
  d'apparition ;
- le rendu est cohérent pour tous les joueurs qui ont accepté le pack ;
- aucun mod client n'est nécessaire.

## 3. Installation côté serveur

```text
plugins/ChiasseBedWars/
└── resource-pack.yml
```

Le plugin n'héberge pas le ZIP : il l'envoie depuis l'URL configurée. Configuration
réelle (`ResourcePackService`, `SheepWarsConfig`) :

```yaml
resource-pack:
  # Envoi automatique à la connexion des joueurs
  enabled: true
  # true : le joueur qui refuse est déconnecté par le client ; false : œufs vanilla
  required: false
  # URL HTTPS publique du ZIP
  url: "https://github.com/tear360/ChiasseBedWars/releases/download/v2.1.1/ChiasseResourcePack.zip"
  # SHA-1 hexadécimal minuscule (40 caractères) ; absent/invalide = pack non envoyé
  sha1: "8ce2cd032245c95bab559d3e8680bb4000527b73"
  prompt: "&eChiasse Resource Pack &7: moutons 3D et icônes d'interface"
```

Si `enabled` est `true` mais que `url` est vide, le plugin désactive l'envoi et journalise
un message au démarrage. Si `sha1` est absent ou invalide, le pack n'est pas envoyé (le
client Minecraft exige un hash) et un avertissement est écrit par joueur. Dans les deux cas
le jeu reste jouable avec les œufs vanilla : c'est le comportement attendu, pas une erreur.

## 4. Hébergement du ZIP

Le client exige une URL **HTTPS** directe vers le fichier ZIP.

### GitHub Releases (recommandé)

1. Attacher `dist/ChiasseResourcePack.zip` à la release du plugin.
2. Copier l'URL de l'asset :
   `https://github.com/tear360/ChiasseBedWars/releases/download/<tag>/ChiasseResourcePack.zip`.
3. Renseigner `url` et `sha1` dans `resource-pack.yml`.

L'URL d'une release est stable et mise en cache par GitHub ; elle convient à un serveur de
production.

### Bucket S3 / R2 / MinIO

- Upload du ZIP avec `Content-Type: application/zip`.
- URL publique, ou URL signée de longue durée (le client la télécharge à chaque connexion :
  une URL expirée casse le pack).
- Éviter les URL qui renvoient une page HTML (login, portail captif).

### Serveur web statique

```nginx
location = /ChiasseResourcePack.zip {
    root /var/www/chiasse;
    types { application/zip zip; }
    add_header Cache-Control "public, max-age=86400";
}
```

Tester avec `curl -I` : `200`, `Content-Type: application/zip`, taille attendue.

## 5. Intégrité (SHA-1)

Le SHA-1 est calculé à chaque build :

```bash
python tools/build_resource_pack.py
# OK  dist/ChiasseResourcePack.zip  155579 octets (151.9 Ko)
# SHA-1 5cad72bc4babfabf1b38159b50080f0518861073
```

Le hash est aussi écrit dans `dist/ChiasseResourcePack.sha1`. Il doit être recopié tel quel
dans `resource-pack.yml` (minuscules, sans espaces).

Vérifications manuelles :

```bash
sha1sum dist/ChiasseResourcePack.zip
certutil -hashfile dist\ChiasseResourcePack.zip SHA1   # Windows
```

Un hash différent de celui du serveur fait **rejeter** le pack par les clients
(« Invalid pack »). C'est le symptôme d'un ZIP modifié après calcul, d'un upload tronqué ou
d'un cache intermédiaire.

## 6. Pack obligatoire ou facultatif

| `required` | Comportement | Quand l'utiliser |
|---|---|---|
| `false` (défaut) | Le joueur peut refuser ; il voit des œufs de mouton à la place des modèles 3D, le gameplay est inchangé | Serveur public |
| `true` | Le joueur qui refuse est déconnecté avec `kick-message` | Événement, compétition, serveur privé |

Recommandation : rester en `false`. Le pack est **cosmétique** ; forcer le téléchargement
ajoute un point de friction et des faux positifs (proxy, antivirus, connexion lente).

## 7. Joueurs qui refusent le pack

- `required: false` : le joueur peut refuser ; il voit les œufs de mouton, le gameplay est
  inchangé.
- `required: true` : le client affiche l'écran de téléchargement et refuse la connexion si
  le pack est rejeté ; prévenez les joueurs à l'avance et indiquez comment accepter
  (menu *Options → Resource Packs*).
- Le pack est renvoyé à chaque connexion (`enabled: true`) : un joueur qui l'a supprimé le
  reçoit de nouveau.

## 8. Limites connues

- **Plage de formats déclarée 46–999** : le pack est accepté de 1.21.4 à 26.2 (format 88)
  sans avertissement d'incompatibilité. Les définitions d'items utilisent encore
  `custom_model_data` (format 1.21.4), qui reste pris en charge mais déprécié en 26.2 ;
  le rendu sur un client 26.2 n'a pas été vérifié dans cet environnement.
- Pas d'animations squelettiques : les modèles sont des modèles d'items, animés par la
  transformation de l'`ItemDisplay` côté serveur.
- Pas de fichier de langue fourni (il remplacerait le `en_us.json` vanilla) : les clés
  `chiasse.subtitle.*` restent brutes si les sous-titres sont activés. Fusionner
  `resource-pack/SOURCES/subtitles_fr.json` dans un pack de langue si nécessaire.
- Le pack ne contient que les moutons : aucune texture de bloc, de ciel ou d'interface.

## 9. Dépannage

| Symptôme | Cause probable | Correction |
|---|---|---|
| Les moutons sont des œufs | Pack refusé, URL vide, `enabled: false` ou SHA-1 absent | Vérifier `resource-pack.yml`, puis `/sw debug` |
| « Invalid pack » / « Failed to download » | SHA-1 différent, URL non-HTTPS, redirection HTML | Recalculer le SHA-1, tester `curl -I` |
| Téléchargement très lent | ZIP servi sans cache, hébergement distant | Activer le cache HTTP, héberger près des joueurs |
| Modèles invisibles mais sons OK | `custom_model_data` non reçu | Vérifier que le plugin pose bien le composant `minecraft:custom_model_data` (CMD 1001–1010) |
| Modèles décalés / à l'envers | Transformation de l'`ItemDisplay` | Ajuster l'échelle/rotation côté plugin, pas dans le pack |
| Pack appliqué mais moutons vanilla | Le joueur a un pack prioritaire au-dessus | Monter le pack Chiasse en haut de la liste |
| Erreur de parsing au chargement | JSON invalide | `python tools/build_resource_pack.py` doit échouer avant publication |

## 10. Vérifications effectuées

- `python tools/build_resource_pack.py` : validation de 89 fichiers, 10 modèles, 15 icônes UI,
  11 sons, puis écriture du ZIP et du SHA-1.
- Contrôle indépendant du ZIP : chaque entrée de `items/sheep_spawn_egg.json` résout vers un
  modèle présent, chaque texture déclarée existe, chaque son de `sounds.json` existe ;
  chaque icône UI a son modèle et sa définition d'item.
- Rendu isométrique hors-ligne (`SOURCES/preview.png`) : proportions et UV vérifiés, aucune
  face dégénérée.
- **Non vérifié** : rendu en jeu avec un client Minecraft 1.21.4 (aucun client disponible
  dans l'environnement de build). À contrôler en jeu : position du modèle dans la hitbox,
  échelle de l'`ItemDisplay`, netteté des textures en main et au sol.
