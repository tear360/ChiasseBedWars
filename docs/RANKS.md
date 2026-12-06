# Rangs et permissions

Le plugin gère ses rangs sans dépendance externe : pas besoin de LuckPerms ou
d'un autre gestionnaire de permissions. Un rang fournit :

- un **préfixe** affiché dans la tablist et sur le nametag ;
- des **permissions Bukkit** accordées au joueur à la connexion, donc visibles
  par `hasPermission()` dans le plugin comme dans les autres plugins.

L'attribution est enregistrée dans le profil JSON du joueur (`rank`), elle
survit aux redémarrages.

## Fichier `ranks.yml`

Créé au premier démarrage dans `plugins/ChiasseBedWars/ranks.yml` :

```yaml
ranks:
  default:
    display: "&7Joueur"
    prefix: "&7"
    weight: 0
    default: true
    permissions:
      - "chiasse.bedwars.play"
      - "chiasse.bedwars.vote"

  vip:
    display: "&aVIP"
    prefix: "&a[VIP] "
    weight: 10
    permissions:
      - "chiasse.bedwars.rank.vip"
```

| Clé | Rôle |
|---|---|
| `display` | Nom affiché par `/rank list` et `/rank info` |
| `prefix` | Préfixe de tablist/nametag (codes `&` acceptés) |
| `weight` | Priorité ; plus grand = plus haut dans `/rank list` |
| `default` | Rang attribué aux joueurs sans rang (un seul) |
| `permissions` | Nœuds Bukkit accordés ; les jokers `chiasse.bedwars.*` fonctionnent |

Sans `default: true`, le rang de plus faible `weight` sert de rang par défaut.
Si `ranks.yml` est vide ou invalide, un rang `default` de secours est utilisé.

## Commandes

| Commande | Permission | Effet |
|---|---|---|
| `/rank` · `/rank info [joueur]` | — | Voir son rang ou celui d'un joueur |
| `/rank list` | — | Lister les rangs et leur poids |
| `/rank set <joueur> <rang>` | `chiasse.bedwars.rank.manage` ou `chiasse.bedwars.admin` | Attribuer un rang (joueur en ligne ou déjà connecté une fois) |
| `/rank reload` | idem | Recharger `ranks.yml` et réappliquer aux joueurs en ligne |

Alias : `/ranks`, `/rang`. Le rang est stocké dans le profil du joueur ; il est
réappliqué à chaque connexion.

## Permissions fournies

| Nœud | Défaut | Usage |
|---|---|---|
| `chiasse.bedwars.play` | true | Jouer (BedWars) |
| `chiasse.bedwars.vote` | true | Voter pour les maps |
| `chiasse.bedwars.party` / `.friend` / `.guild` | true | Social |
| `chiasse.bedwars.replay` / `.train` / `.cosmetics` | true | Replays, entraînement, cosmétiques |
| `chiasse.bedwars.bugreport` / `.language` | true | Bugs, langue |
| `chiasse.bedwars.sheepwars.play` / `.private` | true | SheepWars |
| `chiasse.bedwars.rank.vip` / `.mvp` / `.media` | false | Marqueurs de rang |
| `chiasse.bedwars.rank.admin` / `.manage` | op | Administration des rangs |
| `chiasse.bedwars.admin` et sous-nœuds | op | Administration complète |

Les permissions par défaut de `plugin.yml` restent actives pour tout le monde :
un rang **ajoute** ses nœuds, il n'en retire pas.

## Fonctionnement

1. `RankStore` lit `ranks.yml` (rechargé par `/rank reload`).
2. `RankListener` applique le rang à la connexion.
3. `RankService` retire les anciennes permissions du joueur puis ajoute chaque
   nœud du rang (`PermissionAttachment`), et met à jour le préfixe de tablist.
4. `/rank set` écrit `profile.rank` et réapplique immédiatement si le joueur est
   en ligne.

## Limites

- Un rang n'accorde que des permissions ; il ne bloque pas celles marquées
  `default: true` dans `plugin.yml`.
- Le préfixe est appliqué à la tablist et au nametag, pas au format du chat :
  le plugin ne gère pas le chat global (laissez le format à un autre plugin si
  vous en utilisez un).
- Le rendu du préfixe en jeu n'a pas été vérifié avec un client Minecraft réel.
