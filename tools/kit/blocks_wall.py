# ================================================================ appareils muraux (dos à z = −8)
W = dict(floor=False)
fan("fan_w", 9, "char", "steel", 48); fan("fan_c", 9, "char", "cyan", 48); label("w_feu", "FEU", "red", "#ffffff", 14); label("w_ext", "EXTINCTION", "red", "#ffffff", 13); label("w_sas", "SAS", "char", "#e8b524", 13); label("w_therm", "THERMITE", "char", "#ffb35c", 13)
label("w_piece", "PIÈCE", "char", "#8fe9ff", 13); label("w_pont", "PONT", "char", "#ffc45c", 13); label("w_lum", "LUM", "char", "#e9eef2", 13); label("w_chaud", "CHAUFFAGE", "char", "#ff9a4a", 13); label("w_froid", "CLIMAT.", "char", "#7ce8ff", 13); label("w_fe", "FE  ⇄  RÉSEAU", "char", "#8dffb0", 13); label("w_mic", "PONT 01", "char", "#e9eef2", 13)
screen("w_card", "ACCÈS", "green", 48, 40, "hex"); screen("w_card0", "LIBRE", "amber", 48, 40, "text"); screen("w_sasS", "SAS", "cyan", 64, 48, "bars", None); screen("w_feS", "FLUX", "green", 64, 48, "graph")
for n_, g_, t_ in ((0, "green", "ACTIF"), (1, "red", "SAUTÉ"), (2, "amber", "COUPÉ")): screen(f"w_pw{n_}", t_, g_, 72, 40, "bars" if n_ == 0 else "text")
dial("d_red", "red"); dial("d_cy", "cyan"); dial("d_am", "amber")
def plate(m, a, b, mat="dark", bolt=True, z=-8, th=.8, q=.9):
    m.cbox((*a, z), (*b, z + th), mat, q, axis="z")
    if bolt: [m.cyl(x, y, z + th, .42, .4, "steel", "z", 6) for x in (a[0] + 1.1, b[0] - 1.1) for y in (a[1] + 1.1, b[1] - 1.1)]
def arc_(cx, cy, z, r, a0, a1, n=6): return [(cx + math.cos(math.radians(a0 + (a1 - a0) * i / n)) * r, cy + math.sin(math.radians(a0 + (a1 - a0) * i / n)) * r, z) for i in range(n + 1)]

@reg(**W)
def camera(m):
    plate(m, (-3, 5), (3, 11.4), "char"); m.cyl(0, 8.6, -6.6, 1.5, 1.6, "steel", "z", 10); m.sweep([(0, 8.6, -6), (0, 9, -4), (0, 9.4, -2.6)], .8, "iron", 8); m.ball(0, 9.4, -2.4, 1.25, "steel", 10, 5)
    with m.group("", (0, 9.4, -2.4), "y", 1026), m.at(0, 7.6, 0, rx=7):
        m.cbox((-2.8, -1.9, -3.4), (2.8, 1.9, 3.2), "white", .9, .9, axis="z"); m.cbox((-3.3, 1.7, -3.8), (3.3, 2.5, 5), "white_p", .5, .4); m.box((-2.85, -.4, -2.6), (2.85, .2, 2.4), "teal")
        m.cyl(0, 0, 3.6, 1.75, 1.2, "char", "z", 12); m.cyl(0, 0, 4.5, 1.45, .8, "dark", "z", 12); m.dome(0, 0, 4.6, 1.15, "led_blue", "z", 10, 2, .5, glow=1); m.radial(6, lambda i: None); [m.c(math.cos(t) * 2.0, math.sin(t) * 1.45, 3.35, .5, .5, .4, "led_red", glow=True) for t in (.6, 2.54, 3.74, 5.68)]
        lamp(m, 2, 1.1, 3.3, "red", .3); m.cable([(1, -1.4, -3.4), (1.4, -2.6, -5), (1.2, 0, -7.4)], .3, "char")

def reader(m, on):
    g = "green" if on else "amber"
    plate(m, (-3.6, 2.4), (3.6, 13.6), "char", th=.6); m.cbox((-3.1, 2.9, -7.5), (3.1, 13.1, -5.6), "white", .9, axis="z"); m.cbox((-2.6, 7.7, -5.8), (2.6, 12.6, -5.2), "dark", .5, axis="z"); m.face(((-2.1, 8.2, -5.15), (2.1, 8.2, -5.15), (2.1, 12.1, -5.15), (-2.1, 12.1, -5.15)), "w_card" if on else "w_card0", 1, stretch=True)
    m.cbox((-2.7, 3.6, -5.8), (2.7, 6.9, -4.4), "char", .6, axis="z"); m.box((-2.1, 5.7, -4.45), (2.1, 6.1, -4.3), "led_" + g, glow=True); m.box((-1.9, 4.6, -4.5), (1.9, 5.2, -4.3), "black"); m.box((-1.4, 4.8, -4.6), (1.4, 5.0, -3.4), "teal" if on else "amber"); m.box((-3.15, 4, -7), (-3.05, 12, -6), "led_" + g, glow=True); m.box((3.05, 4, -7), (3.15, 12, -6), "led_" + g, glow=True); m.cbox((-2.4, 13, -7.4), (2.4, 13.7, -5.2), "teal" if on else "amber", .3)
REG["card_reader_managed"] = (lambda m: reader(m, True), W); REG["card_reader_unlinked"] = (lambda m: reader(m, False), W)

def lswitch(m, on):
    plate(m, (-3.5, 3.4), (3.5, 12.6), "white", False, th=.9); m.box((-3.55, 7.7, -7.8), (3.55, 8.3, -7.3), "teal"); m.cbox((-2.3, 4.6, -7.2), (2.3, 11.4, -6.6), "char", .6, axis="z")
    with m.at(0, 8, -6.5, rx=-9 if on else 9): m.cbox((-1.7, -2.6, -.5), (1.7, 2.6, .9), "pearl", .4, axis="z"); m.box((-1.1, 1.2, .9), (1.1, 1.8, 1.0), "led_green" if on else "steel", glow=on); m.box((-.9, -1.9, .9), (.9, -1.2, 1.0), "steel" if on else "led_red", glow=not on)
    m.box((-2.6, 12, -7.05), (2.6, 12.25, -6.9), "led_white" if on else "dark", glow=on)
REG["light_switch_on"] = (lambda m: lswitch(m, True), dict(item=False, **W)); REG["light_switch_off"] = (lambda m: lswitch(m, False), dict(item="light_switch", **W))

@reg(**W)
def ship_light(m):
    m.cbox((-7.4, .6, -8), (7.4, 15.4, -6.8), "char", 2.2, axis="z"); m.cbox((-6.6, 1.4, -7), (6.6, 14.6, -5.9), "white", 2, axis="z")
    for y in (4.6, 11.4): m.cbox((-5.2, y - 1.9, -6), (5.2, y + 1.9, -5.5), "dark", .8, axis="z"); m.cyl(0, y, -5.2, 1.35, 9.2, "lamp", "x", 10, glow=1); [m.cbox((x - .35, y - 1.8, -6), (x + .35, y + 1.8, -3.6), "steel", .3) for x in (-4.9, 0, 4.9)]
    m.box((-5.4, 7.7, -5.95), (5.4, 8.3, -5.75), "teal"); [m.cyl(x, y, -5.8, .5, .5, "steel", "z", 6) for x in (-5.4, 5.4) for y in (2.4, 13.6)]

def voyant(m, on):
    with m.group("", (0, 8, -5.2), "z", 0, 0, .22 if on else .05): m.dome(0, 8, -5.2, 1.6, "led_red" if on else "black", "z", 12, 3, .8, glow=on)
def membrane_(m):
    with m.group("", (0, 5.6, -4), "z", 0, 0, .10): m.dome(0, 5.6, -3.9, 1.3, "teal", "z", 10, 3, .6); m.torus(0, 5.6, -3.85, 2, .2, "steel", "z", 14, 5)
def bobine(m, x, w, bob):
    with m.group("", (x, 9.4, -3), "y", 0, bob): m.torus(x, 9.4, -3, 2.3, .24, "led_" + w, n=16, m=5, glow=1)
def fdet(m, on):
    g = "red" if on else "green"; m.cyl(0, 8, -7.6, 4.2, .8, "char", "z", 16); m.cyl(0, 8, -6.9, 3.8, .8, "white", "z", 16)
    m.cyl(0, 8, -6.2, 3.2, .8, "fins", "z", 16); m.cyl(0, 8, -5.5, 3.0, .7, "white", "z", 16); voyant(m, on); m.torus(0, 8, -5.15, 1.9, .22, "led_" + g, "z", 16, 5, glow=1)
    for i in range(3): t = math.radians(90 + i * 120); m.cbox((math.cos(t) * 2.6 - .4, 8 + math.sin(t) * 2.6 - .4, -6.4), (math.cos(t) * 2.6 + .4, 8 + math.sin(t) * 2.6 + .4, -4.6), "red", .2)
def fsup(m, on):
    m.cyl(0, 8, -7.6, 4.4, .8, "char", "z", 14); m.cyl(0, 8, -6.8, 3.4, .9, "red", "z", 14); m.cyl(0, 8, -5, 1.6, 3, "steel", "z", 10); m.cyl(0, 8, -4.6, 2.1, .7, "red", "z", 10); m.cyl(0, 8, -3, 1.1, 1.4, "iron", "z", 8)
    for i in range(4): t = math.radians(45 + 90 * i); c_, s_ = math.cos(t), math.sin(t); m.sweep([(c_ * 1, 8 + s_ * 1, -4), (c_ * 3, 8 + s_ * 3, -3.6), (c_ * 3.6, 8 + s_ * 3.6, -2.6)], .5, "steel", 6); m.cyl(c_ * 3.6, 8 + s_ * 3.6, -2.3, .8, .8, "red", "z", 8); m.cyl(c_ * 3.6, 8 + s_ * 3.6, -1.9, .5, .3, "led_cyan" if on else "black", "z", 8, glow=on)
    m.cyl(0, 8, -2.2, 1.5, .4, "white", "z", 12); m.torus(0, 8, -2.1, 1.5, .2, "steel", "z", 12, 5); lamp(m, 0, 11, -6.3, "red" if on else "green", .4)
for n_, f_ in (("fire_detector", fdet), ("fire_suppressor", fsup)): REG[n_] = ((lambda f_: lambda m: f_(m, False))(f_), W); REG[n_ + "_on"] = ((lambda f_: lambda m: f_(m, True))(f_), dict(item=False, **W))

@reg(**W)
def speaker(m):
    plate(m, (-5.8, 1), (5.8, 15), "char", th=.7); m.cbox((-5.2, 1.6, -7.4), (5.2, 14.4, -4.4), "white_p", 1.3, axis="z"); m.box((-5.25, 9.6, -6.8), (5.25, 10.2, -5.2), "teal")
    m.cyl(0, 5.6, -4.3, 3.5, .7, "char", "z", 16); m.cyl(0, 5.6, -4.1, 3.0, .5, "mesh", "z", 16, cap="mesh"); m.torus(0, 5.6, -3.95, 3.2, .28, "steel", "z", 18, 6); membrane_(m)
    m.cyl(0, 12, -4.2, 1.7, .6, "char", "z", 12, cap="mesh"); m.torus(0, 12, -3.95, 1.6, .22, "steel", "z", 14, 5); lamp(m, 3.8, 12.8, -4.3, "green", .35); [m.box((-4.6, 11.4 + i * .8, -4.45), (-2.6, 11.8 + i * .8, -4.3), "dark") for i in range(3)]

@reg(**W)
def microphone(m):
    plate(m, (-3.6, 0), (3.6, 9), "char", th=.7); m.cbox((-3, .6, -7.4), (3, 8.4, -5.4), "white", .9, axis="z"); m.cbox((-2.4, 1, -5.6), (2.4, 4, -4.6), "char", .4, axis="z"); m.cyl(-1, 2.5, -4.4, .9, .7, "red", "z", 10); m.cyl(1.3, 2.5, -4.5, .55, .5, "led_green", "z", 8, glow=1); dec(m, 0, 5, -5.35, 4.8, 1.2, "w_mic"); m.cyl(0, 7, -5, 1.1, 1, "steel", "z", 10)
    m.sweep(m.path([(0, 7, -5), (0, 8, -3.2), (0, 10, -2.4), (0, 11, -1)], .8), .42, "iron", 7); m.cyl(0, 11.4, .4, 1.25, 1.2, "char", "z", 12); m.cyl(0, 11.4, 1.7, 1.35, 1.6, "mesh", "z", 12); m.dome(0, 11.4, 2.5, 1.35, "mesh", "z", 12, 3, .7); m.torus(0, 11.4, .95, 1.35, .2, "led_cyan", "z", 14, 5, glow=1)

@reg(**W)
def thermite_charge(m):
    plate(m, (-3.8, 4.2), (3.8, 11.8), "dark", False, th=.7); [m.cyl(x, y, -7, .8, 1, "steel", "z", 8) for x in (-3, 3) for y in (5, 11)]; m.cbox((-3, 4.9, -7.4), (3, 11.1, -4.6), "char", .9, axis="z")
    for x in (-1.7, 0, 1.7): m.cyl(x, 8, -4.4, .85, 5, "orange", n=8); m.cyl(x, 10.6, -4.4, .6, .5, "steel", n=8); m.cyl(x, 5.4, -4.4, .6, .5, "steel", n=8)
    m.box((-2.9, 9.2, -5.4), (2.9, 9.8, -3.4), "hazard"); m.box((-2.9, 6.1, -5.4), (2.9, 6.7, -3.4), "hazard"); m.cbox((-1.5, 6.9, -3.8), (1.5, 9, -2.8), "dark", .3, axis="z"); m.box((-1.1, 7.4, -2.8), (1.1, 8.5, -2.7), "led_red", glow=True); m.cable([(1.7, 10.8, -4.4), (3.6, 10, -3.6), (3.2, 7, -4), (1.4, 7.4, -3.4)], .18, "red"); m.cable([(-1.7, 10.8, -4.4), (-3.6, 9.4, -3.8), (-1.4, 8, -3.4)], .18, "blue")

def power(m, n_, deck):
    g = ("green", "red", "amber")[n_]; c = "gold" if deck else "cyan"
    plate(m, (-6.2, .8), (6.2, 15.2), "char", th=.8); m.cbox((-5.5, 1.4, -7.3), (5.5, 14.6, -5.2), "white_p" if not deck else "pearl_p", 1.1, axis="z"); m.box((-5.55, 9, -6.8), (5.55, 9.5, -5.8), c); scr(m, -.9, 12, -5, 7.2, 3.6, f"w_pw{n_}", d=.4, lip=.4)
    lamp(m, 4.1, 12.8, -5, g, .7); m.cyl(4.1, 10.9, -5, .8, .5, "d_cy", "z", 10) if False else dec(m, 4.1, 10.7, -5.1, 1.7, 1.7, "d_cy" if not deck else "d_am")
    if deck:   # compteur de pont : grand levier et barres de cuivre
        m.cbox((-4.6, 2.2, -5.4), (.8, 8.2, -4.6), "dark", .5, axis="z"); [m.box((-3.9 + i * 1.6, 2.8, -4.6), (-3.1 + i * 1.6, 7.6, -4.2), "copper") for i in range(3)]; m.cyl(3, 5.2, -4.7, 1.5, 1, "iron", "z", 12)
        with m.at(3, 5.2, -4, rz=(0, 180, 90)[n_]): m.cbox((-.6, -.6, -.4), (.6, 3.2, .6), "red", .3); m.cyl(0, 3.2, .4, .8, 1.4, "char", "z", 8)
    else:      # compteur de pièce : rangée de disjoncteurs
        m.cbox((-4.6, 2.2, -5.4), (4.6, 8.2, -4.7), "dark", .5, axis="z")
        for r_ in range(2):
            for i in range(4):
                x, y = -3.4 + i * 2.27, 6.5 - r_ * 2.9; up = n_ == 0 or (n_ == 1 and (i, r_) != (2, 0)); m.box((x - .85, y - 1.1, -4.7), (x + .85, y + 1.1, -4.3), "char"); m.box((x - .4, y + (0 if up else -.8), -4.3), (x + .4, y + (.8 if up else 0), -3.6), "steel" if up else "red"); m.box((x - .3, y - .95 if up else y + .7, -4.3), (x + .3, y - .7 if up else y + .95, -4.2), "led_green" if up else "led_red", glow=True)
    for x in (-3.6, 0, 3.6) if deck else (-2.4, 2.4): m.sweep([(x, 14.2, -6.4), (x, 16, -6.4)], .7, "steel", 8); m.cyl(x, 14.9, -6.4, 1, .5, "iron", n=8)
    dec(m, 0, 1.95 if False else 8.55, -5.12, 3, .7, "w_pont" if deck else "w_piece")
for n_ in range(3):
    REG[f"power_panel_{n_}"] = ((lambda n_: lambda m: power(m, n_, False))(n_), dict(item="power_panel" if n_ == 0 else False, **W)); REG[f"deck_meter_{n_}"] = ((lambda n_: lambda m: power(m, n_, True))(n_), dict(item="deck_meter" if n_ == 0 else False, **W))

@reg(**W)
def fe_converter(m):
    plate(m, (-7, 0), (7, 15.6), "char", th=.9); m.cbox((-6.4, .6, -7.3), (6.4, 15, -4), "white_p", 1.3, axis="z")
    for x, c, w in ((-3.4, "coil", "amber"), (3.4, "coil_b", "cyan")): m.cyl(x, 9.4, -3, 2.1, 5.2, c, n=14); m.cyl(x, 12.4, -3, 2.4, .9, "steel", n=14); m.cyl(x, 6.4, -3, 2.4, .9, "steel", n=14); bobine(m, x, w, 1.9 if x < 0 else -1.9); m.cyl(x, 13.6, -3, .7, 1.8, "copper", n=8); m.cyl(x, 14.8, -3, 1, .7, "orange" if w == "amber" else "blue", n=8)
    m.sweep(m.path([(-3.4, 15, -3), (-1.6, 16.4, -3), (1.6, 16.4, -3), (3.4, 15, -3)], .9), .4, "copper", 6); m.cbox((-1.1, 6.6, -4.2), (1.1, 12, -2.4), "fins", .2); m.cbox((-5.6, 1.2, -4.4), (5.6, 5.2, -2.8), "char", .7, axis="z"); m.face(((-4.9, 1.8, -2.75), (-.6, 1.8, -2.75), (-.6, 4.6, -2.75), (-4.9, 4.6, -2.75)), "w_feS", 1, stretch=True); dec(m, 2.6, 3.9, -2.74, 4.6, 1, "w_fe"); [lamp(m, 1 + i * 1.5, 2.4, -2.8, g, .35) for i, g in enumerate(("amber", "green", "cyan"))]
    m.sweep([(6.4, 4, -6), (8, 4, -6)], .9, "steel", 8); m.sweep([(-6.4, 4, -6), (-8, 4, -6)], .9, "copper", 8)

def turbine(m, x, on):
    with m.group("", (x, 6.8, -3.7), "z", 3 if x < 0 else -3): m.cyl(x, 6.8, -3.7, .8, .6, "cyan" if on else "steel", "z", 8); [pale(m, x, 6.8, -3.7, 2.7, a, "steel", "z", .8) for a in range(0, 360, 60)]
def clim(m, hot, on):
    c, g = ("orange", "orange") if hot else ("cyan", "cyan"); m.cbox((-7.5, 0, -8), (7.5, 1.4, -2.8), "char", .7); m.cbox((-7.3, 1.2, -8), (7.3, 15, -4.4), "white_p", 1.4, axis="z"); m.box((-7.35, 12.6, -7.6), (7.35, 13.2, -5), c)
    if hot:   # radiateur à ailettes et résistances incandescentes
        m.cbox((-6.2, 2, -4.6), (6.2, 11.6, -4), "dark", .6, axis="z"); [m.sweep(m.path([(-5.2, 3.2 + i * 2.5, -3.5), (5.2, 3.2 + i * 2.5, -3.5)], 2.6), .55, "led_orange" if on else "iron", 7, glow=1 if on else 0) for i in range(4)]; [m.cbox((x - .3, 2.2, -4.2), (x + .3, 11.4, -2.4), "steel", .2) for x in (-5.8, -2.9, 0, 2.9, 5.8)]
    else:     # deux turbines derrière une grille
        for x in (-3.3, 3.3): m.cyl(x, 6.8, -4.2, 3.1, .7, "char", "z", 16); turbine(m, x, on); m.torus(x, 6.8, -3.6, 2.95, .3, "led_cyan" if on else "steel", "z", 18, 6, glow=on); [m.box((x - 2.8, 6.8 + o - .1, -3.4), (x + 2.8, 6.8 + o + .1, -3.2), "steel") for o in (-1.4, 0, 1.4)]
        m.cbox((-6.2, 1.8, -4.6), (6.2, 3.2, -3.4), "ribs_d", .3)
    dec(m, -2.8, 14, -4.35, 6.4, 1.3, "w_chaud" if hot else "w_froid"); lamp(m, 5.6, 14, -4.4, "green" if on else "red", .4); m.cyl(3.4, 14, -4.2, .8, .7, "char", "z", 10); m.box((3.25, 14, -3.9), (3.55, 14.8, -3.75), "led_" + g if on else "steel", glow=on)
    m.pipe([(6.4, 1, -6), (6.4, 0, -6)], .7, "copper" if hot else "steel")
for n_, h_ in (("heater", True), ("cooler", False)): REG[n_] = ((lambda h_: lambda m: clim(m, h_, False))(h_), W); REG[n_ + "_on"] = ((lambda h_: lambda m: clim(m, h_, True))(h_), dict(item=False, **W))

@reg(**W)
def airlock_panel(m):
    plate(m, (-5.6, 1.4), (5.6, 14.8), "dark", th=.7); m.cbox((-4.9, 2, -7.4), (4.9, 14.2, -5.2), "white", 1.1, axis="z"); m.box((-4.95, 6.4, -6.8), (4.95, 6.9, -5.8), "gold"); scr(m, 0, 10.6, -5, 7.6, 5.2, "w_sasS", d=.4, lip=.5)
    m.cyl(-2.5, 4.1, -4.8, 1.3, 1, "char", "z", 12); m.cyl(-2.5, 4.1, -4.2, 1, .7, "led_green", "z", 12, glow=1); m.cyl(.8, 4.1, -4.8, 1.3, 1, "char", "z", 12); m.cyl(.8, 4.1, -4.2, 1, .7, "led_red", "z", 12, glow=1); m.box((2.6, 2.8, -5.2), (4.4, 5.6, -4.9), "hazard"); m.cyl(3.5, 4.2, -4.6, .6, 1, "red", "z", 8); m.cbox((-4.2, 13.6, -7), (4.2, 14.6, -4), "char", .4); dec(m, 0, 14.1, -3.95, 3.2, .8, "w_sas"); m.sweep([(0, 2, -6.6), (0, 0, -6.6)], .8, "steel", 8); m.cyl(0, 1.2, -6.6, 1.1, .6, "gold", n=8)

@reg()
def safeline_anchor(m):
    m.lathe([(4.6, 0), (4.8, .3), (4.6, .9), (3.4, 1.4)], "char", 12); m.radial(6, lambda i: m.cyl(0, 1.1, 3.9, .5, .6, "steel", n=6)); m.lathe([(3.2, 1.3), (3, 2.2), (1.8, 2.8)], "orange", 12); m.cyl(0, 3.2, 0, 1.2, 1.4, "steel", n=10); m.torus(0, 5.8, 0, 2.1, .55, "steel", "z", 18, 8); m.torus(0, 2.0, 0, 3.12, .18, "led_orange", n=18, m=5, glow=1); m.cbox((-1, 3.4, -.9), (1, 4.6, .9), "orange", .3)

@reg()
def hull_patch(m):
    """Plaque d'urgence soudée : bloc plein, une plaque rapportée sur chaque face."""
    m.box((-8, 0, -8), (8, 16, 8), "iron_p")
    for r in (dict(ry=0), dict(ry=90), dict(ry=180), dict(ry=270), dict(rx=90), dict(rx=-90)):
        with m.at(0, 8, 0, **r):
            m.cbox((-5.4, -4.8, 7.9), (5.4, 4.8, 8.45), "steel", 1.2, axis="z"); [m.cyl(x, y, 8.6, .55, .35, "iron", "z", 6) for x in (-4.4, 0, 4.4) for y in (-3.9, 3.9)]; m.box((-5.2, -.7, 8.4), (5.2, .7, 8.52), "hazard", faces=("south",))
