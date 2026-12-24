# ================================================================ armes (canon vers +z ; cotes en z « Java » : J(z) = 8 − z, pour garder prise en main et visée)
G_ = dict(floor=False, hand="aim", keep=True)
J = lambda z: 8 - z
def jb(m, x, y0, y1, z0, z1, mat, q=.3, w=None):
    """Pièce centrée : demi-largeur x, de y0 à y1, de z0 à z1 (z Java, l'avant est négatif)."""
    m.cbox((-x, y0, J(z1)), (x, y1, J(z0)), mat, q, axis="z")
def jr(m, y, r, z0, z1, mat, n=10, x=0, **kw): m.cyl(x, y, J((z0 + z1) / 2), r, z1 - z0, mat, "z", n, **kw)
def rail_(m, y, z0, z1):
    m.box((-.55, y, J(z1)), (.55, y + .25, J(z0)), "char"); z = z0
    while z < z1 - .3: m.box((-.75, y + .2, J(z + .55)), (.75, y + .55, J(z)), "iron"); z += 1.0
def poignee(m, z, y0, y1, w=.95, c="rubber", trig=None):
    with m.at(0, y1, J(z + 1.3), rx=20): m.cbox((-w, y0 - y1, -1.35), (w, .4, 1.35), c, .55); m.cbox((-w * 1.12, y0 - y1 - .4, -1.5), (w * 1.12, y0 - y1 + .4, 1.5), "char", .3); [m.box((-w - .06, y0 - y1 + 1 + i * .9, -.8), (w + .06, y0 - y1 + 1.4 + i * .9, .8), "dark") for i in range(4)]
def pontet(m, z, y, c="orange"):
    m.sweep(m.path([(0, y + .1, J(z - 1.0)), (0, y - 1.7, J(z - .7)), (0, y - 1.8, J(z + 1.6)), (0, y - .2, J(z + 2))], .8), .2, "char", 5); m.sweep([(0, y + .1, J(z + .4)), (0, y - .7, J(z + .2)), (0, y - 1.4, J(z + .5))], .24, c, 5)
def chargeur(m, z, y0, y1, c="char", n=4, L=1.1, tilt=-18):
    with m.at(0, y1, J(z), rx=tilt): m.cbox((-.75, y0 - y1, -L), (.75, .6, L), c, .3); [m.box((-.8, y0 - y1 + .8 + i * 1.1, -L + .35), (.8, y0 - y1 + 1.1 + i * 1.1, L - .35), "dark") for i in range(n)]; m.cbox((-.88, y0 - y1 - .3, -L - .15), (.88, y0 - y1 + .4, L + .15), "iron", .2); m.box((-.82, y1 - y0 - 1.6 - (y1 - y0), -.3), (.82, -.9, .3), "led_amber", glow=True)
def viseur(m, y, z0, z1, g="red"):
    jb(m, .9, y, y + .5, z0, z1, "char", .2); [m.box((q * .9 - .16, y + .4, J(z1)), (q * .9 + .16, y + 1.9, J(z0)), "char") for q in (-1, 1)]; m.box((-1.06, y + 1.8, J(z1)), (1.06, y + 2.1, J(z0)), "char"); m.box((-.75, y + .5, J(z0 + .5)), (.75, y + 1.8, J(z0 + .4)), "glass", alpha=.35); m.box((-.12, y + 1.05, J(z0 + .62)), (.12, y + 1.3, J(z0 + .55)), "led_" + g, glow=True)
def fentes(m, x, y0, y1, z0, z1, n, c="black"): [m.box((-x - .05, y0, J(z0 + (i + .75) * (z1 - z0) / n)), (x + .05, y1, J(z0 + (i + .25) * (z1 - z0) / n)), c) for i in range(n)]

@reg(**G_)
def p9(m):
    jb(m, 1.05, 8.6, 11.2, -.35, 9.2, "steel", .45); jb(m, .95, 6.9, 8.8, .2, 9, "char", .35); jb(m, .8, 6.3, 7, .4, 3.4, "dark", .2); jr(m, 9.7, .5, -.7, .2, "black"); m.torus(0, 9.7, J(-.38), .62, .12, "iron", "z", 10, 4); fentes(m, 1.05, 9.2, 10.7, 6.2, 8.8, 5); fentes(m, 1.05, 9.6, 10.6, .4, 2, 3); m.box((1.0, 9.5, J(5.4)), (1.1, 10.7, J(3.2)), "black"); m.box((-1.1, 8.75, J(8.6)), (1.1, 9.0, J(2)), "led_orange", glow=True)
    m.box((-.18, 11.2, J(.9)), (.18, 11.75, J(.4)), "char"); m.box((-.1, 11.5, J(.98)), (.1, 11.7, J(.9)), "led_green", glow=True); [m.box((q * .45 - .2, 11.2, J(8.6)), (q * .45 + .2, 11.8, J(7.9)), "char") for q in (-1, 1)]; m.cbox((-.35, 9.4, J(9.8)), (.35, 10.6, J(9.1)), "iron", .15); m.cyl(0, 6.6, J(.35), .3, .2, "led_red", "z", 8, glow=1); pontet(m, 3.4, 7); poignee(m, 6, 1.4, 7.4)
@reg(**G_)
def vigile(m):
    jb(m, 1.05, 8.4, 11.6, 1, 12.5, "white_p", .5); jb(m, .98, 8.2, 11.1, -2, 1.2, "char", .4); jr(m, 9.7, .55, -2.8, -1.8, "iron"); jr(m, 9.7, .32, -2.86, -2.7, "black", 8); fentes(m, .98, 8.9, 10.5, -1.8, .8, 3, "led_blue" if False else "black"); m.box((-1.1, 10.5, J(10)), (1.1, 10.9, J(2)), "blue"); m.box((1.0, 9, J(7.4)), (1.1, 10.2, J(5)), "black"); m.box((-1.1, 8.9, J(11.6)), (1.1, 9.15, J(8.6)), "led_cyan", glow=True); rail_(m, 11.6, 1.2, 12); viseur(m, 12.1, 5, 8.6)
    chargeur(m, 4, 3.4, 8.5); pontet(m, 6.4, 8.5, "blue"); poignee(m, 8.6, 3.6, 8.6); [m.sweep([(0, y, J(12.4)), (0, y, J(17.2))], .35, "steel", 8) for y in (10.7, 8.9)]; m.cbox((-.8, 7.8, J(17.9)), (.8, 11.8, J(17)), "rubber", .35); m.cbox((-.6, 8.4, J(14.4)), (.6, 11.2, J(13.6)), "char", .25); m.cyl(-1.25, 10.6, J(9.7), .25, .5, "steel", "x", 8); m.cbox((-.45, 6, J(-.6)), (.45, 8.4, J(-1.6)), "rubber", .25)
@reg(**G_)
def ar7(m):
    jb(m, 1.05, 9.3, 12, 3, 13, "sand", .45); jb(m, .95, 7.7, 9.5, 4.5, 12.5, "iron", .35); jb(m, 1.12, 8.5, 11.8, -6.5, 3.1, "sand", .6); fentes(m, 1.12, 9.6, 10.9, -6, 2.4, 6); m.box((-1.18, 8.85, J(1)), (1.18, 9.2, J(-5.6)), "led_orange", glow=True); jr(m, 10.2, .42, -12.2, -6.4, "steel"); jr(m, 10.2, .72, -13.8, -11.8, "char", 8); fentes(m, .72, 9.9, 10.5, -13.6, -12, 3); jr(m, 10.2, .34, -13.86, -13.7, "black", 8); jb(m, .5, 10.4, 11.5, -8, -6.6, "iron", .2)
    rail_(m, 12, -6, 13); viseur(m, 12.5, 4, 8.2); m.box((1.0, 10, J(9)), (1.1, 11.4, J(5.6)), "black"); m.cyl(.8, 10.7, J(7.3), .32, 3, "steel", "z", 8); m.cbox((1.0, 10.1, J(11.6)), (1.5, 10.8, J(10)), "char", .15); chargeur(m, 7, 2.4, 7.8, L=1.2); pontet(m, 9.2, 7.8); poignee(m, 11.2, 2.8, 8)
    jr(m, 10.9, .65, 12.8, 17, "iron"); m.cbox((-.95, 9, J(22.6)), (.95, 11.6, J(15.4)), "sand", .5, axis="z"); m.cbox((-.85, 6.9, J(22.6)), (.85, 9.4, J(18.6)), "sand", .5); m.sweep([(0, 9.2, J(15.6)), (0, 7.4, J(18.8))], .4, "char", 6); m.cbox((-1, 6.5, J(24.2)), (1, 11.9, J(22.3)), "rubber", .4); m.box((-1, 9.6, J(21.6)), (1, 10.4, J(18.4)), "dark"); m.cbox((-.7, 11.4, J(21)), (.7, 12.1, J(16.4)), "char", .25)
@reg(**G_)
def breacher(m):
    jb(m, 1.05, 8.4, 11.4, 3, 12.2, "iron", .5); jr(m, 10.6, .62, -13, 3.2, "steel", 12); jr(m, 9, .52, -9.4, 3.2, "char", 10); jr(m, 9, .62, -9.9, -9.2, "gold", 10); jr(m, 10.6, .78, -13.2, -11.8, "char", 12); jr(m, 10.6, .45, -13.26, -13.1, "black", 10); m.cbox((-.75, 8.4, J(-10.6)), (.75, 11.4, J(-11.4)), "iron", .3, axis="z")
    [m.cbox((-1.12, 8, J(-6.1 + i * 1.05)), (1.12, 9.9, J(-7 + i * 1.05)), "olive" if "olive" in PAL else "green", .4, axis="z") for i in range(6)]; m.box((-.2, 11.2, J(-12)), (.2, 11.8, J(-12.6)), "led_orange", glow=True); m.box((-1.1, 10.4, J(3.4)), (-1.02, 10.9, J(11.6)), "red") if False else None
    m.cbox((1.0, 8.6, J(10.4)), (1.4, 10.4, J(3.6)), "char", .2); [(m.cyl(1.65, 9.5, J(4.6 + i * 1.6), .55, 1.9, "red", n=10), m.cyl(1.65, 8.6, J(4.6 + i * 1.6), .58, .4, "gold", n=10)) for i in range(4)]; m.box((-1.1, 9.4, J(8)), (-1.02, 10.6, J(4.6)), "black"); m.box((-1.1, 8.8, J(11.6)), (-1.02, 9.05, J(4)), "led_red", glow=True); rail_(m, 11.4, 4, 11.4); pontet(m, 8, 8.4, "red"); poignee(m, 10, 3.6, 8.2)
    m.sweep([(0, 9.8, J(12)), (0, 9.2, J(15))], .7, "iron", 8); m.cbox((-.92, 6, J(21.6)), (.92, 10.7, J(14.4)), "char", .7); m.cbox((-.98, 8.6, J(20.6)), (.98, 9.4, J(15.6)), "red", .1); m.cbox((-1, 5.6, J(22.8)), (1, 11, J(21.2)), "rubber", .4)
@reg(**G_)
def horizon(m):
    jb(m, 1.05, 8.9, 11.4, 4, 15, "iron", .45); jb(m, 1.02, 7.7, 10.2, -6, 4.2, "char", .5); fentes(m, 1.02, 8.5, 9.6, -5.6, 3.6, 7); m.box((-1.08, 8, J(3)), (1.08, 8.2, J(-5)), "led_violet", glow=True); jr(m, 9.95, .42, -14.6, -5.8, "steel"); [m.torus(0, 9.95, J(z), .5, .14, "char", "z", 10, 4) for z in (-7, -8, -9, -10)]; jb(m, .72, 9.2, 10.7, -16, -14.3, "char", .3); fentes(m, .72, 9.5, 10.4, -15.8, -14.5, 3); jr(m, 9.95, .32, -16.06, -15.9, "black", 8); rail_(m, 11.4, 3, 14.6)
    jr(m, 13.4, .8, 5, 13, "char", 14); jr(m, 13.4, 1.2, 3, 5.4, "char", 14); jr(m, 13.4, .98, 2.92, 3.05, "led_cyan", 14, glow=1); jr(m, 13.4, 1.05, 12.6, 14.6, "char", 14); m.torus(0, 13.4, J(5.3), 1.2, .14, "violet", "z", 16, 4); [jb(m, .95, 11.9, 13.9, z, z + .8, "steel", .3) for z in (6, 11.2)]; m.cyl(0, 14.6, J(8.9), .5, 1.1, "steel", n=10); m.cyl(1.4, 13.4, J(8.9), .5, 1.6, "steel", "x", 10)
    m.sweep([(1, 10.6, J(12.4)), (2, 10.4, J(12.4)), (2.5, 9.9, J(12.6))], .22, "steel", 6); m.ball(2.6, 9.8, J(12.6), .5, "char", 8, 4); jb(m, .8, 6.5, 9, 9, 11.4, "char", .25); pontet(m, 12, 9, "violet"); poignee(m, 14, 4.6, 9)
    m.cbox((-.9, 8.6, J(28.8)), (.9, 11.2, J(15)), "white_p", .6, axis="z"); m.cbox((-.85, 6.5, J(28.8)), (.85, 9, J(22.4)), "white", .6); m.cbox((-.8, 11.1, J(23.4)), (.8, 12.1, J(17.4)), "rubber", .35); m.cbox((-1, 6.1, J(30.4)), (1, 11.7, J(28.4)), "rubber", .4); m.box((-.95, 9.6, J(27.6)), (.95, 10.1, J(17.6)), "violet")
    [m.sweep([(q * .8, 7.8, J(-4.9)), (q * 1.1, 6.4, J(-4.2)), (q * 1.5, 3.8, J(-2.8))], .24, "steel", 6) for q in (-1, 1)]; [m.ball(q * 1.5, 3.8, J(-2.8), .38, "rubber", 7, 4) for q in (-1, 1)]
@reg(**G_)
def taser(m):
    jb(m, 1.25, 8.1, 11.7, 0, 8.8, "gold", .7); jb(m, .95, 6.9, 8.3, 1, 8.4, "char", .35); jb(m, .95, 8.5, 11.2, -.9, .4, "char", .35); [m.box((q * .45 - .22, 9.1, J(-.9)), (q * .45 + .22, 10.6, J(-1.0)), "led_cyan", glow=True) for q in (-1, 1)]; [m.cbox((-1.38, 7.9, J(z + .45)), (1.38, 11.9, J(z)), "char", .7, axis="z") for z in (.5, 1.6)]
    for q in (-1, 1): m.box((min(q * 1.2, q * 1.3), 8.9, J(8)), (max(q * 1.2, q * 1.3), 10.9, J(2.6)), "dark"); [m.box((min(q * 1.28, q * 1.36), 9.2, J(4.2 + i * 1.8)), (max(q * 1.28, q * 1.36), 10.6, J(3 + i * 1.8)), "led_cyan", glow=True) for i in range(3)]
    m.cbox((-.35, 11.5, J(7.2)), (.35, 12.5, J(2.4)), "char", .2); m.box((-.12, 12.4, J(3.2)), (.12, 12.7, J(2.8)), "led_green", glow=True); pontet(m, 3.2, 7, "gold"); poignee(m, 5.6, 1.6, 7.4)
@reg(floor=False, hand="show")
def safeline(m):
    """Enrouleur de ligne de vie : tambour jaune, câble tressé, mousqueton."""
    m.cyl(0, 8, 0, 4.6, 1, "gold", "z", 18); 
    for q in (-1, 1): m.cyl(0, 8, q * 1.7, 4.8, .7, "gold", "z", 18); m.torus(0, 8, q * 1.9, 4.6, .3, "char", "z", 20, 5); m.radial(0, lambda i: None) if False else [m.cyl(math.cos(math.radians(60 * i)) * 2.9, 8 + math.sin(math.radians(60 * i)) * 2.9, q * 2, .9, .3, "dark", "z", 10) for i in range(6)]; m.cyl(0, 8, q * 2.2, 1.4, .7, "steel", "z", 10)
    m.cyl(0, 8, 0, 3.9, 2.7, "ribs_w", "z", 18); m.cbox((-1.6, 12, -1.8), (1.6, 14, 1.8), "char", .5); m.sweep(m.path([(-1.2, 13.8, 0), (-1.2, 15.6, 0), (1.2, 15.6, 0), (1.2, 13.8, 0)], .8), .4, "rubber", 6); m.sweep(m.path([(3.6, 9.6, 0), (6, 9, .4), (6.8, 5.6, .4), (6.2, 4, .4)], .8), .32, "orange", 6); m.torus(6.1, 2.3, .4, 1.3, .36, "steel", "z", 14, 6); m.box((6.9, 1.6, .1), (7.8, 3, .7), "orange"); m.cyl(0, 8, 2.6, .6, .3, "led_green", "z", 8, glow=1)
