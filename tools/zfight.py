"""Faces coplanaires superposées (z-fighting) dans les modèles de blocs/objets Java. python3 tools/zfight.py [--fix]"""
import json, os, sys, glob, itertools
ROOT = "src/main/resources/assets/rebirth/models"
AX = {"west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1), "north": (2, -1), "south": (2, 1)}

def faces(el):
    f, t = el["from"], el["to"]
    out = []
    for d, fc in el.get("faces", {}).items():
        a, s = AX[d]
        c = t[a] if s > 0 else f[a]
        o = [i for i in range(3) if i != a]
        out.append((a, s, round(c, 4), (f[o[0]], t[o[0]], f[o[1]], t[o[1]]), d))
    return out

def load(path, seen=None):
    d = json.load(open(path))
    els = d.get("elements")
    if els is None and "parent" in d and d["parent"].startswith("rebirth:"):
        p = os.path.join(ROOT, d["parent"].split(":")[1] + ".json")
        if os.path.exists(p): return None   # le parent est vérifié pour lui-même
    return els

def check(path):
    els = load(path)
    if not els: return []
    bad = []
    F = []
    for i, el in enumerate(els):
        if "rotation" in el and el["rotation"].get("angle", 0) != 0: continue
        for fa in faces(el): F.append((i, fa))
    for (i, a), (j, b) in itertools.combinations(F, 2):
        if i == j or a[0] != b[0] or a[1] != b[1] or abs(a[2] - b[2]) > 1e-3: continue
        r, q = a[3], b[3]
        ox = min(r[1], q[1]) - max(r[0], q[0]); oy = min(r[3], q[3]) - max(r[2], q[2])
        if ox > 1e-3 and oy > 1e-3: bad.append((i, j, a[4], round(ox * oy, 3)))
    return bad

if __name__ == "__main__":
    tot = 0; files = 0
    for p in sorted(glob.glob(ROOT + "/**/*.json", recursive=True)):
        b = check(p)
        if b:
            files += 1; tot += len(b)
            if "-v" in sys.argv: print(os.path.relpath(p, ROOT), len(b), b[:4])
    print(files, "modèles,", tot, "paires de faces superposées")

EPS = 0.04

def _pairs(els):
    F = []
    for i, el in enumerate(els):
        if "rotation" in el and el["rotation"].get("angle", 0) != 0: continue
        for fa in faces(el): F.append((i, fa))
    for (i, a), (j, b) in itertools.combinations(F, 2):
        if i == j or a[0] != b[0] or a[1] != b[1] or abs(a[2] - b[2]) > 1e-3: continue
        r, q = a[3], b[3]
        ox = min(r[1], q[1]) - max(r[0], q[0]); oy = min(r[3], q[3]) - max(r[2], q[2])
        if ox > 1e-3 and oy > 1e-3: yield i, j, a, b

def fix_elements(els):
    """Supprime le z-fighting : face en double → retirée de l'élément du dessous ; détail posé à fleur → avancé de EPS."""
    for _ in range(6):
        changed = False
        done = set()
        for i, j, a, b in list(_pairs(els)):
            ax, s, d = a[0], a[1], a[4]
            if (i, d) in done or (j, d) in done: continue
            ra, rb = a[3], b[3]
            area = lambda r: (r[1] - r[0]) * (r[3] - r[2])
            if all(abs(x - y) < 1e-3 for x, y in zip(ra, rb)):
                els[i].get("faces", {}).pop(d, None)      # même face, même place : on garde celle du dessus (la plus récente)
                done.add((i, d)); changed = True; continue
            k = j if area(rb) <= area(ra) else i            # le plus petit est le détail
            el = els[k]
            key = "to" if s > 0 else "from"
            v = list(el[key]); v[ax] = round(v[ax] + EPS * s, 4)
            if -16 <= v[ax] <= 32:
                el[key] = v; done.add((k, d)); changed = True
        if not changed: break
    return els

def fix_file(path):
    d = json.load(open(path))
    if not d.get("elements"): return 0
    n0 = len(list(_pairs(d["elements"])))
    if not n0: return 0
    fix_elements(d["elements"])
    with open(path, "w") as fh: json.dump(d, fh, indent=1)
    return n0 - len(list(_pairs(d["elements"])))

if __name__ == "__main__" and "--fix" in sys.argv:
    n = sum(fix_file(p) for p in glob.glob(ROOT + "/**/*.json", recursive=True))
    print("corrigées :", n)
