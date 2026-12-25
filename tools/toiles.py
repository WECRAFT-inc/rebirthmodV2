"""Toiles du Meridian : rend les dessins de meridian/site/branding.js en textures du mod, avec tableaux, toiles suspendues et noms.
Usage : python3 tools/toiles.py [préfixe=meridian_]   (Google Chrome, node et la police Chakra Petch installés)"""
import json, os, re, subprocess, sys, tempfile
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."); A = os.path.join(R, "src/main/resources/assets/rebirth"); PRE = sys.argv[1] if len(sys.argv) > 1 else "meridian_"
js = "const fs=require('fs');const s=fs.readFileSync(process.argv[1],'utf8');const f=new Function(s+';return BRAND_PAINTINGS({})');console.log(JSON.stringify(f().filter(x=>x[0].startsWith(process.argv[2])).map(x=>[x[0],x[1],x[2],x[3]()])))"
L = json.loads(subprocess.run(["node", "-e", js, os.path.join(R, "meridian/site/branding.js"), PRE], capture_output=True, text=True, check=True).stdout)
NOMS = {"pointe": "Oriflamme en pointe du Meridian", "oriflamme": "Oriflamme du Meridian", "ecusson": "Écusson du Meridian", "banniere": "Bannière du Meridian", "logo": "Logotype du Meridian", "logo_clair": "Logotype du Meridian, version claire", "vertical": "Logotype vertical du Meridian", "monogramme": "Logo du Meridian"}
EN = {"pointe": "Meridian pointed pennant", "oriflamme": "Meridian oriflamme", "ecusson": "Meridian crest", "banniere": "Meridian banner", "logo": "Meridian logotype", "logo_clair": "Meridian logotype, light", "vertical": "Meridian stacked logotype", "monogramme": "Meridian mark"}
# une seule page : chaque dessin est rendu à 256 px par bloc puis réduit, le trait reste net à 64 px par bloc
SS, html, y, pos = 4, [], 0, []
for n, w, h, svg in L:
    W, H = w * 64, h * 64; pos.append((n, y, W, H)); html.append(f'<div style="position:absolute;left:0;top:{y}px;width:{W}px;height:{H}px">' + svg.replace("<svg ", f'<svg width="{W}" height="{H}" preserveAspectRatio="none" style="display:block" ', 1) + "</div>"); y += H
tmp = tempfile.mkdtemp(); Wm = max(p[2] for p in pos)
im = []
def shot(k, items):
    y0 = items[0][1]; h = items[-1][1] + items[-1][3] - y0; f = os.path.join(tmp, f"p{k}.html"); o = os.path.join(tmp, f"p{k}.png")
    open(f, "w").write("<meta charset=utf8><body style='margin:0;background:transparent'><div style='position:relative;top:%dpx'>%s</div>" % (-y0, "".join(html[pos.index(i)] for i in items)))
    subprocess.run(["google-chrome", "--headless=new", "--no-sandbox", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=%d" % SS, "--default-background-color=00000000", f"--window-size={max(Wm, 500)},{h}", f"--screenshot={o}", "file://" + f], check=True, capture_output=True)
    p = Image.open(o).convert("RGBA")
    for n, yy, W, H in items: im.append((n, W, H, p.crop((0, (yy - y0) * SS, W * SS, (yy - y0 + H) * SS)).resize((W, H), Image.LANCZOS)))
grp, cur = [], []
for p in pos:
    if cur and p[1] + p[3] - cur[0][1] > 1500: grp.append(cur); cur = []
    cur.append(p)
grp.append(cur)
for k, g in enumerate(grp): shot(k, g)
lang = {l: json.load(open(f"{A}/lang/{l}.json")) for l in ("fr_fr", "en_us")}; design = []
for (n, W, H, i), (n2, w, h, _) in zip(im, L):
    assert n == n2; pointe = "_pointe_" in n; d = "hanging" if pointe else "painting"
    if not pointe: i = Image.alpha_composite(Image.new("RGBA", i.size, (11, 19, 32, 255)), i)
    else: i.putalpha(i.getchannel("A").point(lambda a: 255 if a > 127 else 0))
    i.save(f"{A}/textures/{d}/{n}.png"); fam, k = n.rsplit("_", 1)
    design.append(f'            new Design("{n}", "{fam}", {w}, {h}, "textures/{d}/{n}.png")')
    f = fam[len("meridian_"):]
    for l, N in (("fr_fr", NOMS), ("en_us", EN)):
        lang[l][f"painting.rebirth.{n}.title"] = f"{N[f]} · {w}×{h}"; lang[l][f"painting.rebirth.{n}.author"] = "Équipage du Meridian" if l == "fr_fr" else "Crew of the Meridian"
    if not pointe: json.dump({"asset_id": f"rebirth:{n}", "width": w, "height": h}, open(os.path.join(R, f"src/main/resources/data/rebirth/painting_variant/{n}.json"), "w"))
for l in lang: open(f"{A}/lang/{l}.json", "w").write(json.dumps(lang[l], ensure_ascii=False, indent=2))
p = os.path.join(R, "src/main/java/fr/wecraft/rebirth/display/HangingDesigns.java"); s = open(p).read()
s = re.sub(r'            new Design\("meridian_[^\n]*\n', "", s); s = s.replace("public static final List<Design> ALL = List.of(\n", "public static final List<Design> ALL = List.of(\n" + ",\n".join(design) + ",\n"); open(p, "w").write(s)
os.makedirs("/tmp/kit", exist_ok=True); T = Image.new("RGB", (1900, 1330), (70, 74, 82)); x = y = 8; hm = 0
for n, W, H, i in im:
    if x + W > 1892: x = 8; y += hm + 8; hm = 0
    T.paste(i, (x, y), i); x += W + 8; hm = max(hm, H)
T.save("/tmp/kit/toiles.png"); print(len(im), "toiles", y + hm)
subprocess.run([sys.executable, os.path.join(R, "tools/models/display_icons.py")], check=True)
