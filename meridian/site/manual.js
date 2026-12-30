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
/* « Que faire en cas de… » : la question que l'on se pose, et l'article qui y répond (métier, titre). */
const MANUAL_URGENCES = [
  ["Il y a le feu", "equipage", "En cas d’incendie"], ["Une pièce perd son air", "equipage", "Décompression et brèche"], ["Quelqu’un étouffe", "medecin", "Asphyxie"], ["Quelqu’un est brûlé", "medecin", "Brûlures"],
  ["Il n’y a plus de courant", "ingenieur", "Le courant"], ["Une machine est en panne", "ingenieur", "Dépannage rapide"], ["Une paroi est percée", "ingenieur", "Réparer une brèche"], ["On pirate un ordinateur", "militaire", "Intrusion informatique"],
  ["Le vaisseau est parti sans moi", "explorateur", "Si le vaisseau part sans vous"], ["Il faut larguer une pièce", "militaire", "Éjection d’une pièce"]
];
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
- Elle est remise à votre arrivée, puis portée par clic droit.
- Touche N : votre puce, vos présentations, vos gestes et la demande d’aide.
- Sans puce : portes fermées, consoles refusées.
! Une puce perdue ou volée donne vos accès à quelqu’un d’autre. Signalez-la : l’administration du bord la réémet, l’ancienne devient inutilisable.`],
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
- Moins de 16 kPa d’O₂ : vous ralentissez. Moins de 10 kPa : la jauge d’asphyxie monte ; pleine, il vous reste quelques secondes.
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
1. A.T.L.A.S. sent la fumée et annonce la pièce en une douzaine de secondes, tout de suite s’il y a un détecteur.
2. Si le foyer est petit : extincteur, clic droit maintenu vers les flammes.
3. Sinon, évacuez, fermez les portes et lancez l’extinction : console, ou écran « État du vaisseau ». Rien ne s’éteint tout seul.
! Un feu qui dure perce la coque : la pièce se dépressurise ensuite.`],
["Demander de l’aide", `- N › Demander de l’aide : une question, un souci de rôle, un bug ou une urgence. Vous pouvez rester anonyme.
- La page Messages de la console : écrire à A.T.L.A.S., l’ordinateur de bord, qui vous répond.
> Les demandes d’aide arrivent au staff, pas aux autres joueurs.`],
["Gestes et tenue", `- G : salut militaire. H : garde-à-vous (on le rompt en bougeant). U : marche au pas.
- Les mêmes gestes sont dans le menu N.
- /repos arrête le garde-à-vous ou la marche.`],
],
colon: [
["La vie à bord", `Le Meridian III emmène une colonie : chacun y a un métier, un niveau d’accès et des règles.
- Votre métier vous est attribué par l’organisation. Menu N › Fiche de poste : votre mission, vos tâches, vos chefs et collègues.
- Votre niveau (0 à 7) décide des portes et des actions de console autorisées. Les colons sont au niveau 1.
- Les portes s’ouvrent par clic droit avec votre puce : refusé = pas le droit, ou porte verrouillée.
- Certaines fabrications sont réservées à des métiers : si une recette ne donne rien, elle ne vous est pas autorisée.`],
["Où aller en cas d’alerte", `- Niveau 1 : rejoignez le point de rassemblement de votre section.
- Niveaux 2 à 4 : éloignez-vous de la zone en alarme, fermez les portes derrière vous.
- Niveau 5 : zone sécurisée la plus proche, lifepack à la ceinture.
> Suivez les ordres de l’équipage : ils voient le vaisseau entier sur la console.`],
["Les consoles", `Les terminaux ouvrent la console de bord avec vos droits. Un terminal n’affiche que les pages prévues pour son poste.
- Accueil : ce qui ne va pas, du plus grave au moins grave, avec le bouton qui agit.
- La case en haut à gauche (touche /) trouve une porte, une pièce, une personne, une action (« couper le courant ») ou un article du manuel. Entrée ouvre le premier résultat.
- Chercher une porte : son numéro, la pièce qu’elle dessert, son pont ou son état. La page Portes propose d’office celles qui sont autour de vous.
- La recherche ne montre que ce que votre puce peut voir et faire.
- Messages : écrire à A.T.L.A.S. et lire le canal général.`],
],
ingenieur: [
["Le courant", `Tant qu’un réacteur à fusion tourne, tout le vaisseau est alimenté. Il n’y a rien à doser ni à calculer.
- Combustible : un plein dure douze heures de jeu. Pour le refaire, page Machines › « Ouvrir les trappes extérieures ». Il remonte tout seul en dix minutes.
- État du réacteur : il baisse à chaque plein, à chaque panne et un peu en marche. Sous 40 %, des feux partent n’importe où à bord. Entretien : trousse à outils, accroupi + clic droit dessus, cinq fois, un lot de pièces.
! Trappes ouvertes, le réacteur peut tomber en panne et les plombs sauter. Postez quelqu’un au réacteur avec une trousse avant de les ouvrir.
- Sans réacteur : courant de secours. Portes, ordinateurs, postes et bouches restent alimentés, l’éclairage passe au rouge. Une pile à combustible ou un banc de batteries à bord garde aussi la gravité et l’éclairage normal.
- Plombs sautés : courant de secours, et toutes les portes s’ouvrent, sauf les portes biométriques, les sas et celles qui donnent sur l’espace. Un seul endroit pour les réarmer : le réacteur à fusion, clic droit maintenu trois secondes.
> Couper le courant d’un pont, d’une pièce ou d’un appareil : page Machines, onglet Courant.`],
["Trousse à outils", `Une trousse, un lot de pièces de rechange : c’est la réparation de tout le bord.
- Machine en panne ou paroi abîmée : accroupi + clic droit, plusieurs fois, jusqu’à 100 %.
- Trou dans la coque : accroupi + clic droit sur le bord, une plaque le bouche. Suie d’incendie : même geste.
- Réacteur à fusion : accroupi + clic droit pour l’entretien, même sans panne.
- Sas : panneau, porte intérieure, porte extérieure, puis les bouches de la chambre.`],
["Machines centrales", `Chaque machine tourne ou ne tourne pas. Clic droit dessus : la première ligne dit pourquoi elle est arrêtée.
[[schema:chaine-gaz]]
- Réacteur à fusion : le courant. Il lui faut du combustible.
- Électrolyseur et recycleur : l’air, à deux. L’électrolyseur a besoin d’eau.
- Climatisation : la température des pièces ventilées. Générateur de gravité : toute la coque.
- Ergol cryogénique (du méthane liquide, c’est la même chose) : le carburant des navettes et du jetpack. Craqueur d’ammoniac : l’azote de l’extinction.
- Condenseur : la matière noire des sauts, à partir d’exotite (WASP-12 b et Teegarden c en regorgent). Il remplit les cuves tout seul.
! Une machine qui produit s’arrête quand son stock est plein : videz l’ergol, l’engrais et les blocs de déchets.`],
["L’air et l’eau", `Il faut un électrolyseur et un recycleur en marche. Alors, toute pièce du vaisseau qui a une bouche d’aération a de l’air. Aucun tuyau, aucun débit.
- L’un des deux s’arrête : la réserve d’oxygène tient une heure de jeu. Vide, l’oxygène baisse partout ; il reste une vingtaine de minutes avant la suffocation.
- Une paroi abîmée vide la réserve en une heure et demie, même si les machines tournent. Bouche de la pièce sur Pause et portes fermées : la perte s’arrête.
- L’eau : une cuve pleine dure neuf heures de jeu. Il faut donc en rapporter une ou deux fois pendant l’aventure, liquide ou en glace. Cuve vide, l’équipage est lent et fatigué, sans en mourir.
> Tout se lit page Machines. A.T.L.A.S. prévient à 25 % et à 10 % de chaque réserve.`],
["Aération : les bouches", `Une bouche d’aération suffit pour donner de l’air à une pièce, tant que l’air du vaisseau est produit.
[[schema:distribution]]
- Quatre modes : NORMAL (renouvelle l’air : O₂ jusqu’à 21,2 kPa, puis N₂ jusqu’à 101,3 kPa), PAUSE, REMPLIR VITE, VIDER (l’air repart en réserve).
- Changer le mode : accroupi + clic sur la bouche, ou page Plan et pièces : fiche de la pièce, ou du pont pour toutes ses bouches.
- Pièce percée ou qui se vide vite : ses bouches se verrouillent seules (volets rouges) et se rouvrent 10 s après le colmatage.
- « Couper l’air » d’une pièce : mode PAUSE, ou fermer ses grilles (fiche de la pièce).
- Température d’une pièce en particulier : chauffage ou refroidisseur de pièce.`],
["Tuyaux, citernes et salles", `> Plus nécessaires à l’air du vaisseau : ils ne servent qu’à relier des cuves posées à la main.
- Tuyau : passif. Les pressions s’égalisent (400 mol/s au plus), les compositions se mélangent.
- Ports des machines : entrée à l’arrière (bleu), sortie au-dessus (orange), sortie secondaire sur le côté. Chaque port contient 1 m³ et s’arrête à 1 000 kPa.
- Citerne de gaz (3 × 5 × 3) : son écran donne la pression, la quantité et les gaz ; vanne : accroupi + clic droit.
- Citerne cryogénique (3 × 3 × 5) : un liquide très froid, à la bouteille ou par tuyaux.
- Salles préfabriquées : vingt-neuf modules, du réacteur au mess ; sept d’entre eux se clipsent pour former une base sur une planète.
- Compresseur : jusqu’à 20 MPa, au prix du travail de compression réel.
> Clic droit sur un tuyau : tous les volumes reliés, avec leur pression et leur composition.`],
["Remplir ou vider une pièce d’air", `« Remplir vite » (fiche de la pièce) ne crée pas d’air : les bouches de la pièce passent en REMPLIR VITE et la remplissent en quelques secondes. « Vider » les passe en VIDER ; une pièce sans bouche est vidée d’un coup. « Normal » les remet en marche courante.
- Il faut que l’air soit produit, ou qu’il reste de l’oxygène en réserve.
> Seul le poste admin remplit une pièce instantanément.`],
["Gravité", `- Un seul générateur de gravité central, dans sa salle des machines. Il agit sur tout ce qui est à l’intérieur de la coque ; dehors, en EVA : 0 g.
- Consigne de 0 à 2 g : boutons dans son état (clic droit) ou /gravite. Sans réacteur, elle ne tient que si une pile à combustible ou un banc de batteries est à bord.
- Au-delà de 1 g : faim accrue ; 1,5 g : lenteur ; 2,5 g : faiblesse ; 4 g : voile gris ; 6 g : perte de connaissance.`],
["Portes pressurisées", `- Fermée : étanche, elle sépare deux compartiments. Ouverte : les deux pièces partagent leur air.
- Redstone sur une de ses cases : ouvre ou ferme.
- Verrouillée : plus d’ouverture à la main. Scellée : fermée, même la redstone ne l’ouvre plus.
- Elle ne se referme pas sur quelqu’un, sauf scellé d’urgence.`],
["Sécurité incendie", `[[schema:incendie]]
- Les bouches d’aération sentent la fumée en une douzaine de secondes. Un détecteur incendie (plafond, 10 blocs) voit la flamme tout de suite.
- L’ordinateur de bord annonce la pièce à tout l’équipage et sonne l’alarme de la section. Il n’éteint rien.
- L’équipage lance l’extinction : console, écran « État du vaisseau » ou bouton relié à un diffuseur. L’azote remplace l’air de la pièce, puis l’air revient seul une fois le feu mort.
- Diffuseur anti-incendie : au plafond, il souffle l’azote droit sur les flammes et va plus vite que les bouches.
- D’où vient un feu : une flamme, un plat oublié au four, un appareil démonté sous tension, de l’eau sur l’électricité, une balle perdue, une explosion, ou un réacteur trop abîmé.
- Le feu meurt sous 10 kPa d’O₂ ou 15 % d’O₂ dans l’air.
! L’azote étouffe aussi l’équipage : faites sortir tout le monde avant de lancer.`],
["Réparer une brèche", `1. Pièce isolée : fermez et faites sceller les portes voisines.
2. Équipe en lifepack, attachée par SAFELINE.
3. Rebouchez le trou : la pièce redevient étanche… mais vide.
4. Repressurisez : bouches en REMPLIR VITE, ou « Remplir vite » depuis la console.
> Un bloc de coque remplacé repart à froid : il ne garde pas la fatigue due au feu.`],
["Dépannage rapide", `- Dans l’ordre : le courant, ce qu’il faut à la machine, puis la panne.
- Appareil muet : réacteur arrêté, plombs sautés, pont ou pièce coupés à la console, ou appareil éteint (bouton ⏻).
- Machine à l’arrêt : clic droit, elle dit ce qui manque (eau, exotite, place dans son stock).
- Machine qui fume : trousse à outils, un lot de pièces.
- Pièce sans air : a-t-elle une bouche, sur Normal ? Bouche verrouillée : la pièce est percée.
- Blocs noircis : la suie d’un incendie reste jusqu’à réparation (trousse, accroupi, un lot pour 3 × 3 blocs).`],
],
medecin: [
["Examiner et soigner", `Clic droit sur quelqu’un avec un bandage, une attelle, une trousse ou de la morphine : sa fiche s’ouvre, partie par partie. Pour soi : touche K.
- Saignement : un bandage. Fracture : une attelle, puis six minutes. Blessure sérieuse : une trousse de soins.
- Morphine : masque la douleur trois minutes. Elle ne soigne rien.
- Tête ou torse à zéro : la mort. Bras ou jambe à zéro : hors service jusqu’à un bandage ou une trousse.
- Jambe touchée : on marche lentement. Bras touché : on travaille et on frappe moins bien.
! Asphyxie et surpression ne se bandent pas : il faut d’abord faire cesser la cause.`],
["Lire les signes vitaux", `La console (page Équipage) donne pour chaque personne : vie, faim, réserve du lifepack, pièce occupée.
- « Signal vital perdu » apparaît dans les alertes et le journal à chaque décès.
- La pièce occupée permet de remonter à la cause : air, feu, décompression.`],
["Asphyxie", `Manque d’oxygène, mesuré en pression partielle d’O₂.
- Sous 16 kPa : lenteur, gestes ralentis.
- Sous 10 kPa : la jauge d’asphyxie monte, deux fois plus vite sous 6 kPa. Pleine, il reste quelques secondes à vivre.
- Elle redescend seule en une demi-minute dès que l’air est bon. Une trousse de soins au torse la soulage tout de suite.
> À faire : air respirable ou lifepack. Une pièce noyée à l’azote reste dangereuse même quand le feu est éteint.`],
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
["Intoxication au CO₂", `- Au-dessus de 2 kPa : faiblesse. Au-dessus de 5 kPa : la jauge d’asphyxie monte.
- Causes : recycleur à l’arrêt, pièce surpeuplée, incendie, extincteur vidé dans un petit local.
> À faire : quitter la pièce, faire relancer le recycleur.`],
["Brûlures", `- Marcher dans un foyer enflamme et blesse.
- L’extincteur éteint aussi une personne en feu : visez-la.`],
["Gravité et organisme", `- Au-dessus de 1 g : faim accrue. 1,5 g : lenteur. 2,5 g : faiblesse. Au-delà de 4 g : voile gris et jauge de surpression ; pleine, on en meurt. 6 g : perte de connaissance.
- Traitement : quitter l’endroit ou baisser la gravité. Une trousse de soins à la tête soulage.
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
- Une capsule ajoute 2 g. Le condenseur en produit à partir d’exotite, rapportée de certains mondes, et remplit les cuves tout seul.
> Avant un saut, vérifiez qu’il en restera assez pour le suivant.`],
["Navettes : le carburant", `Une navette ne décolle pas sans carburant : il lui faut à bord un réservoir avec de l’ergol cryogénique.
- Un décollage brûle quatre seaux. En vol, plus rien. Comptez huit seaux pour un aller-retour, et emportez une marge.
- Le plein se fait à l’unité d’ergol cryogénique du bord. Une bouteille cryogénique contient quatre seaux : un décollage. Ou par tuyaux à fluides.
! Sans carburant, elle est repoussée au sol. Sur une planète, c’est rester sur place : vérifiez avant de partir.`],
["Étoiles", `Le vaisseau n’est jamais au centre d’un système : il arrive quelque part sur son orbite.
- À 4 rayons de l’étoile : alerte de proximité.
- À 2,5 rayons : alerte rouge.
- À 1,6 rayon : on brûle, et au bout de 5 secondes on explose, navette comprise.`],
["Carte du système", `- Page Navigation, onglet « Système actuel ».
- Planètes, champs de météorites, navettes équipées d’une liaison com, position du vaisseau.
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
> Fabrication : canon, mécanisme, carcasse, crosse, lunette ; les munitions demandent cuivre et poudre. L’ordinateur de bord peut réserver ces recettes à certains métiers (Réglages › Fabrication).`],
["Contrôle des accès", `Les portes appliquent les règles de la console.
- Niveau minimum, niveaux précis, personnes nommées, rôle, métier, groupe, équipe ou étiquette (#armurerie…).
- Groupes d’autorisation : une règle commune à plusieurs portes.
- Verrouiller : plus d’ouverture à la main. Isoler (sceller) : fermée et bloquée, même par redstone.
- Page Portes : cherchez par numéro, pièce, pont, nom ou état ; les boutons agissent sur une porte ou sur toutes celles trouvées. Une étoile garde une porte sous la main.
- Page Plan et pièces : un pont ou une section entière se verrouille ou se scelle d’un clic.`],
["Puces volées, fausses identités", `- Une puce ramassée sur un mort donne ses accès à celui qui la porte. Sur la console, le poste admin voit qui porte la puce de qui.
- Réémettre la puce (fiche personnel) : l’ancienne devient inutilisable, une nouvelle est remise au propriétaire.
- Un pseudonyme ne change pas la puce : seuls les noms connus changent.
> Tout passage de porte est journalisé avec le nom de la puce portée.`],
["Caméras portatives", `Une caméra portative filme ce que voit son porteur, où qu’elle soit dans l’inventaire, une fois allumée (clic droit).
- Son code à 5 caractères est inscrit dessus (survol de l’objet).
- Avec ce code, n’importe qui suit le flux : page Caméras de la console, onglet Caméras portatives, ou application Surveillance de Mindows (onglet Caméra portative).
- Les caméras fixes, elles, demandent l’accréditation et un poste Sécurité ou Commandement.`],
["Communications à distance", `À bord, tout arrive net et tout de suite. Dehors, plus on est loin, plus c’est lent et brouillé : messages troués, voix hachées, puis plus rien.
- Dans l’espace : net jusqu’à 150 blocs de la coque, presque rien à 3 000.
- Sur une planète : il faut une antenne relais, posée à découvert. Elle couvre 600 blocs autour d’elle. Sans elle, presque rien ne passe.
- Seul l’avertissement d’un saut arrive toujours, partout.
- La console montre qui est dehors et son signal (page Accueil).
- Un boîtier d’intrusion utilisé accroupi, en l’air, étouffe les communications autour de lui pendant 3 minutes ; A.T.L.A.S. le localise au bout d’une minute.
- Combinaison sans batterie : plus d’appels ni de messages pour son porteur.`],
["Intrusion informatique", `Un terminal peut être piraté avec un boîtier d’intrusion : l’opération prend plusieurs minutes, sur place.
- L’ordinateur de bord peut repérer l’intrusion avant la fin : alerte « Intrusion détectée » et emplacement du terminal.
- Réagissez vite : l’intrus doit rester près du terminal jusqu’au bout.`],
["Éjection d’une pièce", `Dernier recours : larguer une pièce entière dans le vide (pièce en feu, ou abordée). Seules les pièces déclarées éjectables par l’organisation peuvent l’être ; elles ont toutes un mur sur l’extérieur.
1. Depuis un terminal de la passerelle, page Manuel et éjection, onglet Éjecter une pièce : saisir le code d’un premier officier (niveau 6 ou plus) face à la pièce, puis « Code 1 ».
2. Saisir le code d’un second officier, une autre personne. N’importe qui peut taper les codes : c’est le code qui engage l’officier.
3. Séquence d’environ 30 s : alarme et lumières rouges clignotantes dans la pièce et autour, flèches vertes au sol vers les sorties, puis les portes se ferment une à une et se scellent.
4. La pièce se détache dans un jet de fumée et dérive. Au bout de 25 minutes, elle explose.
- Chaque officier trouve son code personnel sur cette même page (« Mon code d’officier ») et peut le changer.
- Annulation possible jusqu’au détachement, depuis la passerelle, avec un code d’officier.
- Cinq codes faux bloquent le terminal une minute ; chaque erreur est notée au journal.
! Qui reste dans la pièce part avec elle. La console indique combien de personnes s’y trouvent.`],
["Incendie : intervention", `- L’alarme de toute la section sonne dès que le feu est détecté, et l’alerte apparaît sur la console avec le bouton « Lancer l’extinction ».
- Évacuez la section, fermez les portes.
- Petit foyer : extincteurs. Feu installé : « Lancer l’extinction » (page Accueil ou fiche de la pièce), ou vider la pièce. Il faut une bouche d’aération ou un diffuseur dans la pièce.
! L’azote et le vide tuent aussi l’équipage resté dans la pièce.`],
["Gestes et ordre", `- G : salut. H : garde-à-vous. U : marche au pas (allure réduite, pas de course).
- Le garde-à-vous se rompt en bougeant.`],
],
commandement: [
["Messages, mobilisation et séance", `- Canal général (page Messages) : réservé à la passerelle. Canal de l’équipage : officiers.
- Mobilisation (page Alertes et annonces) : le motif, un point de rendez-vous, les groupes. Réservée aux urgences réelles, notée au journal. Les réponses « J’arrive » s’affichent en direct, aussi sur l’accueil.
- Séance (page Réglages) : horaires du briefing, des quarts, de la relève et du rapport (heure de Paris). Ils règlent l’horloge des puces et l’éclairage. Une ambiance peut être imposée.`],
["Réserves et soute", `L’inventaire est automatique : toutes les 30 s, le mod compte les coffres et réservoirs des pièces du vaisseau.
- Vivres et pièces : comptés dans les coffres. Le comptage peut dériver : un magasinier ou le chef de soute fait un recompte (page Machines, onglet État et réserves) pour corriger l’écart.
- Eau, ergols, oxygène et matière noire : jaugés dans les réservoirs, sans erreur possible.`],
["Niveaux et permissions", `- 0 non assigné, 1 colon, 2 travailleur, 3 technicien ou militaire, 4 officier, 5 chef de service, 6 second, 7 capitaine.
- Chaque action de la console exige un niveau minimum, réglable page Réglages, onglet Niveaux d’accès.
- On ne peut pas donner un niveau égal ou supérieur au sien, ni modifier un supérieur.`],
["Alertes générales", `- Page Alertes et annonces : alerte niveaux 1 à 5 sur tous les haut-parleurs, un groupe ou une pièce.
- Signaux : changement de quart, début et fin de communication.
- Un écran mural réglé sur « Alertes » montre tout ce qui est en cours, en grand.`],
["Ponts et sections", `- Une section est un groupe de pièces d’un pont (ou une section d’anneau). L’alarme incendie et les actions groupées s’appliquent à toute la section.
- Page Plan et pièces : choisissez un pont ou un anneau dans la colonne de gauche. Sa fiche permet de tout sceller, verrouiller, mettre en alarme, remplir ou vider d’un coup.`],
["Le Meridian", `[[schema:meridian]]
- L’ordinateur de bord fait autorité : registre, règles d’accès, journal.
- Le vaisseau (le mod) mesure et applique : air, portes, alarmes, navigation.
- Liaison coupée : les portes et la fabrication gardent les dernières règles reçues.`],
],
};
