# ================================================================ les nageurs et les flotteurs
@espece
def lanterne_des_fonds(m):
    """Une lumière, puis des dents : mâchoire démesurée, ouïes à vif, côtes saillantes, nageoires sur rayons d'os."""
    ab = robe("#0b2028", "#12363f", "#1f5459", "#33797a", "#5fb09c", "#a8e8c8"); D_ = peau("strie", ab, axe=2, bande=(3, 5), trait=(5., 1.8), pente=.12); V_ = peau("chair", robe("#5a7a72", "#92b0a0", "#cfe0cc")); O = peau("os", robe("#6a7466", "#b3b79c", "#ece8cc")); Dn = peau("os", robe("#b9bf9c", "#f1efd0", "#fffff0"), clair=.7, creux=1.6); R_ = peau("chair", robe("#4a1226", "#9a2740", "#e0525a")); na = robe("#12363f", "#23787c", "#4fd0b8", "#c8fff0"); Lu = peau("lueur", robe("#1a9ab0", "#50f0ff", "#e0ffff"))
    def flanc(i, L, w, h_):
        m.b((-w * .3, h_ / 2 - .4, .2), (w * .3, h_ / 2 + .9, L - .2), avec(D_, clair=.4)); m.b((-w * .38, -h_ / 2 - .3, 0), (w * .38, -h_ / 2 + 1.2, L), V_)
        for q in (1, -1):
            if i in (1, 2): [m.b((q * (w / 2 - .2), -h_ * .34, .5 + k_ * 1.6), (q * (w / 2 + .45), h_ * .22, 1.2 + k_ * 1.6), O) for k_ in range(3)]
            for k_ in range(3): e = .4 + .6 * bruit(i * 5 + k_, 2, 7); m.cc(q * (w / 2 + .15), h_ * .30 + .3 * (k_ % 2), L * (.18 + .3 * k_), .3, e, e, "led_cyan", glow=True)
    m.chaine([(0, 5.6, 7), (0, 5.8, 2.6), (0, 5.4, -2.6), (0, 5, -7.4), (0, 4.8, -11)], [(9, 10.4), (9.4, 11), (7.2, 8.4), (4.4, 5.4), (2.4, 3.2)], D_, .6, flanc)
    for q in (1, -1):                                                                   # ouïes
        for k_ in range(4): m.b((q * 4.4, 2.2 + k_ * .1, 5.6 - k_ * 1.1), (q * (5.4 - k_ * .1), 8.4 - k_ * .3, 6.3 - k_ * 1.1), R_ if k_ % 2 == 0 else D_)
    with m.g(TETE, (0, 6, 6), .4):
        m.b((-4.8, 5.4, 6), (4.8, 11, 11), D_); m.b((-4.2, 5.4, 10.6), (4.2, 10, 14.4), D_); m.b((-3.2, 5.4, 14), (3.2, 8.6, 16.6), D_); m.b((-3.4, 10.4, 6.4), (3.4, 12.2, 10.6), avec(D_, clair=.4)); m.b((-1.2, 9.6, 10), (1.2, 10.9, 15), avec(D_, clair=.6)); m.b((-4, 4.6, 7), (4, 5.6, 15.8), R_); m.b((-2.6, 2.4, 5.6), (2.6, 8, 8), R_)
        for x, z, h_ in ((-3.2, 8, 2.4), (3.2, 8, 2.4), (-2.6, 12, 1.8), (2.6, 12, 1.8), (0, 15.4, 1.6)): m.pointe(x, 10.6 if z < 11 else 9.4 if z < 15 else 8.2, z, h_, .9, O, 2, rx=-34)
        for q in (1, -1):
            m.b((q * 4.6, 7, 9.4), (q * 5.4, 10.2, 12.8), D_); m.b((q * 5.2, 7.5, 9.9), (q * 5.55, 9.7, 12.3), "n"); m.b((q * 5.4, 7.9, 10.4), (q * 5.75, 9.4, 11.9), "led_cyan", glow=True); m.b((q * 5.6, 8.2, 10.9), (q * 5.9, 9.1, 11.4), "n"); m.b((q * 4.4, 9.8, 9), (q * 5.9, 10.8, 13.2), avec(D_, clair=.5))
            for i in range(8): t = i / 7; L = (1.4 + 2.4 * bruit(i, 3, 5)); m.b((q * (4.5 - t * 1.6) - .3, 5.6 - L, 8 + t * 7.8), (q * (4.5 - t * 1.6) + .3, 5.7, 8.6 + t * 7.8), Dn)
        for i in range(4): x = -2.1 + i * 1.4; L = 2.2 + 1.6 * bruit(i, 9, 5); m.b((x - .32, 5.6 - L, 16.2), (x + .32, 5.7, 16.8), Dn)
        with m.g(GUEULE, (0, 4, 6.6), 15):
            with m.at(0, 3.6, 6.8, rx=27):
                m.b((-5, -2.6, 0), (5, .4, 5), D_); m.b((-4.4, -2.4, 4.6), (4.4, .2, 9.4), D_); m.b((-3.2, -1.8, 9), (3.2, .2, 11.2), D_); m.b((-3.8, .2, .8), (3.8, .7, 9.6), R_); m.b((-1.6, .6, 1), (1.6, 1.5, 8), avec(R_, clair=1)); m.b((-4.2, -3.2, .6), (4.2, -2.4, 7), V_)
                for q in (1, -1): [m.b((q * (4.5 - t * 1.5) - .32, .2, 1.6 + t * 8.6), (q * (4.5 - t * 1.5) + .32, .4 + 1.6 + 3 * bruit(int(t * 9), 6, 5), 2.2 + t * 8.6), Dn) for t in (0, .14, .28, .42, .56, .7, .86, 1)]
                for i in range(3): x = -1.8 + i * 1.8; m.b((x - .36, 0, 10.6), (x + .36, 3 + 1.6 * bruit(i, 4, 8), 11.3), Dn)
                for x, z in ((-2, 3), (1.6, 5), (0, 8)): m.tentacule((x, -3, z), (0, -1, -.3), 3, 4.4, (.5, .25), D_, ONDE, 9, x * .1, (0, .05, -.1), lambda: m.cc(0, 0, .1, .5, .5, .5, "led_cyan", glow=True))
        def leurre(): m.cc(0, 0, 1.2, 2.6, 2.6, 2.6, Lu); m.cc(0, 0, 1.2, 3.3, 3.3, 2, peau("gelee", robe("#7af0ff", "#e8ffff"), alpha=.35)); [m.plan(((-.9, 0, 2.2), (.9, 0, 2.2), (.9, 0, 5), (-.9, 0, 5)) if k_ else ((0, -.9, 2.2), (0, .9, 2.2), (0, .9, 5), (0, -.9, 5)), im_flamme(m.px(1.8), m.px(2.8), robe("#e0ffff", "#50f0ff", "#1a9ab0"), k_), True) for k_ in (0, 1)]
        m.tentacule((0, 11.6, 9), (0, 1, .25), 7, 15, (1.1, .5), D_, ONDE, 5, 0, (0, -.17, .22), leurre, .06)
    m.crete([(0, 11.4, 4.4), (0, 11.4, 1.8), (0, 10.8, -.8), (0, 9.8, -3.4), (0, 8.4, -6), (0, 7.2, -8.6)], lambda t: 6.4 - 3.2 * t, O, lambda w, h_, s_: im_nageoire(w, h_, na, s_, 1, .55, None, "plein"), .7, -26)
    for q in (1, -1):
        with m.g(AILE, (q * 4.4, 3.6, 1.4), 20 * q, .2, "y"):
            e_ = (q * 4.2, 3.8, 1.6); d = [(q * 11.4, 6, .6), (q * 12.4, 3.4, -1.6), (q * 11.4, .8, -3.6), (q * 8.6, -.8, -5)]
            for f_ in d: m.chaine([e_, tuple(np.multiply(np.add(e_, f_), .5) + np.array((0, .4, .5))), f_], [(.8, .8), (.55, .55), (.3, .3)], O, .15)
            for a, b in zip(d, d[1:]): k_ = lambda p_, t: tuple(np.add(e_, np.multiply(np.subtract(p_, e_), t))); m.plan((k_(b, .08), k_(a, .08), k_(a, .96), k_(b, .96)), im_nageoire(m.px(3), m.px(7.6), na, int(a[1] * 9), 1, .3, None, "plein"))
    with m.g(QUEUE, (0, 5, -10.4), 18, 0, "y"):
        for i, (dy, dz) in enumerate(((7.4, -6), (5, -9), (1.6, -10.4), (-2, -9.6), (-5, -6.6))):
            f_ = (0, 5 + dy, -10.4 + dz); m.chaine([(0, 5, -10.6), tuple(np.multiply(np.add((0, 5, -10.6), f_), .5)), f_], [(.9, .9), (.6, .6), (.3, .3)], O, .15)
            if i: k_ = lambda p_, t: tuple(np.add((0, 5, -10.6), np.multiply(np.subtract(p_, (0, 5, -10.6)), t))); m.plan((k_(f_, .06), k_(pr, .06), k_(pr, .97), k_(f_, .97)), im_nageoire(m.px(3.4), m.px(9), na, 40 + i, 1, .28, None, "plein"))
            pr = f_
    m.crete([(0, .8, -1.6), (0, 1.8, -4), (0, 2.6, -6.6)], 3, O, None, .6, 200)

@espece
def glisseur_vert(m):
    """Anguille-feuille des tapis d'algues : corps plat, voiles de feuillage qui ondulent, mousse et nénuphars sur le dos."""
    ve = robe("#e6f6b0", "#b4dc74", "#76b850", "#458a42", "#28603a", "#16402e"); P = peau("poil", ve, meche=(1.6, 3.6), points=(("#f6ffb0", .02),)); V_ = peau("ecaille", robe("#c8dc94", "#eef6c4", "#fbffe6"), taille=(3, 2)); fe = robe("#1c4a30", "#3a8a3e", "#86cc50", "#e0f890"); feu = robe("#6a3a24", "#b8683a", "#e8b454", "#fbf0a0"); O = peau("os", robe("#4a6a3a", "#9ab862", "#e4f0a8")); n = 10
    pts = [(1.0 * math.sin(i * .8), 2.6 + .3 * math.sin(i * .9), 11 - i * 3.3) for i in range(n + 1)]; sec = [(7, 4), (8.6, 4.8), (8.8, 4.8), (8.2, 4.4), (7.4, 4), (6.4, 3.6), (5.4, 3.2), (4.4, 2.8), (3.4, 2.4), (2.4, 2), (1.4, 1.4)]
    def feuille(i, L, w, h_):
        m.b((-w * .42, -h_ / 2 - .25, 0), (w * .42, -h_ / 2 + .6, L), V_); m.b((-w * .28, h_ / 2 - .3, .3), (w * .28, h_ / 2 + .7, L - .3), avec(P, clair=-.3), gy=(-h_, h_ / 2 + .8))
        for q in (1, -1):
            La = (6.4, 8, 8.4, 7.8, 7, 6, 5, 4, 3, 2.2)[i]
            with m.g(ONDE, (q * w * .44, 0, L * .5), 13 * q, i * .10, "z"): m.plan(((q * w * .42, .1, -.6), (q * w * .42, .1, L + .6), (q * (w * .42 + La), -.4, L + 1.6), (q * (w * .42 + La), -.4, -.2)), im_nageoire(m.px(L + 1.6), m.px(La), fe if i % 3 else feu, 7 * i + (q > 0), 3, .42, robe("#c8e878", "#f4ffc0"), "voile")); m.plan(((q * w * .3, h_ * .34, .4), (q * w * .3, h_ * .34, L - .2), (q * (w * .3 + La * .5), h_ * .34 + 2, L + .4), (q * (w * .3 + La * .5), h_ * .34 + 2, -.2)), im_nageoire(m.px(L), m.px(La * .55), fe, 60 + i * 2 + (q > 0), 2, .4, None, "feuille"))
        if i in (1, 3, 4, 6): m.croix(.6 * (-1) ** i, h_ / 2 + .4, L * .4, 2.6, 3 + (i % 2), lambda k_, i=i: im_frange(m.px(2.6), m.px(3 + (i % 2)), ve[::-1], i * 9 + k_, .3, 1).transpose(Image.FLIP_TOP_BOTTOM))
        if i in (2, 5): m.b((-1.8, h_ / 2 + 1, L * .1), (1.8, h_ / 2 + 1.35, L * .1 + 3.4), peau("ecaille", robe("#2f6a34", "#5aa84a", "#a4dc6c"), taille=(4, 4))); m.cc(.4, h_ / 2 + 1.8, L * .1 + 1.6, 1, .9, 1, peau("chair", robe("#f0a0c0", "#ffe0ec"))); m.cc(.4, h_ / 2 + 2.3, L * .1 + 1.6, .5, .3, .5, "led_amber", glow=True)
    m.chaine(pts[:4], sec[:4], P, .6, feuille)
    m.chaine(pts[3:], sec[3:], P, .6, lambda i, L, w, h_: feuille(i + 3, L, w, h_), QUEUE, 6.5, 0, .10, "y", crois=1.05, dernier=lambda: [m.plan((pts[-1], tuple(np.add(pts[-1], (0, s_ * .8, -.6))), tuple(np.add(pts[-1], (0, s_ * 5, -7.6))), tuple(np.add(pts[-1], (0, s_ * .6, -9.4)))), im_nageoire(m.px(4), m.px(8), fe, 90 + s_, 3, .4, robe("#c8e878", "#f4ffc0"), "plein")) for s_ in (1, -1)])
    with m.g(TETE, (0, 2.6, 10.6), .5):
        m.b((-4.4, .8, 10.6), (4.4, 4.8, 15), P); m.b((-3.6, 1, 14.6), (3.6, 4, 18), P); m.b((-2.4, 1.2, 17.6), (2.4, 3.2, 19.4), P); m.b((-3.6, .5, 11), (3.6, 1.2, 18.4), V_); m.b((-3.8, 1.15, 13), (3.8, 1.4, 19.5), "n"); m.b((-2.8, 4.4, 11), (2.8, 5.6, 14.4), P, gy=(0, 6))
        for q in (1, -1):
            m.b((q * 1.9, 4.6, 12.4), (q * 3.8, 6.6, 14.6), P, gy=(1, 7)); m.b((q * 3.7, 5, 12.8), (q * 4, 6.2, 14.2), "led_lime", glow=True); m.b((q * 3.85, 5.1, 13.3), (q * 4.12, 6.1, 13.7), "n"); m.cc(q * 1, 3.5, 18.6, .5, .3, .5, "n")
            with m.g(ONDE, (q * 2.4, 5, 11.6), 7, .2 if q > 0 else 0, "x"): m.chaine([(q * 2.2, 5.4, 11.8), (q * 3.6, 8.4, 10.6), (q * 3.4, 11, 8.4)], [(1, 1), (.7, .7), (.4, .4)], O, .2); [m.plan((tuple(p_), tuple(np.add(p_, (q * .2, 1, -.8))), tuple(np.add(p_, (q * l_, 3, -1.6))), tuple(np.add(p_, (q * l_, 1, .2)))), im_nageoire(m.px(1.6), m.px(l_ * 1.1), fe, int(l_ * 9), 2, .35, None, "feuille")) for p_, l_ in (((q * 3.2, 7.4, 11), 4), ((q * 3.7, 9.4, 9.8), 3.2), ((q * 2.8, 6.4, 11.4), 3))]
            m.tentacule((q * 2.6, 1.4, 18), (q * .8, -.2, .6), 4, 6.4, (.5, .25), O, ONDE, 8, .1, (q * .05, .10, -.12))

@espece
def nageur_des_dunes(m):
    """Requin des sables : bouclier en pelle, plaques qui se chevauchent, lame dorsale ébréchée, fossettes qui sentent les vibrations."""
    sa = robe("#fdf3d6", "#f6dfac", "#e9bf80", "#cc965a", "#a06f42", "#744d32"); E_ = peau("ecaille", sa, taille=(4, 3), taches=(("#7a4c30", .64, 4.),)); Pl = peau("roche", robe("#f3d6a0", "#e0b476", "#c08c52", "#93673f"), bloc=(6, 5)); V_ = peau("ecaille", robe("#f0dcae", "#fdf2d2", "#ffffff"), taille=(4, 2)); O = peau("os", robe("#6e5238", "#c9a878", "#f6e6be")); lame = robe("#5a3b28", "#8a5e3a", "#c9935a", "#f0cf94")
    def dos(i, L, w, h_):
        m.b((-w * .44, -h_ / 2 - .5, 0), (w * .44, -h_ / 2 + 1.4, L), V_)
        for k_ in range(2):                                                              # plaques imbriquées
            with m.at(0, h_ / 2 - .2, L * (.02 + .5 * k_), rx=-9): m.b((-w * .42, -.3, 0), (w * .42, 1, L * .56), Pl); m.b((-w * .20, .8, .3), (w * .20, 1.7, L * .5), Pl)
            for q in (1, -1):
                with m.at(q * w * .46, h_ * .24, L * (.04 + .5 * k_), rz=-q * 52, ry=q * 5): m.b((-1.7, -.4, 0), (1.7, .6, L * .52), Pl)
    m.chaine([(0, 5, 9.6), (0, 5.6, 4.4), (0, 5.8, -1.4), (0, 5.4, -7)], [(9.4, 6.6), (11.4, 8.8), (11, 9.2), (7.6, 7)], E_, .7, dos)
    for q in (1, -1): [m.b((q * 5.3, 3.6, 5.4 - k_ * 1.3), (q * 5.9, 7.6, 5.9 - k_ * 1.3), "n") for k_ in range(4)]
    # lame dorsale : gradins ébréchés, arrière en dentelle
    for i, (h0, h1, z0, z1, e) in enumerate(((0, 3.4, -5, 3.6, 2), (3, 6.4, -5, 2, 1.5), (6, 9.2, -5.2, .2, 1.1), (8.8, 11.6, -5.6, -1.8, .8), (11.2, 13.4, -6, -3.6, .5))): m.b((-e / 2, 9.8 + h0, z0), (e / 2, 9.8 + h1, z1), avec(Pl, clair=.2 * i)); m.b((-e / 2 - .15, 9.8 + h0 + .4, z1 - .6), (e / 2 + .15, 9.8 + h1 - .2, z1 + .3), O)
    m.plan(((0, 9.6, -9.4), (0, 9.6, -4.8), (0, 23, -5.8), (0, 23, -10.4)), im_nageoire(m.px(4.6), m.px(13.4), lame, 4, 2, .5, None, "plein", .10).transpose(Image.FLIP_LEFT_RIGHT))
    with m.g(TETE, (0, 5, 9), .35):
        m.b((-5.4, 2.4, 9.4), (5.4, 8.4, 14), E_); m.b((-6.6, 3, 12), (6.6, 6.6, 17.4), Pl); m.b((-5.6, 3.2, 17), (5.6, 5.8, 20.4), Pl); m.b((-3.8, 3.4, 20), (3.8, 5, 22.4), Pl); m.b((-4, 7.6, 9.6), (4, 9.6, 13.6), Pl); m.b((-1.4, 6.2, 13), (1.4, 7.6, 20), avec(Pl, clair=.4)); m.b((-5.8, 2.4, 11), (5.8, 3.4, 19.6), V_)
        for q in (1, -1):
            m.b((q * 6.2, 3.4, 11.4), (q * 8.2, 6, 15), Pl); m.b((q * 7.9, 3.6, 12), (q * 9.2, 5.2, 14), O)
            for k_ in range(4): m.cc(q * (3.4 + .0 * k_), 6.7 - k_ * .36, 13.6 + k_ * 1.9, 1, .3, 1, "n"); m.cc(q * 3.4, 6.78 - k_ * .36, 13.6 + k_ * 1.9, .5, .34, .5, "led_amber", glow=True)
        with m.g(GUEULE, (0, 2.6, 11), 11):
            with m.at(0, 2.4, 11, rx=7): m.b((-4.6, -1.8, 0), (4.6, 0, 6), V_); m.b((-3.6, -1.5, 5.6), (3.6, 0, 8.6), V_); [m.dents(q * 4.2, 1, q * 3, 8.2, 0, 8, 1.3, O, True, .5) for q in (1, -1)]
        for q in (1, -1): m.dents(q * 4.8, 12.4, q * 3.6, 19.4, 2.5, 8, 1.3, O, ep=.5)
        for x in (-2.4, 0, 2.4): m.plan(((x - 1, -1.2, 21), (x + 1, -1.2, 21), (x + 1, 3.5, 21.6), (x - 1, 3.5, 21.6)), im_frange(m.px(2), m.px(4.7), robe("#fbeecb", "#deb06c", "#875a34"), int(x * 5) + 20, .4, 1))
    xs = (4.6, 6.8, 9, 11, 12.8, 14.4)
    for q in (1, -1): m.fermer(m.voilure(q, [(a, b, 5.4 - (a - 4) * .55, -1.4 - (a - 4) * .72) for a, b in zip(xs, xs[1:])], 3.8, lambda t: 2.2 * (1.15 - t), E_, (9,), 14, sa[1:5], 2.4, chute=lambda x: -.16 * (x - 4), nerf=lambda i, x0, x1, za, zb, y0, e: m.b((min(q * x0, q * x1), y0 - e * .7, za - 1.4), (max(q * x0, q * x1), y0 + e * .7, za + .5), Pl)))
    pq = [(0, 5.4, -6.6), (0, 5.2, -10.6), (0, 5.2, -14.4), (0, 5.4, -17.8)]
    def caudale():
        for dy, h0, h1, z0, z1 in ((1, 0, 4, -21, -17), (1, 3.4, 7.4, -23, -19), (1, 7, 10, -24.6, -21.4), (-1, 0, 3, -20.6, -17), (-1, 2.6, 5, -22, -19)): m.b((-.7 + h0 * .04, 5.4 + min(dy * h0, dy * h1), z0), (.7 - h0 * .04, 5.4 + max(dy * h0, dy * h1), z1), Pl)
        m.plan(((0, .6, -26), (0, .6, -20.4), (0, 15.6, -23.6), (0, 15.6, -28)), im_nageoire(m.px(5), m.px(15), lame, 9, 4, .45, None, "plein").transpose(Image.FLIP_LEFT_RIGHT))
    m.chaine(pq, [(7, 6.6), (5, 5), (3.4, 3.6), (2, 2.4)], E_, .6, dos, QUEUE, 8, 0, .12, "y", dernier=caudale)

def ombrelle(m, y0, R, etages, pe, coeur=None):
    """Cloche en gradins : chaque étage est une croix épaisse de trois caissons."""
    y = y0
    for r_, h_ in etages:
        r = R * r_
        for w, d in ((r * 2, r * 1.2), (r * 1.2, r * 2)): m.b((-w / 2, y, -d / 2), (w / 2, y + h_, d / 2), pe, skip=("down",))
        m.b((-r * .84, y + h_ * .04, -r * .84), (r * .84, y + h_ * .96, r * .84), pe, skip=("down",)); y += h_
    return y
@espece
def meduse_lanterne(m):
    """Cloche de lumière : ombrelle translucide en gradins, méridiens luisants, dentelle, bras en volants et tentacules à crochets."""
    ge = peau("gelee", robe("#3a9ae0", "#5ad8ff", "#b8f8ff", "#ffffff"), alpha=.40, creux=0, clair=.7); Lu = peau("lueur", robe("#1f9ae0", "#5fe6ff", "#d8ffff", "#ffffff")); Lv = peau("lueur", robe("#5a3ad0", "#9a7aff", "#e0d0ff")); dn = robe("#e8ffff", "#6ae8ff", "#2a9ae0", "#5a4ad8"); vo = robe("#ffffff", "#b8f4ff", "#66c8f8", "#7a6af0"); T_ = peau("chair", robe("#2a78b8", "#5ad0f0", "#d0ffff"), creux=1.2); y = 13
    with m.g(SOUFFLE, (0, y, 0), .09):
        m.cc(0, y + 4.6, 0, 7.4, 4.4, 5, Lu); m.cc(0, y + 4.6, 0, 5, 4.4, 7.4, Lu); m.cc(0, y + 7, 0, 4.4, 2.4, 4.4, Lu); m.cc(0, y + 1.9, 0, 9.4, 1.4, 6, Lv); m.cc(0, y + 1.9, 0, 6, 1.4, 9.4, Lv)
        for a in range(4):
            with m.at(0, y + 4, 0, ry=a * 90 + 45): m.b((-1, -1.4, 2.4), (1, 1.6, 4.2), Lv)
        ombrelle(m, y, 7.8, ((1, 2.2), (1.04, 2), (.94, 2), (.76, 1.8), (.5, 1.5), (.24, 1)), ge)
        for i in range(8):                                                               # méridiens
            with m.at(0, y, 0, ry=i * 45): [m.b((-.3, h0, r0), (.3, h1, r0 + .35), "led_cyan", glow=True) for h0, h1, r0 in ((.2, 2, 7.9 if i % 2 == 0 else 6.6), (2.1, 4, 8.2 if i % 2 == 0 else 6.9), (4.1, 5.8, 7.4 if i % 2 == 0 else 6.2), (5.9, 7.4, 6 if i % 2 == 0 else 5))]
        for i in range(8):                                                               # dentelle du bord
            with m.at(0, y + .6, 0, ry=i * 45): R_ = 7.7 if i % 2 == 0 else 6.7; w = 4.6 if i % 2 == 0 else 5.2; m.plan(((-w / 2, -3.4, R_ + .8), (w / 2, -3.4, R_ + .8), (w / 2, 0, R_), (-w / 2, 0, R_)), im_frange(m.px(w), m.px(3.4), dn, i, .35, 2), True)
        m.pointe(0, y + 10, 0, 2.2, 1.2, Lu, 2)
    for i in range(4):                                                                   # bras buccaux en volants
        a = i * math.pi / 2 + .4; x, z = math.cos(a) * 1.8, math.sin(a) * 1.8
        with m.g(TENT, (x, y, z), 7, i * .25):
            for k_ in range(3):
                w = 3.4 - k_ * .7; yb = y - k_ * 3.8; x_, z_ = x * (1 + k_ * .3), z * (1 + k_ * .3)
                m.croix(x_, yb - 4.4, z_, w, 4.9, lambda j, k_=k_, w=w, i=i: im_nageoire(m.px(w), m.px(4.9), vo[::-1], i * 7 + k_ * 3 + j, 3, .3, None, "plein", .10), n=2, ry=i * 37 + k_ * 30)
    for i in range(10):
        a = i * 2 * math.pi / 10; r = 6.4 if i % 2 else 5.4; L = 11 + 5 * bruit(i, 2, 3)
        m.tentacule((math.cos(a) * r, y + .4, math.sin(a) * r), (math.cos(a) * .18, -1, math.sin(a) * .18), 5, L, (.95, .4), T_, TENT, 7, i / 10, (math.cos(a) * -.03, 0, math.sin(a) * -.03), lambda i=i: m.plan(((-2.4, 0, -.2), (2.4, 0, -.2), (2.4, 0, 6.6), (-2.4, 0, 6.6)), im_crochet(m.px(4.8) | 1, m.px(6.8), robe("#5ad0f0", "#ffffff"), i, 1), True), .06, 1.1, (math.cos(a), 0, math.sin(a)), lambda k_, L_, w, h_: m.cc(0, 0, L_ * .8, w + .35, h_ + .35, .5, "led_cyan" if k_ % 2 else "led_white", glow=True))

@espece
def nageuse_de_gaz(m):
    """Vessie d'hydrogène voilée de lavande, crête en éventail, grappe de polypes et longs filets perlés qui traînent dessous."""
    ge = peau("gelee", robe("#7a8af0", "#b0c0ff", "#e4eaff", "#ffffff"), alpha=.36, creux=0, clair=.6); gr = peau("gelee", robe("#d070c8", "#f8b0e8", "#ffe8fa"), alpha=.55, creux=.7); Lu = peau("lueur", robe("#8a9aff", "#d0dcff", "#ffffff")); cr = robe("#6a5ad0", "#b07ae8", "#ff9ad8", "#ffe0f0"); Z = peau("chair", robe("#3a2f8a", "#6a5ad8", "#a89aff")); Zr = peau("chair", robe("#8a2f78", "#d860b0", "#ffb0dc")); fi = peau("chair", robe("#4a4ab8", "#8a9af0", "#d8e0ff")); y = 14
    with m.g(SOUFFLE, (0, y + 2, 0), .06):
        for w, h0, h1, z0, z1 in ((9.4, 0, 3, -10, 9), (11.4, 1.4, 6, -11.4, 9.6), (10.4, 4.6, 9, -10, 7.6), (7.6, 7.8, 11.4, -8, 5), (4, 10.4, 12.8, -5.6, 2)): m.b((-w / 2, y + h0, z0), (w / 2, y + h1, z1), ge)
        m.b((-2.4, y + 3.4, 8.6), (2.4, y + 7, 13), ge); m.b((-1.4, y + 5, 12.4), (1.4, y + 7.2, 15.4), ge)
        for x, h_, z, r in ((0, 5, -1, 5.4), (1.6, 7.6, -5, 3.2), (-1.8, 4, 4.4, 3), (.6, 3.6, -8, 2.6), (-1.2, 8.4, 0, 2.4)): m.cc(x, y + h_, z, r, r * .9, r, gr); m.cc(x, y + h_, z, r * .5, r * .5, r * .5, Lu)
        for i in range(7): z = 6 - i * 2.6; w = 11.5 if -10 < z < 8 else 9; m.b((-w / 2 - .12, y + 1.6, z), (w / 2 + .12, y + 6, z + .4), "led_violet" if i % 2 else "led_white", faces=("east", "west"), glow=True)
        im = lambda w, h_, s_: im_nageoire(w, h_, cr, s_, 2, .4, robe("#d8c8ff", "#ffffff"), "plein")
        P_ = [(0, y + 10.6 + 2.2 * math.sin(math.pi * min(1, .1 + i / 7)), 5 - i * 2.2) for i in range(8)]; H_ = [3, 5.4, 7.2, 8, 7.6, 6.4, 4.6, 2.6]
        for i in range(7): a, b = P_[i], P_[i + 1]; m.plan((b, a, (0, a[1] + H_[i], a[2] - .8 - i * .2), (0, b[1] + H_[i + 1], b[2] - 1 - i * .2)), im(m.px(2.4), m.px((H_[i] + H_[i + 1]) / 2), i))
        for q in (1, -1):
            with m.g(ONDE, (q * 5.4, y + 3, 0), 9 * q, .2, "z"): [m.plan(((q * 5.4, y + 3, z0 - 3), (q * 5.4, y + 3, z0), (q * (5.4 + L), y + 1.4, z0 + .8), (q * (5.4 + L), y + 1.4, z0 - 3.4)), im_nageoire(m.px(3.4), m.px(L), cr, 20 + i + 4 * (q > 0), 2, .4, None, "plein")) for i, (z0, L) in enumerate(((5.4, 4.6), (2.4, 6), (-.6, 6.6), (-3.6, 5.6), (-6.6, 4)))]
    for i in range(22):                                                                  # polypes en grappe
        z = 6.6 - (i % 11) * 1.35; x = (bruit(i, 1, 8) - .5) * 6.4; h_ = 1.6 + 2.8 * bruit(i, 2, 8); e = 1.1 + 1 * bruit(i, 3, 8)
        with m.g(ONDE, (x, y + .4, z), 6, i / 22): m.b((x - e / 2, y - h_, z - e / 2), (x + e / 2, y + .6, z + e / 2), Z if i % 3 else Zr); m.cc(x, y - h_ - .3, z, e * .7, .7, e * .7, "led_magenta" if i % 3 == 0 else fi, glow=i % 3 == 0)
    for i in range(11):
        x, z = (bruit(i, 5, 2) - .5) * 6, 6 - i * 1.4; L = 11 + 8 * bruit(i, 6, 2) if i not in (4, 7) else 21
        m.tentacule((x, y - 1, z), (x * .05, -1, -.10), 6, L, (.7, .35), fi, TENT, 5, i / 11, (0, 0, -.02), lambda i=i: m.plan(((-1.8, 0, -.2), (1.8, 0, -.2), (1.8, 0, 5), (-1.8, 0, 5)), im_crochet(m.px(3.6) | 1, m.px(5.2), robe("#b8a0ff", "#ffffff"), i, 1), True), .05, 1.05, (0, 0, 1), lambda k_, L_, w, h_, i=i: [m.cc(0, 0, L_ * t, 1.15 - k_ * .08, 1.15 - k_ * .08, .9, Zr if (k_ + int(t * 2)) % 2 else Z) for t in (.25, .7)])
    for q in (1, -1): m.cc(q * 2.5, y + 5.6, 11.4, .5, 1.2, 1.2, "n"); m.cc(q * 2.7, y + 5.8, 11.7, .4, .5, .5, "led_white", glow=True)

@espece
def larve_celeste(m):
    """Larve qui monte vers l'étoile : anneaux de braise, pétales de lumière, couronne de rayons, fils de soie derrière elle."""
    co = robe("#fff0d8", "#ffc79a", "#ff8f70", "#e0576a", "#9a3568", "#52245a"); P = peau("chair", co, points=(("#fff6d0", .02),)); An = peau("lueur", robe("#e05a20", "#ffb040", "#fff0b0")); O = peau("os", robe("#8a3a48", "#ffb88a", "#fff2d0")); pe = robe("#ff6a50", "#ffa04a", "#ffe07a", "#fffbe0"); so = robe("#ffffff", "#ffe6c0", "#ff9a70")
    pts = [(0, 3, -2.4), (0, 5, -4), (0, 8, -4.2), (0, 11.4, -2.6), (0, 14.6, -.6), (0, 18, .4), (0, 21.4, .6)]; sec = [(2.4, 2.4), (4.4, 4), (6.2, 5.6), (7.2, 6.6), (7, 6.6), (6, 5.8), (5, 5)]
    def anneau(i, L, w, h_):
        m.b((-w / 2 - .5, -h_ / 2 - .5, L * .62), (w / 2 + .5, h_ / 2 + .5, L * .98), avec(P, clair=.4)); m.b((-w / 2 - .14, -h_ / 2 - .14, L * .42), (w / 2 + .14, h_ / 2 + .14, L * .60), An)
        for q in (1, -1):
            La = (3.4, 6, 8, 9, 7.6, 5.4)[i]
            with m.g(ONDE, (q * w * .45, 0, L * .5), 9 * q, i * .10, "y"): m.plan(((q * w * .46, -h_ * .34, L * .4), (q * w * .46, h_ * .34, L * .4), (q * (w * .46 + La), h_ * .5, L * .4 + La * .45), (q * (w * .46 + La), -h_ * .4, L * .4 + La * .45)), im_nageoire(m.px(h_ * .9), m.px(La), pe, i * 5 + (q > 0), 3, .4, robe("#ffd890", "#ffffff"), "voile"), True)
        if 0 < i < 5: [m.griffe(q * w * .24, -h_ / 2, L * .4, 1.7, O, .9, rx=80) for q in (1, -1)]
    # « haut » du tronçon : le dos, vers l'arrière ; la larve se tient debout
    m.chaine(pts, sec, P, .5, anneau, QUEUE, 2.6, 0, .08, "x", haut=(0, 0, -1), crois=1.02)
    with m.g(TETE, (0, 21, .8), .8):
        m.b((-3, 20.4, -2.2), (3, 26, 3.6), P); m.b((-2.2, 21.2, 3.2), (2.2, 24.6, 5), P); m.b((-2.4, 25.6, -1.6), (2.4, 27.2, 2.6), avec(P, clair=.4)); m.b((-1.2, 20.8, 3.6), (1.2, 21.8, 5.4), O)
        for q in (1, -1):
            for x, h_, z, e in ((1.5, 24.2, 4.9, 1.2), (2.9, 24.8, 2.4, 1), (2.6, 22.8, 4, .7)): m.cc(q * x, h_, z, e, e, e * .7, "n"); m.cc(q * x + q * .05, h_ + .1, z + e * .26, e * .5, e * .5, e * .4, "led_white", glow=True)
            m.griffe(q * 1.2, 21.2, 4.6, 2.4, O, .8, ry=-q * 22, rx=20)
        for i in range(12):                                                              # couronne de rayons
            a = i * 30; L = 7.4 if i % 2 == 0 else 4.6
            with m.g(ONDE, (0, 24, -1), 2.4, i / 12, "z"):
                with m.at(0, 24, -1.4, rz=a): m.b((-.45, 4, -.45), (.45, 4 + L * .6, .45), An, gy=(4 + L, 2)); m.b((-.25, 4 + L * .55, -.25), (.25, 4 + L, .25), "led_white", glow=True)
        for i in range(10):
            with m.at(0, 24, -1.4, rz=i * 36): m.b((-1.35, 3.9, -.5), (1.35, 4.5, .5), O)
    for i in range(7):                                                                   # soie
        x = (i - 3) * .7; m.tentacule((x, 3, -2.4), (x * .10, -1, -.5), 4, 8 + 5 * bruit(i, 3, 6), (.4, .2), peau("chair", so[::-1]), TENT, 9, i / 7, (0, .04, -.05), lambda i=i: m.plan(((-.8, 0, 0), (.8, 0, 0), (.8, 0, 3), (-.8, 0, 3)), im_flamme(m.px(1.6), m.px(3), robe("#fffbe0", "#ffb040", "#e05a20"), i), True))
