# ================================================================ au sol : cuves, compresseurs, coffres, portique, champ de force
for n_, t, bg, fg in (("f_o2", "O2", "teal", "#ffffff"), ("f_am", "MATIÈRE NOIRE", "violet", "#ffffff"), ("f_cryo", "CRYO", "blue", "#ffffff"), ("f_safe", "COFFRE", "char", "#e8b524"), ("f_comp", "COMPRESSEUR", "char", "#e9eef2"), ("f_cond", "CONDENSEUR", "char", "#7ce8ff"), ("f_bot", "EMBOUTEILLAGE", "char", "#8dffb0"), ("f_dep", "DÉPRESSURISATION", "char", "#ffc45c"), ("f_erg", "ERGOLS", "char", "#ff9a4a"), ("f_bio", "BIODÉCHETS", "yellow" if "yellow" in PAL else "gold", "#1c2024"), ("f_ctrl", "CONTRÔLE", "char", "#7ce8ff"), ("f_life", "LIFEPACK", "char", "#8fe9ff"), ("f_tool", "OUTILS", "char", "#ff9a4a"), ("f_com", "RELAIS", "char", "#8fe9ff")): label(n_, t, bg, fg, 13)
screen("fs_am", "CONFINEMENT", "violet", 72, 44, "hex", "OK"); screen("fs_cryo", "-196 °C", "blue", 72, 44, "bars"); screen("fs_o2", "PRESSION", "cyan", 72, 44, "bars"); screen("fs_comp", "BAR", "cyan", 56, 40, "graph"); screen("fs_cond", "TEMP.", "cyan", 56, 40, "bars"); screen("fs_bot", "LIGNE 1", "green", 56, 40, "text"); screen("fs_dep", "SAS", "amber", 64, 40, "bars"); screen("fs_dep1", "VIDE", "red", 64, 40, "graph"); screen("fs_erg", "ERGOLS", "orange", 56, 40, "hex", "62"); screen("fs_gate", "RAS", "cyan", 64, 28, "text"); screen("fs_gate1", "ALERTE", "red", 64, 28, "text"); screen("fs_ff", "BOUCLIER", "violet", 64, 40, "hex", "0%"); screen("fs_ff1", "BOUCLIER", "violet", 64, 40, "hex", "100%"); screen("fs_life", "CHARGE", "cyan", 56, 40, "bars"); screen("fs_com", "SIGNAL", "cyan", 56, 40, "graph"); screen("fs_rel", "ÉCRAN", "violet", 48, 32, "text")
fan("fan_f", 9, "char", "orange", 64)
def anneau(m, x, y, z, R, r, mat, bob):
    with m.group("", (x, y, z), "y", 0, bob): m.torus(x, y, z, R, r, mat, n=16, m=5, glow=1)
def niveau(m, fill):
    with m.group("", (0, 3.4, 0), "y", 0, 0, .035): m.cyl(0, 8, 0, 3.7, 9.2, fill, n=14, glow=1)
def piston(m, x, y, z, bob):
    with m.group("", (x, y, z), "y", 0, bob): m.cyl(x, y, z, 1.9, .7, "steel", n=12); m.cyl(x, y + .6, z, .7, .8, "copper", n=8)
def tete(m, x, i):
    with m.group("", (x, 12, .9), "y", 0, (.5, -.5, .5)[i]): m.cyl(x, 12.4, .9, .9, 1.4, "steel", n=8); m.cyl(x, 11.6, .9, .5, .6, "copper", n=8)
def coeur(m, x, y, z):
    with m.group("", (x, y, z), "y", .6, 0, .045): m.cyl(x, y, z, 3.1, 5, "plasma_orange", n=14, glow=1)
def base(m, col="char", r=1.6): m.cbox((-7.8, 0, -7.8), (7.8, 1.6, 7.8), col, r, .5)

@reg()
def comlink(m):
    """Relais de communication : trépied, tambour, parabole et brins."""
    m.lathe([(5.8, 0), (6.2, .5), (5.8, 1.5), (3.6, 2.2)], "char", 14); m.lathe([(6.25, .7), (6.25, 1.1)], "led_cyan", 14, glow=1); m.radial(3, lambda i: m.cbox((-1, 0, 4.4), (1, 1.4, 6.6), "steel", .3)); m.cyl(0, 5, 0, 3, 5.6, "white_p", n=14); m.lathe([(3.05, 5), (3.05, 6)], "teal", 14); m.lathe([(3.4, 7.6), (3.6, 8.2), (2.4, 8.9)], "steel", 14)
    scr(m, 0, 4.8, 3.2, 3.6, 2.4, "fs_com", d=.5, lip=.4); m.cyl(0, 9.6, 0, 1.1, 2, "iron", n=10)
    with m.group("", (0, 11.6, 0), "y", 1070), m.at(0, 11.6, 0, rx=-38): m.lathe([(.6, -1), (2.6, -.4), (4.2, .8), (5.2, 2.4)], "white", 16); m.lathe([(5.2, 2.4), (4.9, 2.3), (4, .9), (2.4, 0), (.1, -.3)], "steel", 16); m.radial(3, lambda i: m.sweep([(0, 1, 4), (0, 3.6, .5)], .2, "iron", 5)); m.cyl(0, 3.6, 0, .7, .9, "teal", n=8); m.cyl(0, 3.0, 0, .45, .4, "led_cyan", n=8, glow=1)
    for x, L in ((-2.4, 5), (2.4, 7)): m.sweep([(x, 8, -1.6), (x, 8 + L, -1.8)], .22, "black", 5); m.cyl(x, 8 + L, -1.8, .4, .5, "led_red", n=6, glow=1)

@reg()
def screen_relay(m):
    m.cbox((-5.4, 0, -4.6), (5.4, 1.2, 4.6), "char", 1.2, .4); m.cbox((-5, 1, -4.2), (5, 6.4, 3.6), "white_p", 1.1, .8); m.box((-5.05, 4.4, -3.4), (5.05, 5, 2.6), "violet"); scr(m, -1.6, 3.4, 3.8, 5, 3, "fs_rel", d=.4, lip=.4); [lamp(m, 2.6 + i * 1.2, 2.6, 3.7, c, .32) for i, c in enumerate(("green", "amber"))]; [m.box((2, 4.1 + i * .7, 3.6), (4.2, 4.4 + i * .7, 3.7), "dark") for i in range(2)]
    m.cyl(0, 7, -.6, 2, 1, "steel", n=12); m.lathe([(1.7, 7.4), (2.4, 8.2), (2.4, 9.2), (1.2, 10)], "violet", 12); 
    with m.group("", (0, 8.7, 0), "y", 0, .55): m.torus(0, 8.7, -0, 2.6, .22, "led_violet", n=16, m=5, glow=1)
    for x in (-3.8, 3.8): m.sweep([(x, 6, -2.8), (x * 1.15, 12.2, -3.4)], .28, "black", 6); m.cyl(x * 1.16, 12.4, -3.4, .45, .7, "led_violet", n=6, glow=1)

@reg()
def toolkit(m):
    """Caisse à outils : coque renforcée, poignée, loquets, outils visibles sous le couvercle vitré."""
    m.cbox((-5.8, 0, -3.8), (5.8, 5.4, 3.8), "orange", 1, .3); m.cbox((-5.5, 5.4, -3.5), (5.5, 7.6, 3.5), "char", 1, .9); m.box((-5.85, 4.9, -3.6), (5.85, 5.5, 3.6), "dark"); [m.cbox((x - .9, .3, -4), (x + .9, 7, 4), "char", .3) for x in (-4.6, 4.6)]
    for x in (-2.4, 2.4): m.cbox((x - .8, 4.4, 3.6), (x + .8, 6.4, 4.4), "steel", .3)
    dec(m, 0, 2.6, 3.86, 4.6, 1.3, "f_tool"); m.sweep(m.path([(-2.6, 7.4, 0), (-2.6, 9.2, 0), (2.6, 9.2, 0), (2.6, 7.4, 0)], .8), .55, "rubber", 8); m.box((-1.6, 7.6, -2.6), (1.6, 7.75, -1.6), "led_orange", glow=True)
    m.cyl(5.9, 2.6, 0, 1, .6, "steel", "x", 8); m.cyl(-5.9, 2.6, 0, 1, .6, "steel", "x", 8)

def coffre(m, bio):
    c = "teal" if bio else "gold"; base(m, "dark", 1.4); m.cbox((-7.2, 1.2, -7.4), (7.2, 15, 6), "iron_p", 1.4, 1.1); m.cbox((-6.2, 2.2, 5.6), (6.2, 14, 7), "steel", 1.2, axis="z"); m.box((-6.3, 12.4, 5.8), (6.3, 13, 7.05), c)
    for y in (4, 11.6): m.cyl(-6.6, y, 6.6, .8, 2.4, "iron", n=8)
    for x, y in ((-5, 3.4), (5, 3.4), (5, 11.4)): m.cyl(x, y, 7, .5, .4, "dark", "z", 6)
    if bio: m.cbox((-2.4, 4.6, 6.8), (2.4, 11.2, 7.8), "char", .7, axis="z"); m.cyl(0, 8.7, 7.7, 1.8, .4, "dark", "z", 12); [m.torus(0, 8.7, 7.95, r_, .14, "led_cyan", "z", 14, 4, glow=1) for r_ in (.5, 1, 1.5)]; m.box((-1.7, 5.3, 7.8), (1.7, 5.9, 7.9), "led_green", glow=True)
    else:
        m.cyl(0, 8.6, 7.3, 3, .7, "char", "z", 16); m.torus(0, 8.6, 8, 2.4, .34, "gold", "z", 18, 6); [m.sweep([(0, 8.6, 7.9), (math.cos(math.radians(a)) * 3.2, 8.6 + math.sin(math.radians(a)) * 3.2, 8)], .32, "gold", 6) for a in (30, 150, 270)]; m.dome(0, 8.6, 7.8, 1, "steel", "z", 10, 2, .7); lamp(m, 4.4, 8.6, 7, "red", .35)
    dec(m, 0, 3.6 if not bio else 3.4, 7.05, 5, 1.2, "f_safe"); m.cbox((-5, 15, -5), (5, 15.4, 4), "char", .8)
REG["safe"] = (lambda m: coffre(m, False), {}); REG["safe_biometric"] = (lambda m: coffre(m, True), {})

def gate(m, up, alert):
    """Portique de contrôle : deux montants galbés, rampes de détection, bandeau."""
    g = "red" if alert else "cyan"
    for q in (-1, 1):
        X = lambda a, b: (min(q * a, q * b), max(q * a, q * b))
        x0, x1 = X(5.6, 8); m.cbox((x0, 0 if up else 1, -4), (x1, 13 if up else 16, 4), "white_p", 0 if False else .9, 0, axis="y"); x0, x1 = X(5.2, 5.7); m.box((x0, 0 if up else 1.4, -2.6), (x1, 12.4 if up else 16, 2.6), "dark"); x0, x1 = X(5.05, 5.2)
        for z in (-1.6, 0, 1.6): m.box((x0, 0 if up else 2, z - .18), (x1, 12 if up else 16, z + .18), "led_" + g, glow=True)
        for y in ((2, 7, 11) if up else (5, 10, 14)): x0, x1 = X(5, 5.4); m.box((x0, y - .3, -3), (x1, y + .3, 3), "steel")
        x0, x1 = X(7.9, 8.15); m.box((x0, 0 if up else 2, -.5), (x1, 13 if up else 16, .5), "teal" if not alert else "red")
        if not up: x0, x1 = X(4.9, 8.2); m.cbox((x0, 0, -4.8), (x1, 1.5, 4.8), "char", .7, .4); m.box((X(5.4, 7.8)[0], .4, 4.8), (X(5.4, 7.8)[1], .9, 4.95), "led_" + g, glow=True)
    if up:
        m.cbox((-8, 12.2, -4.4), (8, 16, 4.4), "white_p", 1.2, axis="z"); m.cbox((-5, 11.6, -2.8), (5, 12.4, 2.8), "char", .4); m.box((-4.4, 11.45, -.4), (4.4, 11.6, .4), "led_" + g, glow=True)
        for ry in (0, 180):
            with m.at(0, 0, 0, ry=ry): scr(m, -2.6, 14.1, 4.7, 6.2, 2.4, "fs_gate1" if alert else "fs_gate", d=.4, lip=.35); dec(m, 3.6, 14.1, 4.44, 4, 1.1, "f_ctrl"); lamp(m, 6.6, 14.1, 4.4, "red" if alert else "green", .5)
        if alert: m.cyl(0, 16.4, 0, 1.1, 1.4, "led_red", n=10, glow=1)
        else: m.cyl(0, 16.3, 0, 1.1, 1, "red", n=10)
for h_ in ("lower", "upper"):
    for a_ in ("idle", "alert"): REG[f"security_gate_{h_}_{a_}"] = ((lambda h_, a_: lambda m: gate(m, h_ == "upper", a_ == "alert"))(h_, a_), dict(item=False, floor=h_ == "lower"))
def gate_item(m): gate(m, False, False); _ = [None]; \
    exec("with m.at(0, 16, 0): gate(m, True, False)")
REG["security_gate_item"] = (gate_item, dict(item="security_gate"))

def ffg(m, on):
    """Projecteur de champ : socle à refroidisseurs, trois anneaux, cœur en lévitation."""
    base(m); m.cbox((-6.4, 1.4, -6.4), (6.4, 4.6, 6.4), "white_p", 2, .8); m.box((-4, 2, 6.4), (4, 4, 6.55), "ribs_d", faces=("south",)); scr(m, 0, 5.6, 5.4, 5.6, 2.8, "fs_ff1" if on else "fs_ff", rx=-34, d=.6, lip=.4); m.lathe([(4.6, 4.4), (4.8, 5.2), (3.2, 6)], "steel", 16)
    m.radial(3, lambda i: (m.sweep(m.path([(0, 5, 4.8), (0, 8.6, 6.2), (0, 12, 5.2), (0, 14, 3.2)], 1.2), .75, "char", 8), m.cbox((-.9, 12.6, 2.4), (.9, 14.6, 4.2), "violet", .3)), .5)
    for k_, (r_, ax_) in enumerate(((3.9, "x"), (3.4, "z"), (2.9, "x"))):                       # gyroscope : trois anneaux emboîtés
        with m.group("", (0, 9.8, 0), ax_, (.55, -.8, 1.1)[k_]), m.at(0, 9.8, 0, **((dict(rz=24), dict(rx=62), dict(rz=-48))[k_])): m.torus(0, 0, 0, r_, .3, "led_violet" if on else "steel", n=22, m=6, glow=on); [m.c(q * r_, 0, 0, 1, 1, 1, "char") for q in (-1, 1)]
    with m.group("", (0, 9.8, 0), "y", .4, .25, .05): m.ball(0, 9.8, 0, 1.9, "plasma_violet" if on else "iron", 14, 8, glow=on)
    m.cyl(0, 6.4, 0, 1.2, 1.4, "steel", n=10); m.cyl(0, 14.4, 0, .3, .1, "steel", n=6)
REG["force_field_generator"] = (lambda m: ffg(m, False), {}); REG["force_field_generator_on"] = (lambda m: ffg(m, True), dict(item=False))

@reg()
def lifepack_compressor(m):
    base(m); m.cbox((-7.2, 1.4, -7), (7.2, 9, 5.8), "white_p", 1.5, .9); m.box((-7.25, 6.6, -5.6), (7.25, 7.2, 4.6), "cyan"); scr(m, -3.6, 5.2, 6, 5, 3.6, "fs_life", d=.5, lip=.4); m.cyl(3.6, 5.2, 5.9, 2.3, .6, "char", "z", 14); dec(m, 3.6, 5.2, 6.25, 3.8, 3.8, "d_cy"); dec(m, -3.6, 2.4, 5.85, 5, 1.1, "f_life")
    # deux bouteilles en charge dans leur berceau
    for x in (-3.4, 3.4): m.cyl(x, 9, -1.4, 2.8, .8, "char", n=14); m.lathe([], []) if False else None; m.cyl(x, 12, -1.4, 2.1, 5.4, "white" if x < 0 else "cyan", n=12); m.dome(x, 14.7, -1.4, 2.1, "steel", n=12, steps=3, squash=.7); m.cyl(x, 16.6, -1.4, .6, 1, "iron", n=8); m.torus(x, 13.4, -1.4, 2.2, .3, "char", n=14, m=5); anneau(m, x, 11.4, -1.4, 2.25, .26, "led_cyan", 1.1 if x < 0 else -1.1)
    m.cbox((-1, 8.6, -4.8), (1, 16, -2.6), "char", .4); m.hose([(-3.4, 17, -1.4), (-1.6, 18.2, -2), (0, 16, -3.4)], .45, "rubber"); m.hose([(3.4, 17, -1.4), (1.6, 18.2, -2), (0, 16, -3.4)], .45, "rubber"); m.cyl(0, 11.6, -6, 1.6, 4, "ribs", "x", 10)

def tank(m, fill, c, tex, scrn, open_=None, violent=False):
    """Cuve vitrée : berceau, montants, cylindre lumineux, chapeau à brides."""
    base(m, "char", 2); m.lathe([(6.8, 1.4), (6.9, 2.4), (6, 3.2)], "white", 16); m.lathe([(6.95, 1.8), (6.95, 2.2)], "led_" + c, 16, glow=1); niveau(m, fill); m.lathe([(5, 3), (5, 13)], "glass", 16, alpha=.34)
    m.radial(4, lambda i: (m.cbox((-.9, 1.6, 4.9), (.9, 14, 6.6), "white_p", .4), m.box((-.35, 3.4, 6.6), (.35, 12.6, 6.72), {"violet": "violet", "blue": "blue", "cyan": "teal"}[c])), .5)
    for y in (5.4, 10.8): m.torus(0, y, 0, 5.15, .34, "steel", n=20, m=6)
    m.lathe([(6, 12.8), (6.8, 13.4), (6.6, 14.6), (4.2, 15.6), (2.2, 16)], ["steel", "white", "white", "steel"], 16); m.cyl(0, 16.4, 0, 1.6, 1, "iron", n=10); m.radial(8, lambda i: m.cyl(0, 15.1, 5.2, .45, .6, "steel", n=6))
    scr(m, 0, 8.6, 6.6, 4.6, 3.2, scrn, d=.8, lip=.4); dec(m, 0, 2.5, 7.0, 4.4, 1.1, tex); m.box((-2.7, 1.8, 6.2), (2.7, 3.2, 6.95), "char")
    if open_ is None: m.cyl(0, 17.6, 0, 2, .7, "gold" if violent else "steel", n=8); anneau(m, 0, 18.3, 0, 1.5, .2, "led_" + c, .3)
    else:      # volant de vanne, tourné et éclairé suivant l'état
        m.cyl(0, 17.2, 0, .5, 1.4, "steel", n=8)
        with m.at(0, 17.8, 0, ry=45 if open_ else 0): m.torus(0, 0, 0, 2.2, .34, "green" if open_ else "red", n=18, m=6); m.box((-2.2, -.2, -.25), (2.2, .2, .25), "steel"); m.box((-.25, -.2, -2.2), (.25, .2, 2.2), "steel")
        lamp(m, 0, 13.9, 6.6, "green" if open_ else "red", .45)
    if violent:
        anneau(m, 0, 8, 0, 4.45, .3, "led_violet", 2.6); m.box((-7, 1.62, -7), (7, 1.7, -6.2), "hazard", faces=("up",)); m.box((-7, 1.62, 6.9), (7, 1.7, 7.6), "hazard", faces=("up",))
REG["antimatter_tank"] = (lambda m: tank(m, "plasma_violet", "violet", "f_am", "fs_am", None, True), {}); REG["cryo_tank"] = (lambda m: tank(m, "plasma_blue", "blue", "f_cryo", "fs_cryo"), {})
REG["gas_tank_closed"] = (lambda m: tank(m, "plasma_cyan", "cyan", "f_o2", "fs_o2", False), dict(item="gas_tank")); REG["gas_tank_open"] = (lambda m: tank(m, "plasma_cyan", "cyan", "f_o2", "fs_o2", True), dict(item=False))

@reg()
def compressor(m):
    """Compresseur de gaz : bloc moteur à ailettes, volant caréné, deux culasses."""
    base(m, "dark"); m.cbox((-7, 1.4, -6.8), (7, 5, 6), "white_p", 1.2, .5); m.box((-7.05, 3.6, -5.8), (7.05, 4.2, 5), "teal"); m.cyl(-1.2, 8.4, -1, 3.8, 8.6, "fins", "x", 16); m.cyl(-5.6, 8.4, -1, 4.1, .8, "steel", "x", 16); m.cyl(3.2, 8.4, -1, 4.1, .8, "steel", "x", 16)
    m.tube(5, 8.4, -1, 4.8, 4.2, 2.2, "char", "x", 18, "dark"); m.cyl(4.2, 8.4, -1, 4.2, .4, "dark", "x", 18)
    with m.group("", (5.4, 8.4, -1), "x", 3.2): m.cyl(5.4, 8.4, -1, 1.1, .9, "orange", "x", 8); [pale(m, 5.4, 8.4, -1, 4, a, "steel", "x", 1.1) for a in range(0, 360, 60)]
    m.torus(6.1, 8.4, -1, 4.6, .4, "orange", "x", 20, 6); [m.box((6.1, 8.4 + o - .12, -5.2), (6.5, 8.4 + o + .12, 3.2), "steel") for o in (-2.4, 0, 2.4)]
    for x in (-3.8, .2): m.cyl(x, 12.8, -1, 1.7, 3, "ribs", n=12); piston(m, x, 14.6, -1, .55 if x < 0 else -.55)
    m.sweep(m.path([(-3.8, 15.4, -1), (-3.8, 17, -1), (.2, 17, -1), (.2, 15.4, -1)], .9), .55, "copper", 7); m.pipe([(-6.4, 8.4, -1), (-7.4, 8.4, -1)], 1.2, "steel", flanges=False); scr(m, -3.6, 5.6, 6.2, 5, 3.2, "fs_comp", rx=-14, d=.6, lip=.4); dec(m, 2.8, 2.6, 6.05, 6, 1.2, "f_comp"); dec(m, 3, 5, 6.3, 0.01, 0.01, "d_cy"); m.cyl(2.2, 5.4, 5.9, 1.3, .5, "char", "z", 12); dec(m, 2.2, 5.4, 6.2, 2.2, 2.2, "d_cy"); m.cyl(5, 5.4, 5.9, 1.3, .5, "char", "z", 12); dec(m, 5, 5.4, 6.2, 2.2, 2.2, "d_red")

@reg()
def condenser(m):
    """Condenseur : serpentin apparent dans une cage, tête froide, bac de recueil éclairé."""
    base(m); m.cbox((-7, 1.4, -7), (7, 4.4, 6.6), "white_p", 1.4, .6); m.box((-7.05, 3.2, -5.6), (7.05, 3.8, 5.4), "blue"); m.cyl(0, 9, -.6, 2.6, 8.4, "steel", n=14); m.lathe([(2.64, 5), (2.64, 5.6)], "led_cyan", 14, glow=1)
    P = [(math.cos(t * .52) * 4.4, 5 + t * .17, -.6 + math.sin(t * .52) * 4.4) for t in range(49)]; m.sweep(P, .62, "copper", 7); m.sweep([(*P[-1],), (P[-1][0], 14.4, P[-1][2])], .6, "copper", 7)
    m.radial(4, lambda i: m.cbox((-.5, 4.2, 6.2), (.5, 14, 7.2), "char", .2), .5); m.cbox((-6.4, 13.6, -7), (6.4, 15.6, 5.8), "white", 1.6, .6); m.cyl(0, 15.5, -.6, 4, .4, "dark", n=16)
    with m.group("", (0, 16, -.6), "y", 2.6): m.cyl(0, 16, -.6, 1.1, .7, "cyan", n=8); [pale(m, 0, 16, -.6, 3.8, a, "steel", "y", 1.1) for a in range(0, 360, 60)]
    m.torus(0, 16, -.6, 4, .35, "steel", n=20, m=6); m.pipe([(6.4, 14.6, -4), (7.8, 14.6, -4)], 1, "steel", flanges=False)
    scr(m, 0, 6.4, 6.4, 5.2, 3.2, "fs_cond", rx=-14, d=.6, lip=.4); dec(m, 0, 2.3, 6.65, 7, 1.2, "f_cond"); m.cyl(-5, 2.6, 6.6, .9, .6, "led_blue", "z", 10, glow=1)

@reg()
def bottler(m):
    """Ligne d'embouteillage : tapis, trois bouteilles, tête de remplissage."""
    base(m, "dark"); m.cbox((-7.6, 1.4, -6), (7.6, 5.4, 6), "white_p", 1, .4); m.box((-7.65, 4.2, -5), (7.65, 4.8, 5), "green"); m.box((-7.8, 5.3, -1.6), (7.8, 5.8, 3.4), "rubber"); [m.cyl(q * 7.8, 5.2, .9, .7, 5, "steel", "z", 8) for q in (-1, 1)]
    for i, x in enumerate((-4.8, 0, 4.8)): m.cyl(x, 7.8, .9, 1.45, 4, "glass" if False else ("cyan" if i else "steel"), n=12); m.dome(x, 9.8, .9, 1.45, "steel", n=12, steps=2, squash=.7); m.cyl(x, 11, .9, .5, .8, "iron", n=8); m.torus(x, 7.2, .9, 1.5, .18, "led_green" if i != 1 else "led_amber", n=12, m=5, glow=1)
    m.cbox((-7.2, 5, -6.4), (7.2, 15, -2.4), "char_p", 1.2, .8); m.cbox((-6.6, 12.8, -3.4), (6.6, 16.2, 2.8), "white", 1.2, .6); m.box((-6.65, 14.4, -2.4), (6.65, 15, 2), "green"); [tete(m, x, i) for i, x in enumerate((-4.8, 0, 4.8))]
    [m.hose([(x, 15.8, -.6), (x, 17.2, -2), (x, 15.6, -5)], .5, "hose_o" if i else "rubber") for i, x in enumerate((-3.4, 3.4))]; scr(m, 0, 14.4, 3.1, 4.4, 2.2, "fs_bot", d=.5, lip=.35); dec(m, 0, 2.8, 6.05, 7, 1.3, "f_bot"); [lamp(m, 5.2 + i * 1.1, 2.8, 6, c, .35) for i, c in enumerate(("green", "amber"))]

def depress(m, on):
    """Dépressuriseur : grande turbine horizontale sous grille, volutes et bandes de danger."""
    base(m, "dark", 1.2); m.cbox((-7.6, 1.2, -7.6), (7.6, 10.4, 7.6), "white_p", 2.2, .6); m.box((-5.4, 1.6, 7.55), (5.4, 2.5, 7.68), "hazard", faces=("south",)); m.box((-5.4, 8.8, 7.55), (5.4, 9.4, 7.68), "gold", faces=("south",)); scr(m, -2, 5.8, 7.7, 6, 4, "fs_dep1" if on else "fs_dep", d=.5, lip=.5); lamp(m, 3.6, 7, 7.6, "red" if on else "green", .7); m.cyl(3.6, 4.6, 7.9, .9, .7, "red", "z", 10)
    for ry in (90, 180, 270):
        with m.at(0, 0, 0, ry=ry): m.cbox((-4.6, 3, 7.4), (4.6, 8.4, 7.75), "char", .8, axis="z"); m.box((-4, 3.6, 7.76), (4, 7.8, 7.85), "ribs_d", faces=("south",))
    m.lathe([(6.8, 10.2), (7, 11), (6.6, 12), (5.6, 12.2)], "char", 20); m.cyl(0, 10.7, 0, 5.7, .5, "black", n=20)
    with m.group("", (0, 11.4, 0), "y", 4.2): m.cyl(0, 11.4, 0, 1.5, .8, "orange", n=8); [pale(m, 0, 11.4, 0, 5.3, a, "steel", "y", 1.4) for a in range(0, 360, 45)]
    m.torus(0, 12.1, 0, 5.9, .4, "led_red" if on else "steel", n=24, m=6, glow=on); [m.torus(0, 12.5, 0, r_, .16, "steel", n=20, m=4) for r_ in (2, 3.8)]; m.radial(4, lambda i: m.sweep([(0, 12.5, .6), (0, 12.5, 6.4)], .22, "steel", 5)); m.dome(0, 12.4, 0, 1.2, "orange", n=10, steps=2, squash=.6)
    for x in (-6.4, 6.4):
        for z in (-6.4, 6.4): m.cyl(x, 11, z, 1, 1.4, "steel", n=8)
REG["depressurizer_on"] = (lambda m: depress(m, True), dict(item=False)); REG["depressurizer_off"] = (lambda m: depress(m, False), dict(item="depressurizer"))

@reg()
def ergol_catalyst(m):
    """Catalyseur d'ergols : tour de réaction, chambre incandescente, tuyauterie enroulée."""
    base(m, "dark"); m.cbox((-7, 1.4, -7), (7, 4.4, 7), "white_p", 1.8, .8); m.box((-4.4, 3.2, 6.9), (4.4, 3.7, 7.1), "orange"); m.lathe([(4.8, 4.2), (5, 5), (4.2, 6)], "steel", 16); coeur(m, 0, 8.4, -1)
    with m.at(0, 0, -1): m.radial(6, lambda i: m.cbox((-.45, 5.4, 3), (.45, 11.6, 4.1), "char", .2)); m.lathe([(4.4, 11), (4.6, 12), (3.4, 14.2), (2, 16.4), (1.5, 19)], ["steel", "white", "orange", "steel"], 16); m.lathe([(1.5, 19), (1.8, 19.4), (1.8, 20)], "char", 12); m.cyl(0, 20, 0, 1.4, .2, "led_orange", n=12, glow=1)
    for q, c in ((-1, "copper"), (1, "steel")): m.cyl(q * 5.4, 8, 3.6, 1.6, 6.8, "red" if q < 0 else "blue", n=10); m.dome(q * 5.4, 11.4, 3.6, 1.6, "steel", n=10, steps=2, squash=.7); m.pipe([(q * 5.4, 12.2, 3.6), (q * 5.4, 14.6, 3.6), (q * 5.4, 14.6, -1), (q * 2.6, 14.6, -1)], .55, c, 1.2)
    scr(m, 0, 6, 6, 4.8, 3.2, "fs_erg", rx=-22, d=.6, lip=.4); dec(m, 0, 2.4, 7.05, 5, 1.2, "f_erg")

@reg()
def biowaste(m):
    """Conteneur biologique : cuve jaune nervurée, couvercle à pédale, hublot."""
    m.cbox((-6.4, 0, -6), (6.4, 1.4, 6), "char", 1.4, .4); m.cbox((-6, 1.2, -5.6), (6, 11.4, 5.6), "gold", 1.6, .2, 1.2); [m.cbox((x - .5, 1.8, -5.9), (x + .5, 10.8, 5.9), "gold", .2) for x in (-3.8, 3.8)]; m.cbox((-6.6, 11.2, -6.2), (6.6, 13, 6.2), "char", 1.4, .3); m.cbox((-5.4, 12.8, -5), (5.4, 14.4, 5), "gold", 1.4, 1)
    m.cyl(0, 7, 5.6, 2.4, .7, "char", "z", 16); m.cyl(0, 7, 5.9, 1.9, .4, "led_green", "z", 14, glow=1); m.torus(0, 7, 6.1, 1.4, .22, "gold", "z", 14, 5); [m.cyl(math.cos(math.radians(90 + 120 * i)) * 1.0, 7 + math.sin(math.radians(90 + 120 * i)) * 1.0, 6.15, .55, .3, "black", "z", 8) for i in range(3)]
    dec(m, 0, 3, 5.65, 6, 1.3, "f_bio"); m.cbox((-2.4, .3, 5.6), (2.4, 1.2, 7.4), "steel", .4); m.cbox((-2, 11.6, 6), (2, 12.6, 7), "steel", .3); [m.cyl(x, 12.2, -6.2, .7, 2, "steel", "x", 8) for x in (-3.4, 3.4)]
