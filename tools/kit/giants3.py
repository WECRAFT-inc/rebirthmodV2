# ================================================================ salles préfabriquées : ce qui entoure une machine (interrupteurs à cadre, bobines, armoires, baies, soufflerie, couronne)
@reg
def interrupteur_lame():
    """Gros interrupteur d'usine (1 × 2 × 1, au mur) : un cadre de cuivre qu'on abaisse à deux mains. « bras » tourne de 180° quand spin va de 0 à 1."""
    m = Model("interrupteur_lame"); B, C = m.box, m.cbox
    C((-7.6, .6, -8), (7.6, 31.4, -6.2), "iron", 1.2, axis="z"); C((-6.4, 2, -6.2), (6.4, 30, -5), "slate", .8, axis="z"); [B((q * 6.6 - .35, 4, -6.3), (q * 6.6 + .35, 28, -5.9), "amber", faces=("south",)) for q in (-1, 1)]; [m.cyl(x, y, -5.9, .75, .7, "steel", "z", 6) for x in (-6.6, 6.6) for y in (1.9, 30.1)]
    for q in (-1, 1):
        x = q * 4
        for y, c in ((4.4, "copper"), (27, "steel")):      # mâchoires
            C((x - 1.9, y - 2.2, -5), (x + 1.9, y + 2.2, -3.8), "char", .4, axis="z"); [B((x + s_ * 1.15 - .4, y - 1.6, -4), (x + s_ * 1.15 + .4, y + 1.6, -1.6), c) for s_ in (-1, 1)]; m.cyl(x, y, -3.5, .8, .8, "gold" if c == "copper" else "iron", "z", 6)
        C((x - 1.7, 13.8, -5), (x + 1.7, 17.8, -1.4), "char_p", .6); m.cyl(x, 15.8, -2, 1.5, 4.2, "steel", "x", 10); m.cyl(x, 15.8, -2, .8, 4.8, "copper", "x", 8)
        m.cable([(x, 2.4, -4.4), (x + q * 1.6, 1, -4), (x + q * 1.4, -.4, -5.4)], .6, "red" if q < 0 else "amber"); m.cable([(x, 29, -4.4), (x + q * 1.2, 31, -4.6), (x + q * .8, 32.4, -5.6)], .6, "red" if q < 0 else "amber")
    with m.group("bras", (0, 15.8, -2), "x", 180):
        for q in (-1, 1): C((q * 4 - .62, 15.4, -2.7), (q * 4 + .62, 29, -1.3), "copper", .3); C((q * 4 - 1.1, 14.4, -3.1), (q * 4 + 1.1, 17.4, -.9), "gold", .4); C((q * 4 - 1.2, 24.6, -3), (q * 4 + 1.2, 28.4, -1), "rubber", .4)
        C((-5.4, 27.6, -3.2), (5.4, 30.4, -.8), "red", .7, axis="x"); m.cyl(0, 29, -2, 1.55, 7, "rubber", "x", 10); [m.cyl(q * 5.9, 29, -2, 1.1, 1.4, "steel", "x", 8) for q in (-1, 1)]; [B((x - .35, 27.5, -3.3), (x + .35, 30.5, -.7), "amber") for x in (-3.9, 3.9)]
    B((-1.6, 8.4, -5), (1.6, 11.4, -4.7), "amber"); m.face(((-1.3, 8.6, -4.65), (1.3, 8.6, -4.65), (1.3, 11.2, -4.65), (-1.3, 11.2, -4.65)), "t_volt", stretch=True); C((-1.8, 20.4, -5), (1.8, 23.6, -4), "dark", .4, axis="z"); m.cyl(-.9, 22, -3.8, .6, .6, "led_green", "z", 8, glow=1); m.cyl(.9, 22, -3.8, .6, .6, "led_amber", "z", 8, glow=1)
    return m

def _volt(W, H):
    im = Image.new("RGBA", (W, H), h(PAL["amber"])); d = ImageDraw.Draw(im); P = [(.56, .06), (.22, .56), (.46, .56), (.38, .94), (.78, .40), (.52, .40), (.66, .06)]; d.polygon([(x * W, y * H) for x, y in P], fill=(24, 24, 28, 255)); return im
AT.put("t_volt", _volt(32, 32)); dial("dial_a", "amber"); dial("dial_c", "cyan")

@reg
def bobine_tesla():
    """Bobine (1 × 3 × 1) : socle isolé, bobinage de cuivre, tore poli. Les éclairs partent du tore (dessinés par le jeu)."""
    m = Model("bobine_tesla")
    m.lathe([(7.6, 0), (7.8, 1), (7.8, 2.6), (6.4, 3.8)], ["dark", "char", "iron"], 8, (None, "char")); m.lathe([(6, 3.8), (6, 4.4)], "led_cyan", 8, glow=1); m.lathe([(5.6, 4), (5.2, 7), (4, 8.4)], ["steel", "char", "iron"], 12, (None, "char"))
    m.radial(4, lambda i: (m.cbox((-1.1, 2.4, 5.2), (1.1, 9.4, 7.2), "char_p", .5), m.box((-.5, 4, 7.2), (.5, 7.6, 7.35), "led_amber", glow=True, faces=("south",))), .5)
    m.lathe([(2.1, 8), (2.1, 37)], "bone", 8); [m.lathe([(3.9, 8.8 + i * 1.55), (4.25, 9.5 + i * 1.55), (3.9, 10.2 + i * 1.55)], ["copper", "gold"] if i % 4 == 0 else "copper", 12) for i in range(17)]
    m.radial(3, lambda i: m.box((-.45, 7, 4.5), (.45, 36.4, 5.2), "bone")); [m.lathe([(5.2, y), (5.5, y + .7), (5.2, y + 1.4)], "white", 12, ("white", "white")) for y in (8, 21.6, 35.4)]
    m.lathe([(3.2, 36.6), (4.6, 38), (2.6, 39.6)], ["iron", "steel"], 12); m.torus(0, 41.4, 0, 5.4, 2.3, "steel", n=18, m=8); m.lathe([(7.55, 40.9), (7.75, 41.4), (7.55, 41.9)], "led_cyan", 18, glow=1); m.dome(0, 42.4, 0, 3.6, "iron", n=12, steps=3, squash=.7); m.ball(0, 46, 0, 1.4, "led_white", 8, 5, glow=1)
    m.hose([(5.4, 5, 2), (7, 9, 2.6), (6.2, 13, 1.4), (4.6, 14.6, .8)], .9); return m

@reg
def armoire_electrique():
    """Armoire haute tension (1 × 2 × 1) : cadrans, voyants, porte entrouverte sur les barres de cuivre."""
    m = Model("armoire_electrique"); B, C = m.box, m.cbox
    C((-7.8, 0, -7.8), (7.8, 1.8, 6.4), "dark", .6); C((-7.4, 1.8, -7.6), (7.4, 30, 5.4), "char_p", .8, axis="z"); C((-7.8, 29.6, -7.8), (7.8, 32, 6), "iron", .8)
    C((-6.6, 17.4, 5), (6.6, 28.8, 6.4), "iron", .6, axis="z"); [(m.cyl(x, 25.2, 6.5, 1.9, .7, "dark", "z", 12, cap="dial_a" if i != 1 else "dial_c"), m.torus(x, 25.2, 6.8, 1.9, .22, "steel", "z", 12, 4)) for i, x in enumerate((-4.2, 0, 4.2))]
    for i in range(6): m.cyl(-4.8 + i * 1.92, 21.6, 6.6, .55, .5, "led_" + ("green", "green", "amber", "green", "red", "cyan")[i], "z", 8, glow=1)
    [C((-5 + i * 2.6, 18.2, 6.3), (-3.4 + i * 2.6, 20.2, 7), "red" if i == 3 else "steel", .2, axis="z") for i in range(4)]
    # niche ouverte : barres, disjoncteurs
    B((-6, 3.4, 4.6), (6, 16.4, 5.5), "black"); [B((x - .5, 4, 5.4), (x + .5, 15.8, 6.1), "copper") for x in (-4, -1.6, .8)]; [C((x - .95, y, 5.6), (x + .95, y + 1.8, 7), "gold", .2) for x in (-4, -1.6, .8) for y in (6, 11)]; C((2.2, 5, 5.4), (5.4, 14.6, 6.6), "slate", .3, axis="z"); [B((2.8, 5.8 + i * 2.2, 6.6), (4.8, 7 + i * 2.2, 7.1), "black" if i % 2 else "red") for i in range(4)]
    with m.at(-7.1, 0, 5.7, ry=-74): C((0, 3, -.5), (12.6, 16.8, .5), "char_p", .4, axis="z"); B((3.6, 7.4, .5), (9, 12.6, .62), "amber", faces=("south",)); m.face(((4.6, 7.8, .66), (8, 7.8, .66), (8, 12.2, .66), (4.6, 12.2, .66)), "t_volt", stretch=True); m.cyl(11.2, 9.8, .9, .6, .9, "steel", "z", 8)
    [m.cable([(x, 31.6, -3), (x * 1.1, 33.4, -4), (x * 1.2, 34, -7.4)], .8, c) for x, c in ((-4, "red"), (0, "amber"), (4, "cyan"))]; [B((-7.5, 5 + i * 2.6, -5), (7.5, 6 + i * 2.6, 2), "ribs_d") for i in range(8)]; return m

@reg
def baie_memoire():
    """Baie mémoire (1 × 3 × 1), dans le style du noyau : tiroirs blancs à poignée ambre, rampes de voyants, bandeau cyan."""
    m = Model("baie_memoire"); B, C = m.box, m.cbox; r_ = random.Random(3)
    C((-8, 0, -8), (8, 2.4, 6.6), "dark", .6); B((-6.4, 1, 6.6), (6.4, 1.5, 6.75), "amber", faces=("south",)); C((-7.6, 2.4, -7.8), (7.6, 45, 4.6), "iron", .6, axis="z"); [C((q * 6.5 - 1.3, 2.4, 3), (q * 6.5 + 1.3, 45, 6.4), "char_p", .5) for q in (-1, 1)]; C((-8, 44.4, -8), (8, 48, 6.8), "char_p", .8); B((-6, 45.6, 6.8), (6, 46.4, 7), "led_cyan", glow=True, faces=("south",))
    for i in range(7):
        y = 4 + i * 5.7; out = (.0, .0, 1.6, .0, .0, .8, .0)[i]; C((-5, y, 3.4), (5, y + 4.8, 5.6 + out), "white" if i % 3 else "pearl", .4, axis="z"); B((-4.2, y + 2.9, 5.6 + out), (-.6, y + 4.1, 5.72 + out), "dark", faces=("south",)); [B((-3.9 + k_ * .85, y + 3.2, 5.72 + out), (-3.4 + k_ * .85, y + 3.8, 5.84 + out), "led_" + r_.choice(("cyan", "cyan", "green", "amber")), glow=True, faces=("south",)) for k_ in range(4)]
        B((.4, y + 2.7, 5.6 + out), (4.2, y + 4.2, 5.75 + out), "led_blue" if i % 2 else "teal", glow=i % 2 == 1, faces=("south",)); C((-3, y + .7, 5.5 + out), (3, y + 1.7, 6.5 + out), "amber", .3); B((-5.3, y - .55, 4.4), (5.3, y - .2, 5.4), "steel")
    [B((q * 7.6 - .1, 6 + i * 3, -6), (q * 7.6 + .1, 7.6 + i * 3, 2), "ribs_d") for q in (-1, 1) for i in range(12)]; [m.cable([(x, 47.6, -4), (x, 50, -5), (x * 1.2, 50, -7.6)], .7, c) for x, c in ((-4, "cyan"), (-1.4, "red"), (1.4, "amber"), (4, "steel"))]; return m

@reg
def ventilateur_geant():
    """Soufflerie (3 × 3 × 1) : cadre octogonal boulonné, sept pales, moyeu cyan, grille."""
    m = Model("ventilateur_geant"); Y = 24
    m.box((-24, 0, -8), (24, 48, -6.8), "char_p"); m.box((-23.4, .6, -6.8), (23.4, 47.4, -6.6), "dark", faces=("south",))
    for a in range(4):
        with m.at(0, Y, 0, rz=a * 90): m.cbox((-24, 19.8, -7.4), (24, 24, -1), "iron", 1); m.cbox((-10, 18, -7), (10, 20.4, -.2), "steel", .8); m.box((-7, 21.2, -1), (7, 22.4, -.8), "amber" if a % 2 == 0 else "ribs_d", faces=("south",))
        with m.at(0, Y, 0, rz=a * 90 + 45): m.cbox((-9.2, 19.4, -7), (9.2, 23.6, -1.4), "iron", .8, axis="z"); m.cbox((-6, 23, -7), (6, 26.6, -1.8), "iron", .6, axis="z"); m.cbox((-3.4, 26, -7), (3.4, 29.6, -2.2), "iron", .6, axis="z"); m.cbox((-9, 18, -7), (9, 20.4, -.2), "steel", .8); m.cyl(0, 26.6, -1.4, 1.5, 1.2, "steel", "z", 6); m.box((-2.6, 22, -1.4), (2.6, 23.4, -1.15), "led_amber", glow=True, faces=("south",))
    m.tube(0, Y, -4.4, 19, 17.4, 5, "char", "z", 24); m.torus(0, Y, -1.6, 18.2, .6, "led_cyan", "z", 32, 5, glow=1)
    with m.group("pales", (0, Y, -4), "z", 5):
        for i in range(7):
            with m.at(0, Y, -4.2, rz=i * 360 / 7):
                with m.at(0, 3.6, 0, ry=34): m.cbox((-2.6, 0, -.45), (2.6, 7, .45), "steel", .3); m.cbox((-3.7, 6.6, -.4), (3.7, 13.2, .4), "steel_p", .4, axis="z"); m.box((-3.7, 12.4, -.55), (3.7, 13.3, .55), "amber")
        m.lathe if False else None; m.cyl(0, Y, -3.4, 4.2, 4, "iron", "z", 14); m.cyl(0, Y, -1.2, 2.9, 1, "steel", "z", 12); m.cyl(0, Y, -.5, 1.9, .8, "led_cyan", "z", 12, glow=1)
    for a in range(0, 180, 45):
        with m.at(0, Y, 0, rz=a): m.box((-18, -.35, -.9), (18, .35, -.2), "steel")
    [m.torus(0, Y, -.55, r_, .3, "steel", "z", 28, 4) for r_ in (7.4, 12.8)]; return m

@reg
def couronne_atlas():
    """Couronne suspendue (5 × 3 × 5) au-dessus du noyau : anneaux contrarotatifs, tiroirs mémoire, œil tourné vers le bas, bouquets de câbles."""
    m = Model("couronne_atlas"); Z = -32
    with m.at(0, 0, Z):
        m.cbox((-14, 44, -14), (14, 48, 14), "char_p", 2, 1.4); m.lathe([(9, 44), (8, 40), (11, 37), (11, 33), (8, 30)], ["iron", "steel", "char_p", "iron"], 16, (None, None)); m.radial(8, lambda i: m.box((-1.2, 33.6, 10.8), (1.2, 36.4, 11.3), "led_cyan", glow=True, faces=("south",)))
        # œil : lentille à gradins, cône de lumière
        m.lathe([(8, 30), (7.2, 27), (4.6, 25.4)], ["char", "steel"], 16); m.lathe([(6.6, 27.4), (3.2, 25.6)], "amber", 16); m.dome(0, 26.4, 0, 4.4, "led_cyan", n=16, steps=4, up=False, glow=1); m.lathe([(3.4, 24), (9.4, 6)], "plasma_cyan", 16, glow=1, alpha=.14); m.lathe([(1.6, 24), (3.6, 4)], "plasma_cyan", 12, glow=1, alpha=.20)
        for q in range(4):
            with m.at(0, 0, 0, ry=q * 90 + 45): m.cbox((-2, 38, 10), (2, 42, 34), "iron", .8); m.cbox((-2.6, 34, 31), (2.6, 48, 36.4), "char_p", .8); m.box((-1, 36, 36.4), (1, 44, 36.6), "led_amber", glow=True, faces=("south",)); m.sweep(m.path([(0, 42, 12), (0, 46, 18), (0, 45, 26), (0, 42, 32)], 3), 1, "hose_y" if q % 2 else "hose", 6)
        with m.group("grand", (0, 33, 0), "y", .9):
            m.tube(0, 33, 0, 33.4, 30.4, 3.6, "char", "y", 40); m.tube(0, 33, 0, 33.8, 33.2, 1, "led_cyan", "y", 40, glow=1)
            m.radial(12, lambda i: (m.cbox((-4.6, 30.4, 31), (4.6, 35.8, 35.4), "white" if i % 3 else "iron", .6), m.cbox((-2.6, 31.2, 35.2), (2.6, 32.2, 36.4), "amber", .3), m.box((-3.8, 33.4, 35.4), (.2, 34.8, 35.55), "dark", faces=("south",)), m.box((.8, 33.4, 35.4), (3.6, 34.8, 35.55), "led_" + ("cyan", "blue", "green")[i % 3], glow=True, faces=("south",))))
        with m.group("petit", (0, 30, 0), "y", -2.2, bob=.5):
            m.tube(0, 28.4, 0, 21.6, 19.4, 2.6, "steel", "y", 32); m.radial(6, lambda i: (m.cbox((-2.6, 26.4, 19), (2.6, 30.4, 23), "amber", .7), m.box((-1.4, 27.4, 23), (1.4, 29.4, 23.2), "led_white", glow=True, faces=("south",)))); m.radial(18, lambda i: m.box((-.7, 27.6, 21.5), (.7, 29.2, 21.9), "led_cyan" if i % 3 else "led_amber", glow=True, faces=("south",)))
        for i in range(8):                                                               # câbles qui pendent, chacun sa couleur
            a = math.radians(i * 45 + 14); x, z = math.sin(a) * 12.4, math.cos(a) * 12.4; m.cable([(x, 44, z), (x * 1.24, 34, z * 1.24), (x * 1.12, 22 - i % 3 * 4, z * 1.12), (x * .9, 14 - i % 3 * 3, z * .9)], .75, ("cyan", "red", "amber", "steel")[i % 4]); m.cbox((x * .9 - 1, 11 - i % 3 * 3, z * .9 - 1), (x * .9 + 1, 14.4 - i % 3 * 3, z * .9 + 1), "char", .3); m.box((x * .9 - .6, 10.6 - i % 3 * 3, z * .9 - .6), (x * .9 + .6, 11.1 - i % 3 * 3, z * .9 + .6), "led_cyan", glow=True)
    return m
