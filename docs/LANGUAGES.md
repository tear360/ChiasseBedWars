# Langues et traductions

Le plugin est livré en **six langues** : français (par défaut), anglais, allemand, espagnol,
italien et russe.

| Code | Langue | Nom natif |
|---|---|---|
| `fr` | Français (défaut) | Français |
| `en` | Anglais | English |
| `de` | Allemand | Deutsch |
| `es` | Espagnol | Español |
| `it` | Italien | Italiano |
| `ru` | Russe | Русский |

---

## 1. Choisir la langue

### Par joueur

```text
/language               # ouvre le menu des langues (6 entrées, langue courante surlignée)
/language en            # change directement (fr, en, de, es, it, ru)
/bw language            # équivalent, conservé pour compatibilité
/bw lang de             # alias
```

Le choix est enregistré dans le profil du joueur
(`plugins/ChiasseBedWars/players/<uuid>.json`, champ `settings.language`) et s'applique
immédiatement à tous les messages qui lui sont adressés : chat, aide, files, parties,
erreurs, signalements de bugs, etc. Un joueur sans préférence utilise la langue du serveur.

Permission : `chiasse.bedwars.language` (activée par défaut).

Les fichiers `plugins/ChiasseBedWars/lang/messages_<code>.yml` sont copiés au premier
démarrage et servent de surcharge : tant qu'ils existent, ce sont eux qui font foi. Après
une mise à jour du plugin, supprime ce dossier (ou les fichiers concernés) pour reprendre
les textes embarqués ; les clés absentes d'une surcharge retombent déjà sur le fichier du
JAR, donc aucun message ne manque.

### Par le serveur

```yaml
# config.yml
language: fr
```

Ou, depuis la console (pratique pour tester) :

```text
bw language en      # change la langue par défaut et écrit config.yml
bw language fr
```

---

## 2. Fichiers de traduction

Deux niveaux :

1. **Traductions embarquées** dans le JAR : `lang/messages_<code>.yml`
   (source du projet : `src/main/resources/lang/`).
2. **Surcharges** dans le dossier de données :
   `plugins/ChiasseBedWars/lang/messages_<code>.yml`, créés au premier démarrage à partir
   des fichiers embarqués. Toute modification y est conservée aux redémarrages et ne
   nécessite pas de recompiler.

Format : YAML plat, une clé par message, valeur entre guillemets.

```yaml
prefix: "&8[&c&lChiasse&f&lBW&8] &r"
general.no-permission: "&cTu n'as pas la permission."
bugs.submitted: "&aBug signalé avec l'identifiant &f#{id}&a. Merci !"
```

Règles de formatage :

- les codes couleur classiques (`&c`, `&7`, `&l`, `&m`, `&r`…) sont conservés tels quels ;
- les placeholders `{nom}` et `%nom%` sont remplacés au moment de l'envoi ; gardez-les
  exactement (mêmes noms) ;
- les messages multi-lignes utilisent `\n` dans la valeur (YAML entre guillemets doubles) ;
- le préfixe du plugin est ajouté automatiquement pour les messages « chat » ; il se
  configure via la clé `prefix` (ou `messages.yml` à la racine du dossier de données).

---

## 3. Ordre de résolution d'un message

Pour un joueur donné :

1. `messages.yml` (surcharge globale historique) — uniquement pour la langue par défaut ;
2. `lang/messages_<code>.yml` du dossier de données (surcharge du serveur) ;
3. `lang/messages_<code>.yml` embarqué dans le JAR ;
4. si la clé n'existe pas dans cette langue : même chaîne dans la langue par défaut ;
5. si elle n'existe nulle part : messages par défaut enregistrés par les modules (français) ;
6. en dernier recours : `<message manquant: clé>`.

Autrement dit, une traduction incomplète n'affiche jamais de trou : elle retombe sur le
français clé par clé.

---

## 4. Ajouter ou corriger une traduction

1. Copier `src/main/resources/lang/messages_fr.yml` vers
   `src/main/resources/lang/messages_<code>.yml`.
2. Traduire les valeurs, sans toucher aux clés, aux codes couleur ni aux placeholders.
3. Recompiler (`mvn package`) ou déposer le fichier dans
   `plugins/ChiasseBedWars/lang/` pour un test immédiat (redémarrage requis).

Outils du dépôt :

```bash
python tools/extract_messages.py      # régénère lang/messages_fr.yml depuis le code
python tools/add_language_keys.py     # reporte les clés du système de langues
python tools/check_lang.py            # vérifie parité des clés / placeholders
```

`extract_messages.py` fait foi : la liste des messages vient des modules
(`messages.registerDefaults(...)`). Après ajout d'un message dans le code, régénérez
`messages_fr.yml`, puis complétez les cinq autres langues.

---

## 5. Ce qui est traduit

- 227 clés de messages : général, aide (`/bw help`), files, parties, matchmaking, lobby,
  défis, amis, guildes, entraînement, replays, bugs, statistiques, administration,
  saisons, cosmétiques, et tout le système de langues.
- Les textes produits par les GUI construits en ligne (libellés d'items du panneau
  d'administration, par exemple) sont encore en français : ils ne passent pas par les clés
  de messages. Les messages envoyés au chat et les titres de menus configurés le sont.

---

## 6. Vérifications effectuées

Sur le serveur de test Paper 1.21.4 :

- démarrage, création des six fichiers dans `plugins/ChiasseBedWars/lang/` ;
- `bw language en` → aide et messages en anglais ; `bw language ru` → aide en russe ;
  `bw language fr` → retour au français, `config.yml` remis à `language: fr` ;
- `bw language xx` → « Unknown language: xx. Choices: fr, en, de, es, it, ru » ;
- parité des clés entre les six fichiers (227 clés identiques).

Non vérifié : le parcours en jeu du menu `/language` et la persistance du choix par
joueur, faute de client Minecraft dans l'environnement de développement (le code écrit dans
le profil et sauvegarde via `ProfileStore`).
