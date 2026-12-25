# ================================================================ salle du noyau A.T.L.A.S. : une fosse, un pont, une plateforme sous la couronne
def lampes(s, *L, y=None):
    y = s.haut - 1 if y is None else y
    for x, p in L: s.c.pop((x, y, p), None); s.set(x, y, p, "ship_light[ambiance=jour,facing=down]")
def pendants(s, *L, y=None):
    for x, p in L: s.set(x, s.haut - 1 if y is None else y, p, "cables_pendants")
def pylone(s, x, p, y=0, f="south", lien=0):
    """Interrupteur à cadre sur son montant, tourné vers l'entrée."""
    d = dict(south=(0, 1), north=(0, -1), east=(-1, 0), west=(1, 0))[f]; s.mur(x + d[0], x + d[0], y, y + 2, p + d[1], p + d[1], "montant_bord", y); s.geant("interrupteur_lame", x, y, p, f, lien=lien)
@salle
def atlas():
    s = Salle("atlas", "Salle A.T.L.A.S.", 17, 17, -4, 8, "Le noyau sur sa plateforme, au milieu d'une fosse ; on y va par un pont, sous la couronne de mémoire.")
    s.coque("0 L 2 0 1 2 L 0 1 2 M", montants=(4, 12), motif=lambda m, n, b: ("ventilee" if n in (-1, 1) else "trappe" if m in "gd" else None) if b == 3 else None)
    # palier d'entrée, plein jusqu'au fond de la fosse
    s.mur(-7, 7, -3, -2, 1, 3, base=-3); s.mur(-7, 7, -1, -1, 1, 3, "plancher_bord")
    # plateforme du noyau : dalle, pile
    s.mur(-3, 3, -1, -1, 6, 12, "plancher_bord"); s.mur(-1, 1, -3, -2, 8, 10, "montant_bord", -3); s.passerelle(-1, 1, 4, 5)
    s.geant("atlas_core", 0, 0, 8); s.geant("couronne_atlas", 0, 5, 6)
    for x in (-3, 3):
        for p in (6, 12): s.geant("bobine_tesla", x, 0, p, "south" if p == 6 else "north")
    # coursives : le long des murs et au fond ; mémoire et énergie contre les parois
    for q in (-1, 1): s.mur(q * 7, q * 7, -1, -1, 4, 15, "montant_bord", -3); s.passerelle(q * 6, q * 6, 4, 14); s.rem(q * 6, q * 6, -1, -1, 4, 14, "chemin_de_cables[axis=z]")
    s.mur(-6, 6, -1, -1, 15, 15, "montant_bord", -3); s.passerelle(-5, 5, 14, 14); s.rem(-5, 5, -1, -1, 14, 14, "chemin_de_cables[axis=x]")
    for p in (5, 6, 7, 9, 10, 11, 13): s.geant("baie_memoire", -7, 0, p, "east"); s.geant("baie_memoire", 7, 0, p, "west")
    s.geant("ventilateur_geant", 0, 0, 15); [s.geant("armoire_electrique", x, 0, 15) for x in (-5, -4, 4, 5)]
    s.geant("interrupteur_lame", 7, 1, 2, "west"); s.geant("armoire_electrique", 7, 0, 3, "west"); s.geant("armoire_electrique", -7, 0, 2, "east"); s.geant("armoire_electrique", -7, 0, 3, "east")
    # plafond
    for q in (-1, 1): s.rem(q * 5, q * 5, 7, 7, 1, 15, "chemin_de_cables[axis=z]")
    pendants(s, (-4, 5), (4, 5), (-4, 11), (4, 11), (-6, 8), (6, 8), (-3, 13), (3, 13)); lampes(s, (-3, 2), (3, 2), (0, 13), (-7, 4), (7, 4), (-7, 12), (7, 12))
    s.set(3, 1, 1, "plaque_module[facing=north]"); s.vide(-1, 1, 0, 2, 0, 0)
    s.vues = {"entrée": ((.5, 1.7, 1.5), (.5, 2.4, -9), 88), "pont": ((-4.5, 1.7, -2.6), (2, 2, -9), 86), "coursive": ((-5.6, 1.8, -13.6), (3, 2.2, -5), 88), "fosse": ((-3.4, -1.9, -4.4), (3, -1.2, -12), 92), "plafond": ((5.5, 6.6, -2.5), (-1, 1.5, -10), 84)}
    return s
# ================================================================ salle du réacteur : le tore au centre, une galerie tout autour, un pont qui passe au-dessus du plasma
@salle
def reacteur():
    s = Salle("reacteur", "Salle du réacteur", 21, 23, -1, 11, "Le réacteur au centre, quatre bobines autour ; deux escaliers mènent à la galerie et au pont, ouvert juste au-dessus du plasma.")
    s.coque("0 1 2 L 0 1 2 L 0 1 2", montants=(4, 11, 18, 995, 1005), motif=lambda m, n, b: "ventilee" if b == 3 and n % 2 == 0 and m != "a" else "trappe" if b == 1 and m in "gd" and n == 2 else None)
    s.geant("fusion_reactor", 0, 0, 8)
    for x in (-6, 6):
        for p in (6, 16): s.geant("bobine_tesla", x, 0, p, "south" if p == 6 else "north")
    [pylone(s, x, 3) for x in (-4, 4)]
    # escaliers le long des murs, puis galerie
    for q in (-1, 1):
        for i in range(6): s.set(q * 9, i, 4 + i, f"passerelle_escalier[droite=true,facing=north,gauche=true]"); s.rem(q * 9, q * 9, 0, i - 1, 4 + i, 4 + i, "montant_bord[px=1,py=1,pz=1]") if i else None
        s.passerelle(q * 9, q * 9, 10, 20, 6); s.passerelle(q * 8, q * 8, 10, 20, 6); s.rem(q * 9, q * 9, 5, 5, 11, 20, "chemin_de_cables[axis=z]"); [s.mur(q * 8, q * 8, 0, 5, p, p, "montant_bord") for p in (11, 20)]
    s.passerelle(-7, 7, 19, 20, 6); s.rem(-7, 7, 5, 5, 20, 20, "chemin_de_cables[axis=x]"); s.passerelle(-1, 1, 4, 18, 6); s.vide(0, 0, 6, 6, 10, 12); [s.geant("armoire_electrique", x, 6, 1, "north") for x in (-3, 3)]; s.passerelle(-4, 4, 1, 3, 6); [s.mur(x, x, 3, 5, 1, 1, "montant_bord") for x in (-4, 4)]
    # énergie et air
    s.geant("ventilateur_geant", -5, 1, 21); s.geant("ventilateur_geant", 5, 1, 21); s.geant("ventilateur_geant", 0, 7, 21); [s.geant("armoire_electrique", x, 0, 21) for x in (-2, -1, 0, 1, 2)]; s.rem(-6, -4, 0, 0, 21, 21, "montant_bord[px=1,py=0,pz=1]"); s.rem(4, 6, 0, 0, 21, 21, "montant_bord[px=1,py=0,pz=1]")
    for q, f in ((-1, "east"), (1, "west")): [s.geant("armoire_electrique", q * 9, 0, p, f) for p in (1, 2)]; [s.geant("baie_memoire", q * 9, 0, p, f) for p in (13, 14, 16, 17)]
    for x in (-5, 5): s.rem(x, x, 10, 10, 1, 21, "chemin_de_cables[axis=z]")
    pendants(s, (-5, 7), (5, 7), (-5, 15), (5, 15), (-3, 11), (3, 11), (-7, 4), (7, 4)); lampes(s, (-8, 7), (8, 7), (-8, 15), (8, 15), (0, 4), (0, 11), (0, 18), (-3, 6), (3, 6), (-3, 16), (3, 16))
    s.set(3, 1, 1, "plaque_module[facing=north]"); s.vide(-1, 1, 0, 2, 0, 0)
    s.vues = {"entrée": ((.5, 1.7, 1.2), (.5, 2.6, -11), 90), "pont": ((.5, 7.8, -2.2), (.5, 3.5, -13), 86), "galerie": ((-8.5, 7.8, -19), (4, 3, -8), 88), "sol": ((8.2, 1.7, -4), (-2, 3, -12), 88), "escalier": ((-6.5, 1.7, -2.5), (-9, 4.4, -11), 84)}
    return s
# ================================================================ salle de saut : un long hall, le moteur couché au milieu, deux rangées de bobines, une galerie en fer à cheval
@salle
def saut():
    s = Salle("saut", "Salle de saut", 21, 27, -1, 11, "Le moteur couché dans un long hall, deux rangées de bobines à ses flancs, une galerie qui en fait le tour.")
    s.coque("0 1 2 L 0 1 2 L 0 1 2", montants=(4, 10, 16, 22, 995, 1005), motif=lambda m, n, b: "ventilee" if b == 3 and n % 2 == 0 else "trappe" if b == 2 and m == "f" and n in (-2, 2) else None)
    s.geant("jump_drive", 0, 0, 8)
    for x in (-6, 6): [s.geant("bobine_tesla", x, 0, p, "east" if x < 0 else "west") for p in (9, 12, 15, 18)]
    [pylone(s, x, 3) for x in (-4, 4)]
    for q in (-1, 1):
        for i in range(4): s.set(q * 9, i, 3 + i, "passerelle_escalier[droite=true,facing=north,gauche=true]"); s.rem(q * 9, q * 9, 0, i - 1, 3 + i, 3 + i, "montant_bord[px=1,py=1,pz=1]") if i else None
        s.passerelle(q * 9, q * 9, 7, 24, 4); s.passerelle(q * 8, q * 8, 7, 24, 4); s.rem(q * 9, q * 9, 3, 3, 8, 24, "chemin_de_cables[axis=z]"); [s.mur(q * 8, q * 8, 0, 3, p, p, "montant_bord") for p in (8, 14, 20)]
    s.passerelle(-7, 7, 23, 24, 4); s.rem(-7, 7, 3, 3, 24, 24, "chemin_de_cables[axis=x]")
    s.geant("ventilateur_geant", -5, 6, 25); s.geant("ventilateur_geant", 5, 6, 25); s.geant("ventilateur_geant", 0, 6, 25); [s.geant("armoire_electrique", x, 0, 25) for x in (-6, -5, -4, 4, 5, 6)]; [s.geant("baie_memoire", x, 0, 25) for x in (-2, -1, 0, 1, 2)]
    for q, f in ((-1, "east"), (1, "west")): s.geant("armoire_electrique", q * 9, 0, 1, f); s.geant("armoire_electrique", q * 9, 0, 2, f); [s.geant("baie_memoire", q * 9, 0, p, f) for p in (11, 12, 17, 18)]
    for x in (-5, 5): s.rem(x, x, 10, 10, 1, 25, "chemin_de_cables[axis=z]")
    pendants(s, (-5, 6), (5, 6), (-5, 13), (5, 13), (-5, 20), (5, 20), (-2, 9), (2, 9), (-2, 17), (2, 17)); lampes(s, (0, 3), (-8, 6), (8, 6), (-8, 13), (8, 13), (-8, 20), (8, 20), (0, 7), (0, 13), (0, 19), (0, 23))
    s.set(3, 1, 1, "plaque_module[facing=north]"); s.vide(-1, 1, 0, 2, 0, 0)
    s.vues = {"entrée": ((.5, 1.7, 1.2), (.5, 3, -12), 90), "galerie": ((-7.6, 5.8, -8), (4, 2.6, -17), 88), "fond": ((7.6, 5.8, -22.6), (-3, 3, -10), 88), "sol": ((-7.4, 1.7, -7.5), (1, 3, -15), 88), "bobines": ((8.4, 2.2, -6.5), (3, 2.6, -14), 84)}
    return s
# ================================================================ support de vie : quatre machines en ligne derrière une passerelle, la tuyauterie sous les pieds
@salle
def vie():
    s = Salle("vie", "Support de vie", 21, 14, -2, 7, "Recycleur, électrolyseur, réservoir et climatisation en ligne, chacun son interrupteur ; on marche au-dessus des câbles.")
    s.coque("0 0 1 2 L 0 1 2", montants=(4, 9, 995, 1005), motif=lambda m, n, b: "ventilee" if b == 3 and n % 2 == 0 else None)
    s.mur(-9, 9, -1, -1, 1, 2, "plancher_bord"); s.mur(-9, 9, -1, -1, 7, 12, "plancher_bord"); s.passerelle(-9, 9, 3, 6, 0)
    [s.rem(-9, 9, -1, -1, p, p, "chemin_de_cables[axis=x]") for p in (3, 5)]
    for i, (n, x) in enumerate((("atmo_recycler", -7), ("industrial_electrolyzer", -2), ("water_tank", 3), ("hvac", 8))):
        s.geant(n, x, 0, 9)
    for i, x in enumerate((-9, -4, 1, 6)): pylone(s, x, 8, 0, "south", i)
    [s.geant("ventilateur_geant", x, 4, 12) for x in (-7, 8)]
    for q, f in ((-1, "east"), (1, "west")): [s.geant("armoire_electrique", q * 9, 0, p, f) for p in (1, 2)]
    for p in (4, 8): s.rem(-9, 9, 6, 6, p, p, "chemin_de_cables[axis=x]")
    pendants(s, (-6, 6), (0, 6), (6, 6), (-3, 10), (3, 10)); lampes(s, (-6, 2), (0, 2), (6, 2), (-8, 5), (-3, 5), (3, 5), (8, 5), (-5, 9), (0, 9), (5, 9))
    s.set(3, 1, 1, "plaque_module[facing=north]"); s.vide(-1, 1, 0, 2, 0, 0)
    s.vues = {"entrée": ((.5, 1.7, 1.2), (.5, 2, -10), 96), "gauche": ((7.5, 1.8, -2.2), (-4, 1.8, -10), 88), "droite": ((-7.5, 1.8, -5), (5, 1.6, -9), 88), "haut": ((-8, 5.6, -2), (3, 1, -9), 86)}
    return s
