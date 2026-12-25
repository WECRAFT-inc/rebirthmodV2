"""Habitabilité et ressources des quarante mondes : ce qui y vit, ce que le sol donne à foison, ce qu'on n'y trouve pas, et le prix à payer pour s'y installer.
La question de l'événement est « où s'arrêter ? » : aucun monde n'est parfait, sauf le dernier."""
VIE = {"alpha_centauri", "proxima_b", "ross_128_b", "teegarden_b", "lhs_1140_b", "toi_700_d", "toi_700_e", "k2_18_b", "kepler_442b", "tau_ceti_f", "luyten_b", "kepler_62_e", "kepler_1649_c", "kepler_22_b", "gj_1214_b"}
# id : (note d'habitabilité 0 à 5, le prix à payer, abonde, manque)
_F = {
 "alpha_centauri": (5, "Aucun. On peut retirer son casque.", "Tout, en quantité raisonnable", "Rien"),
 "proxima_b": (4, "Vivre en marchant : la bande où l'on respire se déplace, et l'étoile a des colères.", "Cuivre, bois de cuivre, eau du terminateur", "Exotite"),
 "toi_700_e": (4, "Dormir en hauteur, toutes les nuits, pour toujours : la meute ne renonce pas.", "Terre fertile, bois, vivres, craie", "Métaux, exotite"),
 "kepler_442b": (3, "Un masque, et ne jamais courir devant les troupeaux.", "Bois, vivres, fibres, charbon", "Métaux, exotite"),
 "kepler_62_e": (3, "Reconstruire sa maison à chaque marée : le sol dérive et coule.", "Eau, vivres, fibres", "Pierre, métaux"),
 "teegarden_b": (3, "Partager la planète avec un être qui sait toujours où vous êtes.", "Vivres (champignons), fibres", "Métaux, pierre"),
 "kepler_22_b": (3, "Bâtir sur les îles, ne jamais s'arrêter entre deux.", "Or, grès, bois des îles", "Eau"),
 "lhs_1140_b": (2, "Vivre sous l'eau, d'évent en évent.", "Eau, oxygène, vivres, nacre", "Sol ferme, métaux"),
 "ross_128_b": (2, "Ne plus jamais voir le jour, ni laisser une lampe s'éteindre.", "Bois, matières lumineuses, charbon", "Métaux"),
 "gj_1214_b": (2, "Quatre-vingt-dix degrés dans la brume, et ce qui écoute.", "Eau en quantité, bois, cuivre", "Lumière, exotite"),
 "kepler_1649_c": (2, "Vivre chez elles, selon leurs règles.", "Vivres (miel), cire", "Métaux, pierre"),
 "toi_700_d": (1, "Tout ce qui pousse a faim.", "Bois, fibres, vivres", "Métaux, sommeil"),
 "tau_ceti_f": (1, "Habiter quelqu'un, et le savoir.", "Os (engrais), graisse, vivres", "Bois, métaux"),
 "luyten_b": (1, "Compter chaque heure passée dehors.", "Uranium, plomb, eau (à filtrer), un peu d'exotite", "Vivres sains"),
 "k2_18_b": (1, "Plus jamais de feu.", "Hydrogène, méthane, glace", "Oxygène, métaux"),
 "trappist_1e": (2, "Une terre morte, où tout serait à refaire.", "Charbon, suie, verre", "Vivres, eau"),
 "trappist_1f": (2, "Vivre à voix basse, sous un toit qui écoute.", "Glace, sel, mer sous la glace", "Métaux, vivres"),
 "trappist_1g": (1, "Moins soixante dehors, tous les jours.", "Glace : l'eau de cent vaisseaux", "Métaux, vivres"),
 "trappist_1b": (0, "Le sol est une croûte sur la lave.", "Cuivre, soufre, un peu d'exotite", "Eau, tout ce qui vit"),
 "mars": (1, "Le silence, et ce qu'il a déjà fait aux premiers.", "Fer, glace de la calotte", "Air, vivres, bois"),
 "mercure": (0, "Suivre l'ombre sans jamais s'arrêter.", "Fer, étain, un peu de glace au fond des cratères", "Air, tout ce qui vit"),
 "venus": (1, "Des îles d'écume tièdes, au-dessus d'un enfer.", "Pyrite, or, soufre", "Eau, sol ferme"),
 "gliese_581c": (0, "Baisser les yeux toute sa vie.", "Quartz, sel", "Eau, métaux, vivres"),
 "wolf_1061_c": (2, "Tout attacher, à commencer par soi.", "Or", "Eau, bois"),
 "wolf_1061_d": (0, "Vivre sous un toit de trois blocs, l'oreille au ciel.", "Métal météorique, fer, or, glace", "Vivres, air"),
 "teegarden_c": (0, "Aucune machine ne survit à l'orage.", "Exotite à foison, glace", "Vivres, métaux, énergie"),
 "gliese_667_cc": (2, "Un corps qui pèse deux fois trop, puis plus rien, trois fois par heure.", "Quartz, eau, pierre légère", "Vivres, métaux"),
 "tau_ceti_e": (1, "Porter l'orage sur soi.", "Cuivre à foison, un peu d'exotite", "Eau, vivres"),
 "hd_188753_ab": (0, "Pas de sol, mille degrés sous les nuages, et la pluie coupe.", "Quartz, améthyste, hydrogène", "Sol, eau, métaux"),
 "lhs_1140_c": (0, "Un air qui endort, un feu qui ne fume pas.", "Soufre à foison, fer, un peu d'exotite", "Eau, air"),
 "kepler_62_f": (1, "Refaire toujours les dix dernières secondes.", "Or, laiton", "Vivres, eau"),
 "gliese_1061_c": (2, "Ne jamais s'arrêter sous un arbre.", "Charbon, ambre, résine, bois pétrifié", "Métaux, vivres"),
 "gliese_1061_d": (1, "Un coup de tambour toutes les dix secondes, jour et nuit.", "Quartz, os", "Eau, métaux"),
 "kepler_186_f": (2, "Vivre dans la maison de quelqu'un qui peut revenir.", "Cuivre, charbon, pierre taillée", "Vivres, exotite"),
 "kepler_186_d": (1, "Parler sans cesse, ou dormir pour de bon.", "Os et craie : l'engrais de toute une colonie", "Métaux, bois"),
 "cancri_55_e": (0, "La foudre toutes les trente secondes.", "Charbon à foison, diamant, un peu d'exotite", "Eau, fer"),
 "cancri_55_f": (2, "De l'air pour quelques-uns seulement : il faudrait choisir qui.", "Quartz, air des bulles, terreau", "Métaux, exotite"),
 "kepler_1649_b": (0, "Quatre cents degrés. On y passe des minutes.", "Quartz, verre, cuivre", "Eau, temps"),
 "wasp_12_b": (0, "La planète n'existera bientôt plus.", "Exotite à foison, or", "Sol, eau, avenir"),
 "kepler_452_b": (2, "Vivre sans fer, sur un monde de fer.", "Fer à foison, exotite", "Eau, vivres"),
}
NOTE = {k: v[0] for k, v in _F.items()}; HABITABLE = {k: v[1] for k, v in _F.items()}; ABONDE = {k: v[2] for k, v in _F.items()}; MANQUE = {k: v[3] for k, v in _F.items()}

# ---- quatre essences pour le cœur de colonie : chaque monde en donne une, et toute route menant à Alpha passe par les quatre
ESSENCE = {"vie": ["alpha_centauri", "proxima_b", "ross_128_b", "teegarden_b", "gj_1214_b", "tau_ceti_f", "lhs_1140_b", "kepler_62_e", "kepler_1649_c", "kepler_442b", "toi_700_d", "toi_700_e", "kepler_22_b"],
 "feu": ["mercure", "venus", "gliese_581c", "tau_ceti_e", "lhs_1140_c", "trappist_1b", "cancri_55_e", "kepler_1649_b", "wasp_12_b", "wolf_1061_d"],
 "froid": ["mars", "teegarden_c", "hd_188753_ab", "k2_18_b", "trappist_1f", "trappist_1g", "cancri_55_f", "gliese_667_cc"],
 "memoire": ["luyten_b", "wolf_1061_c", "kepler_62_f", "gliese_1061_c", "gliese_1061_d", "trappist_1e", "kepler_186_d", "kepler_186_f", "kepler_452_b"]}
NOM_ESSENCE = {"vie": "Essence de vie", "feu": "Essence de feu", "froid": "Essence de froid", "memoire": "Essence de mémoire"}
DE = {m: e for e, l in ESSENCE.items() for m in l}
