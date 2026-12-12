"""Atlas des machines géantes (256×256, cellules de 32 px = 2 unités UV). Mêmes cases que l'ancien atlas pour les
noms historiques, nouvelles cases à partir de la ligne 3. Peinture : biseaux, occlusion des bords, usure, rivets."""
import math, random
import numpy as np
from PIL import Image

rnd = random.Random(7)
nrnd = np.random.default_rng(7)
A = np.zeros((256, 256, 4), np.uint8); A[..., 3] = 255
CELLS = {}

def H(h): return np.array([int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16)], float)

def put(name, i, j, img):
    CELLS[name] = [2 * i, 2 * j, 2 * i + 2, 2 * j + 2]
    A[j * 32:(j + 1) * 32, i * 32:(i + 1) * 32, :3] = np.clip(img, 0, 255).astype(np.uint8)

def base(col, noise=0.035, streak=0.03):
    c = np.ones((32, 32, 1)) * H(col)
    n = 1 + nrnd.normal(0, noise, (32, 32, 1))
    s = 1 + (nrnd.normal(0, streak, (1, 32, 1)) if streak else 0)  # brossé vertical
    return c * n * s

def bevel(img, hi=1.22, lo=0.62, w=1):
    img[:w, :] *= hi; img[:, :w] *= hi * 0.96
    img[-w:, :] *= lo; img[:, -w:] *= lo * 1.04
    return img

def edge_ao(img, k=0.18, r=5):
    y, x = np.mgrid[0:32, 0:32]
    d = np.minimum(np.minimum(x, 31 - x), np.minimum(y, 31 - y))
    img *= (1 - k * np.clip((r - d) / r, 0, 1) ** 2)[..., None]
    return img

def rivets(img, pts, col_hi=1.45, col_lo=0.55):
    for (x, y) in pts:
        img[y, x] *= col_hi; img[y + 1, x + 1] *= col_lo; img[y, x + 1] *= 1.1
    return img

def wear(img, n=18, amt=1.25):
    for _ in range(n):
        x, y = rnd.randrange(32), rnd.randrange(32)
        if min(x, y, 31 - x, 31 - y) < 4 or rnd.random() < .3: img[y, x] *= amt
    return img

def plate(col, riv=True, ao=True):
    i = base(col); i = bevel(i)
    if ao: i = edge_ao(i, 0.10, 4)
    if riv: i = rivets(i, [(3, 3), (27, 3), (3, 27), (27, 27)])
    return wear(i)

def panel(col, inner=0.9):
    """Panneau encastré : cadre de 3 px, fond en retrait (ombre en haut à gauche), vis aux coins."""
    i = base(col)
    i[4:28, 4:28] *= inner
    i[4, 4:28] *= 0.62; i[4:28, 4] *= 0.7          # ombre portée dans le creux
    i[27, 4:28] *= 1.25; i[4:28, 27] *= 1.15      # arête éclairée
    i = bevel(i)
    i = rivets(i, [(1, 1), (29, 1), (1, 29), (29, 29)])
    return wear(i, 24)

def stripes(c1, c2, period=8, diag=True):
    y, x = np.mgrid[0:32, 0:32]
    m = (((x + y) if diag else x) // (period // 2)) % 2 == 0
    i = np.where(m[..., None], H(c1), H(c2)) * (1 + nrnd.normal(0, .04, (32, 32, 1)))
    return wear(bevel(i, 1.1, .75), 30, 0.7)

# ---------------------------------------------------------------- cases historiques
put('hull', 0, 0, panel('#6f7880'))
put('dark', 1, 0, plate('#353c43'))
def grille():
    i = plate('#4b535a', riv=False)
    for y in range(4, 28, 4): i[y:y + 2, 3:29] = H('#16191c') * 1.0; i[y + 2, 3:29] *= 1.3
    return i
put('grille', 2, 0, grille())
put('hazard', 3, 0, stripes('#e2b52a', '#1c1f22', 12))
def copper():
    i = base('#b8723f', .03, 0)
    y = np.arange(32)[:, None, None]
    i *= 1 + 0.28 * np.cos((y % 8) / 8 * 2 * math.pi)
    return wear(i, 20, 0.8)
put('copper', 4, 0, copper())
put('glow', 5, 0, np.ones((32, 32, 3)) * np.array([235, 252, 255]) * (1 - 0.14 * np.abs(np.arange(32) - 15.5)[:, None, None] / 16))
y, x = np.mgrid[0:32, 0:32]
put('plasma', 6, 0, (np.ones((32, 32, 3)) * 255 * (.80 + .2 * np.sin(x * .7 + y * .3) * np.cos(y * .5))[..., None]))
def screen():
    i = np.ones((32, 32, 3)) * H('#0a171d')
    i[:2] = i[-2:] = H('#1b2126'); i[:, :2] = i[:, -2:] = H('#1b2126')
    for r in range(4, 28, 4):
        w = 6 + (r * 7) % 18
        i[r, 4:4 + w] = H('#62e6f2')
    i[22:28, 20:28] = H('#1f5a62'); i[24:26, 21:21 + 5] = H('#f5a83a')
    i[2:4, 2:30] *= 1.6
    return i
put('screen', 7, 0, screen())
def ribs():
    i = base('#7b848c', .03, 0)
    xx = np.arange(32)[None, :, None]
    i *= np.where(xx % 8 == 0, 1.35, np.where(xx % 8 == 7, .62, np.where(xx % 8 == 6, .82, 1)))
    return wear(bevel(i, 1.1, .8), 14)
put('ribs', 0, 1, ribs())
put('water', 1, 1, np.ones((32, 32, 3)) * H('#3a7fc2') * (.88 + .16 * np.sin(x * .4 + y * .25))[..., None])
def battery():
    i = np.ones((32, 32, 3)) * H('#3a424a') * (1 + nrnd.normal(0, .03, (32, 32, 1)))
    i[:, ::16] = H('#1a1f23'); i[:, 15::16] = H('#20262b'); i[0] = H('#20262b'); i[31] = H('#15191c')
    i[1:3] *= 1.25
    for c in range(2):
        i[25:28, c * 16 + 2:c * 16 + 13] = H('#9ef27a'); i[25:28, c * 16 + 10:c * 16 + 13] = H('#2b3a2f')
        i[6:10, c * 16 + 3:c * 16 + 7] = H('#d9dee2'); i[6:10, c * 16 + 9:c * 16 + 13] = H('#c8423a')
    return i
put('battery', 2, 1, battery())
def label():
    i = plate('#6f7880', riv=False)
    i[9:23, 2:30] = H('#e9ecee'); i[9, 2:30] *= .7
    for k in range(4, 27, 3): i[13:15, k:k + 2] = H('#1e2124')
    i[17:19, 4:20] = H('#1e2124')
    return i
put('label', 3, 1, label())
def fan():
    dx, dy = x - 15.5, y - 15.5; r = np.hypot(dx, dy); a = np.arctan2(dy, dx)
    i = np.where((np.sin(a * 5 + r * .28) > .1)[..., None], H('#b9c1c7') * (0.75 + 0.25 * r[..., None] / 16), H('#1c2125'))
    i = np.where((r < 4)[..., None], H('#9aa3aa'), i); i = np.where((r > 15)[..., None], H('#2a3036'), i)
    return i
put('fan', 4, 1, fan())
put('crystal', 5, 1, np.ones((32, 32, 3)) * H('#b14dff') * (.7 + .5 * ((x * 3 + y * 5) % 11) / 11)[..., None])
put('coil', 6, 1, np.ones((32, 32, 3)) * H('#b86a35') * np.where((y % 3 == 0)[..., None], 1.38, np.where((y % 3 == 2)[..., None], .7, 1)))
put('white', 7, 1, panel('#d6dbdf', .95))
def grate():
    i = np.where(((x % 6 < 2) | (y % 6 < 2))[..., None], H('#2c3238'), H('#0b0e10'))
    i = i * np.where(((x % 6 == 0) | (y % 6 == 0))[..., None], 1.35, 1)
    return i
put('grate', 0, 2, grate())
put('glass', 1, 2, np.where((((x + y) % 23 == 0) | ((x + y) % 23 == 1))[..., None], np.array([230, 250, 255]), np.array([140, 200, 224]) * (0.9 + 0.1 * y[..., None] / 31)))
put('stack', 2, 2, np.where((y % 4 < 2)[..., None], H('#2f3a40'), H('#8a979e')) * (1 + nrnd.normal(0, .03, (32, 32, 1))))
def flange():
    r = np.hypot(x - 15.5, y - 15.5); a = (np.degrees(np.arctan2(y - 15.5, x - 15.5)) + 360) % 45
    i = np.ones((32, 32, 3)) * H('#5d666d')
    i = np.where((r < 14)[..., None], np.where((a > 8)[..., None], H('#8e979e'), H('#cfd5d9')), i)
    i = np.where((r < 10)[..., None], H('#d8dde0'), i); i = np.where((r < 7)[..., None], H('#14181b'), i)
    return i
put('flange', 3, 2, flange())
put('rubber', 4, 2, base('#1b1e21', .05, 0))
put('violet', 5, 2, np.ones((32, 32, 3)) * np.array([240, 220, 255]) * (.85 + .15 * np.sin(y * .5))[..., None])
put('steel', 6, 2, plate('#8f989f', riv=False))
def led():
    i = plate('#262c31', riv=False)
    for cx in range(2, 30, 8):
        for cy in range(2, 30, 8):
            col = H('#43d9a8') if ((cx // 8 + cy // 8) % 3) else H('#f5a83a')
            i[cy:cy + 2, cx:cx + 2] = col
    return i
put('panel_led', 7, 2, led())

# ---------------------------------------------------------------- nouvelles cases
put('panel', 0, 3, panel('#7a838b'))
put('panel_dark', 1, 3, panel('#3b4249', .88))
put('panel_white', 2, 3, panel('#d9dee2', .94))
def vent():
    i = plate('#50585f', riv=True)
    for yy in range(6, 27, 3):
        i[yy, 5:27] = H('#101316'); i[yy + 1, 5:27] *= 1.35
    return i
put('vent', 3, 3, vent())
def pipe():
    i = base('#8b959c', .02, 0)
    xx = np.arange(32)[None, :, None]
    i *= 0.62 + 0.62 * np.sin(np.clip(xx / 31, 0, 1) * math.pi) ** 0.7
    return wear(i, 10)
put('pipe', 4, 3, pipe())
put('orange', 5, 3, panel('#d0661f', .93))
put('blue', 6, 3, panel('#2f6fb3', .93))
put('green', 7, 3, panel('#4d7a3a', .93))
put('rail_y', 0, 4, stripes('#e9bf2c', '#e9bf2c', 8) * 1.0)
def ladder():
    i = np.zeros((32, 32, 3)) + H('#2a2f34')
    i[:, 2:6] = H('#b9b03a'); i[:, 26:30] = H('#b9b03a'); i[:, 2] *= 1.3; i[:, 5] *= .7; i[:, 26] *= 1.3; i[:, 29] *= .7
    for yy in range(3, 32, 8): i[yy:yy + 3, 6:26] = H('#9a9fa4'); i[yy, 6:26] *= 1.3; i[yy + 2, 6:26] *= .65
    return i
put('ladder', 1, 4, ladder())
def bolts():
    i = plate('#596168', riv=False)
    for xx in range(4, 30, 8): i = rivets(i, [(xx, 6), (xx, 24)])
    i[14:18] *= .8
    return i
put('bolts', 2, 4, bolts())
def cable():
    i = base('#24282c', .04, 0)
    for k, col in enumerate(('#c8423a', '#2f6fb3', '#e2b52a', '#3fa860')):
        i[:, 4 + k * 7:8 + k * 7] = H(col) * (0.75 + 0.35 * np.sin(np.linspace(0, math.pi, 4)))[None, :, None]
    return i
put('cable', 3, 4, cable())
put('amber', 4, 4, np.ones((32, 32, 3)) * np.array([255, 190, 80]) * (0.85 + 0.15 * np.cos(np.hypot(x - 15.5, y - 15.5) / 6))[..., None])
def gauge():
    i = plate('#3b4249', riv=True)
    r = np.hypot(x - 15.5, y - 15.5)
    i = np.where((r < 11)[..., None], H('#e9ecee'), i); i = np.where(((r < 12) & (r >= 11))[..., None], H('#1b1e21'), i)
    for a in np.linspace(-2.3, 2.3, 9):
        px, py = int(15.5 + 9 * math.cos(a - math.pi / 2)), int(15.5 + 9 * math.sin(a - math.pi / 2))
        i[py, px] = H('#1b1e21')
    for t in range(8): i[int(15.5 - t * .6), int(15.5 + t * .8)] = H('#c8423a')
    return i
put('gauge', 5, 4, gauge())
_mm = ((x + y) % 4 == 0) | ((x - y) % 4 == 0) | (x < 1) | (y < 1) | (x > 30) | (y > 30)
put('mesh', 6, 4, np.where(_mm[..., None], H('#7a838b'), H('#14181b')))
A[4 * 32:5 * 32, 6 * 32:7 * 32, 3] = np.where(_mm, 255, 0).astype(np.uint8)   # grillage ajouré (rendu « cutout »)
put('rust', 7, 4, wear(plate('#7a5a45'), 60, 0.75))
put('red', 0, 5, panel('#a8352d', .92))
put('teal', 1, 5, panel('#2f8f8a', .92))
def warn_label():
    i = plate('#e2b52a', riv=False)
    i[6:26, 6:26] = H('#1c1f22')
    for k in range(10): i[8 + k * 2 // 1 if 8 + k * 2 < 24 else 23, 15 - k // 2:17 + k // 2] = H('#e2b52a')
    i[12:19, 15:17] = H('#1c1f22'); i[21:23, 15:17] = H('#1c1f22')
    return i
put('warn_label', 2, 5, warn_label())
def tank_rib():
    i = base('#d4d9dd', .025, 0)
    yy = np.arange(32)[:, None, None]
    i *= np.where(yy % 16 < 2, 0.8, 1) * np.where(yy % 16 == 2, 1.15, 1)
    return wear(i, 10, 0.85)
put('tank_rib', 3, 5, tank_rib())
def screen2():
    i = np.ones((32, 32, 3)) * H('#06141a')
    i[:2] = i[-2:] = H('#2a3036'); i[:, :2] = i[:, -2:] = H('#2a3036')
    pts = [int(16 + 8 * math.sin(k * .45) + 3 * math.sin(k * 1.3)) for k in range(4, 28)]
    for k, p in enumerate(pts): i[p, 4 + k] = H('#7cf29a'); i[p + 1, 4 + k] = H('#2e7a45')
    i[4:6, 4:14] = H('#62e6f2'); i[26:28, 4:28] = H('#16343c')
    return i
put('screen2', 4, 5, screen2())
put('chrome', 5, 5, base('#c4ccd2', .02, .05) * (0.8 + 0.4 * (y[..., None] / 31) ** 0.5)[::-1])
put('black', 6, 5, base('#121518', .03, 0))
def diamond():
    i = base('#6a737a', .03, 0)
    m = (((x + 2 * y) % 8 == 0) & (y % 4 < 2)) | (((x - 2 * y) % 8 == 4) & (y % 4 >= 2))
    i[m] *= 1.45
    return bevel(i, 1.1, .8)
put('diamond', 7, 5, diamond())

def save(path):
    Image.fromarray(A).save(path)
