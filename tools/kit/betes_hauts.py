# ================================================================ les hauts sur pattes
@espece
def bal_masque(m):
    """Danseuse de cendre : trois jambes de pointe, jupes de cendre en volants où couve la braise, masque de porcelaine fêlé."""
    ce = robe("#ffffff", "#ece6f2", "#c8bedb", "#9a8fb4", "#6a5f86", "#3e3656"); P = peau("chair", ce, creux=2.2); Po = peau("chair", robe("#e6dcd8", "#fbf4ee", "#ffffff"), creux=1.6); O = peau("os", robe("#4a4062", "#8a7fa6", "#d4cce4")); ju = robe("#ff8a50", "#c85a6a", "#7a5080", "#6a5f86", "#9a8fb4", "#c8bedb"); vo = robe("#c8bedb", "#9a8fb4", "#6a5f86", "#3e3656"); y = 20
    for i in range(3):
        a = i * 2 * math.pi / 3 + math.pi / 2; c, s_ = math.cos(a), math.sin(a)
        m.patte(((c * 1.8, y, s_ * 1.8), (c * 5.4, y - 6.4, s_ * 5.4), (c * 4, 6.4, s_ * 4), (c * 4.6, .4, s_ * 4.6)), ((1.7, 1.7), (1.2, 1.2), (.9, .9), (.5, .5)), lambda k_: P if k_ else O, 18, i / 3, 12, lambda c=c, s_=s_: m.b((c * 4.6 - .5, 0, s_ * 4.6 - .5), (c * 4.6 + .5, .9, s_ * 4.6 + .5), O), plis=lambda k_, L, a_, b: m.b((-a_[0] / 2 - .3, -a_[1] / 2 - .3, -.5), (a_[0] / 2 + .3, a_[1] / 2 + .3, .7), O) if k_ else None)
    # jupes : trois étages de huit pans
    for e, (yb, r0, h_, inc, w) in enumerate(((y + 1.4, 2.6, 9.4, 27, 5.2), (y + 3.4, 2.2, 6.8, 36, 4.4), (y + 5, 1.8, 4.6, 46, 3.6))):
        for i in range(8):
            with m.g(ONDE, (0, yb, 0), 2.4, (i / 8 + e * .2) % 1, "x" if i % 2 else "z"):
                with m.at(0, yb, 0, ry=i * 45 + e * 22):
                    with m.at(0, 0, r0, rx=-inc): m.plan(((-w * .62, -h_, 0), (w * .62, -h_, 0), (w * .34, 0, 0), (-w * .34, 0, 0)), im_frange(m.px(w * 1.1), m.px(h_), ju, e * 20 + i, .55, 2))
    m.b((-2.4, y - .6, -2), (2.4, y + 3, 2), P); m.b((-1.8, y + 2.6, -1.5), (1.8, y + 5.4, 1.5), O); m.b((-2.5, y + 5, -1.7), (2.5, y + 9, 1.7), P); [m.b((-2.1 + k_ * .1, y + 5.4 + k_ * 1, 1.6), (2.1 - k_ * .1, y + 5.8 + k_ * 1, 1.95), Po) for k_ in range(4)]; m.b((-.3, y + 3, 1.4), (.3, y + 9, 2), "led_orange", glow=True)
    for i in range(10):                                                                  # collerette
        with m.at(0, y + 9, 0, ry=i * 36):
            with m.at(0, 0, 1.2, rx=62): m.plan(((-1.5, 0, 0), (1.5, 0, 0), (1.9, 4.2, 0), (-1.9, 4.2, 0)), im_nageoire(m.px(3.4), m.px(4.2), robe("#6a5f86", "#c8bedb", "#ffffff"), 40 + i, 3, .3, None, "plein"))
    for q in (1, -1):                                                                    # bras longs, mains en éventail
        with m.g(ONDE, (q * 2.4, y + 8.4, 0), 7 * q, .1 if q > 0 else .5, "z"):
            m.chaine([(q * 2.4, y + 8.4, 0), (q * 6.4, y + 6, 1.4), (q * 7.8, y + 10.6, 3.6), (q * 8.8, y + 12.4, 4.4)], [(1.2, 1.2), (.9, .9), (.7, .7), (.6, .6)], lambda i: P if i % 2 == 0 else O, .2); [m.griffe(q * 8.8, y + 12.4, 4.4, 2.6, Po, .4, rx=-60, ry=q * 60 + d_ * 24, courbe=-20) for d_ in (-1, 0, 1)]
            m.frange((q * 3, y + 8, .3) if q > 0 else (q * 6.4, y + 6, 1.4), (q * 6.4, y + 6, 1.4) if q > 0 else (q * 3, y + 8, .3), 6, ju[1:], .3)
    with m.g(TETE, (0, y + 9.4, .4), 1):
        m.b((-.8, y + 8.8, -.6), (.8, y + 11.4, .9), O); m.b((-3, y + 11, -2.4), (3, y + 18, 1.6), avec(P, clair=-.6)); m.b((-3.4, y + 10.8, 1.4), (3.4, y + 18.6, 2.6), Po); m.b((-2.7, y + 9.8, 1.5), (2.7, y + 11, 2.7), Po); m.b((-2.8, y + 18.4, 1.3), (2.8, y + 19.4, 2.5), Po); m.b((-.5, y + 13, 2.5), (.5, y + 15.4, 3.3), Po)
        for q in (1, -1):
            m.b((q * .9, y + 14.8, 2.5), (q * 2.8, y + 15.9, 2.75), "n"); m.b((q * 1.2, y + 15.05, 2.7), (q * 2.3, y + 15.5, 2.9), "led_orange", glow=True); m.b((q * .8, y + 16.4, 2.5), (q * 2.9, y + 16.8, 2.8), peau("chair", robe("#7a5080", "#a878a8")))
            for i, (L, rz, rx) in enumerate(((7.4, 14, -12), (6, 40, -20), (4.4, 68, -24))):    # ramure de cendre
                with m.at(q * 2, y + 17.6 - i * 1.6, -.6, rz=-q * rz, rx=rx): m.chaine([(0, 0, 0), (0, L * .5, .3), (q * .6, L, -.4)], [(1, 1), (.7, .7), (.35, .35)], O, .2, haut=(0, 0, 1)); m.croix(0, L * .55, 0, 3.4, 3.8, lambda k_, i=i: im_corail(m.px(3.4), m.px(3.8), robe("#6a5f86", "#c8bedb", "#ffffff"), 60 + i * 5 + k_ + 3 * (q > 0), 3, .9)); m.cc(q * .6, L + .1, -.4, .6, .6, .6, "led_orange", glow=True)
        m.b((-.8, y + 11.8, 2.5), (.8, y + 12.4, 2.8), "n"); m.b((1.7, y + 12, 2.55), (2, y + 14.8, 2.72), "violet"); m.b((1.6, y + 11.6, 2.55), (2.1, y + 12.1, 2.75), "violet"); [m.b((-2.6 + k_ * .5, y + 17.6 - k_ * .75, 2.55), (-2.2 + k_ * .5, y + 18.4 - k_ * .75, 2.68), "n") for k_ in range(3)]
        for x, L in ((-2.4, 9), (-.8, 11.4), (.8, 12), (2.4, 9.6)): m.tentacule((x, y + 17, -2.4), (x * .05, -.7, -.7), 4, L, (1.2, .5), lambda k_: peau("chair", ce[::-1][k_:k_ + 4]), TENT, 8, x * .1, (0, -.12, .06), lambda: m.plan(((-.9, 0, 0), (.9, 0, 0), (.9, 0, 3), (-.9, 0, 3)), im_flamme(m.px(1.8), m.px(3), ju[:4][::-1], 5)))

@espece
def jardinier(m):
    """Vieux jardinier d'écorce : chapeau de grandes feuilles pourpres, barbe de racines, hotte de plantes gourmandes, une graine lumineuse au creux de la main."""
    ec = robe("#c8a880", "#9a7452", "#6e4e38", "#4c3428", "#33231e"); E_ = peau("strie", ec[::-1], axe=1, bande=(2, 4), trait=(5., 1.4), pente=.1); fe = robe("#ffd0c0", "#f08088", "#d05070", "#982f58", "#5a1f42"); F_ = peau("poil", fe, meche=(1.6, 4.)); mo = robe("#c8d860", "#8aa83c", "#5a7a30", "#3a5428"); Mo = peau("poil", mo, meche=(1.5, 2.6)); Os = peau("os", robe("#6a4a34", "#b08a5c", "#e8d0a0")); y = 18
    for i in range(3):
        a = i * 2 * math.pi / 3 + math.pi / 2; c, s_ = math.cos(a), math.sin(a)
        def racines(c=c, s_=s_):
            x, z = c * 6, s_ * 6; m.cc(x, .8, z, 2.2, 1.6, 2.2, E_); [m.griffe(x, .7, z, 3, E_, 1, ry=math.degrees(math.atan2(math.cos(g_), math.sin(g_))) + 0, rx=4, courbe=10) for g_ in (a + .0, a + .9, a - .9, a + 2.4)]
        m.patte(((c * 2.4, y, s_ * 2.4), (c * 6.6, y - 6, s_ * 6.6), (c * 6, 1.2, s_ * 6)), ((2.8, 2.8), (2.2, 2.2), (1.8, 1.8)), avec(E_, axe=2), 18, i / 3, 10, racines, plis=lambda k_, L, a_, b: (m.b((-a_[0] / 2 - .3, -a_[1] / 2 - .3, -.6), (a_[0] / 2 + .3, a_[1] / 2 + .3, .9), avec(E_, axe=2, clair=.4)), m.b((-a_[0] / 2 - .2, a_[1] / 2 - .5, L * .3), (a_[0] / 2 - .3, a_[1] / 2 + .4, L * .7), Mo) if k_ == 0 else None))
    m.b((-3.6, y - 1.4, -3), (3.6, y + 4, 3), E_); m.b((-3, y + 3.6, -2.6), (3, y + 9, 2.6), E_); m.b((-3.9, y + 2, -3.3), (3.9, y + 4.6, 3.3), Mo, gy=(y - 2, y + 5)); m.b((-3.4, y + 7, -3), (3.4, y + 9.6, 3), Mo, gy=(y + 2, y + 10))
    for a, b, h_ in (((-3.9, y + 2.4, 3.35), (3.9, y + 2.4, 3.35), 5), ((3.95, y + 2.4, -3.3), (3.95, y + 2.4, 3.3), 5), ((-3.95, y + 2.4, 3.3), (-3.95, y + 2.4, -3.3), 5), ((3.9, y + 2.4, -3.35), (-3.9, y + 2.4, -3.35), 5), ((-3.4, y + 7.6, 3.05), (3.4, y + 7.6, 3.05), 3.4)): m.frange(a, b, h_, mo, .5)
    # hotte
    m.b((-3.4, y + 1, -8), (3.4, y + 7.4, -3.2), Os, axe=0); [m.b((-3.7, y + h_, -8.3), (3.7, y + h_ + .8, -3), avec(E_, axe=0, clair=.3)) for h_ in (1.4, 4, 6.8)]; [m.b((x - .4, y + .8, -8.4), (x + .4, y + 7.8, -8), E_) for x in (-2.6, 0, 2.6)]
    for i, (x, z, h_, rz) in enumerate(((-2, -5.4, 6, 14), (1.8, -5, 7.4, -10), (0, -7, 5, 0))):
        with m.g(ONDE, (x, y + 7.4, z), 6, i * .3, "z"):
            with m.at(x, y + 7, z, rz=rz, rx=-8):                                      # plantes gourmandes
                m.chaine([(0, 0, 0), (.3, h_ * .5, .4), (0, h_, 0)], [(.7, .7), (.6, .6), (.6, .6)], peau("chair", mo[1:3]), .2, haut=(0, 0, 1)); m.b((-1.3, h_ - .4, -1.3), (1.3, h_ + 2.4, 1.3), F_); m.b((-1.6, h_ + 2.2, -1.6), (1.6, h_ + 2.8, 1.6), avec(F_, clair=.8)); m.b((-1, h_ + 2.7, -1), (1, h_ + 2.9, 1), "led_magenta", glow=True)
                with m.at(0, h_ + 2.7, -1.5, rx=-38): m.b((-1.6, 0, 0), (1.6, .5, 3.2), F_); [m.b((k_ * .8 - .15, -.8, 2.9), (k_ * .8 + .15, .1, 3.2), "white") for k_ in (-1, 0, 1)]
                m.plan(((-1.2, 0, 0), (1.2, 0, 0), (2.6, h_ * .7, 1.4), (-1, h_ * .7, 1.4)), im_nageoire(m.px(3), m.px(h_ * .8), mo[::-1], i, 1, .3, None, "feuille"))
    for q, L in ((1, 0), (-1, 1)):                                                      # bras de racine
        with m.g(ONDE, (q * 3, y + 7.6, .6), 6 * q, .2 if q > 0 else .6, "z"):
            pts = [(q * 3, y + 7.6, .6), (q * 6, y + 3.4, 2.4), (q * 4.6, y - .4, 6), (q * 3.4, y - .2, 8.4)] if q > 0 else [(q * 3, y + 7.6, .6), (q * 6.8, y + 3, 1.6), (q * 7.2, y - 2.6, 2.6), (q * 7, y - 6, 3.2)]
            m.chaine(pts, [(1.7, 1.7), (1.4, 1.4), (1.2, 1.2), (1, 1)], avec(E_, axe=2), .3, lambda i, L_, w, h_: m.b((-w / 2 - .25, -h_ / 2 - .25, -.5), (w / 2 + .25, h_ / 2 + .25, .6), avec(E_, axe=2, clair=.4))); e_ = pts[-1]
            if q > 0: [m.griffe(e_[0], e_[1], e_[2], 2.2, E_, .6, ry=d_ * 34, rx=-10, courbe=-34) for d_ in (-1, 0, 1)]; m.cc(e_[0], e_[1] + 1.6, e_[2] + 1.6, 1.8, 2, 1.8, peau("lueur", robe("#6a9a10", "#c8f04a", "#fbffd0"))); m.croix(e_[0], e_[1] + 2.4, e_[2] + 1.6, 2, 2.6, lambda k_: im_nageoire(m.px(2), m.px(2.6), mo[::-1], k_, 1, .3, None, "feuille"))
            else: [m.griffe(e_[0], e_[1], e_[2], 2.6, E_, .6, rx=80, ry=d_ * 60, courbe=20) for d_ in (-1, 0, 1)]
    with m.g(TETE, (0, y + 9.4, .6), 1):
        m.b((-2.8, y + 9, -1.8), (2.8, y + 14, 3.4), E_); m.b((-3.1, y + 12, 2.6), (3.1, y + 13.4, 4.4), avec(E_, clair=.4)); m.b((-.8, y + 9.8, 3.2), (.8, y + 12.4, 5.4), avec(E_, clair=.3))
        for q in (1, -1): m.b((q * .9, y + 11, 3.3), (q * 2.6, y + 12.2, 3.6), "n"); m.b((q * 1.2, y + 11.2, 3.5), (q * 2.3, y + 12, 3.75), "led_lime", glow=True)
        for i in range(9): x = (i - 4) * .66; L = 7 - abs(i - 4) * .8 + bruit(i, 2, 4) * 2; m.chaine([(x, y + 9.8, 3), (x * 1.1, y + 9.8 - L * .5, 4), (x * .9, y + 9.8 - L, 3.6 + .3 * (i % 2))], [(.8, .8), (.55, .55), (.25, .25)], avec(E_, axe=2) if i % 2 else peau("chair", mo[1:4]), .15, haut=(0, 0, 1))
        # chapeau : trois couronnes de feuilles autour d'un bouton
        for e, (yb, n, L, w, inc) in enumerate(((y + 13.4, 9, 10.4, 6.4, 100), (y + 14.8, 7, 7.6, 5, 82), (y + 16, 5, 5, 3.6, 58))):
            for i in range(n):
                with m.g(ONDE, (0, yb, .6), 1.6, (i / n + e * .3) % 1, "z" if i % 2 else "x"):
                    with m.at(0, yb, .6, ry=i * 360 / n + e * 17):
                        with m.at(0, 0, 1, rx=inc): m.plan(((-w / 2, 0, 0), (w / 2, 0, 0), (w / 2, L, 0), (-w / 2, L, 0)), im_nageoire(m.px(w), m.px(L), fe[::-1] if (i + e) % 2 else robe("#5a1f42", "#b03a62", "#e8707c", "#ffb8a8"), e * 11 + i, 2, .16, robe("#7a2848", "#ffc8b0"), "feuille")); m.b((-.3, 0, -.35), (.3, L * .86, .05), avec(F_, clair=-.8), gy=(0, L))
        m.b((-2, y + 13.6, -1.4), (2, y + 17, 2.6), F_); m.b((-1.3, y + 16.6, -.7), (1.3, y + 19, 1.9), F_); m.b((-.5, y + 18.8, .1), (.5, y + 20.8, 1.1), peau("chair", mo[1:3])); m.cc(0, y + 21.2, .6, 1.4, 1.2, 1.4, "led_lime", glow=True)
        with m.g(ONDE, (7, y + 11.8, 1.6), 9, .3, "x"): m.sweep([(6.8, y + 13, 1.6), (7, y + 9.6, 1.6)], .14, "olive", 4, caps=False); m.cc(7, y + 8.8, 1.6, 2, 2, 2, peau("lueur", robe("#d0407a", "#ff9ac0", "#fff0e0"))); m.b((5.8, y + 9.7, .4), (8.2, y + 10.3, 2.8), F_)

@espece
def heron_bleu(m):
    """Héron de plomb et d'azur : trois pattes grises annelées, plastron de longues plumes, ailes en trois rangs, aigrettes."""
    bl = robe("#eaf6ff", "#a8d4f8", "#5faaea", "#3478c4", "#234f92", "#182f60"); P = peau("plume", bl, taille=(3, 5)); Pb = peau("plume", robe("#ffffff", "#e4f2ff", "#b8d8f6", "#86b8e8"), taille=(3, 5), melange=4.5, creux=2); Pl = peau("os", robe("#4a5464", "#8490a2", "#c2ccd8"), axe=2); Be = peau("strie", robe("#3a424e", "#7a8694", "#d8c070", "#f8ecb0"), axe=2, trait=(5., 1.2)); y = 21
    for i in range(3):
        a = i * 2 * math.pi / 3 + math.pi / 2; c, s_ = math.cos(a), math.sin(a); x1, z1 = c * 3.4, s_ * 3.4
        m.patte(((c * 1.9, y + .4, s_ * 1.9), (c * 3, 13, s_ * 3 + 1.6), (c * 3.2, 7.4, s_ * 3.2 - .8), (x1, .8, z1)), ((2.4, 2.8), (1.1, 1.1), (.95, .95), (.8, .8)), lambda k_: Pb if k_ == 0 else Pl, 22, i / 3, 20, lambda x1=x1, z1=z1: (m.cc(x1, .7, z1, 1.4, 1.2, 1.4, Pl), m.doigts(x1, .5, z1 + .4, 3, 1.2, 3.2, Pl, Pl, .65, 24, gl=1), m.griffe(x1, .5, z1 - .4, 2, Pl, .6, ry=180, courbe=8)), plis=lambda k_, L, a_, b: [m.b((-a_[0] / 2 - .25, -a_[1] / 2 - .25, L * t), (a_[0] / 2 + .25, a_[1] / 2 + .25, L * t + .8), avec(Pl, clair=.6)) for t in (0, .42)] if k_ else None)
    m.chaine([(0, y + 2.2, 5.4), (0, y + 2.6, 2), (0, y + 2, -2.6), (0, y + 1.6, -6.6)], [(5, 5.8), (7, 8), (6.4, 6.8), (3.4, 3.6)], P, .6, lambda i, L, w, h_: m.b((-w * .36, -h_ / 2 - .5, 0), (w * .36, -h_ / 2 + 1.4, L), Pb))
    for q in (1, -1):
        with m.g(AILE, (q * 3.4, y + 5, 3), 5 * q, .1, "z"):
            m.b((min(q * 3.2, q * 4.6), y + 1, .2), (max(q * 3.2, q * 4.6), y + 6, 4.8), P, gy=(y - 3, y + 6))
            for k_, (L, h_, dx, dy) in enumerate(((15.6, 6.4, .2, 0), (12.4, 5, .7, .3), (8.6, 3.8, 1.2, .5))): X = q * (4.2 + dx); a_, b_ = (X, y + 5.4 + dy, 4.4 - k_ * .5), (X - q * .8, y + 4.2 + dy, 4.4 - L); m.plan((tuple(np.add(a_, (q * .7, -h_, -1))), tuple(np.add(b_, (q * .3, -h_ * .7, -1.6))), b_, a_), im_aile(m.px(L), m.px(h_), (bl[3:], bl[2:6], bl[1:5])[k_], 20 + k_ + 5 * (q > 0), 3 - k_ // 2, "#eaf6ff" if k_ != 1 else None, 3))
    for i, (yb, z, w, L, inc) in enumerate(((4.6, 6, 4.6, 6.4, .8), (7.4, 7.2, 3.8, 6, 1), (2, 5.6, 5, 5.4, .2))): m.frange((-w / 2, y + yb, z + .5), (w / 2, y + yb, z + .5), L, robe("#ffffff", "#e0f0ff", "#8fc0f0", "#3478c4"), inc, lt=2)
    cou = [(0, y + 4, 4.6), (0, y + 7.6, 8), (0, y + 11.4, 8.2), (0, y + 14.6, 5.8), (0, y + 17.6, 5.4), (0, y + 19.6, 6.8)]; m.chaine(cou, [(4, 4.6), (3, 3.4), (2.5, 2.7), (2.3, 2.4), (2.2, 2.3), (2.4, 2.4)], P, .4, lambda i, L, w, h_: m.b((-w * .3, -h_ / 2 - .25, 0), (w * .3, -h_ / 2 + .5, L), Pb))
    with m.g(TETE, (0, y + 19, 6.4), 1):
        H = (y + 14, y + 23); m.b((-1.9, y + 18.4, 5.4), (1.9, y + 22.4, 10), P, gy=H); m.b((-1.5, y + 18.8, 9.6), (1.5, y + 21.2, 11.4), Pb); m.b((-1.4, y + 22, 5.8), (1.4, y + 23.2, 9.4), P, gy=(y + 10, y + 23)); m.b((-.75, y + 19.7, 11), (.75, y + 21, 16.4), Be); m.b((-.5, y + 19.9, 16), (.5, y + 20.8, 20), Be); m.b((-.28, y + 20, 19.6), (.28, y + 20.5, 22), Pl)
        with m.g(GUEULE, (0, y + 19.4, 10.4), 7): m.b((-.65, y + 18.8, 10.6), (.65, y + 19.6, 16), Be); m.b((-.42, y + 19.05, 15.6), (.42, y + 19.7, 20.4), Be)
        for q in (1, -1):
            m.b((q * 1.8, y + 20.4, 7.4), (q * 2.05, y + 22, 9.6), "n"); m.b((q * 1.95, y + 20.7, 7.9), (q * 2.2, y + 21.7, 9), "led_lime", glow=True); m.b((q * 2.1, y + 20.9, 8.3), (q * 2.3, y + 21.5, 8.7), "n"); m.b((q * 1.6, y + 21.7, 6.8), (q * 2.3, y + 22.4, 10.2), P, gy=(y + 10, y + 22))
            for i in range(3):                                                           # aigrettes
                with m.g(ONDE, (q * .8, y + 22, 6), 5, i * .15, "x"): L = 11 - i * 2; m.chaine([(q * .8, y + 22.4, 6.4), (q * (1 + i * .5), y + 23.4 + i * .8, 6.4 - L * .5), (q * (1.2 + i * 1), y + 21.6 + i * 1.2, 6.4 - L)], [(.5, .4), (.4, .3), (.2, .2)], Pb, .1); m.plan(((q * (1.1 + i * .8) - .8, y + 21.6 + i * 1.2, 4.4 - L), (q * (1.1 + i * .8) + .8, y + 21.6 + i * 1.2, 4.4 - L), (q * (1 + i * .5) + .8, y + 23.3 + i * .8, 6.8 - L * .5), (q * (1 + i * .5) - .8, y + 23.3 + i * .8, 6.8 - L * .5)), im_plume(m.px(1.6), m.px(L * .6), bl[1:5], i, None, "#ffffff").transpose(Image.FLIP_TOP_BOTTOM))
    with m.g(QUEUE, (0, y + 2, -6), 6, 0, "x"):
        for i in range(5):
            t = (i - 2) / 2
            with m.at(t * .8, y + 2.6, -5.8, rx=-112 + abs(t) * 6, rz=0, ry=0):
                with m.at(0, 0, 0, rz=-t * 17): m.plan(((-1.2, 0, 0), (1.2, 0, 0), (1.2, 9 - abs(t) * 1.6, 0), (-1.2, 9 - abs(t) * 1.6, 0)), im_plume(m.px(2.4), m.px(9), bl[2:], i, None, "#eaf6ff"))
