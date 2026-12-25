# ================================================================ les nuits d'Alpha : cinq bêtes qui portent leur propre lumière
def points_de_nuit(m, pts, c="led_cyan", e=.7):
    """Petites lampes posées à fleur de peau : (x, y, z, côté). Elles dessinent la bête quand le jour est tombé."""
    for i, (x, y, z, q) in enumerate(pts): s_ = e * (1 + .35 * (i % 3 == 0)); m.b((min(x, x + q * .28), y - s_ / 2, z - s_ / 2), (max(x, x + q * .28), y + s_ / 2, z + s_ / 2), c, glow=True)

@espece
def porte_jardin(m):
    """Géant paisible : un dos en terrasses où pousse une forêt miniature, une tête en pelle sous un grand éventail de peau, des lianes de lampes aux flancs."""
    y = 19; pe_ = robe("#b8e8d8", "#6cb8b4", "#3f8794", "#2c5f7c", "#213f62", "#182846"); P = peau("ecaille", pe_, taille=(3, 2), eclat="#7ff0e0", part=.03); Pv = peau("strie", robe("#d8f2e0", "#a0d4c8", "#6aa4a8"), axe=2, bande=(3, 5), trait=(7., 1.6)); C = peau("ecaille", robe("#3f8794", "#2c5f7c", "#1c3654", "#121f38"), taille=(2, 2)); O = peau("os", robe("#6a5a78", "#b8a4c0", "#f0e4f0")); K_ = peau("chitine", robe("#2a2440", "#4a3f66", "#7a6a98"))
    mo = robe("#c8f07a", "#6ac864", "#2f8a5e", "#1f5a50"); J = peau("poil", mo, meche=(1.5, 2.6), points=(("#d8ff9a", .04), ("#7af0ff", .02))); vi = robe("#e8b0ff", "#a868f0", "#5a3ab8", "#2c2470"); bl = robe("#c8ffff", "#50e0f0", "#2a88d8", "#24489a")
    # pattes : quatre colonnes à genoux, un anneau de lumière à la cheville
    for z, ph in ((10, 0), (-11, .5)):
        for q in (1, -1):
            def pied(q=q, z=z):
                m.b((q * 7 - 3.1, 0, z - 3), (q * 7 + 3.1, 2.6, z + 3.2), C); [m.b((q * 7 + k_ * 2 - .85, 0, z + 2.9), (q * 7 + k_ * 2 + .85, 1.8, z + 4.1), K_) for k_ in (-1, 0, 1)]; m.b((q * 7 - 2.9, 3.4, z - 2.6), (q * 7 + 2.9, 4, z + 2.6), "led_cyan", glow=True)
            m.patte(((q * 6.6, y + 2, z), (q * 7.4, y - 6.4, z + (1.4 if z > 0 else -1)), (q * 7, 2, z)), ((6.4, 6.8), (5.6, 6), (4.8, 5)), lambda i: P if i == 0 else C, 20, (ph + (0 if q > 0 else .5)) % 1, 14, pied)
    for z in (10, -11):                                                       # épaules et hanches, en gradins
        for q in (1, -1): m.b((q * 4, y - 1.6, z - 4.6), (q * 10.5, y + 6.4, z + 4.6), P); m.b((q * 4, y + 6, z - 3.6), (q * 9.9, y + 10, z + 3.6), P); m.b((q * 4, y - 3.4, z - 3.9), (q * 10, y - 1.2, z + 3.9), P)
    # corps en trois voûtes, ventre clair et plissé
    m.chaine([(0, y + 5.4, 15), (0, y + 7.6, 8), (0, y + 9, -1), (0, y + 6.6, -10), (0, y + 3, -16.6)], [(13, 13), (17, 17), (18, 18.6), (14.6, 15), (9, 9.6)], P, .7, lambda i, L, w, h_: (m.b((-w * .4, -h_ / 2 - .7, .2), (w * .4, -h_ / 2 + .8, L - .2), Pv), m.b((-w * .36, h_ / 2 - .4, .2), (w * .36, h_ / 2 + 1, L - .2), P)))
    # terrasses : mousse, bord de lianes, fougères, champignons de lumière, un arbuste
    for (x0, y0, z0), (x1, y1, z1) in (((-7.4, y + 15.4, 2), (7, y + 17.4, 12)), ((-8.2, y + 17.6, -7), (7.8, y + 19.8, 4)), ((-6, y + 13.4, -14.6), (6.4, y + 15.4, -5)), ((-4.6, y + 19.4, -4.6), (4.2, y + 21.4, 1.8))): m.b((x0, y0, z0), (x1, y1, z1), J)
    for q in (1, -1):
        for x, yy, z0, z1, L in ((8.3, y + 18.4, -6.6, 3.6, 7.4), (7.4, y + 16.2, 2.6, 11.6, 6.4), (6.6, y + 14.2, -14, -5.6, 6)):
            m.frange((q * x, yy, z0 if q > 0 else z1), (q * x, yy, z1 if q > 0 else z0), L, mo[::-1][1:], -.4, lt=2)
            for k_ in range(4): z = z0 + (k_ + .5) * (z1 - z0) / 4; L2 = L * (.7 + .4 * ((k_ * 7 + int(x)) % 3) / 2); m.b((q * (x + .35) - .14, yy - L2, z - .14), (q * (x + .35) + .14, yy, z + .14), "n"); m.b((q * (x + .35) - .45, yy - L2 - .9, z - .45), (q * (x + .35) + .45, yy - L2, z + .45), ("led_cyan", "led_violet", "led_green")[(k_ + int(x)) % 3], glow=True)
    fou = lambda i: im_corail(m.px(4.4), m.px(5), mo[::-1], 30 + i, 4, 1.1); her = lambda i: im_frange(m.px(3), m.px(4), bl[::-1], 60 + i, .3, 1).transpose(Image.FLIP_TOP_BOTTOM)
    for i, (x, yy, z) in enumerate(((-5, 17.2, 9), (4.6, 17.2, 5), (-6, 19.6, -5), (5.6, 19.6, 1), (-3.6, 15.2, -12), (3.8, 15.2, -9), (0, 17.2, 10.6), (5, 19.6, -5.4))): m.croix(x, y + yy, z, 4.6, 5.2, fou) if i % 2 == 0 else m.croix(x, y + yy, z, 3, 4, her, True)
    for x, yy, z, h_, r, c, rz in ((-4.4, 19.6, 2, 4.4, 2.1, "#5ae0f0", 8), (-6.2, 19.6, 0, 2.8, 1.4, "#8af0ff", 16), (3, 17.2, 9, 3.4, 1.7, "#c088ff", -10), (4.4, 15.2, -12, 3, 1.5, "#5ae0f0", -14), (-1.6, 15.2, -7, 2.2, 1.2, "#c088ff", 6)): m.champignon(x, y + yy, z, h_, r, c, rz=rz, glow="cyan" if c != "#c088ff" else "violet")
    tr = [(0, y + 21, -2), (.8, y + 24.6, -2.6), (-.6, y + 28, -1.4), (.6, y + 31, -2.4)]; m.chaine(tr, [(1.7, 1.7), (1.3, 1.3), (1, 1), (.7, .7)], K_, .3)
    for i, (x, yy, z, w) in enumerate(((0, 32, -2.4, 7), (3.4, 29, -4, 5), (-3.6, 27.6, 0, 5.4))): m.croix(x, y + yy - w * .45, z, w, w * .9, lambda k_, w=w, i=i: im_corail(m.px(w), m.px(w * .9), vi[::-1], 11 * i + k_, 5, 1.2, .8), True, 3)
    # flancs piqués de lampes, en lignes qui suivent les voûtes
    for q in (1, -1): points_de_nuit(m, [(q * (8.6 - .02 * abs(z) ** 1.7 / 2), y + 5 + 3 * math.sin((z + 14) * .22), z, q) for z in range(-12, 13, 3)], "led_cyan"); points_de_nuit(m, [(q * (8.4 - .02 * abs(z) ** 1.7 / 2), y + 9.6 + 2.2 * math.sin((z + 11) * .24), z, q) for z in range(-9, 11, 4)], "led_violet", .6)
    # cou bas, tête en pelle, éventail
    m.chaine([(0, y + 5, 13.6), (0, y + 3, 19), (0, y + .6, 23.6)], [(11, 12), (9.4, 10.4), (8.4, 9)], P, .6, lambda i, L, w, h_: m.b((-w * .38, -h_ / 2 - .5, 0), (w * .38, -h_ / 2 + .7, L), Pv))
    with m.g(TETE, (0, y + 1.4, 22), .7):
        H = (y - 7, y + 7); m.b((-4.6, y - 3.6, 21.6), (4.6, y + 5, 28.4), P, gy=H); m.b((-3.8, y - 4, 28), (3.8, y + 2.6, 33), P, gy=H); m.b((-5.2, y - 4.8, 32.4), (5.2, y - .4, 37.4), P, gy=H); m.b((-5.8, y - 5.4, 36), (5.8, y - 2, 39.4), O, axe=0); m.b((-3, y + 2.2, 28.2), (3, y + 3.6, 32.4), O, axe=2); m.b((-4.4, y - 1.2, 37.2), (4.4, y - .4, 38.6), K_)
        with m.g(GUEULE, (0, y - 3, 27), 5): m.b((-3.8, y - 6.4, 26.4), (3.8, y - 3.8, 33), Pv); m.b((-4.8, y - 7, 32.4), (4.8, y - 5, 38), Pv); [m.frange((q * 3.9, y - 5.8, 27 if q > 0 else 32), (q * 3.9, y - 5.8, 32 if q > 0 else 27), 4.6, bl[:4], .2) for q in (1, -1)]
        for q in (1, -1):
            m.yeux(4.6, y + 1.6, 26.4, 1.5, 1.3, q_=(q,)); m.b((q * 4.2, y + 2.6, 24.6), (q * 5.3, y + 3.6, 28.2), O, axe=2); m.b((q * 3.85, y - 1.2, 30), (q * 4.15, y - .4, 31), "n"); points_de_nuit(m, [(q * 4.6, y - .6 - .5 * k_, 23 + 1.7 * k_, q) for k_ in range(3)] + [(q * 5.2, y - 1.6, 33.4 + k_ * 1.4, q) for k_ in range(3)], "led_cyan", .6)
            # deux cornes en faux, ouvertes vers l'avant, à nœuds de lumière
            n = 9; pts = [(q * (4.4 + 9.6 * math.sin(i / n * 2.1)), y + 3 - 5.6 * math.sin(i / n * 3.0) + i * .55, 24 + 14.5 * (i / n) ** 1.3) for i in range(n + 1)]
            m.chaine(pts, [(2.9 * (1 - i / n * .8),) * 2 for i in range(n + 1)], O, .3, lambda i, L, w, h_: m.b((-w / 2 - .22, -h_ / 2 - .22, .2), (w / 2 + .22, h_ / 2 + .22, .75), "led_violet" if i % 4 == 1 else K_, **({"glow": True} if i % 4 == 1 else {})) if i in (1, 3, 5) else None)
        # éventail : sept rayons d'os, peau tendue, ocelles qui luisent
        with m.g(ONDE, (0, y + 4, 22), 3, 0, "x"):
            R = 17; an = [math.radians(-78 + 156 * i / 6) for i in range(7)]; B0 = (0, y + 3, 22.4); T_ = [(math.sin(a) * R * (1 + .06 * math.cos(3 * a)), y + 3 + math.cos(a) * R * .98, 19 - 2.6 * math.cos(a)) for a in an]
            for i in range(6): d = tuple(np.add(np.subtract(T_[i], B0), T_[i + 1])); m.plan((B0, T_[i], d, T_[i + 1]), im_losange(m.px(R), m.px(R), ("#1c3654", "#2c6c8c", "#3fa8b0", "#8af0e0", "#6a48c8"), 3 + i))
            for i, t_ in enumerate(T_): m.chaine([B0, tuple(np.multiply(np.add(B0, t_), .5)), t_], [(1.3, 1.3), (.9, .9), (.5, .5)], O, .1); m.cc(t_[0], t_[1], t_[2], 1.1, 1.1, 1.1, "led_cyan" if i % 2 else "led_violet", glow=True)
    # queue courte, massue de cristal vivant
    def massue():
        with m.at(0, y - 6.2, -26.6): m.cc(0, 0, 0, 4.4, 4, 4.6, P); [m.cristal(math.sin(a) * 1.4, 1 + math.cos(a) * 1.2, -1.6, 4.2, 1.2, peau("gelee", bl, alpha=.85, creux=.6, clair=.6), rx=-70 + 24 * math.cos(a), rz=-40 * math.sin(a)) for a in (0, 1.6, 3.2, 4.8)]; m.cc(0, .4, -1.4, 2.4, 2.4, 3, "led_cyan", glow=True)
    m.chaine([(0, y + 2.4, -16), (0, y - .4, -20), (0, y - 3.6, -23.4), (0, y - 6, -26)], [(6.4, 6.8), (4.6, 4.8), (3.2, 3.4), (2.6, 2.6)], P, .5, lambda i, L, w, h_: m.croix(0, h_ / 2 - .2, L * .5, 2.6, 3, lambda k_: im_corail(m.px(2.6), m.px(3), mo[::-1], 90 + i * 3 + k_, 3, 1)), QUEUE, 7, 0, .1, "y", dernier=massue)

@espece
def grand_voilier(m):
    """Planeur à quatre voiles : des toiles translucides nervurées de lumière, un corps d'anguille, deux traînes qui n'en finissent pas."""
    fo = robe("#f0d8ff", "#a884e0", "#5a50b8", "#2f3a88", "#1d2356", "#141838"); P = peau("ecaille", fo, taille=(3, 2), eclat="#8af8ff", part=.05); V_ = peau("strie", robe("#c8f4ff", "#8cc8e8", "#5a88c8"), axe=2, bande=(3, 4), trait=(7., 1.4)); O = peau("os", robe("#3a3470", "#7a70b8", "#d8d0f8")); me = robe("#7adcf0", "#3a90d0", "#2f4fa8", "#3a2a78"); T = peau("gelee", robe("#2a4aa0", "#3f8ad0", "#8ae8f8"), alpha=.86, creux=.5, clair=.4); y = 4
    m.chaine([(0, y, 13), (0, y + .8, 7), (0, y + .6, 0), (0, y + .2, -8), (0, y - .2, -15)], [(5.4, 4.6), (7.4, 6.2), (6.8, 5.8), (5, 4.4), (3, 2.8)], P, .6, lambda i, L, w, h_: (m.b((-w * .32, h_ / 2 - .4, .1), (w * .32, h_ / 2 + .8, L - .1), P), m.b((-w * .38, -h_ / 2 - .4, 0), (w * .38, -h_ / 2 + .5, L), V_), [m.b((-.3, h_ / 2 + .7, L * (.2 + .3 * k_)), (.3, h_ / 2 + 1.1, L * (.2 + .3 * k_) + .9), "led_cyan", glow=True) for k_ in range(3)]))
    def aile(q, z0, larg, corde, amp, ph, n0):
        xs = [3 + larg * (i / 9) ** .94 for i in range(10)]; av = lambda x: z0 + corde * .5 - .016 * (x - 3) ** 1.92; ar = lambda x: z0 - corde * .5 + corde * .30 * math.sin(math.pi * min(1, (x - 3) / larg)) - .30 * (x - 3)
        def nerf(i, x0, x1, za, zb, y0, e):
            m.b((min(q * x0, q * x1) - .1, y0 - e * .5, za - 1.1), (max(q * x0, q * x1) + .1, y0 + e * .7, za + .6), O)
            m.b((q * (x0 + x1) / 2 - .16, y0 + e * .42, zb + 1), (q * (x0 + x1) / 2 + .16, y0 + e * .5 + .14, za - 1), "led_cyan" if i % 2 else "led_violet", glow=True)
            if i % 2 == 0: m.cc(q * (x0 + x1) / 2, y0 + e / 2 + .14, (za + zb) / 2, .9, .3, .9, "led_white", glow=True)
        m.fermer(m.voilure(q, lames(xs, av, ar), y + 1, lambda t: 1.5 * (1 - t) + .4, T, (xs[3], xs[6]), amp, me[:6], lambda t: 3.2 + 2.6 * abs(math.sin(t * 7 + n0)), chute=lambda x: -.006 * (x - 3) ** 2, nerf=nerf, ph=ph))
    for q in (1, -1): aile(q, 6, 25, 11, 15, 0, 0); aile(q, -8.4, 16, 8, 18, .16, 2)
    with m.g(TETE, (0, y, 12.4), .6):
        m.b((-2.9, y - 1.6, 12), (2.9, y + 2.6, 17), P); m.b((-2.2, y - 1.2, 16.6), (2.2, y + 1.8, 21), P); m.b((-1.4, y - .8, 20.6), (1.4, y + .9, 23.6), P); m.b((-2, y - 1.9, 13), (2, y - .9, 22), V_); m.b((-2.25, y - 1, 15), (2.25, y - .75, 22.4), "n")
        for q in (1, -1):
            m.b((q * 2.1, y + .4, 16.4), (q * 2.8, y + 1.8, 18.8), O); m.b((q * 2.7, y + .6, 16.8), (q * 3, y + 1.6, 18.3), "led_amber", glow=True); m.b((q * 2.85, y + .7, 17.4), (q * 3.12, y + 1.5, 17.8), "n")
            m.chaine([(q * 1.8, y + 2.2, 15), (q * 3.4, y + 5, 11), (q * 4.6, y + 6.6, 5.6)], [(1.4, 1.4), (1, 1), (.5, .5)], O, .2); m.plan(((q * 1.6, y + 2, 13.4), (q * 1.8, y + 2.2, 15), (q * 4.6, y + 6.6, 5.6), (q * 3, y + 2.6, 5.6)), im_nageoire(m.px(5), m.px(8), me, 5, 5, .4, None, "voile"))
            m.tentacule((q * 1.6, y - .8, 20), (q * .6, -.3, .7), 5, 9, (.6, .2), O, ONDE, 9, .1 if q > 0 else 0, (q * -.02, -.03, -.16), lambda: m.cc(0, 0, .3, 1, 1, 1, "led_cyan", glow=True))
    for q in (1, -1):                                                       # deux traînes, chacune finit en feuille de lumière
        n = 11; pq = [(q * (1 + .22 * i), y - .1 - .06 * i, -14.4 - i * 2.9) for i in range(n + 1)]
        def feuille(q=q, pq=pq):
            with m.at(*pq[-1]): m.plan(((-2.4, 0, -7), (2.4, 0, -7), (2.4, 0, .6), (-2.4, 0, .6)), im_plume(m.px(4.8), m.px(7.6), robe("#c8ffff", "#50c8f0", "#5a50d8"), 4, None, None, "#ffffff"), True)
        m.chaine(pq, [(1.6 - i * .11,) * 2 for i in range(n + 1)], P, .3, lambda i, L, w, h_: m.b((-.22, h_ / 2 - .1, L * .3), (.22, h_ / 2 + .25, L * .7), "led_violet" if i % 2 else "led_cyan", glow=True), QUEUE, 6, .1 if q > 0 else 0, .09, "y", dernier=feuille)

@espece
def veilleur(m):
    """Coureur de nuit : silhouette de lévrier, oreilles en feuilles, manteau d'encre rayé de lumière, panache qui éclaire le chemin des autres."""
    y = 15; en = robe("#7a90b8", "#46588c", "#2a3560", "#1b2142", "#12152c"); P = peau("poil", en, meche=(1.2, 4.2), points=(("#9af0ff", .008),)); Pc = peau("poil", en[2:], meche=(1.1, 3.4)); G_ = peau("poil", robe("#e8f4ff", "#a8c4e8", "#6a88b8"), meche=(1.1, 3.)); K_ = peau("os", robe("#2a2a40", "#6a6a88")); cr = robe("#c8ffff", "#58d8f0", "#3478d0", "#2a2f78"); R_ = peau("chair", robe("#5a4a88", "#9a88d0"))
    def raies(i, L, w, h_):
        m.b((-w * .3, h_ / 2 - .3, 0), (w * .3, h_ / 2 + .6, L), P)
        for q in (1, -1):
            for k_ in range(2): z = L * (.24 + .46 * k_); m.b((q * (w / 2 - .1), -h_ * .28 + k_ * .5, z), (q * (w / 2 + .26), h_ * .40, z + .75), "led_cyan" if (i + k_) % 3 else "led_violet", glow=True)
    m.chaine([(0, y + .8, 7.6), (0, y + 1.6, 3), (0, y + 1.2, -2.4), (0, y + 1.8, -7.2)], [(5, 7), (5.8, 8), (4.4, 5.4), (4.6, 5.8)], P, .6, raies); m.b((-2, y - 3.2, 3.4), (2, y - 1.8, 8.4), G_)
    for z, kn, ph in ((6.4, 1, 0), (-6.6, -1, .5)):
        for q in (1, -1):
            x = q * 2.1
            m.patte(((x, y + (.4 if kn > 0 else 1.4), z), (x + q * .5, y - 6.4, z + (-.6 if kn > 0 else 2.6)), (x + q * .4, 4.6, z + (.8 if kn > 0 else -2.6)), (x + q * .3, 1.2, z)), ((2.6, 4.4), (1.9, 2.5), (1.4, 1.6), (1.4, 1.4)), lambda i: P if i == 0 else Pc, 36, (ph + (0 if q > 0 else .5)) % 1, 26, lambda q=q, x=x, z=z: (m.b((x + q * .3 - 1.1, 0, z - 1.2), (x + q * .3 + 1.1, 1.3, z + 1.6), Pc), m.doigts(x + q * .3, .6, z + 1.5, 3, 1.8, 1.3, Pc, K_, .7, 12, gl=.9), m.b((x + q * .3 - 1.2, 1.7, z - 1), (x + q * .3 + 1.2, 2.2, z + 1), "led_cyan", glow=True)))
    m.chaine([(0, y + 2.4, 6.6), (0, y + 5.6, 10), (0, y + 8.4, 12.2)], [(4.6, 6.4), (3.6, 4.8), (3.2, 3.8)], P, .5)
    for i, (yy, z, w, L) in enumerate(((8.2, 13, 3.4, 4), (5.4, 11.8, 4, 4.8), (2.8, 10.2, 4.6, 5))): m.frange((-w / 2, y + yy, z), (w / 2, y + yy, z), L, cr, .5)
    for i in range(5): z = 11 - i * 2; yy = y + 9.6 - i * 1.5; m.plan(((0, yy, z + .6), (0, yy + 2.8, z - .8), (0, yy + 2.2, z - 3), (0, yy - 1, z - 1.6)), im_frange(m.px(2.6), m.px(2.8), cr, 20 + i, .4, 1), True)
    with m.g(TETE, (0, y + 8.2, 11.6), 1):
        H = (y + 4, y + 13); m.b((-2.2, y + 6.8, 11), (2.2, y + 11, 15.4), P, gy=H); m.b((-1.5, y + 6.8, 15), (1.5, y + 9.4, 19), P, gy=H); m.b((-1, y + 6.8, 18.6), (1, y + 8.4, 20.2), Pc, gy=H); m.b((-.6, y + 7.8, 20), (.6, y + 8.6, 20.6), "n"); m.b((-1.1, y + 6.3, 13), (1.1, y + 7.1, 18.6), G_)
        m.b((-.3, y + 9.3, 15), (.3, y + 9.75, 18.8), "led_cyan", glow=True); m.b((-.5, y + 10.9, 12.6), (.5, y + 11.4, 14.6), "led_white", glow=True)
        for q in (1, -1):
            m.b((q * 1.5, y + 8.8, 13.9), (q * 2.35, y + 10.3, 15.5), "n"); m.b((q * 1.65, y + 9, 15.2), (q * 2.42, y + 10.1, 15.56), "led_amber", glow=True)
            with m.g(OREILLE, (q * 1.7, y + 10.4, 12.4), 14, .3 if q > 0 else 0, "z"):
                with m.at(q * 1.6, y + 10.2, 12.4, rz=-q * 30, rx=-20): m.b((-1.1, 0, -.3), (1.1, 3.4, .3), P); m.b((-1.5, 2.8, -.28), (1.5, 6, .28), P); m.b((-.9, 5.8, -.24), (.9, 8, .24), P); m.b((-.35, 7.8, -.2), (.35, 9.2, .2), P); m.b((-.95, .8, .22), (.95, 6.6, .4), R_); m.b((-.16, .8, .36), (.16, 7.4, .56), "led_cyan", glow=True); [m.b((min(0, s_ * .85), 2.4 + 1.5 * k_, .36), (max(0, s_ * .85), 2.75 + 1.5 * k_, .54), "led_cyan", glow=True) for s_ in (1, -1) for k_ in range(3)]
    n = 7; pq = [(0, y + 2.6 + 3.4 * math.sin(i / n * 2.4), -7.4 - i * 2.3) for i in range(n + 1)]
    m.chaine(pq, [(2.1 - i * .1,) * 2 for i in range(n + 1)], P, .4, lambda i, L, w, h_: (m.plan(((0, h_ / 2, 0), (0, h_ / 2, L + .6), (0, h_ / 2 + 3.4 + .4 * i, L - .4), (0, h_ / 2 + 3 + .4 * i, -1)), im_frange(m.px(L + .6), m.px(3.6 + .4 * i), cr, 50 + i, .4, 1).transpose(Image.FLIP_TOP_BOTTOM), True), m.plan(((0, -h_ / 2 - 2.4 - .3 * i, -.8), (0, -h_ / 2 - 2.8 - .3 * i, L), (0, -h_ / 2, L + .6), (0, -h_ / 2, 0)), im_frange(m.px(L + .6), m.px(2.8 + .3 * i), cr, 70 + i, .4, 1), True)), QUEUE, 9, 0, .1, "y", dernier=lambda: m.croix(*pq[-1], 5, 6, lambda i: im_plume(m.px(5), m.px(6), cr, 9 + i, None, None, "#ffffff"), True, rx=-100))

@espece
def semeuse(m):
    """Graine qui flotte : une amande de lumière sous une ombrelle de filaments, des racines fines qui goûtent l'air."""
    y = 6; Bo = peau("os", robe("#5a3a78", "#a878c8", "#f0d8ff")); L_ = peau("lueur", robe("#58e8f0", "#c8ffff", "#ffffff")); Pe = peau("gelee", robe("#8a5ad8", "#c8a0ff", "#f8f0ff"), alpha=.6, creux=.6, clair=.5); fi = robe("#ffffff", "#b8f4ff", "#58c8f0", "#6a58d8")
    with m.g(SOUFFLE, (0, y, 0), .06): m.b((-1.5, y - 2.4, -1.5), (1.5, y + 1.8, 1.5), L_); m.b((-1, y - 3.2, -1), (1, y + 2.6, 1), L_); m.b((-2.2, y - 1.6, -2.2), (2.2, y + 1, 2.2), Pe); m.b((-1.7, y + .8, -1.7), (1.7, y + 1.7, 1.7), Bo)
    m.chaine([(0, y + 1.6, 0), (.3, y + 5.4, .2), (0, y + 9, 0)], [(.7, .7), (.5, .5), (.6, .6)], Bo, .2)
    for i in range(9):                                                       # ombrelle : neuf rayons plumeux
        a = 2 * math.pi * i / 9
        with m.g(ONDE, (0, y + 9, 0), 7, i * .11, "x"):
            with m.at(0, y + 9, 0, ry=math.degrees(a), rx=-24 - (i % 3) * 5): m.b((-.14, -.14, 0), (.14, .14, 7.4), Bo); m.plan(((-2.1, .1, 1.4), (2.1, .1, 1.4), (2.1, .1, 9), (-2.1, .1, 9)), im_plume(m.px(4.2), m.px(7.6), fi, 5 + i, None, None, "#ffffff"), True); m.cc(0, .1, 9.1, .8, .8, .8, "led_cyan" if i % 2 else "led_violet", glow=True)
    for i in range(6): a = 2 * math.pi * (i + .5) / 6; m.tentacule((math.sin(a) * 1.1, y - 2.2, math.cos(a) * 1.1), (math.sin(a) * .22, -1, math.cos(a) * .22), 6, 7 + (i % 3) * 2.4, (.42, .16), Bo, TENT, 9, i * .16, (0, 0, 0), lambda: m.cc(0, 0, .2, .7, .7, .7, "led_cyan", glow=True))

@espece
def luminelle(m):
    """Petit planeur d'épaule : un corps de triton velouté, quatre ailes en feuilles d'érable, deux antennes à lampions, une queue en goutte."""
    y = 3.6; ve = robe("#e8fff0", "#a0f0d0", "#50c0b0", "#2f8098", "#24507a"); P = peau("poil", ve, meche=(1.2, 2.4), points=(("#ffffff", .02),)); V_ = peau("chair", robe("#f0fff0", "#d0f8e0")); O = peau("os", robe("#2f6a88", "#88d8d8", "#e8ffff")); af = robe("#d8fff0", "#7af0d8", "#38b8e0", "#4a68d8", "#5a38a8")
    m.chaine([(0, y + .4, 3.4), (0, y + .9, .4), (0, y + .4, -3), (0, y - .2, -5.6)], [(3.4, 3.2), (4, 3.8), (3.2, 3), (1.8, 1.8)], P, .5, lambda i, L, w, h_: (m.b((-w * .32, -h_ / 2 - .25, 0), (w * .32, -h_ / 2 + .4, L), V_), m.b((-.25, h_ / 2 - .1, L * .25), (.25, h_ / 2 + .28, L * .75), "led_cyan", glow=True)))
    with m.g(TETE, (0, y + 1.2, 3), 1):
        H = (y - 1, y + 5); m.b((-2.5, y + .2, 2.8), (2.5, y + 3.9, 6.8), P, gy=H); m.b((-2.1, y + 3.6, 3.2), (2.1, y + 4.5, 6.2), P, gy=H); m.b((-2.9, y + .8, 3.4), (2.9, y + 3.2, 6.2), P, gy=H); m.b((-1.8, y + .5, 6.6), (1.8, y + 2.4, 7.7), P, gy=H); m.b((-1.6, y - .2, 3.4), (1.6, y + .7, 7.4), V_); m.b((-1.3, y + .55, 7.55), (1.3, y + .75, 7.8), "n"); [m.b((q * .55 - .14, y + 1.7, 7.6), (q * .55 + .14, y + 1.95, 7.8), "n") for q in (1, -1)]; m.b((-.4, y + 4.3, 4), (.4, y + 4.75, 5.4), "led_cyan", glow=True)
        for q in (1, -1):
            m.b((q * 1.5, y + 1.9, 6.4), (q * 2.65, y + 3.5, 6.95), "n"); m.b((q * 2.6, y + 1.9, 5), (q * 3, y + 3.5, 6.6), "n"); m.b((q * 1.62, y + 2.75, 6.85), (q * 2.05, y + 3.25, 7.05), "white"); m.b((q * 2.3, y + 2, 6.85), (q * 2.5, y + 2.2, 7.02), "led_cyan", glow=True); m.b((q * 2.8, y + 1, 5), (q * 3.05, y + 1.5, 5.8), "led_violet", glow=True); m.frange((q * 2.7, y + 1.4, 3.2 if q > 0 else 5), (q * 2.7, y + 1.4, 5 if q > 0 else 3.2), 1.7, ve[:4], -.5, lt=1)
            m.tentacule((q * 1.2, y + 3.8, 5), (q * .4, 1, .1), 5, 5.4, (.45, .22), O, ONDE, 10, .2 if q > 0 else 0, (q * .02, -.06, .09), lambda: m.cc(0, 0, .3, 1.25, 1.25, 1.25, "led_amber", glow=True))
    def feuille(w, h_, s_, bas): return im_papillon(m.px(w), m.px(h_), af, s_, bas, ("#ffffff", "#7af0ff", "#4a3aa8"))
    for q in (1, -1):
        for z, w, h_, amp, ph, s_, inc in ((1.4, 9.4, 7.4, 26, 0, 3, 16), (-2.4, 6.6, 5.6, 32, .12, 7, 4)):
            with m.g(AILE, (q * 1.7, y + 1.9, z), amp * q, ph, "z"):
                A, B = (q * 1.6, y + 1.9, z + 1), (q * (1.6 + w), y + 2.4 + inc * .06, z + 1.8); m.plan((tuple(np.add(A, (0, 0, -h_ * .62))), tuple(np.add(B, (0, 0, -h_ * .9))), B, A), feuille(w, h_, s_, z < 0) if q > 0 else feuille(w, h_, s_, z < 0)); m.chaine([A, tuple(np.multiply(np.add(A, B), .5) + np.array((0, .4, .3))), B], [(.8, .7), (.55, .5), (.3, .3)], O, .2)
                [m.cc(*(np.array(A) * (1 - t) + np.array(B) * t + np.array((0, .12, -h_ * .42))), .8, .25, .8, "led_cyan" if k_ % 2 else "led_white", glow=True) for k_, t in enumerate((.38, .62, .84))]
        for z, ph in ((2.2, 0), (-2.6, .5)): m.patte(((q * 1.5, y - .6, z), (q * 2.7, y - 2, z + .4), (q * 2.8, .4, z + .7)), ((1, 1.1), (.7, .8), (.55, .6)), P, 18, (ph + (0 if q > 0 else .5)) % 1, 10, lambda q=q, z=z: m.doigts(q * 2.8, .3, z + .8, 3, 1.3, .8, P, "led_cyan", .4, 20, gl=.35))
    n = 5; pq = [(0, y - .1 + .08 * i * i, -5.4 - i * 1.5) for i in range(n + 1)]
    m.chaine(pq, [(1.3 - i * .14,) * 2 for i in range(n + 1)], P, .3, None, QUEUE, 10, 0, .1, "y", dernier=lambda: (m.cc(*np.add(pq[-1], (0, .3, -.8)), 1.7, 1.7, 2.2, peau("gelee", robe("#58e8d8", "#e0fff8"), alpha=.6, creux=.3, clair=.5)), m.cc(*np.add(pq[-1], (0, .3, -.8)), 1, 1, 1.4, "led_cyan", glow=True)))
