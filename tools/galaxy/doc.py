"""Fiche lisible de la route et de la base de systèmes réels, pour le projet : python3 tools/galaxy/doc.py > galaxie.md"""
import importlib.util, json, os
ICI = os.path.dirname(os.path.abspath(__file__)); S = os.path.join(ICI, "..", "..", "meridian", "shared")
def charge(n): sp = importlib.util.spec_from_file_location(n, os.path.join(ICI, n + ".py")); m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m); return m
route = charge("route"); base = json.load(open(os.path.join(S, "galaxie-reelle.json"))); nav = json.load(open(os.path.join(S, "nav-default.json")))
etape = {q: i for i, l in enumerate(route.ETAPES) for q in l}; nom = {s["id"]: s["name"] for s in nav["systems"]}; vois = {}
for a, b in nav["routes"]: vois.setdefault(a, []).append(b); vois.setdefault(b, []).append(a)
fr = lambda v, n=2: f"{v:.{n}f}".rstrip("0").rstrip(".").replace(".", ",").replace("-", "−")
out = ["# Galaxie de Rebirth", "", f"Tout vient d'astres réels. La base compte {len(base['systemes'])} systèmes et {sum(len(s['planetes']) for s in base['systemes'])} planètes (valeurs publiées) ; la navigation n'en garde que {len(nav['systems'])}, reliés par des couloirs sans Rethium. {sum(1 for s in nav['systems'] for p in s['planets'] if not p.get('rethium'))} planètes ont un monde où descendre, toutes les autres sont envahies.", "",
       "Fichiers du dépôt : `meridian/shared/galaxie-reelle.json` (base), `meridian/shared/nav-default.json` (route), tous deux écrits par `python3 tools/galaxy/construire.py` à partir de `tools/galaxy/route.py` et `tools/mondes/fiches.py`. Cette page : `python3 tools/galaxy/doc.py`.", "",
       "## La route du Meridian III", "", f"Le plan tenait en un saut : du Soleil à Alpha du Centaure, 4,4 al, par le dernier passage libre. Au départ, la charge en Rethium du système solaire s'emballe ; le saut est précipité, dévié, et le vaisseau ressort vers Gliese 581, Luyten ou Ross 128 (au hasard, ou au choix d'un organisateur). Le passage direct s'est refermé : Alpha est à huit sauts, par les couloirs restés libres. Trois voies se croisent ; celle du milieu passe par l'exotite, celles des bords par l'eau, les vivres et les métaux. Un saut coûte {fr(nav['jump']['fuelPerLy'])} g de matière noire par année-lumière et dure 5 minutes plus {nav['jump']['secondsPerLy']} secondes par année-lumière. Les distances de la carte sont des distances de saut ; la distance réelle au Soleil reste en fiche.", "",
       "| Étape | Système | Distance réelle (al) | Couloirs vers | Mondes (note sur 5) |", "| --- | --- | --- | --- | --- |"]
for s in sorted(nav["systems"], key=lambda s: etape[s["id"]]):
    M = [f"{p['name']} ({p['fiche']['note']})" for p in s["planets"] if p.get("fiche")]; out.append(f"| {etape[s['id']]} | {s['name']} | {fr(s.get('real') or 0)} | {', '.join(nom[q] for q in vois.get(s['id'], []))} | {', '.join(M)} |")
out += ["", "Effacés par le filtre R-1 à l'ouverture de la carte : " + ", ".join(n for _, n in nav["perdus"]) + ".", "", "## Les mondes", "", "Note : 5 rien à craindre, 4 presque chez soi, 3 habitable à une condition, 2 on peut y tenir, 1 une escale, 0 quelques minutes.", ""]
P = {p["id"]: (s, p) for s in base["systemes"] for p in s["planetes"]}
for s in sorted(nav["systems"], key=lambda s: etape[s["id"]]):
    for q in s["planets"]:
        if not q.get("fiche"): continue
        sy, p = P[q["id"]]; f = p["fiche"]; i = p["installation"]; atm = ", ".join(f"{k} {fr(v)} kPa" for k, v in (f.get("atm") or {}).items()) or "aucune"
        out += [f"### {p['nom']} ({s['name']})", "", f"- **{i['titre']}** · note {i['note']}/5 · {'vivant' if i['vie'] else 'sans vie'} · {p['type']}, {p['statut']} · {fr(p['a_UA'], 4)} UA, année de {fr(p['periode_j'])} j", f"- Gravité {fr(f['g'])} g · {fr(f['t'], 0)} °C · atmosphère : {atm} · respirable : {f['respirable'][0].lower() + f['respirable'][1:]}"]
        if f.get("particularites"): out.append("- " + " ; ".join(f["particularites"]))
        if f.get("impression"): out.append(f"- *{f['impression']}*")
        if f.get("merveille"): out.append(f"- À voir — **{f['merveille'][0]}** : {f['merveille'][1]}")
        if f.get("catastrophes"): out.append("- Danger : " + " ; ".join(f["catastrophes"]))
        out += [f"- Prix à payer : {i['prix']} Abonde : {i['abonde'][0].lower() + i['abonde'][1:]}. Manque : {i['manque'][0].lower() + i['manque'][1:]}."]
        if f.get("lore"): out.append(f"- Lore : {f['lore']}")
        out.append("")
e = base["echelle"]; out += ["## Échelle", "", f"Une unité astronomique vaut {fr(e['ua_blocs'], 0)} blocs (la Terre à 30 minutes de croisière à {fr(e['croisiere_blocs_s'], 0)} blocs par seconde) ; les orbites sont resserrées (distance en jeu = distance réelle à la puissance 0,6) et la Terre fait le tour du Soleil en {e['periode_terre_h']} heures."]
print("\n".join(out))
