"""Suite de donnees.py : blocs ajoutés aux trente premiers mondes, et dix mondes de plus. Genres de blocs en plus : grappe (cristaux modélisés, six faces),
touffe, liane, tapis, chute (nappe qui tombe), luisant (éclairé de partout), colonne (fût orienté)."""
import donnees as D
from donnees import b, P, w, f
K = lambda id, nom, r, c1, c2="", l=6, **o: b(id, nom, r, c1, c2, k="grappe", l=l, h=.8, s="verre", **o)
T = lambda id, nom, r, c1, c2="", **o: b(id, nom, r, c1, c2, k="touffe", h=0, s="herbe", **o)
LN = lambda id, nom, r, c1, c2="", **o: b(id, nom, r, c1, c2, k="liane", h=0, s="mousse", **o)
CH = lambda id, nom, c1, c2, l=12, **o: b(id, nom, "nappe", c1, c2, k="chute", h=.1, s="verre", l=l, **o)
TA = lambda id, nom, r, c1, c2="", **o: b(id, nom, r, c1, c2, k="tapis", h=.1, **o)
PLUS = {
 "mars": [b("sable_ride", "Sable ridé", "ondes", "#a8482a", "#d07a4a", s="sable", h=.5), b("hematite", "Hématite", "facettes", "#3c1c1e", "#a05a50", h=2), b("givre_carbonique", "Givre carbonique", "craie", "#d9c0b8", "#fff4ee", s="neige", h=.3), K("rose_de_fer", "Rose de fer", "prisme", "#5a1c18", "#ff9a70", l=3)],
 "proxima_b": [b("bois_de_cuivre", "Bois de cuivre", "ecorce", "#5a2f22", "#c07a4a", s="bois", h=1.5, k="colonne"), b("panneau_noir", "Panneau noir", "nervures", "#120f1a", "#54406a", s="mousse", h=.3), b("glace_de_nuit", "Glace de nuit", "facettes", "#24427a", "#9ac8f0", s="verre", h=.8, k="verre"), LN("fil_de_l_aube", "Fil de l'aube", "chapelet", "#5a3020", "#ffb060", l=7)],
 "ross_128_b": [b("bois_lanterne", "Bois-lanterne", "ecorce", "#101a22", "#3a5a6a", s="bois", h=1.5, k="colonne"), b("chair_lumineuse", "Chair lumineuse", "peau_claire", "#1a5a8a", "#8af0ff", s="mousse", h=.4, k="luisant", l=11), K("cristal_de_nuit", "Cristal de nuit", "prisme", "#1a3a8a", "#a0f0ff", l=9), LN("pluie_d_etoiles", "Pluie d'étoiles", "chapelet", "#1c3a5a", "#9affff", l=10), CH("chute_de_lumiere", "Chute de lumière", "#1a6a9a", "#b0ffff")],
 "teegarden_b": [b("voilette", "Voilette", "dentelle", "#c090a0", "#fff0f0", k="verre", s="laine", h=.2), b("moisissure_doree", "Moisissure dorée", "mousse", "#9a6a10", "#ffd050", s="mousse", h=.3, l=3), LN("hyphe", "Hyphe pendante", "chapelet", "#a86a50", "#ffc0e0", l=5), TA("tapis_de_spores", "Tapis de spores", "taches", "#b05a70", "#ffd0dc", s="mousse")],
 "gliese_581c": [b("halite_rose", "Halite rose", "facettes", "#d08a8a", "#ffe0d8", s="verre", h=.8), b("sel_en_plaques", "Sel en plaques", "polygones", "#d8d0c8", "#ffffff", s="verre", h=.8), K("aiguille_de_sel", "Aiguilles de sel", "prisme", "#b0a8b8", "#ffffff", l=2)],
 "trappist_1b": [b("scorie_ardente", "Scorie ardente", "veine", "#1c1416", "#ff7a20", h=1.2, l=9), K("cristal_de_soufre", "Cristal de soufre", "prisme", "#a87a10", "#fff890", l=5), CH("chute_de_feu", "Chute de feu", "#c03a0a", "#ffd060", l=15)],
 "trappist_1e": [b("bois_de_suie", "Bois de suie", "ecorce", "#201e24", "#5a5462", s="bois", h=1.5, k="colonne"), b("cendre_froide", "Cendre froide", "craie", "#6e6a78", "#a6a0b2", s="sable", h=.4), K("verre_de_bal", "Verre de bal", "prisme", "#5a6a9a", "#f0faff", l=10), TA("tapis_de_cendre", "Voile de cendre", "craie", "#5e5a68", "#8e889a", s="sable")],
 "trappist_1g": [b("glace_fissuree", "Glace fissurée", "veine", "#5c94c4", "#e0faff", s="verre", h=.8, l=4), b("neige_tassee", "Neige tassée", "ondes", "#a4c6e2", "#eef8ff", s="neige", h=.4), K("glacon_dresse", "Glaçon dressé", "prisme", "#4a88c8", "#f4ffff", l=4), CH("eau_figee", "Eau figée", "#5a9ad0", "#e8faff", l=4)],
 "lhs_1140_b": [b("nacre", "Nacre", "nacre", "#a8b8c8", "#fff0f4", s="verre", h=.8), b("corail_cerveau", "Corail-cerveau", "meandres", "#b05a80", "#ffc0d0", s="mousse", h=.6), b("corail_table", "Corail-table", "alveoles", "#2a7a9a", "#90f0e0", s="mousse", h=.6, l=3), T("anemone", "Anémone", "touffe", "#a02a60", "#ffb0d0", x="eau", l=4), K("perle_noire", "Grappe de perles", "prisme", "#3a4a6a", "#e0f0ff", l=5)],
 "toi_700_d": [b("chair_vegetale", "Chair végétale", "taches", "#7a1a30", "#ff8a80", s="mousse", h=.6), b("suc_digestif", "Suc digestif", "bulles", "#7a9a10", "#e8ff70", k="verre", s="mousse", h=.4, l=9), LN("vrille_pendante", "Vrille pendante", "chapelet", "#4a1230", "#ff90a0", l=4), T("cils", "Cils rouges", "herbes", "#6a1028", "#ffb0a0")],
 "k2_18_b": [b("glace_bulleuse", "Glace bulleuse", "bulles", "#5a7a90", "#c8e4ee", s="verre", h=.7, k="verre"), b("banquise_bleue", "Banquise bleue", "polygones", "#7a9cb0", "#cfe8f4", s="verre", h=.7), K("fleur_de_methane", "Fleur de méthane", "prisme", "#4a5aa0", "#d0e0ff", l=7)],
 "hd_188753_ab": [b("nuage_d_orage", "Nuage d'orage", "ouate", "#5a4a78", "#a890c0", s="laine", h=.4), b("nuage_clair", "Nuage clair", "ouate", "#e8c8a0", "#fffaf0", s="laine", h=.3), K("eclat_d_ambre", "Éclat d'ambre", "prisme", "#a85a1a", "#ffe8b0", l=6), CH("pluie_tombante", "Pluie de verre figée", "#5ab0c8", "#f0ffff", l=5)],
 "kepler_442b": [b("ecorce_de_tige", "Écorce de tige", "ecorce", "#2f6a2c", "#8ad068", s="bois", h=1.2, k="colonne"), b("petale_pourpre", "Pétale pourpre", "nervures", "#7a2a6a", "#ff9ae0", s="mousse", h=.2), T("herbe_haute", "Herbe haute", "herbes", "#5a7a20", "#d8f080"), LN("vrille_doree", "Vrille dorée", "chapelet", "#6a6a18", "#ffe070", l=3)],
 "mercure": [b("croute_craquelee", "Croûte craquelée", "polygones", "#4e4842", "#958a7c", h=1.2), b("coulee_d_etain", "Coulée d'étain", "metal", "#6a6e78", "#e0e6ee", s="metal", h=2), b("glace_d_ombre", "Glace d'ombre", "facettes", "#3a4a6a", "#a8c0e0", s="verre", h=.8), K("epines_d_etain", "Épines d'étain", "prisme", "#5a5e6c", "#f0f4ff", l=0)],
 "venus": [b("basalte_en_crepes", "Basalte en crêpes", "polygones", "#7a4418", "#c8843a", h=1.5), b("pyrite", "Neige de pyrite", "paillettes", "#7a6a40", "#fff0a0", s="neige", h=.4), b("ecume_rose", "Écume rose", "ouate", "#d8a080", "#ffe8d0", s="laine", h=.4), CH("chute_de_soufre", "Chute de soufre", "#b87a10", "#fff080", l=8), K("fleur_d_acide", "Fleur d'acide", "prisme", "#8a8a10", "#f8ff90", l=7)],
 "gliese_667_cc": [b("gres_raye", "Grès rayé", "strates", "#a05a48", "#f0b898", s="sable", h=.8), b("pierre_flottante", "Pierre flottante", "facettes", "#6a5a78", "#c0a8d0", h=1.2), K("cristal_de_levite", "Cristal de lévite", "prisme", "#7a3a80", "#ffd0ff", l=8), LN("fil_de_ponce", "Fil de ponce", "chapelet", "#6a4a50", "#ffc0a8", l=4)],
 "tau_ceti_e": [b("cuivre_natif", "Cuivre natif", "metal", "#8a3a1a", "#ffb070", s="metal", h=2), b("verre_foudroye", "Verre foudroyé", "facettes", "#6a5a9a", "#fff0ff", k="verre", s="verre", h=.6, l=8), K("etincelle_figee", "Étincelle figée", "prisme", "#8a6a10", "#ffffc0", l=11), b("sable_charge", "Sable chargé", "paillettes", "#b89030", "#fff8c0", s="sable", h=.5, l=3)],
 "tau_ceti_f": [b("veine", "Veine battante", "veine", "#5a1a28", "#ff5a60", s="mousse", h=.8, l=5, x="chair"), b("graisse", "Lard", "ouate", "#e0b880", "#fff4d0", s="laine", h=.5, x="chair"), T("cils_vibratiles", "Cils vibratiles", "herbes", "#8a3a48", "#ffd0c0"), LN("tendon", "Tendon", "chapelet", "#8a2a38", "#ffc0a0"), b("email", "Émail", "plaques", "#d8ccb0", "#fffdf4", h=2, s="bois")],
 "wolf_1061_c": [b("gres_ondoye", "Grès ondoyé", "ondes", "#a04a28", "#ffb888", h=.8), b("gres_creme", "Grès crème", "strates", "#d8a878", "#fff0d8", h=.8), b("orpiment", "Orpiment", "paillettes", "#a87a18", "#ffe890", h=1.2), T("chardon_des_vents", "Chardon des vents", "touffe", "#6a5030", "#f0d890")],
 "gliese_1061_d": [b("cuir_brun", "Cuir brun", "peau_claire", "#5a3424", "#a06a4a", s="laine", h=.6), b("corde", "Corde tendue", "ecorce", "#8a6a48", "#e8d0a0", s="laine", h=.6, k="colonne"), K("dent_de_quartz", "Dents de quartz", "prisme", "#a89888", "#ffffff", l=2)],
 "luyten_b": [b("bois_de_plomb", "Bois de plomb", "ecorce", "#2e343e", "#7a8494", s="metal", h=1.8, k="colonne"), b("feuille_de_plomb", "Feuille de plomb", "nervures", "#3a4654", "#98b0c4", s="mousse", h=.3), K("cristal_tcherenkov", "Cristal Tcherenkov", "prisme", "#0a3ac0", "#a0f8ff", l=13), LN("chapelet_bleu", "Chapelet bleu", "chapelet", "#1a3a6a", "#70e0ff", l=9), CH("eau_bleue", "Eau bleue", "#0a50d0", "#a0f0ff", l=13)],
 "kepler_186_f": [b("dalle_gravee", "Pyrite striée", "metal", "#4a4432", "#b0a070", h=2), b("ligne_de_lumiere", "Veine de lumière", "veine", "#4a3a10", "#ffe890", h=4, k="luisant", l=12), b("bronze_ancien", "Pyrite dorée", "metal", "#6a5a20", "#e0c870", s="metal", h=3)],
 "kepler_62_e": [b("fibre_verte", "Fibre verte", "ecorce", "#1e4a30", "#70c088", s="bois", h=1, k="colonne"), b("feuille_flottante", "Feuille flottante", "nervures", "#1a6a48", "#90e8a0", s="mousse", h=.4), T("roseau_bleu", "Roseau bleu", "herbes", "#1a5a5a", "#a0f0c8"), LN("lentille", "Lentilles pendantes", "chapelet", "#2a6a3a", "#d0ff90", l=4), P("lotus", "Lotus", "fleur", "#a03a70", "#ffe0f0", l=6)],
 "kepler_62_f": [b("pierre_de_cadran", "Pierre à cernes", "anneaux", "#5a5880", "#b0acd8", h=1.5), b("laiton_celeste", "Chalcopyrite", "metal", "#7a5a20", "#ffe8a0", s="metal", h=3), K("eclat_d_instant", "Éclat d'instant", "prisme", "#5a3ac0", "#f8e8ff", l=10), CH("sable_qui_tombe", "Sable qui tombe", "#7a70c0", "#f0e8ff", l=7), T("herbe_arretee", "Herbe arrêtée", "herbes", "#4a4878", "#d0ccff")],
 "kepler_1649_c": [b("cire_doree", "Cire dorée", "alveoles", "#b8801c", "#ffe080", s="bois", h=.6, x="cire"), b("miel_clair", "Miel clair", "bulles", "#c87a10", "#ffe880", k="verre", s="mousse", h=.5, l=9), LN("goutte_de_miel", "Fil de miel", "chapelet", "#a85a08", "#ffd860", l=8), CH("coulee_de_miel", "Coulée de miel", "#b86a08", "#ffe070", l=9)],
 "kepler_22_b": [b("sable_mouille", "Sable mouillé", "ondes", "#8a5c34", "#c89a64", s="sable", h=.5), b("gres_rouge", "Grès rouge", "strates", "#8a3a22", "#d8784a", h=.8), K("rose_des_sables", "Rose des sables", "prisme", "#a87848", "#fff0d0", l=0)],
 "kepler_452_b": [b("ferrofluide", "Ferrofluide figé", "metal", "#08080c", "#5a5a74", s="metal", h=3), b("fer_pur", "Fer natif", "metal", "#5a5c66", "#e0e4f0", s="metal", h=2.5), K("aiguille_de_magnetite", "Aiguilles de magnétite", "prisme", "#0c0c14", "#9a9ac0", l=0), T("limaille_dressee", "Limaille dressée", "touffe", "#1c1c28", "#a8a8d0")],
 "cancri_55_e": [b("graphite_feuillete", "Graphite feuilleté", "ondes", "#1c1c22", "#5c5c6a", h=.8, x="graphite"), b("anthracite", "Anthracite", "facettes", "#0c0c12", "#3c3c50", h=1), K("diamant_brut", "Diamant brut", "prisme", "#4a9ac0", "#ffffff", l=12), b("braise_eternelle", "Braise éternelle", "veine", "#120e10", "#ff5a20", h=.8, l=8)],
 "wasp_12_b": [b("roche_en_fuite", "Roche en fuite", "ecorce", "#3a1426", "#d05a50", h=1.2), b("plasma_fige", "Plasma figé", "veine", "#5a1430", "#ffc070", h=.8, l=11), K("larme_de_feu", "Larme de feu", "prisme", "#a01c30", "#ffe0a0", l=10), CH("sang_montant", "Nappe montante", "#b02a30", "#ffd090", l=11)],
 "gj_1214_b": [b("mousse_de_vapeur", "Mousse de vapeur", "mousse", "#2a5a50", "#90d0b0", s="mousse", h=.4), b("concretion", "Concrétion", "meandres", "#6a8a88", "#d0ece4", h=1), K("cristal_de_vapeur", "Cristal de vapeur", "prisme", "#2a7a88", "#d8ffff", l=6), CH("cascade_chaude", "Cascade chaude", "#7ab0b0", "#f0ffff", l=3)],
}
for m in D.W: m["blocs"] += PLUS.get(m["id"], [])

# ---------------------------------------------------------------- dix mondes de plus
w("alpha_centauri", "Alpha Centauri Ab", "Terre promise", "paix", [
  b("mousse_verdoyante", "Mousse verdoyante", "mousse", "#4a8a3c", "#a8e070", s="mousse", h=.5), b("pierre_d_alpha", "Pierre d'Alpha", "strates", "#7a7c80", "#c0c4c4"),
  b("bois_d_eden", "Bois d'Éden", "ecorce", "#4a3a30", "#a8866a", s="bois", h=1.5, k="colonne"), b("feuillage_d_eden", "Feuillage d'Éden", "nervures", "#3a7a50", "#b0f090", s="mousse", h=.2),
  K("prisme_d_alpha", "Prisme d'Alpha", "prisme", "#7a5ac0", "#fff0ff", l=9), P("fleur_d_alpha", "Fleur d'Alpha", "fleur", "#5a5ab0", "#fff0c0", l=5), LN("liane_d_alpha", "Liane d'Alpha", "chapelet", "#2a7a78", "#ffd890", l=7), CH("chute_claire", "Chute claire", "#5ab0e8", "#f4ffff", l=4), b("mousse_des_songes", "Mousse des songes", "mousse", "#12304a", "#58e8ff", s="mousse", h=.4, x="lueur"), b("calcaire_d_alpha", "Calcaire d'Alpha", "strates", "#8c8674", "#dcd4bc", h=1.2), CH("chute_lumineuse", "Chute lumineuse", "#2a6ae0", "#c8f8ff", l=11)],
  ("collines", .5), "#78b8f0", "#c8e4f6", 1.02, 17, {"N2": 78, "O2": 21, "CO2": .05}, "pollen",
  "De l'air, de l'eau, des montagnes qui flottent, et rien qui vous en veuille. La nuit venue, tout ce qui pousse s'allume.", "Aucun. C'est le seul monde du voyage dont on peut dire cela.", "Retirez votre casque. Vous êtes arrivés.", "prisme_d_alpha",
  [("touffes", "fleur_d_alpha", "", 4)], ("water", 74), "Deux soleils : le second fait une étoile de midi en plein jour.")
w("toi_700_e", "TOI-700 e", "La meute", "meute", [
  b("herbe_d_or", "Herbe d'or", "mousse", "#a87a1c", "#f4d060", s="herbe", h=.6), b("roche_sanguine", "Roche sanguine", "strates", "#6a3028", "#b86a50"),
  b("bois_cramoisi", "Bois cramoisi", "ecorce", "#4a1a1c", "#a04a40", s="bois", h=1.5, k="colonne"), b("feuillage_cramoisi", "Feuillage cramoisi", "nervures", "#8a1c20", "#ff8a50", s="mousse", h=.2), b("craie_du_guet", "Craie du guet", "plaques", "#b8b0a0", "#fffaf0", h=1.2),
  T("epi_d_or", "Épi d'or", "herbes", "#9a6a14", "#ffe890"), P("fleur_de_guet", "Fleur de guet", "fleur", "#8a2a20", "#fff0a0", l=8, x="guet"), LN("liane_cramoisie", "Liane cramoisie", "chapelet", "#5a1a1c", "#ffb070", l=4)],
  ("collines", .6), "#f0b878", "#e8c08a", .98, 21, {"N2": 78, "O2": 20, "CO2": .3}, "pollen",
  "Un air parfait, une terre grasse, une rivière à chaque vallon. Et la nuit, des pas tout autour du feu.", "La meute vous flaire, vous encercle, et rien de ce que vous portez ne l'arrête.", "Dormez en hauteur, sur les tours de craie. Une fleur de guet allumée les tient à distance ; ne courez jamais.", "fleur_de_guet",
  [("touffes", "epi_d_or", "", 0), ("touffes", "fleur_de_guet", "", 7)], ("water", 72))
w("teegarden_c", "Teegarden c", "Le rideau du ciel", "aurore", [
  b("glace_d_obsidienne", "Glace d'obsidienne", "miroir_noir", "#0a1020", "#3a5a80", s="verre", h=1), b("roche_polaire", "Roche polaire", "strates", "#1a2436", "#40587a"),
  b("voile_vert", "Voile vert", "rideau", "#1a8a5a", "#b0ffd0", k="verre", s="verre", h=.1, l=11, x="voile"), b("voile_violet", "Voile violet", "rideau", "#6a2ab0", "#f0c0ff", k="verre", s="verre", h=.1, l=10, x="voile"), b("neige_electrique", "Neige électrique", "paillettes", "#8ab0d8", "#f8ffff", s="neige", h=.3),
  K("cristal_boreal", "Cristal boréal", "prisme", "#1a7a6a", "#d0ffe8", l=12), T("plume_boreale", "Plume boréale", "touffe", "#2a6a9a", "#c0ffee", l=5)],
  ("plaines", .3), "#081018", "#122036", .9, -92, {"N2": 30, "CO2": 2}, "neige",
  "Ici le ciel touche le sol : les aurores descendent jusqu'à la glace et restent plantées comme des rideaux.", "Quand le rideau balaie la plaine, il boit les batteries : lampe, combinaison, tout s'éteint.", "Mettez-vous sous un toit de pierre pendant l'orage. Entre deux orages, le cœur d'un voile recharge ce que l'orage a pris.", "cristal_boreal",
  [("touffes", "plume_boreale", "", 4)], nuit=True)
w("cancri_55_f", "Lune de 55 Cancri f", "Les bulles", "bulles_d_air", [
  b("talc_gris", "Talc gris", "craie", "#8a7e86", "#d0c4c8", s="sable", h=.5), b("roche_de_lune", "Roche de lune", "strates", "#5a5260", "#94889a"),
  b("coque_irisee", "Coque irisée", "pellicule", "#a0a8e0", "#ffe8ff", k="verre", s="verre", h=2, x="coque"), b("coque_azur", "Coque azur", "pellicule", "#70c0e0", "#f0ffff", k="verre", s="verre", h=2, x="coque"), b("coque_rose", "Coque rose", "pellicule", "#e090c0", "#fff0f0", k="verre", s="verre", h=2, x="coque"),
  b("humus_de_bulle", "Humus de bulle", "mousse", "#2a6a4a", "#80e0a0", s="terre", h=.5), P("ombelle", "Ombelle", "cloche", "#3a8a70", "#ffe0ff", l=8), LN("fil_de_rosee", "Fil de rosée", "chapelet", "#2a7a6a", "#e0ffff", l=7), K("goutte_de_verre", "Gouttes de verre", "prisme", "#7a70c0", "#ffffff", l=7)],
  ("crateres", .5), "#1c1826", "#2e2838", .21, -46, {"CO2": .02}, "",
  "Un désert sans air, et posées dessus, des bulles de verre avec chacune son jardin.", "Hors des bulles, il n'y a rien à respirer. Dedans, l'air est bon, mais il n'y en a que pour quelques-uns.", "Allez de bulle en bulle. Traverser une coque ne la casse pas : elle se referme derrière vous.", "coque_irisee",
  [("touffes", "ombelle", "", 5)])
w("lhs_1140_c", "LHS 1140 c", "Le feu bleu", "gaz", [
  b("croute_noire", "Croûte noire", "polygones", "#121318", "#3a3c48", h=1.2), b("basalte_bleui", "Basalte bleui", "colonnes", "#1a1e2c", "#3e4a68", h=1.5),
  b("flamme_bleue", "Flamme bleue", "veine", "#0c1430", "#50b0ff", h=.8, k="luisant", l=13), b("soufre_vif", "Soufre vif", "taches", "#c8a010", "#fff880", h=.8, l=3), b("soufre_rouge", "Soufre rouge", "facettes", "#8a2a10", "#ffa040", h=.8),
  K("aiguilles_de_soufre", "Aiguilles de soufre", "prisme", "#b08a10", "#ffffa0", l=5), CH("cascade_bleue", "Cascade de feu bleu", "#0a40e0", "#c0f0ff", l=15), T("fumerolle", "Fumerolle", "touffe", "#5a5a20", "#fff0a0", l=3)],
  ("canyons", .8), "#10131e", "#1c2030", 1.47, 166, {"CO2": 60, "SO2": 24, "N2": 30}, "braises",
  "Le soufre y brûle sans fumée, en bleu. De loin, on dirait une ville la nuit.", "Un gaz plus lourd que l'air remplit les creux, monte, redescend. Dedans, on s'endort en trois respirations.", "Restez au-dessus de la nappe. Quand la jauge monte, montez aussi : elle redescend toujours.", "aiguilles_de_soufre",
  [("touffes", "fumerolle", "", 4)], ("lava", 58), nuit=True)
w("wolf_1061_d", "Wolf 1061 d", "L'anneau tombé", "debris", [
  b("poudre_d_anneau", "Poudre d'anneau", "craie", "#8a8478", "#d8d0c0", s="sable", h=.5), b("roche_d_anneau", "Roche d'anneau", "strates", "#54504c", "#a09888", h=1.2),
  b("glace_d_anneau", "Glace d'anneau", "facettes", "#7a9ab8", "#f0faff", s="verre", h=.8), b("metal_meteorique", "Métal météorique", "metal", "#4a4640", "#d8ccb8", s="metal", h=2.5), b("impact_vitrifie", "Impact vitrifié", "veine", "#2a2420", "#ffb060", h=1, l=6),
  K("eclat_d_anneau", "Éclats d'anneau", "prisme", "#8a7a60", "#ffffff", l=6), T("poussiere_dressee", "Poussière dressée", "touffe", "#7a7468", "#f0e8d8")],
  ("crateres", .9), "#a8a090", "#b8ae98", 1.3, -71, {"CO2": 9, "N2": 14}, "poussiere",
  "La planète avait un anneau. Il est tombé. Des arches de pierre hautes comme des montagnes en sont restées debout.", "Il en tombe encore : une pluie de blocs, annoncée par une traînée dans le ciel.", "Sous un arc, ou sous trois blocs de pierre, on ne risque rien. Après l'averse, les cratères neufs sont pleins de métal.", "metal_meteorique",
  [("touffes", "poussiere_dressee", "", 5)])
w("gliese_1061_c", "Gliese 1061 c", "Le temps de l'ambre", "resine", [
  b("litiere_fossile", "Litière fossile", "fibres", "#5a3a1a", "#b07a38", s="terre", h=.6), b("bois_petrifie", "Bois pétrifié", "ecorce", "#4a3828", "#9a7a58", h=1.5, k="colonne"),
  b("ambre", "Ambre", "bulles", "#b85a08", "#ffc850", k="verre", s="verre", h=.8, l=5, x="ambre"), b("ambre_rouge", "Ambre rouge", "bulles", "#8a2408", "#ff9040", k="verre", s="verre", h=.8, l=4, x="ambre"), b("resine", "Résine fraîche", "ondes", "#c87a10", "#ffe890", s="mousse", h=.4, l=6, x="resine"),
  K("larme_d_ambre", "Larmes d'ambre", "prisme", "#a84a08", "#fff0a0", l=8), LN("fil_de_resine", "Fil de résine", "chapelet", "#8a4a08", "#ffd870", l=8), CH("coulee_d_ambre", "Coulée d'ambre", "#b86008", "#ffe080", l=9)],
  ("collines", .7), "#e8b060", "#d89a48", 1.1, 34, {"N2": 74, "O2": 11, "CO2": 6}, "pollen",
  "Une forêt entière prise dans la résine, il y a si longtemps que plus rien n'y bouge. Sauf la résine.", "Elle coule encore, lentement. Qui s'attarde sous les arbres est pris, recouvert, gardé.", "Ne vous arrêtez pas sous ce qui goutte. Un équipier pris dans l'ambre se libère à la pioche, et vite.", "larme_d_ambre",
  [("semis", "resine", "", 4)])
w("kepler_1649_b", "Kepler-1649 b", "La verrerie", "fournaise", [
  b("sable_vitreux", "Sable vitreux", "paillettes", "#c89858", "#fff0c0", s="sable", h=.5), b("gres_cuit", "Grès cuit", "strates", "#7a3a20", "#d08050"),
  b("verre_souffle", "Verre soufflé", "facettes", "#1a8a9a", "#c0ffe8", k="verre", s="verre", h=.8), b("verre_de_feu", "Verre de feu", "facettes", "#b03010", "#ffe070", k="verre", s="verre", h=.8, l=7), b("verre_pourpre", "Verre pourpre", "facettes", "#6a1a6a", "#ffb0f0", k="verre", s="verre", h=.8), b("verre_en_fusion", "Verre en fusion", "veine", "#6a1a08", "#ffd060", h=.6, l=13, x="fusion"),
  K("larme_batavique", "Larmes de verre", "prisme", "#2a6ab0", "#ffffff", l=8), CH("chute_de_verre", "Chute de verre", "#d05a10", "#fff0b0", l=14)],
  ("dunes", 1.), "#ffe0b0", "#ffc888", 1.17, 412, {"CO2": 900, "N2": 40}, "braises",
  "Des dunes que le soleil a fondues, soufflées, figées en rouleaux de toutes les couleurs.", "Quatre cents degrés : même la meilleure combinaison s'use à vue d'œil. On y va pour des minutes, pas pour des heures.", "Comptez votre intégrité, pas votre oxygène. L'ombre des vagues de verre divise l'usure par trois.", "larme_batavique",
  [("semis", "verre_en_fusion", "", 8)])
w("trappist_1f", "TRAPPIST-1 f", "La nef de glace", "nef", [
  b("plancher_de_givre", "Plancher de givre", "craie", "#90b4d4", "#f0faff", s="neige", h=.4), b("glace_de_nef", "Glace de nef", "facettes", "#2a5a9a", "#80c0f0", s="verre", h=1),
  b("vitrail_de_glace", "Vitrail de glace", "facettes", "#3a8ad0", "#e0ffff", k="verre", s="verre", h=.6, l=4), b("glace_profonde", "Glace profonde", "facettes", "#0c2250", "#3a6ab0", s="verre", h=1.2), b("sel_marin", "Sel marin", "polygones", "#a8c8d8", "#ffffff", s="verre", h=.6),
  K("chandelle", "Chandelles de glace", "prisme", "#2a7ad0", "#f0ffff", l=9), LN("fil_de_givre", "Fil de givre", "chapelet", "#5a9ad8", "#ffffff", l=6), T("algue_de_verre", "Algue de verre", "herbes", "#1a5aa0", "#b0f0ff", l=4, x="eau")],
  ("cathedrale", 1.), "#a8d0f0", "#6a9ac8", .93, -54, {"N2": 60, "CO2": 6, "O2": 9}, "neige",
  "La planète est fermée par un toit de glace. Dessous, une nef de soixante mètres, où le jour tombe en colonnes.", "La voûte écoute. Trop de bruit, et ses aiguilles tombent.", "Marchez, ne courez pas ; creusez loin des lustres. Si la glace chante, collez-vous à un pilier.", "chandelle",
  [("touffes", "algue_de_verre", "", 4)], ("water", 74))
w("kepler_186_d", "Kepler-186 d", "Le cimetière des géants", "sommeil", [
  b("poudre_d_os", "Poudre d'os", "craie", "#b8ac94", "#f4ecd8", s="sable", h=.5), b("craie_grise", "Craie grise", "strates", "#7c7668", "#bcb4a0"),
  b("os_geant", "Os géant", "ecorce", "#a89878", "#f8f0dc", s="bois", h=2, k="colonne"), b("moelle", "Moelle luisante", "bulles", "#6a4a8a", "#e8b0ff", s="mousse", h=.6, l=9), b("mousse_des_morts", "Mousse des morts", "mousse", "#4a5a48", "#98a880", s="mousse", h=.4),
  K("cristal_de_moelle", "Cristal de moelle", "prisme", "#5a3a8a", "#ffe0ff", l=9), P("fleur_de_veille", "Fleur de veille", "cloche", "#6a5a7a", "#f8d8ff", l=7, x="veille")],
  ("dunes", .5), "#c8bca0", "#b8ac90", .9, -12, {"N2": 66, "CO2": 7, "O2": 5}, "cendres",
  "Des squelettes longs de deux cents mètres, couchés du même côté, comme s'ils regardaient la même chose.", "Leurs os chantent, très bas. Celui qui se tait assez longtemps finit par s'endormir debout.", "Parlez. À la radio, à voix haute, à n'importe qui. Le silence endort, une voix réveille tout le monde à vingt blocs.", "cristal_de_moelle",
  [("touffes", "fleur_de_veille", "", 5)])

# ---------------------------------------------------------------- ce que font les chutes quand on passe au travers
FEU, ONDE = {"chute_de_feu", "cascade_bleue", "chute_de_verre", "sang_montant"}, {"chute_claire", "eau_bleue", "cascade_chaude", "chute_de_lumiere"}
for _w in D.W:
    for _b in _w["blocs"]:
        if _b[0] in FEU: _b[5]["x"] = "feu"
        elif _b[0] in ONDE: _b[5]["x"] = "onde"

# ---------------------------------------------------------------- la vie suit les mondes vivants : là où rien ne vit, rien ne marche
from donnees import F, f as _f
_E = {q["id"]: q for q in F}
def va(id, monde, nom, vu, observe, **k): _E[id].update(monde=monde, nom=nom, vu=vu, observe=observe, **k)
va("marcheur_sourd", "kepler_22_b", "Marcheur sourd", "Un rocher qui a changé de place depuis hier.", "Il n'a pas d'ouïe : il vous sent marcher. Il va d'île en île, et ses traces sont le seul chemin sûr.")
va("lievre_de_sel", "toi_700_e", "Lièvre des craies", "Blanc sur la craie, et déjà parti.", "Il se couche une minute avant que la meute ne sorte : quand il n'y a plus de lièvres, rentrez.")
va("salamandre_de_croute", "gj_1214_b", "Salamandre des sources", "Elle traverse l'eau bouillante comme une flaque.", "Ses six coussinets ne font aucun bruit : là où elle passe, l'Écouteur n'entend rien.")
va("bal_masque", "trappist_1e", "Danseuse de cendre", "Trois pattes fines, un masque pâle, et rien dessous.", "Ce n'est pas vivant : la cendre se lève à minuit, danse, et retombe. Personne ne sait pourquoi.")
va("raie_des_neiges", "k2_18_b", "Raie de banquise", "Elle glisse d'une plaque à l'autre sans une ride.", "Elle se pose toujours sur la glace la plus épaisse. Suivez-la pour traverser.")
va("faucheur_de_nuages", "proxima_b", "Faucheur du terminateur", "Une aile sans corps, tranchante sur les bords.", "Il replie ses ailes vingt secondes avant l'éruption : c'est l'alarme la plus fiable de la planète.")
va("tortue_de_scorie", "luyten_b", "Tortue de plomb", "Elle porte son abri sur le dos.", "Sa carapace arrête les radiations. À moins de trois pas d'elle, votre dose ne monte plus.")
va("voilier_d_acide", "kepler_62_e", "Voilier des lentilles", "Il ne se pose jamais.", "Il tourne au-dessus des tapis qui vont tenir. Là où il n'y en a pas, il n'y a pas de sol.")
va("sauteur_de_maree", "alpha_centauri", "Sauteur des prés", "Il saute toujours au même moment que les autres.", "Il ne fuit personne : ici, rien n'a jamais couru après lui.", conduite="paisible")
va("scarabee_dynamo", "ross_128_b", "Scarabée-dynamo", "Sa carapace crépite dans le noir.", "Il se charge toute la nuit et se vide sur le premier venu. Les traqueurs l'évitent.")
va("cerf_volant", "alpha_centauri", "Cerf-volant des vallées", "Il ne bat jamais des ailes.", "Il suit les rivières à hauteur d'arbre. On raconte qu'il a reconnu le Meridian.")
va("puce_tambour", "teegarden_b", "Puce-tambour", "Une boule qui rebondit de chapeau en chapeau.", "Elle ne retombe jamais sur une vesse-de-loup. Suivez-la, elle connaît le chemin.")
va("belier_de_fer", "toi_700_e", "Bélier des tours", "Ses cornes pointent toujours vers le nord.", "Le troupeau dort debout, en haut des tours de craie. Il a une bonne raison.")
va("crabe_diamant", "lhs_1140_b", "Crabe-diamant", "Il porte une fortune sur le dos.", "Il campe sur les évents d'oxygène : un éclat au fond de l'eau, et vous pouvez respirer.")
va("larve_celeste", "tau_ceti_f", "Larve montante", "Elle sort du sol et monte, lentement.", "C'est ainsi que la planète respire. En attraper une fait mal à tout le monde.")
va("gardien_de_stele", "kepler_186_f", "Gardien de pyrite", "Un bloc de cubes qui se lève.", "Il dort si longtemps que la pyrite a poussé sur son dos. Un éclair de travers le réveille ; il se rendort dès qu'on s'éloigne.")
va("papillon_d_hier", "kepler_62_f", "Papillon d'hier", "On le voit toujours deux fois.", "Il est mort depuis longtemps : c'est la boucle qui le rejoue.")
def petit(id, nom, monde, teinte, taille, ami, vu, observe, vole=False): _f(id, nom, monde, "petit", teinte, taille, 10, .24, "petit_vol" if vole else "petit", vu, observe); F[-1]["ami"] = "rebirth:" + ami; F[-1]["petit"] = True
_f("veneur", "Veneur", "toi_700_e", "traqueur", "#a83a34", 1.35, 160, .36, "meute", "Quatre yeux d'ambre, et trois autres paires derrière.", "Ni balle ni lame ne l'arrêtent vraiment. La fleur de guet, la hauteur et le jour, oui.")
_f("grand_cerf", "Grand cerf d'Alpha", "alpha_centauri", "echassier", "#8fc4c0", 1.35, 60, .2, "paisible", "Un arbre entier sur la tête, et des lampes au bout des branches.", "Il vient voir les nouveaux arrivants, les regarde longtemps, puis s'incline.")
_f("phasme_geant", "Phasme géant", "kepler_442b", "echassier", "#86a040", 1.5, 40, .1, "paisible", "Une branche morte. Puis la branche avance.", "Les mastodontes ne l'approchent jamais : s'arrêter sous lui, c'est être à l'abri du troupeau.")
_f("anguille_tcherenkov", "Anguille Tcherenkov", "luyten_b", "poisson", "#2f7dff", 1.5, 34, .5, "nageur", "Un trait bleu sous la surface.", "Elle chasse ce qui est le plus irradié. Entrez dans l'eau sain, elle passera à côté.")
petit("lumignon", "Lumignon", "alpha_centauri", "#f6c680", .5, "fleur_d_alpha", "Deux yeux énormes, et une lampe au bout de la queue.", "Sa lampe s'allume quand il est content. Sur une épaule, elle ne s'éteint presque jamais.")
petit("luminelle", "Luminelle", "alpha_centauri", "#7af0d8", .5, "mousse_des_songes", "Quatre feuilles d'érable qui battent, et deux lampions devant.", "Elle ne tombe jamais : elle descend. Sur une épaule, elle retient celui qui tombe de haut.", True)
_f("porte_jardin", "Porte-jardin", "alpha_centauri", "brouteur", "#3f8794", 2.5, 180, .09, "paisible", "Une colline avec des yeux, et une forêt de poche sur le dos.", "Les plantes de son dos soignent : on dort mieux, et on guérit, au pied d'un porte-jardin.")
_f("grand_voilier", "Grand voilier", "alpha_centauri", "raie", "#5a50b8", 1.9, 70, .2, "volant", "Quatre voiles tendues entre deux îles, et deux traînes de lumière.", "Il dort en l'air. Au crépuscule, les voiliers s'allument un à un, du plus haut au plus bas.")
_f("veilleur", "Veilleur", "alpha_centauri", "coureur", "#58d8f0", 1.05, 40, .27, "paisible", "Des rayures bleues entre les arbres, puis d'autres, puis d'autres.", "La nuit, la bande marche avec ceux qui voyagent, à quelques pas, et leur éclaire le chemin.")
_f("semeuse", "Semeuse", "alpha_centauri", "meduse", "#b8f4ff", .55, 6, .05, "flotteur", "Une graine qui a oublié de tomber.", "Là où une semeuse se pose enfin, une clairière s'allume l'année suivante.")
petit("heliote", "Héliote", "proxima_b", "#f0a040", .55, "fleur_du_matin", "Une fleur avec quatre pattes.", "Sa collerette suit l'étoile. Elle se referme quand une éruption approche.")
petit("petit_chapelier", "Petit chapelier", "teegarden_b", "#e2504a", .55, "hyphe", "Un champignon qui a des bottes.", "Il s'enfonce sous son chapeau dès qu'une vesse va éclater.")
petit("noctule_de_verre", "Noctule de verre", "ross_128_b", "#8fd8f0", .55, "campanule_froide", "On voit son cœur battre à travers elle.", "Elle voit les traqueurs dans le noir, et se met à crier quand il en vient un.", True)
petit("poulpe_de_poche", "Poulpe de poche", "lhs_1140_b", "#f0708a", .5, "algue_ruban", "Il se promène avec sa propre mer sur la tête.", "Il change de couleur quand l'air vient à manquer : le vôtre, pas le sien.")
petit("rainette_lotus", "Rainette-lotus", "kepler_62_e", "#74cc5c", .5, "lotus", "Un nénuphar qui cligne des yeux.", "Elle coasse une seconde avant que le tapis ne cède.")
petit("fouine_des_dunes", "Fouine des dunes", "kepler_22_b", "#e6b878", .55, "roseau_de_sable", "Un long ruban couleur de sable, et deux voiles pour oreilles.", "Elle dort en écharpe. Si elle se dresse, quelque chose nage sous la dune.")
petit("faux_bourdon", "Faux-bourdon", "kepler_1649_c", "#f0a020", .55, "goutte_de_miel", "Trois fois trop gros pour ses ailes.", "Les ouvrières le tolèrent. Avec lui sur l'épaule, elles vous laissent dix secondes de plus.", True)
petit("oreillard", "Oreillard", "gj_1214_b", "#b4d4d0", .55, "oreille_de_roche", "Tout en oreilles.", "Il entend l'Écouteur à cent pas, et se blottit contre votre cou.")

# ---------------------------------------------------------------- sur un monde sans vie, ce qui pousse est du cristal, du givre ou du sel : les noms le disent
_NOM = {"lichen_fer": "Rouille dressée", "pousse_de_sel": "Pointes de sel", "barbe_de_nuage": "Barbe de givre", "lys_d_acide": "Corolle de soufre", "ballon_vegetal": "Bulle de ponce", "cactus_bobine": "Épine-vrille", "racine_ancre": "Pierre d'ancrage", "herbe_couchee": "Aiguilles couchées", "chardon_des_vents": "Gypse des vents",
        "peau_tendue": "Croûte tendue", "membrane": "Croûte vibrante", "baguette": "Baguette de quartz", "cuir_brun": "Croûte brune", "corde": "Fibre d'amiante", "fougere_seche": "Dendrite de cuivre", "fleur_de_seconde": "Cristal de seconde", "herbe_arretee": "Aiguilles arrêtées", "bois_de_suie": "Colonne de suie", "algue_de_verre": "Ruban de glace",
        "ombelle": "Ombelle de verre", "mousse_des_morts": "Efflorescence grise", "fleur_de_veille": "Rose de veille"}
for _w in D.W: _w["blocs"] = [(b_[0], _NOM.get(b_[0], b_[1])) + tuple(b_[2:]) for b_ in _w["blocs"]]
