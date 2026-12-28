# Une salle pour chaque grosse machine, les pièces de vie et de travail du vaisseau, et les bases modulaires à poser sur un monde.
def base_(id, nom, w, d, haut, niv, texte, serie, mur="paroi_bord", sol="plancher_bord", plaf="plafond_bord", mont="montant_bord", montants=(), motif=None, bas=-1, ouvert=True):
    s = Salle(id, nom, w, d, bas, haut, texte); s.serie, s.mur_, s.sol_, s.plaf_, s.mont_ = serie, mur, sol, plaf, mont; s.coque(niv, montants=montants, motif=motif)
    if ouvert: s.vide(-1, 1, 0, 2, 0, 0)
    if s.R > 3: s.set(3, 1, 1, "plaque_module[facing=north]")
    else: s.set(-s.R + 1, 1, 2, "plaque_module[facing=east]")
    return s
def cables(s, *X, p0=1, p1=None): [s.rem(x, x, s.haut - 1, s.haut - 1, p0, p1 or s.d - 2, "chemin_de_cables[axis=z]") for x in X]
def garde(s, x0, x1, p0, p1, y=0, trous=()):
    """Garde-corps autour d'un rectangle, tourné vers l'extérieur du rectangle ; trous : cases laissées libres."""
    for x in range(x0, x1 + 1):
        for p in range(p0, p1 + 1):
            c = dict(south=p == p0, north=p == p1, west=x == x0, east=x == x1)
            if any(c.values()) and (x, p) not in trous: s.set(x, y, p, "garde_corps_bord[" + ",".join(f"{k}={str(v).lower()}" for k, v in sorted(c.items())) + "]")
# ================================================================ grosses machines
@salle
def gravite():
    s = base_("gravite", "Salle de gravité", 17, 17, 9, "0 1 2 L 0 1 2 L 0", "Le cœur de gravité au centre, quatre bobines, et une galerie de surveillance à mi-hauteur.", "machines", mur="paroi_bord_sombre", montants=(4, 12, 996, 1004), motif=lambda m, n, b: "ventilee" if b == 2 and n % 2 == 0 else "paroi_bord_nervuree" if b == 1 and n % 2 else None)
    s.geant("gravity_core", 0, 0, 6); s.pan("plancher_bord_soute", -4, 4, 4, 12)
    for x in (-5, 5): [s.geant("bobine_tesla", x, 0, p, "south" if p == 5 else "north") for p in (5, 11)]
    for q in (-1, 1): s.passerelle(q * 7, q * 7, 3, 15, 4); s.passerelle(q * 6, q * 6, 3, 15, 4); [s.colonne(q * 6, p, 0, 3) for p in (3, 9, 15)]; [s.m("echelle_bord", q * 7, y, 2, "north") for y in range(5)]
    s.passerelle(-5, 5, 14, 15, 4); s.rang("pupitre_bord", -2, 2, 5, 15, 15); s.rang("ecran_bord", -3, 3, 6, 15, 15)
    s.vide(-2, 2, 6, 6, 15, 15); [s.geant("armoire_electrique", x, 0, 15) for x in (-3, -2, 2, 3)]; s.geant("ventilateur_geant", 0, 0, 15); [s.geant("baie_memoire", q * 7, 0, p, "east" if q < 0 else "west") for q in (-1, 1) for p in (6, 7, 11, 12)]
    s.rang("pupitre_bord", -6, -4, 0, 1, 1, "north") if False else None; cables(s, -4, 4); lampes(s, (0, 2), (-7, 8), (7, 8), (0, 14), (-3, 8), (3, 8)); pendants(s, (-2, 4), (2, 4), (-2, 12), (2, 12))
    s.vues = {"entrée": ((.5, 1.7, 1.2), (.5, 2.6, -9), 88), "galerie": ((-6.4, 6.6, -13), (3, 2, -7), 90)}; return s
@salle
def energie():
    s = base_("energie", "Salle d'énergie", 19, 11, 6, "0 1 2 L 0 1", "Trois réserves électriques et deux piles de secours, leurs tableaux et leurs interrupteurs à portée de main.", "machines", mur="paroi_bord_double", montants=(5, 995, 1005), motif=lambda m, n, b: "paroi_bord_conduites" if b == 2 else "paroi_bord_technique" if m in "gd" else None)
    B = [(-5, len(s.geants) + i) for i in range(1)]; [s.geant("battery_bank", x, 0, 8) for x in (-5, 0, 5)]; s.pan("plancher_bord_soute", -7, 7, 6, 6)
    [s.geant("fuel_cell", q * 7, 0, 3, "east" if q < 0 else "west") for q in (-1, 1)]
    for i, x in enumerate((-5, 0, 5)): s.geant("interrupteur_lame", x + 2 if x < 5 else x - 2, 0, 7, "south", lien=i) if False else None
    [s.geant("armoire_electrique", x, 0, 9) for x in (-8, -7, 7, 8)]; [s.geant("armoire_electrique", x, 0, 1, "north") for x in (-8, -7, 7, 8)]; s.rang("pupitre_bord", -5, -3, 0, 1, 1, "north"); s.rang("pupitre_bord", 4, 5, 0, 1, 1, "north"); [s.m("tableau_electrique", x, 1 + k, 9, "south") for x in (-3, -2, 2, 3) for k in (0, 1) if False]
    [s.m("gyrophare_bord", x, 5, 5, "down") for x in (-6, 6)]; cables(s, -3, 3); lampes(s, (-6, 3), (0, 3), (6, 3), (-6, 7), (0, 7), (6, 7)); s.vues = {"entrée": ((.5, 1.7, .8), (.5, 1.6, -8), 92), "côté": ((-7.4, 1.8, -5.4), (4, 1.4, -6.5), 90)}; return s
@salle
def matiere_noire():
    s = base_("matiere_noire", "Salle de la matière noire", 19, 18, 7, "0 1 2 L 0 1 2", "Le condenseur au milieu, deux cuves au fond : la réserve des sauts, derrière des garde-corps.", "machines", mur="paroi_bord_sombre", sol="plancher_bord_hexagonal", montants=(5, 12, 994, 1006), motif=lambda m, n, b: "paroi_bord_alveolee" if b == 1 and n % 2 else "ventilee" if b == 2 and n % 2 == 0 else None)
    s.geant("antimatter_synth", 0, 0, 5); [s.geant("cuve_noire", x, 0, 13) for x in (-6, 6)]; s.pan("plancher_bord_soute", -8, 8, 11, 12) if False else None
    [s.geant("bobine_tesla", x, 0, p, "east" if x < 0 else "west") for x in (-5, 5) for p in (6, 9)]; garde(s, -8, -4, 11, 11, trous=[(-6, 11)]); garde(s, 4, 8, 11, 11, trous=[(6, 11)])
    [s.geant("baie_memoire", q * 8, 0, p, "east" if q < 0 else "west") for q in (-1, 1) for p in (3, 4, 7, 8)]; [s.geant("armoire_electrique", x, 0, 16) for x in (-2, -1, 1, 2)]; s.geant("ventilateur_geant", 0, 3, 16)
    [s.m("tube_lumineux", q * 8, y, p, "east" if q < 0 else "west") for q in (-1, 1) for p in (5, 6) for y in (1, 2)]; s.m("holo_bord", 0, 0, 14); cables(s, -4, 4); lampes(s, (0, 2), (-6, 4), (6, 4), (-6, 11), (6, 11), (0, 13)); pendants(s, (-2, 8), (2, 8), (-7, 9), (7, 9))
    s.vues = {"entrée": ((.5, 1.7, .8), (.5, 2.2, -9), 92), "cuves": ((0.5, 1.7, -12.4), (6, 2.4, -14), 95)}; return s
@salle
def bouclier():
    s = base_("bouclier", "Salle du bouclier", 17, 17, 9, "0 1 2 L 0 1 2 L 0", "Le projecteur de champ de force sous sa coupole, ses condensateurs autour, le poste de tir en face.", "machines", mur="paroi_bord_nervuree", sol="plancher_bord_hexagonal", montants=(4, 12, 996, 1004), motif=lambda m, n, b: "paroi_bord_sombre" if b == 2 else None)
    s.geant("projecteur_bouclier", 0, 0, 6); garde(s, -4, 4, 4, 12, trous=[(x, 4) for x in (-1, 0, 1)])
    for q in (-1, 1): [s.geant("baie_memoire", q * 7, 0, p, "east" if q < 0 else "west") for p in (5, 6, 7, 9, 10, 11)]; [s.colonne(q * 6, p) for p in (3, 13)]; [s.geant("armoire_electrique", q * x, 0, 15) for x in (3, 4, 5)]; s.rang("pupitre_bord", min(q * 4, q * 6), max(q * 4, q * 6), 0, 1, 1, "north")
    s.geant("ventilateur_geant", 0, 0, 15); s.geant("ventilateur_geant", 0, 5, 15); [s.m("tube_lumineux", q * 7, y, 8, "east" if q < 0 else "west") for q in (-1, 1) for y in (0, 1, 2)]; cables(s, -5, 5); lampes(s, (0, 2), (-6, 5), (6, 5), (-6, 11), (6, 11), (0, 14)); [s.m("gyrophare_bord", x, 8, 8, "down") for x in (-6, 6)]
    s.vues = {"entrée": ((.5, 1.7, 1.2), (.5, 3.2, -9), 90), "coin": ((-6.4, 1.8, -14), (3, 3, -7), 92)}; return s
@salle
def ergols():
    s = base_("ergols", "Salle de l'ergol", 25, 14, 6, "0 1 2 L 0 1", "L'unité d'ergol cryogénique entre deux citernes et deux cuves de gaz : tout le carburant des navettes.", "machines", mur="paroi_bord_double", montants=(4, 9, 992, 1000, 1008), motif=lambda m, n, b: "paroi_bord_conduites" if b == 2 else "ventilee" if n % 3 == 0 else None)
    s.geant("catalyseur_ergol", 0, 0, 8); [s.geant("cuve_cryo", x, 0, 6) for x in (-6, 6)]; [s.geant("cuve_gaz", x, 0, 8) for x in (-10, 10)]; s.pan("plancher_bord_caillebotis", -11, 11, 4, 4); s.pan("plancher_bord_soute", -11, 11, 5, 5)
    s.rang("rampe_conduites", -4, -2, 4, 12, 12); s.rang("rampe_conduites", 2, 4, 4, 12, 12); s.rang("pupitre_bord", -7, -5, 0, 1, 1, "north"); s.rang("pupitre_bord", 5, 7, 0, 1, 1, "north"); [s.m("bidon_bord", x, 0, p) for x, p in ((-11, 1), (-10, 1), (-11, 2), (11, 1), (10, 1))]; [s.m("bouteilles_bord", x, 0, 1, "north") for x in (-9, 9)]; [s.m("extincteur_mural", x, 1, 1, "north") for x in (-3, 8)]
    [s.m("gyrophare_bord", x, 5, 4, "down") for x in (-3, 3)]; cables(s, -8, 8, -3, 3) if False else cables(s, -8, 8); lampes(s, (-10, 3), (-5, 3), (0, 3), (5, 3), (10, 3), (0, 6), (-6, 9), (6, 9)); s.vues = {"entrée": ((.5, 1.7, .8), (.5, 2, -9), 96), "côté": ((-11.4, 2, -3.6), (3, 1.6, -9), 88)}; return s
@salle
def recyclage():
    s = base_("recyclage", "Salle de recyclage", 19, 11, 6, "0 1 2 L 0 1", "Compacteur, cuve à biomasse et craqueur d'ammoniac : rien ne se perd à bord.", "machines", mur="paroi_bord", sol="plancher_bord_caillebotis", montants=(5, 994, 1006), motif=lambda m, n, b: "paroi_bord_conduites" if b == 2 else "trappe" if n in (-2, 2) else None)
    s.geant("waste_compactor", -6, 0, 7); s.geant("biomass_tank", 0, 0, 6); s.geant("ammonia_cracker", 6, 0, 7); s.pan("plancher_bord", -8, 8, 1, 3); s.pan("plancher_bord_soute", -8, 8, 4, 4)
    s.rang("bac_plantes", -8, -8, 0, 2, 5, "east"); s.rang("bac_plantes", 8, 8, 0, 2, 5, "west"); [s.m("poubelle_bord", x, 0, 1, "north") for x in (-6, -5, -4)]; [s.m("caisse_bord", x, y, 1, "north") for x, y in ((5, 0), (6, 0), (5, 1), (7, 0))]; [s.m("palette_bord", x, 0, p) for x, p in ((-3, 9), (3, 9))]; s.rang("rampe_conduites", -3, 3, 4, 9, 9); cables(s, -4, 4); lampes(s, (-6, 3), (0, 3), (6, 3), (-3, 6), (3, 6))
    s.vues = {"entrée": ((.5, 1.7, .8), (.5, 1.8, -8), 94), "côté": ((7.6, 1.9, -5.8), (-4, 1.4, -6), 90)}; return s
# ================================================================ pièces du vaisseau
@salle
def mess():
    s = base_("mess", "Mess de l'équipage", 19, 17, 5, "0 1 2 L M", "Seize couverts, une cuisine ouverte au fond, des plantes et une grande vitre.", "vaisseau", mur="paroi_bord_lisse", sol="plancher_bord_clair", plaf="plafond_bord_acoustique", montants=(), motif=lambda m, n, b: "verriere_bord" if m == "g" and n in (-1, 0, 1) else "paroi_bord_acoustique" if m == "d" and n in (-1, 0, 1) else None)
    for p in (5, 9):
        for x0, x1 in ((-6, -2), (2, 6)): s.rang("table_mess", x0, x1, 0, p, p); s.rang("banc_mess", x0, x1, 0, p - 1, p - 1, "north"); s.rang("banc_mess", x0, x1, 0, p + 1, p + 1); [s.m("suspension_bord", x, 4, p) for x in (x0 + 1, x1 - 1)]; [s.m("plateau_repas", x, 1, p, f) for x, f in ((x0 + 1, "south"), (x1 - 1, "north"))]
    # cuisine : retour de comptoir devant, plan de travail et placards au mur
    s.rang("comptoir_bord", -4, 4, 0, 12, 12); s.rang("comptoir_bord", -6, 6, 0, 15, 15); [s.m(i, x, 0, 15) for i, x in (("evier_bord", -3), ("cuisson_bord", 1), ("cuisson_bord", 2))]; s.rang("placard_haut", -6, 6, 2, 15, 15); [s.m("refrigerateur_bord", x, 0, 15) for x in (-8, -7)]; [s.m("distributeur_repas", x, 0, 15) for x in (7, 8)]; [s.m("machine_cafe", x, 1, 12) for x in (-3, 3)]; [s.m("plateau_repas", x, 1, 12) for x in (-1, 0)]
    s.pan("plancher_bord_caoutchouc", -8, 8, 13, 15); s.rang("bac_plantes", -8, -8, 0, 4, 10, "east"); [s.m("arbuste_bord", x, 0, p) for x, p in ((8, 1), (-8, 1), (8, 11), (-8, 12))]; s.rang("canape_bord", 8, 8, 0, 4, 6, "west"); s.m("table_basse", 7, 0, 8) if False else None; s.rang("ecran_bord", 8, 8, 2, 4, 6, "west"); [s.m("poubelle_bord", x, 0, 1, "north") for x in (-4, -5)]; s.m("fauteuil_bord", 8, 0, 8, "west"); s.m("fauteuil_bord", 8, 0, 9, "west")
    s.lum((-1, -1), (1, -1), (0, 1), (-1, 1), (1, 1), (0, -2)); s.vues = {"entrée": ((.5, 1.7, .6), (.5, 1, -9), 94), "cuisine": ((-7.2, 2, -2), (4, .8, -12.5), 88), "vitre": ((7.2, 1.9, -11.2), (-6, 1.2, -5), 90)}; return s
@salle
def quartiers():
    s = base_("quartiers", "Quartiers d'équipage", 15, 15, 4, "0 1 2 L", "Six cabines de part et d'autre d'un couloir : une couchette, un bureau, une armoire chacune.", "vaisseau", mur="paroi_bord_lisse", sol="plancher_bord_clair", plaf="plafond_bord_clair", mont="montant_bord_clair", motif=lambda m, n, b: "paroi_bord_capitonnee" if m in "gd" else None)
    s.pan("plancher_bord_guide", -1, 1, 1, 13)
    for q in (-1, 1):
        s.mur(q * 2, q * 2, 0, 2, 1, 13, "paroi_bord_double"); s.rem(q * 2, q * 2, 3, 3, 1, 13, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.pan("moquette_bord", min(q * 3, q * 6), max(q * 3, q * 6), 1, 13)
        for p0 in (1, 6, 11):
            if p0 > 1: s.mur(min(q * 3, q * 6), max(q * 3, q * 6), 0, 2, p0 - 1, p0 - 1, "paroi_bord_lisse"); s.rem(min(q * 3, q * 6), max(q * 3, q * 6), 3, 3, p0 - 1, p0 - 1, lambda x, y, p: s.par("montant_bord_clair", x, y, p))
        for p0, p1 in ((1, 4), (6, 9), (11, 13)):
            f, inv = ("west", "east") if q > 0 else ("east", "west"); s.vide(min(q * 2, q * 2), max(q * 2, q * 2), 0, 2, p0 + 1, p0 + 1)
            s.m("couchette_bord", q * 5, 0, p1, "east" if q < 0 else "west"); s.m("etagere_bord", q * 6, 2, p1, "east" if q < 0 else "west"); s.m("armoire_bord", q * 3, 0, p1, "south") if p1 - p0 > 2 else None
            s.rang("bureau_bord", q * 6, q * 6, 0, p0, p0 + 1, "east" if q < 0 else "west"); s.m("chaise_bord", q * 5, 0, p0 + 1, "east" if q > 0 else "west"); s.m("lampe_bureau", q * 6, 1, p0, "east" if q < 0 else "west") if False else s.m("ecran_bord", q * 6, 1, p0 + 1, "east" if q < 0 else "west"); s.m("applique_bord", q * 3, 2, p0 + 1, "east" if q > 0 else "west") if False else None; s.set(q * 4, 3, p0 + 1, "ship_light[ambiance=jour,facing=down]")
    [s.m("panneau_sortie", x, 3, 1, "north") for x in (0,)]; s.m("extincteur_mural", -1, 1, 13, "east"); s.m("plante_bord", 1, 0, 13); s.lum((0, -1), (0, 1)); s.vues = {"couloir": ((.5, 1.7, .5), (.5, 1.4, -9), 88), "cabine": ((3.6, 1.8, -1.4), (6, .8, -4.6), 100)}; return s
@salle
def infirmerie():
    s = base_("infirmerie", "Infirmerie", 17, 15, 5, "0 1 2 L M", "Quatre lits, un poste de soins, une paillasse d'analyses et de quoi se laver les mains.", "vaisseau", mur="paroi_bord_medicale", sol="plancher_bord_medical", plaf="plafond_bord_clair", mont="montant_bord_clair", motif=lambda m, n, b: "verriere_bord" if m == "f" and n == 0 else None)
    for q in (-1, 1):
        f = "east" if q < 0 else "west"
        for p in (4, 9): s.m("lit_medical", q * 6, 0, p, f); s.m("moniteur_medical", q * 7, 2, p, f); s.m("potence_medicale", q * 7, 0, p + 1, f); s.m("chariot_medical", q * 7, 0, p - 1, f)
        s.mur(min(q * 5, q * 7), max(q * 5, q * 7), 0, 2, 6, 6, "verriere_bord") if False else [s.m("potence_medicale", q * 7, 0, 6, f)]
    s.rang("comptoir_bord", -7, -3, 0, 13, 13); s.rang("comptoir_bord", 3, 7, 0, 13, 13); s.m("evier_bord", -4, 0, 13); [s.set(x, 1, 13, b) for x, b in ((-7, "blood_analyzer[facing=south,lit=false]"), (-6, "microscope[facing=south,lit=false]"), (4, "pharma_synthesizer[facing=south,lit=false]"), (6, "incubator[facing=south,lit=false]"))]; [s.m("pharmacie_murale", x, 2, 13) for x in (-5, -4, 5)]
    s.set(-4, 0, 1, "workstation_medecin_console[facing=north]"); s.m("chaise_bord", -4, 0, 2, "south"); [s.m("casier_bord", x, 0, 1, "north") for x in (5, 6, 7)]; s.m("lavabo_bord", -7, 0, 1, "north"); s.m("miroir_bord", -7, 1, 1, "north"); s.m("plante_bord", 0, 0, 13); s.rang("comptoir_bord", -1, 1, 0, 7, 7); s.m("moniteur_medical", 0, 1, 7, "south") if False else s.m("lampe_bureau", 1, 1, 7); s.set(-1, 1, 7, "blood_analyzer[facing=south,lit=false]"); s.rang("comptoir_bord", -1, 1, 0, 8, 8, "north"); [s.m("poubelle_bord", x, 0, 12) for x in (-7,)] if False else None; s.m("extincteur_mural", 4, 1, 1, "north")
    s.lum((-1, -1), (1, -1), (-1, 1), (1, 1), (0, 0)); s.vues = {"entrée": ((.5, 1.7, .6), (.5, 1, -9), 94), "lits": ((0, 1.9, -10.6), (-7, .8, -5), 90)}; return s
@salle
def commandement():
    s = base_("commandement", "Poste de commandement", 19, 15, 6, "0 1 2 L 0 1", "La barre devant la grande verrière, les six postes en arc, la table holographique au centre.", "vaisseau", mur="paroi_bord_sombre", sol="plancher_bord_hexagonal", plaf="plafond_bord_acoustique", montants=(4, 10), motif=lambda m, n, b: "verriere_bord" if m == "f" and b == 1 and abs(n) < 3 else "paroi_bord_technique" if m in "gd" and b == 1 else None)
    s.set(0, 0, 11, "helm[facing=south]"); s.set(0, 0, 9, "bridge_command_chair[facing=north,part=single]"); s.set(0, 0, 5, "bridge_holotable[facing=south,part=single]"); s.pan("moquette_bord", -4, 4, 7, 12)
    [s.set(x, 0, p, f"bridge_{n}[facing={f},part=single]") for n, x, p, f in (("navigation", -3, 12, "south"), ("engines", 3, 12, "south"), ("sensors", -5, 11, "south"), ("comms", 5, 11, "south"), ("tactical", -7, 9, "east"), ("tactical", 7, 9, "west"))]; [s.m("chaise_bord", x, 0, p, f) for x, p, f in ((-3, 11, "north"), (3, 11, "north"), (-5, 10, "north"), (5, 10, "north"), (-6, 9, "west"), (6, 9, "east"))]
    for q in (-1, 1): f = "east" if q < 0 else "west"; s.rang("pupitre_bord", q * 8, q * 8, 0, 3, 6, f); s.rang("ecran_bord", q * 8, q * 8, 2, 3, 6, f); s.rang("ecran_bord", q * 8, q * 8, 1, 3, 6, f) if False else None; [s.m("baie_serveur", q * x, 0, 1, "north") for x in (5, 6, 7)]; s.m("fauteuil_bord", q * 6, 0, 5, "west" if q < 0 else "east") if False else None
    garde(s, -4, 4, 7, 7, trous=[(x, 7) for x in (-1, 0, 1)]); [s.m("tube_lumineux", x, y, 13, "south") for x in (-8, 8) for y in (0, 1, 2)]; s.lum((-1, -1), (1, -1), (0, 0)); lampes(s, (-6, 10), (6, 10), (0, 11)); s.m("plante_bord", -8, 0, 12); s.m("plante_bord", 8, 0, 12)
    s.vues = {"entrée": ((.5, 1.9, .6), (.5, 1.4, -11), 92), "pupitres": ((-6.6, 2, -2.4), (4, 1, -11), 90)}; return s
@salle
def soute():
    s = base_("soute", "Soute", 21, 19, 8, "0 1 2 L 0 1 2 M", "De quoi ranger pour des mois : rayonnages, palettes, bidons, et une allée de dégagement balisée.", "vaisseau", mur="paroi_bord_soute", sol="plancher_bord", plaf="plafond_bord_conduites", montants=(3, 9, 15, 994, 1006))
    s.pan("plancher_bord_soute", -2, 2, 1, 17); rr = __import__("random").Random(4)
    for q in (-1, 1):
        f = "east" if q < 0 else "west"; [s.m("rayonnage_bord", q * 9, y, p, f) for p in list(range(2, 9)) + list(range(10, 17)) for y in (0, 2)]
        for x0, p0 in ((4, 3), (4, 8), (4, 13)):
            for dx in range(3):
                for dp in range(3):
                    x, p = q * (x0 + dx), p0 + dp; s.m("palette_bord", x, 0, p); h_ = rr.choice((1, 2, 2, 3)); [s.m(rr.choice(("caisse_bord", "caisse_bord", "caisse_danger", "cartons_bord") if k == h_ - 1 else ("caisse_bord", "caisse_bord", "caisse_danger")), x, k + 1, p, rr.choice(("south", f))) for k in range(h_)]
    [s.m("bidon_bord", x, 0, p) for x, p in ((-8, 1), (-7, 1), (-9, 1), (7, 1), (8, 1), (9, 1), (-5, 17), (-6, 17), (5, 17), (6, 17), (-7, 17))]; [s.m("bouteilles_bord", x, 0, 17) for x in (8, 9)]; [s.m("gyrophare_bord", x, 7, p, "down") for x in (-3, 3) for p in (4, 14)]; [s.m("extincteur_mural", x, 1, 1, "north") for x in (4, -4)]
    s.rang("pupitre_bord", 5, 6, 0, 1, 1, "north"); [s.m("poutre_bord", x, 7, p, "x") for p in (3, 9, 15) for x in range(-9, 10) if abs(x) != 3 or p == 9]; [s.set(x, 7, p, "ship_light[ambiance=jour,facing=down]") for x in (-7, 0, 7) for p in (6, 12, 2)]; s.vues = {"entrée": ((.5, 1.8, .8), (.5, 1.8, -12), 90), "haut": ((-7, 6.4, -1.6), (3, 1, -11), 88)}; return s
@salle
def laboratoire():
    s = base_("laboratoire", "Laboratoire", 15, 13, 5, "0 1 2 L M", "Deux paillasses, les cinq appareils du labo, une hotte et un coin de culture.", "vaisseau", mur="paroi_bord_medicale", sol="plancher_bord_medical", plaf="plafond_bord_clair", mont="montant_bord_clair", motif=lambda m, n, b: "paroi_bord_technique" if m in "gd" and n == 0 else "verriere_bord" if m == "f" and n == 0 else None)
    s.rang("comptoir_bord", -6, -2, 0, 11, 11); s.rang("comptoir_bord", 2, 6, 0, 11, 11); [s.set(x, 1, 11, f"{b}[facing=south,lit=false]") for x, b in ((-6, "microscope"), (-4, "blood_analyzer"), (-2, "incubator"), (3, "assay_bench"), (5, "pharma_synthesizer"))]; s.m("evier_bord", 6, 0, 11); s.m("evier_bord", -5, 0, 11)
    s.rang("table_mess", -2, 2, 0, 6, 6); [s.m("tabouret_bord", x, 0, p) for x in (-2, 0, 2) for p in (5, 7)]; s.set(-1, 1, 6, "microscope[facing=south,lit=false]"); s.m("holo_bord", 1, 1, 6)
    for q in (-1, 1): f = "east" if q < 0 else "west"; [s.m("rayonnage_bord", q * 6, 0, p, f) for p in (2, 3, 9)]; s.rang("bac_plantes", q * 6, q * 6, 0, 5, 7, f); s.rang("ecran_bord", q * 6, q * 6, 2, 5, 7, f)
    [s.m("baie_serveur", x, 0, 1, "north") for x in (5, 6)]; s.m("pharmacie_murale", -5, 1, 1, "north"); s.m("lavabo_bord", -5, 0, 1, "north") if False else s.m("chariot_medical", -5, 0, 1, "north"); s.m("extincteur_mural", -3, 1, 1, "north"); s.lum((-1, -1), (1, -1), (-1, 1), (1, 1), (0, 0)); s.vues = {"entrée": ((.5, 1.7, .5), (.5, 1, -8), 94)}; return s
@salle
def reunion():
    s = base_("reunion", "Salle de briefing", 13, 13, 4, "0 1 2 L", "Une longue table, dix sièges, un mur d'écrans.", "vaisseau", mur="paroi_bord_capitonnee", sol="moquette_bord", plaf="plafond_bord_acoustique", motif=lambda m, n, b: "paroi_bord_lisse" if m in "af" else "verriere_bord" if m == "g" and n in (-1, 0, 1) else None)
    [s.rang("table_mess", x, x, 0, 4, 9, "east") if x == 0 else None for x in (0,)]; [s.m("chaise_bord", q * 1, 0, p, "west" if q > 0 else "east") for q in (-1, 1) for p in (4, 5, 6, 7, 8, 9) if p != 0]; s.m("holo_bord", 0, 1, 6); [s.rang("ecran_bord", -2, 2, y, 11, 11) for y in (1, 2)]; [s.m("plante_bord", x, 0, 11) for x in (-4, 4)]; [s.m("arbuste_bord", x, 0, 1) for x in (-5, 5)]; s.rang("canape_bord", 5, 5, 0, 4, 8, "west"); [s.m("applique_bord", 5, 2, p, "west") for p in (3, 9)]; s.m("machine_cafe", 5, 1, 10, "west"); s.m("comptoir_bord", 5, 0, 10, "west"); s.m("comptoir_bord", 5, 0, 11, "west", gauche=False); s.lum((0, -1), (0, 1)); s.vues = {"entrée": ((.5, 1.8, .4), (.5, 1, -9), 90)}; return s
@salle
def securite():
    s = base_("securite", "Poste de sécurité", 15, 11, 4, "0 1 2 L", "Le bureau de garde, un mur d'écrans, les casiers et une cellule derrière sa vitre.", "vaisseau", mur="paroi_bord_sombre", sol="plancher_bord", motif=lambda m, n, b: "paroi_bord_nervuree" if m == "f" else None)
    s.set(-4, 0, 5, "workstation_securite_console[facing=south]"); s.rang("pupitre_bord", -6, -3, 0, 9, 9); [s.rang("ecran_bord", -6, -3, y, 9, 9) for y in (1, 2)]; s.m("chaise_bord", -4, 0, 8, "north"); s.m("chaise_bord", -5, 0, 8, "north"); [s.m("casier_bord", -6, 0, p, "east") for p in (1, 2, 3, 4)]; s.vide(-4, -4, 0, 0, 5, 5); s.rang("bureau_bord", -4, -2, 0, 4, 4); s.m("chaise_bord", -3, 0, 5, "south"); s.m("lampe_bureau", -4, 1, 4)
    # cellule
    s.mur(2, 2, 0, 2, 1, 9, "verriere_bord"); s.rem(2, 2, 3, 3, 1, 9, lambda x, y, p: s.par("montant_bord", x, y, p)); s.vide(2, 2, 0, 1, 5, 5); s.m("couchette_bord", 5, 0, 9, "west"); s.m("toilettes_bord", 6, 0, 1, "north"); s.m("lavabo_bord", 5, 0, 1, "north"); s.rang("banc_mess", 6, 6, 0, 4, 6, "west"); s.set(3, 1, 1, "plaque_module[facing=north]"); s.m("extincteur_mural", -2, 1, 1, "north"); s.m("borne_bord", 1, 1, 7, "west")
    s.lum((-1, 0), (0, 0)); s.lum((1, 0)); s.vues = {"entrée": ((.5, 1.7, .4), (-1, 1, -8), 96)}; return s
@salle
def serre():
    s = base_("serre", "Serre hydroponique", 15, 17, 5, "0 1 2 L M", "Quatre rangées de culture sous lumière, un mur végétal, une allée de caillebotis.", "vaisseau", mur="paroi_bord_lisse", sol="plancher_bord_caillebotis", plaf="plafond_bord_conduites", mont="montant_bord_clair", motif=lambda m, n, b: "verriere_bord" if m in "gd" and abs(n) < 3 and n % 2 == 0 else None)
    for x in (-5, -3, 3, 5):
        for a, b in ((3, 7), (9, 13)): s.rang("bac_plantes", x, x, 0, a, b, "east" if x < 0 else "west"); s.rang("reglette_bord", x, x, 4, a, b, "east" if x < 0 else "west"); s.rang("bac_plantes", x, x, 2, a, b, "east" if x < 0 else "west") if abs(x) == 5 and False else None
    s.pan("plancher_bord_guide", -1, 1, 1, 15); [s.m("mur_vegetal", x, y, 15) for x in range(-4, 5) for y in range(0, 3)]; [s.m("arbuste_bord", x, 0, p) for x, p in ((-6, 1), (6, 1), (-6, 15), (6, 15))]; [s.m("bidon_bord", x, 0, 1) for x in (-4, -5)]; s.m("rayonnage_bord", 5, 0, 1, "north"); s.m("evier_bord", 4, 0, 1, "north"); s.rang("rampe_conduites", -6, -6, 3, 2, 14, "east"); s.rang("rampe_conduites", 6, 6, 3, 2, 14, "west"); s.lum((0, 0), (0, -2), (0, 2)); s.vues = {"entrée": ((.5, 1.8, .4), (.5, 1, -11), 92)}; return s
@salle
def sanitaires():
    s = base_("sanitaires", "Sanitaires", 11, 11, 4, "0 1 2 L", "Trois douches, trois toilettes, une rangée de lavabos sous les miroirs.", "vaisseau", mur="paroi_bord_medicale", sol="plancher_bord_medical", plaf="plafond_bord_clair", mont="montant_bord_clair")
    for i, p in enumerate((3, 6, 9)): s.m("douche_bord", 4, 0, p, "west"); s.m("toilettes_bord", -4, 0, p, "east"); [s.mur(min(q * 3, q * 4), max(q * 3, q * 4), 0, 2, p - 1, p - 1, "paroi_bord_lisse") for q in (-1, 1) if p > 3]
    [s.m(i, x, y, 9) for x in (-1, 0, 1) for i, y in (("lavabo_bord", 0), ("miroir_bord", 1))]; [s.m("casier_bord", x, 0, 1, "north") for x in (-4, -3, 4)]; s.m("poubelle_bord", 2, 0, 9); s.rang("banc_mess", 0, 0, 0, 4, 6, "east"); s.lum((0, 0)); lampes(s, (-3, 7), (3, 7)); s.vues = {"entrée": ((.5, 1.7, .4), (.5, 1, -8), 94)}; return s
@salle
def couloir():
    s = base_("couloir", "Tronçon de couloir", 5, 10, 4, "0 1 2 L", "Neuf blocs de couloir : cliquez au bout pour poser la suite, sur un côté pour ouvrir une salle.", "vaisseau", mur="paroi_bord_double", sol="plancher_bord_guide", plaf="plafond_bord_conduites", montants=(5,))
    s.pan("plancher_bord_guide", -1, 1, 0, 9); [s.set(0, 4, p, "ship_light[ambiance=jour,facing=down]") for p in (3, 7)]; s.m("extincteur_mural", 1, 1, 6, "west"); s.vues = {"vue": ((.5, 1.7, 1.4), (.5, 1.5, -8), 80)}; return s
@salle
def carrefour():
    s = base_("carrefour", "Carrefour", 11, 11, 4, "0 1 2 L", "Un nœud de couloirs, un banc, un arbre : chaque côté s'ouvre en y posant un module.", "vaisseau", mur="paroi_bord_double", sol="plancher_bord_clair", plaf="plafond_bord_clair", montants=(2, 8, 997, 1003))
    [s.colonne(x, p) for x in (-3, 3) for p in (2, 8)]; s.m("arbuste_bord", 0, 0, 5); [s.m("banc_mess", x, 0, p, f) for x, p, f in ((-1, 5, "west"), (1, 5, "east"), (0, 4, "south"), (0, 6, "north"))]; [s.m("borne_bord", q * 4, 1, 2, "east" if q < 0 else "west") for q in (-1, 1)]; s.lum((-1, 0), (1, 0), (0, 1), (0, -1)); s.vues = {"vue": ((-3.4, 1.8, -.8), (2, 1.2, -7), 92)}; return s
# ================================================================ bases de terrain : la même hauteur partout, un module se clipse au milieu d'un côté d'un autre
def base(id, nom, w, d, haut, texte, niv="0 1 2 L", **k):
    s = base_(id, nom, w, d, haut, niv, texte, "base", **{**dict(mur="paroi_bord_lisse", sol="plancher_bord_caoutchouc", plaf="plafond_bord_clair", mont="montant_bord_clair"), **k}); R, D = s.R, s.d - 1
    # dehors : arêtes du toit en escalier sombre, une balise à chaque coin
    s.toit = [("spot_bord", x, haut + 1, p) for x in (-R, R) for p in (0, D)]; [s.m("balise_bord", x, haut + 1, p, "up") for x in (-R, R) for p in (0, D)]; return s
@salle
def base_sas():
    s = base("base_sas", "Base : sas d'entrée", 7, 8, 4, "Le premier module d'une base : deux portes, de quoi ranger les combinaisons. Les autres se clipsent dessus.", montants=())
    s.pan("plancher_bord_soute", -2, 2, 1, 1); s.pan("plancher_bord_caillebotis", -2, 2, 2, 6); s.mur(-2, 2, 0, 2, 5, 5, "paroi_bord_lisse"); s.rem(-2, 2, 3, 3, 5, 5, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.vide(-1, 1, 0, 2, 5, 5); s.porte(-1, 0, 0); s.porte(-1, 0, 5)
    s.set(-2, 1, 2, "plaque_module[facing=east]"); [s.m("casier_bord", -2, 0, p, "east") for p in (3, 4)]; s.rang("banc_mess", 2, 2, 0, 3, 4, "west"); s.m("bouteilles_bord", 2, 0, 2, "west"); s.m("extincteur_mural", 2, 1, 6, "west"); s.m("borne_bord", 2, 1, 1, "west"); lampes(s, (0, 3), (0, 6), y=3); s.m("gyrophare_bord", 0, 3, 1, "down") if False else None; s.vues = {"sas": ((.5, 1.7, -4.6), (.5, 1.4, 1), 90)}; return s
@salle
def base_tunnel():
    s = base("base_tunnel", "Base : tunnel", 5, 8, 4, "Relie deux modules ; vitré sur toute sa longueur.", motif=lambda m, n, b: "verriere_bord" if m in "gd" else None); s.pan("plancher_bord_guide", -1, 1, 0, 7); lampes(s, (0, 2), (0, 5), y=3); s.vues = {"vue": ((.5, 1.7, 1), (.5, 1.5, -7), 84)}; return s
@salle
def base_habitat():
    s = base("base_habitat", "Base : habitat", 13, 13, 4, "Quatre couchettes, une table, une petite cuisine : de quoi vivre à quatre.", sol="plancher_bord_clair", motif=lambda m, n, b: "verriere_bord" if m in "gd" and n == 0 else "paroi_bord_capitonnee" if m in "gd" else None)
    for q in (-1, 1): f = "east" if q < 0 else "west"; [s.m("couchette_bord", q * 4, 0, p, f) for p in (2, 10)]; [s.m("etagere_bord", q * 5, 2, p, f) for p in (2, 10)]; [s.m("casier_bord", q * 5, 0, p, f) for p in (3, 9)]; s.rang("canape_bord", q * 5, q * 5, 0, 5, 7, f) if q > 0 else s.rang("bac_plantes", q * 5, q * 5, 0, 5, 7, f)
    s.rang("table_mess", -1, 1, 0, 6, 6); [s.m("chaise_bord", x, 0, p, f) for x in (-1, 0, 1) for p, f in ((5, "south"), (7, "north")) if False]; [s.m("tabouret_bord", x, 0, p) for x in (-1, 1) for p in (5, 7)]; s.rang("comptoir_bord", -3, 3, 0, 11, 11); s.m("evier_bord", -2, 0, 11); s.m("cuisson_bord", 1, 0, 11); s.rang("placard_haut", -3, 3, 2, 11, 11); s.m("machine_cafe", 3, 1, 11); s.m("refrigerateur_bord", 4, 0, 11) if False else None; s.lum((0, 0)); lampes(s, (-4, 4), (4, 4), (-4, 8), (4, 8), y=3); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 94)}; return s
@salle
def base_labo():
    s = base("base_labo", "Base : laboratoire", 13, 13, 4, "Les appareils du labo, un poste de calcul et des caisses d'échantillons.", mur="paroi_bord_medicale", sol="plancher_bord_medical", motif=lambda m, n, b: "verriere_bord" if n == 0 and m in "gd" else None)
    s.rang("comptoir_bord", -5, 5, 0, 11, 11); [s.set(x, 1, 11, f"{b}[facing=south,lit=false]") for x, b in ((-5, "microscope"), (-3, "blood_analyzer"), (-1, "incubator"), (2, "assay_bench"), (4, "pharma_synthesizer"))]; s.m("evier_bord", 1, 0, 11); s.rang("table_mess", -1, 1, 0, 6, 6); s.m("holo_bord", 0, 1, 6); [s.m("tabouret_bord", x, 0, p) for x in (-1, 1) for p in (5, 7)]
    for q in (-1, 1): f = "east" if q < 0 else "west"; s.rang("pupitre_bord", q * 5, q * 5, 0, 5, 7, f); [s.m("baie_serveur", q * 5, 0, p, f) for p in (2, 3)]; [s.m("caisse_bord", q * 5, y, 9, f) for y in (0, 1)]
    s.lum((0, 0)); lampes(s, (-4, 3), (4, 3), (-4, 9), (4, 9), y=3); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 94)}; return s
@salle
def base_serre():
    s = base("base_serre", "Base : serre", 13, 13, 5, "Toit et flancs vitrés : on y cultive en regardant dehors.", niv="0 1 2 L M", sol="plancher_bord_caillebotis", motif=lambda m, n, b: "verriere_bord" if m in "gd" and abs(n) < 2 else None)
    s.pan("verriere_bord", -4, 4, 2, 10, y=5); [s.m("poutre_bord", x, 5, p, "z") for x in () for p in range(2, 11)]
    for x in (-5, -3, 3, 5): s.rang("bac_plantes", x, x, 0, 2, 10, "east" if x < 0 else "west")
    [s.m("arbuste_bord", x, 0, 11) for x in (-2, 0, 2)]; s.m("bidon_bord", 5, 0, 11); s.m("bidon_bord", -5, 0, 11); s.pan("plancher_bord_guide", -1, 1, 1, 10); [s.m("applique_bord", x, 2, 1, "north") for x in (-3, 4)]; [s.m("applique_bord", x, 2, 11) for x in (-3, 3)]; s.vues = {"vue": ((.5, 1.8, .4), (.5, 1.4, -9), 94)}; return s
@salle
def base_energie():
    s = base("base_energie", "Base : énergie et air", 13, 13, 6, "Batteries, pile de secours, recyclage de l'air et réserve d'eau : une base qui tient seule.", niv="0 1 2 L 0 1", mur="paroi_bord_double", sol="plancher_bord", mont="montant_bord", plaf="plafond_bord_conduites", montants=(4, 8))
    s.geant("battery_bank", -4, 0, 9); s.geant("water_tank", 0, 0, 9); s.geant("atmo_recycler", 4, 0, 9); s.geant("fuel_cell", -4, 0, 4, "east"); s.geant("hvac", 4, 0, 4, "west"); [s.m("tableau_electrique", x, 1, 1, "north") for x in (-3, -4)]; s.pan("plancher_bord_soute", -5, 5, 7, 7); cables(s, -2, 2); lampes(s, (0, 3), (-4, 6), (4, 6), (0, 7)); s.m("extincteur_mural", 4, 1, 1, "north"); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1.4, -9), 94)}; return s
@salle
def base_noeud():
    s = base("base_noeud", "Base : nœud", 9, 9, 4, "Quatre côtés, quatre modules : le centre d'une base qui s'étend.", montants=(1, 7, 997, 1003), motif=lambda m, n, b: None)
    s.m("holo_bord", 0, 0, 4); [s.m("tabouret_bord", x, 0, p) for x, p in ((-1, 4), (1, 4), (0, 3), (0, 5))]; [s.colonne(x, p, 0, 3) for x in (-3, 3) for p in (1, 7)]; [s.m("ecran_bord", x, 1, 1, "north") for x in (2, -2)] if False else None; s.pan("plancher_bord_hexagonal", -2, 2, 2, 6); s.set(2, 1, 1, "plaque_module[facing=north]"); s.vide(3, 3, 1, 1, 1, 1) if False else None; lampes(s, (-2, 2), (2, 2), (-2, 6), (2, 6), y=3); s.colonne(3, 1, 0, 3); s.vues = {"vue": ((-2.4, 1.8, -1), (2, 1, -6), 92)}; return s
