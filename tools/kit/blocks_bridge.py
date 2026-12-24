# ================================================================ passerelle et postes de travail
JOBS = dict(ingenieur=("orange", "orange", "INGÉNIERIE", ("bars", "graph")), medecin=("teal", "cyan", "MÉDICAL", ("graph", "hex")), pilote=("blue", "blue", "PILOTAGE", ("map", "graph")), securite=("red", "red", "SÉCURITÉ", ("map", "text")),
            chercheur=("violet", "violet", "RECHERCHE", ("hex", "graph")), commandement=("gold", "amber", "COMMANDEMENT", ("text", "map")), logistique=("sand", "amber", "LOGISTIQUE", ("bars", "text")), communications=("cyan", "cyan", "COMMS", ("graph", "text")), agronome=("green", "green", "AGRONOMIE", ("hex", "bars")))
BIG = dict(ingenieur="98 %", medecin="72", pilote="CAP 214", securite="", chercheur="1.6 K", commandement="", logistique="", communications="KU", agronome="24 °C")
for j, (c, g, n, ks) in JOBS.items():
    screen(f"wa_{j}", "COMMAND." if n == "COMMANDEMENT" else n, g, 96, 56, ks[0], BIG[j] or None); screen(f"wb_{j}", {"ingenieur": "RÉSEAU", "medecin": "PATIENT", "pilote": "MOTEURS", "securite": "ACCÈS", "chercheur": "SPECTRE", "commandement": "SECTEUR", "logistique": "STOCKS", "communications": "FRÉQ.", "agronome": "SERRES"}[j], g, 56, 48, ks[1], None)
    label(f"wl_{j}", n, "char", GLOW[g], 13)
for n, t, g, ka in (("nav", "ASTROGATION", "blue", "map"), ("eng", "MACHINES", "orange", "bars"), ("sen", "CAPTEURS", "cyan", "graph"), ("com", "TRANSMISSIONS", "green", "graph"), ("tac", "ALERTE", "red", "map")):
    screen("ba_" + n, t, g, 112, 48, ka); screen("bb_" + n, {"nav": "VECTEUR", "eng": "POUSSÉE", "sen": "SPECTRE", "com": "CANAL 7", "tac": "BOUCLIER"}[n], g, 56, 44, "hex" if n in ("nav", "tac") else "graph", {"nav": "214°", "tac": "100%"}.get(n)); label("bl_" + n, t, "char", GLOW[g], 13)
screen("s_cmd", "SITUATION", "amber", 64, 44, "text")

def desk(m, job):
    """Bureau en L incliné : caisson, plateau, deux écrans, liseré de couleur."""
    c, g, n, _ = JOBS[job]
    m.cbox((-7.4, 0, -6.6), (7.4, 1.2, 4.6), "dark", .8); m.cbox((-7, 1.2, -6), (-3.4, 11, 3.8), "white_p", .8); m.cbox((3.4, 1.2, -6), (7, 11, 3.8), "white_p", .8); m.box((-3.4, 2, -6), (3.4, 10.6, -4.6), "char_p")
    for y in (3, 5.6, 8.2): m.box((3.9, y, 3.8), (6.5, y + 2, 4.05), "pearl"); m.box((4.6, y + .8, 4.05), (5.8, y + 1.2, 4.4), c)
    m.box((-6.4, 3, 3.8), (-4, 9.6, 3.95), "ribs_d", faces=("south",)); m.cbox((-8, 11, -7.6), (8, 12.4, 6.8), "white", 1.2, .5); m.box((-7, 11.3, 6.8), (7, 11.9, 6.95), "led_" + g, glow=True, faces=("south",)); m.box((-7.6, 10.4, -7), (7.6, 11, 6), c)
    pad(m, -1, 13, 3.6, 8, 3, "keyboard", 6, "char"); pad(m, 5.4, 12.9, 4, 2.2, 2.8, "led_" + g if False else "keys2", 6, "char"); m.box((-4.4, 12.4, -4), (4.4, 13.2, -2), "iron"); m.sweep([(0, 13, -3), (0, 16, -4)], .9, "steel", 8)
    scr(m, 0, 18.6, -2.6, 12, 7, "wa_" + job, rx=-6); m.box((-6.6, 22.5, -3.6), (6.6, 23.1, -2.2), c); scr(m, 6.6, 17.2, -.4, 4.2, 5.4, "wb_" + job, ry=-34, rx=-6); m.cable([(-2, 15.4, -4), (-3.4, 13, -5.4), (-3, 10, -6.4)], .25, "char")
    m.cyl(-6.4, 13.4, 1, .8, 2, "white" if job != "commandement" else c, n=8); lamp(m, -6.4, 12.7, 5.4, "green", .35, "y"); dec(m, 0, 7, -4.55, 5.4, 1.3, "wl_" + job)
def console_(m, job):
    """Console debout : pied sculpté, tablette inclinée, écran et bandeau."""
    c, g, n, _ = JOBS[job]
    m.cbox((-5.6, 0, -5), (5.6, 1.4, 5), "dark", 1.8, .6); m.cbox((-4, 1.2, -4), (4, 11.4, 1.4), "white_p", 1.6); m.cbox((-2.4, 2, 1), (2.4, 10, 2.4), "char", .8); m.box((-1, 3, 2.4), (1, 9, 2.55), "led_" + g, glow=True, faces=("south",)); m.box((-4.2, 4, -3), (4.2, 5, .6), c)
    with m.at(0, 12.2, 1.6, rx=26): m.cbox((-6.6, -1.6, -4), (6.6, .4, 5), "white", 1.2, .5); m.face(((-5.4, .5, 4), (1.4, .5, 4), (1.4, .5, .4), (-5.4, .5, .4)), "keyboard", stretch=True); m.face(((2.2, .5, 4), (5.4, .5, 4), (5.4, .5, .4), (2.2, .5, .4)), "keys2", stretch=True); m.box((-6, -.6, 5), (6, 0, 5.15), "led_" + g, glow=True, faces=("south",))
    m.sweep([(-4.4, 13, -2.6), (-4.4, 17, -3.6)], .55, "steel", 6); m.sweep([(4.4, 13, -2.6), (4.4, 17, -3.6)], .55, "steel", 6)
    scr(m, 0, 19.4, -2, 12, 7.4, "wa_" + job, rx=-12); m.cbox((-6.8, 23.2, -4.4), (6.8, 25.2, -1.8), "char", .6, .4); dec(m, 0, 24.2, -1.75, 7.4, 1.6, "wl_" + job); lamp(m, 5.6, 24.2, -1.8, g, .4); m.cable([(-4, 17, -3.8), (-5, 12, -4.6), (-3.6, 6, -4.4)], .25, c)
def wallterm(m, job):
    """Terminal mural : platine, écran, clavier rabattable."""
    c, g, n, _ = JOBS[job]
    m.cbox((-7.4, 2, -8), (7.4, 16, -6), "char_p", 1.2, axis="z"); m.cbox((-6.6, 6.6, -6.2), (6.6, 15.2, -4.4), "white", 1, axis="z"); scr(m, -.9, 11.1, -4.2, 9.4, 6.4, "wa_" + job, d=.6); m.box((4.8, 8.2, -4.4), (6, 14, -4.2), "dark"); [lamp(m, 5.4, 9.2 + i * 1.6, -4.3, a, .4) for i, a in enumerate((g, "green", "amber"))]; m.box((-6.2, 14.6, -4.4), (6.2, 15, -4), c)
    with m.at(0, 5.2, -4.8, rx=22): m.cbox((-6, -.9, -1.4), (6, .3, 3.8), "white", .7, .4); m.face(((-5, .4, 3.2), (5, .4, 3.2), (5, .4, .2), (-5, .4, .2)), "keyboard", stretch=True); m.box((-5, -.5, 3.8), (5, -.1, 3.95), "led_" + g, glow=True, faces=("south",))
    dec(m, 0, 3, -5.95, 6.6, 1.4, "wl_" + job); m.sweep([(-6.8, 5, -6), (-6.8, 13, -6)], .35, c, 6); m.sweep([(6.8, 5, -6), (6.8, 13, -6)], .35, c, 6)
for j in JOBS:
    REG["workstation_" + j] = ((lambda j: lambda m: desk(m, j))(j), {}); REG[f"workstation_{j}_console"] = ((lambda j: lambda m: console_(m, j))(j), {}); REG[f"workstation_{j}_wall"] = ((lambda j: lambda m: wallterm(m, j))(j), dict(floor=False))

def radar(m, x, c):
    m.cyl(x, 26.4, -5.4, .5, 3.4, "steel", n=8)
    with m.group("", (x, 28.4, -5.4), "y", .5): m.cbox((x - .9, 27.8, -6.3), (x + .9, 28.8, -4.5), "char", .2); m.cbox((x - 3.2, 28.4, -5.2), (x + 3.2, 30.2, -4.6), "white", .2, axis="z"); m.box((x - 2.8, 29.1, -4.6), (x + 2.8, 29.5, -4.5), c); m.cyl(x, 29.3, -4, .3, 1, "steel", "z", 6)
def gyro(m, x):
    m.cyl(x, 25.4, -5.4, 1.3, 2, "glass", n=8, alpha=.3); m.cyl(x, 26.6, -5.4, 1.4, .4, "dark", n=8)
    with m.group("", (x, 25.4, -5.4), "y", 1.6): m.box((x - 1, 24.7, -5.5), (x + 1, 26.2, -5.3), "led_red", glow=True); m.box((x - .25, 24.7, -5.8), (x + .25, 26.2, -5.0), "led_red", glow=True)
BR = dict(navigation=("nav", "blue", "blue"), engines=("eng", "orange", "orange"), sensors=("sen", "cyan", "cyan"), comms=("com", "green", "green"), tactical=("tac", "red", "red"))
def bridge(m, st, wide):
    """Pupitre de passerelle : coque enveloppante, plan de commande en deux pentes, écran haut. Large : deux blocs d'un seul tenant."""
    k_, c, g = BR[st]; x1 = 24 if wide else 8; cx = (x1 - 8) / 2; hw = (x1 + 8) / 2
    m.cbox((-7.6, 0, -6.4), (x1 - .4, 1.4, 3.4), "dark", 1.4, .5); m.cbox((-7, 1.4, -6.6), (x1 - 1, 10.6, -1), "white_p", 1.2, .4); m.cbox((-6, 1.6, -1.4), (x1 - 2, 9.4, 1), "char_p", .8); m.box((-5, 2.6, 1), (x1 - 3, 3.3, 1.15), "led_" + g, glow=True, faces=("south",))
    for x in ([-6.6, x1 - 1.4] + ([cx] if wide else [])): m.cbox((x - .8, 1.2, -5.6), (x + .8, 12.4, 3.4), "pearl", .5, .8); m.box((x - .82, 5, 3.4), (x + .82, 9.6, 3.55), c, faces=("south",))
    with m.at(cx, 11.6, 1.4, rx=20):
        m.cbox((-hw, -1.4, -3.4), (hw, .5, 6), "white", 1.2, .5); m.box((-hw + 1, -.7, 6), (hw - 1, -.1, 6.15), "led_" + g, glow=True, faces=("south",)); m.box((-hw + .8, .5, -2.8), (hw - .8, .6, 5), "dark", faces=("up",))
        for i in range(2 if wide else 1):
            x = (-8 if i == 0 else 8) if wide else 0
            m.face(((x - 5.6, .66, 4.6), (x + 1.6, .66, 4.6), (x + 1.6, .66, 1.2), (x - 5.6, .66, 1.2)), "keyboard", stretch=True); m.face(((x - 5.6, .66, .6), (x - 1.4, .66, .6), (x - 1.4, .66, -2.2), (x - 5.6, .66, -2.2)), "bb_" + k_, 1, stretch=True); m.face(((x - .8, .66, .6), (x + 1.8, .66, .6), (x + 1.8, .66, -2.2), (x - .8, .66, -2.2)), "keys2", stretch=True)
            # manette, molettes : propres à chaque poste
            if st in ("navigation", "engines"): m.box((x + 2.6, .5, -1.6), (x + 5.8, .8, 4.4), "iron"); [(m.sweep([(x + q, .7, 1 + o), (x + q, 2.8, 1.8 + o)], .28, "steel", 6), m.cbox((x + q - .6, 2.6, 1.2 + o), (x + q + .6, 3.6, 2.6 + o), c, .3)) for q, o in ((3.4, -.8), (5, .8))]
            elif st == "sensors": [m.cyl(x + 3.2 + (j % 2) * 2, .9, -1.4 + (j // 2) * 2.4, .85, .8, "steel" if j % 3 else c, n=10) for j in range(6)]
            elif st == "comms": m.cyl(x + 4.2, .8, 2.6, 1.7, .5, "char", n=12, cap="mesh"); m.sweep(m.path([(x + 5.6, .6, -2), (x + 5.8, 4, -1.6), (x + 4.6, 5.4, 1)], 1), .25, "char", 6); m.cyl(x + 4.6, 5.4, 1.2, .6, 1.2, "rubber", "z", 8)
            else: m.cyl(x + 4.2, .8, 2.6, 1.5, .5, "amber", n=12); m.cyl(x + 4.2, 1.3, 2.6, 1, .8, "red", n=12); m.box((x + 2.8, .5, -2), (x + 5.6, 1.1, .2), "hazard"); m.box((x + 3.4, 1.1, -1.6), (x + 5, 1.4, -.2), "red")
    if wide:
        m.cbox((-6, 14.4, -7), (22, 25, -4.4), "char", 1, axis="x"); scr(m, .1, 19.6, -4.2, 11, 7.2, "ba_" + k_, rx=-4); scr(m, 15.9, 19.6, -4.2, 11, 7.2, "ba_" + ("nav" if k_ == "sen" else "sen"), rx=-4); m.cbox((-6.4, 23.8, -7.2), (22.4, 25.6, -3.6), "white", .7, .4); dec(m, 8, 24.7, -3.55, 9, 1.4, "bl_" + k_); m.box((-5, 24.4, -3.6), (2.4, 24.9, -3.45), "led_" + g, glow=True, faces=("south",)); m.box((13.6, 24.4, -3.6), (21, 24.9, -3.45), "led_" + g, glow=True, faces=("south",))
    else:
        m.cbox((-6.4, 14.4, -7), (6.4, 23, -4.6), "char", 1, axis="x"); scr(m, 0, 18.4, -4.2, 11.4, 6.4, "ba_" + k_, rx=-4); m.cbox((-6.8, 22.2, -7.2), (6.8, 24, -3.8), "white", .7, .4); dec(m, 0, 23.1, -3.75, 8.4, 1.4, "bl_" + k_)
    xs = (cx,) if not wide else (-3, 19)
    if st == "sensors": radar(m, xs[-1], c)
    if st == "comms": [m.cyl(xs[0] + o, 26, -5.6, .2, 6 - abs(o), "black", n=6) for o in (-2, 0, 2)]; lamp(m, xs[0], 29, -5.6, "red", .3, "y")
    if st == "tactical": gyro(m, xs[-1]); m.cyl(xs[-1], 24.3, -5.4, 1.6, .8, "dark", n=8)
for s_ in BR: REG["bridge_" + s_] = ((lambda s_: lambda m: bridge(m, s_, False))(s_), {}); REG[f"bridge_{s_}_wide"] = ((lambda s_: lambda m: bridge(m, s_, True))(s_), dict(item=True))

@reg()
def bridge_command_chair(m):
    m.lathe([(6.6, 0), (6.8, .6), (6.4, 1.4), (3, 2)], "char", 14, (None, "steel")); m.lathe([(6.9, .5), (6.9, .8)], "led_amber", 14, glow=1); m.cyl(0, 4, 0, 1.8, 4.4, "steel", n=12); m.lathe([(2.4, 4.4), (4.4, 6)], "iron", 12)
    m.cbox((-5, 6, -4.4), (5, 7.6, 5), "dark", 1.4); m.cbox((-4.4, 7.4, -3.6), (4.4, 8.8, 4.8), "navy", 1.2, .7); m.box((-4.5, 7.9, 1), (4.5, 8.95, 1.3), "gold")
    with m.at(0, 8, -4, rx=-9):
        m.cbox((-5, 0, -1.8), (5, 12, .4), "white", 1.6, 1); m.cbox((-4, .6, .2), (4, 11, 1.5), "navy", 1.2, .6); [m.box((-3.9, 2.6 + i * 2.8, 1.5), (3.9, 2.8 + i * 2.8, 1.6), "gold") for i in range(3)]; m.cbox((-3, 11.8, -1.6), (3, 15.6, .8), "navy", 1, .8); m.cbox((-3.4, 11.6, -2), (3.4, 14.6, -1), "white", .8); m.box((-1.4, 4, -1.95), (1.4, 10, -1.8), "led_amber", glow=True, faces=("north",))
    for q in (-1, 1):
        m.cbox((q * 5.9 - 1.1, 6.4, -3.4), (q * 5.9 + 1.1, 11, -1), "char", .5); m.cbox((q * 6.1 - 1.4, 10.6, -3.8), (q * 6.1 + 1.4, 12, 5), "white", .6, .5); m.face(((q * 6.1 - 1.1, 12.05, 4.4), (q * 6.1 + 1.1, 12.05, 4.4), (q * 6.1 + 1.1, 12.05, 0), (q * 6.1 - 1.1, 12.05, 0)), "keys2" if q > 0 else "s_cmd", 0 if q > 0 else 1, stretch=True)
    m.sweep([(7.4, 11, 2), (8.4, 14, 3)], .4, "steel", 6); scr(m, 7, 15.6, 3.4, 5, 3.6, "s_cmd", ry=-38 - 180 + 180, rx=-10)
    m.cbox((-3.6, 2.2, 4.6), (3.6, 3, 7), "iron", .6); m.box((-3, 3, 5), (3, 3.1, 6.8), "tread", faces=("up",))

@reg()
def bridge_holotable(m):
    m.lathe([(6.4, 0), (6.6, .5), (6.2, 1.6), (4, 2.6)], "char", 16); m.lathe([(6.7, .7), (6.7, 1.1)], "led_cyan", 16, glow=1); m.lathe([(3.4, 2.4), (2.9, 5), (3.6, 8), (5.6, 10)], "white", 16); m.radial(8, lambda i: m.cbox((-.4, 2.4, 3), (.4, 9.6, 4.4), "cyan" if i % 2 else "steel", .2))
    m.lathe([(6.6, 9.4), (7.9, 10.2), (8.3, 11.4), (8.1, 12.4), (7.2, 12.7)], "white_p", 16); m.lathe([(8.32, 11), (8.32, 11.5)], "led_cyan", 16, glow=1); m.lathe([(7.2, 12.6), (6.6, 12.1), (.1, 12.05)], ["steel", "dark"], 16)
    for r in (2, 4, 5.8): m.torus(0, 12.15, 0, r, .1, "led_cyan", n=24, m=4, glow=1)
    m.cyl(0, 12.2, 0, 1.1, .4, "led_white", n=10, glow=1); m.radial(4, lambda i: (m.cbox((-1.4, 11.6, 6.8), (1.4, 13.2, 8.4), "char", .4, .4), m.box((-1, 12.2, 8.4), (1, 12.8, 8.5), "led_amber" if i % 2 else "led_cyan", glow=True, faces=("south",)))); m.radial(4, lambda i: m.cyl(0, 12.9, 7.2, .5, .5, "led_cyan", n=8, glow=1), .5)

@reg()
def helm(m):
    """Poste de pilotage : colonne, demi-lune de commande, guidon à deux poignées."""
    m.lathe([(6.8, 0), (7, .6), (6.4, 1.6), (3.4, 2.4)], "char", 14); m.lathe([(7.05, .7), (7.05, 1.1)], "led_blue", 14, glow=1); m.cbox((-3, 2, -3.6), (3, 9, 1.6), "white_p", 1.2, .6); m.box((-1, 3, 1.6), (1, 8, 1.8), "led_blue", glow=True, faces=("south",)); m.cbox((-3.4, 4, -3), (3.4, 5, 1), "blue", .6)
    for a, t in ((-46, "bb_eng"), (0, "ba_nav"), (46, "bb_nav")):
        with m.at(0, 9.6, -1.6, ry=-a):
            with m.at(0, 0, 0, rx=0): m.cbox((-3.2, -1.2, -6.4), (3.2, .3, 0), "white", .8, .4)
            with m.at(0, 2, -5, rx=-24): m.cbox((-2.7, -2, -.8), (2.7, 2.2, .3), "char", .5, axis="z"); m.face(((-2.3, -1.5, .35), (2.3, -1.5, .35), (2.3, 1.7, .35), (-2.3, 1.7, .35)), t, 1, stretch=True)
    with m.group("", (0, 9.4, 3.8), "z", 1005):          # le guidon suit de légères corrections de cap
        m.cyl(0, 9.4, 2, 1.4, 3, "steel", "z", 10); m.cyl(0, 9.4, 3.8, 1.9, .8, "blue", "z", 10); m.cbox((-3.6, 8.6, 3.2), (3.6, 10.2, 4.8), "char", .5, axis="x")
        for q in (-1, 1): m.sweep([(q * 3.4, 9.4, 4), (q * 5, 9.8, 4), (q * 5.2, 13, 3.6)], .75, "rubber", 8); m.cyl(q * 5.2, 13.4, 3.6, .9, .8, "char", n=8); m.cyl(q * 5.2, 13.9, 3.6, .4, .4, "red", n=8); m.box((q * 4.9 - .3, 11, 4.2), (q * 4.9 + .3, 12, 4.8), "amber")
    m.box((4.6, 9.9, -3), (6.6, 10.4, 1), "iron"); m.sweep([(5.6, 10, -1), (5.6, 12.6, -1.8)], .35, "steel", 6); m.cbox((4.8, 12.2, -2.6), (6.4, 13.4, -1.2), "amber", .3)
