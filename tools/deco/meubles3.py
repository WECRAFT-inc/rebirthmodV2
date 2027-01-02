# -*- coding: utf-8 -*-
# Troisième série : charpente et pièces d'usine, dessinées pour le bord. Mêmes conventions que meubles.py.
def treillis(m):                                                # poutre en treillis, le long de y
    for x in (-5, 5):
        for z in (-5, 5): m.box((x - 1, -0, z - 1), (x + 1, 16, z + 1), "amber")
    for r in range(4):
        with m.at(ry=90 * r): m.sweep([(-5, .6, 5), (5, 8, 5)], .55, "amber", 4); m.sweep([(5, 8, 5), (-5, 15.4, 5)], .55, "amber", 4); m.box((-5, 7.4, 4.4), (5, 8.6, 5.4), "amber")
M("poutre_treillis", "Poutre en treillis", "axe", "structure", treillis, f=[[-6, 0, -6, 6, 16, 6]], s="grille")
def poutre_h(m): m.box((-6, 0, -6), (6, 16, -4.4), "steel_p"); m.box((-6, 0, 4.4), (6, 16, 6), "steel_p"); m.box((-1, 0, -4.4), (1, 16, 4.4), "iron"); [m.cyl(q * 4, y, s * 6.1, .7, .5, "steel", "z", 6) for q in (-1, 1) for y in (4, 12) for s in (-1, 1)]
M("poutre_h", "Poutrelle en H", "axe", "structure", poutre_h, f=[[-6, 0, -6, 6, 16, 6]])
def poutre_ronde(m): m.cyl(0, 8, 0, 4, 16, "white_p", "y", 12); m.cyl(0, 1, 0, 5, 2, "amber", "y", 12); m.cyl(0, 15, 0, 5, 2, "amber", "y", 12); m.bolts(0, 2.1, 0, 4.5, 8)
M("colonne_ronde", "Colonne ronde à brides", "axe", "structure", poutre_ronde, f=[[-5, 0, -5, 5, 16, 5]])
def croix(m):
    for q in (-1, 1):
        with m.at(0, 8, -7.2, rz=q * 45): m.box((-1.1, -10.4, -.5 + q * .2), (1.1, 10.4, .5 + q * .2), "steel_p")
    m.cyl(0, 8, -6.6, 2.4, 1, "char_p", "z", 8); [m.cbox((x - 1.8, y - 1.8, -8), (x + 1.8, y + 1.8, -6.4), "char", .4, axis="z") for x in (-6, 6) for y in (2, 14)]
M("contreventement", "Croix de contreventement", "mural", "structure", croix, passe=1, s="grille")
def chaine(m):
    for i in range(4):
        with m.at(0, 2 + i * 4, 0, ry=90 * (i % 2)): m.torus(0, 0, 0, 2, .8, "steel_p", "z", 8, 4)
M("chaine_lourde", "Chaîne lourde", "axe", "structure", chaine, f=[[-2.4, 0, -2.4, 2.4, 16, 2.4]], s="grille")
def cable_acier(m): m.cyl(0, 8, 0, .9, 16, "steel_p", "y", 6); m.cyl(0, 8, 0, 1.3, 1, "char", "y", 6)
M("cable_acier", "Câble d'acier", "axe", "structure", cable_acier, f=[[-1.4, 0, -1.4, 1.4, 16, 1.4]], s="grille", passe=1)
def roue_dentee(m, r, n, y=8):
    m.tube(0, y, -5, r, r * .62, 3, "steel_p", "z", 16, inner="iron"); m.cyl(0, y, -5, r * .24, 4.4, "amber", "z", 10); m.cyl(0, y, -3, r * .12, 1.6, "char", "z", 8)
    for i in range(n):
        with m.at(0, y, -5, rz=i * 360 / n): m.cbox((-.9, r - .6, -1.5), (.9, r + 1.6, 1.5), "steel", .3)
    for i in range(5):
        with m.at(0, y, -5, rz=i * 72): m.box((-.8, r * .2, -.9), (.8, r * .66, .9), "iron")
M("engrenage_mural", "Engrenage mural", "mural", "technique", lambda m: (m.cyl(0, 8, -7.2, 2.4, 1.6, "char_p", "z", 10), roue_dentee(m, 5.6, 12)), f=[[-7, 1, -8, 7, 15, -3]])
def manometre(m): m.cyl(0, 9, -7.2, 1.2, 1.6, "copper", "z", 8); m.cyl(0, 9, -5.9, 5, 1.8, "white_p", "z", 14); m.torus(0, 9, -5, 5, .6, "amber", "z", 16, 4); m.cyl(0, 9, -4.9, 4.4, .3, "steel", "z", 14, cap="dial"); m.pipe([(0, 4.6, -6), (0, 2, -6), (0, 2, -8)], .9, "copper")
M("manometre", "Manomètre", "mural", "technique", manometre, passe=1)
def volant(m):
    m.cbox((-3, 5, -8), (3, 11, -6.4), "char_p", .6, axis="z"); m.cyl(0, 8, -4.8, 1, 3.6, "steel", "z", 8); m.torus(0, 8, -3.2, 5, .8, "red", "z", 16, 5)
    for i in range(4):
        with m.at(0, 8, -3.2, rz=i * 90 + 45): m.box((-.5, 0, -.5), (.5, 5, .5), "red")
M("volant_vanne", "Volant de vanne", "mural", "technique", volant, passe=1)
def radiateur(m, g, d):
    a, b = -8 if g else -7, 8 if d else 7; n = int((b - a) // 2.4); [m.cbox((a + .6 + i * (b - a - 1.2) / n, 1.6, -7), (a + .6 + i * (b - a - 1.2) / n + 1.7, 13, -4), "white_p", .5) for i in range(n)]; m.cyl((a + b) / 2, 2.6, -5.5, .8, b - a, "copper", "x", 6); m.cyl((a + b) / 2, 12, -5.5, .8, b - a, "copper", "x", 6); [m.box((q * 5 - .6, 0, -7), (q * 5 + .6, 1.6, -4), "char") for q in (-1, 1)]
M("radiateur_bord", "Radiateur", "rang", "quartiers", radiateur, f=[[-8, 0, -8, 8, 13.4, -3.6]])
def cheminee(m, h, b): m.cyl(0, 8, 0, 4.6, 16, "steel_p", "y", 12); (None if b else m.lathe([(6, 0), (6, 2), (4.6, 3.6)], ["char_p", "iron"], 12, (None, "char"))); (None if h else (m.lathe([(4.6, 12), (6, 13), (6, 16)], ["amber", "char_p"], 12, (None, "dark")))); m.cyl(0, 8, 0, 5, .8, "iron", "y", 12)
M("cheminee_usine", "Cheminée d'usine", "colonne", "structure", cheminee, f=[[-5, 0, -5, 5, 16, 5]])
def chaudiere(m, h, b):
    m.cyl(0, 8, 0, 7.4, 16, "copper", "y", 16); [m.cyl(0, y, 0, 7.8, 1, "iron", "y", 16) for y in ((1, 15) if not (h and b) else (1, 15))]; [m.cyl(math.sin(a) * 7.7, y, math.cos(a) * 7.7, .5, .5, "steel", "y", 6) for y in (1, 15) for a in [i * .785 for i in range(8)]]
    if not b: m.cyl(0, 7, 7, 3, 1.4, "char_p", "z", 10); m.cyl(0, 7, 7.8, 2, .4, "led_orange", "z", 10, glow=1)
M("chaudiere_bord", "Chaudière", "colonne", "technique", chaudiere, l=4, f=[[-8, 0, -8, 8, 16, 8]])
def bobine(m): m.cyl(0, 8, 0, 7.4, 1.6, "amber", "x", 16) if False else None; [m.cyl(q * 6, 7.6, 0, 7.4, 1.4, "amber", "x", 16) for q in (-1, 1)]; m.cyl(0, 7.6, 0, 5.2, 10.6, "rubber", "x", 14, cap=None); [m.torus(x, 7.6, 0, 5.1, .5, "red" if i % 3 else "char", "x", 14, 4) for i, x in enumerate((-4, -2.4, -.8, .8, 2.4, 4))]; m.cyl(0, 7.6, 0, 1.4, 15, "steel", "x", 8)
M("touret_cable", "Touret de câble", "meuble", "soute", bobine, f=[[-7, 0, -7.4, 7, 15, 7.4]])
def ventilo(m, on=True):
    m.cbox((-7.4, .6, -8), (7.4, 15.4, -5.6), "char_p", .8, axis="z"); m.tube(0, 8, -5, 6.6, 5.6, 1.6, "steel_p", "z", 16); m.cyl(0, 8, -5.4, 1.5, 1.4, "amber", "z", 8)
    for i in range(5):
        with m.at(0, 8, -5.4, rz=i * 72, ry=0): m.box((-1.3, 1.4, -.3), (1.3, 5.2, .3), "steel")
    [m.box((-6.4, y, -4.3), (6.4, y + .4, -4), "char") for y in (4, 8, 12)]
M("ventilateur_mural", "Ventilateur mural", "mural", "technique", ventilo)
def isolateur(m): m.cyl(0, 1, 0, 3.4, 2, "char_p", "y", 10); [m.lathe([(1.6, 2 + i * 3), (3.4, 2.8 + i * 3), (1.6, 4.6 + i * 3)], "petrole", 10) for i in range(4)]; m.cyl(0, 14.6, 0, 1.2, 2, "copper", "y", 8); m.dome(0, 15.4, 0, 1.6, "copper", n=8, steps=2)
M("isolateur", "Isolateur haute tension", "libre", "technique", isolateur, f=[[-3.4, 0, -3.4, 3.4, 16, 3.4]])
def coffret(m): m.cbox((-5, 2, -8), (5, 14, -4), "steel_p", .6, axis="z"); m.cbox((-4.2, 2.8, -4.2), (4.2, 13.2, -3.6), "white_p", .4, axis="z"); dec(m, 0, 10.6, -3.5, 6, 2.4, "t_dgr"); [m.cyl(x, 1, -6, .8, 2.4, "char", "y", 6) for x in (-3, 0, 3)]; m.box((2.8, 6, -3.6), (3.6, 8.6, -3), "char"); m.led(-2.6, 7, -3.5, "green", 1.2, .8, .2)
M("coffret_jonction", "Coffret de jonction", "mural", "technique", coffret, passe=1)
def feu(m, on=True): m.cbox((-3, 2, -8), (3, 14, -5), "char", .7, axis="z"); [(m.cyl(0, y, -4.8, 1.9, .6, c if on else "dark", "z", 10, glow=1 if on else 0), m.box((-2.2, y + 1.6, -5), (2.2, y + 2.2, -3), "char")) for y, c in ((11, "led_red"), (5, "led_green"))]
M("feu_signal", "Feu de signalisation", "mural", "signaux", feu, l=7, inter=1, passe=1)
def hublot(m): m.cyl(0, 8, -7.4, 7.4, 1.2, "steel_p", "z", 16); m.torus(0, 8, -6.8, 6, 1, "amber", "z", 16, 5); m.cyl(0, 8, -7, 5.2, .6, "glass_c", "z", 14, alpha=.5); m.bolts(0, 8, -6.6, 6.9, 10, "z")
M("hublot_mural", "Hublot riveté", "mural", "portes", hublot, passe=1)
def trappe_v(m): m.cbox((-7, 1, -8), (7, 15, -6.8), "iron", 1, axis="z"); m.cbox((-5.8, 2.2, -6.9), (5.8, 13.8, -5.8), "steel_p", 1, axis="z"); m.bolts(0, 8, -5.7, 5.6, 8, "z"); m.cyl(0, 8, -5, 2.2, 1, "amber", "z", 8); m.box((-.5, 5.4, -4.8), (.5, 10.6, -4), "char")
M("trappe_visite", "Trappe de visite", "mural", "technique", trappe_v, passe=1)
def _crochet(m): m.cyl(0, 14.6, 0, 2, 2.8, "char_p", "y", 8); m.cyl(0, 11.6, 0, .7, 4, "steel", "y", 6); m.cbox((-2.4, 7.6, -1.6), (2.4, 10.4, 1.6), "amber", .6); m.sweep([(0, 7.6, 0), (0, 5.6, 0), (1.8, 4.2, 0), (2.4, 2.6, 0), (1, 1.2, 0), (-1, 1.4, 0), (-2, 3, 0)], .8, "steel_p", 6)
M("crochet_levage", "Crochet de levage", "libre", "structure", lambda m: crochet_bas(m), passe=1)
def crochet_bas(m):                                             # « libre » : la base est en y = 0, la pièce pend quand on la pose au plafond
    m.cyl(0, 1.4, 0, 2, 2.8, "char_p", "y", 8); m.cyl(0, 4.4, 0, .7, 4, "steel", "y", 6); m.cbox((-2.4, 5.6, -1.6), (2.4, 8.4, 1.6), "amber", .6); m.sweep([(0, 8.4, 0), (0, 10.4, 0), (1.8, 11.8, 0), (2.4, 13.4, 0), (1, 14.8, 0), (-1, 14.6, 0), (-2, 13, 0)], .8, "steel_p", 6)
def butoir(m, g, d): a, b = -8 if g else -7.4, 8 if d else 7.4; m.box((a, 2, -8), (b, 8, -5), "hazard"); m.box((a, 1.4, -8), (b, 2, -4.8), "rubber"); m.box((a, 8, -8), (b, 8.6, -4.8), "rubber"); [m.cyl(x, 5, -4.9, .8, .5, "steel", "z", 6) for x in (-5, 5)]
M("butoir_mural", "Butoir de protection", "rang_mural", "signaux", butoir, f=[[-8, 1.4, -8, 8, 8.6, -4.8]])
