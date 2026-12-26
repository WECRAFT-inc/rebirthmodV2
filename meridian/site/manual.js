/* Manuel de bord du Meridian III : explications des systèmes, par rôle.
   Mise en forme : « # » titre, « - » puce, « 1. » étape, « ! » danger, « > » note, « [[schema:id]] » schéma. */
const MANUAL_ROLES = [
  ["equipage", "Tout l’équipage"], ["colon", "Colon"], ["ingenieur", "Ingénieur · technicien"], ["medecin", "Médecin"],
  ["pilote", "Pilote · navigation"], ["explorateur", "Explorateur"], ["militaire", "Militaire · sécurité"], ["commandement", "Commandement"]
];
/* Rôle par défaut selon le métier ou le rôle inscrit au registre. */
function manualRoleOf(p) {
  const s = ((p && (p.job + " " + p.role + " " + p.group)) || "").toLowerCase();
  if (/ing[ée]n|tech|m[ée]can|maintenance/.test(s)) return "ingenieur";
  if (/m[ée]dec|infirm|soin|chirurg|sant/.test(s)) return "medecin";
  if (/pilot|navig|timon/.test(s)) return "pilote";
  if (/explor|[ée]claireur|g[ée]olog/.test(s)) return "explorateur";
  if (/milit|s[ée]curit|soldat|garde|arm[ée]/.test(s)) return "militaire";
  if (/colon|civil|agricult|cuisin/.test(s)) return "colon";
  if (p && p.level >= 5) return "commandement";
  return "equipage";
}
const MANUAL = {
equipage: [
["Uniformes et grades", `Votre tenue vient de l’ordinateur de bord : le commandement vous donne un grade (page Équipage), et ce grade porte un modèle d’uniforme et des insignes.
- L’uniforme se dessine par-dessus votre peau et remplace l’apparence de toute armure : on ne voit pas ce que vous portez dessous.
- Un seul détail le trahit : la ceinture. Elle prend la couleur, le motif et la boucle du matériau de l’armure portée :
- Cuir : brune, piqûres claires, boucle laiton.
- Mailles : grise, maillée.
- Fer : plaques claires rivetées.
- Or : dorée à reflets, boucle dorée.
- Diamant : cyan sombre, gemmes serties.
- Netherite : métal sombre, liseré de braise.
- Carapace : verte à écailles.
- Ceinture d’origine (couleur de l’uniforme) : aucune armure.
- Les insignes sont sur les épaules : barrettes, chevrons ou étoiles, en nombre et en couleur selon le grade.
- Épaule gauche : l’écusson de la mission. Épaule droite : l’écusson de votre service (commandement, ingénierie, médical, pilotage, exploration, sécurité, colons, sciences).
- Officiers : galons dorés aux manches, pattes d’épaule, casquette. Hommes du rang : chevrons sur la manche.
- Tenues de métier en relief : sac d’explorateur, sacoche d’outils, étui des militaires.
- Pattes de col à la couleur du grade (barrettes, étoiles ou chevrons). Votre nom en grand au dos pour les combinaisons de travail, l’armée, la sécurité, les pilotes, la logistique, les communications et la recherche.
- Écusson d’unité : fabriquez-le (laine blanche + ficelle), clic droit pour le dessiner (forme, couleurs, motif, sigle), accroupi + clic droit pour le coudre sous l’écusson de mission ou le retirer.
- Commande /uniforme : passer en tenue civile, ou remettre l’uniforme.
> Reconnaître un grade d’un coup d’œil évite bien des malentendus dans un couloir enfumé.`],
["Interface de puce", `Votre puce s’affiche par-dessus le jeu.
- P : afficher ou masquer la surimpression (horloge, quart, mobilisations, appels, GPS, canaux).
- O : écran de commande de la puce : appels, contacts, GPS, canaux, mobilisation.
- Horloge : l’heure de bord, la phase de la session et le temps restant de votre quart (jour, nuit, ou « jour seul » selon le poste), découpé en cycles de 30 min.
- Appels : appelez un contact (les personnes qui se sont présentées à vous) ou un service (passerelle, sécurité, infirmerie…). Un service passe par le standard, qui vous transfère. Avec le chat vocal, la voix passe filtrée façon téléphone ; sinon, échangez par messages.
- GPS : choisissez une pièce ou un contact. L’itinéraire suit les couloirs, escaliers et échelles, et ne passe que par les portes que votre puce ouvre. Une bande lumineuse au sol, visible de vous seul quand la surimpression est active, montre le chemin.
- Canaux : le canal général (seule la passerelle publie) et, pour l’équipage, le canal de l’équipage.
- Mobilisation : sonnerie et message rouge. Répondez « J’arrive » ; le GPS peut vous mener au point de rendez-vous.
> Les colons ne sont mobilisés que s’ils se déclarent volontaires (onglet Mobilisation).`],
["Rations et cuisine", `Toute la nourriture du bord est servie en rations lyophilisées : le sachet montre l’aliment d’origine.
- Ration chaude (aliment cuit) : nourrit davantage et réchauffe le corps pendant 5 min (on supporte mieux le froid, moins la chaleur).
- Ration froide (aliment cru) : nourrit moins et rafraîchit pendant 5 min.
- Les plats se préparent sur n’importe quelle table de craft alimentée, avec les recettes habituelles.`],
["Éclairage de bord", `Les panneaux d’éclairage suivent la session : lumière chaude au briefing, blanche le jour, ambrée à la relève, bleue et tamisée la nuit.
- Alarme d’une pièce : ses éclairages passent au rouge.
- Alerte générale : tout le vaisseau change de couleur (jaune aux niveaux 1 et 2, orange au niveau 3, rouge aux niveaux 4 et 5).`],
["Votre puce d’identité", `Votre puce est votre identité pour le vaisseau. Les portes, les consoles et l’ordinateur de bord ne connaissent que la puce que vous portez.
- Elle est remise par le bureau du personnel (RH) à votre arrivée, puis portée par clic droit.
- Touche N : votre puce, vos présentations, vos gestes et la demande d’aide.
- Sans puce : portes fermées, consoles refusées.
! Une puce perdue ou volée donne vos accès à quelqu’un d’autre. Signalez-la : le RH peut la réémettre, l’ancienne devient alors inutilisable.`],
["Se présenter", `Personne ne connaît votre nom tant que vous ne vous êtes pas présenté. Au-dessus de votre tête, les autres voient « Inconnu ».
- N › Se présenter : la personne visée apprend le nom de votre puce. Elle accepte avec la touche Y.
- Se présenter à tous : toutes les personnes proches.
- Pseudonyme : vous pouvez vous présenter sous un autre nom. Vous pourrez révéler votre vraie identité plus tard.
> Les commandes /identite presenter, /identite pseudo et /identite reveler font la même chose.`],
["Les alertes du vaisseau", `Les haut-parleurs diffusent cinq niveaux d’alerte générale. Le son tourne jusqu’à la levée de l’alerte.
- Niveau 1 : rassemblement.
- Niveau 2 : dépressurisation ou manœuvre technique.
- Niveau 3 : pressurisation non garantie, verrouillage des portes imminent.
- Niveau 4 : incendie ou brèche, évacuez.
- Niveau 5 : évacuation vers une zone sécurisée.
> Une alarme de pièce ou de section ne sonne que sur les haut-parleurs de cette zone : c’est là que se trouve le danger.`],
["Respirer à bord", `L’air d’une pièce est mesuré en pressions : 101 kPa au total, dont 21 kPa d’oxygène. Le petit affichage en haut à gauche vous les donne en permanence.
- Moins de 16 kPa d’O₂ : vous ralentissez. Moins de 10 kPa : vous vous blessez. Moins de 6 kPa : asphyxie.
- Moins de 50 kPa au total : basse pression. Moins de 20 kPa : décompression.
- Plus de 2 kPa de CO₂ : faiblesse. Plus de 5 kPa : intoxication.
- Le lifepack (n’importe où dans l’inventaire) prend le relais dès que l’air devient irrespirable : environ 13 minutes (dans le vide, seule la combinaison EVA protège le corps).
! Gardez toujours un lifepack chargé sur vous.`],
["Décompression et brèche", `Quand une pièce s’ouvre sur le vide, tout l’air s’en échappe en quelques secondes et emporte ce qui n’est pas attaché.
1. Accrochez-vous : câble SAFELINE sur une poignée (6 blocs de longueur).
2. Votre lifepack prend le relais.
3. Sortez par une porte étanche et refermez-la derrière vous.
> Une pièce percée ferme ses clapets d’air : le reste du vaisseau ne se vide pas avec elle.`],
["En cas d’incendie", `Le feu brûle l’oxygène de la pièce et rejette du CO₂ ; il s’étend sur n’importe quel sol, même sans bois.
1. Donnez l’alerte (le détecteur incendie le fait s’il y en a un).
2. Si le foyer est petit : extincteur, clic droit maintenu vers les flammes.
3. Sinon, évacuez et fermez les portes : l’équipe de sécurité noiera la pièce à l’azote ou la videra de son air.
! Un feu qui dure perce la coque : la pièce se dépressurise ensuite.`],
["Demander de l’aide", `- N › Demander de l’aide : une question, un souci de rôle, un bug ou une urgence. Vous pouvez rester anonyme.
- La page Discussion de la console : écrire à l’ordinateur de bord, qui vous répond.
> Les demandes d’aide arrivent au staff, pas aux autres joueurs.`],
["Gestes et tenue", `- G : salut militaire. H : garde-à-vous (on le rompt en bougeant). U : marche au pas.
- Les mêmes gestes sont dans le menu N.
- /repos arrête le garde-à-vous ou la marche.`],
],
colon: [
["La vie à bord", `Le Meridian III emmène une colonie : chacun y a un métier, un niveau d’accès et des règles.
- Votre niveau (0 à 7) décide des portes et des actions de console autorisées. Les colons sont au niveau 1.
- Les portes s’ouvrent par clic droit avec votre puce : refusé = pas le droit, ou porte verrouillée.
- Certaines fabrications sont réservées à des métiers : si une recette ne donne rien, elle ne vous est pas autorisée.`],
["Où aller en cas d’alerte", `- Niveau 1 : rejoignez le point de rassemblement de votre section.
- Niveaux 2 à 4 : éloignez-vous de la zone en alarme, fermez les portes derrière vous.
- Niveau 5 : zone sécurisée la plus proche, lifepack à la ceinture.
> Suivez les ordres de l’équipage : ils voient le vaisseau entier sur la console.`],
["Les consoles", `Les terminaux ouvrent la console de bord avec vos droits. Un terminal n’affiche que les pages prévues pour son poste.
- À gauche, les pages sont rangées par poste : « Mon poste » en premier (selon votre métier ou le poste de travail utilisé), puis « Pour tous », puis les autres postes, repliés.
- La case Rechercher (touche /) trouve une page, une action (« couper le courant »), une pièce, une personne ou un article du manuel. Entrée ouvre le premier résultat.
- La recherche ne montre que ce que votre puce peut voir et faire.
- Plan du vaisseau : où vous êtes, l’état des pièces. Discussion : écrire à A.T.L.A.S.`],
],
ingenieur: [
["Réseau électrique et compteurs", `La salle des machines produit, tout le reste consomme : lumières, portes, établis, écrans, machines.
- Un compteur de pont par pont. Une pièce peut avoir son compteur de pièce ; sinon ses appareils sont rattachés au compteur du pont. Aucun branchement à faire.
- Chaque appareil a un bouton ⏻ en haut de son interface (ou [Éteindre] dans le chat).
- Demande > production + batteries : les plombs de pont sautent (délestage). Ne reste que la survie : air, lumières en rouge, portes, ordinateurs et postes, tables de craft, chaîne du carburant, gravité.
1. Éteignez des appareils non vitaux.
2. Réarmez les plombs de pont (accroupi + clic droit sur le compteur de pont, ou page Énergie). Refusé tant que la production ne suffit pas.
! Rarement, un plomb saute sans surcharge, ou un compteur prend feu : éteindre, puis réparer à la trousse (pièces de rechange).
> Page Énergie : schéma du réseau, compteurs, appareils à éteindre à distance. Page Réseaux : couper le courant ou l’air d’une pièce.`],
["Trousse à outils", `La trousse diagnostique et répare ; elle ne sert plus à brancher.
- Clic sur un compteur : son état. Accroupi + clic : réparer et réarmer.
- Machine en panne, fissure, panneau extérieur, bloc noirci par le feu, trou de coque : accroupi + clic, avec des pièces de rechange.
- Sas : panneau, porte intérieure, porte extérieure, puis les bouches de la chambre.`],
["Machines centrales", `Quelques grosses machines font tourner le vaisseau. Au départ, la salle des machines est réglée pour que tout fonctionne.
- Réacteur à fusion : 2,5 MW au deutérium (H₂ des réserves), réglable de 0 à 120 % ; piles à combustible (250 kW) et batteries en secours.
- Électrolyseur industriel : 1 mol/s d’eau des citernes → O₂ + H₂ dans les réserves centrales, de quoi faire respirer ~35 personnes (≈ 290 kW).
- Recycleur atmosphérique : capte le CO₂ des pièces ventilées (cartouche filtrante à changer) ; avec l’H₂, Sabatier → méthane (réserves) et eau (citernes).
- Climatisation centrale : tient la consigne de température des pièces ventilées.
- Générateur de gravité central : toute la coque, 50 kW + 250 kW par g. Il n’agit qu’à l’intérieur.
- Réservoir d’eau : 256 000 mB. La réserve d’eau compte tous les réservoirs.
- Moteur de saut : se charge sur le réseau ; matière noire produite à partir d’exotite (WASP-12 b et Teegarden c en regorgent).`],
["Le circuit de l’air", `L’air n’est pas fabriqué à partir de rien : chaque atome passe par une machine, et chaque transformation coûte de l’énergie.
[[schema:chaine-gaz]]
- Tout passe par les réserves centrales (O₂, N₂, H₂, CO₂, CH₄, NH₃) et l’eau des citernes : aucun tuyau à poser.
- Électrolyseur industriel : l’eau devient O₂ et H₂, versés dans les réserves.
- Recycleur : capte le CO₂ rendu par les bouches. Sa cartouche s’encrasse : clic droit avec une cartouche propre pour la changer ; la centrifugeuse régénère les encrassées.
- Chaîne de l’azote : compacteur → cuve à biomasse → craqueur à ammoniac → N₂ et H₂ dans les réserves.
> Suivre les réserves : panneau « Survie et électricité » (page Énergie), tableau des systèmes en jeu, ou /rebirth survie.`],
["Aération : les bouches", `Chaque pièce échange son air avec les réserves centrales par ses bouches d’aération, tant qu’elles ont du courant.
[[schema:distribution]]
- Quatre modes : NORMAL (renouvelle l’air : O₂ jusqu’à 21,2 kPa, puis N₂ jusqu’à 101,3 kPa), PAUSE, REMPLIR VITE, VIDER (l’air repart en réserve).
- Changer le mode : accroupi + clic sur la bouche, fiche de la pièce, ou page Air (une pièce ou tout un pont).
- Pièce percée ou qui se vide vite : ses bouches se verrouillent seules (volets rouges) et se rouvrent 10 s après le colmatage.
- « Couper l’air » d’une pièce : mode PAUSE, ou fermer ses grilles (page Réseaux).
- Température d’une pièce en particulier : chauffage ou refroidisseur de pièce (électriques).`],
["Tuyaux, citernes et salles", `> Plus nécessaires à l’air du vaisseau : ils ne servent qu’à relier des cuves posées à la main.
- Tuyau : passif. Les pressions s’égalisent (400 mol/s au plus), les compositions se mélangent.
- Tuyau directionnel : clapet anti-retour sans énergie, pompe jusqu’à 40 mol/s avec du FE.
- Ports des machines : entrée à l’arrière (bleu), sortie au-dessus (orange), sortie secondaire sur le côté. Chaque port contient 1 m³ et s’arrête à 1 000 kPa.
- Citerne de gaz (3 × 5 × 3) : son écran donne la pression, la quantité et les gaz ; vanne : accroupi + clic droit.
- Citerne cryogénique (3 × 3 × 5) : un liquide très froid, à la bouteille ou par tuyaux.
- Salles préfabriquées : vingt-neuf modules, du réacteur au mess ; sept d’entre eux se clipsent pour former une base sur une planète.
- Compresseur : jusqu’à 20 MPa, au prix du travail de compression réel.
> Clic droit sur un tuyau : tous les volumes reliés, avec leur pression et leur composition.`],
["Pressuriser ou vider une pièce", `« Pressuriser » ne crée pas d’air : les bouches de la pièce passent en REMPLIR VITE et puisent dans les réserves centrales. « Vider » les passe en VIDER (l’air repart en réserve) ; une pièce sans bouche est vidée d’un coup. « Arrêter » les remet en NORMAL.
- Si la réserve d’azote est vide, la pièce ne remonte qu’en O₂ et la pression totale reste basse.
> Seul le poste admin remplit une pièce instantanément.`],
["Énergie", `- Tout se compte en watts. Une lumière : 12 W ; une porte qui bouge : 1,5 kW ; l’électrolyseur : ≈ 290 kW ; la gravité à 1 g : 300 kW.
- L’énergie suit la chimie réelle : décomposer l’eau ou le CO₂ coûte cher. Prévoyez la production avant d’ajouter des machines.
- Une machine sans courant s’arrête simplement : clic droit pour voir son état et la cause.`],
["Gravité", `- Un seul générateur de gravité central, dans sa salle des machines. Il agit sur tout ce qui est à l’intérieur de la coque ; dehors, en EVA : 0 g.
- Consigne de 0 à 2 g : boutons dans son état (clic droit) ou /gravite. Il fait partie de la survie.
- Au-delà de 1 g : faim accrue ; 1,5 g : lenteur ; 2,5 g : faiblesse ; 4 g : voile gris ; 6 g : perte de connaissance.`],
["Portes pressurisées", `- Fermée : étanche, elle sépare deux compartiments. Ouverte : les deux pièces partagent leur air.
- Redstone sur une de ses cases : ouvre ou ferme.
- Verrouillée : plus d’ouverture à la main. Scellée : fermée, même la redstone ne l’ouvre plus.
- Elle ne se referme pas sur quelqu’un, sauf scellé d’urgence.`],
["Sécurité incendie", `[[schema:incendie]]
- Détecteur incendie : au plafond, rayon de 10 blocs. Il bipe, donne un signal redstone et prévient l’ordinateur de bord, qui déclenche l’alarme de la section.
- Diffuseur anti-incendie : au plafond, il puise l’azote dans les réserves centrales. Il s’ouvre sur redstone ou sur ordre de la console (60 s).
- Le feu meurt sous 10 kPa d’O₂ ou 15 % d’O₂ dans l’air.
! Le détecteur ne déclenche pas l’extinction : il prévient. Câblez-le vous-même au diffuseur si vous voulez une extinction automatique.`],
["Réparer une brèche", `1. Pièce isolée : fermez et faites sceller les portes voisines.
2. Équipe en lifepack, attachée par SAFELINE.
3. Rebouchez le trou : la pièce redevient étanche… mais vide.
4. Repressurisez : bouches en REMPLIR VITE, ou ordre « Pressuriser » de la console.
> Un bloc de coque remplacé repart à froid : il ne garde pas la fatigue due au feu.`],
["Dépannage rapide", `- Appareil muet : pont délesté, plomb ouvert, courant coupé depuis la console, ou appareil éteint (bandeau ⏻).
- Machine à l’arrêt : sortie pleine (1 000 kPa) ou entrée vide ; machine en panne (trousse + pièces).
- Électrolyseur : plus d’eau, ou hydrogène non évacué.
- Recycleur : cartouche absente ou encrassée.
- Pièce sans air neuf : grilles fermées depuis la console, ou verrouillées après une brèche.
- Blocs noircis : la suie d’un incendie reste jusqu’à réparation (trousse, accroupi, 1 lot de pièces pour 3 × 3 blocs).`],
],
medecin: [
["Santé localisée", `Les blessures touchent une partie du corps.
- Bandage : saignement. Attelle : fracture (6 min). Trousse : +5 sur une partie. Morphine : douleur masquée 3 min. Poche de sang : +1,5 L.
- Touche K : fiche médicale. Objet de soin en main sur un patient : sa fiche s’ouvre, cliquez la partie à soigner.
! Sous 2 L de sang le patient perd la vue ; sous 1,2 L il meurt.`],
["Maladies et laboratoire", `Diagnostic en quatre temps.
1. Seringue : prélèvement sur le patient.
2. Microscope : forme du pathogène.
3. Analyseur sanguin : rapport, diagnostic transmis à la console.
4. Synthétiseur pharmaceutique : 3 doses de traitement (une fiole vide).
> Approchez les malades contagieux en combinaison de protection sanitaire. Page Médical : fiches de tout l’équipage.`],
["Lire les signes vitaux", `La console (page Équipage) donne pour chaque personne : santé, faim, réserve du lifepack, pièce occupée.
- « Signal vital perdu » apparaît dans les alertes et le journal à chaque décès.
- La pièce occupée permet de remonter à la cause : air, feu, décompression.`],
["Hypoxie", `Manque d’oxygène, mesuré en pression partielle d’O₂.
- Sous 16 kPa : lenteur, gestes ralentis.
- Sous 10 kPa : faiblesse, nausée, blessures.
- Sous 6 kPa : asphyxie.
> Traitement : air respirable ou lifepack. Une pièce noyée à l’azote reste dangereuse même quand le feu est éteint.`],
["Décompression", `- Sous 50 kPa : basse pression, lenteur.
- Sous 20 kPa : décompression, blessures importantes.
- Une décompression explosive projette les victimes vers la brèche : cherchez-les près du trou ou dehors.
! Le lifepack ne protège que la respiration : dans le vide, le corps subit la décompression et ne tient que quelques secondes. Pour sortir, il faut la combinaison EVA complète.`],
["Combinaison EVA", `Les quatre pièces (casque, torse, jambes, bottes) forment une enveloppe étanche : dans le vide, plus de décompression, et vous respirez la réserve du torse (≈ 53 min), puis vos lifepacks.
- Le torse se recharge dans un compresseur LIFEPACK, comme un lifepack.
- Sous 20 % de réserve, la combinaison vous prévient toutes les dix secondes : regagnez un sas.
- Une pièce manquante = plus d’étanchéité : le lifepack seul ne vous laisse que quelques secondes dans le vide.
- Avec un uniforme attribué, la combinaison prend les couleurs de votre métier ; le grade se lit aux bandes du casque, du sac dorsal et des cuisses, et les écussons restent sur les bras.
> Recettes : laine blanche et fer ; le torse demande un lifepack, le casque un bloc de verre.`],
["Intoxication au CO₂", `- Au-dessus de 2 kPa : faiblesse. Au-dessus de 5 kPa : intoxication et blessures.
- Causes : filtreur à l’arrêt, pièce surpeuplée, incendie, extincteur vidé dans un petit local.
> Traitement : quitter la pièce, faire relancer le filtreur.`],
["Brûlures", `- Marcher dans un foyer enflamme et blesse.
- L’extincteur éteint aussi une personne en feu : visez-la.`],
["Gravité et organisme", `- Au-dessus de 1 g : faim accrue. 1,5 g : lenteur. 2,5 g : faiblesse. 4 g : voile gris et blessures légères. 6 g : perte de connaissance.
- Sur les planètes, la gravité change (Kepler-442b : 1,5 g ; Néo-Titan : 0,14 g).`],
],
pilote: [
["Sauter d’un système à l’autre", `Le vaisseau saute par l’hyperespace. Les planètes du départ disparaissent, celles de l’arrivée apparaissent à la sortie.
- Un saut suit un couloir sans Rethium, 32 années-lumière au plus. Les systèmes au bout d’un couloir sont en surbrillance sur la carte interstellaire.
- Carburant : 0,12 g de matière noire par année-lumière, prélevés dans toutes les cuves.
- Durée : 5 min + 40 s par année-lumière, soit 11 à 26 minutes par étape.
> Un saut en cours à la fin d’une session reprend à la session suivante.`],
["Le départ et la route", `Le plan de vol tenait en un saut, du Soleil à Alpha du Centaure.
- Si la charge en Rethium du système solaire s’emballe, une jauge la montre à tout l’équipage. À cent, le passage se ferme : le vaisseau part, avec ou sans ordre, sans vérifications.
- Un saut parti dans ces conditions n’arrive pas où il devait. Relevez votre position avant toute chose.
- Loin du plan de vol, vingt-quatre systèmes restent atteignables, deux ou trois couloirs partant de chacun. La voie du milieu donne du carburant, les bords de l’eau, des vivres et des métaux.
> Le prix à payer pour vivre sur un monde ne se lit pas de loin : posez-y un analyseur de terrain.`],
["Matière noire", `- Chaque Cuve de matière noire pressurisée (3 × 5 × 3, avec son écran) contient 10 g ; la somme des cuves donne le carburant du vaisseau.
- Une capsule ajoute 2 g. Le condenseur en produit à partir d’exotite, rapportée de certains mondes.
> Avant un saut, vérifiez qu’il en restera assez pour le suivant.`],
["Étoiles", `Le vaisseau n’est jamais au centre d’un système : il arrive quelque part sur son orbite.
- À 4 rayons de l’étoile : alerte de proximité.
- À 2,5 rayons : alerte rouge.
- À 1,6 rayon : on brûle, et au bout de 5 secondes on explose, navette comprise.`],
["Carte stellaire", `- Planètes, champs de météorites, navettes équipées d’une liaison com, position du vaisseau.
- Molette pour zoomer, glisser pour déplacer, bouton VAISSEAU pour recentrer.`],
],
explorateur: [
["Descendre sur une planète", `- Entrez dans l’atmosphère (les couches translucides) : vous passez sur la planète.
- Une navette passe entière avec ses passagers.
- Chaque planète a sa gravité et son air : respirable sur Proxima b ou à l’équateur de Gliese 581 c, mortel ailleurs sans lifepack.
- À pied, vous vous posez face à ce que le lieu a de plus grand. Les falaises se passent par les sentes, bandes de sol lisse.
- Pour repartir : montez tout en haut, vous ressortez dans l’espace au-dessus de la planète.`],
["Rethium", `Beaucoup de planètes non habitables ont une atmosphère chargée de Rethium, un gaz qui ronge les coques.
! 15 secondes après l’arrivée, la navette explose avec ses passagers. Ressortez avant.`],
["Si le vaisseau part sans vous", `- Vous ressortez dans l’espace profond : les planètes et l’étoile du système, sans le vaisseau.
- De là, on peut redescendre sur n’importe quelle planète du système.
- Au retour du vaisseau, tout ce qui attend dans l’espace profond est ramené près de lui.
! L’espace profond est le vide : combinaison EVA complète ou navette pressurisée obligatoires.`],
["Sortie dans le vide (EVA)", `1. Entrez dans le sas, fermez la porte intérieure.
2. Attachez-vous à une poignée SAFELINE, lifepack chargé.
3. Videz le sas (panneau de sas, ou bouches en VIDER), puis ouvrez la porte extérieure.
4. Au retour : porte extérieure fermée, sas repressurisé, puis porte intérieure.`],
["Liaison com", `Posée sur une navette, la balise affiche sa position en direct sur la carte stellaire, même sur une planète. Nommez-la sur une enclume avant de la poser.`],
],
militaire: [
["Armurerie et portiques", `Cinq armes réglementaires, chacune avec son calibre :
- Pistolet P-9 « Alterra » (9 mm) : arme de service, 15 coups.
- Pistolet-mitrailleur « Vigile » (.45 ACP) : automatique, 30 coups.
- Fusil d’assaut AR-7 « Meridian » (5,56 mm) : automatique, 30 coups, viseur holographique.
- Fusil à pompe « Breacher 12 » (calibre 12) : chevrotine (8 plombs) ou balle.
- Fusil de précision LR-338 « Horizon » (.338) : 5 coups, lunette ×4.
- Clic droit : tirer (maintenu pour les automatiques). Accroupi : viser. R : recharger. Accroupi + R : changer de munition.
! À bord, préférez les munitions frangibles (9 mm, .45) : elles se brisent à l’impact et ne percent ni les vitres ni la coque. Les balles ordinaires et perforantes brisent le verre.
- Portique de sécurité : deux blocs de haut, on le traverse. Arme, munition, pièce d’arme, arme blanche ou boîtier d’intrusion sur soi : il sonne, passe au rouge, envoie un signal de redstone et l’ordinateur de bord journalise le passage.
> Fabrication : canon, mécanisme, carcasse, crosse, lunette ; les munitions demandent cuivre et poudre. L’ordinateur de bord peut réserver ces recettes à certains métiers (page Fabrication).`],
["Contrôle des accès", `Les portes appliquent les règles de la console.
- Niveau minimum, niveaux précis, personnes nommées, rôle, métier, groupe, équipe ou étiquette (#armurerie…).
- Groupes d’autorisation : une règle commune à plusieurs portes.
- Verrouiller : plus d’ouverture à la main. Isoler (sceller) : fermée et bloquée, même par redstone.
- Plan du vaisseau : un pont ou une section entière se verrouille ou s’isole d’un clic.`],
["Puces volées, fausses identités", `- Une puce ramassée sur un mort donne ses accès à celui qui la porte. Sur la console, le poste admin voit qui porte la puce de qui.
- Réémettre la puce (fiche personnel) : l’ancienne devient inutilisable, une nouvelle est remise au propriétaire.
- Un pseudonyme ne change pas la puce : seuls les noms connus changent.
> Tout passage de porte est journalisé avec le nom de la puce portée.`],
["Caméras portatives", `Une caméra portative filme ce que voit son porteur, où qu’elle soit dans l’inventaire, une fois allumée (clic droit).
- Son code à 5 caractères est inscrit dessus (survol de l’objet).
- Avec ce code, n’importe qui suit le flux : page Caméras de la console, ou application Surveillance de Mindows (onglet Caméra portative).
- Les caméras fixes, elles, demandent l’accréditation et un poste Sécurité ou Commandement.`],
["Brouillage et pannes de communication", `- Brouillage : appels hachés, coupés, un appel sur deux n’aboutit pas. Un boîtier d’intrusion utilisé accroupi en l’air brouille 3 minutes ; A.T.L.A.S. localise la source au bout d’une minute.
- Panne réseau : plus aucun appel.
- Anomalie : on tombe sur la mauvaise personne, d’autres entendent la conversation.
- Perte de liaison navette : impossible de joindre ceux qui sont hors du vaisseau.`],
["Intrusion informatique", `Un terminal peut être piraté avec un boîtier d’intrusion : l’opération prend plusieurs minutes, sur place.
- L’ordinateur de bord peut repérer l’intrusion avant la fin : alerte « Intrusion détectée » et emplacement du terminal.
- Réagissez vite : l’intrus doit rester près du terminal jusqu’au bout.`],
["Éjection d’une pièce", `Dernier recours : larguer une pièce entière dans le vide (pièce en feu, contaminée, ou abordée). Seules les pièces déclarées éjectables par l’organisation peuvent l’être ; elles ont toutes un mur sur l’extérieur.
1. Depuis un terminal de la passerelle, page Procédures : saisir le code d’un premier officier (niveau 6 ou plus) face à la pièce, puis « Code 1 ».
2. Saisir le code d’un second officier, une autre personne. N’importe qui peut taper les codes : c’est le code qui engage l’officier.
3. Séquence d’environ 30 s : alarme et lumières rouges clignotantes dans la pièce et autour, flèches vertes au sol vers les sorties, puis les portes se ferment une à une et se scellent.
4. La pièce se détache dans un jet de fumée et dérive. Au bout de 25 minutes, elle explose.
- Chaque officier trouve son code personnel sur cette même page (« Mon code d’officier ») et peut le changer.
- Annulation possible jusqu’au détachement, depuis la passerelle, avec un code d’officier.
- Cinq codes faux bloquent le terminal une minute ; chaque erreur est notée au journal.
! Qui reste dans la pièce part avec elle. La console indique combien de personnes s’y trouvent.`],
["Incendie : intervention", `- L’alarme de toute la section sonne quand un détecteur voit un feu, et l’alerte apparaît à la passerelle.
- Évacuez la section, fermez les portes.
- Petit foyer : extincteurs. Feu installé : « Extinction à l’azote » sur la fiche de la pièce (il faut un diffuseur), ou vider la pièce.
! L’azote et le vide tuent aussi l’équipage resté dans la pièce.`],
["Gestes et ordre", `- G : salut. H : garde-à-vous. U : marche au pas (allure réduite, pas de course).
- Le garde-à-vous se rompt en bougeant.`],
],
commandement: [
["Vie de bord : canaux et mobilisation", `Page « Vie de bord » de la console.
- Déroulé de session : horaires du briefing, des quarts, de la relève et du rapport (heure de Paris). Il règle l’horloge des puces et l’éclairage. Une ambiance peut être imposée.
- Canal général : réservé à la passerelle. Canal de l’équipage : officiers.
- Mobilisation : choisissez les groupes, le motif, un point de rendez-vous. Réservé aux urgences réelles, noté au journal. Les réponses « J’arrive » s’affichent en direct.`],
["Réserves et soute", `L’inventaire est automatique : toutes les 30 s, le mod compte les coffres et réservoirs des pièces du vaisseau.
- Vivres, médical et pièces : comptés dans les coffres. Le comptage peut dériver : un magasinier ou le chef de soute fait un recompte (page Réserves et soute) pour corriger l’écart.
- Eau, ergols, oxygène et matière noire : jaugés dans les réservoirs, sans erreur possible.`],
["Niveaux et permissions", `- 0 non assigné, 1 colon, 2 travailleur, 3 technicien ou militaire, 4 officier, 5 chef de service, 6 second, 7 capitaine.
- Chaque action de la console exige un niveau minimum, réglable sur la page Structure.
- On ne peut pas donner un niveau égal ou supérieur au sien, ni modifier un supérieur.`],
["Alertes générales", `- Page Diffusion : alerte niveaux 1 à 5 sur tous les haut-parleurs, un groupe ou une pièce.
- Signaux : changement de quart, début et fin de communication.
- La page Alertes est faite pour l’écran de la passerelle : tout ce qui est en cours, en grand.`],
["Ponts et sections", `- Une section est un groupe de pièces d’un pont (ou une section d’anneau). L’alarme incendie et les actions groupées s’appliquent à toute la section.
- Plan du vaisseau : vue de face des ponts et des anneaux. On isole, verrouille, met en alarme, pressurise ou vide un pont ou une section entière.`],
["Le Meridian", `[[schema:meridian]]
- L’ordinateur de bord fait autorité : registre, règles d’accès, journal.
- Le vaisseau (le mod) mesure et applique : air, portes, alarmes, navigation.
- Liaison coupée : les portes et la fabrication gardent les dernières règles reçues.`],
],
};
