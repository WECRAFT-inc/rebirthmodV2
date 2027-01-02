"""Machines centrales, dessinées d'après des références réelles (stellarator W7-X, détecteur CMS, baies ECLSS de l'ISS, électrolyseurs PEM)
et de machines de science-fiction. python3 tools/kit/giants.py [nom…] : construit, exporte et range un aperçu dans /tmp/kit."""
import sys
from kit import *
os.makedirs("/tmp/kit", exist_ok=True)
for a in (("n_fusion", "RÉACTEUR À FUSION", "char", "#ffd27a", 24), ("n_grav", "GRAVITÉ CENTRALE", "char", "#c9a6ff", 22), ("n_jump", "MOTEUR DE SAUT", "char", "#9fdcff", 26), ("n_dark", "MATIÈRE NOIRE", "char", "#d2a8ff", 22),
          ("n_batt", "RÉSERVE ÉLECTRIQUE", "char", "#9dffc0", 20), ("n_cell", "PILE DE SECOURS", "white", "#22282f", 20), ("n_hvac", "CLIMATISATION", "white", "#22282f", 20), ("n_atmo", "RECYCLAGE DE L'AIR", "white", "#17607a", 20),
          ("n_elec", "ÉLECTROLYSE  H₂ · O₂".replace("₂", "2"), "white", "#1d4c9c", 18), ("n_water", "EAU POTABLE", "blue", "#ffffff", 22), ("n_crack", "CRAQUEUR NH3", "char", "#ffd27a", 20), ("n_bio", "CUVE À BIOMASSE", "char", "#c8ff8a", 20), ("n_waste", "COMPACTEUR", "amber", "#1b1f25", 24),
          ("t_danger", "DANGER", "red", "#ffffff", 14), ("t_hv", "HAUTE TENSION", "amber", "#1b1f25", 12), ("t_h2", "H2", "orange", "#ffffff", 20), ("t_o2", "O2", "cyan", "#ffffff", 20), ("t_n2", "N2", "green", "#ffffff", 20), ("t_01", "01", "char", "#ffffff", 20), ("t_02", "02", "char", "#ffffff", 20), ("t_03", "03", "char", "#ffffff", 20),
          ("t_plasma", "PLASMA", "char", "#ffb08a", 14), ("t_cryo", "CRYO -269°", "white", "#22282f", 13)): label(*a)
screen("s_fus", "PLASMA", "orange", 112, 72, "hex", "101 %", ("150 M°C", "2.4 GW", "CONFINÉ")); screen("s_fus2", "COURANT", "amber", 80, 56, "graph", "14 MA"); screen("s_fus3", "BOBINES", "cyan", 80, 56, "bars")
screen("s_grav", "CHAMP", "violet", 96, 64, "hex", "1.00 g", ("STABLE", "12 PONTS")); screen("s_jump", "SAUT", "blue", 120, 72, "map"); screen("s_jump2", "CHARGE", "violet", 96, 64, "hex", "150 MJ", ("PRÊT", "2000 AL")); screen("s_dark", "TRAPPE", "violet", 96, 64, "hex", "0.42 g", ("VIDE OK", "4.2 K"))
screen("s_batt", "CHARGE DU RÉSEAU", "green", 150, 44, "bars"); screen("s_cell", "SECOURS", "amber", 80, 56, "hex", "PRÊT", ("48 V",)); screen("s_hvac", "PONTS", "cyan", 80, 56, "bars"); screen("s_atmo", "O2 / CO2", "cyan", 96, 64, "graph", "20.9 %"); screen("s_elec", "CELLULES", "blue", 80, 56, "bars")
screen("s_water", "NIVEAU", "blue", 80, 56, "hex", "82 %", ("16 °C",)); screen("s_crack", "FOUR", "orange", 80, 56, "graph", "620 °C"); screen("s_bio", "CULTURE", "lime", 80, 56, "hex", "37 °C", ("PH 7.1",)); screen("s_waste", "PRESSE", "amber", 80, 56, "text", "24 T")

screen("s_colonie", "COLONIE", "amber", 112, 72, "hex", "DÔME", ("EN MARCHE", "AIR BON"))
screen("s_asc", "ÉTAGES", "cyan", 80, 80, "bars")

def feet(m, xs, zs, y=0, r=3, mat="iron"):
    for x in xs:
        for z in zs: m.cyl(x, y + .6, z, r, 1.2, "rubber", n=8); m.cyl(x, y + 2, z, r * .6, 1.8, mat, n=8)
def console(m, x, z, scr, w=14, accent="cyan", ry=0, y=0, tall=17):
    """Pupitre : pied chanfreiné, plan incliné à touches, écran large sur col."""
    with m.at(x, y, z, ry=ry):
        m.cbox((-w * .36, 0, -3), (w * .36, 1.4, 3.4), "dark", 1, .5); m.cbox((-w * .26, 1.2, -2), (w * .26, tall * .62, 2), "char_p", .8)
        m.cbox((-w * .3, 3, 1.9), (w * .3, 4, 2.3), "amber", .2); m.led(0, 5.4, 2.15, accent, w * .3, .5)
        with m.at(0, tall * .62 + .6, 1.4, rx=24): m.cbox((-w / 2, -.8, -2.6), (w / 2, .6, 3.4), "white", .8, .4); m.box((-w * .42, .62, -1.6), (w * .42, .7, 2.6), "dark", faces=("up",), front={"up": "keyboard"})
        with m.at(0, tall * .62 + 1, -1.4, rx=-10):
            m.box((-1.4, 0, -.8), (1.4, 3, .6), "iron"); m.cbox((-w / 2 - .4, 2, -1), (w / 2 + .4, 2 + w * .66, .6), "dark", .7, axis="z"); m.box((-w / 2 + .4, 2.8, .6), (w / 2 - .4, 1.2 + w * .66, .7), "dark", faces=("south",), front={"south": scr}, glow=True)
            m.box((-w / 2, 2 + w * .66, -.8), (w / 2, 2.6 + w * .66, .8), "amber"); m.led(w * .42, 2.2 + w * .66 + 1, 0, "green", .6, .8, .6)
def rail(m, pts, y, hh=11):
    """Garde-corps."""
    for (x0, z0), (x1, z1) in zip(pts, pts[1:]):
        L = math.hypot(x1 - x0, z1 - z0); n = max(1, round(L / 12))
        for i in range(n + 1): t = i / n; m.c(x0 + (x1 - x0) * t, y + hh / 2, z0 + (z1 - z0) * t, .8, hh, .8, "amber", skip=("down",))
        for yy in (hh, hh * .52): m.sweep([(x0, y + yy, z0), (x1, y + yy, z1)], .45, "amber", 6)
def plate(m, x, y, z, name, w, hh=None, ry=0, lamp=True):
    """Enseigne : caisson sombre, texte, réglette lumineuse au-dessus."""
    c = AT.cells[name]; hh = hh or w * c[3] / c[2]
    with m.at(x, y, z, ry=ry):
        m.cbox((-w / 2 - .8, -hh / 2 - .5, -.9), (w / 2 + .8, hh / 2 + .5, .4), "dark", .4, axis="z"); m.face(((-w / 2, -hh / 2, .45), (w / 2, -hh / 2, .45), (w / 2, hh / 2, .45), (-w / 2, hh / 2, .45)), name, stretch=True)
        if lamp: m.box((-w / 2, hh / 2 + .5, -.4), (w / 2, hh / 2 + 1.1, 1.3), "steel"); m.box((-w / 2 + .4, hh / 2 + .3, .2), (w / 2 - .4, hh / 2 + .5, 1.1), "lamp", glow=True)

# ================================================================ 1. réacteur à fusion (7 × 5 × 7)
def fusion_reactor():
    m = Model("fusion_reactor"); Z = -48
    # dalle octogonale à deux niveaux, caillebotis, marquage
    with m.at(0, 0, Z):
        m.lathe([(54, 0), (55.5, 1.5), (55.5, 4), (54, 5.2)], ["dark", "char", "char"], 8, (None, "tread")); m.lathe([(55.6, 1.9), (55.6, 3.3)], "hazard", 8)
        m.lathe([(41, 5.2), (41, 7.4), (39.6, 8.4)], ["iron", "steel"], 24, (None, "char"))
        def foot(i): m.cbox((-3, 5, 36), (3, 12, 44), "char_p", 1, 1); m.box((-2, 9.4, 44), (2, 10, 44.15), "led_orange", glow=True, faces=("south",)); m.cbox((-2.2, 10, 30), (2.2, 22, 38), "iron", .8)
        m.radial(12, foot)
        # chambre torique : tôle d'acier, hublots, plasma visible entre les bobines
        with m.group("plasma", (0, 38, 0), "y", 1.4): m.torus(0, 38, 0, 27, 10.6, "plasma_orange", n=24, m=12, glow=1)
        for i in range(16): m.torus(0, 38, 0, 27, 11.6, "steel_p", n=48, m=12, a0=i * 22.5 + 5.5, a1=i * 22.5 + 17 if i % 2 else i * 22.5 + 8.5) ; m.torus(0, 38, 0, 27, 11.6, "steel", n=48, m=12, a0=i * 22.5 + 14, a1=i * 22.5 + 17)
        # seize bobines en D, joues de serrage, câblage de cuivre
        def coil(i):
            P = [(0, 38 + 17.5 * math.sin(t) * (1.0), 26.6 + (15.4 if math.cos(t) > 0 else 12.6) * math.cos(t)) for t in [2 * math.pi * j / 14 for j in range(15)]]
            acc = "amber" if i % 4 == 0 else "char"
            for q in (-1, 1): m.sweep([(q * 1.9, y, z) for _, y, z in P], .95, "iron", 4, caps=False)
            m.sweep(P, 2.2, acc, 4, caps=False); m.sweep([(0, 38 + (y - 38) * 1.11, 26.6 + (z - 26.6) * 1.13) for _, y, z in P[1:7]], .8, "copper", 6)
            m.cbox((-2.6, 53.6, 21), (2.6, 58.2, 32), "char_p", .8, 1, axis="y"); m.box((-1.2, 58.2, 23), (1.2, 58.5, 30), "led_orange" if i % 2 else "led_amber", glow=True, faces=("up",))
            m.cbox((-2.3, 20, 24.5), (2.3, 24, 30), "iron", .6); m.box((-.9, 31, 42.1), (.9, 45, 42.5), "copper")
        m.radial(16, coil)
        # solénoïde central : pile de galettes, tête à bride, colonne de plasma
        m.lathe([(12.4, 8), (12.4, 11), (10.4, 13), (10.4, 60), (12.6, 62), (12.6, 65), (9, 67.5)], ["iron", "steel", "coil", "steel", "char", "steel"], 16, (None, "flange"))
        for y in (20, 32, 44, 56): m.lathe([(11.2, y - 1), (11.6, y), (11.2, y + 1)], "amber", 16)
        m.lathe([(6, 67), (6, 70.5), (4.6, 72)], ["amber", "steel"], 12, (None, "char")); m.lathe([(3.2, 72), (3.2, 76), (2, 77)], ["ribs", "steel"], 10, (None, "led_orange"), 0)
        with m.group("crown", (0, 64, 0), "y", -2.2):
            m.radial(6, lambda i: (m.cbox((-1.6, 65.4, 13), (1.6, 68.4, 19), "char", .6, .6), m.box((-1, 66.2, 19), (1, 67.6, 19.2), "led_amber", glow=True, faces=("south",)))); m.torus(0, 66.6, 0, 14, 1, "steel", n=18, m=6)
        # collecteur d'hélium : tore bas et haut, piquages
        m.torus(0, 14.5, 0, 34, 1.7, "white", n=24, m=8); m.radial(8, lambda i: m.pipe([(0, 14.5, 34), (0, 14.5, 45), (0, 6, 48)], 1.3, "white", 3, 8), .5)
    # injecteurs de neutres : deux canons obliques à l'arrière
    for q in (-1, 1):
        with m.at(q * 33, 38, Z - 33, ry=180 - q * -45):
            m.cyl(0, 0, -6, 6.4, 14, "steel", "z", 12, cap="flange"); m.cyl(0, 0, 4, 8, 9, "amber", "z", 12); m.tube(0, 0, 9.4, 8.8, 5, 2, "iron", "z", 12); m.cyl(0, 0, 9, 5.4, 1, "port", "z", 12, cap="fan"); m.bolts(0, 0, 10.4, 6.9, 10, "z", .9)
            m.cbox((-5, -24, -3), (5, -6, 5), "char_p", 1.2); m.cbox((-6.4, -33, -4.6), (6.4, -30.6, 6.6), "iron", 1.4); m.box((-3.8, -31, -2), (3.8, -23, 4), "iron")
            m.hose([(4, -10, 5), (9, -14, 9), (8, -24, 9), (4, -29, 6)], 1.4, "hose_y"); m.box((-3, 7.7, 1), (3, 8.9, 7), "ribs")
    # cuves d'hélium liquide à l'avant gauche et à droite, manteau blanc
    for q in (-1, 1):
        x = q * 43
        with m.at(x, 0, -10):
            m.lathe([(8.6, 5), (9.4, 6), (9.4, 8)], "iron", 14); m.lathe([(8.2, 8), (8.2, 32)], "white_p", 14); m.dome(0, 32, 0, 8.2, "white", n=14, steps=4, squash=.75, cap="flange"); m.lathe([(8.6, 13), (8.6, 15)], "amber", 14); m.lathe([(8.6, 27), (8.6, 29)], "amber", 14)
            m.cyl(0, 40, 0, 1.6, 4, "steel", n=8); m.c(0, 42.6, 0, 5, .8, .8, "red"); m.face(((-5, 18, 8.35), (5, 18, 8.35), (5, 21.6, 8.35), (-5, 21.6, 8.35)), "t_cryo", stretch=True)
            m.hose([(0, 41, -1), (-q * 4, 47, -6), (-q * 12, 46, -14), (-q * 18, 40, -20)], 1.5, "hose_s")
    # façade : enseigne sur portique, pupitre double, coffrets
    for q in (-1, 1): m.cbox((q * 24 - 2, 4, 1), (q * 24 + 2, 34, 5), "char_p", .8); m.cbox((q * 24 - 3, 4, 0), (q * 24 + 3, 7, 6), "iron", .8, .6)
    plate(m, 0, 31, 4.4, "n_fusion", 44); m.box((-22, 26.8, 2), (22, 27.8, 4), "iron")
    console(m, -9, 3.4, "s_fus", 15, "orange", 8, 5.2, 17); console(m, 9, 3.4, "s_fus2", 12, "amber", -8, 5.2, 15)
    m.cable([(-14, 6, 4), (-22, 5.6, 6), (-30, 8, 2), (-34, 13, -6)], .5, "red"); m.cable([(14, 6, 4), (21, 5.6, 6), (30, 7.6, 1), (35, 13, -6)], .5, "cyan"); m.cable([(14, 6.4, 3), (22, 6, 4), (31, 9, -1), (34, 16, -8)], .5, "amber")
    return m

ALL = {}
def reg(f): ALL[f.__name__] = f; return f
reg(fusion_reactor)
for f_ in ("giants2.py", "giants3.py", "giants4.py", "giants5.py"): exec(compile(open(os.path.join(HERE, f_)).read(), f_, "exec"))

if __name__ == "__main__":
    if "grands" in sys.argv: grands(); sys.exit()
    names = [n for n in sys.argv[1:] if n in ALL] or [n for n in ALL if n not in GRANDS]; AT.reset(3072, 5120)
    for n in names:
        m = ALL[n]().bake(14); lo, hi = m.bounds(); q = m.rbm()
        if n not in PIECES and n not in ICONE: flat(m, n, (24, 214), 64)
        tile([m.render(24, 16, 800), m.render(-35, 32, 800), m.render(0, 4, 800), m.render(180, 20, 800)], f"/tmp/kit/{n}.png"); print(n, q, "faces", lo.round(1), hi.round(1))
    save_atlas(); print("atlas", AT.cur)
    for n in names:
        if n in ICONE: AT.reset(3072, 5120); m = ICONE[n]().bake(14); flat(m, n, (24, 214), 64)
