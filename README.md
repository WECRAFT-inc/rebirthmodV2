# Rebirth — systèmes de survie du vaisseau

Mod **NeoForge 1.21.1** pour l'événement *Rebirth* : rendre le vaisseau vivant et réaliste, avec des systèmes à entretenir.

## Récupérer le .jar

Le `.jar` est compilé automatiquement par GitHub Actions à chaque push :

- **Onglet Actions** → dernier run « Build » → section *Artifacts* → `rebirth-jar` (zip contenant le .jar).
- **Version publiée** : pousser un tag `v0.1.0` (par ex.) crée une *Release* GitHub avec le .jar attaché.

## Manuel de bord (wiki en jeu)
Le **Manuel de bord** (donné au premier passage à bord ; livre + pépite de fer) ouvre un wiki : sommaire, recherche,
recette de chaque bloc et explications détaillées (seuils, débits, montages types, dépannage).
La touche **J** ouvre directement la page du bloc visé. Contenu : `assets/rebirth/wiki/fr_fr.json`.

## Systèmes actuels (v0.1)

### Monde spatial
- Avec le mod installé, **tout nouveau monde** (préréglage par défaut) est **vide** : pas de terrain, apparition à Y = 100.
  Le Nether et l'End restent normaux. Les mondes existants ne sont pas modifiés.
- Ciel de l'espace dans l'Overworld : étoiles, bande galactique, pas de nuages, pas de météo, lumière constante.
- **Apesanteur (0 g)** partout dans l'Overworld tant qu'aucun générateur de gravité n'agit (`zeroGravityDimensions`).
  L'air reste respirable hors compartiment, sauf si la dimension est ajoutée à `vacuumDimensions`.

### Saut hyperespace
```
/rebirth hyperspace <secondes> [direction]    (direction = cap du vaisseau, nord par défaut)
/rebirth hyperspace stop
```
Pour tous les joueurs : la vidéo du saut est projetée dans le ciel en tunnel autour du cap (étoiles → flash → tunnel),
le tunnel défile en boucle pendant tout le trajet, un encart en haut de l'écran affiche le compte à rebours
(à partir de 3 s), puis l'arrivée rejoue les 5 premières secondes de la vidéo à l'envers. Les joueurs qui se
connectent en cours de saut le rejoignent au bon moment.

### Compartiments scellés
- Une **Bouche de ventilation** posée dans une paroi, face avant vers la pièce, définit un compartiment.
- Le volume est détecté par *flood-fill* : l'air passe partout sauf à travers les formes de collision qui couvrent une face entière (blocs pleins, portes et trappes **fermées**, vitres connectées…).
- Plusieurs bouches dans la même pièce = un seul compartiment. Ouvrir une porte entre deux pièces les **fusionne** (les gaz se mélangent) ; la refermer les **sépare** (le gaz est réparti au prorata du volume).
- Ouverture vers l'extérieur (ou volume > `maxVolume`) = **brèche** : la pièce s'égalise avec l'extérieur (vide spatial ou air normal selon la dimension).
- Tags : `rebirth:airtight` (toujours étanche), `rebirth:leaky` (jamais étanche : grilles, feuillages…).

### Oxygène, pression, CO₂
- Modèle de gaz parfait : 1 bloc = 1 m³, 20 °C. Pressions partielles O₂ / N₂ / CO₂ en kPa.
- Chaque joueur consomme de l'O₂ et rejette du CO₂.
- Effets : hypoxie (lenteur, faiblesse, nausée, puis asphyxie), basse pression puis **décompression**, intoxication au CO₂. Créatif/spectateur exemptés.
- HUD en haut à gauche dès qu'on est dans un compartiment ou dans le vide.

### Décompression explosive et SAFELINE
- Une pièce pressurisée qui s'ouvre brutalement sur le vide (mur détruit, porte extérieure, hublot) se vide en
  quelques secondes (demi-vie 0,6 s) : alarme, jets de vapeur vers le trou, panache dehors, sifflement.
- Toutes les entités de la pièce sont aspirées vers le trou et éjectées, sans pouvoir résister — sauf celles
  attachées par un **câble SAFELINE** à une **poignée SAFELINE** (et les animaux en laisse).
- Poignée : se pose sur n'importe quelle face. Clic droit avec un câble : s'attacher (6 blocs) ; clic droit sur la
  poignée : se détacher. Le câble est visible par tous, conservé à la déconnexion, lâché si la poignée casse.
- Réglages : section `decompression` (seuil 20 kPa, vitesse, créatif aspiré ou non, longueur du câble).

### Gravité
- Gravité appliquée via l'attribut vanilla `gravity` (dégâts de chute proportionnels).
- **Générateur de gravité** : consigne réglable de 0 à `gravityMaxG` (6 g par défaut, 12 g max technique).
  Accroupi + clic droit main vide pour faire défiler les consignes, ou `/rebirth generator <pos> <g>`.
  Montée progressive (`gravityChangeGPerSecond`), consommation proportionnelle à la consigne. Plusieurs générateurs : la plus forte consigne l'emporte.
- **Effets sur le corps** (seuils configurables, section `gforce`) :
  | Gravité | Effet |
  |---|---|
  | > 1 g | faim accrue proportionnelle |
  | > 1,5 g | corps lourd : lenteur |
  | > 2,5 g | effort intense : lenteur II, minage ralenti, faiblesse |
  | > 4 g | voile gris : assombrissement, lenteur III, dégâts légers |
  | > 6 g | perte de connaissance : cécité, dégâts importants |
  Le saut est naturellement réduit (hauteur ∝ 1/g).

### Zones de gravité orientée (commandes)
```
/rebirth gravzone pos1 [x y z]            (sans argument : votre position)
/rebirth gravzone pos2 [x y z]
/rebirth gravzone create <nom> <up|down|north|south|east|west> [g]
/rebirth gravzone direction <nom> <dir>
/rebirth gravzone strength <nom> <g>
/rebirth gravzone remove <nom> | list | clear
```
- Dans une zone, la gravité **pivote vraiment** : le joueur bascule (animation de 0,5 s), sa caméra, sa hitbox et
  ses déplacements suivent le nouveau « bas ». On marche sur le mur ou au plafond comme sur un sol.
- S'applique aux joueurs, créatures, objets lâchés, projectiles, wagonnets. Prioritaire sur la gravité du compartiment ;
  en cas de chevauchement, la zone la plus récente l'emporte. Sauvegardé avec le monde.
- Les 6 directions des axes sont gérées (pas d'angles intermédiaires).

### Lissage d'un build importé (`/rebirth lisser`)
Nettoie un build voxelisé depuis un modèle 3D : pics, poussière de blocs, débris flottants, creux et trous d'un bloc.
```
/rebirth lisser pos1 | pos2 [x y z]       sans argument : le bloc visé (jusqu'à 160 blocs)
/rebirth lisser apercu [doux|normal|fort] [debris]   particules rouges = retiré, vertes = ajouté (45 s)
/rebirth lisser appliquer                 applique le dernier aperçu
/rebirth lisser annuler                   rétablit la dernière application
/rebirth lisser stop                      interrompt le travail en cours
```
| Force | Passes | Comble les cases d'air entourées de | Débris retirés |
|---|---|---|---|
| doux | 1 | 5 faces pleines (creux) | aucun |
| normal | 3 | 5 faces pleines | groupes isolés de 8 blocs ou moins |
| fort | 6 | 4 faces (bouche aussi les trous d'un bloc dans une coque fine) | 32 blocs ou moins |

- Un bloc plein qui ne touche qu'un autre bloc par une face (pic, poussière) est retiré ; d'une passe à l'autre,
  les pics de plusieurs blocs s'érodent depuis leur pointe. Un creux est comblé avec le bloc le plus présent autour.
- Jamais touchés : blocs à entité (portes, consoles, coffres…), blocs non pleins (escaliers, dalles, vitres…),
  liquides, et tout ce qui est hors de la sélection. Un débris qui touche le bord de la sélection est gardé.
- Jusqu'à 32 millions de blocs par sélection (le Meridian entier passe). Lecture et écriture sont étalées sur
  plusieurs ticks. Après application, lancez `/rebirth rescan` pour mettre à jour les compartiments.
- Attention en mode fort : une ouverture volontaire d'un seul bloc (trappe 1×1, couloir d'un bloc de large) sera
  bouchée. Vérifiez l'aperçu avant d'appliquer.

### Sections pivotées (blocs à l'endroit sur un mur)
Pour qu'une salle entière soit construite « sur un mur » avec **n'importe quels blocs** (coffres, escaliers, portes,
redstone, machines moddées…), ses blocs vivent à l'endroit dans une dimension cachée (`rebirth:sections`) et sont
**projetés pivotés** dans le vaisseau. Rien ne bouge : c'est statique, donc léger.
```
/rebirth gravzone pos1 | pos2                 (sélection du volume, comme pour les zones)
/rebirth section create <nom> <sol> [0-3]     sol = direction de la gravité (le mur qui sert de sol), 0-3 = quart de tour
/rebirth section goto <nom>                   construire la salle à l'endroit (gravité normale, tous les outils)
/rebirth section back                         revenir dans le vaisseau
/rebirth section list | remove <nom> [restore]
```
- À la création, les blocs déjà présents dans le volume sont transférés ; une zone de gravité est créée automatiquement.
- Dans le vaisseau : rendu pivoté, collisions (on marche dessus), visée et contour, clic droit (ouvrir, utiliser, poser
  un bloc contre), casse en survie/créatif. Les menus des coffres et machines restent ouverts (portée recalculée).
- Toute la logique des blocs est native (portes, lits, redstone, machines moddées) puisqu'ils sont réellement à l'endroit.
- Objets lâchés dans la section (blocs cassés, machines) → réapparaissent dans le vaisseau.
- Pas encore : rendus spéciaux (coffres animés, panneaux, bannières…), fluides, sons et particules des blocs projetés.

### Circuit des gaz (chimie réelle)
Toutes les réactions conservent les atomes et coûtent leur enthalpie réelle (convertie en FE via `joulesPerFE` × `chemistry.energyScale`). Seule exception : le séparateur ne convertit que 80 % du CO₂ qu'il traite, les 20 % restants disparaissent (régulation de pression, RP).

```
eau ─► Électrolyseur ─► O₂ dans la pièce        2 H₂O → 2 H₂ + O₂   (285,8 kJ/mol H₂O)
                    └─► H₂ (port latéral) ─► Compresseur / Catalyseur
équipage : O₂ ─► CO₂ ─► bouche ─► Filtreur ─► CO₂ ─► Séparateur      CO₂ → C + O₂ (393,5 kJ/mol)
                                                      ├─► O₂ (dessus) ─► canalisations d'oxygène
                                                      ├─► carbone (objet) ─► Catalyseur : C + 2 H₂ → CH₄
                                                      └─► carbone déposé ─► cartouche encrassée ─► Centrifugeuse ─► carbone + cartouche propre
CH₄ ─► Compresseur ─► cuve   |   CH₄ ─► bouche extérieure (rejet)
gaz ─► Condenseur ─► liquide ─► cuve cryogénique / Embouteilleur / Catalyseur à ergol (CH₄ + 2 O₂ → Ergol)
O₂ ─► Compresseur LIFEPACK ─► lifepack (respirer dans le vide)
```

**Machines** — face avant vers le joueur ; port **bleu à l'arrière = entrée**, port **orange dessus (ou côté) = sortie**. Clic droit : état, ports et pressions.

| Bloc | Rôle |
|---|---|
| Bouche de ventilation | Ancre d'une pièce ; sa face **arrière** se raccorde aux tuyaux (pièce percée / extérieur = vide spatial) |
| Tuyau de gaz | Passif : égalise les pressions et brasse les compositions entre volumes reliés (clic droit : état du réseau) |
| Tuyau directionnel | Flèche A → B ; clic droit : A → B, B → A, fermé. Sans FE = clapet anti-retour, avec FE = pompe |
| Dépressuriseur | À l'extérieur, relié à une bouche : alimenté en redstone, vide la pièce reliée dans l'espace |
| Cuve de gaz | 2 m³, toute pression ; accroupi + clic droit = vanne ; clic droit avec une bouteille = équilibrage |
| Électrolyseur | Eau + FE → O₂ dans la pièce (ou port du dessus) + H₂ par le port latéral (s'arrête si l'H₂ n'est pas évacué) |
| Filtreur à CO₂ | Aspire par sa bouche (port arrière) ou la pièce voisine, renvoie le CO₂ concentré par le dessus |
| Séparateur | CO₂ → C + O₂ ; nécessite une **cartouche filtrante** qui s'encrasse puis devient « cartouche encrassée » |
| Centrifugeuse à particules | Cartouche encrassée → cartouche propre + 48 carbones, poussés vers le catalyseur collé |
| Catalyseur à méthane | Carbone (objet) + H₂ → CH₄ (reçoit le carbone du séparateur/de la centrifugeuse collés) |
| Compresseur | N'importe quel gaz jusqu'à 20 MPa (travail isotherme n·R·T·ln(p₂/p₁)) |
| Condenseur | Liquéfie l'espèce choisie (O₂, N₂, CH₄, H₂ ; accroupi + clic droit) et pousse le liquide vers les blocs voisins |
| Embouteilleur | Remplit une bouteille de gaz (compression) ou une bouteille cryogénique (liquide) |
| Cuve cryogénique | Stockage de liquides (compatible tuyaux à fluides de tous les mods) |
| Catalyseur à ergol | O₂ liquide + CH₄ liquide (2:1 en moles) → carburant Ergol |
| Compresseur LIFEPACK | Ne prélève que l'O₂, le comprime (gaz) dans un lifepack |
| Générateur de gravité | FE (croît avec le volume) → gravité artificielle |

**Lifepack** : dans l'inventaire, il fournit l'O₂ dès que l'air est irrespirable (vide, hypoxie, CO₂ toxique). 12 mol ≈ 13 min.

L'énergie, l'eau, les liquides et les objets passent par les **capabilities NeoForge** : câbles et tuyaux de Create, Mekanism, Thermal, IE, etc. fonctionnent sans dépendance. Affichage en W/kW/MW et J/kJ/MJ (`joulesPerFE`, 2,5 par défaut).

### Planètes et navigation
- Les planètes sont des portails vers des dimensions plates (à construire soi-même) : une navette Sable qui y entre est transportée avec ses passagers. Remonter tout en haut de la dimension ramène dans l'espace.
- Le vaisseau ne bouge jamais : pendant un saut, les planètes du système de départ disparaissent et celles d'arrivée apparaissent. Départ : le système solaire, très loin de tout ; les autres systèmes entourent Rex Magna 1.
- Carburant : somme des **cuves à antimatière pressurisées**, ou valeur fixée par un admin. La portée et la durée du saut dépendent de la distance.
- Planètes à **Rethium** : 15 s pour ressortir de l'atmosphère, sinon la navette explose.
- **Liaison com** : balise sans alimentation qui suit une navette sur la carte stellaire du Meridian.
- Meridian : cartes stellaire et interstellaire, saut depuis le site, édition du catalogue (systèmes, planètes, infos visibles ou non, champs de météorites).

### Écrans et ordinateurs
- Trois écrans (bloc, plat, transparent) qui fusionnent en grands écrans. Chacun a un identifiant et se règle depuis la page « Écrans » du Meridian (seul ou par groupe, remise par défaut).
- **Relais écran** + **configurateur d'écrans** : relient des écrans à un **ordinateur de bord**, qui choisit recopie, par défaut ou écran précis (page ou texte).
- Navigateur intégré : mod **MCEF** (facultatif, côté client). **Refurbished Furniture** (facultatif) : l'ordinateur de bord devient aussi un ordinateur de MrCrayfish (accroupi + clic) et le programme « Meridian » s'installe dans les ordinateurs Refurbished.

### Diffusion et portes
- **Haut-parleurs** et **micros** : alertes niveaux 1 à 5 en boucle, signaux (quart, début/fin de communication, grosse porte), groupes et activation depuis la page « Diffusion » du Meridian. Micro et messages enregistrés par l'admin : Simple Voice Chat (facultatif), avec filtre intercom.
- **Portes pressurisées** : 17 tailles (trappe 1×1 → 12×7), panneaux coulissants, étanches fermées, badge Meridian, verrou, scellé, redstone.
- **Gravité** : dans une zone de gravité, les blocs (blocs spéciaux compris) sont affichés tournés vers le nouveau sol, et leurs collisions et contours tournent avec eux. Les blocs eux-mêmes ne changent pas.

### Systèmes, étoiles et espace profond
- Chaque système a son ou ses **soleils** ; le vaisseau est quelque part sur l'orbite, pas au centre. Alertes de proximité à 4 et 2,5 rayons, mort par le feu et explosion en 5 s sous 1,6 rayon.
- Planètes agrandies et éloignées les unes des autres ; le système solaire est hors de portée sans saut forcé.
- **Espace profond** (`rebirth:deep_space`) : qui quitte une planète d'un système que le vaisseau a quitté y ressort, avec les planètes et le soleil de ce système. Au retour du vaisseau dans ce système, joueurs et navettes sont ramenés dans l'espace du vaisseau à la même position.
- Vide spatial imposé dans l'espace (`/rebirth vide on|off|defaut`), décompression désactivable (`/rebirth decompression on|off`), sons de saut hyperespace (charge, voyage, sortie).

### Fabrication réglementée
- Page « Fabrication » du Meridian (poste admin) : par objet, recette libre, réservée à des métiers / personnes, ou interdite, plus des recettes de remplacement 3×3 pour tous ou pour certains. Appliqué à l'établi et à l'inventaire, gardé sur disque.

## Commandes (op niveau 2)
- `/rebirth info` — état du compartiment où vous êtes
- `/rebirth list` — tous les compartiments de la dimension
- `/rebirth rescan` — force un re-scan
- `/rebirth atmo fill | vacuum | set <O2> <N2> <CO2>` — règle l'atmosphère (kPa)
- `/meridian coque zone <pos1> <pos2>` puis `/meridian coque scan` — scanne la forme réelle du vaisseau (anneaux compris) pour le plan du Meridian ; `/meridian coque statut` pour suivre

## Configuration
`config/rebirth-common.toml` : volume max, dimensions spatiales (`vacuumDimensions`), atmosphère initiale, seuils physiologiques, consommations des machines, conversion d'énergie.

## Structure du code
```
fr.wecraft.rebirth
├── atmosphere/   Gas (physique), Compartment, CompartmentManager (scan, fusion, brèches),
│                 Airtightness (étanchéité), Environment, LifeSupport (effets joueur)
├── block/ blockentity/   Bouche + machines (base PoweredMachineBlockEntity)
├── energy/       Stockage FE, conversion W/J
├── network/      Synchro HUD
├── client/       HUD
├── command/      /rebirth
└── registry/     Blocs, items, BE, capabilities, onglet créatif
```

## Crédits
Le moteur de gravité orientée (`fr.wecraft.rebirth.gravitycore`) est un portage NeoForge de
[Gravity Changer](https://github.com/NightEpiphany/gravity-changer-1.21.1) (Gaider10, Fusion Flux, qouteall,
CyborgCabbage, NightEpiphany), sous licence MIT — voir `LICENSE-GravityChanger.txt`.

## Tests automatiques
À chaque push, la CI lance un vrai serveur et un vrai client (écran virtuel) avec `-Prebirth.selftest=true` :
tous les mixins sont appliqués, une entité doit basculer dans une zone de gravité, et le circuit des gaz est vérifié (égalisation entre cuves avec conservation exacte, dépressuriseur, bilans du séparateur et du catalyseur). Logs dans l'artefact `selftest-logs`.

## À venir
Déchets biologiques et cuves à biomasse (NH₃ → N₂ + H₂), température (chauffages, radiateurs, coolers, gel), portes pressurisées (1×1 à 12×7), avaries, compat cinétique Create.
