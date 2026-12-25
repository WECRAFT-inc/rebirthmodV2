# ================================================================ les marcheurs : quadrupèdes et géants
def sabot(m, x, z, w, h_, pe, fendu=True, av=.8):
    if fendu: m.b((x - w / 2, 0, z - w / 2), (x - .08, h_, z + w / 2 + av), pe); m.b((x + .08, 0, z - w / 2), (x + w / 2, h_, z + w / 2 + av), pe)
    else: m.b((x - w / 2, 0, z - w / 2), (x + w / 2, h_, z + w / 2 + av), pe)
@espece
def belier_de_fer(m):
    """Bélier de magnétite : toison sombre hérissée de limaille, cornes de fer annelées dont la pointe garde le nord."""
    laine = robe("#c9c2cf", "#a39db0", "#7d7a92", "#5c5b74", "#3f4058", "#2a2b3f"); face = robe("#8a7c86", "#5f5563", "#3f3947", "#2b2733"); fer = robe("#2b323d", "#4a5564", "#74818f", "#a7b4bf")
    P = peau("poil", laine, points=(("#8fc0f0", .010),)); Pc = peau("poil", robe("#8b859a", "#66637a", "#4a4a62", "#34354c")); Fa = peau("poil", face, meche=(1.6, 3.4)); K = peau("strie", fer, trait=(3., 1.6)); S = peau("chitine", robe("#3a3f4c", "#20232c")); y = 11.5
    for z, ph, kn in ((6.4, 0, 1.2), (-7.4, .5, -2.2)):
        for q in (1, -1):
            zp = z - kn * .3; m.patte(((q * 4.4, y, z), (q * 4.7, y - 5.4, z + kn), (q * 4.7, 1.8, zp)), ((4.4, 5.2), (2.8, 3), (2.2, 2.4)), lambda i: Pc if i == 0 else Fa, 24, (ph + (0 if q > 0 else .5)) % 1, 18, lambda: sabot(m, q * 4.7, zp, 3.4, 2.4, S))
    m.b((-5.8, y - 1.6, -11), (5.8, y + 7, -4), P, gy=(y - 3, y + 10)); m.b((-6.6, y - 2.4, -6), (6.6, y + 8.4, 3), P, gy=(y - 3, y + 10)); m.b((-6.2, y - 2, 1), (6.2, y + 9.4, 8.6), P, gy=(y - 3, y + 10)); m.b((-4.8, y + 7.6, -8), (4.8, y + 10.2, 5), P, gy=(y - 3, y + 10.4)); m.b((-3.4, y + 9.6, -4), (3.4, y + 11.6, 4), P, gy=(y - 3, y + 11))
    for q in (1, -1):
        for x, y1, z0, z1, L in ((6.65, y - 1.4, -6, 3, 4.6), (5.85, y - .8, -11, -5, 3.6), (6.25, y - 1, 1, 8.6, 4.4)): m.frange((q * x, y1, z0 if q > 0 else z1), (q * x, y1, z1 if q > 0 else z0), L, laine[:4], -.5)
    m.frange((-6.2, y - 1, 8.65), (6.2, y - 1, 8.65), 4.4, laine[:4], -.5)
    for i in range(20): m.pointe(m.rr.uniform(-4.4, 4.4), y + 9.4, m.rr.uniform(-8, 4), m.rr.uniform(2.4, 5.4), .8, K, 3, rx=m.rr.uniform(-40, 10), rz=m.rr.uniform(-28, 28))
    m.chaine([(0, y + 4, 6), (0, y + 6.6, 10), (0, y + 8.4, 12.4)], [(9.4, 10.4), (8, 9), (6.6, 7.6)], P, .5); m.frange((-4.2, y + 3.4, 11.6), (4.2, y + 3.4, 11.6), 6, laine[:5], .4)
    with m.g(TETE, (0, y + 7.6, 10), 1):
        m.b((-3.1, y + 4.6, 11), (3.1, y + 11, 16.4), Fa, gy=(y + 2, y + 11)); m.b((-3.6, y + 9.6, 10), (3.6, y + 12.2, 15), P, gy=(y - 6, y + 12)); m.b((-2.3, y + 3.8, 15.8), (2.3, y + 8.6, 20), Fa, gy=(y + 3, y + 14)); m.b((-1.4, y + 8.2, 15), (1.4, y + 10, 19), Fa, gy=(y, y + 10)); m.b((-1.6, y + 6.8, 19.9), (1.6, y + 8.4, 20.3), "n"); m.b((-.3, y + 4.6, 19.9), (.3, y + 6.8, 20.2), "n")
        with m.g(GUEULE, (0, y + 4.4, 13), 5): m.b((-1.9, y + 2.8, 12.6), (1.9, y + 4.6, 18.6), avec(Fa, clair=.4)); [m.plan(((-w / 2, y + 3 - h_, 14 + i * 2.6), (w / 2, y + 3 - h_, 14 + i * 2.6), (w / 2, y + 3.4, 14 + i * 2.6), (-w / 2, y + 3.4, 14 + i * 2.6)), im_frange(m.px(w), m.px(h_), laine[1:5], i)) for i, (w, h_) in enumerate(((2.6, 5), (1.8, 3.4)))]
        for q in (1, -1):
            m.b((q * 3.0, y + 7.6, 13.4), (q * 3.35, y + 9.0, 15.6), "n"); m.b((q * 3.2, y + 7.9, 14.2), (q * 3.5, y + 8.7, 15.2), "led_blue", glow=True); m.b((q * 2.5, y + 9, 12.8), (q * 3.8, y + 9.9, 16), Fa, gy=(y, y + 9)); n = 15; pts = []
            for i in range(n + 1): t = i / n; a = math.radians(58 + t * 474); r = 6.2 * (1 - t * .62); pts.append((q * (2.8 + t * 8.8), y + 7.2 + math.sin(a) * r, 9.8 + math.cos(a) * r))
            def anneaux(i, L, w, h_):
                m.b((-w / 2 - .4, -h_ / 2 - .4, L * .1), (w / 2 + .4, h_ / 2 + .4, L * .5), avec(K, clair=.7))
                if i > n - 4: m.b((-w / 2 - .12, -h_ / 2 - .12, L * .6), (w / 2 + .12, h_ / 2 + .12, L * .95), "led_blue", glow=True)
            m.chaine(pts, [(3.5 * (1 - i / n * .72),) * 2 for i in range(n + 1)], K, .3, anneaux, haut=(q, 0, 0))
            with m.g(OREILLE, (q * 3.2, y + 9, 11), 8, 0, "z"):
                with m.at(q * 3, y + 6.6, 12.4, rz=-q * 30, ry=-q * 14): m.b((0, -.9, -.5), (q * 4.4, .9, .5), Fa); m.b((q * .6, -.5, .4), (q * 3.6, .5, .7), avec(Fa, clair=1.4))
    with m.g(QUEUE, (0, y + 6, -10.6), 14, 0, "y"): m.b((-1.7, y + 1.6, -13), (1.7, y + 6.6, -10.6), P, gy=(y - 3, y + 10)); m.frange((1.7, y + 2.4, -13.05), (-1.7, y + 2.4, -13.05), 4, laine[:5])

@espece
def mastodonte(m):
    """Six pattes, une toison d'or qui balaie le sol, un jardin sur le garrot, quatre défenses et une trompe."""
    or_ = robe("#f0d9a0", "#d9b36c", "#b98a48", "#926637", "#694427", "#47301f", "#30211a"); P = peau("poil", or_, meche=(1.9, 6.)); C = peau("poil", robe("#b98a48", "#8a6235", "#634226", "#422d1e")); cuir = peau("chair", robe("#7d6754", "#5e4a3c", "#43342b")); I = peau("strie", robe("#8d7a58", "#cdbb8f", "#efe3c0", "#fff8e0"), trait=(4., 1.5)); O = peau("chitine", robe("#4a4038", "#2b2521")); mousse = robe("#a9b84a", "#7d9238", "#55702c", "#3a5226"); J = peau("poil", mousse, meche=(1.6, 2.4), points=(("#f2d25a", .03),)); y = 12
    for z, ph in ((9, 0), (0, .5), (-9, 0)):
        for q in (1, -1):
            def pied(q=q, z=z):
                m.b((q * 5.6 - 2.5, 0, z - 2.4), (q * 5.6 + 2.5, 2.2, z + 2.8), cuir); [m.b((q * 5.6 + k_ * 1.6 - .7, 0, z + 2.5), (q * 5.6 + k_ * 1.6 + .7, 1.5, z + 3.4), O) for k_ in (-1, 0, 1)]
            m.patte(((q * 5.6, y, z), (q * 5.9, y - 5.6, z + .8), (q * 5.6, 1.6, z)), ((5.2, 5.6), (4.6, 4.8), (4, 4.2)), C, 22, (ph + (0 if q > 0 else .5)) % 1, 14, pied)
    G = (y - 4, y + 15)
    m.b((-6.4, y - 1.6, -14.5), (6.4, y + 7.4, -6), P, gy=G); m.b((-7.6, y - 2.6, -9), (7.6, y + 9.4, 2), P, gy=G); m.b((-7.4, y - 2.2, -1), (7.4, y + 12, 11), P, gy=G); m.b((-5.8, y + 8.4, -8), (5.8, y + 11.2, 1), P, gy=G); m.b((-5.6, y + 11, 0), (5.6, y + 14.4, 9), P, gy=G); m.b((-3.8, y + 13.8, 1.6), (3.8, y + 16, 7.4), P, gy=G)
    for q in (1, -1):
        for x, y1, z0, z1, L in ((7.65, y - 1, -9, 2, 7.4), (6.45, y, -14.5, -8, 5.6), (7.45, y - .6, 0, 11, 8), (7.68, y + 3, -8, 3, 5), (7.5, y + 5, 1, 10, 5.4)): m.frange((q * x, y1, z0 if q > 0 else z1), (q * x, y1, z1 if q > 0 else z0), L, or_[:5] if y1 < y + 1 else or_[2:6], -.5, lt=2)
    m.frange((6.4, y, -14.55), (-6.4, y, -14.55), 6, or_[:5]); m.frange((-7.4, y - .6, 11.05), (7.4, y - .6, 11.05), 7.6, or_[:5])
    # jardin du garrot : mousse, herbes, champignons, un nid
    for a, b in (((-5.9, y + 10.6, -7.6), (3, y + 11.7, -.6)), ((-4.6, y + 13.8, .4), (5.8, y + 14.9, 8.4)), ((-3.4, y + 15.6, 2.2), (3.2, y + 16.5, 6.6)), ((-5, y + 7, -13), (4, y + 8.1, -7))): m.b(a, b, J)
    for q, x, y1, z0, z1 in ((1, 5.85, y + 14.6, 1, 8), (-1, -5.95, y + 11.4, -7, -1)): m.frange((x, y1, z0 if q > 0 else z1), (x, y1, z1 if q > 0 else z0), 3.4, mousse, -.3)
    herbe = lambda i: im_frange(m.px(3), m.px(4.6), mousse[::-1], 40 + i, .3, 1).transpose(Image.FLIP_TOP_BOTTOM)
    for x, y1, z in ((-3, 11.6, -5), (1.6, 11.6, -2), (3.8, 14.8, 6), (-2.6, 14.8, 2), (.4, 16.4, 5), (-3, 8, -11), (2, 8, -9)): m.croix(x, y + y1, z, 3, 4.6, herbe)
    for x, y1, z, h_, r, c, rx, rz in ((-1.8, 16.2, 4, 2.6, 1.7, "#d8622f", 0, 8), (1.6, 16.2, 3, 1.6, 1.2, "#e8a03a", 0, -12), (3.6, 11.4, -4, 2.2, 1.5, "#d8622f", 0, -16), (-4.2, 14.6, 6, 1.4, 1.1, "#e8a03a", 0, 18), (-1, 7.8, -12, 2, 1.4, "#c04a3a", -14, 0)): m.champignon(x, y + y1, z, h_, r, c, rx=rx, rz=rz)
    m.chaine([(0, y + 5, 9), (0, y + 5.4, 13)], [(12, 13), (10, 11.6)], P, .4)
    with m.g(TETE, (0, y + 5, 12), .8):
        m.b((-4.8, y - .4, 12.6), (4.8, y + 9.4, 19), P, gy=(y - 5, y + 12)); m.b((-5.2, y + 6.4, 12), (5.2, y + 11.6, 17.6), P, gy=(y - 6, y + 12)); m.b((-3.8, y + 5.6, 18.6), (3.8, y + 10.6, 20.4), I, axe=0); m.b((-2.8, y + 9.8, 17), (2.8, y + 12.2, 19.6), I, axe=0); m.b((-3.4, y - 1.6, 17.6), (3.4, y + 5.8, 21), P, gy=(y - 5, y + 12)); m.frange((-4.6, y + 6.6, 20.5), (4.6, y + 6.6, 20.5), 4.4, or_[1:5], .2, lt=2)
        for q in (1, -1):
            m.yeux(4.8, y + 4.2, 17.2, 1.3, 1.1, q_=(q,)); m.b((q * 4.4, y + 5, 15.8), (q * 5.4, y + 6.2, 18.6), P, gy=(y - 6, y + 9))
            for k_, (x0, y0, z0, r, ep, a0, a1, ev) in enumerate(((3.2, y + .6, 19, 8.6, 2.5, -70, 88, 4.4), (4.2, y + 2.6, 17.6, 5, 1.6, -60, 60, 5))):          # défenses : deux grandes, deux petites
                n = 9; pts = [(q * (x0 + ev * math.sin(math.pi * .62 * i / n)), y0 - 3.2 + r * (1 + math.sin(math.radians(a0 + (a1 - a0) * i / n))) - r * (1 + math.sin(math.radians(a0))) - 0, z0 + r * (math.cos(math.radians(a0 + (a1 - a0) * i / n)) - math.cos(math.radians(a0))) + i * .55) for i in range(n + 1)]
                m.chaine(pts, [(ep * (1 - i / n * .72),) * 2 for i in range(n + 1)], I, .3, lambda i, L, w, h_: m.b((-w / 2 - .25, -h_ / 2 - .25, .1), (w / 2 + .25, h_ / 2 + .25, .7), peau("chitine", robe("#6e5433", "#a07c44"))) if i in (0, 2) else None)
            with m.g(OREILLE, (q * 5, y + 8.6, 14), 10, .2 if q > 0 else 0, "y"):
                with m.at(q * 5, y + 8.4, 14, ry=-q * 24, rz=-q * 22): m.b((0, -3, -.7), (q * 5.6, 1.4, .7), P); m.b((q * .8, -2.4, .6), (q * 4.8, .8, 1), avec(cuir, clair=.8)); m.frange((0 if q > 0 else -5.6, -2.6, .1), (5.6 if q > 0 else 0, -2.6, .1), 2.6, or_[1:5])
        m.tentacule((0, y + 2.2, 20.6), (0, -1, .34), 9, 15, (3.6, 1.4), peau("strie", robe("#4a3a2f", "#6d5747", "#947a62", "#b59a7e"), axe=0, trait=(4., 1.2), bande=(2, 3)), TENT, 7, 0, (0, -.02, .10), lambda: (m.b((-.9, -.9, -.2), (.9, .2, 1.2), cuir), m.b((-.5, .1, 0), (.5, .8, 1.6), cuir)), .08, 1.1)
    m.chaine([(0, y + 5, -14), (0, y + 1.6, -16.4), (0, y - 3, -17)], [(2.2, 2.2), (1.7, 1.7), (1.3, 1.3)], C, .4, None, QUEUE, 13, 0, .12, "y", dernier=lambda: m.croix(0, y - 7.6, -17, 3, 5, lambda i: im_frange(m.px(3), m.px(5), or_[1:6], 70 + i)))

@espece
def traqueur_d_ombre(m):
    """Félin d'encre sans yeux, aux pattes trop longues : cuir strié, crête d'épines voilées, marques froides le long des flancs."""
    nuit = robe("#12172a", "#1d2742", "#2a3b5c", "#3a5379", "#527599", "#7fa6c4"); N = peau("strie", nuit, bande=(3, 5), trait=(6., 1.9), pente=.12, ampli=2.1); Nv = peau("chair", robe("#5a4c66", "#7d6a86", "#9b87a0")); K = peau("os", robe("#0f1119", "#262b38", "#4a5262")); D_ = peau("os", robe("#8f9aa8", "#d9e2ea")); voile = robe("#141a30", "#27356a", "#3f5fc0", "#6aa4ff", "#b6dcff"); y = 13.5
    corps = [(0, y - .6, 9), (0, y + .6, 4.6), (0, y + .2, -.6), (0, y + .4, -5.4), (0, y + 1, -9.4)]; sec = [(6.4, 7.6), (7.4, 8.8), (5.8, 6.4), (5.8, 6.2), (5, 5.4)]
    def cotes(i, L, w, h_):
        m.b((-w / 2 - .3, h_ * .1, L * .15), (w / 2 + .3, h_ / 2 + .5, L * .72), avec(N, clair=.3)); m.b((-w * .32, -h_ / 2 - .5, .2), (w * .32, -h_ / 2 + .6, L - .2), Nv)
        for q in (1, -1): m.b((q * (w / 2 + .2), -h_ * .12, L * .3), (q * (w / 2 + .48), h_ * .02, L * .5), "led_blue", glow=True)
    m.chaine(corps, sec, N, .7, cotes)
    m.crete([(0, y + 4.2, 7), (0, y + 4.6, 4.6), (0, y + 4.3, 2), (0, y + 3.4, -.8), (0, y + 3.2, -3.4), (0, y + 3.4, -6), (0, y + 3.4, -8.6)], lambda t: 5.4 - 2.6 * abs(t - .25) * 1.6, K, lambda w, h_, s_: im_nageoire(w, h_, voile, s_, 1, .5, None, "plein"), .8, -34)
    for z, ph, av in ((6.2, 0, 1), (-8, .5, -1)):
        for q in (1, -1):
            x = q * 3.6; pts = ((x, y + .4, z), (x + q * .8, y - 5, z + av * 2.6), (x + q * .6, 4, z - av * 1.4 - 1), (x + q * .4, 1, z + .4)) if av > 0 else ((x, y + 1, z), (x + q * .9, y - 4.6, z + 3), (x + q * .5, 4.6, z - 2.6), (x + q * .4, 1, z - .6))
            def pied(q=q, x=x, zf=pts[-1][2]): m.b((x + q * .4 - 1.3, 0, zf - 1.2), (x + q * .4 + 1.3, 1.5, zf + 1.4), N); m.doigts(x + q * .4, .8, zf + 1.2, 3, 2, 2, N, K, .85, 12)
            def coude(i, L, a, b, q=q):
                if i == 1: [m.pointe(0, -1, L * .15 + k_ * 1.3, 1.8 - k_ * .3, .5, K, 1, rx=-140) for k_ in range(3)]
            m.patte(pts, ((3.4, 4.4), (2.2, 2.6), (1.6, 1.8), (1.4, 1.4)), N, 34, (ph + (0 if q > 0 else .5)) % 1, 26, pied, plis=coude); m.b((x - 1.9 + q * .5, y - 1.8, z - 2.2), (x + 1.9 + q * .5, y + 3.2, z + 2.2), avec(N, axe=1, clair=.2))
    m.chaine([(0, y + 1.4, 8), (0, y + 3, 11.4), (0, y + 3.6, 13.4)], [(5.4, 6), (4.6, 5), (4.2, 4.6)], N, .5)
    with m.g(TETE, (0, y + 3, 12), 1):
        m.b((-2.6, y + 1.2, 12.6), (2.6, y + 6, 16.8), N, axe=2); m.b((-2.1, y + 2, 16.4), (2.1, y + 5.3, 20), N, axe=2); m.b((-1.6, y + 2.4, 19.6), (1.6, y + 4.4, 22), N, axe=2); m.b((-1.9, y + 5.6, 13), (1.9, y + 6.8, 18), avec(N, clair=.5), axe=2); m.b((-1.1, y + 6.6, 13.4), (1.1, y + 7.5, 16.4), avec(N, clair=.6), axe=2)
        for q in (1, -1):
            for k_ in range(3):                                                         # pas d'yeux : des fentes froides, et des lames rejetées en arrière
                m.b((q * (2.62 - k_ * .28), y + 4.4 - k_ * .3, 14 + k_ * 2.1), (q * (2.86 - k_ * .28), y + 4.75 - k_ * .3, 15.4 + k_ * 2.1), "led_blue", glow=True); m.pointe(q * 2.3, y + 5.2 - k_ * 1.5, 13.2, 4.8 - k_ * .9, .8, K, 2, rx=-72 + k_ * 8, rz=-q * (26 + k_ * 14))
            m.dents(q * 1.9, 16.8, q * 1.5, 21.6, y + 2.3, 6, 1.7, D_, ep=.5)
        m.dents(-1.2, 21.7, 1.2, 21.7, y + 2.6, 3, 1.9, D_, ep=.55)
        with m.g(GUEULE, (0, y + 1.6, 13.6), 17):
            with m.at(0, y + 1.5, 13.6, rx=17): m.b((-2, -1.2, 0), (2, .3, 4), N, axe=2); m.b((-1.6, -1.1, 3.6), (1.6, .1, 7.6), N, axe=2); m.b((-1.3, .2, .6), (1.3, .4, 7), peau("chair", robe("#5a2340", "#a04468"))); [m.dents(q * 1.7, 2.4, q * 1.3, 7.2, .1, 5, 1.5, D_, True, .45) for q in (1, -1)]; m.b((-.7, .4, 2), (.7, .8, 7), peau("chair", robe("#7a2f55", "#c86a90")))
    n = 8; pq = [(0, y + 2.4 + .6 * math.sin(i * .7) - i * .15 + max(0, i - 4) * .9, -9 - i * 2.7) for i in range(n + 1)]
    def lame():
        with m.at(*pq[-1]): m.plan(((0, -1.6, 1), (0, -1.6, -6), (0, 3.4, -6), (0, 3.4, 1)), im_nageoire(m.px(7), m.px(5), voile, 5, 5, .4, robe("#262b38", "#8fa6c0"), "faux")); m.pointe(0, 0, 0, 6, .9, K, 3, rx=-84)
    m.chaine(pq, [(3.2 - i * .3,) * 2 for i in range(n + 1)], N, .4, lambda i, L, w, h_: m.pointe(0, h_ / 2 - .2, L * .5, 2.6 - i * .22, .6, K, 1, rx=36), QUEUE, 8, 0, .09, "y", dernier=lame, crois=1.08)

@espece
def ecouteur(m):
    """Chasseur aveugle : un corps de lévrier osseux, et deux oreilles immenses nervurées qui tournent vers le bruit."""
    pale = robe("#f1f5ec", "#cfddd6", "#a5bdb9", "#7a989b", "#577780", "#3c5865"); P = peau("poil", pale, meche=(1.5, 4.), ampli=.7); Pj = peau("poil", robe("#a5bdb9", "#7a989b", "#577780", "#405c68")); R = peau("chair", robe("#8a5560", "#c08a8c", "#e8bdb4")); K = peau("os", robe("#46535c", "#8b9aa0", "#c9d4d2")); D_ = peau("os", robe("#b9b6a0", "#f4f0de")); y = 13; G = (y - 5, y + 6)
    m.chaine([(0, y + .2, 8.4), (0, y + 1, 3.6), (0, y + .8, -1.8), (0, y + 1.6, -6), (0, y + 1.8, -9.4)], [(5.4, 7), (6.4, 8.4), (4, 4.8), (4.4, 5), (4.2, 4.8)], P, .6, lambda i, L, w, h_: [m.b((q * (w / 2 - .1), -h_ * .38, .5 + k_ * 1.5), (q * (w / 2 + .35), h_ * .36, 1.2 + k_ * 1.5), avec(P, clair=.7)) for q in (1, -1) for k_ in range(3)] if i < 2 else None)
    for i in range(9): m.b((-.45, y + 4.6 - abs(i - 2) * .28, 7.6 - i * 2), (.45, y + 6 - abs(i - 2) * .3, 8.6 - i * 2), K)
    for z, ph, av in ((6, 0, 1), (-8, .5, -1)):
        for q in (1, -1):
            x = q * 2.9; pts = ((x, y + 1.4, z), (x + q * .5, y - 4.4, z - 1.6), (x + q * .4, 3.6, z + .8), (x + q * .4, .9, z + .6)) if av > 0 else ((x, y + 2, z), (x + q * .7, y - 4, z + 3.4), (x + q * .5, 4.6, z - 2.6), (x + q * .4, .9, z - .8))
            m.patte(pts, ((2.8, 4), (1.7, 2), (1.2, 1.4), (1.2, 1.2)), lambda i: P if i == 0 else Pj, 38, (ph + (0 if q > 0 else .5)) % 1, 30, lambda x=x, q=q, zf=pts[-1][2]: (m.b((x + q * .4 - 1, 0, zf - .9), (x + q * .4 + 1, 1.2, zf + 1), Pj), m.doigts(x + q * .4, .6, zf + .8, 3, 1.5, 1.7, Pj, K, .65, 10, gl=1.2)))
            m.frange((x + q * 1.1, y - 2.4, z - 2.4 if q > 0 else z + .6), (x + q * 1.1, y - 2.4, z + .6 if q > 0 else z - 2.4), 3, pale[1:5], -.2)
    m.chaine([(0, y + 1.6, 7), (0, y + 4.4, 10), (0, y + 6.2, 11.6)], [(4.6, 6), (3.6, 4.6), (3.4, 4)], P, .5)
    for i, (z, w, h_) in enumerate(((7.4, 5, 5.4), (9.2, 4.6, 5), (10.8, 4.2, 4.4))): m.plan(((w / 2, y + 5.4 + i, z), (-w / 2, y + 5.4 + i, z), (-w / 2 - 1, y + 5.4 + i + h_, z - 2.6), (w / 2 + 1, y + 5.4 + i + h_, z - 2.6)), im_frange(m.px(w + 1), m.px(h_), pale[1:], 11 + i, .4, 2).transpose(Image.FLIP_TOP_BOTTOM))
    m.frange((-2.6, y + 1.2, 11.2), (2.6, y + 1.2, 11.2), 5, pale[:4], .4)
    with m.g(TETE, (0, y + 6, 11), 1):
        H = (y + 1, y + 10); m.b((-2.3, y + 4.4, 11), (2.3, y + 9, 15.4), P, gy=H); m.b((-1.7, y + 4.8, 15), (1.7, y + 7.8, 18.6), P, gy=H); m.b((-1.3, y + 5.2, 18.2), (1.3, y + 7.2, 20.2), P, gy=H); m.b((-.9, y + 6, 20), (.9, y + 7.4, 20.7), "n"); m.b((-1.3, y + 8.6, 11.6), (1.3, y + 9.8, 15), P, gy=(y, y + 10))
        for q in (1, -1):
            for k_ in range(3): m.b((q * 1.6, y + 6.9 - k_ * .55, 15.4 + k_ * .5), (q * 1.86, y + 7.15 - k_ * .55, 17.6 + k_ * .3), avec(P, clair=-2.2))        # fentes sensibles, à la place des yeux
            m.b((q * 2.2, y + 6.6, 12.6), (q * 2.5, y + 7.1, 14.6), avec(P, clair=-1.6)); m.dents(q * 1.5, 15.4, q * 1.1, 20, y + 5, 7, 1.1, D_, ep=.35)
            with m.g(OREILLE, (q * 1.8, y + 8.4, 12), 9, .3 if q > 0 else 0, "y"):
                with m.at(q * 1.6, y + 8.2, 12.2, rz=-q * 30, rx=-10, ry=q * 18):
                    m.chaine([(0, 0, 0), (0, 4.4, -.2), (0, 9.4, -1), (0, 14, -2.6)], [(3.4, 1.4), (5, 1.1), (4.4, .9), (1.4, .7)], lambda i: avec(P, axe=2), .3, haut=(0, 0, 1))
                    # pavillon : membrane nervurée, liseré de poils
                    m.plan(((-4.6, .6, .5), (4.6, .6, .5), (4, 15.6, -1.6), (-4, 15.6, -1.6)), im_nageoire(m.px(9), m.px(15), robe("#7a3f50", "#b56f78", "#dca79f", "#f1d3c4"), 3 + q, 6, .22, robe("#5d3040", "#8d525c"), "feuille")); m.b((-.5, .4, .3), (.5, 11, 1), avec(R, axe=2)); [m.b((k_ * 1.5 - .25, 1.6, .2), (k_ * 1.5 + .25, 8.4 - abs(k_) * 1.6, .7), avec(R, clair=-.6)) for k_ in (-1, 1)]
                    for s_ in (1, -1): m.plan(((s_ * 2, 1, .2), (s_ * 2, 11, -.6), (s_ * 4.8, 12, -1.4), (s_ * 4.8, 2, -.4)), im_frange(m.px(10), m.px(2.8), pale[2:], 9 + s_, .4, 1).transpose(Image.FLIP_TOP_BOTTOM))
        with m.g(GUEULE, (0, y + 4.8, 12.6), 15):
            with m.at(0, y + 4.8, 12.8, rx=12): m.b((-1.6, -.9, 0), (1.6, .1, 3.6), P); m.b((-1.1, -.8, 3.2), (1.1, 0, 7), P); m.b((-.9, 0, .6), (.9, .2, 6.4), R); [m.dents(q * 1.3, 2.4, q * .9, 6.8, 0, 6, .9, D_, True, .3) for q in (1, -1)]
    n = 7; pq = [(0, y + 2.6 - i * .7 + max(0, i - 3) * 1.1, -9 - i * 2.4) for i in range(n + 1)]
    m.chaine(pq, [(2.4 - i * .22,) * 2 for i in range(n + 1)], lambda i: K if i > 4 else P, .35, lambda i, L, w, h_: m.b((-w / 2 - .5, -h_ / 2 - .5, .3), (w / 2 + .5, h_ / 2 + .5, L - .5), avec(K, clair=.4 * (i - 5))) if i > 3 else m.frange((0, h_ / 2 + 2, L), (0, h_ / 2 + 2, 0), 2.4, pale[2:]) if i else None, QUEUE, 8, 0, .1, "y", crois=1.06)

@espece
def marcheur_sourd(m):
    """Un pan de mésa qui marche : strates de grès empilées, cheminées de fées sur le dos, tête en coin sans oreilles ni regard."""
    gres = robe("#7a3624", "#a34d30", "#c26a40", "#d98d58", "#e8b27c", "#8f3f2a"); R = peau("roche", gres, bloc=(7, 5), strates=(2, 4)); Rf = peau("roche", robe("#6d3626", "#93492f", "#b5633f"), bloc=(5, 4)); C = peau("chair", robe("#5c3329", "#80483a", "#a2644e")); O = peau("os", robe("#6b5a4c", "#b19a80", "#dfcaa8")); herbe = robe("#c9a65a", "#a5803a", "#7a5c2c"); y = 7
    for z, ph in ((6.4, 0), (-6.4, .5)):
        for q in (1, -1):
            x = q * 5.8; m.patte(((x, y + 1, z), (x + q * .7, 3.6, z + .6), (x + q * .4, 1, z)), ((4.6, 5), (4.2, 4.4), (3.8, 4)), lambda i: C if i else Rf, 20, (ph + (0 if q > 0 else .5)) % 1, 10, lambda x=x + q * .4, z=z: (m.b((x - 2.4, 0, z - 2.2), (x + 2.4, 1.6, z + 2.4), Rf), [m.b((x + k_ * 1.5 - .6, 0, z + 2.2), (x + k_ * 1.5 + .6, 1.2, z + 3.2), O) for k_ in (-1, 0, 1)]), plis=lambda i, L, a, b: m.b((-a[0] / 2 - .4, a[1] / 2 - .6, L * .1), (a[0] / 2 + .4, a[1] / 2 + .7, L * .5), R) if i == 0 else None)
    m.b((-6.2, y - 1.4, -9), (6.2, y + 2, 8.4), C)
    # strates : dalles décalées, chacune faite de deux blocs qui ne s'alignent pas
    for i, (w, d0, d1, h0, h1, dx, ry) in enumerate(((8.6, -10.6, 9.4, 1, 3.8, .2, 1.5), (7.6, -9.4, 8.6, 3.6, 6, -.5, -2), (8.2, -8.8, 6.2, 5.8, 8.2, .3, 2.5), (6.4, -7.6, 5, 8, 10.6, -.6, -3), (5, -6, 3.2, 10.4, 12.8, .5, 4), (3.2, -4.6, 1, 12.6, 14.6, -.2, -5))):
        with m.at(dx, y, 0, ry=ry): c_ = d0 + (d1 - d0) * (.38 + .24 * (i % 2)); m.b((-w, h0, d0), (w * .94, h1, c_), R); m.b((-w * .95, h0 + .2, c_ - .4), (w, h1 - .3, d1), R); m.b((w * .55, h0 - .7, d0 + 2), (w + .7, h0 + 1, c_ - 1), R); m.b((-w - .6, h0 - .5, c_), (-w * .6, h0 + 1.1, d1 - 1.6), R)
    for x, z, h_, e, k_ in ((2, -2.4, 6.4, 1.7, 3), (-1.8, -1, 4.4, 1.4, 2), (3.4, 2.4, 3, 1.3, 2), (-4, 3.8, 3.4, 1.4, 2)):                              # cheminées de fées
        b0 = y + (14.4 if z < 1 and abs(x) < 3 else 10.4 if z < 3 else 8); m.b((x - e * .5, b0 - 1, z - e * .5), (x + e * .5, b0 + h_ * .7, z + e * .5), R); m.b((x - e * .34, b0 + h_ * .66, z - e * .34), (x + e * .34, b0 + h_ * .84, z + e * .34), R)
        with m.at(x, b0 + h_ * .82, z, rz=8, ry=20): m.b((-e * .72, 0, -e * .66), (e * .72, h_ * .26, e * .7), Rf)
    for x, b0, z in ((5, 8.2, 3.4), (-6, 6, -5), (4.6, 10.6, -5.4), (-3.4, 12.8, -4), (7, 3.8, -6)): m.croix(x, y + b0, z, 2.4, 3.2, lambda i: im_frange(m.px(2.4), m.px(3.2), herbe, 5 + i + int(x * 3), .3, 1).transpose(Image.FLIP_TOP_BOTTOM))
    for q in (1, -1): m.frange((q * 8.5, y + 1.4, -8 if q > 0 else 7), (q * 8.5, y + 1.4, 7 if q > 0 else -8), 2.6, robe("#5a4030", "#8a6a48"), -.2, lt=1)
    m.chaine([(0, y + 1, 7.4), (0, y + .6, 10.6)], [(6.6, 6), (5.6, 5)], C, .5, lambda i, L, w, h_: [m.b((-w / 2 - .3, -h_ / 2 - .2, .4 + k_ * 1.4), (w / 2 + .3, h_ / 2 + .3, 1.2 + k_ * 1.4), avec(C, clair=-.6)) for k_ in range(2)])
    with m.g(TETE, (0, y + 1, 10), .8):
        m.b((-3.6, y - 2.2, 10.4), (3.6, y + 3.2, 15.4), R); m.b((-3, y - 1.8, 15), (3, y + 1.8, 18.4), R); m.b((-2, y - 1.4, 18), (2, y + .4, 20.2), Rf); m.b((-4.2, y + 2.4, 10), (4.2, y + 4.6, 15.8), R); m.b((-3, y + 4.2, 10.6), (3, y + 5.8, 14), R); m.b((-1.8, y + 1.2, 16), (1.8, y + 2.8, 18.6), Rf)
        for q in (1, -1): m.b((q * 3.5, y - .4, 11.4), (q * 4.1, y + 1.6, 14.4), Rf); m.b((q * 2.95, y - .6, 15.8), (q * 3.15, y - .1, 18), "n"); m.pointe(q * 3.6, y - 1, 12.4, 3.4, 1, O, 2, rz=-q * 118, rx=20); [m.b((q * (1.2 + k_ * .7) - .12, y - 4.6 + k_ * .4, 17.2 + k_ * .5), (q * (1.2 + k_ * .7) + .12, y - 1.4, 17.5 + k_ * .5), O) for k_ in range(3)]
        with m.g(GUEULE, (0, y - 2, 11.6), 6): m.b((-2.8, y - 3.4, 11.6), (2.8, y - 1.9, 17.8), C); m.b((-3, y - 3.7, 12.4), (3, y - 2.7, 16.4), Rf)
    m.chaine([(0, y + 1, -9.4), (0, y, -12.6), (0, y - 1.4, -15.4), (0, y - 2.6, -17.4)], [(4.2, 3.6), (3.2, 2.8), (2.4, 2.2), (1.6, 1.6)], lambda i: C, .4, lambda i, L, w, h_: m.b((-w / 2 - .4, h_ / 2 - .6, .2), (w / 2 + .4, h_ / 2 + .8, L - .3), R), QUEUE, 9, 0, .1, "y")

@espece
def tortue_de_scorie(m):
    """Un parasol de laitier refroidi posé sur quatre pattes : sous le bord, la braise court encore ; dessus, trois évents fument."""
    lait = robe("#d9cfbf", "#a89d92", "#7f766f", "#5d5653", "#403b3d", "#2b282c"); R = peau("roche", lait, bloc=(6, 5)); Rs = peau("roche", robe("#3a3438", "#4d4548", "#675d5c"), bloc=(5, 4)); br = robe("#3a1410", "#7a1c0c", "#c43a12", "#f07020", "#ffb040", "#ffe89a"); B_ = peau("lueur", br); C = peau("ecaille", robe("#c9b79a", "#9a8570", "#6f5d52", "#4b3f3c"), taille=(3, 3)); O = peau("os", robe("#4a4242", "#8f857c", "#cfc4b2")); y = 8
    for z, ph in ((6.2, 0), (-6.2, .5)):
        for q in (1, -1):
            x = q * 5.6; m.patte(((x, y, z), (x + q * 1.4, 4.2, z + .8), (x + q * .8, 1, z)), ((4.6, 5), (4, 4.2), (3.4, 3.6)), C, 20, (ph + (0 if q > 0 else .5)) % 1, 12, lambda x=x + q * .8, z=z: (m.b((x - 2.2, 0, z - 2), (x + 2.2, 1.7, z + 2.2), C), [m.griffe(x + k_ * 1.4, .8, z + 2, 1.8, O, .9) for k_ in (-1, 0, 1)]), plis=lambda i, L, a, b: [m.b((-a[0] / 2 - .3, a[1] / 2 - .8, L * (.1 + k_ * .3)), (a[0] / 2 + .3, a[1] / 2 + .5, L * (.32 + k_ * .3)), Rs) for k_ in range(2)] if i == 0 else None)
    m.b((-6.4, y - 1.6, -8), (6.4, y + 3, 8), avec(C, clair=.2)); m.b((-5.4, y - 2.4, -7), (5.4, y - 1.2, 7), peau("os", robe("#a08c74", "#d5c4a4"), axe=0))
    # collerette incandescente puis grande dalle débordante, en huit secteurs irréguliers
    m.b((-7.4, y + 2.4, -9), (7.4, y + 4.2, 9), Rs); m.b((-8.6, y + 3.7, -9.6), (8.6, y + 4.5, 9), B_, gy=(2, -11, 11))
    for x0, x1, z0, z1, h0, h1 in ((-12.4, -4, -8, 1.4, 4.4, 7.6), (-11.6, -3.4, 1, 10.4, 4.2, 7.2), (4, 12.6, -9.4, -.6, 4.3, 7.4), (3.4, 11.8, -1, 9.8, 4.4, 7.8), (-7, 5, 6, 13.6, 4.3, 7.3), (-5.4, 7, -14, -6, 4.2, 7.5), (-8.4, 8.4, -10, 9, 6.6, 9.8)): m.b((x0, y + h0, z0), (x1, y + h1, z1), R, gy=(y + 3, y + 17))
    m.b((-7.8, y + 9.2, -8.8), (6.6, y + 10, 7), B_, gy=(2, -9, 9)); m.b((-7.4, y + 9.8, -9), (7, y + 12.6, 5.6), R, gy=(y + 3, y + 17)); m.b((-3, y + 9.6, 3), (7.6, y + 12, 8), R, gy=(y + 3, y + 17)); m.b((-5.2, y + 12.2, -6.8), (4.8, y + 14.8, 3.4), R, gy=(y + 3, y + 17)); m.b((-3, y + 14.4, -4.6), (3.4, y + 16.4, 1.4), R, gy=(y + 3, y + 17))
    for x, z, b0, h_, e in ((.4, -1.8, 16, 4.4, 2.6), (-4.8, 1.8, 12.2, 3.6, 2), (4.8, -5.4, 12.2, 3, 1.8)):                                               # évents
        with m.at(x, y + b0, z, rz=x * -1.6, rx=z): m.b((-e / 2, -.6, -e / 2), (e / 2, h_ * .6, e / 2), Rs); m.b((-e * .66, h_ * .5, -e * .66), (e * .66, h_ * .8, e * .66), R); m.b((-e * .4, h_ * .7, -e * .4), (e * .4, h_ * .84, e * .4), B_, gy=(1, -2, h_)); [m.pointe(a * e * .5, h_ * .7, b * e * .5, h_ * .4, .7, Rs, 1, rz=-a * 12, rx=b * 12) for a in (-1, 1) for b in (-1, 1)]
    for i in range(26):                                                               # stalactites de laitier sous le bord
        a = i / 26 * 2 * math.pi; x, z = math.cos(a) * 11, math.sin(a) * 11.4; L = m.rr.uniform(1, 3.4); m.b((x - .5, y + 4.4 - L, z - .5), (x + .5, y + 5, z + .5), Rs); (m.b((x - .3, y + 4.4 - L - .5, z - .3), (x + .3, y + 4.4 - L, z + .3), "led_orange", glow=True) if i % 3 == 0 else None)
    m.chaine([(0, y + .6, 7), (0, y + .4, 11.4), (0, y + 1.6, 14.6)], [(4.8, 4.4), (4.2, 4), (3.8, 3.6)], C, .5)
    with m.g(TETE, (0, y + 1, 12), 1):
        m.b((-2.9, y - .8, 14), (2.9, y + 4, 19), C); m.b((-2.4, y - .4, 18.6), (2.4, y + 2.8, 21), avec(C, clair=.3)); m.b((-3.3, y + 2.8, 13.4), (3.3, y + 5, 18.2), R); m.b((-1.6, y + 4.6, 13.8), (1.6, y + 6, 16.6), R); m.b((-1.4, y - .9, 20.6), (1.4, y + 2, 22), O); m.griffe(0, y - .3, 21.6, 1.8, O, 1.3, rx=30)
        for q in (1, -1): m.b((q * 2.8, y + 1.2, 16.2), (q * 3.05, y + 2.8, 18.2), "n"); m.b((q * 2.95, y + 1.6, 16.8), (q * 3.2, y + 2.4, 17.8), "led_orange", glow=True); m.pointe(q * 3, y + 3.6, 14.4, 3, 1.1, R, 2, rz=-q * 52, rx=-30)
        with m.g(GUEULE, (0, y - .8, 15), 8): m.b((-2.3, y - 1.9, 15), (2.3, y - .7, 20.2), C); m.b((-1.2, y - 1.7, 20), (1.2, y - .6, 21.2), O)
    m.chaine([(0, y, -8), (0, y - .8, -12), (0, y - 1.6, -15), (0, y - 1.8, -17.6)], [(3.6, 3.2), (2.6, 2.4), (1.8, 1.8), (1.1, 1.1)], C, .4, lambda i, L, w, h_: m.pointe(0, h_ / 2 - .3, L * .5, 2.2 - i * .4, 1, Rs, 1, rx=30), QUEUE, 10, 0, .1, "y")

@espece
def gardien_de_stele(m):
    """Pierre taillée qui se lève : blocs ajustés que la lumière sépare, glyphes gravés, stèle dressée sur l'échine, éclats en suspens."""
    st = robe("#8a8a9c", "#6b6b7d", "#515162", "#3b3b4b", "#2a2a38"); P = peau("roche", st, bloc=(9, 7), clair=.1); Pl = peau("os", robe("#3b3b4b", "#565668", "#74748a"), axe=0, pores=.05); S = peau("roche", robe("#24242f", "#34343f"), bloc=(5, 5)); am = "led_amber"; y = 12
    def glyphe(p, u, v, motif, t=.62, ep=.16):
        """Trait gravé puis rempli de lumière : motif sur une grille, dans le plan (u, v)."""
        p, u, v = (np.array(k_, float) for k_ in (p, u, v)); n = np.cross(u, v)
        for j, l_ in enumerate(motif[::-1]):
            i = 0
            while i < len(l_):
                if l_[i] == "#":
                    k_ = i
                    while k_ < len(l_) and l_[k_] == "#": k_ += 1
                    a = p + u * i * t + v * j * t - n * .1; b = p + u * k_ * t + v * (j + 1) * t + n * ep; m.b(tuple(np.minimum(a, b)), tuple(np.maximum(a, b)), am, glow=True); i = k_
                else: i += 1
    for z, ph in ((7, 0), (-7, .5)):
        for q in (1, -1):
            x = q * 6.4
            with m.g(JAMBE, (x, y, z), 22, (ph + (0 if q > 0 else .5)) % 1):
                m.b((x - 2.6, y - 5.4, z - 2.8), (x + 2.6, y + 1.6, z + 2.8), P); m.b((x - 2.9, y - 2, z - 3.1), (x + 2.9, y - .6, z + 3.1), Pl); m.b((x - 1.2, y - 6.4, z - 1.2), (x + 1.2, y - 5.2, z + 1.2), am, glow=True); glyphe((q * 9.02 if q > 0 else -9.02, y - 4.8, z + (1.6 if q > 0 else -1.6)), (0, 0, -q), (0, 1, 0), (".###.", "#...#", "#.#.#"), .62)
                with m.g(GENOU, (x, y - 5.8, z), 16, (ph + (0 if q > 0 else .5)) % 1): m.b((x - 2.2, 1.8, z - 2.4), (x + 2.2, y - 6, z + 2.4), P); m.b((x - 3, 0, z - 3.2), (x + 3, 2.4, z + 3.6), Pl); m.b((x - 2.3, 2.6, z + 2.3), (x + 2.3, 3.2, z + 2.55), am, glow=True)
    m.b((-6.6, y - 1.2, -9.4), (6.6, y + 4, 9.4), P); m.b((-7.4, y + 2, -8), (7.4, y + 6.6, -1), P); m.b((-7.6, y + 1.6, 0), (7.6, y + 7.4, 8.8), P); m.b((-6.8, y + 3, -1.2), (6.8, y + 6, .2), am, glow=True); m.b((-5.6, y - 2.4, -7), (5.6, y - 1, 7), S)
    for q in (1, -1): glyphe((q * 7.62, y + 2.6, 7.6 if q > 0 else 1.2), (0, 0, -q), (0, 1, 0), ("#########", "#.......#", "#.#####.#", "#.#...#.#", "###...###"), .7); m.b((q * 6.9, y + 5.6, -7.6), (q * 8.2, y + 8.2, -1.4), Pl); m.b((q * 7.1, y + 6.6, .6), (q * 8.6, y + 9, 8), Pl)
    # stèle : trois blocs qui se détachent, sommet brisé
    m.b((-4.6, y + 6, -7), (4.6, y + 9.4, 1.4), Pl); m.b((-3.8, y + 9.2, -5.8), (3.8, y + 9.9, .2), am, glow=True)
    with m.g(ONDE, (0, y + 10, -3), 1.4, 0, "z"):
        m.b((-3.9, y + 9.8, -5.6), (3.9, y + 20, -.2), P); m.b((-4.4, y + 13, -6), (4.4, y + 14.2, .2), Pl); glyphe((-2.5, y + 10.6, -.16), (1, 0, 0), (0, 1, 0), ("..####..", ".#....#.", "#..##..#", "#.#..#.#", "#..##..#", ".#....#.", "..####..", "...##...", "########"), .62); glyphe((2.5, y + 14.8, -5.64), (-1, 0, 0), (0, 1, 0), ("########", "#......#", "#.####.#", "#.#..#.#", "#.#..#.#", "...##..."), .62)
        with m.at(0, y + 20, -3, rz=9): m.b((-3.4, .1, -2.4), (1.2, 3.4, 2.4), P); m.b((-2.6, 3.2, -1.9), (-.4, 5, 1.8), P)
    for i, (x, h_, z, e, r) in enumerate(((3.4, 22.4, -2, 1.7, 20), (5.6, 19.4, -4, 1.2, 50), (-5.6, 18, 1, 1.3, 10), (4.8, 25, -1, 1, 70), (-4.8, 23, -4.6, .9, 35))):
        with m.g(ONDE, (0, y + 12, -3), 5, i / 5, "y"):
            with m.at(x, y + h_, z, ry=r, rz=r * .6): m.b((-e, -e * .8, -e), (e, e * .8, e), P); m.b((-e * .5, -e * .9, -e * .5), (e * .5, e * .9, e * .5), am, glow=True)
    m.b((-3, y + 1, 9), (3, y + 5, 11), S)
    with m.g(TETE, (0, y + 4, 10), 1):
        m.b((-4.2, y, 10.6), (4.2, y + 8.6, 15.6), P); m.b((-4.8, y + 6.4, 10), (4.8, y + 9.6, 16.4), Pl); m.b((-3.2, y + 9.2, 10.8), (3.2, y + 11.4, 14.6), P); m.b((-1.4, y + 11, 11.6), (1.4, y + 13.4, 13.6), Pl); m.b((-3.4, y + .8, 15.4), (3.4, y + 6.6, 17), P); m.b((-.9, y + 1.6, 16.8), (.9, y + 6.4, 18.2), Pl); m.b((-3.2, y + 4.2, 16.85), (3.2, y + 5.2, 17.15), "n"); 
        for q in (1, -1): m.b((q * 1.3, y + 4.35, 17), (q * 3, y + 5.05, 17.35), am, glow=True); m.b((q * 4.1, y + 1, 11.4), (q * 5.4, y + 6, 14.4), Pl); glyphe((q * 4.24 if q > 0 else -4.24, y + .5, 15.2 if q > 0 else 11.4), (0, 0, -q), (0, 1, 0), ("#",), .6)
        glyphe((-1.2, y + 7.2, 16.42), (1, 0, 0), (0, 1, 0), ("#..#", ".##."), .6)
        with m.g(GUEULE, (0, y, 12), 4): m.b((-3, y - 1.6, 11.4), (3, y - .2, 16.6), Pl); m.b((-2.4, y - .3, 12), (2.4, y + .1, 16), am, glow=True)
    m.chaine([(0, y + 2, -9.4), (0, y + 1.4, -12.6), (0, y + 2, -15.8), (0, y + 3.4, -18.6)], [(4, 4), (3.2, 3.2), (2.6, 2.6), (2.2, 2.2)], P, -.3, lambda i, L, w, h_: m.b((-w * .25, -h_ * .25, -.6), (w * .25, h_ * .25, .8), am, glow=True), QUEUE, 9, 0, .1, "y")
