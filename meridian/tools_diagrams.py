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

# ---------------------------------------------------------------- 1. Boucle de survie (chimie)
d = D(990, 640, "Boucle de survie : chaîne des gaz")
d.text(20, 26, "SALLE DES MACHINES · CHAÎNE DES GAZ", "dh")
legend(d, 30, 50, [("o2", "O₂"), ("co2", "CO₂ / air vicié"), ("h2", "H₂"), ("ch4", "CH₄"), ("n2", "N₂ / NH₃"), ("eau", "eau")])
d.box(30, 170, 160, 60, "Réservoir d'eau", "256 000 mB", "store", sub2="+ eau des conduites")
d.box(250, 160, 210, 80, "Électrolyseur industriel", "2 H₂O → 2 H₂ + O₂", sub2="≈ 290 kW · ~35 personnes")
d.box(530, 150, 200, 70, "Gaines de soufflage", "O₂ + N₂ vers chaque pont", "store")
d.box(790, 140, 180, 100, "Pièces habitées", "équipage : O₂ → CO₂", "room", sub2="2 grilles par pièce")
d.box(530, 300, 200, 70, "Gaines de reprise", "air vicié des ponts", "store")
d.box(250, 300, 210, 90, "Recycleur atmosphérique", "capte le CO₂ (cartouche)", sub2="Sabatier → CH₄ + eau")
d.box(30, 420, 160, 70, "Centrifugeuse", "cartouche encrassée", sub2="→ propre + carbone")
d.box(250, 450, 210, 64, "Réacteur à fusion", "2,5 MW", sub2="+ piles et batteries")
d.box(530, 440, 200, 64, "Condenseur", "CH₄ / O₂ / N₂ liquides")
d.box(790, 440, 180, 64, "Catalyseur à ergol", "CH₄ liq. + 2 O₂ liq.")
d.box(530, 560, 200, 60, "Craqueur à ammoniac", "2 NH₃ → N₂ + 3 H₂")
d.box(250, 560, 210, 60, "Cuve à biomasse", "déchets → NH₃ + CH₄ + engrais")
d.box(30, 560, 160, 60, "Compacteur", "blocs de déchets")
d.box(790, 300, 180, 70, "Climatisation centrale", "300 kW thermiques", sub2="sur les mêmes gaines")
d.arrow([(190, 200), (248, 200)], "eau", "H₂O")
d.arrow([(460, 185), (528, 185)], "o2", "O₂")
d.arrow([(730, 185), (788, 185)], "air", "soufflage", at=(759, 177))
d.arrow([(880, 240), (880, 270), (700, 270), (700, 298)], "co2", "reprise", at=(790, 263))
d.arrow([(528, 335), (462, 335)], "co2", "CO₂", at=(495, 327))
d.arrow([(355, 240), (355, 298)], "h2", "H₂", at=(363, 275), anchor="start")
d.arrow([(300, 240), (300, 260), (215, 260), (215, 470), (248, 470)], "h2", "H₂", at=(220, 420), anchor="start")
d.arrow([(250, 330), (110, 330), (110, 232)], "eau", "eau récupérée", at=(115, 300), anchor="start")
d.arrow([(250, 375), (150, 375), (150, 418)], "c", "cartouches", at=(155, 400), anchor="start")
d.arrow([(460, 370), (500, 370), (500, 470), (528, 470)], "ch4", "CH₄", at=(505, 420), anchor="start")
d.arrow([(730, 472), (788, 472)], "ch4", "liquides", at=(759, 464))
d.arrow([(190, 590), (248, 590)], "c", "déchets", at=(219, 582))
d.arrow([(460, 590), (528, 590)], "n2", "NH₃", at=(494, 582))
d.arrow([(630, 560), (630, 520), (760, 520), (760, 230), (732, 230)], "n2", "N₂", at=(766, 400), anchor="start")
d.arrow([(780, 335), (732, 335)], "air", None)
open(os.path.join(OUT, "chaine-gaz.svg"), "w").write(d.svg())

# ---------------------------------------------------------------- 2. Distribution par les gaines
d = D(980, 575, "Aération : gaines et grilles")
d.text(20, 26, "AÉRATION · UNE SALLE DES MACHINES, DEUX GAINES PAR PONT, DEUX GRILLES PAR PIÈCE", "dh")
d.box(30, 60, 260, 440, "", None, "soft")
d.text(160, 84, "SALLE DES MACHINES", "dh", "middle")
d.box(55, 105, 210, 60, "Électrolyseur industriel", "O₂ (dessus) → soufflage")
d.box(55, 190, 210, 60, "Cuve d'azote", "N₂ → soufflage")
d.box(55, 275, 210, 60, "Climatisation centrale", "consigne des pièces")
d.box(55, 360, 210, 60, "Recycleur atmosphérique", "← reprise · capte le CO₂")
d.box(55, 435, 210, 50, "Retour d'air propre", "recycleur → soufflage")
d.raw('<rect x="330" y="120" width="16" height="300" fill="rgba(98,230,242,.14)" stroke="var(--cy2,#2fb3c2)"/>')
d.text(338, 112, "GAINE DE SOUFFLAGE", "dl", "middle", GAS["o2"])
d.raw('<rect x="380" y="160" width="16" height="330" fill="rgba(245,168,58,.12)" stroke="var(--amb,#f5a83a)"/>')
d.text(388, 505, "GAINE DE REPRISE", "dl", "middle", GAS["co2"])
d.arrow([(265, 135), (328, 135)], "o2")
d.arrow([(265, 220), (328, 220)], "n2")
d.arrow([(265, 305), (328, 305)], "air")
d.arrow([(378, 390), (267, 390)], "co2")
d.arrow([(265, 460), (300, 460), (300, 410), (328, 410)], "air", "air propre", at=(304, 452), anchor="start")
rooms = [("Cabines · pont 2", 100, ""), ("Réfectoire · pont 3", 235, ""), ("Infirmerie · pont 4", 370, "brèche")]
for name, y, st in rooms:
    d.box(560, y, 400, 115, "", None, "warn" if st else "room")
    d.text(580, y + 24, name + ("  ·  BRÈCHE" if st else ""), "dt")
    col1 = "var(--red,#ff5266)" if st else "var(--cy,#62e6f2)"
    col2 = "var(--red,#ff5266)" if st else "var(--amb,#f5a83a)"
    d.raw(f'<rect x="560" y="{y+38}" width="10" height="18" fill="{col1}"/><rect x="560" y="{y+78}" width="10" height="18" fill="{col2}"/>')
    if st:
        d.text(580, y + 51, "Grille de soufflage VERROUILLÉE (volets rouges)", fill=GAS["sig"])
        d.text(580, y + 91, "Grille de reprise VERROUILLÉE : le réseau ne se vide pas", fill=GAS["sig"])
        d.arrow([(346, y + 47), (558, y + 47)], "dim", dash=True)
        d.arrow([(558, y + 87), (398, y + 87)], "dim", dash=True)
    else:
        d.text(580, y + 51, "SOUFFLAGE : entre jusqu'à 101,3 kPa et 21,2 kPa d'O₂")
        d.text(580, y + 91, "REPRISE : l'air vicié repart vers le recycleur")
        d.arrow([(346, y + 47), (558, y + 47)], "o2")
        d.arrow([(558, y + 87), (398, y + 87)], "co2")
d.text(30, 540, "Pièce percée ou qui se vide vite : ses grilles se verrouillent seules, et se rouvrent 10 s après le colmatage.", "ds", fill=GAS["sig"])
d.text(30, 558, "La console peut fermer les grilles d'une pièce (couper l'air) ; chauffage et refroidisseur de pièce affinent la température.", "ds")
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
