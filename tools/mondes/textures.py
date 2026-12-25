"""Textures des mondes : seize texels, tuilables, deux couleurs par bloc. Chaque recette dessine une matière, pas du bruit."""
import colorsys, random
import numpy as np
from PIL import Image
N = 16
def hx(c): c = c.lstrip("#"); return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float)
def ramp(c1, c2):
    """Huit tons : ombre froide de c1, c1, puis montée vers c2 et son éclat."""
    a, b = hx(c1), hx(c2)
    def cold(c, k): h, l, s = colorsys.rgb_to_hls(*(c / 255)); return np.array(colorsys.hls_to_rgb((h + .03) % 1, l * k, min(1, s * 1.1))) * 255
    R = [cold(a, .50), cold(a, .70), cold(a, .86), a, a + (b - a) * .33, a + (b - a) * .66, b, np.minimum(255, b * 1.05 + 18)]
    return np.array([np.clip(r, 0, 255) for r in R])
def vn(rs, cells=4, z=1.):
    """Bruit lisse tuilable, −1 à 1."""
    g = rs.rand(cells, cells) * 2 - 1; t = np.arange(N) * cells / N; i = t.astype(int); f = t - i; f = f * f * (3 - 2 * f); j = (i + 1) % cells
    return (g[np.ix_(i, i)] * (1 - f)[:, None] * (1 - f)[None] + g[np.ix_(i, j)] * (1 - f)[:, None] * f[None] + g[np.ix_(j, i)] * f[:, None] * (1 - f)[None] + g[np.ix_(j, j)] * f[:, None] * f[None]) * z
def voro(rs, n, jitter=1.):
    """Cellules : distance au plus proche, écart au second, numéro."""
    k = int(round(n ** .5)); p = np.array([((i + .5 + (rs.rand() - .5) * jitter) * N / k, (j + .5 + (rs.rand() - .5) * jitter + (i % 2) * .5) * N / k) for i in range(k) for j in range(k)]) % N
    Y, X = np.mgrid[0:N, 0:N] + .5; d = []
    for a, b in p: dx = np.abs(X - a); dy = np.abs(Y - b); d.append(np.hypot(np.minimum(dx, N - dx), np.minimum(dy, N - dy)))
    d = np.array(d); s = np.sort(d, 0); return s[0], s[1] - s[0], d.argmin(0), p
def out(v, R, A=None):
    im = np.zeros((N, N, 4), np.uint8); im[..., :3] = R[np.clip(np.round(v), 0, 7).astype(int)]; im[..., 3] = 255 if A is None else np.where(A, 255, 0); return Image.fromarray(im)
def lit(v, a): """Arête : clair en haut à gauche, sombre en bas à droite, là où a est vrai."""; return v + np.where(a & ~np.roll(a, 1, 0), 1.4, 0) - np.where(a & ~np.roll(a, -1, 0), 1.2, 0)

def sable(rs, R): v = 3.4 + vn(rs, 4, 1.1) + vn(rs, 8, .7); m = rs.rand(N, N); return out(v + (m > .93) * 1.6 - (m < .07) * 1.5, R)
def strates(rs, R):
    w = np.round(vn(rs, 2, 1.6)).astype(int); Y, X = np.mgrid[0:N, 0:N]; t = [2.2, 3.4, 4.2, 3, 2, 4.8, 3.6, 2.6]; bands = []
    while len(bands) < N: bands += [t[rs.randint(8)]] * rs.randint(1, 4)
    b = np.array(bands[:N]); y = (Y + w) % N; v = b[y]; e = b[y] - b[(y - 1) % N]; return out(v + np.sign(e) * .7 + (rs.rand(N, N) > .92) * 1.2 - (rs.rand(N, N) > .94) * 1.2, R)
def alveoles(rs, R): d, e, i, p = voro(rs, 16, .35); v = 5.2 - d * .9; return out(np.where(e < 1.1, 1.2, v) + (np.roll(e, 1, 0) < 1.1) * (e >= 1.1) * -.8 + (np.roll(e, -1, 0) < 1.1) * (e >= 1.1) * 1, R)
def craquele(rs, R): d, e, i, p = voro(rs, 9, .9); t = rs.rand(9) * 1.2; return out(np.where(e < .85, 6.4, 2.2 + t[i] + vn(rs, 8, .5) + (np.roll(e, 1, 0) < .85) * .8), R)
def plaques(rs, R):
    """Dalles naturelles : de grandes écailles de roche aux bords cassés, une fissure sombre, un fil de lumière au-dessus ; jamais d'angle droit."""
    d, e, i, p = voro(rs, 9, 1.5); e = e + vn(rs, 8, .55); t = rs.permutation(9) * .26 - 1; Y, X = np.mgrid[0:N, 0:N]; g = (((X - p[i][..., 0] + 8) % 16 - 8) * .5 + ((Y - p[i][..., 1] + 8) % 16 - 8)) * -.16
    f = e < .62; v = 3.4 + t[i] + g + vn(rs, 4, .5) + (rs.rand(N, N) > .94) * .9 - (rs.rand(N, N) > .94) * .9; v = np.where(~f & np.roll(f, 1, 0), v + 1.3, v); v = np.where(~f & np.roll(f, -1, 0), v - .7, v); return out(np.where(f, .7, v), R)
def facettes(rs, R):
    d, e, i, p = voro(rs, 9, 1.); t = rs.permutation(9) * .62 + .8; Y, X = np.mgrid[0:N, 0:N]; g = (((X - p[i][..., 0] + 8) % 16 - 8) + ((Y - p[i][..., 1] + 8) % 16 - 8)) * -.13
    v = t[i] * .7 + g * .7 + 1; up = (i != np.roll(i, 1, 0)); return out(v + up * 1.2 - (i != np.roll(i, -1, 0)) * .5, R)
def mousse(rs, R):
    v = 3 + vn(rs, 5 if False else 4, 1.) + vn(rs, 8, .8)
    for _ in range(16): x, y = rs.randint(N, size=2); k = rs.rand() * 1.5 + .8; v[y, x] += k + .6; v[y, (x + 1) % N] += k * .5; v[(y + 1) % N, x] += k * .2; v[(y + 1) % N, (x + 1) % N] -= 1.1
    return out(v, R)
def fibres(rs, R):
    c = np.repeat(rs.rand(8) * 3.4 + 1.8, 2); c = np.roll(c, rs.randint(4)); s = np.round(np.sin(np.arange(N) * np.pi / 8 + rs.rand() * 6) * 1.2).astype(int); Y, X = np.mgrid[0:N, 0:N]; v = c[(X + s[Y]) % N]
    return out(v + (c[(X + s[Y]) % N] > c[(X + s[Y] - 1) % N]) * .8 - (rs.rand(N, N) > .93) * 1.6 + (rs.rand(N, N) > .95) * 1.4, R)
def colonnes(rs, R):
    v = np.zeros((N, N)); x = 0
    for w in (4, 5, 3, 4):
        k = rs.rand() * 1.2 + 2.4; v[:, x:x + w] = k; v[:, x] = k + 1.8; v[:, x + w - 1] = .8; j = rs.randint(N); v[j, x:x + w] = .9; v[(j + 1) % N, x:x + w - 1] = k + 1.9; x += w
    return out(v, R)
def bulles(rs, R):
    v = 2.6 + vn(rs, 4, .7); Y, X = np.mgrid[0:N, 0:N] + .5
    for r in (3.6, 2.9, 2.4, 2.1, 1.6, 1.6, 1.2, 1.2):
        a, b = rs.rand(2) * N; dx = (X - a + 8) % N - 8; dy = (Y - b + 8) % N - 8; d = np.hypot(dx, dy); v = np.where(d < r, 3.8 - (dx + dy) * .5 / r * 1.6, np.where(d < r + .9, 1.3, v))
    return out(v, R)
def taches(rs, R):
    v = 2.6 + vn(rs, 4, .8); Y, X = np.mgrid[0:N, 0:N] + .5
    for r in (2.7, 2.1, 1.7, 1.4, 1.1, 1.0):
        a, b = rs.rand(2) * N; dx = (X - a + 8) % N - 8; dy = (Y - b + 8) % N - 8; d = np.hypot(dx, dy); v = np.where(d < r, 6.2 - (dy > .4 * r) * 1.3, np.where((d < r + 1) & (dy > 0), 1.4, v))
    return out(v, R)
def anneaux(rs, R):
    """Pierre à cernes : des noyaux de tailles inégales, chacun dans ses auréoles qui se gênent ; aucun n'est au milieu du bloc."""
    Y, X = np.mgrid[0:N, 0:N] + .5; w = vn(rs, 4, 1.1); d = np.full((N, N), 99.); k = np.zeros((N, N))
    for r, (a, b) in zip((1., .74, .56, .5), rs.rand(4, 2) * N):
        dx = (X - a + 8) % N - 8; dy = (Y - b + 8) % N - 8; q = np.hypot(dx * (.8 + .4 * rs.rand()), dy) / r + w; m = q < d; d = np.where(m, q, d); k = np.where(m, rs.rand() * .8, k)
    v = np.array([6.6, 5.2, 2.4, 4.6, 3.4, 5.4, 2.6, 3.8, 3, 3.4, 2.8, 3.2, 3])[np.clip(np.round(d).astype(int), 0, 12)]; return out(v + k * .6 - .3 + (rs.rand(N, N) > .94) * .8, R)
def yeux(rs, R):
    Y, X = np.mgrid[0:N, 0:N] - 7.5; d = np.hypot(X, Y); a = np.arctan2(Y, X); v = 2.4 + vn(rs, 8, .8) + (np.cos(a * 8) > .55) * (d > 4.6) * 1.1; v = np.where(d < 4.8, 1, v); v = np.where(d < 3.9, 5.2 - (Y > 0) * .6, v); v = np.where(d < 2.4, 7, v); return out(np.where((d > 4.8) & (d < 5.9), 4.4 - Y * .25, v), R)
def miroir(rs, R): Y, X = np.mgrid[0:N, 0:N]; k = (X + Y) % N; v = 4.2 + (k < 3) * 2 + (k == 4) * 1.6 + ((k > 9) & (k < 11)) * 1.2 - (k > 12) * .5 + vn(rs, 4, .5); return out(v, R)
def circuits(rs, R):
    v = 1.8 + vn(rs, 4, .5); v[0] = 3.4; v[:, 0] = 3; v[-1] = .6; v[:, -1] = .8
    for _ in range(5):
        x, y = rs.randint(2, 14, 2); L = rs.randint(4, 9); v[y, 2:min(14, x + 1)] = 4.4; v[y:min(14, y + L), x] = 4.4; v[min(13, y + L - 1), x] = 7
    return out(v, R)
def glyphes(rs, R):
    v = 1.6 + vn(rs, 8, .4); v[0:2] = 2.8; v[:, 0:2] = 2.6; v[-2:] = .7; v[:, -2:] = .8
    for y, r in enumerate(("..####..", ".#....#.", "#..##..#", "#.#..#.#", "#..##..#", ".#....#.", "..#..#..", "...##...")):
        for x, c in enumerate(r):
            if c == "#": v[y + 4, x + 4] = 6.6 - (y > 5)
    return out(v, R)
def ondes(rs, R): Y, X = np.mgrid[0:N, 0:N]; p = (Y + 1.6 * np.sin(X * np.pi / 8) + .8 * np.sin(X * np.pi / 4 + 1)) % 5.333; return out(np.where(p < 1, 6.4, np.where(p < 2.2, 4.8, np.where(p > 4.4, 2, 3.5))) + (rs.rand(N, N) > .93) * -1, R)
def cotes(rs, R): X = np.arange(N) % 5.333; v = np.tile(np.where(X < 1, 1, np.where(X < 2.3, 5.6, np.where(X < 3.8, 4.2, 2.8))), (N, 1)); v[0] += 1; v[-1] -= 1.4; return out(v + vn(rs, 8, .5), R)
def feuilles(rs, R): d, e, i, p = voro(rs, 16, 1.); t = rs.rand(16) * 3 + 1.6; h = rs.rand(16) > .84; v = t[i] + (np.roll(i, 1, 0) != i) * 1.6 - d * .3; return out(v, R, ~((h[i]) & (d < 1.7)))
# ---- plantes : dessinées sur fond transparent
def _plant(fn):
    def g(rs, R):
        v = np.zeros((N, N)); A = np.zeros((N, N), bool)
        def px(x, y, t):
            x, y = int(round(x)), int(round(y))
            if 0 <= x < N and 0 <= y < N: v[y, x] = t; A[y, x] = True
        fn(rs, px); return out(v, R, A)
    return g
@_plant
def herbes(rs, px):
    for i in range(11):
        x = 1 + i * 1.35 + rs.rand() * .8; L = rs.randint(6, 15); k = (rs.rand() - .5) * .5; t = 2 + rs.rand() * 2
        for j in range(L): px(x + k * j * j / 10, 15 - j, t + 3.4 * j / L)
@_plant
def touffe(rs, px):
    for i in range(16):
        a = -np.pi / 2 + (i / 15 - .5) * 2.6; L = rs.randint(5, 9)
        for j in range(L): px(7.5 + np.cos(a) * j, 15 + np.sin(a) * j * .9, 1.6 + 5 * j / L)
@_plant
def fleur(rs, px):
    for cx, top in ((4, 8), (11, 5), (8, 10)):
        for y in range(top, 16): px(cx + np.sin(y * .7) * .6, y, 2)
        px(cx - 1, 13, 2.6); px(cx + 1, 12, 2.6)
        for a in range(8): px(cx + np.cos(a * .785) * 1.9, top - 1 + np.sin(a * .785) * 1.7, 5 + a % 2)
        px(cx, top - 1, 7); px(cx, top - 2, 6.6); px(cx + 1, top - 1, 5.6); px(cx - 1, top - 1, 6)
@_plant
def cloche(rs, px):
    for cx, top in ((3, 5), (8, 2), (12, 7)):
        for y in range(top, 16): px(cx, y, 1.6 + (y % 3 == 0))
        for y in range(4):
            for x in range(-1 - (y > 1), 2 + (y > 1)): px(cx + 2 + x, top + y, 6.8 - y * .5 - (x > 0) * .9)
        px(cx + 1, top - 1, 2.4); px(cx + 2, top - 1, 2.4); px(cx + 2, top + 4, 7)
@_plant
def cristaux(rs, px):
    for x0, L, k in ((7, 14, 0), (4, 9, -.35), (10, 10, .3), (1, 5, -.3), (13, 6, .35)):
        for j in range(L):
            w = 1 if j > L - 3 else 2
            for q in range(w + (j < L // 2)): px(x0 + k * j + q, 15 - j, 6.8 - q * 1.9 + (j / L) * .8 - 1)
@_plant
def cactus(rs, px):
    for y in range(3, 16):
        for x in range(6, 10): px(x, y, (6.2 if y % 3 == 0 else (4.2, 3.2, 2.6, 1.6)[x - 6]))
    for s, y0 in ((-1, 8), (1, 6)):
        for j in range(3): px(7.5 + s * (2.5 + j), y0, 3); 
        for j in range(4): px(7.5 + s * 4.5, y0 - j, 6 if j % 2 else 3.4)

# ---- matières ajoutées avec les nouveaux mondes
def craie(rs, R): v = 3.7 + vn(rs, 4, .8) + vn(rs, 8, .5) + (rs.rand(N, N) - .5) * .8; m = rs.rand(N, N); return out(v + (m > .96) * 1.2 - (m < .04) * 1.2, R)
def ecorce(rs, R):
    X = np.arange(N); g = np.round(1.3 * np.sin(np.arange(N) * np.pi / 8 + rs.rand() * 6) + .8 * np.sin(np.arange(N) * np.pi / 4)).astype(int); c = np.array([1.2, 3.2, 4.4, 3.6, 1.6, 3.6, 4.8, 4., 2.8, 1., 3., 4.6, 3.8, 1.4, 3.8, 4.2]); c = np.roll(c, rs.randint(16)); v = np.array([c[(X + g[y]) % N] for y in range(N)])
    for _ in range(7): x, y = rs.randint(N, size=2); L = rs.randint(2, 5); v[[(y + j) % N for j in range(L)], x] -= 1.3
    x, y = rs.randint(N, size=2)
    for dx, dy, t in ((0, 0, .8), (1, 0, 1.2), (0, 1, 1.2), (1, 1, 1.6), (-1, 0, 5.4), (2, 0, 4.8), (0, -1, 5.6), (1, -1, 5.2), (0, 2, 4.6), (1, 2, 4.2)): v[(y + dy) % N, (x + dx) % N] = t
    return out(v + vn(rs, 8, .4), R)
def polygones(rs, R): d, e, i, p = voro(rs, 9, .8); t = rs.rand(9) * .9 - .3; v = 3.4 + t[i] + vn(rs, 8, .35); b_ = e < 1.; v = np.where(b_, 5.6, v); v = np.where(~b_ & np.roll(b_, 1, 0), v - 1.1, v); return out(v, R)
def veine(rs, R):
    n = vn(rs, 2, 1.) + vn(rs, 4, .55); r = np.abs(n); v = 1.7 + vn(rs, 8, .6) + (rs.rand(N, N) > .94) * .9; v = np.where(r < .17, 4.4, v); v = np.where(r < .10, 6., v); return out(np.where(r < .045, 7, v), R)
def meandres(rs, R): n = np.sin((vn(rs, 4, 1.) + vn(rs, 2, .6)) * 7.5); v = 3.2 + n * 1.9; up = (n > .1) & (np.roll(n, 1, 0) <= .1); return out(v + up * 1.2 - ((n < 0) & (np.roll(n, 1, 0) >= 0)) * .9, R)
def metal(rs, R):
    """Métal natif : une peau martelée, des reflets courts et cassés, quelques piqûres ; rien ne traverse le bloc d'un bord à l'autre."""
    n = vn(rs, 4, 1.) + vn(rs, 8, .5); g = np.roll(n, 1, 0) - np.roll(n, -1, 0) + (np.roll(n, 1, 1) - np.roll(n, -1, 1)) * .6; v = 3.1 + n * .7 - g * 1.5; e = (g < -.75) & (np.roll(g, 1, 0) >= -.75); return out(v + e * 2.2 - (rs.rand(N, N) > .95) * 1.6 + (rs.rand(N, N) > .97) * 1.8, R)
def miroir_noir(rs, R): Y, X = np.mgrid[0:N, 0:N]; k = (X + Y * 2 + vn(rs, 2, 2.)) % 32; return out(1.4 + vn(rs, 4, .5) + (k < 3) * 3.4 + ((k > 5) & (k < 6.5)) * 2.2 + ((k > 18) & (k < 20)) * 1.4, R)
def nacre(rs, R):
    n = vn(rs, 2, 1.) + vn(rs, 4, .4); Y, X = np.mgrid[0:N, 0:N]; q = (n * 2.2 + (X + Y) / 16) % 1; v = 4.6 + np.sin(n * 9) * 1.3 + (q < .08) * 1.6; im = np.array(out(v, R)).astype(float); h = np.stack([np.sin(q * 6.28 + k) for k in (0, 2.1, 4.2)], -1) * 20; im[..., :3] = np.clip(im[..., :3] + h, 0, 255); return Image.fromarray(im.astype(np.uint8))
def nervures(rs, R):
    Y, X = np.mgrid[0:N, 0:N]; v = 3.1 + vn(rs, 4, .7) + vn(rs, 8, .4); c = np.abs(X - 7.5); v = np.where(c < .6, 5.8, v); o = (Y + (c * .8).astype(int)) % 5 == 0; v = np.where(o & (c >= .6), v + 1.5, v); v = np.where(((Y - 1) + (c * .8).astype(int)) % 5 == 0, v - .9, v); return out(v + (rs.rand(N, N) > .95) * 1.4, R)
def ouate(rs, R):
    v = 3.4 + vn(rs, 2, .8); Y, X = np.mgrid[0:N, 0:N] + .5
    for r in (4.2, 3.6, 3.2, 2.8, 2.4, 2.2): a, b = rs.rand(2) * N; dx = (X - a + 8) % N - 8; dy = (Y - b + 8) % N - 8; d = np.hypot(dx, dy * 1.2); v = np.where(d < r, np.maximum(v, 5.6 - d / r * 1.6 - (dy > r * .35) * .7), v)
    return out(v + vn(rs, 8, .3), R)
def paillettes(rs, R):
    """Un fond doux, et quatre éclats bien séparés, chacun avec sa traîne et son ombre : ça scintille, ça ne grésille pas."""
    v = 3.5 + vn(rs, 4, .55) + vn(rs, 8, .6); p = []
    while len(p) < 4:
        x, y = rs.randint(N, size=2)
        if all(min(abs(x - a), N - abs(x - a)) + min(abs(y - b), N - abs(y - b)) > 6 for a, b in p): p.append((x, y))
    for k, (x, y) in enumerate(p):
        v[y, x] = 7; v[y, (x + 1) % N] = 5.4 if k < 2 else v[y, (x + 1) % N] + .8; v[(y + 1) % N, x] = 5.2 if k % 2 == 0 else v[(y + 1) % N, x] + .6; v[(y + 1) % N, (x + 1) % N] -= 1.2
    return out(v, R)
def peau_claire(rs, R): v = 3.8 + vn(rs, 2, .8) + vn(rs, 4, .5); m = rs.rand(N, N) > .95; return out(np.where(m, 5.4, np.where(np.roll(m, 1, 0), 2.6, v)), R)
def dentelle(rs, R):
    Y, X = np.mgrid[0:N, 0:N]; a, b = (X + Y) % 8, (X - Y) % 8; f = (a < 1.5) | (b < 1.5) | (((X % 8 - 3.5) ** 2 + (Y % 8 - 3.5) ** 2) < 1.6); v = 5 + vn(rs, 4, .8) - ((X + Y) % 8 == 1) * 1.4; return out(v, R, f)
def nappe(rs, R):
    """Nappe qui coule : seize images, la seconde rejoint la première."""
    c = rs.rand(16) * 2.6 + 2.2; ph = rs.randint(0, 16, 16); tr = rs.rand(16) < .22; fr = []
    for f_ in range(16):
        v = np.zeros((N, N)); A = np.zeros((N, N))
        for x in range(N): y = (np.arange(N) - f_ + ph[x]) % 16; v[:, x] = c[x] + 1.9 * np.exp(-((y - 4) / 2.4) ** 2) + 1.2 * np.exp(-((y - 11) / 1.6) ** 2); A[:, x] = 95 + v[:, x] * 21 - 62 * tr[x] * (np.abs(y - 8) < 3)
        im = np.array(out(v, R)); im[..., 3] = np.clip(A, 46, 232); fr.append(im)
    return Image.fromarray(np.vstack(fr))
def rideau(rs, R):
    """Lumière d'aurore : des plis verticaux presque transparents, qui glissent ; seize images."""
    p = rs.rand(4) * 6.28; fr = []; X = np.arange(N)
    for f_ in range(16):
        t = f_ * 2 * np.pi / 16; k = .5 + .5 * np.sin(X * 2 * np.pi / 16 + p[0] + t); q = .5 + .5 * np.sin(X * 6 * np.pi / 16 + p[1] - t); r = .5 + .5 * np.sin(X * 10 * np.pi / 16 + p[2] + 2 * t); c = .45 * k + .35 * q + .20 * r
        v = np.repeat((3.6 + 3.4 * c)[None], N, 0); im = np.array(out(v, R)); im[..., 3] = np.repeat((26 + 118 * c ** 1.7)[None], N, 0); fr.append(im)
    return Image.fromarray(np.vstack(fr))
def pellicule(rs, R):
    """Paroi de bulle de savon : presque rien, et des irisations qui passent."""
    n = vn(rs, 2, 1.) + vn(rs, 4, .35); Y, X = np.mgrid[0:N, 0:N]; q = (n * 1.4 + (X + Y) / 16) % 1; v = 5 + np.sin(n * 9) * 1.2; im = np.array(out(v, R)).astype(float); h = np.stack([np.sin(q * 6.28 + k) for k in (0, 2.1, 4.2)], -1) * 42; im[..., :3] = np.clip(im[..., :3] + h, 0, 255); im[..., 3] = 22 + 46 * np.exp(-((q - .5) / .10) ** 2) + 20 * np.exp(-((q - .16) / .05) ** 2); return Image.fromarray(im.astype(np.uint8))
def prisme(rs, R):
    Y, X = np.mgrid[0:N, 0:N]; f = np.array([5., 3., 1.8, 3.8])[X // 4]; return out(f + (1 - Y / 15) * 2.4 - .9 + (X % 4 == 0) * 1.1 - (X % 4 == 3) * .7 + vn(rs, 8, .5), R)
def chapelet(rs, R):
    """Fil qui pend, perlé."""
    v = np.zeros((N, N)); A = np.zeros((N, N), bool); T_ = [7, 7, 8, 8, 8, 7, 7, 7, 8, 8, 9, 9, 8, 8, 7, 7]
    for y in range(N): v[y, T_[y]] = 2.4 + (y % 3 == 0); A[y, T_[y]] = True
    for y0, s, r in ((1, 1, 1), (5, -1, 1), (9, 1, 1), (13, -1, 1)):
        x0 = T_[y0] + s * 3
        for j in range(1, 3): v[y0, T_[y0] + s * j] = 3.; A[y0, T_[y0] + s * j] = True
        for dy in range(-1, 2):
            for dx in range(-1, 2):
                if abs(dx) + abs(dy) < 2: v[(y0 + dy) % N, x0 + dx] = 7 if dx == dy == 0 else 5.6 - dy * .5; A[(y0 + dy) % N, x0 + dx] = True
    return out(v, R, A)
def make(recipe, c1, c2, seed): return globals()[recipe](np.random.RandomState(abs(hash_(seed)) % (2 ** 31)), ramp(c1, c2))
def hash_(s):
    import hashlib; return int(hashlib.md5(s.encode()).hexdigest(), 16)
if __name__ == "__main__":
    import sys
    import donnees2; from donnees import W
    B = [(w["planete"], b) for w in W for b in w["blocs"]]; S = 72; B = [q for q in B if len(sys.argv) < 2 or q[1][2] in sys.argv[1].split(',')]; c = Image.new("RGB", (S * 15, S * (len(B) // 15 + 1)), (40, 44, 52))
    for i, (p, b) in enumerate(B): im = make(b[2], b[3], b[4], b[0]).crop((0, 0, 16, 16)).resize((64, 64), 0); c.paste(im, (i % 15 * S + 4, i // 15 * S + 4), im)
    c.save("/tmp/z.png")
