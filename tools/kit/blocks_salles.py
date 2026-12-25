# ================================================================ passerelles, escaliers, chemins de câbles des salles préfabriquées (façade vers +z = nord dans le monde)
label("t_module", "MODULE", "char", "#8fe9ff", 13)
@reg()
def passerelle(m):
    """Caillebotis : cadre en cornières, barreaux porteurs, croisillons ; on voit au travers."""
    for q in (-1, 1): m.box((q * 8, 0, -8) if q < 0 else (6.8, 0, -8), (-6.8, 2.2, 8) if q < 0 else (8, 2.2, 8), "iron"); m.box((-6.8, 0, -8 if q < 0 else 6.8), (6.8, 2.2, -6.8 if q < 0 else 8), "iron")
    [m.box((-6.8, .5, -6 + i * 2.4 - .3), (6.8, 2, -6 + i * 2.4 + .3), "steel") for i in range(6)]; [m.box((x - .22, 1.1, -6.8), (x + .22, 1.75, 6.8), "char") for x in (-4.6, -1.6, 1.6, 4.6)]
    [m.cyl(x, 2.25, z, .55, .3, "steel", "y", 6) for x in (-7.4, 7.4) for z in (-7.4, 7.4)]
@reg()
def passerelle_rambarde(m):
    """Garde-corps d'un côté (nord) : deux lisses, plinthe de sécurité, câble tendu."""
    for x in (-7.4, 7.4): m.cbox((x - .6, 2, 6.6), (x + .6, 17, 7.8), "iron", .2); m.box((x - .8, 16.6, 6.4), (x + .8, 17.6, 8), "steel")
    m.box((-8, 15.8, 6.6), (8, 17, 7.8), "amber"); m.box((-8, 9.4, 6.9), (8, 10.2, 7.6), "steel"); m.box((-8, 2, 7), (8, 4, 7.5), "char_p"); m.box((-8, 12.7, 7.1), (8, 13, 7.4), "char"); m.box((-8, 6.6, 7.1), (8, 6.9, 7.4), "char")
@reg()
def passerelle_escalier(m):
    """Volée d'un bloc : quatre marches de caillebotis entre deux limons, mains courantes ambre. Monte vers le nord (+z)."""
    for i in range(4):
        z0, y = -8 + i * 4, 4 + i * 4; m.box((-6.6, y - 1.2, z0), (6.6, y, z0 + 4.4), "iron"); [m.box((-6.4, y - .1, z0 + .5 + k_ * 1), (6.4, y + .12, z0 + .9 + k_ * 1), "steel") for k_ in range(4)]; m.box((-6.6, y - .2, z0 - .1), (6.6, y + .16, z0 + .4), "amber")
    for q in (-1, 1):
        for i in range(4): z0, y = -8 + i * 4, 4 + i * 4; m.box((-7.9 if q < 0 else 6.7, y - 3.6, z0), (-6.7 if q < 0 else 7.9, y + .4, z0 + 4), "char_p")
def rampe(m, q):
    """Main courante d'un côté de la volée (q = 1 : à gauche en montant)."""
    for i in (0, 3): z, y = -6 + i * 4, 4 + i * 4; m.box((q * 7.3 - .45, y, z - .45), (q * 7.3 + .45, y + 14, z + .45), "iron")
    P0, P1 = np.array((q * 7.3, 17.2, -8.)), np.array((q * 7.3, 33.2, 8.)); L = float(np.linalg.norm(P1 - P0)); c = (P0 + P1) / 2
    with m.at(*c, rx=-45): m.box((-.6, -.6, -L / 2), (.6, .6, L / 2), "amber")
    with m.at(c[0], c[1] - 6.4, c[2], rx=-45): m.box((-.35, -.35, -L / 2), (.35, .35, L / 2), "steel")
REG["passerelle_escalier_g"] = (lambda m: rampe(m, 1), dict(floor=False)); REG["passerelle_escalier_d"] = (lambda m: rampe(m, -1), dict(floor=False))
@reg()
def passerelle_escalier_objet(m): passerelle_escalier(m); rampe(m, 1); rampe(m, -1)
@reg()
def chemin_de_cables(m):
    """Chemin de câbles sous plafond, d'est en ouest : échelle d'acier, six câbles de couleur, suspentes."""
    for z in (-5.4, 5.4): m.box((-8, 8.6, z - .5), (8, 11.8, z + .5), "iron")
    [m.box((x - .6, 8.6, -5), (x + .6, 9.4, 5), "steel") for x in (-6, -2, 2, 6)]
    for i, c in enumerate(("red", "amber", "cyan", "rubber", "steel", "cyan")): z = -4 + i * 1.6; m.cyl(0, 10.2 + (.5 if i % 2 else 0), z, .72, 16, c, "x", 6)
    for x in (-5, 5): m.box((x - .35, 11.6, -5.6), (x + .35, 16, -5.1), "steel"); m.box((x - .35, 11.6, 5.1), (x + .35, 16, 5.6), "steel"); m.box((x - .8, 9.4, -5.4), (x + .8, 12.2, 5.4), "char") if x < 0 else None
@reg()
def cables_pendants(m):
    """Écheveau qui tombe du plafond : boucles de quatre couleurs, collier, connecteurs."""
    m.cbox((-4, 14, -4), (4, 16, 4), "char_p", .8)
    for i, c in enumerate(("cyan", "red", "amber", "steel", "red", "cyan")): a = i * math.pi / 3; x, z = math.cos(a) * 2.6, math.sin(a) * 2.6; d = 8 + i % 3 * 3; m.cable([(x, 15, z), (x * 1.6, 15 - d * .5, z * 1.5), (x * 1.2, 15 - d, z * 1.6), (x * .6, 14.4 - d, z * .8), (x * .2, 15, z * .2)], .55, c)
    m.lathe([(2.6, 8), (2.9, 8.8), (2.6, 9.6)], "dark", 8); [m.cbox((x - .8, y, z - .8), (x + .8, y + 2, z + .8), "iron", .2) for x, y, z in ((3.4, 2.6, 1), (-2.8, 4, -2), (.6, .6, -3.2))]; [m.cable([(x, 15, z), (x * 1.1, 8, z), (x, y + 2, z)], .5, c) for (x, y, z), c in zip(((3.4, 2.6, 1), (-2.8, 4, -2), (.6, .6, -3.2)), ("amber", "cyan", "red"))]

@reg()
def plaque_module(m):
    """Plaque d'identification d'un module, au mur : cadre, nom gravé, voyant d'état, poignée de verrouillage."""
    m.cbox((-6, 3.5, -8), (6, 12.5, -7.1), "iron", .5, axis="z"); m.cbox((-5.2, 4.3, -7.2), (5.2, 11.7, -6.7), "char_p", .3, axis="z"); m.face(((-4.6, 7, -6.62), (4.6, 7, -6.62), (4.6, 11, -6.62), (-4.6, 11, -6.62)), "t_module", stretch=True)
    m.cyl(-3.8, 5.6, -6.6, .6, .5, "led_cyan", "z", 8, glow=1); [m.box((-2 + i * 1.5, 5.1, -6.7), (-1 + i * 1.5, 6.1, -6.5), "steel") for i in range(3)]; m.cbox((2.8, 4.9, -6.8), (4.8, 6.3, -6), "amber", .3); [m.cyl(x, y, -7, .5, .5, "steel", "z", 6) for x in (-5.5, 5.5) for y in (4, 12)]
