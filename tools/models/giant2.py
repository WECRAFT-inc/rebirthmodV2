"""Machines géantes v2 : modèles en boîtes détaillés (format BoxModel) + atlas peint (giant_atlas.py).
python3 giant2.py [--write] [noms…]
Les raccords (brides) des anciens modèles sont repris tels quels : mêmes positions pour les tuyaux."""
import json, math, os, sys
import giant_atlas as GA
from giant_atlas import CELLS

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")
FL = [6, 4, 8, 6]
O2, H2C, WAT, N2, NH3, BIO = [0.55, 0.75, 1.0], [1.0, 0.55, 0.5], [0.45, 0.7, 1.0], [0.75, 0.75, 0.8], [0.75, 0.6, 1.0], [1.0, 0.75, 0.35]

def foot(w, d):
    return (-(w - 1) // 2 * 16 - 8, (w // 2) * 16 + 8, -(d - 1) * 16 - 8, 8)

class M:
    def __init__(s, name):
        s.name = name; s.el = []; s.groups = {}
    def box(s, f, t, c, tile=16, glow=False, group=None, color=None, faces=None, rot=None):
        faces = faces or ['north', 'south', 'east', 'west', 'up', 'down']
        f, t = [min(a, b) for a, b in zip(f, t)], [max(a, b) for a, b in zip(f, t)]
        e = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": {k: CELLS[c] for k in faces}}
        if tile: e["tile"] = tile
        if glow: e["glow"] = True
        if group: e["group"] = group
        if color: e["color"] = color
        if rot: e["rot"] = rot
        s.el.append(e); return e
    def cbox(s, cx, cy, cz, sx, sy, sz, c, **k):
        return s.box([cx - sx / 2, cy - sy / 2, cz - sz / 2], [cx + sx / 2, cy + sy / 2, cz + sz / 2], c, **k)
    def ring(s, center, r, thick, width, axis, n, c, offset=0, seg=None, **k):
        cx, cy, cz = center; seg = seg or 2 * math.pi * r / n * 1.08
        for i in range(n):
            ang = offset + i * 360 / n
            if axis == 'z': e = s.cbox(cx, cy + r, cz, seg, thick, width, c, **k)
            elif axis == 'x': e = s.cbox(cx, cy + r, cz, width, thick, seg, c, **k)
            else: e = s.cbox(cx, cy, cz + r, seg, width, thick, c, **k)
            e["rot"] = {"axis": axis, "angle": ang, "origin": [cx, cy, cz]}
    def cyl(s, center, r, length, axis, c, n=8, **k):
        cx, cy, cz = center; side = 2 * r * math.tan(math.pi / n)
        for i in range(n // 2):
            if axis == 'y': e = s.cbox(cx, cy, cz, side, length, 2 * r, c, **k)
            elif axis == 'z': e = s.cbox(cx, cy, cz, side, 2 * r, length, c, **k)
            else: e = s.cbox(cx, cy, cz, length, 2 * r, side, c, **k)
            e["rot"] = {"axis": axis, "angle": i * 360 / n, "origin": [cx, cy, cz]}

    # ------------------------------------------------------------ pièces détachées
    def plinth(s, x0, x1, z0, z1, h=6):
        s.box([x0, 0, z0], [x1, 2, z1], 'black')
        s.box([x0 + 0.5, 2, z0 + 0.5], [x1 - 0.5, h, z1 - 0.5], 'dark')
        s.box([x0 + 1, h, z0 + 1], [x1 - 1, h + 0.5, z1 - 1], 'diamond', faces=['up', 'north', 'south', 'east', 'west'])
        s.box([x0 + 0.5, 2.5, z1 - 0.5], [x1 - 0.5, 4.5, z1 - 0.2], 'hazard', tile=8, faces=['south'])
        s.box([x0 + 0.5, 2.5, z0 + 0.2], [x1 - 0.5, 4.5, z0 + 0.5], 'hazard', tile=8, faces=['north'])
        for x in (x0, x1 - 4):
            for z in (z0, z1 - 4): s.box([x, 0, z], [x + 4, h + 1, z + 4], 'bolts', tile=0)
    def pillars(s, x0, x1, z0, z1, y0, y1, w=4, c='ribs'):
        for x in (x0, x1 - w):
            for z in (z0, z1 - w):
                s.box([x, y0, z], [x + w, y1, z + w], c, tile=8)
                s.box([x - 0.5, y0, z - 0.5], [x + w + 0.5, y0 + 2, z + w + 0.5], 'bolts', tile=0)
                s.box([x - 0.5, y1 - 2, z - 0.5], [x + w + 0.5, y1, z + w + 0.5], 'bolts', tile=0)
    def beams(s, x0, x1, z0, z1, y, h=3, c='dark'):
        s.box([x0, y, z0], [x1, y + h, z0 + 3], c); s.box([x0, y, z1 - 3], [x1, y + h, z1], c)
        s.box([x0, y, z0 + 3], [x0 + 3, y + h, z1 - 3], c); s.box([x1 - 3, y, z0 + 3], [x1, y + h, z1 - 3], c)
    def belt(s, x0, x1, z0, z1, y, h=2, c='bolts', proud=0.6):
        s.box([x0 - proud, y, z0 - proud], [x1 + proud, y + h, z1 + proud], c, tile=0 if c == 'hazard' else 16, faces=['north', 'south', 'east', 'west', 'up', 'down'])
    def face(s, side, a0, b0, a1, b1, plane, c, proud=0.4, tile=0, **k):
        """Plaque sur une face : (a,b) = (x,y) pour north/south, (z,y) pour east/west, (x,z) pour up."""
        if side == 'south': return s.box([a0, b0, plane], [a1, b1, plane + proud], c, tile=tile, faces=['south', 'east', 'west', 'up', 'down'], **k)
        if side == 'north': return s.box([a0, b0, plane - proud], [a1, b1, plane], c, tile=tile, faces=['north', 'east', 'west', 'up', 'down'], **k)
        if side == 'east': return s.box([plane, b0, a0], [plane + proud, b1, a1], c, tile=tile, faces=['east', 'north', 'south', 'up', 'down'], **k)
        if side == 'west': return s.box([plane - proud, b0, a0], [plane, b1, a1], c, tile=tile, faces=['west', 'north', 'south', 'up', 'down'], **k)
        if side == 'up': return s.box([a0, plane, b0], [a1, plane + proud, b1], c, tile=tile, faces=['up', 'north', 'south', 'east', 'west'], **k)
    def pipe_v(s, x, z, y0, y1, r=2, c='pipe', collar=16, color=None):
        s.box([x - r, y0, z - r], [x + r, y1, z + r], c, tile=0, color=color)
        y = y0 + 2
        while y < y1 - 2:
            s.box([x - r - 0.6, y, z - r - 0.6], [x + r + 0.6, y + 1.2, z + r + 0.6], 'steel', tile=0)
            y += collar
    def pipe_x(s, x0, x1, y, z, r=2, c='pipe', color=None):
        s.box([x0, y - r, z - r], [x1, y + r, z + r], c, tile=0, color=color)
        for x in (x0 + 1, x1 - 2.2): s.box([x, y - r - 0.6, z - r - 0.6], [x + 1.2, y + r + 0.6, z + r + 0.6], 'steel', tile=0)
    def pipe_z(s, z0, z1, x, y, r=2, c='pipe', color=None):
        s.box([x - r, y - r, z0], [x + r, y + r, z1], c, tile=0, color=color)
        for z in (z0 + 1, z1 - 2.2): s.box([x - r - 0.6, y - r - 0.6, z], [x + r + 0.6, y + r + 0.6, z + 1.2], 'steel', tile=0)
    def ladder(s, side, a, y0, y1, plane, w=6):
        if side == 'south':
            s.box([a - w / 2, y0, plane], [a + w / 2, y1, plane + 1.5], 'ladder', tile=8, faces=['south', 'north'])
            for k in (-1, 1): s.box([a + k * w / 2 - (0.8 if k > 0 else 0), y0, plane], [a + k * w / 2 + (0 if k > 0 else 0.8), y1 + 4, plane + 1.5], 'rail_y', tile=0)
        else:  # east / west : a = z
            sg = 1 if side == 'east' else -1
            s.box([plane, y0, a - w / 2], [plane + sg * 1.5, y1, a + w / 2], 'ladder', tile=8, faces=['east', 'west'])
            for k in (-1, 1): s.box([plane, y0, a + k * w / 2 - (0.8 if k > 0 else 0)], [plane + sg * 1.5, y1 + 4, a + k * w / 2 + (0 if k > 0 else 0.8)], 'rail_y', tile=0)
    def railing(s, x0, x1, z0, z1, y, h=8, step=16, gap_front=None):
        for x in list(range(int(x0), int(x1), step)) + [x1 - 1]:
            for z in (z0, z1 - 1): s.box([x, y, z], [x + 1, y + h, z + 1], 'rail_y', tile=0)
        for z in list(range(int(z0), int(z1), step)) + [z1 - 1]:
            for x in (x0, x1 - 1): s.box([x, y, z], [x + 1, y + h, z + 1], 'rail_y', tile=0)
        for yy in (y + h - 1, y + h / 2):
            s.box([x0, yy, z0], [x1, yy + 0.8, z0 + 1], 'rail_y', tile=0)
            if gap_front is None: s.box([x0, yy, z1 - 1], [x1, yy + 0.8, z1], 'rail_y', tile=0)
            else:
                s.box([x0, yy, z1 - 1], [gap_front[0], yy + 0.8, z1], 'rail_y', tile=0)
                s.box([gap_front[1], yy, z1 - 1], [x1, yy + 0.8, z1], 'rail_y', tile=0)
            s.box([x0, yy, z0], [x0 + 1, yy + 0.8, z1], 'rail_y', tile=0); s.box([x1 - 1, yy, z0], [x1, yy + 0.8, z1], 'rail_y', tile=0)
    def lamp(s, side, a, y, plane, col=None):
        col = col or [1.0, 0.75, 0.35]
        if side == 'south':
            s.box([a - 2, y - 2, plane], [a + 2, y + 2, plane + 1.5], 'dark', tile=0)
            s.box([a - 1.4, y - 1.4, plane + 1.5], [a + 1.4, y + 1.4, plane + 2.2], 'amber', tile=0, glow=True, color=col)
        elif side == 'up':
            s.box([a[0] - 2, y, a[1] - 2], [a[0] + 2, y + 1.5, a[1] + 2], 'dark', tile=0)
            s.box([a[0] - 1.4, y + 1.5, a[1] - 1.4], [a[0] + 1.4, y + 3.5, a[1] + 1.4], 'amber', tile=0, glow=True, color=col)
        else:
            sg = 1 if side == 'east' else -1
            s.box([plane, y - 2, a - 2], [plane + sg * 1.5, y + 2, a + 2], 'dark', tile=0)
            s.box([plane + sg * 1.5, y - 1.4, a - 1.4], [plane + sg * 2.2, y + 1.4, a + 1.4], 'amber', tile=0, glow=True, color=col)
    def console(s, x, z1, w=20, h=14, depth=8):
        """Pupitre devant la machine : socle + plan incliné avec écran."""
        s.box([x - w / 2, 6, z1 - depth], [x + w / 2, 6 + h, z1], 'panel_dark', tile=0)
        e = s.box([x - w / 2, 6 + h - 1, z1 - depth], [x + w / 2, 6 + h + 1, z1 + 1], 'dark', tile=0)
        e["rot"] = {"axis": "x", "angle": 25, "origin": [x, 6 + h, z1]}
        e2 = s.box([x - w / 2 + 1.5, 6 + h + 1, z1 - depth + 1.5], [x + w / 2 - 1.5, 6 + h + 1.2, z1], 'screen2', tile=0, glow=True, faces=['up'])
        e2["rot"] = {"axis": "x", "angle": 25, "origin": [x, 6 + h, z1]}
        s.box([x - w / 2 + 1, 8, z1 - 0.1], [x + w / 2 - 1, 12, z1 + 0.3], 'panel_led', tile=0, glow=True, faces=['south'])
    def keep_ports(s, old):
        es = old["elements"]
        for i, e in enumerate(es):
            if FL in e["faces"].values():
                s.el.append(e)
                if i + 1 < len(es) and CELLS['dark'] != None and es[i + 1]["faces"].get("north") == [2, 0, 4, 2] and abs((es[i + 1]["to"][0] - es[i + 1]["from"][0]) - 1) < 1e-3:
                    s.el.append(es[i + 1])
    def save(s, write):
        data = {"texture": "rebirth:textures/giant/atlas.png", "elements": s.el, "groups": s.groups}
        if write:
            json.dump(data, open(os.path.join(ROOT, "giant", s.name + ".json"), "w"), separators=(',', ':'))
        return data

MACHINES = {}
def machine(name):
    def d(fn): MACHINES[name] = fn; return fn
    return d

# ======================================================================= machines
@machine('fusion_reactor')
def _(m):
    x0, x1, z0, z1 = foot(5, 5); cz = (z0 + z1) / 2; cy = 42; H = 80
    m.plinth(x0, x1, z0, z1, 6)
    m.box([x0 + 4, 6.5, z0 + 4], [x1 - 4, 7, z1 - 4], 'grate', faces=['up'])
    # tours d'angle
    for xx in (x0, x1 - 10):
        for zz in (z0, z1 - 10):
            m.box([xx, 7, zz], [xx + 10, H - 6, zz + 10], 'ribs', tile=8)
            m.box([xx - 0.6, 26, zz - 0.6], [xx + 10.6, 30, zz + 10.6], 'hazard', tile=8)
            m.box([xx - 0.6, 52, zz - 0.6], [xx + 10.6, 54, zz + 10.6], 'bolts', tile=0)
            m.lamp('up', (xx + 5, zz + 5), H, 0, [1.0, 0.45, 0.3])
    # couronne supérieure
    m.box([x0, H - 6, z0], [x1, H, z1], 'panel_dark')
    m.box([x0 + 12, H, z0 + 12], [x1 - 12, H + 1, z1 - 12], 'grille', faces=['up', 'north', 'south', 'east', 'west'])
    m.railing(x0 + 1, x1 - 1, z0 + 1, z1 - 1, H, 8, 16)
    for k in range(3): m.box([x0 + 14 + k * 20, H, z0 + 4], [x0 + 18 + k * 20, H + 3, z1 - 4], 'cable', tile=0)
    # chambre torique et bobines
    m.ring((0, cy, cz), 27, 9, 22, 'z', 16, 'ribs', tile=8)
    for k in range(8):
        m.ring((0, cy, cz), 27, 13, 26, 'z', 1, 'coil', offset=k * 45 + 11.25, seg=9, tile=8)
        m.ring((0, cy, cz), 33.5, 1.5, 28, 'z', 1, 'steel', offset=k * 45 + 11.25, seg=11, tile=0)
    m.ring((0, cy, cz), 19, 3, 8, 'z', 16, 'plasma', glow=True, group='plasma', tile=0, color=[0.75, 0.9, 1.0])
    m.ring((0, cy, cz), 21.5, 1, 10, 'z', 16, 'glow', glow=True, tile=0, color=[0.4, 0.7, 1.0])
    m.groups['plasma'] = {"pivot": [0, cy, cz], "axis": "z", "speed": 2.0}
    m.cyl((0, cy, cz), 9, 30, 'z', 'dark', n=8)
    m.cyl((0, cy, cz), 10, 4, 'z', 'bolts', n=8, tile=0)
    m.cbox(0, cy, cz + 15.5, 10, 10, 1, 'glow', glow=True, tile=0, color=[0.6, 0.95, 1.0], faces=['south'])
    # supports et alimentation
    for sgn in (-1, 1):
        m.box([sgn * 27 - 5, 7, cz - 6], [sgn * 27 + 5, cy - 20, cz + 6], 'panel_dark', tile=0)
        m.box([sgn * 27 - 6, 7, cz - 7], [sgn * 27 + 6, 10, cz + 7], 'bolts', tile=0)
        xs = x0 if sgn < 0 else x1
        m.pipe_x(min(xs, sgn * 32), max(xs, sgn * 32), 8, cz, 3, 'copper', color=H2C)
        # canalisations cryogéniques le long des tours
        for zz in (z0 + 14, z1 - 14):
            m.pipe_v(sgn * (x1 - 13), zz, 7, H - 6, 1.5, 'pipe', 12, color=[0.8, 0.95, 1.0])
    # barres omnibus en cuivre
    for zz in (z0 + 16, z1 - 16):
        m.box([-30, 7, zz - 1.5], [30, 9, zz + 1.5], 'copper', tile=0)
    # panneaux de blindage bas à l'arrière
    m.box([x0 + 10, 7, z0 + 1], [x1 - 10, 24, z0 + 4], 'panel', tile=16)
    m.face('north', x0 + 14, 10, x0 + 30, 20, z0 + 1, 'vent'); m.face('north', x1 - 30, 10, x1 - 14, 20, z0 + 1, 'vent')
    # avant : pupitre, étiquette, lampes
    m.console(0, z1, 30, 12, 8)
    m.box([-24, 64, z1 - 2], [24, 70, z1], 'label', tile=0, faces=['south', 'up'])
    m.face('south', -36, 32, -28, 40, z1, 'warn_label'); m.face('south', 28, 32, 36, 40, z1, 'warn_label')
    for a in (-20, 20): m.lamp('south', a, 60, z1 - 1, [1.0, 0.5, 0.3])

@machine('fuel_cell')
def _(m):
    x0, x1, z0, z1 = foot(3, 2); cz = (z0 + z1) / 2; H = 48
    m.plinth(x0, x1, z0, z1, 4)
    for xa, xb in ((x0 + 1, x0 + 10), (x1 - 10, x1 - 1)):
        m.box([xa, 4.5, z0 + 1], [xb, 40, z1 - 1], 'panel_white')
        m.face('south', xa + 1.5, 20, xb - 1.5, 34, z1 - 1, 'vent')
        m.face('north', xa + 1.5, 20, xb - 1.5, 34, z0 + 1, 'vent')
    # pile de cellules derrière une grille
    m.box([x0 + 10, 8, z0 + 4], [x1 - 10, 36, z1 - 4], 'stack', tile=8)
    m.box([x0 + 10, 7, z1 - 4], [x1 - 10, 8, z1 - 2], 'bolts', tile=0); m.box([x0 + 10, 36, z1 - 4], [x1 - 10, 37, z1 - 2], 'bolts', tile=0)
    for xx in range(int(x0) + 12, int(x1) - 10, 6):
        m.box([xx, 8, z1 - 3.5], [xx + 0.8, 36, z1 - 2.5], 'steel', tile=0)
    for yy in (12, 32):
        m.box([x0 + 10, yy, z1 - 3.5], [x1 - 10, yy + 0.8, z1 - 2.5], 'steel', tile=0)
    m.box([x0 + 12, 21, z1 - 4.2], [x1 - 12, 23, z1 - 3.8], 'glow', glow=True, tile=0, color=[0.6, 1.0, 0.75])
    # collecteurs H2 (rouge) / O2 (bleu)
    m.pipe_x(x0 + 1, x1 - 1, 10, z1 - 1.5, 1.6, 'red', color=None)
    m.pipe_x(x0 + 1, x1 - 1, 34, z0 + 1.5, 1.6, 'blue', color=None)
    for xx in (x0 + 14, 0, x1 - 14):
        m.box([xx - 1, 10, z1 - 3], [xx + 1, 14, z1 - 1.5], 'red', tile=0)
    # toit : radiateur et ventilateur
    m.box([x0, 40, z0], [x1, 44, z1], 'panel_dark')
    for xx in range(int(x0) + 2, int(x1) - 2, 3):
        m.box([xx, 44, z0 + 3], [xx + 1, 48, z1 - 14], 'steel', tile=0)
    m.box([x1 - 16, 44, z1 - 13], [x1 - 2, 45, z1 - 1], 'dark', tile=0)
    m.cbox(x1 - 9, 45.3, z1 - 7, 12, 0.4, 12, 'fan', tile=0, group='fan', faces=['up'])
    m.groups['fan'] = {"pivot": [x1 - 9, 45.3, z1 - 7], "axis": "y", "speed": 5.0}
    m.cbox(x1 - 9, 46, z1 - 7, 13, 0.3, 13, 'grate', tile=0, faces=['up'])
    # façade
    m.box([x0 + 13, 40.5, z1 - 1], [x0 + 29, 43.5, z1 + 0.2], 'panel_led', glow=True, tile=0, faces=['south'])
    m.face('south', x0 + 2, 6, x0 + 9, 13, z1 - 1, 'warn_label'); m.lamp('south', x1 - 5, 37, z1 - 1, [0.4, 1.0, 0.5])
    m.box([x1 - 9, 6, z1 - 1], [x1 - 2, 15, z1 + 0.4], 'gauge', tile=0, faces=['south'])

@machine('battery_bank')
def _(m):
    x0, x1, z0, z1 = foot(3, 2); H = 48
    m.plinth(x0, x1, z0, z1, 3)
    m.pillars(x0, x1, z0, z1, 3, H - 2, 3, 'dark')
    m.box([x0 + 1, 3.5, z0 + 1], [x1 - 1, H - 3, z1 - 4], 'panel_dark')
    for c in range(3):
        for r in range(4):
            xa = x0 + 3.5 + c * 14.6; ya = 5 + r * 10.2
            m.box([xa, ya, z1 - 4.5], [xa + 13.6, ya + 9.4, z1 - 1.5], 'battery', tile=0)
            m.box([xa + 1, ya + 1, z1 - 1.5], [xa + 12.6, ya + 2, z1 - 1.1], 'glow', glow=True, tile=0, color=[0.5, 1.0, 0.6], faces=['south'])
            m.box([xa + 5.8, ya + 7.4, z1 - 1.5], [xa + 7.8, ya + 8.4, z1 - 0.8], 'red', tile=0)
    for c in range(1, 3):
        m.box([x0 + 3 + c * 14.6 - 0.8, 4, z1 - 4], [x0 + 3 + c * 14.6 + 0.2, H - 4, z1 - 1], 'steel', tile=0)
    m.box([x0, H - 3, z0], [x1, H, z1], 'panel')
    for k in range(4): m.box([x0 + 6 + k * 10, H, z0 + 3], [x0 + 10 + k * 10, H + 1.5, z1 - 3], 'cable', tile=0)
    m.box([x0 + 2, H, z0 + 2], [x1 - 2, H + 1, z0 + 4], 'copper', tile=0)
    m.face('east', z0 + 4, 10, z1 - 6, 40, x1 - 1, 'vent', 0.4, 16); m.face('west', z0 + 4, 10, z1 - 6, 40, x0 + 1, 'vent', 0.4, 16)
    m.face('south', -6, H - 2.6, 6, H - 0.4, z1, 'warn_label'); m.lamp('south', x0 + 6, H - 1.5, z1, [1.0, 0.7, 0.2]); m.lamp('south', x1 - 6, H - 1.5, z1, [0.4, 1.0, 0.5])

@machine('industrial_electrolyzer')
def _(m):
    x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2; H = 64
    m.plinth(x0, x1, z0, z1, 5)
    for (tx, h, col) in ((-13, 54, O2), (13, 46, H2C)):
        m.cyl((tx, 5 + h / 2, cz - 6), 9, h, 'y', 'tank_rib', n=8, tile=16)
        m.cyl((tx, 5 + h + 1.5, cz - 6), 7, 3, 'y', 'steel', n=8, tile=0)
        for y in (14, 5 + h - 8): m.cyl((tx, y, cz - 6), 9.6, 2, 'y', 'bolts', n=8, tile=0)
        m.cbox(tx, 5 + h * 0.6, cz + 3.4, 6, 6, 0.6, 'label', tile=0, color=col, faces=['south'])
        m.lamp('up', (tx, cz - 6), 5 + h + 3, 0, col)
    m.ladder('east', cz - 6, 6, 50, x1 - 1.5)
    # cellules d'électrolyse à l'avant
    m.box([-9, 5, z1 - 18], [9, 34, z1 - 2], 'panel_dark', tile=0)
    m.box([-7, 8, z1 - 2], [7, 31, z1 - 1.4], 'stack', tile=8, faces=['south'])
    m.box([-6, 10, z1 - 1.4], [6, 29, z1 - 1], 'glow', glow=True, tile=0, color=[0.5, 0.75, 1.0], faces=['south'])
    m.cbox(0, 38, z1 - 10, 6, 8, 6, 'steel', tile=0)
    m.cbox(0, 43, z1 - 10, 16, 2, 16, 'dark', tile=0)
    m.cbox(0, 44.3, z1 - 10, 14, 0.6, 14, 'fan', tile=0, group='pump', faces=['up', 'down'])
    m.groups['pump'] = {"pivot": [0, 44.3, z1 - 10], "axis": "y", "speed": 3.0}
    m.cbox(0, 45, z1 - 10, 15, 0.3, 15, 'grate', tile=0, faces=['up'])
    # colonne O2 vers le raccord du haut
    m.pipe_z(z0 + 18, cz - 6, 0, 60, 2.5, 'blue')
    m.box([-3, 58, cz - 3], [3, 64, cz + 3], 'blue', tile=0)
    m.pipe_x(x0, -11, 8, cz, 2.5, 'pipe', color=WAT); m.pipe_x(11, x1, 8, cz, 2.5, 'red')
    m.console(x0 + 10, z1, 14, 12, 6)
    m.face('south', x1 - 10, 8, x1 - 2, 16, z1 - 0.6, 'gauge')

@machine('atmo_recycler')
def _(m):
    x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2; H = 40
    m.plinth(x0, x1, z0, z1, 4)
    m.pillars(x0, x1, z0, z1, 4, H, 4, 'ribs')
    m.box([x0 + 1, 4.5, z0 + 1], [x1 - 1, H - 1, z1 - 3], 'panel')
    m.beams(x0, x1, z0, z1, H - 4, 4, 'panel_dark')
    # tubes catalytiques derrière une grille
    for k in range(5):
        xa = x0 + 6 + k * 8
        m.box([xa, 7, z1 - 3], [xa + 4, 33, z1 - 1.5], 'glow', glow=True, tile=0, color=[1.0, 0.6, 0.3])
        m.box([xa - 1, 5, z1 - 3.5], [xa + 5, 7, z1 - 1], 'steel', tile=0); m.box([xa - 1, 33, z1 - 3.5], [xa + 5, 35, z1 - 1], 'steel', tile=0)
    m.box([x0 + 4, 5, z1 - 1], [x1 - 4, 35, z1 - 0.6], 'mesh', tile=8, faces=['south', 'north'])
    m.box([x0 + 4, 35, z1 - 1.2], [x1 - 4, 37, z1], 'hazard', tile=8, faces=['south'])
    # cartouches filtrantes sur le flanc ouest
    for k, zz in enumerate((z0 + 8, z0 + 20, z0 + 32)):
        m.cyl((x0 - 1, 22, zz), 4, 26, 'y', 'panel_white', n=8, tile=0)
        m.cyl((x0 - 1, 36, zz), 3, 2, 'y', 'dark', n=8, tile=0)
    # ventilateur supérieur
    m.box([x0 + 4, H, z0 + 4], [x1 - 4, H + 3, z1 - 4], 'dark')
    m.cbox(0, H + 3.4, cz, 32, 0.6, 32, 'fan', tile=0, group='fan', faces=['up'])
    m.groups['fan'] = {"pivot": [0, H + 3.4, cz], "axis": "y", "speed": 4.0}
    m.box([-17, H + 4, cz - 17], [17, H + 5, cz + 17], 'mesh', tile=8, faces=['up', 'north', 'south', 'east', 'west'])
    for a in (x0 + 6, x1 - 6): m.lamp('up', (a, z1 - 6), H, 0, [0.4, 0.9, 1.0])
    m.face('east', z0 + 6, 18, z1 - 8, 32, x1 - 1, 'vent', 0.4, 16)
    m.face('south', x1 - 10, 38, x1 - 4, 40, z1 - 3, 'panel_led', glow=True)

@machine('hvac')
def _(m):
    x0, x1, z0, z1 = foot(3, 2); cz = (z0 + z1) / 2; H = 44
    m.plinth(x0, x1, z0, z1, 3)
    m.box([x0 + 0.5, 3.5, z0 + 0.5], [x1 - 0.5, H, z1 - 1.5], 'panel_white')
    for xc in (-12, 12):
        m.cbox(xc, 24, z1 - 1, 22, 22, 1, 'dark', tile=0)
        m.cbox(xc, 24, z1 - 0.4, 20, 20, 0.4, 'fan', tile=0, group='f' + str(xc), faces=['south'])
        m.groups['f' + str(xc)] = {"pivot": [xc, 24, z1], "axis": "z", "speed": -5.0 if xc < 0 else 5.0}
        m.cbox(xc, 24, z1 + 0.2, 22, 22, 0.3, 'mesh', tile=8, faces=['south'])
        m.cbox(xc, 24, z1 + 0.5, 3, 3, 0.4, 'steel', tile=0)
    m.box([x0 + 1, 4, z1 - 1.2], [x1 - 1, 10, z1 - 0.6], 'panel_led', tile=0, faces=['south'], glow=True)
    # échangeurs en cuivre sur les flancs
    for sg, xs in ((-1, x0), (1, x1)):
        m.box([xs - sg * 0.5 if sg > 0 else xs, 8, z0 + 3], [xs + (0.8 if sg > 0 else 0), 40, z1 - 5], 'coil', tile=8)
        m.pipe_v(xs + sg * 0.5, z1 - 4, 4, 42, 1.2, 'copper', 10)
    # gaine vers le raccord du haut
    m.box([x0, H, z0], [x1, H + 2, z1 - 1], 'panel')
    m.box([-8, H + 2, cz - 8], [8, 47.5, cz + 8], 'panel_dark', tile=0)
    m.box([-9, H + 2, cz - 9], [9, H + 3, cz + 9], 'bolts', tile=0)
    m.face('up', x0 + 2, z0 + 2, x0 + 14, z1 - 4, H + 2, 'vent'); m.face('up', x1 - 14, z0 + 2, x1 - 2, z1 - 4, H + 2, 'vent')
    m.lamp('south', 0, 40, z1 - 1.5, [0.5, 0.9, 1.0])
    m.face('south', -4, 4, 4, 9, z1 - 0.6, 'gauge')

@machine('water_tank')
def _(m):
    x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2
    m.plinth(x0, x1, z0, z1, 4)
    for zz in (z0 + 6, z1 - 10):
        m.box([-20, 4, zz], [20, 10, zz + 4], 'dark', tile=0)   # berceaux
    m.cyl((0, 34, cz), 21, 52, 'y', 'tank_rib', n=12, tile=16)
    for y in (10, 22, 34, 46, 58): m.cyl((0, y, cz), 22, 2, 'y', 'bolts', n=12, tile=0)
    m.cyl((0, 61, cz), 18, 2, 'y', 'panel', n=12, tile=0); m.cyl((0, 62.5, cz), 10, 1.5, 'y', 'steel', n=8, tile=0)
    m.box([-4, 10, cz + 20.8], [4, 58, cz + 21.6], 'glass', tile=0, faces=['south'])
    m.box([-3, 11, cz + 21.6], [3, 40, cz + 21.8], 'water', tile=0, faces=['south'], glow=True, color=[0.6, 0.85, 1.0])
    for y in (20, 30, 40, 50): m.box([4, y, cz + 21], [6, y + 0.6, cz + 21.8], 'black', tile=0)
    m.ladder('east', cz + 8, 6, 58, 19.5)
    m.railing(-14, 14, cz - 14, cz + 14, 62.5, 6, 14, gap_front=(-3, 3))
    m.pipe_x(x0, -18, 8, cz, 2.5, 'blue'); m.pipe_x(18, x1, 8, cz, 2.5, 'blue')
    m.box([-6, 4, z1 - 6], [6, 14, z1], 'panel_dark', tile=0); m.face('south', -4, 6, 4, 12, z1, 'gauge')
    m.lamp('up', (0, cz - 12), 63, 0, [0.4, 0.7, 1.0])

@machine('gravity_core')
def _(m):
    x0, x1, z0, z1 = foot(3, 3); cz = (z0 + z1) / 2; cy = 26; H = 48
    m.plinth(x0, x1, z0, z1, 4)
    m.pillars(x0, x1, z0, z1, 4, H - 3, 4, 'ribs')
    m.box([x0, H - 4, z0], [x1, H, z1], 'panel_dark')
    m.box([x0 + 8, H, z0 + 8], [x1 - 8, H + 0.5, z1 - 8], 'grille', faces=['up'])
    # socle à bobines et émetteur
    m.cyl((0, 7, cz), 14, 6, 'y', 'panel_dark', n=12, tile=0)
    for k in range(8): m.ring((0, 7, cz), 12, 5, 3, 'y', 1, 'coil', offset=k * 45, seg=6, tile=0)
    m.cyl((0, H - 7, cz), 10, 4, 'y', 'panel_dark', n=12, tile=0)
    m.cyl((0, cy, cz), 6, 6, 'y', 'violet', n=8, glow=True, tile=0, color=[0.7, 0.6, 1.0])
    m.cyl((0, cy, cz), 4.5, 10, 'x', 'violet', n=8, glow=True, tile=0, color=[0.7, 0.6, 1.0])
    m.cyl((0, 16, cz), 1.5, 14, 'y', 'chrome', n=8, tile=0); m.cyl((0, 37, cz), 1.5, 14, 'y', 'chrome', n=8, tile=0)
    # deux anneaux gyroscopiques
    m.ring((0, cy, cz), 15, 2, 4, 'z', 16, 'steel', tile=0, group='ring1')
    m.ring((0, cy, cz), 15.6, 0.6, 2, 'z', 16, 'glow', glow=True, tile=0, group='ring1', color=[0.6, 0.5, 1.0])
    m.groups['ring1'] = {"pivot": [0, cy, cz], "axis": "z", "speed": 2.5}
    m.ring((0, cy, cz), 11, 2, 3, 'x', 16, 'copper', tile=0, group='ring2')
    m.groups['ring2'] = {"pivot": [0, cy, cz], "axis": "x", "speed": -3.5}
    for zz in (z0 + 6, z1 - 6):
        m.pipe_x(x0 + 4, x1 - 4, 6, zz, 1.2, 'cable')
    m.console(0, z1, 18, 8, 6)
    for a in (x0 + 2, x1 - 2):
        for zz in (z0 + 2, z1 - 2): m.lamp('up', (a, zz), H, 0, [0.7, 0.5, 1.0])
    m.face('south', -10, H - 3.5, 10, H - 0.5, z1, 'label')

@machine('biomass_tank')
def _(m):
    x0, x1, z0, z1 = foot(3, 4)[0], foot(3, 4)[1], foot(3, 3)[2], foot(3, 3)[3]
    cz = (z0 + z1) / 2; H = 64
    m.plinth(x0, x1, z0, z1, 4)
    m.cyl((0, 10, cz), 20, 12, 'y', 'panel_dark', n=12, tile=0)
    m.cyl((0, 30, cz), 17, 28, 'y', 'glass', n=12, tile=0)
    m.cyl((0, 27, cz), 15.5, 22, 'y', 'green', n=12, glow=True, tile=0, color=[0.55, 0.9, 0.35])
    for k in range(4):   # pales de brassage, visibles derrière la vitre
        m.cbox(0, 22 + k * 6, cz, 26, 1.2, 3, 'steel', tile=0, group='stir', rot={"axis": "y", "angle": k * 45, "origin": [0, 0, cz]})
    m.cbox(0, 34, cz, 2, 40, 2, 'chrome', tile=0, group='stir')
    m.groups['stir'] = {"pivot": [0, 0, cz], "axis": "y", "speed": 1.5}
    m.cyl((0, 46, cz), 19, 4, 'y', 'bolts', n=12, tile=0)
    m.cyl((0, 51, cz), 17, 6, 'y', 'panel', n=12, tile=0)
    m.cbox(0, 57, cz, 10, 6, 10, 'panel_dark', tile=0)      # moteur du brasseur
    m.cbox(0, 60.5, cz, 12, 1, 12, 'vent', tile=0)
    # trémie d'alimentation
    m.box([8, 54, cz - 4], [18, 64, cz + 6], 'orange', tile=0)
    m.box([7, 64, cz - 5], [19, 66, cz + 7], 'hazard', tile=8)
    for k in range(6):
        a = math.radians(k * 60 + 30)
        m.cbox(18 * math.sin(a), 30, cz + 18 * math.cos(a), 2, 28, 2, 'steel', tile=0)
    m.pipe_x(x0, -18, 8, cz, 2.5, 'orange'); m.pipe_x(18, x1, 8, cz, 2.5, 'green')
    m.ladder('south', -14, 5, 50, cz + 18)
    m.lamp('up', (-12, cz - 10), 54, 0, [0.6, 1.0, 0.4])
    m.box([10, 4, z1 - 5], [22, 16, z1], 'panel_dark', tile=0); m.face('south', 12, 7, 20, 14, z1, 'screen2', glow=True)

@machine('ammonia_cracker')
def _(m):
    x0, x1, z0, z1 = foot(3, 2); cz = (z0 + z1) / 2; H = 46
    m.plinth(x0, x1, z0, z1, 3)
    # colonne de craquage
    m.cyl((0, 25, cz), 10, 40, 'y', 'chrome', n=12, tile=0)
    for y in (10, 18, 26, 34): m.cyl((0, y, cz), 10.8, 3, 'y', 'coil', n=12, tile=0)
    m.cyl((0, 44, cz), 7, 4, 'y', 'panel_dark', n=12, tile=0)
    m.box([-3, 22, cz + 9.6], [3, 32, cz + 10.6], 'glow', glow=True, tile=0, color=[1.0, 0.45, 0.2], faces=['south'])
    m.box([-4, 21, cz + 9.4], [4, 33, cz + 10.2], 'dark', tile=0, faces=['east', 'west', 'up', 'down'])
    # échangeurs et réservoirs latéraux
    for sg in (-1, 1):
        x = sg * 18
        m.box([x - 5, 3.5, z0 + 2], [x + 5, 30, z1 - 2], 'panel_white')
        for yy in range(8, 28, 3): m.box([x - 5.6, yy, z0 + 4], [x + 5.6, yy + 1, z1 - 4], 'steel', tile=0)
        m.pipe_x(min(x, sg * 10), max(x, sg * 10), 34, cz, 1.6, 'pipe')
        m.pipe_v(x, cz, 30, 36, 1.6, 'pipe', 10)
        m.lamp('up', (x, z1 - 4), 30, 0, NH3 if sg < 0 else H2C)
    m.box([-8, 46, cz - 8], [8, 47.5, cz + 8], 'bolts', tile=0)
    m.face('south', -24, 34, -12, 40, z1 - 2, 'warn_label'); m.face('south', 12, 34, 24, 40, z1 - 2, 'panel_led', glow=True)
    m.face('south', -6, 4, 6, 14, z1 - 0.6, 'gauge')

@machine('waste_compactor')
def _(m):
    x0, x1, z0, z1 = foot(3, 2); cz = (z0 + z1) / 2; H = 46
    m.plinth(x0, x1, z0, z1, 3)
    m.pillars(x0, x1, z0, z1, 3, H, 5, 'panel_dark')
    m.box([x0 + 1, 3.5, z0 + 1], [x1 - 1, 12, z1 - 1], 'panel_dark')         # cuve inférieure
    m.box([x0 + 5, 12, z0 + 5], [x1 - 5, 14, z1 - 5], 'black', tile=0)
    m.box([x0 + 4, 30, z0 + 4], [x1 - 4, 34, z1 - 4], 'steel', tile=0)        # plateau de presse
    m.box([x0 + 4, 29.4, z0 + 4], [x1 - 4, 30, z1 - 4], 'hazard', tile=8, faces=['north', 'south', 'east', 'west', 'down'])
    m.box([x0 + 1, 12, z0 + 1], [x1 - 1, 28, z0 + 2], 'mesh', tile=8, faces=['north', 'south'])
    for xs in (x0 + 1, x1 - 2): m.box([xs, 12, z0 + 2], [xs + 1, 28, z1 - 2], 'mesh', tile=8, faces=['east', 'west'])
    m.cbox(4, 16, cz, 6, 4, 5, 'rust', tile=0); m.cbox(-6, 15, cz + 3, 5, 2, 4, 'rust', tile=0)   # déchets
    for xx in (-10, 10):                                                     # vérins
        m.cyl((xx, 38, cz), 3, 8, 'y', 'chrome', n=8, tile=0)
        m.cyl((xx, 43, cz), 4, 6, 'y', 'red', n=8, tile=0)
    m.box([x0, H - 4, z0], [x1, H, z1], 'panel')
    m.box([x0 + 6, H, z0 + 6], [x1 - 6, H + 6, z1 - 6], 'hazard', tile=8)   # trémie
    m.box([x0 + 8, H + 6, z0 + 8], [x1 - 8, H + 6.3, z1 - 8], 'grate', tile=0, faces=['up'])
    m.cbox(x1 - 9, H + 0.5, z0 + 5, 10, 0.5, 10, 'fan', tile=0, group='fan', faces=['up'])
    m.groups['fan'] = {"pivot": [x1 - 9, H + 0.5, z0 + 5], "axis": "y", "speed": 4.0}
    # goulotte de sortie avec un bloc compacté
    m.box([-8, 3.5, z1 - 2], [8, 12, z1 + 0.4], 'dark', tile=0, faces=['south', 'east', 'west', 'up'])
    m.cbox(0, 7.5, z1 - 1, 7, 7, 7, 'rust', tile=0)
    m.box([-8.6, 12, z1 - 2.5], [8.6, 13, z1 + 0.4], 'hazard', tile=8)
    m.face('south', x0 + 6, 16, x0 + 14, 24, z1 - 1, 'warn_label'); m.lamp('south', x1 - 8, 38, z1 - 1, [1.0, 0.4, 0.3])
    m.face('south', x1 - 14, 14, x1 - 6, 22, z1 - 1, 'panel_led', glow=True)

@machine('antimatter_synth')
def _(m):
    x0, x1, z0, z1 = foot(5, 7); cz = (z0 + z1) / 2 - 6; cy = 26
    m.plinth(x0, x1, z0, z1, 6)
    m.box([x0 + 3, 6.5, z0 + 3], [x1 - 3, 7, z1 - 3], 'grate', faces=['up'])
    m.ring((0, cy, cz), 34, 6, 10, 'y', 20, 'ribs', tile=8)
    for k in range(10):
        m.ring((0, cy, cz), 34, 12, 4, 'y', 1, 'coil', offset=k * 36, seg=14, tile=8)
        m.ring((0, cy, cz), 34, 13, 1, 'y', 1, 'bolts', offset=k * 36 + 18, seg=6, tile=0)
    m.ring((0, cy, cz), 34, 1.5, 2, 'y', 20, 'glow', glow=True, group='beam', tile=0, color=[0.8, 0.55, 1.0])
    m.groups['beam'] = {"pivot": [0, cy, cz], "axis": "y", "speed": 8.0}
    for k in range(6):
        a = math.radians(k * 60 + 15); px, pz = 34 * math.sin(a), cz + 34 * math.cos(a)
        m.cbox(px, 14, pz, 6, 12, 6, 'panel_dark', tile=0); m.cbox(px, 8, pz, 8, 2, 8, 'bolts', tile=0)
    m.cyl((0, 34, cz), 10, 52, 'y', 'glass', n=8, tile=0)
    m.cyl((0, 34, cz), 5, 40, 'y', 'violet', n=8, glow=True, tile=0, group='trap', color=[0.85, 0.6, 1.0])
    m.groups['trap'] = {"pivot": [0, 0, cz], "axis": "y", "speed": 3}
    for y in (61, 11): m.cyl((0, y, cz), 12, 6, 'y', 'panel_dark', n=8, tile=0); m.cyl((0, y, cz), 12.6, 1.5, 'y', 'bolts', n=8, tile=0)
    m.lamp('up', (0, cz), 64, 0, [0.85, 0.6, 1.0])
    # trémie de chargement (avant)
    m.box([-16, 7, z1 - 22], [16, 36, z1], 'panel_white')
    m.box([-10, 36, z1 - 18], [10, 44, z1 - 4], 'steel'); m.box([-8, 44, z1 - 16], [8, 45, z1 - 6], 'grate', faces=['up'], tile=0)
    m.box([-6, 20, z1 - 0.3], [6, 30, z1], 'crystal', glow=True, tile=0, faces=['south'])
    m.box([-12, 10, z1 - 0.3], [12, 16, z1], 'panel_led', glow=True, tile=0, faces=['south'])
    m.face('south', -15, 32, -9, 35, z1, 'hazard', tile=8); m.face('south', 9, 32, 15, 35, z1, 'hazard', tile=8)
    # bancs de puissance et commande arrière
    m.box([x1 - 18, 7, z0 + 2], [x1 - 2, 40, z0 + 26], 'battery', tile=16)
    m.box([x0 + 2, 7, z0 + 2], [x0 + 18, 40, z0 + 26], 'panel_dark')
    m.cbox(x0 + 10, 30, z0 + 26.2, 12, 8, 0.4, 'screen', tile=0, faces=['south'])
    for k in range(4): m.box([x0 + 18, 36 + k * 0.01, z0 + 6 + k * 5], [x1 - 18, 38, z0 + 9 + k * 5], 'cable', tile=0)
    m.railing(x0 + 1, x1 - 1, z0 + 1, z0 + 27, 40, 6, 16)
    m.ladder('east', z0 + 14, 7, 38, x1 - 2)
    m.pipe_z(z0 + 26, z1 - 22, -20, 12, 2, 'blue'); m.pipe_z(z0 + 26, z1 - 22, 20, 12, 2, 'red')

@machine('jump_drive')
def _(m):
    x0, x1, z0, z1 = foot(7, 12); cy = 58; L = z1 - z0
    m.plinth(x0, x1, z0, z1, 10)
    m.box([x0 + 4, 10.5, z0 + 4], [x1 - 4, 11, z1 - 4], 'grate', faces=['up'])
    for zz in (z0 + 10, z0 + 60, z0 + 120, z1 - 26):
        m.box([x0 + 4, 11, zz], [x1 - 4, 22, zz + 12], 'panel_dark')
        m.box([-30, 22, zz + 2], [30, cy - 34, zz + 10], 'steel')
        m.box([x0 + 3.4, 14, zz - 0.6], [x1 - 3.4, 16, zz + 12.6], 'hazard', tile=8)
    m.cyl((0, cy, (z0 + z1) / 2 - 8), 34, L - 40, 'z', 'panel', n=12)
    m.cyl((0, cy, (z0 + z1) / 2 - 8), 35, L - 60, 'z', 'ribs', n=12, tile=16)
    n = 7
    for k in range(n):
        zc = z0 + 26 + k * (L - 70) / (n - 1)
        m.ring((0, cy, zc), 42, 7, 7, 'z', 12, 'steel', tile=8, group='rings', offset=k * 7)
        m.ring((0, cy, zc), 45.6, 1, 4, 'z', 12, 'coil', tile=0, group='rings', offset=k * 7)
        if k < n - 1: m.ring((0, cy, zc + (L - 70) / (n - 1) / 2), 35.6, 1, 5, 'z', 12, 'glow', glow=True, tile=0, color=[0.68, 0.55, 1.0])
    m.groups['rings'] = {"pivot": [0, cy, 0], "axis": "z", "speed": 1.2}
    for k, r in enumerate((30, 24, 18, 12)):
        m.cyl((0, cy, z1 - 20 + k * 4), r, 4, 'z', 'steel' if k % 2 else 'panel_dark', n=12, tile=0)
    m.cbox(0, cy, z1 - 5, 14, 14, 2, 'violet', glow=True, tile=0, color=[0.75, 0.6, 1.0])
    m.cbox(0, cy, z1 - 3.8, 6, 6, 1, 'plasma', glow=True, tile=0, group='core', color=[1, 0.95, 1])
    m.groups['core'] = {"pivot": [0, cy, z1 - 3.8], "axis": "z", "speed": -6}
    for sg in (-1, 1):
        m.box([sg * 40 - 10, 11, z0 + 4], [sg * 40 + 10, 44, z0 + 34], 'battery', tile=16)
        m.box([sg * 40 - 9, 30, z0 + 3.5], [sg * 40 + 9, 32, z0 + 4], 'glow', glow=True, tile=0, color=[0.6, 1.0, 0.7], faces=['north'])
        xa = sg * 48; xb = sg * 48 + sg * 6
        m.box([min(xa, xb), 16, z0 + 50], [max(xa, xb), 30, z1 - 40], 'copper', tile=16)
        # passerelles latérales avec garde-corps
        xs0, xs1 = (x0 + 1, x0 + 9) if sg < 0 else (x1 - 9, x1 - 1)
        m.box([xs0, 34, z0 + 40], [xs1, 35, z1 - 30], 'diamond', tile=16)
        m.railing(xs0, xs1, z0 + 40, z1 - 30, 35, 8, 24)
        m.ladder('east' if sg > 0 else 'west', z0 + 44, 11, 34, x1 - 1 if sg > 0 else x0 + 1)
        for zz in range(int(z0) + 50, int(z1) - 30, 32): m.lamp('up', (xs0 + 4, zz), 43, 0, [0.7, 0.55, 1.0])
    m.box([-14, 11, z0], [14, 40, z0 + 20], 'panel_dark'); m.cbox(0, 30, z0 + 20, 20, 12, 0.5, 'screen', tile=0, faces=['south'])
    m.cyl((0, 46, z0 + 10), 8, 20, 'y', 'panel_white', n=8, tile=0)
    m.cbox(0, 58, z0 + 10, 8, 4, 8, 'violet', glow=True, tile=0)
    m.box([x0 + 2, 11, z1 - 4], [x0 + 22, 26, z1], 'hazard', tile=8, faces=['south']); m.box([x1 - 22, 11, z1 - 4], [x1 - 2, 26, z1], 'hazard', tile=8, faces=['south'])
    m.console(0, z1 - 26, 24, 10, 8)

def build(name, write=False):
    old = json.load(open(os.path.join(ROOT, "giant", name + ".json")))
    m = M(name)
    MACHINES[name](m)
    m.keep_ports(old)
    return m.save(write)

if __name__ == "__main__":
    write = "--write" in sys.argv
    names = [a for a in sys.argv[1:] if not a.startswith("--")] or sorted(MACHINES)
    out = {n: build(n, write) for n in names}
    if write:
        GA.save(os.path.join(ROOT, "textures", "giant", "atlas.png"))
    for n, d in out.items(): print(n, len(d["elements"]), "éléments")
    import giant_preview as gp
    GA.save('/tmp/work/atlas_new.png')
    gp.sheet([(n, out[n]) for n in names], '/tmp/work/giant_new.png', atlas='/tmp/work/atlas_new.png')
