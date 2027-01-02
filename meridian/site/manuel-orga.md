# Meridian III — Manuel de fonctionnement et inventaire du mod Rebirth

## Le vaisseau en une page

Le Meridian III fonctionne seul au début de l'aventure : la salle des machines est réglée pour que tout roule tant que personne n'y touche. Ce manuel explique aux ingénieurs comment chaque système marche, comment il tombe en panne et comment le relancer, puis inventorie tout ce que le mod Rebirth ajoute.

- **Meridian** désigne le vaisseau et sa console d'administration (site web et écrans de bord).
- **A.T.L.A.S.** (Alterra Tactical Life-support & Adaptive System) est l'ordinateur de bord : il surveille, journalise et exécute les ordres donnés depuis la console.
- Le vaisseau est découpé en **ponts**, chaque pont en **pièces** (compartiments étanches). Une salle des machines centrale produit le courant, l'air, le climat ; une salle dédiée abrite le générateur de gravité.
- Les joueurs ne construisent pas les systèmes : ils les **exploitent et les réparent**. Une machine tourne ou ne tourne pas ; un clic droit dit pourquoi.
- Les réglages par défaut sont calés sur **neuf séances de 2 h 30** (21 h à 23 h 30), soit 22 h 30 de jeu.

Conventions : *clic* = clic droit ; *accroupi + clic* = maj + clic droit ; les pressions sont en kPa (101,3 kPa = air normal).

## Le courant

Tant qu'un réacteur à fusion tourne, tout le vaisseau est alimenté. Il n'y a plus de puissance, de surcharge ni de délestage.

| État | Quand | Ce qui marche |
| --- | --- | --- |
| **Normal** | Un réacteur à fusion tourne | Tout |
| **Secours** | Aucun réacteur en marche | Portes, ordinateurs, postes de travail, tables de craft, bouches d'aération, sécurité incendie ; éclairage rouge. Avec une pile à combustible ou un banc de batteries à bord : la gravité et l'éclairage normal en plus |
| **Plombs sautés** | Trappes extérieures, console ou commande | Comme le secours, et toutes les portes s'ouvrent, sauf les sas, celles qui donnent sur le vide et les biométriques |

### Le combustible du réacteur

- Un plein dure **douze heures de jeu** : une ou deux recharges sur toute l'aventure. A.T.L.A.S. prévient à 25 %, à 10 %, puis à zéro.
- Pour le refaire : console › page Machines › **Ouvrir les trappes extérieures** (niveau 4 par défaut, réglable page Réglages). Le combustible remonte tout seul, dix minutes pour un plein, et les trappes se referment à la fin.
- Le risque, pour un plein complet : 25 % que le réacteur tombe en panne, 35 % que les plombs sautent. Refermer plus tôt réduit le risque d'autant.
- Impossible pendant un saut.

### L'état du réacteur

- Il s'abîme : 30 % par plein complet, 15 % par panne ou choc, 2 % par heure de marche.
- Sous **40 %**, il provoque des surtensions : un feu part quelque part dans le vaisseau, au plus toutes les 45 minutes de jeu.
- Entretien : trousse à outils, accroupi + clic droit sur le réacteur, cinq fois, un lot de pièces de rechange → +25 %.
- `/rebirth reserve reacteur <0-100>` le règle (console : page Scènes, onglet Réserves).

### Les plombs

- Quand ils sautent, toutes les portes du vaisseau s'ouvrent et le restent jusqu'au réarmement.
- Restent fermées : les portes à lecteur **biométrique**, les portes de sas, et celles qui donnent sur l'espace ou sur une pièce sans air. Les ouvrir tuerait tout le monde.
- Réarmer : **au réacteur à fusion**, clic droit maintenu trois secondes. Compteurs, armoires et écrans indiquent seulement où aller. L'orga a `/rebirth arreter plombs`.

### Couper le courant

- Compteur de pont (un par pont) et compteur de pièce (facultatif) : bouton « Couper ». Aucun câble, tout se rattache tout seul.
- Un appareil : bouton **⏻** en haut de son interface, `/courant`, ou console › Machines, onglets Machines et Courant.
- **Convertisseur FE** : tant que le vaisseau a du courant, il alimente les machines à énergie FE posées contre lui.

## Air et climat

Il faut deux machines en marche : l'**électrolyseur** fait l'oxygène avec l'eau, le **recycleur** retire le CO₂. Alors, toute pièce du vaisseau qui a une bouche d'aération a de l'air, sans aucun raccordement. Le nombre de pièces et de personnes ne compte pas.

[[schema:chaine-gaz]]

### Quand l'air n'est plus produit

| Cause | Ce qui se passe |
| --- | --- |
| Électrolyseur ou recycleur arrêté, éteint ou en panne ; aucun réacteur | La réserve d'oxygène tient **1 h**. Ensuite l'oxygène des pièces baisse : gêne au bout d'une dizaine de minutes, suffocation vers la vingtième. Si le recycleur manque, le CO₂ monte aussi |
| Plus d'eau, les deux machines en état | Même réserve d'une heure, mais l'air ne devient pas mortel : l'équipage est lent et fatigué |
| Paroi abîmée dans une pièce ventilée | La réserve se vide en **1 h 30** même si les machines tournent. Bouche de la pièce en PAUSE et portes fermées : la perte s'arrête |

La réserve se refait en une demi-heure dès que l'air est produit et que la coque est saine. Ces durées sont du **temps de jeu** : rien ne baisse quand personne n'est connecté (créatif et spectateur ne comptent pas), ni quand l'orga fige les réserves.

- **Climatisation centrale** (3×3×2) : tient la consigne des pièces ventilées, 21 °C par défaut, réglable par pièce.
- **Chauffage et refroidisseur de pièce** : clic +1 °C, accroupi −1 °C.

### Bouches et grilles

[[schema:distribution]]

- **Bouche d'aération** : quatre modes (accroupi + clic, ou page Plan et pièces : fiche de la pièce, ou du pont pour toutes ses bouches) : NORMAL (la pièce a de l'air), PAUSE (elle ne fait plus rien), REMPLIR VITE (air normal en quelques secondes), VIDER.
- **Verrouillage automatique** : pièce percée ou pression qui chute de plus de 1,5 kPa/s → ses bouches se ferment (volets rouges). Elles se rouvrent 10 s après que la pièce est de nouveau étanche. Les bouches d'un sas en sont exemptées.
- **Couper l'air** d'une pièce : mode PAUSE, ou fermer ses grilles depuis la console (fiche de la pièce).
- **Gaine d'aération** : décorative.
- **Grille de transfert** : passe l'air à travers une paroi entre deux pièces, jusqu'à égaliser ; se ferme si un côté est percé.

### Respirer

| Mesure | Normal | Danger |
| --- | --- | --- |
| O₂ (pression partielle) | 21 kPa | < 16 lenteur, < 10 asphyxie |
| Pression totale | 101 kPa | < 50 lenteur, < 20 décompression |
| CO₂ | 0,04 kPa | > 2 faiblesse, > 5 intoxication |

« Remplir vite » (console) met les bouches de la pièce en remplissage rapide ; « Vider » les met en vidage, ou vide d'un coup une pièce sans bouche ; « Normal » les remet en marche courante.

## Eau, carburant et matière noire

Chaque réserve suit la même règle : une machine la remplit toute seule et s'arrête quand elle est pleine, ou les joueurs vont la chercher sur une planète.

### Eau

- **Cuve d'eau** (3×4×3) : 256 seaux, **neuf heures de jeu**. Sur neuf séances, une seule cuve pleine au départ oblige à en rapporter une ou deux fois.
- La remplir : seau, tuyau ou réservoir de navette pour l'eau liquide ; glace et neige en main (bloc de neige ½ seau, glace 1, glace compactée 2, glace bleue 4). Les glaces des planètes comptent aussi.
- Plusieurs cuves s'additionnent. Pour changer la durée : `eauHeuresParCuve`.

### Ergol cryogénique : les navettes

L'ergol cryogénique, c'est du méthane liquide : un seul produit, un seul nom.

- L'**unité d'ergol cryogénique** (5×4×3) recycle le CO₂ et l'hydrogène de la production d'air (c'est du récit : rien n'est calculé). Elle remplit 64 seaux en deux heures, puis s'arrête. Il faut donc la vider régulièrement : à la **bouteille cryogénique** (quatre seaux, soit un décollage) ou par tuyaux à fluides.
- **Navettes Create Aeronautics** : elles ne décollent qu'avec de l'ergol dans un réservoir à bord. Quatre seaux par décollage, rien en vol. Sans carburant, la navette est repoussée au sol et le pilote prévenu.
- Une pièce éjectée n'est pas une navette : elle part sans carburant.
- Réglages : `navetteCarburant` (false : plus besoin de carburant), `navetteDecollageMb`.

### Azote et déchets

- **Craqueur d'ammoniac** : tient la réserve d'azote, qui sert à éteindre les incendies. Sans lui, elle se refait plus lentement quand l'air est produit.
- **Compacteur** puis **cuve à biomasse** : les déchets du bord deviennent de l'engrais, sans rien transporter. Main vide pour prendre l'engrais.

### Gaz et liquides

Plus nécessaires à l’air du vaisseau. Les citernes sont de grosses machines avec écran ; le reste (compresseur, condenseur, embouteilleur, dépressuriseur, tuyau directionnel) est du décor sans recette, dans l’onglet « anciennes machines ».


| Bloc | Rôle |
| --- | --- |
| Tuyau de gaz | Passif : pressions et mélanges s'égalisent (400 mol/s au plus) |
| Citerne de gaz (3×5×3) | Écran : pression, quantité, gaz ; vanne (accroupi + clic) |
| Compresseur | Jusqu'à 20 MPa |
| Condenseur | Liquéfie O₂, N₂, CH₄ ou H₂ (accroupi + clic pour choisir) ; réservoir de 16 000 mB |
| Citerne cryogénique (3×3×5) | Un liquide très froid ; écran, bouteilles et tuyaux |
| Embouteilleur | Met les liquides en bouteille |
| Dépressuriseur | Vide une pièce vers l'extérieur |

### Matière noire et saut

- **Cuve de matière noire pressurisée** : 10 g chacune ; la somme des cuves = le carburant. Capsule de matière noire : +2 g.
- **Condenseur de matière noire** (5×4×7) : cristaux d'exotite → matière noire, un cristal par minute, rangée toute seule dans les cuves du vaisseau où qu'elles soient. Il s'arrête quand elles sont pleines. L'exotite abonde sur WASP-12 b et Teegarden c ; un peu sur Kepler-452 b, Luyten b, Tau Ceti e, TRAPPIST-1 b, 55 Cancri e, LHS 1140 c et Alpha du Centaure (pioche en diamant). Un catalyseur boréal double le rendement de seize cristaux.
- Un saut consomme 0,12 g par année-lumière, soit 2 à 4 g par étape de la route.
- Le moteur de saut se charge tout seul, en trois minutes environ, tant que le vaisseau a du courant.

## Gravité, coque, sas et EVA

Un seul générateur crée la gravité de toute la coque ; dehors, c'est le vide à 0 g, où l'on ne sort qu'en combinaison, attaché.

### Gravité

- **Générateur de gravité central** (5×5×5), dans sa propre salle des machines. Il agit sur tous les compartiments du vaisseau, et seulement à l'intérieur de la coque.
- Consigne 0 à 2 g : boutons dans son état (clic) ou `/gravite <pos> <g>` (à 10 blocs, ou op).
- Sans réacteur, elle ne tient que si une pile à combustible ou un banc de batteries est à bord ; sinon, 0 g.
- Effets : > 1 g faim accrue ; > 1,5 g lenteur ; > 2,5 g faiblesse, minage ralenti ; > 4 g voile gris et **surpression** (jauge critique, mortelle une fois pleine) ; > 6 g perte de connaissance.
- Pour l'équipe de construction : zones de gravité orientée et sections pivotées (`/rebirth gravzone`, `/rebirth section`) permettent de marcher sur les murs.

### Meridian mobile (pilotage)
Le Meridian ne bouge pas dans le monde : c'est l'univers qui défile. **Poste de pilotage** (verre, redstone, boussole, fer) : poussée par crans de 10 %, virage, arrêt ; il affiche vitesse, cap et astre le plus proche. Ce qui flotte dehors (navettes Create Aeronautics, scaphandriers, objets) reçoit le mouvement inverse : quand le vaisseau accélère ou vire, cela prend du retard ou tourne réellement autour de lui.
- `/rebirth nav vol` : état du vol ; `vol poussee <-25..100>`, `vol virage <-1..1>`, `vol stop`, `vol recentrer` (retour au point de départ du système).
- `vol avant <north|south|east|west>` : direction de l'avant du Meridian dans le monde (par défaut east).
- `vol zone <pos1> <pos2>` : volume du vaisseau ; ce qui s'y trouve voyage avec lui (par défaut : l'enveloppe des pièces étanches + 8 blocs).
- `vol croisiere <blocs/s>` : vitesse de croisière (40 par défaut).
- `/rebirth nav orbites` met les planètes en orbite autour de leur étoile en gardant leur place actuelle ; `orbites echelle` rapporte aussi les distances : 1 UA (la Terre) = 30 min à la croisière, la Terre fait le tour du Soleil en 48 h.
Depuis une planète, le ciel montre les autres planètes à leur place réelle et le Meridian là où il se trouve.

### Portes et sas

- **Portes pressurisées** : 17 tailles, de la trappe 1×1 au grand sas 12×7. Fermées, elles sont étanches. Elles s'ouvrent selon les règles d'accès de la console (puce). Verrouillée : plus d'ouverture à la main ; scellée : plus d'ouverture du tout. Elles marchent même sans courant. Quinze styles, proposés selon la taille : portes de personnel (1-2 de large, 11 styles : service, coursive, médical, sécurité, **cabine**, **vitrée**, **laboratoire**, **technique**, **passerelle**, **cellule**, **blindée**), moyennes (3-6, 9 styles : coursive, médical, sécurité, passerelle, hangar, **cargo**, blindée, **soute**, **hangar vitré**) et grandes (7+, 6 styles). Chaque porte prend d'office le style de sa taille ; un organisateur (créatif ou opérateur) passe au suivant en cliquant dessus accroupi, main vide (seuls les styles adaptés défilent). Les vitres sont teintées et transparentes.
- **Lecteurs de carte** : posé à moins de 2 blocs d'une porte, un lecteur s'y lie ; la porte ne s'ouvre plus qu'avec lui (clic direct refusé). Lecteur **délié** : la porte sort de l'administration (la console la montre mais ne peut plus l'ouvrir, la verrouiller ni la sceller) et ne s'ouvre qu'avec une carte liée. Lecteur **administré** : la console garde la main, et la puce autorisée ouvre aussi sans carte. **Carte d'accès** (papier + pépite d'or, ×2) : accroupi + clic droit sur un lecteur pour la lier à la porte (tous ses lecteurs) — n'importe qui peut lier la première carte d'une porte, ensuite plus aucune nouvelle carte ne peut l'être ; pour en avoir d'autres, on copie la carte liée (carte liée + carte vierge à l'établi ou dans l'artisanat de l'inventaire → 2 cartes liées). Même geste avec une carte liée pour la retirer (la porte accepte alors de nouveau une première carte). Clic droit simple pour ouvrir ou fermer.
- **Fiche des machines** : au clic, l'état en une ligne (en marche, à l'arrêt et pourquoi, en panne).
- **Maquette du Meridian** : objet de déco (quartz, poudre de glowstone, pépites de fer, dalle de bois) — le vaisseau en modèle réduit sur son socle, à poser sur un bureau.
- **Panneau de sas** : relie (à la trousse) une porte intérieure, une porte extérieure et les grilles de la chambre. Un clic fait le cycle (fermeture, pompage, ouverture) ; jamais les deux portes ouvertes. Pilotable depuis la console.
- **Sas préfabriqué** : kit humain (intérieur 3×3×3), drone (5×4×5) ou vaisseau (13×8×17), réglable (accroupi + clic : jusqu'à 24×16×32, section rectangulaire, octogonale ou voûtée). Clic sur un mur, un sol ou un plafond : le sas se construit derrière (aperçu filaire jaune), avec coque, plancher, plafonniers et pompes intégrées. On clique ensuite chaque paroi à ouvrir avec une **porte de sas** : latérale (battants coulissants), rampe (pont-levis), ascenseur montant (trappe au plafond, la plateforme monte au-dessus du toit) ou descendant (trappe au plancher, la plateforme descend jusqu'au sol, 48 blocs au plus). Les plateformes emportent joueurs, créatures et véhicules Create Aeronautics. Un panneau de sas posé dedans fait le cycle : fermeture, pompage jusqu'à la pression de l'autre côté, ouverture, plateforme. Les portes donnant sur une pièce pressurisée sont intérieures, les autres extérieures (recliquer une porte avec une porte de sas inverse son rôle). Démontage : accroupi + clic main vide sur le cœur de sas (coin bas de l'entrée), créatif ou opérateur. Un sas a toujours au moins une porte intérieure et une extérieure : elles ne s'ouvrent jamais ensemble. L'ascenseur descendant s'arrête au pont du dessous (ou juste sous la coque).
- **Sas fait main** : fermez un pavé de 48 blocs de côté au plus (40 000 blocs d'intérieur) avec des blocs de sas (cadre, coque, plancher, lumière, plateforme), dont un coin en bloc de sas. Cliquez une paroi avec une porte de sas : le sas est reconnu et la porte prend toute la paroi. Un plancher ou un plafond entièrement en plateformes devient un ascenseur. Démonté, il garde ses blocs. Ascenseurs : la plateforme part toujours du plancher ; recliquer le sas avec une porte d'ascenseur fait passer la trappe du plafond (montant) au plancher (descendant) et inversement.

### Décompression

Une pièce qui s'ouvre sur le vide perd son air en quelques secondes (pression divisée par deux toutes les 0,6 s) et aspire tout vers le trou. Seuls résistent les joueurs attachés par SAFELINE.

### Pièces éjectables

Une pièce peut être larguée dans le vide si l'organisation l'a déclarée éjectable : `/ejectable <pos1> <pos2> [nom]` (opérateur), murs compris. La commande refuse une zone dont aucun mur ne donne sur le vide. La pièce sera éjectée dans la direction que regarde l'organisateur quand il tape la commande ; si un mur du vaisseau est devant, elle part vers un autre côté libre, jamais vers le bas. Pas de limite pratique de taille (jusqu'à 4 millions de blocs de volume). Jamais d'éjection vers le bas ; `/ejectable direction <id>` réoriente une pièce déjà déclarée vers la direction regardée (pratique pour les pièces enregistrées avant ce réglage), et `/ejectable liste` montre la direction de chacune. Les objets lâchés par une pièce détruite ou supprimée par `/undo eject` sont supprimés aussitôt, autour de la pièce (pas à son emplacement d'origine). Une section d'anneau entière, avec toutes ses pièces, se déclare avec `/ejectable section <anneau-numéro> [nom]` (par exemple `R1-3`, suggestions à la tabulation) : l'extérieur de l'anneau doit donner sur le vide, et la section éjectable apparaît dans la console sous son nom de section. `/ejectable liste` montre les pièces et leur état, `/ejectable retirer <id>` en retire une, `/ejectable tester <id>` lance la séquence sans codes et `/ejectable annuler <id>` l'arrête avant le détachement. Pour les tests, `/undo eject <id>` remet une pièce ou une section éjectée là où elle était, comme si de rien n'était : l'entité en dérive disparaît, les blocs reviennent (avec leur contenu), les portes sont descellées et la pièce redevient arrimée.

À bord, l'éjection exige les codes personnels de deux officiers différents de niveau 6 ou plus. Chaque officier (niveau 3 et plus) voit son code dans Manuel et éjection (« Mon code d'officier ») ; n'importe qui peut le saisir, mais seulement depuis un terminal marqué « passerelle » (Structure → Terminaux). Le poste admin voit et renouvelle tous les codes. Cinq codes faux bloquent le terminal une minute.

Séquence, environ 32 s : alarme et lumières rouges clignotantes dans la pièce et 12 blocs autour, vagues de particules vertes au sol qui mènent aux portes, fermeture des portes une à une (à partir de 15 s), scellage (28 s), puis détachement. Avec Sable / Create Aeronautics, la pièce devient une entité physique qui part dans un jet de fumée à 12 blocs/s, ralentit progressivement sur une quarantaine de blocs puis dérive lentement à partir d'environ 50 blocs ; sans Sable, ses blocs disparaissent. Au bout de 25 minutes, elle est supprimée avec des explosions là où elle se trouve. Les portes restent scellées sur le trou.

### Sortir en EVA

1. Combinaison EVA complète (casque, torse, jambes, bottes) : 10 minutes d'air en réserve. Un Lifepack au dos (12 mol d'O₂, ≈ 13 min) s'y ajoute ; les deux se rechargent au compresseur LIFEPACK.
2. Dans le sas, s'attacher : clic avec un câble SAFELINE sur une poignée SAFELINE (câble de 6 blocs).
3. Cycler le sas vers l'extérieur.
4. Dehors, l'extincteur à CO₂ sert de propulseur : visez derrière vous et maintenez le clic.
5. **Batterie** de la combinaison (≈ 25 min dehors) : régulation thermique, communications et **lampe de casque** (touche V, visible des autres). Recharge au compresseur LIFEPACK. Batterie vide : le froid gagne et les appels sont coupés.
6. **Jetpack Rebirth** au dos (emplacement du LIFEPACK) : Espace en l'air pour pousser (suivant le regard en apesanteur, Maj freine), ergol (clic sur l'unité d'ergol cryogénique ou une cuve d'ergol pour le plein, ≈ 100 s de poussée).

**Les trois combinaisons** (il faut les quatre pièces) :

| | EVA | E.T (Exploration de Terrain) | Hazmat |
| --- | --- | --- | --- |
| Vide spatial | tient | s'use et se perce en 5 min | s'use et se perce en 4 min |
| Air en réserve | 10 min, partout | 20 min, sur une planète | aucun sans LIFEPACK |
| Dose de radiation reçue | × 0,7 | × 0,7 | × 0,4 |

Usée jusqu'au bout, une combinaison est percée : elle se répare avec une rustine ou à l'enclume. Durées d'air réglables : `evaMinutes` et `etMinutes` dans la configuration.

Les combinaisons se voient en relief sur le joueur. Leurs liserés prennent la couleur du métier ; les bandes (casque, bras, jambes, sac) et l'insigne de poitrine donnent le grade ; les écussons sont cousus sur les bras.

## Avaries et réparations

Il n'y a que **deux avaries** : une machine en panne, une paroi abîmée. Aucune n'empire, aucune n'a de compte à rebours ; seule la réserve d'oxygène peut presser l'équipage.

| Avarie | Comment la repérer | Effet | Réparation |
| --- | --- | --- | --- |
| **Machine en panne** (la même pour toutes) | Fumée, étincelles, « en panne » au clic | La machine s'arrête, et avec elle ce qu'elle donne au vaisseau | Accroupi + clic à la trousse, cinq fois, 1 lot de pièces de rechange |
| **Dommage de coque** | Paroi creusée sur trois blocs, sifflement, filet d'air | La réserve d'oxygène du vaisseau se vide en 1 h 30 | Le même geste, 1 lot |

- **Rythme des machines** : une panne au plus toutes les 75 minutes de jeu, jamais deux à la fois. Soit une ou deux par séance de 2 h 30. `/rebirth avaries rythme <minutes> [ouvertes]` change la règle (0 ouverte : plus aucune avarie spontanée).
- **Rythme de la coque** : un dommage au plus toutes les **huit heures de jeu**, soit deux environ sur l'aventure. `/rebirth avaries rythme_coque <heures>` (0 : jamais).
- **Déclencher** : console › Scènes (une machine précise, une pièce, ou au hasard ; en silence si l'équipage doit la découvrir), ou `/rebirth declencher machine` et `/rebirth declencher coque`. `/rebirth arreter avaries` remet tout en état.
- Une explosion ou un incendie contre une machine la met aussi en panne ; ce n'est pas compté dans le rythme.
- Chaque avarie se lève seule sur la console quand elle est réparée en jeu, avec le nom de la personne.

### Les scènes à déclencher

| Scène | Commande | Effet | Comment en sortir |
| --- | --- | --- | --- |
| Plombs sautés | `/rebirth declencher plombs` | Courant de secours, portes ouvertes sauf sas, vide et biométrie | Réarmer au réacteur à fusion |
| Incendie | `/rebirth declencher incendie [hasard\|ici\|piece <nom>]` | Trois foyers dans une pièce | L'équipage lance l'extinction, ou extincteur, ou vider l'air |
| Rébellion de l'ordinateur de bord | `/rebirth declencher rebellion` | Celui qui joue l'IA fait ce qu'il veut | Débrancher les six modules de sa mémoire (voir plus bas) |

Chacune se déclenche aussi depuis la console (page Scènes), et s'arrête par `/rebirth arreter plombs`, `incendie` ou `rebellion`.

### Un vrai trou

Une explosion ou un incendie peut arracher la paroi : la pièce se vide. Reboucher avec des blocs, ou accroupi + clic à la trousse sur le bord du trou (plaque de colmatage, 1 lot), puis « Remplir vite ». La suie se nettoie de la même façon, 3×3×3 blocs pour 1 lot.

### Éteindre l'ordinateur de bord

Une avarie à **jouer** : l'orga la déclenche (« Rébellion de l'ordinateur de bord », ou `/rebirth declencher rebellion`), le joueur qui incarne l'IA se retourne contre l'équipage, et l'équipage a un moyen de l'arrêter.

1. Poser un **Noyau A.T.L.A.S.** quelque part à bord avant l'event (3 × 3 blocs, 2 de profondeur). Sans noyau, l'avarie n'a pas de solution en jeu.
2. L'avarie déverrouille ses six modules mémoire. Chacun se retire main vide, clic droit maintenu deux secondes. Le remettre est aussi simple : l'IA ou un allié peut le faire.
3. Le sixième retiré lance le compte à rebours : **trois minutes** (`atlasExtinctionSecondes`). Tout l'équipage voit la bannière et le temps.
4. Pendant ces trois minutes, l'IA se dégrade : image qui se brouille, voix de plus en plus grave, champ de vision qui se ferme. Au bout, écran qui s'éteint : elle ne peut plus ni bouger, ni parler, ni ouvrir quoi que ce soit.
5. Pendant l'extinction, consoles et postes sont muets, et les portes non verrouillées s'ouvrent à tous. L'air, le courant et la gravité continuent.
6. Redémarrage au bout d'une minute (`atlasRedemarrageSecondes`) : journal de démarrage à l'écran, l'avarie est levée. `/rebirth atlas rallumer` le fait tout de suite.


### Incendies

- Un foyer brûle 0,45 mol d'O₂/s, rejette du CO₂, s'étend dans la pièce et noircit les blocs qu'il touche. Exposée ~2 min 30, la coque cède.
- Le feu meurt sous 10 kPa d'O₂ ou 15 % d'O₂.
- **Détection** : les bouches d'aération sentent la fumée en douze secondes ; un détecteur incendie dans la pièce prévient tout de suite. A.T.L.A.S. annonce la pièce à tout l'équipage et l'alarme sonne.
- **Extinction** : le système ne part jamais seul. Un joueur la lance depuis la console (Accueil ou fiche de la pièce, niveau 2 par défaut), l'écran « État du vaisseau », ou un bouton relié à un diffuseur. L'azote remplace l'air de la pièce ; il s'arrête quelques secondes après la dernière flamme et l'air revient seul.
- Il faut une bouche d'aération ou un diffuseur dans la pièce. Sinon : extincteur à CO₂ (5 blocs), ou vider la pièce.

**Ce qui met le feu**

| Origine | Exemple |
| --- | --- |
| Volontaire | Briquet, boule de feu, thermite |
| Flamme nue | Bougie, torche ou feu de camp allumé près d'un tissu, d'un livre, d'une plante, de bois. Elle fume au bout d'une minute, puis le risque se joue chaque minute : 5 % si quelqu'un est là, 12 % sinon ; le double pour un feu de camp |
| Tir | Réserve d'ergol 30 %, appareil sous tension 6 %, tissu ou bois 5 %, ailleurs 0,3 % par balle |
| Explosion | 70 % ; thermite 75 % |
| Court-circuit | Sous 40 % de son état, le réacteur en provoque au hasard ; c'est aussi l'explication des feux lancés par l'orga (commande, console). Il part d'un appareil ou d'une lampe de la pièce, la lumière grésille avant l'alerte et A.T.L.A.S. annonce une origine électrique probable |

Le staff reçoit la cause et le nom du joueur ; l'équipage, non (sauf l'origine électrique) : c'est à lui d'enquêter. Réglages : section `incendies` du fichier de configuration (`accidents` à false pour couper les feux accidentels, `risqueAccident`, `minutesEntreFeux`).

### Pièces de rechange

Recette : 2 cuivre + 1 fer + 2 redstone → 2 lots. Un lot par réparation.

### Salles préfabriquées

73 modules contiennent chacun une pièce entière et meublée (onglet « Rebirth · Salles préfabriquées »). En survie, ils se fabriquent au Cœur de colonie (voir « Fonder une colonie »).

#### Salles de machines

| Module | Largeur × hauteur × profondeur | Contenu |
| --- | --- | --- |
| Salle A.T.L.A.S. | 17 × 13 × 17 | Le noyau sur sa plateforme, au milieu d'une fosse ; on y va par un pont, sous la couronne de mémoire. |
| Salle du réacteur | 21 × 13 × 23 | Le réacteur au centre, quatre bobines autour ; deux escaliers mènent à la galerie et au pont, ouvert juste au-dessus du plasma. |
| Salle de saut | 21 × 13 × 27 | Le moteur couché dans un long hall, deux rangées de bobines à ses flancs, une galerie qui en fait le tour. |
| Support de vie | 21 × 10 × 14 | Recycleur, électrolyseur, réservoir et climatisation en ligne, chacun son interrupteur ; on marche au-dessus des câbles. |
| Salle de gravité | 17 × 11 × 17 | Le cœur de gravité au centre, quatre bobines, et une galerie de surveillance à mi-hauteur. |
| Salle d'énergie | 19 × 8 × 11 | Trois réserves électriques et deux piles de secours, leurs tableaux et leurs interrupteurs à portée de main. |
| Salle de la matière noire | 19 × 9 × 18 | Le condenseur au milieu, deux cuves au fond : la réserve des sauts, derrière des garde-corps. |
| Salle du bouclier | 17 × 11 × 17 | Le projecteur de champ de force sous sa coupole, ses condensateurs autour, le poste de tir en face. |
| Salle des ergols | 25 × 8 × 14 | L'unité d'ergol cryogénique entre deux citernes cryogéniques et deux cuves de gaz : tout le carburant des navettes. |
| Salle de recyclage | 19 × 8 × 11 | Compacteur, cuve à biomasse et craqueur d'ammoniac : rien ne se perd à bord. |

#### Pièces du vaisseau

| Module | Largeur × hauteur × profondeur | Contenu |
| --- | --- | --- |
| Mess de l'équipage | 19 × 7 × 17 | Seize couverts, une cuisine ouverte au fond, des plantes et une grande vitre. |
| Quartiers d'équipage | 15 × 6 × 15 | Six cabines de part et d'autre d'un couloir : une couchette, un bureau, une armoire chacune. |
| Infirmerie | 17 × 7 × 15 | Quatre lits, un poste de soins, une paillasse d'analyses et de quoi se laver les mains. |
| Poste de commandement | 19 × 8 × 15 | La barre devant la grande verrière, les six postes en arc, la table holographique au centre. |
| Soute | 21 × 10 × 19 | De quoi ranger pour des mois : rayonnages, palettes, bidons, et une allée de dégagement balisée. |
| Laboratoire | 15 × 7 × 13 | Deux paillasses, les cinq appareils du labo (décor), une hotte et un coin de culture. |
| Salle de briefing | 13 × 6 × 13 | Une longue table, dix sièges, un mur d'écrans. |
| Poste de sécurité | 15 × 6 × 11 | Le bureau de garde, un mur d'écrans, les casiers et une cellule derrière sa vitre. |
| Serre hydroponique | 15 × 7 × 17 | Quatre rangées de culture sous lumière, un mur végétal, une allée de caillebotis. |
| Sanitaires | 11 × 6 × 11 | Trois douches, trois toilettes, une rangée de lavabos sous les miroirs. |
| Tronçon de couloir | 5 × 6 × 10 | Neuf blocs de couloir : cliquez au bout pour poser la suite, sur un côté pour ouvrir une salle. |
| Salle de sport | 15 × 7 × 13 | Tapis de course, bancs, sacs de frappe et un tapis libre. |
| Salon et bibliothèque | 15 × 6 × 15 | Des livres, des fauteuils, des jeux et une grande vitre. |
| Atelier de bord | 17 × 7 × 13 | Deux établis, les outils au mur, les servantes à portée de main. |
| Cabine du commandant | 13 × 6 × 13 | Un bureau face aux étoiles, un coin salon, une chambre et sa salle d'eau. |
| Carrefour | 11 × 6 × 11 | Un nœud de couloirs, un banc, un arbre : chaque côté s'ouvre en y posant un module. |
| Salle de projection | 15 × 8 × 17 | Quatre rangées de fauteuils face à un mur d'écrans : on y passe les nouvelles de la Terre, et le reste. |
| Observatoire | 17 × 11 × 17 | Un planétaire au centre, des vitres hautes de deux étages : on y prépare la route. |

#### Bases de terrain

Elles se clipsent les unes aux autres : on commence par le sas, posé au sol sur ses pieds même dans une pente, puis on vise un côté pour y accrocher la suite. Le passage s'ouvre tout seul.

| Module | Largeur × hauteur × profondeur | Contenu |
| --- | --- | --- |
| Base : sas d'entrée | 7 × 6 × 8 | Le premier module d'une base : deux portes, de quoi ranger les combinaisons. Les autres se clipsent dessus. |
| Base : tunnel | 5 × 6 × 8 | Relie deux modules ; vitré sur toute sa longueur. |
| Base : habitat | 13 × 6 × 13 | Quatre couchettes, une table, une petite cuisine : de quoi vivre à quatre. |
| Base : laboratoire | 13 × 6 × 13 | Les appareils du labo, un poste de calcul et des caisses d'échantillons. |
| Base : serre | 13 × 7 × 13 | Toit et flancs vitrés : on y cultive en regardant dehors. |
| Base : énergie et air | 13 × 8 × 13 | Batteries, pile de secours, recyclage de l'air et réserve d'eau : une base qui tient seule. |
| Base : nœud | 9 × 6 × 9 | Quatre côtés, quatre modules : le centre d'une base qui s'étend. |
| Base : dortoir | 13 × 6 × 13 | Six couchettes derrière des claustras, une armoire chacun. |
| Base : infirmerie | 13 × 6 × 10 | Trois lits, une pharmacie, un lavabo. |
| Base : atelier | 13 × 7 × 13 | Un long établi, les outils au mur, un groupe électrogène (décor). |
| Base : entrepôt | 13 × 8 × 16 | Des rayonnages jusqu'au plafond et une allée pour manœuvrer. |
| Base : réfectoire | 13 × 6 × 16 | Deux tables, une cuisine au fond, des fenêtres de chaque côté. |
| Base : observatoire | 13 × 8 × 13 | Murs et toit de verre. |
| Base : hangar à véhicules | 17 × 9 × 17 | Une baie de 9 × 5 ouverte sur l'extérieur : l'air n'y tient pas. |
| Base : place couverte | 17 × 8 × 13 | Des bancs, des arbres et le drapeau, sous verrière. |
| Base : poste de commandement | 17 × 8 × 15 | La table holographique, six pupitres et de grandes vitres sur le terrain : on y suit tout ce qui sort et tout ce qui rentre. |
| Base : salle du conseil | 13 × 6 × 13 | Une table ronde de pupitres, un tableau, une vitre : la colonie y décide. |
| Base : sanitaires | 11 × 6 × 11 | Trois douches, trois toilettes, des lavabos sous un long miroir ; on y laisse la poussière du dehors. |
| Base : poste de garde | 13 × 6 × 13 | Les écrans de surveillance, un râtelier de casiers et deux cellules vitrées. |
| Base : salle de sport | 15 × 7 × 13 | Pour garder ses os sous une petite gravité : tapis, bancs, sacs, et la vue sur le terrain. |
| Base : veillée | 13 × 6 × 13 | Des fauteuils, des livres, un aquarium : on y attend l'aube ensemble. |
| Base : chambres | 15 × 6 × 15 | Six chambres fermées de part et d'autre d'un couloir, chacune avec sa fenêtre. |
| Base : maison du gouverneur | 13 × 6 × 13 | Un bureau, un salon, une chambre et sa salle d'eau : pour celui ou celle qui répond de la colonie. |
| Base : support de vie | 21 × 10 × 14 | Recycleur, électrolyseur, réservoir et climatisation : l'air et l'eau de toute une ville. |
| Base : recyclage | 19 × 8 × 11 | Compacteur, cuve à biomasse et craqueur d'ammoniac : ici, rien ne se jette. |
| Base : station d'ergol | 25 × 8 × 14 | De quoi refaire le plein des navettes sans remonter à bord. |
| Base : bouclier | 17 × 11 × 17 | Le projecteur sous sa coupole : il tient les tempêtes et le reste à distance. |
| Base : gravité | 17 × 11 × 17 | Un cœur de gravité pour les mondes qui pèsent trop peu, ou beaucoup trop. |
| Base : réacteur | 21 × 13 × 23 | Un réacteur à fusion posé sur le sol d'une planète : la colonie ne dépend plus de personne. |
| Base : tour de guet | 9 × 18 × 9 | Trois étages et une vigie vitrée : on voit venir le mauvais temps, et les visiteurs. |
| Base : école | 13 × 6 × 13 | Six pupitres, un tableau, une carte du ciel : les premiers enfants de la colonie. |
| Base : cantine du port | 15 × 6 × 13 | Un long comptoir, des tables hautes, de la lumière basse : le premier lieu que trouvent les équipages de passage. |
| Base : aire d'atterrissage | 23 × 6 × 23 | Une dalle balisée où poser une navette, ses feux, son mât et de quoi ravitailler. |
| Base : champ solaire | 19 × 6 × 15 | Quatre grands panneaux et leur transformateur, à ciel ouvert. |
| Base : éoliennes | 21 × 12 × 9 | Trois éoliennes en ligne : là où il y a de l'air, il y a du courant. |
| Base : chantier de forage | 15 × 10 × 15 | Une tour, ses tiges, une pompe et des conteneurs : la colonie cherche ce qu'il y a dessous. |

#### Dômes

Ronds et vitrés, avec un passage possible sur chacun des quatre côtés. Le terrain autour de la coupole reste comme il est.

| Dôme | Largeur × hauteur × profondeur | Contenu |
| --- | --- | --- |
| À aménager | 17 × 11 × 17 | Une coupole vide, son sol et sa lumière : le reste est à vous. |
| Grand, à aménager | 29 × 15 × 29 | Vingt-neuf blocs de large et rien dedans : de quoi y bâtir tout un quartier. |
| Jardin | 17 × 12 × 17 | De la mousse, des fleurs et un grand arbre : l'endroit où l'on va respirer. |
| Forêt | 31 × 17 × 31 | Quatre grands arbres, un sous-bois et un sentier : une forêt entière sous le verre. |
| Cultures | 23 × 13 × 23 | Trois couronnes de bacs autour d'une cuve d'oxygène : de quoi nourrir toute la colonie. |
| Habitations | 23 × 13 × 23 | Huit alcôves sous le verre, chacune avec son lit et son armoire, autour d'une place commune. |
| Grand-place | 27 × 15 × 27 | Le monument au centre, des bancs, des étals : c'est là que la colonie se rassemble. |
| Planétarium | 21 × 14 × 21 | Le système entier tourne au-dessus des sièges ; on vient y apprendre le ciel. |
| Atelier lourd | 29 × 15 × 29 | Presse, bras robotisé, pont roulant et turbine : de quoi fabriquer gros. |

- **Poser** : module en main, viser un mur ; la salle se monte derrière, le sol à hauteur des pieds. Le cadre bleu montre l'emprise, le rouge ce qui gêne. En créatif, ce qui gêne est remplacé.
- **Avec ou sans murs** : accroupi + clic droit. Sans les murs, seul l'équipement est posé, pour une salle déjà bâtie aux mêmes dimensions.
- **Retour en arrière** : la plaque à droite de l'entrée démonte tout (accroupi + clic, deux fois) et rend le lieu, blocs et coffres compris. Aussi : `/rebirth salle demonter`, à l'intérieur.
- **Protection** : montée par un organisateur, la salle devient une zone incassable, comme le reste du vaisseau.
- **Interrupteur à cadre** : clic droit maintenu pour l'abaisser ou le relever. Il éteint la machine ; la console et lui montrent toujours le même état. Relevé sur le réacteur, le vaisseau passe au courant de secours ; A.T.L.A.S., lui, passe sur ses batteries de secours.
- **Autour** : armoire électrique (état de la machine), baie mémoire (journal technique du bord, en morceaux), soufflerie (évacue la chaleur), bobines (décor ; les toucher fait mal). Posés à la main, ils suivent la machine la plus proche, à 18 blocs au plus.
- **Couloir et carrefour** se clipsent comme les bases : bout à bout, ou sur un mur pour y ouvrir une salle.
- `/rebirth salle poser <salle> [equipement_seul]` monte une salle devant soi ; la commande propose tous les noms.

### Bâtir avec les plaques et le mobilier de bord

- **Plaques** : murs, sols et plafonds de bord sont dessinés par plaques de 3 × 3 blocs. Un bloc posé continue la plaque voisine, dans tous les sens et d'une matière à l'autre ; seul, il devient le coin en bas à gauche d'une nouvelle plaque, vu de face. Accroupi : on commence une plaque sans suivre les voisines.
- **Recaler** : au tournevis de configuration, un clic sur le mur fait glisser d'un cran toutes les plaques reliées.
- **Mobilier** : cent blocs, les mêmes que dans les salles (onglet « Rebirth · Déco ») : douze murs, neuf sols, quatre plafonds, une verrière, des dalles et escaliers, et tout ce qui meuble un mess, des quartiers, une infirmerie, une soute, une serre. Les sièges s'utilisent, les lampes s'allument au clic, tables et tuyaux se raccordent.
- Recettes : au tailleur de pierre, à partir d'une paroi de bord.

## Navigation

Le Meridian ne bouge jamais dans le monde : c'est l'univers qui défile autour de lui, au poste de pilotage dans un système, par l'hyperespace d'un système à l'autre (tunnel de lumière rouge et cyan pendant le saut). Le Système solaire et plusieurs systèmes à disque de débris ont des **ceintures d'astéroïdes**, visibles quand le vaisseau les traverse.

- **Moteur de saut** (7×7×12) : il se charge tout seul ; le saut part quand il est chargé et que le vaisseau a du courant. Une avarie « moteur » (EVA) l'empêche.
- **Carburant** : matière noire, 0,12 g par année-lumière, prélevée dans toutes les cuves. Un saut ne suit que les couloirs de la route, 32 al au plus.
- **Durée** : 5 min + 40 s par année-lumière (de 11 à 26 min selon l'étape). Un saut en cours à la fin d'une session reprend à la suivante.
- **Le saut ne téléporte rien** : pendant l'animation, l'univers se replace pour que le Meridian sorte en bordure du système visé, du côté d'où il vient, la proue vers l'étoile. Les navettes, scaphandriers et objets à moins de 256 blocs du vaisseau sont emportés avec lui ; ce qui est plus loin reste dans le système de départ (espace profond) jusqu'à son retour.
- **Anomalie** : `/hyperspace anomalie nextjump` (admin) fait sortir le prochain saut dans un système situé à peu près entre le départ et la destination (créé s'il n'en existe pas). `/hyperspace anomalie annuler` désarme.
- **Lancer** : carte interstellaire de la console (systèmes au bout d'un couloir en surbrillance), ou `/rebirth nav jump <système>` (op). Saut forcé : `/rebirth forcehyperspace`.
- **Personnes dehors** : si quelqu'un est sur une planète du système, ou à plus de 256 blocs du vaisseau, le départ attend cinq minutes. Tous les écrans affichent « Saut imminent : veuillez regagner le vaisseau » avec le compte à rebours, et la puce des absents montre un rappel que « Ne pas déranger » ne coupe pas. Tout le monde rentré : départ dans dix secondes. Sur les cartes de la console, un bandeau donne les noms des absents, avec « Partir maintenant » et « Annuler le départ » (droit de lancer un saut). Le saut forcé n'attend personne.
- **Restés en arrière** : au départ, un écran leur propose trois suites. Fabriquer une balise et tenir bon ; fabriquer une balise et regarder les étoiles (l'interface s'efface, une touche rend la main) ; reprendre à bord avec un nouveau départ (affaires laissées sur place, personnage porté disparu au journal).
- **Balise de détresse** : se fabrique avec le plan reçu à ce moment-là. Posée à découvert, elle apparaît sur la carte de la console comme une liaison com « SOS · nom », et prévient la passerelle toutes les cinq minutes.
- **Le départ manqué** : le plan de vol tient en un saut, du Soleil à Alpha du Centaure (4,4 al), et c'est le seul possible au début. Ce saut est toujours dévié : le vaisseau ressort vers Gliese 581, Luyten ou Ross 128, le système solaire est perdu, et il reste huit sauts au moins.
  - **Déclencher** : console, Carte interstellaire, panneau « Charge en Rethium » (poste admin), ou `/rebirth nav depart monter [minutes]` (12 par défaut). La charge monte lentement, puis s'emballe : jauge en haut de l'écran de chacun, annonces d'A.T.L.A.S. à 4, 15, 35, 60 et 85 %, alerte jaune puis rouge, grondements.
  - **Partir** : l'équipage lance le saut quand il veut, sans carburant ni moteur chargé. À cent pour cent, le vaisseau part seul. S'il y a des gens dehors, le rappel habituel de cinq minutes s'applique.
  - **Choisir l'arrivée** : liste du panneau, ou `/rebirth nav depart arrivee <système|hasard>`. Personne à bord ne la voit à l'avance.
  - **Annuler** : `/rebirth nav depart calmer`. **Rejouer** : `/rebirth nav system sol` remet tout au départ.
  - Un équipage qui saute vers Alpha sans que la charge ait été lancée est dévié lui aussi.
- **La route** : 24 systèmes, tous réels, reliés par des couloirs sans Rethium. À l'ouverture de la carte, le filtre R-1 efface les systèmes noyés ; un bouton le rejoue. Alpha du Centaure est l'objectif, au milieu d'une mer de Rethium dont il faut faire le tour. Deux ou trois départs partent de chaque système, les voies se croisent sans jamais se fermer.
- **Choisir** : un clic sur un système donne ses mondes et ce qu'on en voit de loin : gravité, température, gaz du ciel. Un système jamais approché n'a que le nombre de ses mondes.
- **Le prix d'un monde** (note sur cinq, ce qu'il en coûte d'y vivre, ce qui abonde, ce qui manque, l'air exact, les dangers) ne se sait qu'une fois posé, avec l'**analyseur de terrain**. Les organisateurs voient tout, et peuvent révéler ou effacer un relevé depuis la console ou avec `/rebirth nav analyse donner <planète>` et `oublier [planète]`.
- **Chaque système** a des planètes au Rethium et au moins un monde praticable. Mercure, Vénus et Mars ne se visitent qu'avant le départ.
- **Régler** : l'éditeur de systèmes de la console a un champ « Couloirs » ; un système ajouté se relie ainsi aux autres. `/rebirth nav catalogue ancien` recharge l'ancienne région de fiction, `catalogue reel` la route.

### Planètes

- Chaque planète est un cube géant entouré de couches d'atmosphère ; on y entre en traversant l'atmosphère (à pied ou en navette).
- Chaque planète a sa gravité, sa température et son air. Seule Alpha du Centaure se vit sans condition ; ailleurs, l'air se paie toujours de quelque chose.
- Sur place, la brume et l'horizon prennent la couleur de l'atmosphère ; les mondes envahis de Rethium sont noyés dans une brume épaisse.
- On repart en montant tout en haut de la dimension. Resté en arrière après un saut : on ressort dans l'espace profond, récupéré quand le vaisseau revient.
- **Rethium** : beaucoup de planètes non habitables en ont ; une navette qui n'en sort pas en 15 s explose.
- **Analyseur de terrain** (3×4×3, fer, vitres, redstone, diamant, paratonnerre) : posé à même le sol d'un monde, il fore vingt-quatre mètres, goûte l'air, et rend son verdict en une minute et quart sur son écran. Le relevé profite à tout l'équipage : carte, fiches, carnet d'exploration, page « Où s'installer » du manuel en jeu. Il se récupère à la pioche.
- **Fiches des planètes** : `/planetes`, table holographique (accroupi + clic droit) ou bouton « Fiche » du poste d'astrogation. Globe, température, gravité, pression, air, équipement à prévoir, et les lignes de la carte cochées « visible » dans la console. Au sol, la jauge de température du HUD affiche celle de la fiche.
- **Liaison com** : balise posée sur une navette, visible en direct sur la carte du système, dans la console.
- **Mondes des planètes** : 40 planètes ont chacune leur monde (voir « Les quarante mondes ») ; toutes les planètes au Rethium mènent à un même vide noyé de brume violette, où l'on arrive en haut (chute ralentie).
- **Froid et chaud extrêmes** : au-delà de 80 °C ou sous −55 °C, la combinaison s'use d'elle-même (huit minutes à plus de 350 °C, trois fois plus à l'ombre). Une doublure thermique cousue dans le torse ralentit cette usure de deux fois et demie.
- **Entrée atmosphérique** : une navette qui plonge vers une planète chauffe 3 s avant de basculer ; les gens à bord voient la cinématique (plasma, tremblement, éclair, atmosphère qui s'ouvre).
- **Bouclier** : le générateur de champ de force tient un bouclier hexagonal autour du Meridian ; il arrête les projectiles, s'use aux impacts et s'effondre 20 s s'il est vidé. Il entoure tout le vaisseau construit (enveloppe apprise au chargement des tronçons) ; `/rebirth bouclier recalculer` la remesure, et une zone de vol réglée (`/rebirth nav vol zone`) a priorité.
- **Se rendre près d'une planète** : `/rebirth nav tp <planète>` (op), au-dessus de l'atmosphère d'une planète du système en cours.
- **Se déplacer dans le vaisseau** : `/rebirth tp passerelle`, `/rebirth tp piece <nom>` (pièce nommée dans la console), `/rebirth tp point <nom>` ; points nommés : `/rebirth point definir <nom>` (là où l'on se tient), `supprimer`, `liste`.
- **Forme du vaisseau** : le « à bord » suit la forme du schematic du Meridian. Calage automatique, ou `/rebirth vaisseau caler` près de la coque (`caler <x y z>` avec une origine approximative, `fixer <x y z>` pour l'origine exacte). `/rebirth vaisseau abord` dit si l'on est à bord.
- **Simuler une entrée ou une sortie** (assis dans un vaisseau Create) : `/rebirth nav simuler entree rethium` ou `entree planete` joue la descente (cinématique, avec ou sans Rethium) ; `/rebirth nav simuler sortie` la remontée.
- **Temps des astres** : `/rebirth temps vitesse <facteur>` (op) accélère orbites, rotation et ciel des planètes (3600 = une heure par seconde, 0 = figé) ; `avance <heures>` fait un saut dans le temps ; `normal` remet l'horloge à la vitesse réelle.

### Les quarante mondes

Chaque monde a ses régions (trois au moins), son ciel, ses blocs (336 en tout) et **une loi** : une règle du lieu, expliquée par le carton d'arrivée et suivie par la jauge en haut de l'écran. Les joueurs n'ont rien à demander au staff. Les lois ne touchent ni le créatif ni les spectateurs. `/rebirth nav tp <planète>` mène au-dessus de l'une d'elles.

- 15 mondes abritent la vie ; les autres sont faits de roche, de glace, de verre, de métal ou de cristaux.
- La note dit ce qu'il en coûte de s'y installer : 5, rien ; 4, presque chez soi ; 3, à une condition ; 2, on peut y tenir ; 1, une escale ; 0, quelques minutes.
- Un monde regorge d'une ressource et manque d'une autre. C'est voulu : la route se choisit aussi pour ce qu'il reste en soute.
- Alpha du Centaure a sept régions : vallon bleu, canyon fauve, forêt de cristal, vallée verte, rives claires, marais des songes, et des îles suspendues reliées par des ponts de roche, d'où tombent des cascades. La nuit, plantes et bêtes s'allument ; rien n'y attaque. Un porte-jardin soigne ceux qui restent à ses pieds, une bande de veilleurs escorte les voyageurs.
- Rien n'a été bâti sur ces mondes : ni murs, ni ruines, ni colonies. Tout y est roche, glace, cristal ou vivant.
- Le relief a deux échelles : le sol où l'on marche, calme, et le grand relief (chaînes de montagnes, falaises, gorges, enceintes de cratères), haut de soixante à cent vingt blocs.
- Les géants sont de vraies constructions en blocs, de cinquante à cent cinquante blocs : arbres, champignons, arches, squelettes, cristaux, glaciers, volcans, algues volantes. Une forêt est faite d'une ou deux espèces à tous les âges ; on change d'espèce en changeant de vallon.
- On se déplace à pied : des sentes franchissent les falaises. Les plateaux les plus raides et les îles volantes demandent un détour, une liane ou un jetpack.
- On monte aux arbres-mondes par les champignons en escalier autour du tronc, et aux roches portées par une algue par la liane du bord.
- À pied, on se pose dans un endroit dégagé des environs, face à ce que le lieu a de plus grand ; un équipage arrive côte à côte. Une navette entre au-dessus des montagnes et des géants, là où il reste de l'air. Avant l'analyse, le carton d'arrivée montre une phrase d'ambiance ; après, la loi du monde.
- Une planète déjà visitée garde son ancien terrain. Pour la refaire : arrêter le serveur, sauvegarder, supprimer `dimensions/rebirth/<planète>` (ce qui y est construit disparaît avec).

| Planète | Monde | Note | Ce qui tue | Comment y vivre | Abonde | Manque |
| --- | --- | --- | --- | --- | --- | --- |
| Mars | Le Silence rouge | 1/5 | La jauge de silence monte quand personne n'est à moins de vingt blocs. Pleine, elle appelle des voix, puis le noir. | Restez à deux. La pierre sourde coupe le bourdonnement : adossez-vous-y. | Fer, glace de la calotte | Air, vivres, bois |
| Proxima b (AUBE) | La ligne du matin | 4/5 | Trop à l'est, la chaleur ; trop à l'ouest, le gel. Les éruptions de l'étoile brûlent quiconque voit le ciel. | Suivez la flèche du terminateur. Pendant une éruption, mettez un toit au-dessus de vous. | Cuivre, bois de cuivre, eau du terminateur | Exotite |
| Ross 128 b | La nuit vivante | 2/5 | Dans le noir, l'ombre s'épaissit autour de vous et finit par mordre. | Marchez sur la mousse-lueur : elle s'allume sous vos pas. Gardez une lampe. | Bois, matières lumineuses, charbon | Métaux |
| Teegarden b | Le réseau | 3/5 | Les vesses-de-loup éclatent au contact et vous lancent dans un nuage de spores. | Accroupissez-vous sur un nœud rose : le réseau vous dépose au nœud suivant, dans la direction de votre regard. | Vivres (champignons), fibres | Métaux, pierre |
| Gliese 581 c | Les miroirs | 0/5 | Pendant l'éclat, qui voit le ciel sans baisser les yeux est aveuglé, puis brûlé. | Comptez les secondes avant l'éclat ; mettez-vous sous un toit, ou accroupi, le regard au sol. | Quartz, sel | Eau, métaux, vivres |
| TRAPPIST-1 b | La croûte | 0/5 | La croûte cède une seconde après votre passage. | Accroupi, vous ne pesez rien : elle tient. Debout, ne vous arrêtez jamais. | Cuivre, soufre, un peu d'exotite | Eau, tout ce qui vit |
| TRAPPIST-1 e (CENDRILLON) | Minuit | 2/5 | Entre deux minuits, les tempêtes de cendre ramènent la vue à quelques pas. | À minuit, cueillez les roses de verre : au dernier coup, elles se brisent toutes. | Charbon, suie, verre | Vivres, eau |
| TRAPPIST-1 g | Les geysers | 1/5 | Un geyser vous projette à vingt blocs ; sans combinaison, l'eau gèle sur vous. | Montez sur un évent quand il siffle : c'est l'ascenseur vers les plateaux. | Glace : l'eau de cent vaisseaux | Métaux, vivres |
| LHS 1140 b (THALASSA) | L'œil d'eau | 2/5 | Plus on plonge, plus l'eau serre ; seule la combinaison EVA tient au fond. | Un évent d'oxygène remplit vos réserves : reliez-les comme des pierres de gué. | Eau, oxygène, vivres, nacre | Sol ferme, métaux |
| TOI-700 d | Le jardin carnivore | 1/5 | Une gueule refermée serre plus fort chaque fois que vous vous débattez. | Immobile et accroupi, elle vous relâche. Un équipier peut aussi la frapper. | Bois, fibres, vivres | Métaux, sommeil |
| K2-18 b | Le ciel qui brûle | 1/5 | Un coup de feu, une torche, un joueur en flammes, et l'air s'embrase autour de vous. | Rangez les torches et les armes. Les poches d'hydrogène se cassent à la main, doucement. | Hydrogène, méthane, glace | Oxygène, métaux |
| HD 188753 Ab | La pluie de verre | 0/5 | La pluie de verre traverse les combinaisons de qui reste à découvert. | Un plafond d'un bloc suffit. Après l'averse, ramassez les éclats plantés. | Quartz, améthyste, hydrogène | Sol, eau, métaux |
| Kepler-442b | Les géants | 3/5 | Un coup de feu ou une course trop près d'eux, et tout le troupeau charge. | Approchez au pas. À l'arrêt, ils vous oublient, et se laissent photographier. | Bois, vivres, fibres, charbon | Métaux, exotite |
| Mercure | Les ombres longues | 0/5 | Au soleil la combinaison cuit ; la nuit, elle gèle. Le changement prend trois minutes. | Le jour, d'ombre en ombre. La nuit, restez près d'une pierre encore chaude, au soleil d'hier. | Fer, étain, un peu de glace au fond des cratères | Air, tout ce qui vit |
| Vénus | L'enclume | 1/5 | Plus vous descendez, plus la combinaison s'écrase ; l'acide fait le reste. | Vivez sur les îles. Les plongées au sol se comptent en dizaines de secondes. | Pyrite, or, soufre | Eau, sol ferme |
| Gliese 667 Cc | Les marées de gravité | 2/5 | À marée basse on saute par-dessus les arches ; à marée haute, une chute de trois blocs fait très mal. | Regardez la jauge avant de sauter. La pierre de lest garde un poids normal à qui s'y tient. | Quartz, eau, pierre légère | Vivres, métaux |
| Tau Ceti e | Le désert statique | 1/5 | À pleine charge, l'éclair part de vous, vers le premier métal ou le premier ami. | Touchez un cuivre dressé pour vous vider : l'éclair recharge la batterie de la combinaison. | Cuivre à foison, un peu d'exotite | Eau, vivres |
| Tau Ceti f | La chair | 1/5 | Creuser le blesse. Il se referme, puis il envoie ses anticorps. | Prenez peu, loin des autres. Une glande donnée au sol le calme. | Os (engrais), graisse, vivres | Bois, métaux |
| Wolf 1061 c | Le canyon des vents | 2/5 | Une rafale emporte un homme debout par-dessus la corniche. | Quand les orgues chantent, vous avez quatre secondes : accroupi sur une pierre d'ancrage, ou derrière un mur. | Or | Eau, bois |
| Gliese 1061 d | Le tambour | 1/5 | Au coup, tout ce qui est posé saute. Sur l'os, on tombe ; sur la croûte vibrante, on vole. | Sautez de croûte en croûte, en mesure : c'est le seul chemin vers les plateaux. | Quartz, os | Eau, métaux |
| Luyten b | Le marais bleu | 1/5 | La dose monte près de l'uranite et ne redescend que lentement. | Quatre blocs de distance suffisent. Le plomb natif, tenu en main ou posé entre vous et la source, protège. | Uranium, plomb, eau (à filtrer), un peu d'exotite | Vivres sains |
| Kepler-186 f | Les pierres qui retiennent | 2/5 | Se tromper d'ordre le referme, et réveille deux gardiens. | Regardez le cristal s'allumer, puis touchez ses faces dans le même ordre. Après quatre manches, il se fend et livre ce qu'il contient. | Cuivre, charbon, pyrite | Vivres, exotite |
| Kepler-62 e | Les tapis | 3/5 | Un tapis porte trois secondes, puis coule avec vous. | Ne vous arrêtez que sur les nénuphars durs et les îles de tourbe. | Eau, vivres, fibres | Pierre, métaux |
| Kepler-62 f | La boucle | 1/5 | Toutes les deux minutes, la boucle vous ramène dix secondes en arrière, où que vous soyez. | Une ancre chronale vous garde dans le présent. Un cristal chronal, touché, vous rend aussi la santé d'il y a quinze secondes. | Or, chalcopyrite | Vivres, eau |
| Kepler-1649 c | La ruche | 2/5 | Casser la cire donne l'alarme : l'essaim arrive en dix secondes. | Frottez-vous à une fleur-phéromone : pendant une minute, vous êtes de la famille. | Vivres (miel), cire | Métaux, pierre |
| Kepler-22 b | Les sables liquides | 3/5 | Qui s'arrête s'enfonce. | Courez d'une roche-île à l'autre. Pris au piège, sautez sans cesse, ou lancez un câble. | Or, grès, bois des îles | Eau |
| Kepler-452 b | Les collines aimantées | 2/5 | Le fer que vous portez vous traîne vers la magnétite, et la carte ne marche plus. | Laissez armures et outils en fer à la navette. Le cuivre, l'or et les combinaisons ne craignent rien. | Fer à foison, exotite | Eau, vivres |
| 55 Cancri e | Le monde de carbone | 0/5 | La foudre tombe toutes les trente secondes, sur le point le plus haut. | Plantez une pointe de graphite et éloignez-vous : là où l'éclair frappe, le charbon devient diamant. | Charbon à foison, diamant, un peu d'exotite | Eau, fer |
| WASP-12 b | L'arrachement | 0/5 | Pendant l'arrachement, il n'y a plus de poids et tout monte vers le ciel. | Accrochez-vous à un crampon naturel, ou à un câble SAFELINE, avant la fin du compte à rebours. | Exotite à foison, or | Sol, eau, avenir |
| GJ 1214 b | La vapeur | 2/5 | On se perd avant de se fatiguer, et ce qui vit ici vous entend. | Accroupissez-vous d'un coup : votre sonar dessine ce qui vit alentour. Les pierres d'écho portent quatre fois plus loin. | Eau en quantité, bois, cuivre | Lumière, exotite |
| Alpha Centauri Ab | Terre promise | 5/5 | Aucun. C'est le seul monde du voyage dont on peut dire cela. | Retirez votre casque. Vous êtes arrivés. | Tout, en quantité raisonnable | Rien |
| TOI-700 e | La meute | 4/5 | La meute vous flaire, vous encercle, et rien de ce que vous portez ne l'arrête. | Dormez en hauteur, sur les tours de craie. Une fleur de guet allumée les tient à distance ; ne courez jamais. | Terre fertile, bois, vivres, craie | Métaux, exotite |
| Teegarden c | Le rideau du ciel | 0/5 | Quand le rideau balaie la plaine, il boit les batteries : lampe, combinaison, tout s'éteint. | Mettez-vous sous un toit de pierre pendant l'orage. Entre deux orages, le cœur d'un voile recharge ce que l'orage a pris. | Exotite à foison, glace | Vivres, métaux, énergie |
| Lune de 55 Cancri f | Les bulles | 2/5 | Hors des bulles, il n'y a rien à respirer. Dedans, l'air est bon, mais il n'y en a que pour quelques-uns. | Allez de bulle en bulle. Traverser une coque ne la casse pas : elle se referme derrière vous. | Quartz, air des bulles, terreau | Métaux, exotite |
| LHS 1140 c | Le feu bleu | 0/5 | Un gaz plus lourd que l'air remplit les creux, monte, redescend. Dedans, on s'endort en trois respirations. | Restez au-dessus de la nappe. Quand la jauge monte, montez aussi : elle redescend toujours. | Soufre à foison, fer, un peu d'exotite | Eau, air |
| Wolf 1061 d | L'anneau tombé | 0/5 | Il en tombe encore : une pluie de blocs, annoncée par une traînée dans le ciel. | Sous un arc, ou sous trois blocs de pierre, on ne risque rien. Après l'averse, les cratères neufs sont pleins de métal. | Métal météorique, fer, or, glace | Vivres, air |
| Gliese 1061 c | Le temps de l'ambre | 2/5 | Elle coule encore, lentement. Qui s'attarde sous les arbres est pris, recouvert, gardé. | Ne vous arrêtez pas sous ce qui goutte. Un équipier pris dans l'ambre se libère à la pioche, et vite. | Charbon, ambre, résine, bois pétrifié | Métaux, vivres |
| Kepler-1649 b | La verrerie | 0/5 | Quatre cents degrés : même la meilleure combinaison s'use à vue d'œil. On y va pour des minutes, pas pour des heures. | Comptez votre intégrité, pas votre oxygène. L'ombre des vagues de verre divise l'usure par trois. | Quartz, verre, cuivre | Eau, temps |
| TRAPPIST-1 f | La nef de glace | 2/5 | La voûte écoute. Trop de bruit, et ses aiguilles tombent. | Marchez, ne courez pas ; creusez loin des lustres. Si la glace chante, collez-vous à un pilier. | Glace, sel, mer sous la glace | Métaux, vivres |
| Kepler-186 d | Le cimetière des géants | 1/5 | Leurs os chantent, très bas. Celui qui se tait assez longtemps finit par s'endormir debout. | Parlez. À la radio, à voix haute, à n'importe qui. Le silence endort, une voix réveille tout le monde à vingt blocs. | Os et craie : l'engrais de toute une colonie | Métaux, bois |

### Les merveilles, et ce qui les explique

Pour l'organisateur : les joueurs découvrent la dernière colonne dans le carnet, une fois le terrain analysé. Rien ne vole, ne brûle ou ne brille sans raison.

| Planète | Ce qu'on ressent | À voir | Pourquoi cela tient |
| --- | --- | --- | --- |
| Mercure | Un seul rayon de soleil sépare la fournaise du gel. On avance d'ombre en ombre, au pied de murs qui n'ont jamais bougé. | Les enceintes | Des cratères dont le rempart monte à cent mètres. Sans vent ni pluie pour les user, ils sont aussi nets qu'au jour du choc. |
| Vénus | Le ciel pèse. Tout ce qui est en bas est bas, écrasé, fondu ; tout ce qui est en haut est rose et tient sur rien. | Les radeaux d'écume | Une roche mousseuse, pleine de gaz léger. Sous quatre-vingt-dix atmosphères, l'air est assez épais pour la porter, comme l'eau porte une pierre ponce. |
| Mars | Rien ne bouge, rien ne répond. Des monuments sans auteur, et entre eux une distance que la voix ne franchit pas. | Les témoins | Le reste du plateau est parti en poussière, vent après vent, pendant trois milliards d'années. Ces tours sont les derniers morceaux de l'ancien sol. |
| Gliese 581 c | Un silence blanc, si plat qu'on y entend sa propre combinaison. Une seule chose dépasse, et elle vous renvoie votre image. | Les miroirs dressés | Le sel cristallise en feuillets. Là où le sol se soulève, un feuillet sort d'un bloc, poli par le vent. L'éclat de midi se concentre à son pied. |
| Luyten b | L'eau éclaire les arbres par en dessous. C'est beau, et c'est ce qui vous tue. | La forêt sur pilotis | Le plomb du sol brûle les racines : les arbres se tiennent hors de l'eau, sur des échasses qu'ils refont chaque saison. On marche dessous comme sous une halle. |
| Ross 128 b | Il fait nuit depuis toujours et la forêt s'en est chargée. Chaque arbre est une lampe ; entre deux lampes, quelque chose attend. | L'arbre-lanterne | Sans soleil, tout vient de la chaleur du sol. Le plus vieil arbre pompe cette chaleur et la rend en lumière ; la vie entière tourne autour de lui, à distance de ce qu'il éclaire. |
| Wolf 1061 c | Le vent a tout couché dans le même sens, sauf la pierre. On marche dans des couloirs, plié en deux, entre des murs qui sifflent. | Les vis de grès | Un tourbillon se forme toujours au même endroit, derrière la même crête. Le sable qu'il porte s'y colle depuis des siècles : la colonne a la forme du vent. |
| Wolf 1061 d | Le ciel est déjà tombé une fois. Il en reste des morceaux grands comme des villes, et il en tombe encore. | L'anneau couché | Une lune trop proche s'est brisée en anneau, puis l'anneau a freiné et s'est abattu d'un bloc. Les tronçons les plus longs se sont plantés aux deux bouts : ce sont les arches. |
| Teegarden b | Vous êtes minuscule, et vous êtes attendu. Le sol prévient les arbres, les arbres se penchent. | Les grands chapeaux | Un seul organisme, dont chaque champignon est un doigt. Il pousse en hauteur sur les crêtes pour semer ses spores au vent : plus la crête est haute, plus le chapeau est grand. |
| Teegarden c | Le ciel descend jusqu'à vos pieds. On traverse la lumière sans rien sentir, puis la lampe s'éteint. | Les rideaux | La planète n'a presque pas de champ magnétique : les aurores touchent le sol. Là où elles reviennent chaque nuit, la glace garde leur couleur et la rend. |
| Gliese 667 Cc | La pierre hésite entre tomber et partir. Votre corps aussi. | L'archipel suspendu | Trois soleils tirent la planète. Trois fois par heure leurs forces s'additionnent, et la roche la plus légère, une ponce pleine de vide, décolle ; elle ne pèse jamais assez longtemps pour redescendre. |
| GJ 1214 b | On n'y voit pas à dix pas. On devine un tronc à sa chaleur, une falaise à son écho. | Les montagnes d'eau | L'eau sort bouillante et chargée de pierre. En refroidissant, elle la dépose au bord : la source a bâti elle-même la colline d'où elle coule. |
| Tau Ceti e | L'air grésille. Tout ce qui dépasse a déjà été frappé, et vous dépassez. | La forêt d'éclairs | La foudre fond le sable en tubes de verre, toujours au même endroit : le métal du tube attire l'éclair suivant. Chaque arbre de verre est une centaine de coups de foudre. |
| Tau Ceti f | Ce n'est pas un paysage. Il respire, il est chaud, et il sait que vous êtes entré. | La bouche | La bête n'a jamais fini de grandir : ses os percent sa peau là où elle s'étire, et ses vieilles dents affleurent aux endroits où elle a cessé de manger. |
| HD 188753 Ab | Pas de sol. On passe d'un nuage à l'autre sans regarder dessous, et la pluie coupe. | Les nuées solides | Plus on descend, plus l'hydrogène est dense. À cette hauteur, il porte une neige de silice qui s'agglomère : un nuage, assez dur pour qu'on y marche, assez léger pour ne pas couler. |
| K2-18 b | Un monde gris et doux où l'on parle bas : une étincelle suffirait. | Les porteuses | Une algue qui se gonfle de l'hydrogène de l'air chaud et s'élève. Ses racines n'ont pas lâché la roche où elle avait germé : elle l'emporte, et ce qui pousse dessus avec. |
| LHS 1140 c | La nuit, on jurerait une ville. Il n'y a personne : c'est le sol qui brûle, sans bruit et sans fumée. | Les cônes bleus | Le soufre remonte par les volcans et prend feu en touchant l'air. Une flamme de soufre est bleue ; on ne la voit que de nuit, et de près il est trop tard. |
| LHS 1140 b | On coule longtemps avant de voir le fond, et le fond est un jardin. Personne n'a jamais fait de bruit ici. | Les coraux en tables | La lumière est rare sous l'eau : chaque corail bâtit un plateau au-dessus du précédent pour la lui prendre. Les plus vieux ont soixante étages de guerre lente. |
| Kepler-62 e | Tout tangue. Un pays entier passe à l'horizon, toutes voiles dehors, et ce pays, c'est le vôtre. | Les plantes-navires | Rien n'a de racines au fond, alors les plantes ont appris le vent. Leurs flotteurs portent, leurs feuilles se tendent : ce sont elles qui font dériver les tapis. |
| Kepler-62 f | Une seconde s'est arrêtée ici. Le bloc n'a pas fini de tomber, la goutte n'a pas fini d'éclater. | L'instant retenu | Le cœur de la planète tourne en sens inverse et bloque le temps par endroits. Ce qui explosait explose encore ; ce qui tombait n'a pas encore touché le sol. |
| Gliese 1061 c | Une forêt entière retient son souffle derrière une vitre jaune. La vitre coule encore. | Le prisonnier | Des arbres blessés ont saigné leur résine pendant mille ans. Elle a tout recouvert, bêtes comprises, sans rien abîmer. Certaines ont les ailes ouvertes. |
| Gliese 1061 d | Un coup. On compte. Un coup. Au bout d'une heure, votre cœur s'est mis au pas. | Les peaux tendues | La planète est creuse et bat comme un tambour, à cause de sa lune. À chaque coup, la croûte s'étire entre les os d'un ancien squelette de roche : la peau est restée tendue. |
| TRAPPIST-1 b | Le sol sonne creux. On court d'un pilier à l'autre, avec sous les pieds un orange qui respire. | Les orgues | Une coulée épaisse refroidit lentement et se fend en prismes à six pans. La lave d'en dessous les a poussées dehors, d'un bloc, comme des touches. |
| TRAPPIST-1 e | Il neige gris sur une forêt morte. On marche entre des troncs qu'on ne peut pas entourer à dix, et tout est tendre comme du charbon. | La forêt de suie | Elle a brûlé en une nuit, debout, faute d'oxygène pour finir. Sous la cendre, les racines vivent encore : c'est ce qui fleurit à minuit. |
| TRAPPIST-1 f | Une cathédrale sans dieu, et qui écoute. On y chuchote sans que personne l'ait demandé. | La nef | L'océan a gelé en surface, puis s'est retiré dessous : il reste la voûte. Les piliers sont d'anciens tourbillons, pris pendant qu'ils tournaient. |
| TRAPPIST-1 g | Quelque chose de très grand respire sous la glace. Tous les quarts d'heure, il souffle. | Les geysers pris | L'eau jaillit à cent mètres par moins soixante : elle gèle avant de retomber. Chaque souffle ajoute une couche à l'arbre de glace laissé par le précédent. |
| Kepler-186 d | On traverse une cage thoracique en une minute de marche. Aucun n'a de blessure. | Les gisants | Ils sont venus mourir ici, tous tournés vers le même point du ciel. Leur os est creux et percé : quand le vent s'y prend, il chante. |
| Kepler-186 f | Personne n'a taillé ces angles. C'est ce qui met mal à l'aise. | Les vieux cubes | La pyrite cristallise en cubes, et un cube nourrit le suivant. Les plus anciens ont l'âge de la planète et la taille d'un immeuble ; leur cœur a gardé la charge de chaque éclair. |
| 55 Cancri e | Tout est noir, sauf ce qui a été assez serré. L'orage cherche le point le plus haut ; ne le soyez pas. | La nef de diamant | Le carbone, à cette pression, n'a pas le choix : il devient diamant. Il pousse par paires, chaque prisme penché vers celui d'en face jusqu'à le toucher. |
| 55 Cancri f | Dehors, rien, pas même un son. Puis une vitre ronde, et derrière, un jardin qui n'attend personne. | Les bulles | Des œufs de verre semés par une vie disparue. La coque laisse passer la lumière et garde l'air ; au centre, le jardin refait le sien, à condition d'être peu nombreux. |
| Kepler-1649 b | Une mer en furie, arrêtée net, et si chaude que l'air ondule. C'est magnifique ; il vous reste quatre minutes. | La déferlante | Quand l'étoile se rapproche, la dune fond et le vent la soulève. Elle fige en retombant. Chaque été en ajoute une, toujours dans le même sens. |
| Kepler-1649 c | On marche à l'intérieur de quelque chose de construit, à l'échelle de quelqu'un d'autre. Le bourdonnement vient de partout. | Les grandes salles | Les plus vieilles alvéoles n'ont jamais servi à pondre : elles aèrent la ruche. La cire des étages du dessus y a coulé en colonnes, et c'est là que pousse ce que l'essaim cultive. |
| Kepler-22 b | La mer avance. Elle fait le bruit d'un sablier, et les îles sont trop loin pour s'arrêter en route. | Les îles-falaises | Le sable ronge leur pied à chaque marée et le vent bâtit leur sommet. Elles poussent par le haut et maigrissent par le bas ; on y monte par les racines des palmiers. |
| WASP-12 b | Tout monte. Les pierres, la lumière, votre estomac. | Les îles arrachées | L'étoile tire si fort que la croûte s'est décollée par morceaux. Ils flottent à la hauteur où les deux poids s'annulent, étirés vers le haut comme du verre chaud. |
| Kepler-442 b | Vous êtes l'insecte. L'herbe se referme au-dessus de vous, et ce qui la fait trembler, plus loin, est en train de brouter. | L'herbe haute | Un air dense, une terre épaisse et six mois de jour : l'herbe n'a jamais eu de raison de s'arrêter. Les bêtes ont grandi pour l'atteindre. |
| Kepler-452 b | La boussole tourne, le couteau tire vers la colline. Ici, c'est le paysage qui vous veut. | Les fleurs de limaille | Une pierre d'aimant dresse la limaille le long de ses lignes de champ. Les orages les ont soudées. On voit donc, en vrai, ce que d'habitude on dessine. |
| TOI-700 e | On pourrait vivre ici. C'est exactement ce que pense la forêt, et elle vous regarde entrer. | La haute futaie | Mille ans sans feu ni hache. Les troncs montent droit pour la lumière et le sol reste nu : on y voit loin, et on y est vu de loin. La meute chasse là. |
| TOI-700 d | C'est luxuriant, tiède, sucré. Rien ne pique, rien ne grogne. Tout attend que vous fassiez un pas de plus. | Les urnes | Sous une lumière trop faible pour nourrir une feuille, les plantes ont trouvé autre chose. Les plus hautes urnes contiennent plus de suc qu'une citerne, et des os. |
| Proxima b (AUBE) | C'est toujours l'aube. D'un côté l'horizon brûle, de l'autre il gèle, et la forêt entière regarde du même côté. | Les arbres-panneaux | Le soleil ne se couche pas, il reste au ras du sol. Chaque arbre dresse ses feuilles face à lui, et les plus vieux font de l'ombre à une vallée. |
| Alpha Centauri Ab | On lève la tête, et on continue de la lever. Des montagnes passent au-dessus des arbres. Pour la première fois du voyage, rien ne vous en veut. | Les monts suspendus | Des algues de l'air, gonflées d'hydrogène, ont germé dans la roche et l'ont soulevée avec elles. Leurs racines enserrent la montagne ; quand une outre crève, l'île descend un peu, et une autre pousse. |

### Fonder une colonie

1. **Décret.** Console, page Navigation, système actuel, planète choisie, bloc « Colonisation » : deux officiers différents de niveau 3 ou plus y entrent chacun leur code, depuis n'importe quel terminal. Le premier code attend trente minutes. Chaque officier voit son code dans « Manuel et éjection ».
2. **Le Cœur.** Il ne se fabrique pas. Il est remis une seule fois par monde, à qui a saisi le second code ; si cette personne n'est pas en jeu, au premier officier présent.
3. **La pose.** Clic droit au sol, sur le monde décrété. Le Cœur s'ouvre et la pièce centrale (21 × 14 × 21, deux étages) se monte autour de lui en une vingtaine de secondes. Il lui faut du terrain naturel ; des pieds comblent une pente.
4. **Les modules.** Clic droit sur le Cœur : les 73 modules préfabriqués s'y fabriquent, un à la fois, avec le fer, le quartz, le verre, le cuivre, la poudre lumineuse et la redstone de son inventaire, plus la machine centrale pour les salles de machines. Ils n'ont plus de recette à l'établi.
5. **L'ouverture.** Un officier de niveau 3 ou plus y déclare la colonie ouverte : titre à l'écran pour tout l'équipage, ligne au journal, état visible dans la console. Le même bouton la ferme.

#### Le panneau de la base

Le bouton « Panneau de la base », à l'écran du Cœur, ouvre la console sur la colonie ; tout poste informatique posé sur ce monde fait pareil. Depuis le vaisseau, on passe de l'un à l'autre en haut du menu. Les pages sont celles du bord, limitées à la base :

- **Accueil** : carte des modules, habitants présents, temps qu'il fait dehors, ce qui demande une action.
- **Colonie** : modules, machines, réserves, et l'onglet « Administrer ».
- **Plan, Portes, Habitants, Caméras, Messages, Journal** : comme à bord.

| Ordre | Niveau |
| --- | --- |
| Parler à toute la base | 2 |
| Renommer, ouvrir ou fermer, lancer ou lever une alerte | 3 |
| Sceller toutes les portes, démonter un module | 5 |

Vigilance et évacuation font sonner la base et changent ses lumières ; le vaisseau voit l'alerte. Une base sans personne garde son dernier état connu et se réveille le temps d'exécuter un ordre. Elle a son propre courant : les pannes du vaisseau ne l'atteignent pas, et ses machines ne servent pas au vaisseau.

#### Bon à savoir

- Dôme de 24 blocs : air respirable, loi du monde suspendue. Chaque essence (vie, feu, froid, mémoire) donnée au Cœur l'élargit de 4 blocs, jusqu'à 40.
- Cassé, le Cœur se ramasse ; reposé dans sa pièce, il reprend sa place. La plaque à droite de l'entrée démonte toute la pièce et le rend.
- Organisateur : `/rebirth nav colonie decreter <planète>` remet le Cœur sans code, `/rebirth nav colonie revoquer <planète>` annule le décret (un nouveau décret remet un autre Cœur). En créatif, il se pose sur n'importe quel monde ; accroupi, il se pose seul, sans la pièce.

### Ce que les mondes permettent de fabriquer

Quatre objets, pas plus, et l'analyseur de terrain qui se fait avec du métal ordinaire. Le reste du butin sert à bâtir, à décorer et à vendre.

- **Catalyseur boréal** : dans le condenseur, seize cristaux d'exotite comptent double.
- **Doublure thermique** : cousue dans une combinaison, contre l'usure du froid et du chaud.
- **Sifflet** : pose ou rappelle un compagnon.

### Carnet d'exploration

- 51 espèces animales, au corps modelé et articulé une par une, plus les plantes et roches rares. Elles ne vivent que sur les mondes vivants. Appli **Carnet** de la puce.
- Le carnet est vierge au départ. La page d'un monde s'ouvre quand quelqu'un s'y pose, avec son nom seul. L'analyseur de terrain écrit le reste : texte, dangers, conseils, et les espèces à trouver dans les onglets Faune et Flore, avec leur nombre.
- La fiche du monde s'affiche à ceux qui y sont dès que l'analyse finit, puis à chaque atterrissage. Avant l'analyse, on ne lit que le nom et une phrase d'ambiance.
- Une espèce entre au carnet quand quelqu'un la photographie avec la puce (elle doit être dans le cadre, assez grande). La première observation est signée et payée : config `primeDecouverte` (250 par défaut, un cinquième pour une plante ou une roche, 0 pour rien).
- La deuxième photo, de n'importe qui, révèle le comportement de l'animal.
- Les photos du carnet ne s'effacent pas avec l'âge.
- **Compagnons d'épaule** : dix petites espèces s'apprivoisent avec leur plante préférée. On en garde huit au plus ; un seul à la fois voyage sur l'épaule, visible de tous, prévient d'un danger précis et suit son maître après sa mort. L'inventaire a une rangée « Compagnons » : clic pour l'épaule ou le repos, clic droit pour la fiche (nom, origine, rendre à son monde). **L'ordinateur de bord** y choisit n'importe quelle espèce, même géante, projetée en hologramme.

### Passerelle

- **Postes** : fauteuil du commandant (on s'y assoit, état du vaisseau en permanence), pilotage, astrogation (pilote automatique jusqu'en orbite haute d'une planète), machines (crans de poussée, arrêt d'urgence), capteurs (radar, relèvements bâbord/tribord), communications (annonces à l'équipage), alerte (verte, jaune, rouge), table holographique (le système en cours, vaisseau compris).
- **Disposition conseillée** : fauteuil au centre, pilotage et astrogation devant, machines, capteurs et communications en arc sur les côtés, table holographique entre le fauteuil et les postes avant.
- **Cartes de la console** : la carte stellaire montre les planètes sur leur orbite réelle et le vaisseau à sa position et à son cap ; la carte interstellaire est centrée sur le vaisseau, en échelle logarithmique.

## Équipage

La puce d'identité est la clé de tout : portes, consoles, nom connu des autres ; le reste de la vie à bord passe par le menu N, les gestes et la console.

### Identité et puce

- **Puce d'identité** : portée dans son emplacement dédié (à côté du personnage), elle passe avant celles du sac. Une puce ramassée donne l'identité de son propriétaire aux yeux du vaisseau.
- **Se présenter** : personne ne connaît votre nom tant que vous ne vous êtes pas présenté (accroupi + clic droit main vide sur la personne : menu d'identité, ou menu N). Le même menu permet de demander son identité et de lui donner un surnom ; « révéler ma véritable identité » n'apparaît qu'après une présentation sous pseudonyme. Au-dessus des têtes : le nom connu, sinon « Inconnu ».
- **Menu N (refonte du 22/12)** : onglets Mon état (poste, grade, accès, vie, puces à porter), Présenter, Fiche de poste, Guide (9 étapes illustrées pour débuter, chacune liée à sa fiche), Manuel (recherche dans les fiches), Gestes, Réglages (jauges, inventaires, écran de puce, effets visuels, planètes, astéroïdes, volume des alarmes, touches) et Aide (écrire au staff).
- **Puce** : P = surimpression (horloge, quart, air, appels, GPS, canaux), O = accueil à widgets et applis : Appels, Messages, Contacts, GPS, Canaux, Alertes, Fil, Votes, Photo, Galerie, Musique, Banque, Store, Calculette, Caméras (si un flux est détourné), Réglages. Voir « Puce et applis ».
- **Menu N** : carte d'identité (visage, puce portée et son état), puis quatre onglets : se présenter (à la personne visée, à tous, sous pseudonyme, vraie identité), puces sur soi, gestes, aide (demande au staff).

### Uniformes, grades et gestes

- La tenue vient de l'ordinateur de bord : le commandement donne un grade, le grade porte un modèle d'uniforme et des insignes (écusson d'unité). L'uniforme se dessine par-dessus l'armure ; seule la ceinture trahit le matériau porté.
- 26 tenues en relief (poches, col, épaulettes, outils du métier), grade sur les manches et les épaules, nom dans le dos sur les 15 tenues de terrain. Le pack de ressources « uniformes_basiques » remet les anciennes textures plates.
- **Ordinateur de bord (joueur)** : un grade au-dessus du capitaine, pour incarner l'IA du vaisseau. Accréditation affichée « niveau MAX », tous les droits à bord et dans la console ; pas les commandes d'opérateur de Minecraft. Attribué par un admin seulement : poste admin de la console, ou `/rebirth ia ajouter <joueur>` (et `retirer`). `/uniforme` fait défiler l'uniforme de l'ordinateur, le corps holographique (bleu transparent, rayons de lumière, même en combinaison) et la tenue civile.
- **Diffusion de l'IA** (touche **I**, ou `/ia diffuser`) : l'image du joueur apparaît en haut à gauche chez tous ceux qui sont à bord ou dans l'overworld et refait ses gestes en direct (marche, accroupi, bras, tête) ; sa voix (Simple Voice Chat) les atteint partout, avec un très léger timbre de machine. Touche I encore : fin.
- **G** : salut militaire. **H** : garde-à-vous (rompu en bougeant). **U** : marche au pas. `/repos` arrête.
- Le **simulateur d'uniformes** (onglet voisin de ce manuel) affiche les vrais modèles en volume du mod sur un skin : les 28 tenues, les insignes de chaque grade, l'écusson d'unité, le nom au dos, l'hologramme de l'IA et les trois combinaisons.

### Santé et soins

Un système de soins de base, partie par partie. Touche **K** : son propre corps ; clic droit sur quelqu'un avec du matériel : le sien.

| Partie | Points de vie | Si elle est touchée |
| --- | --- | --- |
| Tête | 8 | À zéro : la mort |
| Torse | 14 | À zéro : la mort |
| Bras (deux) | 7 chacun | On travaille et on frappe moins bien |
| Jambes (deux) | 8 chacune | On marche lentement ; une grosse chute les casse |

- **Bandage** : arrête un saignement, rend un peu de vie peu à peu. **Attelle** : une fracture, six minutes. **Trousse de soins** : blessure sérieuse, et soulage les atteintes critiques. **Morphine** : trois minutes sans douleur.
- Bras ou jambe à zéro : hors service jusqu'à un bandage ou une trousse. Le reste guérit avec le repos et la nourriture.
- **Deux atteintes critiques** : l'**asphyxie** (plus d'air, CO₂, noyade) et la **surpression** (au-delà de 4 g). Une jauge monte tant que la cause dure ; pleine, il reste quelques secondes à vivre. Elle redescend seule en une demi-minute une fois la cause passée.
- À l'écran : rien quand tout va bien ; sinon une silhouette avec les parties touchées.

### Médecine légale

- **Morts** : le corps reste avec son inventaire ; housse mortuaire, morgue, funérailles par le sas. **Table d'autopsie** (deux blocs de long) : 45 s, rapport signé (identité génétique, cause et heure du décès, toxicologie, conditions).

### Vie à bord

- **Rations** lyophilisées : chaude (cuite) nourrit plus et réchauffe, froide rafraîchit. Les plats se préparent sur n'importe quelle table de craft alimentée.
- **Recettes** : tout ce qui se fabrique a maintenant sa recette (serrures, coffres, fenêtres, bâtons lumineux, passerelle, ordinateurs). Les portes s'agrandissent : une porte et un lingot (ou un bloc de fer au-delà de 3×3) donnent la taille suivante.
- **Fabrication réglementée** : la console décide qui peut fabriquer quoi (libre, réservé, interdit, recette de remplacement).
- **Armurerie** : P-9 « Alterra » (9 mm), « Vigile » (.45 ACP), AR-7 « Meridian » (5,56 mm), « Breacher 12 » (calibre 12), LR-338 « Horizon » (.338). À bord, munitions frangibles. Le portique de sécurité sonne sur arme ou boîtier d'intrusion.
- **Caméras** : image 320×180 avec les vraies textures des blocs (le serveur les demande aux clients connectés et les garde dans le monde ; tant qu'une texture manque, la couleur de carte du bloc la remplace), contours, jusqu'à 20 sur la console ; un boîtier d'intrusion détourne un flux vers sa puce (12 s à côté de la caméra). Caméra portative : flux par code (console ou Mindows › Surveillance).
- **Éclairage de bord** : tous les blocs lumineux du mod (panneau, paroi, plafond, réglette, applique, projecteur, balise, gyrophare, tube, lampes, lumière de sas) suivent la session (chaud, blanc, ambre, bleu nuit) et réagissent :
  - par pièce : feu (orange et rouge), air qui s'échappe (bleu qui clignote), plus d'air (bleu fixe), azote (bleu pâle), machine en panne ou court-circuit (grésillement), alarme de la pièce ;
  - partout : alerte 1 à 5 (jaune qui respire, orange, rouge qui bat, double éclat), courant de secours (rouge sombre), réacteur abîmé (creux brefs) ;
  - A.T.L.A.S. : cramoisi au rythme d'un cœur hors de contrôle, plus faible à chaque module retiré ; gris éteint ; au redémarrage la lumière repart du noyau.
  - Les lampes de Minecraft prennent la teinte et les variations générales, pas le clignotement par pièce. Chaque joueur règle l'effet : menu N › Réglages › « Lumière ». `lumiereSansAir` à false coupe le bleu des pièces sans air.

### Effets visuels et pack de shaders

Le mod installe un pack de shaders **Rebirth** dans `shaderpacks/` : il se choisit dans Iris ou Oculus comme n'importe quel pack (Options › Vidéo › Packs de shaders). Ombres douces et colorées, lampes chaudes, sources lumineuses qui brillent, rayons de lumière, halo, et un éclairage façon raytracing : vrais reflets de la scène sur l'eau, le verre, le métal et les sols polis, ombre des recoins, lumière qui rebondit d'une surface à l'autre ; profils Bas à Ultra ; pas de brouillard dans l'espace ; « Ambiance des planètes » (options du pack) teinte l'image selon l'air de chaque monde. Chaque monde a son ciel (dégradé, halo du soleil, voiles d'altitude, rideaux de lumière la nuit) et une brume à sa couleur. Sur les mondes, les blocs lumineux gardent leur couleur, cristaux et glaces reflètent la scène, les plantes ondulent. Les autres packs (Complementary, BSL, Photon…) lisent aussi ces matières : réglage « LabPBR » du pack. Sans Iris, `/effets 1` ou `/effets 2` donne un étalonnage léger (désactivé par défaut).

### Interface

Jauges Rebirth à droite de la barre d'outils (faim, O₂ de combinaison, batterie, lifepack, ergol, souffle, armure), barre d'expérience retirée, barre d'outils toujours visible, messages en widget à gauche du HUD (T : historique et saisie ; / : invite de commande séparé, Maj + Entrée pour le garder ouvert). `/interface` : déplacer jauges et panneau d'environnement, revenir aux jauges classiques, garder les inventaires classiques. Inventaire, établi, coffres, fours, enclume, table de forge, scie, cartographie, métier à tisser, enchantement, alambic, balise, échanges avec les villageois et infobulles sont aux couleurs du vaisseau. La balise montre sa pyramide étage par étage ; les villageois écrivent leurs offres en toutes lettres, avec le prix, ce qu'il en reste et ce qui vous manque. Dans le vide, les sons deviennent sourds et ne portent plus : on n'entend que ce qu'on touche.

### Systèmes de sécurité

Pavés à code, lecteurs biométriques et lecteurs polyvalents verrouillent une porte comme un lecteur de carte (posés au mur à moins de 2 blocs, ils s'y lient) ; coffres-forts et coffres biométriques se verrouillent de la même façon.

- **Propriétaire** : celui qui pose le dispositif. Accroupi + clic droit = réglages ; clic droit = s'identifier. Voyant vert, rouge, ou orange clignotant (bloqué).
- **Pavé à code** : 4 à 8 chiffres tapés directement sur les touches du pavé (C efface, OK valide). 3 codes faux d'affilée = bloqué 30 s.
- **Tête d'un défunt** : accroupi + clic droit sur un corps avec une lame (épée, hache, cisailles) la récupère. Portée sur soi, elle ouvre toutes les serrures où l'empreinte de cette personne est enregistrée (portes, coffres, détecteurs).
- **Lecteur biométrique** : reconnaît la main, sans objet. Le propriétaire enregistre son empreinte ou celle d'une personne à moins de 8 blocs, et retire les empreintes de la liste.
- **Lecteur polyvalent** : carte, code et biométrie activables séparément ; « un seul mode suffit » ou « tous exigés » (ex. carte + empreinte). Les cartes acceptées s'ajoutent en les tenant en main.
- **Coffres** : 27 emplacements, code ou empreinte ; seuls le propriétaire et l'organisation les cassent.
- **Forcer** (boîtier d'intrusion) : terminal en trois étapes (caler l'onde, reproduire une séquence, injecter au bon moment) puis injection à moins de 3,5 blocs : 25 s (pavé), 40 s (biométrique), 55 s (polyvalent), 50 à 75 s (coffre). Réussite : verrou contourné 60 s. Échec (3 erreurs, ou on s'éloigne) : bloqué 20 s et propriétaire prévenu.
- **Tous les lecteurs d'une porte partagent les mêmes réglages** (code, empreintes, propriétaire) : un pavé ajouté à une porte déjà équipée prend ses réglages, on ne se crée pas d'accès en posant son propre lecteur.
- **Un lecteur cassé puis reposé** sur sa porte reprend code, empreintes, propriétaire et modes : la porte s'en souvient, même si c'était le seul. Les cartes acceptées et le détecteur de mouvement restent aussi sur la porte.
- **Charge thermique** : collée sur une porte, un coffre ou un lecteur, brûle 12 s. La porte est arrachée (cadre droit, battant au sol ou pièces figées ouvertes et calcinées, débris dans le passage : on voit qu'on passe), reste ouverte et n'est plus étanche : elle se répare à la trousse (accroupi, 3 passes de 2 pièces de rechange). Le coffre s'ouvre à tous, le lecteur est détruit ; « Réparer » dans les réglages les remet en service.
- **Taser T-4 « Torpeur »** (remplace le pistolet LX-2) : une cartouche, 9 blocs ; la personne touchée tombe, paralysée 6 s (`taserStunSeconds`).
- **Menottes** : sur une personne paralysée ou qui se rend (accroupie). Menotté : ni outils, ni inventaire, ni machines, ni portes. Laisse ou chaîne en main : clic sur la personne pour la faire suivre, puis clic sur une barrière, un mur, des barreaux pour l'y attacher. Frapper comme pour casser un bloc use les menottes : elles cèdent après 5 min de frappe cumulée, en une ou plusieurs fois (`handcuffWearSeconds`). **Clé de menottes** : clic sur la personne, ou menotté avec la clé sur soi (même au fond de l'inventaire) : clic droit.
- **Détecteur de mouvement** : accroupi + clic droit sur une porte pour le monter ou le retirer. La porte s'ouvre devant toute personne autorisée (carte sur elle, empreinte, droits console) et se referme une seconde après son passage ; jamais en confinement.

### Portes, fenêtres et tournevis

- **Un objet par modèle de porte** (onglet « Rebirth · Portes et fenêtres » : chaque style dans chaque taille, et les 23 portes animées). **Tournevis** : clic = variante de couleur, accroupi + clic = autre modèle de la même taille.
- **23 portes animées reprises de NTM Doors** (coffre-fort 5×5, accès sécurisé, porte blindée coulissante 7×4, sas rond, porte coupe-feu, confinement, bureau…) avec leurs sons, dans le même système (étanchéité, lecteurs, console). Leurs sons suivent le volume des alarmes, ou leur propre volume (réglage du volume des alarmes).
- **Joint de transition** (NTM) : sas circulaire 26×24 animé (24 s), et copies réduites 13×12, 7×6, 4×3, 5×5, 3×3, 1×1, chacune avec un son à sa vitesse. Il se pose debout ou à plat, dans un sol (accroupi + clic droit avec l'objet en main). Les icônes des portes montrent le vrai modèle 3D.
- **Plaques de porte** (toute porte d'au moins deux blocs de haut ; clic sur la porte ou sur le mur à côté) : nom de la pièce ou de l'occupant et fonction, à droite, à gauche ou au-dessus ; accroupi + plaque pour la retirer. **Panneaux de bord** (direction, zone, fonction, nom ; 1 à 4 blocs ; 16 pictogrammes ; flèche) et **plaques mémorielles** (laiton). Modifiables par celui qui les a posés, l'orga ou en créatif.
- **Fenêtres** : 26 modèles, un objet chacun (hublots, oculus, hexagonales, octogonales, losange, arches, meurtrières, bandeaux, cabines, panoramiques, baies d'observation, verrières), cadre en relief, étanches. Verre transparent, teinté au colorant (seau d'eau : clair). Rideau intégré à la forme : clic droit, redstone ou interrupteur. Tournevis : finition du cadre.

### Sessions informatiques

- Chaque poste (écran simple, double, quadruple, triple, mural, bureaux 2 et 3 places) est un terminal du serveur du vaisseau : la puce ouvre **sa** session au clic, sans mot de passe ; elle reste ouverte 5 min sur ce poste, « Fermer la session » la verrouille.
- Ce qui est proposé dans l'ordinateur dépend du métier attribué par l'organisation.
- **Techniciens réseau** (et informaticiens, administrateurs système) : application « Annuaire réseau » (liste des comptes) ; avec leur **clé réseau** sur eux, un clic sur un poste propose « Ouvrir ma session » ou la session de n'importe qui.

### Fiche et carte d'identité

À la première connexion, avant le nom RP : prénom, nom, sexe (homme, femme, ou « Autre » avec un mot de 15 caractères au plus), âge (18-80), lieu de naissance, taille (150-200 cm) et corpulence (mince, normale, forte). Taille et corpulence changent vraiment la silhouette ; la fiche donne une carte d'identité à montrer.

### Volume des alarmes

Chaque joueur règle le volume des alarmes, klaxons et sirènes du bord (50 % par défaut) : menu N › Réglages (ou Aide) › « Volume des alarmes… », ou `/alarmes`. Le réglage s'ouvre tout seul la première fois qu'un joueur choisit son nom RP. Les sons se règlent par famille sous un volume général : alarmes, portes (liées aux alarmes ou à part), communications, vaisseau, armes, équipage.

### Chat, puce et sons

- **Chat** : devant chaque message, écusson du service (d'après le métier de la console), écusson d'unité porté, grade (couleur de l'insigne) et métier ; le détail au survol.
- **Atmosphère** : plus de panneau d'air seul à l'écran ; c'est un widget de la surimpression de la puce (P). Surimpression masquée : un voyant en haut à droite (puce, air dangereux, appel) rappelle la touche.
- **Sons à travers les cloisons** : voix, machines et portes arrivent assourdis à travers murs, portes fermées et vitres (jusqu'à 4 cloisons). Les voix de Simple Voice Chat suivent la même règle : compréhensibles derrière une cloison, un murmure derrière trois.

### Réserves : commandes et réglages

| Commande (niveau 2) | Effet |
| --- | --- |
| `/rebirth survie` | Courant, air, eau, combustible en une ligne |
| `/rebirth reserve <combustible\|eau\|oxygene\|azote\|reacteur> <0-100>` | Règle une réserve, ou l'état du réacteur |
| `/rebirth figer <true\|false>` | Plus rien ne se consomme, entre deux séances |
| `/rebirth trappes <ouvrir\|fermer>` | Trappes extérieures |
| `/rebirth declencher plombs` | Fait sauter les plombs |
| `/rebirth declencher incendie [hasard\|ici\|piece <nom>]` | Met le feu dans une pièce |
| `/rebirth declencher rebellion` | L'ordinateur de bord n'obéit plus |
| `/rebirth declencher <machine\|coque>` | Une panne, un dommage de coque |
| `/rebirth arreter <plombs\|incendie\|rebellion\|avaries>` | Arrête tout de suite |
| `/rebirth avaries rythme <minutes>`, `rythme_coque <heures>` | Leur fréquence |

Les mêmes réglages sont dans la console, page Scènes, onglet Réserves. Durées et risques : section `reserves` du fichier de configuration (`heuresParPleinDeCombustible`, `trappesMinutes`, `trappesRisqueReacteur`, `trappesRisquePlombs`, `eauHeuresParCuve`, `reserveAirMinutes`, `rechargeAirMinutes`, `dommageCoqueMinutes`, `airChuteMinutes`, `methaneHeures`, `usureReacteurParPlein`, `usureReacteurParHeure`, `usureReacteurParPanne`, `entretienReacteur`).

L'écran « État du vaisseau » (poste Machines de la passerelle, ou bouton d'un compteur) montre la même chose en jeu.

### Vaisseau toujours chargé

Tout le Meridian (zone du schematic calée) reste chargé, même loin des joueurs : bouclier, réseau électrique, machines de survie et moteur de saut tournent partout à bord. Réglage serveur `keepShipLoaded` (activé par défaut). Pensez à caler le vaisseau (`/rebirth vaisseau caler`).

### Gravité des entités

La gravité du vaisseau s'applique à toutes les entités, pas seulement aux joueurs : PNJ, animaux et monstres, mais aussi bateaux, wagonnets, objets au sol, blocs qui tombent et projectiles (0 g dans le vide, gravité de la pièce dans un compartiment, zones de gravité orientée).

### Interrupteurs et rideaux extérieurs

- **Interrupteur** (mural) : clic droit pour basculer. Il allume ou éteint les éclairages de bord reliés (une lumière éteinte ne consomme rien) et ouvre ou ferme les rideaux reliés.
- Relier à la trousse : clic sur l'interrupteur, puis sur chaque lumière ou rideau (re-clic = retirer) ; 48 liaisons, 32 blocs au plus.
- **Rideau extérieur à lamelles** : posé dehors, contre la vitre. Les rideaux voisins se raccordent en un seul tablier (caisson en haut, glissières sur les côtés) qui s'enroule vers son caisson ou redescend (posé contre une vitre verticale, une verrière ou un hublot de sol : le caisson se place du côté vers lequel on regarde) en un peu plus d'une seconde par rangée : interrupteur, bouton ou levier contre l'un d'eux, ou clic droit (un second clic pendant le mouvement l'inverse).

### Structures incassables

Remplace l'ancien système de zones et de permissions de construction (page Construction de la console, retirée).

- **Marqueur de zone** (staff, onglet créatif) : clic sur un coin, clic sur le coin opposé, et tout le volume devient incassable. Accroupi + clic dans une zone : la retirer. Marqueur ou découpeur en main, les contours sont visibles.
- **Super baguette** (staff, onglet créatif) : clic gauche sur un coin, clic droit sur l'autre, jusqu'à 256 blocs de distance ; accroupi + clic droit pour protéger. Hors du mode créatif, rien ne s'y casse, même au découpeur. Sans sélection, accroupi + clic droit retire la zone visée. Ses contours sont violets. Ce qu'un joueur pose lui-même dans la zone reste démontable par lui.
- **Incassable** veut dire : ni la main, ni un outil, ni une explosion, un tir, un incendie ou un piston. Le mode créatif passe.
- **Découpeur d'ingénieur** : seul outil de survie qui démonte ces blocs. Sans recette, à remettre aux ingénieurs du bâtiment.
- **Blocs posés par les joueurs** dans une zone : ils restent démontables, sauf s'ils ont été posés par quelqu'un qui porte le découpeur.
- `/zone liste`, `/zone nommer <n°> <nom>`, `/zone supprimer <n°>` : opérateurs et grades qui ont le droit « zones ».
- La porte d'une zone reste vulnérable à la charge thermique et aux avaries : elle s'ouvre, elle ne disparaît pas.

## Sauvegarde hors du monde

Tout ce qu'il faut pour repartir d'un monde neuf, rangé dans `rebirth-sauvegardes/` à côté du serveur (pas dans `world/`). Opérateurs niveau 3.

| Commande | Effet |
| --- | --- |
| `/rebirth sauvegarde exporter` | Écrit `config.dat` et `joueurs.dat` dans un dossier daté |
| `/rebirth sauvegarde exporter config` | Seulement la config |
| `/rebirth sauvegarde exporter joueurs` | Seulement les joueurs |
| `/rebirth sauvegarde importer config\|joueurs\|tout <dossier>` | Prépare l'import ; appliqué au **prochain démarrage**, avant le chargement du monde |
| `/rebirth sauvegarde annuler` | Annule un import préparé |

- **config.dat** : toutes les données Rebirth du monde (pièces nommées et leurs blocs, compartiments, sections, ponts, calage du vaisseau, enveloppe, réserves de survie, réseau électrique, portes et lecteurs connus, pièces éjectables, avaries, navigation, écrans, diffusion, gravité, éclairage, règles de fabrication…), les réglages de chaque bloc Rebirth du vaisseau (portes, lecteurs, bouches, panneaux, machines, citernes…) et les entités Rebirth (corps…).
- **joueurs.dat** : chaque joueur tel quel (inventaire, coffre de l'Ender, position, équipement Rebirth, menottes portées et usure déjà faite, identité, fiche, écusson, uniforme, SAFELINE…), plus les identités connues, les comptes des ordinateurs, l'argent, les messages et le fil, les colis en attente, le staff et ses grades.
- **Monde neuf** : supprimez `world/`, recollez le vaisseau aux mêmes coordonnées, posez `config.dat` et `joueurs.dat` dans `rebirth-sauvegardes/a-appliquer/`, démarrez. Les fichiers appliqués partent dans `rebirth-sauvegardes/appliques/`. Les réglages des blocs s'appliquent dès que leur tronçon est chargé, si le bloc est bien là (sinon ignorés, voir le journal du serveur).
- **Vaisseau recollé ailleurs** : démarrez le monde neuf, collez le vaisseau, `/rebirth vaisseau caler`, puis `/rebirth sauvegarde importer tout <dossier>` et redémarrez. Le décalage est calculé et toutes les positions à bord suivent (pièces, portes, réseaux, joueurs, réglages des blocs). À la main : écrivez `dx dy dz` dans `a-appliquer/decalage.txt`.
- Hors des deux fichiers, déjà à l'abri : la console Meridian (personnes, métiers, groupes, règles d'accès…) vit sur le Worker, et les réglages du mod dans `config/`.

## Console Meridian

La console est l'interface d'A.T.L.A.S. : on y lit l'état du vaisseau et on y donne les ordres, selon le niveau de sa puce et le poste utilisé. Refaite le 30/12/2026 : dix-huit pages au lieu de vingt-six, un seul menu à gauche, et une page n'est jamais une liste interminable (recherche, filtres, blocs repliés).

**La recherche** (en haut du menu, touche /) trouve une porte, une pièce, une personne, une action, une page ou un article du manuel, parmi ce que la puce peut voir et faire. Une porte trouvée s'ouvre directement depuis le résultat. Entrée ouvre le premier.

| Page | À quoi elle sert |
| --- | --- |
| Accueil | « À faire maintenant » : une ligne par pièce ou machine à problème, la plus grave en haut, avec le bouton qui agit (extinction, acquitter). Le vaisseau en bref, les mobilisations, qui est dehors et son signal |
| Plan et pièces | Les ponts en colonne, le plan zoomable, quatre vues (État, Air, Température, Courant), la vue d'ensemble en coupe, en silhouette ou en 3D. **Fiche d'une pièce** : air, portes, température, courant, alarme, extinction, présents, caméras. **Fiche d'un pont** : la même chose d'un coup |
| Portes | Trouver une porte (voir plus bas), régler qui peut l'ouvrir, faire cycler un sas |
| Machines | État du courant et de l'air, réacteur et trappes, toutes les réserves ; onglets Pannes, Machines (allumer, éteindre) et Courant (un pont, une pièce, un appareil) |
| Équipage | Registre, fiche de chacun, affectation, puce ; onglet Grades |
| Caméras | Une grande image, la liste, une mosaïque de neuf au plus ; onglet des caméras portatives (code à 5 caractères) |
| Messages | A.T.L.A.S., canal général, canal de l'équipage |
| Alertes et annonces | Alerte de niveau 1 à 5, annonce, signaux ; mobilisation par la puce ; haut-parleurs, groupes, messages parlés et micros |
| Navigation | Carte interstellaire et saut ; carte du système actuel |
| Manuel et éjection | « En cas d'urgence », manuel par métier ; éjection d'une pièce avec deux codes d'officier |
| Journal | Tout ce qui s'est passé, avec recherche et filtres |
| Scènes (organisation) | Pannes et scènes à déclencher ; réserves ; A.T.L.A.S. et pare-feu ; technique |
| Réglages | Niveaux d'accès, noms des ponts et des pièces, terminaux, horaires de la séance et ambiance lumineuse, fabrication réglementée |
| Écrans (organisation) | Ce que montre chaque écran mural, par écran ou par groupe |
| Ressources (organisation) | Ce manuel, le simulateur d'uniformes, l'identité visuelle |

**Trouver une porte.** Le mod ne donne qu'un numéro aux portes : la console les nomme par la pièce qu'elles desservent. On tape un numéro, une pièce, un pont, un état (« scellée ») ou le nom d'un gestionnaire ; « 9, 7, 121 » affiche ces trois-là. Sans rien taper, la page propose les portes de la pièce où l'on se trouve et des pièces voisines, ses favorites (l'étoile de la fiche) et les dernières utilisées. Le plan du pont montre les numéros ; ceux qui se chevauchent reviennent en zoomant. Au niveau 5, un même ordre s'applique à toutes les portes trouvées.

**Écrans muraux.** Ils montrent des tableaux faits pour être lus de loin : vue d'ensemble, alertes, plan, air des pièces, machines, pannes, réserves, équipage, horloge et canal général, les deux cartes, le journal. Un écran réglé avant la refonte affiche la page la plus proche.

**Retiré** : la page Réseaux et son plan des câbles et des tuyaux (décoratifs depuis la simplification), les vannes (jamais gérées en jeu), les silhouettes d'uniformes de la page Équipage (remplacées par le simulateur). Air, Vie de bord, Avaries, Réserves, Vue d'ensemble, Alertes et Vue 3D n'ont plus de page à elles : leur contenu est dans les pages ci-dessus.

Permissions propres aux ingénieurs (niveau 4 par défaut) : ouvrir les trappes extérieures, couper un pont ou une pièce, éteindre un appareil, fermer les grilles d'une pièce. Les niveaux se changent page Réglages, onglet Niveaux d'accès.

## Avant la première séance

Neuf séances de 2 h 30, soit 22 h 30 de jeu. Avec les réglages par défaut et un vaisseau plein au départ :

| Réserve | Un plein dure | Sur l'aventure |
| --- | --- | --- |
| Combustible du réacteur | 12 h | Une ou deux ouvertures des trappes sur toute l'aventure |
| Eau, une seule cuve | 9 h | Une ou deux expéditions pour en rapporter |
| Oxygène, si l'air s'arrête | 1 h | De quoi finir une réparation sans courir |
| Pannes de machine | | Une ou deux par séance |
| Dommages de coque | | Deux environ sur toute l'aventure |

- [ ] Un réacteur à fusion, un électrolyseur, un recycleur, une cuve d'eau pleine, un générateur de gravité.
- [ ] Une pile à combustible ou un banc de batteries : sans cela, la moindre panne de réacteur coupe la gravité.
- [ ] Au moins une bouche d'aération dans chaque pièce habitée, en mode NORMAL.
- [ ] L'unité d'ergol cryogénique posée, et un réservoir dans chaque navette.
- [ ] Une antenne relais dans chaque navette qui part vers une planète.
- [ ] Cuves de matière noire remplies, moteur de saut chargé.
- [ ] `/rebirth survie` : courant normal, air produit, réserves à 100 %.
- [ ] Une trousse à outils et des pièces de rechange à plusieurs endroits ; bandages, attelles et trousses de soins à l'infirmerie.
- [ ] `config/rebirth/attributions.json` rempli, puis `/rebirth metiers recharger`.
- [ ] Pièces éjectables déclarées (`/ejectable`), terminaux de la passerelle cochés dans Structure, officiers de niveau 6 au moins prévenus de leur code.
- [ ] Un point relais au moins, et le noyau A.T.L.A.S. posé si l'ordinateur de bord doit pouvoir se rebeller.

## Inventaire du mod

Le mod ajoute 119 blocs d'équipement, 148 blocs de décoration de bord, 336 blocs propres aux planètes et plus de soixante-dix objets, regroupés ici par système. Les petites machines en double (électrolyseur, filtreur à CO₂, séparateur, catalyseur à méthane, générateurs de gravité par pièce) et la station de cuisine ont été retirées, y compris des anciens mondes.

| Système | Blocs et objets |
| --- | --- |
| Machines centrales | Réacteur à fusion, Pile à combustible de secours, Banc de batteries, Électrolyseur industriel, Recycleur atmosphérique, Centrale de climatisation, Cuve d'eau, Générateur de gravité central, Moteur de saut, Condenseur de matière noire, Citerne de gaz (3×5×3), Citerne cryogénique (3×3×5), Cuve de matière noire (3×5×3), Unité d'ergol cryogénique (5×4×3), Projecteur de bouclier (5×6×5), les cinq derniers avec un écran à jour en direct |
| Électricité | Compteur de pont, Compteur de pièce, Convertisseur FE, Trousse à outils |
| Aération et climat | Bouche (grille) d'aération, Gaine d'aération (déco), Grille de transfert d'air, Chauffage électrique, Refroidisseur électrique |
| Gaz et liquides (déco) | Tuyau de gaz, Tuyau directionnel, Compresseur, Condenseur, Embouteilleur, Dépressuriseur, anciens petits modèles des cuves (déjà posés seulement), Conduite d'eau ; objets : Bouteille de gaz, Bouteille cryogénique |
| Soins | Objets : Bandage, Attelle, Trousse de soins, Morphine |
| Azote | Compacteur de déchets, Cuve à biomasse, Craqueur d'ammoniac, Déchets biologiques compactés ; objet : Engrais azoté |
| Carburant et saut | Minerai d'exotite ; objets : Capsule de matière noire, Cristal d'exotite |
| Coque, portes, sas | Porte pressurisée (22 tailles), Panneau de sas, Plaque de colmatage ; objet : Pièces de rechange |
| EVA et survie | Poignée SAFELINE, Compresseur LIFEPACK ; objets : Câble SAFELINE, Lifepack, combinaison EVA (4 pièces), combinaison E.T (4 pièces) |
| Incendie | Foyer d'incendie, Détecteur incendie, Diffuseur anti-incendie (azote) ; objet : Extincteur à CO₂ |
| Ordinateur et écrans | Ordinateur de bord, Noyau A.T.L.A.S. (3×3×2), Écran, Écran plat, Écran transparent, Relais écran, Haut-parleur, Micro de bord, Toile suspendue ; objet : Configurateur d'écrans |
| Postes de travail | Bureau, Console et Terminal mural pour 9 métiers : ingénierie, médical, pilotage, sécurité, recherche, commandement, logistique, communications, agronomie |
| Sécurité | Caméra de surveillance, Portique de sécurité ; objets : Boîtier d'intrusion (piratage, détournement de caméra, brouilleur), Caméra portative |
| Navigation | Liaison com, Antenne relais (3×7×3), Balise de détresse ; objet : Plan de balise |
| Livraison et drones | Meridian Locker, Meridian Relay ; objets : Drone, Télécommande de drone |
| Construction | Objets : Marqueur de zone et Super baguette (staff), Découpeur d'ingénieur |
| Identité et uniformes | Objets : Puce d'identité, Écusson d'unité, Manuel de bord ; uniformes et insignes attribués par grade depuis la console |
| Laboratoire (décor) | Microscope, Analyseur sanguin, Incubateur, Banc d'essais, Synthétiseur pharmaceutique : un clic allume ou éteint, rien d'autre |
| Morts | Table d'autopsie, Tiroirs de morgue ; objet : Housse mortuaire |
| Armement | 5 armes, 9 munitions (9 mm, .45 ACP et leurs frangibles, 5,56 mm et perforantes, calibre 12 chevrotine et balle, .338 Lapua), cellule d'énergie ; pièces : canon, canon long, mécanisme, carcasse, crosse, lunette |
| Éclairage et fenêtres | Éclairage de bord, Interrupteur, Rideau extérieur à lamelles |
| Salles | 73 modules préfabriqués (dix salles de machines, 18 pièces, 36 modules de base, 9 dômes) et la pièce centrale d'une colonie, Interrupteur à cadre, Bobine haute tension, Armoire électrique, Baie mémoire, Soufflerie, Couronne A.T.L.A.S., Passerelle et son escalier, Chemin de câbles, Câbles pendants, Parois de bord (lisse, à trappe, ventilée, éclairée), Montant, Plancher et Plafond techniques |
| Grandes pièces | 22 décors de plusieurs blocs, animés, sans effet sur le vaisseau : Grosse turbine, Alternateur, Presse hydraulique, Bras robotisé, Cuve sous pression, Silo à grain, Échangeur thermique, Grosse pompe, Grappe de calcul, Grande parabole, Éolienne, Pont roulant, Champ solaire, Grand aquarium, Grand arbre, Planétaire, Monument des pionniers, Mur de ventilation, Caisson de sommeil, Transformateur, Conteneur, Tour de forage |
| Mondes | 333 blocs, plantes et cristaux des quarante planètes (onglet créatif « Rebirth · Les quarante mondes ») ; objets : Cœur de colonie, Catalyseur boréal, Doublure thermique, Sifflet |

### Onglets créatifs

Chaque objet n'est que dans un onglet.

| Onglet | Contenu |
| --- | --- |
| Rebirth · Utils | Machines, réseaux, écrans, postes, passerelle, sécurité et portique, médecine légale |
| Rebirth · Outils | Outils, cartes, combinaisons, bâtons lumineux, drone, armes et munitions |
| Rebirth · Portes et fenêtres | Toutes les portes, fenêtres, verrières, volets et sas |
| Rebirth · Déco | Parois, sols, plafonds, mobilier, éclairage, panneaux |
| Rebirth · Salles préfabriquées | Les quarante et un modules |
| Rebirth · Identité visuelle | Écusson d'unité, toiles et tableaux de la mission, d'Alterra, des services et du Meridian |
| Rebirth · Les quarante mondes, Matières | Blocs propres à chaque monde ; matières communes aux planètes |
| Rebirth · Anciennes machines à gaz | Décor, sans recette |

### Systèmes sans bloc propre

- **Atmosphère** : compartiments étanches détectés automatiquement, respiration (O₂, CO₂, pression), température.
- **Décompression explosive** et **dommages de coque**.
- **Réserves** du vaisseau (combustible, eau, oxygène, azote), comptées en temps de jeu.
- **Santé par partie du corps** (touche K), asphyxie et surpression.
- **Navettes** : carburant obligatoire au décollage.
- **Gravité** : par compartiment, zones orientées, sections pivotées.
- **Hyperespace** : vidéo de départ, tunnel, compte à rebours ; planètes, Rethium, espace profond.
- **Gestes** : salut (G), garde-à-vous (H), marche au pas (U).
- **Ordinateur de bord incarné** : grade, uniforme, corps holographique, diffusion à tous (I) ; extinction par l'équipage au noyau A.T.L.A.S.
- **Fiches des planètes** (`/planetes`), **lois des mondes** et **carnet d'exploration**.
- **Pièces mobiles** sur 60 petits blocs : ventilateurs, rotors, pistons, paraboles, balayage des écrans.
- **Puce** : surimpression (P), commandes (O), menu N.
- **Rations** : toute la nourriture en rations chaudes ou froides, cuisine à la table de craft.
- **Fabrication réglementée** par la console.
- **Suie** des incendies, persistante jusqu'à réparation.
- **Pièces éjectables** : /ejectable (pièce) ou /ejectable section (section d'anneau), double code d'officier, dérive puis destruction à 25 min.
- **Caméra portative** : code à 5 caractères, flux sur la console (page Caméras) ou dans Mindows › Surveillance ; caméras fixes réservées à l'accréditation et aux postes Sécurité et Commandement.
- **Console Meridian** et **A.T.L.A.S.** (journal, discussion, alertes).

## Fiches de poste et groupes

Les métiers ne se choisissent pas en jeu : l'organisation les attribue, les joueurs consultent leur **fiche de poste** (menu N, ou `/travail`).

- **Attribuer** : `config/rebirth/attributions.json`, une ligne par joueur, `"PseudoMinecraft": "Nom du métier"`, puis `/rebirth metiers recharger`. En direct : `/rebirth metiers attribuer <pseudo> <métier>` et `/rebirth metiers retirer <pseudo>` ; le fichier est mis à jour.
- **Les métiers** : `config/rebirth/metiers.json`, créé au premier démarrage avec les soixante postes. Pour chacun : `niveau` (accès, 0 à 7), `etiquettes` (portes), `chef`, service, quart. Trois champs facultatifs remplacent la fiche d'origine : `lieu`, `description`, `taches`.
- La fiche montre la mission, trois tâches, le lieu, le niveau d'accès, le quart, les chefs et les collègues.
- Le métier est transmis à la console, qui en tire le niveau d'accès et les étiquettes de porte. La console l'affiche, elle ne le change plus.

Groupes et entreprises : créés par n'importe quel joueur, sans limite de nombre (on peut appartenir à autant de groupes qu'on veut), rangs chef / adjoint / membre, invitations aux personnes proches, discussion (`/groupe SIGLE message`), caisse commune. Les membres déposent dans la caisse, le chef et les adjoints en retirent, depuis la Banque de la puce ; le staff peut aussi l'ajuster : `/rebirth groupe caisse SIGLE montant` (négatif pour retirer). Quand un groupe ferme, le reste va au compte de celui qui le ferme. Les groupes sont sauvegardés avec le monde et dans l'export `config.dat`.

## Argent, boutiques et livraisons

Un compte par identité de puce, ouvert à la première connexion avec la somme de base. Réglages : `config/rebirth/economie.json`, créé au premier démarrage : nom et symbole de la monnaie (crédits, cr), somme de base (1 000), six niveaux de vie, durée d'une livraison (`livraison`, 45 s) et boutiques de bord (objet, nombre, prix, stock ; `-1` = illimité). La boutique « Papeterie et loisirs » a été retirée ; elle disparaît aussi des fichiers déjà créés.

| Niveau | Clé | Somme de départ |
| --- | --- | --- |
| Démuni | `demuni` | 0 |
| Précaire | `precaire` | 200 |
| Modeste | `modeste` | 500 |
| (de base) | `base` | 1 000 |
| Aisé | `aise` | 3 000 |
| Riche | `riche` | 8 000 |
| Magnat | `magnat` | 25 000 |

| Commande (niveau 2) | Effet |
| --- | --- |
| `/rebirth argent voir <joueurs>` | Solde et niveau de vie |
| `/rebirth argent niveau <joueurs> <clé>` | Donne un niveau de vie : la différence entre les deux sommes de départ est versée ou retirée |
| `/rebirth argent prime <joueurs> <montant> [motif]` | Verse une prime (le motif s'affiche dans leur banque) |
| `/rebirth argent retirer <joueurs> <montant>` | Prélève, sans descendre sous zéro |
| `/rebirth argent fixer <joueurs> <montant>` | Fixe le solde |
| `/rebirth argent recharger` | Relit le fichier de réglages |
| `/rebirth argent reappro` | Remet à neuf le stock des boutiques de bord |

Les joueurs doivent être connectés et porter une puce valide. Entre eux : virements, demandes de paiement, petites annonces (l'objet est gardé par le serveur jusqu'à la vente ou au retrait ; 12 annonces par personne). Une puce ne peut pas être mise en vente. Qui porte la puce d'un autre utilise son compte.

### Livraisons, points relais et drones

- **Acheter** depuis n'importe où : un drone emporte l'achat au point relais le plus proche. **Vendre** depuis n'importe où : un drone vient prendre l'objet, l'annonce paraît après son passage.
- **Points relais** : Meridian Locker (orange) et Meridian Relay (framboise), 3 × 3 × 1 blocs, de l'air au-dessus pour le drone. Retrait à la borne avec sa puce. Un point relais cassé renvoie ses colis vers un autre ; sans aucun point relais posé, le drone livre en main propre. **Posez-en au moins un avant l'event.**
- **Trajet des drones** : ils partent du point relais le plus proche et y retournent, par les couloirs. Ils ouvrent les portes ouvertes à tous et les referment ; une porte réservée, ils la traversent comme un hologramme.
- L'heure d'arrivée est enregistrée : un colis arrive même si personne ne regarde, ou si le serveur redémarre. Le drone visible n'est qu'un décor.
- **GPS** : « Point relais le plus proche » dans l'appli GPS et dans Store › Mes colis.
- **Drone pilotable** : même appareil, douze minutes de vol, portée 96 blocs, une case d'inventaire, caméra à code de 5 caractères (console › Caméras, Mindows › Surveillance). Se pilote avec une télécommande liée d'un clic. Recharge près d'un point relais.

## Puce et applis

- **Messages** : privés (entre personnes qui se sont présentées) et groupes de 24 personnes au plus ; les groupes de travail y ont aussi leur conversation. Mille messages gardés par conversation.
- **Fil** : public, signé du nom de la puce, à faire défiler verticalement ; photo (4:5 ou paysage), musique, commentaires, « j'aime », enregistrés. Onglet « Rechercher » pour trouver quelqu'un et le suivre ; chacun a un profil et une photo de profil, prise en jeu ou choisie dans sa galerie. 200 publications, 80 commentaires chacune.
- **Canaux** : « Contacter le staff » ouvre un ticket sans quitter la puce.
- **Votes** : voir ci-dessous.
- **Photos** : prises en jeu sans interface, gardées sur l'ordinateur du joueur (`rebirth-photos/`). Une photo partagée est réduite (30 Ko au plus) et stockée par le serveur (300 au total, les plus anciennes partent d'abord). Une photo envoyée en privé n'est lisible que des deux personnes.
- **Coupures** : combinaison à plat, plus de messages, de fil ni de photos ; loin du vaisseau, les textes arrivent troués (voir Communications à distance).
- Comptes, annonces, messages, fil, votes et photos sont dans l'export `joueurs.dat`.

### Communications à distance

Tout passe par le vaisseau : messages, alertes, annonces, appels, voix d'A.T.L.A.S. À bord, c'est net et immédiat. Dehors, le signal décide du retard (12 secondes au pire) et du brouillage : trous dans les textes, souffle et mots avalés dans les voix.

| Où | Signal |
| --- | --- |
| À bord, et jusqu'à 150 blocs de la coque | Parfait |
| Dans l'espace, plus loin | Baisse peu à peu ; presque rien à 3 000 blocs |
| Sur une planète, sans antenne | Presque rien |
| Sur une planète, à moins de 600 blocs d'une **antenne relais** | Bon, avec un léger retard |
| Le vaisseau est dans un autre système | Aucun |

- **Antenne relais** : 3 × 7 × 3 blocs, à ciel ouvert, vingt secondes pour accrocher le vaisseau. Aucun câble. Elle reste active même quand personne n'est à côté, et apparaît sur la carte de la console.
- Deux personnes au même endroit se parlent normalement, sans passer par le vaisseau.
- L'avertissement d'un saut arrive toujours, partout, sans brouillage.
- Les messages troués redeviennent lisibles une fois revenu à portée.
- Boîtier d'intrusion, accroupi, en l'air : étouffe les communications autour de son porteur pendant 3 minutes.
- La console montre sur l'Accueil qui est dehors et son signal. Réglages : section `communications` du fichier de configuration.

### Votes et sondages

Appli **Votes** de la puce. Une identité, une voix ; le bulletin peut être changé ou retiré jusqu'à la clôture.

- **Qui peut en ouvrir** : droit « Créer un vote ou un sondage (puce) » de la console (Réglages › Niveaux d’accès), niveau 4 au départ. L'Ordinateur de bord et les opérateurs le peuvent toujours. Cinq votes ouverts à la fois par personne.
- **Types** : Pour / Contre / Abstention (vote officiel : adopté si les Pour dépassent les Contre), Oui / Non, ou 2 à 6 choix libres, avec une ou plusieurs réponses.
- **Réglages** : durée (5 min, 15 min, 1 h, 24 h, sans limite), qui vote (tout l'équipage, niveau minimum, service de l'auteur), quorum (25, 50 ou 75 % des inscrits), secret ou nominatif, résultats en direct ou à la clôture.
- **Inscrits** : les personnes concernées passées à bord pendant le vote. C'est sur elles que se calculent la participation et le quorum.
- **Annonces** : un son et une ligne à l'ouverture, un rappel dans la dernière minute à ceux qui n'ont pas voté, le résultat dans le chat à la clôture. L'ouverture et le résultat entrent au journal de bord.
- **Vote secret** : personne, staff compris, ne voit les bulletins dans le jeu, et ils sont effacés à la clôture ; seuls les totaux restent.
- **Clore ou supprimer** : l'auteur, ou le staff qui a le droit « conversations ». Le texte des votes passe par les mots surveillés.
- Le résultat n'agit pas tout seul sur le vaisseau : à l'équipage de l'appliquer. Les 60 derniers votes sont gardés.

### Modération et staff

F9 › Modération, ou `/moderation`. Ce que chacun voit dépend des droits de son grade ; un opérateur a tous les droits.

- **Signalements** : un message, un commentaire, une annonce ou une phrase du chat qui contient un mot surveillé part quand même, mais le staff est prévenu (texte cliquable et son) et le signalement reste dans la liste jusqu'à être traité.
- **Mots surveillés** : trois listes (insultes, hors RP, alertes), modifiables dans l'écran. Accents, majuscules, lettres répétées et chiffres à la place de lettres sont reconnus. Un même mot répété par la même personne ne sonne qu'une fois par minute.
- **Conversations** : lire toutes les conversations de la puce, privées et de groupe, supprimer un message ou toute la conversation, exporter les N derniers messages (1 à 1 000) en fichier texte dans `rebirth-exports/` sur votre ordinateur.
- **Staff et grades** : quatre grades au départ (Responsable, Administrateur, Modérateur, Assistant), modifiables, chacun avec sa couleur et ses droits : conversations, tickets, équipage, réinitialiser un joueur, mots surveillés, zones incassables, outils, gestion du staff. On inscrit un joueur en ligne d'un clic, ou par son pseudo. En commande : `/rebirth staff ajouter <joueur> <grade>`, `retirer`, `liste`.
- La fiche du manuel des joueurs dit clairement que le staff peut lire les messages.
- **Mindows** : trois applis de plus à prendre dans le BlocStore : Horloge et quarts, Annuaire (accès à la page Équipage requis), Calculette.
