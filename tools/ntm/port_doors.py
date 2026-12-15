"""Portage des portes de NTM Doors (LGPL-3.0, dérivé de HBM's Nuclear Tech Mod) sur notre système de portes.

  python3 tools/ntm/port_doors.py <ntmdoors.jar dézippé> <decls.json>

decls.json vient de tools/ntm/interp.py (rejoue l'initialiseur de com.ntmdoors.door.DoorDecls sorti par javap).
Copie modèles OBJ, textures et sons, et écrit door/NtmDoorData.java (déclarations : taille, durées, animations
par groupe, sons, habillages).
"""
import json, os, shutil, sys

SRC, DECLS = sys.argv[1], sys.argv[2]
ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main")
A = os.path.join(ROOT, "resources", "assets", "rebirth")
J = os.path.join(ROOT, "java", "fr", "wecraft", "rebirth", "door", "NtmDoorData.java")
NA = os.path.join(SRC, "assets", "ntmdoors")

NAMES = {
    "vault_door": "Porte d'abri (coffre-fort)", "secure_access_door": "Porte d'accès sécurisé",
    "sliding_blast_door": "Porte blindée coulissante", "qe_sliding_door": "Porte coulissante de labo",
    "qe_sliding_panel": "Panneau coulissant de labo", "fire_door": "Porte coupe-feu",
    "sliding_seal_door": "Porte étanche coulissante", "round_airlock_door": "Porte ronde de sas",
    "cargo_door": "Porte de fret", "large_vehicle_door": "Porte de hangar à véhicules",
    "qe_containment": "Porte de confinement", "water_door": "Porte étanche à volant", "test_door": "Porte de chambre d'essai",
    "blast_shutter": "Volet blindé", "office_door_1": "Porte de bureau (panneaux)", "office_door_2": "Porte de bureau (vitrée)",
    "office_door_3": "Porte de bureau (pleine)", "office_door_1_double": "Double porte de bureau (panneaux)",
    "office_door_2_double": "Double porte de bureau (vitrée)", "office_door_3_double": "Double porte de bureau (pleine)",
    "office_door_1_double_3x3": "Grande double porte de bureau (panneaux)", "office_door_2_double_3x3": "Grande double porte de bureau (vitrée)",
    "office_door_3_double_3x3": "Grande double porte de bureau (pleine)",
}
SKIP = {"silo_hatch", "silo_hatch_large", "blast_door", "transition_seal"}

decls = json.load(open(DECLS))["decls"]
os.makedirs(f"{A}/models/ntm", exist_ok=True)
os.makedirs(f"{A}/textures/ntm/doors", exist_ok=True)
os.makedirs(f"{A}/sounds/ntm", exist_ok=True)

def snd(o):
    return o["args"][0] if isinstance(o, dict) and o.get("cls") == "sound" else None

def jstr(s): return "null" if s is None else '"' + s.replace('"', '\\"') + '"'
def jf(v): return repr(float(v)) + "f"

out, sounds_used = [], set()
for d in decls:
    did = d["args"][0]
    if did in SKIP or did not in NAMES: continue
    c = {}
    anims, skins, part_tex = [], [], {}
    snd_open, snd_close, cues = [None, None, None], [None, None, None], []
    for name, args in d["calls"]:
        if name == "anim":
            grp, lst = args
            for a in lst:
                if a["cls"] in ("translate", "constantTranslate"):
                    x, y, z = a["args"][:3]
                    s, e = (a["args"][3], a["args"][4]) if a["cls"] == "translate" else (0, 1)
                    anims.append((grp, 0, x, y, z, 0, 0, 0, 0, s, e, a["cls"].startswith("constant")))
                elif a["cls"] in ("rotate", "constantRotate"):
                    ang, x, y, z, px, py, pz = a["args"][:7]
                    s, e = (a["args"][7], a["args"][8]) if a["cls"] == "rotate" else (0, 1)
                    anims.append((grp, 1, x, y, z, ang, px, py, pz, s, e, a["cls"].startswith("constant")))
        elif name == "skins":
            skins = list(dict.fromkeys(x for x in args[0] if x))
        elif name == "partTexture":
            part_tex[args[0]] = args[1]
        elif name == "partSkin":
            part_tex[args[0]] = args[1][0]
        elif name == "sounds":
            snd_open = snd_close = [snd(x) for x in args]
        elif name == "soundsOpen": snd_open = [snd(x) for x in args]
        elif name == "soundsClose": snd_close = [snd(x) for x in args]
        elif name == "soundCue": cues.append((args[0], snd(args[1]), bool(args[2]), bool(args[3])))
        else: c[name] = args
    model = c["modelPath"][0].split("/")[-1]
    tex0 = c["modelPath"][1].split("/")[-1]
    if not skins:
        # habillages des portes de bureau : toutes les textures « <modèle>_<couleur>.png »
        base = tex0[:-4]
        skins = ["textures/models/doors/" + tex0] + sorted("textures/models/doors/" + f for f in os.listdir(f"{NA}/textures/models/doors") if f.startswith(base + "_") and f[len(base) + 1:-4].isalnum() and len(f[len(base) + 1:-4]) == 6)
    fp = c["footprint"]
    w, h = fp[1] - fp[0] + 1, fp[3] + 1
    off = c.get("modelOffset", [0, 0, 0])
    yaw = c.get("modelYaw", [0.0])[0]
    t_open, t_close = c["times"]
    vol = c.get("soundVolume", [1.0])[0]
    for s in snd_open + snd_close + [x[1] for x in cues]:
        if s: sounds_used.add(s)
    shutil.copy(f"{NA}/models/doors/{model}", f"{A}/models/ntm/{model}")
    for sk in skins + list(part_tex.values()):
        shutil.copy(f"{NA}/{sk}", f"{A}/textures/ntm/doors/{sk.split('/')[-1]}")
    out.append(dict(id=did, name=NAMES[did], w=w, h=h, minX=fp[0], open=t_open, close=t_close, yaw=yaw, off=off, model=model,
                    skins=[s.split("/")[-1] for s in skins], part={k: v.split("/")[-1] for k, v in part_tex.items()},
                    anims=anims, so=snd_open, sc=snd_close, cues=cues, vol=vol))

for s in sounds_used:
    shutil.copy(f"{NA}/sounds/doors/{s}.ogg", f"{A}/sounds/ntm/{s}.ogg")
sj = f"{A}/sounds.json"
d = json.load(open(sj))
for s in sorted(sounds_used):
    d["ntm." + s] = {"category": "block", "subtitle": "subtitles.rebirth.ntm_door", "sounds": [{"name": "rebirth:ntm/" + s}]}
json.dump(d, open(sj, "w"), indent=2)

L = []
L.append("package fr.wecraft.rebirth.door;\n")
L.append("import java.util.List;\nimport java.util.Map;\n")
L.append("/**\n * Portes reprises de NTM Doors (LGPL-3.0, d'après HBM's Nuclear Tech Mod) : déclarations générées par\n * tools/ntm/port_doors.py — ne pas modifier à la main. Voir assets/rebirth/ntm/NOTICE.txt.\n */")
L.append("public final class NtmDoorData {\n    private NtmDoorData() {}\n")
L.append("    /** Mouvement d'un groupe du modèle : translation (x,y,z) ou rotation (angle autour de x,y,z, pivot p), entre start et end (0..1). */")
L.append("    public record Anim(boolean rotate, float x, float y, float z, float angle, float px, float py, float pz, float start, float end, boolean constant) {")
L.append("        public float progress(float t) {\n            if (constant) return 1f;\n            float span = end - start;\n            if (span <= 0) return t >= end ? 1f : 0f;\n            float k = Math.max(0f, Math.min(1f, (t - start) / span));\n            return k * k * (3 - 2 * k);\n        }\n    }")
L.append("    /** Son joué à un tick donné de la manœuvre. */")
L.append("    public record Cue(int tick, String sound, boolean onOpen, boolean onClose) {}")
L.append("    /** Une porte : taille (w×h), case centrale (minX), durées, modèle et habillages, mouvements, sons {début, boucle, fin}. */")
L.append("    public record Decl(String id, String name, int w, int h, int minX, int openTicks, int closeTicks, float yaw, float ox, float oy, float oz,")
L.append("                       String model, List<String> skins, Map<String, String> partTextures, Map<String, List<Anim>> anims,")
L.append("                       String[] openSounds, String[] closeSounds, List<Cue> cues, float volume) {}\n")
L.append("    public static final List<Decl> ALL = List.of(")
items = []
for o in out:
    groups = {}
    for a in o["anims"]: groups.setdefault(a[0], []).append(a)
    an = ", ".join(f'Map.entry("{g}", List.of(' + ", ".join(
        f"new Anim({'true' if a[1] else 'false'}, {jf(a[2])}, {jf(a[3])}, {jf(a[4])}, {jf(a[5])}, {jf(a[6])}, {jf(a[7])}, {jf(a[8])}, {jf(a[9])}, {jf(a[10])}, {'true' if a[11] else 'false'})" for a in lst) + "))"
        for g, lst in groups.items())
    pt = ", ".join(f'Map.entry("{k}", "{v}")' for k, v in o["part"].items())
    cues = ", ".join(f"new Cue({int(cq[0])}, {jstr(cq[1])}, {str(cq[2]).lower()}, {str(cq[3]).lower()})" for cq in o["cues"])
    items.append(f'        new Decl("{o["id"]}", {jstr(o["name"])}, {o["w"]}, {o["h"]}, {o["minX"]}, {o["open"]}, {o["close"]}, {jf(o["yaw"])}, '
                 f'{jf(o["off"][0])}, {jf(o["off"][1])}, {jf(o["off"][2])},\n            "{o["model"]}", List.of({", ".join(jstr(s) for s in o["skins"])}), Map.ofEntries({pt}),\n'
                 f'            Map.ofEntries({an}),\n            new String[]{{{", ".join(jstr(s) for s in o["so"])}}}, new String[]{{{", ".join(jstr(s) for s in o["sc"])}}}, List.of({cues}), {jf(o["vol"])})')
L.append(",\n".join(items))
L.append("    );\n")
L.append("    public static Decl byId(String id) {\n        for (Decl d : ALL) if (d.id().equals(id)) return d;\n        return null;\n    }\n}")
open(J, "w").write("\n".join(L) + "\n")
print(len(out), "portes ;", len(sounds_used), "sons :", sorted((o["id"], f'{o["w"]}x{o["h"]}') for o in out))
