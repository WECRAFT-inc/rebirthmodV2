"""Les vingt-sept tenues de bord : chaque uniforme est cousu en volume (col, revers, poches, ceinture, pattes d'épaule, bottes…).
python3 tools/kit/uniformes.py [métiers] : écrit giant/uniforme_*.rbm, textures/giant/uniforme.png et l'aperçu /tmp/kit/uniformes.png.
Repère de chaque membre : pivot à l'origine, y vers le haut, visage vers +z ; +x = côté gauche du joueur (comme armures.py).
Groupes : 0 à 7 membres, 8 ceinture (couleur de l'armure portée), 9 et 10 liserés des pattes d'épaule (couleur du grade)."""
import sys
from kit import *
import pixels as PX
G8 = ("head", "body", "rarm", "larm", "rleg", "lleg", "rboot", "lboot")
OFF = dict(head=(0, 24, 0), body=(0, 24, 0), rarm=(-5, 22, 0), larm=(5, 22, 0), rleg=(-1.9, 12, 0), lleg=(1.9, 12, 0), rboot=(-1.9, 12, 0), lboot=(1.9, 12, 0))

# ---------------------------------------------------------------- matières cousues
# Une étoffe n'a pas de grain tiré au sort : la trame est régulière, et chaque pli est posé là où le corps plie.
def plis(*L): return [(np.array(a, float), np.array(b, float), f, w) for a, b, f, w in L]
# (départ, arrivée, force, largeur) ; le pli part franc et s'éteint. Coordonnées de la face : x vers l'extérieur du membre, y vers le haut.
PLIS = {
    ("arm", "F"): plis(((1.3, -3.2), (-1.9, -4.3), 1.0, .30), ((1.3, -4.1), (-1.2, -4.9), .8, .26), ((1.3, -5.0), (-2.2, -5.2), .7, .26), ((1.3, 1.2), (-1.4, -1.0), .8, .34), ((-3.3, -7.5), (-.4, -7.9), .6, .24), ((1.3, -7.1), (-1.0, -7.6), .5, .24)),
    ("arm", "B"): plis(((-3.3, -3.0), (-.6, -4.4), .8, .30), ((1.3, -3.6), (-1.0, -4.7), .7, .28), ((-3.3, -5.6), (-1.0, -5.0), .6, .26), ((1.3, 1.1), (-1.2, -1.2), .7, .34), ((1.3, -7.7), (-1.4, -7.4), .5, .24)),
    ("arm", "O"): plis(((2.3, -3.9), (-.9, -4.6), .7, .28), ((-2.3, -4.3), (.6, -5.2), .7, .28), ((2.3, -7.6), (-1.0, -7.9), .5, .24), ((-1.6, 1.6), (-.9, -1.6), .4, .4)),
    ("arm", "I"): plis(((2.3, -3.4), (-1.4, -4.2), .8, .28), ((2.3, -4.4), (-1.6, -5.0), .7, .28), ((-2.3, .8), (1.4, -.8), .7, .32)),
    ("leg", "F"): plis(((2.3, -.9), (-1.3, -2.4), .9, .32), ((2.3, -2.0), (-.4, -3.1), .6, .30), ((-2.4, -5.3), (.2, -5.8), .6, .26), ((2.3, -6.6), (-.9, -6.2), .6, .26), ((-2.4, -8.3), (1.3, -8.5), .8, .24), ((2.3, -7.7), (-.8, -7.9), .6, .24)),
    ("leg", "B"): plis(((2.3, -1.2), (-1.6, -2.9), .8, .34), ((-2.4, -5.0), (1.7, -5.4), 1.0, .28), ((2.3, -5.9), (-1.5, -6.1), .9, .28), ((-2.4, -6.7), (.6, -6.6), .6, .26), ((2.3, -8.2), (-1.4, -8.4), .8, .24)),
    ("leg", "O"): plis(((-2.4, -5.1), (1.2, -5.7), .8, .28), ((-2.4, -6.1), (.5, -6.3), .6, .26), ((2.4, -8.2), (-1.5, -8.5), .8, .24), ((-2.4, -7.6), (.9, -7.8), .5, .24)),
    ("leg", "I"): plis(((-2.4, -5.2), (1.2, -5.8), .7, .28), ((2.4, -8.1), (-1.5, -8.4), .7, .24)),
    ("body", "F"): plis(((4.5, -2.4), (1.8, -4.4), .8, .34), ((-4.5, -2.4), (-1.8, -4.4), .8, .34), ((4.5, -3.8), (2.6, -5.2), .5, .30), ((-4.5, -3.8), (-2.6, -5.2), .5, .30), ((4.5, -8.6), (1.9, -8.0), .7, .28), ((-4.5, -8.6), (-1.9, -8.0), .7, .28), ((3.9, -9.5), (1.3, -9.0), .6, .26), ((-3.9, -9.5), (-1.3, -9.0), .6, .26)),
    ("body", "B"): plis(((4.5, -2.6), (2.0, -4.6), .8, .34), ((-4.5, -2.6), (-2.0, -4.6), .8, .34), ((3.0, -9.6), (2.7, -4.6), .6, .34), ((-3.0, -9.6), (-2.7, -4.6), .6, .34), ((4.5, -8.5), (1.7, -8.1), .7, .28), ((-4.5, -8.5), (-1.7, -8.1), .7, .28)),
    ("body", "O"): plis(((-2.4, -2.6), (1.0, -4.0), .7, .30), ((2.4, -8.7), (-1.2, -8.2), .7, .28), ((-2.4, -9.5), (.9, -9.1), .5, .26))}
PLIS[("body", "I")] = PLIS[("body", "O")]
def tons(rmp, v):
    """Tons intermédiaires de la rampe (elle n'en a que neuf)."""
    R = PX.RAMP[rmp].astype(float); q = np.clip(v + 4, 0, 8); i = np.minimum(q.astype(int), 7); f = (q - i)[..., None]; return R[i] * (1 - f) + R[i + 1] * f
def doux(a, n=2):
    for _ in range(n): b = np.pad(a, 1, mode="edge"); a = (b[:-2, 1:-1] + b[2:, 1:-1] + b[1:-1, :-2] + b[1:-1, 2:] + 2 * b[1:-1, 1:-1]) / 6
    return a
def nappe(X, s, g):
    """Bruit lissé dans l'espace : les motifs de camouflage passent d'une face à l'autre sans rupture."""
    p = np.floor(X * 2 + .5) / 2 / s; i = np.floor(p).astype(int); f = p - i; f = f * f * (3 - 2 * f); r = 0
    for c in range(8):
        d = np.array((c & 1, c >> 1 & 1, c >> 2)); k_ = i + d; hsh = (k_[..., 0] * 374761 + k_[..., 1] * 668265 + k_[..., 2] * 987643 + g * 1013) & 0xffff; hsh = (hsh * 48271 % 65521) / 65521.; w = np.prod(np.where(d, f, 1 - f), -1); r = r + hsh * w
    return r
def piquer(v, x0, y0, x1, y1, fort=.8):
    """Surpiqûre : deux points, un vide, et l'ombre du fil dessous."""
    H, W = v.shape
    if y0 == y1: r = [x for x in range(x0, x1) if (x - x0) % 3 < 2]; v[y0, r] += fort; (v.__setitem__((y0 + 1, r), v[y0 + 1, r] - fort * .55) if y0 + 1 < H else None)
    else: r = [y for y in range(y0, y1) if (y - y0) % 3 < 2]; v[r, x0] += fort; (v.__setitem__((r, x0 + 1), v[r, x0 + 1] - fort * .55) if x0 + 1 < W else None)
def tailleur(mat, W, H, P0, nn, u, w, lo, L, lit, membre, D):
    rmp, kind, det = PX.M.get(mat, (mat, "lisse", 0)); kind = kind if kind in ("tissu", "camo", "damier", "refl", "cuir") else "lisse"; m = min(W, H)
    gx, gy = np.meshgrid((np.arange(W) + .5) / W * L[0] + lo[0], (np.arange(H - 1, -1, -1) + .5) / H * L[1] + lo[1]); X = P0 + gx[..., None] * u + gy[..., None] * w
    yy, xx = np.mgrid[0:H, 0:W]; v = np.zeros((H, W)); cote_ = abs(nn[1]) < .5; grand = kind != "cuir" and cote_ and L[0] > 3.6 and L[1] > 5
    if cote_ and m > 2:                                                          # volume : le milieu de la face accroche la lumière, les bords tournent
        t = np.abs((xx + .5) / W * 2 - 1); v += .22 - .62 * t ** 3 * (1 if grand else .6); v += np.interp((yy + .5) / H, (0, 1), (.22, -.30))
    v -= 2.7 * (1 - doux(np.clip(lit, 0, 1), 3))
    lb = "arm" if "arm" in membre else "leg" if "leg" in membre else "body" if membre == "body" else ""
    if grand and lb and kind != "refl":
        sg = -1 if membre[0] == "l" else 1; face = "F" if nn[2] > .7 else "B" if nn[2] < -.7 else "O" if nn[0] * sg < 0 else "I"; a = X[..., 0] * sg if face in "FB" else X[..., 2]; y = X[..., 1]
        clair = PX.RAMP[rmp][4].mean() / 255; doucir = .80 if clair < .35 else .62 if clair < .6 else .34
        for A, B, f, l in PLIS[(lb, face)]:
            d = B - A; n2 = float(d @ d); t = np.clip(((a - A[0]) * d[0] + (y - A[1]) * d[1]) / n2, 0, 1); cx, cy = A[0] + t * d[0], A[1] + t * d[1] + np.sin(t * 3.1) * .16; r = np.hypot(a - cx, y - cy); s_ = np.sign(y - cy) if abs(d[0]) > abs(d[1]) else np.sign(a - cx); q = f * doucir * np.clip((1 - t) * 1.6, 0, 1) ** .8; e = l * (1.15 - .5 * t)
            v -= 1.15 * q * np.exp(-(r / e) ** 2) * np.where(s_ < 0, 1, .55); v += .62 * q * np.exp(-((r - e * 1.7) / e) ** 2) * (s_ > 0)
        v = np.round(v * 4) / 4                                                   # paliers nets : on reste au pixel
        def ligne(cond, k=-.75): v[cond] += k
        px = .55 / D
        if lb == "leg":
            if face in "O": ligne(np.abs(a) < px, -.9); ligne(np.abs(a - 2 * px) < px, .4)          # couture de côté
            if face == "F":                                                       # poche en biais et sa piqûre
                if abs(X[0, 0, 2]) < 2.55:
                    for q, (f_, z_) in enumerate(((-1.2, 1), (.6, 0))):
                        A, B = np.array((-.75 + q * .5, -.25)), np.array((-2.35 + q * .5, -2.5 - q * .1)); d = B - A; t = np.clip(((a - A[0]) * d[0] + (y - A[1]) * d[1]) / (d @ d), 0, 1); ligne((np.hypot(a - A[0] - t * d[0], y - A[1] - t * d[1]) < .15) & ((yy % 3 < 2) | (z_ == 1)), f_)
            if face == "B" and abs(X[0, 0, 2]) < 2.55:                             # poche plaquée au dos
                x0, x1, y0, y1 = -1.75, 1.45, -4.3, -1.1; i = (a > x0) & (a < x1) & (y > y0) & (y < y1); b = i & ~((a > x0 + 2 * px) & (a < x1 - 2 * px) & (y > y0 + 2 * px) & (y < y1 - 2 * px)); ligne(b, -.8); c = i & ~b & ~((a > x0 + 6 * px) & (a < x1 - 6 * px) & (y > y0 + 6 * px)) & ((a > x0 + 4 * px) & (a < x1 - 4 * px) & (y > y0 + 4 * px)) & ((xx + yy) % 3 < 2); ligne(c, .5); ligne(i & (np.abs(y - y1 + .75) < px), -.55)
        if lb == "arm":
            if face == "B": ligne(np.abs(a + 1.0) < px, -.7); ligne(np.abs(a + 1.0 - 2 * px) < px, .35)
            ligne(np.abs(y - 1.05) < px, -.6)
        if lb == "body" and face == "B": ligne((np.abs(a) < px) & (y < -3), -.6); ligne((np.abs(a - 2 * px) < px) & (y < -3), .3)
        if lb == "body" and face in "OI": ligne(np.abs(a) < px, -.8); ligne(np.abs(a - 2 * px) < px, .35)
    elif m >= 3 and kind != "refl":                                              # pièce rapportée : arête claire, ombre dessous, piqûre à deux texels du bord
        k_ = .55 if kind != "lisse" else .9; v[0] += k_; v[-1] -= k_ * 1.1; v[:, 0] += k_ * .35; v[:, -1] -= k_ * .5
        if kind in ("tissu", "camo") and m >= 12:
            piquer(v, 2, 2, W - 2, 2); piquer(v, 2, H - 3, W - 2, H - 3); piquer(v, 2, 3, 2, H - 3); piquer(v, W - 3, 3, W - 3, H - 3)
        elif kind in ("tissu", "camo") and 7 <= m < 12 and W >= 8: piquer(v, 2, H - 3, W - 2, H - 3, .6)
        elif kind in ("tissu", "camo") and 4 <= m < 7 and max(W, H) >= 12: (piquer(v, 1, H // 2, W - 1, H // 2, .5) if W > H else piquer(v, W // 2, 1, W // 2, H - 1, .5))
    elif m == 2: (v.__iadd__(np.where(yy == 0, .5, -.5)) if W >= H else v.__iadd__(np.where(xx == 0, .3, -.3)))
    if kind == "tissu": q = (xx + yy) % 4; v += np.where(q == 0, .13, np.where(q == 2, -.13, 0))              # sergé
    elif kind == "cuir":
        if m >= 6: v += np.where(yy == max(1, int(H * .22)), .9, 0) + np.where(yy == max(1, int(H * .22)) + 1, .4, 0); piquer(v, 1, H - 3, W - 1, H - 3, .6)
        elif m >= 4 and W > 6: v[1] += .4
    elif kind == "refl": v = .9 + v * .6 + np.where((xx + yy) % 4 == 0, .55, np.where((xx - yy) % 4 == 0, -.35, 0)); (v.__setitem__(0, v[0] - 1.1), v.__setitem__(-1, v[-1] - 1.4)) if H > 3 else None
    elif kind == "damier": v += np.where((xx // 2 + yy // 2) % 2 == 0, 2.6, -2.8)
    elif kind == "lisse" and m >= 6: v[1, 1:max(2, W // 2)] += .8
    c = tons(rmp, v)
    if kind == "camo":
        a_, b_ = nappe(X, 2.1, 3), nappe(X, 1.7, 11); c = np.where((a_ > .60)[..., None], tons(det[0], v), c); c = np.where((b_ > .66)[..., None], tons(det[1], v), c); q = (xx + yy) % 4
    return np.concatenate([np.clip(np.round(c), 0, 255).astype(np.uint8), np.full((H, W, 1), 255, np.uint8)], 2)
Model.peintre = staticmethod(tailleur); FIN = 4                                    # texels par unité : le double des blocs, la couture tient en un texel
def etoffe(n, c, kind="tissu", det=0, **kw): PX.add("u_" + n, c, **kw); PX.M["u_" + n] = ("u_" + n, kind, det); return "u_" + n
SO = dict(sh=(.80, .62, .48, .36), hi=(.22, .44, .66, .9))
for n, c, k in (("cuir", "#5a3d28", "cuir"), ("cuir_n", "#2a2a30", "cuir"), ("cuir_f", "#8a5a30", "cuir"), ("botte", "#24252c", "cuir"), ("botte_b", "#4a3524", "cuir"), ("botte_g", "#4b4f58", "cuir"), ("botte_w", "#d6dadf", "cuir"), ("semelle", "#15161a", "cuir"), ("gant", "#33353d", "cuir"), ("gant_b", "#7a5a38", "cuir"), ("gant_j", "#c79a3a", "cuir"),
                ("refl", "#c9ced6", "refl"), ("damier", "#8d8d8d", "damier"), ("chemise", "#dfe3ea", "tissu"), ("noir", "#1e2026", "tissu"), ("sangle", "#3a3c44", "tissu"), ("kaki", "#6d6a4a", "tissu")): etoffe(n, c, k, **(SO if c < "#7" else {}))
etoffe("verre", "#3f8f9c", "lisse", sh=(.8, .6, .45, .3)); PX.add("laiton", "#d0a24a", cool=.28, top="#fff2b4"); PX.M["laiton"] = ("laiton", "worn", ("laiton", 0)); PX.add("acier", "#9aa3b0"); PX.M["acier"] = ("acier", "worn", ("acier", 0)); PX.add("teinte", "#b4b4b4", sh=(.80, .62, .46, .34), cool=0, top="#ffffff")
def pix(name, rows, pal):
    im = Image.new("RGBA", (len(rows[0]), len(rows))); [im.putpixel((x, y), h(pal[c])) for y, r in enumerate(rows) for x, c in enumerate(r)]; AT.put(name, im)
def decals():
    pix("croix", ["wwwwwww", "wwwrwww", "wwwrwww", "wrrrrrw", "wwwrwww", "wwwrwww", "wwwwwww"], dict(w="#f2f4f6", r="#d03a3a"))
    pix("badge", ["aaaaaaaa", "abbbwwwa", "abbbwdwa", "abbbwwwa", "awwwwwwa", "aaaaaaaa"], dict(a="#5a6470", b="#6fa8d8", w="#f0f3f6", d="#9aa4ae"))
    pix("rubans", ["rrwbbyyggw", "rrwbbyyggw", "bbywwrrwbb", "bbywwrrwbb"], dict(r="#c03a3a", w="#eceff2", b="#3a68b8", y="#e0b840", g="#3f9a54"))
    pix("tablette", ["kkkkkkkk", "kabbbbak", "kbcbcbbk", "kbbcbcbk", "kabbbbak", "kkkkkkkk"], dict(k="#22242c", a="#2a1c4a", b="#4a2f8a", c="#b79aff"))
    pix("radio", ["kkkk", "kggk", "kggk", "kkkk", "krkk", "kkkk"], dict(k="#1c1e24", g="#5dffb0", r="#ff6350"))
    pix("nametag", ["aaaaaaaa", "awwwwwwa", "awddddwa", "aaaaaaaa"], dict(a="#c99a42", w="#fbf6e6", d="#6a5a3a"))
    pix("montre", ["kk", "ck"], dict(k="#1c1e24", c="#bff4ff"))
class U(Model):
    def boite(s, a, b, mat, **k): s.box(a, b, mat, **k)
def cote(m, g): return m._X(m, np.diag((-1. if g[0] == "l" else 1., 1., 1.025 if "arm" in g else .972 if g[0] == "l" else 1.)), np.zeros(3))
FR = 2.62       # avant du buste : tout ce qui est cousu dessus part de là

# ---------------------------------------------------------------- pièces de couture
def buste(m, J):
    f = J["f"]; m.box((-4.55, -12, -2.55), (4.55, .12, 2.55), f)
    if J.get("ourlet", 1): m.box((-4.8, -12.35, -2.8), (4.8, -11, 2.8), J.get("bas", f))
    if J.get("empiecement"): m.box((-4.72, -2.9, -2.72), (4.72, .3, 2.72), J["empiecement"]); m.box((-4.76, -3.3, -2.76), (4.76, -2.9, 2.76), J["liseré"])
def col(m, J):
    k, c, f = J.get("col", "droit"), J.get("chemise", "u_chemise"), J["f"]
    if k == "droit": m.box((-3.1, -.2, -2.9), (3.1, 1.3, -1.6), f); [m.box((q * 2.1, -.3, -2.4), (q * 3.5, 1.25, 2.6), f) for q in (-1, 1)]; [m.box((q * .5, -.6, 2.2), (q * 3.3, 1.0, 3.2), f) for q in (-1, 1)]; [m.box((q * .5, 1.0, 2.15), (q * 3.4, 1.25, 3.25), J["liseré"]) for q in (-1, 1)]
    elif k == "haut": m.box((-3.8, -.4, -3.3), (3.8, 2.6, -1.9), f); [m.box((q * 2.6, -.4, -3), (q * 4, 2.5, 3), f) for q in (-1, 1)]; m.box((-3.6, -.6, 2.2), (3.6, 1.7, 3.5), f); m.box((-3.7, 1.7, 2.1), (3.7, 2.1, 3.6), J["liseré"]); m.box((-3.9, 2.5, -3.4), (3.9, 2.9, -1.8), J["liseré"])
    elif k in ("chemise", "revers", "cravate"):
        m.box((-1.9, -5.4, 2.2), (1.9, .2, 2.68), c); m.box((-3, -.2, -2.9), (3, 1.2, -1.6), c)
        for q in (-1, 1):
            m.box((q * 2, -.3, -2.2), (q * 3.3, 1.15, 2), c)
            with m.at(q * 1.5, -.1, 2.7, rz=q * 24, rx=-10): m.box((-1.5, -1.4, -.2), (1.5, .9, .7), c)
        if k != "chemise":
            m.box((-.75, -1.6, 2.6), (.75, -.5, 3.35), J.get("cravate", "red")); m.box((-.6, -5.6, 2.6), (.6, -1.5, 3), J.get("cravate", "red"))
        if k != "chemise" or J.get("veste"):
            for q in (-1, 1):
                with m.at(q * 2.75, -2.6, 2.62, rz=q * -17): m.box((-1.35, -3.6, 0), (1.25, 2.7, .62), J.get("revers", f)); m.box((q * -1.7 - .4, .3, .1), (q * -1.7 + 1, 1.6, .75), J.get("revers", f)) if 0 else None
                with m.at(q * 3.3, .3, -.2, rz=q * -8): m.box((-1.1, -.5, -2.6), (1, .8, 2.7), J.get("revers", f))
            m.box((-3.4, -.3, -3.1), (3.4, 1.05, -2.3), J.get("revers", f))
    elif k == "v":
        for q in (-1, 1):
            with m.at(q * 1.45, -1.3, 2.66, rz=q * -34): m.box((-.45, -1.9, 0), (.45, 2.3, .45), J["liseré"])
        m.box((-1.3, -1.6, 2.4), (1.3, .15, 2.6), c); m.box((-2.8, -.1, -2.8), (2.8, .5, -1.8), J["liseré"])
    elif k == "foulard": m.box((-2.6, -.5, -2.9), (2.6, 1.4, -1.6), c); [m.box((q * 1.7, -.5, -2.4), (q * 3.2, 1.3, 2.4), c) for q in (-1, 1)]; m.box((-2.2, -1.1, 2.3), (2.2, .9, 3.4), c); m.box((-.8, -2.4, 2.8), (.8, -.8, 3.7), c)
    elif k == "capuche":
        m.box((-3.8, -1.6, -5.2), (3.8, 2.2, -2.4), J["empiecement"]); m.box((-3, -.6, -5.8), (3, 1.4, -5), J["empiecement"]); [m.box((q * 2.6, -.5, -3.4), (q * 4.2, 2, 2.6), J["empiecement"]) for q in (-1, 1)]; [m.box((q * .4, -.9, 2.2), (q * 3.8, 1.4, 3.4), J["empiecement"]) for q in (-1, 1)]; [m.box((q * 1.6 - .2, -3.4, 3), (q * 1.6 + .2, -.8, 3.4), "acier") for q in (-1, 1)]
def zip_(m, J, x=0, y0=-9.6, y1=-.4): m.box((x - .75, y0, 2.4), (x + .75, y1, 2.95), J.get("patte", J["f"])); m.box((x - .22, y0 + .2, 2.9), (x + .22, y1 - .1, 3.12), "acier"); m.box((x - .35, y1 - 1.6, 3), (x + .35, y1 - .6, 3.4), "acier")
def boutons(m, J, n=4, deux=True, mat="laiton", y0=-1.9, pas=2.1, e=1.55):
    for i in range(n): [m.box((x - .42, y0 - i * pas - .42, 2.7), (x + .42, y0 - i * pas + .42, 3.2), mat) for x in ((-e, e) if deux else (0,))]
def poche(m, x, y, w, H, mat, rabat=None, z=FR, bouton=None):
    m.box((x - w / 2, y - H, z - .15), (x + w / 2, y, z + .45), mat); m.box((x - w / 2 - .15, y - H * .36, z), (x + w / 2 + .15, y + .15, z + .72), rabat or mat)
    if bouton: m.box((x - .3, y - H * .36 + .15, z + .6), (x + .3, y - H * .36 + .7, z + .95), bouton)
def pose(m, x, y, w, H, dec, z=3.12, glow=0): m.box((x - w / 2 - .15, y - H / 2 - .15, FR - .1), (x + w / 2 + .15, y + H / 2 + .15, z - .05), "acier"); m.face(((x - w / 2, y - H / 2, z), (x + w / 2, y - H / 2, z), (x + w / 2, y + H / 2, z), (x - w / 2, y + H / 2, z)), dec, glow, stretch=True)
def bande(m, y, H=.95, x=4.62, z=2.62, fond=None, mat="u_refl"):
    if fond: m.box((-x, y - .32, -z), (x, y + H + .32, z), fond)
    m.box((-x - .05, y, -z - .05), (x + .05, y + H, z + .05), mat)
def bretelles(m, J, mat, larg=1.1, x=2.7, dos=True):
    for q in (-1, 1): m.box((q * x - larg / 2, -9.8, 2.4), (q * x + larg / 2, .2, 3.05), mat); m.box((q * x - larg / 2, -.05, -2.9), (q * x + larg / 2, .45, 3.05), mat); (m.box((q * x - larg / 2, -9.8, -3.0), (q * x + larg / 2, .2, -2.4), mat) if dos else None)
def gilet(m, J, mat, bandes=True):
    for q in (-1, 1): m.box((q * .55, -9.4, -2.95), (q * 4.85, .05, 2.95), mat); m.box((q * 1.6, -.1, -2.6), (q * 4.4, .5, 2.6), mat); m.box((q * .45, -9.4, 2.5), (q * .95, -.2, 3.1), J["liseré"])
    m.box((-1, -9.4, -2.96), (1, .05, -2.5), mat)
    if bandes: [m.box((min(q * .6, q * 4.95), y, -3.05), (max(q * .6, q * 4.95), y + .95, 3.05), "u_refl") for q in (-1, 1) for y in (-8.2, -5.2)]; [m.box((q * 3.1 - .45, -5, -3.05), (q * 3.1 + .45, -.1, 3.05), "u_refl") for q in (-1, 1)]
def ceinture(m, J):
    """Ceinture teintée par l'armure portée ; boucle et passants à part."""
    w, z = J.get("cx", 4.82), J.get("cz", 2.82)
    m.box((-w, -11, -z), (w, -9.75, z), "tint")
def boucle(m, J):
    z = J.get("cz", 2.82); mt = J.get("boucle", "acier"); m.box((-1.15, -11.25, z - .2), (1.15, -9.5, z + .5), mt); m.box((-.6, -10.8, z + .3), (.6, -9.95, z + .62), "u_cuir_n"); [m.box((x - .3, -11.15, z - .3), (x + .3, -9.6, z + .22), J["f"]) for x in (-3.4, 3.4)]
def bandouliere(m, mat, z=2.62, balles=False):
    """Baudrier d'un seul tenant, de l'épaule droite à la hanche gauche, devant et derrière."""
    with m.at(0, -4.7, z, rz=-47): m.box((-6.1, -.75, -.1), (6.1, .75, .45), mat); m.box((2.2, -.95, .4), (3.6, .95, .7), "laiton"); m.box((2.55, -.5, .6), (3.25, .5, .8), "u_cuir_n"); [(m.box((x - .24, -.62, .4), (x + .24, .5, .8), "laiton"), m.box((x - .36, -.28, .75), (x + .36, .1, .9), "u_cuir")) for x in (-4.4, -3.5, -2.6, -1.7, -.8, .1, 1.0) if balles]
    with m.at(0, -4.7, -z, rz=-47): m.box((-6.1, -.75, -.45), (6.1, .75, .1), mat)
def cordons(m):
    """Fourragère : deux cordons tressés qui tombent de l'épaule et remontent au premier bouton, par-dessus le revers."""
    m.sweep([(-4.05, .5, 2.4), (-4.25, -1.6, 3.3), (-3.95, -3.6, 3.55), (-2.7, -4.9, 3.5), (-1.3, -4.75, 3.2)], .17, "laiton", 4)
    m.sweep([(-4.0, .5, 2.4), (-3.65, -1.5, 3.4), (-2.75, -3.0, 3.6), (-1.35, -3.9, 3.3)], .17, "laiton", 4)
    m.box((-4.45, .1, 1.5), (-3.6, .75, 2.8), "laiton")
def etui(m):
    with m.at(-5.1, -11, .1, rz=-6): m.box((-1.5, -4.6, -1.7), (.5, .5, 1.6), "u_cuir_n"); m.box((-1.7, -.6, -1.9), (.7, .8, 1.8), "u_cuir_n"); m.box((-1.1, .5, -1.1), (.2, 2, .5), "gun"); m.box((-1.9, -2.6, -.5), (-1.3, -1.8, .5), "acier")
def sacoche(m, J, mat=None, extra=None):
    mt = mat or J.get("cuir", "u_cuir")
    with m.at(5, -11, 0, rz=6): m.box((-.4, -3.4, -1.9), (1.7, .4, 1.9), mt); m.box((-.5, -.8, -2.1), (1.95, .7, 2.1), mt); m.box((1.7, -1.3, -.5), (2.1, -.4, .5), "laiton")
    if extra == "outils": [m.box((x, -11.4, z), (x + .8, -8.6, z + .8), c) for x, z, c in ((5, -1.4, "red"), (5.2, .2, "acier"), (5, 1.2, "amber"))]
def manches(m, J, g):
    f = J.get("fm", J["f"]); court = J.get("court")
    with cote(m, g):
        if court:
            m.box((-3.5, -3.1, -2.45), (1.4, 2.35, 2.45), f); m.box((-3.75, -3.6, -2.7), (1.6, -2.3, 2.7), J.get("ourlet_m", f)); m.box((-3.8, -2.4, -2.75), (1.62, -2.05, 2.75), J["liseré"])
        else:
            m.box((-3.4, -9.7, -2.38), (1.35, 2.3, 2.38), f); m.box((-3.62, -10, -2.58), (1.5, -8.5, 2.58), J.get("poignet", f)); m.box((-3.66, -8.7, -2.62), (1.52, -8.3, 2.62), J["liseré"])
            with m.at(-3.35, -4.2, 0): m.box((-.35, -1.6, -1.7), (.2, 1.6, 1.7), J.get("coude", f)) if J.get("coude") else None
        if J.get("epaule"): m.box((-3.75, -.6, -2.62), (1.45, 2.5, 2.62), J["epaule"])
        if J.get("bande_m"): m.box((-3.6, -4.4, -2.6), (1.5, -3.0, 2.6), J["bande_m"]); m.box((-3.68, -4.1, -2.68), (1.56, -3.3, 2.68), "u_refl")   # entre l'écusson et les galons
        if J.get("gant"): m.box((-3.45, -10.5, -2.45), (1.42, -8.9, 2.45), J["gant"]); m.box((-3.7, -9.1, -2.68), (1.58, -8.3, 2.68), J["gant"])
        if J.get("montre") and g == "larm": m.box((-3.55, -9.2, -2.5), (1.5, -8.4, 2.5), "u_cuir_n"); m.box((-3.95, -9.5, -.8), (-3.4, -8.1, .8), "led_cyan", glow=True)
        if J.get("pattes"):
            m.box((-3.7, 2.2, -1.75), (.9, 2.85, 1.75), J["pattes"]); m.box((.2, 2.7, -.45), (.9, 3.2, .45), "laiton" if J.get("or") else "acier")
def patte_liseré(m, J, g):
    if J.get("pattes"):
        with cote(m, g): m.box((-3.95, 2.3, -1.9), (.95, 2.6, 1.9), "tint"); m.box((-4.0, 2.25, -1.8), (-3.55, 2.95, 1.8), "tint")
def jambes(m, J, g):
    p = J["p"]
    with cote(m, g):
        m.box((-2.42, -9.6, -2.42), (2.34, -.05, 2.42), p)
        if J.get("cotes_p"): m.box((-2.6, -9.4, -.45), (-2.3, -.1, .45), J["cotes_p"])
        if J.get("cargo"): m.box((-3.05, -6.4, -1.7), (-2.3, -3.2, 1.7), p); m.box((-3.2, -4.1, -1.85), (-2.3, -2.9, 1.85), p); m.box((-3.4, -4, -.3), (-3.1, -3.5, .3), "acier")
        if J.get("genou"):
            with m.at(-.05, -6, 2.5, rx=-5): m.box((-2, -1.5, -.4), (1.95, 1.6, .65), J["genou"]); m.box((-1.4, -.9, .5), (1.35, .9, .95), J["genou"]); 
            m.box((-2.55, -7.2, -2.55), (2.45, -6.6, 2.55), "u_sangle")
        if J.get("bande_j"): m.box((-2.55, -8.9, -2.55), (2.45, -7.4, 2.55), J["bande_j"]); m.box((-2.62, -8.5, -2.62), (2.5, -7.7, 2.62), "u_refl")
        if J.get("blouse"):                                                       # pans de blouse ou de manteau, ouverts devant
            L, c = J["blouse"], J["f"]; m.box((-2.95, -L, -2.95), (-2.35, .3, 2.95), c); m.box((-2.95, -L, -3), (2.2, .3, -2.4), c); m.box((-2.95, -L, 2.4), (1.0, .3, 3), c); m.box((-3.05, -L - .2, -3.1), (2.2, -L + .5, -2.35), J.get("bas", c)); m.box((-3.05, -L - .2, 2.35), (1.05, -L + .5, 3.1), J.get("bas", c)); m.box((-3.05, -L - .2, -3.05), (-2.3, -L + .5, 3.05), J.get("bas", c))
            if J.get("poche_b"): m.box((-2.5, -3.6, 2.9), (.5, -.9, 3.35), c); m.box((-2.7, -1.5, 2.95), (.7, -.7, 3.5), c)
        if J.get("tablier"): m.box((-2.6, -6.4, 2.35), (2.4, .4, 2.95), J["tablier"]); m.box((-2.7, -6.7, 2.3), (2.5, -6.1, 3.05), J["liseré"])
def bottes(m, J, g):
    b, hh = J.get("botte", "u_botte"), J.get("tige", 8.6)
    with cote(m, g):
        m.box((-2.72, -12.05, -2.72), (2.6, -hh, 2.72), b); m.box((-2.95, -hh - .6, -2.95), (2.78, -hh + .35, 2.95), J.get("revers_b", b)); m.box((-2.5, -12.05, 2.5), (2.4, -10.1, 3.9), b); m.box((-2.2, -10.4, 2.5), (2.1, -9.5, 3.3), b)
        m.box((-2.95, -12.35, -2.95), (2.8, -11.7, 4.1), J.get("semelle", "u_semelle")); m.box((-2.3, -12, 3.6), (2.2, -10.7, 4.2), J.get("bout", b))
        if J.get("lacets", 1):
            for i in range(3): m.box((-.8, -hh - 1.05 - i * .62, 2.65), (.7, -hh - .85 - i * .62, 2.92 + (.45 if -hh - .95 - i * .62 < -9.5 else 0) + (.6 if -hh - .95 - i * .62 < -10.1 else 0)), J.get("lacet", "u_sangle"))
        else: m.box((-2.85, -hh - 2, -.8), (-2.6, -hh - 1.2, .8), "acier")
def casquette(m, J):
    f = J["f"]; m.box((-4.9, 6.9, -4.9), (4.9, 9.1, 4.9), f); m.box((-5.05, 6.5, -5.05), (5.05, 7.9, 5.05), J.get("bandeau", "u_noir")); m.cbox((-5.9, 9, -5.7), (5.9, 10.7, 6), f, 1.4); m.cbox((-5.2, 10.6, -5), (5.2, 11.3, 5.2), f, 1.2)
    with m.at(0, 6.9, 4.8, rx=16): m.box((-4.3, -.4, 0), (4.3, .25, 3.1), "u_cuir_n"); m.box((-4.4, -.5, 2.8), (4.4, .35, 3.3), "laiton" if J.get("or") else "acier")
    m.box((-3.8, 6.7, 5), (3.8, 7.3, 5.35), "laiton" if J.get("or") else "acier"); m.box((-1.1, 7.9, 4.9), (1.1, 10, 5.6), "laiton" if J.get("or") else "acier"); m.box((-.5, 8.5, 5.5), (.5, 9.4, 5.9), "led_cyan" if not J.get("or") else "red", glow=not J.get("or"))
def casque_audio(m, c="u_cuir_n"):
    m.box((-4.9, 8.4, -.9), (4.9, 9.4, .9), "char")
    for q in (-1, 1): m.box((q * 4.4, 4.4, -.8), (q * 5.1, 9.2, .8), "char"); m.cbox((min(q * 4.5, q * 6), 2.4, -1.9), (max(q * 4.5, q * 6), 6, 1.9), c, .6); m.box((q * 6 - .1, 3.4, -.8), (q * 6 + .1, 5, .8), "acier")
    m.sweep([(5.4, 3, 1.4), (5.6, 1.6, 4), (3.4, 1, 5.4)], .3, "char", 4); m.box((2.4, .6, 4.9), (3.6, 1.6, 5.7), "black")
def lunettes(m, y=-.9, c="glass_v"):
    for q in (-1, 1): m.cbox((min(q * .3, q * 2.7), y - 1.1, 3), (max(q * .3, q * 2.7), y + .9, 4.2), "u_cuir_n", .5); m.box((q * 1.5 - .75, y - .75, 4.15), (q * 1.5 + .75, y + .55, 4.35), "u_verre")

# ---------------------------------------------------------------- les métiers
def T(f, p, l, **k): d = dict(f=f, p=p); d["liseré"] = l; d.update(k); return d
def metiers():
    E = etoffe; marine, nuit = E("marine", "#2c456f"), E("nuit", "#1f2a46"); D = {}
    D["equipage"] = T(marine, E("marine_p", "#263a60"), "cyan", empiecement=nuit, pattes=nuit, poignet=nuit, cargo=1, x=lambda m, J: (zip_(m, J), poche(m, -2.6, -4.2, 2.6, 2.6, marine, nuit), poche(m, 2.6, -4.2, 2.6, 2.6, marine, nuit), bande(m, -8.8, .4, mat="cyan"), m.box((-3, -8.6, -3.1), (3, -3.6, -2.5), nuit)))
    D["officier"] = T(E("off", "#1d2947"), E("off_p", "#1a2340"), "laiton", col="cravate", cravate=E("cr_n", "#14161c"), veste=1, pattes=E("off_e", "#141b30"), poignet=E("off_e2", "#141b30"), cotes_p="laiton", **{"or": 1}, casquette=1, botte="u_botte", tige=7.4, lacets=0, boucle="laiton",
        x=lambda m, J: (boutons(m, J, 3, y0=-5.2, pas=1.75, e=1.9), pose(m, 2.75, -3.3, 2.5, 1, "rubans", 3.5), cordons(m), [m.box((q * 3.1 - 1.15, -7.9, 2.5), (q * 3.1 + 1.15, -7.35, 2.95), J["f"]) for q in (-1, 1)]))
    camo = E("camo", "#4d5a38", "camo", ("u_camo1", "u_camo2")); E("camo1", "#343d28"); E("camo2", "#6a5a3c"); gil = E("plate", "#3b4430")
    D["armee"] = T(camo, camo, gil, col="droit", poignet=camo, gant="u_gant", cargo=1, genou=gil, botte="u_botte_b", coude=gil, etui=1, sacoche=1, cuir=gil,
        x=lambda m, J: (m.cbox((-4.3, -9.2, 2.4), (4.3, -1.4, 3.9), gil, .6), m.cbox((-4.3, -9.4, -4), (4.3, -.6, -2.4), gil, .6), [m.box((q * 2.7 - .8, -1.6, -3.2), (q * 2.7 + .8, .75, 3.2), gil) for q in (-1, 1)], [m.box((-4.95, y, -2.9), (4.95, y + 1.2, 2.9), "u_sangle") for y in (-7.4, -4.8)], [poche(m, x, -5.8, 2.1, 3.2, gil, "u_sangle", 3.9) for x in (-2.6, 0, 2.6)], pose(m, -2.3, -3.1, 1.9, 2, "radio", 4.6), [m.box((-3.8, y, 3.85), (3.8, y + .35, 4.1), "u_sangle") for y in (-2.4, -4.6)], m.box((2, -3.4, 3.8), (3.7, -2, 4.4), "u_camo2"), [m.box((-3.8, y, -4.25), (3.8, y + .4, -3.95), "u_sangle") for y in (-3, -4.6, -6.2, -7.8)]))
    ol = E("olive", "#4a5232"); D["armee_officier"] = T(ol, E("olive_p", "#3f472c"), "laiton", col="cravate", cravate=E("cr_k", "#6a5c3a"), chemise=E("ch_k", "#b8aa82"), veste=1, pattes=E("ol_e", "#333a22"), poignet=E("ol_e2", "#3a4228"), casquette=1, **{"or": 1}, etui=1, botte="u_botte_b", tige=6.6, lacets=0, boucle="laiton", cotes_p="laiton",
        x=lambda m, J: (boutons(m, J, 3, False, y0=-5.8, pas=1.5), pose(m, 2.75, -3.3, 2.5, 1, "rubans", 3.5), [poche(m, q * 2.9, -6.2, 2.5, 2.6, ol, bouton="laiton") for q in (-1, 1)], bandouliere(m, "u_cuir_f")))
    nr = E("secu", "#25272e"); D["securite"] = T(nr, E("secu_p", "#212329"), "red", col="droit", pattes="u_noir", casquette=1, gant="u_gant", genou="u_cuir_n", cargo=1, etui=1, coude="u_cuir_n",
        x=lambda m, J: (m.cbox((-4.4, -9.3, 2.4), (4.4, -1.2, 3.8), "u_noir", .6), m.cbox((-4.4, -9.3, -3.8), (4.4, -.6, -2.4), "u_noir", .6), [m.box((q * 2.8 - .8, -1.4, -3.2), (q * 2.8 + .8, .8, 3.2), "u_noir") for q in (-1, 1)], m.box((-3.8, -3.9, 3.7), (3.8, -2.5, 4.1), "red"), m.box((-3.8, -5.3, -4.1), (3.8, -4.1, -3.7), "red"), [poche(m, x, -5.6, 2.2, 3, "u_noir", "u_sangle", 3.8) for x in (-2.7, 0, 2.7)], m.box((2.4, -1.7, 3.5), (3.8, .4, 4.8), "black"), m.box((2.7, .4, 3.9), (3, 2, 4.2), "black"), m.box((2.6, -.9, 4.7), (3.6, -.3, 4.95), "led_red", glow=True), [m.box((-4.9, y, -2.9), (4.9, y + 1, 2.9), "u_sangle") for y in (-7.6,)]))
    tn = E("tan", "#a07c52"); D["colon"] = T(tn, E("tan_p", "#6b5234"), "u_cuir", court=1, col="chemise", chemise=E("ch_t", "#cbb184"), cargo=1, botte="u_botte_b", sacoche=1, boucle="laiton", coude=0,
        x=lambda m, J: (gilet(m, dict(J, **{"liseré": "u_cuir_f"}), "u_cuir", False), [poche(m, q * 2.9, -4, 2.3, 2.4, "u_cuir", "u_cuir_f", 2.95, "laiton") for q in (-1, 1)], bandouliere(m, "u_cuir_f", 3.0, True)))
    org = E("orange", "#d0672a"); D["ingenieur"] = T(org, E("orange_p", "#bd5b24"), "u_noir", col="droit", gant="u_gant", bande_m=E("fluo", "#c6d23a"), bande_j="u_fluo", genou="u_noir", epaule=E("orange_e", "#33353d"), botte="u_botte_b", sacoche=1, cargo=1,
        x=lambda m, J: (zip_(m, J), [bande(m, y, .9, fond="u_fluo") for y in (-7.8,)], [m.box((q * 3.2 - .75, -7.6, -2.8), (q * 3.2 + .75, .3, 2.8), "u_fluo") for q in (-1, 1)], [m.box((q * 3.2 - .4, -7.6, -2.86), (q * 3.2 + .4, .36, 2.86), "u_refl") for q in (-1, 1)], poche(m, 2.6, -4, 2.4, 2.6, "u_orange_e"), pose(m, -2.5, -3.4, 2, 1.6, "badge", 3.6), sacoche(m, J, "u_cuir_f", "outils"), m.box((1.7, -4.4, 3), (2.1, -2.8, 3.6), "acier"), m.box((2.6, -4.4, 3), (3, -2.6, 3.6), "red")))
    bl = E("blouse", "#dde2e8", sh=(.84, .68, .54, .42)); te = E("teal", "#3f9c98"); D["medecin"] = T(bl, E("teal_p", "#378a86"), te, col="chemise", chemise=te, veste=1, revers=bl, blouse=7.4, poche_b=1, botte="u_botte_w", semelle="u_botte_g", tige=10, montre=1,
        x=lambda m, J: (m.box((-1.6, -11.8, 2.5), (1.6, -5, 2.72), te), [m.sweep([(q * 2.4, .9, -1), (q * 2.6, -.6, 3.3), (q * 1.5, -4.2, 3.6), (0, -5.4 if q > 0 else -5.6, 3.5)], .32, "u_cuir_n", 4) for q in (-1, 1)], m.box((-.8, -7, 3), (.8, -5.4, 3.7), "acier"), pose(m, -3, -4, 1.7, 1.7, "croix", 3.5), poche(m, 3, -4.6, 2.1, 2.2, bl), [m.box((2.4 + i * .5, -4.9, 3), (2.7 + i * .5, -3.4, 3.4), c) for i, c in enumerate(("red", "blue", "acier"))]))
    sg = E("vol", "#5f6d5e"); D["pilote"] = T(sg, E("vol_p", "#566355"), "orange", col="droit", pattes="u_noir", audio=1, gant="u_gant", cargo=1, montre=1,
        x=lambda m, J: (zip_(m, J), bretelles(m, J, "u_sangle", 1.2, 2.9), m.box((-3.6, -5.6, 2.5), (3.6, -4.5, 3.3), "u_sangle"), m.cbox((-1.3, -6.2, 3), (1.3, -3.9, 4.1), "acier", .5), m.box((-.5, -5.4, 4), (.5, -4.6, 4.3), "red"), pose(m, 2.8, -2.6, 2.2, 1.1, "nametag", 3.5), poche(m, -2.9, -6.6, 2.2, 2.2, sg, "u_noir"), m.box((-3.4, -3.2, 3), (-2.4, -1.8, 3.7), "orange"), m.box((-3, -8, -3.1), (3, -5.6, -2.5), "u_sangle")))
    gc = E("coque", "#a9b2bb"); oe = E("ambre", "#d8722c"); ar = E("ardoise", "#4c5966"); D["explorateur"] = T(gc, E("coque_p", "#98a2ac"), ar, col="capuche", empiecement=oe, epaule=oe, poignet=ar, genou=ar, cargo=1, botte="u_botte_g", sacoche=1, cuir=ar, bas=ar, gant=0,
        x=lambda m, J: (zip_(m, J, y1=-1.6), bretelles(m, J, ar, 1.3, 2.7, False), m.box((-3.4, -5.4, 2.6), (3.4, -4.6, 3.3), ar), m.box((-.8, -5.7, 3.1), (.8, -4.3, 3.6), "acier"), poche(m, -2.8, -6.6, 2.2, 2.2, gc, ar), m.box((2.2, -7.6, 3), (3.4, -5.8, 4), "u_noir"), m.box((2.4, -7.2, 3.9), (3.2, -6.2, 4.15), "led_cyan", glow=True),
          m.cbox((-4, -9.6, -7.2), (4, -.2, -2.7), ar, .9), m.cbox((-3.4, -8.6, -8.3), (3.4, -4.6, -7), gc, .7), m.box((-3.7, -3.6, -7.9), (3.7, -2.7, -2.7), oe), m.cyl(0, .9, -5, 1.7, 9.4, oe, axis="x", n=8), [m.box((q * 2.8 - .35, -9, -8.5), (q * 2.8 + .35, 2.8, -3), "u_sangle") for q in (-1, 1)], m.box((-5, -8.6, -6.4), (-4, -5.2, -4.2), "blue"), m.box((-4.9, -5.2, -5.8), (-4.1, -4.5, -4.8), "acier")))
    bs = E("labo", "#e4e8ee", sh=(.84, .68, .54, .42)); D["scientifique"] = T(bs, E("sci_p", "#3d5378"), "blue", col="chemise", chemise=E("ch_b", "#a8c4e4"), veste=1, revers=bs, blouse=8.6, poche_b=1, botte="u_botte", tige=10, montre=1, bas=bs,
        x=lambda m, J: (m.box((-1.5, -11.8, 2.5), (1.5, -5, 2.72), "u_ch_b"), boutons(m, J, 3, False, "acier", -6.2, 1.6), lunettes(m, -1.6), pose(m, -3, -4.6, 2, 1.5, "badge", 3.5), poche(m, 3, -4.6, 2.1, 2.2, bs), [m.box((2.4 + i * .5, -4.9, 3), (2.7 + i * .5, -3.3, 3.4), c) for i, c in enumerate(("cyan", "acier", "violet"))]))
    ch = E("charbon", "#363444"); D["chercheur"] = T(ch, E("charbon_p", "#2f2d3b"), "violet", col="haut", poignet=E("charbon_e", "#26242f"), cargo=1, montre=1, epaule="u_charbon_e",
        x=lambda m, J: (zip_(m, J, -1.6, y1=-1.2), [m.box((q * 3.9 - .2, -9.4, 2.5), (q * 3.9 + .2, -.6, 2.85), "led_violet", glow=True) for q in (-1, 1)], m.cbox((.2, -6.2, 2.6), (4, -2.6, 3.7), "u_cuir_n", .3), m.face(((.5, -5.9, 3.78), (3.7, -5.9, 3.78), (3.7, -2.9, 3.78), (.5, -2.9, 3.78)), "tablette", 1, stretch=True), m.box((-3.6, -8.4, 2.6), (-2, -5.6, 3.2), "u_charbon_e"), m.box((-3, -8.4, -3.2), (3, -2.6, -2.5), "u_charbon_e"), m.box((-2.4, -5.8, -3.45), (2.4, -5.2, -3.15), "led_violet", glow=True)))
    vt = E("jardin", "#5e8a3c"); D["agronome"] = T(E("ch_a", "#c8b288"), E("jardin_p", "#54793a"), "u_cuir_f", court=1, col="chemise", chemise="u_ch_a", cargo=1, genou="u_cuir_f", botte="u_botte_b", sacoche=1, boucle="laiton", bas=vt,
        x=lambda m, J: (m.box((-3.4, -11.6, 2.5), (3.4, -4.2, 3.15), vt), m.box((-4.7, -11.6, -2.75), (4.7, -8, 2.75), vt), bretelles(m, J, vt, 1.3, 2.7), [m.box((q * 2.7 - .6, -5.2, 3.1), (q * 2.7 + .6, -4, 3.6), "laiton") for q in (-1, 1)], poche(m, 0, -5.4, 3.6, 3, vt, "u_jardin_p", 3.15), m.box((-1.1, -5.8, 3.4), (-.6, -3.2, 3.8), "u_cuir_f"), m.box((-1.3, -3.4, 3.3), (-.4, -2, 3.9), "acier"), m.box((.4, -5.6, 3.4), (.9, -3.4, 3.8), "green"), m.box((-1.7, -10, -3), (1.7, -3, -2.6), vt)))
    cu = E("chef", "#e6e6e4", sh=(.84, .68, .54, .42)); D["cuisinier"] = T(cu, "u_damier", "red", col="foulard", chemise=E("foulard", "#b8323a"), tablier=E("tablier", "#c9ccd0"), poignet=cu, botte="u_botte", tige=10.2, montre=0,
        x=lambda m, J: (m.box((-3.4, -9.6, 2.5), (3.4, -1.4, 2.95), cu), boutons(m, dict(J), 4, True, "u_noir", -2.7, 1.8, 2.3), [m.box((q * 2.3 - .42, -2.7 - i * 1.8 - .42, 2.9), (q * 2.3 + .42, -2.7 - i * 1.8 + .42, 3.3), "u_noir") for q in (-1, 1) for i in range(4)], m.box((-4.7, -11.6, 2.6), (4.7, -9.6, 3.05), "u_tablier"), m.box((3.2, -12.6, 2.7), (4.8, -9.4, 3.5), "red"), m.box((-3.6, -3.4, 2.9), (-3.2, -1.4, 3.3), "acier")))
    gr = E("gris", "#565d69"); jv = E("jaune", "#d9bf2e"); D["logistique"] = T(gr, E("gris_p", "#4a505b"), "u_noir", col="droit", gant="u_gant_b", cargo=1, sacoche=1, genou="u_noir",
        x=lambda m, J: (gilet(m, J, jv), m.cbox((1.6, -4.6, 3), (3.9, -1.6, 4), "u_noir", .3), m.face(((1.9, -4.3, 4.06), (3.6, -4.3, 4.06), (3.6, -1.9, 4.06), (1.9, -1.9, 4.06)), "radio", 1, stretch=True), pose(m, -2.7, -3.2, 2, 1.5, "badge", 3.7)))
    D["communications"] = T(marine, "u_marine_p", "amber", col="droit", pattes=nuit, audio=1, poignet=nuit, montre=1, cargo=1,
        x=lambda m, J: (zip_(m, J), [m.box((q * 3.6 - .2, -9.4, 2.5), (q * 3.6 + .2, -.4, 2.85), "amber") for q in (-1, 1)], m.cbox((-3.6, -5.6, 2.6), (-1.4, -2, 4), "u_noir", .3), m.face(((-3.3, -5.2, 4.06), (-1.7, -5.2, 4.06), (-1.7, -2.6, 4.06), (-3.3, -2.6, 4.06)), "radio", 1, stretch=True), m.box((-3.3, -2, 3.1), (-2.9, .6, 3.5), "black"), m.sweep([(-1.8, -2, 3.6), (0, -.6, 3.8), (2.4, .4, 3), (3.6, 1.4, 0)], .3, "rubber", 4), poche(m, 2.4, -4.4, 2.4, 2.4, marine, nuit)))
    cs = E("costume", "#2b2f3a"); D["administration"] = T(cs, E("costume_p", "#272b35"), E("costume_l", "#191c23"), col="cravate", cravate=E("cr_r", "#8a2438"), veste=1, pattes="u_costume_l", botte="u_botte", tige=10.4, lacets=1, poignet=cs,
        x=lambda m, J: (boutons(m, J, 2, False, "u_noir", -6.6, 1.7), pose(m, -3, -3.6, 1.7, .7, "nametag", 3.5), m.box((2, -3.9, 2.6), (3.7, -3.4, 3.2), "u_chemise"), m.box((2.4, -3.5, 2.7), (3.3, -2.9, 3.1), "u_chemise"), [m.box((q * 3 - 1.2, -8, 2.5), (q * 3 + 1.2, -7.4, 3), "u_costume_l") for q in (-1, 1)]))
    ac = E("azur", "#4473ae"); D["accueil"] = T(ac, E("azur_p", "#2f4d7c"), "laiton", col="foulard", chemise="u_chemise", pattes="u_azur_p", **{"or": 1}, poignet=ac, botte="u_botte", tige=10, boucle="laiton",
        x=lambda m, J: (boutons(m, J, 4, False, "laiton", -3.4, 1.55), [m.box((q * 2.1 - .16, -9.4, 2.5), (q * 2.1 + .16, -1, 2.85), "laiton") for q in (-1, 1)], pose(m, -3.1, -3.6, 1.9, .95, "nametag", 3.3), poche(m, 3.2, -4.2, 1.9, 1.8, ac), [poche(m, q * 3, -7.6, 2.3, 1.4, ac) for q in (-1, 1)]))
    D["technicien"] = T(E("tech", "#35507e"), E("tech_p", "#2e4570"), "orange", col="droit", empiecement=E("tech_e", "#28395c"), poignet="u_tech_e", cargo=1, genou="u_noir", sacoche=1, gant=0, montre=1, epaule="u_tech_e",
        x=lambda m, J: (zip_(m, J), poche(m, -2.6, -4.6, 2.6, 2.8, "u_tech", "orange"), pose(m, 2.7, -4.6, 2, 1.6, "badge", 3.5), bande(m, -7.6, .5, mat="orange"), sacoche(m, J, "u_cuir_f", "outils"), [m.box((-3.4 + i * .7, -5.2, 3), (-3 + i * .7, -3.2 - i * .3, 3.5), c) for i, c in enumerate(("amber", "acier", "red"))], m.box((-3, -8, -3.1), (3, -4, -2.5), "u_tech_e")))
    D["medecin_bord"] = T(E("med", "#24345a"), E("med_p", "#202e50"), "u_chemise", col="droit", pattes="u_nuit", poignet="u_nuit", sacoche=1, cuir="u_chemise", montre=1, cargo=1,
        x=lambda m, J: (zip_(m, J), [m.box((q * 1.35 - .2, -9.6, 2.5), (q * 1.35 + .2, -.4, 2.9), "u_chemise") for q in (-1, 1)], pose(m, -2.9, -3.6, 2.2, 2.2, "croix", 3.4), poche(m, 2.9, -4.4, 2.2, 2.4, "u_med"), [m.box((2.4 + i * .5, -4.7, 3), (2.7 + i * .5, -3.2, 3.4), c) for i, c in enumerate(("red", "acier"))], m.box((-1.2, -5.4, -3.1), (1.2, -4.2, -2.5), "red"), m.box((-.6, -6, -3.12), (.6, -3.6, -2.5), "red")))
    tl = E("soin", "#4fae a0".replace(" ", "")); D["infirmier"] = T(tl, E("soin_p", "#479e92"), "u_chemise", court=1, col="v", chemise=E("ch_i", "#dfe6e8"), botte="u_botte_w", semelle="u_botte_g", tige=10.4, bas=tl,
        x=lambda m, J: (poche(m, 2.8, -4.2, 2.4, 2.6, tl), [m.box((2.1 + i * .55, -4.5, 3), (2.4 + i * .55, -2.9 - i * .2, 3.4), c) for i, c in enumerate(("blue", "red", "acier"))], pose(m, -2.8, -3.6, 1.9, 1.9, "croix", 3.3), [poche(m, q * 2.6, -7.2, 2.8, 2.2, tl) for q in (-1, 1)], m.box((-3.5, -6.6, 3), (-3.1, -5, 3.4), "acier")))
    fe = E("feu", "#2c2d32"); D["pompier"] = T(fe, E("feu_p", "#28292e"), "u_fluo", col="haut", gant="u_gant_b", bande_m="u_fluo", bande_j="u_fluo", genou="u_cuir_n", botte="u_botte", tige=7.6, lacets=0, sacoche=1, cuir="red", bas=fe, epaule=E("feu_e", "#212226"),
        x=lambda m, J: ([bande(m, y, .8, fond="u_fluo") for y in (-8.4, -4.6)], m.box((-1.1, -9.6, 2.5), (1.1, -.8, 3.2), fe), [(m.box((-1.7, y, 3), (1.7, y + .7, 3.6), "acier"), m.box((-.4, y - .1, 3.5), (.4, y + .8, 3.9), "u_cuir_n")) for y in (-2.4, -6.4, -9.2)], m.box((2.2, -3, 2.6), (3.8, -.8, 3.9), "red"), m.box((2.5, -2.6, 3.8), (3.5, -1.8, 4.1), "led_amber", glow=True), m.box((-3.4, -3.8, -3.2), (3.4, -2, -2.6), "u_fluo"), m.box((-3, -3.4, -3.35), (3, -2.4, -3.1), "u_feu")))
    mb = E("mine", "#6a4d34"); mo = E("signal", "#e07a28"); D["mineur"] = T(mb, E("mine_p", "#554434"), "u_cuir_n", col="droit", gant="u_gant_b", bande_m=mo, genou="u_cuir_n", cargo=1, botte="u_botte_b", sacoche=1,
        x=lambda m, J: (gilet(m, J, mo), m.cbox((-3.9, -3.6, 3), (-1.7, -1.4, 4.2), "u_noir", .4), m.box((-3.4, -3.1, 4.1), (-2.2, -1.9, 4.4), "led_white", glow=True), m.box((2, -3.4, 3), (3.4, -1.2, 3.8), "amber"), m.box((2.4, -2.4, 3.7), (3, -1.8, 4), "led_green", glow=True), sacoche(m, J, "u_cuir_f", "outils")))
    ra = E("raff", "#6d727b"); D["raffineur"] = T(ra, E("raff_p", "#5e636c"), "u_cuir_f", col="droit", gant="u_gant_b", tablier="u_cuir_f", botte="u_botte", coude="u_cuir_f", genou=0,
        x=lambda m, J: (m.box((-3.3, -11.8, 2.5), (3.3, -2.8, 3.2), "u_cuir_f"), m.box((-4.9, -11.8, -2.4), (-3.2, -8.8, 3.1), "u_cuir_f"), m.box((3.2, -11.8, -2.4), (4.9, -8.8, 3.1), "u_cuir_f"), bretelles(m, J, "u_cuir", .9, 2.4), m.box((-3.4, -3.2, 2.6), (3.4, -2.6, 3.4), "amber"), poche(m, 0, -5.4, 3.8, 2.6, "u_cuir_f", "u_cuir", 3.2), lunettes(m, -.6), m.box((-1.2, -5.6, 3.6), (-.7, -3.8, 4), "acier"), m.box((.5, -5.6, 3.6), (1, -4.2, 4), "acier")))
    jc = E("chantier", "#dba228"); D["constructeur"] = T(jc, E("chantier_p", "#5a606b"), "u_refl", court=1, col="droit", gant="u_gant", genou="u_noir", cargo=1, botte="u_botte_b", sacoche=1, bas=jc, ourlet_m=jc,
        x=lambda m, J: (zip_(m, J), [bande(m, y) for y in (-8.4, -5.8)], [m.box((q * 3.2 - .5, -5.6, -2.75), (q * 3.2 + .5, .3, 2.75), "u_refl") for q in (-1, 1)], poche(m, 2.2, -2.6, 1.9, 2.2, jc), sacoche(m, J, "u_cuir_f", "outils"), m.box((-6.2, -13.4, -.4), (-5.6, -9, .4), "u_cuir_f"), m.box((-6.7, -9.4, -1), (-5.1, -8.4, 1.6), "acier"), m.box((-1.6, -11.6, 2.9), (1.6, -11.2, 3.2), "u_cuir")))
    en = E("net", "#52685b"); D["entretien"] = T(en, E("net_p", "#485c50"), "lime", col="droit", empiecement=E("net_e", "#3d4e44"), cargo=1, sacoche=1, gant=E("gant_v", "#3f8f6a", "cuir"), poignet="u_net_e", cuir="u_net_e",
        x=lambda m, J: (zip_(m, J), poche(m, -2.6, -4.6, 2.4, 2.6, en, "u_net_e"), pose(m, 2.6, -4.6, 2.1, 1.6, "badge", 3.5), m.box((-6.4, -14, -1.2), (-4.7, -10.4, 1), "cyan"), m.box((-6, -10.4, -.6), (-5.1, -9, .5), "white"), m.box((-6.9, -9.4, -.4), (-5, -8.8, .4), "red"), m.box((3.6, -13, 2.6), (4.9, -9.6, 3.3), "amber"), [m.box((-3.2 + i * .7, -5, 3), (-2.8 + i * .7, -3.4, 3.5), c) for i, c in enumerate(("red", "white"))]))
    D["ia_bord"] = None
    return D

def pan(m, P, z, ep, mat):
    """Pièce de tissu découpée : un contour plan, une épaisseur ; les points tournent dans le sens que l'on veut."""
    if sum(P[i][0] * P[(i + 1) % len(P)][1] - P[(i + 1) % len(P)][0] * P[i][1] for i in range(len(P))) < 0: P = P[::-1]
    n = len(P); f = [(x, y, z + ep) for x, y in P]
    m.cap(f, mat)
    for i in range(n): (a, b), (c, d) = P[i], P[(i + 1) % n]; m.face(((a, b, z), (c, d, z), (c, d, z + ep), (a, b, z + ep)), mat)
def ia(m, g):
    """L'ordinateur de bord s'habille comme un homme, d'après tous les portraits qu'il a lus : redingote ivoire, gilet de nuit, cravate, gants,
    une fleur à la boutonnière, une montre. Rien ne dépasse, et c'est ce qui le trahit : un fil de lumière au col, un autre aux poignets."""
    B, C = m.box, m.cbox; F, R, V_, K = "u_ia_drap", "u_ia_revers", "u_ia_gilet", "led_cyan"; J = dict(f=F, p="u_ia_pant", fm=F, poignet=R, gant="u_ia_gant", blouse=9.3, bas=R, botte="u_ia_soulier", semelle="u_cuir_n", revers_b="u_ia_pant", bout="u_ia_soulier", tige=10.3, lacet="u_cuir_n", ourlet=0); J["liseré"] = R
    L = lambda a, b: B(a, b, K, glow=True)
    if g == "body":
        B((-4.5, -12, -2.5), (4.5, .1, 2.5), F); B((-1.7, -5, 2.2), (1.7, .2, 2.62), "u_chemise")
        # gilet croisé à encolure en V, taillé d'une pièce : la cravate passe dessous ; six boutons de nacre
        for q in (-1, 1):
            Q = lambda P: [(q * x, y) for x, y in P]
            pan(m, Q(((.52, -4.0), (1.12, -2.0), (1.95, -2.0), (1.95, -4.0))), 2.6, .42, V_); pan(m, Q(((0, -4.95), (.52, -4.0), (1.95, -4.0), (1.95, -11.05), (1.0, -11.5), (0, -10.35))), 2.6, .42, V_)
            for i_ in range(3): B((q * .75 - .26, -6 - i_ * 1.5 - .26, 2.98), (q * .75 + .26, -6 - i_ * 1.5 + .26, 3.24), "u_ia_nacre")
        B((-1.6, -12.2, 2.3), (1.6, -10.2, 2.64), "u_ia_pant")
        # chemise fermée, cravate nouée puis glissée dans le gilet : rien ne passe derrière la tête
        B((-2.6, -5.4, 2.2), (2.6, .02, 2.62), "u_chemise"); pan(m, [(-.62, -.35), (.62, -.35), (.46, -1.75), (-.46, -1.75)], 2.6, .72, "u_ia_cravate"); pan(m, [(-.42, -1.7), (.42, -1.7), (.6, -5.0), (-.6, -5.0)], 2.6, .3, "u_ia_cravate"); B((-.24, -3.3, 2.88), (.24, -2.85, 3.1), K, glow=True)
        for q in (-1, 1): pan(m, [(q * x, y) for x, y in ((.12, .02), (2.5, .02), (2.35, -1.15), (1.15, -2.05), (.5, -.75))], 2.55, .62, "u_chemise")
        # sous le col, l'anneau de lumière : un fil au ras du cou, sur les côtés et dans le dos
        B((-4.3, -.3, -2.75), (4.3, .06, -2.1), "u_chemise"); L((-4.34, .02, -2.8), (4.34, .16, -2.62)); [L((q * 4.2, .02, -2.7), (q * 4.36, .16, 2.3)) for q in (-1, 1)]
        # redingote : devants ouverts, grands revers, col rabattu, taille pincée
        for q in (-1, 1):
            # le devant suit le revers jusqu'à la taille, puis tombe droit : aucun jour entre les deux
            pan(m, [(q * x, y) for x, y in ((1.55, -12), (4.75, -12), (4.75, -.1), (2.5, -.1), (2.1, -.95), (1.55, -3.7))], 2.2, .9, F); B((q * 4.35, -12, -2.7), (q * 4.82, .05, 2.9), F)
            # revers à cran : le grand pan descend jusqu'à la taille, le col rabattu le recouvre et passe sur l'épaule
            pan(m, [(q * x, y) for x, y in ((2.0, -.9), (3.3, -1.9), (4.35, -2.25), (3.55, -4.3), (1.5, -6.85), (1.5, -3.75))], 2.95, .62, R)
            pan(m, [(q * x, y) for x, y in ((2.35, .04), (4.62, .04), (4.62, -.75), (4.1, -1.75), (3.25, -1.65), (1.95, -1.0))], 2.95, .84, R)
            B((q * 3.55, -.5, -2.7), (q * 4.92, .2, 3.0), R)
            B((q * 3.45 - 1.15, -9.2, 3), (q * 3.45 + 1.15, -8.5, 3.45), F); [B((q * 2.05 - .34, y - .34, 3), (q * 2.05 + .34, y + .34, 3.42), "u_ia_nacre") for y in (-7.45, -10.2)]
        B((-4.7, -1.5, -3.15), (4.7, .14, -2.5), R); B((-4.7, -1.75, -3.05), (4.7, -1.5, -2.5), F)
        # dos : martingale, deux boutons, couture médiane où passe un fil de lumière
        B((-4.6, -12, -2.95), (4.6, .05, -2.35), F); B((-3.6, -9.4, -3.3), (3.6, -8.3, -2.8), R); [B((q * 2.7 - .36, -9.2, -3.55), (q * 2.7 + .36, -8.5, -3.2), "u_ia_nacre") for q in (-1, 1)]; B((-.22, -8.2, -3.1), (.22, -.3, -2.85), R); L((-.09, -4.6, -3.16), (.09, -.5, -3.02)); B((-.3, -12.1, -3.08), (.3, -9.5, -2.85), "u_ia_pant")
        # la fleur et la montre : ce que font les hommes
        x, y, z = -3.35, -2.5, 3.66; [B((x + dx - .34, y + dy - .34, z - .1), (x + dx + .34, y + dy + .34, z + .16), "u_ia_nacre") for dx, dy in ((.5, 0), (-.5, 0), (0, .5), (0, -.5))]; B((x - .24, y - .24, z), (x + .24, y + .24, z + .3), K, glow=True); B((x - .1, y - 1.6, z - .15), (x + .1, y - .4, z + .02), "green")
        for i_ in range(5): t = i_ / 5; B((.75 + 1.3 * t - .13, -7.45 - 1.1 * math.sin(t * 2.4) - .13, 2.98 + .5 * t), (.75 + 1.3 * t + .13, -7.45 - 1.1 * math.sin(t * 2.4) + .13, 3.24 + .5 * t), "laiton")
        m.cyl(2.15, -8.45, 3.44, .62, .3, "laiton", axis="z", n=8); m.cyl(2.15, -8.45, 3.6, .4, .16, K, axis="z", n=8, glow=1)
    elif g in ("rarm", "larm"):
        with cote(m, g):
            B((-3.35, -8.9, -2.35), (1.32, 2.3, 2.35), F); C((-3.6, .4, -2.55), (1.4, 2.75, 2.55), F, .6); B((-3.55, -8.9, -2.52), (1.46, -6.9, 2.52), R); [B((-3.75, -8.4 + i_ * .62, -1.5), (-3.45, -8 + i_ * .62, -1.1), "u_ia_nacre") for i_ in range(2)]
            B((-3.42, -9.45, -2.4), (1.36, -8.7, 2.4), "u_chemise"); L((-3.3, -9.62, -2.3), (1.28, -9.42, 2.3)); B((-3.24, -10.5, -2.24), (1.22, -9.55, 2.24), "u_ia_gant"); [B((-2.6 + i_ * 1.15, -10.3, 2.2), (-2.35 + i_ * 1.15, -9.7, 2.42), R) for i_ in range(3)]
    elif g in ("rleg", "lleg"):
        jambes(m, J, g)
        with cote(m, g): B((-.14, -9.5, 2.36), (.1, -.2, 2.58), "u_ia_pant"); B((-3.12, -9.2, -.7), (-2.85, -8.2, -.1), "u_ia_nacre")
    elif g in ("rboot", "lboot"):
        bottes(m, J, g)
        with cote(m, g): B((-2.5, -10.15, -2.7), (2.4, -9.8, 2.75), "u_ia_revers")
def tenue(m, J, g):
    if g == "head":
        if J.get("casquette"): casquette(m, J)
        if J.get("audio"): casque_audio(m)
    elif g == "body": buste(m, J); col(m, J); J["x"](m, J); boucle(m, J); etui(m) if J.get("etui") else None; sacoche(m, J) if J.get("sacoche") else None
    elif g in ("rarm", "larm"): manches(m, J, g)
    elif g in ("rleg", "lleg"): jambes(m, J, g)
    else: bottes(m, J, g)
def grades():
    """Insignes communs à toutes les tenues : galons, étoiles, chevrons, pattes de col, insignes d'épaule. Tout est teinté en jeu."""
    m = U("uniforme_grades"); m.D = 2; m.groups = []; N = []
    def grp(n, f): m.grp = len(m.groups); m.groups.append(dict(name=n, pivot=(0, 0, 0), axis="y", speed=0, bob=0)); N.append(n); f()
    def etoile(x, y, z, r, ax="z"):
        with m.at(x, y, z, **m.AX[ax] if ax != "z" else {}):
            P = [(math.sin(math.pi * i / 5) * (r if i % 2 == 0 else r * .45), math.cos(math.pi * i / 5) * (r if i % 2 == 0 else r * .45), .0) for i in range(10)][::-1]
            for i in range(10): m.face(((0, 0, .22), P[i], P[(i + 1) % 10], P[(i + 1) % 10]), "tint")
    for i in range(5):
        for g in ("rarm", "larm"): grp(f"bar{i}:{g}", lambda: [None for _ in [0] if [cote(m, g).__enter__(), m.box((-3.72, -7.9 + i * 1.02, -2.72), (1.6, -7.3 + i * 1.02, 2.72), "tint")] and 0]); m.M, m.O = np.eye(3), np.zeros(3)
    for g in ("rarm", "larm"): grp(f"galon:{g}", lambda: (cote(m, g).__enter__(), m.box((-3.74, -7.9, -2.74), (1.62, -6.7, 2.74), "tint"))); m.M, m.O = np.eye(3), np.zeros(3)
    for n in range(1, 4):
        for g in ("rarm", "larm"):
            def f():
                cote(m, g).__enter__()
                for k in range(n):
                    z = (k - (n - 1) / 2) * 1.5
                    with m.at(-3.5, -5.5, z, ry=-90): etoile(0, 0, .15, .85)
                    with m.at(-1.1 + (k - (n - 1) / 2) * 1.4, -5.5, 2.45): etoile(0, 0, .1, .8)
            grp(f"etoile{n}:{g}", f); m.M, m.O = np.eye(3), np.zeros(3)
    for i in range(5):
        def f():
            for s in (-1, 1):
                with m.at(-3.42, -2.7 - i * 1.0, s * .95, rx=s * 28): m.box((-.42, -.3, -1.15), (.2, .3, 1.15), "tint")
        grp(f"chevron{i}:rarm", f)
    for k in ("bar", "star", "chevron"):
        for n in range(1, 4):
            def f():
                for q in (-1, 1):
                    m.box((q * 2.4 - 1.15, -.7, 3.05), (q * 2.4 + 1.15, .5, 3.35), "u_noir")
                    for j in range(n):
                        x = q * 2.4 + (j - (n - 1) / 2) * .68
                        if k == "bar": m.box((x - .19, -.5, 3.3), (x + .19, .3, 3.6), "tint")
                        elif k == "star": etoile(x, -.1, 3.36, .42)
                        else:
                            for s in (-1, 1):
                                with m.at(x + s * .14, -.1, 3.4, rz=s * 45): m.box((-.1, -.3, -.05), (.1, .3, .2), "tint")
            grp(f"col_{k}{n}:body", f)
    for k in ("bar", "star", "chevron"):
        for n in range(1, 5):
            for g in ("rarm", "larm"):
                def f():
                    cote(m, g).__enter__()
                    for j in range(n):
                        x = -1.7 + (j - (n - 1) / 2) * .95
                        if k == "bar": m.box((x - .26, 2.8, -1.2), (x + .26, 3.12, 1.2), "tint")
                        elif k == "star":
                            with m.at(x, 2.9, 0, rx=-90): etoile(0, 0, .02, .55)
                        else: m.box((x - .2, 2.8, -1.3), (x + .2, 3.1, 1.3), "tint")
                grp(f"ep_{k}{n}:{g}", f); m.M, m.O = np.eye(3), np.zeros(3)
    return m, N
def cuire(m, force=.75):
    """Chaque membre est cuit à part : l'ombre d'un bras ne se dépose pas sur le buste."""
    Q, A, S = m.q, [], []
    for i in range(len(m.groups)):
        m.q = [f for f in Q if f[5] == i]
        if m.q: m.bake(3, -99, force); A.append(m.a); S.append(m.g)
    m.q = Q; m.a, m.g = np.concatenate(A), np.concatenate(S); return m
def posee(m, ang=None):
    a = m.a.copy()
    for i, g in enumerate(m.groups): n = g["name"].split(":")[-1]; k_ = m.g == i; M = rotm("x", (ang or {}).get(n, 0)); P = a[k_][:, :12].reshape(-1, 3) @ M.T + np.array(OFF[n]); a[k_, :12] = P.reshape(-1, 12); a[k_, 20:23] = a[k_][:, 20:23] @ M.T
    return a
def mannequin():
    """Corps neutre sous l'uniforme, pour l'aperçu seulement."""
    m = U("mannequin"); m.D = 1; m.groups = []; PX.add("peau", "#b08868"); PX.M["peau"] = ("peau", "worn", ("peau", 0))
    for g in G8:
        m.grp = len(m.groups); m.groups.append(dict(name=g, pivot=(0, 0, 0), axis="y", speed=0, bob=0))
        if g == "head": m.box((-4, 0, -4), (4, 8, 4), "peau"); m.box((-4.3, 4.6, -4.3), (4.3, 8.4, 4.3), "u_cuir"); m.box((-4.35, 0, -4.35), (4.35, 5, .6), "u_cuir"); [m.box((q * 1.9 - .8, 3, 3.9), (q * 1.9 + .8, 4, 4.1), "u_chemise") for q in (-1, 1)]
        elif "arm" in g:
            with cote(m, g): m.box((-3, -10, -2), (1, 2, 2), "peau")
        elif g == "body": m.box((-4, -12, -2), (4, 0, 2), "peau")
    return cuire(m)
if __name__ == "__main__":
    only = sys.argv[1].split(",") if len(sys.argv) > 1 else None; AT.reset(4096, 1024); decals(); os.makedirs("/tmp/kit", exist_ok=True); V = []; D = metiers()
    CL = dict(sh=(.88, .75, .62, .50)); etoffe("ia_drap", "#e9e4d8", "tissu", **CL); etoffe("ia_revers", "#cfc7b6", "tissu", **CL); etoffe("ia_gilet", "#2b3a60"); etoffe("ia_pant", "#2a303f"); etoffe("ia_cravate", "#1a2646", "cuir"); etoffe("ia_gant", "#f4f1ea", "cuir", **CL); etoffe("ia_soulier", "#1d1b20", "cuir"); etoffe("ia_nacre", "#f6f2ee", "cuir", **CL)
    man = mannequin(); grd, GN = grades(); cuire(grd); (None if only else grd.rbm())
    if not only: print("grades", len(GN), "groupes")
    for n, J in D.items():
        if only and n not in only: continue
        m = U("uniforme_" + n); m.D = FIN; m.groups = []
        def grp(g, f, name=None): m.grp = len(m.groups); m.groups.append(dict(name=name or g, pivot=(0, 0, 0), axis="y", speed=0, bob=0)); f()
        for g in G8: grp(g, (lambda: ia(m, g)) if J is None else lambda: tenue(m, J, g))
        if J: J.setdefault("cz", 2.95 if J.get("gilet") else 2.86)
        grp("body", (lambda: ceinture(m, J)) if J else lambda: (m.box((2.3, -4.7, 3.3), (4, -4.2, 3.72), "tint"), m.box((2.6, -4.3, 3.3), (3.6, -3.6, 3.68), "tint")))   # l'IA : la pochette porte la couleur du service
        for g in ("rarm", "larm"): grp(g, (lambda: patte_liseré(m, J, g)) if J else lambda: None)
        cuire(m); nb = m.rbm(); m.accent = (.30, .22, .16) if J else (.25, .8, .95); print(n, nb, "faces", "atlas", AT.cur)
        w = dict(rarm=-22, larm=18, rleg=16, lleg=-16, rboot=16, lboot=-16)
        bm = [np.concatenate([posee(man, a_), posee(m, a_)]) for a_ in (None, w)]; b_ = (np.array((-9, -.5, -8.)), np.array((9, 35.5, 8.)))
        V += [m.render(26, 12, 620, a=bm[0], bounds=b_), m.render(-152, 14, 620, a=bm[1], bounds=b_)]
    if not only: AT.im.save(os.path.join(ROOT, "textures", "giant", "uniforme.png"))
    tile(V, "/tmp/kit/uniformes.png", 10 if not only else 4)
