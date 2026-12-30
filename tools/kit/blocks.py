"""Petits blocs de Rebirth : labo, passerelle, postes de travail, appareils muraux, cuves, tuyauterie.
python3 tools/kit/blocks.py [nom…] : construit, exporte en .obj (chargeur NeoForge) et range les aperçus dans /tmp/kit/b.
Repère : façade vers +z, bloc centré en x et z (−8…8), sol à y = 0 ; un appareil mural a son dos à z = −8."""
import sys
from kit import *
OUT = os.path.join(ROOT, "models", "block", "kit"); os.makedirs(OUT, exist_ok=True); os.makedirs("/tmp/kit/b", exist_ok=True)
ITEM = os.path.join(ROOT, "models", "item"); BLOCK = os.path.join(ROOT, "models", "block")
REG = {}
def reg(name=None, **kw):
    def d(f): REG[name or f.__name__] = (f, kw); return f
    return d

ANIMES = set()
def export(m, name, item=True, gui=None, hand=None, view=(24, 212), keep=False):
    """Les groupes animés quittent le bloc : un maillage à part (giant/anim_*.rbm) que le jeu fait bouger, et le modèle complet pour l'objet."""
    mob = m.g > 0
    if hand or not mob.any(): return ecrire(m, name, item, gui, hand, view, keep)
    A, G = m.a.copy(), m.g.copy(); m.a, m.g = A[~mob], G[~mob]; n = ecrire(m, name, False, gui, hand, view, keep)
    if item:
        m.a, m.g = A.copy(), G; ecrire(m, name + "_objet", item if isinstance(item, str) else name, gui, hand, view, keep)
    m.a, m.g, nm = A[mob].copy(), G[mob], m.name; m.name = "anim_" + name; m.rbm(); m.name, m.a, m.g = nm, A, G; ANIMES.add(name); return n
def ecrire(m, name, item=True, gui=None, hand=None, view=(24, 212), keep=False):
    """Écrit le .obj (sommets, UV, normales, couleurs d'ombre), le modèle JSON et, au besoin, celui de l'objet."""
    a = m.a; tn = a[:, 23] < 0; a[tn, 23:35] = np.tile((.247, .663, .706), 4); a = a.copy(); V, VT, VN, VC, F = {}, {}, {}, {}, {"kit": [], "kit_glow": [], "kit_glass": []}
    def ix(d, key): return d.setdefault(key, len(d) + 1)
    for q in a:
        n = q[20:23]; nn = ix(VN, (round(-float(n[0]), 3) + 0., round(float(n[1]), 3) + 0., round(-float(n[2]), 3) + 0.)); f = []
        for k_ in range(4):
            p = q[k_ * 3:k_ * 3 + 3]; c = q[23 + k_ * 3:26 + k_ * 3]
            f.append("%d/%d/%d/%d" % (ix(V, tuple(round(float(v), 4) + 0. for v in (.5 - p[0] / 16, p[1] / 16, .5 - p[2] / 16))), ix(VT, tuple(round(float(v), 5) for v in q[12 + k_ * 2:14 + k_ * 2])), nn, ix(VC, tuple(round(float(v), 2) for v in c) + (round(float(q[36]), 2),))))
        F["kit_glow" if q[35] > 0 else "kit_glass" if q[36] < .99 else "kit"].append("f " + " ".join(f))
    def wr(fn, mts):
        L = ["mtllib rebirth:models/block/kit/kit.mtl", "o kit"] + ["v %g %g %g" % v for v in V] + ["vt %g %g" % v for v in VT] + ["vn %g %g %g" % v for v in VN] + ["vc %g %g %g %g" % v for v in VC]
        for mt in mts:
            if F[mt]: L += ["usemtl " + ("kit_lampe" if mt == "kit_glow" and name == "ship_light" else mt)] + F[mt]   # le panneau prend la teinte de l'ambiance de bord
        open(os.path.join(OUT, fn + ".obj"), "w").write("\n".join(L) + "\n")
    glass = bool(F["kit_glass"]); wr(name, ("kit", "kit_glow"))
    if glass:   # vitres à part, avec leurs seuls sommets
        keep_ = [i for i in range(len(a)) if a[i][36] < .99 and a[i][35] <= 0]; V, VT, VN, VC, F = {}, {}, {}, {}, {"kit_glass": []}
        for q in a[keep_]:
            n = q[20:23]; nn = ix(VN, (round(-float(n[0]), 3) + 0., round(float(n[1]), 3) + 0., round(-float(n[2]), 3) + 0.)); F["kit_glass"].append("f " + " ".join("%d/%d/%d/%d" % (ix(V, tuple(round(float(v), 4) + 0. for v in (.5 - q[k_ * 3] / 16, q[k_ * 3 + 1] / 16, .5 - q[k_ * 3 + 2] / 16))), ix(VT, tuple(round(float(v), 5) for v in q[12 + k_ * 2:14 + k_ * 2])), nn, ix(VC, tuple(round(float(v), 2) for v in q[23 + k_ * 3:26 + k_ * 3]) + (round(float(q[36]), 2),))) for k_ in range(4)))
        wr(name + "_glass", ("kit_glass",))
    # icône : projection exacte des sommets, pour remplir la case en montrant la façade
    P = m.a[:, :12].reshape(-1, 3).astype(float); P = P * (-1, 1, -1) - (0, 8, 0); rx, ry = view; T = P @ (rotm("x", rx) @ rotm("y", ry)).T; lo, hi = T[:, :2].min(0), T[:, :2].max(0); s = min(3.9, 15.4 / float(max(hi - lo))); ct = -(lo + hi) / 2 * s
    ext = float(max(P.max(0) - P.min(0))); cy = float(P[:, 1].max() + P[:, 1].min()) / 2; r3 = lambda v: [round(float(q), 3) for q in v]; h1 = (min(.62, 9.5 / ext) if hand == "aim" else min(.4, 5.6 / ext)) if hand else min(.4, 7 / ext); h3 = min(.55, 9 / ext) if hand else min(.42, 7.5 / ext)
    disp = {"gui": {"rotation": [rx, ry, 0], "translation": r3((ct[0], ct[1], 0)), "scale": r3([s] * 3)}, "fixed": {"rotation": [0, 0 if hand else 180, 0], "translation": r3((0, -cy * min(1, 13 / ext), 0)), "scale": r3([min(1, 13 / ext)] * 3)}, "ground": {"translation": [0, 3, 0], "scale": r3([min(.5, 7 / ext)] * 3)}}
    if hand == "aim": disp.update({k_: {"translation": [0, 2.2, 0], "scale": r3([h3] * 3)} for k_ in ("thirdperson_righthand", "thirdperson_lefthand")}); disp.update({"firstperson_righthand": {"rotation": [0, 4, 0], "translation": [0, 2.6, 0], "scale": r3([h1] * 3)}, "firstperson_lefthand": {"rotation": [0, 4, 0], "translation": [0, 2.6, 0], "scale": r3([h1] * 3)}})
    elif hand: disp.update({k_: {"translation": [0, 2.8, .6], "scale": r3([h3] * 3)} for k_ in ("thirdperson_righthand", "thirdperson_lefthand")}); disp.update({k_: {"rotation": [6, 196, 0], "translation": [.6, 3.4, 0], "scale": r3([h1] * 3)} for k_ in ("firstperson_righthand", "firstperson_lefthand")})
    else: disp.update({"thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": r3([h3] * 3)}, "firstperson_righthand": {"rotation": [0, 215, 0], "translation": [0, 1, 0], "scale": r3([h1] * 3)}, "firstperson_lefthand": {"rotation": [0, 145, 0], "translation": [0, 1, 0], "scale": r3([h1] * 3)}})
    if keep: disp = json.load(open(os.path.join(ITEM, name + ".json")))["display"]   # armes : prise en main et visée d'origine
    if gui: disp.update(gui)
    tx = {"particle": "rebirth:block/kit_particle"}
    def ob(fn, rt): return {"loader": "neoforge:obj", "model": f"rebirth:models/block/kit/{fn}.obj", "automatic_culling": False, "shade_quads": True, "emissive_ambient": True, "ambientocclusion": False, "render_type": "minecraft:" + rt, "textures": tx}
    j = {"loader": "neoforge:composite", "ambientocclusion": False, "textures": tx, "children": {"corps": ob(name, "cutout"), "vitres": ob(name + "_glass", "translucent")}} if glass else ob(name, "cutout"); j["display"] = disp
    if hand:   # objet seul : pas de modèle de bloc, et une icône plate du même dessin pour les interfaces
        json.dump(j, open(os.path.join(ITEM, name + ".json"), "w"), indent=1); return len(a)
    json.dump(j, open(os.path.join(BLOCK, name + ".json"), "w"), indent=1)
    if item: json.dump({"parent": "rebirth:block/" + name}, open(os.path.join(ITEM, (item if isinstance(item, str) else name) + ".json"), "w"))
    return len(a)
open(os.path.join(OUT, "kit.mtl"), "w").write("newmtl kit\nKa 0 0 0\nKd 1 1 1\nmap_Kd rebirth:block/kit\n\nnewmtl kit_glow\nKa 1 1 1\nKd 1 1 1\nmap_Kd rebirth:block/kit\n\nnewmtl kit_glass\nKa 0 0 0\nKd 1 1 1\nmap_Kd rebirth:block/kit\n\nnewmtl kit_lampe\nKa 1 1 1\nKd 1 1 1\nneoforge_TintIndex 0\nmap_Kd rebirth:block/kit\n")

# ================================================================ pièces communes
def scr(m, x, y, z, w, hh, tex, rx=0, frame="dark", glow=True, ry=0, d=1.0, lip=.5, rz=0):
    """Écran encadré : boîtier chanfreiné, dalle lumineuse. (x, y, z) : centre de la dalle."""
    with m.at(x, y, z, rz=rz, rx=rx, ry=ry):
        m.cbox((-w / 2 - lip, -hh / 2 - lip, -d), (w / 2 + lip, hh / 2 + lip, -.02), frame, min(.6, lip), axis="z"); m.face(((-w / 2, -hh / 2, .03), (w / 2, -hh / 2, .03), (w / 2, hh / 2, .03), (-w / 2, hh / 2, .03)), tex, 1 if glow else 0, stretch=True)
        if glow and getattr(m, "vie", False):      # ligne de balayage qui parcourt la dalle
            with m.group("", (0, 0, 0), "y", 0, hh / 2 * .84, 0, (0, 1, 0)): m.box((-w / 2, -.14, .05), (w / 2, .14, .07), "led_white", faces=("south",), glow=True, alpha=.38)
def pad(m, x, y, z, w, d, tex, rx=0, base="white", ry=0, th=1):
    """Clavier ou tablette de commande posé sur un plan incliné."""
    with m.at(x, y, z, rx=rx, ry=ry): m.cbox((-w / 2 - .4, -th, -d / 2 - .4), (w / 2 + .4, 0, d / 2 + .4), base, .4); m.face(((-w / 2, .04, d / 2), (w / 2, .04, d / 2), (w / 2, .04, -d / 2), (-w / 2, .04, -d / 2)), tex, stretch=True)
def dec(m, x, y, z, w, hh, tex, glow=0, ry=0, rx=0):
    with m.at(x, y, z, rx=rx, ry=ry): m.face(((-w / 2, -hh / 2, 0), (w / 2, -hh / 2, 0), (w / 2, hh / 2, 0), (-w / 2, hh / 2, 0)), tex, glow, stretch=True)
def knob(m, x, y, z, r, c="steel", axis="z", L=.8): m.cyl(x, y, z, r, L, c, axis, 8)
def lamp(m, x, y, z, c, r=.6, axis="z", L=.6): m.cyl(x, y, z, r * 1.35, L * .6, "dark", axis, 8); m.cyl(x + (L * .4 if axis == "x" else 0), y + (L * .4 if axis == "y" else 0), z + (L * .4 if axis == "z" else 0), r, L, "led_" + c, axis, 8, glow=1)
import armures as AR
for f in ("blocks_lab.py", "blocks_bridge.py", "blocks_wall.py", "blocks_floor.py", "blocks_pipe.py", "blocks_items.py", "blocks_guns.py", "blocks_salles.py"):
    if os.path.exists(os.path.join(HERE, f)): exec(open(os.path.join(HERE, f)).read())

FIXES = ("power_panel", "deck_meter", "biowaste", "bridge_command_chair", "computer_desk", "toolkit", "meridian_model", "security_gate", "bridge_holotable", "card_reader")   # sans entité de bloc, ou déjà animés
FLAT = {"toolkit": "toolkit"}

if __name__ == "__main__":
    want = [a for a in sys.argv[1:] if not a.startswith("-")]; AT.reset(2048, 1280); names = [n for n in REG if not want or any(n == w or (w.endswith("*") and n.startswith(w[:-1])) for w in want)]; V = []
    from PIL import ImageDraw as ID
    for n in names:
        f, kw = REG[n]; m = Model(n); m.vie = not kw.get("hand") and not n.startswith(FIXES); m.D = kw.get("d") or (3 if kw.get("hand") else 2); f(m); m.bake(5, 0 if kw.get("floor", True) else -99) if not kw.get("hand") else m.bake(2, -99, .5); q = export(m, n, kw.get("item", True), kw.get("gui"), kw.get("hand"), kw.get("view", (24, 212)), kw.get("keep", False))
        if kw.get("hand") and not kw.get("keep") or n in FLAT: flat(m, FLAT.get(n, n), kw.get("view", (24, 212)))
        im = m.render(28, 24, 400, entity=0); ID.Draw(im).text((6, 4), f"{n} · {q}", fill=(255, 255, 255)); V.append(im); im2 = m.render(-150 if kw.get("back", True) else -30, 24, 400, entity=0); V.append(im2) if "-dos" in sys.argv else None
    AT.im.save(os.path.join(ROOT, "textures", "block", "kit.png")); Image.fromarray(PX.paint("steel", 16, 16, 1, np.ones((16, 16)), None, 0, None)).save(os.path.join(ROOT, "textures", "block", "kit_particle.png"))
    for i in range(0, len(V), 20): tile(V[i:i + 20], f"/tmp/kit/b/p{i // 20}.png", 5)
    if not want:      # quel maillage animé pour quel état de bloc
        T = {}; BS = os.path.join(ROOT, "blockstates")
        for f in sorted(os.listdir(BS)):
            j = json.load(open(os.path.join(BS, f))); L = []
            for k_, v in j.get("variants", {}).items():
                v = v[0] if isinstance(v, list) else v; n = v["model"].split("/")[-1]
                if n in ANIMES: L.append(dict(si=k_, m=n, x=v.get("x", 0), y=v.get("y", 0)))
            if L: T[f[:-5]] = L
        json.dump(T, open(os.path.join(ROOT, "giant", "anims.json"), "w"), indent=0); print(len(T), "blocs animés :", ", ".join(T))
    print(len(names), "modèles, atlas", AT.cur)
