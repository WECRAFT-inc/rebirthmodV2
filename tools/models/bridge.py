"""Postes de passerelle du Meridian (Java, 16 px/bloc, côté opérateur = nord).
python3 bridge.py [noms…] [--write] [--sheet]
Style « console propre » : coque gris sombre + panneaux blancs, liserés lumineux 1 px, écrans cyan,
un accent par poste (ambre machines, vert capteurs, violet communications, rouge alerte)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blocks import Spec, Mat, RAMPS, STEEL, STEEL_W, DARK, DARKER, RUBBER, GLASS, HAZ, GLOWM, T, recipe, RECIPES, write, sheet  # noqa

TILT = dict(rotation=(-22.5, 0, 0), origin=(8, 8, 10))
PAD = Mat(RAMPS["fabric_navy"], "fabric", name="tissu")
WHITE = Mat(RAMPS["white_plastic"], "plastic", name="blanc")
TRIM = Mat(RAMPS["gunmetal"], "metal", seams=False, name="liseré")


def glow(r):
    return Mat(RAMPS[r], "emissive")


def screen(g, name, frm, to, ramp="cyan_glow", content="grid", face="up", **kw):
    """Écran : cadre sombre en léger relief + dalle lumineuse au contenu peint."""
    x0, y0, z0 = frm; x1, y1, z1 = to
    if face == "up":
        g.cube(name + "_cadre", (x0 - .4, y0 - .3, z0 - .4), (x1 + .4, y0, z1 + .4), DARKER, faces=("up", "north", "south", "east", "west"), **kw)
        c = g.cube("glow_" + name, (x0, y0, z0), (x1, y0 + .05, z1), glow(ramp), faces=("up",), shade=False, **kw)
        c.decal("up", "screen", rect=(0, 0, round(x1 - x0), round(z1 - z0)), glow_ramp=RAMPS[ramp], content=content, bezel=False)
    else:  # écran vertical tourné vers le nord
        g.cube(name + "_cadre", (x0 - .4, y0 - .4, z0), (x1 + .4, y1 + .4, z0 + .4), DARKER, **kw)
        c = g.cube("glow_" + name, (x0, y0, z0 - .05), (x1, y1, z0), glow(ramp), faces=("north",), shade=False, **kw)
        c.decal("north", "screen", rect=(0, 0, round(x1 - x0), round(y1 - y0)), glow_ramp=RAMPS[ramp], content=content, bezel=False)
    return c


def desk(s, accent, kick=True, top_to=12.5):
    """Pupitre commun : socle étagé, caisson avec retrait pour les jambes, plateau incliné vers l'opérateur."""
    g = s.g
    g.cube("socle", (0.5, 0, 0.5), (15.5, 1, 15.5), DARKER).decal("north", "hazard", rect=(0, 0, 15, 1), **HAZ)
    g.cube("plinthe", (1, 1, 1), (15, 1.6, 15), DARK)
    # caisson : retrait de 4 px côté nord pour les jambes
    z0 = 5 if kick else 1.5
    body = g.cube("caisson", (1.5, 1.6, z0), (14.5, 8, 15), STEEL)
    body.decal(["east", "west"], "panel", rect=(2, 1, -2, -1), inset=True, screws=True)
    body.decal("north", "vent", rect=(2, 1, -2, 2), dir="h", step=2)
    g.cube("glow_ligne_caisson", (1.4, 7.2, z0 - .1), (14.6, 7.5, z0), glow(accent), faces=("north",), shade=False)
    if kick:
        g.cube("repose_pieds", (2.5, 1.6, 2), (13.5, 2.4, 5), DARK).decal("up", "vent", rect=(1, 1, -1, -1), dir="v", step=2)
    # plateau incliné, rebord épais, chant lumineux
    top = g.cube("plateau", (0.5, 8, 0.8), (15.5, 9.5, top_to), WHITE, **TILT)
    top.decal("north", "stripe", rect=(0, 0, 15, 1), ramp=RAMPS[accent.replace("_glow", "_paint")] if accent.replace("_glow", "_paint") in RAMPS else RAMPS["blue_paint"])
    g.cube("rebord", (0.2, 7.6, 0.4), (15.8, 9.8, 1.4), DARK, **TILT)
    g.cube("glow_chant", (0.6, 8.6, 0.3), (15.4, 8.9, 0.4), glow(accent), faces=("north",), shade=False, **TILT)
    # flancs biseautés
    for i, x in enumerate((0.2, 14.8)):
        g.cube(f"joue_{i}", (x, 1.6, 1.2), (x + 1, 9.2, 15), TRIM, texkey="joue")
    return g


def keyboard(g, x0, x1, z0, z1, rows=2):
    """Clavier et rangées de touches sur le plateau incliné."""
    kb = g.cube("clavier", (x0, 9.5, z0), (x1, 9.9, z1), DARKER, faces=("up", "north", "east", "west"), **TILT)
    w = int(round(x1 - x0)); h = int(round(z1 - z0))
    pat = ["k." * (w // 2) + "k" * (w % 2)] + [".k" * (w // 2) + "." * (w % 2)]
    kb.decal("up", "pixels", rect=(0, 0, w, min(h, 2 * rows)), rows=(pat * rows)[:min(h, 2 * rows)], palette={"k": RAMPS["steel_cool"][4]})
    return kb


def back_panel(s, h=15, accent="cyan_glow", content="bars", y0=8):
    """Montant arrière : panneau vertical avec écran tourné vers l'opérateur."""
    g = s.g
    g.cube("montant", (1.5, y0, 12.5), (14.5, h, 15), STEEL).decal("up", "vent", rect=(1, 1, -1, -1), dir="h", step=2)
    g.cube("chapeau", (1, h, 12), (15, h + 1, 15.5), DARK)
    g.cube("glow_ligne_chapeau", (1, h - .4, 11.9), (15, h - .1, 12), glow(accent), faces=("north",), shade=False)
    screen(g, "ecran_haut", (3, y0 + 2.2, 12.4), (13, h - 1.2, 12.4), ramp=accent, content=content, face="north")


# =========================================================================== postes
@recipe("bridge_navigation")
def _(n):
    """Astrogation : trois écrans (carte, cap, liste), clavier, petit projecteur holographique."""
    s = Spec(n); g = desk(s, "cyan_glow")
    screen(g, "carte", (2, 9.6, 3.4), (7, 9.6, 9.4), content="grid", **TILT)
    screen(g, "cap", (9, 9.6, 3.4), (14, 9.6, 9.4), content="graph", **TILT)
    keyboard(g, 4, 12, 1.2, 2.8)
    back_panel(s, 15, "cyan_glow", "text")
    # projecteur : socle cylindrique, anneau émetteur, planète holographique
    g.cylinder("proj_socle", (8, 15.6, 13.5), 1.8, 1.2, DARK, axis="y", segments=4)
    g.cube("glow_proj_lentille", (7.3, 16.2, 12.8), (8.7, 16.4, 14.2), glow("cyan_glow"), faces=("up",), shade=False)
    holo = Mat(RAMPS["cyan_glow"], "emissive", alpha=150)
    g.cube("glow_holo_planete", (7, 17.2, 12.5), (9, 19.2, 14.5), holo, shade=False)
    g.cube("glow_holo_anneau", (5.8, 18.1, 13.4), (10.2, 18.3, 13.6), holo, shade=False, rotation=(0, 0, 22.5), origin=(8, 18.2, 13.5))
    # boutons de part et d'autre
    for i, x in enumerate((1.4, 13.6)):
        g.cube(f"glow_bouton_{i}", (x, 9.6, 8.6), (x + 1, 9.9, 9.6), glow("amber_glow"), **TILT)
    s.particle = T + "machine_side"
    return s


@recipe("bridge_engines")
def _(n):
    """Machines : quatre manettes de poussée, cadrans, arrêt d'urgence."""
    s = Spec(n); g = desk(s, "amber_glow")
    g.cube("quadrant", (3.5, 9.5, 3), (12.5, 11, 9.5), DARK, **TILT).decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    for i in range(4):
        x = 4.3 + i * 2.1
        g.cube(f"fente_{i}", (x, 11, 3.6), (x + .9, 11.1, 9), DARKER, faces=("up",), texkey="fente", **TILT)
        hgt = (12.2, 13.4, 14.6, 13.0)[i]
        z = (7.6, 6.2, 4.8, 6.8)[i]
        g.cube(f"levier_{i}", (x + .2, 11, z), (x + .7, hgt, z + .5), Mat(RAMPS["chrome"], "metal", seams=False), texkey="levier", **TILT)
        g.cube(f"poignee_{i}", (x - .2, hgt, z - .3), (x + 1.1, hgt + 1, z + .8), Mat(RAMPS["orange_paint" if i < 3 else "red_paint"], "plastic"), texkey="poignee" if i < 3 else None, **TILT)
    # arrêt d'urgence : collerette jaune + champignon rouge
    g.cube("arret_collier", (11.8, 9.5, 9.8), (14.4, 10, 12.2), Mat(RAMPS["hazard_yellow"], "painted", wear=0.2, under=RAMPS["dark_metal"]), **TILT)
    g.cube("glow_arret", (12.3, 10, 10.3), (13.9, 11, 11.7), glow("red_glow"), **TILT)
    keyboard(g, 2, 7, 1.2, 2.6, rows=1)
    # montant arrière : trois cadrans et barre de niveaux
    g.cube("montant", (1.5, 8, 12.5), (14.5, 15, 15), STEEL)
    g.cube("chapeau", (1, 15, 12), (15, 16, 15.5), DARK)
    for i, x in enumerate((2.5, 6.5, 10.5)):
        c = g.cube(f"cadran_{i}", (x, 11, 12.1), (x + 3, 14, 12.5), DARKER, texkey="cadran")
        c.decal("north", "gauge", rect=(0, 0, 3, 3), ramp=RAMPS["amber_glow"])
    screen(g, "niveaux", (2.5, 8.8, 12.4), (13.5, 10.4, 12.4), ramp="amber_glow", content="bars", face="north")
    g.cube("glow_ligne_chapeau", (1, 14.6, 11.9), (15, 14.9, 12), glow("amber_glow"), faces=("north",), shade=False)
    s.particle = T + "machine_side"
    return s


@recipe("bridge_sensors")
def _(n):
    """Capteurs : écran radar circulaire, tour d'antenne avec parabole, rangée de voyants."""
    s = Spec(n); g = desk(s, "green_glow")
    # radar : lunette octogonale
    g.cube("radar_bord_a", (4.2, 9.5, 2.7), (11.8, 10.2, 10.3), DARKER, **TILT)
    scope = g.cube("glow_radar", (4.8, 10.2, 3.3), (11.2, 10.3, 9.7), glow("green_glow"), faces=("up",), shade=False, **TILT)
    scope.decal("up", "screen", rect=(0, 0, 6, 6), glow_ramp=RAMPS["green_glow"], content="grid", bezel=False)
    g.cube("glow_radar_balai", (7.9, 10.3, 3.6), (8.2, 10.35, 6.5), glow("green_glow"), faces=("up",), shade=False, **TILT)
    for i, x in enumerate((1.6, 12.6)):
        c = g.cube(f"voyants_{i}", (x, 9.5, 3), (x + 1.8, 9.9, 9), DARK, texkey="voyants", **TILT)
        c.decal("up", "lights", rect=(0, 0, 2, 6), colors=[RAMPS["green_glow"], RAMPS["amber_glow"]], step=2)
    # tour d'antenne
    g.cube("tour", (6.5, 8, 12.5), (9.5, 17, 15), STEEL).decal("north", "vent", rect=(1, 1, -1, -1), dir="h", step=2)
    g.cube("tour_bague", (6, 13, 12), (10, 13.8, 15.5), DARK)
    g.cube("parabole_dos", (5, 17, 12.5), (11, 18, 15), Mat(RAMPS["white_plastic"], "plastic"), rotation=(22.5, 0, 0), origin=(8, 17.5, 13.75))
    g.cube("parabole", (4, 18, 12), (12, 19, 15.5), WHITE, rotation=(22.5, 0, 0), origin=(8, 17.5, 13.75))
    g.cube("antenne", (7.6, 19, 12.4), (8.4, 22, 13.2), DARK, rotation=(22.5, 0, 0), origin=(8, 17.5, 13.75))
    g.cube("glow_antenne", (7.5, 22, 12.3), (8.5, 22.8, 13.3), glow("red_glow"), rotation=(22.5, 0, 0), origin=(8, 17.5, 13.75))
    for i, (x0, x1) in enumerate(((1.5, 6.5), (9.5, 14.5))):
        g.cube(f"aile_{i}", (x0, 8, 12.5), (x1, 12, 15), STEEL, texkey="aile")
        screen(g, f"spectre_{i}", (x0 + .8, 8.8, 12.4), (x1 - .8, 11.2, 12.4), ramp="green_glow", content="graph", face="north")
    s.particle = T + "machine_side"
    return s


@recipe("bridge_comms")
def _(n):
    """Communications : micro sur col de cygne, casque, baie de brassage aux voyants, écran de messages."""
    s = Spec(n); g = desk(s, "purple_glow")
    screen(g, "messages", (2, 9.6, 3.4), (10, 9.6, 9.4), ramp="purple_glow", content="text", **TILT)
    keyboard(g, 3, 13, 1.2, 2.8)
    # micro
    g.cube("micro_pied", (11.5, 9.5, 5), (13.5, 10.2, 7), DARK, **TILT)
    g.pipe("micro_col", [(12.5, 10.2, 6), (12.5, 13, 6), (12.5, 13, 4.5)], 0.6, RUBBER)
    g.cube("micro_tete", (12, 12.6, 3.6), (13, 13.6, 4.8), DARKER)
    g.cube("glow_micro_voyant", (12.2, 13.6, 4), (12.8, 13.8, 4.4), glow("red_glow"))
    # casque posé
    g.cube("casque_arceau", (11.4, 10.9, 9.4), (14.2, 11.3, 9.9), RUBBER, **TILT)
    for i, x in enumerate((11, 13.8)):
        g.cube(f"casque_ecouteur_{i}", (x, 9.5, 8.6), (x + 1, 10.9, 10.6), Mat(RAMPS["fabric_navy"], "fabric"), texkey="ecouteur", **TILT)
    # baie de brassage
    g.cube("montant", (1.5, 8, 12.5), (14.5, 16, 15), STEEL)
    g.cube("chapeau", (1, 16, 12), (15, 17, 15.5), DARK)
    bay = g.cube("baie", (2.5, 9, 12.2), (13.5, 15, 12.5), DARKER)
    bay.decal("north", "lights", rect=(0, 0, 11, 6), colors=[RAMPS["purple_glow"], RAMPS["cyan_glow"], RAMPS["green_glow"]], step=2)
    s.glow.add("baie")
    for i in range(3):
        g.pipe(f"cordon_{i}", [(4 + i * 3, 12, 12.2), (4 + i * 3, 10.5, 11.6), (5.5 + i * 3, 10.5, 11.6), (5.5 + i * 3, 13, 12.2)], 0.35, Mat(RAMPS[("red_paint", "hazard_yellow", "blue_paint")[i]], "plastic"))
    g.cube("glow_ligne_chapeau", (1, 15.6, 11.9), (15, 15.9, 12), glow("purple_glow"), faces=("north",), shade=False)
    s.particle = T + "machine_side"
    return s


@recipe("bridge_tactical")
def _(n):
    """Poste d'alerte : trois gros boutons lumineux sous capot, gyrophare en cage au sommet."""
    s = Spec(n); g = desk(s, "red_glow")
    for i, (r, x) in enumerate((("green_glow", 2.5), ("amber_glow", 6.5), ("red_glow", 10.5))):
        g.cube(f"bouton_socle_{i}", (x, 9.5, 3.5), (x + 3, 10, 7.5), DARKER, texkey="bouton_socle", **TILT)
        g.cube(f"glow_bouton_{i}", (x + .5, 10, 4), (x + 2.5, 11, 7), glow(r), **TILT)
        g.cube(f"capot_{i}", (x + .2, 11.6, 3.7), (x + 2.8, 11.8, 7.3), Mat(RAMPS["glass_cyan"], "glass", alpha=120), texkey="capot", **TILT)
    keyboard(g, 3, 13, 1.2, 2.6, rows=1)
    # colonne arrière et gyrophare
    g.cube("colonne", (5, 8, 12), (11, 17, 15), STEEL).decal("north", "hazard", rect=(0, 0, 6, 2), **HAZ)
    screen(g, "statut", (6, 12, 11.9), (10, 15.5, 11.9), ramp="red_glow", content="text", face="north")
    g.cube("gyro_socle", (6, 17, 11.5), (10, 18, 15.5), DARK)
    g.cube("glow_gyro", (6.8, 18, 12.3), (9.2, 21, 14.7), glow("red_glow"))
    for i, (x, z) in enumerate(((6.4, 11.9), (9.1, 11.9), (6.4, 14.6), (9.1, 14.6))):
        g.cube(f"cage_{i}", (x, 18, z), (x + .5, 21.5, z + .5), DARKER, texkey="cage")
    g.cube("cage_toit", (6.2, 21.5, 11.7), (9.8, 22, 15.3), DARKER)
    for i, (x0, x1) in enumerate(((1.5, 5), (11, 14.5))):
        g.cube(f"aile_{i}", (x0, 8, 12.5), (x1, 11, 15), STEEL, texkey="aile").decal("north", "vent", rect=(1, 1, -1, -1), dir="h", step=2)
    s.particle = T + "machine_side"
    return s


@recipe("bridge_command_chair")
def _(n):
    """Fauteuil du commandant : pied pivotant, assise rembourrée, haut dossier, accoudoirs à consoles."""
    s = Spec(n); g = s.g
    g.cylinder("embase", (8, 0.5, 8), 6, 1, DARKER, axis="y", segments=4)
    g.cylinder("fut", (8, 3, 8), 2, 4, Mat(RAMPS["chrome"], "metal", seams=False), axis="y", segments=4)
    g.cube("glow_embase", (3, 1, 3), (13, 1.2, 13), glow("cyan_glow"), faces=("up",), shade=False).decal("up", "fill", rect=(0, 0, 10, 10), ramp=RAMPS["dark_metal"])
    g.cube("assise_coque", (2.5, 5, 2.5), (13.5, 6.5, 13.5), DARK)
    seat = g.cube("assise", (3, 6.5, 2.8), (13, 8, 13), PAD)
    seat.decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("assise_bord", (3, 6.8, 2.2), (13, 7.8, 2.8), PAD)
    # dossier (sud), légèrement incliné vers l'arrière
    back = dict(rotation=(22.5, 0, 0), origin=(8, 7, 13))
    g.cube("dossier_coque", (2.5, 6.5, 12.5), (13.5, 22, 14.5), DARK, **back)
    d = g.cube("dossier", (3.2, 8, 11.8), (12.8, 21, 12.6), PAD, **back)
    d.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("appui_tete", (4.5, 21, 11.6), (11.5, 24, 13.2), PAD, **back)
    g.cube("glow_dossier_ligne", (2.4, 8, 14.5), (2.6, 21, 14.6), glow("cyan_glow"), **back)
    g.cube("glow_dossier_ligne2", (13.4, 8, 14.5), (13.6, 21, 14.6), glow("cyan_glow"), **back)
    # accoudoirs + pupitres
    for i, x in enumerate((0.5, 13)):
        g.cube(f"accoudoir_pied_{i}", (x + .5, 6.5, 9), (x + 2, 10, 12), DARK, texkey="acc_pied")
        a = g.cube(f"accoudoir_{i}", (x, 10, 3.5), (x + 2.5, 11.2, 12.5), WHITE, texkey="accoudoir")
        a.decal("north", "stripe", rect=(0, 0, 2, 1), ramp=RAMPS["blue_paint"])
        c = g.cube(f"glow_pave_{i}", (x + .3, 11.2, 4.5), (x + 2.2, 11.3, 8.5), glow("cyan_glow"), faces=("up",), shade=False, texkey="pave")
        c.decal("up", "screen", rect=(0, 0, 2, 4), glow_ramp=RAMPS["cyan_glow"], content="bars", bezel=False)
        g.cube(f"glow_bouton_acc_{i}", (x + .6, 11.2, 9.5), (x + 1.4, 11.6, 10.3), glow("amber_glow" if i else "red_glow"))
    s.particle = T + "machine_side"
    return s


@recipe("bridge_holotable")
def _(n):
    """Table holographique : pied octogonal, plateau à anneau émetteur, consoles de bord sur le pourtour."""
    s = Spec(n); g = s.g
    g.cylinder("socle", (8, 0.75, 8), 7.5, 1.5, DARKER, axis="y", segments=4)
    g.cylinder("pied", (8, 5, 8), 4, 7, STEEL, axis="y", segments=4)
    g.cylinder("plateau", (8, 10.5, 8), 8, 2, WHITE, axis="y", segments=4)
    g.cylinder("plateau_bord", (8, 11.8, 8), 8.2, 0.6, DARK, axis="y", segments=4)
    g.cylinder("vitre", (8, 12.25, 8), 6, 0.3, Mat(RAMPS["dark_metal"], "glass", alpha=255), axis="y", segments=4)
    ring = g.cube("glow_emetteur", (2.5, 12.45, 2.5), (13.5, 12.5, 13.5), glow("cyan_glow"), faces=("up",), shade=False)
    ring.decal("up", "screen", rect=(0, 0, 11, 11), glow_ramp=RAMPS["cyan_glow"], content="grid", bezel=False)
    g.cylinder("lentille", (8, 12.8, 8), 1.5, 0.6, DARK, axis="y", segments=4)
    g.cube("glow_lentille", (7.2, 13.1, 7.2), (8.8, 13.2, 8.8), glow("cyan_glow"), faces=("up",), shade=False)
    # consoles de bord sur les quatre côtés
    for i, (f, t) in enumerate((((4, 9.5, -0.6), (12, 11.6, 0.6)), ((4, 9.5, 15.4), (12, 11.6, 16.6)), ((-0.6, 9.5, 4), (0.6, 11.6, 12)), ((15.4, 9.5, 4), (16.6, 11.6, 12)))):
        g.cube(f"console_{i}", f, t, DARK, texkey="console_" + ("ns" if i < 2 else "ew"))
    for i, (f, t, face) in enumerate((((5, 10, -0.65), (11, 11.2, -0.6), "north"), ((5, 10, 16.6), (11, 11.2, 16.65), "south"))):
        c = g.cube(f"glow_bord_{i}", f, t, glow("cyan_glow"), faces=(face,), shade=False, texkey="bord")
        c.decal(face, "lights", rect=(0, 0, 6, 1), colors=[RAMPS["cyan_glow"], RAMPS["amber_glow"]], step=2)
    s.particle = T + "machine_side"
    return s


@recipe("helm")
def _(n):
    """Poste de pilotage : pupitre de passerelle, volant de cap sur colonne, manette des gaz, écrans de vol."""
    s = Spec(n); g = desk(s, "cyan_glow")
    screen(g, "vol_g", (1.6, 9.6, 5.2), (5.6, 9.6, 9.6), content="graph", **TILT)
    screen(g, "vol_d", (10.4, 9.6, 5.2), (14.4, 9.6, 9.6), content="grid", **TILT)
    # colonne et volant (face à l'opérateur, au nord)
    g.cube("colonne", (6.8, 9, 4), (9.2, 12.5, 6.4), DARK)
    g.cube("moyeu", (7.2, 11.6, 2.8), (8.8, 13.2, 4), Mat(RAMPS["chrome"], "metal", seams=False))
    for nm, f, t in (("h", (4.5, 15, 2.6), (11.5, 15.9, 3.4)), ("b", (4.5, 9, 2.6), (11.5, 9.9, 3.4)), ("g", (3.6, 9.9, 2.6), (4.5, 15, 3.4)), ("d", (11.5, 9.9, 2.6), (12.4, 15, 3.4))):
        g.cube("volant_" + nm, f, t, RUBBER, texkey="volant_hb" if nm in "hb" else "volant_gd")
    g.cube("rayon_h", (7.6, 13.2, 2.9), (8.4, 15, 3.3), DARK)
    g.cube("rayon_g", (4.5, 12, 2.9), (7.2, 12.8, 3.3), DARK)
    g.cube("rayon_d", (8.8, 12, 2.9), (11.5, 12.8, 3.3), DARK)
    g.cube("glow_volant_repere", (7.5, 15.9, 2.7), (8.5, 16.1, 3.3), glow("amber_glow"))
    # manette des gaz
    g.cube("glissiere", (12.4, 9.5, 9.6), (14.4, 10.2, 12.2), DARKER, **TILT)
    g.cube("manette", (12.9, 10.2, 10.4), (13.9, 12.8, 11.2), Mat(RAMPS["chrome"], "metal", seams=False), **TILT)
    g.cube("manette_poignee", (12.5, 12.8, 10.1), (14.3, 13.8, 11.5), Mat(RAMPS["red_paint"], "plastic"), **TILT)
    back_panel(s, 15, "cyan_glow", "graph")
    s.particle = T + "machine_side"
    return s


NAMES = ["helm", "bridge_navigation", "bridge_engines", "bridge_sensors", "bridge_comms", "bridge_tactical", "bridge_command_chair", "bridge_holotable"]

if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")] or NAMES
    specs = [RECIPES[a](a) for a in args]
    for s in specs:
        for w in s.m.validate():
            print(s.name, "⚠", w)
    if "--sheet" in sys.argv:
        os.makedirs("/tmp/work", exist_ok=True)
        sheet(specs, "/tmp/work/bridge_sheet.png", size=320)
    if "--write" in sys.argv:
        for s in specs: write(s)
        print("écrit :", ", ".join(s.name for s in specs))
