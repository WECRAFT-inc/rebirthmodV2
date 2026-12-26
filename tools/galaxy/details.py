"""Fiches détaillées (1 planète sur 9). Les données physiques viennent de donnees.py ; ici les caractéristiques de
jeu, cohérentes avec ce qu'on sait (ou suppose) de chaque monde. Hypothèses de jeu signalées comme telles.
atm : pressions partielles en kPa (format Env du mod). t : température moyenne de surface en °C."""

DETAILS = {
 "proxima_b": dict(
   lore="AUBE — monde candidat du programme Meridian.",
   g=1.10, t=12, atm={"N2": 78, "O2": 21, "CO2": 0.4},
   respirable="Oui (hypothèse de jeu : canon AUBE)", zone_habitable="Oui",
   jour="Rotation synchrone probable : face jour permanente, face nuit glacée ; vie possible sur le terminateur.",
   particularites=["Éruptions de Proxima : rayonnement UV et X intenses, abris nécessaires", "Vents violents du côté jour vers le côté nuit"],
   catastrophes=["Super-éruption stellaire (coupure radio, rayonnement)", "Tempêtes de terminateur", "Effondrement de glaciers côté nuit"],
   ressources=["Eau liquide sur le terminateur", "Fer, silicates"],
   dimension="rebirth:proxima_b", style="earth", couleur="#9cd0ff"),
 "trappist_1b": dict(
   lore="", g=1.09, t=230, atm={"CO2": 2, "SO2": 0.1},
   respirable="Non", zone_habitable="Non (trop chaud)",
   jour="Rotation synchrone ; année de 36 heures.",
   particularites=["Atmosphère mince ou absente (mesures JWST 2023)", "Face jour brûlante, roches en fusion par endroits"],
   catastrophes=["Volcanisme de marée", "Rayonnement de l'étoile à courte distance"],
   ressources=["Métaux lourds en surface", "Soufre"],
   dimension="rebirth:trappist_1b", style="lava", couleur="#ff9a50"),
 "trappist_1e": dict(
   lore="Candidat possible (CENDRILLON ?).", g=0.82, t=-5, atm={"N2": 60, "CO2": 8, "O2": 2},
   respirable="Non (O₂ trop faible) — scaphandre ou masque enrichi", zone_habitable="Oui",
   jour="Rotation synchrone ; année de 6 jours terrestres.",
   particularites=["Océan possible sous une banquise côté nuit", "Lumière rouge sombre : plantes noires ou pourpres"],
   catastrophes=["Éruptions de TRAPPIST-1", "Séismes de marée (planètes voisines très proches)"],
   ressources=["Glace d'eau", "Fer"],
   dimension="rebirth:trappist_1e", style="ocean_ice", couleur="#a8d8ff"),
 "trappist_1g": dict(
   lore="", g=1.03, t=-60, atm={"N2": 40, "CO2": 12},
   respirable="Non", zone_habitable="Bord externe",
   jour="Rotation synchrone.",
   particularites=["Surface glacée, densité faible : jusqu'à 20 % d'eau en masse", "Les autres planètes TRAPPIST visibles plus grosses que la Lune"],
   catastrophes=["Geysers de glace", "Effondrements de crevasses"],
   ressources=["Glace en quantité", "Gaz carbonique"],
   dimension="rebirth:trappist_1g", style="ice_white", couleur="#cfe6ff"),
 "kepler_442b": dict(
   lore="", g=1.30, t=-2, atm={"N2": 110, "O2": 8, "CO2": 1.5},
   respirable="Non (O₂ partiel insuffisant)", zone_habitable="Oui",
   jour="Rotation libre probable : jours et nuits.",
   particularites=["Super-Terre : gravité forte, endurance réduite", "Lumière orangée d'une naine K"],
   catastrophes=["Tempêtes de glace", "Coulées de boue au dégel"],
   ressources=["Eau", "Métaux"],
   dimension="rebirth:kepler_442b", style="ocean_cold", couleur="#a8c8e8"),
 "gliese_581c": dict(
   lore="", g=2.15, t=60, atm={"N2": 300, "CO2": 120, "H2O": 20},
   respirable="Non", zone_habitable="Bord chaud",
   jour="Rotation synchrone : désert brûlant côté jour, glace côté nuit.",
   particularites=["Gravité double : chutes dangereuses, équipements lourds", "Effet de serre marqué"],
   catastrophes=["Tempêtes de vapeur au terminateur", "Glissements de terrain"],
   ressources=["Sels minéraux", "Eau sur la face nuit"],
   dimension="rebirth:gliese_581c", style="tidal", couleur="#e8c890"),
 "hd_188753_ab": dict(
   lore="Planète contestée : sur place, une géante chaude bien réelle.", g=2.4, t=1000, atm={"H2": 900, "He": 300, "CH4": 20},
   respirable="Non", zone_habitable="Non",
   jour="Trois soleils : jamais de vraie nuit.",
   particularites=["Jupiter chaud : on ne s'y pose pas, on y plonge en sonde", "Ciel à trois soleils"],
   catastrophes=["Vents supersoniques", "Pluies de silicates"],
   ressources=["Hélium-3 (écopage)", "Hydrogène"],
   dimension="rebirth:hd_188753_ab", style="lava_methane", couleur="#ffb060"),
 "lhs_1140_b": dict(
   lore="Candidat possible (THALASSA ?).", g=1.87, t=-10, atm={"N2": 120, "CO2": 15, "O2": 4},
   respirable="Non", zone_habitable="Oui",
   jour="Rotation synchrone probable : « œil » d'océan liquide sous l'étoile, glace ailleurs.",
   particularites=["Monde-océan possible (densité faible, 2024)", "Étoile très calme : rayonnement modéré"],
   catastrophes=["Tempêtes océaniques permanentes au point substellaire", "Banquise instable"],
   ressources=["Eau liquide abondante", "Sel"],
   dimension="rebirth:rethium", style="ocean", couleur="#7ab8ff"),
 "k2_18_b": dict(
   lore="", g=1.26, t=10, atm={"H2": 800, "CH4": 10, "CO2": 10, "H2O": 30},
   respirable="Non (hydrogène) — mais pression élevée vivable en scaphandre lourd", zone_habitable="Oui",
   jour="Rotation synchrone probable.",
   particularites=["Monde « hycéen » possible : océan global sous hydrogène", "Pas de sol rocheux accessible en surface (hypothèse de jeu : îles de glace)"],
   catastrophes=["Houles géantes", "Remontées de gaz"],
   ressources=["Méthane", "Eau", "Hydrogène"],
   dimension="rebirth:rethium", style="ocean_cold", couleur="#9ad0e8"),
 "toi_700_d": dict(
   lore="", g=1.31, t=-5, atm={"N2": 95, "CO2": 6, "O2": 1},
   respirable="Non", zone_habitable="Oui",
   jour="Rotation synchrone ; année de 37 jours.",
   particularites=["Taille terrestre, étoile calme", "Lumière rouge, ciel sombre en plein jour"],
   catastrophes=["Rares éruptions stellaires", "Tempêtes de terminateur"],
   ressources=["Eau probable", "Silicates"],
   dimension="rebirth:rethium", style="tidal", couleur="#b8c8e0"),
 "teegarden_b": dict(
   lore="", g=1.01, t=8, atm={"N2": 85, "CO2": 4, "O2": 6},
   respirable="Non (masque enrichi en O₂ suffisant à l'effort léger — hypothèse de jeu)", zone_habitable="Oui",
   jour="Rotation synchrone ; année de 5 jours.",
   particularites=["Un des indices de similarité terrestre les plus hauts", "Naine ultra-froide : lumière quasi infrarouge"],
   catastrophes=["Éruptions de l'étoile", "Gel brutal hors terminateur"],
   ressources=["Eau", "Fer"],
   dimension="rebirth:rethium", style="earth", couleur="#a8d0f0"),
 "ross_128_b": dict(
   lore="", g=1.16, t=-10, atm={"N2": 70, "CO2": 3},
   respirable="Non", zone_habitable="Bord interne (tempérée)",
   jour="Rotation synchrone probable.",
   particularites=["Étoile très calme : peu d'éruptions", "Proche de la Terre (11 al)"],
   catastrophes=["Tempêtes de poussière", "Gel nocturne"],
   ressources=["Minerais", "Glace aux pôles"],
   dimension="rebirth:rethium", style="rocky_dark", couleur="#c8c8d0"),
 "mars": dict(
   lore="Site du Silence rouge (2836) : colonie perdue.", g=0.38, t=-63, atm={"CO2": 0.6, "N2": 0.02, "Ar": 0.01},
   respirable="Non", zone_habitable="Bord externe",
   jour="Jour de 24 h 37 min.",
   particularites=["Atmosphère de 0,6 kPa : scaphandre complet", "Ruines de la colonie (Silence rouge)"],
   catastrophes=["Tempêtes de poussière planétaires", "Rayonnement (pas de champ magnétique)"],
   ressources=["Glace sous-sol et aux pôles", "Fer, perchlorates"],
   dimension="rebirth:rethium", style="desert_red", couleur="#ffb08a"),
}

# ---- les quarante mondes à lois propres (tools/mondes/donnees.py) complètent ou remplacent les fiches ci-dessus
import os as _os, sys as _sys
_sys.path.insert(0, _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), "..", "mondes"))
import importlib.util as _u
_sp = _u.spec_from_file_location("mondes_donnees", _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), "..", "mondes", "donnees.py")); _m = _u.module_from_spec(_sp); _sys.modules["mondes_donnees"] = _m; _sp.loader.exec_module(_m)
_gal = _sys.modules.get("donnees"); _sys.modules["donnees"] = _m; _s2 = _u.spec_from_file_location("mondes_suite", _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), "..", "mondes", "donnees2.py")); _m2 = _u.module_from_spec(_s2); _s2.loader.exec_module(_m2)
if _gal: _sys.modules["donnees"] = _gal
import fiches as FICHES, scenes as SCENES
_STYLE = dict(mercure="rocky_grey", venus="toxic_yellow", gliese_667_cc="desert_red", tau_ceti_e="toxic_yellow", tau_ceti_f="desert_red", wolf_1061_c="desert_red", gliese_1061_d="desert_red", luyten_b="ocean", kepler_186_f="rocky_dark", kepler_62_e="ocean", kepler_62_f="ice_blue", kepler_1649_c="io", kepler_22_b="desert_red", kepler_452_b="rocky_grey", cancri_55_e="rocky_dark", wasp_12_b="gas_orange", gj_1214_b="ice_grey", trappist_1e="ice_grey", teegarden_b="desert_red", alpha_centauri="earth", toi_700_e="earth", teegarden_c="ice_blue", cancri_55_f="rocky_grey", lhs_1140_c="toxic_yellow", wolf_1061_d="rocky_dark", gliese_1061_c="desert_red", kepler_1649_b="gas_orange", trappist_1f="ice_white", kepler_186_d="ice_grey")
_noms = {b[0]: b[1] for w in _m.W for b in w["blocs"]}
for _w in _m.W:
    _o2 = _w["atm"].get("O2", 0); _p = sum(_w["atm"].values())
    _d = DETAILS.setdefault(_w["id"], dict(lore="", respirable="Non", zone_habitable="Hors de la zone habitable" if _w["t"] > 60 or _w["t"] < -70 else "Oui", jour=_w["jour"], style="rocky_grey"))
    if 16 <= _o2 <= 30 and _w["atm"].get("CO2", 0) < 3: _d["respirable"] = _d["respirable"] if _d["respirable"].startswith("Oui") else "Oui"
    elif _o2 >= 5: _d["respirable"] = "Non : pas assez d'oxygène, combinaison ou LIFEPACK"
    _d.update(g=_w["g"], t=_w["t"], atm=_w["atm"], couleur=_w["ciel"] if _w["id"] != "mercure" else "#6a645e", dimension="rebirth:" + _w["id"], style=_STYLE.get(_w["id"], _d["style"]), monde=_w["titre"], loi=_w["texte"],
              particularites=[_w["texte"]], catastrophes=[_w["danger"]], conseil=_w["conseil"], ressources=[_noms[_w["butin"]]], merveille=SCENES.MERVEILLE[_w["id"]], impression=SCENES.IMPRESSION[_w["id"]], fiche=dict(titre=_w["titre"], note=FICHES.NOTE[_w["id"]], vie=_w["id"] in FICHES.VIE, prix=FICHES.HABITABLE[_w["id"]], abonde=FICHES.ABONDE[_w["id"]], manque=FICHES.MANQUE[_w["id"]]))
