# ================================================================ tuyauterie et aération (motif raccordable, centre à y = 8)
P_ = dict(item=False, floor=False)
def pcore(m, c, ring):
    """Nœud : cube d'acier aux coins renforcés, une bride de couleur par face."""
    m.box((-2.9, 5.1, -2.9), (2.9, 10.9, 2.9), "steel")
    for ax in "xyz": m.cyl(0, 8, 0, 2.3, 6.8, c, ax, 12)
    for x in (-1, 1):
        for y in (-1, 1):
            for z in (-1, 1): m.c(x * 2.6, 8 + y * 2.6, z * 2.6, 1.3, 1.3, 1.3, "iron")
def pside(m, c, ring):
    m.cyl(0, 8, 5.5, 2.2, 5, c, "z", 12); m.cyl(0, 8, 3.7, 2.8, 1, "steel", "z", 12); m.cyl(0, 8, 7.3, 3.2, 1.4, "iron", "z", 12); m.cyl(0, 8, 5.4, 2.5, .8, ring[0], "z", 12, glow=ring[1])
    for q in ((-1, -1), (-1, 1), (1, -1), (1, 1)): m.c(q[0] * 2.5, 8 + q[1] * 2.5, 6.5, .9, .9, .7, "steel")
for n_, c_, r_ in (("gas_pipe", "gold", ("char", 0)), ("water_pipe", "blue", ("led_cyan", 1))):
    REG[n_ + "_core"] = ((lambda c_, r_: lambda m: pcore(m, c_, r_))(c_, r_), P_); REG[n_ + "_side"] = ((lambda c_, r_: lambda m: pside(m, c_, r_))(c_, r_), P_)
    def it(m, c_=c_, r_=r_):
        pcore(m, c_, r_)
        for ry in (0, 180):
            with m.at(0, 0, 0, ry=ry): pside(m, c_, r_)
    REG[n_ + "_item"] = (it, dict(item=n_, floor=False))
@reg(**P_)
def air_duct_core(m): m.cbox((-6, 2, -6), (6, 14, 6), "steel_p", 1.2, 1.2, 1.2); [m.box(a, b, "white") for a, b in (((-6.2, 7.2, -4), (6.2, 8.8, 4)), ((-4, 7.2, -6.2), (4, 8.8, 6.2)))]
@reg(**P_)
def air_duct_side(m):
    m.cbox((-5.8, 2.2, 5.6), (5.8, 13.8, 7.5), "steel", 1, axis="z"); m.cbox((-6.8, 1.2, 7), (6.8, 14.8, 8), "iron", 1.3, axis="z"); [m.cyl(x, y, 6.9, .4, .4, "steel", "z", 6) for x in (-6, 0, 6) for y in (2, 14)] + [m.cyl(x, 8, 6.9, .4, .4, "steel", "z", 6) for x in (-6, 6)]
def duct_it(m):
    air_duct_core(m)
    for ry in (0, 180):
        with m.at(0, 0, 0, ry=ry): air_duct_side(m)
REG["air_duct_item"] = (duct_it, dict(item="air_duct", floor=False))

def dpipe(m, mode):
    """Clapet : sens d'écoulement par trois chevrons lumineux ; fermé : disque rouge."""
    c = {"forward": "green", "backward": "amber", "closed": "red"}[mode]
    m.cyl(0, 8, 0, 2.3, 16, "gold", "z", 12); [m.cyl(0, 8, q * 7.35, 3.3, 1.2, "iron", "z", 12) for q in (-1, 1)]; m.cbox((-3.6, 4.4, -4.6), (3.6, 11.6, 4.6), "white_p", 1.4, axis="z"); [m.cbox((-3.9, 4.1, q * 4.6 - .5), (3.9, 11.9, q * 4.6 + .5), "char", 1.4, axis="z") for q in (-1, 1)]
    s_ = 1 if mode == "forward" else -1
    for rz in (0, 90, 180, 270):
        with m.at(0, 8, 0, rz=rz):
            m.box((-2.2, 3.6, -3.8), (2.2, 3.75, 3.8), "dark", faces=("up",))
            if mode == "closed": m.box((-1.7, 3.75, -.5), (1.7, 3.95, .5), "led_red", glow=True); [m.box((-1.7, 3.75, z - .25), (1.7, 3.85, z + .25), "red") for z in (-2.4, 2.4)]
            else:
                for i in range(3):
                    z = -2.2 + i * 2.2
                    for q in (-1, 1): m.face(((0, 3.82, z + s_ * .9), (0, 3.82, z + s_ * .1), (q * 1.7, 3.82, z - s_ * .8), (q * 1.7, 3.82, z - s_ * 0)) if q * s_ < 0 else ((0, 3.82, z + s_ * .1), (0, 3.82, z + s_ * .9), (q * 1.7, 3.82, z - s_ * 0), (q * 1.7, 3.82, z - s_ * .8)), "led_" + c, 1)
for md in ("forward", "backward", "closed"): REG["directional_pipe_" + md] = ((lambda md: lambda m: dpipe(m, md))(md), dict(item="directional_pipe" if md == "forward" else False, floor=False))

def grille(m, tr, closed):
    """Bouche d'aération (lamelles) ou grille de transfert (nid carré, fond bleu) : bloc plein, façade en +z."""
    c, g = ("cyan", "cyan") if tr else ("teal", "green")
    m.box((-8, 0, -8), (8, 16, 4), "iron_p", skip=()); 
    for a, b in (((-8, 13, 4), (8, 16, 8)), ((-8, 0, 4), (8, 3, 8)), ((-8, 3, 4), (-5, 13, 8)), ((5, 3, 4), (8, 13, 8))): m.box(a, b, "white")
    m.box((-5, 3, 4), (5, 13, 4.1), "black", faces=("south",)); m.cbox((-7.4, 1, 7.9), (7.4, 2, 8.05), c, .05, axis="z"); m.box((-6.2, 14.2, 8), (3.6, 14.8, 8.06), c, faces=("south",)); m.box((5, 14, 8), (6.6, 15, 8.12), "led_red" if closed else "led_" + g, glow=True)
    for x in (-6.6, 6.6): m.cyl(x, 3.6 + .4, 8, .5, .3, "steel", "z", 6); m.cyl(x, 12, 8, .5, .3, "steel", "z", 6)
    m.box((-5, 12.7, 4), (5, 13, 7.8), "char"); m.box((-5, 3, 4), (5, 3.3, 7.8), "char"); m.box((-5, 3, 4), (-4.7, 13, 7.8), "char"); m.box((4.7, 3, 4), (5, 13, 7.8), "char")
    if not closed:                                                                    # ventilateur derrière la grille
        with m.group("", (0, 8, 4.7), "z", 1.6 if tr else 2.2): m.cyl(0, 8, 4.75, .9, .7, c, "z", 8); [pale(m, 0, 8, 4.7, 4.4, a, "steel", "z", 1) for a in range(0, 360, 60)]
    if tr:
        if closed: m.cbox((-4.7, 3.3, 5.6), (4.7, 12.7, 6.6), "steel_p", .4, axis="z"); m.box((-4.7, 7.4, 6.6), (4.7, 8.6, 6.7), "hazard", faces=("south",))
        else: m.box((-4.7, 3.3, 4.6), (4.7, 12.7, 4.7), "led_blue", glow=True, faces=("south",)) if False else None
        for i in range(-1, 2): m.box((i * 2.4 - .3, 3.3, 6.6), (i * 2.4 + .3, 12.7, 7.4), "steel"); m.box((-4.7, 8 + i * 2.4 - .3, 6.7), (4.7, 8 + i * 2.4 + .3, 7.3), "steel")
    else:
        for i in range(5):
            with m.at(0, 4.4 + i * 1.8, 6.2, rx=82 if closed else 28): m.cbox((-4.7, -.16, -1.2), (4.7, .16, 1.2), "steel" if not closed else "iron", .1)
        if not closed: m.box((-4.6, 3.4, 4.12), (4.6, 12.6, 4.2), "fan_c", faces=("south",))
for n_, tr_ in (("vent", False), ("transfer_grille", True)):
    for cl in (False, True):
        sfx = "_closed" if cl else ""
        REG[n_ + sfx] = ((lambda tr_, cl: lambda m: grille(m, tr_, cl))(tr_, cl), dict(item=False if cl else n_, floor=False))
        def vert(m, tr_=tr_, cl=cl):
            with m.at(0, 8, 0, rx=-90):
                with m.at(0, -8, 0): grille(m, tr_, cl)
        REG[n_ + "_vertical" + sfx] = (vert, P_)
