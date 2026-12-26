"""Blocs de taille variable, aux quinze teintes de la palette : branches (six à treize pixels), houppes de feuillage, bulbes et rocailles en quatre
tailles. Puis la passe qui s'en sert : un rameau s'affine vers le bout, rien ne reste nu, les feuillages et les roches n'ont plus un contour de cubes."""
import numpy as np
import palette as P, modeles as M
GENRES = {"branche", "houppe", "bulbe", "rocaille"}; EP = (3., 4.2, 5.4, 6.7); HOUPPE = (6, 9, 12, 15); BULBE = (5, 8, 11, 15); B_ = M.boite
SENS = {"rien": {}, "b": {}, "h": {"x": 180}, "n": {"x": 90, "y": 180}, "s": {"x": 90}, "e": {"x": 90, "y": 270}, "o": {"x": 90, "y": 90}}
def blocs():
    import fin as F
    r = []; h = lambda c, k=1.: "#%02x%02x%02x" % tuple(int(min(255, v * k)) for v in c); N = F.NOM
    for t, c in F.TE.items():
        m = P.MASC.get(N[t], N[t])
        r += [(f"branche_{t}", f"Branche {N[t]}", "branche", h(c[1], 1.1), 0), (f"houppe_{t}", f"Houppe {N[t]}", "houppe", h(c[2], 1.05), 0), (f"bulbe_{t}", f"Bulbe {m}", "bulbe", h(c[3]), 7 if t in F.VIFS else 0), (f"rocaille_{t}", f"Rocaille {N[t]}", "rocaille", h(c[2]), 0)]
    return r

# ---------------------------------------------------------------- modèles
def m_houppe(t, br, w, ancre, k):
    """Un paquet de feuilles : un cube percé, un second décalé, des gerbes qui débordent. ancre : tiré vers la case du dessous, il touche ce qui le porte."""
    r = np.random.RandomState(k * 7 + w); jx, jz = (r.rand(2) - .5) * (16 - w) * .55; cy = -3.5 + w / 2 if ancre else 8.; cx, cz = 8 + jx, 8 + jz; e = []
    def cube(x, y, z, q, u):
        a, b = (x - q / 2, y - q / 2, z - q / 2), (x + q / 2, y + q / 2, z + q / 2); o = u if q + u <= 16 else 16 - q; f = {"uv": [o, o, o + q, o + q], "texture": "#t"}; return B_(a, b, {c: f for c in M.FACES}, shade=True)
    e.append(cube(cx, cy, cz, w, 0)); q = max(4, round(w * .62)); s = [(1, 1, 1), (-1, 1, -1), (1, .4, -1), (-1, .6, 1)]
    for i in range(1 if w < 9 else 2 if w < 13 else 3): a, b, c = s[(i + k) % 4]; e.append(cube(cx + a * w * .34, cy + b * w * .32, cz + c * w * .34, q, 3 + 2 * i))
    L = w * .5 + 2.6 + w * .10
    for ax in ("x", "z"): f = {"uv": [0, 0, 16, 16], "texture": "#b"}; p = B_((cx - L, cy - L, cz), (cx + L, cy + L, cz), {"north": f, "south": f}, shade=False) if ax == "x" else B_((cx, cy - L, cz - L), (cx, cy + L, cz + L), {"west": f, "east": f}, shade=False); p["rotation"] = M.rot("y", 45, (round(cx, 3), round(cy, 3), round(cz, 3))); e.append(p)
    f = {"uv": [0, 0, 16, 16], "texture": "#b"}; p = B_((cx - L, cy, cz - L), (cx + L, cy, cz + L), {"up": f, "down": f}, shade=False); p["rotation"] = M.rot("x" if k % 2 else "z", 22.5, (round(cx, 3), round(cy, 3), round(cz, 3))); e.append(p)
    return M.base({"t": t, "b": br}, e, "cutout_mipped", ao=False)
def bulbe(c, s, vif):
    """Peau de fruit : sombre au bord, claire au milieu, des grains réguliers ; la ligne du bas sert de queue."""
    r = P.G(s); N = P.N; Y, X = np.mgrid[0:N, 0:N]; d = np.hypot(X - 7.5, Y - 6.5) / 8; v = 5.6 - 4.2 * d ** 1.4 + P.vn(r, 5, .5); v += ((X * 2 + Y * 3) % 7 == 0) * 1.1 - ((X + Y * 2) % 9 == 0) * .8; w = np.minimum(255, c * .3 + 178)
    K = [P.ton(c, .52), P.ton(c, .68), P.ton(c, .84), c, c * .8 + w * .2, c * .55 + w * .45, w] if vif else [P.ton(c, k) for k in (.52, .68, .84, .98, 1.10, 1.22, 1.36)]; return P.peint(v, K)
def m_bulbe(t, tige, w, ancre, vif, k):
    """Une boule à gradins : trois barres croisées et un cœur ; ancré, elle tient par une queue."""
    y0 = 1.5 if ancre else 8 - w / 2; r = np.random.RandomState(k * 5 + w); j = (r.rand(2) - .5) * (16 - w) * .5 if ancre else (0, 0); c = np.array([8 + j[0], y0 + w / 2, 8 + j[1]]); e = []; luit = dict(shade=False, **M.LUIT) if vif else {}
    def pave(a, b, g):
        d = np.array([a, b, g]) * w / 2; f = lambda x, y: {"uv": [8 - x, max(0, 8 - y), 8 + x, min(16, 8 + y)], "texture": "#t"}; e.append(B_(c - d, c + d, {"north": f(d[0], d[1]), "south": f(d[0], d[1]), "west": f(d[2], d[1]), "east": f(d[2], d[1]), "up": f(d[0], d[2]), "down": f(d[0], d[2])}, **luit))
    if w < 7: pave(1, .7, .7); pave(.7, 1, .7); pave(.7, .7, 1)
    else: [pave(*q) for q in ((1, .46, .46), (.46, 1, .46), (.46, .46, 1), (.80, .80, .46), (.80, .46, .80), (.46, .80, .80), (.70, .70, .70))]
    if ancre: e.append(B_((c[0] - .8, -8, c[2] - .8), (c[0] + .8, y0 + .5, c[2] + .8), {q: {"uv": [0, 0, 2, 10], "texture": "#q"} for q in M.COTES}))
    return dict(M.base({"t": t, "q": tige}, e))
def m_rocaille(t, n, k):
    """Des pierres de n pixels et leurs éclats, en gradins, tournées chacune à sa façon."""
    r = np.random.RandomState(k * 11 + n); e = []; H = (3.4, 5.5, 8.5, 13.)[n]; L = (3.6, 4.4, 5.6, 6.9)[n]
    def pierre(x, z, l, d, h, an):
        u, v = r.randint(0, 4, 2)
        for a, y0, y1 in ((1., 0, h * .55), (.80, h * .55, h * .85), (.52, h * .85, h)):
            A, D = l * a, d * a; uv = lambda q, y: {"uv": [float(u), float(v), min(16, u + 2 * q), min(16, v + max(.8, y))], "texture": "#t"}; q = B_((x - A, y0, z - D), (x + A, y1, z + D), {"north": uv(A, y1 - y0), "south": uv(A, y1 - y0), "west": uv(D, y1 - y0), "east": uv(D, y1 - y0), "up": uv(A, 2 * D)})
            if an: q["rotation"] = M.rot("y", an, (round(x, 3), 0, round(z, 3)))
            e.append(q)
    c = r.rand(2) * 2 - 1; an = lambda: float(r.choice([0, 22.5, -22.5, 45])); pierre(8 + c[0] * (8 - L) * .4, 8 + c[1] * (8 - L) * .4, L, L * (.72 + r.rand() * .25), H, an())
    for i in range((4, 3, 3, 2)[n]): a = i * 2.4 + r.rand(); q = 1 + r.rand() * (1.2 + n * .5); pierre(8 + np.cos(a) * 5.6, 8 + np.sin(a) * 5.6, q, q * .85, q * (.9 + r.rand() * .5), an())
    return M.base({"t": t}, e)

def ecrire(d, id, nom, g, c, l):
    import fin as F
    t = id.split("_")[1]; C = np.array(P.hx(c)); v = {}
    if g == "branche":
        T = d.tex(f"ramille_{t}")
        for n, ep in enumerate(EP):
            m = {q: d.modele(f"{id}_{q}_{n + 1}", F.m_ramille(T, q, ep)) for q in ("noeud", "axe", "arete", "coin", "plat")}
            for k in [(0, 0, 0)] + F.VERS: q, x, y = F.TOURS.get(k, ("noeud", 0, 0)); v[f"taille={n + 1},vers={F.nom_vers(k)}"] = dict({"model": m[q]}, **({"x": x} if x else {}), **({"y": y} if y else {}))
        d.objet(id, m["axe"])
    elif g in ("houppe", "bulbe"):
        if g == "houppe": T, Q = d.png(id, F.feuilles(C, id, .06)), d.png(id + "_brin", F.rameau(C, id + "r")); f = lambda w, a, k: m_houppe(T, Q, w, a, k); W = HOUPPE
        else: T, Q = d.png(id, bulbe(C, id, l > 0)), d.tex(f"ramille_{t}"); f = lambda w, a, k: m_bulbe(T, Q, w, a, l > 0, k); W = BULBE
        for n, w in enumerate(W):
            m = {a: [d.modele(f"{id}_{n + 1}{'' if a else '_libre'}{'_b' * k}", f(w, a, k)) for k in range(2)] for a in (True, False)}
            for s, r in SENS.items(): v[f"taille={n + 1},vers={s}"] = [dict({"model": q}, **r) for q in m[s != "rien"]]
        d.objet(id, m[False][0])
    else:
        T = d.tex(f"roche_{t}_3")
        for n in range(4): m = [d.modele(f"{id}_{n + 1}_{'abc'[k]}", m_rocaille(T, n, k)) for k in range(3)]; v[f"taille={n + 1}"] = [dict({"model": q}, **({"y": y} if y else {})) for q in m for y in (0, 90, 180, 270)]
        d.objet(id, f"rebirth:block/palette/{id}_3_a")
    d.etats(id, {"variants": v}); d.fini(id, nom, {"branche": "axe", "houppe": "hoe", "rocaille": "pickaxe"}.get(g))

# ---------------------------------------------------------------- la passe sur les formes
D6 = {"b": (0, -1, 0), "h": (0, 1, 0), "n": (0, 0, -1), "s": (0, 0, 1), "e": (1, 0, 0), "o": (-1, 0, 0)}
def _vers(e):
    v = e.split("vers=")[1].rstrip("]").split(",")[0]
    return (0, 0, 0) if v == "rien" else (("e" in v) - v.endswith("o"), ("h" in v) - (v[0] == "b"), ("s" in v) - ("n" in v))
FEUILLU = ("feuillage_", "velours_", "penne_", "corolle_", "chapeau_", "liane_", "lampion_", "filament_", "houppe_", "bulbe_", "lueur_", "verre_", "cristal_", "bolets_", "fleurettes_", "etoiles_")
def etoffer(b, th, rng, fam="", bout="houppe", grand=False):
    """1. Un rameau est d'autant plus gros qu'il porte de rameaux. 2. Ses bouts et ses longues parties nues reçoivent des houppes ou des bulbes. 3. Les
    feuillages se bordent de houppes. 4. Les roches s'entourent de rocailles et en portent sur leurs replats."""
    import fin as F
    a = b.a; dim = np.array(a.shape); et = [e.replace("minecraft:", "") for e in b.etats]; vide = np.isin(a, [i for i, e in enumerate(et) if e in ("", "air", "cave_air")]); G = {}
    for i in np.unique(a):
        if "vers=" in et[i] and et[i].startswith("rebirth:ramille_"): d = _vers(et[i]); [G.__setitem__(tuple(p), (d, et[i].split("ramille_")[1].split("[")[0], "gros=true" in et[i])) for p in np.argwhere(a == i)]
    dedans = lambda p: all(0 <= p[k] < dim[k] for k in range(3)); libre = lambda p: dedans(p) and vide[p]; sol = int(-b.o[1])
    feu = np.zeros(a.shape, bool); fin_ = fam == "dendrite"; herbe = fam in ("touffe", "nid_de_fougeres", "champignons_touffe")
    def met(p, n): a[p] = b.id(n); vide[p] = False; feu[p] = "houppe_" in n or "bulbe_" in n
    if G:
        mere = {p: tuple(int(v) for v in np.add(p, d)) for p, (d, t, g) in G.items()}; fils = {}
        for p, m in mere.items():
            if m in G and m != p: fils.setdefault(m, []).append(p)
        reste = {p: len(fils.get(p, ())) for p in G}; poids = {p: 1. for p in G}; file_ = [p for p in G if reste[p] == 0]; bouts = list(file_)
        while file_:
            p = file_.pop(); m = mere[p]
            if m in G and m != p:
                poids[m] += poids[p]; reste[m] -= 1
                if reste[m] == 0: file_.append(m)
        feu = np.isin(a, [i for i, e in enumerate(et) if e.startswith("rebirth:") and any(e[8:].startswith(q) for q in FEUILLU if bout == "houppe" or q not in ("filament_", "etoiles_", "lueur_", "velours_")) or "leaves" in e or "wool" in e])
        vert = np.isin(a, [i for i, e in enumerate(et) if e.startswith("rebirth:") and e[8:].startswith(("feuillage_", "penne_", "velours_", "fougerette_", "herbe_"))])
        def feuillu(p): z = tuple(slice(max(0, p[k] - 1), p[k] + 2) for k in range(3)); return vert[z].any()   # une lampe ou une fleur n'habille pas la tige qui la porte
        def habille(p, r): return feu[tuple(slice(max(0, p[k] - r), p[k] + r + 1) for k in range(3))].any()
        for p, (d, t, g) in G.items():
            n = poids[p] + (2.5 if g else 0)
            if n > 5 and not herbe: met(p, f"rebirth:branche_{t}[taille={1 + (n > 12) + (n > 30) + (n > 70)},vers={F.nom_vers(d)}]")
            elif n > 2.4 and not g: met(p, f"rebirth:ramille_{t}[gros=true,vers={F.nom_vers(d)}]")
        feuilles = [F.teinte(q) for q in th.get("feuille", ())[1:]] or ["olivine"]; vifs = [q.split("_")[-1] for q in th.get("filaments", ()) if "filament_" in q] or [F.teinte(th["lueur"], F.VIFS)] if "lueur" in th else ["turquoise"]; pets = [F.teinte(q, F.FLEURS) for q in th.get("petale", ())[1:]] or feuilles
        def deux(l): i = int(rng.integers(len(l))); return l[i], l[(i + 1) % len(l)]
        fe, vi, pe = deux(feuilles), deux(vifs), deux(pets); choix = lambda q, k=.24: q[int(rng.random() < k)]   # deux teintes par forme : une qui domine, une qui ponctue
        def ton_(p): return fe[int(abs(hash((p[0] // 4, p[1] // 4, p[2] // 4))) % 7 > 4)]
        for p in bouts:
            d = G[p][0]
            if habille(p, 1) or p[1] <= sol: continue
            q = tuple(int(v) for v in np.subtract(p, d)); n = 3 + (rng.random() < .5); v = next((k for k, w in D6.items() if w == d), "rien")
            if fin_ and rng.random() < .5: continue
            if bout == "bulbe": met(p, f"rebirth:bulbe_{choix(vi) if fin_ or rng.random() < .75 else pe[0]}[taille={int(rng.integers(1, 3 if fin_ else 5))},vers={v}]"); continue
            if herbe: met(p, f"rebirth:houppe_{ton_(p)}[taille={int(rng.integers(1, 3))},vers={v}]"); continue
            met(p, f"rebirth:houppe_{ton_(p)}[taille={n},vers={v}]")
            for k, w in D6.items():   # deux ou trois plus petites autour
                e = tuple(int(x) for x in np.subtract(p, w))
                if libre(e) and rng.random() < .42: met(e, f"rebirth:houppe_{ton_(p)}[taille={int(rng.integers(1, 4))},vers={k}]")
        part = 0 if fin_ or herbe else .72 if bout == "houppe" else .20
        for p in sorted(G, key=lambda q: (poids[q], q)):
            if poids[p] > 26 or p[1] <= sol + 1 or a[p] == 0 or rng.random() > part or (feuillu(p) if bout == "houppe" else habille(p, 1)): continue
            for k in rng.permutation(list(D6)):
                w = D6[k]; e = tuple(int(x) for x in np.subtract(p, w))
                if libre(e): met(e, f"rebirth:{'houppe_' + ton_(p) if bout == 'houppe' or rng.random() < .3 else 'bulbe_' + choix(pe)}[taille={int(min(rng.integers(1, 4), 1 + poids[p] // 2))},vers={k}]"); vert[e] = True; break
    et = [e.replace("minecraft:", "") for e in b.etats]
    # 3. le bord des feuillages : une case vide sur six, contre une feuille, porte une houppe
    F_ = {i: F.teinte(e) for i, e in enumerate(et) if e.startswith("rebirth:feuillage_") and "vif" not in e}
    if F_:
        m = np.isin(a, list(F_))
        for k, w in D6.items():
            s = np.zeros_like(m); src = tuple(slice(max(0, -v), dim[i] - max(0, v)) for i, v in enumerate(w)); dst = tuple(slice(max(0, v), dim[i] - max(0, -v)) for i, v in enumerate(w)); s[src] = m[dst]   # la case dont la voisine vers w est une feuille
            c = np.argwhere(s & vide & (rng.random(m.shape) < (.11 if k != "h" else .06) * (.3 if grand else 1)))
            for p in map(tuple, c):
                if p[1] > sol: met(p, f"rebirth:houppe_{F_[int(a[tuple(np.add(p, w))])]}[taille={int(rng.choice([1, 2, 2, 3, 3, 4]))},vers={k}]")
    # 4. les roches : des pierres de toutes tailles au pied et sur les replats
    ro = {q.split("[")[0].replace("minecraft:", "") for k in ("roche", "strates") for q in th.get(k, ()) if isinstance(q, str) and "verre" not in q and "glass" not in q and "_block" not in q}; R = {i: F.teinte(e) for i, e in enumerate(et) if e.startswith("rebirth:roche_") or e.split("[")[0] in ro}
    if R:
        m = np.isin(a, list(R)); s = np.zeros_like(m); s[:, 1:] = m[:, :-1]; part = min(.10, 260 / max(1, (s & vide).sum()) + .02)
        for p in map(tuple, np.argwhere(s & vide & (rng.random(m.shape) < part))):
            if libre((p[0], min(p[1] + 1, dim[1] - 1), p[2])): met(p, f"rebirth:rocaille_{R[int(a[p[0], p[1] - 1, p[2]])]}[taille={int(rng.choice([1, 1, 2, 2, 3, 3, 4]))}]")
    return b
