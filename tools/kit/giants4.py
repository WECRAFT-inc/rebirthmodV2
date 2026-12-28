# Cuves, catalyseur et bouclier : ce qui tenait dans un bloc prend enfin sa vraie taille. Leurs écrans sont vivants (client/giant/CadranRenderer).
for a in (("n_o2", "GAZ COMPRIMÉS", "cyan", "#0d2b33", 20), ("n_cryo", "LIQUIDES CRYOGÉNIQUES", "blue", "#ffffff", 18), ("n_noire", "MATIÈRE NOIRE", "violet", "#ffffff", 22), ("n_ergol", "ERGOL CRYOGÉNIQUE", "amber", "#1b1f25", 22), ("n_champ", "CHAMP DE FORCE", "violet", "#ffffff", 22),
          ("t_ch4", "CH4", "orange", "#ffffff", 20), ("t_lox", "LOX", "blue", "#ffffff", 20), ("t_co2e", "CO2", "blue", "#ffffff", 20), ("t_erg", "ERGOL", "amber", "#1b1f25", 18), ("t_300", "300 BAR", "white", "#22282f", 16), ("t_vac", "VIDE POUSSÉ", "char", "#d9b8ff", 14)): label(*a)
def cadran(m, x, y, z, w, hh, rx=0, col="char", pied=True):
    """Caisson d'écran vide : la vitre reste noire, le jeu écrit dessus. (x, y, z) : milieu bas de la vitre."""
    with m.at(x, y, z, rx=rx):
        m.cbox((-w / 2 - 1.4, -1.6, -3), (w / 2 + 1.4, hh + 1.6, -.2), col, .9, axis="z"); m.box((-w / 2, 0, -.2), (w / 2, hh, 0), "dark", faces=("south",)); m.box((-w / 2 - .5, hh + .1, -.2), (w / 2 + .5, hh + .8, .5), "steel"); m.box((-w / 2 + .6, -1.1, -.2), (-w / 2 + 3, -.5, .1), "led_green", glow=True)
    if pied: m.c(x, y + hh / 2, z - 4.4, 3, 3, 4, "iron")
def volant(m, x, y, z, r, col, axis="z"):
    m.torus(x, y, z, r, .55, col, axis, 16, 6); m.cyl(x, y, z, .8, 1.6, "steel", axis, 8)
    for k in range(3):
        a = math.pi * k / 3; d = (math.cos(a) * r, math.sin(a) * r)
        p = [(x - d[0], y - d[1], z), (x + d[0], y + d[1], z)] if axis == "z" else [(x - d[0], y, z - d[1]), (x + d[0], y, z + d[1])]
        m.sweep(p, .32, "steel", 4)

# ================================================================ cuve de gaz (3 × 5 × 3) : quatre bouteilles bobinées dans leur cage
@reg
def cuve_gaz():
    m = Model("cuve_gaz"); Z = -16
    m.cbox((-24, 0, -39.6), (24, 2.6, 7.6), "dark", 2.4); m.cbox((-22.8, 2.6, -38.4), (22.8, 5, 6.4), "steel_p", 2.4, .8); m.box((-19, 5, -35), (19, 5.12, 3), "tread", faces=("up",))
    for sx in (-1, 1):
        for sz in (-1, 1):
            with m.at(sx * 10.4, 5, Z + sz * 10.4):
                m.lathe([(8.4, 0), (8.8, 1), (8.8, 3.4), (7.6, 4.4)], ["iron", "char", "iron"], 16); m.lathe([(8.2, 4.4), (8.2, 47)], "ribs", 16)
                for y in (9, 24, 39): m.lathe([(8.3, y), (8.9, y + .7), (8.9, y + 3.3), (8.3, y + 4)], "cyan", 16)
                m.lathe([(8.3, 17.2), (8.3, 18.2)], "led_cyan", 16, glow=1); m.lathe([(8.3, 32.4), (8.3, 33.4)], "led_cyan", 16, glow=1)
                m.lathe([(8.2 * math.cos(t), 47 + 6.6 * math.sin(t)) for t in [math.pi / 2 * v / 4 * .86 for v in range(5)]], "white", 16, (None, "steel")); m.cyl(0, 55, 0, 1.9, 4.4, "gold", n=8); m.cbox((-2.6, 56.4, -2.6), (2.6, 60, 2.6), "iron", .6)
    # cage : montants blancs, ceintures boulonnées, croisillons
    for sx in (-1, 1):
        for sz in (-1, 1): m.cbox((sx * 21.6 - 1.7, 5, Z + sz * 21.6 - 1.7), (sx * 21.6 + 1.7, 70, Z + sz * 21.6 + 1.7), "white", .7)
    for y in (21, 40, 67):
        for q in (-1, 1): m.cbox((-21, y, Z + q * 21.6 - 1), (21, y + 2.6, Z + q * 21.6 + 1), "char_p" if y < 60 else "white", .5); m.cbox((q * 21.6 - 1, y, Z - 21), (q * 21.6 + 1, y + 2.6, Z + 21), "char_p" if y < 60 else "white", .5)
    for q in (-1, 1):
        for a, b in ((7, 20), (24, 39)): m.sweep([(q * 21.6, a, Z - 19.6), (q * 21.6, b, Z + 19.6)], .6, "steel", 6); m.sweep([(q * 21.6, b, Z - 19.6), (q * 21.6, a, Z + 19.6)], .6, "steel", 6)
    # rampe de distribution au sommet, soupape, purge
    for sz in (-1, 1): m.pipe([(-10.4, 62, Z + sz * 10.4), (10.4, 62, Z + sz * 10.4)], 1.5, "steel", 2, 8)
    m.pipe([(0, 62, Z - 10.4), (0, 62, Z + 10.4)], 1.9, "cyan", 2, 8); m.cyl(0, 65.4, Z, 3.4, 5, "iron", n=12); m.cyl(0, 69, Z, 2.4, 3.4, "steel", n=10, cap="flange"); m.torus(0, 72, Z, 3, .5, "red", n=14, m=6); m.cyl(0, 71, Z, .7, 3, "steel", n=6)
    m.pipe([(0, 62, Z + 10.4), (0, 62, 3), (0, 52, 3)], 1.5, "cyan", 2.4, 8); m.cbox((-3.4, 46, 1), (3.4, 53, 6.6), "iron", .8)
    # façade : tableau de détente, trois manomètres, volant, sortie au sol
    m.cbox((-15, 24, 1), (15, 46, 5.4), "white_p", 1.2, axis="z"); cadran(m, -4.6, 28.6, 6.6, 17, 12.6, col="char", pied=False)
    for k, y in enumerate((41.6, 35.6, 29.6)): m.cyl(10, y, 5.8, 2.5, 1.2, "steel", "z", 14); m.cyl(10, y, 6.5, 2.1, .3, "dial", "z", 14, cap="dial")
    m.pipe([(0, 24, 3.4), (0, 14, 3.4), (0, 9, 3.4)], 1.9, "cyan", 2, 10); volant(m, 0, 17.6, 7, 4.4, "red"); m.cyl(0, 17.6, 5, 1.4, 4, "iron", "z", 8); m.cyl(0, 8.4, 4.6, 3.2, 5, "iron", "z", 12, cap="port")
    for q in (-1, 1): m.cyl(q * 23, 8.4, Z, 3.2, 2, "iron", "x", 12, cap="port"); m.box((q * 14 - 3, 5.4, 6.4), (q * 14 + 3, 7.4, 6.5), "hazard", faces=("south",))
    plate(m, 0, 59, 7.4, "n_o2", 32); plate(m, -13.6, 20, 6, "t_300", 9, lamp=False)
    return m

# ================================================================ cuve cryogénique (3 × 3 × 5) : citerne couchée, calorifugée
@reg
def cuve_cryo():
    m = Model("cuve_cryo"); Z = -32; Y = 27
    m.cbox((-23.4, 0, -71.4), (23.4, 2.4, 7.4), "dark", 2.4); m.cbox((-22, 2.4, -70), (22, 4.2, 6), "char_p", 2.4, .8)
    m.cyl(0, Y, Z - 1, 17.4, 54, "white_p", "z", 20); m.dome(0, Y, Z + 26, 17.4, "white", "z", 20, 5, .42, cap="steel"); m.dome(0, Y, Z - 28, 17.4, "white", "z", 20, 5, .42, cap="steel", up=False)
    for z in (-54, -42, -30, -18): m.tube(0, Y, z, 18.3, 17, 2.4, "steel", "z", 20)
    for z in (-48, -24): m.tube(0, Y, z, 17.9, 17, 5, "blue", "z", 20)
    for z in (-36, -12): m.tube(0, Y, z, 17.75, 17, .9, "led_blue", "z", 20, glow=1)
    # berceaux
    for z in (-57, -8):
        m.cbox((-20, 4.2, z - 3.4), (20, 13, z + 3.4), "char", 1.2); m.cbox((-17, 12, z - 2.4), (17, 17, z + 2.4), "iron", 1)
        for q in (-1, 1): m.cbox((q * 17 - 2.4, 12, z - 2.8), (q * 17 + 2.4, 25, z + 2.8), "char_p", 1); m.box((q * 19.5 - .1, 7, z - 1.6), (q * 19.5 + .6, 10, z + 1.6), "led_blue", glow=True)
    # dessus : trou d'homme, évent qui fume, passerelle de service
    m.cyl(0, 45, -30, 5.4, 3.4, "steel", n=14); m.cyl(0, 46.8, -30, 6, 1, "blue", n=14, cap="flange"); m.bolts(0, 47.3, -30, 4.8, 10, "y", .8); m.cyl(-7, 45, -46, 1.5, 6, "iron", n=8); m.cyl(-7, 47.6, -46, 2.2, 1.2, "steel", n=8); m.cyl(7, 45, -46, 1.5, 5, "iron", n=8); m.torus(7, 47.4, -46, 2, .4, "red", n=12, m=5)
    for q in (-1, 1): m.sweep([(q * 9.6, 42.4, -60), (q * 9.6, 45.6, -56), (q * 9.6, 45.6, -8), (q * 9.6, 42.4, -4)], .5, "amber", 6)
    # flancs : évaporateur à ailettes et conduites givrées
    for q in (-1, 1):
        for k in range(9): m.box((q * 20.4 - .5, 17.4, -46 + k * 3.4), (q * 20.4 + .5, 33.4, -45 + k * 3.4), "white")
        m.pipe([(q * 20.4, 31, -48), (q * 20.4, 31, -16)], 1.1, "steel", 2, 8); m.pipe([(q * 20.4, 20, -48), (q * 20.4, 20, -14), (q * 20.4, 8, -14)], 1.1, "steel", 2, 8); m.cyl(q * 22, 8, Z, 3.2, 3, "iron", "x", 12, cap="port")
    # tête avant : écran, jauge à tube, volant, prises
    m.cbox((-13, 14, 1.6), (13, 40, 5.8), "white_p", 1.4, axis="z"); cadran(m, 2.6, 22.6, 7.2, 17.4, 12.8, pied=False); m.cyl(-9.6, 28.4, 7, 1.5, 17, "plasma_blue", n=8, glow=1); m.cyl(-9.6, 28.4, 7, 1.9, 18, "glass", n=8, alpha=.28); [m.cyl(-9.6, y, 7, 2.2, 1.6, "steel", n=8) for y in (19, 37.8)]
    m.cyl(0, 10, 4.4, 3.4, 6, "iron", "z", 12, cap="port"); volant(m, 9.4, 17.4, 7.4, 3, "blue"); m.cyl(9.4, 17.4, 6, 1, 3, "iron", "z", 8); plate(m, 0, 42.6, 5, "n_cryo", 30); m.box((-20, 4.4, 5.98), (-12, 6.4, 6.06), "hazard", faces=("south",)); m.box((12, 4.4, 5.98), (20, 6.4, 6.06), "hazard", faces=("south",))
    m.hose([(0, 10, 6.4), (6, 5.6, 7.2), (14, 5.4, 6), (20, 7, -2), (21, 8, -10)], 1.3, "hose_s", 1.1)
    return m

# ================================================================ cuve de matière noire (3 × 5 × 3) : piège magnétique
@reg
def cuve_noire():
    m = Model("cuve_noire"); Z = -16
    with m.at(0, 0, Z):
        m.lathe([(23.4, 0), (23.8, 1), (23.8, 4.4), (22.4, 5.8)], ["dark", "char", "iron"], 8, (None, "tread")); m.lathe([(23.9, 1.8), (23.9, 3.4)], "hazard", 8)
        m.lathe([(16.4, 5.8), (17, 7), (17, 11), (14, 13.4)], ["iron", "char_p", "steel"], 16); m.lathe([(17.1, 8.2), (17.1, 9.6)], "led_violet", 16, glow=1)
        # colonne : la matière noire en suspension, dans le vide, derrière une vitre
        m.lathe([(10.6, 13), (10.6, 58)], "glass", 16, alpha=.22)
        with m.group("noyau", (0, 35, 0), "y", 1.6, .7, .05): m.ball(0, 35, 0, 5.2, "plasma_violet", 16, 8, glow=1); m.torus(0, 35, 0, 7.4, .35, "led_magenta", n=20, m=5, glow=1)
        with m.group("voile", (0, 35, 0), "y", -2.4), m.at(0, 35, 0, rx=58): m.torus(0, 0, 0, 8.4, .3, "led_violet", n=20, m=5, glow=1)
        with m.group("voile2", (0, 35, 0), "x", 1.8), m.at(0, 35, 0, rz=52): m.torus(0, 0, 0, 9.2, .26, "led_blue", n=20, m=5, glow=1)
        m.cyl(0, 17, 0, 4.6, 6, "iron", n=10); m.cyl(0, 21, 0, 2.6, 3, "gold", n=8, cap="led_violet"); m.cyl(0, 54, 0, 4.6, 6, "iron", n=10); m.cyl(0, 50, 0, 2.6, 3, "gold", n=8)
        # aimants : cuivre pris entre deux flasques
        for y in (18.6, 27, 43, 51.4): m.tube(0, y, 0, 14.6, 11.2, 4.4, "copper", "y", 16); m.tube(0, y + 2.8, 0, 15.4, 11, 1.2, "char", "y", 16); m.tube(0, y - 2.8, 0, 15.4, 11, 1.2, "char", "y", 16)
        def montant(i):
            m.cbox((-2.4, 5.8, 15), (2.4, 64, 19), "white" if i % 2 else "char_p", .9); m.box((-.6, 12, 19), (.6, 58, 19.2), "led_violet", glow=True, faces=("south",)) if i % 2 else None
            for y in (18.6, 27, 43, 51.4): m.cbox((-3, y - 1.6, 13.6), (3, y + 1.6, 16), "iron", .5)
        m.radial(6, montant, .5)
        # chapeau cryogénique, soupapes, flexibles
        m.lathe([(17, 60), (19.4, 61.4), (19.4, 66), (15, 69), (8.4, 71)], ["iron", "violet", "white_p", "steel"], 16, (None, "char")); m.lathe([(19.5, 62.8), (19.5, 64.2)], "led_violet", 16, glow=1); m.bolts(0, 66.4, 0, 17.2, 16, "y", 1)
        m.lathe([(5, 71), (5, 75), (3.4, 77)], ["foil", "gold"], 10, (None, "flange")); m.radial(3, lambda i: (m.cyl(0, 70.4, 11.6, 1.9, 4, "steel", n=8), m.cyl(0, 72.8, 11.6, 2.4, 1.2, "iron", n=8, cap="flange")), .2)
        for q in (-1, 1): m.hose([(q * 4, 74, -4), (q * 15, 77, -10), (q * 22, 62, -11), (q * 21.4, 34, -10), (q * 19, 9, -9)], 1.9, "rubber", 1.2, 8)
    # façade : écran, trappe à capsules, alerte
    m.cbox((-12, 5.6, 1.4), (12, 31, 6), "char_p", 1.4, axis="z"); cadran(m, 0, 15.4, 7.4, 19, 13.4, col="white", pied=False); m.cbox((-5.6, 6.6, 5.6), (5.6, 12.6, 7.6), "violet", .6, axis="z"); m.cyl(0, 9.6, 7.6, 2.4, .5, "iron", "z", 12, cap="port"); m.led(-8.6, 9.6, 6.2, "amber", 1.6, 1.6, .4); m.led(8.6, 9.6, 6.2, "violet", 1.6, 1.6, .4)
    plate(m, 0, 64, 5.6, "n_noire", 25, lamp=False)
    return m

# ================================================================ unité d'ergol cryogénique (5 × 4 × 3) : deux sphères, une colonne
@reg
def catalyseur_ergol():
    m = Model("catalyseur_ergol"); Z = -16
    m.cbox((-39.6, 0, -39.6), (39.6, 2.6, 7.6), "dark", 3); m.cbox((-38, 2.6, -38), (38, 5, 6), "steel_p", 3, .8); m.box((-34, 5, -34), (34, 5.12, 2), "tread", faces=("up",))
    # sphères : CO₂ à gauche, hydrogène à droite, posées sur six jambes
    for q, col, led, nom in ((-1, "blue", "led_blue", "t_co2e"), (1, "orange", "led_orange", "t_h2")):
        with m.at(q * 25.4, 24.6, Z):
            R = 13.2; m.lathe([(R * math.cos(t), R * math.sin(t)) for t in [math.pi * i / 8 - math.pi / 2 for i in range(9)]], "white_p", 16); m.lathe([(R + .2, -2.4), (R + .9, -1.4), (R + .9, 1.4), (R + .2, 2.4)], col, 16); m.lathe([(R + 1, -.4), (R + 1, .4)], led, 16, glow=1)
            m.radial(6, lambda i: (m.sweep([(0, -19.4, 12.6), (0, -2, 13.4)], 1.1, "steel", 6), m.cyl(0, -18.8, 12.6, 2, 1.2, "iron", n=8)), .5)
            m.cyl(0, 14, 0, 3.4, 3, "steel", n=12); m.cyl(0, 16, 0, 4, 1.2, col, n=12, cap="flange"); m.cyl(q * 5, 13, -4, 1.1, 5, "iron", n=8); m.torus(q * 5, 16, -4, 1.7, .35, "red", n=12, m=5)
        plate(m, q * 25.4, 24.6, -.6, nom, 9, lamp=False)
        m.pipe([(q * 25.4, 41, Z), (q * 25.4, 47, Z), (q * 7, 47, Z)], 1.8, col, 3, 10); m.pipe([(q * 25.4, 11, Z), (q * 25.4, 8, Z), (q * 9, 8, Z)], 1.6, "steel", 2, 8); m.cyl(q * 39, 9, Z, 3.4, 2, "iron", "x", 12, cap="port")
        m.cbox((q * 17 - 2.4, 5, 1), (q * 17 + 2.4, 13, 6), "iron", .8); m.cyl(q * 17, 15.4, 3.4, 3, 5, col, n=12); m.cyl(q * 17, 18.4, 3.4, 2.6, 1.4, "steel", n=12, cap="fan_w")
    # colonne de réaction : anneaux chauffants, hublots ambrés, tête d'injection
    with m.at(0, 0, Z):
        m.lathe([(11, 5), (11.6, 6), (11.6, 11), (9.6, 13)], ["iron", "char", "steel"], 12); m.lathe([(9, 13), (9, 48)], "steel_p", 12)
        for y in (17, 27, 37): m.lathe([(9.2, y), (10.6, y + .8), (10.6, y + 3), (9.2, y + 3.8)], "amber", 12); m.lathe([(10.7, y + 1.4), (10.7, y + 2.4)], "led_amber", 12, glow=1)
        m.radial(4, lambda i: [(m.cyl(0, y, 9.2, 2.5, 1.4, "iron", "z", 10), m.cyl(0, y, 10, 1.8, .5, "plasma_orange", "z", 10, glow=1)) for y in (24.4, 34.4)], .5)
        m.lathe([(10, 48), (11.4, 49.2), (11.4, 53), (7, 56)], ["iron", "amber", "steel"], 12, (None, "char")); m.lathe([(4, 56), (4, 59.6), (2.8, 61)], ["foil", "gold"], 8, (None, "flange")); m.bolts(0, 53.3, 0, 9.8, 12, "y", .9)
        with m.group("turbine", (0, 61.6, 0), "y", 9): m.cyl(0, 61.6, 0, 3.4, .8, "steel", n=8, cap="fan")
    # sortie d'ergol et pupitre
    m.pipe([(0, 9, -5), (0, 9, 3)], 2.2, "amber", 2, 10); m.cyl(0, 9, 5, 3.6, 4, "iron", "z", 12, cap="port"); m.cbox((-11, 13.6, -1.4), (11, 35, 3), "white_p", 1.2, axis="z"); cadran(m, 0, 17.6, 4.6, 18.4, 13.4, pied=False); m.cbox((-9, 13, 2), (9, 16, 5.4), "char_p", .8); m.box((-7.6, 13.6, 5.4), (7.6, 15.4, 5.5), "dark", faces=("south",), front={"south": "keys"})
    plate(m, 0, 41, -3.4, "n_ergol", 30); m.box((-34, 5.13, -1), (34, 5.2, 1.4), "hazard", faces=("up",))
    m.cable([(-9, 14, 4), (-13, 8, 5), (-17, 7, 6)], .5, "blue"); m.cable([(9, 14, 4), (13, 8, 5), (17, 7, 6)], .5, "red")
    return m

# ================================================================ projecteur de bouclier (5 × 6 × 5) : gyroscope dans quatre griffes
@reg
def projecteur_bouclier():
    m = Model("projecteur_bouclier"); Z = -32; H = 58
    with m.at(0, 0, Z):
        m.lathe([(38.6, 0), (39.4, 1.2), (39.4, 4.6), (37.6, 6)], ["dark", "char", "iron"], 8, (None, "tread")); m.lathe([(39.5, 2), (39.5, 3.6)], "led_violet", 8, glow=1)
        m.lathe([(25, 6), (25.6, 7), (25.6, 11), (22, 13.4)], ["iron", "char_p", "steel"], 12, (None, "char")); m.lathe([(25.7, 8.2), (25.7, 9.6)], "led_violet", 12, glow=1)
        # colonne émettrice : dissipateurs, col d'or
        m.lathe([(14, 13.4), (14, 17), (10, 20)], ["iron", "violet"], 12); m.lathe([(9.4, 20), (9.4, 32)], "ribs", 12); m.lathe([(11, 32), (12, 33), (12, 35.4), (7, 38)], ["iron", "white", "steel"], 12, (None, "gold")); m.radial(6, lambda i: m.cbox((-1, 18, 9), (1, 33, 14), "steel", .4))
        # quatre griffes : pied, bras courbe, bobine, pointe
        def griffe(i):
            m.cbox((-5.4, 6, 23), (5.4, 15, 35), "char_p", 1.6, 1.2); m.box((-3.4, 9, 35), (3.4, 12, 35.2), "led_violet", glow=True, faces=("south",)); m.cbox((-3.6, 14, 26), (3.6, 22, 33.4), "white", 1)
            m.sweep(m.path([(0, 20, 30), (0, 38, 35.6), (0, 58, 35.4), (0, 76, 27.6), (0, 86, 15)], 3), 2.7, "white", 6); m.sweep(m.path([(0, 20, 32.6), (0, 38, 38.2), (0, 58, 38), (0, 76, 30)], 3), .8, "led_violet", 4, glow=1)
            for y, z in ((34, 34.6), (44, 35.9), (54, 35.8), (64, 33.4)): m.cbox((-4.2, y - 2.4, z - 4.2), (4.2, y + 2.4, z + 3), "copper" if y in (44, 54) else "char", .8)
            with m.at(0, 85, 16, rx=-38): m.cbox((-3, -3, -5), (3, 3, 5), "char", 1); m.cyl(0, 0, -6.4, 1.5, 3, "gold", "z", 8, cap="led_white")
            m.hose([(4, 9, 25), (9, 8, 26), (9, 14, 17), (4, 17, 12)], 1.2, "rubber", 1.1)
        m.radial(4, griffe, .5)
        # gyroscope et cœur
        for k_, (r_, ax_, sp_, kw) in enumerate(((24, "x", .8, dict(rz=20)), (19.6, "z", -1.2, dict(rx=60)), (15.2, "x", 1.7, dict(rz=-46)))):
            with m.group("anneau%d" % k_, (0, H, 0), ax_, sp_), m.at(0, H, 0, **kw):
                m.torus(0, 0, 0, r_, 1.25, "steel" if k_ != 1 else "violet", n=28, m=6); m.torus(0, 0, 0, r_ - 1.3, .4, "led_violet", n=28, m=4, glow=1)
                for q in (-1, 1): m.c(q * r_, 0, 0, 4.4, 3.4, 4.4, "char"); m.c(0, 0, q * r_, 4.4, 3.4, 4.4, "gold")
        with m.group("coeur", (0, H, 0), "y", 1, 1.1, .06): m.ball(0, H, 0, 8, "plasma_violet", 16, 8, glow=1)
        with m.group("coeur2", (0, H, 0), "y", -2.2, 1.1, .1): m.ball(0, H, 0, 9.4, "led_violet", 12, 6, glow=1, alpha=.18)
    m.cbox((-15, 6, -1.4), (15, 12, 6), "char_p", 1.4, 1); m.cbox((-13, 11, -.6), (13, 31, 3.4), "white_p", 1.2, axis="z"); cadran(m, 0, 14.6, 5, 21, 14, pied=False); m.box((-11, 7.4, 6), (11, 10.6, 6.1), "dark", faces=("south",), front={"south": "keys"}); plate(m, 0, 34.6, 2.6, "n_champ", 30)
    for q in (-1, 1): m.led(q * 13.4, 9, 6.2, "violet" if q > 0 else "amber", 1.4, 1.4, .4)
    return m

# ================================================================ antenne relais (3 × 6 × 3) : mât haubané, parabole qui cherche le vaisseau
label("n_relais", "ANTENNE RELAIS", "char", "#9fefff", 18); label("t_ndb", "NE PAS MASQUER LE CIEL", "amber", "#1b1f25", 11)
def cellules(W, H):
    """Panneau solaire : cellules bleu nuit, argent des contacts, un reflet en biais."""
    a = np.zeros((H, W, 4), np.uint8); n = max(4, H // 3)
    for y in range(H):
        for x in range(W):
            c = "#c9d6de" if x % n == 0 or y % n == 0 else "#1d3f7a" if (x // n + y // n) % 2 else "#19366a"
            if x % n == n // 2 and c != "#c9d6de": c = "#3d6bb0"
            a[y, x] = k(c, 1.28 if (x + y) % 23 < 3 and c != "#c9d6de" else 1)
    return a
AT.make("solaire", cellules, (48, 32, 12))
@reg
def antenne_relais():
    m = Model("antenne_relais"); Z = -16
    with m.at(0, 0, Z):
        # trépied : pieds à crampons, jambes en caisson, vérins
        def jambe(i):
            m.cbox((-3.4, 0, 16.6), (3.4, 1.6, 23.4), "rubber", 1); m.cbox((-2.6, 1.4, 17.6), (2.6, 3.4, 22.4), "iron", .8); m.cyl(0, 3.6, 20, 1.5, 1.6, "steel", n=8)
            m.sweep([(0, 3.6, 20), (0, 19, 5.4)], 1.7, "white", 4); m.sweep([(0, 7.4, 17.4), (0, 14.6, 10.4)], 2.1, "amber", 4); m.sweep([(0, 4, 18.6), (0, 8.4, 5)], .7, "steel", 6)
        m.radial(3, jambe, .5)
        # caisson d'électronique au pied du mât
        m.lathe([(8.4, 3), (9.2, 4), (9.2, 7), (8, 8.4)], ["dark", "char", "iron"], 8, ("dark", None)); m.cbox((-7, 8, -7), (7, 22, 7), "white_p", 1.4, 1); m.cbox((-7.6, 11, -5), (7.6, 19, 5), "char_p", .8)
        for q in (-1, 1): m.box((q * 7.7 - .1, 12.4, -3.6), (q * 7.7 + .1, 17.6, 3.6), "ribs_d", faces=("east" if q > 0 else "west",)); m.led(q * 6, 20.4, 7.1, "cyan" if q < 0 else "green", 1.2, 1.2, .3)
        m.lathe([(5.4, 22), (5.8, 23), (5.8, 25.4), (4, 27)], ["iron", "amber", "steel"], 8)
        # mât télescopique : trois fûts, colliers serrés, échelons
        m.lathe([(3.3, 27), (3.3, 45)], "white", 8); m.lathe([(4.2, 44), (4.6, 45), (4.6, 47.4), (3.4, 48.4)], ["char", "amber", "iron"], 8); m.lathe([(2.6, 48), (2.6, 63)], "white", 8)
        m.lathe([(3.4, 62), (3.8, 63), (3.8, 65), (2.6, 66)], ["char", "amber", "iron"], 8); m.lathe([(2, 65), (2, 74)], "steel", 8)
        for y in (30, 34, 38, 42): m.box((-3.4, y, -4.6), (3.4, y + .7, -3.9), "iron"); [m.c(q * 3, y + .35, -3.6, .7, .7, 1.4, "iron") for q in (-1, 1)]
        # haubans, tendeurs
        def hauban(i): m.sweep([(0, 46.4, 4.4), (0, 4.6, 21.4)], .28, "steel", 4); m.c(0, 12.6, 18.4, 1, 3, 1, "red")
        m.radial(3, hauban, .5)
        # panneaux solaires, dépliés de part et d'autre
        for q in (-1, 1):
            m.sweep([(q * 6.6, 17, 0), (q * 13, 24, 0)], .9, "steel", 6)
            with m.at(q * 16.6, 25.4, 0, rz=-q * 24):
                m.cbox((-6.6, -.7, -11), (6.6, .5, 11), "char", .5); m.face(((-6, .56, 10.4), (6, .56, 10.4), (6, .56, -10.4), (-6, .56, -10.4)), "solaire", turn=True)
                for z in (-10.9, 10.9): m.c(0, .1, z, 13.6, 1.8, .7, "white")
        # antennes de secteur : la zone couverte autour du mât
        def secteur(i):
            m.sweep([(0, 53, 2.4), (0, 53, 5.4)], .7, "iron", 4); m.sweep([(0, 60, 2.4), (0, 60, 5.4)], .7, "iron", 4); m.cbox((-2.4, 49.4, 5), (2.4, 63.4, 7.4), "pearl", .8); m.box((-1.4, 51, 7.4), (1.4, 61.6, 7.55), "white", faces=("south",))
            m.led(0, 50.4, 7.5, "cyan", 1.4, .6, .3); m.cable([(0, 49.6, 6), (0, 46.6, 5.2), (0, 40, 3.7)], .4, "rubber")
        m.radial(3, secteur, 0)
        # tête orientable : berceau, parabole, cornet
        with m.group("tete", (0, 74, 0), "y", .55):
            m.lathe([(4.4, 73), (5, 74), (5, 76.4), (3.6, 77.6)], ["char", "white", "iron"], 8, ("char", "char"))
            for q in (-1, 1): m.cbox((q * 4.6 - 1, 75.6, -2.4), (q * 4.6 + 1, 85.4, 2.4), "amber", .7)
            m.cyl(0, 83.4, 0, 1.5, 11.6, "steel", "x", 8); m.cbox((-3.2, 80.4, -7.4), (3.2, 86.4, -1.4), "char_p", .9); m.led(0, 87, -4.4, "amber", 2.4, .8, 2.4)
            with m.at(0, 83.4, 0, rx=52):
                P = [(1.6, .6), (6.4, 1.6), (11, 4.2), (14, 7.4), (14.8, 8.8)]
                m.lathe(P, "white", 16); m.lathe([(r_ - .7, y + .55) for r_, y in P][::-1], "pearl", 16); m.lathe([(14.9, 8.2), (15.5, 8.6), (15.5, 9.4), (14.2, 9.6)], "amber", 16)
                m.radial(3, lambda i: m.sweep([(0, 6.4, 11.6), (0, 17, 1.4)], .4, "steel", 4), .5); m.cyl(0, 17.4, 0, 1.9, 3, "char", n=8); m.cyl(0, 15.6, 0, 1.2, 1, "led_cyan", n=8, glow=1); m.radial(8, lambda i: m.sweep([(0, 1.4, 3), (0, 6.6, 13.4)], .45, "steel", 4), .5)
        # feu à éclats et fouets
        for x, z, t in ((-7.4, -7, 40), (7.4, -7, 36)): m.cyl(x * .86, 23, z * .86, .9, 2.4, "char", n=6); m.sweep([(x * .86, 24, z * .86), (x * .95, t, z * .95)], .3, "dark", 4)
        m.sweep([(0, 66, -2), (0, 66, -7)], .5, "iron", 4); m.cyl(0, 66.4, -7.6, 1.6, 1.6, "char", n=8)
        with m.group("feu", (0, 68.4, -7.6), "y", 0, 0, .5): m.cyl(0, 68.6, -7.6, 1.2, 2.8, "led_red", n=8, glow=1)
        # façade : écran vivant, clavier, étiquettes
        m.cbox((-8.4, 9, 6.4), (8.4, 24.4, 9.4), "char_p", 1, axis="z"); cadran(m, 0, 12.6, 10.4, 13.6, 9.8, col="white", pied=False); m.face(((-6.4, 9.5, 9.46), (6.4, 9.5, 9.46), (6.4, 11.2, 9.46), (-6.4, 11.2, 9.46)), "keyboard", stretch=True)
    plate(m, 0, 27.6, -5.6, "n_relais", 17)
    return m
