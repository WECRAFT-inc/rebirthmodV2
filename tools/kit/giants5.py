# Grandes pièces de décor : elles occupent plusieurs blocs, bougent et s'éclairent, mais ne font rien tourner. Atlas à part (kit_grand.png).
# (largeur, hauteur, profondeur, nom, ingrédient central de la recette, son en marche)
GRANDS = {}
for n_, b_ in (("tissu", "#5d6f8c"), ("tissu_n", "#33405c"), ("feuille", "#4f8f4a"), ("feuille_s", "#356b41"), ("feuille_c", "#7fae4e"), ("terre", "#4a3a30")):
    if n_ not in PX.M: PX.add(n_, b_, sh=(.84, .68, .54, .42)); PX.M[n_] = (n_, "worn", (n_, 1))
PX.M["orange_p"] = ("orange", "plate", 1); PX.M["louvre"] = ("iron", "louvre", 3)
def grand(w, h_, d, nom, ing, son="giant.hum"):
    def r(f): GRANDS[f.__name__] = (w, h_, d, nom, ing, son); ALL[f.__name__] = lambda: f(Model(f.__name__), 8 - 8 * d); return f
    return r
for a_ in (("g_turb", "TURBINE 2", "char", "#ffd27a", 20), ("g_alt", "ALTERNATEUR", "char", "#9dffc0", 20), ("g_presse", "PRESSE 400 T", "amber", "#1b1f25", 18), ("g_silo", "SILO 04", "white", "#22282f", 22), ("g_o2", "OXYGÈNE", "cyan", "#ffffff", 20), ("g_ech", "ÉCHANGEUR", "white", "#22282f", 20),
           ("g_pompe", "POMPE P-3", "blue", "#ffffff", 20), ("g_calc", "CALCUL", "char", "#7df0ff", 20), ("g_transfo", "TRANSFORMATEUR", "char", "#ffd27a", 16), ("g_cont", "MRD 0417", "orange", "#ffffff", 22), ("g_eol", "ÉOLE 1", "white", "#22282f", 20), ("g_som", "SOMMEIL", "white", "#22282f", 18), ("g_grue", "2 T MAX", "amber", "#1b1f25", 18), ("g_for", "FORAGE", "char", "#ffb08a", 20)): label(*a_)
screen("s_g1", "RÉGIME", "amber", 96, 64, "graph", "3 000"); screen("s_g2", "TENSION", "green", 96, 64, "bars"); screen("s_g3", "PRESSION", "red", 96, 64, "hex", "84 %", ("STABLE",)); screen("s_g4", "DÉBIT", "blue", 96, 64, "graph", "12 m3"); screen("s_g5", "CIEL", "violet", 112, 72, "map"); screen("s_g6", "CHARGE", "cyan", 96, 64, "bars"); screen("s_g7", "SOMMEIL", "cyan", 96, 64, "graph", "36.8"); screen("s_g8", "FORAGE", "orange", 96, 64, "graph", "-218 m")
def socle(m, x0, x1, z0, z1, y=4, mat="char_p", bande=True):
    m.cbox((x0, 0, z0), (x1, y, z1), mat, 1.4); m.cbox((x0 + 1, y, z0 + 1), (x1 - 1, y + 1, z1 - 1), "iron", 1)
    if bande: [m.box((x, y * .35, z1), (min(x + 5, x1 - 1.5), y * .75, z1 + .2), "amber", faces=("south",)) for x in np.arange(x0 + 1.5, x1 - 3, 10)]
def feuillage(m, P, rr, mats=("feuille", "feuille_s", "feuille", "feuille_c")):
    for x, y, z, w in P:
        for k_ in range(13):
            e = w * rr.uniform(.40, .62); dx, dy, dz = [rr.uniform(-.42, .42) * w for _ in range(3)]; m.c(x + dx, y + dy * .6, z + dz, e, e * .72, e, mats[k_ % len(mats)])

@grand(3, 3, 5, "Grosse turbine", "minecraft:copper_block", "giant.hum")
def grand_turbine(m, Z):
    with m.at(0, 0, Z):
        socle(m, -20, 20, -38, 38, 5)
        for z in (-24, 0, 22): m.cbox((-15, 5, z - 3), (15, 14, z + 3), "iron", 2); m.cbox((-17, 5, z - 4), (17, 8, z + 4), "char", 1)
        # corps en trois étages, brides boulonnées
        with m.at(0, 25, 0, rx=90):
            m.lathe([(15, -36), (17.4, -34), (17.4, -16)], ["steel", "white_p"], 16, ("flange", None)); m.lathe([(19.4, -16), (19.4, -13)], "amber", 16, ("iron", "iron")); m.lathe([(17.4, -13), (14.6, 2), (14.6, 9)], ["white_p", "steel_p"], 16); m.lathe([(17.4, 9), (17.4, 12)], "amber", 16, ("iron", "iron")); m.lathe([(14.6, 12), (18.4, 24)], ["white_p"], 16); m.tube(0, 29, 0, 20.4, 17.4, 10, "char_p", "y", 16, inner="steel"); m.lathe([(17.4, 25), (17.4, 25.6)], "dark", 16, (None, "dark"))
        with m.group("rotor", (0, 25, 31), "z", 9):
            with m.at(0, 25, 31): m.cyl(0, 0, 0, 4.4, 5, "copper", "z", 8, cap="flange"); m.cyl(0, 0, 3.4, 2.4, 3, "amber", "z", 8); [m.radial(1, lambda i: None)]
            for i in range(12):
                with m.at(0, 25, 31, rz=30 * i):
                    with m.at(0, 10.6, 0, ry=34): m.cbox((-2.2, -6.6, -.5), (2.2, 6.4, .5), "steel_p" if i % 3 else "pearl", .4)
        for a in range(0, 360, 60):
            with m.at(0, 25, -4, rz=a + 30): m.pipe([(0, 16, -20), (0, 19.6, -14), (0, 19.6, 4), (0, 16, 10)], 1.1, "copper", 2)
        m.pipe([(12, 36, -26), (12, 45, -26), (12, 45, -10), (6, 40, -8)], 2.2, "steel"); m.cbox((-6, 42, -30), (6, 46.6, -20), "char_p", 1); m.led(0, 47, -25, "green", 3, .8, 3); m.cable([(-6, 44, -24), (-17, 38, -20), (-19, 14, -20), (-16, 6, -14)], .6, "red")
        for q in (-1, 1): m.box((q * 17.6 - .2, 20, -30), (q * 17.6 + .2, 27, -20), "louvre")
    m.cbox((-19, 5, -10), (-12, 21, 2), "char_p", 1); m.box((-18, 9, 2), (-13, 18, 2.2), "dark", faces=("south",), front={"south": "keys"}); plate(m, 4, 3, 7.4, "g_turb", 20, lamp=False); return m

@grand(5, 4, 3, "Alternateur", "minecraft:iron_block", "giant.hum")
def grand_alternateur(m, Z):
    with m.at(0, 0, Z):
        socle(m, -39, 39, -20, 20, 6)
        with m.at(-6, 31, 0, rz=-90):
            m.lathe([(19, -20), (21, -18), (21, 16), (19, 18)], ["amber", "char_p", "amber"], 16, ("iron", "iron"))
            m.radial(16, lambda i: m.cbox((-1.1, -17, 20), (1.1, 15, 25), "steel_p" if i % 2 else "iron", .5)); m.lathe([(24, -3), (24, 1)], "white_p", 16, ("char", "char"))
            m.lathe([(12, 18), (12, 24), (9, 26)], ["steel", "char"], 12, (None, "flange")); m.lathe([(13, -20), (13, -26), (10, -28)][::-1], ["char", "steel"], 12, ("flange", None))
        with m.group("arbre", (28, 31, Z), "x", 7):
            with m.at(27, 31, 0, rz=-90): m.lathe([(4, -8), (4, 9)], "steel", 8, (None, "copper")); m.lathe([(11.6, 0), (11.6, 4)], "amber", 12, ("iron", "iron")); m.radial(6, lambda i: m.cbox((-1.6, 4, 5), (1.6, 6, 9.6), "copper", .4))
        m.cbox((33, 6, -10), (39, 36, 10), "char_p", 1.4); m.cbox((32, 25, -7), (39.4, 38, 7), "iron", 1.4)
        for x in (-22, 10): m.cbox((x - 5, 6, -17), (x + 5, 13, 17), "iron", 1.6)
        # boîte de sortie : trois traversées en porcelaine
        m.cbox((-22, 52, -9), (10, 57, 9), "char_p", 1); [(m.lathe([(2.6, 57), (3.4, 58), (2.2, 59), (3.2, 60), (2, 61), (1.2, 62.8)], "white", 8, (None, "copper"), 0) if False else None) for _ in ()]
        for x in (-16, -6, 4):
            with m.at(x, 0, 0): m.lathe([(3.2, 57), (2, 58.6), (3, 59.4), (1.6, 61.4)], ["white", "white", "pearl"], 8, (None, "copper")); m.led(0, 54.4, 9.2, "amber", 3, 1)
    m.cbox((-38, 7, -10), (-28, 26, 2), "char_p", 1); m.box((-37, 14, 2), (-29, 24, 2.2), "dark", faces=("south",), front={"south": "s_g2"}, glow=True); m.box((-37, 8.4, 2), (-29, 12.6, 2.2), "dark", faces=("south",), front={"south": "keys"}); plate(m, -4, 3.2, 5, "g_alt", 26, lamp=False); return m

@grand(3, 5, 3, "Presse hydraulique", "minecraft:piston")
def grand_presse(m, Z):
    with m.at(0, 0, Z):
        socle(m, -23, 23, -22, 22, 6); m.cbox((-15, 7, -15), (15, 15, 15), "steel_p", 2); m.cbox((-12, 15, -12), (12, 17, 12), "iron", 1); m.cbox((-6, 17, -4), (6, 20, 4), "copper", .6); m.box((-14, 9, 15), (14, 11, 15.2), "hazard", faces=("south",))
        for x in (-18, 18):
            for z in (-16, 16): m.cyl(x, 38, z, 2.8, 62, "steel", "y", 8); [m.cyl(x, y, z, 4, 3, "amber", "y", 8) for y in (9, 52, 68)]
        m.cbox((-23, 54, -21), (23, 66, 21), "white_p", 2.4, 1); m.box((-14, 58, 21), (14, 62, 21.2), "led_amber", glow=True, faces=("south",)); m.lathe([(9, 66), (9, 74), (7, 76), (7, 78.4)], ["char_p", "iron", "steel"], 12, (None, "flange"))
        for q in (-1, 1): m.lathe([(4, 0)] * 2, "char", 8) if False else None; m.hose([(q * 7, 72, 0), (q * 15, 74, 2), (q * 21, 64, 8), (q * 22, 40, 10), (q * 21, 12, 12)], 1.4, "hose_y" if q > 0 else "rubber")
        with m.group("verin", (0, 40, 0), "y", 0, bob=9):
            m.cyl(0, 54, 0, 6, 30, "steel", "y", 12); m.cbox((-17, 34, -15), (17, 42, 15), "amber", 2); m.cbox((-12, 31, -11), (12, 34, 11), "iron", 1); m.box((-10, 37, 15), (10, 39, 15.2), "char", faces=("south",))
            for x in (-18, 18):
                for z in (-16, 16): m.cyl(x, 38, z, 4.2, 6, "char", "y", 8)
    m.cbox((13, 6, 0), (22, 26, 6.6), "char_p", 1); m.box((14, 15, 6.6), (21, 24, 6.8), "dark", faces=("south",), front={"south": "s_g3"}, glow=True); m.cyl(17.5, 10, 7, 2.4, 1.6, "red", "z", 8); plate(m, -5, 48, 1.4, "g_presse", 24, lamp=False); m.cbox((-18, 45, -3), (8, 51, .6), "iron", .6); return m

@grand(3, 5, 3, "Bras robotisé", "minecraft:redstone_block")
def grand_bras(m, Z):
    with m.at(0, 0, Z):
        m.lathe([(20, 0), (22, 1.4), (22, 5), (19, 7)], ["char", "iron", "char_p"], 12, (None, "tread")); m.lathe([(22.1, 2.4), (22.1, 3.8)], "hazard", 12); m.lathe([(13, 7), (13, 11), (11, 13)], ["steel", "amber"], 12, (None, "iron"))
        with m.group("bras", (0, 14, 0), "y", 1055):
            m.lathe([(12, 13), (12, 17), (9, 20)], ["char_p", "orange"], 12, (None, "char"))
            for q in (-1, 1): m.cbox((q * 7 - 2.4, 17, -6), (q * 7 + 2.4, 34, 6), "orange", 1.6)
            m.cyl(0, 30, 0, 5, 20, "steel", "x", 10); [m.cyl(q * 10.4, 30, 0, 3.4, 1.4, "char", "x", 8, cap="flange") for q in (-1, 1)]
            with m.at(0, 30, 0, rx=-22):
                m.cbox((-4.4, 0, -4), (4.4, 30, 4), "orange", 1.6); m.cbox((-3, 4, 4), (3, 26, 5), "char_p", .5); m.box((-1, 6, 5), (1, 24, 5.2), "led_amber", glow=True, faces=("south",)); m.sweep([(0, 5, -4), (0, 9, -8), (0, 24, -7), (0, 28, -3)], 1.3, "steel", 6); m.hose([(4, 2, -2), (7.4, 10, -4), (7.4, 22, -4), (5, 30, 0)], 1.1)
                with m.at(0, 31, 0, rx=104):
                    m.cyl(0, 0, 0, 5, 12, "char", "x", 10, cap="flange"); m.cbox((-3.6, 2, -3.4), (3.6, 21, 3.4), "orange", 1.4); m.cbox((-2.6, 21, -2.6), (2.6, 25, 2.6), "steel", .8); m.cyl(0, 26.4, 0, 3.6, 3, "char", "y", 8)
                    for q in (-1, 1): m.sweep([(q * 1.4, 28, 0), (q * 4.6, 31, 0), (q * 3.4, 36, 0)], 1.1, "steel", 4); m.c(q * 3, 36, 0, 1, 2.4, 3, "amber")
                    m.led(0, 23, 2.8, "cyan", 2.6, 1.2); m.cable([(3, 4, 3), (5, 12, 5), (3, 20, 4), (1, 26, 3)], .5, "cyan")
    m.cbox((-22, 0, -4), (-13, 15, 4), "char_p", 1); m.box((-21, 7, 4), (-14, 13, 4.2), "dark", faces=("south",), front={"south": "keys2"}); m.led(-17.5, 4.4, 4.2, "green", 3, .8); return m

@grand(3, 6, 3, "Cuve sous pression", "minecraft:cauldron", None)
def grand_cuve(m, Z):
    with m.at(0, 0, Z):
        m.radial(4, lambda i: (m.cbox((-3, 0, 14), (3, 20, 20), "iron", 1), m.cbox((-4.4, 0, 12.6), (4.4, 2, 21.4), "char", 1)), .5); m.lathe([(5, 6), (14, 10), (20, 17), (20, 20)], ["steel_p", "white_p", "amber"], 16, ("flange", None))
        m.lathe([(20, 20), (20, 44)], "white_p", 16); m.lathe([(20.9, 44), (20.9, 48)], "cyan", 16, ("iron", "iron")); m.lathe([(20, 48), (20, 68)], "white_p", 16); m.lathe([(20.9, 68), (20.9, 71)], "amber", 16, ("iron", "iron")); m.lathe([(20, 71), (17.6, 79), (10, 85)], ["white_p", "pearl_p"], 16, (None, "flange")); m.lathe([(4, 85), (4, 89), (6, 89), (6, 92)], ["steel", "iron", "amber"], 8, (None, "iron")); m.cyl(0, 10, 0, 3, 14, "steel", "y", 8)
        rail(m, [(-12, 12), (12, 12)], 82, 10) if False else None
        # échelle à crinoline, niveau à tube
        with m.at(ry=68):
            for q in (-1, 1): m.box((q * 4 - .5, 4, 21), (q * 4 + .5, 90, 22), "amber")
            [m.box((-3.6, y, 21.2), (3.6, y + .8, 21.9), "steel") for y in range(7, 88, 5)]
        with m.at(ry=-30): m.cbox((-2.6, 24, 19.6), (2.6, 66, 21.4), "char", .6); m.cyl(0, 45, 22, 1.2, 38, "glass_c", "y", 6, alpha=.4); m.cyl(0, 38, 22, .8, 24, "led_cyan", "y", 6, glow=1); [m.box((1.4, y, 21.4), (2.4, y + .5, 21.8), "white") for y in range(27, 64, 4)]
        m.pipe([(0, 9, 0), (0, 5, 0), (13, 5, 5), (22, 5, 5)], 2.4, "steel") if False else m.pipe([(0, 4, 0), (0, 4, 21)], 2.4, "steel"); m.cyl(0, 9, 17, 3.4, 1.2, "red", "y", 8); m.cyl(0, 7, 17, .8, 4, "iron", "y", 6)
        with m.at(0, 56, 0): m.face(((-9, -4, 20.4), (9, -4, 20.4), (9, 4, 20.4), (-9, 4, 20.4)), "g_o2", stretch=True); m.cbox((-10, -5, 19), (10, 5, 20.2), "char", .6)
        with m.at(0, 33, 0): m.cyl(0, 0, 20.6, 5, 1.6, "char", "z", 12, cap="dial")
        m.led(0, 93, 0, "red", 2, 1.4, 2)
    return m

@grand(5, 8, 5, "Silo à grain", "minecraft:hay_block", None)
def grand_silo(m, Z):
    with m.at(0, 0, Z):
        m.radial(6, lambda i: (m.cbox((-2.4, 0, 28), (2.4, 34, 33), "steel_p", .8), m.cbox((-5, 0, 26), (5, 2, 36), "iron", 1), m.sweep([(0, 5, 30), (15.4, 28, 26.4)], .9, "iron", 4)), .5)
        m.lathe([(5, 14), (32, 34), (34, 36)], ["steel_p", "amber"], 16, ("dark", None)); m.cyl(0, 10, 0, 5, 9, "char", "y", 8); m.cbox((-7, 4, -7), (7, 7, 7), "amber", 1)
        for i in range(5): y = 36 + i * 13; m.lathe([(33.4, y), (34.4, y + 1.5), (33.4, y + 3)], ["char"] if False else ["steel", "steel"], 16); m.lathe([(33.4, y + 3), (33.4, y + 13)], "white_p" if i % 2 == 0 else "pearl_p", 16)
        m.lathe([(35, 101), (34, 104), (10, 118), (10, 121)], ["amber", "white_p", "iron"], 16, ("iron", "flange")); m.lathe([(5, 121), (5, 125), (7, 125), (7, 126.6)], ["steel", "iron", "amber"], 8, (None, "iron"))
        with m.at(ry=50):
            for q in (-1, 1): m.box((q * 4 - .6, 0, 35.6), (q * 4 + .6, 103, 36.8), "amber")
            [m.box((-3.5, y, 35.8), (3.5, y + .9, 36.6), "steel") for y in range(4, 102, 6)]
        m.pipe([(-37, 0, 10), (-37, 116, 10), (-30, 123, 8), (0, 123, 0)], 2.6, "steel", 5); m.cbox((-39, 0, 5), (-33, 12, 15), "char_p", 1); [m.cbox((-39, y, 7.4), (-33.6, y + 2, 12.6), "amber", .6) for y in (40, 75, 105)]
        with m.at(0, 76, 0): m.cbox((-15, -7, 32.6), (15, 7, 34.4), "char", 1, axis="z"); m.face(((-14, -5.4, 34.5), (14, -5.4, 34.5), (14, 5.4, 34.5), (-14, 5.4, 34.5)), "g_silo", stretch=True)
        m.cbox((-3, 44, 33), (3, 70, 34.6), "dark", .5); [m.box((-2, 46 + k_ * 3, 34.6), (2, 48 + k_ * 3, 34.8), "led_lime" if k_ < 5 else "iron", glow=k_ < 5, faces=("south",)) for k_ in range(8)]
    return m

@grand(5, 3, 3, "Échangeur thermique", "minecraft:copper_ingot")
def grand_echangeur(m, Z):
    with m.at(0, 0, Z):
        for x in (-24, 24): m.cbox((x - 4, 0, -16), (x + 4, 10, 16), "iron", 1.6); m.cbox((x - 5.4, 0, -18), (x + 5.4, 2.4, 18), "char", 1)
        with m.at(0, 21, 0, rz=-90):
            m.lathe([(10, -39), (13.4, -36), (13.4, -30)], ["white_p", "white_p"], 12, ("flange", None)); m.lathe([(16, -30), (16, -26)], "amber", 12, ("iron", "iron")); m.lathe([(13.4, 30), (13.4, 36), (10, 39)], ["white_p", "white_p"], 12, (None, "flange")); m.lathe([(16, 26), (16, 30)], "amber", 12, ("iron", "iron"))
            m.lathe([(8, -26), (8, 26)], "dark", 8); m.radial(10, lambda i: m.cyl(0, 0, 11, 1.7, 52, "copper", "y", 6)); [m.lathe([(13.6, y), (13.6, y + 1.6)], "steel", 12, ("iron", "iron")) for y in (-18, -9, 0, 9, 18)]
        for x, c in ((-33, "red"), (33, "blue")): m.pipe([(x, 32, 0), (x, 45, 0), (x * .62, 45, 0), (x * .62, 45, -18)], 3, c, 4); m.cyl(x, 38, 4.6, 2.6, 1, "dark", "z", 8, cap="dial")
        for x in (-12, 0, 12): m.led(x, 36, 0, "orange" if x < 0 else "amber" if x == 0 else "cyan", 4, .8, 3); m.cbox((x - 3, 34.6, -2.6), (x + 3, 35.8, 2.6), "char", .4)
    m.cbox((-12, 0, -5), (12, 5, 5), "char_p", 1); plate(m, 0, 7, 5, "g_ech", 22, lamp=False); return m

@grand(3, 3, 3, "Grosse pompe", "minecraft:bucket")
def grand_pompe(m, Z):
    with m.at(0, 0, Z):
        socle(m, -23, 23, -22, 22, 6, bande=False); m.cbox((-10, 6, -18), (10, 26, 0), "blue", 2.4); [m.box((-8, y, 0), (8, y + 1.2, .3), "navy", faces=("south",)) for y in (10, 14, 18, 22)]
        m.cyl(0, 21, 5, 10, 10, "blue", "z", 12); m.cyl(0, 21, 10.6, 11.6, 2, "iron", "z", 12); m.bolts(0, 21, 11.8, 10, 8, "z", 1.2)
        with m.group("volant", (0, 21, 0), "z", 5):
            m.cyl(0, 21, 13.4, 3, 4, "steel", "z", 8); m.tube(0, 21, 14.4, 15, 12, 3.4, "amber", "z", 16); [m.radial(1, lambda i: None)]
            for i in range(5):
                with m.at(0, 21, 14.4, rz=72 * i): m.cbox((-1.3, 2, -1), (1.3, 12.6, 1), "steel", .4)
        for q in (-1, 1): m.pipe([(q * 9, 18, -9), (q * 17, 18, -9), (q * 17, 44, -9) if q > 0 else (q * 17, 10, -9), (q * 17, 45, -9) if q > 0 else (q * 23, 10, -9)], 3.4, "steel", 4); m.cyl(q * 17, 30 if q > 0 else 18, -9, 5, 2.6, "copper", "y", 8)
        m.cyl(17, 38, -4, 3.8, 1.2, "red", "z", 8); m.cbox((-9, 26, -16), (9, 31, -2), "char_p", 1); m.cyl(0, 36, -9, 5.4, 11, "white_p", "y", 12, cap="flange"); m.cyl(0, 42.6, -9, 2.6, 2, "copper", "y", 8); m.led(-6, 29, -1.9, "green", 2, 1); m.led(-2, 29, -1.9, "cyan", 2, 1)
    m.box((-13, .8, 6.1), (13, 5.4, 6.4), "dark", faces=("south",), front={"south": "g_pompe"}); return m

@grand(5, 4, 2, "Grappe de calcul", "minecraft:comparator")
def grand_calcul(m, Z):
    rr = random.Random(3); m.cbox((-39, 0, -23), (39, 3, 7), "char", 1.4)
    for i in range(5):
        x = -31 + i * 15.5; m.cbox((x - 7, 3, -21), (x + 7, 58, 4), "dark", 1); m.cbox((x - 7.4, 56, -21.6), (x + 7.4, 61, 5), "char_p", 1); m.box((x - 6.4, 4, 4), (x + 6.4, 55, 4.3), "black", faces=("south",))
        if i == 2: m.box((x - 5.8, 34, 4.3), (x + 5.8, 45, 4.6), "dark", faces=("south",), front={"south": "s_g6"}, glow=True); m.box((x - 5.8, 30, 4.3), (x + 5.8, 33, 4.6), "dark", faces=("south",), front={"south": "keyboard"})
        for k_ in range(12):
            y = 6 + k_ * 4
            if i == 2 and 28 < y < 46: continue
            m.box((x - 5.8, y, 4.2), (x + 5.8, y + 3.1, 5), "char" if k_ % 3 else "iron"); [m.box((x - 5 + j * 1.7, y + 1, 5), (x - 4 + j * 1.7, y + 2, 5.2), "led_" + rr.choice(("cyan", "cyan", "green", "amber", "blue")), glow=True, faces=("south",)) for j in range(6) if rr.random() < .62]; m.box((x + 3.6, y + .8, 5), (x + 5, y + 2.2, 5.3), "steel", faces=("south",))
        m.led(x, 58.6, 5.2, "cyan", 9, .9)
    for q in (-1, 1): m.pipe([(q * 34, 61, -8), (q * 34, 63, -8), (0, 63, -8)], 1.4, "cyan" if q < 0 else "blue", 2)
    with m.group("souffle", (0, 0, 0), "y", 0): pass
    return m

@grand(5, 7, 5, "Grande parabole", "minecraft:daylight_detector")
def grand_parabole(m, Z):
    with m.at(0, 0, Z):
        m.lathe([(24, 0), (26, 1.6), (26, 6), (22, 8)], ["char", "iron", "white_p"], 12, (None, "tread")); m.radial(4, lambda i: m.cbox((-3, 2, 22), (3, 6, 30), "iron", 1), .5); m.lathe([(14, 8), (11, 30), (13, 33), (13, 37)], ["white_p", "amber", "char_p"], 12, (None, "iron")); m.radial(4, lambda i: m.box((-2, 14, 12.6), (2, 24, 13.4), "louvre"), 0)
        with m.group("tete", (0, 40, 0), "y", .35):
            m.lathe([(12, 37), (12, 42), (9, 44)], ["steel", "char"], 12, (None, "iron")); [m.cbox((q * 10 - 2.4, 40, -5), (q * 10 + 2.4, 66, 5), "white_p", 1.4) for q in (-1, 1)]; m.cyl(0, 62, 0, 4, 26, "steel", "x", 10); [m.cyl(q * 13.6, 62, 0, 5, 1.6, "amber", "x", 10, cap="flange") for q in (-1, 1)]; m.cbox((-7, 52, -14), (7, 66, -5), "char_p", 1.4)
            with m.at(0, 64, 0, rx=52):
                P = [(5, 0), (17, 3.4), (27, 9.6), (34, 18)]; m.lathe(P, "white_p", 16, ("char", None)); m.lathe([(r_ - 1, y + 1.1) for r_, y in P][::-1], "pearl_p", 16); m.lathe([(34.6, 17.6), (35.8, 18.6), (35.8, 20.4), (33.4, 20.6)], "amber", 16); m.radial(8, lambda i: m.sweep([(0, -1, 5), (0, 2.4, 17.6), (0, 8.4, 27.6), (0, 16.6, 34.6)], .8, "steel", 4), .5)
                m.radial(3, lambda i: m.sweep([(0, 11, 27), (0, 37, 3)], .8, "steel", 4)); m.cyl(0, 38, 0, 4, 6, "char", "y", 8); m.cyl(0, 34.4, 0, 2.6, 1.4, "led_cyan", "y", 8, glow=1)
        m.cbox((-9, 5, 18), (9, 20, 24), "char_p", 1); m.box((-7, 9, 24), (7, 18, 24.2), "dark", faces=("south",), front={"south": "s_g5"}, glow=True)
    return m

@grand(5, 11, 3, "Éolienne", "minecraft:lightning_rod")
def grand_eolienne(m, Z):
    with m.at(0, 0, Z - 4):
        m.lathe([(16, 0), (17, 1.4), (17, 5), (13, 7)], ["char", "iron", "white_p"], 12, (None, "char")); m.lathe([(8.4, 7), (7, 60), (5, 124)], ["white_p", "white_p"], 8, (None, "iron")); [m.lathe([(r_, y), (r_, y + 2)], "amber" if y != 60 else "char", 8, ("iron", "iron")) for r_, y in ((8.8, 30), (7.6, 60), (6.8, 92))]
        m.cbox((-4, 9, 6), (4, 24, 9.4), "char", .8); m.led(0, 21, 9.6, "green", 3, 1); m.cbox((-6, 122, -18), (6, 135, 11), "white_p", 2.4); m.cbox((-4, 135, -14), (4, 137.4, -2), "char_p", .8); m.sweep([(0, 137, -12), (0, 146, -12)], .5, "steel", 4); m.led(0, 147, -12, "red", 1.6, 1.6, 1.6); m.box((-6.2, 126, -14), (-6, 131, -4), "louvre"); m.box((6, 126, -14), (6.2, 131, -4), "louvre")
        with m.at(6.2, 128, 3, ry=90): m.face(((-5, -2, .1), (5, -2, .1), (5, 2, .1), (-5, 2, .1)), "g_eol", stretch=True)
    with m.group("pales", (0, 128.5, Z), "z", -2.4):
        with m.at(0, 128.5, Z + 9):
            m.cyl(0, 0, 0, 6, 6, "char_p", "z", 10); m.lathe([(1, 0)] * 2, "white", 8) if False else None; m.cyl(0, 0, 4, 4, 3, "amber", "z", 8, r2=2)
            for i in range(3):
                with m.at(rz=120 * i):
                    with m.at(0, 0, 0, ry=16): m.cbox((-2, 4, -1.4), (2, 10, 1.4), "steel", .6); m.cbox((-3.6, 10, -.9), (3.2, 24, .9), "white_p", .5); m.cbox((-2.8, 24, -.7), (2.2, 34, .7), "white_p", .4); m.cbox((-2, 34, -.6), (1.4, 39, .6), "orange", .4)
    return m

@grand(5, 6, 5, "Pont roulant", "minecraft:chain")
def grand_pont(m, Z):
    with m.at(0, 0, Z):
        for x in (-34, 34):
            for z in (-32, 32): m.cbox((x - 4.4, 0, z - 4.4), (x + 4.4, 3, z + 4.4), "char", 1); m.cbox((x - 2.6, 3, z - 2.6), (x + 2.6, 78, z + 2.6), "amber", .8); [m.box((x - 2.8, y, z - 2.8), (x + 2.8, y + 3, z + 2.8), "char") for y in (12, 18, 24)]
            m.cbox((x - 3.6, 78, -38), (x + 3.6, 85, 38), "steel_p", 1); m.box((x - 1, 85, -38), (x + 1, 86.4, 38), "iron"); [m.sweep([(x, 62, q * 31), (x, 78, q * 16)], 1.2, "amber", 4) for q in (-1, 1)]
        with m.group("chariot", (0, 86, 0), "z", 0, bob=16, dir=(0, 0, 1)):
            for z in (-6, 6): m.cbox((-38, 86.4, z - 2.4), (38, 92, z + 2.4), "amber", .8); m.box((-30, 88, z + 2.4), (30, 90, z + 2.6), "char", faces=("south",))
            m.cbox((-10, 88, -9), (10, 95, 9), "char_p", 1.4); m.cyl(0, 86, 0, 4, 14, "steel", "x", 8); m.led(0, 92, 9.2, "amber", 5, 1.2)
            for q in (-1, 1): m.cyl(q * 2.4, 66, 0, .6, 38, "steel", "y", 4)
            m.cbox((-5, 42, -3.4), (5, 50, 3.4), "amber", 1); m.sweep([(0, 42, 0), (0, 38, 0), (4, 35, 0), (3, 30, 0), (-2, 30, 0)], 1.4, "steel", 6)
            m.cbox((-11, 12, -9), (11, 28, 9), "orange", 1); m.box((-8, 15, 9), (8, 25, 9.2), "char", faces=("south",), front={"south": "g_grue"}); [m.sweep([(x, 28, z), (0, 31, 0)], .5, "steel", 4) for x in (-10, 10) for z in (-8, 8)]
    return m

@grand(5, 4, 5, "Champ solaire", "minecraft:lapis_block", None)
def grand_solaire(m, Z):
    with m.at(0, 0, Z):
        for x in (-22, 22): m.cbox((x - 6, 0, -14), (x + 6, 3, 14), "char", 1); m.cbox((x - 2.4, 3, -2.6), (x + 2.4, 30, 2.6), "white_p", .8); m.sweep([(x, 5, 12), (x, 26, 2)], 1.2, "steel", 4); m.cyl(x, 31, 0, 4, 7, "amber", "x", 8)
        m.cyl(0, 31, 0, 2.2, 78, "steel", "x", 8)
        with m.at(0, 32.6, 0, rx=34):
            m.cbox((-39, 0, -36), (39, 2.4, 36), "steel_p", .8); [m.box((-39.2, -.2, z - .7), (39.2, 3, z + .7), "white") for z in (-36, 0, 36)]; [m.box((x - .7, -.2, -36), (x + .7, 3, 36), "white") for x in (-39, -13, 13, 39)]
            for i in range(3):
                for j in range(2):
                    x0, z0 = -38 + i * 26, -35 + j * 36
                    for a in range(4):
                        for b in range(5): m.box((x0 + a * 6 + .3, 2.5, z0 + b * 6.8 + .3), (x0 + a * 6 + 5.8, 2.9, z0 + b * 6.8 + 6.5), "navy" if (a + b) % 2 else "blue", faces=("up",))
        m.cbox((-9, 0, 4), (9, 14, 14), "char_p", 1.2); m.box((-6, 5, 14), (6, 12, 14.2), "dark", faces=("south",), front={"south": "s_g2"}, glow=True); m.hose([(9, 5, 9), (16, 2, 9), (20, 3, 6)], 1.2)
    return m

@grand(5, 3, 2, "Grand aquarium", "minecraft:tropical_fish_bucket", None)
def grand_aquarium(m, Z):
    with m.at(0, 0, Z):
        m.cbox((-39, 0, -14), (39, 9, 14), "white_p", 1.4, 1); m.box((-36, 3, 14), (36, 4.2, 14.2), "led_cyan", glow=True, faces=("south",)); m.cbox((-39, 41, -14), (39, 47, 14), "char_p", 1.2); m.box((-36, 40.6, -11), (36, 41, 11), "lamp", glow=True, faces=("down",)); [m.box((x - .8, 9, z - .8), (x + .8, 41, z + .8), "steel") for x in (-38, 38) for z in (-13, 13)]
        m.box((-37, 9, -12.4), (37, 11.4, 12.4), "sand"); rr = random.Random(6); m.box((-37.4, 9, -12.8), (37.4, 41, 12.8), "glass_c", alpha=.16, faces=("south", "east", "west", "north"))
        for x, z, c in ((-28, -4, "rasp"), (-22, 5, "orange"), (9, -5, "violet"), (26, 3, "rasp"), (30, -6, "amber")):
            for k_ in range(6): a = rr.uniform(0, 6.28); h_ = rr.uniform(4, 12); m.sweep([(x, 11, z), (x + math.cos(a) * 2, 11 + h_ * .5, z + math.sin(a) * 2), (x + math.cos(a) * 4, 11 + h_, z + math.sin(a) * 3)], .8, c, 4)
        for x, z, w in ((-10, 0, 9), (0, 3, 6), (18, -2, 7)): m.cbox((x - w / 2, 11, z - w / 2.4), (x + w / 2, 11 + w * .8, z + w / 2.4), "iron", 1.4); m.cbox((x - w / 3, 11 + w * .8, z - w / 4), (x + w / 4, 13 + w, z + w / 4), "steel", .8)
        for x in (-33, -15, 4, 14, 34): [m.sweep([(x + d, 11, d), (x + d + 1.4, 20, d), (x + d - .8, 30, d + 1)], .6, "feuille", 4) for d in (-1.6, 1.6)]
        def poisson(x, y, z, c, s_=1, sens=1): m.cbox((x - 3 * s_, y - 1.4 * s_, z - .7 * s_), (x + 3 * s_, y + 1.4 * s_, z + .7 * s_), c, .5); m.c(x - sens * 3.8 * s_, y, z, 1.4 * s_, 2.6 * s_, .5, "amber"); m.c(x + sens * 1.8 * s_, y + .5 * s_, z + .75 * s_, .7, .7, .3, "black"); m.c(x, y + 1.8 * s_, z, 2.4 * s_, .9, .4, "white")
        for n, (dx, L_) in enumerate((((1, 0, 0), ((-20, 27, 5, "orange", 1), (-13, 31, 3, "orange", .8), (-26, 33, 6, "orange", .8))), ((-1, .1, 0), ((16, 22, 7, "blue", 1.1), (22, 28, 2, "blue", .9))), ((.6, .3, 0), ((2, 34, -5, "violet", 1), (-4, 21, -7, "lime", .8))))):
            with m.group("banc%d" % n, (0, 26, 0), "y", 0, bob=(13, 12, 14)[n], dir=dx): [poisson(x, y, z, c, s_, 1 if dx[0] > 0 else -1) for x, y, z, c, s_ in L_]
    return m

@grand(5, 8, 5, "Grand arbre", "minecraft:azalea", None)
def grand_arbre(m, Z):
    rr = random.Random(21)
    with m.at(0, 0, Z):
        m.lathe([(38, 0), (39, 1), (39, 8), (36, 10)], ["char", "white_p", "amber"], 8, (None, "terre")); m.lathe([(39.2, 3), (39.2, 4.2)], "led_green", 8, glow=1); m.lathe([(35, 9.8), (30, 12)], "feuille_s", 8, (None, "feuille"))
        for x, z, w, c in ((22, 14, 7, "iron"), (-20, 18, 9, "steel"), (-24, -12, 6, "iron"), (15, -23, 8, "steel")): m.cbox((x - w / 2, 10, z - w / 2), (x + w / 2, 11 + w * .6, z + w / 2), c, 1.6)
        for k_ in range(26): a, r_ = rr.uniform(0, 6.28), rr.uniform(14, 31); h_ = rr.uniform(3, 7); x, z = math.cos(a) * r_, math.sin(a) * r_; m.box((x - .4, 11, z - .4), (x + .4, 11 + h_, z + .4), "feuille"); m.c(x, 11.6 + h_, z, 1.7, 1.5, 1.7, rr.choice(("white", "amber", "violet", "rasp")))
        T = m.path([(0, 10, 0), (3, 26, 1), (-2, 44, 3), (1, 62, 0), (0, 78, -1)], 6); n = len(T)
        for i in range(n - 1): m.sweep([T[i], T[i + 1] + (T[i + 1] - T[i]) * .12], 6.4 - 3.6 * i / n, "tan_d", 8)
        for a in range(0, 360, 60): t = math.radians(a + 10); m.sweep([(math.cos(t) * 13, 10, math.sin(t) * 13), (math.cos(t) * 7, 14, math.sin(t) * 7), (math.cos(t) * 3, 22, math.sin(t) * 3)], 1.9, "tan_d", 6)
        B = [((1, 40, 3), (14, 54, 12), (25, 60, 16)), ((-1, 46, 3), (-14, 58, 8), (-25, 66, 10)), ((0, 52, 2), (-8, 66, -12), (-16, 74, -21)), ((1, 58, 1), (12, 72, -8), (22, 80, -14)), ((0, 66, 0), (-6, 82, 4), (-12, 94, 6)), ((0, 72, 0), (6, 88, 2), (9, 100, 2))]
        for b in B: m.sweep(m.path(b, 4), 1.9, "tan_d", 6)
        with m.group("feuilles", (0, 70, 0), "y", 0, bob=.6): feuillage(m, [(25, 64, 16, 21), (13, 66, 15, 17), (-26, 70, 10, 22), (-13, 70, 13, 18), (-17, 80, -21, 21), (22, 84, -14, 22), (8, 82, -14, 17), (-12, 98, 6, 22), (9, 106, 2, 24), (0, 90, 16, 18), (24, 76, 4, 17), (-26, 84, -6, 17), (0, 116, 0, 14), (4, 94, -14, 20)], rr)
    return m

@grand(5, 5, 5, "Planétaire", "minecraft:ender_eye")
def grand_planetaire(m, Z):
    with m.at(0, 0, Z):
        m.lathe([(37, 0), (39, 1.4), (39, 6), (35, 9)], ["char", "iron", "white_p"], 16, (None, "char_p")); m.lathe([(39.2, 2.6), (39.2, 4)], "led_violet", 16, glow=1); m.lathe([(24, 9), (22, 13), (12, 14)], ["steel_p", "char"], 12, (None, "dark")); m.lathe([(9, 14), (7, 16)], "plasma_blue", 8, (None, "led_cyan"), 1)
        m.radial(8, lambda i: (m.cbox((-3, 9, 29), (3, 14, 35), "char_p", .8), m.box((-2, 11, 35), (2, 12.4, 35.2), "led_cyan", glow=True, faces=("south",))), .5); m.lathe([(8, 16), (33, 70)], "plasma_blue", 8, glow=1, alpha=.07)
        with m.group("soleil", (0, 44, 0), "y", 1.2, pulse=.03): m.ball(0, 44, 0, 6.6, "led_amber", 12, 6, glow=1); m.torus(0, 44, 0, 9.4, .5, "led_orange", glow=1)
        for n_, (r_, sp, e, c, an) in enumerate(((13, 4, 1.6, "sand", 0), (18, 2.9, 2.4, "teal", 0), (24, 2, 2.9, "orange", 0), (31, 1.2, 4.2, "violet", 1), (36.4, .8, 2.2, "cyan", 0))):
            with m.group("p%d" % n_, (0, 44, 0), "y", sp):
                with m.at(0, 44, 0, rx=(3, -4, 5, -3, 4)[n_], rz=(4, 3, -3, 4, -4)[n_]):
                    m.torus(0, 0, 0, r_, .16, "led_blue", n=32, m=4, glow=1, alpha=.45)
                    with m.at(ry=70 * n_):
                        m.ball(0, 0, r_, e, c, 8, 5)
                        if an: m.torus(0, 0, r_, e + 2.6, .5, "sand", n=16, m=4)
    return m

@grand(3, 7, 3, "Monument des pionniers", "minecraft:gold_ingot", None)
def grand_monument(m, Z):
    with m.at(0, 0, Z):
        m.cbox((-23, 0, -23), (23, 4, 23), "iron", 3); m.cbox((-19, 4, -19), (19, 8, 19), "char_p", 2.4); m.cbox((-14, 8, -14), (14, 24, 14), "pearl_p", 2.4, 1); m.box((-10, 11, 14), (10, 21, 14.3), "gold", faces=("south",)); [m.box((-8, y, 14.3), (8 - k_ * 2.4, y + 1, 14.5), "dark", faces=("south",)) for k_, y in enumerate((18.4, 16.2, 14, 11.9))]
        [m.led(x, 5.6, 19.2, "amber", 5, .9) for x in (-11, 11)]
        # deux trajectoires qui montent et se rejoignent autour d'une étoile
        for q in (0, 180):
            with m.at(ry=q):
                P = m.path([(9, 24, 0), (12, 40, 7), (3, 58, 12), (-8, 74, 6), (-5, 90, -1), (0, 99, 0)], 4.5)
                for i, (a, b) in enumerate(zip(P, P[1:])): w = 4.4 - 3 * i / len(P); m.sweep([a, b + (b - a) * .1], w, "steel_p" if q else "gold", 4)
        with m.group("etoile", (0, 62, 0), "y", .8, bob=1): m.ball(0, 62, 0, 4.4, "led_amber", 8, 5, glow=1); [m.torus(0, 62, 0, 7, .5, "copper", a, n=16, m=4) for a in ("x", "z")]
        m.ball(0, 102, 0, 3.4, "gold", 8, 5); m.cyl(0, 107, 0, .7, 6, "gold", "y", 4)
    return m

@grand(5, 5, 2, "Mur de ventilation", "minecraft:iron_bars", "giant.hum")
def grand_ventilation(m, Z):
    m.cbox((-39, 0, -23), (39, 80, -4), "char_p", 2); m.cbox((-40, 0, -24), (40, 4, 4), "iron", 1); m.cbox((-40, 76, -24), (40, 80, 2), "iron", 1); [m.cbox((q * 37 - 3, 4, -8), (q * 37 + 3, 76, 1), "white_p", 1) for q in (-1, 1)]
    for i, (x, y) in enumerate(((-17, 22), (17, 22), (-17, 57), (17, 57))):
        m.tube(x, y, -2, 16.4, 14.4, 7, "steel_p" if i in (0, 3) else "amber", "z", 16, inner="dark"); m.cyl(x, y, -5.4, 14.6, .8, "black", "z", 12)
        with m.group("h%d" % i, (x, y, -2), "z", (6, -5, -5.6, 6.4)[i]):
            m.cyl(x, y, -1.4, 3.6, 4, "copper", "z", 8, cap="flange")
            for j in range(7):
                with m.at(x, y, -2.4, rz=360 / 7 * j):
                    with m.at(0, 8.4, 0, ry=32): m.cbox((-2.4, -5, -.4), (2.4, 5.2, .4), "steel", .4)
        [m.box((x - 15, y - .6 + d, 1.8), (x + 15, y + .6 + d, 2.4), "iron") for d in (-8, 0, 8)]; m.box((x - .6, y - 15, 1.8), (x + .6, y + 15, 2.4), "iron")
    m.cbox((-3, 34, -2), (3, 45, 3), "char", .8); m.led(0, 42, 3.2, "green", 2, 1.2); m.led(0, 39.4, 3.2, "cyan", 2, 1.2); m.led(0, 36.8, 3.2, "amber", 2, 1.2); return m

@grand(3, 4, 2, "Caisson de sommeil", "minecraft:white_wool")
def grand_sommeil(m, Z):
    with m.at(0, 0, Z):
        m.cbox((-22, 0, -14), (22, 6, 14), "char_p", 2); m.box((-18, 2.4, 14), (18, 3.6, 14.2), "led_cyan", glow=True, faces=("south",))
        with m.at(0, 5, 1, rx=-9):
            m.cbox((-14, 0, -9), (14, 52, 4), "white_p", 3, axis="y"); m.cbox((-11, 3, 3), (11, 49, 5), "char", 2, axis="z"); m.cbox((-9.4, 5, 4.4), (9.4, 47, 5.6), "tissu", 1.6, axis="z"); m.cbox((-6, 38, 5), (6, 45, 7.4), "white", 1); [m.box((-9, y, 5.7), (9, y + .8, 6), "tissu_n", faces=("south",)) for y in (12, 20, 28, 35)]
            for q in (-1, 1): m.box((q * 10.4 - .5, 6, 4.6), (q * 10.4 + .5, 46, 5.8), "led_cyan", glow=True)
            m.cbox((-12, 3, 5.6), (12, 49, 12), "glass_c", 3, axis="y", alpha=.2); m.cbox((-14.6, 48, -9), (14.6, 56, 9), "white_p", 2); m.led(0, 52, 9.2, "cyan", 8, 1.4); [m.cbox((q * 13.4 - 1.6, 2, -2), (q * 13.4 + 1.6, 49, 9.6), "steel_p", .8) for q in (-1, 1)]; m.cbox((-14.6, -1, -9), (14.6, 4, 11), "steel_p", 1.4)
        m.cbox((15, 6, -6), (23, 30, 6), "char_p", 1); m.box((16, 17, 6), (22, 27, 6.2), "dark", faces=("south",), front={"south": "s_g7"}, glow=True); m.box((16, 9, 6), (22, 15, 6.2), "dark", faces=("south",), front={"south": "keys2"})
        [m.cyl(-19, 6 + 12, z, 3, 24, c, "y", 8, cap="flange") for z, c in ((-6, "blue"), (3, "white_p"))]; m.hose([(-19, 30, 3), (-19, 38, 0), (-14, 44, -6)], 1.1)
    plate(m, 0, 3, 7.6, "g_som", 14, lamp=False) if False else None; return m

@grand(3, 5, 3, "Transformateur", "minecraft:lightning_rod", "giant.hum")
def grand_transfo(m, Z):
    with m.at(0, 0, Z):
        m.cbox((-23, 0, -22), (23, 5, 22), "iron", 2); m.cbox((-15, 5, -13), (15, 44, 13), "char_p", 2.4); m.cbox((-17, 42, -15), (17, 47, 15), "steel_p", 1.4)
        for q in (-1, 1): [m.cbox((q * 15, 9, z - 1), (q * 22.6, 38, z + 1), "steel_p", .6) for z in (-11, -6.6, -2.2, 2.2, 6.6, 11)]; m.cyl(q * 19, 39, 0, 1.6, 26, "iron", "z", 6)
        for i, z in enumerate((-9, 0, 9)):
            for x, h_ in ((-9, 64), (7, 58)):
                with m.at(x, 0, z):
                    for y in range(47, h_, 4): m.lathe([(3.6, y), (2, y + 2.4), (2, y + 4)], ["white", "pearl"], 8, ("pearl", None))
                    m.cyl(0, h_ + 2, 0, 1.2, 5, "copper", "y", 6); m.ball(0, h_ + 6, 0, 2, "copper", 8, 5)
            m.led(-9, 71, z, ("amber", "cyan", "amber")[i], 1.2, 1.2, 1.2)
        m.sweep([(-9, 69, -9), (-9, 69, 9)], .6, "copper", 4); m.cyl(8, 74, 0, 4.4, 28, "white_p", "z", 8, cap="flange"); [m.box((7, 62, z - .8), (9, 71, z + .8), "iron") for z in (-11, 11)]
        m.cbox((-9, 12, 13), (9, 30, 17), "white_p", 1); m.box((-7, 19, 17), (7, 28, 17.2), "dark", faces=("south",), front={"south": "s_g2"}, glow=True); m.box((-7, 13.4, 17), (7, 17.4, 17.2), "dark", faces=("south",), front={"south": "t_hv"})
    plate(m, 0, 2.6, 6.6, "g_transfo", 28, lamp=False); return m

@grand(3, 3, 6, "Conteneur", "minecraft:chest", None)
def grand_conteneur(m, Z):
    with m.at(0, 0, Z):
        for x in (-22, 22):
            for z in (-46, 46): m.cbox((x - 2, 0, z - 2), (x + 2, 47, z + 2), "char_p", .6)
        m.box((-21, 2, -46), (21, 45, 46), "orange_p"); [m.box((q * 21, 4, z), (q * 22.4, 43, z + 4), "orange") for q in (-1, 1) for z in range(-43, 42, 8)]; [m.box((-20, 45, z), (20, 46.2, z + 4), "orange") for z in range(-43, 42, 8)]
        for y in (0, 44): [m.box((x - 1.6, y, -46), (x + 1.6, y + 3, 46), "char") for x in (-22, 22)]; [m.box((-22, y, z - 1.6), (22, y + 3, z + 1.6), "char") for z in (-46, 46)]
        for q in (-1, 1): m.cbox((q * 10.4 - 9.6, 3.4, 46), (q * 10.4 + 9.6, 43.4, 47.4), "orange_p", .8, axis="z"); [m.cyl(q * 10.4 + d, 23, 48.2, .8, 40, "steel", "y", 6) for d in (-5, 5)]; [m.c(q * 10.4 + d, 20, 48.8, 1.6, 5, 1.4, "amber") for d in (-5, 5)]
        m.box((5, 8, 47.4), (16, 13, 47.6), "hazard", faces=("south",))
        for q in (-1, 1):
            with m.at(q * 22.6, 26, 0, ry=90 * q): m.face(((-17, -6, .1), (17, -6, .1), (17, 6, .1), (-17, 6, .1)), "g_cont", stretch=True)
    return m

@grand(5, 9, 5, "Tour de forage", "minecraft:pointed_dripstone")
def grand_forage(m, Z):
    with m.at(0, 0, Z):
        m.cbox((-38, 0, -38), (38, 5, 38), "iron", 3); m.cbox((-34, 5, -34), (34, 7, 34), "tread", 2); m.lathe([(11, 7), (11, 10), (8, 12)], ["amber", "char"], 8, (None, "black"))
        C = [(-30, 30), (30, 30), (30, -30), (-30, -30)]; f = lambda y: 1 - .72 * (y - 7) / 125
        for (x, z), (x2, z2) in zip(C, C[1:] + C[:1]):
            m.sweep([(x, 7, z), (x * f(132), 132, z * f(132))], 1.9, "amber", 4); m.cbox((x - 5, 5, z - 5), (x + 5, 10, z + 5), "char_p", 1)
            for a, b in ((7, 38), (38, 68), (68, 96), (96, 118)): m.sweep([(x * f(a), a, z * f(a)), (x2 * f(b), b, z2 * f(b))], .9, "steel", 4); m.sweep([(x2 * f(a), a, z2 * f(a)), (x * f(b), b, z * f(b))], .9, "steel", 4); m.sweep([(x * f(b), b, z * f(b)), (x2 * f(b), b, z2 * f(b))], 1.2, "amber", 4)
        m.cbox((-12, 130, -12), (12, 136, 12), "char_p", 1.6); m.cyl(0, 139, 0, 5, 8, "steel", "x", 10); m.led(0, 143, 0, "red", 2.4, 2, 2.4); [m.cyl(q * 2.2, 96, 0, .5, 76, "steel", "y", 4) for q in (-1, 1)]
        with m.group("train", (0, 60, 0), "y", 7):
            m.cyl(0, 36, 0, 2, 54, "steel", "y", 8); [m.cyl(0, y, 0, 3, 3, "iron", "y", 8) for y in (18, 34, 50)]
        with m.group("moufle", (0, 64, 0), "y", 0, bob=3): m.cbox((-9, 56, -7), (9, 74, 7), "orange", 2); m.cyl(0, 78, 0, 5, 9, "steel", "z", 10); m.led(0, 66, 7.2, "amber", 9, 1.6)
        m.cbox((-31, 7, 4), (-14, 31, 24), "white_p", 1.6); m.box((-29, 18, 24), (-16, 28, 24.2), "glass_c", alpha=.5, faces=("south",)); m.box((-28, 9, 24), (-17, 16, 24.2), "dark", faces=("south",), front={"south": "s_g8"}, glow=True)
        [m.cyl(20 + k_ * 4, 9, -4, 1.7, 40, ("steel", "iron", "steel")[k_], "z", 6) for k_ in range(3)]; m.cbox((14, 7, 12), (32, 20, 28), "char_p", 1.4); m.cyl(23, 25, 20, 6, 11, "orange", "y", 8, cap="flange"); m.hose([(17, 14, 14), (10, 10, 12), (6, 12, 7)], 2)
    m.box((-14, 1.2, 6.1), (14, 4.4, 6.3), "dark", faces=("south",), front={"south": "g_for"}); return m

def formes(m, w, h_, d):
    """Volume solide de chaque case : la boîte de ce que le modèle y met, au seizième ; les parties qui bougent ne comptent pas."""
    import collections; A = m.a; B = {}
    fixe = [i for i in range(len(A)) if A[i][36] > .3 and not (lambda g: g["speed"] or g["bob"])(m.groups[int(m.g[i])])]
    for i in fixe:
        q = A[i][:12].reshape(4, 3); lo, hi = q.min(0), q.max(0)
        # grande face oblique : découpée en petits carreaux
        n = max(1, int(np.ceil((hi - lo).max() / 6))); a, b, c, e = q; P = [(a * (1 - u) + b * u) * (1 - v) + (e * (1 - u) + c * u) * v for u in np.linspace(0, 1, n + 1) for v in np.linspace(0, 1, n + 1)]; G_ = np.array(P).reshape(n + 1, n + 1, 3)
        for s_ in range(n):
            for t in range(n):
                o = G_[s_:s_ + 2, t:t + 2].reshape(-1, 3); l0, h0 = o.min(0), o.max(0)
                for x in range(int(np.floor((l0[0] + 8) / 16)), int(np.floor((h0[0] + 7.99) / 16)) + 1):
                    for y in range(int(np.floor(l0[1] / 16)), int(np.floor((h0[1] - .01) / 16)) + 1):
                        for z in range(int(np.floor((l0[2] + 8) / 16)), int(np.floor((h0[2] + 7.99) / 16)) + 1):
                            O = np.array((x * 16 - 8, y * 16, z * 16 - 8)); p0, p1 = np.clip(l0 - O, 0, 16), np.clip(h0 - O, 0, 16); k_ = (x, y, z)
                            if k_ in B: B[k_] = (np.minimum(B[k_][0], p0), np.maximum(B[k_][1], p1))
                            else: B[k_] = (p0, p1)
    out = {}
    for x in range(-((w - 1) // 2), w // 2 + 1):
        for y in range(h_):
            for z in range(d):
                if (x, y, -z) in B: p0, p1 = B[x, y, -z]; q = [int(v) for v in np.floor(p0)] + [int(v) for v in np.ceil(p1)]; q = [min(q[i], 14) if i < 3 else max(q[i], q[i - 3] + 2) for i in range(6)]; out[f"{x},{y},{-z}"] = [min(16, v) for v in q]
    return out
def grands():
    """Tout exporter : maillages, atlas, icônes, états, recettes, textes et data/rebirth/grands.json."""
    AT.reset(3072, 4096); L = []; RES = os.path.join(ROOT, "..", ".."); js = lambda p, o: (os.makedirs(os.path.dirname(p), exist_ok=True), open(p, "w").write(json.dumps(o, ensure_ascii=False, separators=(",", ":"))))
    for n, (w, h_, d, nom, ing, son) in GRANDS.items():
        m = ALL[n]().bake(14); lo, hi = m.bounds(); q = m.rbm(); flat(m, n, (20, 208), 64); m.render(28, 14, 520).save(f"/tmp/kit/g_{n}.png")
        if lo[0] < -8 * w - 1.5 or hi[0] > 8 * w + 1.5 or lo[2] < 8 - 16 * d - 1.5 or hi[2] > 9.5 or hi[1] > 16 * h_ + 1: print("  déborde :", n, lo.round(1), hi.round(1), (w, h_, d))
        L.append(dict(id=n, nom=nom, w=w, h=h_, d=d, son=son or "", formes=formes(m, w, h_, d))); print(n, q, "faces")
        js(os.path.join(ROOT, "blockstates", n + ".json"), {"variants": {"": {"model": "rebirth:block/giant_empty"}}}); js(os.path.join(ROOT, "models", "item", n + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "rebirth:item/" + n}})
        js(os.path.join(RES, "data", "rebirth", "loot_table", "blocks", n + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "rebirth:" + n}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        js(os.path.join(RES, "data", "rebirth", "recipe", n + ".json"), {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PFP", "FXF", "PFP"], "key": {"P": {"item": "rebirth:paroi_bord"}, "F": {"item": "minecraft:iron_ingot"}, "X": {"item": ing}}, "result": {"id": "rebirth:" + n, "count": 1}})
    AT.im.save(os.path.join(ROOT, "textures", "giant", "kit_grand.png"), optimize=True); print("atlas", AT.cur); js(os.path.join(RES, "data", "rebirth", "grands.json"), L)
    for l in ("fr_fr", "en_us"):
        p = os.path.join(ROOT, "lang", l + ".json"); s = open(p).read(); j = json.loads(s)
        for b in L: j["block.rebirth." + b["id"]] = b["nom"] if l == "fr_fr" else b["id"].replace("grand_", "Large ").replace("_", " ")
        open(p, "w").write(json.dumps(j, ensure_ascii=False, indent=2) + ("\n" if s.endswith("\n") else ""))
    p = os.path.join(RES, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json"); o = json.load(open(p)); o["values"] = [x for x in o["values"] if not str(x).startswith("rebirth:grand_")] + ["rebirth:" + b["id"] for b in L]; open(p, "w").write(json.dumps(o, ensure_ascii=False, indent=1))
