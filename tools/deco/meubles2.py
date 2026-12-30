# -*- coding: utf-8 -*-
# Seconde série de mobilier : colonies, atelier, sport et détente. Mêmes conventions que meubles.py.
PX.M["petrole"] = ("petrole", "worn", ("petrole", 1))
label("t_colonie", "COLONIE", "petrole", "#ffffff", 20)
screen("d_heure", "SERVICE", "cyan", 64, 40, "text"); screen("d_meteo", "VENT", "green", 48, 32, "graph", "12"); screen("d_pas", "4,2 KM", "green", 64, 32, "bars")
W_ = lambda on: "led_white" if on else "white"
# ================================================================ éclairage : blanc, teinté par l'ambiance de bord
def lampadaire_col(m, on=True):
    m.cbox((-3.6, 0, -3.6), (3.6, 2.4, 3.6), "char_p", 1); m.cyl(0, 13, 0, 1.1, 22, "steel_p", "y", 8); m.cyl(0, 6, 0, 1.6, 2, "amber", "y", 8); m.sweep([(0, 23, 0), (0, 28, 0), (0, 29.8, 2), (0, 30, 5)], .9, "steel_p", 6); m.cbox((-3, 28.6, 2.6), (3, 30.8, 8), "white_p", .8); m.box((-2.2, 28.3, 3.4), (2.2, 28.7, 7.2), W_(on), glow=on); m.led(0, 20, 1.2, "amber", 1, 1, .2)
M("lampadaire_colonie", "Lampadaire de colonie", "haut", "lumiere", lampadaire_col, l=15, f=[[-3.6, 0, -3.6, 3.6, 2.4, 3.6], [-1.6, 2.4, -1.6, 1.6, 30, 1.6]])
def borne_lum(m, on=True): m.cbox((-3.4, 0, -3.4), (3.4, 1.6, 3.4), "char_p", .8); m.cbox((-2.4, 1.6, -2.4), (2.4, 9, 2.4), "steel_p", .8); m.cbox((-2.1, 9, -2.1), (2.1, 12.4, 2.1), W_(on), .8, glow=on); [m.box((x - .35, 9, z - .35), (x + .35, 12.4, z + .35), "char") for x in (-2.1, 2.1) for z in (-2.1, 2.1)]; m.cbox((-2.8, 12.4, -2.8), (2.8, 14, 2.8), "char_p", .8, .5); m.box((-2.45, 7, -2.45), (2.45, 7.6, 2.45), "amber")
M("borne_lumineuse", "Borne lumineuse", "meuble", "lumiere", borne_lum, l=11, inter=1, f=[[-3.2, 0, -3.2, 3.2, 14, 3.2]])
def lanterne(m, on=True):
    m.cyl(0, .8, 0, 3.4, 1.6, "char_p", "y", 8); m.cyl(0, 4.4, 0, 2.4, 5.6, W_(on), "y", 8, glow=on); [m.box((x - .4, 1.4, z - .4), (x + .4, 7.6, z + .4), "amber") for x, z in ((2.8, 0), (-2.8, 0), (0, 2.8), (0, -2.8))]; m.cyl(0, 8, 0, 3.4, 1.4, "char_p", "y", 8); m.cyl(0, 9.2, 0, 1.8, 1, "steel", "y", 8); m.sweep([(-2.6, 8.4, 0), (-2.4, 11.6, 0), (0, 12.8, 0), (2.4, 11.6, 0), (2.6, 8.4, 0)], .4, "steel", 4)
M("lanterne_bord", "Lanterne portative", "meuble", "lumiere", lanterne, l=13, inter=1, passe=1)
def projecteur(m, on=True):
    m.cyl(0, 13, 0, .9, 20, "steel", "y", 6); [m.sweep([(0, 9, 0), (math.sin(a) * 6.4, .4, math.cos(a) * 6.4)], .6, "char", 4) for a in (0, 2.094, 4.189)]; m.box((-7, 23, -.7), (7, 24.2, .7), "steel_p")
    for q in (-1, 1):
        with m.at(q * 4, 26.6, .6, rx=12): m.cbox((-3.4, -2.8, -1.8), (3.4, 2.8, 1.4), "amber", .6, axis="z"); m.box((-2.8, -2.2, 1.4), (2.8, 2.2, 1.7), W_(on), glow=on); [m.box((x - .2, -2.4, 1.7), (x + .2, 2.4, 2), "char") for x in (-1.4, 0, 1.4)]
    m.cbox((-2, 9, 1), (2, 13, 2.6), "char_p", .5, axis="z"); m.led(0, 11.6, 2.7, "green", 1.6, .8, .2)
M("projecteur_chantier", "Projecteur de chantier", "haut", "lumiere", projecteur, l=15, f=[[-2, 0, -2, 2, 24, 2], [-7, 23, -2, 7, 30, 3]])
def hublot_lum(m, on=True): m.cyl(0, .7, 0, 6.6, 1.4, "char_p", "y", 12); m.cyl(0, 1.7, 0, 6, .8, "steel", "y", 12); m.cyl(0, 2.3, 0, 5, .8, W_(on), "y", 12, glow=on); m.torus(0, 2.2, 0, 5.4, .5, "steel_p", "y", 16, 4); [m.cyl(math.cos(a) * 6, 1.6, math.sin(a) * 6, .5, .8, "amber", "y", 6) for a in (.785, 2.356, 3.927, 5.498)]
M("plafonnier_bord", "Plafonnier rond", "libre", "lumiere", hublot_lum, l=14, inter=1, passe=1)
def cordon(m, g, d): a, b = -8 if g else -7, 8 if d else 7; m.box((a, 0, -8), (b, 1.6, -6.4), "char"); m.box((a, .5, -6.4), (b, 1.3, -6), "led_white", glow=True); [m.box((min(q * 8, q * 6.8), 0, -8), (max(q * 8, q * 6.8), 2.2, -5.8), "steel") for q, on in ((-1, g), (1, d)) if not on]
M("cordon_lumineux", "Cordon lumineux au sol", "rang", "lumiere", cordon, l=8, passe=1, f=[[-8, 0, -8, 8, 2, -5.8]])
# ================================================================ colonie, dehors
def parabole(m):
    m.cbox((-6, 0, -6), (6, 1.6, 6), "char_p", 1); m.cyl(0, 8, 0, 1.5, 13, "steel_p", "y", 8); m.cbox((-2.4, 13.6, -2.4), (2.4, 18, 2.4), "white_p", .8); m.cbox((-3, 3, 1.4), (3, 9, 3.4), "white_p", .6, axis="z"); m.led(-1.4, 7, 3.5, "green", 1, 1, .2); m.led(1.4, 7, 3.5, "amber", 1, 1, .2)
    with m.at(0, 21, 1, rx=52): m.lathe([(1.4, -1), (4.4, -.2), (7, 1.6), (7.8, 3), (7.3, 3), (4.4, .6), (1, .1)], ["white_p", "white_p", "white_p", "amber", "steel_p", "steel_p"], 12); [m.sweep([(math.cos(a) * 5.6, 1.4, math.sin(a) * 5.6), (0, 7.4, 0)], .3, "steel", 4) for a in (.5, 2.6, 4.7)]; m.cyl(0, 7.4, 0, 1, 1.8, "char", "y", 6); m.cyl(0, 6.4, 0, .5, .6, "led_cyan", "y", 6, glow=1)
M("parabole_bord", "Parabole", "haut", "technique", parabole, f=[[-6, 0, -6, 6, 1.6, 6], [-2.4, 1.6, -2.4, 2.4, 18, 2.4], [-6.5, 18, -6.5, 6.5, 29, 6.5]])
def solaire(m):
    m.cbox((-5, 0, -5), (5, 1.4, 5), "char_p", .8); m.cyl(0, 5, 0, 1.2, 8, "steel_p", "y", 8); m.box((-2, 7.6, -1), (2, 9.6, 1), "iron")
    with m.at(0, 10.6, 0, rx=26):
        m.box((-8, -.5, -7.6), (8, .5, 7.6), "steel_p")
        for i in range(4):
            for j in range(4): m.box((-7.5 + i * 3.8, .5, -7.1 + j * 3.6), (-4.1 + i * 3.8, .7, -3.9 + j * 3.6), "navy", faces=("up", "north", "south", "east", "west")); m.box((-7.3 + i * 3.8, .71, -6.9 + j * 3.6), (-6.7 + i * 3.8, .74, -4.1 + j * 3.6), "blue", faces=("up",))
M("panneau_solaire_bord", "Panneau solaire", "meuble", "technique", solaire, f=[[-5, 0, -5, 5, 1.4, 5], [-1.5, 1.4, -1.5, 1.5, 8, 1.5], [-8, 8, -7, 8, 14, 7]])
def drapeau(m):
    m.cbox((-3.4, 0, -3.4), (3.4, 2, 3.4), "char_p", .8); m.cyl(0, 16, 0, .8, 29, "steel_p", "y", 6); m.ball(0, 31, 0, 1, "amber", 6, 4)
    P = [(.6 + i * 1.75, math.sin(i * .9) * (.2 + i * .16)) for i in range(9)]
    for (x0, z0), (x1, z1), c in zip(P, P[1:], ["petrole"] * 8):
        for y0, y1, k in ((20, 23, "white"), (23, 26.4, c), (26.4, 27.2, "amber"), (27.2, 29.6, c)): q = [(x0, y0, z0), (x1, y0, z1), (x1, y1, z1), (x0, y1, z0)]; m.face(q, k); m.face(q[::-1], k)
M("drapeau_colonie", "Drapeau de colonie", "haut", "signaux", drapeau, passe=1, s="tissu")
def meteo(m):
    [m.sweep([(0, 8, 0), (math.sin(a) * 6.6, .4, math.cos(a) * 6.6)], .6, "steel", 4) for a in (0, 2.094, 4.189)]; m.cyl(0, 16, 0, .9, 22, "steel_p", "y", 6); m.cbox((-3, 10, .6), (3, 17, 3.2), "white_p", .6, axis="z"); scr(m, 0, 14, 3.3, 4.4, 3.4, "d_meteo"); m.box((-7, 23, -.5), (7, 24, .5), "steel")
    for a in (0, 2.094, 4.189): x, z = -5.6 + math.cos(a) * 2.2, math.sin(a) * 2.2; m.sweep([(-5.6, 26.6, 0), (x, 26.6, z)], .25, "steel", 4); m.ball(x, 26.6, z, .9, "amber", 6, 4)
    m.cyl(-5.6, 25.4, 0, .5, 3, "char", "y", 6); m.cyl(5.6, 25, 0, .5, 2, "char", "y", 6); m.box((3.4, 26, -.2), (8, 26.8, .2), "white"); m.box((6.4, 25.2, -.2), (8, 27.6, .2), "amber"); [m.cyl(0, 19 + i * 1.1, 0, 2.6, .5, "white", "y", 8) for i in range(4)]
M("station_meteo", "Station météo", "haut", "technique", meteo, l=4, f=[[-3, 0, -3, 3, 24, 3]])
def generateur(m):
    m.cbox((-7.6, 1.4, -6), (7.6, 12.4, 6), "amber", 1.2, .8); [m.box((x - 1, 0, -5.6), (x + 1, 1.4, 5.6), "rubber") for x in (-5.6, 5.6)]; m.box((-6.4, 3, 6), (.4, 10.6, 6.1), "ribs", faces=("south",)); m.cbox((1.2, 3, 5.8), (6.8, 11, 6.8), "char_p", .5, axis="z"); m.cyl(2.8, 9, 6.9, 1, .5, "led_green", "z", 8, glow=1); m.cyl(5.2, 9, 6.9, 1, .5, "red", "z", 8); [m.box((2 + i * 2.2, 4, 6.8), (3.6 + i * 2.2, 6.4, 7.1), "dark") for i in range(2)]
    m.sweep(m.path([(-7, 12, 0), (-7, 15.4, 0), (7, 15.4, 0), (7, 12, 0)], 1.2), .7, "steel", 6); m.cyl(-4, 13.4, -3.4, 1.1, 2.4, "char", "y", 8); m.cyl(3.4, 12.8, 0, 1.6, .9, "steel", "y", 8)
M("generateur_bord", "Groupe électrogène", "meuble", "technique", generateur, l=3, f=[[-7.6, 0, -6, 7.6, 12.4, 6.8]])
# ================================================================ atelier
def etabli(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 12.6, -8), (b, 15, 7.4), "steel_p"); m.box((a, 15, -8), (b, 16, 7.6), "rubber"); m.box((a, 4, -7), (b, 5, 6), "iron"); m.box((a, 13.2, 7.4), (b, 14.2, 7.6), "amber")
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 7.6, q * 5.8), 0, -7), (max(q * 7.6, q * 5.8), 12.6, 6.4), "char_p")
    if not d: m.cbox((2, 16, 1), (6.4, 17.4, 5), "char", .4); m.box((2.4, 17.4, 3.4), (6, 19.6, 4.6), "red"); m.box((2.4, 17.4, 1.2), (6, 19.6, 2.4), "red"); m.cyl(4.2, 18.4, 6, .5, 3, "steel", "z", 6)
    if not g: m.cbox((-6.6, 5, -5), (-1, 9.4, 4), "red", .5); m.box((-4.8, 9.4, -.6), (-2.8, 10.4, .6), "char")
M("etabli_bord", "Établi", "rang", "technique", etabli, f=[[-8, 12.6, -8, 8, 16, 7.6], [-8, 0, -7, 8, 12.6, 6.4]])
def servante(m):
    [m.cyl(x, 1, z, 1, 1.2, "rubber", "x", 6) for x in (-5.4, 5.4) for z in (-4.4, 4.4)]; m.cbox((-7, 1.8, -6), (7, 14, 5.6), "red", .8, .6)
    for i, hh in enumerate((3.4, 2.4, 2.4, 1.8)): y = 2.6 + sum((3.4, 2.4, 2.4, 1.8)[:i]) + i * .4; m.box((-6.4, y, 5.6), (6.4, y + hh, 6.3), "red"); m.box((-5, y + hh - .9, 6.3), (5, y + hh - .4, 6.8), "steel")
    m.box((-7, 14, -6), (7, 14.6, 5.6), "rubber"); m.cyl(-3, 15.2, 0, .5, 7, "steel", "x", 6); m.cbox((1, 14.6, -3.4), (5.4, 16, 2), "char", .3); m.sweep([(7, 11, -4), (8, 11.4, -4), (8, 11.4, 4), (7, 11, 4)], .5, "steel", 5)
M("servante_outils", "Servante d'atelier", "meuble", "technique", servante, f=[[-7, 0, -6, 7, 14.6, 6.4]])
def panneau_outils(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 1, -8), (b, 15, -7), "iron"); [m.box((a + 1 + i * 2, 2 + j * 2, -7), (a + 1.5 + i * 2, 2.5 + j * 2, -6.95), "dark", faces=("south",)) for i in range(7) for j in range(7)]; [m.box((a, y, -7.2), (b, y + .8, -6.6), "steel") for y in (.8, 14.6)]
    if (g + d) % 2: m.box((-6, 5, -6.8), (-5, 13, -6.2), "steel"); m.torus(-5.5, 13, -6.5, 1.2, .5, "steel", "z", 8, 4); m.cbox((-2, 4, -7), (2, 12, -5.4), "amber", .5, axis="z"); m.box((4.4, 3.4, -6.8), (5.4, 9, -6.2), "red"); m.box((4.6, 9, -6.7), (5.2, 13, -6.3), "steel")
    else: m.box((-6.4, 4, -6.8), (-5.4, 11, -6), "kraft"); m.box((-7.4, 11, -6.9), (-4.4, 13, -5.8), "char"); m.box((-1.4, 4, -6.8), (-.4, 8, -6.1), "red"); m.box((-1.2, 8, -6.7), (-.6, 13, -6.3), "steel"); m.box((1.2, 4, -6.8), (2.2, 8, -6.1), "blue"); m.box((1.4, 8, -6.7), (2, 12, -6.3), "steel"); m.torus(5.4, 8.6, -6.5, 2.2, .6, "amber", "z", 10, 4)
M("panneau_outils", "Panneau à outils", "rang_mural", "technique", panneau_outils)
# ================================================================ détente et sport
def biblio(m):
    m.cbox((-7.8, 0, -8), (7.8, 32, 0), "white_p", .6, .4); rr = random.Random(41)
    for k in range(4):
        y = 1.6 + k * 7.6; m.box((-7, y, -.2), (7, y + 6.8, .1), "dark", faces=("south",)); m.box((-7, y - .4, -.4), (7, y + .2, 1), "steel_p"); x = -6.6
        while x < (5.6 if k != 2 else 0): w = rr.choice((1, 1.3, 1.6)); hh = rr.uniform(4, 6); m.box((x, y + .2, -.2), (x + w, y + .2 + hh, .8), rr.choice(("navy", "tissu_o", "teal", "red", "white", "amber", "tissu_g"))); x += w + .12
    m.ball(3.6, 19.4, .2, 1.9, "blue", 8, 5); m.box((-7.2, 31, 0), (7.2, 31.6, .6), "led_white", glow=True)
M("bibliotheque_bord", "Bibliothèque", "haut", "quartiers", biblio, l=4, f=[[-8, 0, -8, 8, 32, 1]])
def fontaine(m):
    m.cbox((-5, 0, -7), (5, 19, 4), "white_p", 1, .8); m.cyl(0, 25, -1.4, 4.2, 10, "cyan", "y", 10, alpha=.45); m.cyl(0, 24, -1.4, 3.6, 8, "glass_c", "y", 10); m.cyl(0, 19.6, -1.4, 3, 1.2, "steel", "y", 8); m.box((-3.8, 10, 4), (3.8, 15.6, 4.1), "dark", faces=("south",)); [m.cyl(x, 14.6, 4.6, .6, 1.4, c, "z", 6) for x, c in ((-1.8, "blue"), (1.8, "red"))]; m.box((-3.8, 9.4, 3.6), (3.8, 10, 5.8), "steel"); m.lathe([(1, 10), (1.3, 12.4)], "white", 6)
M("fontaine_eau", "Fontaine à eau", "haut", "mess", fontaine, f=[[-5, 0, -7, 5, 30, 5]])
def afficheur(m): m.cbox((-7, 3.6, -8), (7, 12.4, -6.4), "char_p", .8, axis="z"); scr(m, 0, 8, -6.2, 12, 7, "d_heure"); m.box((-6, 12.4, -7.6), (6, 13, -6.8), "amber")
M("afficheur_bord", "Afficheur de service", "mural", "signaux", afficheur, l=5, passe=1)
def affichage(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 1.4, -8), (b, 14.6, -7), "petrole"); [m.box((a, y, -7.4), (b, y + .8, -6.6), "steel") for y in (1, 14.2)]; rr = random.Random(5 + g * 2 + d)
    for i, x in enumerate((-6.4, -1.8, 2.8)): w, hh, y = rr.uniform(3, 4), rr.uniform(4, 6), rr.uniform(3, 7); m.box((x, y, -7), (x + w, y + hh, -6.9), rr.choice(("white", "white", "sand", "cyan")), faces=("south",)); [m.box((x + .5, y + hh - 1.4 - k * 1.1, -6.88), (x + w - .5, y + hh - 1 - k * 1.1, -6.86), "steel", faces=("south",)) for k in range(3)]; m.box((x + w / 2 - .3, y + hh - .7, -6.9), (x + w / 2 + .3, y + hh - .1, -6.4), rr.choice(("red", "amber", "green")))
M("tableau_affichage", "Tableau d'affichage", "rang_mural", "signaux", affichage, passe=1)
def pouf(m): m.lathe([(5, 0), (6.8, 1.6), (7, 4.4), (6.2, 7), (4.4, 8.2), (0.1, 8.6)], "petrole", 10); m.torus(0, 4.2, 0, 7, .3, "amber", "y", 16, 4)
M("pouf_bord", "Pouf", "meuble", "quartiers", pouf, assise=4.4, s="tissu", f=[[-6.4, 0, -6.4, 6.4, 8.4, 6.4]])
def table_jeu(m):
    m.cbox((-7.4, 11, -7.4), (7.4, 13, 7.4), "steel_p", 1); m.cbox((-2, 1.4, -2), (2, 11, 2), "char_p", .6); m.cbox((-5, 0, -5), (5, 1.4, 5), "iron", 1); m.box((-5.4, 13, -5.4), (5.4, 13.1, 5.4), "char", faces=("up",)); [m.box((-4.8 + i * 1.2, 13.1, -4.8 + j * 1.2), (-3.6 + i * 1.2, 13.14, -3.6 + j * 1.2), "white", faces=("up",)) for i in range(8) for j in range(8) if (i + j) % 2 == 0]
    rr = random.Random(8); [m.cyl(-4.2 + i * 1.2, 13.9, -4.2 + j * 1.2, .42, 1.5, c, "y", 6) for i, j, c in ((0, 0, "amber"), (2, 1, "amber"), (4, 1, "amber"), (5, 3, "amber"), (3, 4, "navy"), (1, 6, "navy"), (6, 5, "navy"), (4, 7, "navy"), (7, 0, "amber"), (0, 7, "navy"))]
M("table_jeu", "Table de jeu", "meuble", "quartiers", table_jeu, f=[[-7.4, 11, -7.4, 7.4, 13.2, 7.4], [-3, 0, -3, 3, 11, 3]])
def tapis_course(m):
    m.cbox((-7.4, 0, -20), (7.4, 3, 8), "char_p", .8); m.box((-5.6, 3, -17), (5.6, 3.2, 7.6), "rubber", faces=("up",)); [m.box((-5.6, 3.21, z), (5.6, 3.24, z + .5), "iron", faces=("up",)) for z in range(-15, 7, 4)]; [m.box((q * 6.6 - .7, 3, -17), (q * 6.6 + .7, 3.8, 7.6), "amber") for q in (-1, 1)]
    for q in (-1, 1): m.sweep([(q * 6.6, 3, -17), (q * 6.6, 15.4, -19.4), (q * 6.6, 15.8, -10)], .8, "steel_p", 6)
    with m.at(0, 15.4, -18.6, rx=-24): m.cbox((-6.4, -2, -1), (6.4, 3.4, 1), "char_p", .6, axis="z"); scr(m, 0, .8, 1.1, 8, 3.8, "d_pas")
M("tapis_course", "Tapis de course", "long", "quartiers", tapis_course, l=3, f=[[-7.4, 0, -20, 7.4, 3, 8], [-7.4, 3, -21, 7.4, 16, -17]])
def banc_muscu(m):
    m.cbox((-3.4, 6, -14), (3.4, 8.6, 7), "tissu_o", .8); m.box((-1.4, 4.6, -15), (1.4, 6, 6.6), "steel_p"); [m.box((-5, 0, z - 1), (5, 1.4, z + 1), "iron") for z in (-15, 5)]; [m.box((-1, 1.4, z - 1), (1, 5, z + 1), "steel_p") for z in (-15, 5)]
    for q in (-1, 1): m.box((q * 5.6 - .8, 0, -16.8), (q * 5.6 + .8, 15, -15.2), "steel_p"); m.box((q * 5.6 - .8, 13.6, -15.2), (q * 5.6 + .8, 15.4, -13.6), "amber")
    m.box((-6, 1, -16.6), (6, 2.2, -15.4), "steel_p"); m.cyl(0, 14.6, -14.4, .5, 15.6, "steel", "x", 6); [m.cyl(q * 6.9, 14.6, -14.4, 3, 1, "char", "x", 10) for q in (-1, 1)]; [m.cyl(q * 7.7, 14.6, -14.4, 2.1, .6, "red", "x", 10) for q in (-1, 1)]
M("banc_musculation", "Banc de musculation", "long", "quartiers", banc_muscu, assise=5, f=[[-3.6, 0, -15, 3.6, 8.6, 7], [-8, 0, -17, 8, 16, -13]])
def sac(m): m.cbox((-6, 0, -6), (6, 1.6, 6), "char_p", 1); m.cyl(0, 3.4, 0, 1.2, 3.6, "steel", "y", 6); m.lathe([(2.6, 5), (4.4, 6), (4.6, 12), (4.6, 24), (4.2, 27.4), (2, 28.6)], ["char", "red", "tissu_o", "red", "char"], 10, ("char", "char")); m.torus(0, 12.4, 0, 4.65, .3, "white", "y", 12, 4); m.torus(0, 23.4, 0, 4.65, .3, "white", "y", 12, 4)
M("sac_frappe", "Sac de frappe", "haut", "quartiers", sac, s="tissu", f=[[-6, 0, -6, 6, 1.6, 6], [-4.6, 1.6, -4.6, 4.6, 28.6, 4.6]])
# ================================================================ cultures
def bac_tomates(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 1, -5.6), (b, 7, 5.6), "steel_p"); m.box((a, 0, -4.6), (b, 1, 4.6), "char"); m.box((a, 7, -6), (b, 8, 6), "amber"); m.box((a + .4, 8, -5.2), (b - .4, 8.1, 5.2), "terre", faces=("up",)); rr = random.Random(17 + g + 2 * d)
    for x in (-5, 0, 5):
        m.box((x - .25, 8, -.25), (x + .25, 16, .25), "steel")
        for k in range(5): y = 9 + k * 1.5; q = rr.uniform(0, 6.28); u, w = math.cos(q) * 1.7, math.sin(q) * 1.7; m.box((x + u - 1.3, y - .5, w - 1.3), (x + u + 1.3, y + .6, w + 1.3), rr.choice(("feuille", "feuille_s"))); m.cbox((x - u - .75, y - .6, -w - .75), (x - u + .75, y + .8, -w + .75), rr.choice(("red", "red", "tissu_o")), .3)
M("bac_tomates", "Bac de tomates", "rang", "vert", bac_tomates, s="plante", f=[[-8, 0, -6, 8, 8, 6]])
def mini_serre(m):
    m.cbox((-7, 0, -6), (7, 3, 6), "white_p", .8); m.box((-6.2, 3, -5.2), (6.2, 3.1, 5.2), "terre", faces=("up",)); [touffe(m, x, 3, z, 2.4, 6, 7, i) for i, (x, z) in enumerate(((-4, -1), (0, 1.6), (4, -1.4)))]; m.cbox((-6.8, 3, -5.8), (6.8, 13, 5.8), "glass", 1.4, alpha=.3); [m.box((x - .4, 3, z - .4), (x + .4, 13, z + .4), "steel") for x in (-6.6, 6.6) for z in (-5.6, 5.6)]; m.cbox((-7, 13, -6), (7, 14.6, 6), "white_p", 1); m.box((-5, 12.7, -3), (5, 13, 3), "led_white", glow=True)
M("mini_serre", "Mini-serre", "meuble", "vert", mini_serre, l=6, f=[[-7, 0, -6, 7, 14.6, 6]])
