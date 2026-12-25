"""Ce qui remplit chaque région entre ses grandes formes. (monde, région) : (cortège, thème, densité, réglages). Les cortèges sont dans genese.CORTEGES ;
le thème est nommé fichier.variable. sauf : familles à taire ; plus : groupes de plus (famille, tailles, nombre, pente) ; fins : part du ras du sol ; eau : posé sous l'eau.
Une région voulue vide (miroir noir, erg, talc) reste claire : on n'y met que ce que le vent y laisserait."""
E_ = dict
C = {
 "alpha_centauri": {},   # écrit à la main dans planetes/alpha.py
 "mars": {"erg": ("desert", "rouges.r", .55, E_(fins=.8)), "labyrinthe": ("desert", "rouges.r", 1.2), "calotte": ("glace+desert", "rouges.froid", .8)},
 "proxima_b": {"lisiere": ("savane", "rouges.au2", 1.15, E_(plus=[("arbre_etage", (16, 28), 1.6, 2.2), ("tronc_creux", (14, 20), .6, 1.)])), "glacis": ("glace", "rouges.nuitg", 1.1), "fournaise": ("desert+cristal", "rouges.au", 1.1)},
 "ross_128_b": {"bois_lanterne": ("nuit", "rouges.n1", 1.2, E_(plus=[("arbre_tresse", (28, 46), .5, 2.), ("arbre_etage", (16, 26), 1.4, 2.2)])), "champs_de_lueur": ("nuit", "rouges.n2", 1.25), "gouffre": ("nuit", "rouges.n1", 1., E_(plus=[("tour_moussue", (26, 50), .6, 4.)]))},
 "teegarden_b": {"chapeaux": ("nuit", "rouges.c1", 1.1, E_(sauf=("touffe",), plus=[("polypores", (12, 26), 1.4, 2.)])), "voilettes": ("nuit", "rouges.c3", 1.15, E_(sauf=("touffe", "jeune_arbre"))), "moisissure": ("chair+corail", "rouges.or_", .9, E_(sauf=("os_epars",)))},
 "gliese_581c": {"salar": ("sel", "rouges.se", .7, E_(fins=.7)), "roseraie": ("sel", "rouges.se", 1.25), "halite": ("sel", "rouges.se", 1.3)},
 "trappist_1b": {"croute": ("lave", "rouges.fe", 1.1), "orgues_noires": ("lave", "rouges.fe", 1.2), "soufriere": ("lave+sel", "rouges.sf", .9, E_(sauf=("congere",)))},
 "trappist_1e": {"jardin_de_bal": ("nuit", "rouges.su", .9, E_(sauf=("panaches",), plus=[("arbre_etage", (16, 28), 1.2, 2.)])), "bois_de_suie": ("foret", "rouges.su", .8), "dunes_grises": ("desert", "rouges.pe", .8, E_(plus=[("jeune_arbre", (7, 13), 2.5, 2.), ("souche", (4, 8), 1.4, 1.8)]))},
 "trappist_1g": {"plateaux": ("glace", "rouges.gl", 1.1), "mer_gelee": ("glace", "rouges.gl", .9), "dents": ("glace+cristal", "rouges.gl", .9)},
 "mercure": {"regolithe": ("desert", "mineraux.hg", .7, E_(sauf=("yardang", "table_de_pierre", "tafoni"), plus=[("druse", (3, 6), 1.6, 3.)])), "fonderie": ("metal", "mineraux.hg", 1.1), "ombre": ("cristal+glace", "mineraux.om", .9)},
 "venus": {"crepes": ("lave", "mineraux.vb", 1.), "tesseres": ("lave+desert", "mineraux.vb", .9), "iles_d_ecume": ("sel", "mineraux.vh", 1., E_(sauf=("gours",)))},
 "gliese_667_cc": {"arches": ("desert+cristal", "mineraux.le", 1.), "archipel_suspendu": ("desert+cristal", "mineraux.le", 1., E_(plus=[("tour_moussue", (24, 44), .5, 4.)])), "dunes_de_ponce": ("desert", "mineraux.le", .8)},
 "tau_ceti_e": {"dunes_chargees": ("desert", "mineraux.bo", .7, E_(plus=[("epines", (4, 9), 3., 3.), ("dendrite", (5, 10), 3., 3.)])), "bobinier": ("metal", "mineraux.bo", 1.3), "mesas_foudroyees": ("desert+metal", "mineraux.bo", .9)},
 "wolf_1061_c": {"vagues": ("desert", "mineraux.ve_", 1.), "orgues": ("desert", "mineraux.ve_", 1.2), "steppe_couchee": ("savane", "mineraux.ve_", .9, E_(sauf=("cierges", "bouquet_fleurs")))},
 "kepler_62_f": {"sables": ("desert", "mineraux.ho", .7, E_(plus=[("eclaboussure", (4, 7), 3., 3.), ("druse", (3, 6), 2., 3.)])), "cadrans": ("cristal", "mineraux.ho", 1., E_(plus=[("jeune_arbre", (7, 13), 4., 2.4)])), "foret_arretee": ("foret", "mineraux.ho", 1., E_(plus=[("eclaboussure", (4, 8), 2., 3.), ("arbre_etage", (16, 28), 1.4, 2.2)]))},
 "kepler_452_b": {"collines_noires": ("metal", "mineraux.ma", 1.1, E_(sauf=("dendrite",))), "plaine_de_limaille": ("metal", "mineraux.ma", .8), "canyon_de_fer": ("metal+desert", "mineraux.ma", .9)},
 "cancri_55_e": {"feuillete": ("cristal", "mineraux.cb", 1.1), "jardin_de_diamants": ("cristal", "mineraux.cb", 1.5), "aiguilles_de_graphite": ("cristal+metal", "mineraux.cb", .9, E_(sauf=("dendrite",)))},
 "wasp_12_b": {"croute": ("lave+cristal", "mineraux.wa", 1.), "plasma": ("cristal+lave", "mineraux.wa", 1.)},
 "kepler_186_f": {"terrasses": ("metal", "mineraux.mo", 1., E_(plus=[("jeune_arbre", (7, 13), 3., 2.2), ("touffe", (3, 6), 6., 2.4)])), "cite": ("metal", "mineraux.mo", 1.1), "jardin_sec": ("savane", "mineraux.mo", 1.1, E_(plus=[("arbre_etage", (16, 28), 1.4, 2.), ("cubes", (4, 9), 2., 2.6)]))},
 "lhs_1140_b": {"hauts_fonds": ("corail", "eaux.co1", 1.1, E_(eau=True)), "recif": ("corail", "eaux.co2", 1.2, E_(eau=True)), "abysse": ("corail", "eaux.ab", 1.1, E_(eau=True)), "iles_basses": ("prairie+corail", "eaux.me", 1.)},
 "toi_700_d": {"jardin_rouge": ("foret", "eaux.sg", 1.1, E_(plus=[("arbre_tresse", (26, 42), .4, 2.)])), "marais_digestif": ("marais", "eaux.sv", 1.1), "racines": ("foret", "eaux.sg", 1.2, E_(plus=[("racines_arquees", (14, 24), 1.2, 2.4)]))},
 "k2_18_b": {"banquise": ("glace", "eaux.hy", 1.), "champs_de_bulles": ("corail+nuit", "eaux.hy", .7), "falaises_noires": ("glace+cristal", "eaux.hy", 1.)},
 "hd_188753_ab": {"nuees": ("sel", "eaux.nu", 1.1, E_(sauf=("gours", "barre"))), "silicate": ("cristal", "eaux.nu", 1.2), "orages": ("metal", "eaux.orx", 1.)},
 "kepler_442b": {"grande_prairie": ("prairie", "eaux.gr", 1.35, E_(plus=[("arbre_etage", (18, 30), .8, 2.)])), "bois_de_petales": ("foret", "eaux.bl", 1.15, E_(plus=[("arbre_tresse", (28, 44), .5, 2.)])), "roseliere": ("marais", "eaux.gr", 1.2)},
 "kepler_62_e": {"tapis": ("marais", "eaux.nf", 1.1), "mats": ("marais", "eaux.nf", 1.1), "mer_libre": ("corail", "eaux.nf", 1.1, E_(eau=True))},
 "kepler_22_b": {"mer_de_sable": ("desert+os", "eaux.sa", .55, E_(fins=.7)), "iles_rouges": ("savane", "eaux.sa", 1.2), "cote": ("savane", "eaux.sa", 1.)},
 "gj_1214_b": {"vasques": ("marais+sel", "eaux.et", .8, E_(sauf=("congere", "lampes"))), "sous_bois": ("foret", "eaux.et", 1.25, E_(plus=[("arbre_tresse", (28, 46), .5, 2.), ("gours", (3, 5), .6, 1.4)])), "cheminees": ("lave+savane", "eaux.et", .7, E_(sauf=("hornito", "lave_cordee")))},
 "lhs_1140_c": {"coulees": ("lave", "eaux.fb", 1.1), "soufriere_vive": ("lave+sel", "eaux.fb", .9, E_(sauf=("congere", "gours"))), "lac_acide": ("lave", "eaux.fb", 1.1)},
 "tau_ceti_f": {"peau": ("chair", "etranges.ch", 1.1), "visceres": ("chair", "etranges.gl_", 1.2), "os_a_nu": ("os+chair", "etranges.ch", .9)},
 "gliese_1061_d": {"tambours": ("os", "etranges.ta", .9, E_(plus=[("membrane_tendue", (6, 11), 3., 2.6), ("touffe", (3, 6), 5., 2.4)])), "ossuaire": ("os", "etranges.ta", 1.3), "cordes": ("os+desert", "etranges.ta", .9)},
 "luyten_b": {"marais": ("marais", "etranges.ra", 1.15), "mangrove": ("nuit", "etranges.ra", 1.1, E_(plus=[("arbre_tresse", (28, 44), .4, 2.)])), "collines_d_uranite": ("cristal+metal", "etranges.ra", .9)},
 "kepler_1649_c": {"rayons": ("prairie", "etranges.ru", .7, E_(sauf=("chaos", "barre", "galets"))), "miellat": ("nuit", "etranges.ru", .7, E_(sauf=("chaos", "barre", "racines_arquees"))), "cite_grise": ("os", "etranges.ru", .6, E_(sauf=("os_epars",)))},
 "toi_700_e": {"savane_d_or": ("savane", "nouveaux.sv", 1.2, E_(plus=[("arbre_etage", (16, 28), .8, 2.)])), "bois_cramoisi": ("foret", "nouveaux.sv", 1.25), "tours_de_craie": ("savane", "nouveaux.sv", 1.1)},
 "teegarden_c": {"miroir_noir": ("glace", "nouveaux.po", .35, E_(fins=.3)), "rideaux": ("glace+cristal", "nouveaux.po", .9), "dents": ("glace+cristal", "nouveaux.po", .9)},
 "cancri_55_f": {"talc": ("sel", "nouveaux.de", .45, E_(sauf=("gours",), fins=.6)), "crateres": ("sel+cristal", "nouveaux.de", .7, E_(sauf=("gours",))), "jardin_d_ombelles": ("prairie", "nouveaux.bu", 2.2, E_(sauf=("chaos", "barre"))), "bosquet": ("foret", "nouveaux.bv", 2., E_(sauf=("chaos", "barre", "tronc_creux"))), "etang": ("marais", "nouveaux.bv", 2., E_(sauf=("tronc_creux", "chaos")))},
 "wolf_1061_d": {"impacts": ("desert", "nouveaux.an", .8, E_(sauf=("yardang",), plus=[("druse", (3, 6), 2., 3.)])), "cimetiere": ("desert+cristal", "nouveaux.an", 1.), "rayures": ("desert", "nouveaux.an", .9)},
 "gliese_1061_c": {"foret_d_ambre": ("foret", "nouveaux.am", .9, E_(plus=[("druse", (3, 7), 3., 3.)])), "lac_de_resine": ("marais", "nouveaux.am", .8, E_(sauf=("lampes",))), "coulees": ("cristal", "nouveaux.am", 1.1)},
 "kepler_1649_b": {"deferlantes": ("desert+cristal", "nouveaux.gs", .8), "fours": ("lave", "nouveaux.gs", 1.1), "jardin_souffle": ("corail+cristal", "nouveaux.gt", 1.)},
 "trappist_1f": {"nef": ("glace+sel", "nouveaux.ne", .9, E_(sauf=("congere",))), "cristallerie": ("cristal", "nouveaux.nd", 1.5), "mer_close": ("glace", "nouveaux.ne", .8), "toit": ("glace", "nouveaux.ne", .7, E_(etage=1))},
 "kepler_186_d": {"ossuaire": ("os", "nouveaux.ob", 1.3), "dunes_de_craie": ("os+desert", "nouveaux.ob", .7), "bois_dormant": ("foret", "nouveaux.ob", 1.)},
}
def appliquer(G):
    """Ajoute à chaque région son cortège. G : le module genese, planètes chargées."""
    import sys
    for id, regions in C.items():
        m = G.MONDES[id]; G._cour = m; noms = {b["id"]: b for b in m.c["biomes"]}; assert not regions or set(regions) == set(noms), (id, set(noms) ^ set(regions))
        for r, (sorte, th, d, *o) in regions.items():
            o = o[0] if o else {}; b = noms[r]; mod, v = th.split("."); t = getattr(sys.modules["planetes." + mod], v); k = {q: o[q] for q in ("etage",) if q in o}
            if m.c.get("forme") == "creux": k["interieur"] = True
            b["actifs"] += G.cortege(sorte, t, d, o.get("sauf", ()), o.get("eau", False), **k)
            for fam, h, n, p in o.get("plus", ()): b["actifs"].append(G.A(fam, h, t, n, p, **k))
            if "fins" in o: b["semis"] = [dict(s, part=round(s["part"] * o["fins"], 4)) if any(q in s["b"] for q in ("galets_", "herbe_", "haute_", "fougerette_", "litiere_")) else s for s in b["semis"]]
