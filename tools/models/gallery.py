import sys, os, json, glob
from PIL import Image, ImageDraw
from jrender import render, load_textures
A = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets")
def resolve(name):
    m = json.load(open(os.path.join(A, "rebirth", "models", "block", name + ".json")))
    tex = dict(m.get("textures", {}))
    while "elements" not in m and "parent" in m:
        par = m["parent"]
        ns, p = par.split(":") if ":" in par else ("minecraft", par)
        if ns != "rebirth":
            if p.endswith("cube_all"):
                m = {"textures": tex, "elements": [{"from": [0,0,0], "to": [16,16,16], "faces": {f: {"texture": "#all"} for f in ("north","south","east","west","up","down")}}]}
                break
            if p.endswith("orientable") or p.endswith("cube"):
                tx = {"north":"#front" if "front" in tex else "#north","south":"#side" if "side" in tex else "#south","east":"#side" if "side" in tex else "#east","west":"#side" if "side" in tex else "#west","up":"#top" if "top" in tex else "#up","down":"#bottom" if "bottom" in tex else "#down"}
                m = {"textures": tex, "elements": [{"from": [0,0,0], "to": [16,16,16], "faces": {f: {"texture": t} for f, t in tx.items()}}]}
                break
            return None
        pm = json.load(open(os.path.join(A, "rebirth", "models", p + ".json")))
        t2 = dict(pm.get("textures", {})); t2.update(tex); tex = t2
        m = dict(pm); m["textures"] = tex
    m["textures"] = tex
    return m
names = sys.argv[2:] or sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(A, "rebirth", "models", "block", "*.json")))
S = 200; cols = 8
rows = (len(names) + cols - 1) // cols
out = Image.new("RGB", (S * cols, (S + 14) * rows), (25, 27, 32))
d = ImageDraw.Draw(out)
for i, n in enumerate(names):
    m = resolve(n)
    if m is None or "elements" not in m: continue
    try: im = render(m, load_textures(m, A), 35, 28, S)
    except Exception as e: print(n, e); continue
    x, y = (i % cols) * S, (i // cols) * (S + 14)
    out.paste(im, (x, y)); d.text((x + 3, y + S), n, fill=(200, 200, 200))
out.save(sys.argv[1])
