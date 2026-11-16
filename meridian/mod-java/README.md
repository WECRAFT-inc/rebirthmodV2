# Côté mod (NeoForge 1.21.1)

Trois classes à copier dans le mod Rebirth (adapte le package) :

- `MeridianLink` : la liaison WebSocket avec l'ordinateur de bord, reconnexion automatique, file d'attente hors ligne, acquittements. Utilise uniquement `java.net.http` (Java 21) et Gson (déjà fourni par Minecraft).
- `MeridianAcl` : la liste d'accès poussée par le Worker. `link.acl().canOpen(uuid, "121")` dans le lecteur de badge de tes portes pressurisées.
- `ShipControl` : l'interface que tes systèmes implémentent (portes, vannes, pressurisation, alarmes, éjection, avaries).

## Branchements à faire dans le mod

1. **Config serveur** : URL du Worker et `MOD_TOKEN` (ModConfigSpec, côté serveur uniquement, jamais envoyé aux clients).
2. **ServerStartedEvent** : `link.start()`, puis `link.sendStructure(...)`. **ServerStoppingEvent** : `link.stop()`.
3. **Scanner de structure** : pour chaque compartiment scellé, son id stable, son pont (bande de Y ou commande `/meridian deck`), et son empreinte en rectangles `[x1,z1,x2,z2]`. Les portes, vannes et blocs terminaux avec leur id et leur pièce. Format exact dans `PROTOCOL.md` §2.1.
4. **Télémétrie** : tous les 20 ticks, pression, O₂, CO₂, température, gravité et énergie par pièce (tu les calcules déjà), plus les joueurs avec leur pièce et leurs constantes (vie, faim, réserve du lifepack, température corporelle).
5. **Première connexion** : écran qui demande le nom à bord, puis `link.registerPlayer(uuid, nom)`. Mémorise que c'est fait (attachment de données du joueur).
6. **Bloc terminal** : au clic, `link.requestConsoleUrl(uuid, nom, terminalId, estOp)` puis envoie l'URL au client par un paquet réseau. Le client l'ouvre dans un écran navigateur.

## Navigateur intégré

Pour afficher le site en jeu, il faut Chromium dans le client : **MCEF** (Minecraft Chromium Embedded Framework) existe pour NeoForge 1.21.1 ; le fork 1.21.1 de WebDisplays s'en sert et peut servir d'exemple d'écran navigateur. Ajoute MCEF en dépendance côté client uniquement. Vérifie la version exacte sur sa page avant de l'épingler dans `build.gradle`.

## Tester en solo

- **En monde solo Minecraft** : un monde solo lance un serveur intégré, donc `MeridianLink` tourne exactement comme sur un serveur dédié. La config serveur se trouve alors dans `saves/<monde>/serverconfig/`. Avec les commandes activées, tu es opérateur : passe `admin: true` dans la demande de session pour ouvrir la console en admin.
- **Sur la console, sans autre joueur** : en admin, la bande « Test solo » en haut de page te fait incarner n'importe quel membre d'équipage (ses droits, sa puce, ses portes). C'est aussi comme ça que tu saisis le second code d'une éjection.
- **Sans le mod** : page Ordinateur de bord → « Tests sans mod » → simuler l'environnement. Pression, oxygène et constantes évoluent comme si le mod tournait ; le simulateur s'arrête dès que le mod se connecte.
