# ================================================================ laboratoire et médical : blanc clinique, turquoise, rouge
label("t_lab", "LABO", "teal", "#ffffff", 14); label("t_sang", "ANALYSE", "red", "#ffffff", 13); label("t_pharma", "SYNTHÈSE", "teal", "#ffffff", 13); label("t_morgue", "MORGUE", "navy", "#ffffff", 14)
for i in range(1, 5): label(f"n_{i}", f"0{i}", "white", "#22282f", 14, 24, 18)
screen("s_micro", "X400", "cyan", 56, 48, "map"); screen("s_incub", "ÉTUVE", "amber", 72, 26, "graph", "37"); screen("s_essai", "ESSAI", "violet", 40, 48, "hex", "3"); screen("s_blood", "HÉMATO", "red", 72, 48, "graph", "A+"); screen("s_blood0", "PRÊT", "cyan", 72, 48, "text"); screen("s_pharma", "DOSE", "green", 64, 48, "hex", "12"); screen("s_centri", "TOURS", "amber", 64, 40, "graph", "9000"); screen("s_auto", "SCAN", "cyan", 96, 56, "map")
def cell_slide(name):
    im = Image.new("RGBA", (32, 32), h("#dff5ff")); d = ImageDraw.Draw(im); rr = random.Random(2)
    for _ in range(9): x, y, r = rr.randrange(4, 28), rr.randrange(4, 28), rr.randrange(2, 5); d.ellipse([x - r, y - r, x + r, y + r], fill=h("#e77aa0"), outline=h("#a83a66")); d.point((x, y), fill=h("#5a1a3a"))
    AT.put(name, im)
cell_slide("slide")

def pale(m, x, y, z, R, a, mat="steel", axis="y", w=1.):
    """Une pale de ventilateur, inclinée, autour de l'axe donné."""
    with m.at(x, y, z, **m.AX[axis]), m.at(ry=a), m.at(0, 0, R * .55, rz=24): m.box((-w, -.12, -R * .45), (w, .12, R * .42), mat)

def microscope(m, on):
    m.cbox((-5, 0, -5), (5, 1.6, 5), "white", 1.4, .5); m.box((-4, .4, 5), (4, 1.0, 5.1), "teal", faces=("south",)); m.cbox((-3.4, 1.6, -4.6), (3.4, 3, 1), "char", .8, .4)
    m.lathe([(0, 0)] * 2, "steel", 8) if False else None
    # potence courbe, platine, lampe
    m.sweep(m.path([(0, 2, -3), (0, 6, -4.2), (0, 10, -3.6), (0, 12, -1.2)], 1.2), 1.25, "white", 8)
    m.cbox((-3.6, 4.6, -2.6), (3.6, 5.4, 3.6), "dark", .8); m.box((-2.4, 5.4, -.4), (2.4, 5.6, 2.2), "glass", alpha=.5); dec(m, 0, 5.66, .9, 2, 2, "slide", 1 if on else 0, rx=-90); m.cyl(0, 3.6, .9, 1.2, 1.4, "led_white" if on else "steel", n=8, glow=1 if on else 0)
    for q in (-1, 1): m.cyl(q * 3.2, 7.4, -3.6, 1, 1, "teal", "x", 10); m.cyl(q * 3.9, 7.4, -3.6, .6, .8, "steel", "x", 8)
    # tourelle à trois objectifs, tube binoculaire
    m.cbox((-1.9, 10.4, -2.4), (1.9, 13, 2.8), "white", .8, .6); m.cyl(0, 9.8, .9, 1.9, 1, "steel", n=10)
    for a, c in ((0, "teal"), (120, "amber"), (240, "red")):
        with m.group("", (0, 9.4, .9), "y", 1060), m.at(0, 9.4, .9, ry=a): m.cyl(0, -.9, 1, .55, 2, "steel", n=8); m.cyl(0, -1.4, 1, .62, .4, c, n=8)
    for q in (-1, 1):
        with m.at(q * 1.1, 13, 1.4, rx=48): m.cyl(0, 1, 0, .8, 2.6, "char", n=8); m.cyl(0, 2.5, 0, 1, .7, "rubber", n=8)
    scr(m, 5.6, 8.4, 1.6, 4.4, 3.8, "s_micro" if on else "dark", ry=24, rx=-8, glow=on); m.cable([(5.2, 6.8, .4), (5, 3, -1), (3.4, 2.2, -2)], .25, "char")
REG["microscope"] = (lambda m: microscope(m, False), {}); REG["microscope_on"] = (lambda m: microscope(m, True), dict(item=False))

def blood_analyzer(m, on):
    m.cbox((-7, 0, -6.6), (7, 9.4, 4.4), "white_p", 1.4, 1.2, .3); m.cbox((-6.6, .6, 4), (6.6, 4.4, 6.8), "char", .8, .8); m.box((-7.05, 5, -5), (7.05, 5.8, 3.4), "red")
    # carrousel de tubes sous coupole
    m.cyl(-2.6, 5, 5, 3, 1, "steel", n=14)
    for i in range(8):
        with m.group("", (-2.6, 5.4, 5), "y", .35), m.at(-2.6, 5.4, 5.0, ry=i * 45): m.cyl(0, .7, 2.1, .42, 2, "red" if i % 3 else "sand", n=6); m.cyl(0, 1.9, 2.1, .5, .5, ("violet", "red", "teal")[i % 3], n=6)
    m.cyl(-2.6, 6.2, 5, .6, 2.4, "steel", n=8); m.dome(-2.6, 5.4, 5, 3.05, "glass", n=14, steps=3, squash=.95, alpha=.3)
    scr(m, 2.9, 6.9, 4.7, 5.6, 3.8, "s_blood" if on else "s_blood0", rx=-12); m.box((1, 2, 6.8), (5.6, 3.2, 6.95), "dark", faces=("south",)); m.box((1.4, 2.4, 6.9), (4.4, 2.8, 7.2), "steel"); lamp(m, -5.4, 2.4, 6.9, "green" if on else "amber", .45); dec(m, 3.3, 3.8, 6.86, 3, .9, "t_sang")
    # bras d'échantillonnage
    m.cbox((-6.2, 9.2, -4), (-3.8, 11, -1), "char", .5, .4); m.sweep([(-5, 10.6, -2.4), (-5, 10.6, 3.6)], .55, "steel", 6); m.cyl(-5, 9.6, 3.6, .3, 2.6, "steel", n=6); m.cyl(-5, 10.8, 3.6, .8, .9, "red", n=8)
    m.box((1, 9.4, -5), (6, 9.8, 1), "ribs_w"); m.cable([(-6.8, 3, -4), (-7.6, 1.4, -2), (-7, .5, 2)], .25, "char")
REG["blood_analyzer"] = (lambda m: blood_analyzer(m, False), {}); REG["blood_analyzer_on"] = (lambda m: blood_analyzer(m, True), dict(item=False))

def pharma(m, on):
    m.cbox((-7.4, 0, -7), (7.4, 1.4, 7), "dark", 1.4); m.cbox((-7, 1.4, -6.8), (7, 6, 6), "white_p", 1.4, .8); m.cbox((-7, 5.4, -6.8), (7, 15, -3), "white_p", 1.2, 1)
    # chambre de synthèse vitrée : deux bras, pilule en cours
    m.cbox((-4.6, 5.8, -3), (4.6, 6.6, 5), "char", .8); m.box((-4, 6.6, -2.6), (4, 13, 4.4), "glass", faces=("south", "east", "west", "up"), alpha=.22)
    for x in (-4.2, 4.2):
        for z in (-2.4, 4.2): m.box((x - .35, 6.4, z - .35), (x + .35, 13.4, z + .35), "steel")
    m.cbox((-5, 13, -3), (5, 14.2, 5), "teal", .8, .5); m.cyl(0, 7, 1, 1.8, .6, "steel", n=10); m.cyl(0, 7.4, 1, 1.4, .3, "led_green" if on else "teal", n=10, glow=1 if on else 0)
    for q in (-1, 1):
        with m.group("", (q * 3, 12.8, 1), "z", 1000 + 7, q * .25): m.sweep([(q * 3, 12.8, 1), (q * 3, 10.8, 1), (q * 1.2, 9.4, 1)], .4, "white", 6); m.cyl(q * 1.0, 9, 1, .3, 1.2, "steel", n=6); m.cyl(q * 3, 11, 1, .7, .8, "teal", n=8)
    if on:
        with m.group("", (0, 8, 1), "y", 1, .25, .10): m.cyl(0, 8, 1, .5, 1.1, "led_cyan", n=8, glow=1); m.lathe([(1.2, 7.6), (.2, 9)], "led_green", 8, glow=1, alpha=.4)
    # réservoirs d'ingrédients
    for i, c in enumerate(("cyan", "magenta", "amber", "green")):
        x = -5.1 + i * 3.4; m.cyl(x, 16.2, -4.9, 1.15, 3.2, "plasma_" + (c if c != "amber" else "orange"), n=10, glow=1 if on else 0); m.cyl(x, 16.2, -4.9, 1.3, 3.4, "glass", n=10, alpha=.25); m.cyl(x, 18.1, -4.9, 1.4, .6, "white", n=10); m.cyl(x, 14.7, -4.9, 1.45, .7, "steel", n=10); m.cable([(x, 18.3, -4.9), (x * .85, 17.4, -2.8), (x * .7, 14.2, -1.4)], .2, ("cyan", "rasp", "amber", "green")[i])
    m.cbox((-6.2, 1.8, 5.4), (0, 5, 7), "char", .5, .5); m.box((-5.4, 2.4, 7), (-.8, 3.6, 7.1), "dark", faces=("south",)); m.box((-5, 2.7, 7), (-1.2, 3.0, 7.5), "steel"); scr(m, 3.4, 3.7, 6.8, 4.8, 3.4, "s_pharma", glow=True); dec(m, -3.1, 4.4, 7.06, 3.6, 1, "t_pharma")
def incubator(m, on):
    """Étuve à porte vitrée : trois plateaux de boîtes de Petri, ventilateur en haut, afficheur de température."""
    m.cbox((-7, 0, -6.6), (7, 1.4, 6), "dark", 1.2); m.cbox((-6.8, 1.2, -6.6), (6.8, 14.6, -.6), "white_p", 1.4, .8); m.box((-5.4, 2.4, -.6), (5.4, 11.4, -.5), "led_amber" if on else "dark", glow=on, faces=("south",))
    [m.box(a, b, "white_p") for a, b in (((-6.8, 1.2, -.6), (-5.4, 14.6, 4.4)), ((5.4, 1.2, -.6), (6.8, 14.6, 4.4)), ((-5.4, 11.4, -.6), (5.4, 14.6, 4.4)), ((-5.4, 1.2, -.6), (5.4, 2.6, 4.4)))]
    for i, y in enumerate((3.4, 6.2, 9)):
        m.box((-5.4, y - .3, -.4), (5.4, y, 4.2), "steel")
        for q in range(3): m.cyl(-3.5 + q * 3.5, y + .4, 2, 1.45, .8, "white", n=10); m.cyl(-3.5 + q * 3.5, y + .86, 2, 1.2, .14, ("teal", "amber", "rasp", "green", "violet", "sand", "teal", "red", "green")[i * 3 + q], n=10)
    m.box((-5.4, 2.4, 4.6), (5.4, 11.4, 5), "glass", faces=("south",), alpha=.25); [m.box(a, b, "char") for a, b in (((-6, 1.8, 4.4), (-5.2, 12, 5.4)), ((5.2, 1.8, 4.4), (6, 12, 5.4)), ((-6, 11.2, 4.4), (6, 12, 5.4)), ((-6, 1.8, 4.4), (6, 2.6, 5.4)))]
    m.cyl(5.6, 7, 5.9, .45, 4.4, "steel", n=8); [m.box((5.2, y, 5.2), (6, y + .8, 6), "teal") for y in (4.8, 8.4)]
    scr(m, -2.4, 13.2, 4.9, 5, 1.7, "s_incub" if on else "s_blood0", d=.8, lip=.35); [knob(m, 2.6 + q * 2, 13.2, 4.7, .7, ("amber", "steel")[q]) for q in range(2)]
    m.cbox((-4, 14.4, -5), (4, 15.4, 2.6), "char", .8); m.torus(0, 15.6, -1.2, 2.9, .3, "steel", n=14)
    with m.group("", (0, 15.5, -1.2), "y", 2.4): m.cyl(0, 15.5, -1.2, .8, .6, "teal", n=8); [pale(m, 0, 15.5, -1.2, 2.6, a) for a in range(0, 360, 72)]
    [m.box((q * 6.9 - .2, 3, -4), (q * 6.9 + .2, 11, 1.6), "ribs_w") for q in (-1, 1)]
REG["incubator"] = (lambda m: incubator(m, False), {}); REG["incubator_on"] = (lambda m: incubator(m, True), dict(item=False))
def assay_bench(m, on):
    """Banc d'essais : portique à trois pipettes au-dessus d'une plaque à puits, six flacons d'agents en couleur."""
    C6 = ("blue", "green", "amber", "red", "violet", "pearl")
    m.cbox((-7.8, 0, -6.8), (7.8, 1.2, 6.8), "dark", 1.2); m.cbox((-7.4, 1, -6.6), (7.4, 4.6, 6.4), "white_p", 1, .8); m.box((-7.45, 2.4, -5.4), (7.45, 3.1, 5.4), "teal")
    m.cbox((-4.6, 4.6, -1), (4.6, 5.4, 5), "char", .5)
    for i in range(6):
        for j in range(3): m.cyl(-3.4 + i * 1.36, 5.55, .4 + j * 1.6, .5, .4, C6[(i + j * 2) % 6] if on or (i + j) % 3 == 0 else "steel", n=6, glow=1 if on and (i * 3 + j) % 5 == 0 else 0)
    [m.cbox((q * 6.6 - .8, 4.4, -.6), (q * 6.6 + .8, 13.4, 1.4), "steel", .3) for q in (-1, 1)]; m.cbox((-7.4, 12, -1), (7.4, 13.8, 1.8), "white_p", .5, axis="z"); m.box((-6.4, 12.4, 1.8), (6.4, 13.2, 2), "hazard")
    x0 = 1.4 if on else -1.2; m.cbox((x0 - 2.4, 11, -.4), (x0 + 2.4, 13, 2.8), "char", .4)
    for q in range(3):
        with m.group("", (x0 - 1.4 + q * 1.4, 10, 1.4), "y", 0, (.9, -.7, .6)[q]): m.cyl(x0 - 1.4 + q * 1.4, 10.2, 1.4, .4, 2, "white", n=6); m.cyl(x0 - 1.4 + q * 1.4, 8.6, 1.4, .2, 1.6, C6[q], n=5)
    m.cbox((-7, 4.6, -6.2), (7, 6, -2.6), "steel", .4)
    for i, c in enumerate(C6): x = -5.6 + i * 2.24; m.cyl(x, 7.4, -4.4, .85, 3, "glass", n=8, alpha=.35); m.cyl(x, 7, -4.4, .7, 2.1, c, n=8, glow=1 if on else 0); m.cyl(x, 9.2, -4.4, .6, .8, "char", n=8); m.hose([(x, 9.6, -4.4), (x * .8, 11.4, -4), (x * .5, 12.4, -1.6)], .28, "hose_s", collar="steel")
    scr(m, 5.6, 7, 5.6, 2.8, 3.4, "s_essai" if on else "s_blood0", rx=-16, d=.8, lip=.4); [m.box((-6.8 + q * 1.3, 4.6, 5.2), (-5.9 + q * 1.3, 5.1, 6), ("red", "green", "amber")[q]) for q in range(3)]
REG["assay_bench"] = (lambda m: assay_bench(m, False), {}); REG["assay_bench_on"] = (lambda m: assay_bench(m, True), dict(item=False))
REG["pharma_synthesizer"] = (lambda m: pharma(m, False), {}); REG["pharma_synthesizer_on"] = (lambda m: pharma(m, True), dict(item=False))

@reg()
def centrifuge(m):
    m.cbox((-7.6, 0, -7.4), (7.6, 1.4, 7.2), "dark", 1.6); m.cbox((-7.2, 1.2, -7.2), (7.2, 8.4, 6.6), "white_p", 1.6, 1.2)
    with m.at(0, 8.4, -.6):
        m.lathe([(6.6, -.4), (6.6, .8), (5.9, 1.6)], ["amber", "steel"], 18); m.lathe([(5.6, 1.6), (5.6, .2), (.1, .1)], "dark", 18)
        for i in range(8):
            with m.group("", (0, 1.2, 0), "y", 5), m.at(ry=i * 45):
                with m.at(0, 1.2, 3.4, rx=-38): m.cyl(0, 0, 0, .75, 2.6, "steel" if i % 2 else "white", n=8); m.cyl(0, 1.4, 0, .85, .5, "amber" if i % 2 else "red", n=8)
        m.cyl(0, 1.4, 0, 1.5, 1.8, "steel", n=10, cap="flange"); m.lathe([(6.2, 1.7), (6, 3.2), (4.6, 4.8), (2, 5.7), (.1, 5.9)], "glass", 18, alpha=.26); m.cyl(0, 6.2, 0, 1, .8, "amber", n=10)
        m.torus(0, 1.8, 0, 6.2, .35, "steel", n=18, m=5); m.cbox((-2, .4, -8), (2, 2.8, -5.8), "char", .6, .4)
    with m.at(0, 4.2, 6.7, rx=-6): m.cbox((-6, -2.6, -.6), (6, 2.6, .5), "char", .6, axis="z"); m.face(((-5.2, -1.8, .56), (.4, -1.8, .56), (.4, 1.9, .56), (-5.2, 1.9, .56)), "s_centri", 1, stretch=True); m.face(((1.4, -1.4, .56), (3.2, -1.4, .56), (3.2, .4, .56), (1.4, .4, .56)), "dial", stretch=True); lamp(m, 4.6, -.6, .5, "green", .5); lamp(m, 4.6, 1, .5, "amber", .5); m.box((1.4, 1, .5), (3.4, 1.5, .9), "red")
    for q in (-1, 1): m.box((q * 7.2, 2.4, -5), (q * 7.4, 6.6, 3.6), "ribs", faces=("east" if q > 0 else "west",))

@reg()
def morgue(m):
    m.cbox((-8, 0, -8), (8, 16, 6.2), "steel_p", .3, axis="z")
    m.box((-8, 0, 6), (8, 1, 7.4), "dark"); m.box((-8, 15, 6), (8, 16, 7.4), "white"); m.box((-.5, 1, 6), (.5, 15, 7.2), "steel"); m.box((-7.8, 7.5, 6), (7.8, 8.5, 7.2), "steel"); m.box((-7.6, 15.2, 7.4), (7.6, 15.7, 7.5), "led_cyan", glow=True, faces=("south",))
    for i, (x, y) in enumerate(((-4.15, 11.7), (4.15, 11.7), (-4.15, 4.3), (4.15, 4.3))):
        m.cbox((x - 3.5, y - 3, 5.8), (x + 3.5, y + 3, 7.7), "pearl", .7, axis="z"); m.cbox((x - 2.9, y - 2.4, 7.4), (x + 2.9, y + 2.4, 8.0), "white", .6, axis="z"); m.sweep([(x - 1.6, y - .8, 8), (x - 1.6, y - .8, 8.7), (x + 1.6, y - .8, 8.7), (x + 1.6, y - .8, 8)], .3, "steel", 6)
        dec(m, x - 1.3, y + 1.2, 8.04, 2.2, 1.5, f"n_{i + 1}"); lamp(m, x + 1.9, y + 1.2, 8, "red" if i == 1 else "green", .35); m.box((x - 3.3, y + 2.6, 7.4), (x - 2.6, y + 3.1, 8.1), "steel"); m.box((x - 3.3, y - 3.1, 7.4), (x - 2.6, y - 2.6, 8.1), "steel")

def autopsy(m, part, body):
    """Table en inox à rigoles, sur colonne ; la tête est du côté +z… la moitié « pied » prolonge vers l'arrière."""
    q = 1 if part == "head" else -1
    m.cbox((-7.6, 12, -8), (7.6, 13.4, 8), "steel", .1, axis="z"); m.box((-7.9, 13, -8), (-6.9, 14.6, 8), "steel"); m.box((6.9, 13, -8), (7.9, 14.6, 8), "steel"); z = 7 * q; m.box((-7.9, 13, z - .9 + .4 * q), (7.9, 14.6, z + .9 + .1 * q), "steel"); m.box((-6.9, 13.4, -8), (6.9, 13.5, 8), "pearl", faces=("up",))
    for i in range(4): zz = -6 + i * 4; m.box((-6, 13.5, zz), (6, 13.62, zz + .5), "iron", faces=("up",))
    m.box((-7.95, 13.2, -8), (-7.9, 13.8, 8), "teal", faces=("west",)); m.box((7.9, 13.2, -8), (7.95, 13.8, 8), "teal", faces=("east",))
    m.cbox((-3, 0, -3 - q), (3, 1.4, 3 - q), "dark", 1, .5); m.lathe_ = 0; m.cbox((-2, 1.4, -2 - q), (2, 12, 2 - q), "white_p", .8); m.cbox((-2.6, 6, -2.6 - q), (2.6, 7.4, 2.6 - q), "teal", .8)
    if part == "head":
        # lampe scialytique sur bras, écran, évier
        m.sweep(m.path([(-7, 13, -5), (-7.4, 20, -5), (-5, 24, -4), (0, 24.6, -1)], 2), .5, "white", 6); m.cyl(0, 24, -1, 3.6, 1.2, "white", n=12); m.cyl(0, 23.3, -1, 3, .3, "lamp", n=12, glow=1); m.radial(1, lambda i: None)
        scr(m, 5.6, 18.6, -5.6, 7, 4.4, "s_auto", ry=-26, rx=-6); m.sweep([(6, 14, -6.4), (6, 17, -6.4)], .45, "steel", 6); m.cbox((-5, 13.4, 3.6), (5, 14.4, 6.4), "dark", .8) if not body else None
    else:
        m.cyl(0, 10.8, 5 * q, .8, 2.6, "steel", n=8); m.pipe([(0, 10, 5 * q), (0, 4, 5 * q), (0, 3, 0)], .6, "steel", 1.4, 8, flanges=False); m.box((-6, 7.4, -3), (-2.4, 11.6, 3), "char_p"); [m.box((-6.1, 8 + i * 1.9, -1), (-6, 8.5 + i * 1.9, 1), "steel") for i in range(2)]
    if body:
        if part == "head": m.cbox((-2, 13.6, 2), (2, 16.6, 6), "white", 1.2, 1.2); m.cbox((-4.4, 13.6, -8), (4.4, 16.4, 2.4), "white", 1.6, 1.2)
        else: m.cbox((-3.9, 13.6, -4.4), (3.9, 16, 8), "white", 1.6, 1.2); m.cbox((-2.8, 13.6, -6.4), (2.8, 17, -4), "white", 1, 1); m.box((1.6, 15.2, -6.5), (3.2, 16.6, -6.4), "amber")
for p in ("head", "foot"):
    for b in (0, 1): REG[f"autopsy_table_{p}" + ("_occupied" if b else "")] = ((lambda p, b: lambda m: autopsy(m, p, b))(p, b), dict(item=False))
@reg("autopsy_table")
def autopsy_item(m):
    with m.at(0, 0, 6): autopsy(m, "head", 0)
    with m.at(0, 0, -10): autopsy(m, "foot", 0)
