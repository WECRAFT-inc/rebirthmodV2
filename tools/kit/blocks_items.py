# ================================================================ objets tenus en main (centre à y = 8 ; « aim » : pointe vers l'avant, +z)
S_, A_ = dict(floor=False, hand="show"), dict(floor=False, hand="aim", view=(18, 250)); T_ = dict(floor=False, hand="show", view=(12, 200))
def cross_tex(name, bg, fg):
    im = Image.new("RGBA", (24, 24), h(PAL.get(bg, bg))); d = ImageDraw.Draw(im); d.rectangle([9, 3, 14, 20], fill=h(fg)); d.rectangle([3, 9, 20, 14], fill=h(fg)); AT.put(name, im)
cross_tex("x_red", "#eef1f3", "#d8322f"); cross_tex("x_white", "teal", "#ffffff"); cross_tex("x_grn", "#eef1f3", "#1f9a5a")
def striped(name, a, b, n=4):
    im = Image.new("RGBA", (64, 64), h(a)); d = ImageDraw.Draw(im); [d.rectangle([0, y, 63, y + n // 2 - 1], fill=h(b)) for y in range(0, 64, n)]; AT.put(name, im)
striped("gauze", "#f3efe6", "#d9d2c2"); striped("filt", "#efe6c8", "#c9ba8a", 8); striped("filt_d", "#4a4438", "#241f18", 8); striped("cloth", "#3d4756", "#343d4a", 6)
for n_, t, bg, fg in (("i_morph", "MORPHINE", "blue", "#ffffff"), ("i_med", "MÉDIC.", "cyan", "#ffffff"), ("i_o", "O NEG", "white", "#c02a2a"), ("i_o2", "O2", "teal", "#ffffff"), ("i_co2", "CO2", "white", "#22282f"), ("i_feu", "CO2", "white", "#c02a2a"), ("i_ln", "LN2", "white", "#2b62b8"), ("i_am", "MN", "char", "#d9a2ff"), ("i_kit", "KIT", "char", "#8dffb0"), ("i_npk", "NPK", "green", "#ffffff"), ("i_man", "MANUEL", "navy", "#e8b524"), ("i_id", "IDENTITÉ", "white", "#22405e")): label(n_, t, bg, fg, 14)
screen("is_key", "RÉSEAU", "blue", 48, 40, "hex"); screen("is_cam", "REC", "red", 56, 40, "map"); screen("is_link", "LIER", "cyan", 48, 40, "map"); screen("is_kit", "BYPASS", "green", 64, 40, "graph"); screen("is_zone", "ZONE", "orange", 48, 40, "map"); screen("is_rem", "DRONE", "cyan", 64, 40, "map"); screen("is_mot", "MVT", "red", 48, 36, "graph"); screen("is_plan", "BALISE", "cyan", 64, 56, "map"); screen("is_rep", "ANALYSE", "teal", 64, 80, "text") if "teal" in GLOW else screen("is_rep", "ANALYSE", "cyan", 64, 80, "text"); screen("is_door", "PORTE", "orange", 40, 32, "bars")

# ---------------------------------------------------------------- médical
@reg(**S_)
def medkit(m):
    m.cbox((-6.4, 3.4, -2.6), (6.4, 12, 2.6), "white", 1.4, axis="z"); m.box((-6.45, 7.4, -2), (6.45, 8, 2), "teal"); [m.cbox((x - .9, 3.2, -2.9), (x + .9, 12.2, 2.9), "char", .4) for x in (-5, 5)]; m.cyl(0, 7.7, 2.7, 3.1, .5, "char", "z", 16); m.cyl(0, 7.7, 3, 2.7, .3, "white", "z", 16); m.box((-.7, 5.6, 3.1), (.7, 9.8, 3.35), "led_red", glow=True); m.box((-2.1, 7, 3.1), (2.1, 8.4, 3.35), "led_red", glow=True)
    m.sweep(m.path([(-2.6, 11.8, 0), (-2.4, 14, 0), (2.4, 14, 0), (2.6, 11.8, 0)], .8), .55, "rubber", 8)
def seringue(m, liquid=None, glow=0):
    with m.at(0, 8, 0, rz=-42):
        m.cyl(0, 0, 0, 1.5, 7.4, "glass", n=12, alpha=.45)
        if liquid: m.cyl(0, -.9, 0, 1.12, 5, liquid, n=10, glow=glow)
        m.cyl(0, 2.9, 0, 1.2, .7, "rubber", n=10); m.cyl(0, 5, 0, .45, 4, "steel", n=8); m.cyl(0, 7.2, 0, 1.5, .6, "teal", n=12); m.cbox((-2.4, 3.5, -.7), (2.4, 4.2, .7), "teal", .3); m.lathe([(.5, -5.4), (.9, -4.5), (1.5, -3.7)], ["teal", "steel"], 10); m.cyl(0, -7, 0, .16, 3.6, "steel", n=5); m.torus(0, -3.5, 0, 1.5, .2, "steel", n=12, m=5)
        for y in (-2, -.6, .8): m.box((-.5, y, 1.42), (.5, y + .22, 1.6), "char")
REG["syringe"] = (lambda m: seringue(m, "plasma_cyan"), S_); REG["blood_sample"] = (lambda m: tubeS(m), S_)
def tubeS(m):
    with m.at(0, 8, 0, rz=-34): m.cyl(0, .4, 0, 1.7, 9, "glass", n=12, alpha=.42); m.cyl(0, -1, 0, 1.3, 5.6, "red", n=10); m.dome(0, -4.1, 0, 1.68, "red", n=12, steps=3, up=False); m.cyl(0, 5.6, 0, 2.1, 2, "violet", n=12); m.torus(0, 4.8, 0, 2.1, .25, "white", n=12, m=5); m.cbox((-1.75, .4, -.2), (1.75, 3, 1.85), "white", .3); dec(m, 0, 1.7, 1.9, 2.8, 1.5, "i_o")
@reg(**S_)
def morphine(m):
    """Auto-injecteur : corps bleu, fenêtre, capuchon orange."""
    with m.at(0, 8, 0, rz=-34): m.cyl(0, 0, 0, 2, 8, "white", n=12); m.cyl(0, -.2, 0, 2.06, 3.4, "blue", n=12); m.cyl(0, 5, 0, 1.6, 2.4, "orange", n=12); m.cyl(0, 6.4, 0, 1.1, .6, "char", n=10); m.lathe([(1.1, -7), (1.4, -5.2), (2, -4)], ["steel", "char"], 12); m.box((-.8, -1.4, 1.9), (.8, 1, 2.2), "led_cyan", glow=True); m.torus(0, 3.4, 0, 2.05, .22, "steel", n=14, m=5); m.torus(0, -3.4, 0, 2.05, .22, "steel", n=14, m=5)
@reg(**S_)
def medicine(m):
    m.cyl(0, 6.6, 0, 3.8, 8, "orange", n=14); m.cyl(0, 6.4, 0, 3.9, 4.6, "white", n=14); dec(m, 0, 6.4, 3.95, 4.2, 1.5, "i_med"); m.cyl(0, 11.6, 0, 4.1, 2.4, "white", n=16); m.torus(0, 10.6, 0, 4.1, .3, "teal", n=18, m=5); m.radial(12, lambda i: m.box((-.25, 10.8, 3.9), (.25, 12.6, 4.35), "pearl")); m.cyl(0, 12.9, 0, 2.8, .3, "teal", n=14); m.box((-1.6, 13, -.4), (1.6, 13.2, .4), "white"); m.box((-.4, 13, -1.6), (.4, 13.2, 1.6), "white")
@reg(**S_)
def bandage(m):
    with m.at(0, 8, 0, rx=0): m.cyl(0, .4, 0, 4.4, 5.4, "gauze", "x", 18); m.cyl(2.75, .4, 0, 3, .2, "white", "x", 16); m.cyl(2.9, .4, 0, 1.4, .3, "char", "x", 12); m.torus(2.8, .4, 0, 3.6, .18, "gauze", "x", 16, 4); m.box((-2.7, -4.2, 0), (2.7, -3.6, 6.4), "gauze"); m.box((-2.7, -4.25, 5.8), (2.7, -3.5, 6.6), "teal"); m.cbox((-1.6, .2, 3.9), (1.6, 3.2, 4.7), "white", .3, axis="z"); m.box((-.35, .6, 4.7), (.35, 2.8, 4.85), "red"); m.box((-1.1, 1.35, 4.7), (1.1, 2.05, 4.85), "red")
@reg(**S_)
def splint(m):
    with m.at(0, 8, 0, rz=-18): [m.cbox((x - .9, -6.6, -.6), (x + .9, 6.6, .6), "steel", .5) for x in (-2.6, 2.6)]; [m.cbox((x - .5, -6, .5), (x + .5, 6, .9), "orange", .2) for x in (-2.6, 2.6)]; [(m.cbox((-4, y - 1, -1.1), (4, y + 1, 1.3), "cloth", .5), m.cbox((-.9, y - 1.2, 1.1), (.9, y + 1.2, 1.9), "teal", .3)) for y in (-4, 0, 4)]
@reg(**S_)
def blood_bag(m):
    m.cbox((-4.2, 3.6, -1.4), (4.2, 12.4, 1.4), "red", 1.3, .4, .8); m.cbox((-4.5, 11.6, -.7), (4.5, 14, .7), "white", .5); m.box((-1.2, 12.6, -.8), (1.2, 13.2, .8), "char"); m.cbox((-2.8, 6.2, 1.2), (2.8, 10, 1.6), "white", .3, axis="z"); dec(m, 0, 8.9, 1.65, 4.4, 1.4, "i_o"); [m.box((-2, 6.8 + i * .6, 1.6), (1.2, 7 + i * .6, 1.66), "steel") for i in range(2)]; [m.cyl(x, 3.2, 0, .5, 1.2, "steel", n=8) for x in (-1.8, 1.8)]; m.sweep(m.path([(-1.8, 2.8, 0), (-1.8, 1, 0), (1, .4, .6), (4.6, 2, 0), (5.2, 6, 0)], .9), .34, "red", 6); m.cyl(1.8, 2.4, 0, .7, 1, "blue", n=8)
@reg(**S_)
def body_bag(m):
    """Housse mortuaire roulée et sanglée."""
    m.cyl(0, 8, 0, 3.6, 13, "cloth", "x", 14); [m.torus(x, 8, 0, 3.7, .4, "char", "x", 16, 5) for x in (-4, 4)]; [m.cbox((x - .8, 7, 3.2), (x + .8, 9, 4.4), "steel", .3) for x in (-4, 4)]; m.sweep(m.path([(-3.4, 11.4, 0), (-3, 13.6, 0), (3, 13.6, 0), (3.4, 11.4, 0)], .8), .45, "rubber", 6); m.box((-6.4, 9.6, 3), (6.4, 9.9, 3.3), "steel"); m.cbox((-1.8, 6.4, 3.3), (1.8, 8.8, 3.9), "white", .3, axis="z"); [m.torus(q * 6.55, 8, 0, r_, .2, "char", "x", 14, 4) for q in (-1, 1) for r_ in (1.2, 2.4)]
# ---------------------------------------------------------------- cuves et cartouches
def bouteille(m, c, tex, r=2.7, L=8, ring="cyan", valve="steel"):
    m.cyl(0, 6.6, 0, r, L, c, n=14); m.dome(0, 6.6 + L / 2, 0, r, "white", n=14, steps=3, squash=.7); m.cyl(0, 2.4, 0, r + .3, 1.2, "char", n=14); m.torus(0, 6.6 + L / 2, 0, r, .28, "steel", n=16, m=5); m.torus(0, 4.6, 0, r + .05, .2, "led_" + ring, n=16, m=5, glow=1); m.cyl(0, 7 + L / 2 + r * .7, 0, .9, 1.4, "steel", n=10); m.cbox((-1.5, 7.4 + L / 2 + r * .7, -.8), (1.5, 8.9 + L / 2 + r * .7, .8), "char", .3); m.cyl(2, 8.1 + L / 2 + r * .7, 0, .9, .7, valve, "x", 10); m.cyl(-1.9, 8.1 + L / 2 + r * .7, 0, .5, .8, "steel", "x", 8); dec(m, 0, 7.6, r + .05, r * 1.15, 1.7, tex)
REG["gas_cylinder"] = (lambda m: bouteille(m, "blue", "i_o2", valve="red"), S_)
@reg(**S_)
def cryo_bottle(m):
    m.lathe([(3.4, 1), (3.6, 1.8), (3.6, 10), (2.6, 12), (1.7, 12.6)], ["char", "white_p", "white", "steel"], 14); m.torus(0, 3.4, 0, 3.65, .22, "led_blue", n=16, m=5, glow=1); m.torus(0, 9.4, 0, 3.65, .3, "steel", n=16, m=5); m.cyl(0, 13.2, 0, 1.9, 1.6, "char", n=12); m.cyl(0, 14.4, 0, 1.2, .8, "blue", n=10); m.cbox((-1, 4.6, 3.3), (1, 8.4, 3.8), "dark", .3, axis="z"); [m.box((-.6, 5 + i * .8, 3.8), (.6, 5.5 + i * .8, 3.95), "led_cyan" if i < 3 else "char", glow=i < 3) for i in range(4)]; [m.sweep(m.path([(q * 1.6, 12.6, 0), (q * 4, 13, 0), (q * 4.4, 10, 0), (q * 3.5, 8.6, 0)], .9), .4, "steel", 6) for q in (-1, 1)]
@reg(**S_)
def antimatter_capsule(m):
    m.cyl(0, 8, 0, 2, 7, "plasma_violet", n=12, glow=1); m.lathe([(2.8, 4.6), (2.8, 11.4)], "glass", 14, alpha=.35); [(m.lathe([(3.2, 8 + q * 3.4), (3.6, 8 + q * 4.2), (3.4, 8 + q * 5.6), (2, 8 + q * 6.6)][::q], ["steel", "char", "gold"][::q], 14), m.torus(0, 8 + q * 4.6, 0, 3.6, .24, "led_violet", n=16, m=5, glow=1)) for q in (-1, 1)]; m.radial(3, lambda i: m.cbox((-.45, 3.8, 2.9), (.45, 12.2, 3.7), "char", .2)); m.cyl(0, 15, 0, 1.2, .9, "gold", n=10)
@reg(**S_)
def lifepack(m):
    """Recharge d'air dorsale : deux bouteilles carénées, jauge, embout."""
    for x in (-2.2, 2.2): m.cyl(x, 7, 0, 2, 8.6, "cyan", n=12); m.dome(x, 11.3, 0, 2, "white", n=12, steps=3, squash=.8); m.dome(x, 2.7, 0, 2, "char", n=12, steps=2, squash=.6, up=False); m.torus(x, 4.4, 0, 2.05, .2, "led_cyan", n=14, m=5, glow=1)
    m.cbox((-1.6, 3.4, 1), (1.6, 11, 2.6), "white", .5, axis="z"); m.box((-.7, 4.4, 2.6), (.7, 8.6, 2.75), "dark"); [m.box((-.5, 4.6 + i, 2.75), (.5, 5.3 + i, 2.85), "led_green" if i else "led_amber", glow=True) for i in range(4)]; m.cyl(0, 9.8, 2.7, .7, .5, "red", "z", 8); m.cbox((-2.4, 12.4, -.9), (2.4, 13.6, .9), "char", .4); m.cyl(0, 14.2, 0, .9, 1.4, "steel", n=10); m.hose([(0, 14.8, 0), (2, 16, 0), (4.8, 14, .4), (4.6, 10, 1.6)], .45, "rubber")
def filtre(m, dirty):
    m.cbox((-4.4, 2, -2), (4.4, 3.6, 2), "char", .7); m.cbox((-4.4, 12.4, -2), (4.4, 14, 2), "char", .7); [m.cbox((x - .4, 3.4, -1.8), (x + .4, 12.6, 1.8), "steel", .2) for x in (-3.9, 3.9)]; tx = "filt_d" if dirty else "filt"
    for i in range(8): x = -3.1 + i * .89; m.box((x - .3, 3.6, -1.5 + (i % 2) * .3), (x + .3, 12.4, 1.2 + (i % 2) * .4), tx)
    m.cbox((-1.6, 14, -.8), (1.6, 15, .8), "rubber", .3); m.box((-2.4, 2.5, 2), (2.4, 3.1, 2.1), "led_red" if dirty else "led_green", glow=True); m.box((-2.8, 12.9, 2), (2.8, 13.5, 2.1), "red" if dirty else "teal")
    if dirty: [m.ball(x, y, 1.5, r_, "black", 7, 4) for x, y, r_ in ((-1.6, 6, 1), (1.4, 8.4, 1.3), (-.6, 10.6, .8), (2.6, 5, .7))]
REG["filter_cartridge"] = (lambda m: filtre(m, False), S_); REG["clogged_filter"] = (lambda m: filtre(m, True), S_)
@reg(**S_)
def fertilizer(m):
    m.cbox((-4.4, 2, -2.6), (4.4, 12.4, 2.6), "sand", 1.2, 1.2, .5); m.cbox((-3.6, 12, -1), (3.6, 14.2, 1), "sand", .5); m.box((-3.8, 12, -1.1), (3.8, 12.7, 1.1), "green"); m.cbox((-3, 4.4, 2.4), (3, 10, 2.8), "white", .4, axis="z"); dec(m, 0, 5.6, 2.85, 4.4, 1.5, "i_npk"); m.sweep(m.path([(0, 6.7, 2.9), (0, 8.4, 3)], .6), .22, "green", 6); [m.ball(q * .9, 8.4 + (.5 if q > 0 else 0), 2.95, .75, "green", 8, 4) for q in (-1, 1)]
@reg(**S_)
def carbon(m):
    """Tas de blocs de charbon, arêtes franches."""
    rr = random.Random(9)
    for x, y, z, s_, c in ((-3.2, 4.4, .6, 4.6, "char"), (2.6, 4, 1.2, 4.2, "iron"), (.2, 4.2, -2.6, 4.8, "char"), (-1, 7.6, -.2, 4.2, "gun"), (2.6, 6.8, -1.6, 3, "char"), (-.4, 3, 3.4, 2.4, "gun"), (.6, 10.4, .2, 2.6, "iron"), (-5, 3, 3, 1.8, "gun")):
        with m.at(x, y, z, ry=rr.randrange(-35, 35), rx=rr.randrange(-24, 24), rz=rr.randrange(-20, 20)): m.box((-s_ / 2, -s_ / 2, -s_ / 2), (s_ / 2, s_ / 2, s_ / 2), c)
@reg(**S_)
def exotite(m):
    for x, z, H_, r_, a in ((0, 0, 12.5, 2.2, 4), (-3, .6, 8, 1.5, 20), (2.9, .4, 9, 1.6, -18), (.8, 2.4, 6, 1.3, -6), (-1.4, -2, 7, 1.3, 12)):
        with m.at(x, 1.6, z, rz=a): m.lathe([(r_ * .7, 0), (r_, H_ * .3), (r_ * .9, H_ * .72), (.05, H_)], ["plasma_violet", "violet", "plasma_violet"], 6, glow=0); m.lathe([(r_ * .45, H_ * .3), (r_ * .5, H_ * .6)], "led_violet", 6, glow=1)
    m.lathe([(4.4, 0), (4.8, 1), (3.4, 2.4), (.1, 2.6)], "char", 8)
@reg(**S_)
def repair_parts(m):
    """Lot de pièces : engrenage, circuit, rouleau de câble, boulon."""
    m.cbox((-6, 2.4, -3.6), (6, 4.4, 3.6), "char", .8); m.cyl(-2.8, 8.4, -.6, 3.4, 1.4, "steel", "z", 14); m.cyl(-2.8, 8.4, -.6, 1.2, 1.8, "char", "z", 10)
    for i in range(9): t = math.radians(40 * i); m.cbox((-2.8 + math.cos(t) * 3.7 - .6, 8.4 + math.sin(t) * 3.7 - .6, -1.2), (-2.8 + math.cos(t) * 3.7 + .6, 8.4 + math.sin(t) * 3.7 + .6, .0), "steel", .2)
    with m.at(3, 8, .4, rz=-10): m.cbox((-2.4, -3.4, -.3), (2.4, 3.4, .3), "green", .3, axis="z"); m.box((-1.2, -.6, .3), (1.2, 1.8, .9), "black"); [m.box((-2 + i * .9, -3, .3), (-1.5 + i * .9, -2.2, .5), "gold") for i in range(5)]; m.box((-1.8, 2.3, .3), (-.8, 2.9, .5), "led_green", glow=True); m.cyl(1.4, 2.5, .6, .5, .6, "copper", "z", 8)
    m.torus(-3, 5.4, 2.4, 1.6, .6, "copper", n=14, m=6); m.cyl(2.4, 5, 2.4, .7, 2, "steel", "x", 8); m.cyl(1.2, 5, 2.4, 1.2, .8, "iron", "x", 6)
@reg(**S_)
def hull_module(m):
    """Module de coque : tuile blindée à bords fuyants, isolant jaune, longerons et poignées de pose."""
    m.cbox((-6.6, 2, -1.2), (6.6, 14, .6), "iron", 1.2, axis="z"); m.cbox((-6, 2.6, .6), (6, 13.4, 2), "white_p", 1.6, axis="z"); m.cbox((-4.4, 4.2, 2), (4.4, 11.8, 2.6), "white", .8, axis="z")
    m.box((-6.05, 3.6, -2.4), (6.05, 12.4, -1.2), "sand"); [m.box((x - .5, 2.6, -3), (x + .5, 13.4, -1.4), "steel") for x in (-4.4, 0, 4.4)]
    [m.cyl(x, y, 1.9, .6, .6, "steel", "z", 6) for x in (-5, 5) for y in (4, 12)]; m.box((-3.6, 5, 2.6), (3.6, 6, 2.72), "hazard", faces=("south",)); m.box((-3, 9.6, 2.6), (.4, 11, 2.75), "dark", faces=("south",)); m.box((1.4, 10, 2.6), (3, 10.6, 2.9), "led_amber", glow=True)
    for q in (-1, 1): m.sweep(m.path([(q * 5.6, 6, 1.4), (q * 7.4, 6.4, 1.6), (q * 7.4, 9.6, 1.6), (q * 5.6, 10, 1.4)], .7), .45, "amber", 5)
# ---------------------------------------------------------------- outils
def crosse(m, z, y0, y1, c="rubber", w=1.05, trig="orange"):
    with m.at(0, y1, z, rx=14): m.cbox((-w, y0 - y1, -1.5), (w, 0, 1.5), c, .6); m.cbox((-w * 1.15, y0 - y1 - .5, -1.7), (w * 1.15, y0 - y1 + .5, 1.7), "char", .3)
    m.box((-.3, y1 - 2, z + 1.8), (.3, y1 - .2, z + 2.3), trig); m.sweep(m.path([(0, y1 - .2, z + 3.4), (0, y1 - 2.6, z + 3.2), (0, y1 - 2.8, z + 1.2)], .7), .25, "char", 5)
@reg(**A_)
def hull_cutter(m):
    """Découpeur de coque : corps orange, réservoirs, buse triple et arc bleu."""
    m.cbox((-2, 7, -5), (2, 11.4, 3.4), "orange", 1, axis="z"); m.cbox((-2.2, 8.2, -5.4), (2.2, 10.4, -3), "char", .6, axis="z"); [m.box((-2.06, 7.8 + i * .9, -2), (2.06, 8.2 + i * .9, .8), "dark") for i in range(3)]; m.cyl(0, 9.2, 4.2, 1.7, 1.8, "char", "z", 12); m.cyl(0, 9.2, 5.8, 1.1, 2, "steel", "z", 10); m.lathe([], []) if False else None
    for i in range(3): t = math.radians(90 + 120 * i); m.sweep([(math.cos(t) * 1.5, 9.2 + math.sin(t) * 1.5, 4.4), (math.cos(t) * 1.6, 9.2 + math.sin(t) * 1.6, 6.8), (math.cos(t) * .8, 9.2 + math.sin(t) * .8, 8.2)], .3, "steel", 6)
    m.cyl(0, 9.2, 7.2, .5, 1.6, "led_cyan", "z", 8, glow=1); m.cyl(0, 9.2, 8.6, .3, 1.6, "led_white", "z", 6, glow=1); m.sweep(m.path([(0, 11, -4), (0, 13.2, -3), (0, 13.2, 1.6), (0, 11.2, 2.6)], .9), .5, "rubber", 7); m.cyl(-2.6, 7.4, -1.4, .95, 5, "blue", "z", 10); m.cyl(2.6, 7.4, -1.4, .95, 5, "red", "z", 10); m.box((2, 9.4, -4.6), (2.1, 10.6, -2.6), "led_green", glow=True); crosse(m, -2.6, 2.6, 7.2); m.box((-1.4, 11.35, -1.6), (1.4, 11.5, .6), "hazard", faces=("up",))
@reg(**A_)
def door_tool(m):
    """Clé de manœuvre des portes : manche isolé, tête motorisée à mandrin."""
    m.cbox((-1.3, 6.8, -6.6), (1.3, 9.4, 1), "red", .8, axis="z"); [m.torus(0, 8.1, z, 1.45, .3, "rubber", "z", 12, 5) for z in (-5.6, -4.4, -3.2, -2)]; m.cbox((-1.9, 6.2, .6), (1.9, 10, 4.4), "char", .8, axis="z"); m.cyl(0, 8.1, 5, 1.6, 1.4, "steel", "z", 12); m.cyl(0, 8.1, 6.4, 1.1, 1.6, "iron", "z", 6); m.torus(0, 8.1, 5.7, 1.6, .2, "led_orange", "z", 14, 5, glow=1)
    for q in (-1, 1): m.cbox((q * 1.3 - .4, 7.4, 6.6), (q * 1.3 + .4, 8.8, 9), "steel", .2)
    with m.at(1.95, 8.4, 2.4, ry=90): m.face(((-1.4, -1, 0), (1.4, -1, 0), (1.4, 1.1, 0), (-1.4, 1.1, 0)), "is_door", 1, stretch=True)
    with m.at(-1.95, 8.4, 2.4, ry=-90): m.face(((-1.4, -1, 0), (1.4, -1, 0), (1.4, 1.1, 0), (-1.4, 1.1, 0)), "is_door", 1, stretch=True)
    m.cyl(0, 10.2, 2.4, .8, .5, "amber", n=10); m.cyl(0, 8.1, -7, 1.2, .8, "char", "z", 10)
@reg(**A_)
def screen_linker(m):
    m.cbox((-1.2, 3, -5), (1.2, 7.4, -2.4), "rubber", .6); m.cbox((-2, 7, -5.4), (2, 10.4, 3), "white", .9, axis="z"); m.box((-2.05, 7.8, -4.6), (2.05, 8.3, 2.2), "teal"); m.cyl(0, 8.7, 3.6, 1.7, 1.4, "char", "z", 12); m.cyl(0, 8.7, 4.5, 1.2, .6, "led_cyan", "z", 12, glow=1); scr(m, 0, 12.2, -4, 4, 3, "is_link", ry=180, rx=0, d=.6, lip=.4); m.cbox((-.8, 10, -3.8), (.8, 11.4, -2.8), "steel", .2); m.sweep([(1.4, 10, 1.6), (1.6, 13.6, 2)], .16, "black", 5); m.cyl(1.6, 13.8, 2, .35, .5, "led_red", n=6, glow=1); m.box((-.3, 5.4, -2.3), (.3, 6.8, -1.8), "teal")
@reg(**S_)
def zone_marker(m):
    """Balise de zone : piquet, tête lumineuse et écran."""
    with m.at(0, 8, 0, rz=-30):
        m.cyl(0, -3.4, 0, .75, 7, "iron", n=8); m.lathe([(.05, -8.6), (.75, -6.9)], "steel", 8); [m.cyl(0, y, 0, .95, .6, "orange", n=8) for y in (-5, -3, -1)]; m.cbox((-3, 0, -1.6), (3, 6, 1.6), "char", 1, axis="z"); m.box((-3.05, 4.6, -1.2), (3.05, 5.2, 1.2), "orange"); m.face(((-2.2, .7, 1.65), (2.2, .7, 1.65), (2.2, 4.4, 1.65), (-2.2, 4.4, 1.65)), "is_zone", 1, stretch=True); m.cyl(0, 6.8, 0, 1.5, 1.6, "led_orange", n=10, glow=1); m.cyl(0, 7.8, 0, 1.7, .5, "char", n=10)
@reg(**T_)
def intrusion_kit(m):
    m.cbox((-5.4, 3, -1.4), (5.4, 11.6, 1.4), "char", 1, axis="z"); [m.cbox((x - .9, 2.8, -1.7), (x + .9, 11.8, 1.7), "rubber", .4) for x in (-5, 5)]; m.face(((-3.6, 6, 1.45), (3.6, 6, 1.45), (3.6, 10.6, 1.45), (-3.6, 10.6, 1.45)), "is_kit", 1, stretch=True); [m.cyl(-3 + i * 2, 4.4, 1.5, .6, .4, c, "z", 8) for i, c in enumerate(("red", "amber", "green", "steel"))]
    m.cable([(-3, 11.6, 0), (-4, 14.4, .6), (-1, 15.4, .4), (0, 13, 1.4)], .28, "red"); m.cable([(2.6, 11.6, 0), (4.4, 13.6, 0), (2.2, 15.4, .8), (.6, 13.4, 1.4)], .28, "green"); m.cbox((-.8, 11.6, .8), (1.4, 13.4, 2), "steel", .2); [m.cyl(x, 15.4, .5, .3, .9, "gold", n=6) for x in (-1, 2.2)]; m.cyl(4, 12.6, 0, .25, 2.4, "black", n=5)
@reg(**S_)
def network_key(m):
    with m.at(0, 8, 0, rz=-28): m.cbox((-2.8, .4, -.9), (2.8, 7, .9), "navy", 1, axis="z"); m.box((-2.85, 1.2, -.6), (2.85, 1.7, .6), "cyan"); m.face(((-2, 2.4, .95), (2, 2.4, .95), (2, 6, .95), (-2, 6, .95)), "is_key", 1, stretch=True); m.cbox((-1.5, -1.4, -.8), (1.5, .6, .8), "char", .4); m.box((-1.1, -5.6, -.4), (1.1, -1.2, .4), "steel"); [m.box((-.8 + i * .55, -5.4, .4), (-.45 + i * .55, -2.4, .5), "gold") for i in range(4)]; m.torus(0, 7.9, 0, 1.1, .28, "steel", "z", 12, 5)
@reg(**S_)
def portable_camera(m):
    m.cbox((-5, 4, -2), (5, 11, 2), "char", 1, axis="z"); m.box((-5.05, 9.2, -1.6), (5.05, 9.8, 1.6), "red"); m.cbox((3.2, 3.8, -2.3), (5.4, 11.2, 2.3), "rubber", .6); m.cyl(-.6, 7.2, 2.6, 2.9, 1.4, "white", "z", 16); m.cyl(-.6, 7.2, 3.8, 2.5, 1.4, "char", "z", 16); m.torus(-.6, 7.2, 4.5, 2.2, .25, "steel", "z", 16, 5); m.dome(-.6, 7.2, 4.2, 1.8, "led_blue", "z", 12, 2, .4, glow=1); m.cbox((-2.4, 11, -1.4), (1.4, 12.8, 1.4), "char", .5); m.box((-1.8, 11.5, 1.4), (.8, 12.3, 1.5), "led_white", glow=True); m.cyl(3.6, 11.6, 0, .8, .8, "red", n=10); lamp(m, -4.2, 9.9, 2, "red", .3); m.box((-4.6, 4.6, 2), (-3.8, 8.6, 2.1), "teal")
@reg(**T_)
def drone_remote(m):
    m.cbox((-6.4, 4, -1.6), (6.4, 9.6, 1.6), "char", 1.4, axis="z"); [m.cbox((q * 5 - 1.5, 2, -1.9), (q * 5 + 1.5, 7.4, 1.9), "rubber", .9) for q in (-1, 1)]; scr(m, 0, 7.8, 1.7, 5.6, 3.6, "is_rem", d=.4, lip=.4)
    for q in (-1, 1): m.cyl(q * 4.7, 7.6, 1.8, 1.4, .5, "dark", "z", 12); m.cyl(q * 4.7, 7.6, 2.5, .4, 1.2, "steel", "z", 6); m.dome(q * 4.7, 7.6, 3, .9, "orange", "z", 10, 2, .6); m.sweep([(q * 4, 9.4, 0), (q * 5, 14, -.4)], .3, "black", 6); m.cyl(q * 5.04, 14.2, -.4, .5, .8, "led_orange", n=6, glow=1)
    [m.box((-1.7 + i * 1.3, 4.6, 1.6), (-.9 + i * 1.3, 5.2, 1.8), "led_" + c, glow=True) for i, c in enumerate(("green", "amber", "red"))]
@reg(**S_)
def motion_module(m):
    m.cbox((-4, 3, -2.4), (4, 10, 2.4), "white", 1.2, .8); m.box((-4.05, 4, -1.8), (4.05, 4.6, 1.8), "red"); m.dome(0, 7.4, 2.2, 2.3, "led_red", "z", 12, 3, .7, glow=1); m.torus(0, 7.4, 2.4, 2.5, .35, "char", "z", 16, 6); [m.sweep(arc_(0, 10, 0, r_, 40, 140, 8), .28, "led_cyan", 5, glow=1) for r_ in (2.6, 4.2, 5.8)]; [m.cyl(x, 3.4, 2.4, .35, .3, "steel", "z", 6) for x in (-3, 3)]; m.cyl(0, 10.2, 0, .8, .8, "char", n=8)
@reg(**S_)
def handcuffs(m):
    for q in (-1, 1): m.torus(q * 3.9, 6.6, 0, 2.7, .62, "steel", "z", 18, 7); m.cbox((q * 3.9 - 1.4, 8.6, -1), (q * 3.9 + 1.4, 10.6, 1), "iron", .5, axis="z"); m.cyl(q * 3.9, 9.6, 1.05, .4, .2, "black", "z", 8); m.box((q * 3.9 - .9, 10, 1), (q * 3.9 + .9, 10.3, 1.08), "led_red" if q < 0 else "led_green", glow=True)
    m.torus(-1.6, 11.2, 0, .9, .3, "steel", "z", 10, 5); m.torus(0, 11.6, 0, .9, .3, "steel", "x", 10, 5); m.torus(1.6, 11.2, 0, .9, .3, "steel", "z", 10, 5)
@reg(**S_)
def handcuff_key(m):
    with m.at(0, 8, 0, rz=-40): m.torus(0, 4.6, 0, 2.3, .65, "gold", "z", 16, 7); m.cyl(0, -1.6, 0, .6, 8, "gold", n=8); m.cyl(0, 1.8, 0, .95, .8, "steel", n=8); m.box((0, -5.4, -.35), (2.2, -4.2, .35), "gold"); m.box((0, -3.4, -.35), (1.6, -2.6, .35), "gold"); m.cyl(0, 4.6, 0, .9, .5, "red", "z", 8)
@reg(**S_)
def jetpack(m):
    m.cbox((-2.2, 4, -1.6), (2.2, 13, 1.6), "white_p", .8, axis="z"); m.box((-1.4, 9.4, 1.6), (1.4, 11.6, 1.75), "led_cyan", glow=True); m.box((-1.5, 5.4, 1.6), (1.5, 8, 1.7), "ribs_d", faces=("south",))
    for q in (-1, 1): m.cyl(q * 4.2, 8.8, 0, 2, 7.4, "white", n=12); m.dome(q * 4.2, 12.5, 0, 2, "orange", n=12, steps=3); m.torus(q * 4.2, 10.6, 0, 2.05, .3, "orange", n=14, m=5); m.lathe([(0, 0)] * 2, "steel", 6) if False else None; m.cyl(q * 4.2, 4.4, 0, 1.3, 1.4, "steel", n=10); m.cyl(q * 4.2, 3, 0, 1.4, 1.8, "char", n=12, r2=2.1); m.cyl(q * 4.2, 1.5, 0, 1.1, 1.8, "led_orange", n=8, r2=.2, glow=1) if False else m.cyl(q * 4.2, 2.1, 0, 1.2, .3, "led_cyan", n=10, glow=1); m.cbox((min(q * 2, q * 3), 6.4, -.6), (max(q * 2, q * 3), 7.6, .6), "steel", .2); m.sweep(m.path([(q * 1.8, 12.6, -1.4), (q * 2.4, 13.6, -3), (q * 2.4, 8, -3.4), (q * 1.8, 4.6, -1.6)], 1), .5, "rubber", 6); m.sweep([(q * 5.6, 6.6, .6), (q * 6.4, 6, 3.4)], .35, "char", 6); m.cyl(q * 6.45, 6.3, 3.6, .55, 1.4, "orange", n=8)
@reg(**T_)
def manual(m):
    m.cbox((-4.6, 1.8, -1.2), (4.6, 14.2, 1.2), "navy", .6, axis="z"); m.box((-4.2, 2.1, -.9), (4.75, 13.9, .9), "gauze"); m.box((-4.8, 1.7, -1.3), (-3.4, 14.3, 1.3), "gold"); m.cbox((-2.6, 9.2, 1.1), (3.8, 11.8, 1.5), "char", .3, axis="z"); dec(m, .6, 10.5, 1.55, 5.6, 1.7, "i_man"); m.cyl(.6, 5.6, 1.25, 1.9, .3, "gold", "z", 14); m.cyl(.6, 5.6, 1.4, 1.2, .3, "led_cyan", "z", 6, glow=1); m.box((2.6, .6, -.2), (3.4, 3, .2), "red")
@reg(**T_)
def card_holder(m):
    m.cbox((-5, 3, -1), (5, 10.6, 1), "char", .8, axis="z"); m.box((-5.05, 3.6, -.8), (5.05, 4.2, .8), "gold"); m.cbox((-4.2, 6, -.5), (3.8, 13, .1), "white", .5, axis="z"); m.box((-4, 11.4, .1), (3.6, 12.2, .15), "cyan"); m.cbox((-3.4, 5, .9), (3.4, 9.4, 1.2), "glass" if False else "dark", .3, axis="z"); dec(m, .8, 8.2, 1.25, 4.4, 1.3, "i_id"); m.cbox((-2.9, 5.8, 1.15), (-1.5, 8.8, 1.3), "steel", .2, axis="z"); [m.box((-.8, 5.8 + i * .7, 1.2), (2.4 - i, 6.1 + i * .7, 1.28), "led_cyan" if i else "steel", glow=i > 0) for i in range(2)]
@reg(**T_)
def analysis_report(m):
    m.cbox((-4.4, 1.6, -.8), (4.4, 14, .8), "white", .7, axis="z"); m.face(((-3.7, 2.8, .85), (3.7, 2.8, .85), (3.7, 12.6, .85), (-3.7, 12.6, .85)), "is_rep", 1, stretch=True); m.cbox((-1.8, 13.4, -1), (1.8, 14.8, 1.2), "teal", .3); m.box((-4.45, 5, -.6), (4.45, 9, .6), "teal"); m.cyl(3.9, 2.2, .85, .3, .2, "led_green", "z", 6, glow=1)
@reg(**T_)
def beacon_plan(m):
    m.cbox((-5.4, 2.6, -.7), (5.4, 13, .7), "navy", .7, axis="z"); m.face(((-4.7, 3.4, .75), (4.7, 3.4, .75), (4.7, 12.2, .75), (-4.7, 12.2, .75)), "is_plan", 1, stretch=True); [m.cbox((x - .7, y - .7, -.9), (x + .7, y + .7, 1), "orange", .3) for x in (-5.1, 5.1) for y in (2.9, 12.7)]
def pack(m, c, glyph):
    m.cbox((-6, 2.4, -3), (6, 12, 3), "char_p", 1.2, axis="z"); m.box((-6.05, 10, -2.4), (6.05, 10.7, 2.4), c); [m.cbox((x - .8, 2.2, -3.3), (x + .8, 12.2, 3.3), "steel", .4) for x in (-4.8, 4.8)]; m.cbox((-3.6, 3.6, 2.8), (3.6, 9.4, 3.3), "dark", .5, axis="z"); m.box((-3.4, 2.9, 3), (3.4, 3.4, 3.15), "hazard", faces=("south",)); m.sweep(m.path([(-2.4, 11.8, 0), (-2.2, 13.8, 0), (2.2, 13.8, 0), (2.4, 11.8, 0)], .8), .5, "rubber", 7); glyph()
def g_human(m): m.ball(0, 8.2, 3.3, .85, "led_cyan", 8, 4, glow=1); m.cbox((-1, 4.8, 3.2), (1, 7.2, 3.7), "led_cyan", .4, glow=1)
def g_drone(m): m.box((-1, 6, 3.3), (1, 7, 3.6), "led_cyan", glow=True); [m.torus(x, y, 3.45, .85, .22, "led_cyan", "z", 10, 4, glow=1) for x in (-2, 2) for y in (5.2, 7.9)]
def g_ship(m): m.face(((-2.6, 4.6, 3.5), (0, 5.4, 3.5), (0, 8.8, 3.5), (0, 8.8, 3.5)), "led_cyan", 1); m.face(((0, 5.4, 3.5), (2.6, 4.6, 3.5), (0, 8.8, 3.5), (0, 8.8, 3.5)), "led_cyan", 1)
for n_, c, g in (("human", "teal", g_human), ("drone", "orange", g_drone), ("ship", "gold", g_ship)): REG["airlock_kit_" + n_] = ((lambda c, g: lambda m: pack(m, c, lambda: g(m)))(c, g), S_)
GL = dict(blanc="white", bleu="blue", orange="orange", rouge="red", vert="green", violet="violet")
def glow_(m, g):
    with m.at(0, 8, 0, rz=-42): m.cyl(0, -.4, 0, 1.15, 10.6, "led_" + g, n=10, glow=1); m.dome(0, -5.7, 0, 1.15, "led_" + g, n=10, steps=2, up=False, glow=1); m.cyl(0, 5.8, 0, 1.5, 2.2, "char", n=10); m.cyl(0, 4.8, 0, 1.6, .5, "steel", n=10); m.torus(0, 7.7, 0, .8, .24, "steel", "z", 10, 5); m.cyl(0, -1, 0, 1.3, .4, "char", n=10); m.cyl(0, -.2, 0, 1.3, .4, "char", n=10)
for n_, g in GL.items(): REG["glowstick_" + n_] = ((lambda g: lambda m: glow_(m, g))(g), S_)
@reg(**S_)
def extinguisher(m):
    m.cyl(0, 6.4, 0, 2.9, 9, "red", n=14); m.dome(0, 10.9, 0, 2.9, "red", n=14, steps=3, squash=.6); m.cyl(0, 1.7, 0, 3.1, .8, "char", n=14); m.cyl(0, 6, 0, 2.96, 2.6, "white", n=14); dec(m, 0, 6, 3, 3, 1.7, "i_feu"); m.cyl(0, 13, 0, 1, 1, "steel", n=10); m.cbox((-1, 13.2, -1.4), (1, 14.6, 1.8), "char", .4); m.box((-.5, 14.6, -4.4), (.5, 15.1, 1), "char"); m.box((-.5, 13, -4), (.5, 13.5, -1), "steel"); m.cyl(1.4, 13.8, .4, .9, .5, "steel", "x", 10); dec(m, 1.68, 13.8, .4, 1.3, 1.3, "d_red", ry=90); m.hose([(0, 13.9, 1.8), (0, 13.6, 4), (2.6, 10, 4.2), (3, 6, 2.8)], .45, "rubber"); m.cyl(3, 4.4, 2.8, .7, 3.6, "black", n=8, r2=1.1); m.cyl(-.9, 14, -.4, .5, .3, "gold", "x", 8); m.torus(0, 9.8, 0, 2.95, .2, "steel", n=16, m=5)
# ---------------------------------------------------------------- cartes
def carte(m, c, tex, id_):
    with m.at(0, 8, 0, rz=8):
        m.cbox((-6, -3.8, -.35), (6, 3.8, .35), "white", .8, axis="z"); m.box((-6, 1.8, .35), (6, 3, .42), c, faces=("south",)); m.box((-6, 3.0, .35), (6, 3.3, .45), "led_cyan" if id_ else "led_amber", glow=True, faces=("south",)); m.cbox((-5.2, -2.8, .3), (-2.6, 1, .55), "steel" if id_ else "gold", .3, axis="z")
        if id_: m.ball(-3.9, -.2, .5, .75, "sand", 8, 4); m.cbox((-4.9, -2.7, .5), (-2.9, -1.2, .75), "navy", .3)
        else: [m.box((-5.2, y, .55), (-2.6, y + .12, .6), "char", faces=("south",)) for y in (-1.8, -.6, .4)]
        dec(m, 1.8, .2, .42, 6, 1.4, tex); [m.box((-1.4, -1.6 - i * .8, .35), (4 - i * 1.4, -1.2 - i * .8, .42), "steel", faces=("south",)) for i in range(2)]; m.box((4.2, -2.8, .35), (5.2, -1.8, .5), "led_green", glow=True)
label("i_acc", "ACCÈS", "white", "#22282f", 14); REG["id_card"] = (lambda m: carte(m, "navy", "i_id", True), T_); REG["access_card"] = (lambda m: carte(m, "teal", "i_acc", False), T_)
@reg(**T_)
def chip(m):
    with m.at(0, 8, 0, rz=8): m.cbox((-4.6, -4.6, -.5), (4.6, 4.6, .5), "dark", .8, axis="z"); [m.box((q * (4.6 + o), -3.4 + i * 1.5, -.25), (q * (4.6 + o) + q * 1.0, -2.8 + i * 1.5, .25), "gold") if q > 0 else m.box((-5.6, -3.4 + i * 1.5, -.25), (-4.6, -2.8 + i * 1.5, .25), "gold") for q in (-1, 1) for i in range(5) for o in (0,)]; m.cbox((-2.6, -2.6, .4), (2.6, 2.6, 1.1), "steel", .5, axis="z"); m.box((-1.7, -1.7, 1.1), (1.7, 1.7, 1.25), "led_cyan", glow=True, faces=("south",)); m.cbox((-.8, -.8, 1.1), (.8, .8, 1.5), "dark", .2, axis="z"); [m.box((x - .15, y - .5, .5), (x + .15, y + .5, .6), "led_cyan", glow=True) for x in (-3.6, 3.6) for y in (-3, 0, 3)]
@reg(**T_)
def unit_patch(m):
    P0 = [(-5, 13.4), (5, 13.4), (5, 6.6), (0, 1.6), (-5, 6.6)][::-1]; F = lambda k_, z: [(x * k_, 8 + (y - 8) * k_, z) for x, y in P0]; m.poly(F(1, -.5), F(1, .3), "gold"); m.poly(F(1, .3), F(.93, .6), "gold", caps=(None, None)); m.poly(F(.88, .3), F(.86, .55), "navy", caps=(None, "navy")); m.poly(F(.86, -.6), F(1, -.5), "navy", caps=("navy", None)); m.poly(F(.93, .6), F(.88, .3), "gold")
    for i in range(5): t = math.radians(90 + 72 * i); t1, t2 = t - math.radians(36), t + math.radians(36); c_ = (0, 8.6); m.face(((c_[0], c_[1], 1.0), (c_[0] + math.cos(t1) * 1.4, c_[1] + math.sin(t1) * 1.4, .6), (c_[0] + math.cos(t) * 3.4, c_[1] + math.sin(t) * 3.4, .6), (c_[0] + math.cos(t2) * 1.4, c_[1] + math.sin(t2) * 1.4, .6)), "gold")
# ---------------------------------------------------------------- tenues (icônes)
def boots(m, c, d_, g):
    for q in (-1, 1): x = q * 3.1; m.cbox((x - 2, 4.4, -2.2), (x + 2, 12, 1.8), c, .9, .4); m.cbox((x - 2.2, 1.6, -2.6), (x + 2.2, 5.6, 4.8), c, 1, .9); m.cbox((x - 2.4, .6, -2.8), (x + 2.4, 2, 5.1), "char", .7); m.cbox((x - 2.3, 10.6, -2.5), (x + 2.3, 12.4, 2.1), d_, .5); m.box((x - 2.05, 7.4, -2.3), (x + 2.05, 8.2, 1.95), "char"); m.cbox((x - .8, 7, 1.6), (x + .8, 8.6, 2.4), "steel", .2); m.box((x - 1.2, 2.6, 4.8), (x + 1.2, 3.1, 5), g, glow=g.startswith("led"))
def pants(m, c, d_, g):
    m.cbox((-4, 10.4, -2), (4, 13.6, 2), c, .8); m.box((-4.1, 12.2, -2.1), (4.1, 13.2, 2.1), "char"); m.cbox((-1, 12, 1.9), (1, 13.4, 2.6), "steel", .2)
    for q in (-1, 1): x = q * 2.2; m.cbox((x - 1.9, 1.8, -1.9), (x + 1.9, 11, 1.9), c, .7); m.cbox((x - 1.5, 5.4, 1.6), (x + 1.5, 8.2, 2.6), d_, .5, axis="z"); m.box((x - 1.95, 3, -1.95), (x + 1.95, 3.7, 1.95), d_); m.box((q * 4.1 - .1, 4, -.3), (q * 4.1 + .1, 10, .3), g, glow=g.startswith("led"))
def torse(m, c, d_, g, haz):
    m.cbox((-3.8, 2.4, -2.2), (3.8, 12.6, 2.2), c, 1, .9)
    for q in (-1, 1): m.sweep([(q * 3.6, 11, 0), (q * 5.6, 9.6, .2), (q * 6.2, 5.6, .8), (q * 6, 3.2, 1.2)], 1.45, c, 8); m.cyl(q * 6, 3, 1.2, 1.6, 1, d_, n=10); m.cbox((q * 4.8 - 1.4, 9.6, -1.6), (q * 4.8 + 1.4, 11.8, 1.6), d_, .6)
    m.torus(0, 12.8, 0, 2.4, .6, "steel" if not haz else "char", n=16, m=6)
    if haz: m.box((-.5, 2.6, 2.2), (.5, 12, 2.35), "char"); m.cbox((-3, 7, 2), (-1, 9.4, 2.6), "white", .3, axis="z")
    else: m.cbox((-2.4, 6.4, 2), (2.4, 10, 3.2), "char", .6, axis="z"); m.box((-1.8, 8.4, 3.2), (.4, 9.4, 3.3), "led_cyan", glow=True); m.cyl(1.4, 8.8, 3.2, .5, .5, "red", "z", 8); m.cyl(-1.2, 7.2, 3.2, .4, .5, "led_green", "z", 8, glow=1); m.hose([(2, 7, 3), (4, 5, 3), (3.4, 3.4, 1)], .4, "rubber")
    m.box((-3.9, 3.2, -2.3), (3.9, 4.2, 2.3), "char"); m.box((-3.85, 5, -2.25), (3.85, 5.5, 2.25), g, glow=g.startswith("led"))
@reg(**S_)
def eva_helmet(m):
    m.ball(0, 8.2, 0, 5.4, "white", 18, 10); m.lathe([(4.6, 2.2), (5, 2.8), (5, 4), (4.4, 4.6)], ["steel", "char", "steel"], 18)
    with m.at(0, 8.6, 1.7, rx=4): m.dome(0, 0, 0, 4.9, "gold", "z", 18, 4, 1.02); m.torus(0, 0, 1.4, 4.75, .5, "char", "z", 20, 6)
    [m.cbox((q * 5.4 - .8, 6.6, -1.6), (q * 5.4 + .8, 10.4, 1.4), "char", .5) for q in (-1, 1)]; [m.cyl(q * 5.9, 10.4, 1, .8, 1.8, "steel", "z", 8) for q in (-1, 1)]; [m.cyl(q * 5.9, 10.4, 2, .6, .3, "led_white", "z", 8, glow=1) for q in (-1, 1)]; m.box((-.6, 13, -3), (.6, 13.9, 2), "orange")
@reg(**S_)
def hazmat_hood(m):
    m.cbox((-4.6, 2.4, -4), (4.6, 13.4, 3.8), "gold", 1.8, 2); m.cbox((-3.6, 6.8, 3.4), (3.6, 11.4, 4.3), "char", .8, axis="z"); m.cbox((-3, 7.4, 4.1), (3, 10.8, 4.6), "led_cyan", .5, axis="z", glow=1); m.cyl(0, 4.8, 4.4, 1.5, 1.6, "char", "z", 12); m.cyl(0, 4.8, 5.3, 1.2, .3, "mesh", "z", 12); [m.cyl(q * 3, 4.8, 4.2, 1.2, 1.4, "green", "z", 10) for q in (-1, 1)]; m.box((-4.65, 2.8, -4.05), (4.65, 3.6, 3.85), "char")
W_ = dict(floor=False, hand="show", d=1)
for su_ in ("eva", "et", "hazmat"):
    for n_, gs_ in ((dict(eva="helmet", et="helmet", hazmat="hood")[su_], ("head",)), ("suit", ("body", "rarm", "larm")), ("leggings", ("rleg", "lleg")), ("boots", ("rboot", "lboot"))): REG[f"{su_}_{n_}"] = ((lambda su_, gs_: lambda m: AR.objet(m, su_, gs_))(su_, gs_), W_)
@reg(**S_)
def swab(m): m.cyl(0, 7.6, 0, .38, 12.4, "white", n=6); m.cyl(0, 13.6, 0, .95, 2.6, "pearl", n=8); m.dome(0, 14.9, 0, .95, "pearl", n=8, steps=2); m.cyl(0, 2.6, 0, .6, 3, "teal", n=8); m.box((-.65, 4.4, -.65), (.65, 4.9, .65), "teal")
@reg(**S_)
def swab_sample(m): m.cyl(0, 7, 0, 1.7, 9, "glass", n=10, alpha=.32); m.dome(0, 2.6, 0, 1.7, "glass", n=10, steps=2, up=False, alpha=.32); m.cyl(0, 6.4, 0, .36, 8, "white", n=6); m.cyl(0, 3.8, 0, .85, 2.2, "green", n=8); m.cyl(0, 12.2, 0, 1.95, 2.2, "teal", n=12); m.box((-1.75, 6, 1.2), (1.75, 9.4, 1.85), "white")
@reg(**S_)
def culture(m):
    m.cyl(0, 7, 0, 5.6, 1.7, "white", n=18); m.cyl(0, 7.95, 0, 5.1, .3, "amber", n=18); [m.dome(x, 8.1, z, r, c, n=8, steps=2, squash=.6) for x, z, r, c in ((-2.2, -1, 1.1, "green"), (1, 1.8, 1.5, "teal"), (2.4, -1.8, .9, "rasp"), (-1.6, 2.6, .8, "sand"), (.2, -2.8, .7, "green"), (-3.6, 1.2, .6, "rasp"))]
    m.cyl(0, 8.6, 0, 5.8, 1.1, "glass", n=18, alpha=.22); m.box((-2, 6.4, 5.4), (2, 7.6, 5.75), "teal")
@reg(**S_)
def reagent(m):
    m.cbox((-5.4, 3, -3), (5.4, 6.6, 3), "char", .7, .4); m.box((-5.45, 4.2, -3.05), (5.45, 5.2, 3.05), "teal")
    for i, c in enumerate(("blue", "amber", "violet")): x = -3.4 + i * 3.4; m.cyl(x, 8.4, 0, 1.3, 4, "glass", n=8, alpha=.35); m.cyl(x, 7.9, 0, 1.1, 2.6, c, n=8, glow=1); m.cyl(x, 11, 0, 1, 1.2, "white", n=8)
@reg(**S_)
def vaccine(m):
    m.cyl(0, 6, 0, 2.7, 6.4, "glass", n=12, alpha=.35); m.cyl(0, 5.2, 0, 2.4, 4.4, "cyan", n=12, glow=1); m.cyl(0, 5.8, 0, 2.78, 2.8, "white", n=12); m.cyl(0, 9.8, 0, 1.5, 1.4, "glass", n=10, alpha=.4); m.cyl(0, 11.2, 0, 2, 1.8, "steel", n=12); m.cyl(0, 12.3, 0, 1.3, .5, "violet", n=10); m.box((-1.4, 5.4, 2.7), (1.4, 6.2, 2.9), "teal"); m.box((-.4, 4.4, 2.7), (.4, 7.2, 2.92), "teal")
@reg(**S_)
def suit_patch(m):
    m.cbox((-5, 6.6, -3.6), (5, 7.6, 3.6), "coal", .8); m.cbox((-4.4, 7.4, -3), (4.4, 8.3, 3), "blanc", .7); m.box((-1.4, 8.2, -3.05), (1.4, 8.6, 3.05), "tint", tint=(.95, .45, .2)); m.cbox((-4, 8.4, -1), (4, 9.2, 1), "slate", .4)
    with m.at(3, 10.6, 1.6, rz=24, rx=12): m.cyl(0, 0, 0, 1.1, 4.4, "ash", "y", 8); m.cyl(0, 2.6, 0, .6, 1, "cop", "y", 8)
def jetpack_(m):
    with m.at(0, 13, -5.4, ry=180): m.O = m.O * 1; AR.jetpack(m)
REG["jetpack"] = (jetpack_, W_)
# ---------------------------------------------------------------- pièces d'armes
@reg(**A_)
def gun_frame(m): m.cbox((-1.1, 7, -5), (1.1, 9.4, 5), "char", .5, axis="z"); m.box((-1.15, 8, -4), (1.15, 8.5, 4), "orange"); m.box((-.7, 9.4, -4.4), (.7, 9.8, 4.4), "steel"); crosse(m, -3, 2, 7.2)
@reg(**A_)
def gun_barrel(m): m.cyl(0, 8, 0, .8, 11, "steel", "z", 10); m.cyl(0, 8, -4.6, 1.5, 2.4, "iron", "z", 10); m.cyl(0, 8, 5, 1.2, 1.6, "char", "z", 8); [m.torus(0, 8, z, .95, .22, "char", "z", 12, 5) for z in (-2, -1, 0)]; m.cyl(0, 8, 5.82, .5, .1, "black", "z", 8)
@reg(**A_)
def gun_barrel_long(m): m.cyl(0, 8, 0, .7, 15, "steel", "z", 10); m.cyl(0, 8, -6.4, 1.4, 2.6, "iron", "z", 10); m.cbox((-1.1, 6.9, 5.4), (1.1, 9.1, 8), "char", .4, axis="z"); [m.box((-1.15, 7.6, 5.8 + i * .8), (1.15, 8.4, 6.2 + i * .8), "black") for i in range(3)]; m.cyl(0, 8, -1.6, 1.15, 5, "ribs_d", "z", 8); m.box((-.4, 9.1, 6.2), (.4, 10, 7), "steel")
@reg(**A_)
def gun_action(m): m.cbox((-1.5, 6.4, -4.4), (1.5, 9.8, 4.4), "iron", .5, axis="z"); m.box((1.5, 7.8, -1.6), (1.6, 9.2, 2), "black"); m.cyl(.7, 8.5, .2, .55, 3, "steel", "z", 8); m.cyl(2.2, 8.8, -2.4, .35, 1.6, "steel", "x", 6); m.dome(3, 8.8, -2.4, .7, "char", "x", 8, 2); m.box((-.8, 9.8, -4), (.8, 10.2, 4), "ribs_d"); m.cbox((-1, 4.6, .4), (1, 6.6, 3.2), "char", .3); m.box((-1.55, 7, -4), (-1.5, 7.5, 4), "orange"); m.box((1.5, 6.9, -4), (1.56, 7.3, 4), "orange")
@reg(**A_)
def gun_scope(m): m.cyl(0, 9, 0, 1.2, 8, "char", "z", 12); m.cyl(0, 9, 4.6, 1.8, 2.4, "char", "z", 14, r2=1.8); m.cyl(0, 9, 5.85, 1.45, .1, "led_cyan", "z", 12, glow=1); m.cyl(0, 9, -4.6, 1.6, 2, "char", "z", 12); m.cyl(0, 9, -5.65, 1.2, .1, "led_red", "z", 12, glow=1); m.cyl(0, 10.6, 0, .8, 1.4, "steel", n=10); m.cyl(1.5, 9, 0, .8, 1.4, "steel", "x", 10); [m.cbox((-1.3, 6.6, z - .6), (1.3, 9.2, z + .6), "iron", .3) for z in (-2, 2)]; m.box((-1, 6.2, -3.4), (1, 6.9, 3.4), "iron")
@reg(**A_)
def gun_stock(m): m.cbox((-1.1, 7, -1), (1.1, 9.4, 6), "char", .5, axis="z"); m.cbox((-1.3, 5.6, -5.4), (1.3, 9.8, -.4), "sand", .8, axis="z"); m.cbox((-1.4, 4.4, -6.8), (1.4, 10, -5.2), "rubber", .5); m.cbox((-1, 9.6, -4.6), (1, 10.8, -.6), "char", .4); m.box((-1.35, 6.6, -4), (1.35, 7.4, -1.6), "dark"); m.cyl(0, 8.2, 6.4, .9, 1.2, "steel", "z", 10)
# ---------------------------------------------------------------- ce que les mondes permettent de fabriquer
@reg(**S_)
def sifflet(m):
    """Sifflet d'os : tube taillé, bague de cuivre, trois trous, cordon et plume."""
    with m.at(0, 8, 0, rz=-38):
        m.lathe([(1.3, -6.4), (1.75, -5.4), (1.6, -1), (1.9, 3), (1.7, 6)], ["bone", "sand", "bone", "sand"], 10, ("dark", "dark")); m.cbox((-1.1, 5.4, -1), (1.1, 8.2, .5), "bone", .5); m.box((-.8, 6.4, -1.1), (.8, 7.2, .7), "dark"); [m.cyl(0, y, 1.72, .5, .4, "black", "z", 8) for y in (-3.4, -1.2, 1)]
        [m.torus(0, y, 0, 1.75, .3, "copper", n=12, m=5) for y in (-4.8, 3.8)]; m.box((-.3, 2, 1.55), (.3, 2.9, 2), "led_cyan", glow=True)
        m.sweep(m.path([(1.6, 3.8, 0), (4.6, 5, .4), (6, 1.4, .8), (4.8, -3, .6), (5.6, -6.4, .4)], 1.4), .28, "rasp", 5); m.c(5.6, -6.8, .4, 1.3, 1.3, 1.3, "teal")
        for i, (w, h_, c) in enumerate(((1.1, 3.4, "teal"), (1.7, 2.4, "cyan"), (1, 1.6, "white"))): m.box((5.6 - w / 2, -10.6 + i * 1.1, .2), (5.6 + w / 2, -10.6 + i * 1.1 + h_ * .6, .6), c)
@reg(**S_)
def doublure_thermique(m):
    """Doublure roulée : matelas argenté à losanges, revers cuivré, sangles, étiquette."""
    m.cyl(0, 6.8, 0, 4.6, 12, "foil_s", "x", 16); m.cyl(0, 6.8, 0, 3.5, 12.3, "copper", "x", 14); m.cyl(0, 6.8, 0, 2.3, 12.6, "foil_s", "x", 12); m.cyl(0, 6.8, 0, 1.1, 12.9, "dark", "x", 10)
    for x in (-3.8, 3.8): m.cyl(x, 6.8, 0, 4.85, 1.6, "rubber", "x", 16); m.cbox((x - 1, 10.8, -1.1), (x + 1, 12.2, 1.1), "steel", .4)
    with m.at(0, 3, 3.6, rx=-24): m.cbox((-5.6, -.5, 0), (5.6, .5, 5), "foil_s", .4); m.box((-5.6, -.75, 0), (5.6, -.5, 5), "copper"); [m.box((-5.4 + i * 2.2, .5, .4), (-5 + i * 2.2, .72, 4.6), "steel") for i in range(6)]
    m.sweep(m.path([(-2.4, 11.4, 0), (-2, 14, 0), (2, 14, 0), (2.4, 11.4, 0)], .9), .5, "rubber", 6); m.box((-1.6, 8.6, 4.2), (1.6, 10.2, 4.75), "orange"); m.box((-1.2, 9.2, 4.75), (.4, 9.6, 4.9), "white", faces=("south",))
@reg(**S_)
def sonde_de_releve(m):
    """Sonde : corps à facettes, antenne en corolle, trois pieds repliés, œil bleu."""
    with m.at(0, 8.4, 0, rz=-20, rx=8):
        m.lathe([(1.2, -5.4), (3.2, -3.6), (3.8, 0), (3.2, 2.6), (1.8, 3.8)], ["char", "white_p", "steel", "white_p"], 8, ("dark", "dark")); m.lathe([(3.86, -.7), (3.86, .5)], "orange", 8); m.lathe([(1.5, 3.8), (4.4, 6.2), (5.2, 7.8)], ["steel", "white"], 12, (None, None)); m.lathe([(5, 7.8), (4.2, 6.3), (.1, 4.4)], ["char", "steel"], 12); m.cyl(0, 6.6, 0, .35, 5, "steel", n=6); m.ball(0, 9.4, 0, .9, "led_amber", 8, 5, glow=1)
        with m.at(0, 0, 0): m.cyl(0, .1, 3.9, 1.9, 1, "char", "z", 12); m.cyl(0, .1, 4.5, 1.4, .6, "led_blue", "z", 12, glow=1); m.cyl(0, .1, 4.9, .5, .4, "led_white", "z", 8, glow=1)
        def pied(i): m.sweep(m.path([(0, -2.6, 2.8), (0, -4.4, 5), (0, -8, 4.6)], 1.2), .42, "steel", 5); m.cbox((-.9, -8.6, 3.8), (.9, -7.8, 5.6), "orange", .3)
        m.radial(3, pied, .5); [m.box((q * 3.3 - .3, -2.4, -1.4), (q * 3.3 + .3, 2, 1.4), "blue") for q in (-1, 1)]
        for q in (-1, 1): m.box((q * 3.7, -.5, -.3), (q * 7.6, 0, .3), "steel"); m.cbox((min(q * 5, q * 9.6), -.4, -2.6), (max(q * 5, q * 9.6), -.1, 2.6), "navy", .1); [m.box((min(q * (5.2 + k_ * 1.45), q * (6.3 + k_ * 1.45)), -.1, -2.3), (max(q * (5.2 + k_ * 1.45), q * (6.3 + k_ * 1.45)), .05, 2.3), "led_blue" if k_ == 1 else "blue", glow=k_ == 1) for k_ in range(3)]
@reg(**S_)
def catalyseur_boreal(m):
    """Cristal boréal serti dans une cage : lueur verte qui vire au violet, bagues d'argent."""
    m.lathe([(3.4, 1), (3.8, 1.8), (3.2, 3.2), (2, 3.8)], ["char", "steel", "iron"], 8, ("dark", None)); m.lathe([(2, 13.2), (3, 13.8), (2.6, 15)], ["iron", "steel"], 8, (None, "char"))
    m.lathe([(.8, 3.6), (2.3, 6), (2.1, 10), (.6, 13.4)], ["led_green", "led_cyan", "led_violet"], 6, glow=1); m.lathe([(1.3, 3.8), (3, 6.4), (2.7, 10.4), (1, 13.6)], "glass_c", 6, alpha=.3)
    m.radial(4, lambda i: (m.sweep(m.path([(0, 3, 3), (0, 6.4, 4.2), (0, 10.6, 3.9), (0, 14, 2.4)], 1.4), .36, "steel", 5), m.cbox((-.7, 7.4, 3.5), (.7, 9.2, 4.7), "iron", .3), m.box((-.35, 7.9, 4.7), (.35, 8.7, 4.85), "led_green", glow=True, faces=("south",)))); m.torus(0, 8.3, 0, 4.2, .26, "copper", n=20, m=5)
    for x, y, z, rz, h_ in ((2.4, 4, 1.4, -34, 4), (-2.2, 4, -1.6, 30, 3.4), (-1.6, 4, 2, 24, 2.8)):
        with m.at(x, y, z, rz=rz): m.lathe([(.7, 0), (.9, h_ * .4), (.05, h_)], ["led_green", "led_cyan"], 5, glow=1)
