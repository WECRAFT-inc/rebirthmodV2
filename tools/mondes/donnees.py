"""Les mondes d'origine (suite dans donnees2.py) : blocs, relief, ciel, loi du lieu, formes de vie. Lu par generer.py, qui en tire textures, modèles, dimensions,
catalogue et data/rebirth/mondes.json (lu par le mod). Blocs : (id, nom, recette de texture, couleur 1, couleur 2, options)
options : k genre (plein, plante, cristal, verre), l lumière 0-15, h dureté, s son, x comportement, d ce qu'il donne."""
W = []
def w(id, planete, titre, loi, blocs, relief, ciel, brume, g, t, atm, brins, texte, danger, conseil, butin, deco, mer=None, jour="", nuit=False): W.append(dict(id=id, planete=planete, titre=titre, loi=loi, blocs=blocs, relief=relief, ciel=ciel, brume=brume, g=g, t=t, atm=atm, brins=brins, texte=texte, danger=danger, conseil=conseil, butin=butin, deco=deco, mer=mer, jour=jour, nuit=nuit))
b = lambda id, nom, r, c1, c2="", **o: (id, nom, r, c1, c2 or c1, o)
P = lambda id, nom, r, c1, c2="", **o: b(id, nom, r, c1, c2, k="plante", h=0, s="herbe", **o)

w("mars", "Mars", "Le Silence rouge", "silence", [
  b("poussiere_rouge", "Poussière rouge", "sable", "#b5502c", "#d98552", s="sable", h=.5), b("roche_rouille", "Roche rouillée", "strates", "#7d3a26", "#b0603a"),
  b("pierre_sourde", "Pierre sourde", "alveoles", "#3a2430", "#7c4658", x="sourde", h=2), P("lichen_fer", "Lichen de fer", "touffe", "#8c2f22", "#e0a070")],
  ("collines", .55), "#d8a070", "#b57748", .38, -63, {"CO2": .6, "N2": .02}, "poussiere",
  "Ici, les radios ne portent pas. Plus on reste seul, plus on entend ce qui n'existe pas.", "La jauge de silence monte quand personne n'est à moins de vingt blocs. Pleine, elle appelle des voix, puis le noir.", "Restez à deux. La pierre sourde coupe le bourdonnement : adossez-vous-y.", "pierre_sourde",
  [("rocher", "roche_rouille", "", 3), ("dalle_dressee", "pierre_sourde", "roche_rouille", 18), ("touffes", "lichen_fer", "", 2)])
w("proxima_b", "Proxima b (AUBE)", "La ligne du matin", "terminateur", [
  b("terre_d_aube", "Terre d'aube", "mousse", "#8a5a3a", "#5aa06a", s="terre", h=.6), b("argile_rose", "Argile rose", "strates", "#a8685c", "#d99a80"),
  b("verre_solaire", "Verre solaire", "facettes", "#e08a3a", "#ffe09a", k="verre", l=6, x="abri", h=.8), P("herbe_noire", "Herbe noire", "herbes", "#1d1a26", "#5c4a78"), P("fleur_du_matin", "Fleur du matin", "fleur", "#5a3a50", "#ffb070", l=4)],
  ("collines", .7), "#f0b890", "#e0a080", 1.10, 12, {"N2": 78, "O2": 21, "CO2": .4}, "pollen",
  "Un côté brûle, l'autre gèle. Entre les deux, une bande de matin perpétuel où l'air se respire, et cette bande se déplace.", "Trop à l'est, la chaleur ; trop à l'ouest, le gel. Les éruptions de l'étoile brûlent quiconque voit le ciel.", "Suivez la flèche du terminateur. Pendant une éruption, mettez un toit au-dessus de vous.", "fleur_du_matin",
  [("arbre", "argile_rose", "herbe_noire", 0), ("arche", "argile_rose", "", 26), ("aiguille", "verre_solaire", "", 24), ("touffes", "herbe_noire", "", 1), ("touffes", "fleur_du_matin", "", 4)], ("water", 70), "Rotation synchrone : le soleil ne bouge pas, c'est vous qui le cherchez.")
w("ross_128_b", "Ross 128 b", "La nuit vivante", "nuit", [
  b("terreau_noir", "Terreau noir", "mousse", "#15181f", "#24404a", s="terre", h=.6), b("ardoise_nocturne", "Ardoise nocturne", "strates", "#1a2030", "#35506a"),
  b("mousse_lueur", "Mousse-lueur", "mousse", "#14404a", "#4ff0e0", s="mousse", h=.4, x="lueur"), b("tronc_lanterne", "Tronc-lanterne", "fibres", "#22303c", "#50d0ff", l=5, s="bois", h=1.5), P("campanule_froide", "Campanule froide", "cloche", "#1c4a5a", "#6affea", l=9)],
  ("collines", .8), "#0a1020", "#0c1626", 1.16, -10, {"N2": 70, "CO2": 3}, "lucioles",
  "Le soleil ne se lève jamais. Tout ce qui vit ici fabrique sa lumière, et tout ce qui chasse l'évite.", "Dans le noir, l'ombre s'épaissit autour de vous et finit par mordre.", "Marchez sur la mousse-lueur : elle s'allume sous vos pas. Gardez une lampe.", "campanule_froide",
  [("champignon", "tronc_lanterne", "mousse_lueur", 6), ("touffes", "campanule_froide", "", 2), ("rocher", "ardoise_nocturne", "", 6), ("nappe", "mousse_lueur", "", 2)], nuit=True)
w("teegarden_b", "Teegarden b", "Le réseau", "mycelium", [
  b("mycelium_roux", "Mycélium roux", "fibres", "#6a3a28", "#d08a50", s="terre", h=.6), b("tourbe_compacte", "Tourbe compacte", "strates", "#3a2a22", "#5c4030"),
  b("noeud_mycelien", "Nœud mycélien", "yeux", "#7a3a5a", "#ff9ad0", l=8, x="noeud", h=3), b("chair_de_chapeau", "Chair de chapeau", "taches", "#b04a30", "#ffd8a0", s="bois", h=.5), b("vesse", "Vesse-de-loup", "bulles", "#c8a878", "#f4e4c0", x="vesse", h=.2, s="mousse")],
  ("bosses", .8), "#e0a878", "#c89068", 1.01, 8, {"N2": 80, "CO2": 4, "O2": 6}, "spores",
  "Un seul champignon couvre la planète. Il sait où vous marchez, et il peut vous porter.", "Les vesses-de-loup éclatent au contact et vous lancent dans un nuage de spores.", "Accroupissez-vous sur un nœud rose : le réseau vous dépose au nœud suivant, dans la direction de votre regard.", "noeud_mycelien",
  [("champignon", "tourbe_compacte", "chair_de_chapeau", 2), ("noeud", "noeud_mycelien", "mycelium_roux", 14), ("semis", "vesse", "", 3)])
w("gliese_581c", "Gliese 581 c", "Les miroirs", "miroirs", [
  b("sel_blanc", "Sel blanc", "craquele", "#e8dcd0", "#ffffff", s="verre", h=.8), b("sel_gris", "Sel gris", "strates", "#a09890", "#d0c8c0"),
  b("miroir_de_sel", "Miroir de sel", "miroir", "#c8d8e8", "#ffffff", s="verre", h=1, x="miroir"), P("pousse_de_sel", "Pousse de sel", "cristaux", "#e0d0c8", "#ffffff", l=3)],
  ("plaines", .25), "#f8e8c0", "#f0d8a8", 1.6, 70, {"CO2": 40, "N2": 60}, "eclat",
  "Une plaine de sel poli. Quand la lumière tombe d'aplomb, chaque pierre devient un four.", "Pendant l'éclat, qui voit le ciel sans baisser les yeux est aveuglé, puis brûlé.", "Comptez les secondes avant l'éclat ; mettez-vous sous un toit, ou accroupi, le regard au sol.", "miroir_de_sel",
  [("dalle_dressee", "miroir_de_sel", "sel_gris", 8), ("touffes", "pousse_de_sel", "", 3), ("aiguille", "sel_gris", "", 16)])
w("trappist_1b", "TRAPPIST-1 b", "La croûte", "croute", [
  b("croute_mince", "Croûte mince", "craquele", "#241c1e", "#ff6a20", x="croute", h=.4, l=3), b("basalte_vif", "Basalte vif", "strates", "#2a2224", "#4a3a38", h=1.5),
  b("scorie", "Scorie", "alveoles", "#38282a", "#80402a", h=1), b("soufre_en_fleur", "Soufre en fleur", "taches", "#c8a020", "#fff080", h=.8, l=4), P("doigt_de_cendre", "Doigt de cendre", "cristaux", "#2a2022", "#ff8a30", l=6)],
  ("plaques", .5), "#5a2418", "#702c18", 1.09, 230, {"CO2": 2, "SO2": .1}, "braises",
  "Une peau de roche d'un bloc d'épaisseur posée sur la lave.", "La croûte cède une seconde après votre passage.", "Accroupi, vous ne pesez rien : elle tient. Debout, ne vous arrêtez jamais.", "soufre_en_fleur",
  [("aiguille", "basalte_vif", "scorie", 10), ("touffes", "doigt_de_cendre", "", 3), ("rocher", "soufre_en_fleur", "", 12)], ("lava", 78))
w("trappist_1e", "TRAPPIST-1 e (CENDRILLON)", "Minuit", "minuit", [
  b("cendre_tiede", "Cendre tiède", "sable", "#5a5660", "#8a8490", s="sable", h=.4), b("pierre_de_suie", "Pierre de suie", "strates", "#2c2a32", "#504a58"),
  b("citrouille_petrifiee", "Nodule de braise", "craquele", "#5a3426", "#e08a40", h=1, l=4), P("rose_de_verre", "Rose de verre", "fleur", "#5a7090", "#e0f4ff", l=10, x="rose")],
  ("collines", .75), "#8a86a0", "#6a6678", .82, -5, {"N2": 60, "CO2": 8, "O2": 2}, "cendres",
  "La cendre tombe sans arrêt. Toutes les douze minutes, pendant une minute et demie, elle fleurit.", "Entre deux minuits, les tempêtes de cendre ramènent la vue à quelques pas.", "À minuit, cueillez les roses de verre : au dernier coup, elles se brisent toutes.", "rose_de_verre",
  [("arbre_mort", "pierre_de_suie", "", 4), ("semis", "citrouille_petrifiee", "", 9), ("rocher", "pierre_de_suie", "", 8)])
w("trappist_1g", "TRAPPIST-1 g", "Les geysers", "geysers", [
  b("neige_bleue", "Neige bleue", "sable", "#b8d4ea", "#f0faff", s="neige", h=.3), b("glace_ancienne", "Glace ancienne", "facettes", "#6c9cc6", "#a4cfec", s="verre", h=.8),
  b("event_de_glace", "Évent de glace", "yeux", "#3a78b0", "#d0f6ff", x="geyser", l=6, h=2), P("plume_de_givre", "Plume de givre", "cristaux", "#90c4e8", "#ffffff", l=2)],
  ("canyons", .8), "#cfe6f8", "#b8d4ec", 1.03, -60, {"N2": 40, "CO2": 12}, "neige",
  "L'océan est sous vos pieds, et il respire par des évents.", "Un geyser vous projette à vingt blocs ; sans combinaison, l'eau gèle sur vous.", "Montez sur un évent quand il siffle : c'est l'ascenseur vers les plateaux.", "glace_ancienne",
  [("event", "event_de_glace", "glace_ancienne", 5), ("aiguille", "glace_ancienne", "", 9), ("touffes", "plume_de_givre", "", 4)])
w("lhs_1140_b", "LHS 1140 b (THALASSA)", "L'œil d'eau", "bulles", [
  b("vase_nacree", "Vase nacrée", "bulles", "#4a6a78", "#a8d8d0", s="terre", h=.5), b("calcaire_marin", "Calcaire marin", "strates", "#6a8088", "#b0c8c4"),
  b("event_oxygene", "Évent d'oxygène", "yeux", "#2a8a98", "#c0fff4", x="oxygene", l=10, h=2), b("corail_tour", "Corail-tour", "fibres", "#c0506a", "#ffb0a0", h=.8, l=3), P("algue_ruban", "Algue-ruban", "herbes", "#1a6a5a", "#60e0b0", x="eau")],
  ("archipel", .8), "#a8d0e0", "#90c0d4", 1.87, -10, {"N2": 120, "CO2": 15, "O2": 4}, "embruns",
  "Un océan sans fond autour de quelques bancs de nacre. L'air y est rare, sauf au-dessus des évents.", "Plus on plonge, plus l'eau serre ; seule la combinaison EVA tient au fond.", "Un évent d'oxygène remplit vos réserves : reliez-les comme des pierres de gué.", "corail_tour",
  [("event", "event_oxygene", "calcaire_marin", 5), ("corail", "corail_tour", "", 4), ("touffes", "algue_ruban", "", 2)], ("water", 92))
w("toi_700_d", "TOI-700 d", "Le jardin carnivore", "carnivore", [
  b("humus_pourpre", "Humus pourpre", "mousse", "#3a1a30", "#8a2a50", s="terre", h=.6), b("bois_de_veine", "Bois de veine", "fibres", "#4a1a28", "#b04058", s="bois", h=1.2),
  b("gueule_vegetale", "Gueule végétale", "yeux", "#6a1a38", "#ff5a7a", x="gueule", h=1.5, s="mousse"), b("feuillage_sang", "Feuillage sang", "feuilles", "#5a1428", "#c03a50", k="verre", s="mousse", h=.2), P("vrille", "Vrille", "herbes", "#5a1a38", "#e05a80")],
  ("collines", .8), "#b04850", "#8a3848", 1.31, -5, {"N2": 95, "CO2": 6, "O2": 1}, "pollen",
  "Sous une lumière rouge, les plantes ont appris à manger ce qui bouge.", "Une gueule refermée serre plus fort chaque fois que vous vous débattez.", "Immobile et accroupi, elle vous relâche. Un équipier peut aussi la frapper.", "gueule_vegetale",
  [("arbre", "bois_de_veine", "feuillage_sang", 1), ("semis", "gueule_vegetale", "", 4), ("touffes", "vrille", "", 1)])
w("k2_18_b", "K2-18 b", "Le ciel qui brûle", "hydrogene", [
  b("banquise_grise", "Banquise grise", "craquele", "#8aa8b0", "#d8ecec", s="verre", h=.7), b("glace_noire", "Glace noire", "facettes", "#24404c", "#4a7c8c", s="verre", h=1),
  b("poche_hydrogene", "Poche d'hydrogène", "bulles", "#7a90b8", "#e8f0ff", k="verre", x="poche", h=.3, l=3, s="verre"), P("voile_de_methane", "Voile de méthane", "touffe", "#5a7aa8", "#b8d0ff", l=5)],
  ("iles_basses", .7), "#8ab0c8", "#7898b0", 1.26, 10, {"H2": 800, "CH4": 10, "CO2": 10, "H2O": 30}, "bulles",
  "Huit atmosphères d'hydrogène. Il ne manque qu'une étincelle.", "Un coup de feu, une torche, un joueur en flammes, et l'air s'embrase autour de vous.", "Rangez les torches et les armes. Les poches d'hydrogène se cassent à la main, doucement.", "poche_hydrogene",
  [("semis", "poche_hydrogene", "", 3), ("aiguille", "glace_noire", "", 8), ("touffes", "voile_de_methane", "", 4)], ("water", 88))
w("hd_188753_ab", "HD 188753 Ab", "La pluie de verre", "pluie_verre", [
  b("nuage_dur", "Nuage dur", "bulles", "#d8a070", "#fff0d8", s="laine", h=.4), b("silicate_souffle", "Silicate soufflé", "facettes", "#a8683a", "#f0b878", s="verre", h=.8),
  b("eclat_plante", "Éclats plantés", "cristaux", "#80c0d0", "#e8ffff", k="cristal", x="eclat", l=4, h=.2, s="verre"), P("barbe_de_nuage", "Barbe de nuage", "touffe", "#e0b890", "#fff4e4")],
  ("iles", 1), "#f0b070", "#f0a860", 2.4, 180, {"H2": 900, "He": 300, "CH4": 20}, "nuees",
  "Trois soleils, pas de sol, et des nuages assez denses pour marcher dessus.", "La pluie de verre traverse les combinaisons de qui reste à découvert.", "Un plafond d'un bloc suffit. Après l'averse, ramassez les éclats plantés.", "eclat_plante",
  [("champignon", "silicate_souffle", "nuage_dur", 5), ("touffes", "barbe_de_nuage", "", 4), ("arche", "silicate_souffle", "", 14)], jour="Trois soleils : jamais de vraie nuit.")
w("kepler_442b", "Kepler-442b", "Les géants", "geants", [
  b("prairie_haute", "Prairie haute", "mousse", "#6a7a2a", "#b0c050", s="herbe", h=.6), b("terre_de_kepler", "Terre de Kepler", "strates", "#6a4a2a", "#94703c", s="terre", h=.5),
  b("tige_geante", "Tige géante", "fibres", "#3f7a34", "#9ad060", s="bois", h=1.2), b("petale_geant", "Pétale géant", "feuilles", "#c07a2a", "#ffd070", k="verre", s="mousse", h=.2), P("foin_dore", "Foin doré", "herbes", "#8a7a24", "#e8d060")],
  ("bosses", .55), "#a8d0e8", "#c0d8d0", 1.35, 6, {"N2": 82, "O2": 14, "CO2": 2}, "pollen",
  "L'herbe monte plus haut que les mâts du vaisseau, et des bêtes de six tonnes la broutent.", "Un coup de feu ou une course trop près d'eux, et tout le troupeau charge.", "Approchez au pas. À l'arrêt, ils vous oublient, et se laissent photographier.", "tige_geante",
  [("fleur_geante", "tige_geante", "petale_geant", 4), ("touffes", "foin_dore", "", 0), ("rocher", "terre_de_kepler", "", 14)], ("water", 66))
w("mercure", "Mercure", "Les ombres longues", "ombre", [
  b("regolithe_gris", "Régolithe gris", "sable", "#6a645e", "#a09890", s="sable", h=.5), b("roche_vitrifiee", "Roche vitrifiée", "facettes", "#3a3632", "#7a7068", h=1.5),
  b("pierre_d_ombre", "Pierre d'ombre", "plaques", "#24242c", "#50505e", x="abri", h=1.5), P("epine_de_metal", "Épine de métal", "cristaux", "#7a7268", "#d8d0c0")],
  ("crateres", .8), "#1c1a18", "#2a2622", .37, 167, {}, "",
  "Quatre cent trente degrés au soleil, moins cent quatre-vingts dans la nuit. La vie tient dans l'ombre portée des rochers.", "Au soleil la combinaison cuit ; la nuit, elle gèle. Le changement prend trois minutes.", "Le jour, d'ombre en ombre. La nuit, restez près d'une pierre encore chaude, au soleil d'hier.", "roche_vitrifiee",
  [("dalle_dressee", "pierre_d_ombre", "roche_vitrifiee", 4), ("rocher", "roche_vitrifiee", "", 4), ("touffes", "epine_de_metal", "", 7)])
w("venus", "Vénus", "L'enclume", "enclume", [
  b("basalte_acide", "Basalte acide", "alveoles", "#6a4a20", "#a8802e", h=1.5), b("neige_de_plomb", "Neige de plomb", "sable", "#8a8a92", "#d0d0d8", s="neige", h=.4),
  b("ecume_dure", "Écume dure", "bulles", "#e0c888", "#fff6d8", s="laine", h=.4), b("coussin_de_gaz", "Coussin de gaz", "bulles", "#d8b050", "#ffe8a0", k="verre", s="laine", h=.2, x="rebond"), P("lys_d_acide", "Lys d'acide", "fleur", "#a88a20", "#fff080", l=5)],
  ("deux_etages", 1), "#e8c060", "#d0a040", .91, 60, {"CO2": 8800, "N2": 320, "SO2": 14}, "acide",
  "En bas, quatre-vingt-dix atmosphères et du plomb qui neige. Cent blocs plus haut, des îles d'écume tièdes.", "Plus vous descendez, plus la combinaison s'écrase ; l'acide fait le reste.", "Vivez sur les îles. Les plongées au sol se comptent en dizaines de secondes.", "neige_de_plomb",
  [("aiguille", "basalte_acide", "neige_de_plomb", 9), ("touffes", "lys_d_acide", "", 5), ("semis", "coussin_de_gaz", "", 5)])
w("gliese_667_cc", "Gliese 667 Cc", "Les marées de gravité", "marees_g", [
  b("gres_leger", "Grès léger", "strates", "#b08050", "#e0b880", s="sable", h=.8), b("pierre_ponce", "Pierre ponce", "alveoles", "#8a8078", "#c8c0b0", h=.8),
  b("lest", "Pierre de lest", "plaques", "#34303c", "#6a5a80", x="lest", h=4), P("ballon_vegetal", "Ballon végétal", "cloche", "#a05070", "#ffb0c0", l=3)],
  ("arches", .9), "#e8a088", "#c88870", 1.0, 4, {"N2": 70, "CO2": 6, "O2": 9}, "flottant",
  "Trois soleils tirent la planète dans tous les sens. Votre poids suit.", "À marée basse on saute par-dessus les arches ; à marée haute, une chute de trois blocs casse une jambe.", "Regardez la jauge avant de sauter. La pierre de lest garde un poids normal à qui s'y tient.", "lest",
  [("arche", "pierre_ponce", "", 6), ("semis", "lest", "", 9), ("touffes", "ballon_vegetal", "", 4)])
w("tau_ceti_e", "Tau Ceti e", "Le désert statique", "statique", [
  b("sable_statique", "Sable statique", "sable", "#c8a848", "#f4e08a", s="sable", h=.5, x="statique"), b("gres_foudroye", "Grès foudroyé", "strates", "#8a6a34", "#c8a050", h=.8),
  b("paratonnerre", "Cuivre dressé", "fibres", "#8a4a28", "#f0a060", x="paratonnerre", h=2, s="metal", l=4), P("cactus_bobine", "Cactus-vrille", "cactus", "#5a7a4a", "#f0a060", l=2)],
  ("dunes", .8), "#f0d890", "#e0c070", 1.5, 52, {"N2": 60, "CO2": 20}, "etincelles",
  "Chaque pas sur ce sable vous charge un peu plus.", "À pleine charge, l'éclair part de vous, vers le premier métal ou le premier ami.", "Touchez un cuivre dressé pour vous vider : l'éclair recharge la batterie de la combinaison.", "paratonnerre",
  [("aiguille", "paratonnerre", "", 8), ("touffes", "cactus_bobine", "", 5), ("rocher", "gres_foudroye", "", 9)])
w("tau_ceti_f", "Tau Ceti f", "La chair", "chair", [
  b("peau_du_monde", "Peau du monde", "taches", "#a05a58", "#e0a090", s="mousse", h=.7, x="chair"), b("muscle", "Muscle", "fibres", "#7a2430", "#c85a60", s="mousse", h=1, x="chair"),
  b("cartilage", "Cartilage", "bulles", "#c8b8a0", "#f8f0e0", h=1.5, x="chair", s="bois"), b("glande", "Glande", "yeux", "#b08a30", "#fff0a0", l=9, x="glande", h=.8, s="mousse"), P("poil_dresse", "Poil dressé", "herbes", "#5a2a30", "#d08a80")],
  ("bosses", 1), "#d89a90", "#c08078", 1.4, 34, {"N2": 70, "CO2": 12, "CH4": 6}, "souffle",
  "Le sol est tiède et il bouge. Vous marchez sur quelqu'un.", "Creuser le blesse. Il se referme, puis il envoie ses anticorps.", "Prenez peu, loin des autres. Une glande donnée au sol le calme.", "glande",
  [("cotes", "cartilage", "", 10), ("semis", "glande", "", 6), ("touffes", "poil_dresse", "", 1), ("aiguille", "muscle", "", 14)])
w("wolf_1061_c", "Wolf 1061 c", "Le canyon des vents", "vents", [
  b("gres_peigne", "Grès peigné", "strates", "#b06a40", "#e8a870", h=.8), b("sable_poli", "Sable poli", "sable", "#c88a58", "#f0c090", s="sable", h=.5),
  b("racine_ancre", "Racine-ancre", "fibres", "#5a4030", "#a88058", x="ancre", s="bois", h=2), b("orgue_de_pierre", "Orgue de pierre", "colonnes", "#8a5038", "#d89068", x="orgue", h=1.5), P("herbe_couchee", "Herbe couchée", "herbes", "#8a7040", "#d8c080")],
  ("canyons", 1.1), "#f0c8a0", "#e0b088", 1.6, 18, {"N2": 90, "CO2": 5, "O2": 8}, "vent",
  "Le vent passe toujours aux mêmes heures. La roche a fini par prendre sa forme.", "Une rafale emporte un homme debout par-dessus la corniche.", "Quand les orgues chantent, vous avez quatre secondes : accroupi sur une pierre d'ancrage, ou derrière un mur.", "orgue_de_pierre",
  [("orgues", "orgue_de_pierre", "", 8), ("racines", "racine_ancre", "", 5), ("touffes", "herbe_couchee", "", 2)])
w("gliese_1061_d", "Gliese 1061 d", "Le tambour", "tambour", [
  b("peau_tendue", "Peau tendue", "sable", "#8a5a44", "#b87c60", s="laine", h=.6), b("os_de_monde", "Os de monde", "plaques", "#c8b898", "#f4ead0", h=1.5),
  b("membrane", "Membrane", "anneaux", "#a04838", "#ffb090", x="membrane", s="laine", h=.6), P("baguette", "Baguette", "cristaux", "#a88860", "#f0dcb0")],
  ("plaques", .9), "#e8b098", "#c89080", 1.1, 14, {"N2": 72, "CO2": 5, "O2": 7}, "poussiere",
  "Toutes les dix secondes, le monde frappe un coup.", "Au coup, tout ce qui est posé saute. Sur l'os, on tombe ; sur la croûte vibrante, on vole.", "Sautez de croûte en croûte, en mesure : c'est le seul chemin vers les plateaux.", "membrane",
  [("nappe", "membrane", "", 2), ("dalle_dressee", "os_de_monde", "", 9), ("touffes", "baguette", "", 5)])
w("luyten_b", "Luyten b", "Le marais bleu", "radiation", [
  b("vase_bleue", "Vase bleue", "bulles", "#1a3a5a", "#4aa8ff", s="terre", h=.5, l=3), b("argile_lourde", "Argile lourde", "strates", "#2a3440", "#50687c"),
  b("uranite_bleue", "Uranite bleue", "facettes", "#1a4a9a", "#90e0ff", l=13, h=3, x="uranite"), b("plomb_natif", "Plomb natif", "plaques", "#5a5a68", "#9a9aac", h=2, x="plomb", s="metal"), P("jonc_phosphore", "Jonc phosphoré", "herbes", "#2a5a4a", "#a0ffb0", l=6)],
  ("marais", .5), "#406888", "#305070", 1.35, 12, {"N2": 88, "CO2": 7}, "lucioles",
  "L'eau brille d'un bleu magnifique. C'est la couleur du rayonnement qui la traverse.", "La dose monte près de l'uranite et ne redescend que lentement.", "Quatre blocs de distance suffisent. Le plomb natif, tenu en main ou posé entre vous et la source, protège.", "uranite_bleue",
  [("semis", "uranite_bleue", "", 5), ("rocher", "plomb_natif", "", 10), ("touffes", "jonc_phosphore", "", 1)], ("water", 80))
w("kepler_186_f", "Kepler-186 f", "Les pierres qui retiennent", "monolithes", [
  b("dalle_ancienne", "Pyrite terne", "facettes", "#5a5a50", "#8a8a78", h=1.5), b("humus_gris", "Humus gris", "mousse", "#4a4a3a", "#7a8050", s="terre", h=.6),
  b("monolithe", "Cube de pyrite", "metal", "#5a4a20", "#e8c868", s="metal", h=5), b("stele", "Cristal mémoire", "facettes", "#2a2c3a", "#ffe6a8", x="stele", l=7, h=8), P("fougere_seche", "Fougère sèche", "herbes", "#6a6a3a", "#b0b060")],
  ("terrasses", .8), "#c0b898", "#a8a088", 1.2, -4, {"N2": 78, "CO2": 9, "O2": 4}, "poussiere",
  "La pyrite y pousse en cubes parfaits. Au milieu des plus vieux, un cristal garde l'ordre des éclairs qu'il a reçus, et le rejoue.", "Se tromper d'ordre le referme, et réveille deux gardiens.", "Regardez le cristal s'allumer, puis touchez ses faces dans le même ordre. Après quatre manches, il se fend et livre ce qu'il contient.", "monolithe",
  [("affleurement", "monolithe", "stele", 22), ("touffes", "fougere_seche", "", 2), ("dalle_dressee", "dalle_ancienne", "", 9)])
w("kepler_62_e", "Kepler-62 e", "Les tapis", "tapis", [
  b("tapis_flottant", "Tapis flottant", "mousse", "#4a7a3a", "#a0d868", s="mousse", h=.3, x="tapis"), b("tourbe_salee", "Tourbe salée", "strates", "#3a3428", "#6a5a40", s="terre", h=.6),
  b("nenuphar_dur", "Nénuphar dur", "cotes", "#2a6a4a", "#80e0a0", s="bois", h=.8), P("mat_de_jonc", "Mât de jonc", "herbes", "#4a6a2a", "#c8e080")],
  ("archipel", .45), "#b0e0d8", "#98d0c8", 1.4, 16, {"N2": 95, "CO2": 8, "O2": 6}, "embruns",
  "Rien n'est attaché au fond. Le pays entier dérive.", "Un tapis porte trois secondes, puis coule avec vous.", "Ne vous arrêtez que sur les nénuphars durs et les îles de tourbe.", "nenuphar_dur",
  [("radeau", "tapis_flottant", "nenuphar_dur", 0), ("touffes", "mat_de_jonc", "", 2)], ("water", 84))
w("kepler_62_f", "Kepler-62 f", "La boucle", "chronal", [
  b("sable_d_horloge", "Sable d'horloge", "sable", "#7a7aa0", "#c0c0f0", s="sable", h=.5), b("pierre_figee", "Pierre figée", "facettes", "#4a4a78", "#8a8ad0", h=1.2),
  b("cristal_chronal", "Cristal chronal", "facettes", "#6a4ad0", "#e0c8ff", l=11, h=2, x="chronal", s="verre"), b("ancre_chronale", "Ancre chronale", "anneaux", "#2a2a48", "#ffe090", l=6, h=2, x="ancre_temps"), P("fleur_de_seconde", "Fleur de seconde", "fleur", "#5a4a90", "#f0e0ff", l=4)],
  ("terrasses", .7), "#a8a0e0", "#9088c8", 1.15, -25, {"N2": 70, "CO2": 10}, "secondes",
  "Le temps bégaie. Ce que vous venez de faire risque d'être à refaire.", "Toutes les deux minutes, la boucle vous ramène dix secondes en arrière, où que vous soyez.", "Une ancre chronale vous garde dans le présent. Un cristal chronal, touché, vous rend aussi la santé d'il y a quinze secondes.", "cristal_chronal",
  [("aiguille", "cristal_chronal", "pierre_figee", 10), ("semis", "ancre_chronale", "", 11), ("touffes", "fleur_de_seconde", "", 4)])
w("kepler_1649_c", "Kepler-1649 c", "La ruche", "ruche", [
  b("cire_grise", "Cire grise", "alveoles", "#a88838", "#e8c868", s="bois", h=.6, x="cire"), b("cire_dure", "Cire dure", "alveoles", "#6a5020", "#a8843a", h=1, s="bois", x="cire"),
  b("miel_noir", "Miel noir", "bulles", "#3a2408", "#c87a20", k="verre", s="mousse", h=.5, l=5, x="miel"), P("fleur_pheromone", "Fleur-phéromone", "fleur", "#8a6a20", "#fff0a0", x="pheromone", l=5)],
  ("creux", 1), "#d8b058", "#b08a3a", 1.05, 26, {"N2": 76, "CO2": 11, "O2": 5}, "pollen",
  "La planète est creuse, et chaque alvéole est habitée.", "Casser la cire donne l'alarme : l'essaim arrive en dix secondes.", "Frottez-vous à une fleur-phéromone : pendant une minute, vous êtes de la famille.", "miel_noir",
  [("semis", "miel_noir", "", 5), ("touffes", "fleur_pheromone", "", 3), ("aiguille", "cire_dure", "", 8)])
w("kepler_22_b", "Kepler-22 b", "Les sables liquides", "sables", [
  b("sable_fluide", "Sable fluide", "ondes", "#c89a5a", "#f0d090", s="sable", h=.4, x="fluide"), b("gres_de_rive", "Grès de rive", "strates", "#a07040", "#d8a868", h=.8, s="sable"),
  b("roche_ile", "Roche-île", "plaques", "#5a4a3c", "#94785c", h=1.5), P("roseau_de_sable", "Roseau de sable", "herbes", "#8a7a3a", "#e0d080")],
  ("mer_de_sable", .7), "#f0d8a8", "#e0c088", 1.5, 38, {"N2": 80, "CO2": 6, "O2": 10}, "poussiere",
  "Une mer, avec des vagues et des rivages, mais c'est du sable.", "Qui s'arrête s'enfonce.", "Courez d'une roche-île à l'autre. Pris au piège, sautez sans cesse, ou lancez un câble.", "roche_ile",
  [("rocher", "roche_ile", "", 3), ("touffes", "roseau_de_sable", "", 6)])
w("kepler_452_b", "Kepler-452 b", "Les collines aimantées", "magnetite", [
  b("terre_ferreuse", "Terre ferreuse", "mousse", "#5a4038", "#907060", s="terre", h=.6), b("magnetite", "Magnétite", "facettes", "#1c1c22", "#5a5a68", h=2.5, x="aimant", s="metal"),
  b("limaille", "Limaille", "fibres", "#30303a", "#8888a0", s="metal", h=.6), P("herbe_limaille", "Herbe-limaille", "herbes", "#3a3a48", "#a0a0b8")],
  ("aiguilles", .9), "#c8c0b0", "#a8a098", 1.6, 9, {"N2": 80, "CO2": 5, "O2": 12}, "limaille",
  "Les boussoles tournent, et les collines ont faim de fer.", "Le fer que vous portez vous traîne vers la magnétite, et la carte ne marche plus.", "Laissez armures et outils en fer à la navette. Le cuivre, l'or et les combinaisons ne craignent rien.", "magnetite",
  [("aiguille", "magnetite", "limaille", 5), ("touffes", "herbe_limaille", "", 2), ("rocher", "magnetite", "", 8)])
w("cancri_55_e", "55 Cancri e", "Le monde de carbone", "carbone", [
  b("graphite", "Graphite", "strates", "#26262c", "#505058", h=.8, x="graphite"), b("suie_tassee", "Suie tassée", "sable", "#141418", "#303038", s="sable", h=.5),
  b("pointe_de_graphite", "Pointe de graphite", "fibres", "#30303a", "#7a7a88", h=1, x="pointe"), b("fulgurite", "Fulgurite de diamant", "facettes", "#3a8aa8", "#f0ffff", l=12, h=1.5, d="minecraft:diamond", s="verre"), P("filament", "Filament de carbone", "herbes", "#1c1c22", "#6a6a80")],
  ("aiguilles", 1), "#2a1c28", "#3a2430", 2.2, 120, {"CO": 40, "N2": 20}, "suie",
  "Une planète en charbon sous un orage permanent. Vous voyez où cela mène.", "La foudre tombe toutes les trente secondes, sur le point le plus haut.", "Plantez une pointe de graphite et éloignez-vous : là où l'éclair frappe, le charbon devient diamant.", "fulgurite",
  [("aiguille", "pointe_de_graphite", "", 5), ("touffes", "filament", "", 4), ("rocher", "graphite", "", 7)])
w("wasp_12_b", "WASP-12 b", "L'arrachement", "arrachement", [
  b("croute_arrachee", "Croûte arrachée", "craquele", "#6a2a38", "#ff7a50", h=.8, l=2), b("roche_etiree", "Roche étirée", "colonnes", "#4a2030", "#a04a58", h=1.2),
  b("crampon_naturel", "Crampon naturel", "yeux", "#3a2a40", "#c090ff", x="crampon", h=3, l=6), P("larme_montante", "Larme montante", "cristaux", "#a03a50", "#ffc0a0", l=7)],
  ("iles", .8), "#e06048", "#c04a40", .9, 140, {"H2": 60, "CO": 8}, "montant",
  "L'étoile mange la planète. De temps en temps, elle prend une bouchée.", "Pendant l'arrachement, il n'y a plus de poids et tout monte vers le ciel.", "Accrochez-vous à un crampon naturel, ou à un câble SAFELINE, avant la fin du compte à rebours.", "crampon_naturel",
  [("semis", "crampon_naturel", "", 4), ("arche", "roche_etiree", "", 10), ("touffes", "larme_montante", "", 4)])
w("gj_1214_b", "GJ 1214 b", "La vapeur", "vapeur", [
  b("roche_suintante", "Roche suintante", "bulles", "#4a5a5a", "#80a0a0", h=1), b("galet_noir", "Galet noir", "taches", "#26302f", "#4a5a58", h=.8, s="terre"),
  b("pierre_d_echo", "Pierre d'écho", "anneaux", "#2a5a6a", "#a0f0ff", x="echo", l=4, h=1.5), P("oreille_de_roche", "Oreille de roche", "cloche", "#3a5a50", "#b0e8d0")],
  ("arches", .8), "#b8c8c8", "#a8b8b8", .9, 90, {"H2O": 280, "N2": 20}, "vapeur",
  "Une étuve sans horizon : on y voit à dix pas.", "On se perd avant de se fatiguer, et ce qui vit ici vous entend.", "Accroupissez-vous d'un coup : votre sonar dessine ce qui vit alentour. Les pierres d'écho portent quatre fois plus loin.", "pierre_d_echo",
  [("semis", "pierre_d_echo", "", 7), ("arche", "roche_suintante", "", 9), ("touffes", "oreille_de_roche", "", 3)], ("water", 72))

# ---- formes de vie : id, nom, mondes, maillage, couleur, taille, vie, vitesse, conduite, ce qu'on en sait (vu, observé)
F = []
def f(id, nom, monde, corps, teinte, taille, vie, vitesse, conduite, vu, observe): F.append(dict(id=id, nom=nom, monde=monde, corps=corps, teinte=teinte, taille=taille, vie=vie, vitesse=vitesse, conduite=conduite, vu=vu, observe=observe))
f("marcheur_sourd", "Marcheur sourd", "mars", "tortue", "#b0603a", 1.0, 30, .12, "paisible", "Un rocher qui a changé de place depuis hier.", "Il n'a pas d'ouïe : il vous sent marcher. Immobile, vous n'existez pas.")
f("coureur_du_matin", "Coureur du matin", "proxima_b", "coureur", "#e8a070", 1.0, 14, .34, "craintif", "Deux pattes, un bec, et toujours pressé.", "Il suit le terminateur toute sa vie sans jamais voir la nuit.")
f("traqueur_d_ombre", "Traqueur d'ombre", "ross_128_b", "traqueur", "#2a3a50", 1.1, 26, .30, "chasseur_nuit", "Quatre pattes trop longues, et pas d'yeux qu'on voie.", "La lumière lui fait mal : une lampe suffit à le tenir à distance.")
f("meduse_lanterne", "Méduse-lanterne", "ross_128_b", "meduse", "#50e0ff", .9, 8, .06, "flotteur", "Une cloche de lumière qui dérive entre les troncs.", "Elle s'éteint quand un traqueur approche. Regardez-les : ce sont vos sentinelles.")
f("cloporte_de_tourbe", "Cloporte de tourbe", "teegarden_b", "cloporte", "#b87848", .8, 16, .14, "paisible", "Une armure à quatorze plaques qui broute le champignon.", "En boule, rien ne l'entame. Il sème des spores dans chaque creux.")
f("lievre_de_sel", "Lièvre de sel", "gliese_581c", "coureur", "#f0e4d8", .7, 8, .38, "craintif", "Blanc sur blanc, et déjà parti.", "Il se couche dix secondes avant l'éclat : faites comme lui.")
f("salamandre_de_croute", "Salamandre de croûte", "trappist_1b", "cloporte", "#ff7a30", .7, 18, .20, "paisible", "Elle court sur la croûte sans la casser.", "Ses pattes répartissent son poids sur six coussinets. Où elle passe, vous passez accroupi.")
f("bal_masque", "Danseuse de cendre", "trappist_1e", "echassier", "#c0b8d8", 1.0, 20, .18, "paisible", "Trois pattes fines, un masque pâle.", "À minuit, elles se rassemblent et tournent. Personne ne sait pourquoi.")
f("raie_des_neiges", "Raie des neiges", "trappist_1g", "raie", "#c8e4ff", 1.0, 16, .16, "volant", "Elle plane sur le souffle des geysers.", "Elle attend au-dessus de l'évent dix secondes avant qu'il ne parte.")
f("lanterne_des_fonds", "Lanterne des fonds", "lhs_1140_b", "poisson", "#50c8b0", .9, 12, .5, "nageur", "Une lumière, puis des dents.", "Elle dort dans les bulles d'oxygène : suivez-la pour en trouver.")
f("baleine_plate", "Baleine plate", "lhs_1140_b", "raie", "#3a6a90", 2.6, 80, .12, "volant", "Elle sort de l'eau et ne retombe pas tout de suite.", "Elle avale les embruns. Sa voix porte à des kilomètres.")
f("jardinier", "Jardinier", "toi_700_d", "echassier", "#d05070", 1.1, 24, .22, "paisible", "Il marche entre les gueules, et elles s'écartent.", "Il leur apporte à manger. Ne le suivez pas de trop près.")
f("nageuse_de_gaz", "Nageuse de gaz", "k2_18_b", "meduse", "#a8c0ff", 1.8, 12, .06, "flotteur", "Un ballon vivant gonflé d'hydrogène.", "Elle éclate à la moindre flamme. Tout ce qui l'entoure aussi.")
f("faucheur_de_nuages", "Faucheur de nuages", "hd_188753_ab", "raie", "#ffb870", 1.5, 26, .22, "volant", "Une aile sans corps, tranchante sur les bords.", "Il replie ses ailes juste avant la pluie de verre.")
f("mastodonte", "Mastodonte de Kepler", "kepler_442b", "brouteur", "#a08850", 2.0, 90, .12, "troupeau", "Six tonnes, six pattes, et le pas léger.", "Le troupeau charge au bruit, jamais à la vue. Le plus vieux marche derrière.")
f("tique_doree", "Tique dorée", "kepler_442b", "cloporte", "#e8c050", .5, 8, .18, "craintif", "Elle voyage sur le dos des mastodontes.", "Sa piqûre transmet la fièvre de Kepler. Vérifiez vos bottes.")
f("tortue_de_scorie", "Tortue de scorie", "mercure", "tortue", "#8a8078", 1.2, 40, .06, "paisible", "Elle porte son ombre avec elle.", "Tenez-vous derrière elle le jour : elle avance d'un bloc toutes les dix secondes.")
f("voilier_d_acide", "Voilier d'acide", "venus", "raie", "#f0d060", 1.2, 18, .2, "volant", "Il ne se pose jamais.", "Il vit entre les îles et le sol, à l'altitude exacte où l'on peut respirer sous masque.")
f("sauteur_de_maree", "Sauteur de marée", "gliese_667_cc", "coureur", "#e08898", .9, 12, .28, "craintif", "Il saute toujours au même moment que les autres.", "Il attend la marée basse. S'il se couche, la gravité monte.")
f("scarabee_dynamo", "Scarabée-dynamo", "tau_ceti_e", "cloporte", "#f0b050", .9, 18, .18, "etincelle", "Sa carapace crépite.", "Il se charge comme vous, et se vide sur le premier venu.")
f("anticorps", "Anticorps", "tau_ceti_f", "globule", "#fff0e0", .9, 14, .26, "hostile", "Une boule pâle hérissée de griffes, qui roule droit sur vous.", "Il ne vit qu'une minute. Le sol les fabrique quand on le blesse.")
f("cerf_volant", "Cerf-volant des gorges", "wolf_1061_c", "raie", "#f0a878", .9, 12, .24, "volant", "Il ne bat jamais des ailes.", "Quand il descend se coller à la roche, comptez jusqu'à quatre : la rafale arrive.")
f("puce_tambour", "Puce-tambour", "gliese_1061_d", "globule", "#e09070", .7, 10, .24, "bondisseur", "Une boule qui rebondit en rythme.", "Elle retombe toujours en mesure. Suivez-la, elle connaît le chemin.")
f("heron_bleu", "Héron bleu", "luyten_b", "echassier", "#4a9ae0", 1.3, 22, .18, "paisible", "Trois pattes dans une eau qui tuerait n'importe qui.", "Ses os sont en plomb. Il se tient là où la dose est la plus faible.")
f("gardien_de_stele", "Gardien de pyrite", "kepler_186_f", "tortue", "#8a7a48", 1.3, 46, .14, "gardien", "Un bloc de pyrite qui se lève.", "Il ne se réveille que si l'on se trompe, et se rendort dès qu'on s'éloigne.")
f("glisseur_vert", "Glisseur vert", "kepler_62_e", "poisson", "#80d870", 1.0, 14, .5, "nageur", "Il passe sous les tapis et les soulève.", "Là où il fait surface, le tapis tiendra une seconde de plus.")
f("papillon_d_hier", "Papillon d'hier", "kepler_62_f", "guepe", "#d0b0ff", .6, 6, .12, "flotteur", "On le voit toujours deux fois.", "Il vit à rebours : il finit chrysalide.")
f("ouvriere", "Ouvrière", "kepler_1649_c", "guepe", "#e8b830", .9, 12, .30, "ruche", "Six pattes, quatre ailes, une seule idée.", "Elle ne pique que ceux qui sentent la peur, c'est-à-dire tout le monde sauf la famille.")
f("nageur_des_dunes", "Nageur des dunes", "kepler_22_b", "poisson", "#e0b070", 1.6, 30, .4, "sable", "Une nageoire coupe la dune, puis plus rien.", "Il suit les vibrations. Sur une roche-île, il vous oublie.")
f("belier_de_fer", "Bélier de fer", "kepler_452_b", "brouteur", "#6a6a80", 1.0, 34, .2, "troupeau", "Ses cornes pointent toujours vers le nord, ou ce qu'il en reste.", "Il lèche la magnétite. Ses os sont une boussole qui marche encore.")
f("crabe_diamant", "Crabe-diamant", "cancri_55_e", "cloporte", "#a0f0ff", 1.0, 40, .12, "paisible", "Il porte une fortune sur le dos.", "Il se tient sous les pointes et attend l'éclair, comme vous.")
f("larve_celeste", "Larve céleste", "wasp_12_b", "meduse", "#ff8a70", 1.2, 14, .05, "flotteur", "Elle monte, lentement, vers l'étoile.", "Elle naît au sol et meurt dans la lumière. L'arrachement est sa naissance.")
f("ecouteur", "Écouteur", "gj_1214_b", "traqueur", "#a0c0c0", 1.0, 28, .26, "ecouteur", "Pas d'yeux, deux oreilles immenses.", "Il attaque ce qui court. Marchez, et il passe à côté de vous.")
