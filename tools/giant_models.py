"""Modèles en boîtes des machines géantes + atlas de textures (256x256, 16 unités UV)."""
import json, math, os, random
from PIL import Image
OUT = '/home/claude/rebirthmod/src/main/resources/assets/rebirth'
os.makedirs(OUT + '/giant', exist_ok=True); os.makedirs(OUT + '/textures/giant', exist_ok=True)
rnd = random.Random(3)

# ------------------------------------------------------------------ atlas : cellules de 32x32 px (2 unités UV)
AT = Image.new('RGBA', (256, 256), (0, 0, 0, 255)); P = AT.load()
def H(h): return (int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16), 255)
def sh(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)
CELLS = {}
def cell(name, i, j, fn):
    CELLS[name] = [2 * i, 2 * j, 2 * i + 2, 2 * j + 2]
    for x in range(32):
        for y in range(32): P[i * 32 + x, j * 32 + y] = fn(x, y)
def plate(base, seam=True, riv=True):
    def f(x, y):
        c = sh(base, 1 + rnd.uniform(-.03, .03))
        if seam and (x in (0,) or y in (0,)): c = sh(base, 1.22)
        if seam and (x == 31 or y == 31): c = sh(base, .62)
        if riv and (x, y) in ((3, 3), (28, 3), (3, 28), (28, 28)): c = sh(base, 1.5)
        return c
    return f
cell('hull', 0, 0, plate(H('#6c757d')))
cell('dark', 1, 0, plate(H('#353c43')))
cell('grille', 2, 0, lambda x, y: sh(H('#2a3036'), .55) if (y % 4 in (1, 2) and 2 < x < 29 and 2 < y < 29) else plate(H('#4d555c'), True, False)(x, y))
cell('hazard', 3, 0, lambda x, y: H('#e8c234') if ((x + y) // 6) % 2 == 0 else H('#1e2124'))
cell('copper', 4, 0, lambda x, y: sh(H('#c07a45'), 1.25 if y % 8 < 2 else .85 if y % 8 > 5 else 1))
cell('glow', 5, 0, lambda x, y: sh((235, 252, 255, 255), 1 - 0.12 * abs(y - 15.5) / 16))
cell('plasma', 6, 0, lambda x, y: sh((255, 250, 255, 255), .82 + .18 * math.sin(x * .7 + y * .3) * math.cos(y * .5)))
def screen(x, y):
    if x < 2 or y < 2 or x > 29 or y > 29: return H('#1b2126')
    if y % 5 == 0 and x < 8 + (y * 7) % 18: return H('#62e6f2')
    return H('#0b1a20')
cell('screen', 7, 0, screen)
cell('ribs', 0, 1, lambda x, y: sh(H('#7b848c'), 1.3 if x % 8 == 0 else .7 if x % 8 == 7 else 1))
cell('water', 1, 1, lambda x, y: sh(H('#3a7fc2'), .9 + .15 * math.sin(x * .4 + y * .2)))
def batt(x, y):
    if x % 16 in (0, 15) or y in (0, 31): return H('#20262b')
    if 26 < y < 29: return H('#9ef27a') if x % 16 < 13 else H('#20262b')
    return sh(H('#3a424a'), 1 + (0.15 if y < 3 else 0))
cell('battery', 2, 1, batt)
cell('label', 3, 1, lambda x, y: H('#e9ecee') if 2 < x < 29 and 9 < y < 22 else (H('#1e2124') if 3 < x < 28 and 13 < y < 15 else plate(H('#6c757d'), False, False)(x, y)))
def fan(x, y):
    dx, dy = x - 15.5, y - 15.5; r = math.hypot(dx, dy); a = math.atan2(dy, dx)
    if r > 15: return H('#2a3036')
    if r < 4: return H('#9aa3aa')
    return H('#b9c1c7') if (math.sin(a * 5 + r * .25) > .15) else H('#1c2125')
cell('fan', 4, 1, fan)
cell('crystal', 5, 1, lambda x, y: sh(H('#b14dff'), .7 + .5 * ((x * 3 + y * 5) % 11) / 11))
cell('coil', 6, 1, lambda x, y: sh(H('#b86a35'), 1.35 if y % 3 == 0 else .8))
cell('white', 7, 1, plate(H('#d9dee2')))
cell('grate', 0, 2, lambda x, y: H('#262b30') if (x % 6 < 2 or y % 6 < 2) else H('#0d1013'))
cell('glass', 1, 2, lambda x, y: (150, 210, 230, 255) if (x + y) % 23 else (230, 250, 255, 255))
cell('stack', 2, 2, lambda x, y: H('#2f3a40') if y % 4 < 2 else H('#8a979e'))
def flange(x, y):
    r = math.hypot(x - 15.5, y - 15.5)
    if r < 7: return H('#14181b')
    if r < 10: return H('#d8dde0')
    if r < 14: return H('#8e979e') if int(math.degrees(math.atan2(y - 15.5, x - 15.5)) + 360) % 45 > 8 else H('#cfd5d9')
    return H('#5d666d')
cell('flange', 3, 2, flange)
cell('rubber', 4, 2, lambda x, y: sh(H('#1b1e21'), 1 + rnd.uniform(-.05, .05)))
cell('violet', 5, 2, lambda x, y: sh((240, 220, 255, 255), .85 + .15 * math.sin(y * .5)))
cell('steel', 6, 2, plate(H('#8f989f'), False, False))
cell('panel_led', 7, 2, lambda x, y: (H('#43d9a8') if (x % 8 in (2, 3) and y % 8 in (2, 3) and (x // 8 + y // 8) % 3) else H('#f5a83a') if (x % 8 in (2, 3) and y % 8 in (2, 3)) else H('#262c31')))
AT.save(OUT + '/textures/giant/atlas.png')

# ------------------------------------------------------------------ éléments
class M:
    def __init__(s): s.el = []; s.groups = {}
    def box(s, f, t, c, tile=16, glow=False, group=None, color=None, faces=None, rot=None):
        faces = faces or ['north', 'south', 'east', 'west', 'up', 'down']
        e = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": {k: CELLS[c] for k in faces}}
        if tile: e["tile"] = tile
        if glow: e["glow"] = True
        if group: e["group"] = group
        if color: e["color"] = color
        if rot: e["rot"] = rot
        s.el.append(e); return e
    def cbox(s, cx, cy, cz, sx, sy, sz, c, **k): return s.box([cx - sx / 2, cy - sy / 2, cz - sz / 2], [cx + sx / 2, cy + sy / 2, cz + sz / 2], c, **k)
    def ring(s, center, r, thick, width, axis, n, c, offset=0, seg=None, **k):
        cx, cy, cz = center; seg = seg or 2 * math.pi * r / n * 1.08
        for i in range(n):
            ang = offset + i * 360 / n
            if axis == 'z': e = s.cbox(cx, cy + r, cz, seg, thick, width, c, **k)
            elif axis == 'x': e = s.cbox(cx, cy + r, cz, width, thick, seg, c, **k)
            else: e = s.cbox(cx, cy, cz + r, seg, width, thick, c, **k)
            e["rot"] = {"axis": axis, "angle": ang, "origin": [cx, cy, cz]}
    def cyl(s, center, r, length, axis, c, n=8, **k):
        """Prisme à n côtés approché par n/2 boîtes tournées."""
        cx, cy, cz = center; side = 2 * r * math.tan(math.pi / n)
        for i in range(n // 2):
            if axis == 'y': e = s.cbox(cx, cy, cz, side, length, 2 * r, c, **k)
            elif axis == 'z': e = s.cbox(cx, cy, cz, side, 2 * r, length, c, **k)
            else: e = s.cbox(cx, cy, cz, length, 2 * r, side, c, **k)
            e["rot"] = {"axis": axis, "angle": i * 360 / n, "origin": [cx, cy, cz]}
    def port(s, x, y, z, side, color):
        """Raccord sur une face : side = west/east/up/north/south ; (x,y,z) centre de la face du bloc."""
        if side in ('west', 'east'):
            sx = -1 if side == 'west' else 1
            s.cbox(x + sx * 1, y, z, 3, 12, 12, 'flange', tile=0, faces=[side, 'north', 'south', 'up', 'down'], color=color)
            s.cbox(x + sx * 2.5, y, z, 1, 8, 8, 'dark', tile=0)
        elif side == 'up':
            s.cbox(x, y + 1, z, 12, 3, 12, 'flange', tile=0, faces=['up', 'north', 'south', 'east', 'west'], color=color)
        else:
            sz = -1 if side == 'north' else 1
            s.cbox(x, y, z + sz, 12, 12, 3, 'flange', tile=0, faces=[side, 'east', 'west', 'up', 'down'], color=color)
    def save(s, name):
        json.dump({"texture": "rebirth:textures/giant/atlas.png", "elements": s.el, "groups": s.groups}, open(f'{OUT}/giant/{name}.json', 'w'), separators=(',', ':'))
        print(name, len(s.el), 'éléments')

O2, H2C, WAT, N2 = [0.55, 0.75, 1.0], [1.0, 0.55, 0.5], [0.45, 0.7, 1.0], [0.75, 0.75, 0.8]
def foot(w, d):
    return (-(w - 1) // 2 * 16 - 8, (w // 2) * 16 + 8, -(d - 1) * 16 - 8, 8)

# ------------------------------------------------------------------ réacteur à fusion 5x5x5
m = M(); x0, x1, z0, z1 = foot(5, 5); cz = (z0 + z1) / 2; cy = 42
m.box([x0, 0, z0], [x1, 8, z1], 'dark')
m.box([x0 + 2, 8, z0 + 2], [x1 - 2, 10, z1 - 2], 'grate', faces=['up'])
for xx in (x0, x1 - 8):
    for zz in (z0, z1 - 8):
        m.box([xx, 8, zz], [xx + 8, 72, zz + 8], 'ribs'); m.box([xx + 1, 30, zz + 1], [xx + 7, 34, zz + 7], 'hazard', tile=8)
m.box([x0, 72, z0], [x1, 80, z1], 'hull'); m.box([x0 + 12, 80, z0 + 12], [x1 - 12, 82, z1 - 12], 'grille')
m.ring((0, cy, cz), 27, 9, 22, 'z', 16, 'ribs', tile=8)                 # chambre torique
for k in range(8): m.ring((0, cy, cz), 27, 13, 26, 'z', 1, 'coil', offset=k * 45 + 11.25, seg=9, tile=8)   # bobines
m.ring((0, cy, cz), 19, 3, 8, 'z', 16, 'plasma', glow=True, group='plasma', tile=0, color=[0.75, 0.9, 1.0])
m.groups['plasma'] = {"pivot": [0, cy, cz], "axis": "z", "speed": 2.0}
m.cyl((0, cy, cz), 9, 30, 'z', 'dark', n=8)                               # solénoïde central
m.cbox(0, cy, cz + 15.5, 10, 10, 1, 'glow', glow=True, tile=0, color=[0.6, 0.95, 1.0], faces=['south'])
for s in (-1, 1):
    m.box([s * 27 - 4, 10, cz - 4], [s * 27 + 4, cy - 20, cz + 4], 'steel')            # supports
    xs = x0 if s < 0 else x1
    m.box([min(xs, s * 31), 4, cz - 3], [max(xs, s * 31), 10, cz + 3], 'copper')         # alimentation H₂
    m.port(xs, 8, cz, 'west' if s < 0 else 'east', H2C)
m.box([-14, 8, z1 - 6], [14, 24, z1], 'dark'); m.box([-12, 18, z1 - 0.2], [12, 23, z1], 'screen', tile=0, faces=['south'])
m.box([-12, 10, z1 - 0.2], [12, 16, z1], 'panel_led', tile=0, faces=['south'], glow=True)
m.box([-20, 64, z1 - 2], [20, 70, z1], 'label', tile=0, faces=['south'])
m.save('fusion_reactor')

# ------------------------------------------------------------------ pile à combustible 3x3x2
m = M(); x0, x1, z0, z1 = foot(3, 2); cz = (z0 + z1) / 2
m.box([x0, 0, z0], [x1, 4, z1], 'dark')
m.box([x0 + 2, 4, z0 + 2], [x0 + 6, 40, z1 - 2], 'hull'); m.box([x1 - 6, 4, z0 + 2], [x1 - 2, 40, z1 - 2], 'hull')
m.box([x0 + 6, 8, z0 + 4], [x1 - 6, 36, z1 - 4], 'stack', tile=8)
for yy in (10, 34):
    for zz in (z0 + 5, z1 - 5): m.cbox(0, yy, zz, 44, 2, 2, 'steel', tile=0)
m.box([x0, 40, z0], [x1, 48, z1], 'hull'); m.box([-10, 42, z1 - 0.2], [10, 46, z1], 'panel_led', glow=True, tile=0, faces=['south'])
m.port(x0, 8, cz - 0, 'west', H2C); m.port(x1, 8, cz, 'east', O2)
m.box([x0 + 1, 2, z1 - 1], [x1 - 1, 6, z1], 'hazard', tile=8, faces=['south'])
m.save('fuel_cell')

# ------------------------------------------------------------------ banc de batteries 3x3x2
m = M(); x0, x1, z0, z1 = foot(3, 2)
m.box([x0, 0, z0], [x1, 48, z1 - 2], 'dark')
for c in range(3):
    for r in range(4):
        xa = x0 + 2 + c * 15; ya = 3 + r * 11
        m.box([xa, ya, z1 - 3], [xa + 14, ya + 10, z1 - 1], 'battery', tile=0)
        m.box([xa + 1, ya + 1, z1 - 1], [xa + 13, ya + 2, z1 - 0.6], 'glow', glow=True, tile=0, color=[0.5, 1.0, 0.6], faces=['south'])
m.box([x0, 46, z0], [x1, 48, z1], 'grille', faces=['up']); m.box([x0 - 1, 0, z1 - 4], [x0 + 1, 48, z1], 'steel'); m.box([x1 - 1, 0, z1 - 4], [x1 + 1, 48, z1], 'steel')
m.save('battery_bank')

# ------------------------------------------------------------------ électrolyseur industriel 3x4x3
m = M(); x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2
m.box([x0, 0, z0], [x1, 6, z1], 'dark')
m.cyl((-14, 34, cz - 6), 9, 52, 'y', 'white', n=8, tile=16)               # réservoir O₂
m.cyl((14, 30, cz - 6), 9, 44, 'y', 'white', n=8, tile=16)                # réservoir H₂
m.cbox(-14, 61, cz - 6, 14, 2, 14, 'steel', tile=0); m.cbox(14, 53, cz - 6, 14, 2, 14, 'steel', tile=0)
for y in (20, 44): m.cbox(-14, y, cz - 6, 19, 2, 19, 'ribs', tile=0)
m.cbox(-14, 40, cz + 3.6, 6, 6, 0.5, 'label', tile=0, color=O2, faces=['south']); m.cbox(14, 34, cz + 3.6, 6, 6, 0.5, 'label', tile=0, color=H2C, faces=['south'])
m.box([-8, 6, z1 - 18], [8, 34, z1 - 2], 'stack', tile=8)                 # cellules d'électrolyse
m.box([-6, 10, z1 - 2], [6, 30, z1 - 1], 'glow', glow=True, tile=0, color=[0.5, 0.75, 1.0], faces=['south'])
m.cbox(0, 40, z1 - 10, 6, 12, 6, 'steel', tile=0)
m.cbox(0, 47, z1 - 10, 14, 2, 14, 'fan', tile=0, group='pump', faces=['up', 'down'])
m.groups['pump'] = {"pivot": [0, 47, z1 - 10], "axis": "y", "speed": 3.0}
m.box([-3, 34, z0 + 18], [3, 62, z0 + 24], 'copper')                       # colonne O₂ vers le haut
m.port(0, 64, cz, 'up', O2); m.box([-4, 58, cz - 4], [4, 64, cz + 4], 'copper')
m.port(x0, 8, cz, 'west', WAT); m.box([x0, 4, cz - 3], [-12, 10, cz + 3], 'copper', color=WAT)
m.port(x1, 8, cz, 'east', H2C); m.box([12, 4, cz - 3], [x1, 10, cz + 3], 'copper', color=H2C)
m.box([x0 + 2, 6, z1 - 4], [-10, 22, z1], 'dark'); m.box([x0 + 3, 12, z1 - 0.2], [-11, 20, z1], 'screen', tile=0, faces=['south'])
m.save('industrial_electrolyzer')

# ------------------------------------------------------------------ recycleur atmosphérique 3x3x3
m = M(); x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2
m.box([x0, 0, z0], [x1, 40, z1], 'hull')
m.box([x0 + 4, 40, z0 + 4], [x1 - 4, 44, z1 - 4], 'dark')
m.cbox(0, 45, cz, 30, 1, 30, 'fan', tile=0, group='fan', faces=['up'])
m.groups['fan'] = {"pivot": [0, 45, cz], "axis": "y", "speed": 4.0}
m.box([-16, 46, cz - 16], [16, 47, cz + 16], 'grate', tile=0, faces=['up'], color=[1, 1, 1])
for k in range(5):
    m.box([x0 + 4 + k * 8, 6, z1 - 1], [x0 + 8 + k * 8, 34, z1 + 0.5], 'glow', glow=True, tile=0, color=[1.0, 0.6, 0.3])   # tubes catalytiques
    m.box([x0 + 3 + k * 8, 4, z1 - 1.5], [x0 + 9 + k * 8, 6, z1 + 1], 'steel', tile=0); m.box([x0 + 3 + k * 8, 34, z1 - 1.5], [x0 + 9 + k * 8, 36, z1 + 1], 'steel', tile=0)
m.box([x0, 36, z1 - 2], [x1, 40, z1], 'hazard', tile=8, faces=['south'])
m.port(x1, 8, cz, 'east', H2C); m.port(x0, 8, cz, 'west', WAT); m.port(0, 8, z0, 'north', N2)
m.box([x0 - 0.5, 18, cz - 10], [x0, 30, cz + 10], 'grille', tile=0, faces=['west'])
m.save('atmo_recycler')

# ------------------------------------------------------------------ climatisation 3x3x2
m = M(); x0, x1, z0, z1 = foot(3, 2); cz = (z0 + z1) / 2
m.box([x0, 0, z0], [x1, 46, z1 - 1], 'hull')
for xc in (-12, 12):
    m.cbox(xc, 24, z1 - 1, 22, 22, 1, 'dark', tile=0)
    m.cbox(xc, 24, z1 - 0.2, 20, 20, 0.4, 'fan', tile=0, group='f' + str(xc), faces=['south'])
    m.groups['f' + str(xc)] = {"pivot": [xc, 24, z1], "axis": "z", "speed": -5.0 if xc < 0 else 5.0}
    m.cbox(xc, 24, z1 + 0.3, 22, 22, 0.2, 'grate', tile=0, faces=['south'], color=[0.9, 0.9, 0.9])
m.box([x0, 2, z1 - 1], [x1, 8, z1], 'panel_led', tile=0, faces=['south'], glow=True)
m.box([x0, 46, z0], [x1, 48, z1], 'grille'); m.port(0, 48, cz, 'up', [0.8, 0.95, 1.0])
m.box([x0 - 1, 10, z0 + 2], [x0, 40, z1 - 4], 'copper', tile=8)
m.save('hvac')

# ------------------------------------------------------------------ réservoir d'eau 3x4x3
m = M(); x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2
m.box([x0, 0, z0], [x1, 4, z1], 'dark')
m.cyl((0, 34, cz), 22, 56, 'y', 'hull', n=8)
for y in (12, 34, 56): m.cyl((0, y, cz), 23, 3, 'y', 'ribs', n=8, tile=0)
m.box([-4, 8, cz + 21.5], [4, 58, cz + 22.3], 'glass', tile=0, faces=['south'])
m.box([-3, 8, cz + 22.3], [3, 40, cz + 22.5], 'water', tile=0, faces=['south'], glow=True, color=[0.6, 0.85, 1.0])
m.cyl((0, 62, cz), 12, 4, 'y', 'steel', n=8, tile=0); m.cbox(0, 64.5, cz, 6, 1, 6, 'flange', tile=0, faces=['up'])
m.port(x0, 8, cz, 'west', WAT); m.port(x1, 8, cz, 'east', WAT)
m.save('water_tank')

# ------------------------------------------------------------------ moteur de saut 7x7x12
m = M(); x0, x1, z0, z1 = foot(7, 12); cy = 58; L = z1 - z0
m.box([x0, 0, z0], [x1, 10, z1], 'dark'); m.box([x0 + 4, 10, z0 + 4], [x1 - 4, 12, z1 - 4], 'grate', faces=['up'])
for zz in (z0 + 10, z0 + 60, z0 + 120, z1 - 26):                     # berceaux
    m.box([x0 + 4, 10, zz], [x1 - 4, 22, zz + 12], 'hull'); m.box([-30, 22, zz + 2], [30, cy - 34, zz + 10], 'steel')
m.cyl((0, cy, (z0 + z1) / 2 - 8), 34, L - 40, 'z', 'hull', n=12)        # noyau
m.cyl((0, cy, (z0 + z1) / 2 - 8), 35, L - 60, 'z', 'ribs', n=12, tile=16)
n = 7
for k in range(n):                                                      # anneaux de champ
    zc = z0 + 26 + k * (L - 70) / (n - 1)
    m.ring((0, cy, zc), 42, 7, 7, 'z', 12, 'steel', tile=8, group='rings', offset=k * 7)
    m.ring((0, cy, zc), 45.6, 1, 4, 'z', 12, 'coil', tile=0, group='rings', offset=k * 7)
    if k < n - 1: m.ring((0, cy, zc + (L - 70) / (n - 1) / 2), 35.6, 1, 5, 'z', 12, 'glow', glow=True, tile=0, color=[0.68, 0.55, 1.0])
m.groups['rings'] = {"pivot": [0, cy, 0], "axis": "z", "speed": 1.2}
for k, r in enumerate((30, 24, 18, 12)):                                 # émetteur avant
    m.cyl((0, cy, z1 - 20 + k * 4), r, 4, 'z', 'steel' if k % 2 else 'dark', n=12, tile=0)
m.cbox(0, cy, z1 - 5, 14, 14, 2, 'violet', glow=True, tile=0, color=[0.75, 0.6, 1.0])
m.cbox(0, cy, z1 - 3.8, 6, 6, 1, 'plasma', glow=True, tile=0, group='core', color=[1, 0.95, 1])
m.groups['core'] = {"pivot": [0, cy, z1 - 3.8], "axis": "z", "speed": -6}
for s in (-1, 1):                                                       # bancs de condensateurs
    m.box([s * 40 - 10, 10, z0 + 4], [s * 40 + 10, 44, z0 + 34], 'battery', tile=16)
    m.box([s * 40 - 9 * s - (0 if s > 0 else 0), 30, z0 + 6], [s * 40 + 1 * s, 32, z0 + 32], 'glow', glow=True, tile=0, color=[0.6, 1.0, 0.7])
    m.box([s * 48, 16, z0 + 50], [s * 48 + 8 * s if s > 0 else s * 48 - 8, 30, z1 - 40], 'copper', tile=16)
m.box([-14, 10, z0], [14, 40, z0 + 20], 'dark'); m.cbox(0, 30, z0 + 20, 20, 12, 0.5, 'screen', tile=0, faces=['south'])
m.cyl((0, 46, z0 + 10), 8, 20, 'y', 'white', n=8, tile=0)               # injecteur d'antimatière
m.cbox(0, 58, z0 + 10, 8, 4, 8, 'violet', glow=True, tile=0)
m.box([x0 + 2, 10, z1 - 4], [x0 + 22, 26, z1], 'hazard', tile=8, faces=['south']); m.box([x1 - 22, 10, z1 - 4], [x1 - 2, 26, z1], 'hazard', tile=8, faces=['south'])
m.save('jump_drive')

# ------------------------------------------------------------------ synthétiseur d'antimatière 5x4x7
m = M(); x0, x1, z0, z1 = foot(5, 7); cz = (z0 + z1) / 2 - 6; cy = 26
m.box([x0, 0, z0], [x1, 8, z1], 'dark')
m.ring((0, cy, cz), 34, 6, 10, 'y', 20, 'ribs', tile=8)                 # anneau accélérateur
for k in range(10): m.ring((0, cy, cz), 34, 12, 4, 'y', 1, 'coil', offset=k * 36, seg=14, tile=8)
m.ring((0, cy, cz), 34, 1.5, 2, 'y', 20, 'glow', glow=True, group='beam', tile=0, color=[0.8, 0.55, 1.0])
m.groups['beam'] = {"pivot": [0, cy, cz], "axis": "y", "speed": 8.0}
for k in range(6):                                                      # pieds de l'anneau
    a = math.radians(k * 60 + 15); px, pz = 34 * math.sin(a), cz + 34 * math.cos(a)
    m.cbox(px, 14, pz, 6, 12, 6, 'steel', tile=0)
m.cyl((0, 34, cz), 10, 52, 'y', 'glass', n=8, tile=0)                    # piège magnétique central
m.cyl((0, 34, cz), 5, 40, 'y', 'violet', n=8, glow=True, tile=0, group='trap', color=[0.85, 0.6, 1.0])
m.groups['trap'] = {"pivot": [0, 0, cz], "axis": "y", "speed": 3}
m.cyl((0, 61, cz), 12, 6, 'y', 'hull', n=8, tile=0); m.cyl((0, 11, cz), 12, 6, 'y', 'hull', n=8, tile=0)
m.box([-16, 8, z1 - 22], [16, 36, z1], 'white')                        # trémie de chargement (avant)
m.box([-10, 36, z1 - 18], [10, 44, z1 - 4], 'steel'); m.box([-8, 44, z1 - 16], [8, 45, z1 - 6], 'grate', faces=['up'], tile=0)
m.box([-6, 20, z1 - 0.3], [6, 30, z1], 'crystal', glow=True, tile=0, faces=['south'])
m.box([-12, 10, z1 - 0.3], [12, 16, z1], 'panel_led', glow=True, tile=0, faces=['south'])
m.box([x1 - 18, 8, z0 + 2], [x1 - 2, 40, z0 + 26], 'battery', tile=16); m.box([x0 + 2, 8, z0 + 2], [x0 + 18, 40, z0 + 26], 'dark')
m.cbox(x0 + 10, 30, z0 + 26.2, 12, 8, 0.4, 'screen', tile=0, faces=['south'])
m.save('antimatter_synth')
print(CELLS.keys())
