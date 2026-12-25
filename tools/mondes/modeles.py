"""Modèles de blocs des planètes : cube à flancs, croix, touffe, liane, lampion, grappes de cristaux, tapis, haute tige, chute, dalle de feuilles."""
FACES = ("down", "up", "north", "south", "west", "east"); COTES = ("north", "south", "west", "east")
LUIT = {"neoforge_data": {"block_light": 13, "sky_light": 13}}
def boite(a, b, faces, **k): return dict({"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": faces}, **k)
def rot(axe, angle, o=(8, 8, 8), rescale=False): r = {"origin": list(o), "axis": axe, "angle": angle}; return dict(r, rescale=True) if rescale else r
def plan(x0, x1, y0, y1, angle, uv=(0, 0, 16, 16), t="#t", luit=False, axe="x", d=8.):
    """Plan vertical tourné autour de y."""
    f = {"uv": list(uv), "texture": t}; e = boite((x0, y0, d), (x1, y1, d), {"north": f, "south": f}, shade=False) if axe == "x" else boite((d, y0, x0), (d, y1, x1), {"west": f, "east": f}, shade=False)
    if angle: e["rotation"] = rot("y", angle, (8, 8, 8), abs(angle) == 45)
    return dict(e, **LUIT) if luit else e
def base(tex, els, rt="cutout", part="t", ao=True): m = {"parent": "minecraft:block/block", "render_type": "minecraft:" + rt, "textures": dict(tex, particle="#" + part), "elements": els}; return m if ao else dict(m, ambientocclusion=False)
def croix(t, luit=False): return base({"t": t}, [plan(.8, 15.2, 0, 16, 45, luit=luit), plan(.8, 15.2, 0, 16, 45, luit=luit, axe="z")], ao=False)
def touffe(t, luit=False, h=14):
    """Quatre plans croisés, deux grands et deux petits : le pied est dense vu de partout."""
    return base({"t": t}, [plan(1.2, 14.8, 0, h, 45, luit=luit), plan(1.2, 14.8, 0, h, 45, luit=luit, axe="z"), plan(2, 14, 0, h * .72, 0, luit=luit, d=5.5), plan(2, 14, 0, h * .72, 0, luit=luit, axe="z", d=10.5)], ao=False)
def liane(t, luit=False, bout=False): return base({"t": t}, [plan(0, 16, 5 if bout else 0, 16, 45, (0, 0, 16, 11) if bout else (0, 0, 16, 16), luit=luit), plan(0, 16, 5 if bout else 0, 16, 45, (0, 0, 16, 11) if bout else (0, 0, 16, 16), luit=luit, axe="z")], ao=False)
def lampion(t, tige=None):
    f = lambda u, v: {"uv": [u, v, u + 8, v + 8], "texture": "#t"}; els = [boite((4.5, 1.5, 4.5), (11.5, 8.5, 11.5), {"north": f(0, 0), "south": f(8, 0), "west": f(0, 8), "east": f(8, 8), "up": f(0, 0), "down": f(8, 8)}, shade=False, **LUIT), boite((6, .3, 6), (10, 1.5, 10), {k: {"uv": [2, 2, 6, 3 if k in COTES else 6], "texture": "#t"} for k in FACES if k != "up"}, shade=False, **LUIT), boite((6, 8.5, 6), (10, 9.8, 10), {k: {"uv": [1, 6, 5, 7 if k in COTES else 10], "texture": "#t"} for k in FACES if k != "down"})]
    return base({"t": t, **({"f": tige} if tige else {})}, els + ([plan(4, 12, 9.8, 16, 45, (4, 0, 12, 6.2), "#f"), plan(4, 12, 9.8, 16, 45, (4, 0, 12, 6.2), "#f", axe="z")] if tige else [boite((7.5, 9.8, 7.5), (8.5, 16, 8.5), {k: {"uv": [0, 7, 1, 13], "texture": "#t"} for k in COTES})]))
def prisme(x, z, w, h, axe=None, angle=0, y0=-.5, k=0, bouts=2, luit=True):
    """Aiguille de cristal à facettes : un fût et une pointe en gradins."""
    e = []; o = (x, 0, z); y = y0; larg = w; F = lambda i: ((i + k) % 4) * 4
    for n in range(bouts + 1):
        d = h if n == 0 else max(.8, w * (.62 if n == 1 else .5)); a = larg / 2; v1, v0 = 16 - min(16, max(0, y) * .8), 16 - min(16, (y + d) * .8)
        if n: v0, v1 = max(0, v0 - 1), max(1, v1 - 1)
        f = {c: {"uv": [F(i), round(v0, 2), F(i) + 4, round(max(v1, v0 + .6), 2)], "texture": "#t"} for i, c in enumerate(COTES)}; f["up"] = {"uv": [F(0), 0, F(0) + 4, 4], "texture": "#t"}
        q = boite((x - a, y, z - a), (x + a, y + d, z + a), f, **(dict(shade=True, **LUIT) if luit else {}))
        if axe and angle: q["rotation"] = rot(axe, angle, o)
        e.append(q); y += d; larg *= .56 if n == 0 else .5
    return e
GRAPPES = {   # x, z, largeur, hauteur, axe, angle
 "a": [(8, 8, 4.6, 12, None, 0), (4.5, 6.5, 3, 7.5, "z", 22.5), (11.6, 9.4, 3, 8, "z", -22.5), (8.6, 11.8, 2.6, 6, "x", 22.5), (7, 4, 2.4, 5, "x", -22.5), (3, 11, 1.8, 3.4, "z", 22.5)],
 "b": [(7, 9, 3.6, 9.5, "z", 22.5), (10, 7, 4, 11, "x", -22.5), (11.5, 11.5, 2.6, 6.5, "x", 22.5), (4.4, 4.8, 2.4, 5, "x", -22.5), (4, 12, 2, 4, None, 0)],
 "c": [(8, 8, 5.6, 5, None, 0), (4, 9, 3.4, 4, "z", 22.5), (12, 7, 3.4, 4.4, "z", -22.5), (9, 12.4, 3, 3.4, "x", 22.5), (6.6, 3.6, 3, 3.6, "x", -22.5), (12, 12, 2, 2.4, None, 0), (3.4, 4, 2, 2, None, 0)],
 "d": [(8, 8, 5.4, 21, None, 0), (4.4, 8.6, 3.6, 12, "z", 22.5), (11.4, 6.8, 3.4, 10, "z", -22.5), (9.4, 12, 3, 8, "x", 22.5), (6.4, 4, 2.6, 6.5, "x", -22.5)]}
def cristal(t, forme): return base({"t": t}, [q for i, p in enumerate(GRAPPES[forme]) for q in prisme(*p, k=i)])
def cube(tex, rt=None, lueur=None):
    m = {"parent": "minecraft:block/block", "textures": dict(tex, particle=tex.get("side", tex.get("all")))}; pick = lambda f: "#all" if "all" in tex else "#top" if f == "up" else "#bottom" if f == "down" else "#side"
    if rt or lueur: m["render_type"] = "minecraft:" + (rt or "cutout")
    e = [boite((0, 0, 0), (16, 16, 16), {f: {"texture": pick(f), "cullface": f} for f in FACES})]
    if lueur: m["textures"]["glow"] = lueur; e.append(boite((0, 0, 0), (16, 16, 16), {f: {"texture": "#glow", "cullface": f} for f in FACES}, shade=False, neoforge_data={"block_light": 15, "sky_light": 15}))
    m["elements"] = e; return m
def luisant(t): return {"parent": "minecraft:block/block", "textures": {"all": t, "particle": t}, "elements": [boite((0, 0, 0), (16, 16, 16), {f: {"texture": "#all", "cullface": f} for f in FACES}, shade=False, neoforge_data={"block_light": 15, "sky_light": 15})]}
def tapis(t, h=1, luit=False): return base({"t": t}, [boite((0, 0, 0), (16, h, 16), {f: dict({"texture": "#t", "uv": [0, 0, 16, 16] if f in ("up", "down") else [0, 16 - h, 16, 16]}, **({"cullface": f} if f != "up" else {})) for f in FACES}, **(dict(shade=False, **LUIT) if luit else {}))])
def chute(t, bas=False):
    """Nappe qui tombe : deux lames croisées qui tiennent toute la case, et un bouillonnement au pied."""
    e = [plan(0, 16, 0, 16, 45, luit=True), plan(0, 16, 0, 16, 45, luit=True, axe="z")]; e += [plan(1, 15, 0, 16, 0, luit=True, d=5), plan(1, 15, 0, 16, 0, luit=True, axe="z", d=11)]
    if bas: e.append(dict(boite((-2, .2, -2), (18, .2, 18), {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}}, shade=False), **LUIT))
    return base({"t": t}, e, "translucent", ao=False)
FACING = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90}}
def variantes_faces(modeles, poids=None):
    """Blockstate à six faces, une grappe tirée au sort, tournée au hasard au sol et au plafond."""
    return {"variants": {f"facing={f}": [dict({"model": m, "weight": (poids or [1] * len(modeles))[i]}, **{k: v for k, v in r.items() if k != "y"}, **({"y": y} if y else {})) for i, m in enumerate(modeles) for y in ((0, 90, 180, 270) if f in ("up", "down") else (r.get("y", 0),))] for f, r in FACING.items()}}
