# Génère les schémas des systèmes du vaisseau (SVG) : site/diagrams/*.svg
# Couleurs : variables CSS de la console (--cy, --amb…), avec repli pour une page autonome.
import os, html
OUT = os.path.join(os.path.dirname(__file__), "site", "diagrams")
GAS = {"o2": "var(--cy,#62e6f2)", "co2": "var(--amb,#f5a83a)", "h2": "var(--vio,#a88dff)", "ch4": "#7fdc6a",
       "n2": "#8fb3c9", "eau": "#4aa3ff", "c": "var(--mu,#7f9fa9)", "air": "var(--tx,#d3ebef)", "sig": "var(--red,#ff5266)", "dim": "var(--dim,#405c66)"}

class D:
    def __init__(s, w, h, title):
        s.w, s.h, s.title, s.parts, s.defs = w, h, title, [], set()
    def box(s, x, y, w, h, t, sub=None, kind="m", sub2=None):
        st = {"m": ("var(--pn2,#0b1f2a)", "var(--ln2,#22505e)"), "room": ("rgba(98,230,242,.06)", "var(--cy2,#2fb3c2)"),
              "store": ("var(--bg2,#06121a)", "var(--ln2,#22505e)"), "warn": ("rgba(255,82,102,.08)", "var(--red,#ff5266)"),
              "soft": ("transparent", "var(--ln,#14303b)")}[kind]
        dash = ' stroke-dasharray="4 4"' if kind == "soft" else ""
        s.parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="3" fill="{st[0]}" stroke="{st[1]}" stroke-width="1.3"{dash}/>')
        cy = y + (h / 2 if not sub else h / 2 - (8 if not sub2 else 14))
        s.parts.append(f'<text x="{x + w/2}" y="{cy + 4}" text-anchor="middle" class="dt">{html.escape(t)}</text>')
        if sub: s.parts.append(f'<text x="{x + w/2}" y="{cy + 20}" text-anchor="middle" class="ds">{html.escape(sub)}</text>')
        if sub2: s.parts.append(f'<text x="{x + w/2}" y="{cy + 34}" text-anchor="middle" class="ds">{html.escape(sub2)}</text>')
    def arrow(s, pts, gas="o2", label=None, at=None, dash=False, anchor="middle"):
        c = GAS[gas]; mid = f"m-{gas}"; s.defs.add(gas)
        d = "M" + " L".join(f"{a} {b}" for a, b in pts)
        s.parts.append(f'<path d="{d}" fill="none" stroke="{c}" stroke-width="2"{" stroke-dasharray=\"5 5\"" if dash else ""} marker-end="url(#{mid})"/>')
        if label:
            if at is None:
                (x1, y1), (x2, y2) = pts[len(pts)//2 - 1], pts[len(pts)//2]
                at = ((x1 + x2) / 2, (y1 + y2) / 2 - 6)
            s.parts.append(f'<text x="{at[0]}" y="{at[1]}" text-anchor="{anchor}" class="dl" fill="{c}">{html.escape(label)}</text>')
    def text(s, x, y, t, cls="ds", anchor="start", fill=None):
        f = f' fill="{fill}"' if fill else ""
        s.parts.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" class="{cls}"{f}>{html.escape(t)}</text>')
    def raw(s, x): s.parts.append(x)
    def svg(s):
        defs = "".join(f'<marker id="m-{g}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="{GAS[g]}"/></marker>' for g in sorted(s.defs))
        style = ('<style>.dt{font:600 13px "IBM Plex Sans",system-ui,sans-serif;fill:var(--tx,#d3ebef)}'
                 '.ds{font:11px "IBM Plex Mono",ui-monospace,monospace;fill:var(--mu,#7f9fa9)}'
                 '.dl{font:600 11px "IBM Plex Mono",ui-monospace,monospace}'
                 '.dh{font:600 11px "IBM Plex Mono",ui-monospace,monospace;fill:var(--cy,#62e6f2);letter-spacing:.14em}</style>')
        return f'<svg viewBox="0 0 {s.w} {s.h}" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="{html.escape(s.title)}">{style}<defs>{defs}</defs>{"".join(s.parts)}</svg>'

def legend(d, x, y, items):
    for i, (g, t) in enumerate(items):
        d.raw(f'<line x1="{x}" y1="{y + i*16}" x2="{x+22}" y2="{y + i*16}" stroke="{GAS[g]}" stroke-width="2.5"/>')
        d.text(x + 30, y + i*16 + 4, t)

# ---------------------------------------------------------------- 1. Boucle de survie (chimie) autour des réserves centrales
d = D(990, 600, "Boucle de survie : réserves centrales")
d.text(20, 26, "SALLE DES MACHINES · TOUT PASSE PAR LES RÉSERVES CENTRALES", "dh")
legend(d, 30, 50, [("o2", "O₂"), ("co2", "CO₂ / air vicié"), ("h2", "H₂ (deutérium)"), ("ch4", "CH₄"), ("n2", "N₂ / NH₃"), ("eau", "eau")])
d.box(380, 230, 230, 130, "RÉSERVES CENTRALES", "O₂ · N₂ · H₂ · CO₂ · CH₄ · NH₃", "store", sub2="/rebirth survie · console")
d.box(30, 160, 170, 70, "Citernes d'eau", "réservoirs d'eau", "store")
d.box(30, 290, 200, 80, "Électrolyseur industriel", "2 H₂O → 2 H₂ + O₂", sub2="≈ 290 kW · ~35 personnes")
d.box(760, 230, 210, 130, "Pièces habitées", "bouches : O₂ puis N₂", "room", sub2="équipage : O₂ → CO₂")
d.box(400, 60, 190, 70, "Recycleur atmosphérique", "capte le CO₂ (cartouche)", sub2="Sabatier : CO₂ + H₂")
d.box(400, 440, 190, 64, "Réacteur à fusion", "brûle le deutérium (H₂)", sub2="0 à 120 % · 2,5 MW")
d.box(650, 440, 160, 64, "Pile à combustible", "secours (H₂)")
d.box(30, 440, 200, 64, "Chaîne de l'azote", "déchets → NH₃ → N₂ + H₂")
d.box(650, 60, 160, 70, "Catalyseur à ergol", "CH₄ + 2 O₂ → ergol")
d.box(840, 440, 130, 64, "LIFEPACK", "O₂ comprimé")
d.arrow([(115, 230), (115, 288)], "eau", "eau", at=(120, 262), anchor="start")
d.arrow([(230, 315), (378, 280)], "o2", "O₂ + H₂", at=(300, 285))
d.arrow([(612, 270), (758, 270)], "o2", "bouches : air frais", at=(685, 262))
d.arrow([(758, 320), (612, 320)], "co2", "air vicié (CO₂)", at=(685, 340))
d.arrow([(470, 228), (470, 132)], "co2", "CO₂", at=(476, 185), anchor="start")
d.arrow([(520, 132), (520, 228)], "ch4", "CH₄ en réserve", at=(526, 185), anchor="start")
d.arrow([(400, 110), (290, 110), (290, 195), (204, 195)], "eau", "eau rendue", at=(296, 160), anchor="start")
d.arrow([(495, 362), (495, 438)], "h2", "H₂", at=(501, 405), anchor="start")
d.arrow([(580, 362), (700, 438)], "h2", None)
d.arrow([(130, 438), (130, 400), (378, 345)], "n2", "N₂ + H₂", at=(250, 410))
d.arrow([(612, 245), (700, 132)], "ch4", "CH₄ + O₂", at=(668, 190), anchor="start")
d.arrow([(612, 350), (880, 438)], "o2", None)
d.text(30, 560, "Plus aucun tuyau pour l'air : les machines versent et puisent directement dans les réserves.", "ds")
d.text(30, 578, "Anciens condenseur, compresseur, embouteilleur, dépressuriseur : décoration (onglet « anciennes machines »).", "ds")
open(os.path.join(OUT, "chaine-gaz.svg"), "w").write(d.svg())

# ---------------------------------------------------------------- 2. Distribution par les bouches
d = D(980, 560, "Aération : bouches des pièces")
d.text(20, 26, "AÉRATION · CHAQUE PIÈCE ÉCHANGE SON AIR AVEC LES RÉSERVES PAR SES BOUCHES", "dh")
d.box(30, 60, 250, 420, "", None, "soft")
d.text(155, 84, "RÉSERVES CENTRALES", "dh", "middle")
d.box(55, 110, 200, 56, "Oxygène (O₂)", "jusqu'à 21,2 kPa par pièce", "store")
d.box(55, 190, 200, 56, "Azote (N₂)", "complète jusqu'à 101,3 kPa", "store")
d.box(55, 270, 200, 56, "CO₂ capté", "→ recycleur", "store")
d.box(55, 350, 200, 56, "Courant", "les bouches s'arrêtent sans", "store")
modes = [("NORMAL", "3 mol/s : renouvelle l'air", "o2"), ("REMPLIR VITE", "30 mol/s : remet la pièce en air", "o2"), ("VIDER", "30 mol/s : l'air repart en réserve", "co2"), ("PAUSE", "plus d'échange", "dim")]
for i, (m, t, g) in enumerate(modes):
    y = 80 + i * 88
    d.box(560, y, 400, 72, "", None, "room")
    d.text(580, y + 26, "Bouche en mode " + m, "dt")
    d.text(580, y + 48, t)
    if g == "co2": d.arrow([(558, y + 36), (282, y + 36)], "co2")
    elif g == "o2": d.arrow([(282, y + 36), (558, y + 36)], "o2")
    else: d.arrow([(282, y + 36), (558, y + 36)], "dim", dash=True)
d.box(560, 440, 400, 60, "", None, "warn")
d.text(580, 464, "Pièce percée : bouches VERROUILLÉES (volets rouges)", "dt")
d.text(580, 484, "réserves protégées ; rouvertes 10 s après colmatage", fill=GAS["sig"])
d.text(30, 528, "Changer le mode : accroupi + clic sur la bouche, fiche de la pièce dans la console, ou page Air (une pièce ou tout un pont).", "ds")
d.text(30, 546, "« Pressuriser » = REMPLIR VITE ; « Vider » = VIDER ; « Arrêter » = NORMAL. Grille de transfert : égalise deux pièces voisines.", "ds")
open(os.path.join(OUT, "distribution.svg"), "w").write(d.svg())

# ---------------------------------------------------------------- 3. Sécurité incendie
d = D(990, 500, "Sécurité incendie")
d.text(20, 26, "SÉCURITÉ INCENDIE · DÉTECTER, ALERTER, ÉTEINDRE", "dh")
d.box(30, 60, 220, 90, "Foyer d'incendie", "brûle 0,45 mol O₂/s → CO₂", "warn", sub2="s'étend · chauffe la coque")
d.box(30, 200, 220, 70, "Coque extérieure", "~2 min 30 au contact", "warn", sub2="→ fissure puis brèche")
d.box(330, 60, 200, 70, "Détecteur incendie", "rayon 10 blocs, bip, redstone")
d.box(610, 50, 340, 90, "Ordinateur de bord (Meridian)", "pièce en « Incendie »", sub2="alarme de toute la SECTION + écran Alertes")
d.box(610, 190, 160, 60, "Haut-parleurs", "alarme niveau 4")
d.box(790, 190, 160, 60, "Passerelle", "page Alertes")
d.box(330, 330, 200, 80, "Diffuseur anti-incendie", "redstone ou ordre Meridian", sub2="ouvre le réseau N₂ (60 s)")
d.box(610, 330, 160, 70, "Extincteur à CO₂", "jet de 5 blocs, 8 s")
d.box(790, 330, 180, 70, "Vider la pièce", "dépressuriseur, Meridian")
d.box(30, 330, 220, 80, "Cuve d'azote", "réseau N₂ → diffuseurs", "store")
d.arrow([(140, 150), (140, 198)], "sig", "chaleur", at=(148, 180), anchor="start")
d.arrow([(250, 95), (328, 95)], "sig", "voit")
d.arrow([(530, 95), (608, 95)], "sig", "alerte")
d.arrow([(690, 140), (690, 188)], "sig")
d.arrow([(870, 140), (870, 188)], "sig")
d.arrow([(250, 370), (328, 370)], "n2", "N₂")
d.arrow([(780, 140), (780, 300), (440, 300), (440, 328)], "sig", "« Extinction à l'azote » (équipage)", at=(600, 293), dash=True)
d.text(610, 322, "ÉTEINDRE À LA MAIN", "dh")
d.text(30, 460, "Le feu meurt sous 10 kPa d'O₂ ou 15 % d'O₂ dans l'air. Le détecteur ne déclenche PAS l'extinction : l'équipage décide.", "ds")
d.text(30, 478, "Azote et vidage étouffent le feu… et l'équipage : évacuez avant.", "ds", fill=GAS["sig"])
open(os.path.join(OUT, "incendie.svg"), "w").write(d.svg())

# ---------------------------------------------------------------- 4. Liaisons du Meridian
d = D(980, 430, "Liaisons du Meridian")
d.text(20, 26, "LE MERIDIAN · QUI PARLE À QUI", "dh")
d.box(30, 70, 260, 280, "", None, "soft")
d.text(160, 94, "SERVEUR MINECRAFT (MOD)", "dh", "middle")
for i, (t, s2) in enumerate([("Physique", "air, pression, feu, portes"), ("Équipage", "puces, vitaux, position"), ("Diffusion", "haut-parleurs, micros"), ("Navigation", "sauts, planètes")]):
    d.box(50, 110 + i * 58, 220, 48, t, s2)
d.box(380, 140, 230, 120, "Ordinateur de bord", "Cloudflare (autorité)", sub2="état, règles, journal, droits")
d.box(700, 70, 250, 70, "Consoles en jeu", "terminaux, ordinateurs")
d.box(700, 170, 250, 70, "Poste admin (navigateur)", "…/?connexion")
d.box(700, 270, 250, 70, "Écrans du vaisseau", "pages, alertes, recopie")
d.arrow([(270, 170), (378, 170)], "o2", "télémétrie, structure", at=(324, 162))
d.arrow([(378, 230), (272, 230)], "co2", "ordres : portes, alarmes…", at=(324, 248))
d.arrow([(610, 170), (698, 110)], "o2")
d.arrow([(698, 205), (612, 205)], "co2", "actions", at=(655, 198))
d.arrow([(610, 240), (698, 300)], "o2")
d.text(30, 390, "Liaison coupée : le mod garde les dernières règles (portes, fabrication) et rattrape les ordres en attente à la reconnexion.", "ds")
open(os.path.join(OUT, "meridian.svg"), "w").write(d.svg())
print("ok")
