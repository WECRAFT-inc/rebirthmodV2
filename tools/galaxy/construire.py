"""Construit la base de données de la galaxie réelle et le catalogue de navigation du jeu.
python3 construire.py  →  meridian/shared/galaxie-reelle.json (base complète)
                          meridian/shared/nav-default.json  (catalogue de navigation, source du mod et du Meridian)
                          meridian/shared/nav-ancien.json    (ancien catalogue, conservé)"""
import json, math, os, hashlib, shutil
from donnees import SYSTEMES
from details import DETAILS
import route

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "meridian", "shared")
CRUISE = 40.0
AU = CRUISE * 1800          # 1 UA = 30 min à la croisière
ANCHOR = (0.0, 100.0, 0.0)

def h(s, n):  # pseudo-aléatoire reproductible
    return int(hashlib.md5(s.encode()).hexdigest(), 16) % n

def star_color(teff):
    if teff >= 7500: return "#cad8ff"
    if teff >= 6000: return "#f4f6ff"
    if teff >= 5300: return "#fff1b0"
    if teff >= 4000: return "#ffc070"
    return "#ff9a6a"

def radius_est(m, r):
    if r: return r, False
    if m < 2: return m ** 0.27, True
    if m < 15: return 1.0 * m ** 0.55, True
    if m < 60: return 4.0 + (m - 15) * 0.05, True
    return min(12.5, 11.0 + (m / 318.0) * 0.4), True

def kind(m, r):
    if r >= 6 or m >= 60: return "géante gazeuse"
    if r >= 3 or m >= 15: return "géante de glaces / Neptune"
    if r >= 1.6 or m >= 5: return "super-Terre / mini-Neptune"
    return "rocheuse"

def style_for(pid, m, r, teq):
    k = kind(m, r)
    if k == "géante gazeuse":
        if teq > 900: return "gas_orange"
        return ["gas_orange", "gas_pale", "gas_purple", "gas_blue"][h(pid, 4)] if teq < 300 else "gas_pale"
    if k.startswith("géante de glaces"):
        return "gas_blue" if teq > 400 else ["ice_cyan", "ice_blue"][h(pid, 2)]
    if teq > 900: return "lava"
    if teq > 600: return ["lava", "io"][h(pid, 2)]
    if teq > 380: return ["rocky_grey", "rocky_dark", "desert_red", "toxic_yellow"][h(pid, 4)]
    if teq > 240: return ["rocky_dark", "desert_red", "tidal", "ocean_cold"][h(pid, 4)]
    if teq > 170: return ["ice_grey", "ice_white", "ocean_ice"][h(pid, 3)]
    return ["ice_white", "ice_grey", "ice_blue"][h(pid, 3)]

def atm_color(style):
    return {"lava": "#ff9a50", "io": "#ffd080", "earth": "#8cc8ff", "ocean": "#7ab8ff", "ocean_cold": "#9ad0e8", "ocean_ice": "#a8d8ff",
            "tidal": "#c8d0e0", "desert_red": "#ffb08a", "toxic_yellow": "#f0e080", "gas_orange": "#ffd0a0", "gas_pale": "#f0e8d0",
            "gas_purple": "#d8c0ff", "gas_blue": "#a8c8ff"}.get(style, "#c8ccd8")

def fmt(v, d=2):
    s = f"{v:.{d}f}"
    return (s.rstrip("0").rstrip(".") if "." in s else s).replace(".", ",")

def build():
    base = {"version": 1, "source": "Valeurs publiées arrondies (NASA Exoplanet Archive et littérature, état des connaissances mi-2026). "
            "Les caractéristiques de jeu des fiches détaillées sont des hypothèses cohérentes, signalées comme telles.",
            "echelle": {"ua_blocs": AU, "croisiere_blocs_s": CRUISE, "loi_distance": "a_jeu = a^0,6 UA", "periode_terre_h": 48},
            "systemes": []}
    lieux = route.places(); chemin = [q for l in route.ETAPES for q in l]
    cat = {"version": 7, "jump": dict(route.SAUTS), "ship": {"x": ANCHOR[0], "y": ANCHOR[1], "z": ANCHOR[2], "cruise": CRUISE}, "start": route.DEPART, "goal": route.ARRIVEE, "prevu": list(route.PREVU), "egares": list(route.ETAPES[1]),
           "routes": [list(e) for e in route.couloirs()], "systems": [], "perdus": []}
    total = detailed = 0
    for (sid, sname, spec, teff, rs, ms, ra, dec, dist, snote), planets in SYSTEMES:
        rar, der = math.radians(ra), math.radians(dec)
        X, Y, Z = dist * math.cos(der) * math.cos(rar), dist * math.cos(der) * math.sin(rar), dist * math.sin(der)
        star_size = max(420.0, 2000.0 * rs ** 0.6)
        star_pos = [ANCHOR[0], ANCHOR[1], ANCHOR[2] - AU * 0.8]
        sys_db = {"id": sid, "nom": sname, "etoile": {"type": spec, "teff_K": teff, "rayon_Rsol": rs, "masse_Msol": ms},
                  "distance_al": dist, "ad_deg": ra, "dec_deg": dec, "xyz_al": [round(X, 2), round(Y, 2), round(Z, 2)],
                  "note": snote, "planetes": []}
        sys_cat = {"id": sid, "name": sname, "star": spec, "color": star_color(teff), "description": snote or f"Étoile {spec} à {fmt(dist,1)} al.",
                   "x": lieux.get(sid, (0, 0))[0], "y": lieux.get(sid, (0, 0))[1], "real": dist, "planets": [], "fields": [],
                   "suns": [{"name": sname if sid != "sol" else "Soleil", "color": star_color(teff), "pos": star_pos, "size": round(star_size)}]}
        for (pid, pname, a, per, m, mmin, r, teq, status, pnote) in planets:
            total += 1
            R, rest = radius_est(m, r)
            g = m / (R * R)
            k = kind(m, R)
            d = DETAILS.get(pid)
            ag = AU * a ** 0.6
            per_h = 48 * (ag / AU) ** 1.5
            phase = h(pid + "phase", 360)
            entry = {"id": pid, "nom": pname, "statut": status, "type": k, "a_UA": a, "periode_j": per,
                     ("masse_min_Mterre" if mmin else "masse_Mterre"): m,
                     ("rayon_estime_Rterre" if rest else "rayon_Rterre"): round(R, 2),
                     "gravite_g" + ("_estimee" if rest or mmin else ""): round(g, 2), "teq_K": teq, "note": pnote,
                     "rethium": d is None}
            style = style_for(pid, m, R, teq)
            info = [{"k": "Type", "v": k, "show": True},
                    {"k": "Distance à l'étoile", "v": fmt(a, 3) + " UA", "show": True},
                    {"k": "Année", "v": (fmt(per, 1) + " jours") if per < 1000 else (fmt(per / 365.25, 1) + " ans"), "show": True},
                    {"k": "Masse", "v": ("≥ " if mmin else "") + fmt(m, 2) + " M⊕", "show": True},
                    {"k": "Rayon", "v": ("≈ " if rest else "") + fmt(R, 2) + " R⊕", "show": True}]
            p = {"id": pid, "name": pname, "size": round(max(120, min(2400, 364 * R ** 0.75))), "spin": round(0.2 + h(pid, 60) / 100, 2),
                 "ring": pid in ("saturne", "uranus"), "orbit": {"center": star_pos, "radius": round(ag), "periodHours": round(per_h, 3),
                 "phase": phase, "incl": round((h(pid + "i", 60) - 30) / 10, 1)}}
            p["pos"] = [round(star_pos[0] + ag * math.cos(math.radians(phase)), 1), star_pos[1], round(star_pos[2] + ag * math.sin(math.radians(phase)), 1)]
            if d:
                detailed += 1
                entry.update({"fiche": {k2: v for k2, v in d.items() if k2 not in ("dimension", "style", "couleur", "monde", "loi", "fiche")}, "installation": d["fiche"]})
                style = d["style"]
                p.update({"style": style, "atmosphere": d["couleur"], "dimension": d["dimension"] if d["dimension"] != "rebirth:rethium" else "rebirth:" + pid, "rethium": False,
                          "env": {"g": d["g"], "t": d["t"], "atm": d["atm"]}, "fiche": d["fiche"]})
                atm_total = sum(d["atm"].values())
                info = [{"k": d.get("monde", "Particularité"), "v": d["particularites"][0], "show": True},
                        {"k": "Gravité", "v": fmt(d["g"], 2) + " g", "show": True},
                        {"k": "Température", "v": "≈ " + fmt(d["t"], 0) + " °C", "show": True},
                        {"k": "Atmosphère", "v": ("traces de " + ", ".join(k3 for k3 in d["atm"]) if atm_total < .5 else ", ".join(k3 for k3 in d["atm"])) if d["atm"] else "aucune", "show": True},
                        {"k": "Pression", "v": f"{fmt(atm_total, 1)} kPa", "show": True, "sol": True},
                        {"k": "Respirable", "v": d["respirable"], "show": True, "sol": True},
                        {"k": "Zone habitable", "v": d["zone_habitable"], "show": True},
                        # ce qui suit ne se sait qu'une fois posé : l'analyseur de terrain le révèle (« sol »)
                        *({"k": k4, "v": v4, "show": True, "sol": True} for k4, v4 in [("À voir", " : ".join(d["merveille"])), ("Dangers", " ; ".join(d["catastrophes"])), ("Abonde", d["fiche"]["abonde"]), ("Manque", d["fiche"]["manque"]), ("S'y installer", d["fiche"]["prix"])]
                          + ([("Conseil", d["conseil"]), ("À rapporter", ", ".join(d["ressources"]))] if d.get("conseil") else []))] + info
                if d.get("lore"): info.insert(0, {"k": "Meridian", "v": d["lore"], "show": True})
            else:
                p.update({"style": style, "atmosphere": atm_color(style), "dimension": "rebirth:rethium", "rethium": True})
                info.insert(0, {"k": "Statut", "v": "Envahie par le Rethium : approche déconseillée", "show": True})
            if status != "confirmée": info.append({"k": "Existence", "v": status, "show": True})
            p["info"] = info
            sys_db["planetes"].append(entry)
            sys_cat["planets"].append(p)
        if sid == "sol":
            ag = AU * 2.7 ** 0.6
            sys_cat["fields"].append({"id": "ceinture_sol", "name": "Ceinture principale", "pos": [round(star_pos[0] + ag), round(star_pos[2])], "radius": 2500, "density": "forte", "show": True})
        if sid == "epsilon_eridani":
            ag = AU * 3.0 ** 0.6
            sys_cat["fields"].append({"id": "ceinture_eps_eri", "name": "Ceinture intérieure", "pos": [round(star_pos[0] - ag), round(star_pos[2])], "radius": 2200, "density": "forte", "show": True})
        base["systemes"].append(sys_db)
        if sid in lieux: cat["systems"].append(sys_cat)
        else: cat["perdus"].append([sid, sname])
    cat["systems"].sort(key=lambda s: chemin.index(s["id"]))
    base["totaux"] = {"systemes": len(SYSTEMES), "planetes": total, "fiches_detaillees": detailed, "envahies_rethium": total - detailed}
    return base, cat

if __name__ == "__main__":
    base, cat = build()
    old = os.path.join(ROOT, "nav-default.json"), os.path.join(ROOT, "nav-ancien.json")
    if not os.path.exists(old[1]): shutil.copy(old[0], old[1])
    json.dump(base, open(os.path.join(ROOT, "galaxie-reelle.json"), "w"), ensure_ascii=False, indent=1)
    json.dump(cat, open(old[0], "w"), ensure_ascii=False, indent=1)
    print(base["totaux"])
