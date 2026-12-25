# ================================================================ les légers : ceux qui courent, sautent, rebondissent
@espece
def coureur_du_matin(m):
    """Oiseau coureur aux couleurs de l'aube : du violet de la nuit sur le dos à l'or du soleil sous le ventre, huppe au vent."""
    aube = robe("#fff0cf", "#f9cf94", "#f0a066", "#dc6f62", "#a84f74", "#66407a", "#3a2f62"); P = peau("plume", aube, taille=(3, 5)); Pc = peau("plume", robe("#f9cf94", "#f0a066", "#dc6f62", "#a84f74"), taille=(3, 4)); E_ = peau("ecaille", robe("#6b4a3a", "#a87646", "#dba85e", "#f1cf8c"), taille=(3, 2)); K = peau("os", robe("#33262c", "#6b5350", "#b09a86")); Be = peau("strie", robe("#6b2f2a", "#b5502f", "#e88b3c", "#ffc56a"), trait=(4., 1.4)); y = 15
    for q in (1, -1):
        x = q * 2.8; m.patte(((x, y + .6, -.6), (x + q * .9, 9.4, 3.2), (x + q * .5, 5, -2.8), (x + q * .5, .9, -.4)), ((4, 5), (2, 2.4), (1.5, 1.7), (1.3, 1.4)), lambda i: Pc if i == 0 else E_, 46, 0 if q > 0 else .5, 38, lambda x=x + q * .5: (m.b((x - 1, 0, -1.4), (x + 1, 1.5, 1), E_), m.doigts(x, .75, .6, 3, 1.6, 3, E_, K, .95, 20, gl=1.7), m.griffe(x, .7, -1.2, 1.7, K, .8, ry=180)))
    m.chaine([(0, y + 1, 6.6), (0, y + 1.8, 3), (0, y + 1.6, -1.6), (0, y + 2.6, -6)], [(5, 6), (7.4, 8.8), (7, 8), (4, 4.6)], P, .7)
    for q in (1, -1):
        for x, y1, z0, z1, L in ((3.75, y - .4, -3.6, 4.4, 3.4), (3.85, y + 2, -3, 3.6, 3)): m.frange((q * x, y1, z0 if q > 0 else z1), (q * x, y1, z1 if q > 0 else z0), L, aube[:5], -.5, lt=3)
        # aile courte : trois rangs de rémiges
        with m.g(AILE, (q * 3.4, y + 4.4, 3), 9 * q, .1, "z"):
            m.b((q * 3.2, y + 1.6, .4) if q > 0 else (q * 4.4, y + 1.6, .4), (q * 4.4, y + 5, 4) if q > 0 else (q * 3.2, y + 5, 4), P)
            for k_, (L, h_, dx) in enumerate(((9.6, 5.4, .3), (8, 4.2, .6), (6, 3, .9))):
                X = q * (4.2 + dx * .5); a, b = (X, y + 4.8 - k_ * .2, 3.6 - k_ * .4), (X + q * .8, y + 4.6 - k_ * .2, 3.6 - L); im = im_aile(m.px(L), m.px(h_), aube[1 + k_:5 + k_], 20 + k_, 2, "#fff0cf" if k_ == 0 else None, 3)
                m.plan((tuple(np.add(a, (q * .4, -h_, -.6))), tuple(np.add(b, (q * .4, -h_, -.6))), b, a), im)
    m.chaine([(0, y + 4, 5.4), (0, y + 8, 8.2), (0, y + 11.6, 8), (0, y + 14.4, 8.8)], [(4.8, 5.2), (3.6, 4), (3, 3.2), (3, 3.2)], P, .5, lambda i, L, w, h_: m.frange((-w / 2 - .5, -h_ / 2 + .2, L * .6), (w / 2 + .5, -h_ / 2 + .2, L * .6), 2.6, aube[:4], lt=3) if 0 else None)
    for i, (y1, z, w) in enumerate(((5.8, 6.9, 5.6), (8.2, 9.8, 4.8), (10.8, 9.7, 4.2))): m.frange((-w / 2, y + y1 + 1, z + .6), (w / 2, y + y1 + 1, z + .6), 3.4, aube[i:i + 4], .8, lt=3); m.frange((w / 2, y + y1 + 2.4, z - 4.2), (-w / 2, y + y1 + 2.4, z - 4.2), 3.6, aube[3:], .9, lt=3)
    with m.g(TETE, (0, y + 14, 8.6), 1):
        H = (y + 11, y + 19); m.b((-2.2, y + 13.4, 7), (2.2, y + 18.4, 12), P, gy=H); m.b((-1.7, y + 17.8, 7.4), (1.7, y + 19.2, 11), P, gy=(y + 8, y + 19)); m.b((-1.6, y + 14.6, 11.6), (1.6, y + 17.6, 14.4), Be); m.b((-1.2, y + 14.4, 14), (1.2, y + 17, 16.8), Be); m.b((-.8, y + 13.4, 16.4), (.8, y + 16, 18), Be); m.b((-.45, y + 12.4, 17), (.45, y + 13.8, 18), K); m.b((-.5, y + 17.3, 12), (.5, y + 18, 15.4), avec(Be, clair=.8))
        with m.g(GUEULE, (0, y + 14.6, 11), 13): m.b((-1.3, y + 13.2, 11), (1.3, y + 14.5, 15.4), Be); m.b((-.7, y + 13.4, 15), (.7, y + 14.4, 16.4), Be); m.b((-.8, y + 14.4, 11.6), (.8, y + 14.7, 15), peau("chair", robe("#8a2f3c", "#d0606a")))
        for q in (1, -1): m.b((q * 2.1, y + 15.2, 9), (q * 2.4, y + 17.4, 11.4), peau("chair", robe("#c8503c", "#f0905a"))); m.yeux(2.45, y + 16.4, 10.4, 1.2, 1.2, q_=(q,)); m.b((q * 1.8, y + 17, 9.4), (q * 2.7, y + 17.7, 12), P, gy=(y + 8, y + 18))
        for i in range(7):                                                               # huppe
            with m.g(ONDE, (0, y + 18.6, 9.6 - i * .5), 5, i * .07):
                L = 9.4 - abs(i - 2) * 1.2; t = (i - 3) * .28
                with m.at(t * .6, y + 18.2, 9.8 - i * .55, rx=-34 - i * 13, rz=-t * 16): m.plan(((0, 0, 1.1), (0, 0, -1.1), (0, L, -1.1), (0, L, 1.1)), im_plume(m.px(2.2), m.px(L), [("#dc6f62", "#f0a066"), ("#66407a", "#dc6f62"), ("#3a2f62", "#a84f74")][i % 3] and robe(*[("#dc6f62", "#f9cf94"), ("#66407a", "#f0a066"), ("#3a2f62", "#dc6f62")][i % 3]), i, None, "#fff0cf"))
    with m.g(QUEUE, (0, y + 3, -5.6), 7, 0, "x"):
        for i in range(7):
            t = (i - 3) / 3; L = 13 - abs(t) * 3.4
            with m.at(t * .9, y + 3.4 - abs(t) * .5, -5.6, rx=-62 - (1 - abs(t)) * 8, rz=-t * 44): m.plan(((-1.5, 0, 0), (1.5, 0, 0), (1.5, L, 0), (-1.5, L, 0)), im_plume(m.px(3), m.px(L), robe("#a84f74", "#66407a", "#3a2f62"), 30 + i, ("#3a2f62", "#ffd27a", "#dc6f62")))
        m.b((-1.8, y + 1.8, -8), (1.8, y + 4.6, -5), P, gy=(y - 3, y + 6))

@espece
def lievre_de_sel(m):
    """Lièvre blanc que le sel a gagné : cristaux roses sur l'échine et le front, oreilles translucides, pelage qui poudroie."""
    blanc = robe("#ffffff", "#fffdfa", "#fbf3ee", "#f3e7e3", "#e6d6d8", "#d2bfca"); P = peau("poil", blanc, meche=(1.5, 4.2), ampli=.8, creux=1.9, points=(("#ffffff", .03),)); R = peau("chair", robe("#d98b8c", "#f2b8b0", "#ffd9cc")); X_ = peau("gelee", robe("#ff9c90", "#ffc4b8", "#ffe6dd", "#ffffff"), alpha=.85, creux=.7, clair=.9); K = peau("os", robe("#8d7b80", "#cdbfbc")); y = 7
    m.chaine([(0, y + .4, 6.4), (0, y + 1.6, 2.6), (0, y + 2.2, -2.2), (0, y + .8, -6.4)], [(5.4, 6), (6.4, 7.4), (8, 9.4), (6.4, 7)], P, .7)
    for q in (1, -1):
        x = q * 3.6; m.patte(((x, y + 1.6, -3.2), (x + q * .8, 3.4, 1.8), (x + q * .6, 3, -5), (x + q * .6, 1.1, -3.4)), ((4.4, 7), (2.4, 3), (1.7, 2), (1.6, 1.8)), P, 40, .02 if q > 0 else .06, 34, lambda x=x + q * .6: (m.b((x - 1.1, 0, -4.8), (x + 1.1, 1.5, 1.8), P, gy=(-1, 5)), m.doigts(x, .7, 1.4, 3, 1.3, 1.1, P, K, .8, 8, gl=.7)))
        x = q * 2.2; m.patte(((x, y, 5.4), (x + q * .2, 3.6, 4.2), (x, .8, 5.6)), ((2.4, 3.2), (1.7, 1.9), (1.5, 1.6)), P, 40, .5 + .04 * (q > 0), 24, lambda x=x: (m.b((x - .95, 0, 4.8), (x + .95, 1.3, 7.4), P, gy=(-1, 5)), m.doigts(x, .6, 7, 3, 1, .8, P, K, .65, 8, gl=.6)))
        for x, y1, z0, z1, L in ((4.05, y - 1.4, -5, .8, 2.8), (3.25, y - 1.2, 1, 6, 2.6)): m.frange((q * x, y1, z0 if q > 0 else z1), (q * x, y1, z1 if q > 0 else z0), L, blanc[:4], -.5)
    m.frange((-2.7, y - 1, 7.1), (2.7, y - 1, 7.1), 3, blanc[:4], .1); m.frange((-2.4, y + 2.4, 7.5), (2.4, y + 2.4, 7.5), 3.4, blanc[:4], .4)
    # efflorescences de sel
    for x, y1, z, h_, e, rx, rz in ((0, 6.2, -2, 4.6, 1.7, -14, 4), (1.5, 6, -3.6, 3.2, 1.3, -34, -20), (-1.6, 6, -.8, 3, 1.2, 10, 24), (.6, 5.6, 1.2, 2.4, 1, 26, -14), (-1, 5.2, -5.6, 2.6, 1.1, -48, 16), (3.4, 4.6, -3.4, 2.2, 1, -10, -58), (-3.5, 4.2, -2.2, 2.4, 1, 0, 62), (2.6, 4.2, 3.6, 1.8, .9, 24, -40)): m.cristal(x, y + y1 - .6, z, h_, e, X_, rx=rx, rz=rz)
    m.chaine([(0, y + 2.4, 6), (0, y + 4.8, 8.2)], [(4.8, 5), (4.2, 4.4)], P, .5)
    with m.g(TETE, (0, y + 4.6, 7.8), 1):
        H = (y + 2, y + 10); m.b((-2.7, y + 3.2, 7.4), (2.7, y + 8.6, 12.4), P, gy=H); m.b((-3.1, y + 3.2, 9), (3.1, y + 5.6, 12), P, gy=(y + 2, y + 13)); m.b((-1.8, y + 3.4, 12), (1.8, y + 6.4, 14.4), P, gy=(y + 1, y + 11)); m.b((-.8, y + 5.5, 14.2), (.8, y + 6.6, 14.8), R); m.b((-.2, y + 4, 14.3), (.2, y + 5.6, 14.5), "n"); m.b((-.65, y + 2.7, 13.7), (-.03, y + 3.8, 14.2), "white"); m.b((.03, y + 2.7, 13.7), (.65, y + 3.8, 14.2), "white"); m.b((-1.4, y + 2.6, 11.4), (1.4, y + 3.6, 13.6), P, gy=(y + 1, y + 8))
        for x, z, h_, e, rx, rz in ((0, 10.4, 2.6, 1.2, 14, 0), (1.1, 9.6, 1.8, .9, 6, -24), (-1, 9.4, 2, .9, -8, 22)): m.cristal(x, y + 8.4, z, h_, e, X_, rx=rx, rz=rz)
        for q in (1, -1):
            m.b((q * 2.6, y + 5.7, 9.9), (q * 2.95, y + 7.4, 11.8), avec(P, clair=-1.4)); m.b((q * 2.8, y + 5.95, 10.2), (q * 3.05, y + 7.15, 11.5), "led_red", glow=True); m.b((q * 2.9, y + 6.6, 10.9), (q * 3.12, y + 7, 11.3), "led_white", glow=True)
            [m.sweep([(q * 1.7, y + 4.6 + k_ * .5, 13.6), (q * 3.6, y + 4.7 + k_ * 1.1, 13.4), (q * 5.6, y + 4.2 + k_ * 1.7, 12.6)], .11, "white", 4, caps=False) for k_ in (-1, 0, 1)]
            with m.g(OREILLE, (q * 1.4, y + 8.4, 8.6), 10, .3 if q > 0 else 0, "x"):
                with m.at(q * 1.4, y + 8, 8.8, rx=-26, rz=-q * 13): m.b((-1.1, 0, -.6), (1.1, 5.4, .6), P, gy=(-3, 12)); m.b((-.65, .8, .5), (.65, 5.2, .8), R); m.frange((-1.3, .6, -.62), (1.3, .6, -.62), 1.6, blanc[2:]); 
                with m.at(q * 1.4, y + 8, 8.8, rx=-26, rz=-q * 13):
                    with m.at(0, 5.2, 0, rx=-17): m.b((-.95, 0, -.5), (.95, 5, .5), P, gy=(-9, 5)); m.b((-.5, 0, .4), (.5, 4.2, .68), R); m.b((-.6, 4.8, -.4), (.6, 6, .4), avec(P, clair=-1.6)); m.cristal(.3, 4.4, -.4, 1.8, .8, X_, rx=-30)
    with m.g(QUEUE, (0, y + 2.4, -6.6), 10, 0, "x"): m.b((-1.9, y + .8, -9.4), (1.9, y + 4.6, -6.2), P, gy=(y - 2, y + 9)); m.b((-1.4, y + 3.6, -9), (1.4, y + 5.8, -6.8), P, gy=(y - 6, y + 9)); m.croix(0, y + 4.6, -8, 3.6, 2.6, lambda i: im_frange(m.px(3.6), m.px(2.6), blanc[:4], 60 + i).transpose(Image.FLIP_TOP_BOTTOM))

@espece
def sauteur_de_maree(m):
    """Amphibien des estrans : cuisses de ressort, palmes, branchies de corail, et un leurre rose qui bat avec la marée."""
    peau_ = robe("#ffe9d8", "#fbc3b0", "#ee9399", "#cc6488", "#8f4680", "#573268", "#33234c"); S = peau("chair", peau_, points=(("#ffd6f0", .02),), taches=(("#5b3a86", .72, 3.),)); V_ = peau("chair", robe("#f7c9b4", "#ffe4cf", "#fff3e2")); pal = robe("#573268", "#a8508a", "#ee7fa8", "#ffc4c8"); cor = robe("#7a2352", "#cc3f6e", "#ff7a7a", "#ffc18a"); K = peau("os", robe("#573268", "#c9a0b8")); y = 11
    for q in (1, -1):
        x = q * 3.6; m.patte(((x, y - .6, -2.4), (x + q * 3, 6.6, 5.4), (x + q * 1.8, 6, -5.4), (x + q * 1.8, 1, -1.4)), ((5, 6.4), (3, 3.6), (2.2, 2.4), (1.9, 2)), S, 44, 0 if q > 0 else .03, 40, lambda x=x + q * 1.8, q=q: (m.b((x - 1.5, 0, -2.6), (x + 1.5, 1.5, 2.2), S), m.doigts(x, .7, 1.8, 3, 2.6, 3.6, S, K, .9, 22, gl=.8), m.plan(((x - 2.2, .45, 1.4), (x + 2.2, .45, 1.4), (x + 3.6, .3, 6), (x - 3.6, .3, 6)), im_nageoire(m.px(6), m.px(4.6), pal, 3, 3, .35, pal[:2], "plein"))), plis=lambda i, L, a, b: m.b((-a[0] / 2 - .3, -a[1] * .2, L * .1), (a[0] / 2 + .3, a[1] / 2 + .4, L * .45), S) if i == 0 else None)
        x = q * 3; m.patte(((x, y + 4, 5), (x + q * 1.8, y + .4, 6.4), (x + q * 1.2, y - 2.6, 9)), ((2.2, 2.6), (1.5, 1.6), (1.3, 1.3)), S, 18, .25, 12, lambda x=x + q * 1.2: (m.doigts(x, y - 2.8, 8.8, 3, 1.8, 2, S, K, .6, 26, gl=.6), m.plan(((x - 1, y - 2.8, 9), (x + 1, y - 2.8, 9), (x + 1.8, y - 3, 11.2), (x - 1.8, y - 3, 11.2)), im_nageoire(m.px(3.4), m.px(2.2), pal, 8, 3, .4, pal[:2], "plein"))))
    m.chaine([(0, y - 1.6, -6.4), (0, y + 1.4, -2.4), (0, y + 4.8, 1.8), (0, y + 7.4, 4.8)], [(5.6, 6), (8, 8.6), (7.6, 8), (6, 6.4)], S, .7, lambda i, L, w, h_: m.b((-w * .36, -h_ / 2 - .5, 0), (w * .36, -h_ / 2 + .8, L), V_))
    # dos : branchies de corail et anémones
    for i, (x, y1, z, w, h_, rx, rz) in enumerate(((0, 9.6, 1, 6, 6, -26, 0), (2.4, 8.2, -.6, 5, 5, -30, -34), (-2.4, 8.4, -.2, 5, 5.4, -30, 34), (0, 6.6, -3, 5.4, 5.6, -48, 0), (1.8, 3.8, -5.4, 4, 4.4, -60, -20), (-1.8, 4, -5.2, 4, 4.4, -60, 20))): m.croix(x, y + y1 - 1, z, w, h_, lambda k_, i=i, w=w, h_=h_: im_corail(m.px(w), m.px(h_), cor if i % 2 else robe("#3c2a78", "#7a55c8", "#c8a0ff"), 10 + i * 3 + k_, 3, 1.15), rx=rx, rz=rz)
    with m.g(TETE, (0, y + 8, 4.6), 1):
        H = (y + 6, y + 15); m.b((-4.2, y + 8, 4), (4.2, y + 12.4, 10), S, gy=H); m.b((-3.6, y + 8.2, 9.6), (3.6, y + 11, 12.6), S, gy=H); m.b((-3, y + 11.8, 4.4), (3, y + 13.4, 8.6), S, gy=(y + 4, y + 14)); m.b((-3.4, y + 7.9, 9), (3.4, y + 8.4, 12.4), "n"); [m.b((q * .7 - .25, y + 10.6, 12.5), (q * .7 + .25, y + 10.9, 12.75), "n") for q in (1, -1)]
        with m.g(GUEULE, (0, y + 8, 5.6), 9): m.b((-3.9, y + 6.2, 5), (3.9, y + 8, 9.8), V_); m.b((-3.3, y + 6.6, 9.4), (3.3, y + 8, 12.2), V_); m.b((-2.6, y + 5, 5.4), (2.6, y + 6.6, 9), avec(V_, clair=.4))
        for q in (1, -1):
            m.b((q * 1.9, y + 12, 6.4), (q * 4.4, y + 15, 9.4), S, gy=(y + 8, y + 16)); m.b((q * 4.3, y + 12.6, 6.9), (q * 4.65, y + 14.6, 9), "led_magenta", glow=True); m.b((q * 4.4, y + 13.4, 7.1), (q * 4.8, y + 13.8, 8.8), "n"); m.b((q * 2.2, y + 12.6, 9.3), (q * 4.1, y + 14.6, 9.6), "led_magenta", glow=True); m.b((q * 2.4, y + 13.4, 9.4), (q * 3.9, y + 13.8, 9.75), "n")
            for i in range(3):                                                           # branchies plumeuses
                with m.g(ONDE, (q * 4, y + 9.6, 5.4), 7 * q, i * .12, "z"):
                    with m.at(q * 4, y + 9 + i * 1.2, 5.6 - i * .5, rz=-q * (100 - i * 32), ry=q * 26): m.plan(((-1.5, 0, 0), (1.5, 0, 0), (1.5, 6.6, 0), (-1.5, 6.6, 0)), im_corail(m.px(3), m.px(6.6), cor, 40 + i + 7 * q, 4, 1.05, .8))
    n = 7; pq = [(0, y - 1.4 + .06 * i * i, -6.8 - i * 2.2 + .05 * i * i) for i in range(n + 1)]; pq[-1] = (0, pq[-2][1] + 2.6, pq[-2][2] - 1)
    def leurre():
        x_, y1, z = pq[-1]; m.b((-1.7, y1 - .6, z - 1.7), (1.7, y1 + 2.8, z + 1.7), peau("lueur", robe("#c83a98", "#ff7ad8", "#ffd0f4"))); m.b((-2.1, y1 - .2, z - 1.2), (2.1, y1 + 2.4, z + 1.2), peau("gelee", robe("#ff9ae0", "#ffe0f8"), alpha=.45)); m.croix(0, y1 + 2.4, z, 4.4, 4, lambda i: im_corail(m.px(4.4), m.px(4), cor, 70 + i, 3, 1)); 
    m.chaine(pq, [(3.6 - i * .36,) * 2 for i in range(n + 1)], S, .45, lambda i, L, w, h_: m.plan(((0, h_ / 2 - .2, 0), (0, h_ / 2 - .2, L), (0, h_ / 2 + 2.2 - i * .1, L), (0, h_ / 2 + 2.2 - i * .1, 0)), im_nageoire(m.px(L), m.px(2.4), pal, 50 + i, 2, .5, None, "plein")), QUEUE, 7, 0, .1, "y", dernier=leurre)

@espece
def puce_tambour(m):
    """Un tambour qui saute : douves de chitine cerclées, deux peaux tendues par un laçage, antennes en mailloches."""
    bois = robe("#6a2f2c", "#a04c3a", "#d47a55", "#f0a878"); D_ = peau("strie", bois, axe=1, bande=(4, 6), trait=(5., 1.4)); Pn = peau("chair", robe("#b9906c", "#e6c8a0", "#fbead0")); C = peau("strie", robe("#8a6a3a", "#d8b468", "#f6e2a8"), trait=(2., 1.)); N_ = peau("chitine", robe("#5a3038", "#38202a", "#22161e")); T_ = peau("chair", robe("#3c7a86", "#58b0b4", "#a0e0d4")); y0, H = 5.4, 9.4
    with m.g(SOUFFLE, (0, y0, 0), .035):
        for i in range(8):
            with m.at(0, y0, 0, ry=i * 45): m.b((-2.45, 0, 0), (2.45, H, 5.9), D_); m.b((-2.5, H * .34, 5.6), (2.5, H * .66, 6.35), D_)
            with m.at(0, y0, 0, ry=i * 45 + 22.5):
                for h_ in (.35, H - 1.5): m.b((-2.7, h_, 5.2), (2.7, h_ + 1.15, 6.5), C)                                  # cercles de corde
        for i in range(16):                                                              # laçage en zigzag
            with m.at(0, y0, 0, ry=i * 22.5): m.sweep([(-1.2 if i % 2 else 1.2, 1.2, 6.55), (1.2 if i % 2 else -1.2, H - 1.2, 6.55)], .18, "sand", 4, caps=False)
        for s_, yb in ((1, y0 + H), (-1, y0)):
            for w, d, h_ in ((10.6, 6.4, .5), (6.4, 10.6, .5), (8.8, 8.8, .55), (5.6, 5.6, .85)): m.b((-w / 2, min(yb, yb + s_ * h_), -d / 2), (w / 2, max(yb, yb + s_ * h_), d / 2), Pn)
            m.b((-1.9, yb + s_ * .8, -1.9) if s_ > 0 else (-1.9, yb - 1.05, -1.9), (1.9, yb + 1.05, 1.9) if s_ > 0 else (1.9, yb - .8, 1.9), T_)
        m.b((-3.6, y0 + 2.4, 5.6), (3.6, y0 + 7.4, 7.4), N_); m.b((-1.3, y0 + 2.6, 7.2), (1.3, y0 + 3.6, 8), D_); [m.griffe(q * .9, y0 + 2.7, 7.6, 1.6, N_, .7, rx=36, ry=-q * 16) for q in (1, -1)]
        for q in (1, -1): m.b((q * .5, y0 + 4, 7.2), (q * 3.5, y0 + 7.2, 8), "n"); m.b((q * .8, y0 + 4.3, 7.9), (q * 3.2, y0 + 6.9, 8.3), "led_white", glow=True); m.b((q * 1.3, y0 + 4.5, 8.2), (q * 2.5, y0 + 6.1, 8.5), "n"); m.b((q * .4, y0 + 6.9, 7), (q * 3.8, y0 + 7.9, 8.6), D_)
    for q in (1, -1):                                                                    # mailloches
        with m.g(ONDE, (q * 2.4, y0 + H - .4, 3.4), 12, 0 if q > 0 else .5, "x"): m.sweep(m.path([(q * 2.4, y0 + H - .4, 4.6), (q * 4.4, y0 + H + 4, 6.6), (q * 3.8, y0 + H + 6.4, 3.4)], 1.4), .42, "char", 4); m.cc(q * 3.8, y0 + H + 6.4, 2.6, 2.6, 2.4, 2.6, peau("poil", robe("#fff2dc", "#e8b8a0", "#c06a58"), meche=(1.4, 2.4)))
        for i, (z, a, ph) in enumerate(((3.6, 40, 0), (0, 90, .33), (-3.6, 140, .66))):
            r = math.radians(a); dx, dz = q * math.sin(r), math.cos(r); b0 = (dx * 4.6, y0 + 1.4, dz * 4.6); L = 1.5 if i == 2 else 1; g_ = (dx * (8.2 + L), y0 + 2.6 + L * 1.6, dz * (8.2 + L)); c_ = (dx * (6.8 + L), 2.6, dz * (6.8 + L)); f_ = (dx * (9 + L), .5, dz * (9 + L))
            m.patte((b0, g_, c_, f_), ((1.7, 1.7), (1.3, 1.3), (1, 1), (.8, .8)), lambda k_: N_ if k_ != 1 else D_, 26, ph, 16, lambda f_=f_: m.cc(f_[0], .4, f_[2], 1.5, .8, 1.5, N_), plis=lambda k_, L, a, b: [m.pointe(0, .4, L * (.3 + j * .25), 1, .3, N_, 1) for j in range(2)] if k_ == 1 else None)

@espece
def anticorps(m):
    """Boule de défense : coques pâles qui se chevauchent, crochets noirs dans tous les sens, un noyau rouge qui regarde par les fentes."""
    P = peau("chair", robe("#c98f86", "#e8bfae", "#f7e2d0", "#fffaf0")); Pr = peau("chair", robe("#a04a4c", "#cf7a70", "#eeb09a")); N_ = peau("os", robe("#2b1a22", "#5a333c", "#94606a")); R_ = peau("lueur", robe("#7a0f1c", "#d8202c", "#ff6a4a", "#ffd09a")); c = 7.4
    with m.g(ROULE, (0, c, 0), 1):
        m.cc(0, c, 0, 8, 8, 8, R_)
        for ax_ in ((9.8, 6.4, 6.4), (6.4, 9.8, 6.4), (6.4, 6.4, 9.8), (8.8, 8.8, 4.6), (8.8, 4.6, 8.8), (4.6, 8.8, 8.8)): m.cc(0, c, 0, *ax_, Pr)
        pts = []; n = 26
        for i in range(n): z = 1 - (i + .5) * 2 / n; a = i * 2.399963; r = math.sqrt(1 - z * z); pts.append((r * math.cos(a), z, r * math.sin(a)))
        for i, d in enumerate(pts):
            d = np.array(d); h_ = (0, 0, 1.) if abs(d[1]) > .9 else (0, 1., 0)
            with m.rep((0, c, 0), tuple(np.add((0, c, 0), d)), h_):
                with m.at(0, 0, 0, rz=i * 37):
                    m.b((-1.75, -1.75, 4.6), (1.75, 1.75, 6), P); m.b((-1.15, -1.15, 5.8), (1.15, 1.15, 6.7), P)
                    if i % 3 != 1: m.griffe(0, 0, 6.3, 4 if i % 2 else 3.2, N_, 1.15, rx=-12, courbe=40)
                    else: m.b((-.6, -.6, 6.6), (.6, .6, 7.2), avec(R_, clair=.4)); m.b((-.85, -.85, 6.4), (.85, .85, 6.9), N_)
                    if i % 4 == 0: m.croix(0, 0, 0, .1, .1, im_frange(1, 1, robe("#fff", "#eee"), 1)) if 0 else None
        for i in range(12):                                                              # cils
            a = i * math.pi / 6
            with m.at(0, c, 0, rz=math.degrees(a)): m.plan(((-1.4, 5.6, .6), (1.4, 5.6, .6), (1.4, 8.6, 1.6), (-1.4, 8.6, 1.6)), im_frange(m.px(2.8), m.px(3), robe("#a04a4c", "#eeb09a", "#fff4e4"), i, .3, 1).transpose(Image.FLIP_TOP_BOTTOM))
