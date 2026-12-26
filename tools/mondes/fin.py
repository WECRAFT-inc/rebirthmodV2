"""Le détail fin des planètes : feuillages ébouriffés, ramilles qui se raccordent, fougères, fleurettes, bolets, galets, litières. Quinze teintes, comme le
reste de la palette. Deux moitiés : textures et modèles (lus par ecrire.palette), puis les outils des formes (brin, raffiner), lus par actifs.py."""
import numpy as np
from PIL import Image
import palette as P, modeles as M
N = 16; TE = {t: [np.array(P.hx(c)) for c in cs.split()] for t, n, cs in P.TEINTES}; NOM = {t: n for t, n, cs in P.TEINTES}
VIFS = ("malachite", "turquoise", "celeste", "lapis", "amethyste", "orchidee", "garance", "rose", "soufre", "ocre"); FLEURS = ("ivoire", "soufre", "ocre", "garance", "rose", "orchidee", "amethyste", "celeste", "turquoise", "malachite")
def blocs():
    """[(id, nom, genre, couleur, lumière)], à la suite de la palette."""
    r = []; h = lambda c, k=1.: "#%02x%02x%02x" % tuple(int(min(255, v * k)) for v in c)
    for t, c in TE.items():
        m = P.MASC.get(NOM[t], NOM[t])
        for i, q in enumerate(("sombre", "", "clair")): r.append((f"feuillage_{t}_{i + 1}", f"Feuillage {m} {q}".strip(), "feuillage", h(c[i + 1], .92), 0))
        r += [(f"ramille_{t}", f"Ramille {NOM[t]}", "ramille", h(c[1], 1.1), 0), (f"penne_{t}", f"Fronde {NOM[t]}", "penne", h(c[2]), 0), (f"fougerette_{t}", f"Fougerette {NOM[t]}", "fougerette", h(c[2]), 0), (f"haute_{t}", f"Haute herbe {NOM[t]}", "haute", h(c[2]), 0), (f"galets_{t}", f"Galets {NOM[t].replace('cendrée', 'cendrés').replace('rosée', 'rosés')}", "galets", h(c[2]), 0), (f"litiere_{t}", f"Litière {NOM[t]}", "litiere", h(c[2]), 0)]
        if t in FLEURS: r += [(f"fleurettes_{t}", f"Fleurettes {NOM[t].replace('rosée', 'rosées')}", "fleurettes", h(c[3]), 0), (f"bolets_{t}", f"Bolets {NOM[t].replace('rosée', 'rosés')}", "bolets", h(c[3]), 0), (f"corolle_{t}", f"Corolle {NOM[t]}", "corolle", h(c[3]), 5), (f"chapeau_{t}", f"Chapeau {P.MASC.get(NOM[t], NOM[t])}", "chapeau", h(c[3]), 4)]
        if t in VIFS: r += [(f"feuillage_vif_{t}", f"Feuillage lumineux {NOM[t]}", "feuillage_vif", h(c[3]), 6), (f"filament_{t}", f"Filament {NOM[t]}", "filament", h(c[4]), 7), (f"etoiles_{t}", f"Étoiles de terre {NOM[t]}", "etoiles", h(c[4]), 8), (f"liane_vive_{t}", f"Liane lumineuse {NOM[t]}", "liane_vive", h(c[3]), 9)]
    return r
GENRES = {"feuillage", "ramille", "penne", "fougerette", "haute", "galets", "litiere", "fleurettes", "bolets", "feuillage_vif", "filament", "etoiles", "corolle", "chapeau", "liane_vive"}

# ---------------------------------------------------------------- textures
G = P.G; ton = P.ton
def _peint(v, tons, A): return P.peint(v, tons, A)
FEUILLE = [[(0, 0, 0), (1, 0, 1), (-1, 0, -1), (0, -1, 1), (0, 1, -1)], [(0, 0, 0), (1, 0, 1), (2, 0, 1), (1, -1, 2), (0, 1, -1)], [(0, 0, 0), (0, -1, 1), (0, -2, 2), (1, -1, 1), (-1, 0, -1)], [(0, 0, 0), (-1, 0, 1), (-2, 0, 0), (-1, -1, 2), (0, 1, -1)]]
def feuilles(c, s, trous=.10):
    """Feuilles serrées, chacune éclairée d'un côté ; le fond est sombre et percé."""
    r = G(s); v = np.full((N, N), .3) + (r.rand(N, N) > .6) * .7; A = np.full((N, N), 255.); fond = P.vn(r, 5) + P.vn(r, 8, .7); A[fond < np.quantile(fond, trous)] = 0
    for k in range(34):
        x, y = r.randint(N, size=2); b = 1.6 + 3.2 * k / 34 + r.rand() * .8
        for dx, dy, e in FEUILLE[r.randint(4)]: v[(y + dy) % N, (x + dx) % N] = b + e; A[(y + dy) % N, (x + dx) % N] = 255
    return _peint(v, [ton(c, k) for k in (.56, .68, .78, .88, .97, 1.06, 1.15, 1.26)], A)
def rameau(c, s):
    """Gerbe de feuilles vue de face : elle déborde du bloc et cache son arête."""
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N))
    for k in range(15):
        a = k * 2.4 + r.rand() * .5; L = 5.2 + r.rand() * 3.2
        for q in np.linspace(.8, L, 9):
            x, y = 7.5 + np.cos(a) * q, 7.5 + np.sin(a) * q; X, Y_ = int(round(x)), int(round(y)); t = q / L
            if 0 <= X < N and 0 <= Y_ < N: v[Y_, X] = 1.4 + 3.6 * t; A[Y_, X] = 255
            if t > .30 and r.rand() < .78:
                for s_ in (-1, 1):
                    X2, Y2 = int(round(x - np.sin(a) * s_ * 1.1)), int(round(y + np.cos(a) * s_ * 1.1))
                    if 0 <= X2 < N and 0 <= Y2 < N: v[Y2, X2] = 2.0 + 3.8 * t + s_ * .7; A[Y2, X2] = 255
    return _peint(v, [ton(c, k) for k in (.56, .68, .80, .91, 1.01, 1.11, 1.22, 1.34)], A)
def ecorce(c, s):
    r = G(s); X = np.arange(N); f = np.array([1.2, 2.6, 3.4, 2.2])[X % 4]; v = np.tile(f, (N, 1)) + P.vn(r, 8, .7) + (r.rand(N, N) > .92) * 1.4; return _peint(v, [ton(c, k) for k in (.55, .72, .88, 1.04, 1.22, 1.4)], None)
def filament(c, s):
    r = G(s); X = np.arange(N); f = np.array([2.2, 4.4, 5., 3.])[X % 4]; w = np.minimum(255, c * .4 + 153); v = np.tile(f, (N, 1)) + P.vn(r, 8, .8); return _peint(v, [ton(c, .6), ton(c, .8), c, c * .8 + w * .2, c * .55 + w * .45, w, w], None)
def liane_vive(c, s):
    """Fil de lumière : un trait clair, des perles serrées, un halo d'un texel."""
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N)); w = np.minimum(255, c * .25 + 190)
    for y in range(N):
        x = 7 + int(round(np.sin(y * np.pi / 8) * .8)); v[y, x] = 3.4; A[y, x] = 255
        if y % 4 == 1:
            for dx, dy, t in ((-1, 0, 2), (1, 0, 2), (0, 0, 5), (0, 1, 4), (0, -1, 4), (-1, 1, 1), (1, 1, 1)): v[(y + dy) % N, x + dx] = t; A[(y + dy) % N, x + dx] = 255
        if y % 5 == 3: k = r.choice([-2, 2]); v[y, x + k] = 2.4; v[y, x + k // 2] = 2; A[y, x + k] = A[y, x + k // 2] = 255
    return _peint(v, [ton(c, .6), ton(c, .85), c, c * .75 + w * .25, c * .45 + w * .55, w], A)
def fronde(c, s):
    """Une fronde, pied en bas : nervure et folioles alternes qui raccourcissent."""
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N))
    for y in range(N):
        k = 15 - y; X = 7 + (k > 10); v[y, X] = 1.6 + k * .12; A[y, X] = 255
        if k < 2: continue
        L = int(round((6.6 if k % 2 == 0 else 4.6) * np.sin(np.pi * min(1, (k + 2.2) / 17)) ** .8))
        for j in range(1, L + 1):
            for s_ in (-1, 1):
                x, yy = X + s_ * j, y - j // 2
                if 0 <= x < N and 0 <= yy < N: v[yy, x] = 2.2 + 3.4 * j / max(L, 1) + (s_ > 0) * .6; A[yy, x] = 255
    return _peint(v, [ton(c, k) for k in (.45, .62, .78, .94, 1.08, 1.24, 1.4)], A)
def penne(c, s, L0):
    """Un tronçon de fronde, qui se répète le long de la nervure : folioles couchées vers la pointe, serrées, la supérieure posée sur la suivante."""
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N))
    for k in range(3, -1, -1):
        for s_ in (-1, 1):
            y0 = 4 * k + (2 if s_ > 0 else 0) + 1; L = L0 - (r.rand() < .35)
            for j in range(1, L + 1):
                x = (7 - j) if s_ < 0 else (8 + j); y = y0 - j // 2 + (j > L - 2)
                if not 0 <= x < N: continue
                for e in range(3 if 1 < j < L - 1 else 2 if j < L else 1): v[(y + e) % N, x] = (4.6, 3.2, 1.9)[e] + 1.5 * j / L; A[(y + e) % N, x] = 255
    v[:, 7] = 1.2 + (np.arange(N) % 4 == 0); v[:, 8] = 2.2; A[:, 7:9] = 255
    return _peint(v, [ton(c, k) for k in (.46, .62, .78, .92, 1.06, 1.22, 1.38)], A)
def haute(c, s, haut):
    """Hautes tiges sur deux cases ; haut : la moitié du dessus, avec les épis."""
    r = G(s); v = np.zeros((32, N)); A = np.zeros((32, N))
    for i in range(13):
        x = 1.3 + i * 1.1 + r.rand() * .6; L = r.randint(12, 24) if i % 3 else r.randint(24, 32); k = (r.rand() - .5) * 1.5; e = i % 3 == 0
        for j in range(L):
            a = int(round(x + k * (j / 12) ** 2)); y = 31 - j
            if 0 <= a < N: v[y, a] = 1. + 4.4 * j / L; A[y, a] = 255
            if e and j > L - 8 and 0 <= a + (j % 2 * 2 - 1) < N: v[y, a + (j % 2 * 2 - 1)] = 5.2; A[y, a + (j % 2 * 2 - 1)] = 255
    q = slice(0, 16) if haut else slice(16, 32); return _peint(v[q], [ton(c, k) for k in (.48, .64, .80, .96, 1.12, 1.30, 1.5)], A[q])
def petites(c, s, vif=False):
    """Planche de fleurs : trois corolles (5 × 5), une tige, une feuille."""
    im = np.zeros((N, N, 4), np.uint8); w = np.minimum(255, c * .35 + 166); jaune = np.array([246, 214, 110.]) if not vif else np.array([255, 255, 245.]); K = [ton(c, .72), ton(c, .9), c, c * .7 + w * .3, w]
    F = [["..3..", ".343.", "34y43", ".242.", "..2.."], [".3.3.", "34.43", "..y..", "24.42", ".2.2."], [".333.", "34443", "34y43", "24442", ".222."]]
    for n, f in enumerate(F):
        for y in range(5):
            for x in range(5): q = f[y][x]; im[y, n * 5 + x] = (0, 0, 0, 0) if q == "." else (*(jaune if q == "y" else K[int(q)]), 255)
    ve = np.array([88, 122, 62.]) if not vif else ton(c, .55)
    for y in range(N): im[y, 15] = (*ton(ve, 1.15 - .03 * y), 255)
    for y in range(6, 12):
        for x in range(0, 6): d = abs(x - 2.5) + abs(y - 8.5) * .7; im[y, x] = (*ton(ve, 1.2 - .1 * d), 255) if d < 2.9 else (0, 0, 0, 0)
    return Image.fromarray(im)
def bolets(c, s):
    """Planche des bolets : dessus tacheté (8 × 8), flanc, lamelles, pied."""
    r = G(s); im = np.zeros((N, N, 4), np.uint8); im[..., 3] = 255; T = [ton(c, k) for k in (.62, .78, .94, 1.08, 1.24)]
    for y in range(8):
        for x in range(8): d = np.hypot(x - 3.5, y - 3.5); im[y, x, :3] = T[int(np.clip(4.2 - d * .8 + r.rand() * .8, 0, 4))]
    for x, y in ((2, 2), (5, 3), (3, 5)): im[y, x, :3] = (250, 240, 222)
    for x in range(8): im[0:3, 8 + x, :3] = [T[3 - (x % 3 == 0)], T[2], T[1]]; im[3:6, 8 + x, :3] = np.array([236, 216, 178.]) * (.82 + .18 * (x % 2))
    for y in range(8, 16): im[y, :4, :3] = np.array([232, 214, 182.]) * (.78 + .028 * (16 - y)); im[y, 4:, :3] = T[2]
    return Image.fromarray(im)
def litiere(c, s):
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N))
    for k in range(17):
        x, y = r.randint(N, size=2); b = 2 + r.rand() * 3
        for dx, dy, e in FEUILLE[r.randint(4)][:4]:
            if 0 <= y + dy < N and 0 <= x + dx < N: v[y + dy, x + dx] = b + e; A[y + dy, x + dx] = 255
    for k in range(3):
        x, y = r.randint(2, 13, size=2); d = [(1, 0), (0, 1), (1, 1), (1, -1)][r.randint(4)]
        for j in range(r.randint(4, 8)):
            if 0 <= y + d[1] * j < N and 0 <= x + d[0] * j < N: v[y + d[1] * j, x + d[0] * j] = .4; A[y + d[1] * j, x + d[0] * j] = 255
    return _peint(v, [ton(c, k) for k in (.38, .6, .78, .92, 1.06, 1.2, 1.36)], A)

# ---------------------------------------------------------------- modèles
B_ = M.boite; LUIT = M.LUIT
def m_feuillage(t, br, lum=None):
    """Un cube percé et quatre gerbes qui en débordent. lum : couche qui brille."""
    e = [B_((0, 0, 0), (16, 16, 16), {f: {"texture": "#all", "cullface": f} for f in M.FACES})]; uv = [0, 0, 16, 16]
    e += [M.plan(-3.6, 19.6, -3.4, 19.4, 45, t="#b"), M.plan(-3.6, 19.6, -3.4, 19.4, 45, t="#b", axe="z")]
    for ax in ("x", "z"): e.append(dict(B_((-3, 8, -3), (19, 8, 19), {"up": {"uv": uv, "texture": "#b"}, "down": {"uv": uv, "texture": "#b"}}, shade=False), rotation=M.rot(ax, 22.5)))
    tex = {"all": t, "b": br}
    if lum: tex["l"] = lum; e += [dict(M.plan(-3.6, 19.6, -3.4, 19.4, 45, t="#l", axe=a), **LUIT) for a in ("x", "z")] + [B_((-.02, -.02, -.02), (16.02, 16.02, 16.02), {f: {"texture": "#l", "cullface": f} for f in M.FACES}, shade=False, **LUIT)]
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout_mipped", "textures": dict(tex, particle=t), "elements": e}
def m_ramille(t, sorte, ep=1.6, luit=False):
    """Un segment qui va du centre de la case au centre de la case mère. sorte : axe (dessous), arete (dessous et nord), coin (dessous, nord, ouest), noeud."""
    k = dict(shade=False, **LUIT) if luit else {}; a, b = 8 - ep, 8 + ep; f = lambda h: {c: {"uv": [0, 0, 2 * ep, min(16, h)], "texture": "#t"} for c in M.COTES} | {c: {"uv": [0, 0, 2 * ep, 2 * ep], "texture": "#t"} for c in ("up", "down")}
    if sorte == "noeud": return M.base({"t": t}, [B_((a, a, a), (b, b, b), f(2 * ep), **k)])
    if sorte == "axe": return M.base({"t": t}, [B_((a, -8, a), (b, 8 + ep * .8, b), f(16), **k)])
    if sorte == "arete": e = B_((a, 8 - 22.63, a), (b, 8 + ep * .7, b), f(16), **k); e["rotation"] = M.rot("x", 45); return M.base({"t": t}, [e])
    if sorte == "plat": e = B_((a, a, 8 - 22.63), (b, b, 8 + ep * .7), {c: {"uv": [0, 0, 2 * ep, 16], "texture": "#t"} for c in ("up", "down")} | {c: {"uv": [0, 0, 16, 2 * ep], "texture": "#t"} for c in ("west", "east")} | {c: {"uv": [0, 0, 2 * ep, 2 * ep], "texture": "#t"} for c in ("north", "south")}, **k); e["rotation"] = M.rot("y", 45); return M.base({"t": t}, [e])
    return M.base({"t": t}, [B_(tuple(8 - q - max(1.25, ep * .92) for _ in range(3)), tuple(8 - q + max(1.25, ep * .92) for _ in range(3)), f(2 * ep), **k) for q in np.linspace(0, 16, 12 if ep < 1.5 else 10 if ep < 3.5 else 7)])
def m_penne(t, sorte, w):
    """La même géométrie que la ramille, plus deux nappes de folioles en croix le long du segment. w : demi-largeur."""
    m = m_ramille(t, sorte, .6); a, b = 8 - w, 8 + w; u = [a, 0, b, 16]; F = lambda *f, r=0: {q: dict({"uv": u, "texture": "#t"}, **({"rotation": k} if k else {})) for q, k in (f if isinstance(f[0], tuple) else [(q, r) for q in f])}
    if sorte in ("axe", "arete"):
        y0 = -8 if sorte == "axe" else 8 - 22.63; e = [B_((a, y0, 8), (b, 8, 8), F("north", "south"), shade=False), B_((8, y0, a), (8, 8, b), F("west", "east"), shade=False)]
        if sorte == "arete": e = [dict(q, rotation=M.rot("x", 45)) for q in e]
    elif sorte == "plat": z0 = 8 - 22.63; e = [dict(q, rotation=M.rot("y", 45)) for q in (B_((a, 8, z0), (b, 8, 8), F(("up", 180), ("down", 0)), shade=False), B_((8, a, z0), (8, b, 8), F(("west", 90), ("east", 270)), shade=False))]
    elif sorte == "coin": e = [dict(q, rotation=M.rot("y", g, (8 - d, 8 - d, 8 - d))) for d in (1, 7, 13) for g, q in ((45, B_((a - d, -d, 8 - d), (b - d, 15 - d, 8 - d), F("north", "south"), shade=False)), (45, B_((8 - d, -d, a - d), (8 - d, 15 - d, b - d), F("west", "east"), shade=False)))]
    else: e = [M.plan(a, b, 2, 15, 45, (a, 0, b, 13)), M.plan(a, b, 2, 15, 45, (a, 0, b, 13), axe="z")]
    m["elements"] += e; m["ambientocclusion"] = False; return m
VERS = [(x, y, z) for y in (-1, 0, 1) for z in (-1, 0, 1) for x in (-1, 0, 1) if (x, y, z) != (0, 0, 0)]
def nom_vers(d): return "rien" if tuple(d) == (0, 0, 0) else {-1: "b", 0: "", 1: "h"}[int(d[1])] + {-1: "n", 0: "", 1: "s"}[int(d[2])] + {-1: "o", 0: "", 1: "e"}[int(d[0])]
def _tours():
    """Pour chaque sens, le modèle de départ et ses rotations d'état."""
    c, s = (1, 0, -1, 0), (0, 1, 0, -1); r = {}
    for sorte, v in (("axe", (0, -1, 0)), ("arete", (0, -1, -1)), ("coin", (-1, -1, -1)), ("plat", (-1, 0, -1))):
        for x in range(4):
            for y in range(4): X, Y_, Z = v; Y2, Z2 = Y_ * c[x] + Z * s[x], -Y_ * s[x] + Z * c[x]; X3, Z3 = X * c[y] - Z2 * s[y], X * s[y] + Z2 * c[y]; r.setdefault((X3, Y2, Z3), (sorte, x * 90, y * 90))
    return r
TOURS = _tours()
def m_fougerette(t):
    e = [M.plan(1, 15, 0, 15, 45), M.plan(1, 15, 0, 15, 45, axe="z")]; f = {"uv": [0, 0, 16, 16], "texture": "#t"}
    for ax, an, s in (("x", 45, 0), ("x", -45, 0), ("z", 45, 0), ("z", -45, 0), ("x", 22.5, 1), ("x", -22.5, 1), ("z", 22.5, 1), ("z", -22.5, 1)):
        L = 15 if s == 0 else 17; q = B_((0, 0, 8), (16, L, 8), {"north": f, "south": f}, shade=False) if ax == "x" else B_((8, 0, 0), (8, L, 16), {"west": f, "east": f}, shade=False); q["rotation"] = M.rot(ax, an, (8, 0, 8)); e.append(q)
    return M.base({"t": t}, e, ao=False)
def m_haute(b, h):
    e = []
    for y, t in ((0, "#t"), (16, "#h")): e += [M.plan(.8, 15.2, y, y + 16, 45, t=t), M.plan(.8, 15.2, y, y + 16, 45, t=t, axe="z"), M.plan(1.5, 14.5, y, y + 16, 0, t=t, d=5), M.plan(1.5, 14.5, y, y + 16, 0, t=t, axe="z", d=11)]
    return dict(M.base({"t": b, "h": h}, e, ao=False))
def m_fleurettes(t, s, luit=False):
    r = G(s); e = []
    for i in range(7):
        x, z = 2.6 + 10.8 * ((i * .618 + r.rand() * .2) % 1), 2.6 + 10.8 * ((i * .381 + r.rand() * .25) % 1); h = 2.2 + r.rand() * 5.6 + (i == 0) * 3; n = r.randint(3); f = {"uv": [n * 5, 0, n * 5 + 5, 5], "texture": "#t"}; w = 2.1 + r.rand() * .5
        e.append(B_((x - .3, 0, z - .3), (x + .3, h, z + .3), {k: {"uv": [15, 16 - h, 16, 16], "texture": "#t"} for k in M.COTES}, shade=False)); q = B_((x - w, h, z - w), (x + w, h, z + w), {"up": f, "down": f}, shade=False); a = r.randint(3)
        if a: q["rotation"] = M.rot("xz"[a - 1], 22.5 * r.choice([-1, 1]), (x, h, z))
        e.append(dict(q, **LUIT) if luit else q)
        if i % 2 == 0: e.append(B_((x - 1.8, .25 + i * .06, z - 1.8), (x + 1.8, .25 + i * .06, z + 1.8), {"up": {"uv": [0, 6, 6, 12], "texture": "#t"}, "down": {"uv": [0, 6, 6, 12], "texture": "#t"}}, shade=False))
    return M.base({"t": t}, e, ao=False)
def m_chapeau(t, v):
    """Chapeau de champignon d'une case, posé sur sa tige : trois gradins, des lamelles qui luisent dessous."""
    P_ = {"a": ((7.4, 5, 8.2), (5.6, 8.2, 10.6), (3., 10.6, 12.2)), "b": ((5.2, 2, 6.), (4.6, 6., 9.4), (3.2, 9.4, 12.), (1.4, 12., 13.6)), "c": ((7.9, 7.4, 9.4), (6.6, 9.4, 10.8), (2.6, 10.8, 11.6))}[v]; e = []
    for i, (w, y0, y1) in enumerate(P_): e.append(B_((8 - w, y0, 8 - w), (8 + w, y1, 8 + w), {**{k: {"uv": [8, 0, 16, 3], "texture": "#t"} for k in M.COTES}, "up": {"uv": [0, 0, 8, 8], "texture": "#t"}}))
    w, y0, _ = P_[0]; q = B_((8 - w, y0 - .05, 8 - w), (8 + w, y0, 8 + w), {"down": {"uv": [8, 3, 16, 6], "texture": "#t"}}, shade=False); e.append(dict(q, neoforge_data={"block_light": 9, "sky_light": 9})); e.append(B_((6.7, -8, 6.7), (9.3, y0, 9.3), {k: {"uv": [0, 8, 3, 16], "texture": "#t"} for k in M.COTES}))
    return M.base({"t": t}, e)
def corolle(c, s):
    """Planche d'une grande fleur : pétale large (0-7), pétale étroit (8-13), cœur, sépale."""
    r = G(s); im = np.zeros((N, N, 4), np.uint8); w = np.minimum(255, c * .3 + 178); T = [ton(c, k) for k in (.60, .78, .94, 1.06, 1.2)] + [w]
    for x0, larg, haut_ in ((0, 7, 15), (8, 5, 15)):
        for y in range(haut_):
            t = 1 - y / (haut_ - 1); l = larg / 2 * np.sin(np.pi * min(1, .10 + .80 * t)) ** .65
            for x in range(larg):
                d = abs(x - (larg - 1) / 2)
                if d <= l: im[y, x0 + x] = (*T[int(np.clip(1.0 + 3.2 * t + (d > l - .9) * .9 - (d < .6) * 1.1 + r.rand() * .5, 0, 5))], 255)
    im[0:3, 13:16] = (255, 236, 150, 255); im[1, 14] = (255, 255, 235, 255)
    for y in range(4, 12): im[y, 14] = (*ton(np.array([88, 122, 62.]), 1.1 - .04 * y), 255)
    return Image.fromarray(im)
def m_corolle(t, v):
    """Fleur ouverte, coupe ou étoile, posée sur sa tige : des pétales inclinés, un cœur qui luit."""
    e = []; larg = 0 if v != "c" else 1; u = [0, 0, 7, 15] if not larg else [8, 0, 13, 15]; w = 3.6 if not larg else 2.4; L_ = {"a": 8.6, "b": 8.2, "c": 9.6}[v]; base_ = 3.; f = {"uv": u, "texture": "#t"}
    for an in ((22.5, 45) if v == "a" else (22.5,) if v == "b" else (45,)):
        k = L_ * (1. if an == 45 or v != "a" else .72)
        for ax, s_ in (("x", 1), ("x", -1), ("z", 1), ("z", -1)):
            q = B_((8 - w, base_, 8), (8 + w, base_ + k, 8), {"north": f, "south": f}, shade=False) if ax == "x" else B_((8, base_, 8 - w), (8, base_ + k, 8 + w), {"west": f, "east": f}, shade=False); q["rotation"] = M.rot(ax, an * s_, (8, base_, 8)); e.append(q)
    for y in ((base_ + .1,) if v == "b" else (base_ + 1.6, base_ + .3)):   # pétales à plat, tournés d'un huitième
        for a in (45, -45): q = B_((8 - w * .9, y, 8 - L_ * .92), (8 + w * .9, y, 8), {"up": f, "down": f}, shade=False); q["rotation"] = M.rot("y", a, (8, y, 8)); e.append(q); q = B_((8 - w * .9, y, 8), (8 + w * .9, y, 8 + L_ * .92), {k: {"uv": [u[2], u[3], u[0], u[1]], "texture": "#t"} for k in ("up", "down")}, shade=False); q["rotation"] = M.rot("y", a, (8, y, 8)); e.append(q)
    c = {"uv": [13, 0, 16, 3], "texture": "#t"}; e.append(dict(B_((6.7, base_, 6.7), (9.3, base_ + 2.7, 9.3), {k: c for k in M.FACES}, shade=False), **LUIT)); e.append(B_((7.4, -8, 7.4), (8.6, base_, 8.6), {k: {"uv": [14, 4, 15, 9], "texture": "#t"} for k in M.COTES}, shade=False))
    return M.base({"t": t}, e, ao=False)
def m_etoiles(t, s):
    """Petites perles de lumière au bout de tiges courtes."""
    r = G(s); e = []
    for i in range(8):
        x, z = 2.2 + 11.6 * ((i * .618 + r.rand() * .2) % 1), 2.2 + 11.6 * ((i * .381 + r.rand() * .25) % 1); h = 1.2 + r.rand() * 7.5; w = .55 + r.rand() * .5; f = {"uv": [7, 1, 8, 2], "texture": "#t"}
        e += [B_((x - .2, 0, z - .2), (x + .2, h, z + .2), {k: {"uv": [15, 6, 16, 16], "texture": "#t"} for k in M.COTES}, shade=False), dict(B_((x - w, h, z - w), (x + w, h + 2 * w, z + w), {k: f for k in M.FACES}, shade=False), **LUIT)]
    return M.base({"t": t}, e, ao=False)
def m_bolets(t, s):
    r = G(s); e = []
    for i in range(5):
        x, z = 3 + 10 * ((i * .618 + r.rand() * .2) % 1), 3 + 10 * ((i * .381 + .2 + r.rand() * .2) % 1); h = (6.5 if i == 0 else 1.6 + r.rand() * 4); w = (3.1 if i == 0 else 1.3 + r.rand() * 1.1); p = .45 + w * .16
        e.append(B_((x - p, 0, z - p), (x + p, h, z + p), {k: {"uv": [0, 8, 2, min(16, 8 + h)], "texture": "#t"} for k in M.COTES}))
        e.append(B_((x - w, h, z - w), (x + w, h + w * .45, z + w), {**{k: {"uv": [8, 0, 16, 3], "texture": "#t"} for k in M.COTES}, "up": {"uv": [0, 0, 8, 8], "texture": "#t"}, "down": {"uv": [8, 3, 16, 6], "texture": "#t"}})); u = w * .68
        e.append(B_((x - u, h + w * .45, z - u), (x + u, h + w * .85, z + u), {**{k: {"uv": [8, 0, 14, 2], "texture": "#t"} for k in M.COTES}, "up": {"uv": [1, 1, 7, 7], "texture": "#t"}}))
    return M.base({"t": t}, e)
def m_galets(t, s):
    r = G(s); e = []
    for i in range(6):
        x, z = 2.8 + 10.4 * ((i * .618 + r.rand() * .2) % 1), 2.8 + 10.4 * ((i * .381 + r.rand() * .25) % 1); w, d, h = (r.rand(3) * (1.7, 1.7, 1.3) + (.9, .9, .7)) * (1.35 if i == 0 else 1); u, v = r.randint(0, 9, 2)
        for a, y0, y1 in ((1., 0, h), (.66, h, h * 1.45)): q = B_((x - w * a, y0, z - d * a), (x + w * a, y1, z + d * a), {k: {"uv": [float(u), float(v), u + 2 * w * a, v + max(.6, y1 - y0)], "texture": "#t"} for k in M.COTES} | {"up": {"uv": [float(u), float(v), u + 2 * w * a, v + 2 * d * a], "texture": "#t"}}); q["rotation"] = M.rot("y", [0, 22.5, 45, -22.5][i % 4], (x, 0, z)); e.append(q)
    return M.base({"t": t}, e)
def m_litiere(t):
    e = []; f = lambda u=(0, 0, 16, 16): {"uv": list(u), "texture": "#t"}
    e.append(B_((0, .2, 0), (16, .2, 16), {"up": f(), "down": f()}, shade=False)); q = B_((1, .9, 1), (15, .9, 15), {"up": f((2, 2, 16, 16)), "down": f((2, 2, 16, 16))}, shade=False); q["rotation"] = M.rot("y", 45, (8, .9, 8)); e.append(q)
    for ax, x, z, u in (("x", 4, 5, (0, 0, 5, 5)), ("z", 11, 10, (8, 6, 13, 11)), ("x", 9, 3, (4, 9, 9, 14))): q = B_((x - 2.5, 1, z - 2.5), (x + 2.5, 1, z + 2.5), {"up": f(u), "down": f(u)}, shade=False); q["rotation"] = M.rot(ax, 22.5, (x, 1, z)); e.append(q)
    return M.base({"t": t}, e, ao=False)

def ecrire(d, id, nom, g, c, dump):
    """Textures, modèles, états et butin d'un bloc fin. d : dossier de palette (ecrire.Dossier)."""
    C = np.array(P.hx(c)); t_ = id.split("_"); tous = lambda ms: d.simple(id, ms, True)
    if g in ("feuillage", "feuillage_vif"):
        base = C if g == "feuillage" else TE[t_[-1]][1] * 1.05; ms = []; lum = None
        for v in ("", "_b"):
            t, b = d.png(id + v, feuilles(base, id + v)), d.png(id + v + "_brin", rameau(base, id + v + "r"))
            if g != "feuillage": a = np.array(rameau(TE[t_[-1]][3], id + v + "r")); l = a[..., :3].sum(-1); a[..., 3] = np.where((l > np.quantile(l[a[..., 3] > 0], .74)) & (a[..., 3] > 0), 255, 0); a[..., :3] = np.minimum(255, a[..., :3] * 1.12); lum = d.png(id + v + "_lueur", Image.fromarray(a))
            ms.append(d.modele(id + v, m_feuillage(t, b, lum)))
        tous(ms); d.objet(id, ms[0]); d.fini(id, nom, "hoe")
    elif g in ("ramille", "filament"):
        f = g == "filament"; t = d.png(id, (filament if f else ecorce)(TE[t_[-1]][3] if f else C, id)); v = {}
        for gros in (False, True):
            ep = (.8 if f else 1.) if not gros else (1.5 if f else 2.1); m = {q: d.modele(f"{id}_{q}" + ("_gros" if gros else ""), m_ramille(t, q, ep, f)) for q in ("noeud", "axe", "arete", "coin", "plat")}
            for k in [(0, 0, 0)] + VERS: q, x, y = TOURS.get(k, ("noeud", 0, 0)); v[f"gros={str(gros).lower()},vers={nom_vers(k)}"] = dict({"model": m[q]}, **({"x": x} if x else {}), **({"y": y} if y else {}))
        d.etats(id, {"variants": v}); d.objet(id, m["axe"]); d.fini(id, nom, None if f else "axe")
    elif g == "penne":
        T = [d.png(id, penne(C, id, 7)), d.png(id + "_b", penne(C, id + "b", 4))]; v = {}
        for n, (t, w) in enumerate(((T[1], 5.5), (T[0], 8.))):
            m = {q: d.modele(f"{id}_{q}" + ("_gros" if n else ""), m_penne(t, q, w)) for q in ("noeud", "axe", "arete", "coin", "plat")}
            for k in [(0, 0, 0)] + VERS: q, x, y = TOURS.get(k, ("noeud", 0, 0)); v[f"gros={'true' if n else 'false'},vers={nom_vers(k)}"] = dict({"model": m[q]}, **({"x": x} if x else {}), **({"y": y} if y else {}))
        d.etats(id, {"variants": v}); d.objet(id, plat=T[0]); d.fini(id, nom, None)
    elif g == "liane_vive": t = d.png(id, liane_vive(TE[t_[-1]][3], id)); a, b = d.modele(id, M.liane(t, True)), d.modele(id + "_bout", M.liane(t, True, bout=True)); d.etats(id, {"variants": {"bout=false": {"model": a}, "bout=true": {"model": b}}}); d.objet(id, plat=t); d.fini(id, nom, None)
    elif g == "fougerette": t = d.png(id, fronde(C, id)); tous([d.modele(id, m_fougerette(t))]); d.objet(id, plat=t); d.fini(id, nom, None)
    elif g == "haute": a, b = d.png(id, haute(C, id, False)), d.png(id + "_haut", haute(C, id, True)); tous([d.modele(id, m_haute(a, b))]); d.objet(id, plat=b); d.fini(id, nom, None)
    elif g == "fleurettes": t = d.png(id, petites(C, id)); tous([d.modele(id + v, m_fleurettes(t, id + v)) for v in ("", "_b", "_c")]); d.objet(id, d.nom and f"rebirth:block/{d.nom}/{id}"); d.fini(id, nom, None)
    elif g == "etoiles": t = d.png(id, petites(C, id, True)); tous([d.modele(id + v, m_etoiles(t, id + v)) for v in ("", "_b", "_c")]); d.objet(id, f"rebirth:block/{d.nom}/{id}"); d.fini(id, nom, None)
    elif g == "chapeau": t = d.png(id, bolets(C, id)); tous([d.modele(id + "_" + v, m_chapeau(t, v)) for v in "abc"]); d.objet(id, f"rebirth:block/{d.nom}/{id}_a"); d.fini(id, nom, None)
    elif g == "corolle": t = d.png(id, corolle(C, id)); tous([d.modele(id + "_" + v, m_corolle(t, v)) for v in "abc"]); d.objet(id, f"rebirth:block/{d.nom}/{id}_a"); d.fini(id, nom, None)
    elif g == "bolets": t = d.png(id, bolets(C, id)); tous([d.modele(id + v, m_bolets(t, id + v)) for v in ("", "_b", "_c")]); d.objet(id, f"rebirth:block/{d.nom}/{id}"); d.fini(id, nom, None)
    elif g == "galets": t = d.tex(f"roche_{t_[-1]}_3"); tous([d.modele(id + v, m_galets(t, id + v)) for v in ("", "_b", "_c")]); d.objet(id, f"rebirth:block/{d.nom}/{id}"); d.fini(id, nom, None)
    elif g == "litiere": t = d.png(id, litiere(C, id)); tous([d.modele(id, m_litiere(t))]); d.objet(id, plat=t); d.fini(id, nom, None)

# ---------------------------------------------------------------- outils des formes
_proche = {}
def teinte(bloc, parmi=None):
    """La teinte de palette la plus proche d'un bloc."""
    from buildkit.couleurs import table
    from buildkit.gammes import oklab
    k = (bloc, parmi)
    if k not in _proche:
        n = bloc.split("[")[0]; n = n if ":" in n else "minecraft:" + n; q = [t for t in (parmi or TE)]
        for t in q:
            if n.startswith("rebirth:") and n.rstrip("12345").rstrip("_").endswith("_" + t): _proche[k] = t; return t
        try: c = table()[n][1]
        except KeyError: c = table()[n.split(":")[1]][1] if n.split(":")[1] in table() else (120, 120, 120)
        a = oklab([[float(v) for v in c]])[0]; lab = {t: oklab([TE[t][2], TE[t][3]]) for t in q}; _proche[k] = min(q, key=lambda t: min(np.linalg.norm((v - a) * (.5, 1.6, 1.6)) for v in lab[t]))
    return _proche[k]
def ramille(bloc): return "rebirth:ramille_" + teinte(bloc)
def penne_(bloc): return "rebirth:penne_" + teinte(bloc)
def filament_(bloc): return "rebirth:filament_" + teinte(bloc, VIFS)
def brin(b, pts, bloc, n=None, remplace=False, gros=0., droit=False):
    """Trace une ligne d'un seul bloc d'épaisseur. Une ramille pointe vers la case d'où elle vient, en diagonale s'il le faut ; toute autre matière avance
    sans diagonale. gros : part de la longueur en forte section. Renvoie la dernière case."""
    from buildkit.toile import courbe
    p = np.asarray(pts, float); L = np.linalg.norm(np.diff(p, axis=0), axis=1).sum(); n = n or max(4, int(L * 3)); c = courbe(p, n) if len(p) > 2 else np.linspace(p[0], p[1], n); dim = np.array(b.a.shape); ram = "ramille_" in bloc or "filament_" in bloc or "penne_" in bloc; i = None if ram else b.id(bloc); q = None; V = np.round(c).astype(int)
    if ram and L > 5 and not droit:   # rien ne pousse droit : la tige hésite, d'autant plus qu'elle est longue
        t = np.linspace(0, 1, n); r = np.random.default_rng(int(np.abs(p * 97).sum() * 13) % 2 ** 31); u = p[-1] - p[0]; u = u / (np.linalg.norm(u) + 1e-6); A = min(1.05, .28 + L * .045) * (.55 if gros >= 1 else 1); m = max(2, L / 6.5)
        for w in (np.cross(u, (0, 1, .13)), np.cross(u, np.cross(u, (0, 1, .13)))): w = w / (np.linalg.norm(w) + 1e-6); h, k = r.uniform(0, 6.28, 2); c = c + w * (A * np.sin(np.pi * t) ** .5 * (np.sin(t * m * 6.28 + h) * .7 + np.sin(t * m * 13.1 + k) * .45))[:, None]
        V = np.round(c).astype(int)
    if ram:   # on saute d'une case à la plus lointaine de ses voisines : la ligne va droit, en diagonale
        W, k = [V[0]], 0
        while k < len(V) - 1:
            j = k + 1
            while j + 1 < len(V) and np.abs(V[j + 1] - V[k]).max() <= 1: j += 1
            W.append(V[j]); k = j
        V = np.array(W)
    def met(v, d, t):
        k = v - b.o
        if (k >= 0).all() and (k < dim).all() and (remplace or b.a[tuple(k)] == 0): b.a[tuple(k)] = b.id(f"{bloc}[gros={'true' if t < gros else 'false'},vers={nom_vers(d)}]") if ram else i
    for m, v in enumerate(V):
        t = m / len(V)
        if q is None: met(v, (0, -1, 0), t); q = v; continue
        while (q != v).any():
            d = v - q; q = q.copy()
            if ram: e = np.sign(d); q = q + e; met(q, -e, t)
            else: k = int(np.argmax(np.abs(d))); q[k] += np.sign(d[k]); met(q, None, t)
    return q
def poser(b, p, bloc):
    k = np.round(np.asarray(p, float)).astype(int) - b.o
    if (k >= 0).all() and (k < np.array(b.a.shape)).all() and b.a[tuple(k)] == 0: b.a[tuple(k)] = b.id(bloc)
def fabriquer(nom, hauteur, th, graine=0, **options):
    """Comme buildkit.assets.asset, avec une tenue de plus, « fin » : les brins détachés et les herbes autour du pied sont voulus, on n'enlève rien."""
    import buildkit.assets as A; from buildkit.finition import finir; from buildkit.chantier import tenir; from buildkit.finition import nettoyer, purger
    f = A.FAMILLES[nom]; l, bas, marge, tenue, haut = A._ENCOMBREMENT[nom]; R = int(hauteur * l + marge); b = A.Build(f"{nom}_{hauteur}", (-R, R), (-bas, int(hauteur * haut) + 8), (-R, R), None, graine=graine)
    f(b, float(hauteur), th, np.random.default_rng((graine * 7919 + hauteur * 31 + sum(map(ord, nom))) & 0xFFFFFFFF), graine, **options)
    if tenue == "bloc": A._seul_tenant(b)
    elif tenue == "sol": tenir(b); purger(b)
    elif tenue != "fin": nettoyer(b, 5); purger(b)
    if tenue != "fin": finir(b, miettes=0)
    import tailles; b = _large(b, 2); tailles.etoffer(b, th, np.random.default_rng(graine * 31 + hauteur), nom, "bulbe" if nom in ("anemone", "villosites", "gorgone", "tentacules", "dendrite") else "houppe", GRAND <= hauteur); GRAND <= hauteur and alleger(b, graine); raffiner(b, th, np.random.default_rng(graine + hauteur)); return A.rogner(b)
GRAND = 55   # au-delà, une forme se lit de loin : des masses pleines, et le détail fin par endroits seulement
def alleger(b, graine=0):
    """Les grandes couronnes : six feuilles sur dix deviennent des cubes pleins, par nappes. De loin la masse est nette, de près il reste des bouquets ; et la carte graphique respire."""
    from buildkit.bruit import fbm
    for i, e in enumerate(list(b.etats)):
        n = e.replace("minecraft:", "")
        if n.startswith("rebirth:feuillage_") and n[-1] in "123" and "vif" not in n:
            k = np.nonzero(b.a == i)
            if len(k[0]): q = fbm(*(v.astype(np.float32) for v in k), 7, 2, graine + 9) > -.07; b.a[k[0][q], k[1][q], k[2][q]] = b.id(n.replace("feuillage_", "velours_"))
def _large(b, n):
    """Agrandit la grille de n cases de chaque côté, pour que la dernière passe ait la place de déborder."""
    b.a = np.pad(b.a, ((n, n), (0, n), (n, n))); b.o = np.asarray(b.o) - (n, 0, n); b.dim = b.a.shape; return b
DIR = {"down": (1, 1), "up": (1, -1), "north": (2, 1), "south": (2, -1), "west": (0, 1), "east": (0, -1)}   # axe, décalage à appliquer pour amener le voisin
def _voisin(m, k):
    ax, s = DIR[k]; r = np.roll(m, s, ax); z = [slice(None)] * 3; z[ax] = 0 if s == 1 else -1; r[tuple(z)] = False; return r
def raffiner(b, th=None, rng=None):
    """Dernière passe d'une forme : feuillages enfermés remplacés par du plein, petites plantes sur les mousses."""
    et = [e.replace("minecraft:", "") for e in b.etats]; base = [e.split("[")[0] for e in et]; a = b.a; masque = lambda f: np.isin(a, [i for i, e in enumerate(base) if f(e)])
    fin_ = lambda e: e.startswith("rebirth:") and e[8:].split("_")[0] in ("ramille", "branche", "houppe", "bulbe", "rocaille", "penne", "filament", "liane", "lampion", "herbe", "fougerette", "haute", "galets", "litiere", "fleurettes", "bolets", "etoiles", "corolle", "chapeau", "cristal") or "pane" in e or "fence" in e or "chain" in e
    vide = masque(lambda e: e in ("air", "cave_air", "")); mince = masque(fin_); feu = masque(lambda e: e.startswith("rebirth:feuillage_") or e.endswith("_leaves")); plein = ~vide & ~mince
    if feu.any():
        clos = feu & np.logical_and.reduce([_voisin(plein, k) for k in DIR])
        for i in np.unique(a[clos]):
            if base[i].startswith("rebirth:feuillage_vif_"): a[clos & (a == i)] = b.id("rebirth:velours_" + base[i].split("_")[-1] + "_1")
            elif base[i].startswith("rebirth:feuillage_") and base[i][-1] in "123": a[clos & (a == i)] = b.id(base[i].replace("feuillage_", "velours_"))
    pl = (th or {}).get("plantes")
    if pl:
        rng = rng or np.random.default_rng(1); sols = {q.replace("minecraft:", "").split("[")[0] for q in list(th["mousse"]) + list(th.get("sols", ()))}; m = masque(lambda e: e in sols) & _voisin(masque(lambda e: e in ("air", "")), "up"); m[:, -1] = False; x, y, z = np.nonzero(m)
        if len(x):
            from buildkit.bruit import fbm
            d = fbm(x.astype(float), 0. * x, z.astype(float), 5, 2, 7); k = rng.random(len(x)) < th.get("semer", .34) * np.clip(1 + 2.4 * d, 0, 2.4); q = np.array([w for _, w in pl], float); c = rng.choice(len(pl), k.sum(), p=q / q.sum()); ids = np.array([b.id(n) for n, _ in pl]); a[x[k], y[k] + 1, z[k]] = ids[c]
    return b
