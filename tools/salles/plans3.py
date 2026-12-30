# La pièce centrale d'une colonie, d'autres modules de base, et quelques pièces de plus pour le vaisseau.
def deuxcotes(q): return "east" if q < 0 else "west"
@salle
def colonie_centre():
    """Le Cœur est la première machine du plan : tout se monte autour de lui, et l'entrée est derrière celui qui le pose."""
    s = base("colonie_centre", "Colonie : pièce centrale", 17, 17, 7, "Le Cœur sous sa verrière, le poste de la colonie et de quoi se réunir. Les modules se clipsent sur les quatre côtés.", niv="0 1 2 L 0 1 2", mur="paroi_bord_bandeau", sol="plancher_bord_dalles", plaf="plafond_bord_coffre", montants=(3, 13, 995, 1005), motif=lambda m, n, b: "paroi_bord_double" if b == 1 else None)
    s.geant("coeur_colonie", 0, 0, 7)
    s.rem(-4, 4, -1, -1, 4, 12, lambda x, y, p: f"plancher_bord_lumineux[ambiance=jour,facing=down,px={(x + 1) % 3},pz={(s.d // 2 - p + 1) % 3}]" if max(abs(x), abs(p - 8)) > 1 else s.par("plancher_bord_hexagonal", x, 1, p)); [s.nue.add((x, -1, p)) for x in range(-4, 5) for p in range(4, 13)]
    s.pan("verriere_bord", -4, 4, 4, 12, y=7); s.porte(-1, 0, 0)
    for q in (-1, 1):
        f = deuxcotes(q); [s.colonne(q * 5, p) for p in (3, 13)]; s.rang("canape_bord", q * 7, q * 7, 0, 4, 5, f); s.m("table_basse", q * 6, 0, 4) if False else None; s.rang("bac_tomates" if q < 0 else "bac_plantes", q * 7, q * 7, 0, 11, 12, f)
        [s.m("plafonnier_bord", q * 6, 6, p, "down") for p in (3, 8, 13)]; [s.m("arbuste_bord", q * 7, 0, p) for p in (1, 15)]; s.rang("cordon_lumineux", q * 7, q * 7, 0, 7, 9, f)
    s.rang("pupitre_bord", -4, -2, 0, 15, 15); s.rang("pupitre_bord", 2, 4, 0, 15, 15); s.rang("ecran_bord", -4, -2, 1, 15, 15); s.rang("ecran_bord", 2, 4, 1, 15, 15); [s.m("chaise_bord", x, 0, 14, "north") for x in (-3, 3)]
    s.rang("tableau_affichage", -5, -4, 1, 1, 1, "north"); s.m("borne_bord", 5, 1, 1, "north"); s.m("fontaine_eau", -3, 0, 1, "north"); s.m("extincteur_mural", 4, 1, 1, "north"); s.m("drapeau_colonie", -5, 0, 1, "north") if False else None
    s.vues = {"entrée": ((.5, 1.7, .6), (.5, 1.8, -9), 94), "coin": ((-6.2, 4.6, -14.4), (3, .8, -6), 90)}; return s
@salle
def base_dortoir():
    s = base("base_dortoir", "Base : dortoir", 13, 13, 4, "Six couchettes derrière des claustras, une armoire chacun, un coin pour lire.", mur="paroi_bord_lattes", sol="moquette_bord_petrole", plaf="plafond_bord_lames")
    for q in (-1, 1):
        f = deuxcotes(q)
        for p in (2, 6, 10): s.m("couchette_bord", q * 4, 0, p, f); s.m("etagere_bord", q * 5, 2, p, f); s.m("armoire_bord", q * 5, 0, p - 1, f); s.m("applique_bord", q * 5, 2, p + 1, f) if p < 10 else None
        [s.mur(min(q * 3, q * 5), max(q * 3, q * 5), 0, 2, p, p, "paroi_bord_lattes") for p in (4, 8)]
    s.pan("plancher_bord_guide", -1, 1, 1, 10); s.m("bibliotheque_bord", 0, 0, 11); [s.m("fauteuil_bord", x, 0, 11, "south") for x in (-1, 1)]; [s.m("plafonnier_bord", 0, 3, p, "down") for p in (2, 6, 10)]; [s.m("plafonnier_bord", x, 3, p, "down") for x in (-3, 3) for p in (2, 6, 10)]; s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 96)}; return s
@salle
def base_infirmerie():
    s = base("base_infirmerie", "Base : infirmerie", 13, 10, 4, "Trois lits, une pharmacie, un lavabo : de quoi garder quelqu'un au calme.", mur="paroi_bord_medicale", sol="plancher_bord_medical")
    [s.m("lit_medical", x, 0, 7, "north") for x in (-4, 0, 4)] if False else None
    for q in (-1, 1): f = deuxcotes(q); [s.m("lit_medical", q * 4, 0, p, f) for p in ((3, 6) if q < 0 else (6,))]; [s.m("moniteur_medical", q * 5, 1, p, f) for p in ((4, 7) if q < 0 else (7,))]; [s.m("potence_medicale", q * 5, 0, p, f) for p in ((2, 5) if q < 0 else (5,))]
    s.rang("comptoir_bord", -2, 3, 0, 8, 8); s.m("evier_bord", 0, 0, 8); s.rang("placard_haut", -2, 3, 2, 8, 8); s.m("pharmacie_murale", 5, 1, 3, "west"); s.m("lavabo_bord", 5, 0, 2, "west"); s.m("chariot_medical", 2, 0, 4); s.m("plante_bord", -5, 0, 1); s.m("poubelle_bord", 4, 0, 1, "north"); s.m("banc_mess", 5, 0, 1, "north") if False else None
    s.lum((0, 0)); [s.m("plafonnier_bord", x, 3, p, "down") for x in (-4, 4) for p in (2, 7)]; s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -7), 98)}; return s
@salle
def base_atelier():
    s = base("base_atelier", "Base : atelier", 13, 13, 5, "Un long établi, les outils au mur, un groupe électrogène et de la place pour démonter une machine.", niv="0 1 2 L 0", mur="paroi_bord_tole", sol="plancher_bord_larme", plaf="plafond_bord_conduites", mont="montant_bord", montants=(4, 8))
    s.rang("etabli_bord", -4, 4, 0, 11, 11); s.rang("panneau_outils", -4, 4, 2, 11, 11); [s.m("lampe_bureau", x, 1, 11) for x in (-3, 3)]; [s.m("tabouret_bord", x, 0, 10) for x in (-2, 2)]
    for q in (-1, 1): f = deuxcotes(q); [s.m("rayonnage_bord", q * 5, 0, p, f) for p in (2, 3, 8, 9)]; s.m("servante_outils", q * 5, 0, 5, f); [s.m("gyrophare_bord", q * 4, 4, p, "down") for p in (3,)]
    s.pan("plancher_bord_soute", -3, 3, 3, 8); s.m("generateur_bord", -5, 0, 7, "east"); [s.m("bidon_bord", 5, 0, p) for p in (6, 7)]; [s.m("caisse_bord", x, y, 1, "north") for x, y in ((-4, 0), (-5, 0), (-5, 1), (4, 0))]; s.m("extincteur_mural", 5, 1, 1, "north") if False else s.m("extincteur_mural", -3, 1, 1, "north"); [s.m("poutre_bord", x, 4, p, "x") for p in (4, 8) for x in range(-5, 6)]; [s.m("plafonnier_bord", x, 4, p, "down") for x in (-3, 0, 3) for p in (2, 6, 10)]
    s.vues = {"vue": ((.5, 1.9, .4), (.5, 1.1, -9), 96)}; return s
@salle
def base_entrepot():
    s = base("base_entrepot", "Base : entrepôt", 13, 16, 6, "Des rayonnages jusqu'au plafond et une allée pour manœuvrer.", niv="0 1 2 L 0 1", mur="paroi_bord_soute", sol="plancher_bord_dalles", plaf="plafond_bord_conduites", mont="montant_bord", montants=(5, 10)); rr = __import__("random").Random(12)
    for q in (-1, 1):
        f = deuxcotes(q); [s.m("rayonnage_bord", q * 5, y, p, f) for p in range(2, 15) if p not in (5, 10) for y in (0, 2)]; s.colonne(q * 5, 5, 0, 5); s.colonne(q * 5, 10, 0, 5)
        for p in (4, 8, 12): s.m("palette_bord", q * 3, 0, p); [s.m(rr.choice(("caisse_bord", "caisse_bord", "cartons_bord")), q * 3, 1 + k, p, rr.choice(("south", f))) for k in range(rr.choice((1, 2)))]
    s.pan("plancher_bord_soute", -1, 1, 1, 14); [s.m("bouteilles_bord", x, 0, 14) for x in (-2, 2)]; [s.m("bidon_bord", x, 0, 14) for x in (-1, 0, 1)]; s.rang("pupitre_bord", 4, 4, 0, 1, 1, "north"); s.m("afficheur_bord", 4, 2, 1, "north"); s.m("extincteur_mural", -4, 1, 1, "north"); [s.m("projecteur_chantier", x, 0, 1, "north") for x in (-5,)]; [s.m("plafonnier_bord", x, 5, p, "down") for x in (-2, 2) for p in (3, 8, 13)]
    s.vues = {"vue": ((.5, 1.9, .4), (.5, 1.6, -11), 92)}; return s
@salle
def base_mess():
    s = base("base_mess", "Base : réfectoire", 13, 16, 4, "Deux tables de six, une cuisine au fond, des fenêtres de chaque côté.", mur="paroi_bord_bandeau", sol="plancher_bord_damier", motif=lambda m, n, b: "verriere_bord" if m in "gd" and n in (0, 1) else None)
    for q in (-1, 1): s.rang("table_mess", q * 3, q * 3, 0, 4, 8, "east"); s.rang("banc_mess", q * 4, q * 4, 0, 4, 8, deuxcotes(q)) if False else None; [s.m("tabouret_bord", q * 3 + d, 0, p) for d in (-1, 1) for p in (4, 6, 8)]; [s.m("plateau_repas", q * 3, 1, p, "east") for p in (4, 7)]; [s.m("suspension_bord", q * 3, 3, p) for p in (5, 7)]; s.m("arbuste_bord", q * 5, 0, 1); s.rang("bac_plantes", q * 5, q * 5, 0, 5, 9, deuxcotes(q)) if False else None
    s.rang("comptoir_bord", -3, 3, 0, 11, 11); s.rang("comptoir_bord", -5, 5, 0, 14, 14); [s.m(i, x, 0, 14) for i, x in (("evier_bord", -2), ("cuisson_bord", 1), ("cuisson_bord", 2))]; s.rang("placard_haut", -5, 3, 2, 14, 14); s.m("refrigerateur_bord", 5, 0, 14); s.m("refrigerateur_bord", 4, 0, 14); s.m("machine_cafe", -3, 1, 11); s.m("fontaine_eau", -5, 0, 12, "east"); s.m("poubelle_bord", -4, 0, 1, "north"); s.rang("tableau_affichage", 4, 4, 1, 1, 1, "north"); s.pan("plancher_bord_caoutchouc", -5, 5, 12, 14)
    s.lum((0, -1), (0, 1)); [s.m("plafonnier_bord", x, 3, 13, "down") for x in (-4, 4)]; s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -11), 94)}; return s
@salle
def base_observatoire():
    s = base("base_observatoire", "Base : observatoire", 13, 13, 6, "Murs et toit de verre : on y surveille le ciel, la météo et les navettes.", niv="0 1 2 L 0 1", mur="paroi_bord_lisse", sol="plancher_bord_resine", motif=lambda m, n, b: "verriere_bord" if m in "gdf" and abs(n) < 2 else None)
    s.pan("verriere_bord", -4, 4, 2, 10, y=6); s.m("holo_bord", 0, 0, 6); [s.m("fauteuil_bord", x, 0, p, f) for x, p, f in ((-2, 6, "east"), (2, 6, "west"), (0, 8, "north"), (0, 4, "south"))]
    for q in (-1, 1): f = deuxcotes(q); s.rang("pupitre_bord", q * 5, q * 5, 0, 4, 8, f); [s.m("chaise_bord", q * 4, 0, p, "west" if q < 0 else "east") for p in (5, 7)]; s.m("station_meteo" if q < 0 else "parabole_bord", q * 5, 0, 11); s.m("arbuste_bord", q * 5, 0, 1); s.rang("cordon_lumineux", q * 5, q * 5, 0, 2, 3, f); s.rang("cordon_lumineux", q * 5, q * 5, 0, 9, 10, f)
    s.rang("canape_bord", -2, 2, 0, 11, 11); [s.m("lampadaire_bord", x, 0, 11) for x in (-3, 3)]; s.vues = {"vue": ((.5, 1.8, .4), (.5, 1.8, -9), 98)}; return s
@salle
def base_garage():
    s = base("base_garage", "Base : hangar à véhicules", 17, 17, 7, "Une baie large ouverte sur l'extérieur, un sol balisé, de quoi réparer et ravitailler.", niv="0 1 2 L 0 1 2", mur="paroi_bord_blindee", sol="plancher_bord_dalles", plaf="plafond_bord_conduites", mont="montant_bord", montants=(4, 8, 12), motif=lambda m, n, b: "paroi_bord_tole" if b == 1 else None)
    s.vide(-4, 4, 0, 4, 16, 16); s.pan("plancher_bord_soute", -4, 4, 2, 16)
    for q in (-1, 1):
        f = deuxcotes(q); s.colonne(q * 5, 15); [s.m("rayonnage_bord", q * 7, 0, p, f) for p in (2, 3)]; s.rang("etabli_bord", q * 7, q * 7, 0, 5, 7, f); s.rang("panneau_outils", q * 7, q * 7, 2, 5, 7, f); s.m("servante_outils", q * 7, 0, 9, f); s.m("generateur_bord", q * 7, 0, 10, f); [s.m("bidon_bord", q * 7, 0, p) for p in (12, 13)]; s.m("bouteilles_bord", q * 7, 0, 14, f); [s.m("gyrophare_bord", q * 5, 6, p, "down") for p in (4, 14)]; [s.m("plafonnier_bord", q * 3, 6, p, "down") for p in (3, 8, 13)]; s.m("projecteur_chantier", q * 6, 0, 15)
        [s.m("borne_lumineuse", q * 5, 0, p) for p in (3, 8, 13)]
    [s.m("poutre_bord", x, 6, p, "x") for p in (6, 11) for x in range(-7, 8)]; s.m("extincteur_mural", 4, 1, 1, "north"); s.vues = {"vue": ((.5, 1.9, .6), (.5, 2, -13), 92), "dehors": ((-5.4, 2.4, -14), (4, 1.4, -4), 92)}; return s
@salle
def base_place():
    s = base("base_place", "Base : place couverte", 17, 13, 6, "Une place sous verrière, des bancs, des arbres et le drapeau de la colonie.", niv="0 1 2 L 0 1", mur="paroi_bord_imprimee", sol="plancher_bord_regolithe", mont="montant_bord_clair", montants=(996, 1004), motif=lambda m, n, b: "verriere_bord" if (m in "gd" and n == 0) or (m == "f" and abs(n) < 2) else None)
    s.pan("verriere_bord", -6, 6, 2, 10, y=6); s.m("drapeau_colonie", 0, 0, 6, "south"); [s.m("arbuste_bord", x, 0, p) for x in (-5, 5) for p in (4, 8)]; [s.rang("banc_mess", x, x, 0, 5, 7, f) for x, f in ((-5, "east"), (5, "west"))]; [s.m("lampadaire_colonie", x, 0, p, f) for x, p, f in ((-3, 3, "south"), (3, 3, "south"), (-3, 9, "north"), (3, 9, "north"))]
    s.rang("bac_plantes", -3, 3, 0, 11, 11); [s.m("table_jeu", x, 0, 11) for x in (-6, 6)]; [s.m("tabouret_bord", x, 0, 10) for x in (-6, 6)]; s.rang("tableau_affichage", -6, -4, 1, 1, 1, "north"); s.m("fontaine_eau", 5, 0, 1, "north"); s.pan("plancher_bord_dalles", -1, 1, 1, 5); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1.6, -9), 96)}; return s
# ================================================================ vaisseau
@salle
def sport():
    s = base_("sport", "Salle de sport", 15, 13, 5, "0 1 2 L M", "Tapis de course, bancs, sacs de frappe et un tapis libre : on garde la forme loin de toute gravité naturelle.", "vaisseau", mur="paroi_bord_bandeau", sol="plancher_bord_caoutchouc", plaf="plafond_bord_rails", motif=lambda m, n, b: "verriere_bord" if m == "f" and abs(n) < 2 else None)
    s.plaf_ = "plafond_bord_lames"; s.rem(-6, 6, 5, 5, 1, 11, lambda x, y, p: s.par("plafond_bord_lames", x, 1, p))
    [s.m("tapis_course", x, 0, 9, "south") for x in (-5, -3, -1)]; [s.m("banc_musculation", x, 0, 9, "south") for x in (3, 5)]; [s.m("sac_frappe", 6, 0, p) for p in (2, 5)]; s.pan("moquette_bord_petrole", -4, 3, 2, 6); [s.m("casier_bord", -6, 0, p, "east") for p in (2, 3, 4, 5)]; s.rang("banc_mess", -5, -5, 0, 3, 4, "east") if False else None; s.m("fontaine_eau", -6, 0, 1, "east") if False else s.m("fontaine_eau", 5, 0, 1, "north"); s.rang("ecran_bord", 6, 6, 2, 8, 10, "west"); s.m("pouf_bord", 4, 0, 1); s.m("extincteur_mural", -4, 1, 1, "north")
    s.lum((-1, 0), (1, 0), (0, 0)); lampes(s, (-5, 10), (5, 10), (0, 10), (-5, 2), (5, 2)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 96)}; return s
@salle
def salon():
    s = base_("salon", "Salon et bibliothèque", 15, 15, 4, "0 1 2 L", "Des livres, des fauteuils, des jeux et une grande vitre pour regarder passer les étoiles.", "vaisseau", mur="paroi_bord_lattes", sol="moquette_bord_rouille", plaf="plafond_bord_coffre", mont="montant_bord_clair", motif=lambda m, n, b: "verriere_bord" if m == "f" and abs(n) < 2 else None)
    for q in (-1, 1):
        f = deuxcotes(q); [s.m("bibliotheque_bord", q * 6, 0, p, f) for p in range(3, 8)]; [s.m("fauteuil_bord", q * x, 0, p, g) for x, p, g in ((5, 10, f), (5, 12, f))]; s.m("table_basse", q * 5, 0, 11); s.m("lampadaire_bord", q * 6, 0, 13); s.m("arbuste_bord", q * 6, 0, 1); [s.m("applique_bord", q * 6, 2, p, f) for p in (2, 8)]; s.m("table_jeu", q * 3, 0, 5); [s.m("pouf_bord", q * 3 + d, 0, 5) for d in (-1, 1)]
    s.rang("canape_bord", -2, 2, 0, 9, 9, "north") if False else s.rang("canape_bord", -2, 2, 0, 9, 9, "north"); s.m("table_basse", 0, 0, 11); s.rang("bac_plantes", -2, 2, 0, 13, 13); s.m("machine_cafe", -5, 1, 1, "north"); s.m("comptoir_bord", -5, 0, 1, "north"); s.m("comptoir_bord", -4, 0, 1, "north") if False else None; [s.m("suspension_bord", x, 3, 5) for x in (-3, 3)]; s.lum((0, 1), (0, -1)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -10), 94)}; return s
@salle
def atelier():
    s = base_("atelier", "Atelier de bord", 17, 13, 5, "0 1 2 L 0", "Deux établis, un marbre au centre, les outils au mur : tout ce qui casse à bord finit ici.", "vaisseau", mur="paroi_bord_perforee", sol="plancher_bord_larme", plaf="plafond_bord_conduites", montants=(4, 8, 995, 1005))
    s.rang("etabli_bord", -5, 5, 0, 11, 11); s.rang("panneau_outils", -5, 5, 2, 11, 11); [s.m("lampe_bureau", x, 1, 11) for x in (-4, 0, 4)]; s.rang("etabli_bord", -2, 2, 0, 6, 6); [s.m("suspension_bord", x, 4, 6) for x in (-1, 1)]; [s.m("tabouret_bord", x, 0, p) for x in (-2, 0, 2) for p in (5, 7)]
    for q in (-1, 1): f = deuxcotes(q); [s.m("rayonnage_bord", q * 7, 0, p, f) for p in (2, 3, 9, 10)]; [s.m("servante_outils", q * 7, 0, p, f) for p in (5, 7)]; s.m("tableau_electrique", q * 7, 1, 6, f)
    s.pan("plancher_bord_soute", -4, 4, 3, 9); s.pan("plancher_bord_larme", -3, 3, 4, 8); [s.m("caisse_bord", x, y, 1, "north") for x, y in ((-6, 0), (-7, 0), (-7, 1), (6, 0))]; s.m("extincteur_mural", -4, 1, 1, "north"); s.m("afficheur_bord", 5, 2, 1, "north"); lampes(s, (-5, 3), (5, 3), (0, 3), (-5, 9), (5, 9), (0, 9)); s.vues = {"vue": ((.5, 1.9, .4), (.5, 1.1, -9), 96)}; return s
@salle
def cabine():
    s = base_("cabine", "Cabine du commandant", 13, 13, 4, "0 1 2 L", "Un bureau face aux étoiles, un coin salon, une vraie chambre et sa salle d'eau.", "vaisseau", mur="paroi_bord_lattes", sol="moquette_bord", plaf="plafond_bord_clair", mont="montant_bord_clair", motif=lambda m, n, b: "verriere_bord" if m == "f" and abs(n) < 2 else None)
    # à gauche la chambre, à droite la salle d'eau ; le bureau au fond
    s.mur(2, 2, 0, 2, 1, 5, "paroi_bord_lisse"); s.rem(2, 2, 3, 3, 1, 5, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.mur(3, 5, 0, 2, 6, 6, "paroi_bord_lisse"); s.rem(2, 5, 3, 3, 6, 6, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.mur(2, 2, 0, 2, 6, 6, "paroi_bord_lisse"); s.vide(2, 2, 0, 1, 3, 3); s.pan("plancher_bord_medical", 3, 5, 1, 5); s.set(3, 1, 1, "minecraft:air"); s.c.pop((3, 1, 1)); s.set(-3, 1, 1, "plaque_module[facing=north]")
    s.m("douche_bord", 5, 0, 5, "west"); s.m("toilettes_bord", 5, 0, 3, "west"); s.m("lavabo_bord", 5, 0, 1, "west"); s.m("miroir_bord", 5, 1, 1, "west"); s.m("plafonnier_bord", 4, 3, 3, "down")
    [s.m("couchette_bord", -4, 0, p, "east") for p in (3, 4)]; s.m("etagere_bord", -5, 2, 3, "east"); s.m("etagere_bord", -5, 2, 4, "east"); s.m("armoire_bord", -5, 0, 1, "east"); s.m("armoire_bord", -5, 0, 6, "east"); s.m("lampadaire_bord", -5, 0, 2)
    s.rang("bureau_bord", -1, 1, 0, 9, 9, "north"); s.m("fauteuil_bord", 0, 0, 10, "south"); s.m("lampe_bureau", -1, 1, 9, "north"); s.m("holo_bord", 1, 1, 9); s.m("bibliotheque_bord", -5, 0, 8, "east"); s.m("bibliotheque_bord", -5, 0, 9, "east"); s.rang("canape_bord", 5, 5, 0, 8, 10, "west"); s.m("table_basse", 4, 0, 9); [s.m("arbuste_bord", x, 0, 11) for x in (-5, 5)]; s.lum((0, 0), (0, 1)) if False else s.lum((0, 1)); s.m("plafonnier_bord", 0, 3, 3, "down"); s.vues = {"vue": ((-.8, 1.8, .4), (.2, 1, -9), 96)}; return s
