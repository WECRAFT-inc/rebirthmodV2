# ================================================================ les cuirassés : carapaces, plaques et pinces
@espece
def cloporte_de_tourbe(m):
    """Quatorze plaques qui se chevauchent, un jardin de champignons entre elles, et sept paires de pattes qui pressent le pas."""
    br = robe("#f0cf9c", "#d8a468", "#b87848", "#8f5436", "#653a2a", "#43271f"); C = peau("chitine", br, taches=(("#6f8a3a", .70, 3.2),)); Cb = peau("chitine", robe("#d8a468", "#a8683e", "#7a4630")); V_ = peau("chair", robe("#c9a884", "#eed6b4")); L_ = peau("os", robe("#7a4a32", "#c08a5c", "#efc894")); mo = peau("poil", robe("#b8c85a", "#7f9a3a", "#547030", "#3a5228"), meche=(1.4, 2.2)); n = 7
    pts = [(0, 3.2 + 2.0 * math.sin(math.pi * min(1, .10 + i / n * .84)), 8.6 - i * 2.7) for i in range(n + 1)]; W = [4.4, 5.8, 6.7, 7, 6.8, 6.1, 5, 3.6]
    m.b((-3.6, 1.6, -9), (3.6, 3.8, 8.4), V_)
    for i in range(n):
        a, b = pts[i], pts[i + 1]; w = (W[i] + W[i + 1]) / 2; h_ = 2.6
        with m.rep(a, b):
            for q in (1, -1):                                                            # deux demi-plaques par anneau : quatorze en tout
                with m.at(0, h_ * .52, 0, rz=-q * 17): m.b((min(0, q * w * .86), -h_ * .5, -.9), (max(0, q * w * .86), h_ * .42, 2.9), C, gy=(-h_ * 1.6, h_ * .5)); m.b((min(q * .5, q * w * .7), h_ * .36, -.4), (max(q * .5, q * w * .7), h_ * .72, 2.2), avec(C, clair=.4), gy=(-h_ * 1.6, h_ * .7))
                with m.at(q * w * .80, -.1, 0, rz=-q * 58): m.b((min(0, q * 3.4), -.6, -.5), (max(0, q * 3.4), .7, 2.7), Cb); m.b((min(q * 2.8, q * 3.9), -.5, -.1), (max(q * 2.8, q * 3.9), .5, 2), avec(Cb, clair=.6))
            m.b((-.7, h_ * .6, -.5), (.7, h_ * 1.02, 2.5), avec(C, clair=.7), gy=(-3, h_))
    for x, y1, z, w, d in ((1.6, 8.1, 2, 4, 3), (-2.4, 7.9, -1.6, 4.4, 3.6), (.8, 7.6, -4.4, 3.6, 2.6), (-1.4, 7.6, 4.8, 3, 2.4)): m.b((x - w / 2, y1 - .9, z - d / 2), (x + w / 2, y1 + .3, z + d / 2), mo)
    for i, (x, y1, z, h_, r_, c, g_, rx, rz) in enumerate(((1.8, 8, 2, 3.6, 2.2, "#3aa8a0", "cyan", 4, -8), (-2.2, 7.8, -1.4, 4.8, 2.6, "#3aa8a0", "cyan", -8, 10), (.6, 7.8, -4.4, 2.6, 1.7, "#58c8b0", "cyan", -16, -6), (3.4, 7.2, -.4, 2, 1.3, "#58c8b0", None, 0, -26), (-3.8, 7, 1.6, 2, 1.4, "#3aa8a0", None, 0, 28), (-1, 7.8, 4.8, 1.8, 1.2, "#58c8b0", None, 20, 8))): m.champignon(x, y1 - .4, z, h_, r_, c, "#d8e8d0", "#c8fff0", rx, rz, g_)
    for i in range(7):
        for q in (1, -1):
            z = 6.8 - i * 2.3; w = 3 + 1.2 * math.sin(math.pi * i / 6)
            m.patte(((q * w, 2.6, z), (q * (w + 3), 3, z + (3 - i) * .3), (q * (w + 4.6), .3, z + (3 - i) * .55)), ((1.1, 1.1), (.8, .8), (.5, .5)), L_, 20, (i * .18 + (0 if q > 0 else .5)) % 1, 9, axe="y")
    with m.g(TETE, (0, 3, 8.4), .8):
        m.b((-3.6, 1.4, 8.4), (3.6, 5.6, 11.8), C); m.b((-4.2, 4.6, 7.8), (4.2, 6.4, 11), C, gy=(0, 6)); m.b((-2.6, 1, 11.4), (2.6, 4, 13), Cb); m.b((-1.4, .4, 12.4), (1.4, 1.8, 13.8), L_)
        for q in (1, -1):
            m.b((q * 2.4, 3.2, 10), (q * 4.2, 5.2, 12.2), peau("ecaille", robe("#1e1a22", "#4a3a4a", "#8a6a70"), taille=(2, 2))); m.b((q * 4.1, 4.4, 11.2), (q * 4.35, 4.9, 11.8), "led_white", glow=True)
            with m.g(GUEULE, (q * .9, 1, 13.2), 12 * q, 0, "y"): m.griffe(q * .9, 1, 13, 1.7, L_, .8, ry=q * 20)
            with m.g(ONDE, (q * 1.8, 4.6, 12), 8, .3 if q > 0 else 0, "x"): m.chaine([(q * 1.8, 4.6, 12), (q * 3.4, 6.8, 13.8), (q * 5.4, 7.4, 16), (q * 7, 6.4, 18.4), (q * 7.6, 4.8, 20)], [(.8, .8), (.65, .65), (.55, .55), (.4, .4), (.25, .25)], L_, .15, lambda i, L, w, h_: m.b((-w * .65, -w * .65, L * .82), (w * .65, w * .65, L * 1.04), Cb))
    with m.g(QUEUE, (0, 2.6, -9.6), 8, 0, "y"):
        m.b((-2.6, 1.4, -12), (2.6, 4.6, -9.4), C)
        for q in (1, -1): m.griffe(q * 1.4, 2.4, -11.6, 4, L_, .9, ry=180 - q * 22, courbe=-10)

@espece
def salamandre_de_croute(m):
    """Salamandre des laves : cuir de basalte sillonné, crête de flammes entre des épines, six pattes à coussinets, braise sous le ventre."""
    ba = robe("#1a1a24", "#2a2c3a", "#3e4356", "#586074", "#7e8894", "#aeb8b2"); B_ = peau("strie", ba, axe=2, bande=(2, 4), trait=(4., 1.6), pente=.1); fe = robe("#fff2a0", "#ffb838", "#ff7a1c", "#d8380e", "#7a160c"); V_ = peau("lueur", robe("#7a160c", "#e04a10", "#ff9a2c", "#ffe070")); K = peau("os", robe("#3a3a46", "#747a86", "#c0c4bc")); Bl = avec(B_, axe=2); fl = lambda w, h_, s_: im_flamme(w, h_, fe[::-1], s_)
    def feu(i, L, w, h_):
        m.b((-w * .40, -h_ / 2 - .3, 0), (w * .40, -h_ / 2 + .5, L), V_)
        for q in (1, -1): m.b((q * (w / 2 - .3), -h_ * .1, .2), (q * (w / 2 + .5), h_ * .36, L - .3), B_); m.b((q * (w / 2 + .1), -h_ * .2, L * .3), (q * (w / 2 + .42), -h_ * .08, L * .8), "led_orange", glow=True)
        m.b((-w * .3, h_ / 2 - .3, .2), (w * .3, h_ / 2 + .5, L - .2), avec(B_, clair=.4))
    corps = [(0, 3.6, 8), (0, 4, 4.4), (0, 3.8, .6), (0, 3.8, -3.2), (0, 3.6, -6.8)]; m.chaine(corps, [(5.6, 3.8), (7, 4.8), (6.6, 4.4), (6.6, 4.4), (5, 3.8)], B_, .5, feu)
    m.crete([(0, 5.9, 7), (0, 6.3, 4.8), (0, 6.3, 2.6), (0, 6.1, .4), (0, 6.1, -1.8), (0, 6, -4), (0, 5.8, -6.2)], lambda t: 3.4 + 2.4 * math.sin(math.pi * (t * .9 + .1)), K, fl, .7, -30, glow=True)
    pq = [(0, 3.6 - .05 * i + .035 * i * i, -6.4 - i * 2.3) for i in range(9)]; sq = [(4.6, 3.6), (3.9, 3.1), (3.3, 2.7), (2.8, 2.3), (2.3, 2), (1.9, 1.7), (1.5, 1.4), (1.1, 1.1), (.7, .7)]
    def queue(i, L, w, h_):
        feu(i, L, w, h_); m.pointe(0, h_ / 2, L * .5, 2.6 - i * .16, .55, K, 2, rx=34)
        for q in (1, -1): m.pointe(q * w / 2, 0, L * .3, 2.7 - i * .2, .5, K, 1, rz=-q * 90, rx=0); m.plan(((q * w / 2, 0, L * .3), (q * w / 2, 0, L * 1.2), (q * (w / 2 + 2.6 - i * .2), 0, L * 1.2), (q * (w / 2 + 2.6 - i * .2), 0, L * .3)), fl(m.px(L), m.px(2.6 - i * .2), i * 3 + (q > 0)), True)
        m.plan(((0, h_ / 2, L * .4), (0, h_ / 2, L * 1.4), (0, h_ / 2 + 2.3 - i * .16, L * 1.7), (0, h_ / 2 + 2.3 - i * .16, L * .7)), fl(m.px(L), m.px(2.3), 40 + i), True)
    m.chaine(pq, sq, B_, .4, queue, QUEUE, 7, 0, .09, "y", crois=1.05, dernier=lambda: [m.croix(0, pq[-1][1] - .4, pq[-1][2] - .4, 2.6, 4.4, lambda k_: fl(m.px(2.6), m.px(4.4), 70 + k_), True, rx=-70)])
    for i, (z, av) in enumerate(((5.8, 1.4), (.4, 0), (-5, -1.6))):
        for q in (1, -1):
            f_ = (q * 7.6, .9, z + av * 1.6)
            def pied(q=q, f_=f_): m.cc(f_[0], .7, f_[2], 2.5, 1.2, 2.5, Bl); m.cc(f_[0], .12, f_[2], 2, .3, 2, V_); [m.cc(f_[0] + math.cos(a) * 1.5 * q, .6, f_[2] + math.sin(a) * 1.5, 1.05, 1, 1.05, avec(Bl, clair=.6)) for a in (-1.1, -.35, .35, 1.1)]
            m.patte(((q * 2.8, 3.8, z), (q * 5.8, 5, z + av * .6), f_), ((2.2, 2.4), (1.7, 1.8), (1.4, 1.4)), Bl, 26, (i * .33 + (0 if q > 0 else .5)) % 1, 12, pied, axe="y")
    with m.g(TETE, (0, 4, 8), .9):
        m.b((-3.7, 2.6, 7.8), (3.7, 6.4, 12), B_); m.b((-3.4, 2.7, 11.6), (3.4, 5.6, 14.4), B_); m.b((-2.4, 2.8, 14), (2.4, 4.6, 15.6), B_); m.b((-2, 6, 8.4), (2, 7.2, 12.4), avec(B_, clair=.5)); [m.b((q * .7 - .3, 4.4, 15.4), (q * .7 + .3, 4.8, 15.8), "led_orange", glow=True) for q in (1, -1)]
        with m.g(GUEULE, (0, 2.6, 9), 12): m.b((-3.3, 1.2, 8.8), (3.3, 2.5, 14), B_); m.b((-2.2, 1.4, 13.6), (2.2, 2.5, 15), B_); m.b((-2.8, 2.4, 9.4), (2.8, 2.75, 14.2), V_); m.b((-2.6, .9, 9.4), (2.6, 1.4, 13), V_)
        for q in (1, -1):
            m.b((q * 3, 4.6, 9.8), (q * 4.3, 7, 12.2), B_); m.b((q * 4.2, 5, 10.3), (q * 4.5, 6.4, 11.8), "led_amber", glow=True); m.b((q * 4.35, 5.1, 10.9), (q * 4.62, 6.3, 11.2), "n"); m.dents(q * 3.1, 11, q * 2.4, 15, 2.9, 5, .8, K, ep=.4)
            for k_ in range(3):                                                          # branchies de flamme
                with m.g(ONDE, (q * 3.6, 4.4, 8.4), 8 * q, k_ * .15, "y"):
                    with m.at(q * 3.6, 4 + k_ * .8, 8.4, rz=-q * (104 - k_ * 30), ry=q * 34): m.pointe(0, 0, 0, 4.6 - k_ * .5, .6, K, 2); m.plan(((-1.3, .4, -.1), (1.3, .4, -.1), (1.3, 5.4 - k_ * .5, -.1), (-1.3, 5.4 - k_ * .5, -.1)), fl(m.px(2.6), m.px(5), 20 + k_ + 5 * (q > 0)), True)

@espece
def tique_doree(m):
    """Goutte d'ambre sur huit pattes : l'abdomen gonflé luit de l'intérieur, un écusson ciselé, un rostre barbelé."""
    or_ = robe("#fff2b0", "#ffd860", "#e8b030", "#b07a1c", "#6e4614"); C = peau("chitine", or_); am = peau("gelee", robe("#b8600c", "#e89018", "#ffbe3c", "#ffdf80"), alpha=.56, creux=0, clair=.2); Lu = peau("lueur", robe("#c05a08", "#ff9c20", "#ffe48a")); N_ = peau("chitine", robe("#6a4218", "#3c2614", "#22160e")); L_ = peau("os", robe("#5a3814", "#c08a30", "#ffe08a")); y = 5.6
    with m.g(SOUFFLE, (0, y, -4), .05):
        m.cc(0, y + 1.6, -4.4, 6.4, 4.4, 7, Lu); m.cc(0, y + 1.6, -4.4, 4, 5.6, 5, Lu)
        for w, h_, d in ((10.6, 7, 9.4), (8.6, 8.8, 10.6), (9.4, 6, 11.8), (12, 5, 7)): m.cc(0, y + 1.6, -4.4, w, h_, d, am)
        for z, w, h_ in ((-1.4, 10.8, 7.2), (-4.6, 12.2, 9), (-7.8, 9.8, 6.8)): m.b((-w / 2 - .1, y + 1.6 - h_ * .30, z - .35), (w / 2 + .1, y + 1.6 + h_ * .32, z + .35), C, skip=("up", "down")); m.b((-w * .34, y + 1.5 + h_ * .46, z - .35), (w * .34, y + 1.75 + h_ * .52, z + .35), C)
        for x, z in ((2.6, -3), (-2.6, -3), (2.2, -6.2), (-2.2, -6.2), (0, -8.4)): m.cc(x, y + 6.15 - abs(z + 4.4) * .16, z, 1.3, .5, 1.3, N_); m.cc(x, y + 6.3 - abs(z + 4.4) * .16, z, .6, .4, .6, "led_amber", glow=True)
    m.b((-3.6, y - .4, -.6), (3.6, y + 3.4, 4.4), C); m.b((-3, y + 3.2, -1.6), (3, y + 4.6, 3.6), avec(C, clair=.3)); m.b((-1.9, y + 4.4, -1), (1.9, y + 5.4, 2.8), N_); m.b((-1.2, y + 5.2, -.4), (1.2, y + 5.8, 2), C); m.cc(0, y + 5.9, .8, .9, .5, .9, "led_amber", glow=True); m.b((-3, y - 1.2, -6), (3, y, 3.6), N_)
    with m.g(TETE, (0, y + .8, 4), .8):
        m.b((-2, y - .2, 4.2), (2, y + 2.4, 6.6), N_); m.b((-1.4, y + .1, 6.2), (1.4, y + 1.6, 7.8), C); m.b((-.5, y + .2, 7.6), (.5, y + 1, 11), L_, axe=2); [m.b((q * .5 - .3, y + .3, 8.2 + k_ * .9), (q * .5 + .3, y + .8, 8.6 + k_ * .9), N_) for q in (1, -1) for k_ in range(3)]
        for q in (1, -1): m.cc(q * 1.7, y + 1.8, 5.6, .9, .9, 1.1, "n"); m.cc(q * 2, y + 2, 5.8, .4, .4, .4, "led_white", glow=True); m.chaine([(q * 1.6, y + .8, 6.4), (q * 2.6, y + 1, 8.4), (q * 1.8, y + .5, 10)], [(.9, .9), (.8, .8), (.5, .5)], C, .15)
    for i, (z, av) in enumerate(((3.6, 3.8), (1.8, 1.4), (-.2, -1.2), (-2.2, -3.8))):
        for q in (1, -1): x = q * 3; m.patte(((x, y + .4, z), (x + q * 3, y + 3.4, z + av * .5), (x + q * 6, y - 1, z + av), (x + q * 6.8, .3, z + av * 1.2)), ((1.3, 1.3), (1.1, 1.1), (.8, .8), (.5, .5)), lambda k_: C if k_ != 1 else N_, 20, (i * .25 + (0 if q > 0 else .5)) % 1, 10, lambda x=x, q=q, z=z, av=av: [m.griffe(x + q * 6.8, .3, z + av * 1.2, 1, L_, .4, ry=q * 90 + s_ * 26) for s_ in (1, -1)], axe="y", plis=lambda k_, L, a, b: m.b((-a[0] / 2 - .12, -a[1] / 2 - .12, L * .3), (a[0] / 2 + .12, a[1] / 2 + .12, L * .5), N_ if k_ != 1 else C))

@espece
def scarabee_dynamo(m):
    """Scarabée-bobine : élytres d'or irisé entrouverts sur un enroulement de cuivre, cornes en diapason où saute l'arc."""
    or_ = robe("#fff0b0", "#f4c050", "#d08a28", "#8f5a2a", "#4a3a4a", "#2a3a5a"); E_ = peau("chitine", or_, taches=(("#2f8a90", .62, 3.4),)); C = peau("chitine", robe("#e0a040", "#8f5a2a", "#4a3440")); N_ = peau("chitine", robe("#4a4456", "#2c2836", "#1a1822")); Cu = peau("strie", robe("#7a3a20", "#c8703a", "#ffb070"), axe=0, trait=(3., 1.)); L_ = peau("os", robe("#3a2c34", "#8a6a4a", "#e0b870")); y = 4
    m.b((-5.4, y - 1.4, -9), (5.4, y + 2.4, 5), N_); m.b((-4.6, y + 2, -8.4), (4.6, y + 4, 4.4), N_); m.b((-1.6, y + 3.6, -9), (1.6, y + 4.6, 5), "led_amber", glow=True)
    for q in (1, -1):                                                                   # élytres, en trois coques chacun
        with m.at(q * 1.2, y + 3.6, 4.6, rz=q * -9, ry=q * 5):
            for x0, x1, h0, h1, z0, z1 in ((0, 4.4, 0, 3.4, -13.4, 0), (3.6, 6, -2.6, 2, -12.4, -.8), (.8, 4, 3, 4.2, -11.6, -1.6)): m.b((min(q * x0, q * x1), h0, z0), (max(q * x0, q * x1), h1, z1), E_, gy=(-4, 4.4))
            m.b((min(q * .2, q * 3.4), .4, -15), (max(q * .2, q * 3.4), 2.4, -13), E_, gy=(-4, 4.4)); [m.b((min(q * 5.9, q * 6.15), -1.6 + k_ * 1.1, -11), (max(q * 5.9, q * 6.15), -1.3 + k_ * 1.1, -2), "led_amber", glow=True) for k_ in (0, 2)]; [m.b((q * (1.6 + k_ * 1.3) - .15, 3.3, -12), (q * (1.6 + k_ * 1.3) + .15, 4.45 - k_ * .2, -1), avec(E_, clair=-1)) for k_ in range(2)]
        m.plan(((q * 1.4, y + 4.4, -9), (q * 6.6, y + 4, -9.6), (q * 5.4, y + 3.4, -16.6), (q * .8, y + 4, -17)), im_insecte(m.px(5.2), m.px(7.4), "#ffe9b0", "#8a5a2a", 3), alpha=.8)
    for i in range(7): z = 3 - i * 1.75; w = 4.4 + .8 * math.sin(math.pi * i / 6); m.b((-w / 2, y + 4.4, z - .55), (w / 2, y + 8 + .8 * math.sin(math.pi * i / 6), z + .55), Cu)                 # bobine
    m.b((-1, y + 5, -9.6), (1, y + 7.2, 4.6), "led_amber", glow=True); [m.cc(0, y + 6.2, z, 3, 3.6, 1, N_) for z in (4.4, -9.6)]
    with m.g(TETE, (0, y + 1.6, 5), .7):
        m.b((-5, y - .8, 5), (5, y + 4, 8.6), E_, gy=(-1, 9)); m.b((-3.4, y + 3.6, 5.4), (3.4, y + 5.4, 8.2), E_, gy=(-1, 9)); m.b((-3, y - .6, 8.2), (3, y + 2.6, 11), C); m.b((-2.2, y - .2, 10.6), (2.2, y + 1.6, 12.4), N_)
        for q in (1, -1):
            m.b((q * 2.8, y + .8, 8.8), (q * 4, y + 2.6, 10.6), peau("ecaille", robe("#141a28", "#1f5a68", "#3fa8a8"), taille=(2, 2))); m.griffe(q * 1.4, y - .1, 11.8, 2, L_, .9, ry=q * 18)
            m.chaine([(q * .9, y + 4.4, 8), (q * 1.4, y + 7, 10.6), (q * 2.2, y + 10, 11.8), (q * 2.2, y + 13, 11.4)], [(1.5, 1.7), (1.3, 1.4), (1.1, 1.1), (.8, .8)], L_, .3, lambda i, L, w, h_: m.b((-w / 2 - .2, -h_ / 2 - .2, L * .3), (w / 2 + .2, h_ / 2 + .2, L * .6), Cu)); m.cc(q * 2.2, y + 13.4, 11.4, 1.4, 1.4, 1.4, "led_white", glow=True)
            with m.g(ONDE, (q * 2, y + 1.6, 10.6), 9, .2 if q > 0 else 0, "x"): m.chaine([(q * 2, y + 1.6, 10.6), (q * 4.4, y + 2.6, 12.4), (q * 5.8, y + 2, 14.4)], [(.6, .6), (.5, .5), (.5, .5)], N_, .1); [m.b((q * 5.8 - .2, y + 1.6 + k_ * .5, 14.2), (q * 5.8 + .2, y + 1.9 + k_ * .5, 16), L_) for k_ in range(3)]
        for h_, s_ in ((11, 3), (12.6, 8)):
            with m.g(ONDE, (0, y + h_, 11.6), 5, s_ / 9, "x"): m.plan(((-2.1, y + h_ - 1, 11.6), (2.1, y + h_ - 1, 11.6), (2.1, y + h_ + 1, 11.6), (-2.1, y + h_ + 1, 11.6)), im_eclair(m.px(2), m.px(4.2), "#fffbe0", "#ffb838", s_).rotate(90, expand=True), True)
    for i, (z, av) in enumerate(((3.6, 3), (-1.4, 0), (-6, -3.4))):
        for q in (1, -1): x = q * 4.8; m.patte(((x, y - .2, z), (x + q * 3.4, y + 1.6, z + av * .4), (x + q * 5, 1.4, z + av), (x + q * 5.8, .3, z + av * 1.4)), ((1.8, 2), (1.5, 1.6), (.9, .9), (.6, .6)), lambda k_: N_ if k_ != 1 else C, 24, (i * .33 + (0 if q > 0 else .5)) % 1, 10, lambda x=x, q=q, z=z, av=av: [m.griffe(x + q * 5.8, .3, z + av * 1.4, 1.2, L_, .45, ry=q * 90 + s_ * 28) for s_ in (1, -1)], axe="y", plis=lambda k_, L, a, b: [m.pointe(0, .4, L * (.3 + .3 * j), 1, .35, L_, 1) for j in range(2)] if k_ == 1 else None)

@espece
def crabe_diamant(m):
    """Crabe de graphite qui porte une géode : gerbe de diamants, une pince de broyeur et une de cisaille, yeux sur tiges."""
    gr = robe("#b8c4d8", "#7e8ca4", "#566078", "#3c4256", "#272a3a", "#181a26"); C = peau("roche", gr, bloc=(6, 5), points=(("#c8f4ff", .02),)); Cl = peau("chitine", robe("#9aa8c0", "#5e6a84", "#363c50")); X_ = peau("gelee", robe("#1f9ae0", "#4cd4ff", "#9cf2ff", "#e4ffff"), alpha=.66, creux=0, clair=.4); K = peau("os", robe("#4a5268", "#a8b4c8", "#f0f8ff")); y = 5
    m.b((-6.8, y - 2, -6), (6.8, y + 1.4, 6), Cl); m.b((-8, y + .8, -6.6), (8, y + 3.4, 6.4), C); m.b((-6.6, y + 3, -5.6), (6.6, y + 5, 5), C); m.b((-4.6, y + 4.6, -4.4), (4.6, y + 6.2, 3.4), C)
    for q in (1, -1): [m.pointe(q * 7.6, y + 2, 4.6 - k_ * 2.6, 2.6 - abs(k_ - 1) * .5, 1.2, C, 2, rz=-q * (72 + k_ * 8)) for k_ in range(4)]
    for i in range(5): m.pointe(-4 + i * 2, y + 2.6, 6, 1.8, 1, C, 1, rx=68)
    # géode : grands prismes à cœur lumineux, éclats autour
    for x, z, h_, e, rx, rz, c in ((0, -.6, 13, 3, -6, 3, 1), (-3, .8, 9, 2.4, 10, 22, 1), (3.2, -1.4, 10, 2.5, -14, -20, 1), (-1.8, -3.8, 8, 2.1, -28, 12, 1), (2, 2.6, 6.4, 1.9, 24, -14, 1), (-4.8, -2, 5.4, 1.7, -8, 44, 0), (5, 1.4, 5.4, 1.7, 8, -46, 0), (.4, 4, 4, 1.5, 44, 4, 0), (-3, 3.4, 4, 1.4, 34, 34, 0), (4, -4, 4.6, 1.5, -38, -30, 0), (0, -5, 4.4, 1.5, -52, 0, 0)): m.cristal(x, y + 5.4 - (abs(x) + abs(z)) * .18, z, h_, e, X_, "white" if c else None, rx, rz, (x * 31) % 45)
    for i in range(4):
        for q in (1, -1):
            z = 4 - i * 2.8; av = (3.4, 1.2, -1.2, -3.8)[i]; x = q * 6.4
            m.patte(((x, y - .2, z), (x + q * 4, y + 3, z + av * .4), (x + q * 7.4, y - 1.4, z + av), (x + q * 8.8, .2, z + av * 1.3)), ((2, 2.2), (1.7, 1.8), (1.2, 1.2), (.6, .6)), lambda k_: Cl if k_ % 2 else C, 20, (i * .25 + (0 if q > 0 else .5)) % 1, 10, axe="y", plis=lambda k_, L, a, b: m.pointe(0, a[1] / 2 - .2, L * .8, 1.2, .7, C, 1) if k_ < 2 else None)
    for q, k_ in ((1, 1.25), (-1, .85)):                                                # pinces : le broyeur à droite, la cisaille à gauche
        with m.g(ONDE, (q * 5.6, y, 5), 5 * q, .2 if q > 0 else 0, "y"):
            m.chaine([(q * 5.4, y, 4.6), (q * 9.4, y + .6, 7.4), (q * 9, y + .6, 11)], [(2.2 * k_, 2.4 * k_), (2.3 * k_, 2.6 * k_), (2.6 * k_, 3 * k_)], Cl, .4, lambda i, L, w, h_: m.b((-w * .3, h_ / 2 - .3, .4), (w * .3, h_ / 2 + .7, L - .4), C)); ox, oz = q * 8.6, 11
            m.b((ox - 2.4 * k_, y - 2 * k_, oz), (ox + 2.4 * k_, y + 3.2 * k_, oz + 5 * k_), C); m.b((ox - 2 * k_, y + 2.8 * k_, oz + .6), (ox + 2 * k_, y + 4 * k_, oz + 4.2 * k_), C); m.cristal(ox, y + 3.6 * k_, oz + 2.4 * k_, 3 * k_, 1.1, X_, rx=-20); m.b((ox - 1.5 * k_, y - 1.9 * k_, oz + 4.6 * k_), (ox + 1.5 * k_, y + .2, oz + 9 * k_), Cl); [m.b((ox - .5 * k_, y, oz + (5.4 + j * 1.2) * k_), (ox + .5 * k_, y + .8 * k_, oz + (6.1 + j * 1.2) * k_), K) for j in range(3)]
            with m.g(GUEULE, (ox, y + 2 * k_, oz + 4.6 * k_), -11, 0, "z") if 0 else m.g(ONDE, (ox, y + 2 * k_, oz + 4.4 * k_), 9, .4, "x"):
                with m.at(ox, y + 2 * k_, oz + 4.4 * k_, rx=-14): m.b((-1.4 * k_, -.9 * k_, 0), (1.4 * k_, 1.1 * k_, 3.4 * k_), C); m.b((-1 * k_, -.9 * k_, 3 * k_), (1 * k_, .6 * k_, 5.4 * k_), Cl); [m.b((-.5 * k_, -1.7 * k_, (.8 + j * 1.3) * k_), (.5 * k_, -.8 * k_, (1.5 + j * 1.3) * k_), K) for j in range(3)]
    with m.g(TETE, (0, y + 2, 5.6), .3):
        for q in (1, -1): m.chaine([(q * 1.8, y + 2.6, 5.8), (q * 2.2, y + 5, 7.6), (q * 2.4, y + 6.6, 8)], [(1, 1), (.9, .9), (.9, .9)], Cl, .2); m.cc(q * 2.4, y + 7.4, 8.1, 1.9, 1.9, 1.9, "n"); m.cc(q * 2.5, y + 7.6, 8.7, 1.1, 1.1, 1, "led_cyan", glow=True); m.tentacule((q * .8, y + 2, 6.4), (q * .5, .8, .8), 4, 7, (.5, .2), K, ONDE, 7, .1, (q * .1, .02, .02))
        for i in range(4): x = -1.8 + i * 1.2; m.b((x - .5, y - 1.8, 6), (x + .5, y + 1, 7), Cl if i % 2 else C)
