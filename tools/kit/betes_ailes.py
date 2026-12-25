# ================================================================ les volants
def lames(xs, avant, arriere): return [(a, b, avant((a + b) / 2), arriere((a + b) / 2)) for a, b in zip(xs, xs[1:])]
@espece
def raie_des_neiges(m):
    """Raie de fourrure blanche : ailes qui ondulent par tronçons, frange de poudreuse, aiguilles de glace sur l'échine."""
    n_ = robe("#ffffff", "#ffffff", "#eef7ff", "#d5e9ff", "#aecdf2", "#7ea7dc", "#5a80bd"); P = peau("poil", n_, meche=(1.6, 4.4), creux=2.2, points=(("#bff2ff", .012),)); Pb = peau("poil", robe("#ffffff", "#eef6ff", "#d3e4f6"), creux=1.8); X_ = peau("gelee", robe("#6fc8ff", "#b8ecff", "#ffffff"), alpha=.8, creux=.8, clair=.6); O = peau("os", robe("#7a94b8", "#c3d6ea", "#f4fbff"))
    m.chaine([(0, 2.2, 9.6), (0, 2.8, 4.6), (0, 2.6, -2), (0, 2.2, -7.4), (0, 2, -11)], [(6, 3.2), (8, 4.6), (7.6, 4.4), (5, 3.2), (2.6, 2.2)], P, .6, lambda i, L, w, h_: (m.b((-w * .34, h_ / 2 - .4, .2), (w * .34, h_ / 2 + .9, L - .2), avec(P, clair=-.3), gy=(-h_, h_ / 2 + 1)), m.b((-w * .4, -h_ / 2 - .3, 0), (w * .4, -h_ / 2 + .5, L), Pb)))
    xs = (2.6, 4.6, 6.6, 8.6, 10.4, 12.2, 14, 15.6, 17.2, 18.8); av = lambda x: 8.6 - .012 * x ** 2.1 * 2.2; ar = lambda x: -7.6 + 2.6 * math.sin(math.pi * min(1, x / 15)) - .9 * max(0, x - 11)
    for q in (1, -1):
        def nerf(i, x0, x1, za, zb, y0, e):
            m.b((min(q * x0, q * x1) - .1, y0 - e * .55, za - 1.4), (max(q * x0, q * x1) + .1, y0 + e * .62, za + .5), avec(P, clair=.5), gy=(y0 - 6, y0 + 4))          # bord d'attaque
            if i % 2 == 0: m.cc(q * (x0 + x1) / 2, y0 + e / 2 + .1, za - 2.6 - i * .2, .8, .3, .8, "led_cyan", glow=True)
        m.fermer(m.voilure(q, lames(xs, av, ar), 2.6, lambda t: 2.4 * (1 - t) + .55, P, (8.6, 14), 13, n_[:5], lambda t: 3.6 + 2.4 * math.sin(t * 3), chute=lambda x: -.012 * x * x * .6, nerf=nerf))
    for z, h_, e, rx in ((5, 3, 1.2, 8), (2.4, 4.4, 1.5, -6), (-.6, 4.8, 1.6, -18), (-3.6, 3.8, 1.3, -30), (-6.2, 2.8, 1.1, -40), (-8.6, 2, .9, -50)): m.cristal(0, 4.8 - max(0, -z - 2) * .22, z, h_, e, X_, rx=rx); m.cristal(1.2, 4.6 - max(0, -z - 2) * .22, z - 1, h_ * .55, e * .7, X_, rx=rx, rz=-28)
    with m.g(TETE, (0, 2.4, 9), .5):
        m.b((-3.4, .6, 8.6), (3.4, 4.4, 12.4), P); m.b((-2.8, 3.8, 8.8), (2.8, 5.2, 11.4), P, gy=(0, 5)); m.b((-2.9, .2, 9.4), (2.9, 1.1, 12.6), Pb); m.b((-2.6, 1.2, 12.3), (2.6, 2, 12.7), "n")
        for q in (1, -1):
            m.b((q * 3.2, 2, 9.4), (q * 4.2, 4, 11.4), P, gy=(0, 5)); m.b((q * 4.1, 2.5, 9.9), (q * 4.4, 3.6, 11), "led_cyan", glow=True); m.b((q * 4.25, 2.7, 10.3), (q * 4.5, 3.4, 10.7), "n")
            with m.g(ONDE, (q * 2.8, 2, 12), 7, .2 if q > 0 else 0, "x"): m.chaine([(q * 2.7, 2, 11.8), (q * 3.1, 1.4, 14.4), (q * 2.4, .6, 16.4)], [(1.4, 2.2), (1.1, 1.8), (.7, 1.2)], P, .3); m.frange((q * 3.4, 1, 14.6) if q > 0 else (q * 3.4, 1, 12), (q * 3.4, 1, 12) if q > 0 else (q * 3.4, 1, 14.6), 1.8, n_[:4])
    n = 8; pq = [(0, 2 + .25 * math.sin(i), -10.6 - i * 2.6) for i in range(n + 1)]
    def houppe():
        with m.at(*pq[-1]): m.croix(0, 0, .6, 5, 6.4, lambda i: im_frange(m.px(5), m.px(6.4), n_[:5], 80 + i, .3), rx=90) ; m.cristal(0, 0, -1, 4.2, 1.1, X_, rx=-90); m.cristal(.8, .2, -.6, 2.8, .8, X_, rx=-66, rz=-30); m.cristal(-.8, .2, -.6, 2.8, .8, X_, rx=-66, rz=30)
    m.chaine(pq, [(1.7 - i * .12,) * 2 for i in range(n + 1)], P, .3, lambda i, L, w, h_: m.cristal(0, h_ / 2, L * .5, 1.5, .6, X_, rx=24) if i % 2 else None, QUEUE, 6, 0, .09, "y", dernier=houppe)

@espece
def baleine_plate(m):
    """Géante des embruns : dos de cuir bleu nuit où pousse un récif, gorge plissée, fanons, balanes et points de lumière sur les flancs."""
    b_ = robe("#101d36", "#1b3253", "#2b4f78", "#3f749c", "#61a0bd", "#93cfd6"); D_ = peau("strie", b_, axe=2, bande=(4, 7), trait=(8., 2.4), pente=.1, sillon=.7); V_ = peau("strie", robe("#8fa6b0", "#c3d3d4", "#e9f0ea", "#fbfcf4"), axe=2, bande=(3, 4), trait=(9., 1.6), pente=.1); B_ = peau("os", robe("#8d8f8a", "#c8c8bc", "#efeee0"), pores=.3); F = peau("os", robe("#a8946a", "#dcca9a", "#f7ecc8"), axe=1); cor = robe("#7a2352", "#d0436a", "#ff8a72", "#ffd09a"); cob = robe("#2a2a78", "#5a55d0", "#a8a0ff"); alg = robe("#1f4a3a", "#2f7a52", "#6ab868", "#c0e888")
    G = (-3, 9)
    pts = [(0, 2.6, 17), (0, 3.4, 10), (0, 3.6, 2), (0, 3.2, -6), (0, 2.8, -12.6)]; sec = [(11, 5.6), (15, 8), (15.6, 8.6), (12, 7), (7.4, 4.8)]
    def flanc(i, L, w, h_):
        m.b((-w * .42, h_ / 2 - .5, .3), (w * .42, h_ / 2 + 1.1, L - .3), D_); m.b((-w * .2, h_ / 2 + .8, .6), (w * .2, h_ / 2 + 2, L - .6), avec(D_, clair=.3)); m.b((-w * .46, -h_ / 2 - .7, -.2), (w * .46, -h_ / 2 + 1.6, L + .2), V_)
        for q in (1, -1):
            m.b((q * (w / 2 - .4), -h_ * .3, .4), (q * (w / 2 + .7), h_ * .28, L - .4), D_)
            for k_ in range(4): e = .45 + .75 * bruit(i * 7 + k_, 3, 9); m.cc(q * (w / 2 + .66), h_ * .10 + (bruit(i, k_, 4) - .5) * 1.6, L * (.14 + k_ * .24), .24, e, e * 1.15, "led_cyan", glow=True)
    m.chaine(pts, sec, D_, .9, flanc)
    # tête : rostre plat, mâchoire portée par la gorge, fanons
    with m.g(TETE, (0, 3, 15), .25):
        m.b((-6.2, 2.4, 15.4), (6.2, 6, 22), D_); m.b((-5, 2.6, 21.4), (5, 5, 25), D_); m.b((-3.4, 2.8, 24.6), (3.4, 4.4, 26.6), D_); m.b((-4.6, 5.6, 15.6), (4.6, 7, 21), avec(D_, clair=.3)); m.b((-1.4, 6.6, 15.8), (1.4, 7.8, 24), avec(D_, clair=.5)); m.b((-.9, 7.6, 16.6), (-.1, 8, 18), "n"); m.b((.1, 7.6, 16.6), (.9, 8, 18), "n")
        for q in (1, -1):
            for i in range(15): t = i / 14; m.b((q * (5.7 - t * 2.6) - .12, -.6 + t * 1.2, 16 + t * 9.4), (q * (5.7 - t * 2.6) + .12, 2.7, 16.45 + t * 9.4), F)
            m.frange((q * 5.4, 2.4, 16) if q > 0 else (q * 3.2, 2.4, 25), (q * 3.2, 2.4, 25) if q > 0 else (q * 5.4, 2.4, 16), 3, robe("#efe2b8", "#c8b27c", "#8f7a4c"), .1, lt=1)
            m.b((q * 6, 2.4, 16.2), (q * 7, 4.6, 19), D_); m.b((q * 6.9, 2.8, 16.8), (q * 7.2, 3.9, 18.2), "n"); m.b((q * 7.05, 3.1, 17.2), (q * 7.35, 3.7, 17.9), "led_amber", glow=True); m.b((q * 6.6, 3.9, 16.4), (q * 7.4, 4.5, 18.6), avec(D_, clair=-.4))
        with m.g(GUEULE, (0, 0, 15), 5): m.b((-6.8, -2.6, 14.6), (6.8, -.4, 21), V_); m.b((-5.8, -2.2, 20.4), (5.8, -.3, 24.4), V_); m.b((-4, -1.8, 24), (4, -.4, 26.4), V_); [m.b((q * (6.4 - (z - 15) * .22) - .4, -1, z), (q * (6.4 - (z - 15) * .22) + .4, .3, z + 2.2), D_) for q in (1, -1) for z in (15, 17, 19, 21, 23)]
        for x, y1, z, e in ((3.4, 5.9, 20.6, 1.6), (4.6, 5.9, 18.6, 1.2), (-3.8, 4.9, 22.4, 1.5), (-2.4, 4.9, 23.6, 1.1), (2.2, 4.3, 25.6, 1.2), (-5.2, 5.9, 17, 1.4), (4.6, -1.6, 24.2, 1.1)): m.cc(x, y1 + e * .3, z, e, e * .9, e, B_); m.cc(x, y1 + e * .76, z, e * .5, .2, e * .5, "n")
    # récif du dos
    for i, (x, y1, z, w, h_, rx, rz) in enumerate(((1.4, 9.4, 6, 6, 6.4, -8, -6), (-2, 9.6, 2.4, 7, 7.6, -14, 8), (2.4, 9.2, -.6, 5.4, 5.6, -20, -16), (-1, 7.6, -5, 5, 5, -26, 6), (0, 9.4, 10, 4.4, 4.6, 6, 0), (4.4, 8.2, 3.4, 4.4, 4, 0, -34), (-5, 8, 7.4, 4, 4, 4, 34))): m.croix(x, y1 - .8, z, w, h_, lambda k_, i=i, w=w, h_=h_: im_corail(m.px(w), m.px(h_), (cor, cob, cor, alg, cob, cor, alg)[i], 100 + i * 5 + k_, 3 + i % 2, 1.5), rx=rx, rz=rz)
    for x, y1, z, L in ((3.4, 9, 8.4, 7), (-3.4, 9, 5, 8), (.6, 9.6, -2.4, 7.4), (-2.4, 7.4, -7.4, 6)):
        with m.g(ONDE, (x, y1, z), 7, (z % 5) / 5): m.croix(x, y1 - .6, z, 2.2, L, lambda k_, L=L, x=x: im_plume(m.px(2.2), m.px(L), alg, int(x * 7) + k_, None, "#d8f0a0", "#9ad070"), rx=-24)
    for x, y1, z, e in ((5.8, 7, 9, 1.7), (6.6, 6.4, 6.6, 1.3), (-6.4, 6.6, 1, 1.6), (-5.6, 7.2, -1.6, 1.2), (4.4, 6.6, -6, 1.3)): m.cc(x, y1 + e * .2, z, e, e, e, B_); m.cc(x, y1 + e * .74, z, e * .5, .2, e * .5, "n")
    # nageoires : trois tronçons, bord d'attaque bosselé
    xs = (6.6, 8.6, 10.6, 12.4, 14.2, 16, 17.6, 19)
    for q in (1, -1): m.fermer(m.voilure(q, lames(xs, lambda x: 10.4 - (x - 6) * .92 + .5 * math.sin(x * 2.4), lambda x: 2.6 - (x - 6) * 1.02), 1.8, lambda t: 2.6 * (1.1 - t) + .5, D_, (10.6, 14.2), 12, None, nerf=lambda i, x0, x1, za, zb, y0, e: (m.b((min(q * x0, q * x1) + .1, y0 - e * .7, za - 1.2), (max(q * x0, q * x1) - .1, y0 + e * .6, za + .6), avec(D_, clair=.6)), m.cc(q * (x0 + x1) / 2, y0 + e * .5, za, 1, .8, 1, B_) if i % 2 else None, m.b((min(q * x0, q * x1), y0 - e * .62, zb + .2), (max(q * x0, q * x1), y0 - e * .4, za - .8), V_)), chute=lambda x: -.02 * (x - 6) ** 1.7))
    # queue : ondule de haut en bas
    c1 = m.g(QUEUE, (0, 2.8, -12), 7, 0, "x")
    with c1:
        m.chaine([(0, 2.8, -12.4), (0, 2.8, -17)], [(7, 4.6), (4.8, 3.4)], D_, .5, flanc)
        with m.g(QUEUE, (0, 2.8, -17), 9, .12, "x"):
            m.chaine([(0, 2.8, -17), (0, 3, -21.6)], [(4.6, 3.2), (3, 2.2)], D_, .5, lambda i, L, w, h_: m.pointe(0, h_ / 2 - .3, 1.4, 2, 1.4, D_, 2, rx=30))
            with m.g(QUEUE, (0, 3, -21.6), 13, .24, "x"):
                for q in (1, -1):
                    for x0, x1, za, zb in ((0, 2.4, -20.4, -25.4), (2.4, 4.8, -21.4, -27), (4.8, 7, -22.8, -28), (7, 9, -24.6, -28.6), (9, 10.6, -26.6, -28.8)): m.b((min(q * x0, q * x1), 2.5 + x0 * .06, zb), (max(q * x0, q * x1), 3.6 - x0 * .02, za), D_); m.b((min(q * x0, q * x1), 2.3 + x0 * .06, zb + .4), (max(q * x0, q * x1), 2.6 + x0 * .06, za - .4), V_)

@espece
def faucheur_de_nuages(m):
    """Une aile sans corps : arête d'os cuivré, pennes de verre ambré affûtées, un œil unique au milieu."""
    am = robe("#fff4d6", "#ffd99a", "#ffb35e", "#db7a3c", "#8f4632", "#4c2a30", "#2b1c28"); P = peau("plume", am, taille=(4, 5)); O = peau("strie", robe("#4c2a30", "#8a4a38", "#c9804c", "#f4bc7c", "#ffe8bc"), axe=0, trait=(5., 1.5)); Ve = peau("gelee", robe("#ff9a40", "#ffcb80", "#fff0cc", "#ffffff"), alpha=.72, creux=.8, clair=.5); T_ = peau("chitine", robe("#5a3440", "#33202c", "#1e1520"))
    m.chaine([(0, 2, 6.4), (0, 2.8, 2.6), (0, 2.4, -2.4), (0, 2, -5.6)], [(4, 2.6), (6, 4), (5, 3.4), (2, 1.8)], P, .5, lambda i, L, w, h_: m.b((-w * .3, h_ / 2 - .3, .2), (w * .3, h_ / 2 + .8, L - .2), T_))
    m.b((-1.9, 1.4, 6), (1.9, 4, 7.6), T_); m.b((-1.3, 1.8, 7.4), (1.3, 3.6, 7.9), "led_amber", glow=True); m.b((-.35, 1.7, 7.7), (.35, 3.7, 8.1), "n"); m.b((-2.3, 3.8, 5.4), (2.3, 4.8, 8), T_); m.griffe(0, .9, 6.6, 2.6, T_, 1.2, rx=28)
    xs = (2.4, 4.6, 6.8, 9, 11.2, 13.4, 15.4, 17.4, 19.2, 20.8); av = lambda x: 5.4 + 3.2 * math.sin(min(1.57, x / 7)) - .042 * max(0, x - 7) ** 2.02; ar = lambda x: av(x) - (6.4 - x * .22)
    for q in (1, -1):
        def nerf(i, x0, x1, za, zb, y0, e):
            m.b((min(q * x0, q * x1) - .1, y0 - e * .8, za - 1.5), (max(q * x0, q * x1) + .1, y0 + e * .9, za + .7), O); m.b((min(q * x0, q * x1) + .3, y0 - .2, za + .6), (max(q * x0, q * x1) - .3, y0 + .2, za + 1.2), avec(Ve, clair=1.4)); L = 6.4 + 5.4 * math.sin(math.pi * min(1, .16 + i * .105)); xm = q * (x0 + x1) / 2
            with m.at(xm, y0 - .1, zb + .8, ry=q * (4 + i * 5.2)):
                m.b((-1.05, -.22, -L * .62), (1.05, .22, 0), Ve, gy=(2, 0, -L)); m.b((-.62, -.18, -L), (.62, .18, -L * .6), Ve, gy=(2, 0, -L)); m.b((-.2, -.32, -L * .84), (.2, .34, .4), T_); m.b((-1.2, -.12, -L * .62), (-1.0, .12, -.4), "led_white", glow=True)
            if i % 3 == 1: m.pointe(xm, y0 + e * .8, za - .4, 1.8, .9, O, 2, rx=34)
        pile = m.voilure(q, lames(xs, av, ar), 2.4, lambda t: 1.9 * (1 - t) + .5, P, (6.8, 13.4), 15, None, nerf=nerf, chute=lambda x: .10 * x - .011 * x * x)
        with m.at(q * 20.8, 2.4 + 2.08 - 4.7, av(20.8) - 1.4, ry=q * 40, rx=0): m.b((-1.1, -.3, -5), (1.1, .5, 1.4), O, axe=2); m.b((-.7, -.24, -9.6), (.7, .36, -4.6), Ve, gy=(2, 0, -10)); m.b((-.35, -.18, -12.4), (.35, .26, -9.2), Ve, gy=(2, 0, -13))
        m.fermer(pile)
        with m.g(QUEUE, (q * 1, 2, -5), 9, .1 if q > 0 else 0, "y"): m.sweep(m.path([(q * .9, 2, -5), (q * 1.8, 1.8, -9), (q * 1.2, 2, -13), (q * 2.4, 1.8, -17)], 2), .3, "u_faux", 4) if 0 else m.chaine([(q * .9, 2, -5), (q * 1.6, 1.9, -9), (q * 1.3, 2, -13), (q * 2.2, 1.8, -17)], [(.9, .7), (.7, .6), (.5, .5), (.3, .3)], O, .2); m.plan(((q * 2.2 - 1, 1.8, -20.6), (q * 2.2 + 1, 1.8, -20.6), (q * 2.2 + 1, 1.8, -15), (q * 2.2 - 1, 1.8, -15)), im_plume(m.px(2), m.px(5.6), am[1:5], 4).transpose(Image.FLIP_TOP_BOTTOM))

@espece
def voilier_d_acide(m):
    """Nef vivante des nuées acides : longue proue, grande voile dorsale trouée par les pluies, glandes vertes, ailerons sur doigts d'os."""
    ja = robe("#fffbd0", "#f8e27a", "#d9bb3e", "#a08a2c", "#63662c", "#35432c"); S = peau("strie", ja[::-1], axe=2, bande=(3, 5), trait=(5., 1.7), pente=.35, eclat="#b8f04a", part=.10); V_ = peau("chair", robe("#c9c078", "#eee6b0", "#fffbe0")); O = peau("os", robe("#4a5230", "#93923e", "#e0d88a")); voile = robe("#35432c", "#6d7a2a", "#b7b83a", "#f2dc62", "#fff6b4"); Gl = peau("lueur", robe("#4a8a10", "#a8f030", "#f0ffb0"))
    m.chaine([(0, 2, 11), (0, 2.6, 6), (0, 2.8, 0), (0, 2.4, -6), (0, 2.2, -11)], [(2.6, 3), (4.6, 5.4), (5.2, 6.2), (3.8, 4.4), (1.8, 2.4)], S, .6, lambda i, L, w, h_: (m.b((-w * .34, -h_ / 2 - .4, 0), (w * .34, -h_ / 2 + .7, L), V_), [m.cc(q * (w / 2 + .1), -h_ * .12, L * .5, .5, 1.1, 1.3, Gl) for q in (1, -1)]))
    # grande voile : sept vergues, toile percée
    base = [(0, 5, 7.6 - i * 2.6) for i in range(8)]; hs = (5.4, 10.4, 14, 15.6, 15, 12.4, 8.6, 4.6); haut = [(0, 5 + h_, z - 1.4 - i * .55) for i, (h_, (_, _, z)) in enumerate(zip(hs, base))]
    with m.g(ONDE, (0, 4.6, 0), 3.2, 0, "z"):
        for i, (a, b) in enumerate(zip(base, haut)): m.chaine([a, tuple(np.add(np.multiply(a, .5), np.multiply(b, .5)) + np.array((0, .3, .4))), b], [(.8, .9), (.6, .7), (.35, .4)], O, .2, haut=(0, 0, 1)); m.cc(b[0], b[1] + .3, b[2], .9, .9, .9, Gl) if 0 < i < 7 else None
        for i in range(7): L = (hs[i] + hs[i + 1]) / 2; m.plan((base[i + 1], base[i], tuple(np.add(base[i], np.multiply(np.subtract(haut[i], base[i]), .95))), tuple(np.add(base[i + 1], np.multiply(np.subtract(haut[i + 1], base[i + 1]), .95)))), im_nageoire(m.px(2.6), m.px(L), voile, 10 + i, 1, .10, None, "plein", .26))
    with m.g(TETE, (0, 2.2, 10), .5):
        m.b((-1.8, .4, 10), (1.8, 4.4, 14), S); m.b((-1.2, 1.4, 13.6), (1.2, 3.4, 17), S); m.b((-.7, 2, 16.6), (.7, 3, 21), O, axe=2); m.b((-.4, 2.3, 20.6), (.4, 2.9, 25), O, axe=2); m.b((-1.3, 4, 10.4), (1.3, 5.2, 13), S)
        with m.g(GUEULE, (0, 1, 11), 12): m.b((-1.4, 0, 11), (1.4, 1, 15), V_); m.b((-.8, .2, 14.6), (.8, 1, 17), V_)
        for q in (1, -1): m.b((q * 1.7, 2.2, 11.4), (q * 2.3, 3.9, 13.2), S); m.b((q * 2.2, 2.5, 11.8), (q * 2.5, 3.6, 12.9), "led_lime", glow=True); m.b((q * 2.35, 2.7, 12.2), (q * 2.6, 3.5, 12.6), "n"); m.pointe(q * 1.4, 4, 10.6, 3.4, .7, O, 2, rx=-56, rz=-q * 24)
    for q in (1, -1):                                                                   # ailerons : doigts d'os et toile
        with m.g(AILE, (q * 2.4, 2.8, 3), 15 * q, 0, "z"):
            e_ = (q * 2.2, 3, 4.6); d = [(q * 15.4, 3.6, 6.4), (q * 16.6, 2.6, .6), (q * 14.4, 1.8, -4.4), (q * 10, 1.4, -8), (q * 4.4, 1.6, -7.4)]
            for i, f_ in enumerate(d): m.chaine([e_, tuple(np.add(np.multiply(e_, .5), np.multiply(f_, .5)) + np.array((0, .5, .3))), f_], [(.9 - i * .08,) * 2, (.65,) * 2, (.3,) * 2], O, .2)
            for i in range(4): a, b = d[i], d[i + 1]; L = float(np.linalg.norm(np.subtract(a, e_)) + np.linalg.norm(np.subtract(b, e_))) / 2; w = float(np.linalg.norm(np.subtract(a, b))); k_ = lambda p_, t: tuple(np.add(e_, np.multiply(np.subtract(p_, e_), t))); m.plan((k_(b, .06), k_(a, .06), k_(a, .97), k_(b, .97)), im_nageoire(m.px(w * .8), m.px(L), voile, 30 + i + 5 * (q > 0), 2, .14, None, "plein", .18))
            [m.cc(f_[0], f_[1], f_[2], .8, .8, .8, Gl) for f_ in d[:4]]
    for i, (x, z, L) in enumerate(((1, 6, 9), (-1, 3.6, 11), (.8, .4, 12), (-.8, -3, 10), (0, -6, 8))): m.tentacule((x, -.2 + abs(z) * .05, z), (x * .1, -1, -.7), 4, L, (.8, .35), peau("chair", ja[1:4]), TENT, 10, i * .19, (0, .10, -.06), lambda: m.cc(0, 0, .2, .7, .7, .9, Gl))
    m.chaine([(0, 2.2, -10.6), (0, 2.4, -14), (0, 2.8, -17)], [(1.6, 2), (1.1, 1.4), (.7, .9)], S, .4, None, QUEUE, 12, 0, .12, "y", dernier=lambda: [m.plan(((0, 2.8, -16.4), (0, 2.8 + s_ * 1.4, -16.4), (0, 2.8 + s_ * 6.4, -23), (0, 2.8 + s_ * 1.6, -20.4)), im_nageoire(m.px(4), m.px(7), voile, 60 + s_, 3, .3, None, "plein")) for s_ in (1, -1)])

@espece
def cerf_volant(m):
    """Un gecko tendu comme une toile : quatre pattes aux coins du losange, coutures et motifs, traîne de nœuds."""
    ab = robe("#fff0d2", "#fbc99a", "#ee9a68", "#c7644c", "#83405a", "#46305a"); P = peau("ecaille", ab, taille=(3, 2), eclat="#ffd86a", part=.05); O = peau("os", robe("#6b4038", "#b98458", "#f0cf98")); K = peau("os", robe("#33242e", "#7a5860")); cols = ("#c7473e", "#f2a24e", "#83405a", "#f6d28a", "#46305a"); v_ = [(0, 2.4, 11.6), (13.4, 2.9, 2.4), (0, 2, -12), (-13.4, 2.9, 2.4)]; c0 = (0, 3.3, 2.4)
    im_ = lambda w, h_, s_: im_losange(m.px(w), m.px(h_), cols, s_)
    def toile(a, b, s_):
        """Triangle c0-a-b, posé sur un parallélogramme dont l'image est coupée en diagonale."""
        d = tuple(np.add(np.subtract(a, c0), b)); m.plan((c0, a, d, b), im_(float(np.linalg.norm(np.subtract(a, c0))), float(np.linalg.norm(np.subtract(b, c0))), s_))
    for q, ph in ((1, 0), (-1, .5)):
        with m.g(AILE, (0, 3, 2.4), 5 * q, 0, "z"):
            w_ = v_[1] if q > 0 else v_[3]; toile(w_, v_[0], 3); toile(w_, v_[2], 5)
            m.chaine([(q * 1.6, 3.2, 2.6), (q * 7, 4, 2.8), w_], [(1.6, 1.4), (1.1, 1), (.8, .8)], O, .3)
            for p_, s_ in ((v_[0], 1), (v_[2], -1)):                                      # ourlet et pompons
                m.chaine([w_, tuple(np.multiply(np.add(w_, p_), .5) + np.array((-q * .3, .2, 0))), p_], [(.7, .6), (.6, .5), (.6, .6)], avec(O, clair=-.4), .2)
                for k_ in range(3): t = .22 + k_ * .26; c_ = np.add(np.multiply(w_, 1 - t), np.multiply(p_, t)); m.plan((tuple(c_ + np.array((q * .4 - .6, -2.6, s_ * .4))), tuple(c_ + np.array((q * .4 + .6, -2.6, s_ * .4))), tuple(c_ + np.array((.6, 0, 0))), tuple(c_ + np.array((-.6, 0, 0)))), im_frange(m.px(1.4), m.px(2.6), robe("#f6d28a", "#c7473e", "#83405a"), k_, .5, 1))
            with m.at(*w_): m.cc(0, 0, 0, 1.6, 1.3, 1.8, P); [m.griffe(q * .5, -.2, d_ * .5, 1.5, K, .55, ry=q * 90 - d_ * 34) for d_ in (-1, 0, 1)]
    m.chaine([(0, 2.6, 10.6), (0, 3.2, 6), (0, 3.4, .6), (0, 3, -5.4), (0, 2.2, -11.4)], [(2.6, 2), (3.6, 2.8), (3.8, 3), (2.6, 2.2), (1.4, 1.4)], P, .5, lambda i, L, w, h_: [m.pointe(0, h_ / 2 - .2, L * (.25 + .5 * k_), 1.5, .7, O, 1, rx=26) for k_ in range(2)])
    with m.g(TETE, (0, 2.8, 10.4), .7):
        m.b((-2.3, 1.6, 10.6), (2.3, 4.4, 14.4), P); m.b((-1.8, 1.8, 14), (1.8, 3.6, 16.4), P); m.b((-2.4, 1.4, 11), (2.4, 1.9, 15.6), peau("chair", robe("#f2c89a", "#fff0d2"))); m.b((-1.9, 1.75, 11.4), (1.9, 1.95, 16.5), "n")
        for q in (1, -1): m.b((q * 1.4, 3.8, 11.4), (q * 3, 5.6, 13.6), P); m.b((q * 2.9, 4.1, 11.9), (q * 3.2, 5.3, 13.2), "led_amber", glow=True); m.b((q * 3.05, 4.1, 12.4), (q * 3.32, 5.3, 12.7), "n"); m.pointe(q * 1.6, 4, 10.8, 2.8, .8, O, 2, rx=-64, rz=-q * 30); m.tentacule((q * 1.4, 2.4, 16), (q * .7, .1, .6), 4, 6, (.4, .2), O, ONDE, 8, .1, (q * .02, -.05, -.14))
    n = 11; pq = [(0, 2 - i * .10, -12 - i * 2.4) for i in range(n + 1)]
    def noeud(i, L, w, h_):
        if i % 2 == 1:
            c_ = cols[(i // 2) % 4]
            for q in (1, -1): m.plan(((0, .1, L * .5 - .5), (q * 2.6, .5, L * .5 - 1.6), (q * 2.6, .5, L * .5 + 1.2), (0, .1, L * .5 + .5)), im_nageoire(m.px(2.4), m.px(2.6), robe(ton(c_, .7), c_, ton(c_, 1.25)), i, 2, .3, None, "plein"))
            m.cc(0, 0, L * .5, .9, .7, .9, peau("os", robe(ton(c_, .6), c_)))
    m.chaine(pq, [(.6, .4)] * (n + 1), lambda i: peau("os", robe("#83405a", "#c7644c") if i % 2 else robe("#c78a48", "#f6d28a")), .2, noeud, QUEUE, 6, 0, .08, "y", crois=1.02)

@espece
def papillon_d_hier(m):
    """Papillon qu'on voit deux fois : ailes à cadrans, corps de velours, et son image de la veille, translucide, qui bat en retard."""
    li = robe("#5a3a98", "#8a5ad0", "#b98af0", "#dcc0ff", "#fbf2ff"); ve = robe("#f4e8ff", "#cbb0ee", "#9a78c8", "#5f4690", "#34265c"); P = peau("poil", ve, meche=(1.3, 2.4)); An = peau("os", robe("#34265c", "#7a5cb0", "#e0ccff")); y = 5
    m.chaine([(0, y + 2.4, 3.2), (0, y + 2.8, 0), (0, y + 2.2, -3.2)], [(2.8, 3), (3.6, 4), (2.6, 2.8)], P, .4)
    for i in range(5):
        a = (i - 2) * 34; m.plan(tuple((math.cos(math.radians(90 - a)) * r + sx * math.sin(math.radians(90 - a)), y + 2.8 + math.sin(math.radians(90 - a)) * r - sx * math.cos(math.radians(90 - a)), 2.6 - (r - 1.4) * .6) for sx, r in ((-1, 1.4), (1, 1.4), (1.3, 3.8), (-1.3, 3.8))), im_frange(m.px(2.4), m.px(2.6), ve[:4], 7 + i, .4, 1).transpose(Image.FLIP_TOP_BOTTOM))
    m.chaine([(0, y + 2, -3), (0, y + 1.4, -5.8), (0, y + .8, -8.4), (0, y + .5, -10.8)], [(2.2, 2.4), (2, 2.1), (1.6, 1.6), (.9, .9)], lambda i: avec(P, clair=.5 * (i % 2)), .3, lambda i, L, w, h_: m.b((-w / 2 - .12, -h_ * .1, L * .3), (w / 2 + .12, h_ * .14, L * .56), "led_violet", glow=True), QUEUE, 5, 0, .1, "x")
    with m.g(TETE, (0, y + 2.6, 3.4), 1):
        m.b((-1.7, y + 1.2, 3.2), (1.7, y + 4.2, 6), P)
        for q in (1, -1):
            m.b((q * 1.2, y + 1.8, 4), (q * 2.2, y + 3.8, 6.2), peau("ecaille", robe("#2a1a58", "#6a44c0", "#c0a0ff"), taille=(2, 2))); m.b((q * 2.1, y + 3, 5), (q * 2.35, y + 3.6, 5.8), "led_white", glow=True)
            with m.g(ONDE, (q * .8, y + 4, 5), 7, .1 if q > 0 else 0, "x"):
                A, B_ = (q * .8, y + 4, 5), (q * 4.2, y + 9, 8.6); m.chaine([A, (q * 2, y + 7, 7), B_], [(.5, .5), (.35, .35), (.25, .25)], An, .15); m.plan(((q * .9, y + 4.6, 5.8), (q * 3.9, y + 8.6, 9.8), (q * 4.5, y + 9.4, 7.4), (q * 1.5, y + 5.4, 3.8)), im_plume(m.px(2.4), m.px(5.6), li[1:], 3, None, None, "#34265c").rotate(90, expand=True))
        m.sweep(m.path([(0, y + 1.4, 6), (0, y + .4, 8), (0, y - .8, 7.2), (0, y - .6, 6.2)], .8), .2, "violet", 4)
    for fant in (0, 1):
        al, ph, ec, dy = (1, 0, 1, 0) if not fant else (.34, -.10, 1.22, .5)
        for q in (1, -1):
            for bas in (0, 1):
                z1, W_, H_ = (4.8, 13.6 * ec, 11 * ec) if not bas else (-.6, 11 * ec, 11.6 * ec); x0 = q * 1.4; yb = y + 4.2 + dy - bas * .5; zt = z1 + (5.4 if not bas else 2.6) * ec
                with m.g(AILE, (x0, yb, z1), 52 * q, ph + bas * -.03, "z"):
                    im = im_papillon(m.px(W_), m.px(H_), li, 5 + bas, bool(bas)); im = im if q > 0 else im.transpose(Image.FLIP_LEFT_RIGHT); xa, xb = (x0, x0 + W_) if q > 0 else (x0 - W_, x0); dr = .55; f_ = lambda x: yb + abs(x - x0) * dr
                    m.plan(((xa, f_(xa), zt - H_), (xb, f_(xb), zt - H_), (xb, f_(xb), zt), (xa, f_(xa), zt)), im, glow=bool(fant), alpha=al)
                    if not fant: m.chaine([(x0, yb, z1), (x0 + q * W_ * .5, yb + W_ * .5 * dr + .1, zt - .6), (x0 + q * W_ * .86, yb + W_ * .86 * dr, zt - 1.6)], [(.6, .5), (.4, .35), (.25, .25)], An, .15) if not bas else None
    for i in range(3):
        for q in (1, -1): z = 2 - i * 1.6; m.patte(((q * 1.4, y + 1.4, z), (q * 3, y + .4, z + .8), (q * 2.6, y - 1.8, z + .2)), ((.6, .6), (.45, .45), (.3, .3)), An, 8, i / 3, 6)

@espece
def ouvriere(m):
    """Ouvrière de ruche : thorax de velours doré, abdomen cerclé qui s'étire vers le dard, yeux à facettes, corbeilles de pollen lumineux."""
    or_ = robe("#fff0b0", "#f9cf58", "#e09a28", "#a8621c", "#5c351a"); P = peau("poil", or_, meche=(1.4, 3.), points=(("#fff8d8", .03),)); J = peau("chitine", robe("#ffe07a", "#eeb02c", "#b87418")); N_ = peau("chitine", robe("#4a3a34", "#2c2226", "#1a151a")); Oe = peau("ecaille", robe("#3a1420", "#8a2c30", "#e0703a", "#ffc06a"), taille=(2, 2)); y = 6
    m.b((-3.4, y - .4, -2.8), (3.4, y + 5, 3), P); m.b((-2.7, y + 4.4, -2.2), (2.7, y + 6, 2.4), P, gy=(y - 2, y + 6)); m.b((-2.8, y - 1.2, -2), (2.8, y + .2, 2.2), N_)
    for i in range(6): a = i * 60 + 30; m.plan(tuple((math.cos(math.radians(a)) * r + sx * math.sin(math.radians(a)), y + 2.4 + math.sin(math.radians(a)) * r - sx * math.cos(math.radians(a)), 3.05 + (r - 2) * .5) for sx, r in ((-1.6, 2.2), (1.6, 2.2), (2, 4.2), (-2, 4.2))), im_frange(m.px(3.6), m.px(2.2), or_[:4], 20 + i, .4, 1).transpose(Image.FLIP_TOP_BOTTOM))
    pts = [(0, y + 2.2, -2.8), (0, y + 2, -4), (0, y + 2, -7), (0, y + 1.4, -10), (0, y + .4, -12.8), (0, y - .8, -15), (0, y - 1.8, -16.6)]; sec = [(1.4, 1.4), (4.6, 4.4), (6.6, 6), (6, 5.4), (4.4, 4.2), (2.6, 2.6), (1.2, 1.2)]
    def anneau(i, L, w, h_):
        if i in (1, 2, 3, 4): m.b((-w / 2 - .25, -h_ / 2 - .2, L * .66), (w / 2 + .25, h_ / 2 + .3, L + .5), J if i % 2 else N_); m.b((-w * .36, h_ / 2 + .1, .2), (w * .36, h_ / 2 + .7, L * .6), P, gy=(-4, h_ / 2 + 1)); m.b((-w * .3, -h_ / 2 - .4, .2), (w * .3, -h_ / 2 + .2, L), avec(J, clair=.6))
    m.chaine(pts, sec, lambda i: N_ if i % 2 or i == 0 else J, .4, anneau, QUEUE, 3.4, 0, .06, "x", dernier=lambda: (m.griffe(0, y - 1.9, -16.4, 4.4, peau("os", robe("#2c1a14", "#8a4a24", "#ffd890")), .9, ry=180, rx=0, courbe=18)))
    with m.g(TETE, (0, y + 2.6, 3.2), 1):
        m.b((-2.9, y + .2, 3.4), (2.9, y + 5, 7), N_); m.b((-1.9, y + 1, 6.8), (1.9, y + 4, 8), J); m.b((-1.3, y + .2, 7), (1.3, y + 1.4, 8.4), N_); m.b((-2, y + 4.6, 3.8), (2, y + 5.8, 6.4), P, gy=(y, y + 6))
        for k_ in (-1, 0, 1): m.cc(k_ * .8, y + 5.9, 5.8, .55, .4, .55, "led_amber", glow=True)
        for q in (1, -1):
            m.b((q * 2, y + 1.4, 4.2), (q * 3.8, y + 5.2, 7.6), Oe); m.b((q * 3.7, y + 4, 6.6), (q * 3.95, y + 4.6, 7.2), "led_white", glow=True)
            with m.g(GUEULE, (q * 1.2, y + .6, 7.6), 13 * q, 0, "y"): m.griffe(q * 1.2, y + .5, 7.4, 3, peau("os", robe("#3a2018", "#a8621c", "#f0c060")), 1, ry=q * 24, courbe=0); m.griffe(q * 2.2, y + .5, 9.2, 1.8, N_, .7, ry=-q * 34, courbe=0)
            with m.g(ONDE, (q * 1, y + 4.6, 7), 8, .2 if q > 0 else 0, "x"): m.chaine([(q * 1, y + 4.6, 6.8), (q * 1.8, y + 7, 8.6), (q * 2.6, y + 7.4, 10.4), (q * 3.4, y + 6.6, 12.6)], [(.65, .65), (.6, .6), (.6, .6), (.5, .5)], N_, .15, lambda i, L, w, h_: m.b((-w * .6, -w * .6, L * .8), (w * .6, w * .6, L * 1.05), J))
    for i, (z, f_) in enumerate(((2, 2.6), (.2, 0), (-1.8, -3))):
        for q in (1, -1):
            pts_ = ((q * 2.6, y - .2, z), (q * 5.4, y + .4, z + f_ * .5), (q * 5.8, y - 3.4, z + f_), (q * 5, y - 5.6, z + f_ * 1.3))
            m.patte(pts_, ((1.2, 1.2), (1, 1.1), (.7, .7), (.5, .5)), lambda k_: N_ if k_ != 1 else J, 10, i / 3, 7, plis=lambda k_, L, a, b, i=i: (m.b((-1, -.9, L * .2), (1, .9, L * .85), peau("lueur", robe("#c06a10", "#ffb838", "#fff0a0"))) if i == 2 else m.b((-.7, -.65, L * .1), (.7, .65, L * .5), P, axe=2)) if k_ == 1 else None)
    for q in (1, -1):
        for bas, (z, W_, H_, ph) in enumerate(((2.4, 15, 6.4, 0), (-.8, 10.6, 5, .08))):
            with m.g(AILE, (q * 1.8, y + 5.4, z), 46 * q, ph, "z"):
                im = im_insecte(m.px(W_), m.px(H_), "#fff6d8", "#b98438", 3 + bas, 3); im = im if q > 0 else im.transpose(Image.FLIP_LEFT_RIGHT); xa, xb = (q * 1.8, q * 1.8 + W_) if q > 0 else (q * 1.8 - W_, q * 1.8); f_ = lambda x: y + 5.4 + (abs(x) - 1.8) * .34; zt = z + 2.2
                m.plan(((xa, f_(xa), zt - H_), (xb, f_(xb), zt - H_), (xb, f_(xb), zt - .6), (xa, f_(xa), zt - .6)), im, alpha=.86); m.chaine([(q * 1.8, y + 5.4, z + 1.2), (q * (1.8 + W_ * .8), f_(q * (1.8 + W_ * .8)), z + 1.5)], [(.7, .5), (.3, .3)], N_, .2)
