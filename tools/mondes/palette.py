"""Palette des planètes : quinze teintes, en roche (cinq valeurs), velours (trois), verre et lueur. Des matières calmes, faites pour de grandes
surfaces et de longs dégradés ; les blocs marquants de chaque monde restent dans donnees.py. Lu par generer.py et par genese.py."""
import colorsys, hashlib
import numpy as np
from PIL import Image
N = 16
#          teinte        nom                 cinq couleurs, de l'ombre à la lumière
TEINTES = [
 ("jais", "de jais", "#0f1118 #1a1d28 #272b39 #383d4e #4d5367"), ("cendre", "cendrée", "#2f2c2b #4c4845 #6e6863 #958e86 #c2bab0"), ("ivoire", "d'ivoire", "#7d6c55 #a8946f #cdb88f #e6d5b0 #f7ecd2"),
 ("rouille", "rouille", "#33140f #56211a #803426 #a94c33 #ce6e4a"), ("ocre", "ocre", "#5b3111 #86491a #b36625 #d88737 #efae5c"), ("soufre", "soufre", "#5c4a10 #8c731a #bd9d27 #e0c33c #f5e172"),
 ("olivine", "olivine", "#262f14 #3f4d1f #5f712c #87993d #b3c15c"), ("malachite", "malachite", "#0c2a20 #16463a #226a50 #38936a #6cc08f"), ("turquoise", "turquoise", "#08282f #0f4650 #176b74 #2b9a9c #6bcfc6"),
 ("celeste", "céleste", "#17304c #274f79 #3d76aa #64a3d3 #a6d5f2"), ("lapis", "lapis", "#0d1338 #17215e #26358c #3f55be #7088e6"), ("amethyste", "améthyste", "#1c1238 #32205f #50348c #7752bb #a98ae2"),
 ("orchidee", "orchidée", "#330f35 #571b58 #862f82 #b64fae #de8bd3"), ("garance", "garance", "#340b14 #5b1220 #8c2031 #be3a48 #e4707a"), ("rose", "rosée", "#5a3236 #85504f #b27670 #d7a096 #f1cbc0")]
VAL = ["sombre", "profonde", "", "claire", "pâle"]; VEL = ["sombre", "", "clair"]; MASC = {"cendrée": "cendré", "rosée": "rosé"}
hx = lambda c: np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float)
G = lambda s: np.random.RandomState(int(hashlib.md5(s.encode()).hexdigest(), 16) % 2 ** 31)
def ton(c, k):
    """Même matière plus claire ou plus sombre : l'ombre vire au froid, la lumière au chaud."""
    h, l, s = colorsys.rgb_to_hls(*(np.clip(c, 0, 255) / 255)); h = (h + (.018 if k < 1 else -.012) * abs(k - 1) * 4 * (1 if .08 < h < .62 else -1)) % 1; return np.clip(np.array(colorsys.hls_to_rgb(h, min(.97, l * k), min(1, s * (1.08 if k < 1 else .96)))) * 255, 0, 255)
def vn(r, c, z=1.):
    g = r.rand(c, c) * 2 - 1; t = np.arange(N) * c / N; i = t.astype(int); f = t - i; f = f * f * (3 - 2 * f); j = (i + 1) % c; a, b = f[:, None], f[None]
    return (g[np.ix_(i, i)] * (1 - a) * (1 - b) + g[np.ix_(i, j)] * (1 - a) * b + g[np.ix_(j, i)] * a * (1 - b) + g[np.ix_(j, j)] * a * b) * z
def peint(v, tons, A=None):
    im = np.zeros((N, N, 4), np.uint8); im[..., :3] = np.array(tons)[np.clip(np.round(v), 0, len(tons) - 1).astype(int)]; im[..., 3] = 255 if A is None else np.clip(A, 0, 255); return Image.fromarray(im)

def roche(c, s, doux=1.):
    """Pierre : quelques grandes facettes à peine distinctes, des arêtes éclairées, de rares éclats."""
    r = G(s); n = 7; p = r.rand(n, 2) * N; Y, X = np.mgrid[0:N, 0:N] + .5; d = np.array([np.hypot((X - a + 8) % N - 8, ((Y - b + 8) % N - 8) * 1.35) for a, b in p]); i = d.argmin(0); t = r.rand(n) * 1.6 - .8; v = 3.5 + t[i] * doux + vn(r, 4, .55) + vn(r, 8, .45)
    v += (i != np.roll(i, 1, 0)) * .9 - (i != np.roll(i, -1, 0)) * .9; m = r.rand(N, N); ec = m > .965; v = np.where(ec, v + 1.5, v); v = np.where(np.roll(ec, 1, 0), v - 1.3, v); return peint(v, [ton(c, k) for k in (.72, .80, .88, .95, 1., 1.06, 1.13, 1.22)])
def velours(c, s):
    """Feuillage serré, mousse, chair de champignon : de petites touffes, chacune claire dessus et creuse dessous."""
    r = G(s); v = 2.4 + vn(r, 4, .8)
    for _ in range(26):
        x, y = r.randint(N, size=2); k = r.rand() * 1.3 + 1.; w = r.randint(1, 3)
        for q in range(w): v[y, (x + q) % N] = 4.4 + k - q * .5
        v[(y + 1) % N, x] = 3.6 + k * .4; v[(y + 1) % N, (x + 1) % N] = 1.3; v[(y + 2) % N, x] = 1.
    return peint(v, [ton(c, k) for k in (.60, .72, .84, .94, 1.04, 1.15, 1.28, 1.40)])
def verre(c, s):
    r = G(s); Y, X = np.mgrid[0:N, 0:N]; q = (X + Y + 2 * vn(r, 4)) % 16; v = 3 + vn(r, 4, .9) + (q < 2.4) * 2.2 + ((q > 5) & (q < 6)) * 1.3; im = np.array(peint(v, [ton(c, k) for k in (.80, .90, .97, 1.03, 1.12, 1.24, 1.38)])); im[..., 3] = np.clip(138 + v * 10 + (q < 2.4) * 44, 0, 235); return Image.fromarray(im)
def lueur(c, s):
    r = G(s); n = 9; p = r.rand(n, 2) * N; Y, X = np.mgrid[0:N, 0:N] + .5; d = np.sort(np.array([np.hypot((X - a + 8) % N - 8, (Y - b + 8) % N - 8) for a, b in p]), 0); e = d[1] - d[0]; v = np.clip(5.6 - d[0] * .55, 1.5, 6) - (e < .9) * 2.2 + vn(r, 8, .4); w = np.minimum(255, c * .35 + 255 * .65)
    return peint(v, [ton(c, .62), ton(c, .80), c, c * .8 + w * .2, c * .55 + w * .45, c * .25 + w * .75, w])

def liane(c, s):
    """Fil qui pend : une tige qui serpente, des folioles par paires, une perle claire de loin en loin."""
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N)); T = [7, 7, 8, 8, 9, 9, 8, 8, 7, 7, 6, 6, 7, 7, 8, 7]
    def px(x, y, t):
        y %= N
        if 0 <= x < N: v[y, x] = t; A[y, x] = 255
    for y in range(N): px(T[y], y, 2.2 + (y % 4 == 0)); px(T[y] + 1, y, 1.2)
    for y0, s_ in ((0, 1), (3, -1), (6, 1), (8, -1), (11, 1), (13, -1)):
        k = r.randint(3, 6)
        for j in range(1, k): x = T[y0] + (1 + j if s_ > 0 else -j); px(x, y0 + (j + 1) // 2, 5 - j * .5); px(x, y0 + (j + 1) // 2 + 1, 3 - j * .3)
    return peint(v, [ton(c, k) for k in (.5, .66, .82, 1., 1.16, 1.34, 1.5)], A)
def lampion(c, s):
    """Quatre motifs : flanc, dessus, dessous et tige du bulbe."""
    v = np.full((N, N), 3.); Y, X = np.mgrid[0:N, 0:N]; w = np.minimum(255, c * .3 + 255 * .7); v = 6 - np.hypot((X % 8) - 3.5, (Y % 8) - 3) * .95; v = np.where((X % 8 == 0) | (Y % 8 == 7), 1.4, v); return peint(v, [ton(c, .55), ton(c, .8), c, c * .75 + w * .25, c * .5 + w * .5, c * .2 + w * .8, w])
def herbe(c, s):
    r = G(s); v = np.zeros((N, N)); A = np.zeros((N, N))
    for i in range(12):
        x = 1.2 + i * 1.22 + r.rand() * .7; L = r.randint(6, 15) if i % 3 else r.randint(10, 16); k = (r.rand() - .5) * .9
        for j in range(L):
            a = int(round(x + k * (j / 6) ** 2)); y = 15 - j
            if 0 <= a < N: v[y, a] = 1.2 + 4.8 * j / L; A[y, a] = 255
    return peint(v, [ton(c, k) for k in (.50, .66, .82, .97, 1.12, 1.28, 1.46)], A)
def cristal(c, s):
    """Quatre facettes de quatre texels, du pied sombre à la pointe claire."""
    r = G(s); Y, X = np.mgrid[0:N, 0:N]; f = np.array([5.2, 3.2, 2., 4.])[X // 4]; v = f + (1 - Y / 15) * 2.3 - 1. + (X % 4 == 0) * 1.1 - (X % 4 == 3) * .7 + vn(r, 8, .5); w = np.minimum(255, c * .25 + 255 * .75); im = np.array(peint(v, [ton(c, .55), ton(c, .72), ton(c, .88), c, c * .75 + w * .25, c * .5 + w * .5, c * .25 + w * .75, w])); return Image.fromarray(im)

def blocs():
    """[(id, nom, genre, couleur moyenne, lumière)]"""
    r = []; FEM = {"roche", "lueur", "liane", "herbe"}
    for t, nom, cs in TEINTES:
        c = cs.split(); m = MASC.get(nom, nom)
        for i in range(5): r.append((f"roche_{t}_{i + 1}", ("Roche " + nom + " " + VAL[i]).strip(), "roche", c[i], 0))
        for i in range(3): r.append((f"velours_{t}_{i + 1}", ("Velours " + m + " " + VEL[i]).strip(), "velours", "#%02x%02x%02x" % tuple(int(v) for v in (hx(c[i + 1]) * (.95 if i else .9))), 0))
        r.append((f"verre_{t}", "Verre " + m, "verre", c[3], 0)); L = c[3] if t not in ("jais", "cendre") else "#8fa3c8" if t == "jais" else "#e8ddcf"; r.append((f"lueur_{t}", "Lueur " + nom, "lueur", L, 13))
        r.append((f"liane_{t}", "Liane " + nom, "liane", c[2] if t not in ("jais",) else c[3], 0)); r.append((f"lampion_{t}", "Lampion " + m, "lampion", L, 12)); r.append((f"herbe_{t}", "Herbe " + nom, "herbe", c[3], 0)); r.append((f"cristal_{t}", "Cristal " + m, "cristal", L if t in ("jais", "cendre") else c[4], 6))
    import fin, tailles; return r + fin.blocs() + tailles.blocs()
def image(id, genre, c, v=""): return {"roche": roche, "velours": velours, "verre": verre, "lueur": lueur, "liane": liane, "lampion": lampion, "herbe": herbe, "cristal": cristal}[genre](hx(c), id + v)
if __name__ == "__main__":
    B = blocs(); S = 48; im = Image.new("RGB", (14 * (2 * S + 6), 15 * (S + 6)), (24, 26, 32)); k = 0
    for i, (id, nom, g, c, l) in enumerate(B): t = image(id, g, c); x, y = i % 14, i // 14; q = Image.new("RGBA", (32, 16)); [q.paste(t, (a * 16, 0)) for a in range(2)]; q = q.resize((S * 2, S), 0); im.paste(q, (x * (2 * S + 6), y * (S + 6)), q)
    im.save("/tmp/palette.png"); print(len(B))
