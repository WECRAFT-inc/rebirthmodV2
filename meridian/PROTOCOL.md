# Protocole Meridian · mod ↔ ordinateur de bord

Version du protocole : **1**. Tout est en JSON UTF-8.

Le Worker Cloudflare fait **autorité** : il garde l'état du vaisseau, les noms, le registre du personnel et toutes les règles d'accès. Le mod, lui, fait **la physique** : il détecte la forme du vaisseau, mesure l'environnement, applique les ordres (portes, air, alarmes, éjection) et contrôle les badges en local grâce à la liste d'accès que le Worker lui pousse.

```
 Serveur Minecraft (mod)  ──WebSocket /api/mod/ws──▶  Worker + Durable Object « Ship »  ◀──WebSocket /api/ws──  Consoles (MCEF en jeu, navigateur admin)
   structure, télémétrie,                               état, permissions, journal,                         actions des joueurs
   joueurs, acks                                        commandes, ACL
```

## 1. Authentification

| Qui | Comment |
|---|---|
| Mod (serveur) | En-tête `Authorization: Bearer <MOD_TOKEN>` sur `/api/mod/*`, WebSocket compris. |
| Joueur en jeu | Le mod demande un jeton pour ce joueur et ce terminal (`/api/mod/session`), puis ouvre l'URL retournée dans le navigateur intégré. Le jeton est signé (HMAC), valable 8 h, et lie la console à **la puce du joueur** et **au bloc terminal**. |
| Toi (admin hors jeu) | Ouvre `https://<worker>/?admin=<ADMIN_KEY>`. La clé est échangée contre un jeton puis retirée de l'adresse. |

Le joueur ne choisit jamais son identité côté site : elle vient du jeton. Un terminal n'ouvre que les pages configurées pour lui (page **Réglages → Terminaux**).

## 2. Connexion WebSocket du mod

`wss://<worker>/api/mod/ws` avec l'en-tête Bearer. Premier message à envoyer :

```json
{ "type": "hello", "protocol": 1, "server": "rebirth-event" }
```

Le Worker répond `welcome`, renvoie toutes les commandes non acquittées, puis la liste d'accès (`acl`).

Tout message du mod peut porter un `reqId` : la réponse revient avec le même `reqId`.

### 2.1 Structure du vaisseau (mod → Worker)

Envoyée au démarrage du serveur et après chaque modification de la coque. Les **identifiants doivent être stables** : c'est sur eux que le site accroche les noms, les règles d'accès et les sections. La première structure reçue remplace le vaisseau de démonstration.

```json
{
  "type": "structure",
  "decks": [
    { "id": "P1", "name": "Pont 1", "kind": "hull", "order": 0, "y0": 200, "y1": 215 },
    { "id": "RB", "name": "Anneau Bêta", "kind": "ring", "order": 7 }
  ],
  "rooms": [
    { "id": "z-0042", "deck": "P1", "name": "Zone 42", "kind": "room",
      "rects": [[120, 0, 180, 72], [180, 40, 200, 72]], "volume": 9216, "section": null }
  ],
  "doors": [
    { "id": "121", "deck": "P1", "x": 150, "z": 72, "rooms": ["z-0042", "z-0001"], "size": "3×3", "airtight": true }
  ],
  "sections": [
    { "id": "beta-n", "name": "Bêta Nord", "ejectable": true, "rooms": ["z-0101", "z-0102"] }
  ],
  "terminals": [
    { "id": "T-0003", "room": "z-0042", "name": "Console passerelle" }
  ]
}
```

- `rooms[].rects` : empreinte au sol en coordonnées de blocs `[x1, z1, x2, z2]`, dans le repère du pont. Une pièce en L = plusieurs rectangles. C'est ce que la console dessine.
- Une pièce = un **compartiment scellé** détecté par le mod. Le nom est facultatif ; le site garde celui que l'équipage lui donne.
- `doors[].id` : le numéro de la porte (« la 9, la 7, la 121 »). `name` est facultatif : sans lui, la console nomme la porte par la pièce qu'elle dessert (`rooms`).
- `sections` : facultatif. L'équipage peut aussi créer des sections sur le site.

### 2.2 Télémétrie (mod → Worker)

Toutes les 1 à 2 secondes. N'envoyer que ce qui change est permis ; `full: true` signale que `players` contient **tous** les joueurs connectés (les autres passent hors ligne).

```json
{
  "type": "telemetry", "full": true,
  "rooms": { "z-0042": { "p": 98.4, "o2": 20.1, "co2": 0.3, "t": 19.5, "g": 1.0, "power": true, "fire": false, "breach": false } },
  "doors": { "121": { "open": true } },
  "players": [
    { "uuid": "5f1c…", "mcName": "Eliott", "room": "z-0042",
      "vitals": { "alive": true, "hp": 17, "maxHp": 20, "food": 14, "o2": 100 } }
  ],
  "stocks": { "fuel": 81, "water": 74, "food": 68, "o2": 88, "parts": 42 }
}
```

Quatre blocs facultatifs décrivent le vaisseau lui-même :

- `life` : ce que montre la page Machines. `mode` (`normal`, `secours`, `plombs`), `why` (cause des plombs sautés), `reactor`, `reactors`, `fuel` (0 à 1), `fuelMin` (minutes de jeu restantes), `hatch` (trappes extérieures ouvertes), `wear` (état du réacteur, 1 = neuf), `fireAt` (état sous lequel des feux partent), `fires` (`[{ id, zone, room, sec, on, can }]` : pièces en feu, depuis combien de secondes, extinction en cours, extinction possible), `air`, `oxy`, `co2` (l'air est produit ; oxygène ; recyclage), `leaks` (parois qui fuient), `o2` et `n2` (0 à 1), `o2Min`, `rooms`, `starved`, `water` et `waterCap` (mB), `waterMin`, `ergol` et `ergolCap` (mB), `am` et `amCap` (g), `frozen`, `played` (secondes de jeu), `machines` : `[{ id, name, room, st }]` avec `st` = `marche`, `arret`, `panne` ou `eteinte`.
- `power` : `mode`, `blown`, `breakers` (compteurs : `name`, `kind`, `open`, `parent`, `room`, `deck`), `devices` (`id`, `label`, `f` = 0 ou 1, `vital`, `panel`, `cut`), `roomsOff`.
- `damage` : les avaries en cours, `[{ id, label, kind, cause, room, since, repair, x, y, z, fault, silent }]` ; `kind` = `panne` (une machine) ou `hull` (une paroi) ; `fault` = identifiant de l'avarie de la console ; `silent` : cachée à l'équipage.
- `comms` : `jammer` (un brouilleur est actif), `out` : ceux qui sont hors du vaisseau, `[{ uuid, n, q, via, at }]` ; `q` = signal en %, `via` = `espace`, `antenne`, `balise`, `faible` ou `absent`, `at` = lieu en clair.

Unités : pression en kPa, O₂ et CO₂ en %, température en °C, gravité en g, `vitals.o2` = réserve du lifepack en %.

### 2.3 Joueurs (mod → Worker)

À la première connexion, le mod demande son nom au joueur, puis :

```json
{ "type": "player.register", "uuid": "5f1c…", "name": "Elit", "mcName": "Eliott" }
```

Le joueur apparaît sur la page **Équipage** « à affecter », niveau 0. Un responsable (ou toi) lui donne grade, rôle, groupe, équipe et niveau.

Le métier vient de l'organisation (`config/rebirth/attributions.json` du serveur). Le mod l'envoie, et la console en tire le niveau d'accès et les étiquettes de porte ; elle ne le change pas elle-même :

```json
{ "type": "job.set", "uuid": "5f1c…", "job": "Chef de soute", "level": 5, "tags": ["soute"], "untag": [], "team": "jour", "by": "SYSTÈME" }
```

### 2.4 Ouvrir une console en jeu

Quand un joueur clique sur un bloc terminal :

```http
POST /api/mod/session
Authorization: Bearer <MOD_TOKEN>
{ "uuid": "5f1c…", "name": "Elit", "terminal": "T-0003", "admin": false }
→ { "token": "…", "url": "https://<worker>/?t=…" }
```

Le serveur envoie `url` au client du joueur (paquet réseau du mod), qui l'ouvre dans le navigateur intégré. Mettre `admin: true` pour un opérateur du serveur.

### 2.5 Badges et portes

Le Worker pousse à chaque changement :

```json
{ "type": "acl", "admins": ["uuid-admin"],
  "doors": { "121": { "locked": false, "lockdown": false, "broken": false, "public": false, "allow": ["uuid1", "uuid2"] } } }
```

Contrôle local quand une puce est présentée :

1. admin → ouvre ;
2. `broken`, `lockdown` ou `locked` → refuse ;
3. `public` ou uuid dans `allow` → ouvre ; sinon refuse.

Pour journaliser le passage (facultatif, utile pour les enquêtes) :

```json
{ "type": "door.check", "reqId": 7, "uuid": "5f1c…", "door": "121" }
→ { "type": "door.decision", "reqId": 7, "allow": true, "why": "Règle" }
```

### 2.6 Commandes (Worker → mod)

```json
{ "type": "cmd", "id": "c1x9…", "cmd": { "type": "door.set", "door": "121", "locked": true, "open": false } }
```

Le mod répond toujours, même en cas d'échec :

```json
{ "type": "ack", "id": "c1x9…", "ok": true }
{ "type": "ack", "id": "c1x9…", "ok": false, "msg": "Porte obstruée" }
```

Les commandes non acquittées sont gardées (500 max) et renvoyées à la reconnexion.

| `cmd.type` | Champs | Ce que le mod fait |
|---|---|---|
| `door.set` | `door`, et un ou plusieurs de `open`, `locked`, `lockdown` | Manœuvre la porte. |
| `room.pressurize` | `room` | Remplit la pièce jusqu'à 101 kPa. |
| `room.vent` | `room` | Vide l'air de la pièce vers l'espace. |
| `room.stop` | `room` | Arrête le cycle en cours. |
| `alarm.set` | `room` (ou `null` = tout le vaisseau), `on`, `level` (`jaune`, `rouge`) | Sirènes, gyrophares. |
| `announce` | `text`, `from` | Annonce sur les haut-parleurs (voix saturée). |
| `countdown` | `target` (section), `ms` | Affiche le compte à rebours d'éjection. |
| `countdown.cancel` | `target` | L'efface. |
| `section.eject` | `section`, `rooms` | Largue le module (faux anneau, module en dérive). |
| `fault` | `id`, `key`, `target`, `on`, `silent` | Déclenche ou résout une avarie ou une scène (catalogue dans `shared/core.js`, `FAULTS`). Clés : `machine.fail` (cible `machine`, `room` ou `any`), `hull.breach` (`room` ou `any`), `fuses.blow`, `fire` (`room` ou `any`), `computer.reboot`. `silent` : rien n'est annoncé à l'équipage. Si le mod ne peut pas (pas de réacteur, pas de paroi sur le vide…), l'`ack` porte `ok: false` et `msg` : l'avarie passe « non déclenchée » avec cette raison. |
| `env.set` | `room`, `env` | Force des valeurs d'environnement (poste admin). |
| `stocks.set` | `stocks` | Sans effet dans le mod : les réserves se règlent par `ship.set`. |
| `ship.hatch` | `open` | Ouvre ou ferme les trappes extérieures (combustible du réacteur). Refus motivé dans l'`ack`. |
| `ship.fuses` | `by` | Réarme les plombs du vaisseau. Poste admin seulement : l'équipage le fait au réacteur à fusion. |
| `ship.set` | `what`, `value` | Règle une réserve : `combustible`, `eau`, `oxygene`, `azote` ou `reacteur` (son état), de 0 à 1. |
| `ship.freeze` | `on` | Fige ou relance l'usure des réserves. |

### 2.7 Journal (mod → Worker)

```json
{ "type": "event", "who": "SYSTÈME", "text": "Incendie détecté : cuisine.", "kind": "crit" }
```

`kind` : `crit`, `atmos`, `door`, `crew`, `alarm`, `sys`, `info`.

### 2.7 bis Avaries réglées en jeu et ordinateur de bord éteint (mod → Worker)

```json
{ "type": "fault.done", "key": "machine.fail", "id": "f12", "how": "réparé par Awa Mbaye" }
{ "type": "atlas", "phase": "countdown", "until": 1766631600000, "modules": 6 }
```

- `fault.done` : l'avarie active la plus récente de ce type est close, avec la phrase `how`. Avec `id`, c'est celle-là précisément. `key` peut contenir plusieurs clés séparées par `|`.
- `atlas` : `phase` vaut `ok`, `hostile` (hors de contrôle), `countdown` (six modules retirés) ou `off` (éteint) ; `until` est l'heure de fin en ms, `modules` le nombre de modules retirés. En phase `off`, le Worker refuse les commandes des consoles (poste admin excepté) jusqu'à `until` + 60 s, même si le message de rétablissement se perd.

### 2.8 Navigation (mod ↔ Worker)

Le mod fait autorité sur la position (système actuel), l'antimatière et le saut en cours ; le Worker fait autorité sur le **catalogue** (systèmes, planètes, champs de météorites), modifiable depuis la console. Le catalogue d'origine est `shared/nav-default.json`, copié dans le mod à la compilation (`data/rebirth/nav/default.json`). Il est produit par `tools/galaxy/construire.py`.

Depuis la version 6, le catalogue décrit la route : vingt-quatre systèmes et les couloirs sans Rethium qui les relient.

| Champ | Contenu |
|---|---|
| `start`, `goal` | Système de départ (`sol`) et objectif (`alpha_centauri`). |
| `routes` | Couloirs, dans les deux sens : `[["sol", "gliese_581"], …]`. Un saut n'en sort pas. Un système ajouté à la main sans aucun couloir n'obéit qu'à la portée (`jump.maxLy`). |
| `perdus` | Systèmes noyés dans le Rethium, `[id, nom]` : montrés puis effacés par l'animation du filtre R-1. |
| `systems[].real` | Distance réelle au Soleil, en années-lumière ; `x` et `y` sont des positions de carte, en distance de saut. |
| `planets[].fiche` | Monde où l'on peut descendre : `titre`, `note` (0 à 5), `vie`, `prix` (ce que coûte d'y vivre), `abonde`, `manque`. |

Mod → Worker, à chaque changement (et au plus tard à chaque télémétrie) :

```json
{ "type": "nav", "system": "luyten", "visited": ["sol", "luyten"], "fuel": 14.5, "fuelMode": "tanks", "tanks": 3,
  "analyses": { "luyten_b": "Lina Okafor" }, "decrets": { "luyten_b": "Cdt Vasseur et Ilyan Roux" }, "colonies": { "luyten_b": { "nom": "Aube", "jour": 12, "ouverte": true } }, "depart": { "charge": 1, "reste": 0, "total": 0, "vers": "" },
  "jump": { "to": "teegarden", "seconds": 1188, "elapsedMs": 4200 },
  "comlinks": [ { "id": "COM-1A2F", "name": "Navette Hirondelle", "dim": "minecraft:overworld",
                  "x": 812.5, "y": 120, "z": -40, "seen": 1762358400000, "shuttle": true } ] }
```

`call` (facultatif) : départ annoncé, le mod attend les personnes hors du vaisseau. `{ "to": "teegarden", "left": 212, "out": ["Nom à bord"] }`, `left` en secondes. Absent quand aucun départ n'est annoncé.

`visited` : systèmes où le vaisseau est passé. La console donne la fiche complète de ceux-là et de leurs voisins directs ; des autres, le nom et le nombre de mondes (`navKnown`).

`bases` (dans la télémétrie) : une entrée par Cœur de colonie. `id` est le monde, `nom`, `monde`, `jour`, `ouverte`, `par`, `rayon`, `ess` (un bit par essence), `alerte` (0, 1 vigilance, 2 évacuation), `x y z`, `heure`, `nuit`, `dehors` (`t`, `g`, `p`), `gens` (UUID présents), `modules` (`k`, `id`, `nom`, `pct`, `x`, `z`, `w`, `d`), `machines` (`id`, `name`, `st` : marche, arret, eteinte, panne), `reserves`, `travail`, `reste`, `total`. `veille: true` : personne sur place, c'est le dernier état connu. Les pièces et portes d'une base ont un pont `<monde>/…`.

`decrets` : mondes décrétés aptes à la colonisation, avec les deux officiers. `colonies` : Cœurs de colonie posés, leur nom, le jour de fondation et s'ils sont déclarés ouverts.

`analyses` : mondes dont un analyseur de terrain a rendu le relevé, avec le nom de qui l'a posé. Sans relevé, la console retire aux joueurs la `fiche` du monde et ses lignes d'information marquées `sol: true`.

`depart` : départ manqué. `charge` (0 à 1) en Rethium du système de départ, `reste` et `total` en secondes quand elle monte (0 sinon), `vers` : système où le saut dévié ressortira (vide : au hasard ; jamais envoyé aux joueurs). Dès que `system` n'est plus le premier de `catalog.prevu`, ce système est perdu.

`jump` vaut `null` hors saut. `elapsedMs` compte depuis le début de l'animation (3 s d'entrée incluses). `seen` est en millisecondes epoch.

Worker → mod (commandes `cmd`, acquittées comme les autres) :

| `cmd.type` | Champs | Effet |
|---|---|---|
| `nav.jump` | `system`, `by` | Saut normal : portée et antimatière vérifiées par le mod (refus renvoyé dans l'`ack`). |
| `nav.force` | `system`, `seconds?`, `direction?` (`north`…`down`), `by` | Saut forcé admin, sans contrôle. |
| `nav.call.now` | `by` | Départ immédiat, sans attendre les absents. |
| `nav.call.cancel` | `by` | Annule le départ annoncé. |
| `nav.set` | `system` | Arrivée immédiate, sans animation. |
| `nav.depart` | `op` (`monter`\|`calmer`\|`partir`\|`viser`), `minutes?`, `vers?`, `by` | Départ manqué : fait monter la charge en Rethium, la calme, part tout de suite, ou choisit où ressort le saut dévié. |
| `nav.analyse` | `planet`, `on`, `by` | Révèle (`on: true`) ou efface le relevé de terrain d'un monde. |
| `nav.decret` | `planet`, `on`, `by`, `to` | Deux officiers ont décrété ce monde (`by` : leurs noms) : le mod remet le Cœur de colonie à la personne `to`, sinon au premier officier présent. `on: false` : révoque. |
| `base.set` | `base`, `nom`, `ouverte`, `alerte`, `by` | Renomme, ouvre ou ferme, met en alerte une base. Seuls les champs présents changent. |
| `base.annonce` | `base`, `text`, `by` | Message à tous ceux qui sont sur la base. |
| `base.demonter` | `base`, `module`, `by` | Démonte un module (`k`). Refusé s'il est occupé, en montage, ou si ses rangements ne sont pas vides. |
| `nav.fuel` | `mode` (`tanks`\|`manual`), `value` | Antimatière calculée depuis les cuves ou fixée. |
| `nav.catalog` | `catalog` (objet complet) | Remplace le catalogue. Seul le dernier en attente est conservé. `version` : 7 depuis le départ manqué (`prevu` : le saut du plan de vol ; `egares` : où il peut ressortir). Un catalogue plus ancien, du côté du mod comme de la console, est remplacé par celui d'origine. |
| `comlink.rename` | `id`, `name` | Renomme une liaison com (le bloc prend le nom). |

Après chaque commande de navigation, le mod renvoie un message `nav` pour que la console se recale sur l'état réel.

### 2.9 Diffusion : haut-parleurs et micros

Mod → Worker, à chaque changement :

```json
{ "type": "speakers",
  "list": [ { "id": "SPK-1A20", "dim": "minecraft:overworld", "x": 120, "y": 70, "z": -6, "room": "3f2a9c01" } ],
  "mics": [ { "id": "MIC-9A01", "dim": "minecraft:overworld", "x": 128, "y": 70, "z": 0, "onAir": "Elit" } ] }
```

Worker → mod :

| `cmd.type` | Champs | Effet |
|---|---|---|
| `pa.state` | `alert` (`{level, speakers[], message:{id, interval}}` ou `null`), `rooms` (`{pièce: niveau}`), `disabled[]`, `mics` (`{micro: [haut-parleurs]}`) | État complet, idempotent. Seul le dernier en attente est conservé. |
| `pa.play` | `sound` (`shift_change`, `comm_start`, `comm_end`, `big_door`), `speakers[]` | Signal ponctuel. |

Le Worker résout lui-même les cibles (tout, groupe, pièce) en identifiants de haut-parleurs actifs.

Messages enregistrés : `GET /api/mod/audio?id=…` (jeton du mod) → `{ "id", "rate": 16000, "pcm": "<base64, 16 bits signés, mono>" }`. Le mod les rééchantillonne à 48 kHz, applique le filtre intercom et les joue via Simple Voice Chat.

### 2.10 Écrans, recopie et forme du vaisseau

- `{ "type": "screens", "list": [...] }` : écrans posés (voir la page Écrans). `override.page` : une clé de `SCREEN_PAGES` (`overview`, `alerts`, `plan`, `atmos`, `energy`, `avaries`, `stocks`, `crew`, `bord`, `galaxy`, `starmap`, `log`) ; les anciennes clés sont converties.
- `{ "type": "hull", "hull": {...} }` : scan de coque (`/meridian coque scan`), gardé à part et envoyé aux consoles.
- Console d'ordinateur (`?mirror=CLÉ`) → Worker : `{ "type": "mirror", "key", "ui": { page, deck, room, …, scroll } }`, relayé aux écrans dont le réglage porte `mirror: CLÉ`.

### 2.11 Fabrication (Worker → mod, mod → Worker)

Les règles d'artisanat voyagent dans l'ACL (champ `craft`), déjà compilées : les métiers sont remplacés par la liste des UUID concernés.

```json
{ "type": "acl", "admins": [...], "doors": {...},
  "craft": {
    "minecraft:iron_sword": { "mode": "restricted", "allow": ["uuid-1", "uuid-2"], "alts": [] },
    "minecraft:bread": { "mode": "forbidden", "allow": [],
      "alts": [{ "grid": ["", "", "", "minecraft:wheat", "minecraft:wheat", "minecraft:wheat", "", "", ""], "count": 2, "all": false, "allow": ["uuid-3"] }] } } }
```

- `mode` : `all` (libre), `restricted` (seuls `allow`), `forbidden` (personne). Les admins ne sont jamais bloqués.
- `alts` : recettes de remplacement 3×3 (ligne par ligne, `""` = case vide), comparées après réduction à la boîte englobante (une recette qui tient en 2×2 marche dans l'inventaire). `all` : ouverte à tous ; sinon seulement `allow`.
- Le mod garde la dernière liste reçue sur disque (`rebirth_craft_rules`).

À chaque connexion (`welcome`), le mod envoie la liste des objets du serveur pour l'autocomplétion :
`POST /api/mod/craft-items` `{ "items": [["minecraft:stick", "Stick"], ...] }`. Le Worker la garde à part de l'état ; une console admin la demande par `{ "type": "craftItems" }` sur sa WebSocket et reçoit `{ "type": "craftItems", "items": [...] }`.

Actions de la console (poste admin) : `admin.craft.save { item, rule: { mode, jobs, people, alts: [{ grid, count, all, jobs, people }] } }`, `admin.craft.delete { item }`.

## 3. Routes HTTP de secours

Pour tester sans WebSocket (curl, Postman), toutes en `POST` avec le Bearer :
`/api/mod/structure`, `/api/mod/telemetry`, `/api/mod/register`, `/api/mod/door-check`, `/api/mod/ack`, `/api/mod/event`, `/api/mod/nav`.
En `GET` : `/api/mod/acl`, `/api/mod/outbox` (commandes en attente), `/api/mod/state` (état complet).

## 4. Modèle de permissions

- **Niveau** 0 à 7 : 0 non assigné, 1 colon, 2 travailleur, 3 technicien ou militaire, 4 officier, 5 chef de service, 6 second, 7 capitaine. Chaque action de la console exige un niveau minimum, réglable par le capitaine page Réglages, onglet Niveaux d'accès.
- **Règle de porte** : liste de conditions reliées par « ou ». Conditions possibles : niveau minimum, niveaux précis (3, 5, 6), personne nommée (Elit), rôle, métier, groupe (Militaires…), équipe (jour, nuit), étiquette (#armurerie), ou « personne » (seuls gestionnaires et autorisations spéciales).
- **Groupe d'autorisation** : une règle commune appliquée à plusieurs portes (« 9, 7, 121 »). La règle propre à une porte remplace celle du groupe.
- **Gestionnaire spécial** : peut verrouiller sa porte et autoriser d'autres personnes à l'ouvrir (portes de cabine).
- **Garde-fous** : on ne peut pas donner un niveau égal ou supérieur au sien, ni modifier un supérieur. Les éjections exigent deux codes de deux personnes différentes, puis 15 s annulables.
- **Admin** : toutes les permissions, avaries, révolte de l'ordinateur (toutes les commandes non admin sont refusées avec un message).

### Votes de la puce

Le paquet de la puce (`compileChip`) porte, pour chaque personne, `level` (niveau d'accréditation, 99 pour un admin ou l'ordinateur de bord) et `vote` (droit `vote.create`), et une fois pour tous `voteLevel`, le niveau demandé. Le mod garde et compte les votes (`chip/Votes.java`) ; la console ne reçoit que des lignes de journal, source `VOTES` : ouverture, résultat, suppression.

## Grade « ordinateur de bord » (`ia_bord`)

- Grade spécial en tête de liste (`AI_GRADE` dans `shared/core.js`), au-dessus du capitaine. Seul le poste admin peut le donner ou le retirer ; il ne peut pas être supprimé.
- Il vaut accréditation admin : `isAi(person)` ouvre toutes les pages et toutes les portes, et `levelText` renvoie « MAX » à la place du niveau.
- Uniformes attachés : `ia_bord` (tenue) et `ia_holo` (corps holographique). Le joueur alterne en jeu avec `/uniforme`.
- Côté mod (`identity/ShipAi.java`) : le grade reçu avec la fiche, ou `/rebirth ia ajouter`, active la touche de diffusion. Paquets : `Cast` (début ou fin), `Move` (posture, 10 fois par seconde), `Look` (tenue). La voix part en canaux statiques Simple Voice Chat vers chaque auditeur.
