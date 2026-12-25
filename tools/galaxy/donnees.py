"""Systèmes et planètes réels (valeurs publiées arrondies, NASA Exoplanet Archive / littérature, connaissances à mi-2026).
Étoile : (id, nom, type spectral, Teff K, rayon R☉, masse M☉, AD °, Déc °, distance al, note)
Planète : (id, nom, a UA, période j, masse M⊕, masse_min?, rayon R⊕ (None = inconnu), Teq K, statut, note)
statut : confirmée, candidate, contestée. masse_min = masse minimale (vitesses radiales, M·sin i)."""

# Mondes que personne n'a encore confirmés : un compagnon envahi pour les étoiles à planète unique, et le but du voyage.
HYPOTHESES = {
 "alpha_centauri": [("alpha_centauri", "Alpha Centauri Ab", 1.05, 380.0, 1.02, False, 1.0, 290, "hypothétique", "Une seconde Terre, si elle existe : on la cherche depuis des siècles.")],
 "ross_128": [("ross_128_c", "Ross 128 c", 0.11, 33.0, 3.1, True, None, 190, "hypothétique", "")], "lhs_1140": [("lhs_1140_d", "LHS 1140 d", 0.21, 78.9, 4.8, True, None, 150, "candidate", "")],
 "gj_1214": [("gj_1214_c", "GJ 1214 c", 0.035, 6.4, 2.2, True, None, 380, "hypothétique", "")], "hd_188753": [("hd_188753_ac", "HD 188753 Ac", 1.6, 720.0, 60.0, True, None, 260, "hypothétique", "")],
 "kepler_1649": [("kepler_1649_d", "Kepler-1649 d", 0.14, 41.0, 1.9, True, None, 170, "hypothétique", "")], "kepler_22": [("kepler_22_c", "Kepler-22 c", 2.1, 1130.0, 24.0, True, None, 160, "hypothétique", "")],
 "kepler_442": [("kepler_442c", "Kepler-442 c", 0.14, 22.4, 3.6, True, None, 420, "hypothétique", "")], "wasp_12": [("wasp_12_c", "WASP-12 c", 0.31, 53.0, 90.0, True, None, 700, "hypothétique", "")],
 "kepler_452": [("kepler_452_c", "Kepler-452 c", 0.38, 84.0, 4.1, True, None, 430, "hypothétique", "")],
}
SYSTEMES = [
 (("sol", "Système solaire", "G2V", 5772, 1.0, 1.0, 0, 0, 0.0, "Le berceau. Le Rethium y est partout depuis l'ordre R-1 ; reste un passage, droit vers Alpha du Centaure."), [
   ("mercure", "Mercure", 0.387, 88.0, 0.055, False, 0.383, 440, "confirmée", "Écarts de 430 °C le jour à −180 °C la nuit."),
   ("venus", "Vénus", 0.723, 224.7, 0.815, False, 0.949, 737, "confirmée", "Effet de serre extrême, 92 bar de CO₂."),
   ("terre", "Terre", 1.0, 365.25, 1.0, False, 1.0, 288, "confirmée", "Monde d'origine, perdu au Rethium."),
   ("mars", "Mars", 1.524, 687.0, 0.107, False, 0.532, 210, "confirmée", "Site du Silence rouge (2836)."),
   ("jupiter", "Jupiter", 5.20, 4333, 317.8, False, 11.21, 165, "confirmée", "Géante gazeuse, Grande Tache rouge."),
   ("saturne", "Saturne", 9.58, 10759, 95.2, False, 9.45, 134, "confirmée", "Anneaux de glace."),
   ("uranus", "Uranus", 19.2, 30687, 14.5, False, 4.01, 76, "confirmée", "Géante de glaces couchée sur le côté."),
   ("neptune", "Neptune", 30.1, 60190, 17.1, False, 3.88, 72, "confirmée", "Vents les plus rapides du système."),
 ]),
 (("alpha_centauri", "Alpha du Centaure", "G2V+K1V+M5.5V", 5790, 1.22, 1.1, 219.9, -60.8, 4.37, "Trois étoiles : A, B et la naine rouge Proxima."), [
   ("proxima_b", "Proxima b (AUBE)", 0.0485, 11.19, 1.07, True, 1.07, 234, "confirmée", "Monde candidat AUBE ; en rotation synchrone probable."),
   ("proxima_d", "Proxima d", 0.029, 5.12, 0.26, True, None, 360, "confirmée", "Sous-terre très proche de l'étoile."),
 ]),
 (("barnard", "Étoile de Barnard", "M4V", 3200, 0.19, 0.16, 269.45, 4.69, 5.96, "Naine rouge ancienne, la plus rapide du ciel."), [
   ("barnard_b", "Barnard b", 0.023, 3.15, 0.30, True, None, 400, "confirmée", ""),
   ("barnard_c", "Barnard c", 0.027, 4.12, 0.34, True, None, 370, "confirmée", ""),
   ("barnard_d", "Barnard d", 0.019, 2.34, 0.26, True, None, 440, "confirmée", ""),
   ("barnard_e", "Barnard e", 0.038, 6.74, 0.19, True, None, 320, "confirmée", ""),
 ]),
 (("wolf_359", "Wolf 359", "M6V", 2800, 0.14, 0.11, 164.12, 7.0, 7.86, "Naine rouge éruptive."), [
   ("wolf_359_b", "Wolf 359 b", 0.018, 2.69, 3.8, True, None, 430, "candidate", "")]),
 (("lalande_21185", "Lalande 21185", "M2V", 3550, 0.39, 0.39, 165.83, 35.97, 8.31, "Naine rouge brillante de la Grande Ourse."), [
   ("lalande_21185_b", "Lalande 21185 b", 0.079, 12.95, 2.7, True, None, 370, "confirmée", ""),
   ("lalande_21185_c", "Lalande 21185 c", 2.9, 2946, 14.0, True, None, 60, "confirmée", ""),
 ]),
 (("epsilon_eridani", "Epsilon de l'Éridan", "K2V", 5080, 0.74, 0.82, 53.23, -9.46, 10.5, "Jeune étoile entourée de ceintures de débris."), [
   ("epsilon_eridani_b", "Epsilon Eridani b", 3.5, 2690, 210, False, 12.0, 115, "confirmée", "Géante dans une ceinture d'astéroïdes.")]),
 (("ross_128", "Ross 128", "M4V", 3190, 0.20, 0.17, 176.94, 0.80, 11.0, "Naine rouge calme, peu d'éruptions."), [
   ("ross_128_b", "Ross 128 b", 0.0496, 9.87, 1.40, True, 1.1, 280, "confirmée", "Tempérée, étoile calme.")]),
 (("tau_ceti", "Tau de la Baleine", "G8V", 5340, 0.79, 0.78, 26.02, -15.94, 11.9, "Proche cousine du Soleil, disque de débris dense."), [
   ("tau_ceti_g", "Tau Ceti g", 0.133, 20.0, 1.75, True, None, 470, "candidate", ""),
   ("tau_ceti_h", "Tau Ceti h", 0.243, 49.4, 1.83, True, None, 350, "candidate", ""),
   ("tau_ceti_e", "Tau Ceti e", 0.538, 162.9, 3.93, True, None, 240, "candidate", ""),
   ("tau_ceti_f", "Tau Ceti f", 1.334, 636.1, 3.93, True, None, 150, "candidate", ""),
 ]),
 (("gliese_1061", "Gliese 1061", "M5.5V", 2950, 0.16, 0.12, 53.99, -44.51, 12.0, ""), [
   ("gliese_1061_b", "Gliese 1061 b", 0.021, 3.20, 1.4, True, None, 410, "confirmée", ""),
   ("gliese_1061_c", "Gliese 1061 c", 0.035, 6.69, 1.7, True, None, 275, "confirmée", ""),
   ("gliese_1061_d", "Gliese 1061 d", 0.054, 13.03, 1.6, True, None, 220, "confirmée", ""),
 ]),
 (("yz_ceti", "YZ de la Baleine", "M4.5V", 3150, 0.16, 0.14, 18.13, -16.99, 12.1, "Champ magnétique planétaire possiblement détecté (aurores)."), [
   ("yz_ceti_b", "YZ Ceti b", 0.016, 2.02, 0.70, True, None, 470, "confirmée", ""),
   ("yz_ceti_c", "YZ Ceti c", 0.022, 3.06, 1.14, True, None, 410, "confirmée", ""),
   ("yz_ceti_d", "YZ Ceti d", 0.028, 4.66, 1.09, True, None, 360, "confirmée", ""),
 ]),
 (("luyten", "Étoile de Luyten", "M3.5V", 3380, 0.29, 0.29, 111.85, 5.23, 12.35, ""), [
   ("luyten_c", "Luyten c", 0.036, 4.72, 1.18, True, None, 410, "confirmée", ""),
   ("luyten_b", "Luyten b", 0.091, 18.65, 2.89, True, None, 260, "confirmée", "Super-Terre dans la zone habitable."),
 ]),
 (("teegarden", "Étoile de Teegarden", "M7V", 2900, 0.11, 0.10, 43.25, 16.88, 12.5, "Naine rouge ultra-froide."), [
   ("teegarden_b", "Teegarden b", 0.026, 4.91, 1.05, True, 1.02, 264, "confirmée", "Indice de similarité terrestre parmi les plus élevés."),
   ("teegarden_c", "Teegarden c", 0.045, 11.41, 1.11, True, None, 200, "confirmée", ""),
   ("teegarden_d", "Teegarden d", 0.079, 26.13, 0.82, True, None, 150, "confirmée", ""),
 ]),
 (("wolf_1061", "Wolf 1061", "M3V", 3340, 0.31, 0.29, 247.58, -12.66, 14.0, ""), [
   ("wolf_1061_b", "Wolf 1061 b", 0.038, 4.89, 1.9, True, None, 440, "confirmée", ""),
   ("wolf_1061_c", "Wolf 1061 c", 0.089, 17.87, 3.4, True, None, 280, "confirmée", ""),
   ("wolf_1061_d", "Wolf 1061 d", 0.47, 217.2, 7.7, True, None, 120, "confirmée", ""),
 ]),
 (("gliese_876", "Gliese 876", "M4V", 3350, 0.38, 0.37, 343.32, -14.26, 15.2, "Trois planètes en résonance 1:2:4."), [
   ("gliese_876_d", "Gliese 876 d", 0.021, 1.94, 6.8, True, None, 590, "confirmée", ""),
   ("gliese_876_c", "Gliese 876 c", 0.13, 30.1, 226, True, None, 240, "confirmée", ""),
   ("gliese_876_b", "Gliese 876 b", 0.21, 61.1, 725, True, None, 190, "confirmée", ""),
   ("gliese_876_e", "Gliese 876 e", 0.33, 124.3, 14.6, True, None, 150, "confirmée", ""),
 ]),
 (("gliese_832", "Gliese 832", "M2V", 3590, 0.48, 0.45, 323.39, -49.0, 16.2, ""), [
   ("gliese_832_b", "Gliese 832 b", 3.4, 3657, 216, True, None, 70, "confirmée", "")]),
 (("eridani_82", "82 de l'Éridan", "G6V", 5400, 0.92, 0.85, 49.98, -43.07, 19.7, ""), [
   ("eridani_82_b", "82 Eridani b", 0.12, 18.3, 2.7, True, None, 600, "candidate", ""),
   ("eridani_82_c", "82 Eridani c", 0.21, 40.1, 2.4, True, None, 460, "candidate", ""),
   ("eridani_82_d", "82 Eridani d", 0.35, 90.3, 4.8, True, None, 350, "candidate", ""),
 ]),
 (("gliese_581", "Gliese 581", "M3V", 3480, 0.30, 0.31, 229.86, -7.72, 20.5, "Naine rouge de la Balance."), [
   ("gliese_581e", "Gliese 581 e", 0.028, 3.15, 1.7, True, None, 470, "confirmée", ""),
   ("gliese_581b", "Gliese 581 b", 0.041, 5.37, 15.8, True, None, 390, "confirmée", ""),
   ("gliese_581c", "Gliese 581 c", 0.073, 12.92, 5.5, True, 1.6, 300, "confirmée", "Bord chaud de la zone habitable."),
 ]),
 (("ltt_1445", "LTT 1445 A", "M3V", 3340, 0.27, 0.26, 45.46, -16.59, 22.4, "Triple système de naines rouges."), [
   ("ltt_1445_c", "LTT 1445 A c", 0.027, 3.12, 1.5, False, 1.15, 510, "confirmée", ""),
   ("ltt_1445_b", "LTT 1445 A b", 0.038, 5.36, 2.9, False, 1.30, 430, "confirmée", ""),
   ("ltt_1445_d", "LTT 1445 A d", 0.09, 24.3, 2.7, True, None, 280, "confirmée", ""),
 ]),
 (("gliese_667", "Gliese 667 C", "M1.5V", 3350, 0.42, 0.33, 259.75, -34.99, 23.6, "Étoile d'un système triple."), [
   ("gliese_667_cb", "Gliese 667 Cb", 0.05, 7.2, 5.6, True, None, 450, "confirmée", ""),
   ("gliese_667_cc", "Gliese 667 Cc", 0.125, 28.1, 3.8, True, None, 277, "confirmée", "Zone habitable."),
 ]),
 (("gliese_357", "Gliese 357", "M2.5V", 3500, 0.34, 0.34, 144.0, -21.66, 31.0, ""), [
   ("gliese_357_b", "Gliese 357 b", 0.035, 3.93, 1.84, False, 1.22, 525, "confirmée", ""),
   ("gliese_357_c", "Gliese 357 c", 0.061, 9.12, 3.4, True, None, 400, "confirmée", ""),
   ("gliese_357_d", "Gliese 357 d", 0.204, 55.7, 6.1, True, None, 220, "confirmée", ""),
 ]),
 (("gliese_436", "Gliese 436", "M2.5V", 3420, 0.42, 0.45, 175.55, 26.7, 31.9, ""), [
   ("gliese_436_b", "Gliese 436 b", 0.029, 2.64, 22.1, False, 4.2, 700, "confirmée", "Neptune chaude qui perd son atmosphère en queue de comète.")]),
 (("l_98_59", "L 98-59", "M3V", 3410, 0.30, 0.27, 124.53, -68.31, 34.6, ""), [
   ("l_98_59_b", "L 98-59 b", 0.022, 2.25, 0.40, False, 0.85, 610, "confirmée", ""),
   ("l_98_59_c", "L 98-59 c", 0.032, 3.69, 2.2, False, 1.38, 520, "confirmée", ""),
   ("l_98_59_d", "L 98-59 d", 0.049, 7.45, 1.9, False, 1.52, 415, "confirmée", ""),
   ("l_98_59_e", "L 98-59 e", 0.072, 12.8, 3.0, True, None, 340, "confirmée", ""),
   ("l_98_59_f", "L 98-59 f", 0.10, 23.1, 2.5, True, None, 285, "candidate", ""),
 ]),
 (("trappist_1", "TRAPPIST-1", "M8V", 2570, 0.12, 0.09, 346.62, -5.04, 40.7, "Sept planètes rocheuses serrées autour d'une naine ultra-froide."), [
   ("trappist_1b", "TRAPPIST-1 b", 0.0115, 1.51, 1.37, False, 1.12, 400, "confirmée", ""),
   ("trappist_1c", "TRAPPIST-1 c", 0.0158, 2.42, 1.31, False, 1.10, 340, "confirmée", ""),
   ("trappist_1d", "TRAPPIST-1 d", 0.0223, 4.05, 0.39, False, 0.79, 288, "confirmée", ""),
   ("trappist_1e", "TRAPPIST-1 e", 0.0293, 6.10, 0.69, False, 0.92, 250, "confirmée", ""),
   ("trappist_1f", "TRAPPIST-1 f", 0.0385, 9.21, 1.04, False, 1.05, 218, "confirmée", ""),
   ("trappist_1g", "TRAPPIST-1 g", 0.0469, 12.35, 1.32, False, 1.13, 198, "confirmée", ""),
   ("trappist_1h", "TRAPPIST-1 h", 0.0619, 18.77, 0.33, False, 0.76, 173, "confirmée", ""),
 ]),
 (("cancri_55", "55 du Cancer", "K0IV-V", 5200, 0.94, 0.91, 133.15, 28.33, 41.0, "Système à cinq planètes, étoile double."), [
   ("cancri_55_e", "55 Cancri e", 0.0154, 0.74, 8.0, False, 1.88, 2000, "confirmée", "Monde de lave, atmosphère secondaire possible."),
   ("cancri_55_b", "55 Cancri b", 0.113, 14.65, 264, True, None, 700, "confirmée", ""),
   ("cancri_55_c", "55 Cancri c", 0.237, 44.4, 54, True, None, 470, "confirmée", ""),
   ("cancri_55_f", "55 Cancri f", 0.77, 260, 47, True, None, 260, "confirmée", ""),
   ("cancri_55_d", "55 Cancri d", 5.9, 5169, 1210, True, None, 110, "confirmée", ""),
 ]),
 (("hd_40307", "HD 40307", "K2.5V", 4950, 0.72, 0.77, 88.52, -60.02, 42.0, ""), [
   ("hd_40307_b", "HD 40307 b", 0.047, 4.31, 4.0, True, None, 800, "confirmée", ""),
   ("hd_40307_c", "HD 40307 c", 0.081, 9.62, 6.6, True, None, 600, "confirmée", ""),
   ("hd_40307_d", "HD 40307 d", 0.134, 20.4, 8.8, True, None, 470, "confirmée", ""),
   ("hd_40307_g", "HD 40307 g", 0.60, 197.8, 7.1, True, None, 230, "confirmée", ""),
 ]),
 (("upsilon_andromedae", "Upsilon d'Andromède", "F8V", 6100, 1.48, 1.27, 24.2, 41.4, 44.0, ""), [
   ("ups_and_b", "Upsilon Andromedae b", 0.059, 4.62, 219, True, None, 1500, "confirmée", ""),
   ("ups_and_c", "Upsilon Andromedae c", 0.83, 241.3, 630, True, None, 400, "confirmée", ""),
   ("ups_and_d", "Upsilon Andromedae d", 2.53, 1276, 1300, True, None, 220, "confirmée", ""),
 ]),
 (("uma_47", "47 de la Grande Ourse", "G1V", 5890, 1.17, 1.03, 164.87, 40.43, 46.0, "Analogue du système solaire."), [
   ("uma_47_b", "47 UMa b", 2.1, 1078, 795, True, None, 190, "confirmée", ""),
   ("uma_47_c", "47 UMa c", 3.6, 2391, 172, True, None, 145, "confirmée", ""),
   ("uma_47_d", "47 UMa d", 11.6, 14002, 521, True, None, 80, "confirmée", ""),
 ]),
 (("gj_1214", "GJ 1214", "M4.5V", 3100, 0.21, 0.18, 258.83, 4.96, 47.8, ""), [
   ("gj_1214_b", "GJ 1214 b", 0.014, 1.58, 8.2, False, 2.74, 550, "confirmée", "Mini-Neptune à brume épaisse.")]),
 (("lhs_1140", "LHS 1140", "M4.5V", 3100, 0.21, 0.18, 11.25, -15.27, 48.8, "Naine rouge calme de la Baleine."), [
   ("lhs_1140_c", "LHS 1140 c", 0.027, 3.78, 1.9, False, 1.27, 420, "confirmée", ""),
   ("lhs_1140_b", "LHS 1140 b", 0.0946, 24.74, 5.6, False, 1.73, 226, "confirmée", "Monde-océan glacé possible (THALASSA ?)."),
 ]),
 (("pegasi_51", "51 de Pégase", "G2IV", 5770, 1.24, 1.11, 344.37, 20.77, 50.6, "Première exoplanète autour d'une étoile type Soleil (1995)."), [
   ("pegasi_51_b", "51 Pegasi b (Dimidium)", 0.052, 4.23, 150, True, None, 1250, "confirmée", "")]),
 (("beta_pictoris", "Bêta du Peintre", "A6V", 8050, 1.5, 1.8, 86.82, -51.07, 63.4, "Étoile jeune (~20 Ma), immense disque de débris."), [
   ("beta_pic_c", "Bêta Pictoris c", 2.7, 1200, 2700, False, None, 400, "confirmée", ""),
   ("beta_pic_b", "Bêta Pictoris b", 10.0, 8400, 3500, False, 16.0, 1700, "confirmée", "Encore chaude de sa formation."),
 ]),
 (("hd_189733", "HD 189733", "K1.5V", 5050, 0.76, 0.81, 300.18, 22.71, 64.5, "Étoile double du Petit Renard."), [
   ("hd_189733_b", "HD 189733 b", 0.031, 2.22, 359, False, 12.7, 1200, "confirmée", "Pluie de verre latérale à 8 000 km/h.")]),
 (("toi_700", "TOI-700", "M2V", 3480, 0.42, 0.42, 97.10, -65.58, 101.4, "Naine rouge calme de la Dorade."), [
   ("toi_700_b", "TOI-700 b", 0.068, 9.98, 1.1, True, 1.04, 415, "confirmée", ""),
   ("toi_700_c", "TOI-700 c", 0.093, 16.05, 7.5, True, 2.65, 355, "confirmée", ""),
   ("toi_700_e", "TOI-700 e", 0.134, 27.8, 0.8, True, 0.95, 270, "confirmée", ""),
   ("toi_700_d", "TOI-700 d", 0.163, 37.4, 1.7, True, 1.14, 269, "confirmée", "Zone habitable, rayon terrestre."),
 ]),
 (("k2_18", "K2-18", "M2.5V", 3460, 0.41, 0.36, 172.56, 7.59, 124.0, ""), [
   ("k2_18_c", "K2-18 c", 0.06, 8.96, 5.6, True, None, 360, "confirmée", ""),
   ("k2_18_b", "K2-18 b", 0.143, 32.94, 8.6, False, 2.61, 255, "confirmée", "Monde « hycéen » possible : océan sous atmosphère d'hydrogène."),
 ]),
 (("hr_8799", "HR 8799", "A5V", 7430, 1.34, 1.5, 346.87, 21.13, 133.0, "Quatre géantes photographiées directement."), [
   ("hr_8799_e", "HR 8799 e", 16.4, 18000, 3000, False, None, 1150, "confirmée", ""),
   ("hr_8799_d", "HR 8799 d", 27.0, 37000, 3000, False, None, 1100, "confirmée", ""),
   ("hr_8799_c", "HR 8799 c", 42.0, 82000, 3000, False, None, 1100, "confirmée", ""),
   ("hr_8799_b", "HR 8799 b", 68.0, 165000, 2200, False, None, 900, "confirmée", ""),
 ]),
 (("hd_188753", "HD 188753", "K0V (triple)", 5750, 1.1, 1.06, 298.9, 41.87, 149.0, "Système triple : trois soleils dans le ciel."), [
   ("hd_188753_ab", "HD 188753 Ab", 0.045, 3.35, 362, False, None, 1300, "contestée", "Annoncée en 2005, non confirmée depuis.")]),
 (("hd_209458", "HD 209458", "G0V", 6070, 1.16, 1.12, 330.79, 18.88, 157.0, ""), [
   ("hd_209458_b", "HD 209458 b (Osiris)", 0.047, 3.52, 219, False, 15.1, 1450, "confirmée", "S'évapore : nuage d'hydrogène en queue.")]),
 (("kepler_16", "Kepler-16", "K+M (binaire)", 4450, 0.65, 0.69, 289.08, 51.76, 245.0, "Deux soleils : couchers doubles."), [
   ("kepler_16_b", "Kepler-16 b", 0.705, 228.8, 105, False, 8.4, 200, "confirmée", "Planète circumbinaire (« Tatooine »).")]),
 (("kepler_1649", "Kepler-1649", "M5V", 3240, 0.23, 0.20, 291.0, 41.0, 301.0, "Coordonnées approchées."), [
   ("kepler_1649_b", "Kepler-1649 b", 0.051, 8.69, 1.0, True, 1.02, 480, "confirmée", ""),
   ("kepler_1649_c", "Kepler-1649 c", 0.083, 19.54, 1.2, True, 1.06, 234, "confirmée", ""),
 ]),
 (("kepler_186", "Kepler-186", "M1V", 3790, 0.52, 0.54, 298.65, 43.95, 579.0, ""), [
   ("kepler_186_b", "Kepler-186 b", 0.038, 3.89, 1.2, True, 1.07, 580, "confirmée", ""),
   ("kepler_186_c", "Kepler-186 c", 0.057, 7.27, 1.9, True, 1.25, 470, "confirmée", ""),
   ("kepler_186_d", "Kepler-186 d", 0.086, 13.34, 2.5, True, 1.39, 380, "confirmée", ""),
   ("kepler_186_e", "Kepler-186 e", 0.12, 22.41, 2.2, True, 1.33, 320, "confirmée", ""),
   ("kepler_186_f", "Kepler-186 f", 0.43, 129.9, 1.5, True, 1.17, 188, "confirmée", "Première planète de taille terrestre en zone habitable (2014)."),
 ]),
 (("kepler_22", "Kepler-22", "G5V", 5520, 0.98, 0.97, 289.22, 47.88, 635.0, ""), [
   ("kepler_22_b", "Kepler-22 b", 0.85, 289.9, 9.1, True, 2.10, 262, "confirmée", "")]),
 (("kepler_62", "Kepler-62", "K2V", 4925, 0.64, 0.69, 283.21, 45.35, 990.0, ""), [
   ("kepler_62_b", "Kepler-62 b", 0.056, 5.71, 2.1, True, 1.31, 750, "confirmée", ""),
   ("kepler_62_c", "Kepler-62 c", 0.093, 12.44, 0.1, True, 0.54, 580, "confirmée", ""),
   ("kepler_62_d", "Kepler-62 d", 0.12, 18.16, 5.5, True, 1.95, 510, "confirmée", ""),
   ("kepler_62_e", "Kepler-62 e", 0.427, 122.4, 4.5, True, 1.61, 270, "confirmée", ""),
   ("kepler_62_f", "Kepler-62 f", 0.718, 267.3, 2.8, True, 1.41, 208, "confirmée", ""),
 ]),
 (("kepler_442", "Kepler-442", "K1V", 4400, 0.60, 0.61, 285.36, 39.28, 1206.0, ""), [
   ("kepler_442b", "Kepler-442 b", 0.409, 112.3, 2.3, True, 1.34, 233, "confirmée", "Parmi les mondes les plus propices connus.")]),
 (("wasp_12", "WASP-12", "F9V", 6300, 1.6, 1.4, 97.64, 29.67, 1400.0, ""), [
   ("wasp_12_b", "WASP-12 b", 0.023, 1.09, 467, False, 21.3, 2580, "confirmée", "Dévorée par son étoile, en forme d'œuf.")]),
 (("kepler_452", "Kepler-452", "G2V", 5760, 1.11, 1.04, 296.0, 44.28, 1800.0, "« Cousine de la Terre »."), [
   ("kepler_452_b", "Kepler-452 b", 1.046, 384.8, 5.0, True, 1.63, 265, "confirmée", "Année de 385 jours autour d'une étoile type Soleil.")]),
]
for _s, _p in SYSTEMES: _p.extend(HYPOTHESES.get(_s[0], []))
