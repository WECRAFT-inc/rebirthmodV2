"""Atelier du vivant : peaux peintes à la main (pelage en mèches, écailles, chitine, cuir strié, plumes, os, roche, gelée), plans
découpés (franges, nageoires, coraux, flammes, crochets) et corps en caissons enchaînés, membres articulés les uns aux autres.
Une peau se peint texel par texel dans le repère de sa pièce : le motif file d'une face à l'autre et suit le corps."""
import colorsys, math, random
import numpy as np
from kit import *
JAMBE, AILE, TETE, QUEUE, SOUFFLE, GUEULE, ROULE, TENT, GENOU, BOUT, OREILLE, ONDE = range(1, 13)

# ================================================================ couleurs
def hx(c): return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float) if isinstance(c, str) else np.asarray(c, float)[:3]
def _lin(c): c = np.asarray(c, float) / 255; return np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
def _srgb(c): c = np.clip(c, 0, 1); return np.where(c <= .0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - .055) * 255
_M1 = np.array(((.4122214708, .5363325363, .0514459929), (.2119034982, .6806995451, .1073969566), (.0883024619, .2817188376, .6299787005)))
_M2 = np.array(((.2104542553, .7936177850, -.0040720468), (1.9779984951, -2.4285922050, .4505937099), (.0259040371, .7827717662, -.8086757660)))
def lab(c): return np.cbrt(_lin(c) @ _M1.T) @ _M2.T
def unlab(L): return _srgb(((np.asarray(L) @ np.linalg.inv(_M2).T) ** 3) @ np.linalg.inv(_M1).T)
def robe(*keys, n=8):
    """Rampe continue, du ventre (0) au dos (1), mélangée dans un espace perceptuel puis découpée en n tons."""
    K = np.array([lab(hx(c)) for c in keys]); t = np.linspace(0, len(K) - 1, n); i = np.minimum(t.astype(int), len(K) - 2); f = (t - i)[:, None]; return unlab(K[i] * (1 - f) + K[i + 1] * f)
def hexa(c): return "#%02x%02x%02x" % tuple(int(round(max(0, min(255, v)))) for v in c)
def ton(c, l=1., s=1., dh=0.):
    r = hx(c) / 255; H, L, S = colorsys.rgb_to_hls(*r); return hexa(np.array(colorsys.hls_to_rgb((H + dh) % 1, max(.03, min(.97, L * l)), max(0, min(1, S * s)))) * 255)
def ombre(c, v):
    """Assombrit vers le bleu-violet, éclaircit vers le chaud ; v en tons, arrondi au demi-ton."""
    v = np.round(v * 2) / 2; c = np.asarray(c, float); g = c.mean(-1, keepdims=True); d = np.clip(-v, 0, 6)[..., None]; u = np.clip(v, 0, 4)[..., None]
    f = .82 ** d; k_ = np.clip(d * .085, 0, .42); bas = c * f * (1 - k_) + g * f * np.array((.80, .84, 1.28)) * k_
    sat = c / np.maximum(1, c.max(-1, keepdims=True)) * 255; but = sat * .5 + np.array((255, 251, 238.)) * .5; return np.where(v[..., None] >= 0, c + (but - c) * (1 - .80 ** u), bas)

# ================================================================ hasard reproductible, à l'entier
def bruit(i, j=0, s=0):
    n = (np.asarray(i).astype(np.int64) * 374761393 + np.asarray(j).astype(np.int64) * 668265263 + int(s) * 1274126177) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff; n = n ^ (n >> 16); return n / 4294967296.
def onde2(x, y, s=0):
    xi, yi = np.floor(x).astype(np.int64), np.floor(y).astype(np.int64); fx, fy = x - xi, y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
    return (bruit(xi, yi, s) * (1 - fx) + bruit(xi + 1, yi, s) * fx) * (1 - fy) + (bruit(xi, yi + 1, s) * (1 - fx) + bruit(xi + 1, yi + 1, s) * fx) * fy
def coupes(a, s, lo, hi):
    """Range chaque indice dans une bande de largeur irrégulière : (numéro de bande, position, largeur)."""
    a = np.asarray(a); o = int(a.min()) // 64 * 64 - 64; w = lo + (bruit(np.arange(400) + o * 7, 0, s) * (hi - lo + 1)).astype(int); b = o + np.concatenate([[0], np.cumsum(w)]); k_ = np.searchsorted(b, a, "right") - 1; return k_ + o * 7, a - b[k_], w[np.minimum(k_, 399)]

# ================================================================ peaux
CTX = []
def peau(genre, r, **k):
    """genre : poil, strie, ecaille, chitine, os, roche, plume, chair, gelee, lueur. r : robe (rampe). Options : voir peindre."""
    d = dict(genre=genre, robe=r if not isinstance(r, str) else robe(ton(r, 1.25, .8), r, ton(r, .7, 1.05, .01))); d.update(k); return d
def avec(p, **k): q = dict(p); q.update(k); return q

def peindre(mat, W, H, P0, nn, u, w, lo, L, lit, membre, D):
    c = CTX[int(mat[1:])]; p = c["p"]; s = c["s"]; M, O = c["M"], c["O"]
    gx, gy = np.meshgrid((np.arange(W) + .5) / W * L[0] + lo[0], (np.arange(H - 1, -1, -1) + .5) / H * L[1] + lo[1]); X = P0 + gx[..., None] * u + gy[..., None] * w
    Q = (X - O) @ M; n = nn @ M; I = np.floor(Q * D + 1e-3).astype(np.int64); ax = int(np.argmax(np.abs(n))); ge = p["genre"]; axe = c["axe"]
    yy, xx = np.mgrid[0:H, 0:W]
    # a : en travers du motif ; b : le long (vers le haut sur les flancs, vers l'arrière sur le dos)
    if c["membre"] and ax != axe: a, b = I[..., 3 - axe - ax], -I[..., axe]                # membre : le poil descend vers le tronçon suivant
    elif ax == 1: a, b = (I[..., 0], -I[..., 2]) if axe != 0 else (I[..., 2], I[..., 0])
    else: a, b = (I[..., 2] if ax == 0 else I[..., 0]), I[..., 1]
    den = c["t1"] - c["t0"]; t = np.clip((Q @ c["d"] - c["t0"]) / (den if abs(den) > 1e-6 else 1e-6), 0, 1); v = np.zeros((H, W)); al = np.full((H, W), 255); G = p["robe"]; N = len(G) - 1; T = t * N; acc = np.full((H, W), -1); C2 = []
    if ge == "poil":                                                                     # mèches : la rampe, déplacée par un bruit étiré dans le sens du poil, puis coupée en tons nets
        lg, ha = p.get("meche", (1.7, 5.)); e = onde2(a / lg, b / ha, s % 997) * .62 + onde2(a / (lg * .62), b / (ha * .5), s % 991 + 5) * .38
        T = T + (e - .5) * p.get("ampli", .85) * N * (1 if ax != 1 else .7); v += np.where(bruit(a, b // 2, s + 9) < .05, .5, 0) - np.where(bruit(a, b // 3, s + 4) < .05, .5, 0)
    elif ge == "strie":                                                                  # cuir tendu : sillons continus, coups de pinceau qui les suivent
        along = axe
        if ax == along: a_, b_ = (I[..., 0], I[..., 1]) if along == 2 else (I[..., 0], I[..., 2]) if along == 1 else (I[..., 2], I[..., 1])
        else: b_ = I[..., along]; a_ = I[..., 3 - along - ax]
        lo_, la_ = p.get("trait", (5., 1.8)); e = onde2(b_ / lo_, a_ / la_, s % 997) * .66 + onde2(b_ / (lo_ * .45), a_ / (la_ * .6), s % 991 + 5) * .34
        T = (np.clip((e - .5) * p.get("ampli", 1.9) + .5 + p.get("niveau", -.06), 0, 1) * (1 - p.get("pente", .3)) + t * p.get("pente", .3)) * N
        if p.get("bande"): k_, f, w_ = coupes(a_, s, *p["bande"]); si = (f == 0) & (bruit(k_, b_ // 7, s + 4) < p.get("sillon", .92)); v += np.where(si, -1.6, 0); T = np.where(si, 0, T)
        if "eclat" in p: E_ = onde2(b_ / lo_, a_ / la_, s % 983 + 40) > 1 - p.get("part", .22); acc = np.where(E_, 0, acc); C2.append(robe(ton(p["eclat"], .72), p["eclat"], ton(p["eclat"], 1.2), n=N + 1))
    elif ge == "ecaille":
        sx, sy = p.get("taille", (4, 3)); r_ = b // sy; q = (a + (r_ % 2) * (sx // 2)) // sx; fx = (a + (r_ % 2) * (sx // 2)) % sx; fy = b % sy; coin = (fy == 0) & ((fx == 0) | (fx == sx - 1)) if sx > 2 else np.zeros_like(fy, bool)
        r2 = np.where(coin, r_ - 1, r_); q2 = np.where(coin, (a + (r2 % 2) * (sx // 2)) // sx, q); v += np.round((bruit(q2, r2, s) - .5) * 3) * .5; v += np.where(coin, .4, np.where(fy == 0, -1.1, np.where(fy == sy - 1, .7, 0))) + np.where((fx == 0) & ~coin & (fy > 0), .3, 0) - np.where((fx == sx - 1) & ~coin & (fy > 0), .3, 0)
        if "eclat" in p: E_ = bruit(q2, r2, s + 6) < p.get("part", .12); acc = np.where(E_, 0, acc); C2.append(robe(ton(p["eclat"], .8), p["eclat"], n=N + 1))
    elif ge == "chitine":
        rr = random.Random(s); m = min(W, H)
        v += np.where(yy == 0, 1.5, np.where(yy == 1, .5, 0)) + np.where(yy == H - 1, -1.4, 0) + np.where(xx == 0, .6, 0) + np.where(xx == W - 1, -.8, 0)
        if m >= 4:
            x0 = rr.uniform(.12, .5) * W; l_ = max(1, W * .13); d_ = np.abs(xx + yy * .5 - x0 - H * .25); v += np.where(d_ < l_, 1., 0) * (yy > 0) * (yy < H - 1); d_ = np.abs(xx + yy * .5 - x0 - H * .25 - l_ * 2.4); v += np.where(d_ < max(.6, l_ * .3), .5, 0)
        v += np.where(bruit(a, b, s) < .05, -.8, 0) + np.round((onde2(a / 4., b / 3., s) - .5) * 2.4) * .5
    elif ge == "os":
        along = axe; b_ = I[..., along] if ax != along else I[..., 1]; a_ = I[..., 3 - along - ax] if ax != along else I[..., 0]
        k_, f, w_ = coupes(a_, s, 1, 3); r_, g, l_ = coupes(b_ + (bruit(k_, 1, s) * 30).astype(int), s + 5, 3, 9); v += np.round((bruit(k_, r_, s + 2) - .5) * 3) * .5; v += np.where((f == 0) & (bruit(k_, r_, s + 3) < .32), -1.2, 0)
        v += np.where((yy == 0) | (xx == 0), .6, 0) - np.where((yy == H - 1) | (xx == W - 1), .6, 0)
        if p.get("pores", 0) and min(W, H) > 3:
            q, r2 = a // 4, b // 3; fx, fy = a % 4, b % 3; E_ = (bruit(q, r2, s + 8) < p["pores"]) & (fx > 0) & (fx < 3) & (fy < 2); v = np.where(E_, -3.2 + (fy == 1) * .8, v); v = np.where((bruit(q, r2, s + 8) < p["pores"]) & (fx > 0) & (fx < 3) & (fy == 2), v + .8, v)
    elif ge == "roche":
        cx, cy = p.get("bloc", (6, 5)); qx, qy = a // cx, b // cy; best = np.full((H, W), 1e9); idc = np.zeros((H, W), np.int64); sec = np.full((H, W), 1e9)
        for ox in (-1, 0, 1):
            for oy in (-1, 0, 1):
                X_, Y_ = qx + ox, qy + oy; d_ = np.abs(a + .5 - (X_ + bruit(X_, Y_, s)) * cx) / cx * 1.0 + np.abs(b + .5 - (Y_ + bruit(X_, Y_, s + 1)) * cy) / cy * 1.25; k_ = d_ < best; sec = np.where(k_, best, np.minimum(sec, d_)); idc = np.where(k_, X_ * 7919 + Y_, idc); best = np.minimum(best, d_)
        v += np.round((bruit(idc, 0, s + 2) - .5) * 4) * .5; e = sec - best; v += np.where(e < .16, -1.3, 0); up = np.roll(idc, 1, 0) != idc; up[0] = False; v += np.where(up & (e >= .16), .8, 0); v += np.where(bruit(a, b, s + 3) < .10, -.5, 0) + np.where(bruit(a, b, s + 4) < .07, .5, 0)
        if p.get("strates"): k_, f, w_ = coupes(I[..., 1], s + 11, *p["strates"]); T = np.where(True, bruit(k_, 3, s) * N, T); v += np.where(f == 0, -.9, 0) + np.where(f == w_ - 1, .5, 0)
    elif ge == "plume":
        sx, sy = p.get("taille", (3, 5)); r_ = b // sy; dec = (r_ % 2) * (sx // 2) + (bruit(r_, 0, s) * 2).astype(int); q = (a + dec) // sx; fx = (a + dec) % sx; fy = b % sy; j = (bruit(q, r_, s) * 2).astype(int); fy = (b + j) % sy; r_ = (b + j) // sy
        v += np.where(fx == sx // 2, .7, 0) + np.where(fy == 0, -1.0, np.where(fy == 1, -.3, np.where(fy == sy - 1, .4, 0))) + np.round((bruit(q, r_, s + 1) - .5) * 2.4) * .5; T = T + (bruit(q, r_, s + 7) - .5) * p.get("melange", 2.2)
        if "liseré" in p: E_ = (fy <= p.get("bout", 0)); acc = np.where(E_, 0, acc); C2.append(robe(ton(p["liseré"], .85), p["liseré"], n=N + 1)); v = np.where(E_, v * .4, v)
    elif ge == "chair":
        e = onde2(a / 3.2, b / 2.6, s) * .65 + onde2(a / 1.4, b / 1.3, s + 1) * .35; v += np.select([e < .32, e < .44, e < .60, e < .72], [-1, -.5, 0, .5], 1.); v += np.where(yy == H - 1, -.5, 0) + np.where(yy == 0, .4, 0)
    elif ge == "gelee":
        ed = np.minimum(np.minimum(xx, W - 1 - xx), np.minimum(yy, H - 1 - yy)); v += np.where(ed == 0, 1.6, np.where(ed == 1, .6, -.3)) + np.where(bruit(a, b, s) < .05, 1.4, 0) + np.round((onde2(a / 3., b / 3., s) - .5) * 2) * .5; al[:] = int(255 * p.get("alpha", .6)); al = np.where(ed == 0, np.minimum(255, al + 45), al)
    elif ge == "lueur":
        lg, ha = p.get("meche", (2.2, 2.2)); T = T * (1 - p.get("trouble", .55)) + (onde2(a / lg, b / ha, s % 997) * .7 + onde2(a / (lg * .5), b / (ha * .5), s % 991) * .3 - .12) * 1.3 * N * p.get("trouble", .55); lit = np.ones_like(lit)
    # ---- motifs par-dessus
    T = np.clip(np.round(T), 0, N).astype(int); col = G[T].astype(float)
    if acc.max() >= 0: col = np.where((acc >= 0)[..., None], C2[0][T], col)
    R3 = np.floor(X * D + 1e-3).astype(np.int64)                                       # repère du modèle : les taches passent d'une pièce à l'autre
    for tc, seuil, ech in p.get("taches", ()):
        e = onde2((R3[..., 0] + R3[..., 1] * .6) / (ech * D), (R3[..., 2] + R3[..., 1] * .8) / (ech * D), s % 17 + 50) + (bruit(a, b, s + 21) - .5) * .16; k_ = e > seuil; g_ = tc if not isinstance(tc, str) else robe(ton(tc, 1.12), tc, ton(tc, .8), n=N + 1); col = np.where(k_[..., None], g_[np.minimum(T, len(g_) - 1)], col)
    for rc, per, lar, ra in p.get("raies", ()):                                         # rayures en travers d'un axe du modèle, au bord déchiqueté
        q = X[..., ra] + (bruit(a // 2 if ra != 0 else b // 2, 3, 77) - .5) * per * .35 + np.sin((X[..., 1] if ra != 1 else X[..., 2]) * .5) * per * .12; k_ = (q / per) % 1 < lar; col = np.where(k_[..., None], hx(rc) * (.94 + .12 * bruit(a // 2, b // 3, s))[..., None], col)
    lum = np.zeros((H, W), bool)
    for pc, pr in p.get("points", ()): k_ = bruit(I[..., 0] * 3 + I[..., 1], I[..., 2] * 5 + I[..., 1], s + 31) < pr; col = np.where(k_[..., None], hx(pc), col); lum |= k_
    if "bout" in p and ge == "poil": pass
    if "ourlet" in p:                                                                   # bas de la pièce d'une autre couleur (sabot, braise…)
        oc, oh = p["ourlet"]; k_ = (Q @ c["d"] - c["b0"]) < oh + (bruit(a // 2, 5, s) - .3) * 1.4 / D * 2; g_ = robe(ton(oc, 1.1), oc, n=N + 1) if isinstance(oc, str) else oc; col = np.where(k_[..., None], g_[np.minimum(T, len(g_) - 1)], col)
    if ge not in ("lueur",) and p.get("arete", 1) and ax != 1 and H > 3 and ge not in ("poil", "plume"): v[0] += .3
    v = v * p.get("force", 1.) - np.where(lum, 0, 1) * p.get("creux", 2.8) * (1 - np.clip(lit, 0, 1)) ** 1.15 + p.get("clair", 0)
    if nn[1] < -.6: v -= .4
    out = np.clip(np.round(ombre(col, v)), 0, 255).astype(np.uint8); return np.concatenate([out, np.clip(al, 0, 255).astype(np.uint8)[..., None]], 2)

# ================================================================ plans découpés : images RVBA
def _im(a): return Image.fromarray(np.clip(np.round(a), 0, 255).astype(np.uint8), "RGBA")
def _vide(W, H): return np.zeros((H, W, 4))
def im_frange(W, H, r, s=0, mini=.35, lt=2, bas=None):
    """Mèches qui pendent : haut de la robe (dos) en haut, bas déchiqueté."""
    a = _vide(W, H); G = np.asarray(r, float); x = np.arange(W); q = x // lt; q = q - (bruit(q, 7, s) < .3); l_ = np.maximum(1, ((mini + (1 - mini) * bruit(q, 1, s)) * H)).astype(int); l_ -= ((x % lt) == 0) & (bruit(x, 3, s) < .5)
    for i in range(W):
        for y in range(max(1, l_[i])): t = 1 - y / max(1, H - 1); c = G[int(round(t * (len(G) - 1)))]; a[y, i, :3] = ombre(c, np.array(((bruit(q[i], y // 3, s + 2) - .5) * 1.6 - (.6 if y == l_[i] - 1 else 0)))); a[y, i, 3] = 255
    return _im(a)
def im_flamme(W, H, r, s=0, vif=1):
    """Langues de feu : la rampe va du cœur (0) à la pointe (1)."""
    a = _vide(W, H); G = np.asarray(r, float); x = np.arange(W); h_ = (.45 + .55 * onde2(x / 2.2, np.zeros(W), s)) * H; h_ = np.where(bruit(x, 2, s) < .3, h_ * .72, h_)
    for i in range(W):
        for y in range(int(h_[i])): t = y / max(1, h_[i] - 1) * .75 + (y / H) * .25; a[H - 1 - y, i, :3] = G[min(len(G) - 1, max(0, int(round(t * (len(G) - 1) + (bruit(i, y, s) - .5) * 1.8))))]; a[H - 1 - y, i, 3] = 255
    return _im(a)
def im_corail(W, H, r, s=0, n=3, ep=1.2, ouvre=.62):
    """Ramure de corail : branches qui se divisent, plus claires au bout."""
    a = _vide(W, H); G = np.asarray(r, float); rr = random.Random(s); st = [(W / 2, H - 1., -math.pi / 2, H * .34, 0)]
    if n > 3: st += [(W * .35, H - 1., -math.pi / 2 - .3, H * .3, 0), (W * .65, H - 1., -math.pi / 2 + .3, H * .3, 0)]
    while st:
        x, y, d, l_, k_ = st.pop()
        for i in range(max(1, int(l_ * 2))):
            x += math.cos(d) * .5; y += math.sin(d) * .5; d += rr.uniform(-.10, .10); e = ep * (1 - k_ * .16)
            for ox in range(-1, 2):
                for oy in range(-1, 2):
                    X, Y = int(x + ox * .5), int(y + oy * .5)
                    if abs(ox) * .5 < e * .6 and abs(oy) * .5 < e * .6 and 0 <= X < W and 0 <= Y < H: t = 1 - Y / H; a[Y, X, :3] = ombre(G[min(len(G) - 1, int(t * (len(G) - 1) + (bruit(X, Y, s) - .5) * 2.4 + .5)) if t < 1 else -1], np.array(.5 if ox < 0 else -.5 if ox > 0 else 0.)); a[Y, X, 3] = 255
        if k_ < n + 1 and l_ > 1.2:
            for q in ((-1, 1) if rr.random() < .82 else (rr.choice((-1, 1)),)): st.append((x, y, d + q * rr.uniform(ouvre * .6, ouvre * 1.2), l_ * rr.uniform(.6, .86), k_ + 1))
    return _im(a)
def im_nageoire(W, H, r, s=0, rayons=5, dents=.3, os_=None, forme="voile", trous=0.):
    """Nageoire ou membrane : base en bas, rayons osseux, bord dentelé. forme : voile, faux, eventail, feuille."""
    a = _vide(W, H); G = np.asarray(r, float); O_ = np.asarray(os_, float) if os_ is not None else None
    for x in range(W):
        u = (x + .5) / W
        p = dict(voile=.55 + .45 * math.sin(math.pi * min(1, u * .9 + .12)), faux=(1 - u) ** .7 if u > .08 else .8, eventail=.62 + .38 * math.sin(math.pi * u), feuille=math.sin(math.pi * max(.04, min(.96, u))) ** .8, plein=1., pointe=1 - abs(u * 2 - 1))[forme]
        ray = (u * rayons) % 1; bord = p * (1 - dents * (1 - abs(ray * 2 - 1)) * (.7 + .6 * bruit(int(u * rayons), 0, s))); h_ = int(round(H * max(.05, bord)))
        for y in range(h_):
            t = y / max(1, H - 1); c = G[min(len(G) - 1, max(0, int(round(t * (len(G) - 1) + (bruit(x // 2, y // 2, s) - .5) * 1.6))))]; er = abs(ray - 0) < 1 / max(2, W / rayons) * .9; v = 0.
            if er: c = O_[min(len(O_) - 1, int(t * (len(O_) - 1)))] if O_ is not None else c; v = .7 if O_ is None else 0
            elif y >= h_ - 2: v = -.7
            else: v = np.round((onde2(np.array(x / 1.8), np.array(y / 3.), s) - .5) * 3) * .5
            if trous and not er and 2 < y < h_ - 3 and onde2(np.array(x / 2.), np.array(y / 2.4), s + 9) > 1 - trous: continue
            a[H - 1 - y, x, :3] = ombre(c, np.array(v)); a[H - 1 - y, x, 3] = 255
    return _im(a)
def im_crochet(W, H, r, s=0, dents=1):
    """Bout de tentacule : tige droite, ventouses en peigne d'un côté, volute au bout (en haut)."""
    a = _vide(W, H); G = np.asarray(r, float); n = len(G) - 1; ep = max(1, W // 6); x0 = W // 2 - ep // 2
    def px(x, y, c, v=0.):
        if 0 <= x < W and 0 <= y < H: a[y, x, :3] = ombre(c, np.array(v)); a[y, x, 3] = 255
    R = min(W // 2, max(2, H // 7)); top = R * 2 + 1
    for y in range(top - R, H):
        t = 1 - y / H
        for e in range(ep): px(x0 + e, y, G[int(t * n)], .4 if e == 0 else -.2)
        if dents and y > top and (y % 4) in (0, 1): px(x0 + ep, y, G[int(t * n)], -.3); (y % 4 == 0 and px(x0 + ep + 1, y, G[int(t * n)], .5))
    for q in range(60):                                                                  # volute
        g = q / 59 * 1.7 * math.pi; rr = R * (1 - q / 59 * .62); px(int(round(x0 + R - math.cos(g) * rr)), int(round(R + .5 - math.sin(g) * rr)), G[n], .3)
    return _im(a)
def im_aile(W, H, r, s=0, rangs=3, liseré=None, sx=3, forme=None):
    """Aile emplumée vue à plat : attache à gauche et en haut, rémiges qui descendent, de plus en plus longues puis courtes."""
    a = _vide(W, H); G = np.asarray(r, float); n = len(G) - 1
    for x in range(W):
        u = (x + .5) / W; q = x // sx; f = x % sx; l_ = (forme(u) if forme else .55 + .45 * math.sin(math.pi * min(1, .25 + u * .75))) * H * (.93 + .1 * bruit(q, 0, s)); l_ = int(l_ - (1 if f != sx // 2 else 0))
        for y in range(max(1, l_)):
            k_ = y / H * rangs * 1.35; rg = int(k_); fy = k_ - rg; t = min(1, y / H); v = (.6 if f == sx // 2 else 0) + (-.8 if fy < 1.35 * rangs / H and rg else 0) + ((bruit(q, rg, s) - .5) * 1.2); c = G[int(round((1 - t) * n))]
            if liseré is not None and y >= l_ - max(1, H // 9): c = hx(liseré); v *= .5
            a[y, x, :3] = ombre(c, np.array(v)); a[y, x, 3] = 255
    return _im(a)

def im_plume(W, H, r, s=0, oeil=None, bout=None, tige="#f4e6c8"):
    """Longue plume dressée : tige claire, barbes obliques, bord effilé, ocelle au besoin."""
    a = _vide(W, H); G = np.asarray(r, float); n = len(G) - 1; c = (W - 1) / 2
    for y in range(H):
        t = 1 - y / max(1, H - 1); larg = (W / 2) * min(1, .34 + t * 1.5) * min(1, (1 - t) * 3.2 + .34); larg *= 1 if (y + s) % 5 else .72
        for x in range(W):
            d = abs(x - c)
            if d > larg: continue
            v = .4 * ((int(y - d * .9) % 3) == 0) - .5 * ((int(y - d * .9) % 3) == 2) - (.5 if d > larg - 1 else 0); col = G[min(n, max(0, int(round((1 - t) * 0 + t * n))))]
            if bout is not None and t > .86: col = hx(bout)
            if oeil is not None:
                q = math.hypot((x - c) / max(1, W * .42), (t - .80) / max(.02, W * .46 / H)); col = hx(oeil[0]) if q < .36 else hx(oeil[1]) if q < .68 else hx(oeil[2]) if q < 1 else col
            if d < .6 and t < .84: col = hx(tige); v = 0
            a[y, x, :3] = ombre(col, np.array(float(v))); a[y, x, 3] = 255
    return _im(a)
def im_insecte(W, H, clair, veine, s=0, cellules=5, forme=None):
    """Aile membraneuse : cellules pâles, nervures sombres, attache à gauche."""
    a = _vide(W, H); C_, N_ = hx(clair), hx(veine)
    for x in range(W):
        u = (x + .5) / W; y0, y1 = forme(u) if forme else (.5 - .5 * math.sin(math.pi * min(.97, .12 + u * .9)) ** .6, .5 + .5 * math.sin(math.pi * min(.96, .10 + u * .84)) ** .75)
        for y in range(H):
            w = (y + .5) / H
            if not y0 <= w <= y1: continue
            t = (w - y0) / max(.05, y1 - y0); bord = t < 1.2 / max(3, H * (y1 - y0)) or t > 1 - 1.2 / max(3, H * (y1 - y0)) or u > .97; ner = abs((t * 3.0 + .18 * math.sin(u * 5)) % 1 - .5) < .9 / max(3, H * (y1 - y0)) * .9 or (int(u * cellules * 2 + t * 2) != int((u - 1 / W) * cellules * 2 + t * 2)) and bruit(int(u * cellules * 2), int(t * 3), s) < .55
            c = N_ if bord or ner else C_; a[y, x, :3] = ombre(c, np.array(float((bruit(x // 2, y // 2, s) - .5) * 1.2))); a[y, x, 3] = 255 if bord or ner else 150
    return _im(a)
def im_papillon(W, H, r, s=0, bas=False, oeil=("#fff3c8", "#6a3fb0", "#1f1638")):
    """Aile de papillon, attache à gauche (haut pour l'aile antérieure, bas pour la postérieure) : fond en rampe, nervures, liseré perlé, ocelle à cadran."""
    a = _vide(W, H); G = np.asarray(r, float); n = len(G) - 1; cx, cy = (.62, .42) if not bas else (.56, .55); R = .20 if not bas else .22
    for x in range(W):
        for y in range(H):
            u, w = (x + .5) / W, (y + .5) / H
            if not bas: haut, basl = .30 * (1 - u) ** 1.5 + .02 * math.sin(u * 14), .52 + .46 * math.sin(math.pi * min(1, u * .82 + .06))
            else: haut, basl = .02 + .10 * u ** 2, .35 + .62 * math.sin(math.pi * min(.93, u * .74 + .16)) + (.22 if .30 < u < .46 else 0)
            if w < haut or w > basl or (u > .93 and (w < haut + .1 or w > basl - .12)): continue
            d = math.hypot(u, w - (.42 if not bas else .1)); e = min(w - haut, basl - w, (1 - u) * 1.1); t = min(1, max(0, 1 - e / .30)); an = math.atan2(w - (.42 if not bas else .06), u); ner = abs((an * 4.2) % 1 - .5) < .10 / max(.12, d) * .9 and d > .12
            c = G[min(n, max(0, int(round((1 - d * .8) * n * .62 + (bruit(x // 2, y // 2, s) - .5) * 1.8))))]; v = 0.
            if e < .085: c = hx("#2a1a48"); (v := .3) if (int((u + w) * 16) % 2) else None; c = hx("#f6ecff") if (int((u * 1.0 + w * 1.3) * 13) % 3 == 0 and e > .03) else c
            elif ner: v = -1.3
            q = math.hypot((u - cx), (w - cy) * H / W) / R
            if q < 1: c = hx(oeil[2]) if q > .82 else hx(oeil[1]) if q > .62 else hx(oeil[0]); v = 0.; (c := hx(oeil[2])) if q < .55 and (abs(u - cx) < .6 / W * 1.2 and w < cy or abs(w - cy) < .6 / H * 1.2 and u > cx) else None
            a[y, x, :3] = ombre(c, np.array(v)); a[y, x, 3] = 255
    return _im(a)
def im_eclair(W, H, c1="#fff4c8", c2="#ffb030", s=0):
    """Arc électrique : ligne brisée et ses fourches."""
    a = _vide(W, H); rr = random.Random(s); st = [(W / 2, 0., 1)]
    while st:
        x, y, f = st.pop()
        while y < H and -1 < x < W + 1:
            L = rr.randrange(1, 4); d = rr.choice((-1, 0, 1, 1, -1))
            for _ in range(L):
                X, Y = int(x), int(y)
                if 0 <= X < W and 0 <= Y < H:
                    a[Y, X] = (*hx(c1), 255)
                    if f and X + 1 < W and rr.random() < .6: a[Y, X + 1] = (*hx(c2), 255)
                x += d; y += 1
            if f and rr.random() < .3: st.append((x, y, 0))
            if not f and rr.random() < .35: break
    return _im(a)
def im_losange(W, H, cols, s=0, coin=0):
    """Quart de toile de cerf-volant : bandes parallèles au bord, coutures, motifs. Le coin en bas à gauche est le centre."""
    a = _vide(W, H); C_ = [hx(c) for c in cols]
    for x in range(W):
        for y in range(H):
            u, w = (x + .5) / W, 1 - (y + .5) / H; d = u + w
            if d > 1.0 + .03 * math.sin((u - w) * 26): continue
            k_ = int(d * 6.4 + .22 * math.sin((u - w) * 18)); c = C_[k_ % len(C_)] if d < .94 else C_[-1]; v = (bruit(x // 2, y, s) - .5) * 1.0 - (.9 if abs(d * 6.4 - round(d * 6.4)) < .10 else 0)
            if abs(u - w) < .10 and .34 < d < .52 or abs(d - .72) < .05 and abs((u - w) * 6 % 1 - .5) < .22: c = hx("#fff2d4"); v = 0.
            if u < 1.3 / W or w < 1.3 / H: v -= .7
            a[y, x, :3] = ombre(c, np.array(float(v))); a[y, x, 3] = 255
    return _im(a)
# ================================================================ modèle
class V(Model):
    articule = True
    peintre = staticmethod(peindre)
    def __init__(s, name, seed=1): super().__init__(name); s.nb = seed * 1000; s.rr = random.Random(seed); s.D = 1.5; s.nim = 0
    def g(s, role, p=(0, 0, 0), amp=0, ph=0, axis="x"): return s.group("", p, axis, role, amp, ph)
    def ctx(s, pe, a, b, gy=None, axe=None):
        s.nb += 1; axe = pe.get("axe", axe); membre = axe is not None and pe["genre"] not in ("strie", "os"); L = [abs(q - p) for p, q in zip(a, b)]
        if axe is None: axe = 2 if pe["genre"] != "strie" and pe["genre"] != "os" else int(np.argmax(L))
        gy = gy if gy is not None else pe.get("gy")
        if gy is None: d, t0, t1 = np.array((0, 1., 0)), min(a[1], b[1]), max(a[1], b[1])
        elif len(gy) == 2: d, t0, t1 = np.array((0, 1., 0)), gy[0], gy[1]
        else: d = np.eye(3)[gy[0]]; t0, t1 = gy[1], gy[2]
        CTX.append(dict(p=pe, M=s.M.copy(), O=s.O.copy(), s=s.nb if "graine" not in pe else pe["graine"], axe=axe, membre=membre, d=d, t0=t0, t1=t1, b0=min(a[int(np.argmax(np.abs(d)))], b[int(np.argmax(np.abs(d)))]))); return "~%d" % (len(CTX) - 1)
    def b(s, a, b, pe, gy=None, axe=None, faces=None, skip=(), glow=False, alpha=1, front=None):
        """Caisson peint. pe : peau, ou nom de matière du kit."""
        if isinstance(pe, dict): glow = glow or pe["genre"] == "lueur"; alpha = pe.get("alpha", .6) if pe["genre"] == "gelee" else alpha; pe = s.ctx(pe, a, b, gy, axe)
        s.box(a, b, pe, faces, front, glow, alpha, (), None, skip)
    def cc(s, x, y, z, w, h_, d, pe, **k): s.b((x - w / 2, y - h_ / 2, z - d / 2), (x + w / 2, y + h_ / 2, z + d / 2), pe, **k)
    def sym(s, fn):
        for q in (1, -1): fn(q)
    # ---- plans découpés
    def plan(s, P, im, glow=False, deux=True, alpha=1):
        """Image découpée sur un quadrilatère (bas gauche, bas droit, haut droit, haut gauche), vue des deux côtés. alpha < 1 : voile translucide."""
        s.nim += 1; n = "x_%s_%d" % (s.name, s.nim); AT.put(n, im); s.face(P, n, 1 if glow else 0, alpha, True); deux = deux and alpha > .99
        if deux: AT.put(n + "r", im.transpose(Image.FLIP_LEFT_RIGHT)); s.face((P[1], P[0], P[3], P[2]), n + "r", 1 if glow else 0, 1, True)
    def px(s, L): return max(1, int(round(L * s.D)))
    def frange(s, A, B, h_, r, incl=0., s_=None, mini=.35, lt=2):
        """Frange suspendue entre A et B, haute de h_ ; incl : écart vers l'extérieur (normale au plan)."""
        A, B = np.array(A, float), np.array(B, float); W = np.linalg.norm(B - A); n = np.cross(B - A, (0, 1, 0)); n /= max(1e-6, np.linalg.norm(n)); C = np.array((0, -h_, 0)) + n * incl; s.plan((A + C, B + C, B, A), im_frange(s.px(W), s.px(h_), r, s_ if s_ is not None else s.suite(), mini, lt))
    def suite(s): s.nb += 1; return s.nb
    def croix(s, x, y, z, w, h_, im, glow=False, n=2, **r):
        """n plans verticaux croisés, plantés en (x, y, z)."""
        with s.at(x, y, z, **r):
            for i in range(n):
                with s.at(0, 0, 0, ry=i * 180 / n + 20): s.plan(((-w / 2, 0, 0), (w / 2, 0, 0), (w / 2, h_, 0), (-w / 2, h_, 0)), im if not callable(im) else im(i), glow)
    def voilure(s, q, bandes, y, ep, pe, coupe=(), amp=16, frange=None, long_=3., role=AILE, chute=0., nerf=None, axe="z", ph=0.):
        """Aile faite de lames côte à côte. bandes : (x0, x1, avant, arrière) ; ep(t) : épaisseur ; coupe : x des articulations ; chute(x) : hauteur ajoutée."""
        pile = []; n = len(bandes); X1 = bandes[-1][1]; ch = chute if callable(chute) else lambda x: -chute * x
        for i, (x0, x1, za, zb) in enumerate(bandes):
            t = x0 / X1
            if i == 0 or any(abs(x0 - c) < 1e-6 for c in coupe): c_ = s.g(role if i == 0 else BOUT, (q * x0, y + ch(x0), 0), amp * q * (1 if i == 0 else 1.15), ph, axe); c_.__enter__(); pile.append(c_)
            e = ep(t); y0 = y + ch((x0 + x1) / 2); s.b((q * x0 if q > 0 else q * (x1 + .05), y0 - e / 2, zb), (q * (x1 + .05) if q > 0 else q * x0, y0 + e / 2, za), pe(i) if callable(pe) else pe, gy=(y0 - e / 2, y0 + e / 2)); nerf and nerf(i, x0, x1, za, zb, y0, e)
            if frange is not None: L = long_(t) if callable(long_) else long_; a, b = (q * x0, q * x1) if q > 0 else (q * x1, q * x0); s.plan(((a, y0 - e * .1, zb - L), (b, y0 - e * .1, zb - L), (b, y0, zb + .3), (a, y0, zb + .3)), im_frange(s.px(x1 - x0), s.px(L), frange, s.suite(), .4, 2))
        return pile
    def fermer(s, pile):
        for c_ in reversed(pile): c_.__exit__()
    # ---- corps articulé
    def rep(s, A, B, haut=(0, 1, 0)):
        """Repère d'un tronçon : origine en A, z vers B, y vers le haut."""
        A, B = np.array(A, float), np.array(B, float); z = B - A; z /= max(1e-6, np.linalg.norm(z)); h_ = np.array(haut, float); x = np.cross(h_, z)
        if np.linalg.norm(x) < 1e-3: x = np.cross((0, 0, 1.) if abs(z[1]) > .9 else (0, 1., 0), z)
        x /= np.linalg.norm(x); return s._X(s, np.stack([x, np.cross(z, x), z], 1), A)
    def chaine(s, pts, sec, pe, rec=.6, deco=None, role=None, amp=0., ph=0., dph=.12, axe="y", haut=(0, 1, 0), dernier=None, un=False, crois=1.):
        """Caissons bout à bout. sec : (largeur, hauteur) à chaque point. role : chaque tronçon articulé au précédent (un : un seul groupe).
        deco(i, L, w, h) dessine dans le repère du tronçon (z vers la suite, y vers le haut)."""
        n = len(pts) - 1; pile = []; pe = pe if callable(pe) else (lambda i, p_=pe: p_)
        for i in range(n):
            if role and (not un or i == 0): c_ = s.g(role, pts[i], amp * crois ** i, ph + i * dph, axe); c_.__enter__(); pile.append(c_)
            L = float(np.linalg.norm(np.array(pts[i + 1], float) - np.array(pts[i], float))); w = (sec[i][0] + sec[i + 1][0]) / 2; h_ = (sec[i][1] + sec[i + 1][1]) / 2
            with s.rep(pts[i], pts[i + 1], haut):
                s.b((-w / 2, -h_ / 2, -rec), (w / 2, h_ / 2, L + rec), pe(i))
                if deco: deco(i, L, w, h_)
        if dernier: dernier()
        for c_ in reversed(pile): c_.__exit__()
    def patte(s, pts, ep, pe, amp=28, ph=0, genou=22, pied=None, axe="x", plis=None):
        """Patte articulée : pts = hanche, genou, (jarret), cheville. ep : épaisseurs. pied() dessine au dernier point, dans le dernier segment."""
        n = len(pts) - 1; pile = []; pe = pe if callable(pe) else (lambda i, p_=pe: p_)
        for i in range(n):
            c_ = s.g(JAMBE if i == 0 else GENOU, pts[i], amp if i == 0 else genou * (1 if i % 2 else -.8), ph, axe); c_.__enter__(); pile.append(c_)
            L = float(np.linalg.norm(np.array(pts[i + 1], float) - np.array(pts[i], float))); a, b = ep[i], ep[i + 1] if i + 1 < len(ep) else ep[i] * .8; a = a if isinstance(a, tuple) else (a, a); b = b if isinstance(b, tuple) else (b, b)
            with s.rep(pts[i], pts[i + 1], (0, 0, 1)):
                # cuisse plus forte en haut : deux caissons en gradin
                s.b((-a[0] / 2, -a[1] / 2, -min(1., a[1] * .3)), (a[0] / 2, a[1] / 2, L * .58), pe(i), gy=(2, L, -1), axe=2); m_ = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2); s.b((-m_[0] / 2, -m_[1] / 2, L * .5), (m_[0] / 2, m_[1] / 2, L + .5), pe(i), gy=(2, L, -1), axe=2)
                if plis: plis(i, L, a, b)
        if pied: pied()
        for c_ in reversed(pile): c_.__exit__()
    def griffe(s, x, y, z, l_, pe, ep=.8, rx=0, ry=0, rz=0, courbe=26):
        """Griffe à deux segments, base en (x, y, z), pointe vers +z."""
        with s.at(x, y, z, rx=rx, rz=rz, ry=ry):
            s.b((-ep / 2, -ep / 2, 0), (ep / 2, ep / 2, l_ * .6), pe)
            with s.at(0, 0, l_ * .52, rx=courbe): s.b((-ep * .32, -ep * .36, 0), (ep * .32, ep * .3, l_ * .55), pe)
    def pointe(s, x, y, z, h_, ep, pe, n=2, **r):
        """Épine, corne ou cristal : n gradins qui s'affinent, base en (x, y, z), pointe vers +y."""
        with s.at(x, y, z, **r):
            for i in range(n): e = ep * (1 - i / n * .8); s.b((-e / 2, h_ * i / n - (.2 if i else 0), -e / 2), (e / 2, h_ * (i + 1) / n, e / 2), pe, gy=(0, h_))
    def oeil(s, x, y, z, w, h_, iris="amber", cote="x", orbite=None, pupille=True, q=1, glow=True):
        """Œil encastré : orbite sombre, iris lumineux, pupille ; cote x : sur le flanc (q = ±1), z : de face."""
        O_ = orbite or "n"
        if cote == "x":
            s.b((x - .25 * q, y - h_ / 2 - .35, z - w / 2 - .35), (x + .2 * q, y + h_ / 2 + .35, z + w / 2 + .35), O_); s.b((x, y - h_ / 2, z - w / 2), (x + .4 * q, y + h_ / 2, z + w / 2), "led_" + iris, glow=glow)
            if pupille: s.b((x + .1 * q, y - h_ / 2 + .05, z - w * .14), (x + .5 * q, y + h_ / 2 - .05, z + w * .2), "n")
        else:
            s.b((x - w / 2 - .35, y - h_ / 2 - .35, z - .25), (x + w / 2 + .35, y + h_ / 2 + .35, z + .2), O_); s.b((x - w / 2, y - h_ / 2, z), (x + w / 2, y + h_ / 2, z + .4), "led_" + iris, glow=glow)
            if pupille: s.b((x - w * .15, y - h_ / 2 + .05, z + .1), (x + w * .15, y + h_ / 2 - .05, z + .5), "n")
    def dents(s, x0, z0, x1, z1, y, n, l_, pe, bas=False, ep=.55, irr=.35):
        """Rangée de dents d'un point à l'autre ; bas : pointent vers le haut."""
        for i in range(n): t = (i + .5) / n; L = l_ * (1 - irr * bruit(i, n, s.nb)); x, z = x0 + (x1 - x0) * t, z0 + (z1 - z0) * t; s.b((x - ep / 2, y if bas else y - L, z - ep / 2), (x + ep / 2, y + L if bas else y, z + ep / 2), pe)
class Vivant(V):
    """Motifs qu'on retrouve d'une espèce à l'autre."""
    def crete(s, pts, h_, pe, im=None, ep=.7, incl=-24, haut=None, glow=False, axe=ONDE, amp=0):
        """Épines plantées le long d'une ligne du dos, reliées par une membrane découpée. h_ : hauteur, ou fonction de l'avancement 0..1."""
        n = len(pts); H_ = [h_(i / max(1, n - 1)) if callable(h_) else h_ for i in range(n)]; r = math.radians(-incl); bouts = []
        for (x, y, z), L in zip(pts, H_): s.pointe(x, y, z, L, ep, pe, 2, rx=incl); bouts.append((x, y + math.cos(r) * L, z - math.sin(r) * L))
        if im:
            for i in range(n - 1):
                A, B, C, D_ = pts[i], pts[i + 1], bouts[i + 1], bouts[i]; w = np.linalg.norm(np.subtract(A, B)); L = (H_[i] + H_[i + 1]) / 2
                k_ = .92; s.plan((B, A, tuple(np.add(A, np.subtract(D_, A) * k_)), tuple(np.add(B, np.subtract(C, B) * k_))), im(s.px(max(w, 1)), s.px(max(L, 1)), s.suite()), glow)
    def champignon(s, x, y, z, h_, r, chapeau, pied="#e8dcc4", points="#fbf3dc", rx=0, rz=0, glow=None):
        with s.at(x, y, z, rx=rx, rz=rz):
            s.b((-r * .28, -.4, -r * .28), (r * .28, h_, r * .28), peau("chair", robe(ton(pied, .7), pied, ton(pied, 1.1))))
            pc = peau("chair", robe(ton(chapeau, .7), chapeau, ton(chapeau, 1.15)), points=((points, .10),) if points else ())
            s.b((-r, h_ - r * .12, -r), (r, h_ + r * .5, r), pc, skip=("down",)); s.b((-r * .68, h_ + r * .48, -r * .68), (r * .68, h_ + r * .86, r * .68), pc, skip=("down",)); s.b((-r, h_ - r * .16, -r), (r, h_ - r * .1, r), "led_" + glow if glow else peau("os", robe(ton(pied, .6), pied), axe=0), faces=("down",), glow=bool(glow))
    def cristal(s, x, y, z, h_, ep, pe, coeur=None, rx=0, rz=0, ry=0):
        with s.at(x, y, z, ry=ry, rx=rx, rz=rz):
            s.b((-ep / 2, -.6, -ep / 2), (ep / 2, h_ * .72, ep / 2), pe, gy=(0, h_)); s.b((-ep * .3, h_ * .72, -ep * .3), (ep * .3, h_, ep * .3), pe, gy=(0, h_))
            if coeur: s.b((-ep * .2, 0, -ep * .2), (ep * .2, h_ * .66, ep * .2), "led_" + coeur, glow=True)
    def yeux(s, x, y, z, w=1.1, h_=1.1, c="#17141c", eclat="#ffffff", q_=(1, -1)):
        """Œil noir et son reflet, sur les flancs de la tête."""
        PX.add("yx" + c[1:], c); PX.M["yx" + c[1:]] = ("yx" + c[1:], "worn", ("yx" + c[1:], 0))
        for q in q_: s.b((q * (x - .3), y - h_ / 2, z - w / 2), (q * (x + .15), y + h_ / 2, z + w / 2), "yx" + c[1:]); s.b((q * (x + .05), y + h_ * .1, z + w * .02), (q * (x + .28), y + h_ * .42, z + w * .34), "led_white", glow=True)
    def tentacule(s, p, d, n, L, ep, pe, role=TENT, amp=10, ph=0, courbe=(0, 0, 0), bout=None, dph=.10, crois=1.15, haut=(0, 0, 1), deco=None):
        """Chaîne souple : part de p dans la direction d, déviée de courbe à chaque tronçon. bout(M) dessine à l'extrémité."""
        p = np.array(p, float); d = np.array(d, float); d /= np.linalg.norm(d); P = [p]
        for i in range(n): P.append(P[-1] + d * L / n); d = d + np.array(courbe, float); d /= np.linalg.norm(d)
        E_ = [(ep[0] + (ep[1] - ep[0]) * i / n,) * 2 for i in range(n + 1)]
        def fin():
            if bout:
                with s.rep(P[-2], P[-1], haut):
                    with s.at(0, 0, L / n): bout()
        s.chaine(P, E_, pe, min(.5, ep[1] * .5), deco, role, amp, ph, dph, "x", haut, fin, crois=crois); return P
    def doigts(s, x, y, z, n, larg, l_, pe, griffe=None, ep=1., ouvre=14, rx=0, gl=1.6):
        """Pied : n doigts en éventail, vers +z, terminés par une griffe."""
        for i in range(n):
            t = 0 if n == 1 else i / (n - 1) * 2 - 1
            with s.at(x + t * larg / 2, y, z, ry=t * ouvre, rx=rx):
                s.b((-ep / 2, -ep * .5, -.5), (ep / 2, ep * .5, l_ * .62), pe)
                with s.at(0, ep * .1, l_ * .55, rx=16): s.b((-ep * .42, -ep * .5, 0), (ep * .42, ep * .36, l_ * .45), pe); griffe and s.griffe(0, -.05 * ep, l_ * .4, gl, griffe, ep * .7)
PX.add("n", "#15161d"); PX.M["n"] = ("n", "worn", ("n", 0))
