# -*- coding: utf-8 -*-
# Modèles du mobilier, de la structure et des éclairages (kit 3D des machines). Façade vers +z, x vers la droite, sol à y = 0.
# M(id, nom, genre, groupe, fonction, options) ; genre « rang » : f(m, g, d) où g et d disent si le meuble continue à gauche ou à droite.
L = []
def M(id, nom, genre, groupe, fn, **k): L.append((id, nom, genre, groupe, fn, k))
for n, b in (("tissu_n", "#33405c"), ("tissu_o", "#c0673a"), ("tissu_g", "#8d9299"), ("drap", "#dfe3e8"), ("feuille", "#4f8f4a"), ("feuille_s", "#356b41"), ("terre", "#4a3a30"), ("kraft", "#a98a62")): PX.add(n, b, sh=(.84, .68, .54, .42)); PX.M[n] = (n, "worn", (n, 1))
label("t_sortie", "SORTIE", "green", "#ffffff", 20); label("t_soute", "SOUTE", "char", "#ffd27a", 14); label("t_eau", "H2O", "blue", "#ffffff", 16); label("t_co2", "CO2", "red", "#ffffff", 14); label("t_dgr", "DANGER", "amber", "#1b1f25", 14); label("t_med", "SOINS", "teal", "#ffffff", 14)
screen("d_menu", "MESS", "amber", 64, 56, "text"); screen("d_data", "RÉSEAU", "cyan", 80, 56, "graph", "98 %"); screen("d_bars", "CHARGE", "green", 80, 56, "bars"); screen("d_map", "SECTEUR", "blue", 96, 56, "map"); screen("d_coeur", "PATIENT", "red", 64, 48, "graph", "72"); screen("d_pup", "PONT", "cyan", 64, 48, "bars"); screen("d_pup2", "FLUX", "violet", 64, 48, "graph")
def pieds(m, xs, zs, h, r=.9, mat="steel"): [(m.cyl(x, h / 2, z, r, h, mat, "y", 6), m.cyl(x, .5, z, r * 1.7, 1, "rubber", "y", 8)) for x in xs for z in zs]
def poignee(m, x, y, z, w, horiz=True): m.box((x - w / 2, y - .35, z), (x + w / 2, y + .35, z + .9), "steel") if horiz else m.box((x - .35, y - w / 2, z), (x + .35, y + w / 2, z + .9), "steel")

# ================================================================ structure
def poutre(m):
    for q in (-1, 1): m.box((-5, 0, q * 5 - 1), (5, 16, q * 5 + 1), "steel_p")
    m.box((-1, 0, -4), (1, 16, 4), "iron"); [m.box((q * 3 - .5, y, -4), (q * 3 + .5, y + 1.4, 4), "iron") for q in (-1, 1) for y in (3.3, 11.3)]; [m.cyl(x, y, q * 6.1, .55, .5, "steel", "z", 6) for x in (-3.4, 3.4) for y in (3, 13) for q in (-1, 1)]
M("poutre_bord", "Poutre d'acier", "axe", "structure", poutre)
def treillis(m):
    for x in (-5.4, 5.4):
        for z in (-5.4, 5.4): m.box((x - 1.1, 0, z - 1.1), (x + 1.1, 16, z + 1.1), "steel_p")
    for q in (-1, 1):
        for a, b in ((0, 8), (16, 8)): m.sweep([(q * 5.4, a, -5), (q * 5.4, b, 5)], .55, "iron", 4); m.sweep([(-5, b, q * 5.4), (5, a, q * 5.4)], .55, "iron", 4)
        m.box((q * 5.4 - .7, 7.3, -5), (q * 5.4 + .7, 8.7, 5), "amber"); m.box((-5, 7.3, q * 5.4 - .7), (5, 8.7, q * 5.4 + .7), "amber")
M("poutre_treillis", "Poutre en treillis", "axe", "structure", treillis)
def colonne(m, haut, bas):
    m.cbox((-5, 0, -5), (5, 16, 5), "white_p", 1.4); [m.box((-1.4, 0, -5.12), (1.4, 16, 5.12), "char"), m.box((-5.12, 0, -1.4), (5.12, 16, 1.4), "char")]
    for ry in range(4):
        with m.at(ry=ry * 90): m.box((-.4, 0, 5.12), (.4, 16, 5.24), "led_amber", glow=True, faces=("south",))
    if not bas: m.cbox((-7.4, 0, -7.4), (7.4, 2.4, 7.4), "char_p", 1.2, .6); m.cbox((-6.2, 2.4, -6.2), (6.2, 4, 6.2), "steel", 1.2)
    if not haut: m.cbox((-7.4, 13.6, -7.4), (7.4, 16, 7.4), "char_p", 1.2, bot=.6); m.cbox((-6.2, 12, -6.2), (6.2, 13.6, 6.2), "steel", 1.2)
M("colonne_bord", "Colonne de bord", "colonne", "structure", colonne, f=[[-6, 0, -6, 6, 16, 6]])
def renfort(m):
    for x in (-2.6, 2.6):
        P = lambda q: [(q, 1, -7), (q, 13, 7), (q, 15, 7), (q, 15, -7)]; m.face([P(x + .8)[k] for k in (0, 3, 2, 1)], "steel_p"); m.face(P(x - .8), "steel_p"); m.face([P(x - .8)[1], P(x - .8)[0], P(x + .8)[0], P(x + .8)[1]], "amber"); m.face([P(x - .8)[2], P(x - .8)[1], P(x + .8)[1], P(x + .8)[2]], "steel")
    m.box((-4.4, 14.8, -8), (4.4, 16, 7.6), "iron"); m.box((-4.4, 0, -8), (4.4, 14.8, -6.8), "iron"); m.box((-1.8, 8, -6), (1.8, 9.2, -1), "amber"); [m.cyl(x, y, -6.6, .6, .5, "steel", "z", 6) for x in (-3.6, 3.6) for y in (2, 12)]
M("renfort_bord", "Renfort d'angle", "mural", "structure", renfort)
def tuyau_c(m): m.box((-5, 3, -5), (5, 13, 5), "steel_p"); [m.face(((-3.4, 4.6, 5.05), (3.4, 4.6, 5.05), (3.4, 11.4, 5.05), (-3.4, 11.4, 5.05)), "steel")]
def tuyau_b(m):
    """Bras vers +z, à partir du centre du bloc."""
    m.cyl(0, 8, 5.6, 4.6, 5, "steel_p", "z", 8, caps=False); m.cyl(0, 8, 7.4, 5.6, 1.2, "iron", "z", 8); m.bolts(0, 8, 6.6, 5, 6, "z", .7)
def gaine(m):
    m.box((-6.6, 0, -6.6), (6.6, 16, 6.6), "steel_p"); [m.box((-7.2, y, -7.2), (7.2, y + 1.8, 7.2), "iron") for y in (0, 14.2)]; [m.box((q * 6.6 - .3, 3 + i * 3.4, -4), (q * 6.6 + .3, 4.2 + i * 3.4, 4), "steel") for q in (-1, 1) for i in range(3)]; [m.box((-4, 3 + i * 3.4, q * 6.6 - .3), (4, 4.2 + i * 3.4, q * 6.6 + .3), "steel") for q in (-1, 1) for i in range(3)]
M("gaine_bord", "Gaine de ventilation", "axe", "structure", gaine)
def garde(m):
    for x in (-7.2, 7.2): m.cbox((x - .7, 0, 6.4), (x + .7, 15, 7.8), "iron", .2)
    m.box((-8, 14.6, 6.2), (8, 16, 8), "amber"); m.box((-8, 9.6, 6.8), (8, 10.4, 7.5), "steel"); m.box((-8, 5.6, 6.8), (8, 6.4, 7.5), "steel"); m.box((-8, 0, 6.9), (8, 2.2, 7.5), "char_p")
def echelle(m):
    for q in (-1, 1): m.cbox((q * 5.4 - .8, 0, -6.6), (q * 5.4 + .8, 16, -4.6), "amber", .2); [m.box((q * 5.4 - .5, y, -8), (q * 5.4 + .5, y + 1.4, -6.4), "iron") for y in (2, 12)]
    [m.cyl(0, 2 + i * 4, -5.6, .75, 10.2, "steel", "x", 6) for i in range(4)]
M("echelle_bord", "Échelle de bord", "mural", "structure", echelle, passe=1, f=[[-6.2, 0, -8, 6.2, 16, -4.4]])
def rampe(m, g, d):
    for y, r, c in ((12.4, 1.9, "steel"), (8.4, 1.3, "cyan"), (5.2, 1.3, "amber"), (2.4, 1, "red")): m.cyl(0, y, -5.2, r, 16, c, "x", 8, caps=False)
    for x in (-5, 5): m.cbox((x - .9, .6, -8), (x + .9, 15.2, -7), "iron", .2); [m.box((x - .7, y - r - .5, -7.2), (x + .7, y + r + .5, -5.2 + r + .4), "char") for y, r in ((12.4, 1.9), (8.4, 1.3), (5.2, 1.3), (2.4, 1))]
    for q, on in ((-1, g), (1, d)):
        if not on: [m.cyl(q * 7.4, y, -5.2, r + .8, 1.2, "iron", "x", 8) for y, r in ((12.4, 1.9), (8.4, 1.3), (5.2, 1.3), (2.4, 1))]
M("rampe_conduites", "Rampe de conduites", "rang_mural", "structure", rampe, passe=1)
def cables(m, g, d):
    m.box((-8, 5.4, -8), (8, 10.6, -7.2), "iron"); m.box((-8, 5, -8), (8, 5.6, -5.4), "steel"); m.box((-8, 10.4, -8), (8, 11, -5.4), "steel")
    for i, c in enumerate(("red", "amber", "cyan", "steel", "lime")): m.cyl(0, 6.4 + i * .85, -6.6 + (i % 2) * .5, .5, 16, c, "x", 4, caps=False)
    [m.box((x - .5, 5.2, -7.4), (x + .5, 10.8, -5.2), "char") for x in (-6, 0, 6)]
    for q, on in ((-1, g), (1, d)):
        if not on: m.cbox((min(q * 8, q * 5.4), 4, -8), (max(q * 8, q * 5.4), 12, -4.4), "char_p", .5, axis="z"); m.led(q * 6.7, 10, -4.3, "green", .8, .8, .3)
M("cables_muraux", "Chemin de câbles mural", "rang_mural", "structure", cables, passe=1)
def trappe(m):
    m.cbox((-7, 1, -8), (7, 15, -6.6), "iron", 1, axis="z"); m.cbox((-5.8, 2.2, -6.8), (5.8, 13.8, -6), "white_p", .8, axis="z"); [m.box((-7, y, -6.6), (-4.6, y + 2, -5.4), "steel") for y in (3.6, 10.4)]; m.cyl(3.4, 8, -5.7, 1.6, .8, "char", "z", 8); poignee(m, 3.4, 8, -5.4, 3, False); m.box((-3.6, 11, -5.98), (1.6, 12.2, -5.9), "amber", faces=("south",)); [m.cyl(x, y, -6.5, .5, .4, "steel", "z", 6) for x in (-6.4, 6.4) for y in (1.8, 14.2)]
M("trappe_visite", "Trappe de visite", "mural", "structure", trappe)
def grille(m):
    m.cbox((-7.4, .6, -8), (7.4, 15.4, -6), "steel_p", 1, axis="z"); m.box((-6, 2, -6), (6, 14, -5.9), "dark", faces=("south",)); m.cyl(0, 8, -5.8, 5.2, .4, "char", "z", 12, cap="fan"); [m.box((-6, 2.4 + i * 2, -5.4), (6, 3 + i * 2, -4.8), "iron") for i in range(6)]
    for q in (-1, 1): m.box((q * 6.3 - .5, 1.8, -6), (q * 6.3 + .5, 14.2, -4.6), "iron")
M("grille_murale", "Bouche de reprise", "mural", "structure", grille)

# ================================================================ éclairage
# Tout ce qui brille ici est blanc : le jeu lui donne la couleur du moment (ambiance de bord, alerte, avarie), voir chip/ShipLights.java.
def reglette(m, g, d):
    a, b = -8 if g else -7.2, 8 if d else 7.2; m.box((a, 14.4, -2.6), (b, 16, 2.6), "iron"); m.box((a, 12.8, -1.8), (b, 14.4, 1.8), "white_p"); m.box((a + (0 if g else .6), 12.3, -1.2), (b - (0 if d else .6), 12.9, 1.2), "led_white", glow=True)
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 8, q * 7), 12, -2.4), (max(q * 8, q * 7), 16, 2.4), "char")
M("reglette_bord", "Réglette lumineuse", "rang", "lumiere", reglette, l=14, passe=1)
def applique(m, on=True):
    m.cbox((-3, 4, -8), (3, 13, -6.6), "char_p", .8, axis="z"); m.cbox((-2.2, 5, -6.8), (2.2, 12, -4), "led_white" if on else "white", .6, axis="z", glow=on); m.box((-2.6, 12, -7), (2.6, 13.2, -3.4), "steel"); m.box((-2.6, 3.8, -7), (2.6, 5, -3.4), "steel"); m.box((-.5, 4.8, -4.1), (.5, 12.2, -3.6), "steel")
M("applique_bord", "Applique", "mural", "lumiere", applique, l=13, inter=1, passe=1)
def spot(m, on=True):
    m.cyl(0, .8, 0, 4.2, 1.6, "iron", "y", 8); m.cyl(0, 2.6, 0, 1.2, 2.4, "steel", "y", 6); m.cyl(0, 6, 0, 3.4, 5, "char", "y", 8); m.cyl(0, 8.7, 0, 3.9, .9, "steel", "y", 8); m.cyl(0, 9.2, 0, 3, .3, "led_white" if on else "white", "y", 8, glow=on); [m.box((q * 3.7 - .4, 1.4, -.8), (q * 3.7 + .4, 7, .8), "amber") for q in (-1, 1)]
M("spot_bord", "Projecteur", "libre", "lumiere", spot, l=15, inter=1, passe=1)
def balise(m, on=True): m.cbox((-3.4, 0, -3.4), (3.4, 1.2, 3.4), "iron", 1); m.cbox((-2.4, 1.2, -2.4), (2.4, 2, 2.4), "led_white" if on else "steel", .8, glow=on); [m.box((x - .5, 1.1, z - .5), (x + .5, 1.7, z + .5), "steel") for x in (-2.8, 2.8) for z in (-2.8, 2.8)]
M("balise_bord", "Balise encastrée", "libre", "lumiere", balise, l=8, inter=1, passe=1)
def gyro(m, on=True):
    m.cyl(0, .9, 0, 4.4, 1.8, "char", "y", 8); m.cyl(0, 2.2, 0, 3.6, 1, "steel", "y", 8); m.cyl(0, 5, 0, 1.3, 4.6, "led_white" if on else "steel", "y", 6, glow=on); m.box((-1.9, 3.6, -.3), (1.9, 6.6, .3), "led_white" if on else "steel", glow=on); m.cyl(0, 5.2, 0, 3.1, 5, "orange", "y", 8, alpha=.42); m.cyl(0, 8, 0, 3.3, .8, "char", "y", 8)
M("gyrophare_bord", "Gyrophare", "libre", "lumiere", gyro, l=9, inter=1, passe=1)
def tube(m, on=True): m.cbox((-2.4, 0, -8), (2.4, 16, -6.8), "iron", .4, axis="z"); m.box((-1, 1.2, -6.8), (1, 14.8, -5.4), "led_white" if on else "white", glow=on); [m.box((-1.8, y, -7), (1.8, y + 1.4, -4.8), "char") for y in (0, 14.6)]
M("tube_lumineux", "Tube lumineux", "mural", "lumiere", tube, l=11, inter=1, passe=1)
def lampe(m, on=True):
    m.cyl(-1, .6, -1, 3.2, 1.2, "char", "y", 8); m.sweep([(-1, 1, -1), (-3, 6.4, -1), (1.6, 10.8, -.4)], .5, "steel", 4); m.cyl(-3, 6.4, -1, .9, 1.4, "amber", "z", 6)
    with m.at(2.6, 10.6, 0, rz=-24): m.lathe([(3, -1.6), (2.4, .4), (1, 1.6)], "white", 8, ("led_white" if on else "white", "char"), glow=0); m.cyl(0, -1.7, 0, 2.3, .3, "led_white" if on else "white", "y", 8, glow=on)
M("lampe_bureau", "Lampe de bureau", "meuble", "lumiere", lampe, l=11, inter=1, passe=1)
def lampadaire(m, on=True): m.cyl(0, .8, 0, 5, 1.6, "char_p", "y", 8); m.cyl(0, 13, 0, .9, 23, "steel", "y", 6); m.torus(0, 23, 0, 3.4, .5, "amber", "y", 12, 4); m.lathe([(4.6, 21.4), (5.2, 22), (4.4, 29.4), (3.4, 30)], "led_white" if on else "white", 8, ("led_white" if on else "white", "char"), glow=1 if on else 0); m.cyl(0, 30.2, 0, 3.6, .8, "char", "y", 8)
M("lampadaire_bord", "Lampadaire", "haut", "lumiere", lampadaire, l=14, f=[[-3, 0, -3, 3, 30, 3]])
def suspension(m, on=True): m.cyl(0, 15.4, 0, 2.4, 1.2, "char", "y", 8); m.cyl(0, 11.8, 0, .4, 6.4, "dark", "y", 4); m.lathe([(6, 4), (5.4, 6), (2.4, 8.4), (1.2, 9)], ["amber", "white_p", "steel"], 8); m.cyl(0, 4.3, 0, 5, .5, "led_white" if on else "white", "y", 8, glow=on)
M("suspension_bord", "Suspension", "meuble", "lumiere", suspension, l=14, inter=1, passe=1)

# ================================================================ mess et cuisine
def table(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 13.4, -7.2), (b, 14.6, 7.2), "white_p"); m.box((a, 14.6, -7.6), (b, 15.6, 7.6), "steel_p"); m.box((a, 14.7, 7.6), (b, 15.5, 7.9), "amber"); m.box((a, 14.7, -7.9), (b, 15.5, -7.6), "amber"); m.box((a, 3, -1), (b, 4.4, 1), "iron")
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 7, q * 5), 1.4, -5), (max(q * 7, q * 5), 13.4, 5), "char_p"); m.box((min(q * 7.6, q * 4.4), 0, -6.4), (max(q * 7.6, q * 4.4), 1.6, 6.4), "iron")
M("table_mess", "Table du mess", "rang", "mess", table, f=[[-8, 13.4, -7.8, 8, 15.6, 7.8], [-3, 0, -3, 3, 13.4, 3]])
def banc(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 7.4, -4.4), (b, 9.6, 4.4), "tissu_o"); m.box((a, 6.4, -5), (b, 7.4, 5), "char_p"); m.box((a, 2.4, -.8), (b, 3.6, .8), "iron")
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 6.6, q * 5), 1, -3.6), (max(q * 6.6, q * 5), 6.4, 3.6), "steel"); m.box((min(q * 7.4, q * 4.4), 0, -4.6), (max(q * 7.4, q * 4.4), 1.2, 4.6), "iron")
M("banc_mess", "Banc du mess", "rang", "mess", banc, assise=5.6, f=[[-8, 0, -4.8, 8, 9.6, 4.8]])
def chaise(m, tis="tissu_n"):
    m.cbox((-5.4, 7.4, -5), (5.4, 9.8, 5.4), tis, .8); m.box((-5.6, 6.6, -5.4), (5.6, 7.4, 5.6), "char_p")
    with m.at(0, 9, -5, rx=-8): m.cbox((-5, 1, -1.2), (5, 13, 1.2), tis, .8, axis="z"); m.box((-5.4, 0, -1.8), (5.4, 12, -1.2), "char_p"); m.box((-3, 13, -1), (3, 13.8, .8), "amber")
    m.cyl(0, 4, 0, 1.2, 5.4, "steel", "y", 6); [m.box((-5.4, .4, -1), (5.4, 1.6, 1), "iron"), m.box((-1, .4, -5.4), (1, 1.6, 5.4), "iron")]
M("chaise_bord", "Chaise de bord", "meuble", "mess", chaise, assise=6, f=[[-5.6, 0, -5.4, 5.6, 9.8, 5.6], [-5.4, 9.8, -7.4, 5.4, 16, -4]])
def tabouret(m): m.cyl(0, .7, 0, 4.4, 1.4, "char_p", "y", 8); m.cyl(0, 5.6, 0, 1.2, 9, "steel", "y", 6); m.torus(0, 4, 0, 3.4, .5, "steel", "y", 12, 4); [m.box((-3.2, 3.6, -.4), (3.2, 4.4, .4), "steel")]; m.cyl(0, 10.4, 0, 4.8, 1, "iron", "y", 8); m.cyl(0, 11.6, 0, 5, 1.8, "tissu_o", "y", 8)
M("tabouret_bord", "Tabouret", "meuble", "mess", tabouret, assise=7.8, f=[[-4.6, 0, -4.6, 4.6, 12.4, 4.6]])
def plan(m, a, b): m.box((a, 14.4, -8), (b, 16, 8), "steel_p"); m.box((a, 14.6, 8), (b, 15.6, 8.12), "amber", faces=("south",))
def comptoir(m, g, d):
    m.box((-8, 0, -8), (8, 2, 5.6), "char"); m.box((-8, 2, -8), (8, 14.4, 6.6), "white_p"); plan(m, -8, 8)
    for x in (-7.4, .4): m.cbox((x, 3, 6.4), (x + 7, 13.6, 7.2), "pearl_p", .5, axis="z"); poignee(m, x + 3.5, 12, 7.2, 4)
M("comptoir_bord", "Plan de travail", "rang", "mess", comptoir, f=[[-8, 0, -8, 8, 16, 7.2]])
def evier(m):
    comptoir(m, 1, 1); m.box((-5.6, 16, -4.6), (5.6, 16.12, 5), "steel", faces=("up",)); m.box((-5, 16.12, -4), (5, 16.2, 4.4), "dark", faces=("up",)); m.box((-4.4, 16.2, -3.4), (4.4, 16.24, 3.8), "iron", faces=("up",)); m.cyl(0, 17, -6, 1.2, 2, "steel", "y", 6); m.sweep([(0, 17, -6), (0, 21, -6), (0, 21.6, -3.4), (0, 20.4, -2)], .6, "steel", 6); [m.cyl(q * 2.6, 16.8, -6, .7, 1.4, c, "y", 6) for q, c in ((-1, "blue"), (1, "red"))]
M("evier_bord", "Évier", "meuble", "mess", evier, f=[[-8, 0, -8, 8, 16, 7.2]])
def cuisson(m):
    comptoir(m, 1, 1); m.box((-7, 16, -6), (7, 16.4, 6), "dark"); [(m.torus(x, 16.5, z, 2.2, .3, "led_red" if i in (0, 3) else "iron", "y", 12, 4, glow=i in (0, 3)), m.cyl(x, 16.5, z, 1, .2, "char", "y", 8)) for i, (x, z) in enumerate(((-3.6, -2.8), (3.6, -2.8), (-3.6, 2.6), (3.6, 2.6)))]; [m.cyl(-5 + i * 3.4, 13.6, 7.2, .8, 1, "steel", "z", 6) for i in range(4)]
M("cuisson_bord", "Plaques de cuisson", "meuble", "mess", cuisson, l=4, f=[[-8, 0, -8, 8, 16, 7.2]])
def distributeur(m):
    m.cbox((-7.8, 0, -8), (7.8, 32, 5), "white_p", 1.2, .8); m.box((-7, 0, 5), (7, 2, 5.3), "char"); m.cbox((-6.6, 17, 4.6), (6.6, 30, 6), "char_p", .8, axis="z"); scr(m, -1.6, 24.4, 6.2, 8.6, 7.6, "d_menu"); [m.box((4.2, 20 + i * 2.6, 6), (5.8, 21.6 + i * 2.6, 6.4), c, glow=True) for i, c in enumerate(("led_green", "led_amber", "led_cyan", "led_red"))]
    m.box((-5.6, 4, 4.9), (5.6, 14.6, 5.1), "dark", faces=("south",)); m.box((-6.2, 14.4, 4.4), (6.2, 15.6, 6), "steel"); m.box((-6.2, 3, 4.4), (6.2, 4.2, 7.4), "steel"); m.cbox((-4, 4.2, 4.6), (4, 5, 7), "amber", .4); m.cyl(0, 13.4, 5.6, 1.2, 2, "steel", "y", 6); m.led(0, 16.2, 5.4, "amber", 9, .5, .4)
M("distributeur_repas", "Distributeur de repas", "haut", "mess", distributeur, l=7)
def frigo(m):
    m.cbox((-7.6, 1, -8), (7.6, 32, 5), "pearl_p", 1, .8); m.box((-7, 0, -7), (7, 1, 4), "dark")
    for y0, y1 in ((2, 12.6), (13.6, 31)): m.cbox((-7.2, y0, 4.8), (7.2, y1, 6.4), "white_p", .8, axis="z"); poignee(m, 5.6, (y0 + y1) / 2, 6.4, 6, False)
    m.box((-5, 26, 6.4), (0, 28.6, 6.5), "dark", faces=("south",)); m.led(-3.8, 27.3, 6.5, "cyan", 1.2, 1, .2); m.led(-1.6, 27.3, 6.5, "blue", 1.2, 1, .2)
M("refrigerateur_bord", "Réfrigérateur", "haut", "mess", frigo)
def cafe(m):
    m.cbox((-5.4, 0, -6), (5.4, 1.6, 5), "char", .8); m.cbox((-5.4, 1.6, -6), (5.4, 12.4, -1), "white_p", .8); m.cbox((-5.4, 9, -1.4), (5.4, 13, 4.4), "white_p", .8); m.box((-4, 10.2, 4.4), (4, 12, 4.5), "dark", faces=("south",)); [m.led(-3 + i * 2, 11.1, 4.6, c, 1, 1, .2) for i, c in enumerate(("amber", "green", "cyan", "red"))]; m.cyl(0, 8.6, 1.4, 1, 1.4, "steel", "y", 6); m.lathe([(1.5, 1.6), (1.9, 5)], "tissu_o", 8, (None, "dark")); m.box((1.9, 2.4, 1), (2.8, 4.2, 1.6), "tissu_o") if False else None; m.cyl(0, 13.6, -2, 3, 1.4, "glass", "y", 8, alpha=.4)
M("machine_cafe", "Machine à café", "meuble", "mess", cafe, l=2)
def plateau(m): m.cbox((-6.4, 0, -4.6), (6.4, .8, 4.6), "steel", .8); m.box((-5.6, .8, -3.8), (5.6, .9, 3.8), "iron", faces=("up",)); m.cbox((-5, .8, -3), (-.6, 2, 1.4), "white", .5); m.cbox((-4.4, 1.8, -2.4), (-1.2, 2.8, .8), "kraft", .6); m.cbox((.2, .8, -3), (3, 2, -.2), "white", .4); m.cbox((.6, 1.8, -2.6), (2.6, 2.6, -.6), "feuille", .4); m.cyl(4.6, 2, -1.8, 1.1, 2.6, "cyan", "y", 6); m.box((.4, .9, 1.4), (5, 1.3, 1.9), "pearl"); m.box((.4, .9, 2.6), (5, 1.3, 3.1), "pearl")
M("plateau_repas", "Plateau-repas", "meuble", "mess", plateau, passe=1)
def placard(m, g, d):
    m.box((-8, 3, -8), (8, 16, -.6), "white_p"); [(m.cbox((x, 3.8, -.8), (x + 7, 15.2, 0), "pearl_p", .5, axis="z"), poignee(m, x + 3.5, 5.2, 0, 3.6)) for x in (-7.4, .4)]; m.box((-8, 2.4, -7), (8, 3, -1.6), "steel"); m.box((-7, 2.2, -5), (7, 2.5, -3.6), "lamp", glow=True)
M("placard_haut", "Placard haut", "rang_mural", "mess", placard, l=5)

# ================================================================ quartiers
def canape(m, g, d):
    a, b = -8 if g else -5.6, 8 if d else 5.6; m.box((-8, 1.4, -8), (8, 4.6, 6.6), "char_p"); [m.box((x - 1, 0, z - 1), (x + 1, 1.4, z + 1), "steel") for x in (-6.4, 6.4) for z in (-6.4, 5)]; m.cbox((a + .2, 4.6, -4), (b - .2, 8.6, 7), "tissu_n", .9)
    with m.at(0, 8, -5, rx=-9): m.cbox((a + .2, -3, -2), (b - .2, 9, 1.6), "tissu_n", 1, axis="z")
    m.box((-8, 4.6, -8), (8, 13, -7), "char_p")
    for q, on in ((-1, g), (1, d)):
        if not on: m.cbox((min(q * 8, q * 5.6), 3.4, -8), (max(q * 8, q * 5.6), 11.4, 7), "tissu_g", .9)
M("canape_bord", "Banquette", "rang", "quartiers", canape, assise=5.2, f=[[-8, 0, -8, 8, 8.6, 7], [-8, 8.6, -8, 8, 16, -3.4]])
def fauteuil(m):
    m.cyl(0, .8, 0, 5, 1.6, "char_p", "y", 8); m.cyl(0, 3, 0, 1.6, 3, "steel", "y", 6); m.cbox((-6, 4.4, -6), (6, 8.8, 6.4), "tissu_o", 1.2)
    with m.at(0, 8, -5, rx=-12): m.cbox((-6, -2, -2), (6, 11, 1.6), "tissu_o", 1.4, axis="z"); m.cbox((-3.6, 8, 1.2), (3.6, 11.4, 2.6), "tissu_g", .8, axis="z")
    [m.cbox((q * 6.8 - 1.2, 7, -5.6), (q * 6.8 + 1.2, 11, 5.4), "char_p", .8) for q in (-1, 1)]
M("fauteuil_bord", "Fauteuil", "meuble", "quartiers", fauteuil, assise=5.6, f=[[-8, 0, -7, 8, 9, 6.4], [-6, 9, -8, 6, 16, -4]])
def basse(m): m.cbox((-7, 5.6, -7), (7, 7.4, 7), "steel_p", 1.4); m.cbox((-5.4, 7.4, -5.4), (5.4, 7.6, 5.4), "glass", 1, alpha=.4); m.cbox((-3.6, 0, -3.6), (3.6, 5.6, 3.6), "char_p", 1); m.box((-3.7, 2, -1.4), (3.7, 2.8, 1.4), "led_cyan", glow=True); m.cbox((-4.8, 7.6, -1.6), (-1.6, 8.4, 2.8), "tissu_n", .2); m.cbox((2, 7.6, -3.4), (4.2, 10, -1.2), "white", .4)
M("table_basse", "Table basse", "meuble", "quartiers", basse, l=3)
def couchette(m):
    m.box((-7.6, 1.4, -24), (7.6, 4.4, 8), "char_p"); [m.box((x - .9, 0, z - .9), (x + .9, 1.4, z + .9), "steel") for x in (-6.4, 6.4) for z in (-22, 6)]; m.cbox((-7, 4.4, -23), (7, 7.6, 7.4), "drap", .8); m.cbox((-7.3, 5, -12), (7.3, 8.2, 7.6), "tissu_n", .8); m.box((-7.3, 5.4, -13.4), (7.3, 8.3, -12), "drap"); m.cbox((-5.4, 7.4, -22), (5.4, 9.8, -15.4), "drap", 1)
    m.cbox((-8, 0, -24), (8, 13, -22.8), "white_p", .8, axis="z"); m.box((-6, 10.4, -22.8), (6, 11.4, -22.4), "led_amber", glow=True); [m.box((q * 7.6 - .4, 4.4, -23), (q * 7.6 + .4, 6.6, 8), "steel") for q in (-1, 1)]; m.box((-7.6, 2.4, 8), (7.6, 3.4, 8.1), "amber", faces=("south",))
M("couchette_bord", "Couchette", "long", "quartiers", couchette, l=3, assise=5, f=[[-8, 0, -24, 8, 8.4, 8]])
def casier(m):
    m.cbox((-7.8, 0, -8), (7.8, 32, 4.4), "steel_p", .8, .6); m.box((-7.4, 0, 4.4), (7.4, 1.4, 4.6), "dark")
    for x in (-7.2, .3):
        for y0, y1 in ((2, 16), (17, 31)): m.cbox((x, y0, 4.2), (x + 6.9, y1, 5.4), "navy" if x < 0 else "navy", .5, axis="z"); [m.box((x + 1.6, y1 - 2.4 - i * 1.2, 5.4), (x + 5.3, y1 - 1.9 - i * 1.2, 5.5), "dark", faces=("south",)) for i in range(3)]; poignee(m, x + 5.6, (y0 + y1) / 2, 5.4, 2.6, False); m.box((x + 1.6, y0 + 7.4, 5.4), (x + 3.8, y0 + 8.6, 5.5), "white", faces=("south",))
M("casier_bord", "Casiers", "haut", "quartiers", casier)
def armoire(m):
    m.cbox((-7.8, 0, -8), (7.8, 32, 5), "white_p", 1, .8); m.box((-7.2, 0, 5), (7.2, 2, 5.2), "char"); [m.cbox((x, 2.6, 4.8), (x + 7, 30.8, 6), "pearl_p", .6, axis="z") for x in (-7.3, .3)]; [poignee(m, q * 1.3, 16, 6, 6, False) for q in (-1, 1)]; m.box((-6, 26, 6), (-1.6, 27.4, 6.1), "amber", faces=("south",)); m.box((-7, 31.2, 5), (7, 31.8, 5.4), "led_white", glow=True)
M("armoire_bord", "Armoire", "haut", "quartiers", armoire, l=3)
def etagere(m, g, d):
    m.box((-8, 3, -8), (8, 4.4, -.6), "steel_p"); m.box((-8, 3.4, -.6), (8, 4, -.4), "amber"); rr = random.Random(3 + g * 2 + d); x = -7.2
    while x < 2.6: w = rr.choice((1, 1.3, 1.6)); hh = rr.uniform(5.4, 8.4); m.box((x, 4.4, -7), (x + w, 4.4 + hh, -2.4), rr.choice(("navy", "tissu_o", "teal", "red", "white", "amber", "tissu_g"))); x += w + .15
    m.cyl(5.2, 6, -4.4, 1.7, 3.2, "white", "y", 8); [m.box((5.2 + a * .5 - .5, 7.6, -4.4 + b * .5 - .5), (5.2 + a * 1.4 + .5, 10.6 + (a * b) * 1.2, -4.4 + b * 1.4 + .5), "feuille") for a, b in ((-1, 0), (1, 0), (0, 1), (0, -1))]
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 8, q * 7.2), .6, -8), (max(q * 8, q * 7.2), 4.4, -1.4), "char")
M("etagere_bord", "Étagère", "rang_mural", "quartiers", etagere)
def bureau(m, g, d):
    a, b = -8 if g else -7.8, 8 if d else 7.8; m.box((a, 13.4, -8), (b, 15, 7.4), "white_p"); m.box((a, 13.8, 7.4), (b, 14.6, 7.6), "amber"); m.box((a, 5, -8), (b, 13.4, -7), "pearl_p")
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 7.6, q * 6.2), 0, -7), (max(q * 7.6, q * 6.2), 13.4, 6), "char_p")
    if not d: m.cbox((.6, 7, -6), (6.2, 13.4, 5.6), "pearl_p", .4); [(m.box((1, y, 5.6), (5.8, y + 2.6, 6.1), "white"), poignee(m, 3.4, y + 1.3, 6.1, 2)) for y in (7.4, 10.4)]
M("bureau_bord", "Bureau", "rang", "quartiers", bureau, f=[[-8, 13.4, -8, 8, 15, 7.6], [-8, 0, -8, 8, 13.4, -7]])

# ================================================================ sanitaires
def lavabo(m):
    m.cbox((-3, 0, -8), (3, 9.6, -3), "white_p", .8); m.cbox((-7, 9.6, -8), (7, 14, 4.6), "white", 1.6, bot=1.4); m.cbox((-5.2, 13.9, -4.4), (5.2, 14.1, 3), "steel", 1); m.cbox((-4.2, 14, -3.4), (4.2, 14.2, 2), "dark", .8); m.cyl(0, 14.6, -6, 1, 1.4, "steel", "y", 6); m.sweep([(0, 15, -6), (0, 17.4, -6), (0, 17.4, -3), (0, 16.4, -2.4)], .55, "steel", 6); m.led(0, 12, 4.7, "cyan", 4, .5, .2)
M("lavabo_bord", "Lavabo", "meuble", "sanitaire", lavabo, f=[[-7, 9.6, -8, 7, 14.2, 4.6], [-3, 0, -8, 3, 9.6, -3]])
def toilettes(m): m.cbox((-6, 5, -8), (6, 16, -4), "white_p", .8); m.cbox((-4.4, 0, -4.4), (4.4, 3, 5), "white", 1); m.cbox((-5, 3, -4.4), (5, 7.6, 6.4), "white", 1.6); m.cbox((-5.4, 7.6, -4), (5.4, 8.8, 6.8), "steel_p", 1.6); m.cbox((-3, 8.7, -1.6), (3, 8.9, 4.4), "dark", 1); m.box((-3, 12, -4), (3, 14, -3.8), "char"); m.led(-1.4, 13, -3.7, "green", 1.4, 1, .2); m.led(1.4, 13, -3.7, "amber", 1.4, 1, .2)
M("toilettes_bord", "Toilettes", "meuble", "sanitaire", toilettes, assise=5.2, f=[[-5.4, 0, -8, 5.4, 8.8, 6.8], [-6, 8.8, -8, 6, 16, -4]])
def douche(m):
    m.cbox((-8, 0, -8), (8, 1.4, 8), "steel_p", .8); m.cyl(0, 1.5, 0, 1.6, .3, "dark", "y", 8); m.box((-8, 1.4, -8), (8, 32, -6.8), "white_p"); m.box((-8, 1.4, -6.8), (-7, 32, 7.4), "white_p"); m.box((7.3, 1.4, -6.8), (7.7, 31, 7.4), "glass", alpha=.3); m.box((7, 31, -7), (8, 32, 8), "steel"); m.box((7, 1.4, 7), (8, 31, 8), "steel"); m.box((-8, 30.8, 7), (8, 32, 8), "steel")
    m.sweep([(0, 12, -6.4), (0, 28, -6.4), (0, 28.6, -3), (0, 27.6, -1.6)], .6, "steel", 6); m.cyl(0, 27, -1.4, 2.6, .8, "steel", "y", 8); m.cbox((-2.6, 14, -6.8), (2.6, 18, -5.8), "char", .5, axis="z"); m.led(-1.2, 16, -5.7, "blue", 1.2, 1.2, .2); m.led(1.2, 16, -5.7, "red", 1.2, 1.2, .2); m.box((-6, 30.4, -6.6), (6, 31, -5.8), "led_white", glow=True)
M("douche_bord", "Douche", "haut", "sanitaire", douche, l=6, f=[[-8, 0, -8, 8, 1.4, 8], [-8, 1.4, -8, 8, 32, -6.6], [-8, 1.4, -8, -7, 32, 8], [7, 1.4, -8, 8, 32, 8]])
def miroir(m): m.cbox((-7, .6, -8), (7, 15.4, -7), "steel", 1, axis="z"); m.cbox((-6, 1.6, -7.1), (6, 14.4, -6.8), "glass_c", .8, axis="z"); m.box((-5, 2.6, -6.75), (-3.8, 9, -6.7), "white", faces=("south",)); m.box((-3, 5, -6.75), (-2.4, 11, -6.7), "white", faces=("south",)); m.box((-6, 15.4, -8), (6, 16, -6), "lamp", glow=True)
M("miroir_bord", "Miroir éclairé", "mural", "sanitaire", miroir, l=7, passe=1)
def poubelle(m): m.cbox((-4.6, 0, -4.6), (4.6, 12, 4.6), "steel_p", 1); m.cbox((-5, 12, -5), (5, 14.6, 5), "char_p", 1, .8); m.box((-3, 12.8, 5), (3, 14, 5.1), "dark", faces=("south",)); m.box((-3, 1, 4.6), (3, 2.4, 6), "char"); m.box((-2.4, 6, 4.6), (2.4, 8.4, 4.7), "green", faces=("south",))
M("poubelle_bord", "Poubelle", "meuble", "sanitaire", poubelle)

# ================================================================ soins
def lit_medical(m):
    m.box((-6.4, 5, -23), (6.4, 6.6, 7), "steel_p"); m.cbox((-6.8, 6.6, -9), (6.8, 9.4, 7.4), "teal", .8); m.cbox((-3.6, 0, -14), (3.6, 5, -2), "char_p", 1); m.cbox((-6, 0, -16), (6, 1.4, 0), "iron", 1)
    with m.at(0, 7.6, -9, rx=22): m.cbox((-6.8, -1, -14), (6.8, 1.8, 0), "teal", .8); m.cbox((-4.4, 1.6, -13), (4.4, 3.4, -7.4), "drap", .8)
    m.box((-6.9, 8, 1), (6.9, 9.6, 6), "drap"); [(m.sweep([(q * 7.3, 8, 4), (q * 7.3, 12.4, 3), (q * 7.3, 12.4, -7), (q * 7.3, 8, -8)], .45, "steel", 4)) for q in (-1, 1)]; m.box((-4, 5.2, 7), (4, 6.4, 7.6), "led_cyan", glow=True)
M("lit_medical", "Lit médical", "long", "soins", lit_medical, l=3, assise=6.2, f=[[-7, 0, -23, 7, 9.6, 7.4]])
def potence(m):
    [m.box((-5, .8, -.7), (5, 1.8, .7), "steel"), m.box((-.7, .8, -5), (.7, 1.8, 5), "steel")]; [m.cyl(x, .5, z, .8, 1, "rubber", "x", 6) for x, z in ((-5, 0), (5, 0), (0, -5), (0, 5))]; m.cyl(0, 15, 0, .7, 28, "steel", "y", 6); m.box((-4.4, 28.4, -.4), (4.4, 29.2, .4), "steel")
    m.cbox((-5.4, 20.4, -.9), (-2.4, 27.8, .9), "glass", .5, alpha=.5); m.box((-5.2, 20.6, -.6), (-2.6, 24.6, .6), "red"); m.cbox((2.4, 21, -.9), (5.4, 28, .9), "glass", .5, alpha=.5); m.box((2.6, 21.2, -.6), (5.2, 26, .6), "cyan"); m.cable([(-3.9, 20.4, 0), (-3, 15, 1.4), (-1, 13.6, 2)], .4, "red"); m.cbox((-2, 11, .6), (2, 15.6, 3.2), "white_p", .5); m.led(0, 14, 3.3, "green", 2.4, 1.4, .2)
M("potence_medicale", "Potence à perfusion", "haut", "soins", potence, passe=1)
def pharmacie(m): m.cbox((-7, 1, -8), (7, 15, -3.6), "white_p", .8, axis="z"); [m.cbox((x, 1.8, -3.8), (x + 6.4, 14.2, -3), "glass", .4, axis="z", alpha=.35) for x in (-6.6, .2)]; [m.box((-6, y, -7), (6, y + .5, -4), "steel") for y in (5.6, 9.8)]; rr = random.Random(5); [m.cyl(-5 + i * 2, y + 1.5, -5.4, .7, 2, rr.choice(("red", "blue", "amber", "white", "teal")), "y", 6) for y in (2, 6.1, 10.3) for i in range(6)]; dec(m, 0, 14.6, -2.9, 3, 1, "teal")
M("pharmacie_murale", "Armoire à pharmacie", "mural", "soins", pharmacie)
def chariot(m):
    [m.cyl(x, .9, z, .9, 1, "rubber", "x", 6) for x in (-5, 5) for z in (-4, 4)]; [m.box((-6, y, -5), (6, y + 1, 5), "steel_p") for y in (2, 7.4, 12.8)]; [m.box((x - .5, 1.6, z - .5), (x + .5, 13, z + .5), "steel") for x in (-5.5, 5.5) for z in (-4.5, 4.5)]; m.cbox((-5, 8.4, -4), (1, 11.4, 4), "teal", .4); m.cbox((-4, 3, -4), (4, 6, 4), "white_p", .4); m.box((-1, 3.8, 4), (1, 5.2, 4.1), "red", faces=("south",)); m.cbox((-4, 13.8, -3), (2, 14.6, 3), "steel", .4); [m.cyl(4, 14.8, -2.6 + i * 2, .7, 2, c, "y", 6) for i, c in enumerate(("red", "cyan", "amber"))]; m.sweep([(6, 13, -4), (7.4, 15, -4), (7.4, 15, 4), (6, 13, 4)], .45, "steel", 4)
M("chariot_medical", "Chariot de soins", "meuble", "soins", chariot)
def moniteur(m): m.box((-1.4, 6, -8), (1.4, 10, -5), "iron"); m.cbox((-6.6, 2.4, -5.4), (6.6, 13.6, -3.4), "white_p", .8, axis="z"); scr(m, 0, 8.6, -3.2, 10.4, 7.6, "d_coeur"); [m.led(-4 + i * 2, 3.6, -3.3, c, 1, .8, .2) for i, c in enumerate(("green", "amber", "red"))]
M("moniteur_medical", "Moniteur de soins", "mural", "soins", moniteur, l=7)

# ================================================================ soute
def caisse(m, c="amber", nom="t_soute"):
    m.box((-7, .8, -7), (7, 15.2, 7), "steel_p"); [m.box((min(x, x * 7.8 / 6.2), 0, min(z, z * 7.8 / 6.2)), (max(x, x * 7.8 / 6.2), 16, max(z, z * 7.8 / 6.2)), c) for x in (-6.2, 6.2) for z in (-6.2, 6.2)]
    for y in (0, 14.4): [m.box((-6.2, y, q * 7 - .8), (6.2, y + 1.6, q * 7 + .8), "char") for q in (-1, 1)]; [m.box((q * 7 - .8, y, -6.2), (q * 7 + .8, y + 1.6, 6.2), "char") for q in (-1, 1)]
    dec(m, 0, 9.4, 7.06, 8, 2.8, nom); [m.box((-3 + i * 2.4, 4, 7), (-1.6 + i * 2.4, 6, 7.1), "dark", faces=("south",)) for i in range(3)]; [m.box((-3, 7.4, 7) if False else (q * 7.1 - .4, 9, -2.4), (q * 7.1 + .4, 10, 2.4), "steel") for q in (-1, 1)]
M("caisse_bord", "Caisse de soute", "meuble", "soute", caisse)
M("caisse_danger", "Caisse de matières dangereuses", "meuble", "soute", lambda m: caisse(m, "red", "t_dgr"))
def cartons(m): m.cbox((-7.6, 0, -7.6), (1, 7.4, .6), "kraft", .3); m.cbox((1.6, 0, -7), (7.8, 6, -1), "kraft", .3); m.cbox((-6.6, 0, 1.4), (6.8, 8.4, 7.6), "kraft", .3); m.cbox((-6, 7.4, -6.6), (.2, 13.4, -.6), "kraft", .3); [m.box(a, b, "sand") for a, b in (((-3.8, 7.41, -7.6), (-2.8, 7.5, .6)), ((-.4, 8.41, 1.4), (.6, 8.5, 7.6)), ((-3.4, 13.41, -6.6), (-2.4, 13.5, -.6)), ((-.4, 5, 7.6), (.6, 8.5, 7.7)))]; dec(m, -4, 4, 7.66, 3, 2, "white")
M("cartons_bord", "Cartons de vivres", "meuble", "soute", cartons)
def bidon(m): m.lathe([(6, 0), (6.4, .8), (6.4, 5), (6.9, 5.4), (6.9, 6.4), (6.4, 6.8), (6.4, 10), (6.9, 10.4), (6.9, 11.4), (6.4, 11.8), (6.4, 15), (6, 15.8)], ["char", "blue", "blue", "steel", "blue", "blue", "blue", "steel", "blue", "blue", "char"], 8, (None, "iron")); m.cyl(3, 16, 1, 1.1, .8, "steel", "y", 6); m.cyl(-2.6, 15.9, -2, .7, .6, "steel", "y", 6); dec(m, 0, 8.6, 7.06, 4.4, 2, "t_eau")
M("bidon_bord", "Bidon", "meuble", "soute", bidon, f=[[-6.6, 0, -6.6, 6.6, 16, 6.6]])
def palette(m): [m.box((-8, 3.4, -7.8 + i * 3.3), (8, 4.8, -5.4 + i * 3.3), "steel_p") for i in range(5)]; [m.box((x - 1.2, 0, -8), (x + 1.2, 3.4, 8), "char_p") for x in (-6.4, 0, 6.4)]
M("palette_bord", "Palette", "meuble", "soute", palette)
def rayonnage(m):
    [m.cbox((x - .8, 0, z - .8), (x + .8, 32, z + .8), "amber", .2) for x in (-7.2, 7.2) for z in (-7.2, 6.4)]; [m.box((-7.8, y, -7.6), (7.8, y + 1.2, 7), "steel_p") for y in (1, 11, 21, 30.6)]; m.cbox((-6.4, 2.2, -6), (.4, 8.4, 5), "teal", .5); m.cbox((1.2, 2.2, -5), (6.2, 7, 4.4), "kraft", .3); m.cbox((-6, 12.2, -6), (6, 18.4, 4.6), "navy", .6); m.box((-3, 14.4, 4.6), (3, 16, 4.7), "white", faces=("south",)); [m.cyl(-4.4 + i * 4.4, 24.6, -1, 1.9, 4.8, c, "y", 8) for i, c in enumerate(("white", "orange", "steel"))]
M("rayonnage_bord", "Rayonnage", "haut", "soute", rayonnage)
def bouteilles(m):
    m.cbox((-7.6, 0, -7), (7.6, 1.6, 4.6), "char_p", .8)
    for i, c in enumerate(("cyan", "white", "red")): x = -4.8 + i * 4.8; m.cyl(x, 12.6, -1.4, 2.1, 22, "steel_p", "y", 8); m.dome(x, 23.6, -1.4, 2.1, c, n=8, steps=3); m.cyl(x, 26.2, -1.4, .7, 2, "gold", "y", 6); m.torus(x, 27, -1.4, 1.1, .3, "red", "y", 8, 4); m.lathe([(2.2, 0), (2.2, 2)], c, 8) if False else m.cyl(x, 19, -1.4, 2.2, 1.6, c, "y", 8)
    [m.box((-7.6, y, .8), (7.6, y + 1, 1.6), "amber") for y in (9, 17)]; [m.box((-7.6, 1.6, -4.6), (7.6, 19, -4), "iron")]
M("bouteilles_bord", "Bouteilles de gaz", "haut", "soute", bouteilles)

# ================================================================ technique
def baie(m):
    m.cbox((-7.8, 0, -8), (7.8, 32, 6), "char_p", .8, .6); m.box((-6.8, 1.6, 6), (6.8, 30.6, 6.1), "dark", faces=("south",)); rr = random.Random(9)
    for i in range(9):
        y = 2.2 + i * 3.1; m.box((-6.4, y, 5.8), (6.4, y + 2.7, 6.7), "iron" if i % 3 else "steel"); [m.led(-5.4 + k * 1.2, y + 1.35, 6.8, rr.choice(("green", "green", "cyan", "amber")), .7, .7, .15) for k in range(rr.randint(3, 6))]; m.box((2.4, y + .7, 6.7), (5.8, y + 2, 6.8), "ribs", faces=("south",))
    m.box((-7.4, 31, 5.6), (7.4, 31.6, 6.4), "led_cyan", glow=True)
M("baie_serveur", "Baie informatique", "haut", "technique", baie, l=6)
def pupitre(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 0, -7), (b, 1.6, 3), "char"); m.box((a, 1.6, -7.6), (b, 11, 2.4), "white_p"); m.poly([(a, 11, -7.6), (a, 11, 5.4), (a, 12.6, 5.4), (a, 16, -4), (a, 16, -7.6)], [(b, 11, -7.6), (b, 11, 5.4), (b, 12.6, 5.4), (b, 16, -4), (b, 16, -7.6)], "steel_p", ("steel_p", "steel_p")); m.box((a, 11.2, 5.4), (b, 12.2, 5.6), "amber")
    with m.at(0, 14.35, .7, rx=20): m.box((-7, .05, -4.4), (7, .15, 4.2), "dark", faces=("up",)); pad(m, -3.6, .3, 1.4, 5.6, 4, "keys"); pad(m, 3.6, .3, 1.4, 5.6, 4, "keyboard"); [m.box((-6 + i * 2, .15, -3.6), (-4.8 + i * 2, .6, -2.6), c, glow=True) for i, c in enumerate(("led_green", "led_amber", "led_cyan", "led_red", "led_green", "led_cyan"))]
    m.box((-6, 3, 2.4), (6, 9.6, 2.5), "ribs", faces=("south",)); m.led(0, 10.3, 2.6, "cyan", 12, .4, .2)
M("pupitre_bord", "Pupitre technique", "rang", "technique", pupitre, l=6, f=[[-8, 0, -7.6, 8, 11, 3], [-8, 11, -7.6, 8, 14, 5.6], [-8, 14, -7.6, 8, 16, -1]])
def ecran(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 1.4, -8), (b, 14.6, -6.4), "char_p"); [m.box((a, y, -6.6), (b, y + 1, -5.8), "steel") for y in (1.2, 13.8)]; dec(m, (a + b) / 2 + (0 if g == d else 0), 8, -6.3, b - a - (0 if g and d else .8), 11.2, ("d_map", "d_data", "d_bars", "d_map")[g + 2 * d], 1)
    for q, on in ((-1, g), (1, d)):
        if not on: m.box((min(q * 7.9, q * 7.1), 1.2, -8), (max(q * 7.9, q * 7.1), 14.8, -5.8), "steel")
M("ecran_bord", "Écran mural", "rang_mural", "technique", ecran, l=8, passe=1)
def tableau(m):
    m.cbox((-6.6, .6, -8), (6.6, 15.4, -4.4), "steel_p", .8, axis="z"); m.box((-5.6, 1.6, -4.4), (5.6, 10.2, -4.3), "dark", faces=("south",)); [(m.box((-4.8 + i * 2.1, 5.8 - j * 3.8, -4.3), (-3.4 + i * 2.1, 9 - j * 3.8, -3.5), "char"), m.box((-4.6 + i * 2.1, 7.4 - j * 3.8, -3.6), (-3.6 + i * 2.1, 8.6 - j * 3.8, -2.9), "red" if (i + j) % 4 == 0 else "white")) for i in range(5) for j in range(2)]
    [m.led(-4.4 + i * 1.6, 12.6, -4.2, c, 1, 1, .2) for i, c in enumerate(("green", "green", "amber"))]; m.cyl(3.2, 12.6, -4, 1.7, .6, "steel", "z", 8, cap="dial"); [m.cyl(x, 15.6, -6.4, .8, 1, "iron", "y", 6) for x in (-3, 0, 3)]
M("tableau_electrique", "Tableau électrique", "mural", "technique", tableau, l=4)
def holo(m):
    m.cbox((-7, 0, -7), (7, 5, 7), "char_p", 1.6, .8); m.lathe([(5.6, 5), (5.8, 6), (4.6, 7)], "steel", 8, (None, "dark")); m.torus(0, 7, 0, 4.4, .35, "led_cyan", "y", 16, 4, glow=1); m.cyl(0, 7.2, 0, 2, .4, "led_white", "y", 8, glow=1); m.box((-7.05, 2, -3), (7.05, 3, 3), "led_cyan", glow=True); m.box((-3, 2, -7.05), (3, 3, 7.05), "led_cyan", glow=True)
    with m.at(0, 0, 0, ry=24): m.box((-2.8, 9.2, -2.8), (2.8, 14.8, 2.8), "led_cyan", glow=True, alpha=.4); m.box((-1.9, 10.1, -1.9), (1.9, 13.9, 1.9), "led_blue", glow=True, alpha=.55)
M("holo_bord", "Projecteur holographique", "meuble", "technique", holo, l=9)

# ================================================================ vert et signalétique
def touffe(m, x, y, z, r, h, n, seed, c=("feuille", "feuille_s")):
    rr = random.Random(seed)
    for i in range(n):
        a = i * 2.4 + rr.uniform(-.3, .3); rx, rz = math.cos(a), math.sin(a); L_ = h * rr.uniform(.7, 1); w = rr.uniform(.6, 1.1); e = r * rr.uniform(.6, 1); k = c[i % len(c)]; p = [(x, y, z), (x + rx * e * .5, y + L_ * .75, z + rz * e * .5), (x + rx * e, y + L_, z + rz * e), (x + rx * e * 1.4, y + L_ * .72, z + rz * e * 1.4)]
        for (p0, p1), w0, w1 in zip(zip(p, p[1:]), (w * .5, w, w * .8), (w, w * .8, .1)):
            q = [(p0[0] - rz * w0, p0[1], p0[2] + rx * w0), (p0[0] + rz * w0, p0[1], p0[2] - rx * w0), (p1[0] + rz * w1, p1[1], p1[2] - rx * w1), (p1[0] - rz * w1, p1[1], p1[2] + rx * w1)]; m.face(q, k); m.face(q[::-1], k)
def bac(m, g, d):
    a, b = -8 if g else -7.6, 8 if d else 7.6; m.box((a, 1, -5.6), (b, 8, 5.6), "white_p"); m.box((a, 0, -4.6), (b, 1, 4.6), "char"); m.box((a, 8, -6.2), (b, 9.2, 6.2), "steel_p"); m.box((a + .6, 9.2, -5.2), (b - .6, 9.3, 5.2), "terre", faces=("up",)); m.box((a, 3.4, 5.6), (b, 4.2, 5.8), "led_lime", glow=True); [touffe(m, x, 9.2, z, 3.4, h, 9, s) for x, z, h, s in ((-4.6, -1.4, 6, 1 + g), (0, 1.4, 5, 2), (4.6, -1, 6.6, 3 + d))]
M("bac_plantes", "Bac à plantes", "rang", "vert", bac, l=4, s="plante", f=[[-8, 0, -6, 8, 9.4, 6]])
def pot(m): m.lathe([(3.4, 0), (4.8, 6), (5.2, 6.2), (5.2, 7.4)], ["white_p", "amber", "white_p"], 8, (None, "terre")); touffe(m, 0, 7.2, 0, 5.4, 8.4, 14, 4)
M("plante_bord", "Plante en pot", "meuble", "vert", pot, s="plante", f=[[-4.8, 0, -4.8, 4.8, 13, 4.8]])
def mur_vert(m):
    m.box((-8, 0, -8), (8, 16, -6.6), "char_p"); m.box((-8, 0, -6.6), (8, 1, -5), "steel"); m.box((-8, 15, -6.6), (8, 16, -5), "steel"); rr = random.Random(12)
    for j in range(4):
        for i in range(5): x, y = -6.6 + i * 3.2 + (j % 2) * .8, 2.4 + j * 3.6; s = rr.uniform(1.5, 2.3); c = rr.choice(("feuille", "feuille_s", "feuille", "olive")); m.box((x - s, y - s * .8, -6.6), (x + s, y + s, -5.4 + rr.uniform(0, 1.6)), c)
    touffe(m, -3, 6, -6, 3, 3, 6, 21); touffe(m, 4, 10, -6, 3, 3, 6, 22); [m.cbox((x - .7, y - .7, -4.6), (x + .7, y + .7, -3.6), "white" if i % 2 else "tissu_o", .3) for i, (x, y) in enumerate(((-5, 11.4), (2, 4.6), (6, 7.4), (-1, 13)))]
M("mur_vegetal", "Mur végétal", "mural", "vert", mur_vert, s="plante", f=[[-8, 0, -8, 8, 16, -4.4]])
def arbuste(m):
    m.cbox((-6, 0, -6), (6, 8, 6), "white_p", 1.4); m.cbox((-6.4, 7, -6.4), (6.4, 8.6, 6.4), "steel_p", 1.4); m.cbox((-5, 8.6, -5), (5, 8.7, 5), "terre", 1); m.box((-6.1, 3, -2), (6.1, 3.8, 2), "led_lime", glow=True); m.sweep([(0, 8, 0), (1, 13, .4), (-.4, 18, -.6)], .9, "copper", 5); m.sweep([(.6, 13, .4), (3.4, 17, 1.6)], .6, "copper", 4)
    rr = random.Random(31)
    for x, y, z, r in ((0, 24, -.4, 5.4), (4, 20, 2, 3.6), (-3.8, 20.6, -2, 3.8), (-1, 28.4, 1, 3.4), (2.6, 26, -3, 3)): m.cbox((x - r, y - r * .8, z - r), (x + r, y + r * .8, z + r), rr.choice(("feuille", "feuille_s")), r * .38, axis="y"); [m.box((x + rr.uniform(-r, r) - .8, y + rr.uniform(-r, r) * .8 - .8, z + rr.uniform(-r, r) - .8), (x + rr.uniform(-.2, .2) + .8, y + .8, z + .8), "feuille") for _ in range(2)]
M("arbuste_bord", "Arbuste en bac", "haut", "vert", arbuste, l=3, s="plante", f=[[-6.4, 0, -6.4, 6.4, 8.6, 6.4], [-4, 8.6, -4, 4, 30, 4]])
def sortie(m): m.cbox((-7.4, 4.6, -8), (7.4, 11.4, -6.4), "char_p", .6, axis="z"); dec(m, 0, 8, -6.3, 13.4, 5.4, "t_sortie", 1); m.box((-7, 11.4, -7.8), (7, 12, -6), "steel")
M("panneau_sortie", "Panneau de sortie", "mural", "signaux", sortie, l=7, passe=1)
def extincteur(m): m.cbox((-4.4, 1, -8), (4.4, 15.4, -7.2), "white_p", .5, axis="z"); m.cyl(0, 6, -4.8, 2.3, 9.4, "red", "y", 8); m.dome(0, 10.7, -4.8, 2.3, "red", n=8, steps=3); m.cyl(0, 13.2, -4.8, .7, 1.4, "steel", "y", 6); m.box((-.6, 13.6, -6), (.6, 14.6, -2.6), "char"); m.cable([(.6, 13.4, -4.8), (3.2, 11, -4.4), (2.8, 5, -3.6)], .5, "rubber"); [m.box((-2.8, y, -7.4), (2.8, y + .8, -2.4), "steel") for y in (4, 8.6)]; dec(m, 0, 6.8, -2.36, 3, 1.4, "t_co2")
M("extincteur_mural", "Extincteur mural", "mural", "signaux", extincteur, passe=1)
def borne(m): m.cbox((-3.4, 0, -8), (3.4, 16, -7), "steel_p", .6, axis="z"); m.cbox((-2.6, 7, -7.2), (2.6, 14.4, -6), "white_p", .5, axis="z"); scr(m, 0, 11.6, -5.8, 3.8, 3.6, "d_pup"); m.cyl(0, 4.4, -6.4, 1.6, 1, "red", "z", 8); m.box((-2.6, 1.6, -7), (2.6, 2.4, -6.8), "amber", faces=("south",))
M("borne_bord", "Borne d'appel", "mural", "signaux", borne, l=4, passe=1)
