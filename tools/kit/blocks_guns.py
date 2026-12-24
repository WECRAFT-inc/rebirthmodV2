# ================================================================ armes (canon vers +z ; cotes en z « Java » : J(z) = 8 − z, pour garder prise en main et visée)
# Style : volumes épais en caissons, gros texels portés, poignées nervurées, un éclat de couleur par arme.
G_ = dict(floor=False, hand="aim", keep=True, d=2)
J = lambda z: 8 - z
def jb(m, x, y0, y1, z0, z1, mat, q=.3, w=None):
    """Pièce centrée : demi-largeur x, de y0 à y1, de z0 à z1 (z Java, l'avant est négatif)."""
    m.box((-x, y0, J(z1)), (x, y1, J(z0)), mat)
def js(m, x, y0, y1, z0, z1, mat, e=.12, glow=False):
    """La même pièce sur les deux flancs, en saillie de e."""
    for q in (-1, 1): m.box((min(q * x, q * (x + e)), y0, J(z1)), (max(q * x, q * (x + e)), y1, J(z0)), mat, glow=glow)
def nervures(m, x, y0, y1, z0, z1, n, mat, e=.3, gap=.38):
    """Garde-main nervuré : bagues épaisses séparées par une gorge."""
    p = (z1 - z0) / n; [jb(m, x + e, y0 - e, y1 + e, z0 + i * p, z0 + (i + 1 - gap) * p, mat) for i in range(n)]
def rail_(m, y, z0, z1, mat="gun"):
    m.box((-.7, y, J(z1)), (.7, y + .3, J(z0)), mat); z = z0
    while z < z1 - .6: m.box((-1, y + .25, J(z + .9)), (1, y + .8, J(z)), mat); z += 1.6
def poignee(m, z, y0, y1, w=1.2, c="gun", trig=None):
    with m.at(0, y1, J(z + 1.3), rx=18):
        m.box((-w, y0 - y1, -1.5), (w, .6, 1.5), c); [m.box((-w - .15, y0 - y1 + .9 + i * 1.5, -1.65), (w + .15, y0 - y1 + 1.7 + i * 1.5, 1.65), "rubber") for i in range(max(1, int((y1 - y0 - 1) / 1.5)))]; m.box((-w - .2, y0 - y1 - .7, -1.8), (w + .2, y0 - y1 + .2, 1.8), "gun_l")
def pontet(m, z, y, c="cop"):
    m.box((-.4, y - 2.1, J(z + 1.9)), (.4, y - 1.5, J(z - 1.4)), "gun_l"); m.box((-.4, y - 1.6, J(z - .8)), (.4, y + .1, J(z - 1.4)), "gun_l"); m.box((-.3, y - 1.3, J(z + .9)), (.3, y + .1, J(z + .2)), c)
def chargeur(m, z, y0, y1, c="gun", n=3, L=1.4, tilt=-16):
    with m.at(0, y1, J(z), rx=tilt): m.box((-1, y0 - y1, -L), (1, .8, L), c); [m.box((-1.15, y0 - y1 + 1 + i * 1.6, -L - .1), (1.15, y0 - y1 + 1.7 + i * 1.6, L + .1), "gun") for i in range(n)]; m.box((-1.2, y0 - y1 - .5, -L - .3), (1.2, y0 - y1 + .4, L + .3), "gun_l")
    return m
def viseur(m, y, z0, z1, g="red", c="gun", trim="cop"):
    """Viseur à point : la vitre reste dans l'axe de visée."""
    jb(m, 1.3, y, y + .55, z0, z1, c); [m.box((min(q * .85, q * 1.35), y + .4, J(z1)), (max(q * .85, q * 1.35), y + 2, J(z0)), c) for q in (-1, 1)]; m.box((-1.35, y + 1.85, J(z1)), (1.35, y + 2.4, J(z0)), c)
    m.box((-1.45, y + .3, J(z0 + .7)), (1.45, y + 2.55, J(z0)), trim, skip=("north", "south")); m.box((-.85, y + .55, J(z0 + .5)), (.85, y + 1.85, J(z0 + .4)), "glass", alpha=.35); m.box((-.12, y + 1.08, J(z0 + .62)), (.12, y + 1.32, J(z0 + .52)), "led_" + g, glow=True); js(m, 1.35, y + .9, y + 1.5, (z0 + z1) / 2, (z0 + z1) / 2 + .9, "gun_l", .3)
def crosse_(m, y0, y1, z0, z1, c, trou=None, talon="rubber", x=1.35):
    """Crosse pleine, évidée d'un trou franc (y0, y1, z0, z1), et son talon épais."""
    if trou: a, b, u, v = trou; jb(m, x, y0, a, z0, z1, c); jb(m, x, b, y1, z0, z1, c); jb(m, x, a, b, z0, u, c); jb(m, x, a, b, v, z1, c)
    else: jb(m, x, y0, y1, z0, z1, c)
    jb(m, x + .25, y0 - .5, y1 + .4, z1 - .1, z1 + 1.9, talon)

@reg(**G_)
def p9(m):
    """Pistolet de service : culasse d'acier, bouche de cuivre, fenêtre d'or."""
    jb(m, 1.5, 8.5, 11.2, 1.4, 9.4, "gun_l"); jb(m, 1.7, 8.2, 11.4, -.8, 1.5, "gun_r"); jb(m, .7, 9.2, 10.4, -.95, -.7, "black"); jb(m, 1.35, 6.7, 8.6, .4, 9, "gun"); jb(m, 1.1, 5.9, 6.9, .8, 3.8, "gun"); jb(m, .5, 6, 6.8, .7, .85, "red")
    js(m, 1.5, 9.4, 10.6, 3.2, 5.4, "black"); js(m, 1.5, 8.7, 9.2, 1.6, 6, "rust"); js(m, 1.35, 7.1, 8.3, 4.6, 6.4, "gold"); [js(m, 1.5, 8.9, 10.9, 6.6 + i * .95, 7.1 + i * .95, "gun", .2) for i in range(3)]
    m.box((-.3, 11.2, J(1.2)), (.3, 11.8, J(.5)), "led_lime", glow=True); [m.box((min(q * .35, q * 1), 11.2, J(8.8)), (max(q * .35, q * 1), 11.8, J(8)), "led_lime", glow=True) for q in (-1, 1)]; jb(m, .6, 9.2, 10.8, 9.3, 10, "gun"); pontet(m, 5, 6.8); poignee(m, 7, 1.4, 7.4, 1.15)
@reg(**G_)
def vigile(m):
    """Pistolet-mitrailleur de la sécurité : coque blanche, bleu nuit, crosse ajourée."""
    jb(m, 1.55, 8.3, 11.7, 1, 12.6, "gun_w"); jb(m, 1.65, 8.1, 9.2, 5, 12.8, "denim"); nervures(m, 1.15, 8.4, 11, -2, 1.2, 3, "gun", .3); jb(m, .75, 9, 10.4, -2.9, -1.9, "gun_l"); jb(m, .4, 9.4, 10, -2.96, -2.8, "black")
    js(m, 1.55, 10.5, 11.1, 1.6, 7.4, "blue"); js(m, 1.55, 9.5, 10.7, 7.9, 10.4, "black"); js(m, 1.65, 8.4, 8.8, 9, 12, "led_cyan", .06, True); js(m, 1.55, 9.4, 10.2, 2, 3, "cop"); rail_(m, 11.7, 1.4, 12); viseur(m, 12.4, 4.4, 8.4, "red", trim="blue")
    with m.at(0, 8.4, J(-.4)): m.box((-.9, -3.4, -.9), (.9, .2, .9), "rubber")
    chargeur(m, 4, 3.4, 8.5); pontet(m, 6.4, 8.3, "blue"); poignee(m, 8.6, 3.6, 8.6); crosse_(m, 7.6, 11.4, 12.5, 16.6, "gun_w", (8.7, 10.3, 13.6, 15.7)); jb(m, 1.45, 7.4, 8.4, 14, 16.6, "denim")
@reg(**G_)
def ar7(m):
    """Fusil d'assaut : garde-main à bagues, boîtier sable usé, chargeur incliné."""
    jb(m, 1.5, 9.2, 12, 3, 13, "gun_t"); jb(m, 1.35, 7.6, 9.4, 4.4, 12.6, "gun"); jb(m, 1.05, 8.9, 11.5, -6.6, 3.2, "gun"); nervures(m, 1.3, 10.7, 11.7, -6.5, 3, 6, "gun_t", .25); nervures(m, 1.3, 8.7, 9.7, -6.5, 3, 6, "gun_t", .25); js(m, 1.05, 10, 10.4, -6, 2.6, "led_orange", .06, True)
    jr_(m, 10.2, .6, -10.4, -6.4, "gun_l"); jb(m, .95, 9.3, 11.1, -12.4, -10.2, "gun"); jb(m, .5, 9.8, 10.6, -12.5, -12.3, "black"); [js(m, .95, 9.8, 10.6, -11.9 + i * .9, -11.5 + i * .9, "black", .06) for i in range(2)]
    rail_(m, 12, -6, 13); viseur(m, 12.5, 4, 8.2); js(m, 1.5, 10, 11.3, 5.6, 9, "black"); js(m, 1.5, 9.6, 10.4, 9.8, 12, "cop"); js(m, 1.35, 8, 9, 10.4, 11.6, "rust"); chargeur(m, 7, 2.4, 7.8, "gun_t", 3, 1.5); pontet(m, 9.4, 7.8, "orange"); poignee(m, 11.2, 2.8, 8)
    jb(m, .85, 9.6, 11.2, 12.8, 15.8, "gun_l"); crosse_(m, 6.9, 11.6, 15.4, 22.3, "gun_t", (8.2, 9.6, 17, 20)); jb(m, 1.45, 10.8, 12.2, 16.4, 21, "gun")
@reg(**G_)
def breacher(m):
    """Fusil à pompe : deux tubes, pompe nervurée, bande crantée, cartouches au flanc."""
    jb(m, 1.5, 8.3, 11.4, 3, 12.4, "gun_l"); jb(m, 1.6, 7.7, 8.7, 3.4, 12.6, "gun"); jb(m, .95, 9.8, 11.4, -12.4, 3.2, "gun_l"); jb(m, .8, 8.2, 9.7, -10.6, 3.2, "gun"); jb(m, 1.2, 9.5, 11.7, -13.3, -11.8, "gun_r"); jb(m, .55, 10.1, 11.1, -13.4, -13.2, "black"); jb(m, 1, 8, 9.9, -11, -9.8, "gold")
    jb(m, 1.35, 7.6, 10, -6.4, 0, "gun"); nervures(m, 1.35, 7.6, 9.6, -6.2, -.2, 5, "gun_o", .25); js(m, 1.6, 9.6, 10, -1.4, -.9, "led_red", .1, True); z = -11.4
    while z < 11.6: m.box((-.65, 11.35, J(z + .9)), (.65, 12, J(z)), "gun"); z += 1.5
    m.box((-.3, 11.9, J(-11.6)), (.3, 12.6, J(-12.4)), "led_lime", glow=True); [m.box((min(q * .4, q), 11.9, J(9.4)), (max(q * .4, q), 12.6, J(8.6)), "led_lime", glow=True) for q in (-1, 1)]
    m.box((1.4, 8.4, J(10.6)), (1.8, 9.6, J(3.4)), "gun"); [(m.box((1.5, 9, J(5.1 + i * 1.75)), (2.7, 11, J(3.9 + i * 1.75)), "red"), m.box((1.5, 8.2, J(5.1 + i * 1.75)), (2.75, 9.1, J(3.9 + i * 1.75)), "gold")) for i in range(4)]; m.box((-1.62, 9.2, J(8.4)), (-1.5, 10.8, J(4.4)), "black"); m.box((-1.62, 9.4, J(11.6)), (-1.5, 10.2, J(9.4)), "cop")
    pontet(m, 9.4, 7.8, "red"); poignee(m, 11.4, 3.2, 8.2); jb(m, 1.2, 8.4, 10.8, 12.2, 14.8, "gun_l"); crosse_(m, 6, 10.9, 14.4, 21.2, "gun"); js(m, 1.35, 8, 9.8, 15.6, 20.2, "gun_l", .15); js(m, 1.5, 8.5, 9.3, 16.4, 17.2, "black", .06); js(m, 1.5, 8.5, 9.3, 18.4, 19.2, "black", .06); js(m, 1.35, 10, 10.4, 15.2, 20.8, "red")
@reg(**G_)
def horizon(m):
    """Fusil de précision à rails : deux longs rails blancs, cellules violettes entre les deux, grosse lunette."""
    jb(m, 1.5, 8.6, 11.5, 3.6, 15.2, "gun"); jb(m, 1.6, 9, 10, 4.4, 14.8, "gun_l"); [jb(m, 1.05, a, b, -13.4, 4, "gun_w") for a, b in ((10.6, 11.7), (8.2, 9.3))]; jb(m, .6, 9.2, 10.7, -12.4, 4, "black"); [js(m, .6, 9.5, 10.4, -11.6 + i * 2.5, -10.1 + i * 2.5, "led_violet", .2, True) for i in range(6)]
    nervures(m, 1.15, 8, 11.8, -3, 3.8, 4, "gun", .2, .5); jb(m, 1.3, 7.9, 12, -14.7, -13, "gun"); jb(m, .5, 9.5, 10.4, -14.8, -14.6, "black"); js(m, 1.05, 10.8, 11.3, -11, -8.6, "violet"); js(m, 1.05, 8.5, 9, -7.4, -5, "blue")
    jb(m, .95, 12.5, 14.3, 5, 13, "gun"); jb(m, 1.45, 11.9, 14.9, 2.8, 5.2, "gun"); jb(m, 1.1, 12.3, 14.5, 2.68, 2.85, "led_cyan"); m.box((-1.1, 12.3, J(2.7)), (1.1, 14.5, J(2.6)), "led_cyan", glow=True, faces=("south",)); jb(m, 1.3, 12.1, 14.7, 12.6, 14.8, "gun"); jb(m, 1.55, 11.8, 15, 4.4, 5, "violet"); [jb(m, 1.05, 11.4, 12.7, z, z + 1, "gun_l") for z in (6, 11)]; jb(m, .55, 14.2, 15.2, 8.2, 9.6, "gun_l"); m.box((.9, 12.9, J(9.6)), (1.8, 13.9, J(8.2)), "gun_l")
    m.box((-.8, 12.6, J(14.86)), (.8, 14.2, J(14.78)), "black", faces=("north",)); m.box((1.4, 10.1, J(13)), (2.8, 10.8, J(12.3)), "gun_l"); m.box((2.3, 9.2, J(13.2)), (3.2, 10.4, J(12.1)), "gun"); jb(m, 1.1, 6.2, 9, 8.6, 11.4, "gun"); jb(m, 1.25, 6, 6.8, 8.4, 11.6, "gun_l"); pontet(m, 12.4, 8.8, "violet"); poignee(m, 14, 4.4, 9)
    crosse_(m, 6.9, 11.2, 15, 28.4, "gun_w", (8.2, 9.8, 18, 23)); js(m, 1.35, 10.1, 10.7, 16, 27, "violet"); jb(m, 1.45, 11, 12.2, 17.4, 23.4, "gun"); js(m, 1.35, 7.4, 9, 24.4, 26.4, "gold")
    for q in (-1, 1):
        with m.at(q * .9, 7.9, J(-4.8), rz=q * 14, rx=12): m.box((-.4, -4, -.4), (.4, .3, .4), "gun_l"); m.box((-.6, -4.7, -.6), (.6, -3.8, .6), "rubber")
def jr_(m, y, r, z0, z1, mat): jb(m, r, y - r, y + r, z0, z1, mat)
@reg(**G_)
def taser(m):
    """Neutraliseur : coque jaune, cellules bleues, deux électrodes."""
    M_ = "gold"; jb(m, 1.6, 8.1, 11.7, 1.4, 8.8, M_); jb(m, 1.75, 7.9, 11.9, .2, 1.6, "gun"); jb(m, 1.3, 6.8, 8.3, 1, 8.6, "gun"); jb(m, 1.3, 8.3, 11.4, -.7, .4, "gun"); [m.box((min(q * .3, q * 1), 8.9, J(-.7)), (max(q * .3, q * 1), 10.8, J(-1.1)), "led_cyan", glow=True) for q in (-1, 1)]; [m.box((q * .65 - .15, 9.5, J(-1.1)), (q * .65 + .15, 10.2, J(-1.7)), "gun_l") for q in (-1, 1)]
    js(m, 1.6, 8.7, 11.1, 2.4, 8.2, "gun"); [js(m, 1.72, 9.2, 10.6, 2.9 + i * 1.8, 4.1 + i * 1.8, "led_cyan", .1, True) for i in range(3)]; js(m, 1.6, 11, 11.5, 2, 8.4, "black", .06); m.box((-.6, 11.5, J(7.4)), (.6, 12.6, J(2.4)), "gun"); m.box((-.25, 12.5, J(3.4)), (.25, 12.9, J(2.8)), "led_lime", glow=True); js(m, 1.3, 7.1, 7.9, 5, 8, "hazard", .06); pontet(m, 3.4, 6.9, "gold"); poignee(m, 5.6, 1.6, 7.4, 1.2)
@reg(floor=False, hand="show")
def safeline(m):
    """Enrouleur de ligne de vie : tambour jaune, câble tressé, mousqueton."""
    m.cyl(0, 8, 0, 4.6, 1, "gold", "z", 18); 
    for q in (-1, 1): m.cyl(0, 8, q * 1.7, 4.8, .7, "gold", "z", 18); m.torus(0, 8, q * 1.9, 4.6, .3, "char", "z", 20, 5); m.radial(0, lambda i: None) if False else [m.cyl(math.cos(math.radians(60 * i)) * 2.9, 8 + math.sin(math.radians(60 * i)) * 2.9, q * 2, .9, .3, "dark", "z", 10) for i in range(6)]; m.cyl(0, 8, q * 2.2, 1.4, .7, "steel", "z", 10)
    m.cyl(0, 8, 0, 3.9, 2.7, "ribs_w", "z", 18); m.cbox((-1.6, 12, -1.8), (1.6, 14, 1.8), "char", .5); m.sweep(m.path([(-1.2, 13.8, 0), (-1.2, 15.6, 0), (1.2, 15.6, 0), (1.2, 13.8, 0)], .8), .4, "rubber", 6); m.sweep(m.path([(3.6, 9.6, 0), (6, 9, .4), (6.8, 5.6, .4), (6.2, 4, .4)], .8), .32, "orange", 6); m.torus(6.1, 2.3, .4, 1.3, .36, "steel", "z", 14, 6); m.box((6.9, 1.6, .1), (7.8, 3, .7), "orange"); m.cyl(0, 8, 2.6, .6, .3, "led_green", "z", 8, glow=1)
