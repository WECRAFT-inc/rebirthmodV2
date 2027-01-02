# ================================================================ 2. gravité centrale (5 × 5 × 5)
@reg
def gravity_core():
    m = Model("gravity_core"); Z = -32
    with m.at(0, 0, Z):
        m.lathe([(38, 0), (39.5, 1.2), (39.5, 3.6), (37.5, 5)], ["dark", "char", "iron"], 12, (None, "char")); m.lathe([(30, 5), (30, 6.6), (28, 8.2)], ["steel", "white"], 24, (None, "dark"))
        m.lathe([(24, 8.2), (24, 8.9)], "led_violet", 24, glow=1); m.lathe([(22.6, 8.2), (21, 10.4), (13, 11.6)], ["iron", "ribs_d"], 24, (None, "char"))
        # émetteur du bas : lentille à gradins, spires
        m.lathe([(11.5, 11.6), (11.5, 14), (9, 15.4), (9, 17), (6, 18)], ["coil_v", "steel", "char", "violet"], 16, (None, "plasma_violet")); m.radial(12, lambda i: m.cbox((-1.1, 10.6, 13.5), (1.1, 13.8, 21), "steel" if i % 3 else "violet", .5, .5))
        # quatre pylônes en griffe, à segments
        def claw(i):
            P = m.path([(0, 5, 35), (0, 22, 37), (0, 44, 35.5), (0, 62, 28), (0, 70, 18)], 6.2)
            for a, b, q in zip(P, P[1:], range(99)):
                a, b = np.array(a), np.array(b); w = 5.2 - q * .32; d = b - a; L = np.linalg.norm(d); ang = math.degrees(math.atan2(d[2], d[1])); c = (a + b) / 2
                with m.at(*c, rx=ang): m.cbox((-w, -L / 2 + .25, -w * .8), (w, L / 2 - .25, w * .8), "white_p" if q % 2 == 0 else "char_p", 1.4, .8, .8); m.box((-w - .3, -1, -1.4), (w + .3, 1, 1.4), "iron"); m.box((-1, -L / 2 + 1.2, -w * .8 - .35), (1, L / 2 - 1.2, -w * .8 - .1), "led_violet", glow=True, faces=("north",))
            m.cbox((-7, 3, 29), (7, 9, 39), "iron", 1.6, 1.2); m.box((-4, 5.6, 39), (4, 6.6, 39.2), "led_amber", glow=True, faces=("south",)); m.hose([(5.6, 8, 36), (8.4, 20, 39), (7.4, 34, 38.6), (4.6, 44, 37)], 1.2)
            m.cable([(-5.6, 7, 36), (-8, 18, 38.5), (-6, 30, 38.6), (-4.4, 40, 37)], .5, "amber")
        m.radial(4, claw, .5)
        # émetteur du haut suspendu aux griffes
        with m.at(0, 80, 0, rx=180): m.lathe([(8, 0), (15.5, 1.2), (19.4, 4), (19.4, 9), (14, 12), (11.5, 13)], ["char", "white_p", "steel", "char", "iron"], 24, ("flange", None)); m.lathe([(18, 9.6), (18.2, 10.3)], "led_violet", 24, glow=1); m.lathe([(11.5, 13), (11.5, 15.4), (9, 16.8), (9, 18.4), (6, 19.4)], ["coil_v", "steel", "char", "violet"], 16, (None, "plasma_violet"))
        # masse suspendue : sphère noire, halo, disque
        with m.group("mass", (0, 40, 0), "y", 1.2, bob=1.2):
            m.ball(0, 40, 0, 9.4, "black", 18, 10); m.torus(0, 40, 0, 14.6, .55, "led_violet", n=36, m=6, glow=1)
            for r0, r1, al in ((10.4, 13, .85), (13, 16, .55), (16, 19.5, .28)):
                a = [m.ring_pts(r, 40, 36) for r in (r0, r1)]
                for i in range(36): j = (i + 1) % 36; m.face((a[1][i], a[1][j], a[0][j], a[0][i]), "plasma_violet", 1, al, u0=i * 9); m.face((a[0][i], a[0][j], a[1][j], a[1][i]), "plasma_violet", 1, al, u0=i * 9)
        with m.group("beam", (0, 40, 0), "y", 6, pulse=.12): m.lathe([(2.2, 18), (.9, 30.8)], "plasma_magenta", 8, glow=1, alpha=.6); m.lathe([(.9, 49.2), (2.2, 61)], "plasma_magenta", 8, glow=1, alpha=.6)
        # trois anneaux de cardan
        for n, rr, ax, sp, mt, ac in (("g1", 27.5, "x", 1.6, "steel", "violet"), ("g2", 23.6, "z", -2.1, "char", "amber"), ("g3", 20.2, "x", 2.7, "white", "cyan")):
            with m.group(n, (0, 40, 0), ax, sp):
                with m.at(0, 40, 0, rx=90 if ax == "x" else 0, rz=0 if ax == "x" else 90):
                    m.tube(0, 0, 0, rr, rr - 1.9, 3, mt, "y", 32); m.radial(8, lambda i: (m.cbox((-2.2, -2, rr - 2.4), (2.2, 2, rr + .8), "iron" if i % 2 else ac, .5, .5), m.box((-1, -.5, rr + .8), (1, .5, rr + .95), "led_violet", glow=True, faces=("south",))))
    plate(m, 0, 12.6, 5.4, "n_grav", 34, lamp=True); m.cbox((-17, 3, 1.4), (17, 9.6, 4.8), "char_p", 1); m.box((-14, 5, 4.8), (14, 5.7, 5), "led_violet", glow=True, faces=("south",))
    console(m, 28, 1.8, "s_grav", 13, "violet", -28, 3.6, 16); console(m, -28, 1.8, "s_grav", 13, "violet", 28, 3.6, 16)
    return m

# ================================================================ cœur de colonie (5 × 7 × 5) : le monde à bâtir, tenu dans son méridien ; en bas la forge des modules, en haut le projecteur du dôme
def globe(m, R_, u, graine=11):
    """Un monde en cubes : mers sombres, terres en relief, terres déjà bâties éclairées. Rayon en cubes, u = côté d'un cube."""
    rr = random.Random(graine); B = [(np.array([math.cos(a) * math.cos(b), math.sin(b), math.sin(a) * math.cos(b)]), rr.uniform(.34, .62)) for a, b in ((rr.uniform(0, 6.28), rr.uniform(-1, 1)) for _ in range(9))]
    V = {}; N = R_ + 1
    for x in range(-N, N + 1):
        for y in range(-N, N + 1):
            for z in range(-N, N + 1):
                d = math.sqrt(x * x + y * y + z * z)
                if d > R_ + 1.35: continue
                n = np.array((x, y, z)) / max(d, .01); t = max(w - math.acos(max(-1, min(1, float(n @ c)))) for c, w in B) + .10 * math.sin(n[0] * 9 + 2) * math.sin(n[2] * 8) + .06 * math.sin(n[1] * 13); pole = abs(n[1]) > .88
                if d <= R_ + .35 or t > .10 and d <= R_ + 1.05: V[x, y, z] = "pearl" if pole else ("sand" if t < .05 else "green" if t < .20 else "teal") if t > 0 else "navy"
    F = dict(east=(1, 0, 0), west=(-1, 0, 0), up=(0, 1, 0), down=(0, -1, 0), south=(0, 0, 1), north=(0, 0, -1)); terres = []
    for (x, y, z), c in V.items():
        f = [k_ for k_, d in F.items() if (x + d[0], y + d[1], z + d[2]) not in V]
        if f:
            m.box(((x - .5) * u, (y - .5) * u, (z - .5) * u), ((x + .5) * u, (y + .5) * u, (z + .5) * u), c, faces=f)
            if c in ("green", "teal", "sand"): terres.append(((x, y, z), f))
    rr.shuffle(terres)
    for (x, y, z), f in terres[:34]:                               # villes : un point de lumière sur la face libre
        d = F[f[0]]; c = [q * u + e * u * .5 for q, e in zip((x, y, z), d)]; m.c(*c, *[.5 if e else 1.1 for e in d], "led_amber", glow=True)
@reg
def coeur_colonie():
    m = Model("coeur_colonie"); Z = -32; Y = 60
    with m.at(0, 0, Z):
        # assise : deux marches octogonales, bandeau lumineux, quatre vérins d'ancrage
        m.lathe([(38.6, 0), (39.5, 1), (39.5, 4), (37.6, 5.4)], ["dark", "iron", "char"], 8, (None, "tread")); m.lathe([(39.6, 2), (39.6, 3)], "led_amber", 8, glow=1)
        m.lathe([(30, 5.4), (30, 8.4), (28.4, 9.6)], ["white_p", "steel"], 8, (None, "char_p"))
        def pied(i):
            m.cbox((-6, 1, 29), (6, 12, 39.4), "white_p", 1.6, 1); m.cbox((-4, 12, 30), (4, 14, 37), "amber", .8); m.box((-3, 5.4, 39.4), (3, 6.6, 39.6), "led_cyan", glow=True, faces=("south",)); m.cyl(0, 15.4, 33.4, 2.4, 3, "steel", "y", 8); m.hose([(4, 10, 31), (9, 13, 25), (8, 17, 18)], 1.2, "hose_s")
        m.radial(4, pied, .5)
        # quatre berceaux d'essence, un sur chaque côté de l'assise : vie, feu, froid, mémoire
        for i, c in enumerate(("green", "orange", "cyan", "violet")):
            with m.at(ry=90 * i + (28 if i in (0,) else 28)):
                m.cbox((-4.4, 8, 20), (4.4, 12, 28), "char_p", .9, .7); m.cyl(0, 17.6, 24, 2.5, 11, "glass_c", "y", 8, alpha=.35); m.cyl(0, 17.4, 24, 1.3, 9, "led_" + {"orange": "orange"}.get(c, c), "y", 6, glow=1); m.cyl(0, 12.6, 24, 3.1, 1.6, "copper", "y", 8); m.cyl(0, 23.6, 24, 3.1, 1.6, "copper", "y", 8); m.box((-2.4, 9.4, 28), (2.4, 10.4, 28.2), c, faces=("south",)); m.cable([(0, 24.4, 24), (0, 27, 20), (0, 27, 14), (0, 25, 10)], .5, c)
        # fût : la forge des modules, ouïes rougies, couronne de cuivre
        m.lathe([(21, 9.6), (21, 12), (16, 15), (14.4, 26), (17, 29), (17, 32), (13, 34)], ["iron", "char_p", "steel_p", "copper", "iron", "steel"], 8, (None, "dark"))
        def ouie(i):
            with m.at(0, 20.4, 15.6, rx=-8): m.cbox((-4, -4.6, -1), (4, 4.6, .8), "char_p", .7, axis="z"); [m.box((-3, y, .8), (3, y + 1.1, 1), "led_orange", glow=True, faces=("south",)) for y in (-3.4, -1, 1.4)]
        m.radial(8, ouie)
        m.radial(8, lambda i: (m.cbox((-1.6, 28.4, 16), (1.6, 32.8, 19.4), "char", .5), m.box((-.8, 29.6, 19.4), (.8, 31.6, 19.6), "led_amber", glow=True, faces=("south",))), .5)
        # berceau : le grand méridien, gradué, et sa fourche
        for q in (-1, 1): m.cbox((q * 5 - 2.4, 32, -4), (q * 5 + 2.4, 37, 4), "white_p", .9, .6)
        def meridien(ep, r0, r1, mat, n=32, large=2.6):
            for i in range(n):
                a0, a1 = [2 * math.pi * (i + e) / n for e in (0, 1)]; P = lambda r, a, z: (math.sin(a) * r, Y - math.cos(a) * r, z); c = mat if i % 4 else "amber"
                m.face((P(r1, a0, large), P(r1, a1, large), P(r0, a1, large), P(r0, a0, large)), c); m.face((P(r1, a1, -large), P(r1, a0, -large), P(r0, a0, -large), P(r0, a1, -large)), c)
                m.face((P(r1, a1, large), P(r1, a0, large), P(r1, a0, -large), P(r1, a1, -large)), c); m.face((P(r0, a0, large), P(r0, a1, large), P(r0, a1, -large), P(r0, a0, -large)), "char")
        meridien(3, 27.4, 31.4, "white_p"); m.radial(1, lambda i: None)
        for i in range(32):
            a = 2 * math.pi * i / 32; L = 2.4 if i % 4 == 0 else 1.2
            with m.at(math.sin(a) * 27.4, Y - math.cos(a) * 27.4, 0, rz=math.degrees(a)): m.box((-.35, 0, -.8), (.35, L, .8), "led_cyan" if i % 4 == 0 else "steel", glow=i % 4 == 0)
        # l'équateur : anneau plat, coureurs lumineux
        m.tube(0, Y, 0, 30.6, 27.6, 1.8, "steel_p", "y", 24); m.radial(12, lambda i: m.cbox((-1.8, Y - 1.6, 27), (1.8, Y + 1.6, 31.6), "char" if i % 3 else "copper", .4)); m.radial(12, lambda i: m.box((-1, Y - .5, 31.6), (1, Y + .5, 31.8), "led_cyan", glow=True, faces=("south",)))
        # pivots des pôles
        m.lathe([(5, 33.4), (5, 35), (2.6, 36.4), (2.6, 38.6)], ["iron", "copper", "steel"], 8, (None, "amber")); m.lathe([(2.6, Y + 21.6), (2.6, Y + 24), (5, Y + 25), (5, Y + 27)], ["steel", "copper", "iron"], 8, ("amber", None))
        # le monde lui-même est un hologramme : ColonieRenderer y projette la planète où l'on se trouve. Ici, les deux projecteurs et leurs cônes.
        m.lathe([(4.4, 38.6), (5.6, 39.6), (5.6, 41)], ["iron", "char"], 8, (None, "dark")); m.cyl(0, 41.1, 0, 4.4, .5, "led_cyan", "y", 8, glow=1); m.lathe([(4, 41.4), (11, 47)], "plasma_cyan", 8, glow=1, alpha=.16)
        m.lathe([(5.6, 79.2), (5.6, 80.6), (4.4, 81.6)], ["char", "iron"], 8, ("dark", None)); m.cyl(0, 79, 0, 4.4, .5, "led_cyan", "y", 8, glow=1); m.lathe([(11, 73), (4, 78.8)], "plasma_cyan", 8, glow=1, alpha=.16)
        with m.group("orbite", (0, Y, 0), "y", -1.7):
            with m.at(0, Y + 7.6, 0): m.torus(0, 0, 0, 25.2, .22, "led_cyan", n=24, m=4, glow=1, alpha=.35); m.cbox((-2.6, -.8, 24.4), (2.6, .8, 26), "pearl", .4); m.cbox((-1, .4, 24.6), (.8, 1.7, 25.8), "white", .3); m.c(-2.9, 0, 25.2, .8, 1.1, 1.1, "led_blue", glow=True); m.c(1.6, 0, 25.2, .8, 2.2, 2.2, "amber")
        # projecteur du dôme : couronne à quatre ailettes, lentille, faisceau
        m.lathe([(7, Y + 30), (10, Y + 32), (13.4, Y + 37), (14.4, Y + 40), (11.6, Y + 41)], ["iron", "white_p", "steel", "copper"], 8, ("char", "dark")); m.lathe([(9.4, Y + 40.9), (9.4, Y + 41.6), (5, Y + 42.4)], "plasma_cyan", 8, (None, "led_cyan"), 1)
        m.radial(4, lambda i: (m.cbox((-1.6, Y + 32, 9), (1.6, Y + 46, 16.4), "white_p", .7, .8), m.box((-.6, Y + 34, 16.4), (.6, Y + 45, 16.6), "led_amber", glow=True, faces=("south",))))
        with m.group("faisceau", (0, Y + 44, 0), "y", 3, pulse=.08): m.lathe([(7.4, Y + 42.4), (2.2, Y + 51)], "plasma_cyan", 8, glow=1, alpha=.4)
    # façade : pupitre de la colonie, câbles sous la marche
    m.cbox((-13, 4, -4), (13, 7, 6.4), "iron", 1); console(m, 0, 2.6, "s_colonie", 17, "amber", 0, 7, 15); [m.cbox((q * 11 - 2, 7, 0), (q * 11 + 2, 11.4, 4.6), "char_p", .7) for q in (-1, 1)]; [m.led(q * 11, 9.6, 4.7, "green" if q < 0 else "cyan", 2.4, .8) for q in (-1, 1)]
    return m

# ================================================================ 3. moteur de saut (7 × 7 × 12)
@reg
def jump_drive():
    m = Model("jump_drive"); Y = 60
    m.cbox((-54, 0, -183), (54, 3, 7), "dark", 5); m.cbox((-52, 3, -181), (52, 5.4, 5), "char_p", 5, 1); m.box((-46, 5.4, -176), (46, 5.6, 1), "tread", faces=("up",))
    for q in (-1, 1): m.box((q * 53.6, .8, -176), (q * 54.1, 2.4, 0), "hazard"); m.box((q * 47, 5.4, -174), (q * 45.6, 5.9, -2), "led_cyan", glow=True)
    # cinq tranches du tonneau : couronnes de douze modules, espacées
    zs = (-20, -54, -88, -122, -156)
    with m.at(0, Y, 0):
        for si, z in enumerate(zs):
            big = si in (0, 2, 4); Rr = 46 if big else 40
            m.tube(0, 0, z, Rr - 9, 21, 24 if big else 20, "char_p", "z", 24, inner="coil_b"); m.tube(0, 0, z, 22.5, 19.5, 27, "steel", "z", 24, inner="iron")
            def mod(i):
                w = Rr * .235; L = 12 if big else 9
                with m.at(0, 0, z):
                    m.cbox((-w, Rr - 10, -L), (w, Rr - 1.4, L), "white_p" if (i + si) % 3 else "pearl_p", 1.6, axis="z"); m.cbox((-w * .62, Rr - 1.8, -L + 2), (w * .62, Rr + 1.6, L - 2), "char" if (i + si) % 4 else "blue", 1, 1)
                    m.box((-w * .4, Rr + 1.6, -L + 4), (w * .4, Rr + 1.75, L - 4), "ribs", faces=("up",)); m.box((-w * .8, Rr - 4, L), (w * .8, Rr - 3.2, L + .15), "led_cyan" if i % 2 else "led_violet", glow=True, faces=("south",)); m.box((-.9, Rr - 13, -L - .4), (.9, Rr - 5, L + .4), "copper")
            for i in range(12):
                with m.at(rz=i * 30 + 15): mod(i)
            for zz in (-13.4, 13.4):
                m.tube(0, 0, z + zz, Rr - 8, 23, 1.8, "iron", "z", 24)
                for i in range(12):
                    with m.at(rz=i * 30): m.c(0, 31, z + zz * 1.1, 1.8, 13, 1.2, "steel"); m.led(0, 25.4, z + zz * 1.14, "violet", 1.4, 1.4, .4)
            # berceau
            for q in (-1, 1): m.cbox((q * 26 - 6, -Y + 5, z - 9), (q * 26 + 6, -36, z + 9), "iron", 2); m.cbox((q * 24 - 4, -38, z - 7), (q * 24 + 4, -30, z + 7), "amber" if big else "char", 1.4); m.cbox((q * 28 - 9, -Y + 5, z - 11), (q * 28 + 9, -Y + 8, z + 11), "char", 2, 1)
        # intervalles : faisceaux de bobines et de tuyaux entre les tranches
        for a, b in zip(zs, zs[1:]):
            zc = (a + b) / 2
            for i in range(16):
                with m.at(rz=i * 22.5): m.cyl(0, 29, zc, 1.7, abs(a - b) - 20, "copper" if i % 4 else "blue", "z", 8)
            m.lathe_z = None
            with m.at(0, 0, zc, rx=90): m.lathe([(24.2, -6), (25.4, -3), (25.4, 3), (24.2, 6)], "coil_v", 24)
        # âme : tunnel de lumière
        with m.group("core", (0, 0, -88), "z", 1.5): m.cyl(0, 0, -88, 11.5, 176, "plasma_blue", "z", 16, glow=1)
        with m.group("halo", (0, 0, -88), "z", -2.6): m.cyl(0, 0, -88, 15.4, 174, "plasma_violet", "z", 16, glow=1, alpha=.34)
        # bouche avant : iris à lames et couronne tournante
        m.tube(0, 0, 0, 37, 24, 7, "char_p", "z", 24, inner="iron"); m.tube(0, 0, 4.4, 35, 27, 2.4, "steel", "z", 24); m.bolts(0, 0, 5.6, 31, 24, "z", 1.4)
        with m.group("iris", (0, 0, 0), "z", 1):
            for i in range(10):
                with m.at(0, 0, 2, rz=i * 36): m.face(((-3, 12.5, 1), (8, 13.5, 1), (9, 26, 1), (-6, 26, 1)), "steel_p"); m.face(((8, 13.5, -.2), (-3, 12.5, -.2), (-6, 26, -.2), (9, 26, -.2)), "steel_p"); m.box((-2, 21, 1), (4, 22, 1.4), "led_cyan", glow=True)
        m.tube(0, 0, 3.4, 13.4, 12, 2, "led_blue", "z", 24, glow=1)
        # queue : cloche et gerbe de tuyaux
        with m.at(0, 0, -170, rx=-90): m.lathe([(34, 0), (32, 5), (22, 9), (18, 13)], ["char_p", "steel", "iron"], 24, (None, "port"))
        for i in range(6):
            with m.at(rz=i * 60 + 30): m.hose([(0, 16, -180), (0, 28, -182), (0, 37, -176), (0, 39, -168)], 2.4, "hose_s" if i % 2 else "rubber", 1.4)
    # flancs : bancs de condensateurs, passerelle, pupitres
    for q in (-1, 1):
        for j in range(8):
            z = -26 - j * 19
            m.cyl(q * 46.5, 9, z, 4.4, 7, "iron", n=12); m.cyl(q * 46.5, 17, z, 3.9, 10, "violet" if j % 2 else "blue", n=12); m.dome(q * 46.5, 22, z, 3.9, "steel", n=12, steps=3, squash=.7, cap="char"); m.led(q * 46.5, 15.4, z + 4, "cyan", 1.2, 3, .3)
            m.cable([(q * 46.5, 25, z), (q * 44, 30, z + 3), (q * 38, 30, z + 1)], .55, ("red", "amber", "cyan", "green")[j % 4])
        m.pipe([(q * 40, 8, -8), (q * 40, 8, -172)], 1.6, "white", 3, 8); m.pipe([(q * 36.6, 7.4, -8), (q * 36.6, 7.4, -172)], 1.1, "copper", 3, 8)
    for q in (-1, 1): m.cbox((q * 34 - 2.4, 5, 0), (q * 34 + 2.4, 22, 5), "char_p", .8)
    plate(m, 0, 17.6, 4.2, "n_jump", 58); m.box((-32, 13.2, 1), (32, 14.2, 3.4), "iron"); m.cbox((-20, 5, -2), (20, 11, 3), "char_p", 1.4, 1); m.box((-17, 7.6, 3), (17, 8.4, 3.15), "led_blue", glow=True, faces=("south",))
    console(m, -45, 0, "s_jump", 14, "blue", 18, 5.4, 16); console(m, 45, 0, "s_jump2", 14, "violet", -18, 5.4, 16)
    return m

# ================================================================ 4. condenseur de matière noire (5 × 4 × 7)
@reg
def antimatter_synth():
    m = Model("antimatter_synth"); Z = -44
    m.cbox((-38, 0, -103), (38, 2.6, 7), "dark", 5); m.cbox((-36.4, 2.6, -101), (36.4, 4.6, 5), "char_p", 5, .8); m.box((-30, 4.6, -96), (30, 4.75, 0), "tread", faces=("up",))
    with m.at(0, 30, Z):
        # chambre : sphère de tôle rivetée, ceinture, grand hublot
        m.lathe([(19 * math.cos(t), 19 * math.sin(t)) for t in [math.pi * i / 10 - math.pi / 2 for i in range(11)]], "steel_p", 20); m.lathe([(19.6, -3), (20.6, -1.6), (20.6, 1.6), (19.6, 3)], "violet", 20); m.bolts(0, 0, 0, 20.8, 20, "y", 1)
        m.tube(0, 3, 19.4, 9.6, 6.6, 6, "char", "z", 16, inner="iron"); m.tube(0, 3, 22.6, 8.8, 6.8, 1, "steel", "z", 16); m.bolts(0, 3, 23.2, 7.8, 12, "z", .8)
        with m.group("eye", (0, 3, 20.6), "z", 3): m.cyl(0, 3, 20.6, 6.7, 1, "plasma_violet", "z", 16, glow=1); m.radial(1, lambda i: None)
        with m.group("knot", (0, 3, 21.6), "z", -5, pulse=.14): m.cyl(0, 3, 21.4, 2.4, 1, "led_white", "z", 10, glow=1); [m.c(0, 3, 21.4, 11, .5, .3, "led_magenta", glow=True, tint=None)]
        # douze collimateurs radiaux
        for i in range(10):
            a = 36 * i
            if i in (0,): continue
            with m.at(ry=a):
                m.cbox((-3, -4, 18), (3, 4, 25), "char", 1, axis="z"); m.cyl(0, 0, 27.4, 2.8, 6, "violet", "z", 10); m.cyl(0, 0, 30.8, 3.3, 1.6, "steel", "z", 10, cap="port"); m.cbox((-2, -26, 23), (2, -3, 27), "iron", .6); m.led(0, 4.4, 22, "violet", 2, .4, 4)
        # tête cryogénique et gros flexibles vers les canons
        m.lathe([(11, 16), (12.4, 18), (12.4, 21), (8, 23.6)], ["iron", "white", "char"], 16, (None, "flange")); m.lathe([(5, 23.6), (5, 29), (3.6, 30.4)], ["foil", "gold"], 12, (None, "char"))
        for q in (-1, 1): m.hose([(q * 4, 25, -2), (q * 12, 30, -8), (q * 19, 22, -20), (q * 19, 6, -26)], 3, "rubber", 1.5, 10)
    # deux accélérateurs linéaires vers l'arrière
    for q in (-1, 1):
        x = q * 19
        with m.at(x, 24, 0):
            m.cyl(0, 0, -78, 4.4, 46, "steel", "z", 14)
            for j in range(6): z = -60 - j * 7; m.cyl(0, 0, z, 8, 4.2, "copper" if j % 2 else "coil", "z", 14, cap="char"); m.cbox((-3, 7, z - 1.4), (3, 10.6, z + 1.4), "violet" if j % 2 else "char", .5, .5); m.led(0, 10.8, z, "violet", 1.6, .4, 1.2)
            m.cyl(0, 0, -99.4, 7, 3, "char", "z", 14, cap="port")
            for z in (-62, -82, -97): m.cbox((-8.4, -20, z - 2), (8.4, -5, z + 2), "iron", 1); m.cbox((-10, -20, z - 3), (10, -17, z + 3), "char", 1, .8)
            m.cable([(3, 10.6, -58), (6, 14, -70), (3, 11, -82), (6, 13, -92), (2, 6, -99)], .6, "red"); m.cable([(-3, 10.6, -58), (-6, 13, -66), (-3, 11.6, -76), (-5, 13, -90), (-2, 6, -99)], .6, "green")
    # réservoirs d'azote de garde et enseigne
    for q in (-1, 1):
        m.lathe_at = 0
        with m.at(q * 30, 4.6, -10): m.lathe([(6, 0), (6, 2)], "iron", 12); m.lathe([(5.4, 2), (5.4, 20)], "violet", 12); m.dome(0, 20, 0, 5.4, "steel", n=12, steps=3, cap="fan"); m.lathe([(5.7, 6), (5.7, 8)], "white", 12); m.hose([(0, 25, 0), (-q * 2, 31, -6), (-q * 8, 30, -14), (-q * 13, 27, -20)], 1.4, "hose_s")
    # tiroir à échantillons : cristaux d'exotite
    m.cbox((-13, 4.6, -4), (13, 15, 5.4), "char_p", 1.4, 1); m.box((-9, 6, 5.4), (9, 13, 5.6), "dark"); m.cbox((-8, 6.6, 5.2), (8, 11.6, 7.4), "white", .6, axis="z"); m.box((-5, 10, 7.4), (5, 10.8, 8), "steel"); m.led(-10.6, 9.6, 5.6, "violet", .8, 5, .3); m.led(10.6, 9.6, 5.6, "violet", .8, 5, .3); m.box((-6, 7.4, 7.4), (6, 9.2, 7.5), "led_violet", glow=True, faces=("south",))
    plate(m, 0, 19, 4, "n_dark", 30); console(m, -25, 1.6, "s_dark", 12, "violet", 20, 4.6, 14); console(m, 25, 1.6, "s_dark", 12, "violet", -20, 4.6, 14)
    return m

# ================================================================ 5. réserve de batteries (3 × 3 × 2)
@reg
def battery_bank():
    m = Model("battery_bank")
    m.cbox((-24, 0, -23.6), (24, 2.4, 7.6), "dark", 2); m.cbox((-23.4, 2.4, -23), (23.4, 38, 1.4), "char_p", 1.4); m.box((-22, 1, 7.6), (22, 1.9, 7.8), "led_green", glow=True, faces=("south",))
    for ci, x in enumerate((-15.2, 0, 15.2)):
        m.cbox((x - 7.2, 2.4, 0), (x + 7.2, 37, 3), "iron", .8)
        for j in range(6):
            y = 4 + j * 5.4; lit = j < 5 - (ci == 2)
            m.cbox((x - 6.4, y, 1.4), (x + 6.4, y + 4.7, 6.6), "char", .9, .5, .5); m.box((x - 5, y + 1.1, 6.6), (x + 5, y + 3.6, 6.7), "dark", faces=("south",))
            for q in range(7): m.box((x - 4.6 + q * 1.35, y + 1.5, 6.7), (x - 3.8 + q * 1.35, y + 3.2, 6.95), "led_green" if lit else "iron", glow=lit)
            m.box((x - 5.6, y + 3.9, 6.6), (x - 3.4, y + 4.3, 7.4), "steel"); m.box((x + 3.4, y + 3.9, 6.6), (x + 5.6, y + 4.3, 7.4), "steel"); m.c(x + 5.5, y + 1.5, 6.8, .8, .8, .5, "amber")
        for q in (-1, 1): m.cbox((x + q * 7.1 - .7, 2.4, 2), (x + q * 7.1 + .7, 37.4, 7.2), "steel", .4)
    # tête : afficheur sur toute la largeur, barres de cuivre
    m.cbox((-24, 37, -23.4), (24, 47, 4.4), "char_p", 1.6, 1.4); m.cbox((-22.6, 38, 3.6), (22.6, 46.4, 7.6), "dark", 1, axis="z"); m.box((-21, 38.8, 7.6), (21, 45.6, 7.7), "dark", faces=("south",), front={"south": "s_batt"}, glow=True); m.box((-22.6, 46.4, 2), (22.6, 47.2, 7.8), "green")
    for x in (-12, 0, 12): m.box((x - 1.2, 47, -20), (x + 1.2, 48, 0), "copper"); m.cyl(x, 47.4, -20, 2, 1.6, "amber", n=8)
    for q in (-1, 1):
        for i, c in enumerate(("green", "orange", "green", "amber")): m.cable([(q * 23.2, 42 - i, 0 - i * 2), (q * 24.6, 36, -2 - i * 2), (q * 24.4, 20 - i * 3, -3 - i * 2), (q * 23.2, 12 - i * 2, -1 - i * 2)], .55, c)
        m.box((q * 23.4, 6, -20), (q * 23.8, 34, -9), "fins", faces=("east" if q > 0 else "west",))
    m.face(((23.45, 14, -7.6), (23.45, 14, -8.4), (23.45, 15, -8.4), (23.45, 15, -7.6)), "led_amber", 1)
    m.box((-20, 5, -23.2), (20, 35, -23), "fins", faces=("north",)); m.face(((8, 38.6, -23.5), (-8, 38.6, -23.5), (-8, 42, -23.5), (8, 42, -23.5)), "t_hv", stretch=True)
    return m

# ================================================================ 6. pile à combustible de secours (3 × 3 × 2)
@reg
def fuel_cell():
    m = Model("fuel_cell")
    m.cbox((-24, 0, -23.6), (24, 2.2, 7.6), "dark", 2); m.cbox((-23, 2.2, -22.8), (23, 4, 6.6), "white_p", 2, .6); feet(m, (-20, 20), (-20, 4), 0, 1)
    # empilement de plaques bipolaires entre deux flasques, tirants
    m.cbox((-15, 4, -13), (-11.6, 27, 4), "white", 1.2, axis="x"); m.cbox((11.6, 4, -13), (15, 27, 4), "white", 1.2, axis="x")
    for i in range(19): x = -11 + i * 1.22; m.box((x - .38, 6 if i % 2 else 5.2, -11.6 if i % 2 else -12.2), (x + .38, 25.4 if i % 2 else 26.2, 2.6 if i % 2 else 3.2), ("copper", "dark", "steel", "char")[i % 4])
    for y in (7.4, 23.8):
        for z in (-10.4, 1.4): m.cyl(0, y, z, .7, 33, "steel", "x", 8); [m.cyl(q * 15.6, y, z, 1.5, 1.2, "iron", "x", 6) for q in (-1, 1)]
    m.box((-9, 26.2, -9), (9, 26.9, 0), "led_amber", glow=True); m.cbox((-10.6, 26.6, -10.4), (10.6, 30, 1.4), "char_p", 1, 1); plate(m, 0, 33.6, 1.8, "n_cell", 26); m.box((-10, 30, -1), (-8.6, 33, 1), "iron"); m.box((8.6, 30, -1), (10, 33, 1), "iron")
    # sphères d'hydrogène et d'oxygène
    for q, c, t in ((-1, "orange", "t_h2"), (1, "cyan", "t_o2")):
        with m.at(q * 14.5, 38.6, -13.6): m.ball(0, 0, 0, 8.6, "white", 16, 10); m.lathe([(8.9, -1.1), (8.9, 1.1)], c, 16); m.radial(4, lambda i: m.c(0, -8, 7.2, 1.4, 9, 1.4, "steel")); m.cyl(0, 8.8, 0, 1.8, 1.6, "steel", n=8); m.face(((-2.5, 1.2, 8.7), (2.5, 1.2, 8.7), (2.5, 3.9, 8.7), (-2.5, 3.9, 8.7)), t, stretch=True)
        m.lathe_at = 0; m.cbox((q * 14.5 - 8, 4, -22), (q * 14.5 + 8, 28.6, -14), "char_p", 1.6, 1); m.pipe([(q * 14.5, 47.6, -13.6), (q * 14.5, 47.6, -5), (q * 19.6, 42, -2), (q * 19.6, 15, -2), (q * 15.4, 15, -2)], 1.1, c, 2.6, 8); m.cyl(q * 19.6, 28, -2, 2.2, 3, "iron", n=8); m.c(q * 19.6, 28, .8, 3.6, .8, .8, "red")
    # onduleur et pupitre en façade
    m.cbox((-21, 4, 3.4), (-16, 17, 7), "white_p", .8, .6); m.box((-20, 8, 7), (-17, 15, 7.1), "ribs_d", faces=("south",)); m.cbox((16, 4, 3.4), (21, 17, 7), "white_p", .8, .6); m.face(((16.8, 9, 7.1), (20.2, 9, 7.1), (20.2, 12.4, 7.1), (16.8, 12.4, 7.1)), "dial", stretch=True); m.led(17.4, 14.6, 7.1, "green"); m.led(19.4, 14.6, 7.1, "amber")
    with m.at(0, 4, 4.4): m.cbox((-9, 0, -1), (9, 4, 3), "char", .8, .6); m.box((-7.4, 1, 3), (7.4, 3, 3.1), "dark", faces=("south",), front={"south": "keys"}); m.cbox((-6.6, 4.4, .4), (6.6, 12.6, 2.4), "dark", .7, axis="z"); m.box((-5.8, 5, 2.4), (5.8, 12, 2.5), "dark", faces=("south",), front={"south": "s_cell"}, glow=True)
    m.cable([(-16, 12, 6), (-12, 6, 7), (-9, 6, 6)], .5, "amber"); m.cable([(16, 12, 6), (12, 6, 7), (9, 6, 6)], .5, "red")
    return m

# ================================================================ 7. climatisation (3 × 3 × 2)
@reg
def hvac():
    m = Model("hvac")
    m.cbox((-24, 0, -23.6), (24, 2.4, 7), "dark", 2); m.cbox((-23, 2.4, -22.6), (23, 35, 4.4), "white_p", 2.4, 1.6); m.box((-22, 1, 7), (22, 1.8, 7.2), "led_cyan", glow=True, faces=("south",))
    for q in (-1, 1):                                       # deux grands ventilateurs carénés
        x = q * 11.2
        m.cbox((x - 10.2, 10.6, 3), (x + 10.2, 32, 5.6), "char", 2.6, axis="z"); m.tube(x, 21.2, 5.6, 10, 8.6, 2.6, "white", "z", 20, inner="cyan"); m.cyl(x, 21.2, 4.8, 8.8, 1.2, "black", "z", 16)
        with m.group("fan" + str(q), (x, 21.2, 6), "z", 3.2 * q):
            for i in range(7):
                with m.at(x, 21.2, 5.9, rz=i * 360 / 7): m.face(((-1, 1.6, .2), (1.6, 1.4, .9), (4, 8, .9), (-1.2, 8.3, .1)), "steel"); m.face(((1.6, 1.4, .85), (-1, 1.6, .15), (-1.2, 8.3, .05), (4, 8, .85)), "iron")
            m.cyl(x, 21.2, 6.2, 2.1, 1.8, "cyan", "z", 10); m.cyl(x, 21.2, 7.2, 1, .5, "white", "z", 8)
        for a in (0, 60, 120):
            with m.at(x, 21.2, 7.2, rz=a): m.c(0, 0, 0, 18, .5, .5, "steel")
        for r in (4.4, 7): m.torus(x, 21.2, 7.2, r, .26, "steel", "z", 20, 4)
    m.box((-20, 4, 4.4), (20, 9.6, 5), "ribs"); m.cbox((-21.4, 3.2, 4.2), (21.4, 4.2, 6), "cyan", .4); m.cbox((-21.4, 9.4, 4.2), (21.4, 10.2, 6), "white", .4)
    plate(m, -8.4, 34.8, 4.6, "n_hvac", 24, lamp=False); m.box((8, 32.6, 5), (18.6, 38.4, 5.1), "dark", faces=("south",), front={"south": "s_hvac"}, glow=True); m.cbox((7, 31.8, 2), (19.6, 39.2, 4.98), "dark", .8, axis="z")
    # collecteur : deux gaines rectangulaires, groupe compresseur, calorifuge doré
    for x in (-13, 3): m.cbox((x - 6, 35, -19), (x + 6, 40, -5), "steel_p", 1); m.cbox((x - 6.8, 40, -19.8), (x + 6.8, 41.4, -4.2), "iron", 1); m.cbox((x - 5.6, 41.4, -18.6), (x + 5.6, 47.6, -5.4), "white_p", 1); m.box((x - 5.7, 43, -18.7), (x + 5.7, 44, -5.3), "cyan")
    m.cyl(16.6, 38.6, -12, 4.4, 8, "char", n=14); m.dome(16.6, 42.6, -12, 4.4, "blue", n=14, steps=3, squash=.7, cap="flange"); m.pipe([(16.6, 38, -7), (16.6, 38, 1), (21.6, 34, 1), (21.6, 10, 1)], 1, "copper", 2, 8); m.hose([(13, 40, -16), (11, 45, -18), (11, 45, -8), (13.6, 41, -9)], .9, "hose_y")
    for q, f in ((-1, "west"), (1, "east")): m.box((q * 23, 8, -19), (q * 23.5, 30, -3), "fins", faces=(f,)); m.cbox((q * 23.4 - .6, 6.6, -20.4), (q * 23.4 + .6, 7.8, -1.6), "cyan", .2); m.cbox((q * 23.4 - .6, 30, -20.4), (q * 23.4 + .6, 31.2, -1.6), "cyan", .2)
    m.box((-18, 6, -23), (18, 31, -22.6), "mesh", faces=("north",))
    return m

# ================================================================ 8. recyclage de l'air (3 × 3 × 3)
@reg
def atmo_recycler():
    m = Model("atmo_recycler"); Z = -16
    m.cbox((-24, 0, -39.6), (24, 2.4, 7.6), "dark", 3); m.cbox((-23, 2.4, -38.6), (23, 4.4, 6.6), "white_p", 3, .8); m.box((-20, 1, 7.6), (20, 1.8, 7.8), "led_cyan", glow=True, faces=("south",))
    # filtre à cartouches : tambour plissé, chapeau à turbine
    with m.at(9, 4.4, Z - 4):
        m.lathe([(13.6, 0), (13.6, 2.6)], "iron", 20); m.radial(20, lambda i: m.cbox((-1.35, 2.6, 9.6), (1.35, 24, 13), "white" if i % 2 else "pearl", .8, axis="y")); m.lathe([(10, 2.6), (10, 24)], "char", 20)
        m.lathe([(13.9, 24), (14.4, 26), (14.4, 29), (11.8, 32.6), (10.4, 33.2)], ["cyan", "cyan", "white", "white"], 20, (None, "black")); m.lathe([(13.7, 11.6), (13.9, 12.4), (13.7, 13.2)], "cyan", 20)
        with m.group("turbine", (0, 33, 0), "y", 3): m.radial(9, lambda i: m.face(((-1, 33.3, 2), (1.6, 34.4, 2), (3.4, 34.4, 9.4), (-1.8, 33.2, 9.6)), "steel")); m.radial(9, lambda i: m.face(((1.6, 34.4, 2), (-1, 33.3, 2), (-1.8, 33.2, 9.6), (3.4, 34.4, 9.4)), "iron")); m.cyl(0, 34.2, 0, 2.6, 2.4, "cyan", n=12)
        m.torus(0, 34.6, 0, 10.6, .8, "steel", n=20, m=6); [m.sweep([(math.cos(a) * 10.6, 35, math.sin(a) * 10.6), (-math.cos(a) * 10.6, 35, -math.sin(a) * 10.6)], .4, "steel", 6) for a in (0, math.pi / 3, 2 * math.pi / 3)]
    # réacteur de Sabatier : colonne vitrée où bouillonne la culture d'algues
    with m.at(-14, 4.4, -26):
        m.lathe([(8, 0), (8, 3), (7, 4.4)], ["iron", "steel"], 16); m.lathe([(5.4, 4.4), (5.4, 31)], "plasma_green", 14, glow=1); m.lathe([(6.4, 4.4), (6.4, 31)], "glass", 14, alpha=.28); m.lathe([(7, 31), (8, 32.4), (8, 35.4), (5, 38), (2, 38.6)], ["steel", "white", "white", "steel"], 16, (None, "flange"))
        m.radial(4, lambda i: m.cbox((-.9, 3, 6), (.9, 33, 7.6), "white", .4)); m.lathe([(7.5, 17), (7.5, 18.4)], "steel", 16); m.pipe([(0, 38.6, 0), (0, 41.6, 0), (12, 41.6, 4), (21, 41, 6)], 1.4, "steel", 3, 10)
    # bac de zéolithe et soufflante, à gauche
    m.cbox((-22, 4.4, -14), (-6, 17, 4.6), "white_p", 1.6, 1.4); m.box((-20, 7, 4.6), (-8, 13.6, 4.75), "ribs_w", faces=("south",)); m.box((-19.4, 14.4, 4.6), (-8.6, 15, 4.8), "led_green", glow=True, faces=("south",)); m.cyl(-14, 19, -8, 5, 4, "char", n=14); m.cyl(-14, 23, -8, 4.4, 4, "blue", n=14, cap="fan_c"); m.hose([(-14, 25, -8), (-14, 33, -7), (-6, 34, -8), (-2, 27, -13)], 2.2, "hose_s", 1.2, 10)
    m.pipe([(-20, 17, -10), (-20, 24, -10), (-20, 24, -19)], 1.2, "copper", 2, 8)
    plate(m, 9, 10, 5.8, "n_atmo", 25, lamp=True); m.cbox((-4, 4.4, 1), (22.4, 7.4, 5.4), "iron", .8); m.cbox((0, 14.4, 1.4), (17, 26, 4), "dark", 1, axis="z"); m.box((1, 15.2, 4), (16, 25.2, 4.1), "dark", faces=("south",), front={"south": "s_atmo"}, glow=True); m.box((7, 7, 1), (10, 15, 3), "iron")
    m.cable([(18, 7, 3), (23, 12, 0), (23, 22, -6), (21, 28, -10)], .5, "green"); m.cable([(0, 7, 3), (-4, 12, 5), (-6, 15, 2)], .5, "amber")
    return m

# ================================================================ 9. électrolyse (3 × 4 × 3)
@reg
def industrial_electrolyzer():
    m = Model("industrial_electrolyzer")
    m.cbox((-24, 0, -39.6), (24, 2.4, 7.6), "dark", 3); m.cbox((-23, 2.4, -38.6), (23, 4.6, 6.6), "char_p", 3, .8); m.box((-20, 1, 7.6), (20, 1.8, 7.8), "led_blue", glow=True, faces=("south",))
    # six cellules : socle strié, cuve blanche cerclée de bleu, hublot où montent les bulles
    for i, x in enumerate((-14.6, 0, 14.6)):
        for j, z in enumerate((-7, -28)):
            with m.at(x, 4.6, z):
                m.lathe([(6.8, 0), (6.8, 6)], "ribs", 14); m.lathe([(6.2, 6), (6.2, 7)], "blue", 14); m.lathe([(6.4, 7), (6.4, 30)], "white", 14); m.lathe([(6.4 * math.cos(t), 30 + 5 * math.sin(t)) for t in [math.pi / 2 * v / 4 for v in range(5)]], "white", 14)
                for y in (10.6, 26.6): m.lathe([(6.7, y), (6.7, y + 1.5)], "blue", 14)
                m.radial(6, lambda q: m.sweep([(0, 28 + 6.7 * math.sin(t) * .8, 6.6 * math.cos(t)) for t in (0, .4, .8, 1.2)], .45, "blue", 4), .5)
                m.cyl(0, 36, 0, 2.2, 2, "steel", n=10); m.cyl(0, 37.8, 0, 1.2, 2.4, "orange" if (i + j) % 2 else "cyan", n=8)
                if j == 0: m.cbox((-2.8, 13, 5.2), (2.8, 25.4, 6.9), "steel", .8, axis="z"); m.box((-2, 13.8, 6.9), (2, 24.6, 7), "dark", faces=("south",), front={"south": "plasma_cyan"}, glow=True); m.led(0, 28.7, 6.6, "green", 1.4, .7)
    # barres d'alimentation en cuivre sous les cuves
    for z in (-7, -28): m.box((-22.6, 7.6, z + 7), (22.6, 9.2, z + 7.8), "copper"); m.box((-22.6, 7.6, z - 7.8), (22.6, 9.2, z - 7), "copper")
    # rampes de collecte : hydrogène et oxygène
    for z, c, t in ((-7, "orange", "t_h2"), (-28, "cyan", "t_o2")):
        m.cyl(0, 45.6, z, 2.4, 44, "steel", "x", 12, cap="flange")
        for x in (-14.6, 0, 14.6): m.cyl(x, 45.6, z, 3, 2.4, c, "x", 12)
        m.cyl(-22.6, 45.6, z, 3.4, 1.8, "iron", "x", 12, cap="port"); m.cyl(22.6, 45.6, z, 3.4, 1.8, "iron", "x", 12, cap="port")
        for q in (-1, 1): m.cbox((q * 21.6 - 1.2, 4.6, z - 1.4), (q * 21.6 + 1.2, 43, z + 1.4), "white", .5)
    with m.at(-7.3, 49.6, -17.5): m.lathe([(5.4, 0), (5.4, 9)], "orange", 14); m.dome(0, 9, 0, 5.4, "steel", n=14, steps=3, squash=.7, cap="flange"); m.face(((-2.2, 2.6, 5.5), (2.2, 2.6, 5.5), (2.2, 5.6, 5.5), (-2.2, 5.6, 5.5)), "t_h2", stretch=True)
    with m.at(7.3, 49.6, -17.5): m.lathe([(5.4, 0), (5.4, 9)], "cyan", 14); m.dome(0, 9, 0, 5.4, "steel", n=14, steps=3, squash=.7, cap="flange"); m.face(((-2.2, 2.6, 5.5), (2.2, 2.6, 5.5), (2.2, 5.6, 5.5), (-2.2, 5.6, 5.5)), "t_o2", stretch=True)
    m.cbox((-15, 47.4, -25), (15, 49.6, -10), "char_p", 1.4); m.pipe([(-7.3, 48, -11), (-7.3, 45.6, -9)], 1.2, "steel", 1, 8); m.hose([(7.3, 48, -24), (7.3, 50, -29), (3, 48, -29)], 1.2, "hose_s")
    plate(m, -5, 47.6, -3.2, "n_elec", 30); m.box((10.4, 43.6, -3.4), (21, 51, -3.3), "dark", faces=("south",), front={"south": "s_elec"}, glow=True); m.cbox((9.6, 42.8, -5.6), (21.8, 51.8, -3.42), "dark", .8, axis="z")
    m.pipe([(-20, 6, 4.6), (0, 6, 4.6), (20, 6, 4.6)], 1.3, "blue", 2, 8); [m.cyl(x, 6, 4.6, 2, 2.4, "iron", "x", 8) for x in (-14.6, 0, 14.6)]; m.c(7.3, 8.8, 4.6, 3.4, .8, .8, "red"); m.cyl(7.3, 7.6, 4.6, .6, 2, "steel", n=6)
    return m

# ================================================================ 10. eau potable (3 × 4 × 3)
@reg
def water_tank():
    m = Model("water_tank"); Z = -16
    m.cbox((-24, 0, -39.6), (24, 2.4, 7.6), "dark", 3); m.cbox((-22.6, 2.4, -38), (22.6, 4.4, 6), "steel_p", 3, .8)
    with m.at(0, 4.4, Z):
        m.lathe([(20, 0), (20.6, 1.4), (20.6, 4), (19.6, 5)], ["iron", "char", "iron"], 24); m.lathe([(19, 5), (19, 40)], "white_p", 24); m.lathe([(19 * math.cos(t), 40 + 11 * math.sin(t)) for t in [math.pi / 2 * v / 5 * .92 for v in range(6)]], "white", 24, (None, "char"))
        for y, c in ((8, "blue"), (22.4, "blue"), (37, "blue")): m.lathe([(19.4, y), (20, y + .8), (20, y + 2.2), (19.4, y + 3)], c, 24)
        m.radial(12, lambda i: m.cbox((-1.1, 5, 18.6), (1.1, 40, 20.6), "pearl" if i % 3 else "steel", .6), .5)
        m.lathe([(7, 50), (7, 52.4), (5.6, 53.6)], ["blue", "steel"], 14, (None, "flange")); m.torus(0, 50, 0, 12.6, .7, "amber", n=24, m=6); m.radial(8, lambda i: m.c(0, 48, 12.6, .7, 4, .7, "amber"))
        # échelle
        for q in (-1, 1): m.sweep([(q * 2.6, 0, -21.4), (q * 2.6, 46, -21.4), (q * 2.6, 49.6, -16)], .5, "amber", 6)
        for j in range(12): m.c(0, 3 + j * 3.8, -21.4, 5.2, .6, .6, "amber")
    # colonne de niveau : tube lumineux gradué, en façade
    m.cbox((-4, 6, 2), (4, 50, 5.4), "char", 1.2, 1.2, 1); m.cyl(0, 27, 5.6, 1.9, 36, "plasma_blue", n=12, glow=1); m.cyl(0, 27, 5.6, 2.35, 38, "glass", n=12, alpha=.28); m.cyl(0, 47, 5.6, 2.7, 2, "steel", n=12); m.cyl(0, 8.4, 5.6, 2.7, 2, "steel", n=12)
    for j in range(9): m.box((2.6, 12 + j * 3.8, 5.4), (3.8 if j % 2 else 4.6, 12.5 + j * 3.8, 5.8), "white")
    # pompes et vannes
    for q in (-1, 1):
        x = q * 14.6
        m.cbox((x - 5, 4.4, -.4), (x + 5, 6, 6.6), "iron", .8); m.cyl(x, 10, 2.6, 3.7, 7, "blue", n=14); m.lathe_at = 0; m.cyl(x, 14.4, 2.6, 3.1, 2, "steel", n=14, cap="fan_w"); m.pipe([(x, 9, 6), (x, 9, 7.4), (x - q * 8, 9, 6.4)], 1.2, "steel", 1.4, 8); m.pipe([(x + q * 3, 8, 2), (x + q * 6.6, 8, 2), (x + q * 6.6, 8, -8)], 1.4, "steel", 2, 8); m.led(x, 11.6, 6.2, "green" if q > 0 else "blue", 1.4, .7, .5); m.torus(x - q * 6, 12, 6.4, 1.6, .35, "red", "z", 10, 5)
    plate(m, -12.6, 30, 6.6, "n_water", 17, ry=-28, lamp=False); m.cbox((8, 26, 3), (18, 34, 5), "dark", .8, axis="z"); m.box((8.6, 26.6, 5), (17.4, 33.4, 5.1), "dark", faces=("south",), front={"south": "s_water"}, glow=True); m.c(13, 30, .5, 3, 3, 6, "iron")
    m.pipe([(11, 39, -29), (16, 39, -35), (21.4, 34, -37), (21.4, 12, -37), (21.4, 5, -33)], 1.6, "steel", 3, 10); m.pipe([(-11, 39, -29), (-16, 39, -35), (-21.4, 34, -37), (-21.4, 12, -37), (-21.4, 5, -33)], 1.6, "blue", 3, 10)
    return m

# ================================================================ 11. craqueur d'ammoniac (3 × 3 × 2)
@reg
def ammonia_cracker():
    m = Model("ammonia_cracker"); Z = -8
    m.cbox((-24, 0, -23.6), (24, 2.4, 7.6), "dark", 2); m.cbox((-23, 2.4, -22.8), (23, 4.2, 6.8), "char_p", 2, .6); m.box((-20, 1, 7.6), (20, 1.8, 7.8), "led_orange", glow=True, faces=("south",))
    # four : colonne à résistances incandescentes sous grille
    with m.at(0, 4.2, Z):
        m.lathe([(10, 0), (10.6, 1), (10.6, 4), (9, 5.4)], ["iron", "amber", "iron"], 16); m.lathe([(6, 5.4), (6, 24)], "plasma_orange", 14, glow=1)
        for y in range(6): m.torus(0, 7.4 + y * 3, 0, 7.4, .75, "led_orange", n=16, m=6, glow=1)
        m.radial(8, lambda i: m.cbox((-.9, 5, 8), (.9, 25, 9.8), "char", .4)); m.lathe([(9.2, 14), (9.9, 14.6), (9.9, 15.8), (9.2, 16.4)], "iron", 16)
        m.lathe([(9, 24), (10.6, 25.4), (10.6, 29), (7, 33), (5, 34)], ["iron", "amber", "steel_p", "steel"], 16, (None, "flange")); m.cyl(0, 36.6, 0, 3, 5.4, "steel", n=12); m.cyl(0, 40, 0, 4, 1.8, "iron", n=12, cap="port")
    # deux cuves inclinées, à la manière d'un étage de synthèse
    for q, c, t in ((-1, "green", "t_n2"), (1, "orange", "t_h2")):
        with m.at(q * 14.6, 17, -8, rz=q * 13):
            m.lathe([(5.6 * math.cos(v), -11 + 3.6 * math.sin(v)) for v in (-1.45, -1, -.5, 0)], "steel", 14); m.lathe([(5.6, -11), (5.6, 11)], "white", 14); m.lathe([(5.6 * math.cos(v), 11 + 4 * math.sin(v)) for v in (0, .5, 1, 1.4)], c, 14, (None, "flange"))
            for y in (-8, 7): m.lathe([(6, y), (6, y + 1.8)], c, 14)
            m.face(((-2.2, -1.3, 5.7), (2.2, -1.3, 5.7), (2.2, 1.7, 5.7), (-2.2, 1.7, 5.7)), t, stretch=True); m.cbox((-2, 3.6, 5), (2, 5.4, 6.6), "char", .4, axis="z"); m.led(-.9, 4.5, 6.8, "green"); m.led(.9, 4.5, 6.8, "amber")
        m.cbox((q * 15 - 5, 4.2, -13), (q * 15 + 5, 7, -3), "iron", 1.2, .8); m.hose([(q * 11.2, 31, -8), (q * 12.6, 38, -8), (q * 8, 42.4, -8), (q * 3.2, 38.4, -8)], 1.8, "hose_s" if q > 0 else "hose_y", 1.1)
        m.pipe([(q * 23, 8, -8), (q * 18, 8, -8)], 1.8, "steel", 1, 10); m.cyl(q * 23.2, 8, -8, 3, 1.4, "iron", "x", 12, cap="port")
        m.pipe([(q * 13, 6, -1), (q * 13, 6, 3), (q * 6, 6, 3)], 1.1, "copper", 2, 8)
    # façade
    m.cbox((-13, 4.2, 2.6), (13, 11.6, 6.6), "char_p", 1, .8); plate(m, 0, 8, 6.8, "n_crack", 22, lamp=True)
    m.cbox((9.6, 13, 3.4), (20.6, 21.4, 5), "dark", .8, axis="z"); m.box((10.3, 13.7, 5), (19.9, 20.7, 5.1), "dark", faces=("south",), front={"south": "s_crack"}, glow=True); m.box((14, 4.4, 2.8), (16, 13.4, 4.4), "iron")
    m.cbox((-20, 4.2, 3), (-15, 15, 6.4), "amber", .7, .6); m.face(((-19.4, 9.4, 6.5), (-15.6, 9.4, 6.5), (-15.6, 13.2, 6.5), (-19.4, 13.2, 6.5)), "dial", stretch=True); m.box((-19.2, 5.6, 6.4), (-15.8, 8, 6.5), "ribs_d", faces=("south",)); m.cable([(-17, 15, 5), (-16, 22, 3), (-9, 24, 0), (-7, 20, -1)], .5, "red")
    return m

# ================================================================ 12. cuve à biomasse (3 × 4 × 3)
@reg
def biomass_tank():
    m = Model("biomass_tank"); Z = -16
    with m.at(0, 0, Z):
        m.lathe([(23, 0), (23.8, 1), (23.8, 4), (22.4, 5.4)], ["dark", "char", "iron"], 16, (None, "char")); m.lathe([(23.9, 1.6), (23.9, 2.8)], "led_lime", 16, glow=1); m.radial(8, lambda i: m.cbox((-3.4, 4, 17), (3.4, 11, 23), "char_p", 1, 1.4))
        m.lathe([(18.4, 5.4), (18.4, 10), (17, 11.6)], ["iron", "lime"], 20); m.lathe([(17.6, 11.6), (17.6, 12.6)], "led_lime", 20, glow=1)
        # cuve de verre : milieu de culture, agitateur, bulles
        m.lathe([(14.6, 12), (14.6, 45)], "plasma_green", 20, glow=1, alpha=.42); m.lathe([(16, 12), (16, 50)], "glass", 20, alpha=.20); m.lathe([(.1, 45), (14.6, 45.1)], "plasma_green", 20, glow=1, alpha=.7)
        with m.group("stir", (0, 28, 0), "y", 1.6):
            m.cyl(0, 31, 0, 1.2, 40, "steel", n=8)
            for y, a in ((17, 0), (26, 45), (35, 90)):
                with m.at(0, y, 0, ry=a): [m.face(((q * 1, -1.6, -1), (q * 10.6, -1.6, -1.6), (q * 10.6, 1.6, 1.6), (q * 1, 1.6, 1)), "steel") for q in (-1, 1)]; [m.face(((q * 10.6, -1.6, -1.5), (q * 1, -1.6, -.9), (q * 1, 1.6, 1.1), (q * 10.6, 1.6, 1.7)), "iron") for q in (-1, 1)]; m.cyl(0, 0, 0, 2.2, 3, "iron", n=8)
            rr = random.Random(8)
            for i in range(26): a, r, y = rr.uniform(0, 6.28), rr.uniform(3, 12), rr.uniform(14, 43); m.c(math.cos(a) * r, y, math.sin(a) * r, *(3 * [rr.choice((.7, 1, 1.5, 2.2))]), "led_lime" if i % 3 else "olive", glow=bool(i % 3))
        m.radial(8, lambda i: (m.cbox((-1.3, 10, 15.6), (1.3, 52, 18.4), "white" if i % 2 else "steel", .7), m.box((-.5, 14, 18.4), (.5, 48, 18.6), "led_lime", glow=True, faces=("south",)) if i % 2 else None), .5)
        m.lathe([(16.8, 28.4), (17.6, 29.2), (17.6, 31), (16.8, 31.8)], "steel", 20)
        # couvercle, moteur d'agitation, piquages
        m.lathe([(17, 49), (19.4, 50.4), (19.4, 54), (13, 58), (8, 59.4)], ["iron", "lime", "white_p", "steel"], 20, (None, "char")); m.lathe([(18, 49.1), (16.4, 49)], "led_lime", 20, glow=1); m.bolts(0, 54.2, 0, 17.4, 16, "y", 1.1)
        m.lathe([(4.6, 59.4), (4.6, 62.6), (3.2, 64)], ["ribs", "amber"], 12, (None, "fan")); m.radial(3, lambda i: (m.cyl(0, 58.6, 11.4, 2.2, 3.4, "steel", n=8), m.cyl(0, 60.4, 11.4, 2.8, 1.2, "iron", n=8, cap="flange")), .3)
        m.hose([(0, 61, -11), (6, 63, -18), (16, 55, -19), (19, 30, -13), (20, 10, -12)], 1.8, "hose_y", 1.2); m.hose([(-10, 60, 4), (-19, 58, 6), (-21, 40, 6), (-20.6, 12, 5)], 1.6, "rubber", 1.2)
    # trémie de chargement et façade
    for q in (-1, 1): m.cyl(q * 23, 8, Z, 3, 1.8, "iron", "x", 12, cap="port")
    m.cbox((-12, 4.6, 1), (12, 17, 6.4), "char_p", 1.2, 1); plate(m, 0, 7.8, 6.6, "n_bio", 21); m.box((-10.4, 11, 6.4), (-.6, 16.2, 6.5), "dark", faces=("south",), front={"south": "s_bio"}, glow=True); m.box((1.2, 11.4, 6.4), (10.4, 15.8, 6.5), "dark", faces=("south",), front={"south": "keys2"})
    return m

# ================================================================ 13. compacteur (3 × 3 × 2)
@reg
def waste_compactor():
    m = Model("waste_compactor")
    m.cbox((-24, 0, -23.6), (24, 3, 7.6), "dark", 2); m.box((-22, .8, 7.6), (22, 2.2, 7.75), "hazard", faces=("south",))
    for q in (-1, 1):
        for z in (-20, 1.4): m.cbox((q * 20 - 3.4, 3, z - 2.4), (q * 20 + 3.4, 35.4, z + 3.2), "amber", 1.2); m.box((q * 20 - 2, 12, z + 3.4), (q * 20 + 2, 30, z + 3.55), "ribs_d", faces=("south",)); m.cbox((q * 20 - 4.2, 3, z - 3.2), (q * 20 + 4.2, 6, z + 4.4), "iron", 1, .8)
    m.box((-18, 3, -22), (18, 6, 2), "steel_p"); m.box((-18, 6, -22), (18, 34, -20), "steel_p")
    for q in (-1, 1): m.box((q * 18 - 1, 6, -20), (q * 18 + 1, 34, 0), "steel_p")
    # balle de déchets en cours de presse
    rr = random.Random(4)
    for i in range(46): x, y, z = rr.uniform(-13, 13), rr.uniform(6.5, 12.5), rr.uniform(-15, 0); w = rr.uniform(2.4, 5.6); m.cbox((x - w / 2, y - w * .3, z - w / 2), (x + w / 2, y + w * .32, z + w / 2), rr.choice(("olive", "sand", "steel", "green", "copper", "bone", "char", "blue")), .4)
    # plateau et deux vérins
    with m.group("ram", (0, 20, 0), "y", 0, bob=2.6):
        m.cbox((-16.6, 18, -19), (16.6, 22.4, 1.6), "char_p", 1, 1); m.box((-16.4, 18.6, 1.6), (16.4, 20.8, 1.75), "hazard", faces=("south",)); m.radial(1, lambda i: [m.box((x - 1.6, 16.6, -17), (x + 1.6, 18, 0), "steel") for x in (-12, -4, 4, 12)])
        for x in (-8.6, 8.6): m.cyl(x, 32, -8, 2.2, 20, "white", n=12); m.cyl(x, 23.4, -8, 3.8, 2.4, "iron", n=12)
    m.cbox((-23.4, 35, -22.6), (23.4, 42, 4.6), "char_p", 1.6, 1.2)
    for x in (-8.6, 8.6): m.cyl(x, 42, -8, 5, 9, "amber", n=14); m.cyl(x, 47, -8, 3.6, 1.6, "steel", n=14, cap="flange"); m.cyl(x, 38, -8, 5.6, 2, "iron", n=14); m.hose([(x, 46, -4), (x * 1.3, 47, 0), (x * 1.9, 44, -1), (x * 2.2, 40, -4)], 1, "rubber")
    plate(m, -5, 38.4, 4.8, "n_waste", 30, lamp=True); m.box((12.4, 36, 4.6), (21.6, 41.4, 4.7), "dark", faces=("south",), front={"south": "s_waste"}, glow=True)
    for q in (-1, 1): m.cyl(q * 21, 43.6, 1.6, 1.5, 2.6, "led_amber", n=8, glow=1); m.cyl(q * 21, 42.2, 1.6, 2, .8, "dark", n=8)
    # vitre blindée et pupitre
    m.box((-16.4, 7, 2.6), (16.4, 34, 2.8), "glass", faces=("south", "north"), alpha=.16); [m.cbox((x - .8, 6, 2), (x + .8, 35, 3.6), "steel", .3) for x in (-16.6, 16.6)]; m.cbox((-17, 5.4, 2), (17, 7, 4), "steel", .3)
    m.cbox((-9, 3, 3.6), (9, 9.6, 7.2), "char", 1, 1); m.box((-7.6, 4.4, 7.2), (.6, 8.4, 7.3), "dark", faces=("south",), front={"south": "keys"}); m.cyl(4.6, 6.4, 7.2, 1.9, .9, "red", "z", 10); m.cyl(4.6, 6.4, 6.9, 2.6, .5, "amber", "z", 10); m.face(((-6, 24, -19.9), (6, 24, -19.9), (6, 28, -19.9), (-6, 28, -19.9)), "t_danger", stretch=True)
    return m

# ================================================================ drone et balise de détresse (petits maillages, même moteur)
label("n_sos", "SOS", "red", "#ffffff", 14); label("n_dr", "M-04", "char", "#ffc45c", 13)
@reg
def drone():
    """Quadrirotor de livraison : coque blanche en marches, bras de cuivre, nacelle caméra, pince à colis. Face vers +z."""
    m = Model("drone"); B = m.box
    B((-3.8, 4.4, -6.6), (3.8, 8, 6), "white_p"); B((-3, 8, -5), (3, 9.6, 4), "white"); B((-2.2, 9.6, -3.6), (2.2, 10.4, 2), "char"); B((-4.2, 5.4, -5.6), (4.2, 6.6, 5), "char"); [B((min(q * 4.2, q * 4.35), 5.7, -4.6), (max(q * 4.2, q * 4.35), 6.3, 3.6), "led_cyan", glow=True) for q in (-1, 1)]
    B((-3, 3.4, -5), (3, 4.4, 4.4), "iron"); B((-3.4, 8.6, -3), (3.4, 9.2, 2.4), "orange"); B((-2.6, 5, -8), (2.6, 7.6, -6.6), "ribs_d"); [B((q * 2.3 - .7, 5.8, -8.2), (q * 2.3 + .7, 6.6, -8), "led_red", glow=True) for q in (-1, 1)]
    with m.at(0, 7, 6.02): m.face(((-2, -1, 0), (2, -1, 0), (2, .6, 0), (-2, .6, 0)), "n_dr", stretch=True)
    # nacelle
    B((-1, 3.4, 5.4), (1, 5, 7.4), "iron"); B((-2, 1.8, 6.2), (2, 4.8, 9), "char"); B((-1.3, 2.4, 9), (1.3, 4.4, 9.7), "steel"); B((-.8, 2.8, 9.7), (.8, 4, 9.9), "led_cyan", glow=True); [B((min(q * 2, q * 2.6), 2.2, 6.8), (max(q * 2, q * 2.6), 4.4, 8.4), "orange") for q in (-1, 1)]
    [B((q * 2.9 - .8, 6.7, 6), (q * 2.9 + .8, 7.6, 6.4), "led_white", glow=True) for q in (-1, 1)]
    # bras, moteurs, rotors
    for i, (q, w) in enumerate(((-1, -1), (-1, 1), (1, -1), (1, 1))):
        x, z = q * 9.6, w * 8.4; s0 = (q * 3.4, 6.2, w * 3.6); m.sweep([s0, (q * 6.6, 6.8, w * 6), (x, 7, z)], .8, "copper", 4); m.cyl(x, 7, z, 1.7, 3.4, "char", n=8); m.cyl(x, 8.9, z, 1.2, .6, "steel", n=8); B((x - .6, 4.8, z - .6), (x + .6, 5.3, z + .6), "led_green" if w > 0 else "led_red", glow=True)
        m.torus(x, 8.4, z, 4.7, .42, "iron", n=8); [m.sweep([(x + math.cos(t) * 1.2, 8.2, z + math.sin(t) * 1.2), (x + math.cos(t) * 4.6, 8.3, z + math.sin(t) * 4.6)], .3, "iron", 4) for t in (math.pi / 4, 3 * math.pi / 4, 5 * math.pi / 4, 7 * math.pi / 4)]
        with m.group(f"r{i}", (x, 9.4, z), "y", 1 if i in (0, 3) else -1): [m.c(x + d * 2.2, 9.4 + d * .05, z + d * .2, 3.8, .3, 1.1, "white" if d > 0 else "orange") for d in (-1, 1)]; m.c(x, 9.4, z, 1.1, .8, 1.1, "amber")
    # patins et pince
    for q in (-1, 1): [m.sweep([(q * 2.8, 4, z), (q * 4.4, .9, z)], .45, "steel", 4) for z in (-3.6, 3)]; B((q * 4.4 - .5, .2, -5.6), (q * 4.4 + .5, 1.1, 5), "rubber"); B((q * 1.9 - .4, 1.6, -1.4), (q * 1.9 + .4, 3.6, 1.4), "amber")
    B((-.35, 10.4, -3), (.35, 12.8, -2.4), "char"); B((-.5, 12.8, -3.2), (.5, 13.5, -2.2), "led_red", glow=True); m.cyl(1.2, 10.9, .4, .9, .9, "white", n=8); return m
@reg
def distress_beacon():
    """Balise de détresse : trépied, fût orange, parabole et feu tournant."""
    m = Model("distress_beacon"); B = m.box; m.radial(3, lambda i: (m.sweep([(0, 5, 1.2), (0, .8, 3.9)], .6, "steel", 4), B((-1, 0, 3), (1, .8, 4.8), "rubber")), .5)
    m.cyl(0, 3.4, 0, 2, 3, "char", n=8); B((-3.2, 4.8, -3.2), (3.2, 6, 3.2), "iron"); B((-2.9, 6, -2.9), (2.9, 15.4, 2.9), "orange"); [B((x - .6, 5.8, z - .6), (x + .6, 15.6, z + .6), "char") for x in (-2.8, 2.8) for z in (-2.8, 2.8)]; B((-3.3, 15.4, -3.3), (3.3, 16.8, 3.3), "white")
    for ry in (0, 180):
        with m.at(ry=ry): B((-2.2, 10, 2.9), (2.2, 13.6, 3.3), "dark"); m.face(((-1.8, 10.4, 3.34), (1.8, 10.4, 3.34), (1.8, 13.2, 3.34), (-1.8, 13.2, 3.34)), "n_sos", 1, stretch=True); B((-2, 7, 2.9), (2, 8.6, 3.1), "hazard")
    for ry in (90, -90):
        with m.at(ry=ry): B((-1.8, 7.4, 2.9), (1.8, 13.4, 3.1), "ribs_d")
    B((-1, 16.8, -1), (1, 25, 1), "steel"); B((-1.5, 19, -1.5), (1.5, 20.2, 1.5), "amber"); B((-1.7, 24.6, -1.7), (1.7, 25.8, 1.7), "char")
    with m.group("feu", (0, 28, 0), "y", 2): B((-1.3, 25.8, -1.3), (1.3, 29.6, 1.3), "led_red", glow=True); B((1.3, 26.4, -.9), (1.7, 29, .9), "white")
    [B((x - .25, 25.8, z - .25), (x + .25, 29.8, z + .25), "iron") for x in (-1.9, 1.9) for z in (-1.9, 1.9)]; B((-2.2, 29.6, -2.2), (2.2, 30.6, 2.2), "char"); B((-.5, 30.6, -.5), (.5, 31.2, .5), "steel")
    with m.at(0, 21.6, 1.6, rx=62): m.lathe([(.6, 0), (2.4, 1), (3.6, 2.6)], "white", 8); m.lathe([(3.5, 2.6), (2.3, 1.2), (.5, .3)], "pearl", 8); m.cyl(0, 1.8, 0, .3, 3, "steel", n=4); B((-.5, 3, -.5), (.5, 3.8, .5), "led_amber", glow=True)
    return m


# ================================================================ noyau A.T.L.A.S. (3 × 3 × 2) : armoire, module mémoire, œil, pale d'iris
label("n_atlas", "A . T . L . A . S", "char", "#bff4ff", 22); label("t_mem", "MÉMOIRE", "char", "#dfe9ee", 12); label("t_noyau", "NOYAU CENTRAL", "char", "#ffc65a", 12)
screen("s_atl1", "INTÉGRITÉ", "cyan", 84, 44, "graph", "99.9 %"); screen("s_atl2", "MODULES", "amber", 84, 44, "bars")
ATL = [(-17, 36), (17, 36), (-17, 25), (17, 25), (-17, 14), (17, 14)]
def iris_img(n=96):
    """Œil de l'ordinateur, en gris clair : anneaux, crans et fibres peints au pixel ; la couleur vient du jeu."""
    a = np.zeros((n, n, 4), np.uint8); rr = random.Random(7); fib = [rr.random() for _ in range(48)]
    for y in range(n):
        for x in range(n):
            dx, dy = (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1; r = math.hypot(dx, dy); t = (math.atan2(dy, dx) / math.pi + 1) / 2
            if r > .985: continue
            if r > .9: v = 235 if int(t * 48) % 2 else 120
            elif r > .84: v = 40
            elif r > .5: q = fib[int(t * 48) % 48]; v = 70 + 120 * q * (1 - abs(r - .67) / .2) + (60 if abs(r - .52) < .025 else 0)
            elif r > .44: v = 250
            elif r > .3: v = 95 + 60 * (.44 - r) / .14
            else: v = 255
            if .5 < r < .84 and int(t * 12 + .5) % 3 == 0 and abs((t * 12 + .5) % 1 - .5) < .06: v = 245
            v = max(0, min(255, int(v))); a[y, x] = (v, v, v, 255)
    return Image.fromarray(a)
AT.put("iris", iris_img())
@reg
def atlas_core():
    m = Model("atlas_core"); B, C = m.box, m.cbox
    # socle à gradins, corps, montants et corniche
    C((-24, 0, -24), (24, 2.4, 8), "dark", 1.4, .6); C((-23.2, 2.4, -23.2), (23.2, 5.6, 7.2), "char_p", 1, 1); B((-20, 3.4, 7.2), (20, 4.4, 7.45), "hazard", faces=("south",))
    C((-21.4, 5.6, -21.6), (21.4, 44, 2.6), "iron", 1); B((-20.6, 6.4, 2.6), (20.6, 43.4, 2.7), "dark", faces=("south",))
    for q in (-1, 1):
        for z0, z1 in ((-23.4, -17.4), (-1.6, 6.6)): C((min(q * 20.6, q * 23.8), 5.6, z0), (max(q * 20.6, q * 23.8), 44.6, z1), "char_p", .8); C((min(q * 20.4, q * 24), 9, z0 - .2), (max(q * 20.4, q * 24), 11, z1 + .2), "steel", .5); C((min(q * 20.4, q * 24), 40, z0 - .2), (max(q * 20.4, q * 24), 42, z1 + .2), "steel", .5)
        # flancs : ailettes, grille, gaine tressée, coffret
        for i in range(7): B((min(q * 21.4, q * 23), 13 + i * 3.6, -16.6), (max(q * 21.4, q * 23), 14.6 + i * 3.6, -3), "steel")
        B((min(q * 21.4, q * 22), 12, -16.8), (max(q * 21.4, q * 22), 39, -2.4), "ribs_d")
    C((-24, 43.8, -23.8), (24, 46.4, 7), "char_p", 1, 1.2); C((-21.6, 46.4, -21), (21.6, 48, 4), "dark", 1, .6)
    for i in range(6): B((-17.6 + i * 6.6, 46.4, -18), (-14.4 + i * 6.6, 48.6, -4), "ribs")
    B((-19, 45.2, 7), (19, 45.8, 7.25), "led_cyan", glow=True, faces=("south",))
    # enseigne, façade centrale
    plate(m, 0, 41.2, 4.4, "n_atlas", 17, 3.6, lamp=False)
    C((-9.6, 6.4, 2.4), (9.6, 13.4, 5), "char_p", .8); B((-8.6, 8, 5), (-.4, 12.6, 5.1), "dark", faces=("south",), front={"south": "s_atl1"}); B((.4, 8, 5), (8.6, 12.6, 5.1), "dark", faces=("south",), front={"south": "s_atl2"})
    # logement de l'œil : trois bagues, colliers, boulons
    m.tube(0, 26, 2.6, 13.2, 9, 3.4, "char", "z", 16); m.tube(0, 26, 6, 12, 8.9, 1.6, "steel", "z", 16); m.tube(0, 26, 7.4, 10.8, 8.7, .8, "amber", "z", 16); m.cyl(0, 26, 2.9, 9.2, .5, "dark", "z", 16)
    m.bolts(0, 26, 6.9, 11.4, 8, "z", .7, "iron")
    for a_ in range(0, 360, 90):
        with m.at(0, 26, 0, rz=a_ + 45): C((-2.2, 11, 2.6), (2.2, 15.4, 6.8), "iron", .7, axis="z"); B((-1.2, 12.4, 6.8), (1.2, 14.2, 7), "led_amber", glow=True, faces=("south",))
    # six logements de module : cadre, glissières, connecteurs au fond
    for x, y in ATL:
        q = 1 if x > 0 else -1
        for s_ in (-1, 1): B((x - 7, y + s_ * 5.1 - .5, 2.6), (x + 7, y + s_ * 5.1 + .5, 7), "steel"); B((x - 6.4, y + s_ * 4.4 - .25, 2.8), (x + 6.4, y + s_ * 4.4 + .25, 7.2), "copper")
        B((x + q * 7 - .5, y - 5.4, 2.6), (x + q * 7 + .5, y + 5.4, 7), "char"); B((x - 5.6, y - 3.4, 2.7), (x + 5.6, y + 3.4, 2.85), "port", faces=("south",))
        B((x + q * 7.05, y - 1.4, 7), (x + q * 6.2, y + 1.4, 7.3), "amber")
    # dessus : bouquet de câbles vers le plafond et le dos
    for i, c_ in enumerate(("cyan", "red", "amber", "steel")): m.cable([(-6 + i * 4, 47.4, -14), (-7 + i * 4.4, 50, -18), (-8 + i * 5, 49, -23), (-8 + i * 5, 40, -24.4), (-7 + i * 4.4, 28, -24.4), (-6 + i * 4, 18.6, -23.4)], .7, c_)
    # dos : deux ventilateurs, coffret haute tension
    with m.at(0, 0, -21.8, ry=180):
        for x in (-10.5, 10.5): m.tube(x, 33, 0, 8.4, 7.2, 1.6, "steel", "z", 14); m.cyl(x, 33, .1, 7.2, .6, "dark", "z", 14, cap="fan_c")
        C((-16, 8, 0), (16, 20, 1.8), "char_p", .8); B((-14, 10, 1.8), (-2, 18, 1.9), "ribs_d", faces=("south",)); m.face(((1, 11.4, 1.86), (14, 11.4, 1.86), (14, 16.4, 1.86), (1, 16.4, 1.86)), "t_noyau", stretch=True)
    return m
@reg
def atlas_module():
    """Module mémoire : tiroir à glissières, poignée, voyant teinté par le jeu ; la carte se voit quand il sort."""
    m = Model("atlas_module"); B, C = m.box, m.cbox
    B((-5.6, -3, -7), (5.6, -2.2, 5.6), "steel"); B((-5.2, -2.2, -6.6), (5.2, -1.6, 5.4), "green", front={"up": "keys2"}); [B((-4.4 + i * 3, -1.6, -5), (-2.2 + i * 3, .8, -.4), "dark") for i in range(3)]; [B((-4.2 + i * 3, .8, -4.6), (-2.4 + i * 3, 1.1, -.8), "gold") for i in range(3)]
    [B((q * 5.6 - .4, -3, -7), (q * 5.6 + .4, 2.6, 5.6), "copper") for q in (-1, 1)]; [B((-4.6 + i * 1.6, -2.4, -7.6), (-3.8 + i * 1.6, -1.2, -6.8), "gold") for i in range(6)]
    B((-3.6, -1.6, 1), (3.6, 2.2, 4.6), "iron"); B((-3.2, 2.2, 1.4), (3.2, 2.6, 4.2), "ribs")
    C((-6.1, -3.9, 5.4), (6.1, 3.9, 7.6), "white_p", .7, axis="z"); B((-5, .9, 7.6), (1.4, 3.1, 7.75), "dark", faces=("south",)); m.face(((-4.8, 1, 7.8), (1.2, 1, 7.8), (1.2, 3, 7.8), (-4.8, 3, 7.8)), "t_mem", stretch=True)
    B((2.2, .8, 7.6), (5.2, 3.2, 7.9), "dark"); B((2.6, 1.2, 7.9), (4.8, 2.8, 8.15), "tint", glow=True)
    # poignée
    for q in (-1, 1): B((q * 4 - .6, -2.9, 7.6), (q * 4 + .6, -1.3, 9.6), "iron")
    C((-4.8, -2.9, 9.2), (4.8, -1.3, 10.4), "amber", .4, axis="x"); B((-3, -.6, 7.6), (3, -.1, 7.8), "ribs_d")
    return m
@reg
def atlas_eye():
    m = Model("atlas_eye")
    for r, z in ((8.6, 3.4),): m.face(((-r, -r, z), (r, -r, z), (r, r, z), (-r, r, z)), "iris", 1, stretch=True)
    m.cyl(0, 0, 4, 2.7, 1.4, "led_white", "z", 10, glow=1); m.torus(0, 0, 4.2, 4.3, .38, "led_white", "z", n=16, m=4, glow=1)
    with m.group("conduits", (0, 0, 0), "y", 0):
        for x, y in ATL:
            q = 1 if x > 0 else -1; dy = y - 26; m.box((min(q * 9.4, q * 10.6), dy - .5, 2.75), (max(q * 9.4, q * 10.6), dy + .5, 3.4), "led_white", glow=True)
        for q in (-1, 1): m.box((q * 10.1 - .35, -16.6, 2.75), (q * 10.1 + .35, 14.6, 3.1), "led_white", glow=True)
    return m
@reg
def atlas_blade():
    """Une des huit pales de l'iris : pointe au centre, talon au bord (l'échelle verticale la fait avancer)."""
    m = Model("atlas_blade"); P = [(-.35, -9.3), (.9, -9.3), (4.3, -.2), (-3.4, .1)]
    for z, mt in ((6.2, "iron"),): m.poly([(x, y, z - .5) for x, y in P], [(x, y, z) for x, y in P], "steel", caps=(None, mt))
    return m

# ================================================================ vanne de purge du réacteur : borne, échappement ; volant à part
label("t_purge", "PURGE", "red", "#ffffff", 13); dial("dial_t", "red")
@reg
def reactor_valve():
    m = Model("reactor_valve"); B, C = m.box, m.cbox
    C((-5, 0, -4.4), (5, 1.4, 4.4), "iron", 1.2, .5); m.bolts(0, 1.5, 0, 4, 4, "y", .7, "steel", .5); m.pipe([(0, 1, 0), (0, 21, 0)], 2.5, "steel_p", 2, 8); m.cyl(0, 6, 0, 3.2, 1.6, "hazard", n=8)
    C((-3.8, 11, -3.4), (3.8, 18.4, 3.2), "red", 1, 1); m.cyl(0, 14.6, 3.6, 2.6, 1, "steel", "z", 10); m.cyl(0, 14.6, 5, 1, 3, "steel", "z", 8)
    m.pipe([(0, 21, 0), (0, 25.4, 0), (0, 28, 3.6)], 2.2, "steel_p", 2, 8); m.lathe([(2.6, 24), (2.6, 25.2)], "amber", 8)
    with m.at(0, 28.2, 4, rx=54): m.lathe([(2.3, -1), (3.3, 2.2)], "iron", 8, (None, "port"))
    # manomètre et plaque
    m.sweep([(3.6, 16, 0), (6.2, 16.6, .6), (6.4, 19, 1)], .5, "copper", 4); m.cyl(6.4, 20.6, 1.4, 2.4, 1.4, "white", "z", 12, cap="dial_t")
    with m.at(0, 8.6, 2.7): B((-3.6, -1.5, 0), (3.6, 1.5, .5), "dark"); m.face(((-3.3, -1.2, .55), (3.3, -1.2, .55), (3.3, 1.2, .55), (-3.3, 1.2, .55)), "t_purge", stretch=True)
    return m
@reg
def reactor_wheel():
    m = Model("reactor_wheel"); m.torus(0, 0, 6.4, 4.4, .62, "amber", "z", n=12, m=4); m.cyl(0, 0, 6.2, 1.3, 1.4, "iron", "z", 8); m.cyl(0, 0, 7, .7, .4, "steel", "z", 6)
    for a_ in range(0, 360, 60):
        with m.at(rz=a_): m.box((-.42, 1, 5.9), (.42, 4.2, 6.7), "amber")
    return m

# ================================================================ cabine d'ascenseur (3 × 3 × 3) : plancher de caillebotis, quatre montants, deux côtés ouverts
@reg
def cabine_ascenseur():
    m = Model("cabine_ascenseur")
    m.cbox((-23, 0, -23), (23, 3, 23), "char_p", 1.6, .8); m.box((-22.4, 3, -22.4), (22.4, 4, 22.4), "iron"); m.box((-20, 4, -20), (20, 4.15, 20), "tread", faces=("up",)); [m.box((-22.4, 4, q * 21.6 - .8), (22.4, 4.2, q * 21.6 + .8), "hazard", faces=("up",)) for q in (-1, 1)]
    [m.box((q * 23 - (.2 if q < 0 else 0), 1, -18), (q * 23 + (.2 if q > 0 else 0), 1.8, 18), "led_cyan", glow=True) for q in (-1, 1)]
    for x in (-1, 1):
        for z in (-1, 1): m.cbox((x * 21 - 1.8, 4, z * 21 - 1.8), (x * 21 + 1.8, 44, z * 21 + 1.8), "white_p", .6); m.cbox((x * 21 - 2.2, 4, z * 21 - 2.2), (x * 21 + 2.2, 8, z * 21 + 2.2), "amber", .5); m.box((x * 19 - .12, 10, z * 21 - .5), (x * 19 + .12, 40, z * 21 + .5), "led_white", glow=True)
        # parois latérales : soubassement plein, vitre, main courante
        m.box((x * 21.6 - .7, 4, -19), (x * 21.6 + .7, 15, 19), "pearl_p"); m.box((x * 21.6 - 1, 15, -19), (x * 21.6 + 1, 16.4, 19), "steel_p"); m.box((x * 21.6 - .3, 16.4, -19), (x * 21.6 + .3, 42, 19), "glass_c", alpha=.28); m.cyl(x * 19, 18, 0, .7, 34, "steel", "z", 8); [m.box((min(x * 19, x * 21.6), 17.6, z - .5), (max(x * 19, x * 21.6), 18.4, z + .5), "iron") for z in (-14, 0, 14)]
    # toit : cadre, caisson lumineux, treuil et galets
    m.cbox((-23, 44, -23), (23, 47, 23), "char_p", 1.6, .8); m.box((-13, 43.8, -13), (13, 44, 13), "led_white", glow=True, faces=("down",)); m.cbox((-8, 47, -5), (8, 50, 5), "iron", .8); m.cyl(0, 50, 0, 2.6, 12, "steel", "x", 10); [m.cyl(x * 24, y, 0, 1.6, 1.6, "rubber", "x", 8) for x in (-1, 1) for y in (6, 40)]
    # pupitre, dans l'angle du fond à droite
    m.cbox((15, 4, -18.4), (19, 20, -14.4), "char", .6); m.cbox((13.6, 20, -19.4), (19.6, 27, -14.6), "white_p", .7); scr_ = ((14.2, 21, -14.5), (19, 21, -14.5), (19, 26.4, -14.5), (14.2, 26.4, -14.5)); m.face(scr_, "s_asc", 1, stretch=True)
    return m

PIECES = ("atlas_module", "atlas_eye", "atlas_blade", "reactor_valve", "reactor_wheel")
def atlas_full(col=(.35, .9, 1)):
    """Noyau garni de ses modules et de son œil, pour l'icône."""
    m = atlas_core()
    def add(src, dx, dy):
        for q in src.q:
            q = list(q); q[0] = [p + np.array((dx, dy, 0.)) for p in q[0]]; q[5] = 0
            if q[1] in ("tint", "iris") or q[1] == "led_white": q[7] = col
            m.q.append(q)
    for x, y in ATL: add(atlas_module(), x, y)
    add(atlas_eye(), 0, 26); return m
ICONE = {"atlas_core": atlas_full}
