"""Reliefs des mondes : fonctions de densité de Minecraft (JSON), et de quoi les évaluer ici pour les voir avant de lancer le jeu.
Hauteur : une valeur de 1 vaut cinquante blocs."""
import hashlib
import numpy as np
def h(s, n): return int(hashlib.md5(s.encode()).hexdigest(), 16) % n
def grad(y0, y1, a, b): return {"type": "minecraft:y_clamped_gradient", "from_y": y0, "to_y": y1, "from_value": a, "to_value": b}
def add(*a): r = a[0]; [r := {"type": "minecraft:add", "argument1": r, "argument2": x} for x in a[1:]]; return r
def mul(a, b): return {"type": "minecraft:mul", "argument1": a, "argument2": b}
def mini(a, b): return {"type": "minecraft:min", "argument1": a, "argument2": b}
def maxi(a, b): return {"type": "minecraft:max", "argument1": a, "argument2": b}
def ab(a): return {"type": "minecraft:abs", "argument": a}
def spline(c, *pts): return {"type": "minecraft:spline", "spline": {"coordinate": c, "points": [{"location": x, "derivative": 0.0, "value": v} for x, v in pts]}}
def noises(pid):
    sx, sz = float(h(pid + "x", 20000) - 10000), float(h(pid + "z", 20000) - 10000)
    def n(name, xz=1., y=0.): return {"type": "minecraft:shifted_noise", "noise": "rebirth:" + name, "xz_scale": xz, "y_scale": y, "shift_x": sx, "shift_y": 0.0, "shift_z": sz}
    return n
SOL = 90
def base(sol=SOL): return grad(sol - 60, sol + 60, 1.2, -1.2)
def flat(d): return {"type": "minecraft:flat_cache", "argument": d}
def ties(sol, d): return add(base(sol), flat(d))
def iles(n, y0, y1, k=1.25, seuil=-.22): return add(grad(y0, y0 + 26, -1.4, 0.), grad(y1 - 18, y1, 0., -1.4), mul(k, n("vol", .55, .8)), mul(.35, n("fin", 1., .6)), seuil)
def relief(pid, forme, a, mer):
    n = noises(pid); L, M, P, V = n("large"), n("moyen"), n("fin"), n("vol", 1., 1.)
    if forme == "plaines": return ties(SOL, add(mul(.16, M), mul(.10, L), mul(.03, P)))
    if forme == "collines": return ties(SOL, add(mul(.6 * a, L), mul(.8 * a, n("moyen", 1.5)), mul(.16 * a, P)))
    if forme == "bosses": return ties(SOL, add(mul(.35, L), spline(n("moyen", 2.1), (-.5, -.06), (-.12, .0), (.10, .36 * a), (.38, .62 * a), (.9, .72 * a)), mul(.03, P)))
    if forme == "dunes": return ties(SOL, add(mul(.22, L), mul(.75 * a, add(.42, mul(-1., ab(mul(1.5, n("moyen", 2.)))))), mul(.02, P)))
    if forme == "canyons": return ties(SOL, add(spline(ab(M), (0., -.74 * a), (.07, -.62 * a), (.13, .10 * a), (.17, .16 * a), (.24, .46 * a), (.9, .56 * a)), mul(.18, L), mul(.05, P)))
    if forme == "plaques": return ties(SOL, add(spline(add(n("moyen", 1.7), mul(.12, P)), (-.45, -.34 * a), (-.38, -.16 * a), (-.12, -.14 * a), (-.06, .05 * a), (.16, .07 * a), (.22, .28 * a), (.42, .30 * a), (.48, .56 * a), (.9, .6 * a)), mul(.1, L)))
    if forme == "terrasses": return ties(SOL, add(spline(add(mul(.55, L), mul(.75, n("moyen", 1.3))), *[(x + d, v * a) for x, v in zip((-.5, -.32, -.16, 0., .16, .32, .5), (-.42, -.22, -.04, .16, .38, .62, .9)) for d, v in ((-.014, v - .2), (.014, v))]), mul(.03, P)))
    if forme == "aiguilles": return ties(SOL, add(mul(.3, L), spline(add(n("moyen", 3.4), mul(.2, P)), (.0, .0), (.22, .08), (.29, .42 * a), (.46, .92 * a), (.8, 1.08 * a)), mul(.05, P)))
    if forme == "crateres": return ties(SOL, add(spline(n("moyen", .9), (-.75, -.30 * a), (-.60, -.44 * a), (-.40, -.40 * a), (-.27, .22 * a), (-.20, .20 * a), (.0, .0), (.8, .1)), mul(.22, L), mul(.06, P)))
    if forme == "archipel": return ties(SOL, add(spline(add(M, mul(.5, L)), (-.6, -.95), (-.1, -.42), (.12, -.06), (.2, .10 * a), (.5, .5 * a), (.9, .75 * a)), mul(.05, P)))
    if forme == "iles_basses": return ties(SOL, add(spline(add(M, mul(.25, P)), (-.6, -.9), (-.02, -.5), (.05, .06), (.2, .1), (.27, .24 * a), (.5, .3 * a), (.58, .72 * a), (.9, .8 * a)), mul(.02, P)))
    if forme == "marais": return ties(SOL - 9, add(mul(.17 * a, M), mul(.12, P), mul(.10, L)))
    if forme == "iles": return maxi(iles(n, 96, 176, 1.3 * a, -.24), add(grad(24, 40, 1., -1.), mul(.25, n("moyen", 1., 0.))))
    if forme == "deux_etages": return maxi(iles(n, 168, 226, 1.35, -.16), ties(62, add(mul(.4, L), mul(.35, M), mul(.08, P))))
    if forme == "arches": return add(grad(SOL - 60, SOL - 14, 1.5, .12), grad(SOL - 14, SOL + 62, 0., -.95), flat(mul(.25, L)), mul(1.7 * a, n("vol", 1.1, 1.15)), mul(.06, P))
    if forme == "creux": return mini(ties(128, add(mul(.25, L), mul(.2, M))), add(maxi(add(.06, mul(1.25, n("vol", .9, 1.5))), grad(14, 30, 1., -1.)), mul(.06, n("fin", 1., 1.))))
    if forme == "mer_de_sable": return ties(SOL, add(mul(.30 * a, add(.3, mul(-1., ab(mul(1.5, n("moyen", 1.2)))))), mul(.12, L)))
    raise KeyError(forme)
NOISES = {"large": (-9, [1, .6]), "moyen": (-7, [1, .55, .2]), "fin": (-5, [1, .6]), "vol": (-6, [1, .45])}
# ---------------------------------------------------------------- évaluation locale (approchée : même forme, autre tirage)
class Perlin:
    def __init__(s, seed): r = np.random.RandomState(seed); s.p = np.concatenate([r.permutation(256)] * 3); s.o = r.rand(3) * 256; a = np.array([[1,1,0],[-1,1,0],[1,-1,0],[-1,-1,0],[1,0,1],[-1,0,1],[1,0,-1],[-1,0,-1],[0,1,1],[0,-1,1],[0,1,-1],[0,-1,-1],[1,1,0],[0,-1,1],[-1,1,0],[0,-1,-1]], float); s.g = a
    def __call__(s, x, y, z):
        x, y, z = x + s.o[0], y + s.o[1], z + s.o[2]; X, Y, Z = np.floor(x).astype(int), np.floor(y).astype(int), np.floor(z).astype(int); x, y, z = x - X, y - Y, z - Z; X &= 255; Y &= 255; Z &= 255
        f = lambda t: t * t * t * (t * (t * 6 - 15) + 10); u, v, w = f(x), f(y), f(z); r = 0
        for i in (0, 1):
            for j in (0, 1):
                for k in (0, 1): g = s.g[s.p[s.p[s.p[X + i] + Y + j] + Z + k] & 15]; r = r + (g[..., 0] * (x - i) + g[..., 1] * (y - j) + g[..., 2] * (z - k)) * (u if i else 1 - u) * (v if j else 1 - v) * (w if k else 1 - w)
        return r
_N = {}
def noise_at(name, x, y, z):
    o0, amp = NOISES[name.split(":")[1]]
    if name not in _N: _N[name] = [[Perlin(h(name + str(q) + str(i), 1 << 30)) for i in range(len(amp))] for q in (0, 1)]
    n = len(amp); lo = 2. ** (n - 1) / (2. ** n - 1); vf = (1 / 6) / (.1 * (1 + 1 / n)); r = 0   # NormalNoise : deux bruits de Perlin, facteur 1,0181 entre eux
    for q, k in ((0, 1.), (1, 1.0181268882175227)):
        for i, a in enumerate(amp): f = 2. ** (o0 + i) * k; r = r + a * lo * .5 ** i * _N[name][q][i](x * f, y * f, z * f)
    return r * vf
def ev(d, x, y, z):
    if isinstance(d, (int, float)): return np.full(np.broadcast(x, y, z).shape, float(d))
    t = d["type"].split(":")[1]; e = lambda q: ev(q, x, y, z)
    if t in ("flat_cache", "interpolated"): return e(d["argument"])
    if t == "y_clamped_gradient": return np.clip((y - d["from_y"]) / (d["to_y"] - d["from_y"]), 0, 1) * (d["to_value"] - d["from_value"]) + d["from_value"]
    if t == "add": return e(d["argument1"]) + e(d["argument2"])
    if t == "mul": return e(d["argument1"]) * e(d["argument2"])
    if t == "min": return np.minimum(e(d["argument1"]), e(d["argument2"]))
    if t == "max": return np.maximum(e(d["argument1"]), e(d["argument2"]))
    if t == "abs": return np.abs(e(d["argument"]))
    if t == "shifted_noise": return noise_at(d["noise"], x * d["xz_scale"] + d["shift_x"], y * d["y_scale"], z * d["xz_scale"] + d["shift_z"])
    if t == "spline":
        c = e(d["spline"]["coordinate"]); P = d["spline"]["points"]; X = [p["location"] for p in P]; V = [p["value"] for p in P]; r = np.full(c.shape, V[0], float)
        for i in range(len(X) - 1): q = np.clip((c - X[i]) / (X[i + 1] - X[i]), 0, 1); r = np.where(c >= X[i], V[i] + (V[i + 1] - V[i]) * q * q * (3 - 2 * q), r)
        return r
    raise KeyError(t)
def volume(w, S=192, H=256, st=4):
    g = np.arange(0, S + 1, st, float); yy = np.arange(0, H + 1, st, float); d = ev(relief(w["id"], *w["relief"], w["mer"]), g[:, None, None], yy[None, :, None], g[None, None, :])
    from scipy.ndimage import zoom; return zoom(d, (S / len(g), H / len(yy), S / len(g)), order=1)[:S, :H, :S] > 0
if __name__ == "__main__":
    import sys; sys.path.insert(0, "."); from PIL import Image, ImageDraw; from donnees import W; from textures import hx
    S, H = 192, 256; tiles = []
    for w in [w for w in W if len(sys.argv) < 2 or w['relief'][0] in sys.argv[1]]:
        v = volume(w, S, H); A, B = hx(w["blocs"][0][3]) * .5 + hx(w["blocs"][0][4]) * .5, hx(w["blocs"][1][3]) * .5 + hx(w["blocs"][1][4]) * .5; sky = hx(w["ciel"]); img = np.tile(sky, (330, 384, 1)); mer = w["mer"]
        surf = v & ~np.roll(v, -1, 1); surf[:, -1] = 0
        # vue oblique : colonnes de l'arrière vers l'avant
        for z in range(S):
            for y in range(H):
                sy = 300 - y - 0 + (z - S) // 2 + 20
                if not 0 <= sy < 330: continue
                row = v[:, y, z]; m = row.copy(); col = np.where(surf[:, y, z][:, None], A, B * .72)
                if z < S - 1: vis = m
                shade = .62 + .38 * z / S; X = np.nonzero(m)[0]
                if len(X): img[sy, X * 2] = col[X] * shade; img[sy, X * 2 + 1] = col[X] * shade
                if mer and y == mer[1] - 1: X = np.nonzero(~m)[0]; c = np.array([60, 110, 200.]) if mer[0] == "water" else np.array([255, 110, 20.]); img[sy, X * 2] = img[sy, X * 2] * .35 + c * .65; img[sy, X * 2 + 1] = img[sy, X * 2 + 1] * .35 + c * .65
        im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)); ImageDraw.Draw(im).text((4, 4), f"{w['id']} {w['relief']}", fill=(0, 0, 0)); tiles.append(im.resize((320, 275)))
    c = Image.new("RGB", (320 * 6, 275 * 5)); [c.paste(t, (i % 6 * 320, i // 6 * 275)) for i, t in enumerate(tiles)]; c.save("/tmp/z.png")
