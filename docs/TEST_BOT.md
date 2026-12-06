# Tester le plugin en jeu avec un bot headless

Le bot est un **client Minecraft protocolaire** (MCProtocolLib, protocole natif 26.2) :
il se connecte au serveur comme un joueur, sans fenêtre ni rendu graphique. Il lit
le chat, les titres/sous-titres, l'action bar et la tablist, exécute des commandes
et clique dans les menus. C'est ce qui permet de tester le plugin « en jeu » sans
client Minecraft et sans toucher à ta souris.

## Ce qu'il faut

- Java 25 pour builder le plugin (l'API Paper 26.2 est compilée en Java 25) ; le bot lui-même tourne avec Java 21+
- Maven 3.9
- Un serveur Paper 26.2 avec le plugin et **`online-mode=false`**
  (le bot n'a pas de compte Microsoft ; en online-mode=true il ne peut pas entrer)
- Le port du serveur joignable depuis la machine où tourne le bot

## Compiler le bot

```bash
cd tools/mcbot
mvn -B package
```

Résultat : `tools/mcbot/target/mcbot.jar` (JAR autonome, dépendances incluses).

## Lancer un test

```bash
java -jar tools/mcbot/target/mcbot.jar \
  --host 127.0.0.1 --port 25566 --name TestBot \
  --script tools/mcbot/scenarios/smoke.txt
```

Options :

| Option | Rôle | Défaut |
|---|---|---|
| `--host` | adresse du serveur | `127.0.0.1` |
| `--port` | port du serveur | `25566` |
| `--name` | pseudo du bot (hors-ligne) | `TestBot` |
| `--script` | fichier de scénario | aucun |
| `--stay` | durée de connexion sans script (ms) | `5000` |
| `--debug` | journalise chaque paquet reçu | off |

La sortie ressemble à :

```
[12:04:41.427] CHAT » [BW] GO ! Détruisez les lits ennemis.
[12:04:41.428] TITLE » C'EST PARTI
[12:04:41.428] SUBTITLE » Bonne chance !
```

Tags utiles : `CHAT`, `TITLE`, `SUBTITLE`, `ACTIONBAR`, `TABLIST`, `MENU`,
`CONTENT`, `PASS`, `FAIL`, `KICK`, `ERREUR`.

## Écrire un scénario

Une ligne = une action. Les lignes vides et `#` sont ignorées.

| Ligne | Effet |
|---|---|
| `wait 2500` | attend 2,5 s |
| `cmd /bw join solo` | exécute une commande (le `/` est optionnel) |
| `expect 3000 File` | vérifie qu'un texte apparaît sous 3 s → `PASS`/`FAIL` |
| `use 0` | clic droit avec l'item en main (slot hotbar 0 = boussole) |
| `click 11` | clic gauche sur le slot 11 du menu ouvert |
| `close` | ferme le menu |
| `mark === étape ===` | marqueur dans la sortie |
| `quit` | déconnecte le bot |

Exemple (`tools/mcbot/scenarios/smoke.txt`) :

```
wait 3000
cmd /bw join solo
wait 2000
expect File
cmd /bw leave
quit
```

Conseil : attends 2 à 3 s après la connexion avant la première commande
(le temps que le lobby et les items soient envoyés).

## Scénarios fournis

| Fichier | Test |
|---|---|
| `smoke.txt` | lobby, `/rank info`, files BedWars et SheepWars, refus de permission |
| `rank.txt` | rang attribué en console, wildcard admin, `/rank reload`, retour au défaut |
| `verify-default.txt` | rang par défaut réappliqué et gestion refusée |
| `menu.txt` | ouverture du menu des modes avec la boussole |
| `menu-click.txt` | ouverture du menu puis clic sur un mode (navigation GUI) |
| `games.txt` | plateforme bi-mode : `/games list`, join BedWars, leave, join SheepWars, leave |
| `game1.txt` / `game2.txt` | deux bots en file Solo → countdown → lancement de partie |

Deux bots en parallèle (pour lancer une vraie partie Solo) :

```bash
JAVA=java
$JAVA -jar tools/mcbot/target/mcbot.jar --name BotOne --script tools/mcbot/scenarios/game1.txt > /tmp/bot1.log 2>&1 &
$JAVA -jar tools/mcbot/target/mcbot.jar --name BotTwo --script tools/mcbot/scenarios/game2.txt > /tmp/bot2.log 2>&1 &
wait
grep -E "CHAT|TITLE|SUBTITLE" /tmp/bot1.log
```

## Tester sur ton serveur

1. Démarre ton serveur Paper avec le plugin.
2. Vérifie `online-mode=false` dans `server.properties`
   (ou passe par un serveur de test séparé : ne désactive pas l'online-mode
   d'un serveur public).
3. Lance le bot avec l'adresse et le port de ce serveur :
   ```bash
   java -jar tools/mcbot/target/mcbot.jar --host <ip-ou-domaine> --port 25565 --name TestBot --script tools/mcbot/scenarios/smoke.txt
   ```
4. Si le serveur est sur une autre machine et n'est pas joignable, ouvre le port
   (pare-feu/routeur) ou utilise un tunnel :
   ```bash
   ssh -L 25566:127.0.0.1:25566 utilisateur@machine-du-serveur
   # puis, en local :
   java -jar tools/mcbot/target/mcbot.jar --host 127.0.0.1 --port 25566 ...
   ```
5. Aucun mot de passe ni identifiant n'est nécessaire : le bot se connecte en
   hors-ligne avec un simple pseudo.

Le bot ne résout pas les enregistrements SRV : si ton adresse en a un (hébergeur
comme Falix), indique le port renvoyé par le SRV. Exemple pour
`bedwarssah.falix.gg` :

```bash
java -jar tools/mcbot/target/mcbot.jar --host bedwarssah.falix.gg --port 21812 \
  --name TestBot --script tools/mcbot/scenarios/smoke.txt
```

Pour me faire tester ton serveur : il suffit qu'il soit joignable depuis cette
machine (adresse + port), avec `online-mode=false`. Je lance alors le bot ici,
je lis les messages reçus et je corrige les bugs trouvés.

## Ce que le bot ne peut pas faire

- **Pas de rendu** : il vérifie le texte et les paquets, pas les couleurs ni le
  rendu visuel réel.
- **Physique limitée** : il reste immobile. Assez pour le lobby, les files, les
  menus et le démarrage d'une partie ; pas pour jouer un match complet
  (déplacement, combat, pose de blocs).
- **Pas de compte Microsoft** : online-mode=true n'est pas supporté.
- Les clics de menu se font par numéro de slot (voir `CONTENT` dans la sortie).

## Dépannage

| Symptôme | Cause / solution |
|---|---|
| `Unexpected hello packet` | un `ClientListener` a été ajouté en double : `MinecraftProtocol` l'installe déjà |
| `disconnect.timeout` | garder la gestion manuelle des keepalives (déjà le cas) et répondre seulement en état GAME |
| `disconnect.genericReason` | lire la stacktrace dans `logs/latest.log` du serveur |
| Connexion locale étrange | vider `JAVA_TOOL_OPTIONS` (un proxy SOCKS global peut casser le loopback) |
| Version différente de 26.2 | changer la version de `org.geysermc.mcprotocollib:protocol` dans `tools/mcbot/pom.xml` |

## Notes

- Le bot n'est pas inclus dans le JAR du plugin : c'est un outil de développement
  dans `tools/mcbot`.
- Il se connecte comme un joueur normal : les plugins anti-bot ou une whitelist
  peuvent le bloquer. Sur un serveur public, demande l'autorisation avant de
  lancer un bot.
