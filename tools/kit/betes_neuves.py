# ================================================================ les dernières venues : une meute, trois seigneurs, et neuf petits qui montent sur l'épaule
def moustache(m, q, x, y, z, L=4.6, n=2):
    """Deux ou trois poils clairs, dans un plan qui part de la joue."""
    W, H = m.px(L * 4), m.px(9.6); a = np.zeros((H, W, 4))
    for k_ in range(n):
        for i in range(W): j = int(round((.2 + .55 * k_ / max(1, n - 1)) * H + (i / W) ** 2 * (k_ - .3) * H * .35)); a[min(H - 1, max(0, j)), i] = (255, 252, 240, 255)
    im = Image.fromarray(a.astype(np.uint8)); im = im if q > 0 else im.transpose(Image.FLIP_LEFT_RIGHT); A, B = (q * x, y, z), (q * (x + L), y, z - 1.2); (A, B) = (A, B) if q > 0 else (B, A)
    m.plan((tuple(np.add(A, (0, -1.6, 0))), tuple(np.add(B, (0, -1.6, 0))), tuple(np.add(B, (0, .8, 0))), tuple(np.add(A, (0, .8, 0)))), im)
def touffe(m, x, y, z, w, h_, r, n=2, glow=False, **k): m.croix(x, y, z, w, h_, lambda i: im_frange(m.px(w), m.px(h_), r, m.suite(), .3, 1).transpose(Image.FLIP_TOP_BOTTOM), glow, n, **k)

@espece
def veneur(m):
    """Chef de meute : garrot bossu, reins bas, crinière de braise, masque d'os à quatre yeux et bois de flair rejetés en arrière."""
    sg = robe("#d9a184", "#b05c4c", "#7d2c2c", "#4d1a21", "#2d1119", "#190c13"); cr = robe("#ffc078", "#f0683a", "#b3242a", "#661722", "#2c0e18"); P = peau("poil", sg, meche=(1.6, 5.2)); Pc = peau("poil", sg[2:], meche=(1.4, 4.)); Os = peau("os", robe("#5c463e", "#a88c74", "#dccab0", "#fff4dc"), pores=.10, creux=2.2); K = peau("os", robe("#170f13", "#40302f", "#7c6254")); R_ = peau("chair", robe("#5a1420", "#a8303a")); D_ = peau("os", robe("#d8c8a8", "#fffbee"), creux=1.4); y = 17
    def cotes(i, L, w, h_):
        m.b((-w * .34, h_ / 2 - .5, .1), (w * .34, h_ / 2 + 1, L - .1), avec(P, clair=-.2), gy=(-h_, h_ / 2 + 1))
        if i in (1, 2): [m.b((q * (w / 2 - .2), -h_ * .3, .6 + k_ * 1.7), (q * (w / 2 + .35), h_ * .2, 1.5 + k_ * 1.7), avec(P, clair=.5)) for q in (1, -1) for k_ in range(3)]
    m.chaine([(0, y + .6, 9.4), (0, y + 2.6, 4.4), (0, y + .4, -2), (0, y - 2.4, -7.4), (0, y - 3.4, -11.4)], [(7.4, 9), (9.4, 12), (7.2, 8.8), (6.4, 7.4), (5.2, 5.6)], P, .7, cotes)
    for q in (1, -1):
        x = q * 4.4
        def patte_av(q=q, x=x): m.b((x + q * .3 - 1.7, 0, 6.2), (x + q * .3 + 1.7, 1.9, 9.6), Pc); m.doigts(x + q * .3, .95, 9.2, 4, 3, 2.4, Pc, K, 1, 14, gl=2.2)
        m.patte(((x, y + 2, 6.6), (x + q * .9, y - 6, 4.4), (x + q * .5, 5, 7.6), (x + q * .3, 1.4, 7)), ((4.4, 6.6), (3, 3.6), (2.2, 2.6), (2, 2.2)), lambda i: P if i == 0 else Pc, 32, 0 if q > 0 else .5, 24, patte_av)
        m.frange((q * 6.9, y + 2.4, 3.6 if q > 0 else 9), (q * 6.9, y + 2.4, 9 if q > 0 else 3.6), 7, cr[1:], -.6, lt=2)
        def patte_ar(q=q, x=x): m.b((x + q * .4 - 1.6, 0, -10.2), (x + q * .4 + 1.6, 1.7, -7), Pc); m.doigts(x + q * .4, .85, -7.4, 3, 2.6, 2.1, Pc, K, .95, 14, gl=1.9)
        x = q * 3.4; m.patte(((x, y - 2, -8.4), (x + q * 1, y - 8, -4.6), (x + q * .6, 5, -11.4), (x + q * .4, 1.3, -9)), ((4, 5.8), (2.8, 3.4), (2, 2.3), (1.8, 2)), lambda i: P if i == 0 else Pc, 32, .5 if q > 0 else 0, 26, patte_ar)
    # crinière : elle part du front et coule jusqu'aux reins
    for i, (z, yy, h_, w) in enumerate(((11.6, 7.6, 7, 7), (9.4, 8.6, 8.4, 8), (7, 9.2, 8.8, 9), (4.4, 9.2, 8, 8.6), (1.8, 7.8, 6.8, 7.4), (-.8, 6, 5.6, 6), (-3.4, 4, 4.6, 5), (-6, 2.2, 3.6, 4), (-8.6, .8, 2.8, 3.2))):
        with m.g(ONDE, (0, y + yy - 1.4, z), 4, i * .08):
            for dx, rz in ((0, 0), (w * .24, -24), (-w * .24, 24)):
                with m.at(dx, y + yy - 1.8, z, rx=-38 - i * 2.4, rz=rz): W = w * .62; m.plan(((-W / 2, 0, 0), (W / 2, 0, 0), (W / 2, h_, 0), (-W / 2, h_, 0)), im_frange(m.px(W), m.px(h_), cr, m.suite(), .3, 2).transpose(Image.FLIP_TOP_BOTTOM))
    m.chaine([(0, y + 3.4, 8), (0, y + 3.2, 12.4), (0, y + 1.6, 15.6)], [(7, 9), (5.8, 7), (4.8, 5.6)], P, .5); m.frange((-3, y + .4, 12.6), (3, y + .4, 12.6), 6, cr[1:], .5); m.frange((-2.6, y - .4, 14.6), (2.6, y - .4, 14.6), 4.4, cr[1:], .5)
    with m.g(TETE, (0, y + 2.4, 14), 1):
        m.b((-3, y - 1.6, 14.4), (3, y + 4.6, 19), Pc); m.b((-3.3, y + 1.4, 15), (3.3, y + 5.2, 20.4), Os, axe=2); m.b((-2.5, y + .6, 20), (2.5, y + 3.8, 24.4), Os, axe=2); m.b((-1.9, y + .4, 24), (1.9, y + 2.6, 26.4), Os, axe=2); m.b((-1.3, y + 4.8, 15.6), (1.3, y + 6, 22), Os, axe=2); m.b((-1.4, y + 1.4, 26.1), (1.4, y + 2.4, 26.7), "n"); m.b((-2.3, y - .2, 17), (2.3, y + .8, 25), R_)
        m.dents(1.8, 20, 1.5, 25.6, y + .6, 6, 1.6, D_, ep=.55); m.dents(-1.8, 20, -1.5, 25.6, y + .6, 6, 1.6, D_, ep=.55); [m.b((q * 1.5 - .4, y - 2.4, 25), (q * 1.5 + .4, y + .8, 25.9), D_) for q in (1, -1)]
        with m.g(GUEULE, (0, y - .4, 16.4), 15): m.b((-2.4, y - 2.6, 15.4), (2.4, y - .4, 20.4), Os, axe=2); m.b((-1.7, y - 2.4, 20), (1.7, y - .8, 25), Os, axe=2); m.b((-1.3, y - .9, 18), (1.3, y - .4, 24), R_); m.dents(1.4, 19.6, 1.2, 24.6, y - .9, 5, 1.3, D_, bas=True, ep=.5); m.dents(-1.4, 19.6, -1.2, 24.6, y - .9, 5, 1.3, D_, bas=True, ep=.5); m.frange((-1.6, y - 2.2, 20), (1.6, y - 2.2, 20), 3.6, cr[1:4], .2)
        for q in (1, -1):
            for k_, (z, yy, w) in enumerate(((18.6, 3.5, 1.7), (21, 2.7, 1.2))): xx = 3.25 - .8 * k_; m.b((q * xx, y + yy - .7, z - w / 2 - .4), (q * (xx + .12), y + yy + .7, z + w / 2 + .4), "n"); m.b((q * (xx + .05), y + yy - .3, z - w / 2), (q * (xx + .3), y + yy + .35, z + w / 2), "led_amber", glow=True)
            n = 6; pts = [(q * (2.2 + 2.6 * math.sin(i / n * 2.2)), y + 5 + i * 1.5 - .05 * i * i, 16.6 - i * 2.1) for i in range(n + 1)]; m.chaine(pts, [(1.5 * (1 - i / n * .74),) * 2 for i in range(n + 1)], K, .25, lambda i, L, w, h_: m.pointe(0, h_ * .4, L * .4, 2.8 - i * .3, .7, K, 2, rx=-30, rz=q * 14) if i in (1, 2, 3, 4) else None)
            with m.g(OREILLE, (q * 2.6, y + 4.8, 15), 12, .2 if q > 0 else 0, "z"):
                with m.at(q * 2.6, y + 4.4, 15, rx=-24, rz=-q * 46): m.b((-1, 0, -.4), (1, 4.6, .4), Pc); m.b((-.6, .5, .3), (.6, 3.6, .55), R_); m.b((-.55, 4.4, -.3), (.55, 6, .3), Pc)
    m.chaine([(0, y - 2.6, -11), (0, y - 4.4, -14.6), (0, y - 5.4, -18.4), (0, y - 5, -22)], [(2.6, 2.8), (2, 2.1), (1.6, 1.6), (1.4, 1.4)], P, .4, lambda i, L, w, h_: m.plan(((-1.6, h_ * .3, 0), (1.6, h_ * .3, 0), (1.6, h_ * .3 + 2.6, -1.4), (-1.6, h_ * .3 + 2.6, -1.4)), im_frange(m.px(3.2), m.px(2.8), cr, 80 + i, .4, 1).transpose(Image.FLIP_TOP_BOTTOM)), QUEUE, 10, 0, .12, "y", dernier=lambda: touffe(m, 0, y - 6.2, -22.4, 4.4, 7, cr, 3, rx=-96))

@espece
def grand_cerf(m):
    """Cerf de la vallée : robe d'eau et de brume, un arbre entier pour ramure, où des lampes ont poussé au bout des branches."""
    ro = robe("#fbf6ea", "#dfe9e2", "#a9cbc6", "#6fa3a8", "#3f7480", "#274e5e"); P = peau("poil", ro, meche=(1.5, 5.), points=(("#ffffff", .012),), taches=(("#f4f8ee", .80, 2.2),)); Pj = peau("poil", ro[3:], meche=(1.2, 4.)); Sa = peau("chitine", robe("#3a3a48", "#20222c")); Bo = peau("strie", robe("#5a4638", "#8a6c50", "#c0a078", "#ecd8b0"), trait=(4., 1.2)); fe = robe("#1f6a5a", "#3fa884", "#9be8b0", "#f0ffd8"); y = 20
    m.chaine([(0, y + .6, 9), (0, y + 1, 4), (0, y + .4, -3), (0, y + .8, -9)], [(6.6, 8.6), (7.8, 10), (7, 8.6), (6, 7)], P, .7, lambda i, L, w, h_: (m.b((-w * .34, h_ / 2 - .4, 0), (w * .34, h_ / 2 + .8, L), avec(P, clair=-.3), gy=(-h_, h_ / 2 + 1)), m.b((-w * .34, -h_ / 2 - .5, 0), (w * .34, -h_ / 2 + .6, L), avec(P, clair=.6))))
    for z, ph, kn in ((7, 0, 1.4), (-7.4, .5, -3)):
        for q in (1, -1):
            x = q * 2.8; m.patte(((x, y, z), (x + q * .7, y - 7, z + (.8 if kn > 0 else 2.4)), (x + q * .5, 6.6, z + (.4 if kn > 0 else -3)), (x + q * .5, 1.8, z)), ((3.6, 5.4), (2.2, 2.7), (1.5, 1.7), (1.4, 1.5)), lambda i: P if i == 0 else Pj, 28, (ph + (0 if q > 0 else .5)) % 1, 24, lambda x=x + q * .5, z=z: (m.b((x - 1.05, 0, z - 1), (x - .06, 1.9, z + 1.7), Sa), m.b((x + .06, 0, z - 1), (x + 1.05, 1.9, z + 1.7), Sa), m.frange((x - 1.1, 3, z - .9), (x + 1.1, 3, z - .9), 1.6, ro[:3], -.2)))
    m.chaine([(0, y + 2.6, 8), (0, y + 8, 11), (0, y + 13, 12), (0, y + 16.4, 13)], [(6, 8), (4.6, 6), (3.6, 4.4), (3.4, 4)], P, .5)
    for i, (yy, z, w, L) in enumerate(((13.6, 14.2, 3.4, 4.4), (10.4, 14, 4.2, 5.4), (6.6, 13.6, 5, 6.4), (3.2, 12.6, 5.2, 5.4))): m.frange((-w / 2, y + yy, z), (w / 2, y + yy, z), L, ro[:4], .5)
    for i in range(6): z = 10.4 - i * .35; m.plan(((0, y + 5 + i * 2, z - 1.6), (0, y + 7.2 + i * 2, z - 1.2), (0, y + 7.6 + i * 2, z - 4), (0, y + 5 + i * 2, z - 4.2)), im_frange(m.px(2.2), m.px(2.6), fe, 30 + i, .4, 1))
    with m.g(TETE, (0, y + 16, 12.4), 1):
        H = (y + 12, y + 21); m.b((-2.3, y + 14.8, 11.6), (2.3, y + 19.4, 16.6), P, gy=H); m.b((-1.8, y + 14.4, 16), (1.8, y + 17.8, 20), P, gy=(y + 12, y + 23)); m.b((-1.4, y + 14.4, 19.6), (1.4, y + 16.8, 21.6), avec(P, clair=.6)); m.b((-.9, y + 15.8, 21.4), (.9, y + 16.9, 21.9), "n"); m.b((-1.2, y + 17.4, 15.6), (1.2, y + 18.4, 19), avec(P, clair=.4))
        m.b((-.5, y + 18.6, 15.6), (.5, y + 19.8, 16.8), "led_cyan", glow=True)
        with m.g(GUEULE, (0, y + 14.4, 15), 5): m.b((-1.2, y + 13.2, 14.6), (1.2, y + 14.5, 20.6), avec(P, clair=.8)); touffe(m, 0, y + 13.6, 17, 2.2, 3.4, ro[:3], 2, rx=180)
        for q in (1, -1):
            m.yeux(2.3, y + 17.4, 15.4, 1.3, 1.2, q_=(q,)); m.b((q * 1.9, y + 18, 14.4), (q * 2.6, y + 18.6, 16.4), P, gy=(y + 8, y + 18))
            with m.g(OREILLE, (q * 2.2, y + 18.4, 12.4), 13, .3 if q > 0 else 0, "z"):
                with m.at(q * 2, y + 18, 12.4, rz=-q * 64, ry=-q * 20): m.b((-.9, 0, -.35), (.9, 4.8, .35), P); m.b((-.5, .6, .3), (.5, 3.8, .5), peau("chair", robe("#d8a8a0", "#ffe0d0"))); m.b((-.45, 4.6, -.25), (.45, 6, .25), P)
            # ramure : une maîtresse branche, cinq fourches, une feuille et une lampe à chaque bout
            n = 8; pts = [(q * (1.4 + 8.6 * math.sin(i / n * 1.75)), y + 19 + 15.5 * (i / n) ** .86, 12.6 - 6.5 * math.sin(i / n * 2.6)) for i in range(n + 1)]; m.chaine(pts, [(1.9 * (1 - i / n * .66),) * 2 for i in range(n + 1)], Bo, .3)
            for i, (rx, rz, L, e) in enumerate(((46, -8, 6.4, 1), (-30, 34, 5.6, .9), (30, -26, 7, .95), (-34, 24, 6, .85), (20, -30, 5.6, .8), (-10, 30, 4.4, .7))):
                p = pts[1 + i]
                with m.at(*p, rx=rx, rz=q * -rz * 1.1):
                    m.b((-e / 2, 0, -e / 2), (e / 2, L * .6, e / 2), Bo, axe=1); m.b((-e * .36, L * .5, -e * .36), (e * .36, L, e * .36), Bo, axe=1); m.b((-.55, L - .1, -.55), (.55, L + 1.1, .55), "led_amber" if i % 2 else "led_white", glow=True)
                    for j, (h_, r2) in enumerate(((L * .45, 40), (L * .78, -40))): m.croix(0, h_, 0, 3, 2.8, lambda k_, i=i, j=j: im_corail(m.px(3), m.px(2.8), fe, 9 * i + 3 * j + k_, 3, 1.05), rz=r2)
            for k_ in range(3): p = pts[3 + 2 * k_]; m.plan(((p[0] - 1, p[1] - 5 - k_, p[2]), (p[0] + 1, p[1] - 5 - k_, p[2]), (p[0] + 1, p[1], p[2]), (p[0] - 1, p[1], p[2])), im_frange(m.px(2), m.px(5 + k_), robe("#9be8b0", "#3fa884", "#1f6a5a"), 60 + k_, .3, 1))
    with m.g(QUEUE, (0, y + 3.4, -9.6), 12, 0, "x"): m.b((-1.2, y + 1, -12), (1.2, y + 4, -9.4), P); touffe(m, 0, y + 3.4, -11.4, 3.6, 6.6, ro[:4], 2, rx=-150)

@espece
def phasme_geant(m):
    """Une tige qui marche : corps de bois vert à nœuds, élytres en feuilles mortes, six échasses, un visage qu'on cherche."""
    bo = robe("#d8c878", "#a8b050", "#6f8a38", "#456428", "#2c4420"); P = peau("strie", bo, axe=2, bande=(3, 6), trait=(7., 1.4)); Pm = peau("strie", robe("#8a6a3c", "#b89858", "#7a8a3c", "#4a6428"), trait=(5., 1.3)); N_ = peau("os", robe("#4a3a20", "#8a6c3a", "#c8a860")); fe = robe("#f0d060", "#d89a34", "#a8622a", "#6a3a22"); fv = robe("#e8f090", "#a8cc50", "#5f8a34", "#345020"); y = 27
    pts = [(0, y + 5.4, 15), (0, y + 3.6, 9.4), (0, y + 1.6, 3), (0, y + .4, -4), (0, y + .6, -11), (0, y + 1.8, -18), (0, y + 4.4, -24)]; sec = [(1.8, 1.9), (2.4, 2.6), (3, 3.2), (3.2, 3.4), (3, 3.2), (2.4, 2.6), (1.4, 1.6)]
    def noeud(i, L, w, h_):
        m.b((-w / 2 - .45, -h_ / 2 - .45, -.5), (w / 2 + .45, h_ / 2 + .45, .7), N_)
        if i in (1, 3, 4): m.pointe(0, h_ / 2, L * .5, 1.9, .6, N_, 2, rx=-30)
        for q in (1, -1): m.croix(q * w * .4, h_ * .3, L * .55, 2.4, 3, lambda k_, q=q: im_corail(m.px(2.4), m.px(3), fv, 7 * i + k_ + q, 3, 1), rz=-q * 48) if i % 2 else None
    m.chaine(pts, sec, P, .5, noeud)
    for q in (1, -1):                                                                    # élytres en feuilles
        with m.g(AILE, (q * 1.2, y + 3, 1), 4 * q, 0, "z"):
            for k_, (z, L, w, ry, rz) in enumerate(((1.6, 15, 6, 168, 24), (-1, 12, 5, 158, 34))):
                with m.at(q * 1.2, y + 3 + k_ * .3, z, ry=q * (180 - ry) + 180, rx=0, rz=0): m.plan(((q * .2, .2, 0), (q * w, -1.6 - k_, 1), (q * w * .8, -1 - k_, L), (0, .8, L)), im_nageoire(m.px(w), m.px(L), fe if k_ == 0 else fv, 5 + k_, 4, .32, robe("#6a3a22", "#a8622a"), "feuille", .1))
    for i, (z, yy, a, ph) in enumerate(((8, 3.4, 42, 0), (1, 1.4, 86, .33), (-8, .8, 134, .66))):
        for q in (1, -1):
            r = math.radians(a); dx, dz = q * math.sin(r), math.cos(r); g_ = (dx * 10.5, y + 10, z + dz * 9.5); c_ = (dx * 18, 9.4, z + dz * 16); f_ = (dx * 21, .8, z + dz * 18.6)
            m.patte(((q * 1.4, y + yy, z), g_, c_, f_), ((1.7, 1.7), (1.3, 1.3), (1, 1), (.8, .8)), Pm, 20, (ph + (0 if q > 0 else .5)) % 1, 13, lambda f_=f_: (m.doigts(f_[0], .5, f_[2], 3, 1.2, 1.4, N_, N_, .6, 30, gl=.8)), plis=lambda k_, L, w, b: (m.b((-w[0] / 2 - .3, -w[1] / 2 - .3, -.4), (w[0] / 2 + .3, w[1] / 2 + .3, .8), N_), m.croix(0, w[1] * .3, L * .62, 2.2, 2.6, lambda j: im_corail(m.px(2.2), m.px(2.6), fv, 40 + 3 * k_ + j, 3, 1)) if k_ < 2 else None))
    with m.g(TETE, (0, y + 5.2, 14.6), 1):
        m.b((-1.6, y + 4, 14.4), (1.6, y + 7.4, 19), P); m.b((-1.1, y + 4.2, 18.8), (1.1, y + 6.4, 21), P); m.b((-1.3, y + 6.8, 14.8), (1.3, y + 8, 18), N_); [m.griffe(q * .7, y + 4.2, 20.4, 1.6, N_, .6, ry=-q * 14, rx=30) for q in (1, -1)]
        for q in (1, -1):
            m.b((q * 1.3, y + 5.4, 16.8), (q * 2.2, y + 7.2, 18.8), "n"); m.b((q * 2.1, y + 5.8, 17.2), (q * 2.35, y + 6.9, 18.5), "led_green", glow=True); m.croix(q * 1, y + 7.6, 15.6, 2, 2.8, lambda j: im_corail(m.px(2), m.px(2.8), fv, 70 + j, 3, 1), rz=-q * 24)
            with m.g(ONDE, (q * .9, y + 7, 18.4), 8, .1 if q > 0 else 0, "x"): m.sweep(m.path([(q * .9, y + 7, 18.6), (q * 3.4, y + 11, 24), (q * 6, y + 11.4, 31), (q * 7.4, y + 8.6, 36)], 2), .28, "sand", 4, caps=False)

@espece
def anguille_tcherenkov(m):
    """Anguille d'eau lourde : corps d'encre bagué de plomb, et tout du long une lueur bleue qui court plus vite que la lumière dans l'eau."""
    co = robe("#5a7a98", "#2e4a6c", "#182a48", "#0d1830", "#070d1c"); P = peau("ecaille", co, taille=(3, 2), eclat="#2f7dff", part=.07); Pl = peau("chitine", robe("#3c4654", "#76869a", "#b4c4d4")); vo = robe("#0c2a8a", "#1f62ff", "#5cc4ff", "#d8ffff"); Lu = peau("lueur", robe("#1244e0", "#38a0ff", "#c0f8ff")); D_ = peau("os", robe("#a8c8d8", "#ffffff"), creux=1.4); n = 13; y = 5
    pts = [(1.8 * math.sin(i * .78), y + .5 * math.sin(i * .6), 13 - i * 3.7) for i in range(n + 1)]
    def anneau(i, L, w, h_):
        if i % 2 == 0: m.b((-w / 2 - .35, -h_ / 2 - .35, .3), (w / 2 + .35, h_ / 2 + .35, 1.3), Pl)
        else: [m.b((q * (w / 2 - .1), -h_ * .1, .4), (q * (w / 2 + .22), h_ * .18, L - .4), Lu) for q in (1, -1)]
        h2 = 3.6 * math.sin(math.pi * min(1, (i + 1.6) / n)) + 1; m.plan(((0, h_ / 2 - .2, 0), (0, h_ / 2 - .2, L), (0, h_ / 2 + h2, L + .8), (0, h_ / 2 + h2, .8)), im_nageoire(m.px(L), m.px(h2), vo, 20 + i, 2, .4, co[2:4], "plein"), True)
        if i > 3: m.plan(((0, -h_ / 2 + .2, L), (0, -h_ / 2 + .2, 0), (0, -h_ / 2 - h2 * .7, .8), (0, -h_ / 2 - h2 * .7, L + .8)), im_nageoire(m.px(L), m.px(h2 * .7), vo, 50 + i, 2, .4, co[2:4], "plein"), True)
    def queue(): x, yy, z = pts[-1]; [m.plan(((x, yy, z + .6), (x, yy + s_ * 1.6, z + .8), (x, yy + s_ * 5.6, z - 7), (x, yy + s_ * .4, z - 4)), im_nageoire(m.px(4), m.px(7), vo, 90 + s_, 3, .4, None, "eventail"), True) for s_ in (1, -1)]
    m.chaine(pts, [(5 * (1 - (i / n) ** 1.5 * .84), 5.8 * (1 - (i / n) ** 1.6 * .84)) for i in range(n + 1)], P, .55, anneau, QUEUE, 5, 0, .09, "y", dernier=queue, crois=1.04)
    with m.g(TETE, (0, y, 12), .5):
        m.b((-2.9, y - 2, 12), (2.9, y + 3, 17), P); m.b((-2.4, y - .6, 16.6), (2.4, y + 2.4, 20.4), P); m.b((-1.8, y - .4, 20), (1.8, y + 1.5, 22.6), P); m.b((-1.9, y + 2.6, 12.6), (1.9, y + 3.8, 17.6), Pl); m.b((-.5, y + 3.6, 13), (.5, y + 4.2, 17), Lu); m.dents(2, 16.8, 1.5, 22.2, y - .5, 7, 1.4, D_, ep=.42); m.dents(-2, 16.8, -1.5, 22.2, y - .5, 7, 1.4, D_, ep=.42)
        with m.g(GUEULE, (0, y - 1.2, 13), 13): m.b((-2.3, y - 3, 12.6), (2.3, y - 1.2, 18), P); m.b((-1.7, y - 2.8, 17.6), (1.7, y - 1.4, 22), P); m.b((-1.3, y - 1.6, 14), (1.3, y - 1.1, 21), Lu); m.dents(1.4, 16, 1.2, 21.6, y - 1.4, 6, 1.1, D_, bas=True, ep=.4); m.dents(-1.4, 16, -1.2, 21.6, y - 1.4, 6, 1.1, D_, bas=True, ep=.4)
        for q in (1, -1):
            m.b((q * 2.3, y + .5, 16.8), (q * 2.75, y + 2.1, 18.8), "n"); m.b((q * 2.6, y + .8, 17.1), (q * 2.95, y + 1.8, 18.4), "led_cyan", glow=True)
            for k_ in range(3): m.b((q * 2.8, y - 1.4, 12.4 + k_ * 1.1), (q * 3.15, y + 1.6, 12.9 + k_ * 1.1), Lu)
            with m.g(AILE, (q * 2.8, y - .4, 11.6), 12 * q, .1, "z"): m.plan(((q * 2.6, y - .4, 13), (q * 2.6, y - .6, 9.4), (q * 8.4, y - 2.6, 6), (q * 7.6, y - 1.6, 11)), im_nageoire(m.px(3.6), m.px(6), vo, 12, 5, .4, co[2:4], "eventail"), True)
            m.sweep(m.path([(q * 1.4, y + .2, 22.2), (q * 3.4, y - 1, 25.4), (q * 4.4, y - 3.6, 26.6)], 1.2), .2, "led_cyan", 4, caps=False, glow=1)

# ---------------------------------------------------------------- les petits, ceux qui choisissent quelqu'un
@espece
def lumignon(m):
    """Loir de crépuscule : une boule de fourrure miel, deux yeux immenses, et au bout de la queue une lampe qui s'allume quand il est content."""
    mi = robe("#fffaf0", "#ffe9c4", "#f6c680", "#dd9a50", "#a8663a", "#6e4230"); P = peau("poil", mi, meche=(1.4, 3.6), creux=2.); V_ = peau("poil", robe("#ffffff", "#fff6e4", "#ffe6c0"), creux=1.6); R_ = peau("chair", robe("#e88a88", "#ffc4b0")); K = peau("os", robe("#6e4230", "#c09070")); Lu = peau("lueur", robe("#ff9a30", "#ffd670", "#fffbe0")); Ge = peau("gelee", robe("#ffc060", "#fff0c0"), alpha=.42, creux=.4); y = 4.6
    m.b((-3.6, y - 2.6, -4.2), (3.6, y + 3.8, 2.8), P, gy=(y - 3, y + 5)); m.b((-4.1, y - 1.9, -3.4), (4.1, y + 2.4, 1.6), P, gy=(y - 3, y + 5)); m.b((-2.6, y + 3.2, -3.2), (2.6, y + 4.6, 1.8), P, gy=(y - 3, y + 4.6)); m.b((-2.4, y - 2.4, 2.4), (2.4, y + 2, 3.4), V_)
    for q in (1, -1):
        m.patte(((q * 2.5, y - 1.4, -1.8), (q * 2.9, 1.8, .2), (q * 2.7, .7, -1)), ((2.6, 3.4), (1.7, 1.8), (1.4, 1.5)), P, 34, 0 if q > 0 else .5, 22, lambda q=q: m.doigts(q * 2.7, .55, -.8, 3, 1.4, 1.9, R_, K, .62, 16, gl=.4))
        m.patte(((q * 2.3, y + .2, 2.4), (q * 2.6, y - 1.8, 3.8), (q * 1.7, y - 2.6, 5)), ((1.6, 1.7), (1.2, 1.2), (1, 1)), P, 18, .25, 14, lambda q=q: m.doigts(q * 1.7, y - 2.7, 5, 3, 1, 1, R_, None, .42, 18))
        m.frange((q * 4.15, y + .4, -3.4 if q > 0 else 1.6), (q * 4.15, y + .4, 1.6 if q > 0 else -3.4), 2.8, mi[:4], -.4, lt=1)
    with m.g(TETE, (0, y + 3.4, 2), 1):
        H = (y + 1, y + 10); m.b((-3.7, y + 2.4, .8), (3.7, y + 8.2, 6.2), P, gy=H); m.b((-3, y + 7.8, 1.4), (3, y + 9, 5.4), P, gy=H); m.b((-4.2, y + 2.8, 2), (4.2, y + 5.6, 5.4), V_); m.b((-1.8, y + 2.6, 6), (1.8, y + 5, 7.6), V_); m.b((-.55, y + 4.4, 7.4), (.55, y + 5.2, 8), R_); m.b((-.14, y + 3.4, 7.5), (.14, y + 4.4, 7.7), "n"); touffe(m, 0, y + 8.6, 3.8, 2.4, 2.6, mi[1:5], 2, rx=24)
        for q in (1, -1):
            m.b((q * 1.7, y + 4.7, 5.9), (q * 3.75, y + 7.1, 6.45), "yx17141c" if "yx17141c" in PX.M else "n"); m.b((q * 2.5, y + 5.9, 6.4), (q * 3.3, y + 6.7, 6.6), "led_white", glow=True); m.b((q * 1.95, y + 4.95, 6.4), (q * 2.4, y + 5.35, 6.6), "led_amber", glow=True); m.b((q * 3.6, y + 4.7, 4), (q * 3.85, y + 7.1, 6.3), "n")
            moustache(m, q, 1.6, y + 4.2, 7.2)
            with m.g(OREILLE, (q * 2.6, y + 8, 3), 12, .3 if q > 0 else 0, "z"):
                with m.at(q * 2.7, y + 7.6, 3, rz=-q * 34, rx=-8): m.b((-1.5, 0, -.45), (1.5, 3, .45), P); m.b((-1.15, 2.8, -.4), (1.15, 4, .4), P); m.b((-1, .5, .35), (1, 3.2, .65), R_)
    def lampe(): m.cc(0, y + 13.4, -10.4, 2.6, 2.8, 2.6, Lu); m.cc(0, y + 13.4, -10.4, 3.8, 3.8, 3.8, Ge); m.cc(0, y + 11.6, -10.4, 1.8, .9, 1.8, K); touffe(m, 0, y + 14.8, -10.4, 2, 2.4, robe("#ffd670", "#ff9a30", "#a8663a"), 2)
    m.chaine([(0, y - .4, -3.8), (0, y + .6, -7.4), (0, y + 4.2, -9.8), (0, y + 8.2, -10.8), (0, y + 11.6, -10.6)], [(2.4, 2.6), (3, 3.2), (3, 3.2), (2.2, 2.4), (1.3, 1.4)], P, .5, None, QUEUE, 8, 0, .1, "x", dernier=lampe)

@espece
def heliote(m):
    """Lézard-tournesol : sa collerette de pétales suit l'étoile toute la journée ; elle se referme quand une éruption approche."""
    co = robe("#fff0c8", "#f0c078", "#cf8448", "#94502f", "#5c3026"); P = peau("ecaille", co, taille=(3, 2), eclat="#ffb84a", part=.10); V_ = peau("chair", robe("#f6d8a8", "#fff4d8")); pe = robe("#8a2c10", "#e8661c", "#ffb42c", "#ffec90"); pi = robe("#3a2030", "#7a4a7a", "#c890c0"); K = peau("os", robe("#3a2420", "#8a6048")); y = 3.6
    m.chaine([(0, y + .4, 4), (0, y + .6, 0), (0, y + .2, -4)], [(3.8, 3.6), (4.6, 4), (3, 2.8)], P, .5, lambda i, L, w, h_: (m.b((-w * .34, -h_ / 2 - .25, 0), (w * .34, -h_ / 2 + .5, L), V_), [m.pointe(0, h_ / 2 - .1, L * (.25 + .5 * k_), 1.3, .5, peau("os", robe("#94502f", "#ffb42c")), 1, rx=-28) for k_ in (0, 1)]))
    for z, ph in ((3, 0), (-3, .5)):
        for q in (1, -1): x = q * 1.8; f_ = (q * 4.6, .55, z + (1.6 if z > 0 else -1)); m.patte(((x, y, z), (q * 4.4, y + .4, z + (.2 if z > 0 else -.6)), f_), ((1.6, 1.6), (1.2, 1.2), (.9, .9)), P, 30, (ph + (0 if q > 0 else .5)) % 1, 16, lambda f_=f_: m.doigts(f_[0], .5, f_[2], 4, 1.4, 1.6, P, K, .42, 22, gl=.7), axe="y")
    with m.g(TETE, (0, y + 1, 4), 1):
        # collerette : deux rangs de pétales et un cœur de graines
        for rg, (n, r0, L, w, inc, rob) in enumerate(((11, 2.2, 6.4, 3, 28, pe), (9, 2, 4.4, 2.4, 12, pe[1:]))):
            with m.g(ONDE, (0, y + 2, 4.6 + rg * .3), 5, rg * .3):
                for i in range(n):
                    a = 360 / n * (i + .5 * rg)
                    with m.at(0, y + 2, 4.6 + rg * .35, rz=a):
                        with m.at(0, r0, 0, rx=-inc): m.plan(((-w / 2, 0, 0), (w / 2, 0, 0), (w / 2, L, 0), (-w / 2, L, 0)), im_plume(m.px(w), m.px(L), rob[::-1] if 0 else rob, 5 * i + rg, None, "#fff6c0", "#8a2c10"))
        for i in range(8): a = i * math.pi / 4; m.cc(math.cos(a) * 1.9, y + 2 + math.sin(a) * 1.9, 5.2, 1.3, 1.3, .8, peau("ecaille", robe("#3a2030", "#7a3a28", "#e8902c"), taille=(2, 2)))
        m.b((-1.9, y + .4, 4.6), (1.9, y + 3.6, 8), P); m.b((-1.4, y + .5, 7.8), (1.4, y + 2.6, 10.2), P); m.b((-1.5, y + 3.4, 5), (1.5, y + 4.3, 7.8), avec(P, clair=.5)); [m.b((q * .5 - .15, y + 2.1, 10.1), (q * .5 + .15, y + 2.4, 10.3), "n") for q in (1, -1)]
        with m.g(GUEULE, (0, y + .7, 6), 8): m.b((-1.5, y - .3, 5.4), (1.5, y + .6, 9.6), V_)
        for q in (1, -1): m.b((q * 1.6, y + 2, 6.2), (q * 2.3, y + 3.9, 8.1), P); m.b((q * 2.2, y + 2.3, 6.5), (q * 2.5, y + 3.6, 7.8), "led_amber", glow=True); m.b((q * 2.4, y + 2.4, 7), (q * 2.62, y + 3.5, 7.35), "n")
    n = 9; m.chaine([(0, y + .2 - .05 * i, -4 - i * 1.7) if i < 6 else (0, y - .1 + (i - 5) * .9, -4 - i * 1.7 + (i - 6) * .7) for i in range(n + 1)], [(2.4 * (1 - i / n * .74),) * 2 for i in range(n + 1)], lambda i: P if i % 2 else avec(P, clair=.6), .3, None, QUEUE, 7, 0, .1, "y", dernier=lambda: [m.plan(tuple(np.add((0, y + 3.6, -17), v_) for v_ in ((-1.2, 0, 0), (1.2, 0, 0), (1.4 + q * .8, 3.8, -.6), (-1.4 + q * .8, 3.8, -.6))), im_plume(m.px(2.4), m.px(3.8), pe, 40 + q, None, "#fff6c0", "#8a2c10")) for q in (-1, 0, 1)])

@espece
def petit_chapelier(m):
    """Un champignon qui a des bottes : chapeau à pois trop grand, deux yeux sous le bord, et des mousses qui lui font une barbe."""
    ch = robe("#ffe0c0", "#ff9a78", "#e2504a", "#a82a42", "#6e1c38"); C_ = peau("chair", ch, points=(("#fff6e0", .015),)); Pi = peau("strie", robe("#c8a888", "#ecd8bc", "#fffaf0"), axe=1, trait=(4., 1.3), creux=2.); La = peau("os", robe("#e8c8a0", "#fff0d8"), axe=0); B_ = peau("chair", robe("#5a3a2c", "#8a5c40", "#c08c5c")); mo = robe("#5a8a50", "#98c870", "#e0f0a0"); Po = peau("chair", robe("#f0e0c0", "#fffdf2"), creux=1.4); y = 2.2
    with m.g(SOUFFLE, (0, y, 0), .03): m.b((-2.8, y, -2.6), (2.8, y + 6, 2.8), Pi); m.b((-3.2, y - .2, -3), (3.2, y + 2, 3), Pi)
    for q in (1, -1): m.patte(((q * 1.6, y + .8, .2), (q * 1.7, 1, .3)), ((1.9, 2), (1.7, 1.8)), Pi, 40, 0 if q > 0 else .5, 0, lambda q=q: (m.b((q * 1.7 - 1.2, 0, -1.2), (q * 1.7 + 1.2, 1.7, 2.2), B_), m.b((q * 1.7 - 1.35, 1.4, -1.35), (q * 1.7 + 1.35, 2.1, 1.35), avec(B_, clair=.8))))
    with m.g(TETE, (0, y + 5.4, 0), .8):
        for q in (1, -1): m.b((q * .55, y + 2.9, 2.75), (q * 2.05, y + 4.9, 3.1), "n"); m.b((q * .8, y + 3.9, 3.05), (q * 1.4, y + 4.6, 3.25), "led_white", glow=True)
        m.b((-.45, y + 2.4, 2.75), (.45, y + 2.8, 3.05), "n"); m.frange((-2.6, y + 2.1, 2.9), (2.6, y + 2.1, 2.9), 2.4, mo, .4, lt=1)
        # lamelles, puis chapeau en cinq gradins
        for i in range(12):
            with m.at(0, y + 5.6, 0, ry=i * 30): m.b((-.18, -.9, 1.6), (.18, .5, 5.6), La)
        for w, d, h0, h1 in ((13.4, 9.6, 5.8, 7.8), (9.6, 13.4, 5.8, 7.8), (11.8, 11.8, 5.9, 8.2), (10.4, 10.4, 8, 9.8), (7.8, 7.8, 9.6, 11.2), (4.8, 4.8, 11, 12.2)): m.b((-w / 2, y + h0, -d / 2), (w / 2, y + h1, d / 2), C_, gy=(y + 5, y + 13))
        for x, yy, z, r in ((3.4, 9.8, 1.6, 2.2), (-2.6, 11.1, -1.4, 1.8), (-4.2, 9.7, 2.6, 1.6), (.6, 12.1, .6, 1.9), (1.4, 9.7, -4, 1.7), (-1, 9.8, 4.2, 1.5)): m.cc(x, y + yy, z, r, .7, r, Po)
        for x, yy, z, r in ((5.3, 7.4, 1.4, 1.6), (-5.3, 7.2, -1.6, 1.8), (5.3, 7, -3, 1.2), (-5.3, 7.4, 2.6, 1.3)): m.cc(x + (1.3 if x > 0 else -1.3), y + yy, z, .7, r, r, Po)
        for z, x in ((6.85, 1.8), (6.85, -2.6), (-6.85, .6)): m.cc(x, y + 7, z, 1.5, 1.5, .5, Po)
        m.champignon(4.4, y + 9.4, -2.4, 1.6, 1., "#ff9a78", rz=-20); m.champignon(-3.2, y + 11, 1.6, 1.2, .8, "#ffc878", rz=16)
        for i in range(7):                                                               # gouttes de lumière au bord, sauf devant les yeux
            a = math.radians(158 + i * 37); m.cc(math.cos(a) * 5.9, y + 5.3, math.sin(a) * 5.9, .6, 1.1, .6, "led_amber" if i % 2 else "led_magenta", glow=True)

@espece
def noctule_de_verre(m):
    """Chauve-souris de cristal : ailes translucides nervurées de lumière, cœur qui bat au travers, museau de feuille."""
    fo = robe("#e8fbff", "#a8dcf0", "#6aa4d0", "#40649c", "#2c3c6c"); P = peau("poil", fo, meche=(1.3, 3.)); me = robe("#3a8ad8", "#6ad8f8", "#c0fbff"); O = peau("os", robe("#6ab4e0", "#d8faff"), creux=1.2); Lu = peau("lueur", robe("#2ab0e8", "#a0ffff", "#ffffff")); R_ = peau("chair", robe("#6a7ac8", "#b8c8ff")); y = 5
    def voile(w, h_, s_): a = np.array(im_nageoire(w, h_, me, s_, 4, .42, robe("#e0ffff", "#ffffff"), "plein")); a[..., 3] = np.where(a[..., 3] > 0, np.where(a[..., :3].sum(-1) > 700, 255, 150), 0); return Image.fromarray(a)
    m.b((-2.2, y - 1.6, -2.4), (2.2, y + 2.8, 2), P); m.b((-1.7, y - 1, -4.4), (1.7, y + 2, -2.2), P); m.b((-1.2, y - .2, 1.8), (1.2, y + 1.6, 2.5), Lu); m.frange((-1.8, y + .2, 2.4), (1.8, y + .2, 2.4), 2.4, fo[:3], .3, lt=1)
    with m.g(TETE, (0, y + 2, 1.6), 1):
        m.b((-2.1, y + 1.2, 1.4), (2.1, y + 4.6, 5), P); m.b((-1.1, y + 1.4, 4.8), (1.1, y + 3, 6.2), R_); m.plan(((-1, y + 2.6, 6.3), (1, y + 2.6, 6.3), (1, y + 5, 6), (-1, y + 5, 6)), im_plume(m.px(2), m.px(2.4), robe("#6a7ac8", "#c8d8ff"), 3, None, None, "#ffffff")); [m.b((q * .5 - .2, y + .9, 5.8), (q * .5 + .2, y + 1.6, 6.1), "white") for q in (1, -1)]
        for q in (1, -1):
            m.b((q * 1.2, y + 2.8, 4.8), (q * 2.2, y + 4, 5.3), "n"); m.b((q * 1.35, y + 3, 5.2), (q * 2.05, y + 3.8, 5.45), "led_cyan", glow=True)
            with m.g(OREILLE, (q * 1.4, y + 4.4, 2.6), 14, .3 if q > 0 else 0, "z"):
                with m.at(q * 1.4, y + 4, 2.6, rz=-q * 26, rx=8): m.b((-1.2, 0, -.35), (1.2, 3.4, .35), P); m.b((-.85, 3.2, -.3), (.85, 5, .3), P); m.b((-.4, 4.8, -.2), (.4, 6.2, .2), P); m.b((-.75, .6, .25), (.75, 4.2, .5), Lu)
    for q in (1, -1):
        with m.g(AILE, (q * 1.8, y + 2, .4), 30 * q, 0, "z"):
            A, B, C, D_ = (q * 1.8, y + 2, .8), (q * 6.6, y + 5.4, 2), (q * 13.4, y + 4.4, .6), (q * 1.6, y + .4, -3.6)
            m.chaine([A, B], [(1.2, 1.2), (.8, .8)], O, .2); m.plan((D_, (q * 6.8, y + 1.6, -5.4), B, A), voile(m.px(6), m.px(5.4), 3))
            with m.g(BOUT, B, 22 * q, .1, "z"):
                m.chaine([B, C], [(.8, .8), (.4, .4)], O, .2); m.griffe(B[0], B[1], B[2] + .3, 1.3, O, .5, rx=-30); m.plan(((q * 6.8, y + 1.6, -5.4), (q * 11.6, y + 1.2, -5.8), C, B), voile(m.px(7), m.px(6.4), 5))
                for e_ in ((q * 9.2, y + 1.2, -5.6), (q * 11.8, y + 1.4, -5.6)): m.chaine([B, e_], [(.5, .5), (.25, .25)], O, .1)
        m.patte(((q * .9, y - 1.2, -3), (q * 1, y - 3, -3.4)), ((.9, .9), (.7, .7)), O, 16, 0 if q > 0 else .5, 0, lambda q=q: m.doigts(q * 1, y - 3.4, -3.4, 3, .9, 1.1, O, O, .32, 22, gl=.5))
    m.plan(((-1.6, y + .2, -4.2), (1.6, y + .2, -4.2), (1.2, y - 1, -8), (-1.2, y - 1, -8)), voile(m.px(3.2), m.px(4), 9))

@espece
def poulpe_de_poche(m):
    """Poulpe qui voyage avec sa mer : une bulle d'eau sur la tête, huit bras qui s'accrochent, des ventouses qui clignotent."""
    co = robe("#ffe4d4", "#ffb0a4", "#f0708a", "#b8407e", "#6c2a6e"); P = peau("chair", co, taches=(("#ffd0a8", .70, 1.6),), points=(("#fff4ec", .02),)); V_ = peau("chair", robe("#ffd8c8", "#fff2e6")); Bu = peau("gelee", robe("#3ac8f0", "#8ae8ff", "#e8ffff"), alpha=.20, creux=0, clair=.4); al = robe("#1a7a6a", "#50d0a0", "#d8ffc0"); y = 4.6
    with m.g(TETE, (0, y, 0), .6):
        with m.g(SOUFFLE, (0, y + 2, -1), .06): m.b((-3, y, -3.4), (3, y + 5, 2.6), P, gy=(y - 1, y + 9)); m.b((-3.4, y + 2.6, -5), (3.4, y + 7.6, 1.6), P, gy=(y - 1, y + 9)); m.b((-2.6, y + 7.2, -5.6), (2.6, y + 9, .4), P, gy=(y - 1, y + 9)); m.b((-1.6, y + 6, -7), (1.6, y + 8.6, -4.8), P, gy=(y - 1, y + 9))
        for q in (1, -1): m.b((q * 1.7, y + 1.6, 1.6), (q * 3.5, y + 4.8, 3.5), P, gy=(y - 2, y + 6)); m.b((q * 1.9, y + 2, 3.4), (q * 3.3, y + 4, 3.75), "led_amber", glow=True); m.b((q * 2, y + 2.8, 3.7), (q * 3.2, y + 3.2, 3.9), "n"); m.b((q * 3.4, y + 2, 1.9), (q * 3.75, y + 4, 3.3), "led_amber", glow=True); m.b((q * 3.7, y + 2.8, 2), (q * 3.9, y + 3.2, 3.2), "n")
        for w, d, h0, h1 in ((9.8, 9.8, 1.2, 10.8), (7.4, 7.4, 10.8, 12)): m.b((-w / 2, y + h0, -d / 2 - 1.4), (w / 2, y + h1, d / 2 - 1.4), Bu, skip=("down",) if h0 > 5 else ())
        for q in (1, -1): m.plan(((q * 4.95, y + 3, 1.4), (q * 4.95, y + 3, 2.6), (q * 4.95, y + 8.6, 2.6), (q * 4.95, y + 8.6, 1.4)), Image.new("RGBA", (1, 6), (255, 255, 255, 255)))
        for x, yy, z, e in ((3.6, 9, 1, .8), (-3, 10, -3, .6), (2, 10.4, -4, .5), (-4, 6, 1.6, .6)): m.cc(x, y + yy, z - .6, e, e, e, "led_white", glow=True)
        m.croix(-2.2, y + 8.6, -1.6, 2.4, 3, lambda i: im_corail(m.px(2.4), m.px(3), al, 4 + i, 3, 1), rz=14)
    for i in range(8):
        a = math.radians(i * 45 + 22.5); d = (math.sin(a), -.42, math.cos(a))
        m.tentacule((math.sin(a) * 2.2, y + .6, math.cos(a) * 2.2 - .4), d, 5, 8.4, (1.9, .7), P, TENT, 9, i * .125, (0, -.10 if i % 2 else -.04, 0), lambda: (m.b((-.3, -.3, 0), (.3, .3, 1), P), m.b((-.28, -.2, .8), (.28, 1.3, 1.3), P), m.b((-.26, 1, .1), (.26, 1.5, 1.2), V_)), .10, 1.12, deco=lambda j, L, w, h_: (m.b((-w * .3, -h_ / 2 - .28, L * .12), (w * .3, -h_ / 2 + .1, L * .42), V_), m.b((-w * .26, -h_ / 2 - .28, L * .58), (w * .26, -h_ / 2 + .1, L * .86), "led_cyan" if j % 2 else V_, glow=bool(j % 2))))

@espece
def rainette_lotus(m):
    """Rainette des lentilles : un nénuphar sur le dos, un lotus qui s'ouvre quand elle coasse, des doigts à ventouses rondes."""
    ve = robe("#f4ffd0", "#c0ec80", "#74cc5c", "#36945a", "#1c5c50"); P = peau("chair", ve, taches=(("#e8ff90", .74, 1.8),), points=(("#ffffff", .012),)); V_ = peau("chair", robe("#ffe8b0", "#fffbe8")); Do = peau("chair", robe("#ff9a50", "#ffd080")); lo = robe("#fff6e0", "#ffc8dc", "#ff80b8", "#c04a98"); na = peau("nervure" if 0 else "strie", robe("#1c5c50", "#2f8a58", "#80d070"), axe=2, trait=(4., 1.4)); y = 3.8
    m.b((-3.6, y - 2, -4.4), (3.6, y + 2, 2.4), P); m.b((-3, y - 2.6, -3.4), (3, y - 1.4, 3), V_); m.b((-3, y + 1.6, -3.8), (3, y + 3, 1.8), P, gy=(y - 2, y + 3))
    for q in (1, -1):
        x = q * 3.2; f_ = (q * 5.6, .5, -1.2); m.patte(((x, y - .6, -3), (q * 6.6, y + 1.6, 1.4), (q * 6, 1.6, -4.4), f_), ((2.6, 3), (1.9, 2), (1.3, 1.4), (1, 1)), P, 40, 0 if q > 0 else .04, 36, lambda f_=f_: [(m.b((-.32, -.3, 0), (.32, .3, 2.6), Do), m.cc(0, 0, 3, 1.1, .7, 1.1, Do)) for t in (-1, 0, 1) for _ in [m.at(f_[0] + t * .9, .45, f_[2], ry=t * 26).__enter__()] if True] if 0 else ventouses(m, f_, Do, 3))
        x = q * 2.6; f_ = (q * 4.4, .5, 4.4); m.patte(((x, y - .8, 1.6), (q * 4.4, y - 1.2, 2.6), f_), ((1.7, 1.8), (1.2, 1.2), (.9, .9)), P, 24, .25, 18, lambda f_=f_: ventouses(m, f_, Do, 3))
    with m.g(TETE, (0, y + .4, 1.6), .7):
        m.b((-3.7, y - 1.2, 1.4), (3.7, y + 2.4, 5.4), P); m.b((-2.9, y - 1, 5), (2.9, y + 1.4, 6.8), P, gy=(y - 2, y + 4)); m.b((-3, y - .5, 6.5), (3, y - .1, 6.95), "n"); [m.b((q * .6 - .15, y + .9, 6.7), (q * .6 + .15, y + 1.2, 6.95), "n") for q in (1, -1)]
        with m.g(GUEULE, (0, y - 1, 2), 5): m.b((-3.3, y - 2.4, 1.8), (3.3, y - 1, 6), V_)
        with m.g(SOUFFLE, (0, y - 1.8, 4), .22): m.b((-2.4, y - 3, 2.6), (2.4, y - 1.4, 5.8), avec(V_, clair=.6))
        for q in (1, -1): m.b((q * 1.7, y + 2, 2.4), (q * 4, y + 4.8, 5), P, gy=(y, y + 5)); m.b((q * 3.9, y + 2.6, 2.9), (q * 4.25, y + 4.4, 4.7), "led_red", glow=True); m.b((q * 4.1, y + 3.3, 3), (q * 4.4, y + 3.7, 4.6), "n"); m.b((q * 2, y + 2.6, 4.9), (q * 3.7, y + 4.4, 5.25), "led_red", glow=True); m.b((q * 2.1, y + 3.3, 5.1), (q * 3.6, y + 3.7, 5.4), "n")
    # nénuphar et lotus
    for w, d in ((9.4, 6.4), (6.4, 9.4), (8.2, 8.2)): m.b((-w / 2, y + 3, -d / 2 - 1.4), (w / 2, y + 3.5, d / 2 - 1.4), na)
    for rg, (n, r0, L, w, inc) in enumerate(((8, 1, 4.6, 2.6, 58), (7, .7, 4.4, 2.3, 34), (5, .4, 3.8, 1.9, 14))):
        with m.g(ONDE, (0, y + 3.4, -1.4), 4, rg * .2):
            for i in range(n):
                with m.at(0, y + 3.4, -1.4, ry=360 / n * (i + .5 * rg)):
                    with m.at(0, 0, r0, rx=inc): m.plan(((-w / 2, 0, 0), (w / 2, 0, 0), (w / 2, L, 0), (-w / 2, L, 0)), im_nageoire(m.px(w), m.px(L), lo[::-1] if rg else lo[::-1], 3 * i + rg, 2, .1, None, "feuille"))
    m.cc(0, y + 5, -1.4, 1.5, 2, 1.5, peau("lueur", robe("#ffb030", "#fff0a0")))
def ventouses(m, f_, pe, n):
    for i in range(n):
        t = i / (n - 1) * 2 - 1
        with m.at(f_[0] + t * .7, .4, f_[2], ry=t * 30): m.b((-.3, -.28, -.3), (.3, .28, 2.4), pe); m.cc(0, .02, 2.8, 1.15, .7, 1.15, pe)

@espece
def fouine_des_dunes(m):
    """Fouine couleur de sable : un long corps qui coule, masque sombre, oreilles en voiles, elle dort en écharpe autour du cou."""
    sa = robe("#fff8e6", "#f8e0b0", "#e6b878", "#c08a50", "#8a5a38"); P = peau("poil", sa, meche=(1.3, 3.8), creux=2.2); N_ = peau("poil", robe("#8a5a48", "#5c3a34", "#3a2428")); V_ = peau("poil", robe("#ffffff", "#fff6e0"), creux=1.6); R_ = peau("chair", robe("#e8948a", "#ffd0bc")); K = peau("os", robe("#3a2428", "#9a7464")); y = 4.8
    m.chaine([(0, y + .2, 6), (0, y + .8, 2.6), (0, y + 1.6, -1.4), (0, y + .8, -5.4), (0, y + .2, -8)], [(4, 4.2), (4.2, 4.6), (4.2, 4.8), (4.4, 4.8), (3.4, 3.6)], P, .6, lambda i, L, w, h_: (m.b((-w * .32, -h_ / 2 - .3, 0), (w * .32, -h_ / 2 + .5, L), V_), m.b((-w * .3, h_ / 2 - .3, 0), (w * .3, h_ / 2 + .5, L), avec(P, clair=-.8), gy=(-h_, h_ / 2 + .6))))
    for z, ph in ((4.8, 0), (-6.4, .5)):
        for q in (1, -1): x = q * 1.7; m.patte(((x, y - .6, z), (x + q * .3, 2.6, z + (.8 if z < 0 else -.4)), (x + q * .2, .8, z + .2)), ((1.9, 2.4), (1.4, 1.6), (1.2, 1.3)), lambda i: P if i == 0 else N_, 38, (ph + (0 if q > 0 else .5)) % 1, 24, lambda x=x + q * .2, z=z: (m.b((x - .7, 0, z - .5), (x + .7, 1, z + 1.3), N_), m.doigts(x, .45, z + 1, 3, .9, .9, N_, K, .42, 14, gl=.5)))
    m.chaine([(0, y + .8, 5.6), (0, y + 3.2, 8)], [(3.8, 4), (3.2, 3.4)], P, .4)
    with m.g(TETE, (0, y + 3.2, 7.6), 1):
        H = (y + 1, y + 8); m.b((-2.4, y + 2, 7.2), (2.4, y + 6, 11.2), P, gy=H); m.b((-1.9, y + 5.6, 7.6), (1.9, y + 6.6, 10.4), P, gy=H); m.b((-1.4, y + 2.2, 11), (1.4, y + 4.4, 13.4), V_); m.b((-.5, y + 3.8, 13.2), (.5, y + 4.6, 13.8), "n"); m.b((-1, y + 1.7, 10), (1, y + 2.4, 12.8), V_); m.b((-2.5, y + 3.8, 9.2), (2.5, y + 5.3, 11.3), N_); m.b((-.5, y + 4.4, 11.2), (.5, y + 5, 12.6), P, gy=H)
        for q in (1, -1):
            m.b((q * 1, y + 4, 11.2), (q * 2.2, y + 5.1, 11.5), "n"); m.b((q * 1.1, y + 4.1, 11.4), (q * 2.1, y + 5, 11.65), "led_amber", glow=True); m.b((q * 1.45, y + 4.2, 11.6), (q * 1.85, y + 4.9, 11.8), "n"); moustache(m, q, 1.2, y + 3.4, 12.8, 4)
            with m.g(OREILLE, (q * 1.8, y + 5.8, 8.4), 13, .3 if q > 0 else 0, "z"):
                with m.at(q * 1.8, y + 5.4, 8.4, rz=-q * 38, rx=-10): m.b((-1.6, 0, -.35), (1.6, 3.2, .35), P); m.b((-1.2, 3, -.3), (1.2, 5, .3), P); m.b((-.6, 4.8, -.25), (.6, 6.2, .25), N_); m.b((-1.1, .5, .28), (1.1, 4, .5), R_)
    m.chaine([(0, y + .8, -7.8), (0, y + 1, -11), (0, y + 2, -14.4), (0, y + 3.8, -17.4), (0, y + 6, -19.6)], [(2.2, 2.4), (3, 3.2), (3.4, 3.6), (3, 3.2), (1.8, 2)], lambda i: P if i < 3 else N_, .5, None, QUEUE, 9, 0, .12, "y", dernier=lambda: touffe(m, 0, y + 6, -19.6, 2.6, 3.4, robe("#8a5a48", "#3a2428"), 2, rx=-34))

@espece
def faux_bourdon(m):
    """Bourdon de velours : trois fois trop gros pour ses ailes, écharpe de fourrure crème, et aucune envie de travailler."""
    or_ = robe("#fff6d0", "#ffd860", "#f0a020", "#a8620c"); br = robe("#8a5a34", "#4a2c1c", "#241410"); cr = robe("#ffffff", "#fff4d8", "#f0d8a8"); Po = peau("poil", or_, meche=(1.3, 3.)); Pb = peau("poil", br, meche=(1.3, 3.)); Pc = peau("poil", cr, meche=(1.2, 2.6), creux=1.8); N_ = peau("chitine", robe("#4a3a34", "#2c2226", "#181316")); y = 5.4
    with m.g(SOUFFLE, (0, y + 1, -3), .05):
        for i, (z0, z1, w, h_, pe) in enumerate(((2.4, -.2, 7.6, 7.4, Po), (-.2, -2.8, 8.8, 8.6, Pb), (-2.8, -5.4, 8.8, 8.4, Po), (-5.4, -7.6, 7.6, 7.2, Pb), (-7.6, -9.4, 5.4, 5.2, Pc))): m.b((-w / 2, y + 1 - h_ / 2, z1), (w / 2, y + 1 + h_ / 2, z0), pe, gy=(y - 4, y + 6)); m.b((-w * .36, y + 1 + h_ / 2 - .3, z1 + .1), (w * .36, y + 1 + h_ / 2 + .8, z0 - .1), pe, gy=(y - 4, y + 6)); m.b((-w / 2 - .7, y + 1 - h_ * .3, z1 + .1), (w / 2 + .7, y + 1 + h_ * .3, z0 - .1), pe, gy=(y - 4, y + 6))
        m.griffe(0, y + .6, -9.2, 1.4, N_, .7, ry=180, courbe=10)
    for i in range(10): a = i * 36; m.plan(tuple((math.cos(math.radians(a)) * r + sx * math.sin(math.radians(a)), y + 1.4 + math.sin(math.radians(a)) * r - sx * math.cos(math.radians(a)), 2.4 + (r - 2.4) * .3) for sx, r in ((-1.4, 2.4), (1.4, 2.4), (1.8, 5.2), (-1.8, 5.2))), im_frange(m.px(3.2), m.px(2.8), cr, 20 + i, .4, 1).transpose(Image.FLIP_TOP_BOTTOM))
    with m.g(TETE, (0, y + 1.4, 2.8), 1):
        m.b((-2.6, y - .8, 2.8), (2.6, y + 3.8, 6.4), Pb, gy=(y - 4, y + 5)); m.b((-1.6, y - .6, 6.2), (1.6, y + 1.6, 7), Pc); touffe(m, 0, y + 3.4, 4.6, 2.6, 2, or_, 2)
        for q in (1, -1):
            m.b((q * 1.2, y + .8, 5.2), (q * 3.1, y + 3.6, 7), "n"); m.b((q * 1.7, y + 2.3, 6.9), (q * 2.5, y + 3.1, 7.2), "led_white", glow=True); m.b((q * 2.4, y + 1.2, 6.9), (q * 2.8, y + 1.6, 7.15), "led_amber", glow=True)
            with m.g(ONDE, (q * 1, y + 3.4, 5.6), 10, .2 if q > 0 else 0, "x"): m.sweep([(q * 1, y + 3.4, 5.6), (q * 2, y + 6, 7), (q * 3, y + 6.4, 9)], .22, "char", 4, caps=False); m.cc(q * 3, y + 6.4, 9.1, .9, .9, .9, Pb)
        m.sweep([(0, y - .4, 6.6), (0, y - 1.4, 8), (0, y - 2.4, 7.8)], .2, "char", 4)
    for q in (1, -1):
        with m.g(AILE, (q * 2, y + 5, 0), 46 * q, 0, "z"):
            for k_, (L, w, z, ry) in enumerate(((9, 5, .8, 18), (6.4, 3.8, -1.6, 38))):
                with m.at(q * 1.8, y + 5, z, ry=q * ry, rz=q * 22): m.plan(((0, 0, w * .5), (0, 0, -w * .5), (q * L, 0, -w * .5), (q * L, 0, w * .5)) if q > 0 else ((0, 0, -w * .5), (0, 0, w * .5), (q * L, 0, w * .5), (q * L, 0, -w * .5)), im_insecte(m.px(L * 2), m.px(w * 2), "#e8f6ff", "#8a6a44", 3 + k_, 3).rotate(90, expand=True))
        for i, (z, a) in enumerate(((1.6, 50), (-.8, 90), (-3.2, 130))): r = math.radians(a); m.patte(((q * 2.4, y - 1.6, z), (q * (3.6 + math.sin(r)), y - 3, z + math.cos(r) * 1.6), (q * (3.4 + math.sin(r)), y - 4.8, z + math.cos(r) * 2.4)), ((1, 1), (.8, .8), (.5, .5)), N_, 10, i * .3 + (.5 if q > 0 else 0), 8, lambda q=q, i=i, z=z, r=r: m.cc(q * (3.5 + math.sin(r)), y - 4, z + math.cos(r) * 2, 1.4, 1.5, 1.4, peau("lueur", robe("#ffb020", "#fff0a0"))) if i == 2 else None)

@espece
def oreillard(m):
    """Tout en oreilles : une gerboise de brume qui entend tomber une goutte à cent pas, et vous le dit en se blottissant."""
    br_ = robe("#ffffff", "#e6f2f0", "#b4d4d0", "#7aa8a8", "#4a7680", "#30505e"); P = peau("poil", br_, meche=(1.3, 3.6), creux=2.1); V_ = peau("poil", robe("#ffffff", "#f4faf6", "#dcecea"), creux=1.5); R_ = peau("chair", robe("#d07c94", "#f8b8c0", "#ffe4dc")); K = peau("os", robe("#4a5a60", "#a8b8bc")); y = 6
    m.b((-2.8, y - 2.6, -3.4), (2.8, y + 2.6, 2), P, gy=(y - 3, y + 4)); m.b((-2.2, y + 2.2, -2.6), (2.2, y + 3.6, 1.4), P, gy=(y - 3, y + 4)); m.b((-3.2, y - 2.2, -3), (3.2, y + .8, .8), P, gy=(y - 3, y + 4)); m.b((-1.9, y - 2.4, 1.7), (1.9, y + 1.6, 2.6), V_)
    for q in (1, -1):
        x = q * 2.6; m.patte(((x, y - 1, -1.8), (x + q * .7, y - 3.4, 2.4), (x + q * .5, 1.6, -3.4), (x + q * .5, .7, -1.6)), ((2.2, 3.4), (1.4, 1.6), (1, 1.1), (.9, 1)), P, 44, 0 if q > 0 else .04, 40, lambda x=x + q * .5: (m.b((x - .75, 0, -2.4), (x + .75, .9, 2), P, gy=(-1, 3)), m.doigts(x, .45, 1.8, 3, 1, .8, V_, K, .45, 14, gl=.4)))
        x = q * 1.5; m.patte(((x, y + .4, 2), (x + q * .3, y - 1.2, 3.4), (x - q * .2, y - 1.6, 4.4)), ((1, 1.1), (.8, .8), (.6, .6)), P, 14, .25, 10, lambda x=x - q * .2: m.doigts(x, y - 1.7, 4.4, 3, .7, .8, R_, None, .3, 18))
    with m.g(TETE, (0, y + 2.6, 1.6), 1):
        H = (y + 1, y + 9); m.b((-2.7, y + 2, .6), (2.7, y + 6.6, 5), P, gy=H); m.b((-2.2, y + 6.2, 1), (2.2, y + 7.4, 4.2), P, gy=H); m.b((-1.3, y + 2.2, 4.8), (1.3, y + 4.2, 6.8), V_); m.b((-.45, y + 3.6, 6.6), (.45, y + 4.3, 7.2), R_); touffe(m, 0, y + 7, 2.8, 2, 2.2, br_[1:5], 2, rx=18)
        for q in (1, -1):
            m.b((q * 1.2, y + 4, 4.8), (q * 2.7, y + 5.8, 5.25), "n"); m.b((q * 1.7, y + 4.9, 5.2), (q * 2.3, y + 5.5, 5.4), "led_white", glow=True); m.b((q * 2.6, y + 4, 3.4), (q * 2.85, y + 5.8, 5.1), "n"); moustache(m, q, 1.1, y + 3.4, 6.6, 4.8)
            with m.g(OREILLE, (q * 1.8, y + 6.4, 2), 9, .25 if q > 0 else 0, "z"):              # deux grandes voiles
                with m.at(q * 1.8, y + 6, 2, rz=-q * 32, rx=-6):
                    for w, h0, h1 in ((2.6, 0, 3), (4.2, 2.4, 6), (5, 5.4, 9.6), (4, 9.2, 12), (2.2, 11.6, 13.6)): m.b((-w / 2, h0, -.35), (w / 2, h1, .3), P, gy=(-6, 14)); m.b((-w * .34, h0 + .3, .2), (w * .34, h1 - .2, .5), R_)
                    for k_ in range(3): m.b((-.12 + (k_ - 1) * 1, 2, .45), (.12 + (k_ - 1) * 1, 9 - abs(k_ - 1) * 1.6, .62), "led_cyan", glow=True)
    def pinceau(): touffe(m, 0, y + 10.4, -13, 3.2, 4.4, br_[1:], 3, rx=-10); m.cc(0, y + 10.8, -13, .9, 1.6, .9, "led_cyan", glow=True)
    m.chaine([(0, y - 1.4, -3.2), (0, y - 1.6, -6.8), (0, y + .8, -10), (0, y + 5, -12), (0, y + 10, -12.8)], [(1.3, 1.3), (1.1, 1.1), (.9, .9), (.8, .8), (.7, .7)], P, .3, None, QUEUE, 9, 0, .12, "x", dernier=pinceau)
