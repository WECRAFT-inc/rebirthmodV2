# La pièce centrale sur deux étages, les dômes, ce que le vaisseau avait et que les bases n'avaient pas, et quelques modules de plus.
import math, random
del SALLES["colonie_centre"]
def lumb(s, *Q, y=None):
    for x, p in Q: s.m("plafonnier_bord", x, s.haut - 1 if y is None else y, p, "down")
def garde_vide(s, x0, x1, p0, p1, y, trous=()):
    """Garde-corps au bord d'un vide : sur les cases qui l'entourent, tourné vers lui."""
    for x in range(x0 - 1, x1 + 2):
        for p in range(p0 - 1, p1 + 2):
            c = dict(east=x == x0 - 1 and p0 <= p <= p1, west=x == x1 + 1 and p0 <= p <= p1, north=p == p0 - 1 and x0 <= x <= x1, south=p == p1 + 1 and x0 <= x <= x1)
            if any(c.values()) and (x, p) not in trous: s.set(x, y, p, "garde_corps_bord[" + ",".join(f"{k}={str(v).lower()}" for k, v in sorted(c.items())) + "]")
def marches(s, xs, p0, n, y0=0):
    """Volée de marches vers le fond ; dessous, plein."""
    for x in xs:
        for i in range(n):
            s.set(x, y0 + i, p0 + i, "escalier_bord[facing=north,half=bottom,shape=straight,waterlogged=false]")
            for y in range(y0, y0 + i): s.set(x, y, p0 + i, s.par("paroi_bord_double", x, y, p0 + i))
@salle
def colonie_centre():
    """Le Cœur est la première machine du plan : tout se monte autour de lui, et l'entrée est derrière celui qui le pose."""
    s = base("colonie_centre", "Colonie : pièce centrale", 21, 21, 12, "Deux étages autour du Cœur : en bas l'accueil et la vie commune, en haut le poste de la colonie et une galerie sous la verrière.", niv="0 1 2 L M 0 1 2 L 0 1 2", mur="paroi_bord_bandeau", sol="plancher_bord_dalles", plaf="plafond_bord_coffre", montants=(4, 16, 994, 1006),
             motif=lambda m, n, b: "verriere_bord" if b == 2 and abs(n) < 2 or b == 3 and n == 0 else "paroi_bord_double" if b == 1 else None)
    s.geant("coeur_colonie", 0, 0, 8)
    s.rem(-4, 4, -1, -1, 6, 14, lambda x, y, p: f"plancher_bord_lumineux[ambiance=jour,facing=down,px={(x + 1) % 3},pz={(s.d // 2 - p + 1) % 3}]" if max(abs(x), abs(p - 10)) == 4 else s.par("plancher_bord_hexagonal", x, 1, p)); s.pan("plancher_bord_guide", -1, 1, 1, 5)
    # l'étage : une dalle autour du vide central
    for x in range(-9, 10):
        for p in range(1, 20):
            if abs(x) <= 4 and 6 <= p <= 14: continue
            s.set(x, 4, p, s.par("plancher_bord_dalles", x, 1, p) if max(abs(x), abs(p - 10)) == 5 else s.par("moquette_bord_petrole" if p > 14 else "plancher_bord_clair", x, 1, p))
    [s.colonne(x, p, 0, 3) for x in (-5, 5) for p in (5, 15)]; garde_vide(s, -4, 4, 6, 14, 5)
    for q in (-1, 1):
        f = deuxcotes(q); X = (q * 8, q * 9); marches(s, X, 2, 5); [s.c.pop((x, 4, p), None) for x in X for p in range(1, 6)]
        for p in range(1, 6): s.set(q * 7, 5, p, "garde_corps_bord[east=%s,north=false,south=false,west=%s]" % (("true", "false") if q > 0 else ("false", "true")))
        # rez-de-chaussée
        s.m("arbuste_bord", q * 9, 0, 13); s.rang("bac_plantes", q * 9, q * 9, 0, 14, 15, f); [s.m("casier_bord", q * 7, 0, p, "west" if q > 0 else "east") for p in (3, 4)]; s.rang("cordon_lumineux", q * 9, q * 9, 0, 8, 8, f)
        lumb(s, (q * 7, 8), (q * 7, 12), (q * 3, 3), (q * 7, 17), (q * 3, 17), y=3)
        # galerie
        [s.m("applique_bord", q * 9, 7, p, f) for p in (7, 13)]; s.m("arbuste_bord", q * 9, 5, 7); s.m("lampadaire_bord", q * 6, 5, 16); lumb(s, (q * 7, 4), (q * 7, 10), (q * 7, 16), (q * 3, 17), (q * 3, 3), y=11)
    # en bas à gauche : se retrouver ; à droite : la cuisine de quart
    s.rang("canape_bord", -9, -9, 0, 17, 18, "east"); s.rang("canape_bord", -7, -5, 0, 19, 19); s.m("table_basse", -7, 0, 17); s.m("fauteuil_bord", -5, 0, 17, "west"); s.m("lampadaire_bord", -9, 0, 19)
    s.rang("comptoir_bord", 5, 9, 0, 19, 19); s.m("evier_bord", 7, 0, 19); s.m("cuisson_bord", 6, 0, 19); s.rang("placard_haut", 5, 9, 2, 19, 19); s.m("machine_cafe", 8, 1, 19); s.m("refrigerateur_bord", 9, 0, 17, "west"); s.rang("table_mess", 5, 6, 0, 16, 16) ; [s.m("tabouret_bord", x, 0, p) for x in (5, 6) for p in (17,)]
    s.rang("tableau_affichage", -5, -4, 1, 1, 1, "north"); s.m("borne_bord", 5, 1, 1, "north"); s.m("fontaine_eau", -3, 0, 1, "north"); s.m("extincteur_mural", 4, 1, 1, "north"); s.m("drapeau_colonie", -5, 0, 3, "south"); s.m("drapeau_colonie", 5, 0, 3, "south"); [s.m("panneau_sortie", 0, 3, 1, "north")]
    # en haut au fond : le poste de la colonie
    s.rang("pupitre_bord", -5, 5, 5, 19, 19); [s.m("chaise_bord", x, 5, 18, "north") for x in (-4, -2, 2, 4)]; [s.m("ecran_bord", x, 6, 19) for x in (-5, 5)]; s.rang("table_mess", -1, 1, 5, 16, 16); s.m("holo_bord", 0, 6, 16); [s.m("baie_serveur", q * 9, 5, p, deuxcotes(q)) for q in (-1, 1) for p in (17, 18, 19)]; s.rang("tableau_affichage", -8, -7, 6, 19, 19)
    # galerie de gauche : lire ; de droite : travailler ; devant : regarder
    [s.m("bibliotheque_bord", -9, 5, p, "east") for p in (9, 11)]; s.m("fauteuil_bord", -8, 5, 10, "east"); s.m("fauteuil_bord", -8, 5, 12, "east"); s.m("table_jeu", -7, 5, 8); s.rang("bureau_bord", 9, 9, 5, 9, 11, "west"); s.m("chaise_bord", 8, 5, 10, "east"); s.m("lampe_bureau", 9, 6, 9, "west"); s.m("fauteuil_bord", 8, 5, 12, "west")
    s.rang("canape_bord", -2, 2, 5, 3, 3); s.rang("bac_plantes", -4, 4, 5, 1, 1, "north"); [s.m("pouf_bord", x, 5, 4) for x in (-4, 4)]
    # la verrière et ses nervures
    s.pan("verriere_bord", -4, 4, 6, 14, y=12); [s.m("poutre_bord", x, 11, p, "z") for x in (-2, 2) for p in range(5, 16)]; [s.m("poutre_bord", x, 11, p, "x") for p in (8, 12) for x in range(-5, 6) if abs(x) != 2]
    s.porte(-1, 0, 0); s.vues = {"entrée": ((.5, 1.7, -.4), (.5, 3.6, -12), 96), "galerie": ((-8.2, 7.4, -3.4), (3, 4, -13), 94), "poste": ((4.6, 7.2, -14.6), (-4, 5.6, -19.4), 96)}; return s

# ================================================================ dômes
def dome(id, nom, R, H, texte, sol="plancher_bord_dalles", mur="paroi_bord_lisse", nerv=8, rosace=None):
    """Coupole de verre sur un mur bas. R : rayon ; H : hauteur de la coupole au-dessus du mur ; rosace : autre sol au centre (matière, rayon)."""
    s = Salle(id, "Dôme : " + nom, 2 * R + 1, 2 * R + 1, -1, 3 + H, texte); s.serie = "base"; s.rond = True; s.mur_, s.sol_, s.plaf_, s.mont_ = mur, sol, "plafond_bord_clair", "montant_bord_clair"; s.nue = set()
    ray = lambda y: R + .5 if y <= 3 else (R + .5) * math.sqrt(max(0, 1 - ((y - 3) / (H + .45)) ** 2)); plein = lambda x, y, p: y >= -1 and math.hypot(x, p - R) <= ray(y); anneau = 3 + max(2, round(H * .55))
    for x in range(-R, R + 1):
        for p in range(0, 2 * R + 1):
            d = math.hypot(x, p - R)
            for y in range(-1, 4 + H):
                if not plein(x, y, p): continue
                bord = not all(plein(x + a, y, p + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))); P = lambda n, r: f"{n}[px={(x + 1) % 3},py={r},pz={(R - p + 1) % 3}]"
                if y == -1: s.set(x, y, p, P("montant_bord_clair" if bord else rosace[0] if rosace and d <= rosace[1] else sol, 1)); s.nue.add((x, y, p)); continue
                if not bord and plein(x, y + 1, p): continue
                a = math.atan2(x, p - R) + math.pi / nerv; k = abs((a % (2 * math.pi / nerv)) - math.pi / nerv); rib = d * math.sin(math.pi / nerv - k) < .62 if d > 1.7 else False
                s.nue.add((x, y, p))
                if d < 1.7 and y > 3: s.set(x, y, p, f"plafond_bord_lumineux[ambiance=jour,facing=down,px={(x + 1) % 3},pz={(R - p + 1) % 3}]")
                elif y == 3: s.set(x, y, p, f"paroi_bord_eclairee[ambiance=jour,facing=down,px={(x + 1) % 3},pz={(R - p + 1) % 3}]")
                elif rib or y == anneau and bord: s.set(x, y, p, "paroi_bord_lisse[px=1,py=1,pz=1]")
                elif y < 3: s.set(x, y, p, P(mur, y))
                else: s.set(x, y, p, "verriere_bord[px=1,py=1,pz=1]")
    s.vide(-1, 1, 0, 2, 0, 0); s.set(2, 1, 1, "plaque_module[facing=north]") if (2, 1, 0) in s.c and (2, 1, 1) not in s.c else s.set(3, 1, 1, "plaque_module[facing=north]")
    s.dedans = lambda x, p, m=1.0: math.hypot(x, p - R) <= R - m; s.vues = {"vue": ((.5, 1.9, -.6), (.5, 2.6, -R), 98), "haut": ((R * .62, 2 + H * .55, -R * .55), (-R * .4, 0, -R * 1.3), 96)}
    return s
def couronne(s, id, r, n, y=0, ph=0., saute=2, f=True, **k):
    """n meubles en cercle, tournés vers le centre ; les quatre allées restent libres (saute : demi-largeur)."""
    R = s.R; vu = set()
    for i in range(n):
        a = 2 * math.pi * (i + ph) / n; x, z = round(math.sin(a) * r), round(math.cos(a) * r); p = R + z
        if (x, p) in vu or abs(x) < saute or abs(z) < saute or (x, y, p) in s.c: continue
        vu.add((x, p)); s.m(id, x, y, p, ("west" if x > 0 else "east") if abs(x) >= abs(z) else ("south" if z > 0 else "north"), **k) if f else s.m(id, x, y, p, **k)
def allees(s, n="plancher_bord_clair", l=1, r=None):
    R = s.R; r = r or R - 1
    for x in range(-r, r + 1):
        for p in range(1, 2 * R):
            if (abs(x) <= l or abs(p - R) <= l) and s.dedans(x, p, .6) and (x, -1, p) in s.c: s.set(x, -1, p, s.par(n, x, 1, p)); s.nue.add((x, -1, p))
def herbe(s, cond, g=3):
    rr = random.Random(g)
    for x in range(-s.R, s.R + 1):
        for p in range(0, s.d):
            if s.dedans(x, p, .7) and cond(x, p - s.R) and (x, 0, p) not in s.c: s.set(x, -1, p, "minecraft:moss_block"); s.nue.add((x, -1, p)); rr.random() < .12 and s.set(x, 0, p, "minecraft:moss_carpet")
def bosquet(s, Q, g=5):
    rr = random.Random(g); [s.set(x, 0, s.R + z, rr.choice(("minecraft:azalea", "minecraft:flowering_azalea", "minecraft:fern", "minecraft:short_grass"))) for x, z in Q if (x, 0, s.R + z) not in s.c or "carpet" in s.c[x, 0, s.R + z]]
@salle
def dome_nu():
    s = dome("dome_nu", "à aménager", 8, 6, "Une coupole vide, son sol et sa lumière : le reste est à vous."); couronne(s, "borne_lumineuse", 6, 12, saute=2); return s
@salle
def dome_grand_nu():
    s = dome("dome_grand_nu", "grand, à aménager", 14, 10, "Vingt-neuf blocs de large et rien dedans : de quoi y bâtir tout un quartier.", nerv=8, rosace=("plancher_bord_hexagonal", 5)); couronne(s, "lampadaire_colonie", 11, 12, saute=3); return s
@salle
def dome_jardin():
    s = dome("dome_jardin", "jardin", 8, 7, "De la mousse, des fleurs et un grand arbre : l'endroit où l'on va respirer.", mur="paroi_bord_lattes"); allees(s, "plancher_bord_dalles", 1); herbe(s, lambda x, z: (abs(x) > 1 and abs(z) > 1) or math.hypot(x, z) < 2.9); s.arbre(0, 8, 6, "cherry", 3, 2.9)
    for q in (-1, 1): [s.rang("banc_mess", q * 4, q * 4, 0, 8 + d, 8 + d, "west" if q < 0 else "east") for d in ()]; s.rang("banc_mess", min(q * 4, q * 5), max(q * 4, q * 5), 0, 9 if q < 0 else 7, 9 if q < 0 else 7, "south" if q < 0 else "north"); s.m("lampadaire_colonie", q * 4, 0, 3); s.m("lampadaire_colonie", q * 4, 0, 13)
    bosquet(s, [(x, z) for x in range(-6, 7) for z in range(-6, 7) if (x * 7 + z * 13) % 5 == 0 and abs(x) > 2 and abs(z) > 2 and math.hypot(x, z) < 6.6]); return s
@salle
def dome_foret():
    s = dome("dome_foret", "forêt", 15, 12, "Quatre grands arbres, un sous-bois et un sentier : une forêt entière sous le verre.", mur="paroi_bord_lattes", nerv=8)
    herbe(s, lambda x, z: not (abs(x + round(1.6 * math.sin(z * .45))) <= 1 or abs(z - round(1.6 * math.sin(x * .4))) <= 1)); s.rem(0, 0, -1, -1, 0, 0, lambda x, y, p: s.par("plancher_bord_dalles", x, 1, p)); [s.nue.add(q) for q in list(s.c) if q[1] == -1]
    bosquet(s, [(x, z) for x in range(-13, 14) for z in range(-13, 14) if (x * 5 + z * 11) % 7 == 0 and math.hypot(x, z) < 13.4 and abs(x) > 2 and abs(z) > 2], 9); [s.arbre(x, 15 + z, h, e, i, r, l) for i, (x, z, h, e, r, l) in enumerate(((-7, -7, 8, "oak", 3, None), (7, -6, 9, "birch", 2.5, None), (-6, 7, 9, "birch", 2.5, None), (7, 7, 8, "oak", 3, ("oak_leaves", "oak_leaves", "azalea_leaves")), (-11, 1, 5, "oak", 2.3, ("azalea_leaves", "flowering_azalea_leaves")), (11, 2, 5, "oak", 2.3, ("azalea_leaves", "flowering_azalea_leaves"))))]; couronne(s, "lanterne_bord", 4, 8, saute=2, f=False); [s.m("banc_mess", x, 0, 15 + z, f) for x, z, f in ((-3, 3, "east"), (3, -3, "west"), (3, 3, "west"), (-3, -3, "east"))]; couronne(s, "borne_lumineuse", 13, 16, saute=3, f=False); return s
@salle
def dome_cultures():
    s = dome("dome_cultures", "cultures", 11, 8, "Trois couronnes de bacs autour d'une cuve d'oxygène : de quoi nourrir toute la colonie.", sol="plancher_bord_caillebotis", nerv=8); s.geant("grand_cuve", 0, 0, 10); allees(s, "plancher_bord_clair", 1)
    couronne(s, "bac_tomates", 9, 60, saute=2); couronne(s, "bac_plantes", 7, 48, saute=2); couronne(s, "bac_plantes", 5, 34, saute=2); [s.m("mini_serre", x, 0, 11 + z, "south") for x, z in ((-3, -3), (3, -3), (-3, 3), (3, 3))]; [s.m("lampadaire_colonie", x, 0, 11 + z) for x, z in ((-2, -6), (2, 6))] if False else None; [s.m("bidon_bord", x, 0, p) for x, p in ((2, 2), (-2, 2))]; return s
@salle
def dome_habitat():
    s = dome("dome_habitat", "habitations", 11, 8, "Huit alcôves sous le verre, chacune avec son lit et son armoire, autour d'une place commune.", sol="plancher_bord_clair", mur="paroi_bord_lattes", rosace=("moquette_bord_petrole", 4)); allees(s, "plancher_bord_guide" if False else "plancher_bord_dalles", 1)
    for sx in (-1, 1):
        for sz in (-1, 1):
            f = "west" if sx > 0 else "east"; g = "south" if sz > 0 else "north"; X = lambda a: sx * a; Z = lambda a: 11 + sz * a
            for x, z in ((8, 3), (7, 3), (6, 3), (3, 8), (3, 7), (3, 6)): [s.set(X(x), y, Z(z), s.par("paroi_bord_lattes", X(x), y, Z(z))) for y in range(3)]
            for x, z in ((6, 6),): s.colonne(X(x), Z(z), 0, 2)
            s.m("couchette_bord", X(8), 0, Z(4), f) if False else None
            s.m("couchette_bord", X(8), 0, Z(4), f); s.m("armoire_bord", X(8), 0, Z(5), f); s.m("lampadaire_bord", X(7), 0, Z(6)); s.m("couchette_bord", X(4), 0, Z(8), g); s.m("armoire_bord", X(5), 0, Z(8), g); s.m("pouf_bord", X(5), 0, Z(5))
    s.m("table_basse", 0, 0, 11); s.rang("canape_bord", -1, 1, 0, 13, 13); s.rang("canape_bord", -1, 1, 0, 9, 9, "north"); [s.m("arbuste_bord", x, 0, 11 + z) for x in (-3, 3) for z in (-3, 3)]; s.m("suspension_bord", 0, 0, 11) if False else None; return s
@salle
def dome_place():
    s = dome("dome_place", "grand-place", 13, 10, "Le monument au centre, des bancs, des étals : c'est là que la colonie se rassemble.", sol="plancher_bord_regolithe", mur="paroi_bord_imprimee", nerv=8, rosace=("plancher_bord_hexagonal", 5)); s.geant("grand_monument", 0, 0, 12); allees(s, "plancher_bord_dalles", 1)
    couronne(s, "banc_mess", 5, 20, saute=2); couronne(s, "lampadaire_colonie", 7, 8, ph=.5, saute=3); couronne(s, "arbuste_bord", 9, 16, saute=4)
    for sx in (-1, 1):
        for sz in (-1, 1): x0, x1 = sorted((sx * 5, sx * 7)); p = 13 + sz * 9; s.rang("comptoir_bord", x0, x1, 0, p, p, "south" if sz < 0 else "north") if False else s.rang("comptoir_bord", x0, x1, 0, p, p, "north" if sz < 0 else "south"); s.m("caisse_bord", sx * 5, 1, p); s.m("plateau_repas", sx * 7, 1, p)
    [s.m("drapeau_colonie", x, 0, p, f) for x, p, f in ((-3, 2, "south"), (3, 2, "south"))]; return s
@salle
def dome_planetarium():
    s = dome("dome_planetarium", "planétarium", 10, 9, "Le système entier tourne au-dessus des sièges ; on vient y apprendre le ciel.", sol="moquette_bord_petrole", mur="paroi_bord_acoustique"); s.geant("grand_planetaire", 0, 0, 8); allees(s, "plancher_bord_guide" if False else "plancher_bord_resine", 1)
    couronne(s, "fauteuil_bord", 5, 18, saute=2); couronne(s, "fauteuil_bord", 7, 26, saute=2); couronne(s, "pupitre_bord", 9, 12, ph=.5, saute=4); couronne(s, "borne_lumineuse", 8, 8, ph=.5, saute=3, f=False); return s
@salle
def dome_industrie():
    s = dome("dome_industrie", "atelier lourd", 14, 10, "Presse, bras robotisé, pont roulant et turbine : de quoi fabriquer gros.", sol="plancher_bord_larme", mur="paroi_bord_tole", nerv=8); allees(s, "plancher_bord_soute", 1)
    s.geant("grand_pont", 0, 0, 12); s.geant("grand_presse", -8, 0, 8); s.geant("grand_bras", 8, 0, 8); s.geant("grand_turbine", -7, 0, 18); s.geant("grand_conteneur", 7, 0, 17); s.geant("grand_transfo", -4, 0, 4); s.geant("grand_pompe", 5, 0, 4)
    couronne(s, "rayonnage_bord", 12, 26, saute=4); [s.m("projecteur_chantier", x, 0, p) for x, p in ((-4, 9), (4, 9), (-4, 20), (4, 20))]; [s.m("etabli_bord", x, 0, 24, droite=x < 2, gauche=x > -2) for x in ()]; return s

# ================================================================ ce que le vaisseau a, à la mode des bases
def enbase(src, id, nom, texte, mur, sol, plaf=None, mont="montant_bord_clair", fenetre=None):
    """La salle du bord, dans une coque de base : autres parois, jours sur l'extérieur, balises de toit."""
    s = SALLES[src](); s.id, s.nom, s.texte, s.serie = id, "Base : " + nom, texte, "base"; R, D = s.R, s.d - 1; e = lambda st: st.split("[")[1] if "[" in st else ""
    for q in s.nue:
        st = s.c.get(q)
        if not st or st.startswith("#"): continue
        n = st.split(":")[1].split("[")[0]; x, y, p = q; r = None
        if n in ("paroi_bord_eclairee",) or "lumineu" in n or n == "verriere_bord": continue
        if n.startswith("paroi_bord"):
            r = mur; c = p if abs(x) == R else x
            if fenetre and fenetre(x, y, p, abs(x) == R): r = "verriere_bord"
        elif n.startswith("montant_bord"): r = mont
        elif y == s.bas and n in ("plancher_bord", "plancher_bord_hexagonal", "plancher_bord_caillebotis"): r = sol
        elif y == s.haut and n.startswith("plafond_bord") and plaf: r = plaf
        if r: s.c[q] = f"rebirth:{r}[" + e(st)
    [s.m("balise_bord", x, s.haut + 1, p, "up") for x in (-R, R) for p in (0, D)]; return s
jour = lambda *ys: (lambda x, y, p, cote: cote and y in ys)
@salle
def base_commandement(): return enbase("commandement", "base_commandement", "poste de commandement", "La barre en moins, la vue en plus : les postes, la table holographique et de grandes vitres sur le terrain.", "paroi_bord_beton", "plancher_bord_dalles", fenetre=lambda x, y, p, c: c and 1 <= y <= 2 and p in (10, 11, 12)) if False else poste_base()
def poste_base():
    s = base("base_commandement", "Base : poste de commandement", 17, 15, 6, "La table holographique, six pupitres et de grandes vitres sur le terrain : on y suit tout ce qui sort et tout ce qui rentre.", niv="0 1 2 L 0 1", mur="paroi_bord_beton", sol="plancher_bord_dalles", plaf="plafond_bord_acoustique", montants=(4, 10, 995, 1005), motif=lambda m, n, b: "verriere_bord" if b == 1 and (m == "f" and abs(n) < 2 or m in "gd" and n == 0) else None)
    s.pan("moquette_bord_petrole", -3, 3, 4, 10); s.set(0, 0, 7, "bridge_holotable[facing=south,part=single]"); s.rang("pupitre_bord", -4, 4, 0, 13, 13); [s.m("chaise_bord", x, 0, 12, "north") for x in (-3, 0, 3)]
    for q in (-1, 1): f = deuxcotes(q); s.rang("pupitre_bord", q * 7, q * 7, 0, 6, 8, f); s.m("chaise_bord", q * 6, 0, 7, "west" if q < 0 else "east"); [s.m("baie_serveur", q * 7, 0, p, f) for p in (2, 3)]; s.rang("ecran_bord", q * 7, q * 7, 2, 10, 12, f); s.rang("bureau_bord", q * 7, q * 7, 0, 10, 12, f); s.m("arbuste_bord", q * 7, 0, 13); [s.m("fauteuil_bord", q * 3, 0, p, "west" if q < 0 else "east") for p in (6, 8)]
    s.rang("tableau_affichage", -6, -4, 1, 1, 1, "north"); s.m("extincteur_mural", 5, 1, 1, "north"); s.lum((0, 0)); lumb(s, (-5, 3), (5, 3), (-5, 8), (5, 8), (0, 12), (-4, 12), (4, 12)); s.vues = {"vue": ((.5, 1.9, .4), (.5, 1.2, -11), 96)}; return s
@salle
def base_reunion():
    s = base("base_reunion", "Base : salle du conseil", 13, 13, 4, "Une table ronde de pupitres, un tableau, une vitre : la colonie y décide.", mur="paroi_bord_lattes", sol="moquette_bord_rouille", plaf="plafond_bord_acoustique", motif=lambda m, n, b: "verriere_bord" if m == "f" and abs(n) < 2 else None)
    s.rang("table_mess", -2, 2, 0, 5, 5); s.rang("table_mess", -2, 2, 0, 7, 7, "north"); s.rang("table_mess", -2, 2, 0, 6, 6) ; s.m("holo_bord", 0, 1, 6); [s.m("fauteuil_bord", x, 0, p, f) for x in (-2, 0, 2) for p, f in ((3, "south"), (9, "north"))]; [s.m("fauteuil_bord", x, 0, 6, f) for x, f in ((-4, "west"), (4, "east"))]
    for q in (-1, 1): f = deuxcotes(q); s.rang("ecran_bord", q * 5, q * 5, 1, 5, 7, f); s.m("arbuste_bord", q * 5, 0, 11); s.m("lampadaire_bord", q * 5, 0, 2); [s.m("suspension_bord", q * 2, 3, p) for p in (5, 7)]
    s.m("machine_cafe", -4, 1, 1, "north"); s.rang("comptoir_bord", -5, -4, 0, 1, 1, "north"); s.rang("tableau_affichage", 4, 5, 1, 1, 1, "north") if False else s.m("afficheur_bord", 5, 1, 1, "north"); lumb(s, (0, 2), (0, 10), (-4, 9), (4, 9)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 98)}; return s
@salle
def base_sanitaires():
    s = base("base_sanitaires", "Base : sanitaires", 11, 11, 4, "Trois douches, trois toilettes, des lavabos sous un long miroir ; on y laisse la poussière du dehors.", mur="paroi_bord_medicale", sol="plancher_bord_resine")
    [s.m("douche_bord", -4, 0, p, "east") for p in (3, 5, 7)]; [s.m("toilettes_bord", 4, 0, p, "west") for p in (3, 5, 7)]; [[s.set(q * a, y, p, s.par("paroi_bord_lisse", q * a, y, p)) for y in (0, 1)] for q in (-1, 1) for a in (3, 4) for p in (2, 4, 6, 8)]
    [s.m("lavabo_bord", x, 0, 9) for x in (-2, -1, 1, 2)]; [s.m("miroir_bord", x, 1, 9) for x in (-2, -1, 1, 2)]; s.rang("banc_mess", 0, 0, 0, 4, 6, "east"); [s.m("casier_bord", x, 0, 1, "north") for x in (-4, -3)]; s.m("poubelle_bord", 4, 0, 1, "north"); s.m("plante_bord", 0, 0, 9); lumb(s, (0, 3), (0, 7), (-3, 5), (3, 5)); s.pan("plancher_bord_caillebotis", -4, -3, 3, 7); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -8), 98)}; return s
@salle
def base_securite():
    s = base("base_securite", "Base : poste de garde", 13, 13, 4, "Les écrans de surveillance, un râtelier de casiers et deux cellules vitrées.", mur="paroi_bord_blindee", sol="plancher_bord_dalles", mont="montant_bord", motif=lambda m, n, b: None)
    s.rang("bureau_bord", -2, 2, 0, 5, 5, "south"); s.m("fauteuil_bord", 0, 0, 4, "south"); s.m("ecran_bord", -1, 1, 5); s.m("lampe_bureau", 2, 1, 5); s.rang("ecran_bord", 5, 5, 1, 2, 6, "west"); s.rang("pupitre_bord", 5, 5, 0, 2, 6, "west"); [s.m("chaise_bord", 4, 0, p, "east") for p in (3, 5)]; [s.m("casier_bord", -5, 0, p, "east") for p in (2, 3, 4, 5, 6)]
    s.mur(-5, 5, 0, 2, 8, 8, "verriere_bord"); s.rem(-5, 5, 3, 3, 8, 8, lambda x, y, p: s.par("montant_bord", x, y, p)); s.mur(0, 0, 0, 2, 9, 11, "paroi_bord_blindee"); s.rem(0, 0, 3, 3, 9, 11, lambda x, y, p: s.par("montant_bord", x, y, p)); [s.vide(x, x, 0, 1, 8, 8) for x in (-2, 2)]
    for q in (-1, 1): f = deuxcotes(q); s.m("couchette_bord", q * 4, 0, 10, f); s.m("toilettes_bord", q * 1, 0, 11); s.m("tube_lumineux", q * 5, 2, 9, f)
    s.m("extincteur_mural", -3, 1, 1, "north"); s.m("borne_bord", 5, 1, 1, "north"); lumb(s, (0, 3), (-3, 5), (3, 6), (-3, 10), (3, 10)); s.m("gyrophare_bord", 0, 3, 7, "down"); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 98)}; return s
@salle
def base_sport():
    s = base("base_sport", "Base : salle de sport", 15, 13, 5, "Pour garder ses os sous une petite gravité : tapis, bancs, sacs, et la vue sur le terrain.", niv="0 1 2 L 0", mur="paroi_bord_lisse", sol="plancher_bord_caoutchouc", plaf="plafond_bord_lames", motif=lambda m, n, b: "verriere_bord" if m == "f" and abs(n) < 2 else None)
    [s.m("tapis_course", x, 0, 9, "south") for x in (-3, -1, 1, 3)]; [s.m("banc_musculation", 5, 0, p, "west") for p in (3, 6)]; [s.m("sac_frappe", -6, 0, p) for p in (3, 5, 7)]; s.pan("moquette_bord_petrole", -3, 2, 3, 6); s.m("fontaine_eau", 4, 0, 1, "north") ; [s.m("casier_bord", x, 0, 1, "north") for x in (-6, -5, -4)]; s.rang("banc_mess", -3, -2, 0, 1, 1, "north"); s.rang("ecran_bord", 6, 6, 2, 9, 10, "west"); [s.m("arbuste_bord", x, 0, 11) for x in (-6, 6)]
    lumb(s, (-4, 3), (0, 3), (4, 3), (-4, 8), (0, 8), (4, 8)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 98)}; return s
@salle
def base_salon():
    s = base("base_salon", "Base : veillée", 13, 13, 4, "Des fauteuils, des livres, un aquarium : on y attend l'aube ensemble.", mur="paroi_bord_lattes", sol="moquette_bord_rouille", plaf="plafond_bord_coffre", motif=lambda m, n, b: "verriere_bord" if m in "gd" and n == 0 else None)
    s.geant("grand_aquarium", 0, 0, 10); s.rang("canape_bord", -1, 1, 0, 5, 5, "south"); s.m("table_basse", 0, 0, 7); [s.m("fauteuil_bord", x, 0, 7, f) for x, f in ((-3, "west"), (3, "east"))]; [s.m("bibliotheque_bord", -5, 0, p, "east") for p in (2, 3, 8, 9)]; s.m("table_jeu", 4, 0, 3); [s.m("pouf_bord", x, 0, 3) for x in (3, 5)]; [s.m("lampadaire_bord", x, 0, p) for x, p in ((-5, 4), (5, 9), (-4, 11), (4, 11))]; s.m("machine_cafe", -4, 1, 1, "north"); s.rang("comptoir_bord", -5, -4, 0, 1, 1, "north"); [s.m("arbuste_bord", x, 0, 11) for x in (-5, 5)]
    lumb(s, (0, 3), (0, 8)); [s.m("suspension_bord", x, 3, 7) for x in (-3, 3)]; s.vues = {"vue": ((.5, 1.8, .4), (.5, 1.1, -9), 98)}; return s
@salle
def base_cabines():
    s = base("base_cabines", "Base : chambres", 15, 15, 4, "Six chambres fermées de part et d'autre d'un couloir, chacune avec sa fenêtre.", mur="paroi_bord_lisse", sol="plancher_bord_clair", motif=lambda m, n, b: "verriere_bord" if m in "gd" and n in (-2, 0, 2) and b == 1 and False else None); s.pan("plancher_bord_guide", -1, 1, 1, 13)
    for q in (-1, 1):
        f = deuxcotes(q); s.mur(q * 2, q * 2, 0, 2, 1, 13, "paroi_bord_lattes"); s.rem(q * 2, q * 2, 3, 3, 1, 13, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.pan("moquette_bord_petrole", min(q * 3, q * 6), max(q * 3, q * 6), 1, 13)
        for p in (5, 9): s.mur(min(q * 3, q * 6), max(q * 3, q * 6), 0, 2, p, p, "paroi_bord_lisse"); s.rem(min(q * 3, q * 6), max(q * 3, q * 6), 3, 3, p, p, lambda x, y, p: s.par("montant_bord_clair", x, y, p))
        for p in (1, 6, 10): s.vide(q * 2, q * 2, 0, 1, p + 1, p + 1); s.m("couchette_bord", q * 5, 0, p, f) if (3, 1, 1) not in s.c or p > 1 or q < 0 else s.m("couchette_bord", q * 5, 0, p, f); s.rem(q * 7, q * 7, 1, 1, p + 1, p + 1, s.par("verriere_bord", q * 7, 1, p + 1)); s.rang("bureau_bord", q * 6, q * 6, 0, p + 1, p + 1, f); s.m("armoire_bord", q * 6, 0, p + 2, f); s.m("etagere_bord", q * 6, 2, p, f); s.m("chaise_bord", q * 5, 0, p + 1, "west" if q < 0 else "east"); lumb(s, (q * 4, p + 1))
    s.m("extincteur_mural", -1, 1, 13); s.m("plante_bord", 1, 0, 13); lumb(s, (0, 3), (0, 7), (0, 11)); s.vues = {"couloir": ((.5, 1.7, .4), (.5, 1.3, -9), 90), "chambre": ((3.4, 1.8, -7.4), (6.4, .7, -6.4), 104)}; return s
@salle
def base_logement():
    s = base("base_logement", "Base : maison du gouverneur", 13, 13, 4, "Un bureau, un salon, une chambre et sa salle d'eau : pour celui ou celle qui répond de la colonie.", mur="paroi_bord_beton", sol="plancher_bord_resine", plaf="plafond_bord_coffre", motif=lambda m, n, b: "verriere_bord" if m == "f" and abs(n) < 2 else None)
    s.mur(-2, -2, 0, 2, 7, 11, "paroi_bord_lattes"); s.mur(-5, -3, 0, 2, 7, 7, "paroi_bord_lattes"); s.rem(-2, -2, 3, 3, 7, 11, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.rem(-5, -3, 3, 3, 7, 7, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.vide(-2, -2, 0, 1, 8, 8); s.pan("moquette_bord", -5, -3, 8, 11); [s.m("couchette_bord", -4, 0, p, "east") for p in (10, 11)]; s.m("armoire_bord", -5, 0, 9, "east"); s.m("lampadaire_bord", -3, 0, 11)
    s.mur(2, 2, 0, 2, 7, 11, "paroi_bord_lisse"); s.mur(3, 5, 0, 2, 7, 7, "paroi_bord_lisse"); s.rem(2, 2, 3, 3, 7, 11, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.rem(3, 5, 3, 3, 7, 7, lambda x, y, p: s.par("montant_bord_clair", x, y, p)); s.vide(2, 2, 0, 1, 8, 8); s.pan("plancher_bord_medical", 3, 5, 8, 11); s.m("douche_bord", 5, 0, 11, "west"); s.m("toilettes_bord", 3, 0, 11); s.m("lavabo_bord", 5, 0, 9, "west"); s.m("miroir_bord", 5, 1, 9, "west"); lumb(s, (4, 9), (-4, 9))
    s.rang("bureau_bord", 4, 5, 0, 4, 4, "north"); s.m("fauteuil_bord", 4, 0, 5, "south"); s.m("lampe_bureau", 5, 1, 4, "north"); s.m("bibliotheque_bord", 5, 0, 2, "west"); s.rang("canape_bord", -5, -5, 0, 3, 5, "east"); s.m("table_basse", -3, 0, 4); s.m("fauteuil_bord", -3, 0, 2, "south"); s.m("drapeau_colonie", -5, 0, 1); [s.m("arbuste_bord", x, 0, 11) for x in (-1, 1)]; lumb(s, (0, 3), (-4, 4), (4, 4), (0, 9)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -9), 98), "bureau": ((-4.4, 1.9, -1.4), (4, .8, -5), 98)}; return s
@salle
def base_vie(): return enbase("vie", "base_vie", "support de vie", "Recycleur, électrolyseur, réservoir et climatisation : l'air et l'eau de toute une ville.", "paroi_bord_perforee", "plancher_bord_dalles", fenetre=lambda x, y, p, c: c and y in (3, 4) and p in (6, 7, 8))
@salle
def base_recyclage(): return enbase("recyclage", "base_recyclage", "recyclage", "Compacteur, cuve à biomasse et craqueur d'ammoniac : ici, rien ne se jette.", "paroi_bord_tole", "plancher_bord_dalles", fenetre=lambda x, y, p, c: c and y in (1, 2) and p in (6, 7, 8))
@salle
def base_ergols(): return enbase("ergols", "base_ergols", "station d'ergol", "De quoi refaire le plein des navettes sans remonter à bord.", "paroi_bord_tole", "plancher_bord_dalles", fenetre=lambda x, y, p, c: not c and p == 0 and y in (1, 2) and abs(x) in (10, 11))
@salle
def base_bouclier(): return enbase("bouclier", "base_bouclier", "bouclier", "Le projecteur sous sa coupole : il tient les tempêtes et le reste à distance.", "paroi_bord_beton", "plancher_bord_dalles", fenetre=lambda x, y, p, c: c and y in (5, 6) and p in (7, 8, 9))
@salle
def base_gravite(): return enbase("gravite", "base_gravite", "gravité", "Un cœur de gravité pour les mondes qui pèsent trop peu, ou beaucoup trop.", "paroi_bord_blindee", "plancher_bord_dalles", fenetre=lambda x, y, p, c: c and y in (5, 6) and p in (7, 8, 9))
@salle
def base_reacteur(): return enbase("reacteur", "base_reacteur", "réacteur", "Un réacteur à fusion posé sur le sol d'une planète : la colonie ne dépend plus de personne.", "paroi_bord_beton", "plancher_bord_dalles", fenetre=lambda x, y, p, c: c and y in (9, 10) and 10 <= p <= 12)

# ================================================================ d'autres modules de base
@salle
def base_tour():
    s = base("base_tour", "Base : tour de guet", 9, 9, 16, "Trois étages et une vigie vitrée : on voit venir le mauvais temps, et les visiteurs.", niv="0 1 2 L M 0 1 2 L M 0 1 2 L 0 1", mur="paroi_bord_beton", sol="plancher_bord_dalles", montants=(), motif=lambda m, n, b: "verriere_bord" if b == 3 or b == 4 or b == 2 and n == 0 else None)
    for y in (4, 9): s.rem(-3, 3, y, y, 1, 7, lambda x, y, p: s.par("plancher_bord_clair", x, 1, p)); s.c.pop((-3, y, 7))
    for y in range(0, 10): s.m("echelle_bord", -3, y, 7, "south") if (-3, y, 7) not in s.c else None
    s.rang("bureau_bord", 1, 3, 0, 7, 7); s.m("chaise_bord", 2, 0, 6, "north"); s.m("casier_bord", 3, 0, 2, "west"); s.m("casier_bord", 3, 0, 3, "west"); s.m("bidon_bord", -3, 0, 1); lumb(s, (0, 4), y=3)
    [s.m("couchette_bord", 2, 5, p, "west") for p in (2, 5)]; s.m("table_basse", -1, 5, 3); s.m("pouf_bord", -1, 5, 5); s.m("bibliotheque_bord", -3, 5, 2, "east"); lumb(s, (0, 4), y=8)
    s.rang("pupitre_bord", -1, 3, 10, 7, 7); s.rang("pupitre_bord", 3, 3, 10, 3, 5, "west"); s.m("fauteuil_bord", 1, 10, 5, "north"); s.m("station_meteo", -3, 10, 1); s.m("holo_bord", 0, 10, 3); lumb(s, (-2, 2), (2, 2), (2, 6)); s.vues = {"bas": ((.5, 1.8, .2), (.5, 1.4, -7), 100), "vigie": ((-2.4, 11.8, -1.4), (2, 10.8, -6), 104)}; return s
@salle
def base_ecole():
    s = base("base_ecole", "Base : école", 13, 13, 4, "Six pupitres, un tableau, une carte du ciel : les premiers enfants de la colonie.", mur="paroi_bord_lisse", sol="plancher_bord_damier", motif=lambda m, n, b: "verriere_bord" if m == "g" and abs(n) < 2 else "paroi_bord_lattes" if m == "d" else None)
    for x in (-3, 0, 3): [(s.m("bureau_bord", x, 0, p), s.m("chaise_bord", x, 0, p - 1, "south")) for p in (5, 8)]
    s.rang("tableau_affichage", -3, 3, 1, 11, 11); s.m("bureau_bord", -4, 0, 10, "south"); s.m("holo_bord", 4, 0, 10); [s.m("bibliotheque_bord", 5, 0, p, "west") for p in (3, 4, 5, 6)]; [s.m("plante_bord", -5, 0, p) for p in (2, 11)]; s.m("fontaine_eau", 5, 0, 8, "west"); [s.m("casier_bord", x, 0, 1, "north") for x in (-5, -4, -3)]; lumb(s, (-3, 4), (3, 4), (-3, 9), (3, 9), (0, 6)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1.1, -9), 98)}; return s
@salle
def base_bar():
    s = base("base_bar", "Base : cantine du port", 15, 13, 4, "Un long comptoir, des tables hautes, de la lumière basse : le premier lieu que trouvent les équipages de passage.", mur="paroi_bord_tole", sol="plancher_bord_damier", plaf="plafond_bord_conduites", mont="montant_bord", motif=lambda m, n, b: "verriere_bord" if m in "gd" and n == 0 else None)
    s.rang("comptoir_bord", -4, 4, 0, 9, 9); [s.m("tabouret_bord", x, 0, 8) for x in range(-4, 5, 2)]; s.rang("comptoir_bord", -6, 6, 0, 11, 11); s.rang("placard_haut", -6, 6, 2, 11, 11); s.m("evier_bord", -2, 0, 11); s.m("cuisson_bord", 2, 0, 11); s.m("machine_cafe", 3, 1, 9); s.m("distributeur_repas", -6, 0, 9, "east"); s.m("refrigerateur_bord", 6, 0, 9, "west"); [s.m("plateau_repas", x, 1, 9) for x in (-3, 1)]
    for q in (-1, 1): [s.m("table_jeu" if (q + p) % 4 else "table_basse", q * 4, 0, p) for p in (3, 6)]; [s.m("tabouret_bord", q * 4 + d, 0, p) for p in (3, 6) for d in (-1, 1)]; s.m("applique_bord", q * 6, 2, 3, deuxcotes(q)); s.m("arbuste_bord", q * 6, 0, 1); [s.m("suspension_bord", q * 4, 3, p) for p in (3, 6)]
    [s.m("suspension_bord", x, 3, 9) for x in (-3, 0, 3)]; lumb(s, (0, 4), (0, 11) if False else (0, 6)); s.vues = {"vue": ((.5, 1.8, .4), (.5, 1, -10), 98)}; return s
def ouverte(id, nom, w, d, haut, texte, sol="plancher_bord_dalles", bord="montant_bord"):
    """Module à ciel ouvert : une dalle, quatre bornes, une plaque près de l'entrée."""
    s = Salle(id, "Base : " + nom, w, d, -1, haut, texte); s.serie = "base"; s.mur_, s.sol_, s.plaf_, s.mont_ = "paroi_bord_beton", sol, "plafond_bord", bord; s.nue = set(); R, D = s.R, d - 1
    for x in range(-R, R + 1):
        for p in range(d): s.set(x, -1, p, s.par(bord if abs(x) == R or p in (0, D) else sol, x, 1, p)); s.nue.add((x, -1, p))
    [s.set(3, y, 0, s.par("montant_bord", 3, y, 0)) for y in (0, 1)]; s.set(3, 1, 1, "plaque_module[facing=north]"); [s.nue.add((3, y, 0)) for y in (0, 1)]; return s
@salle
def base_piste():
    s = ouverte("base_piste", "aire d'atterrissage", 23, 23, 4, "Une dalle balisée où poser une navette, ses feux, son mât et de quoi ravitailler.", sol="plancher_bord_beton" if False else "plancher_bord_dalles")
    for x in range(-10, 11):
        for p in range(1, 22):
            r = math.hypot(x, p - 11)
            if 8 <= r < 9.2: s.set(x, -1, p, s.par("plancher_bord_soute", x, 1, p))
            elif r < 8 and (abs(x) == 3 and abs(p - 11) <= 4 or p == 11 and abs(x) <= 3): s.set(x, -1, p, s.par("plancher_bord_resine", x, 1, p))
    for i in range(16): a = 2 * math.pi * i / 16; s.m("balise_bord", round(math.sin(a) * 10), 0, 11 + round(math.cos(a) * 10), "up")
    [s.m("projecteur_chantier", x, 0, p, f) for x, p, f in ((-10, 1, "north"), (10, 1, "north"), (-10, 21, "south"), (10, 21, "south"))]; s.m("station_meteo", -10, 0, 3); [s.m("bidon_bord", 10, 0, p) for p in (3, 4)]; s.m("bouteilles_bord", 9, 0, 3); s.m("extincteur_mural", 3, 1, 1, "north") if False else None; s.vues = {"vue": ((.5, 4.4, 2), (.5, 0, -12), 84)}; return s
@salle
def base_solaire():
    s = ouverte("base_solaire", "champ solaire", 19, 15, 4, "Quatre grands panneaux et leur transformateur, à ciel ouvert.", sol="plancher_bord_regolithe")
    [s.geant("grand_solaire", x, 0, p) for x in (-6, 6) for p in (2, 9)]; s.geant("grand_transfo", 0, 0, 10); s.pan("plancher_bord_dalles", -1, 1, 0, 9); [s.m("lampadaire_colonie", x, 0, 7) for x in (-2, 2)]; s.vues = {"vue": ((.5, 3.4, 3), (.5, 1, -9), 88)}; return s
@salle
def base_eoliennes():
    s = ouverte("base_eoliennes", "éoliennes", 21, 9, 10, "Trois éoliennes en ligne : là où il y a de l'air, il y a du courant.", sol="plancher_bord_regolithe")
    [s.geant("grand_eolienne", x, 0, 4) for x in (-7, 0, 7)]; [s.m("borne_lumineuse", x, 0, 1) for x in (-7, 7)]; [s.m("tableau_electrique", x, 0, 7, "south") for x in ()]; s.vues = {"vue": ((.5, 3.4, 9), (.5, 4.6, -5), 80)}; return s
@salle
def base_forage():
    s = ouverte("base_forage", "chantier de forage", 15, 15, 8, "Une tour, ses tiges, une pompe et des conteneurs : la colonie cherche ce qu'il y a dessous.", sol="plancher_bord_larme")
    s.geant("grand_forage", 0, 0, 5); s.geant("grand_pompe", -5, 0, 3); s.geant("grand_conteneur", 5, 0, 6); [s.m("projecteur_chantier", x, 0, p, f) for x, p, f in ((-6, 1, "north"), (6, 1, "north"), (-6, 13, "south"), (6, 13, "south"))]; [s.m("bidon_bord", -6, 0, p) for p in (8, 9)]; s.m("palette_bord", -5, 0, 11); s.m("caisse_bord", -5, 1, 11); s.vues = {"vue": ((.5, 3.4, 3), (.5, 3, -8), 88)}; return s

# ================================================================ vaisseau
@salle
def cinema():
    s = base_("cinema", "Salle de projection", 15, 17, 6, "0 1 2 L 0 1", "Quatre rangées de fauteuils face à un mur d'écrans : on y passe les nouvelles de la Terre, et le reste.", "vaisseau", mur="paroi_bord_acoustique", sol="moquette_bord_rouille", plaf="plafond_bord_acoustique", mont="montant_bord")
    [s.rang("ecran_bord", -5, 5, y, 15, 15) for y in (1, 2, 3, 4)]; [[s.m("fauteuil_bord", x, 0, p, "north") for x in (-5, -4, -3, 3, 4, 5, -2, 2)] for p in (4, 6, 8, 10)]; s.pan("plancher_bord_guide", -1, 1, 1, 12)
    for q in (-1, 1): f = deuxcotes(q); [s.m("applique_bord", q * 6, 2, p, f) for p in (3, 7, 11)]; s.m("arbuste_bord", q * 6, 0, 15); s.m("borne_lumineuse", q * 6, 0, 13); [s.m("tube_lumineux", q * 6, y, 14, f) for y in (1, 2)]
    s.m("distributeur_repas", -5, 0, 1, "north"); s.m("fontaine_eau", -4, 0, 1, "north"); s.m("panneau_sortie", 0, 3, 1, "north"); lumb(s, (-4, 3), (4, 3), (0, 6), (0, 11)); s.vues = {"vue": ((.5, 2.2, -1), (.5, 1.8, -14), 92)}; return s
@salle
def observatoire():
    s = base_("observatoire", "Observatoire", 17, 17, 9, "0 1 2 L 0 1 2 L M", "Un planétaire au centre, des vitres hautes de deux étages : on y prépare la route.", "vaisseau", mur="paroi_bord_sombre", sol="moquette_bord_petrole", plaf="plafond_bord_acoustique", montants=(4, 12, 996, 1004), motif=lambda m, n, b: "verriere_bord" if m in "fgd" and abs(n) < 2 else None)
    s.geant("grand_planetaire", 0, 0, 6); s.pan("verriere_bord", -4, 4, 4, 12, y=9); s.nue |= set()
    for q in (-1, 1): f = deuxcotes(q); [s.m("fauteuil_bord", q * 5, 0, p, "west" if q > 0 else "east") for p in (6, 8, 10)] if False else [s.m("fauteuil_bord", q * 5, 0, p, "east" if q > 0 else "west") for p in (6, 8, 10)]; s.rang("pupitre_bord", q * 7, q * 7, 0, 2, 4, f); s.rang("ecran_bord", q * 7, q * 7, 1, 2, 4, f); [s.m("bibliotheque_bord", q * 7, 0, p, f) for p in (13, 14)]; s.m("lampadaire_bord", q * 7, 0, 15); s.m("arbuste_bord", q * 5, 0, 1)
    s.rang("pupitre_bord", -3, 3, 0, 15, 15); [s.m("chaise_bord", x, 0, 14, "north") for x in (-2, 0, 2)]; lumb(s, (-6, 3), (6, 3), (0, 2), (-6, 13), (6, 13)); s.vues = {"vue": ((.5, 1.9, .2), (.5, 2.8, -10), 94)}; return s
