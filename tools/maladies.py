#!/usr/bin/env python3
"""Maladies intégrées au mod. Écrit data/rebirth/maladies.json (jeu) et meridian/shared/maladies.json (console).
Champs : n nom, f famille, m aspect au microscope, d description, p planètes, b source à bord, w/a/c chances (blessure, minute
d'air, contact), l mortelle, q secondes de traitement, s stades (nom, durée en s, symptômes, contagion toutes les 20 s)."""
import json, os
def S(*a): return [dict(name=n, duration=t, symptoms=s.split(), contagion=c) for n, t, s, c in a]
D = {}
def m(id, n, f, mo, d, s, p="", b="", w=0., a=0., c=1., l=False, q=300): D[id] = dict(name=n, pathogen=f, morphology=mo, description=d, planets=p.split(), bord=b, wound=w, air=a, contact=c, lethal=l, cure=q, stages=s)
V, B, C, P, R, N = "virus", "bactérie", "champignon", "parasite", "prion", "nanite"
# ---- à bord
m("grippe_quart", "Grippe de quart", V, "Virions ronds hérissés de pointes courtes, par paquets.", "Court d'un quart à l'autre dès que l'air se renouvelle mal. Bénigne, mais elle vide les postes.",
  S(("Incubation", 480, "", .02), ("Fièvre", 900, "fievre toux fatigue", .07), ("Convalescence", 480, "fatigue", .01)), b="promiscuite", q=180)
m("legionelle_cuves", "Légionelle des cuves", B, "Bâtonnets trapus, isolés ou par deux, dans les gouttelettes.", "Prospère dans l'eau tiède des réserves et voyage dans la vapeur. Elle ne passe presque pas d'une personne à l'autre.",
  S(("Incubation", 600, "", 0), ("Toux sèche", 900, "toux fievre", 0), ("Pneumonie", 1500, "toux dyspnee fievre faiblesse", .01), ("Détresse", 900, "dyspnee hemorragie vertiges", .01), ("Défaillance", 300, "dyspnee mort", 0)), b="eau", l=True, q=360)
m("mycose_conduits", "Mycose des conduits", C, "Filaments ramifiés portant des grappes de spores vertes.", "Pousse dans les gaines d'air négligées et tombe des bouches en poussière verte.",
  S(("Spores inhalées", 600, "", 0), ("Démangeaisons", 1200, "eruption toux", .02), ("Plaques", 1500, "eruption toux dyspnee", .03)), b="air", q=240)
m("gastro_soute", "Gastro de la soute", B, "Chaînettes de billes serrées, très mobiles.", "Rations mal conservées et mains sales. Courte, violente, très contagieuse.",
  S(("Incubation", 240, "", .02), ("Crise", 600, "nausee crampes fievre", .09), ("Récupération", 420, "fatigue", .02)), b="nourriture", q=150)
m("ver_cultures", "Ver des cultures", P, "Vers annelés à crochets, longs de deux millimètres.", "Pond dans la terre des serres. Il se nourrit de vos repas et vous laisse la faim.",
  S(("Installation", 900, "", 0), ("Fringale", 1800, "faim fatigue", 0), ("Migration", 1500, "faim douleur crampes", 0)), b="serre", q=300)
m("somnose_cryo", "Somnose de cryogénie", R, "Protéines repliées en feuillets, empilées comme des tuiles.", "Touche ceux qui sortent mal de cryogénie : le cerveau garde l'habitude de dormir.",
  S(("Latence", 900, "", 0), ("Absences", 1500, "somnolence vertiges", 0), ("Rêve éveillé", 1800, "somnolence hallucinations fatigue", 0)), b="cryo", c=0., q=420)
m("peste_soute", "Fièvre des morts", B, "Bâtonnets en épingle, entourés d'une capsule claire.", "Se lève des corps qu'on laisse sans sépulture. Une morgue froide l'arrête.",
  S(("Incubation", 420, "", .02), ("Fièvre haute", 900, "fievre frissons faiblesse", .06), ("Hémorragies", 900, "fievre hemorragie vertiges", .08), ("Défaillance", 240, "mort", .08)), b="cadavre", l=True, q=360)
m("rouille_rouge", "Rouille rouge", N, "Grains métalliques à six pointes qui s'assemblent en dentelle rouge.", "Poussière de Rethium entrée dans le sang : elle bâtit, cellule après cellule. La seule maladie qui ne soit pas vivante.",
  S(("Poussière", 900, "", 0), ("Picotements", 1200, "douleur acouphenes", .01), ("Dentelle", 1500, "rouille douleur crampes", .02), ("Statue", 900, "rouille hallucinations dyspnee", .03), ("Défaillance", 300, "rouille mort", .03)), p="rethium kepler_452_b", w=.15, a=.04, l=True, q=480)
# ---- planètes
m("fievre_kepler", "Fièvre de Kepler", V, "Virions icosaédriques, inclusions dans les globules blancs.", "Transmise par les morsures et griffures de la faune de Kepler-442b.",
  S(("Incubation", 900, "", 0), ("Phase fébrile", 1200, "fievre fatigue", .04), ("Phase aiguë", 1500, "fievre nausee vertiges faiblesse", .08), ("Convalescence", 900, "fatigue", 0)), p="kepler_442b kepler_62_e kepler_1649_c", w=.25, c=.6, q=240)
m("toux_grise", "Toux grise de Trappist", C, "Spores grises septées, filaments ramifiés.", "Spores en suspension dans l'air de Trappist-1e : à ne respirer qu'avec un casque.",
  S(("Colonisation", 1200, "", 0), ("Toux sèche", 1800, "toux", .06), ("Atteinte pulmonaire", 2400, "toux dyspnee fatigue fievre", .12), ("Détresse respiratoire", 1200, "toux dyspnee hemorragie faiblesse vertiges", .15), ("Défaillance", 300, "dyspnee hallucinations mort", .1)), p="trappist_1e cancri_55_e gliese_1061_d", w=.05, a=.06, l=True, q=420)
m("silence_rouge", "Syndrome du Silence rouge", R, "Protéines repliées en spirale, sans rien de vivant autour.", "Les derniers messages de la colonie de Mars parlaient d'un son que personne d'autre n'entendait.",
  S(("Bourdonnement", 900, "acouphenes", 0), ("Isolement", 1500, "acouphenes somnolence", 0), ("Voix", 1800, "acouphenes hallucinations vertiges", 0), ("Mutisme", 900, "hallucinations faiblesse", 0)), p="mars", a=.03, w=.05, c=0., q=420)
m("danse_aube", "Danse de l'Aube", V, "Virions en bâtonnet courbe, alignés comme des écailles.", "On se sent invincible, on court, on ne dort plus. Puis les muscles lâchent d'un coup. Proxima b.",
  S(("Éclat", 900, "euphorie", .05), ("Fièvre dansante", 1200, "euphorie fievre crampes", .08), ("Chute", 1200, "faiblesse fatigue crampes", .03)), p="proxima_b gliese_667_cc", a=.02, w=.1, q=240)
m("luminose", "Luminose de Ross", B, "Bâtonnets qui luisent en bleu quand on éteint la lampe.", "La peau s'allume. Joli, jusqu'à ce que tout ce qui chasse la nuit vous voie de loin. Ross 128 b.",
  S(("Reflets", 900, "", .02), ("Lueur", 1800, "luminescence", .05), ("Embrasement", 1200, "luminescence fievre douleur", .05)), p="ross_128_b luyten_b", a=.03, w=.12, q=240)
m("mousse_teegarden", "Mousse de Teegarden", C, "Coussinets de filaments bruns, crampons en étoile.", "S'accroche à la moindre égratignure et verdit la peau. Teegarden b.",
  S(("Greffe", 900, "", 0), ("Duvet", 1500, "eruption", .02), ("Tapis", 1500, "eruption fatigue dyspnee", .03)), p="teegarden_b kepler_186_f", w=.2, a=.01, q=270)
m("fievre_terminateur", "Fièvre du terminateur", B, "Billes en grappe, enveloppe épaisse et rouge.", "Vit sur la ligne entre le jour et la nuit : frissons et brûlures se relaient toutes les heures.",
  S(("Incubation", 600, "", 0), ("Alternance", 1500, "fievre frissons", .04), ("Emballement", 1200, "fievre frissons vertiges nausee", .06)), p="gliese_581c trappist_1b wolf_1061_c tau_ceti_e kepler_22_b mercure", w=.12, a=.03, q=300)
m("poumon_eau", "Poumon d'eau", P, "Larves plates à cils battants, translucides.", "On croit se noyer au sec. Les larves viennent des embruns de K2-18 b.",
  S(("Ponte", 900, "", 0), ("Gargouillis", 1500, "toux dyspnee", .02), ("Noyade sèche", 1500, "dyspnee vertiges faiblesse", .02), ("Défaillance", 300, "dyspnee mort", 0)), p="k2_18_b lhs_1140_b gj_1214_b", a=.03, w=.1, l=True, q=360)
m("cristallose", "Cristallose", N, "Aiguilles transparentes qui poussent quand on les éclaire.", "Silicates vivants des pluies de HD 188753 : les articulations crissent, puis se bloquent.",
  S(("Sable", 900, "", 0), ("Crissements", 1500, "crampes douleur", .01), ("Raideur", 1800, "rouille crampes", .01)), p="hd_188753_ab trappist_1g kepler_62_f venus", w=.15, a=.03, q=330)
m("voile_toi", "Voile de TOI-700", V, "Virions en forme de parapluie, posés sur la cornée.", "La lumière rouge de l'étoile l'entretient ; les yeux se couvrent d'un voile sombre. TOI-700 d.",
  S(("Incubation", 900, "", .01), ("Voile", 1500, "cecite", .04), ("Nuit", 1200, "cecite vertiges fievre", .06), ("Retour", 600, "fatigue", 0)), p="toi_700_d tau_ceti_f wasp_12_b", a=.03, w=.08, q=270)
R_ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
def write(extra={}):
    for p in ("src/main/resources/data/rebirth/maladies.json", "meridian/shared/maladies.json"): open(os.path.join(R_, p), "w").write(json.dumps(D, ensure_ascii=False, indent=1) + "\n")
if __name__ == "__main__": write(); print(len(D), "maladies")
