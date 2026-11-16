/* =====================================================================
   MERIDIAN · moteur commun
   Partagé à l'identique par le Worker (autorité) et la console (mode démo).
   Aucune dépendance. Toutes les fonctions qui modifient l'état le font en
   place et renvoient les commandes à transmettre au mod.
   ===================================================================== */

const NAV_JSON = {
 "version": 1,
 "jump": {
  "maxLy": 12,
  "fuelPerLy": 0.5,
  "baseSeconds": 30,
  "secondsPerLy": 6
 },
 "ship": {
  "x": 0,
  "y": 100,
  "z": 0
 },
 "start": "sol",
 "systems": [
  {
   "id": "sol",
   "name": "Système solaire",
   "x": -2400,
   "y": 1800,
   "star": "Naine jaune (G2V)",
   "color": "#fff1a8",
   "description": "Berceau de l'humanité. Toutes ses planètes sont aujourd'hui saturées de Rethium.",
   "planets": [
    {
     "id": "mercure",
     "name": "Mercure",
     "pos": [
      650,
      85,
      -300
     ],
     "size": 70,
     "style": "rocky_grey",
     "atmosphere": "#bbbbbb",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "venus",
     "name": "Vénus",
     "pos": [
      -800,
      160,
      650
     ],
     "size": 130,
     "style": "toxic_yellow",
     "atmosphere": "#f0d27a",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "terre",
     "name": "Terre",
     "pos": [
      1300,
      115,
      850
     ],
     "size": 140,
     "style": "earth",
     "atmosphere": "#8cc8ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "mars",
     "name": "Mars",
     "pos": [
      -1400,
      70,
      -950
     ],
     "size": 100,
     "style": "desert_red",
     "atmosphere": "#e0a080",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "jupiter",
     "name": "Jupiter",
     "pos": [
      2050,
      205,
      -1400
     ],
     "size": 300,
     "style": "gas_orange",
     "atmosphere": "#e8c79a",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "saturne",
     "name": "Saturne",
     "pos": [
      -2250,
      250,
      1550
     ],
     "size": 260,
     "style": "gas_pale",
     "atmosphere": "#f0e2b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "ring": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "uranus",
     "name": "Uranus",
     "pos": [
      2625,
      40,
      2050
     ],
     "size": 190,
     "style": "ice_cyan",
     "atmosphere": "#a8f0f0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "neptune",
     "name": "Neptune",
     "pos": [
      -2875,
      130,
      -2250
     ],
     "size": 180,
     "style": "ice_blue",
     "atmosphere": "#7aa8ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "ceinture_sol",
     "name": "Ceinture d'astéroïdes",
     "pos": [
      -500,
      -1750
     ],
     "radius": 360,
     "density": "forte",
     "show": true
    }
   ]
  },
  {
   "id": "rex_magna_1",
   "name": "Rex Magna 1",
   "x": 0,
   "y": 0,
   "star": "Naine orange (K3V)",
   "color": "#ffb060",
   "description": "Carrefour de la région : la plupart des systèmes voisins sont à un saut.",
   "planets": [
    {
     "id": "rex_magna_1a",
     "name": "Rex Magna 1-a",
     "pos": [
      1050,
      190,
      -750
     ],
     "size": 240,
     "style": "gas_purple",
     "atmosphere": "#c9a0ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "rex_magna_1b",
     "name": "Rex Magna 1-b",
     "pos": [
      -950,
      55,
      900
     ],
     "size": 130,
     "style": "rocky_dark",
     "atmosphere": "#9aa4b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "ceinture_rex",
     "name": "Ceinture de Rex",
     "pos": [
      500,
      1250
     ],
     "radius": 320,
     "density": "moyenne",
     "show": true
    }
   ]
  },
  {
   "id": "kronos",
   "name": "Kronos",
   "x": -9,
   "y": -4,
   "star": "Naine jaune (G8V)",
   "color": "#ffe08a",
   "description": "Géante gazeuse annelée et sa grande lune brumeuse.",
   "planets": [
    {
     "id": "kronos_planet",
     "name": "Kronos",
     "pos": [
      -1300,
      235,
      -1050
     ],
     "size": 290,
     "style": "gas_pale",
     "atmosphere": "#f4dca0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "ring": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "neo_titan",
     "name": "Néo-Titan (équivalent de Titan)",
     "pos": [
      750,
      115,
      650
     ],
     "size": 150,
     "style": "titan",
     "atmosphere": "#d9a45a",
     "spin": 0.4,
     "dimension": "rebirth:neo_titan",
     "rethium": false,
     "env": {
      "g": 0.14,
      "t": -179,
      "atm": {
       "N2": 140,
       "CH4": 7
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Océan souterrain liquide",
       "show": true
      },
      {
       "k": "Pôles",
       "v": "Lacs d'hydrocarbures liquides",
       "show": true
      },
      {
       "k": "Saisons",
       "v": "Oui",
       "show": true
      },
      {
       "k": "Ressource",
       "v": "Diazote (N₂) en grande quantité",
       "show": true
      },
      {
       "k": "Température",
       "v": "−179 °C",
       "show": true
      },
      {
       "k": "Gravité",
       "v": "0,14 g",
       "show": true
      },
      {
       "k": "Atmosphère",
       "v": "N₂ 95 %, CH₄ 5 % · 147 kPa",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Non respirable, combinaison et lifepack",
       "show": true
      }
     ]
    },
    {
     "id": "ondine",
     "name": "Ondine",
     "pos": [
      -300,
      40,
      1550
     ],
     "size": 90,
     "style": "ice_white",
     "atmosphere": "#e8f4ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "anneaux_kronos",
     "name": "Débris des anneaux",
     "pos": [
      -750,
      -375
     ],
     "radius": 280,
     "density": "forte",
     "show": true
    }
   ]
  },
  {
   "id": "alpha_centauri",
   "name": "Alpha Centauri",
   "x": 58,
   "y": -20,
   "star": "Étoiles A, B et naine rouge Proxima",
   "color": "#ffd0a0",
   "description": "Le système le plus lointain de la région : il faut au moins six sauts depuis Rex Magna 1.",
   "planets": [
    {
     "id": "proxima_b",
     "name": "Proxima b du Centaure",
     "pos": [
      950,
      100,
      -500
     ],
     "size": 160,
     "style": "earth",
     "atmosphere": "#9cd0ff",
     "spin": 0.4,
     "dimension": "rebirth:proxima_b",
     "rethium": false,
     "env": {
      "g": 1.1,
      "t": 12,
      "atm": {
       "N2": 78,
       "O2": 21,
       "CO2": 0.4
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Très semblable à la Terre",
       "show": true
      },
      {
       "k": "Gravité",
       "v": "1,1 g",
       "show": true
      },
      {
       "k": "Température",
       "v": "≈ 12 °C",
       "show": true
      },
      {
       "k": "Atmosphère",
       "v": "Respirable · 100 kPa",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Habitable",
       "show": true
      }
     ]
    },
    {
     "id": "proxima_d",
     "name": "Proxima d",
     "pos": [
      -750,
      70,
      750
     ],
     "size": 90,
     "style": "rocky_grey",
     "atmosphere": "#bbbbbb",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "nuage_centauri",
     "name": "Nuage de poussières",
     "pos": [
      0,
      -1250
     ],
     "radius": 400,
     "density": "faible",
     "show": true
    }
   ]
  },
  {
   "id": "jovia_2",
   "name": "Jovia-2",
   "x": 14,
   "y": 10,
   "star": "Naine jaune (G5V)",
   "color": "#fff0a0",
   "description": "Géante gazeuse et ses lunes volcaniques.",
   "planets": [
    {
     "id": "jovia_2_planet",
     "name": "Jovia-2",
     "pos": [
      -1400,
      250,
      750
     ],
     "size": 300,
     "style": "gas_orange",
     "atmosphere": "#e8b888",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "io_2b",
     "name": "IO-2b",
     "pos": [
      650,
      85,
      -650
     ],
     "size": 120,
     "style": "io",
     "atmosphere": "#f2e070",
     "spin": 0.4,
     "dimension": "rebirth:io_2b",
     "rethium": false,
     "env": {
      "g": 0.18,
      "t": -143,
      "atm": {
       "CO2": 0.0005
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Activité sismique extrême",
       "show": true
      },
      {
       "k": "Radiations",
       "v": "Très fortes",
       "show": true
      },
      {
       "k": "Température",
       "v": "−143 °C",
       "show": true
      },
      {
       "k": "Ressource",
       "v": "Soufre",
       "show": true
      },
      {
       "k": "Atmosphère",
       "v": "Quasi nulle (vide)",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Hostile",
       "show": true
      }
     ]
    },
    {
     "id": "europa_2",
     "name": "Europa-2",
     "pos": [
      375,
      160,
      1300
     ],
     "size": 100,
     "style": "ice_white",
     "atmosphere": "#e8f4ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": []
  },
  {
   "id": "trappist_1",
   "name": "TRAPPIST-1",
   "x": 5,
   "y": -9,
   "star": "Naine rouge ultra-froide (M8V)",
   "color": "#ff7060",
   "description": "Sept planètes rocheuses serrées autour d'une petite étoile rouge.",
   "planets": [
    {
     "id": "trappist_1b",
     "name": "TRAPPIST-1 b",
     "pos": [
      500,
      115,
      -300
     ],
     "size": 120,
     "style": "lava",
     "atmosphere": "#ff9060",
     "spin": 0.4,
     "dimension": "rebirth:trappist_1b",
     "rethium": false,
     "env": {
      "g": 1.0,
      "t": 230,
      "atm": {
       "CO2": 1
      }
     },
     "info": [
      {
       "k": "Température",
       "v": "≈ 230 °C",
       "show": true
      },
      {
       "k": "Atmosphère",
       "v": "Presque inexistante",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Non habitable",
       "show": true
      }
     ]
    },
    {
     "id": "trappist_1c",
     "name": "TRAPPIST-1 c",
     "pos": [
      -650,
      85,
      250
     ],
     "size": 115,
     "style": "rocky_dark",
     "atmosphere": "#9aa4b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "trappist_1d",
     "name": "TRAPPIST-1 d",
     "pos": [
      150,
      175,
      850
     ],
     "size": 90,
     "style": "ocean",
     "atmosphere": "#80b0ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "trappist_1e",
     "name": "TRAPPIST-1 e",
     "pos": [
      -1100,
      130,
      -750
     ],
     "size": 120,
     "style": "ocean_ice",
     "atmosphere": "#a8d8ff",
     "spin": 0.4,
     "dimension": "rebirth:trappist_1e",
     "rethium": false,
     "env": {
      "g": 0.82,
      "t": -20,
      "atm": {
       "N2": 70,
       "O2": 12,
       "CO2": 2
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Océans possibles, glace en surface",
       "show": true
      },
      {
       "k": "Température",
       "v": "≈ −20 °C",
       "show": true
      },
      {
       "k": "Atmosphère",
       "v": "Pauvre en oxygène (12 kPa)",
       "show": true
      },
      {
       "k": "Gravité",
       "v": "0,82 g",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Respirable avec assistance",
       "show": true
      }
     ]
    },
    {
     "id": "trappist_1f",
     "name": "TRAPPIST-1 f",
     "pos": [
      1300,
      70,
      650
     ],
     "size": 130,
     "style": "ice_blue",
     "atmosphere": "#9ab8ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "trappist_1g",
     "name": "TRAPPIST-1 g",
     "pos": [
      -300,
      205,
      -1550
     ],
     "size": 140,
     "style": "ice_white",
     "atmosphere": "#e0f0ff",
     "spin": 0.4,
     "dimension": "rebirth:trappist_1g",
     "rethium": false,
     "env": {
      "g": 1.0,
      "t": -75,
      "atm": {
       "N2": 150,
       "CO2": 50
      }
     },
     "info": [
      {
       "k": "Température",
       "v": "≈ −75 °C",
       "show": true
      },
      {
       "k": "Atmosphère",
       "v": "Épaisse, N₂ et CO₂ · 200 kPa",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Non respirable",
       "show": true
      }
     ]
    },
    {
     "id": "trappist_1h",
     "name": "TRAPPIST-1 h",
     "pos": [
      1750,
      160,
      -1250
     ],
     "size": 80,
     "style": "ice_grey",
     "atmosphere": "#c8d0d8",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": []
  },
  {
   "id": "kepler_442",
   "name": "Kepler-442",
   "x": 8,
   "y": 3,
   "star": "Géante rouge",
   "color": "#ff8a60",
   "description": "Une étoile rouge : 30 % de lumière en moins sur ses planètes.",
   "planets": [
    {
     "id": "kepler_442b",
     "name": "Kepler-442b",
     "pos": [
      -800,
      115,
      -650
     ],
     "size": 200,
     "style": "ocean_cold",
     "atmosphere": "#9ad0ff",
     "spin": 0.4,
     "dimension": "rebirth:kepler_442b",
     "rethium": false,
     "env": {
      "g": 1.5,
      "t": -40,
      "atm": {
       "H2": 150,
       "N2": 90,
       "O2": 5,
       "CO2": 5
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Reçoit 30 % de lumière en moins (géante rouge)",
       "show": true
      },
      {
       "k": "Taille",
       "v": "1,34 × la Terre",
       "show": true
      },
      {
       "k": "Masse",
       "v": "Semblable à la Terre",
       "show": true
      },
      {
       "k": "Température",
       "v": "−40 °C au maximum",
       "show": true
      },
      {
       "k": "Eau",
       "v": "Liquide en surface grâce à la forte pression",
       "show": true
      },
      {
       "k": "Gravité",
       "v": "1,5 g",
       "show": true
      },
      {
       "k": "Ressources",
       "v": "Eau en grande quantité, atmosphère riche en hydrogène : planète à carburant",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Bof habitable",
       "show": true
      }
     ]
    },
    {
     "id": "kepler_442c",
     "name": "Kepler-442c",
     "pos": [
      1050,
      205,
      750
     ],
     "size": 150,
     "style": "gas_purple",
     "atmosphere": "#c9a0ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": []
  },
  {
   "id": "gliese_581",
   "name": "Gliese 581",
   "x": -6,
   "y": 7,
   "star": "Naine rouge (M3V)",
   "color": "#ff9070",
   "description": "Planète en rotation synchrone : une face brûlante, une face gelée, une bande habitable.",
   "planets": [
    {
     "id": "gliese_581c",
     "name": "Gliese 581 c",
     "pos": [
      700,
      100,
      800
     ],
     "size": 160,
     "style": "tidal",
     "atmosphere": "#ffd8a0",
     "spin": 0.4,
     "dimension": "rebirth:gliese_581c",
     "rethium": false,
     "env": {
      "g": 1.0,
      "t": 20,
      "atm": {
       "N2": 78,
       "O2": 21,
       "CO2": 0.5
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Verrouillage gravitationnel : face chaude, face froide",
       "show": true
      },
      {
       "k": "Masse",
       "v": "Semblable à la Terre",
       "show": true
      },
      {
       "k": "Température",
       "v": "0 à 40 °C à l'équateur",
       "show": true
      },
      {
       "k": "Eau",
       "v": "Liquide à l'équateur",
       "show": true
      },
      {
       "k": "Ressources",
       "v": "Faune, flore, ressources vivantes",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Habitable à l'équateur",
       "show": true
      },
      {
       "k": "Note",
       "v": "Désillusion potentielle",
       "show": false
      }
     ]
    },
    {
     "id": "gliese_581b",
     "name": "Gliese 581 b",
     "pos": [
      -1000,
      175,
      -500
     ],
     "size": 220,
     "style": "gas_blue",
     "atmosphere": "#90b8ff",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    },
    {
     "id": "gliese_581e",
     "name": "Gliese 581 e",
     "pos": [
      300,
      40,
      -1150
     ],
     "size": 90,
     "style": "lava",
     "atmosphere": "#ff8050",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": []
  },
  {
   "id": "hd_188753",
   "name": "HD 188753",
   "x": -15,
   "y": 12,
   "star": "Système triple (trois soleils)",
   "color": "#ffe8c0",
   "description": "Trois étoiles en orbite serrée. Ciel toujours éclairé.",
   "planets": [
    {
     "id": "hd_188753_ab",
     "name": "HD 188753 Ab",
     "pos": [
      -650,
      130,
      -750
     ],
     "size": 220,
     "style": "lava_methane",
     "atmosphere": "#ffb070",
     "spin": 0.4,
     "dimension": "rebirth:hd_188753_ab",
     "rethium": false,
     "env": {
      "g": 2.2,
      "t": 1000,
      "atm": {
       "CO2": 300,
       "CH4": 150,
       "N2": 50
      }
     },
     "info": [
      {
       "k": "Particularité",
       "v": "Trois soleils",
       "show": true
      },
      {
       "k": "Masse",
       "v": "5 à 6 fois la Terre",
       "show": true
      },
      {
       "k": "Température",
       "v": "≈ 1 000 °C en surface",
       "show": true
      },
      {
       "k": "Eau",
       "v": "Aucune eau liquide",
       "show": true
      },
      {
       "k": "Minerais",
       "v": "Abondants",
       "show": true
      },
      {
       "k": "Surface",
       "v": "Gaz et geysers de méthane brûlant (mortels)",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Non habitable",
       "show": true
      }
     ]
    },
    {
     "id": "hd_188753_ac",
     "name": "HD 188753 Ac",
     "pos": [
      950,
      220,
      700
     ],
     "size": 170,
     "style": "gas_orange",
     "atmosphere": "#f0b080",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "debris_hd",
     "name": "Champ de débris stellaires",
     "pos": [
      250,
      -1125
     ],
     "radius": 400,
     "density": "forte",
     "show": true
    }
   ]
  },
  {
   "id": "vesta_nebula",
   "name": "Nébuleuse de Vesta",
   "x": 16,
   "y": -11,
   "star": "Proto-étoile",
   "color": "#ff8a70",
   "description": "Système relais sur la route d'Alpha Centauri.",
   "planets": [
    {
     "id": "vesta_nebula_b",
     "name": "Nébuleuse de Vesta b",
     "pos": [
      750,
      115,
      -625
     ],
     "size": 130,
     "style": "rocky_dark",
     "atmosphere": "#9aa4b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "champ_vesta_nebula",
     "name": "Champ de météorites",
     "pos": [
      -625,
      750
     ],
     "radius": 340,
     "density": "moyenne",
     "show": true
    }
   ]
  },
  {
   "id": "ross_128",
   "name": "Ross 128",
   "x": 27,
   "y": -14,
   "star": "Naine rouge",
   "color": "#ff8a70",
   "description": "Système relais sur la route d'Alpha Centauri.",
   "planets": [
    {
     "id": "ross_128_b",
     "name": "Ross 128 b",
     "pos": [
      750,
      115,
      -625
     ],
     "size": 130,
     "style": "rocky_dark",
     "atmosphere": "#9aa4b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "champ_ross_128",
     "name": "Champ de météorites",
     "pos": [
      -625,
      750
     ],
     "radius": 340,
     "density": "moyenne",
     "show": true
    }
   ]
  },
  {
   "id": "wolf_359",
   "name": "Wolf 359",
   "x": 38,
   "y": -17,
   "star": "Naine rouge",
   "color": "#ff8a70",
   "description": "Système relais sur la route d'Alpha Centauri.",
   "planets": [
    {
     "id": "wolf_359_b",
     "name": "Wolf 359 b",
     "pos": [
      750,
      115,
      -625
     ],
     "size": 130,
     "style": "rocky_dark",
     "atmosphere": "#9aa4b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "champ_wolf_359",
     "name": "Champ de météorites",
     "pos": [
      -625,
      750
     ],
     "radius": 340,
     "density": "moyenne",
     "show": true
    }
   ]
  },
  {
   "id": "lalande_21185",
   "name": "Lalande 21185",
   "x": 48,
   "y": -19,
   "star": "Naine rouge",
   "color": "#ff8a70",
   "description": "Système relais sur la route d'Alpha Centauri.",
   "planets": [
    {
     "id": "lalande_21185_b",
     "name": "Lalande 21185 b",
     "pos": [
      750,
      115,
      -625
     ],
     "size": 130,
     "style": "rocky_dark",
     "atmosphere": "#9aa4b0",
     "spin": 0.4,
     "dimension": "rebirth:rethium",
     "rethium": true,
     "info": [
      {
       "k": "Atmosphère",
       "v": "Présence de Rethium : explosif pour les coques",
       "show": true
      },
      {
       "k": "Statut",
       "v": "Approche déconseillée",
       "show": true
      }
     ]
    }
   ],
   "fields": [
    {
     "id": "champ_lalande_21185",
     "name": "Champ de météorites",
     "pos": [
      -625,
      750
     ],
     "radius": 340,
     "density": "moyenne",
     "show": true
    }
   ]
  }
 ]
};

export const PROTOCOL_VERSION = 1;
export const EJECT_COUNTDOWN_MS = 15000;
export const LOG_MAX = 400;

export const LEVELS = [
  [0, "Non assigné"], [1, "Colon"], [2, "Travailleur"], [3, "Technicien · militaire"],
  [4, "Officier"], [5, "Chef de service"], [6, "Second"], [7, "Capitaine"]
];
export const GROUPS = ["Équipage", "Militaires", "Travailleurs", "Colons"];
export const TEAMS = ["jour", "nuit", "aucune"];

/* Pages de la console. Un terminal (bloc en jeu) n'ouvre que ses pages. */
export const PAGES = {
  overview: "Vue d’ensemble", plan: "Plan du vaisseau", atmos: "Atmosphère et vannes",
  doors: "Portes et accès", crew: "Équipage", procs: "Procédures", starmap: "Carte stellaire",
  galaxy: "Carte interstellaire", log: "Journal", structure: "Structure", screens: "Écrans", admin: "Ordinateur de bord"
};
/* Pages réservées au poste admin. */
export const ADMIN_PAGES = ["admin", "screens"];

/* action : [libellé, niveau minimum par défaut, page qui porte l'action] */
export const ACTIONS = {
  "door.remote":    ["Ouvrir ou fermer une porte à distance", 3, "doors"],
  "door.lock":      ["Verrouiller une porte", 3, "doors"],
  "door.lockdown":  ["Sceller une porte (confinement)", 5, "doors"],
  "access.edit":    ["Modifier les règles d’accès", 5, "doors"],
  "valve.set":      ["Manœuvrer une vanne", 4, "atmos"],
  "room.pressurize":["Pressuriser une pièce", 3, "atmos"],
  "room.vent":      ["Vider l’air d’une pièce", 5, "atmos"],
  "room.alarm":     ["Alarme de pièce", 2, "plan"],
  "alarm.general":  ["Alerte générale", 5, "overview"],
  "alarm.ack":      ["Acquitter une alarme", 3, "log"],
  "proc.eject":     ["Code d’éjection de section", 4, "procs"],
  "crew.vitals":    ["Voir la santé et la position", 3, "crew"],
  "crew.assign":    ["Affecter le personnel", 5, "crew"],
  "structure.edit": ["Nommer ponts, pièces et sections", 5, "structure"],
  "perms.edit":     ["Changer les niveaux requis", 7, "structure"],
  "announce":       ["Annonce générale", 6, "overview"],
  "nav.jump":       ["Lancer un saut hyperespace", 6, "galaxy"],
  "comlink.rename": ["Renommer une liaison com (navette)", 4, "starmap"]
};
export const defaultPerms = () => Object.fromEntries(Object.entries(ACTIONS).map(([k, v]) => [k, v[1]]));

/* Catalogue des avaries (poste admin uniquement). target : room | section | door | ship */
export const FAULTS = [
  ["Énergie", [
    ["power.surge", "Surcharge du réseau", "room", "La pièce perd l’alimentation, reroutage manuel"],
    ["reactor.heat", "Réacteur en surchauffe", "ship", "Purge du refroidissement, puissance réduite"],
    ["power.backup", "Batteries de secours vides", "ship", "L’éclairage de secours tombe"],
    ["power.breaker", "Disjoncteur grillé", "room", "Pièce fabriquée à l’atelier requise"]]],
  ["Coque et structure", [
    ["hull.breach", "Brèche par micro-météorites", "room", "L’air fuit, colmatage ou scellement"],
    ["ring.crack", "Fissure d’anneau", "section", "Vibrations, renfort en EVA"],
    ["airlock.open", "Sas mal verrouillé", "door", "Alarme automatique, risque de décompression"],
    ["dock.seal", "Joint d’amarrage défaillant", "room", "Une navette ne peut plus s’arrimer"]]],
  ["Support vie", [
    ["o2.drop", "Chute d’oxygène", "room", "CO₂ qui monte, cuves à réparer"],
    ["water.recycler", "Recycleur d’eau en panne", "ship", "Rationnement immédiat"],
    ["water.toxic", "Eau contaminée", "ship", "Malaises, intervention du médecin"],
    ["fire", "Incendie", "room", "Isoler la pièce ou couper l’oxygène"],
    ["coolant.leak", "Fuite de caloporteur", "room", "Zone gelée, accès limité"],
    ["gravity.fault", "Gravité déréglée", "room", "Mauvais axe ou intensité"]]],
  ["Propulsion et navigation", [
    ["fuel.leak", "Fuite de carburant", "ship", "Le compteur baisse sans cause visible"],
    ["jump.unstable", "Moteur de saut instable", "ship", "Calibrage avant le prochain saut"],
    ["sensor.lie", "Capteur menteur", "room", "Valeurs fausses affichées sur la console"],
    ["course.drift", "Dérive de cap", "ship", "Correction à anticiper"]]],
  ["Informatique", [
    ["perms.corrupt", "Permissions corrompues", "door", "Badges refusés sur cette porte"],
    ["alarm.false", "Fausse alarme", "room", "Alarme sans cause réelle"],
    ["computer.reboot", "Redémarrage de l’ordinateur", "ship", "Consoles hors ligne, mode manuel"]]],
  ["Communications", [
    ["comms.jam", "Brouillage", "ship", "Annonces et messages coupés"],
    ["comms.shuttle", "Perte de liaison navette", "ship", "Équipage isolé en mission"]]],
  ["Anneaux et rotation", [
    ["ring.hull", "Module de coque endommagé", "room", "Kit de réparation fabriqué à l’atelier"],
    ["ring.lock", "Verrouillage de rotation bloqué", "section", "EVA impossible"],
    ["ring.rotor", "Rotor déréglé", "section", "Gravité instable sur un côté"]]],
  ["Santé", [
    ["bio.pathogen", "Pathogène à bord", "room", "Quarantaine"],
    ["bio.food", "Intoxication alimentaire", "ship", "Cantine suspectée"],
    ["bio.crops", "Contamination des serres", "room", "Récoltes perdues"]]]
];
export const FAULT_INDEX = Object.fromEntries(FAULTS.flatMap(([cat, l]) => l.map(f => [f[0], { key: f[0], name: f[1], target: f[2], effect: f[3], cat }])));

/* ------------------------------------------------------------------ */
const uid = (p) => p + Math.random().toString(36).slice(2, 8);
const clone = (o) => JSON.parse(JSON.stringify(o));
export const envDefault = () => ({ p: 101.3, o2: 20.9, co2: 0.04, t: 21, g: 1.0, power: true });

export function emptyShip(name = "Meridian") {
  return {
    v: PROTOCOL_VERSION,
    ship: { name, demo: false, alert: null, lastStructure: null, modOnline: false },
    decks: [], rooms: {}, doors: {}, valves: {}, sections: {}, terminals: {},
    accessGroups: {}, people: {}, perms: defaultPerms(),
    procs: [], faults: [], acks: [], log: [],
    computer: { refuse: false, message: "" },
    stocks: { fuel: 100, water: 100, food: 100, o2: 100, parts: 100 },
    nav: navEmpty(),
    screens: screensEmpty(),
    seq: 1
  };
}

/* ============================ Navigation ============================= */
/* Catalogue (systèmes, planètes, champs de météorites) : même JSON que le mod (meridian/shared/nav-default.json).
   Le Worker fait autorité sur le catalogue ; le mod fait autorité sur la position réelle (système, carburant, saut). */
export const NAV_DEFAULT = NAV_JSON;
export const PLANET_STYLES = ["earth", "titan", "io", "lava", "lava_methane", "ocean", "ocean_ice", "ocean_cold", "tidal", "ice_white", "ice_blue",
  "ice_cyan", "ice_grey", "rocky_grey", "rocky_dark", "desert_red", "toxic_yellow", "gas_orange", "gas_pale", "gas_purple", "gas_blue"];
export const RETHIUM_DIM = "rebirth:rethium";
export const JUMP_INTRO_MS = 3000;
export function navEmpty() {
  return { catalog: clone(NAV_JSON), system: NAV_JSON.start, fuel: 0, fuelMode: "tanks", tanks: 0, jump: null, comlinks: [], at: 0 };
}
export function navSystem(cat, id) { return (cat.systems || []).find(s => s.id === id) || null; }
export function navDistance(a, b) { return a && b ? Math.hypot(a.x - b.x, a.y - b.y) : Infinity; }
/* Peut-on sauter vers ce système ? { ok, why, dist, fuel, seconds } */
export function navReach(state, id) {
  const n = state.nav, cat = n.catalog, from = navSystem(cat, n.system), to = navSystem(cat, id), J = cat.jump || {};
  if (!to) return { ok: false, why: "Système inconnu." };
  const dist = navDistance(from, to), fuel = dist * (J.fuelPerLy ?? 0.5), seconds = Math.round((J.baseSeconds ?? 30) + (J.secondsPerLy ?? 6) * dist);
  let why = null;
  if (n.jump) why = "Un saut est déjà en cours.";
  else if (from && from.id === to.id) why = "Le vaisseau est déjà dans ce système.";
  else if (dist > (J.maxLy ?? 12) + 1e-6) why = `Hors de portée : ${dist.toFixed(1)} al (saut maximal ${J.maxLy ?? 12} al).`;
  else if ((n.fuel || 0) + 1e-9 < fuel) why = `Antimatière insuffisante : ${fuel.toFixed(2)} g requis, ${(+n.fuel || 0).toFixed(2)} g disponibles.`;
  return { ok: !why, why, dist, fuel, seconds };
}
/* Message « nav » du mod : position réelle du vaisseau. */
export function applyNav(state, m, now = Date.now()) {
  const n = state.nav || (state.nav = navEmpty());
  if (m.system && navSystem(n.catalog, m.system)) n.system = m.system;
  if (m.fuel !== undefined) n.fuel = +m.fuel;
  if (m.fuelMode) n.fuelMode = m.fuelMode;
  if (m.tanks !== undefined) n.tanks = m.tanks | 0;
  n.jump = m.jump ? { to: m.jump.to, seconds: m.jump.seconds | 0, startAt: now - (+m.jump.elapsedMs || 0) } : null;
  if (Array.isArray(m.comlinks)) n.comlinks = m.comlinks.slice(0, 200);
  n.at = now;
}
function cleanPlanet(p, old) {
  const num = (v, d) => isFinite(+v) ? +v : d;
  const out = {
    id: clean(p.id || (old && old.id) || (String(p.name || "planete").normalize("NFD").replace(/[\u0300-\u036f]/g, "").slice(0, 24) + "_" + Math.random().toString(36).slice(2, 5)), 40).replace(/[^a-z0-9_]/gi, "_").toLowerCase(),
    name: clean(p.name, 60) || "Planète", style: PLANET_STYLES.includes(p.style) ? p.style : "rocky_grey",
    atmosphere: /^#[0-9a-f]{6}$/i.test(p.atmosphere || "") ? p.atmosphere : "#aaccff",
    spin: num(p.spin, 0.4), size: Math.max(16, Math.min(1024, num(p.size, 160))),
    pos: [num((p.pos || [])[0], 0), num((p.pos || [])[1], 100), num((p.pos || [])[2], 0)],
    dimension: clean(p.dimension, 80) || RETHIUM_DIM, ring: !!p.ring,
    info: (p.info || []).filter(i => i && (i.k || i.v)).slice(0, 30).map(i => ({ k: clean(i.k, 40), v: clean(i.v, 200), show: i.show !== false }))
  };
  out.rethium = out.dimension === RETHIUM_DIM;
  if (p.env && !out.rethium) {
    const atm = {};
    for (const [k, v] of Object.entries(p.env.atm || {})) if (["O2", "N2", "CO2", "H2", "CH4", "NH3"].includes(k) && isFinite(+v)) atm[k] = Math.max(0, +v);
    out.env = { g: Math.max(0, Math.min(12, num(p.env.g, 1))), t: num(p.env.t, 15), atm };
  }
  return out;
}

/* =========================== Écrans ===========================
   Les écrans (bloc, écran plat, écran transparent) sont déclarés par le mod.
   Contenu affiché, du plus prioritaire au moins prioritaire :
   1. relais en jeu (ordinateur : recopie ou écran précis), sauf mode « par défaut » ;
   2. réglage admin de l'écran ; 3. réglage admin de son groupe ; 4. écran d'état. */
export const SCREEN_TYPES = { screen: "Écran", flatscreen: "Écran plat", transparent: "Écran transparent" };
export const SCREEN_MODES = { status: "État du vaisseau", page: "Page Meridian", text: "Texte", url: "Adresse web" };
export function screensEmpty() { return { list: {}, meta: {}, cfg: {}, groups: {} }; }
export function cleanScreenCfg(c) {
  c = c || {};
  const mode = SCREEN_MODES[c.mode] ? c.mode : "status";
  const out = { mode };
  if (mode === "page") { out.page = PAGES[c.page] && !ADMIN_PAGES.includes(c.page) ? c.page : "overview"; out.level = Math.max(0, Math.min(7, c.level | 0)); if (c.uuid) out.uuid = clean(c.uuid, 64); }
  if (mode === "text") { out.text = clean(c.text, 600); out.size = Math.max(1, Math.min(5, (c.size | 0) || 3)); out.color = /^#[0-9a-f]{6}$/i.test(c.color || "") ? c.color : "#62e6f2"; }
  if (mode === "url") { const u = String(c.url || "").trim().slice(0, 500); out.url = /^https:\/\//i.test(u) ? u : ""; }
  return out;
}
/* Message « screens » du mod : liste complète des écrans posés. */
export function applyScreens(S, m, now = Date.now()) {
  const sc = S.screens || (S.screens = screensEmpty());
  if (!Array.isArray(m.list)) return;
  const list = {};
  for (const x of m.list.slice(0, 500)) {
    if (!x || !x.id) continue;
    const id = clean(x.id, 24);
    list[id] = { id, type: SCREEN_TYPES[x.type] ? x.type : "screen", dim: clean(x.dim, 80), x: +x.x || 0, y: +x.y || 0, z: +x.z || 0, w: Math.max(1, x.w | 0), h: Math.max(1, x.h | 0),
      relay: x.relay ? clean(x.relay, 24) : null, override: x.override && x.override.mode && x.override.mode !== "default" ? cleanScreenCfg(x.override) : null, seen: now };
  }
  sc.list = list;
}
export function screenEffective(S, id) {
  const sc = S.screens || screensEmpty(), s = sc.list[id], meta = sc.meta[id] || {};
  if (s && s.override) return Object.assign({}, s.override, { src: "relay" });
  if (sc.cfg[id]) return Object.assign({}, sc.cfg[id], { src: "screen" });
  if (meta.group && sc.groups[meta.group]) return Object.assign({}, sc.groups[meta.group], { src: "group" });
  return { mode: "status", src: "default" };
}
/* Vue d'un écran : lecture seule, au niveau d'accès choisi (ou de la personne suivie en recopie). */
export function displayView(S, id) {
  const cfg = screenEffective(S, id);
  let level = cfg.level | 0;
  if (cfg.uuid && S.people[cfg.uuid]) level = S.people[cfg.uuid].level | 0;
  const viewer = { id: "display", name: "ÉCRAN", level, role: "Écran", job: "", group: "", team: "aucune", tags: [], admin: false };
  const v = viewFor(S, viewer, null);
  for (const p of Object.values(v.people)) { p.vitals = null; p.room = null; }
  if (cfg.mode === "page" && !v.me.pages.includes(cfg.page)) Object.assign(cfg, { mode: "status", denied: true });
  const sc = S.screens || screensEmpty();
  v.display = { id, cfg, screen: sc.list[id] || null, name: (sc.meta[id] || {}).name || id };
  v.me.perms = Object.fromEntries(Object.keys(v.me.perms).map(k => [k, false]));
  return v;
}
/* Simulation du saut en démo / sans mod. */
function navSimulate(S, now) {
  const n = S.nav; if (!n || !n.jump) return;
  if (now - n.jump.startAt >= JUMP_INTRO_MS + n.jump.seconds * 1000) { n.system = n.jump.to; n.jump = null; log(S, "NAVIGATION", "Sortie d’hyperespace : système " + (navSystem(n.catalog, n.system) || {}).name + ".", "nav", now); }
}

export function log(state, who, text, kind = "info", now = Date.now()) {
  state.log.unshift({ t: now, who, text, kind });
  if (state.log.length > LOG_MAX) state.log.length = LOG_MAX;
}

/* ---------------------------- Permissions --------------------------- */
export function levelOf(p) { return p ? (p.admin ? 99 : (p.level | 0)) : -1; }

export function can(state, actor, action, term) {
  if (!actor) return false;
  if (actor.admin) return true;
  if (state.computer.refuse) return false;
  const meta = ACTIONS[action];
  if (!meta) return false;
  if (term && state.terminals[term] && !state.terminals[term].pages.includes(meta[2])) return false;
  return levelOf(actor) >= (state.perms[action] ?? meta[1]);
}

export function effectiveRule(state, door) {
  if (door.rule) return door.rule;
  if (door.group && state.accessGroups[door.group]) return state.accessGroups[door.group].rule || null;
  return null;
}

export function clauseMatch(c, p) {
  switch (c.t) {
    case "min": return levelOf(p) >= c.v;
    case "lv": return (c.v || []).includes(p.level | 0);
    case "p": return p.id === c.v;
    case "role": return (p.role || "") === c.v;
    case "job": return (p.job || "") === c.v;
    case "grp": return (p.group || "") === c.v;
    case "team": return (p.team || "") === c.v;
    case "tag": return (p.tags || []).includes(c.v);
    case "none": return false;
    default: return false;
  }
}

/* Peut-on ouvrir cette porte avec sa puce ? */
export function canOpenDoor(state, p, door) {
  if (!p || !door) return { ok: false, why: "Inconnu" };
  if (p.admin) return { ok: true, why: "Admin" };
  if (p.vitals && p.vitals.alive === false) return { ok: false, why: "Puce inactive" };
  if (door.broken) return { ok: false, why: "Lecteur hors service" };
  if (door.state.lockdown) return { ok: false, why: "Porte scellée" };
  if (door.state.locked) return { ok: false, why: "Verrouillée" };
  if ((door.managers || []).includes(p.id)) return { ok: true, why: "Gestionnaire" };
  if ((door.grants || []).includes(p.id)) return { ok: true, why: "Autorisation spéciale" };
  const r = effectiveRule(state, door);
  if (!r || !r.any || !r.any.length) return { ok: true, why: "Accès libre" };
  return r.any.some(c => clauseMatch(c, p)) ? { ok: true, why: "Règle" } : { ok: false, why: "Accès refusé" };
}

export function ruleText(state, rule) {
  if (!rule || !rule.any || !rule.any.length) return "Accès libre";
  return rule.any.map(c => {
    switch (c.t) {
      case "min": return "niv. " + c.v + " et plus";
      case "lv": return "niv. " + (c.v || []).join(", ");
      case "p": return state.people[c.v] ? state.people[c.v].name : "personne inconnue";
      case "role": return "rôle « " + c.v + " »";
      case "job": return "métier « " + c.v + " »";
      case "grp": return c.v;
      case "team": return "équipe de " + c.v;
      case "tag": return "#" + c.v;
      case "none": return "personne (gestionnaires seulement)";
      default: return "?";
    }
  }).join(" · ou ");
}

/* Liste d'accès compilée, envoyée au mod pour un contrôle local instantané. */
export function compileAcl(state) {
  const people = Object.values(state.people);
  const doors = {};
  for (const d of Object.values(state.doors)) {
    const r = effectiveRule(state, d);
    doors[d.id] = {
      locked: !!d.state.locked, lockdown: !!d.state.lockdown, broken: !!d.broken,
      public: !r || !r.any || !r.any.length,
      allow: people.filter(p => !p.admin && canOpenDoor(state, p, d).ok).map(p => p.id)
    };
  }
  return { type: "acl", admins: people.filter(p => p.admin).map(p => p.id), doors };
}

/* ------------------------------ Alertes ----------------------------- */
export function roomStatus(state, r) {
  if (!r) return "ok";
  const sec = r.section && state.sections[r.section];
  if (sec && sec.state === "ejected") return "gone";
  const e = r.env || {};
  if (r.flags && r.flags.fire) return "fire";
  if ((r.flags && r.flags.breach) || e.p < 60 || r.mode === "vent") return "vac";
  if (r.alarm || e.o2 < 18 || e.co2 > 1 || e.t < 5 || e.t > 40 || e.power === false || (r.flags && r.flags.alarm)) return "warn";
  return "ok";
}

export function computeAlerts(state, withSilent = false) {
  const out = [];
  if (state.ship.alert) out.push({ key: "ship", lvl: state.ship.alert === "rouge" ? "crit" : "warn", text: "Alerte " + state.ship.alert + " générale", room: null });
  for (const r of Object.values(state.rooms)) {
    const st = roomStatus(state, r), e = r.env || {};
    if (st === "gone") continue;
    if (r.flags && r.flags.fire) out.push({ key: "fire:" + r.id, lvl: "crit", text: "Incendie", room: r.id });
    if ((r.flags && r.flags.breach) || e.p < 60) out.push({ key: "vac:" + r.id, lvl: "crit", text: "Dépressurisation · " + Math.round(e.p) + " kPa", room: r.id });
    if (r.mode === "vent") out.push({ key: "vent:" + r.id, lvl: "warn", text: "Vidage en cours", room: r.id });
    if (e.o2 < 18) out.push({ key: "o2:" + r.id, lvl: e.o2 < 15 ? "crit" : "warn", text: "Oxygène bas · " + (+e.o2).toFixed(1) + " %", room: r.id });
    if (e.t < 5) out.push({ key: "cold:" + r.id, lvl: "warn", text: "Température · " + Math.round(e.t) + " °C", room: r.id });
    if (e.power === false) out.push({ key: "pwr:" + r.id, lvl: "warn", text: "Hors alimentation", room: r.id });
    if (r.alarm) out.push({ key: "man:" + r.id, lvl: "warn", text: "Alarme manuelle", room: r.id });
  }
  for (const f of state.faults) if (f.active && (withSilent || !f.silent) && f.target && f.target.kind === "door")
    out.push({ key: "f:" + f.id, lvl: "warn", text: FAULT_INDEX[f.key]?.name || f.key, room: null, door: f.target.id });
  for (const p of Object.values(state.people)) if (p.vitals && p.vitals.alive === false && !p.vitals.reported)
    out.push({ key: "dead:" + p.id, lvl: "crit", text: "Signal vital perdu · " + p.name, room: p.room || null });
  out.forEach(a => a.ack = state.acks.includes(a.key));
  return out;
}

/* ------------------------- Données du mod --------------------------- */
/* structure : { decks:[{id,name,kind,order,y0,y1}], rooms:[{id,name,deck,kind,rects:[[x1,z1,x2,z2]],volume}],
   doors:[{id,name,deck,x,z,rooms:[a,b],size,airtight}], valves:[{id,name,room,kind}],
   sections:[{id,name,ejectable,rooms:[]}], terminals:[{id,name,room}] } */
export function mergeStructure(state, s, now = Date.now()) {
  if (state.ship.demo) {
    const keepPerms = state.perms, admins = Object.values(state.people).filter(p => p.admin && !p.demo);
    const fresh = emptyShip(state.ship.name);
    Object.assign(state, fresh);
    state.perms = keepPerms;
    for (const a of admins) state.people[a.id] = a;
    log(state, "SYSTÈME", "Première structure reçue du mod : la démo est remplacée.", "sys", now);
  }
  const keep = (old, neu, fields) => { if (old) for (const f of fields) if (old[f] !== undefined) neu[f] = old[f]; return neu; };
  const decks = [];
  for (const d of s.decks || []) {
    const old = state.decks.find(x => x.id === d.id);
    const n = { id: d.id, name: d.name || ("Pont " + d.id), kind: d.kind || "hull", order: d.order ?? decks.length, y0: d.y0, y1: d.y1 };
    if (old && old.named) { n.name = old.name; n.named = true; }
    decks.push(n);
  }
  state.decks = decks.sort((a, b) => a.order - b.order);

  const rooms = {};
  for (const r of s.rooms || []) {
    const old = state.rooms[r.id];
    const n = { id: r.id, name: r.name || r.id, deck: r.deck, kind: r.kind || "room", rects: r.rects || [], volume: r.volume || 0,
      env: old ? old.env : envDefault(), flags: old ? old.flags : {}, alarm: old ? old.alarm : false, mode: old ? old.mode : null, section: r.section || null };
    if (old && old.named) { n.name = old.name; n.named = true; }
    if (old && old.sectionSet) { n.section = old.section; n.sectionSet = true; }
    rooms[r.id] = n;
  }
  state.rooms = rooms;

  const doors = {};
  for (const d of s.doors || []) {
    const old = state.doors[d.id];
    const n = { id: String(d.id), name: d.name || ("Porte " + d.id), deck: d.deck, x: d.x, z: d.z, rooms: d.rooms || [], size: d.size || "",
      airtight: d.airtight !== false, state: old ? old.state : { open: false, locked: false, lockdown: false },
      rule: null, group: null, managers: [], grants: [] };
    keep(old, n, ["rule", "group", "managers", "grants", "broken"]);
    if (old && old.named) { n.name = old.name; n.named = true; }
    doors[n.id] = n;
  }
  state.doors = doors;

  const valves = {};
  for (const v of s.valves || []) {
    const old = state.valves[v.id];
    valves[v.id] = { id: v.id, name: (old && old.named) ? old.name : (v.name || v.id), named: !!(old && old.named), room: v.room, kind: v.kind || "gas", open: old ? old.open : !!v.open };
  }
  state.valves = valves;

  for (const sec of s.sections || []) {
    const old = state.sections[sec.id];
    state.sections[sec.id] = { id: sec.id, name: (old && old.named) ? old.name : (sec.name || sec.id), named: !!(old && old.named),
      ejectable: old ? old.ejectable : !!sec.ejectable, state: old ? old.state : "attached", fromMod: true };
    for (const rid of sec.rooms || []) if (state.rooms[rid] && !state.rooms[rid].sectionSet) state.rooms[rid].section = sec.id;
  }
  for (const t of s.terminals || []) {
    const old = state.terminals[t.id];
    state.terminals[t.id] = { id: t.id, name: (old && old.named) ? old.name : (t.name || t.id), named: !!(old && old.named), room: t.room || null,
      pages: old ? old.pages : Object.keys(PAGES).filter(k => !ADMIN_PAGES.includes(k)) };
  }
  state.ship.lastStructure = now;
  log(state, "SYSTÈME", `Structure synchronisée : ${state.decks.length} ponts, ${Object.keys(rooms).length} pièces, ${Object.keys(doors).length} portes.`, "sys", now);
}

/* Un joueur a saisi son nom à la connexion. */
/* name : nom à bord choisi par le joueur. mcName : pseudo Minecraft, utilisé tant qu'aucun nom n'est choisi. */
export function registerPlayer(state, { uuid, name, mcName }, now = Date.now()) {
  if (!uuid) return null;
  let p = state.people[uuid];
  if (!p) {
    p = state.people[uuid] = { id: uuid, name: name || mcName || "Inconnu", mcName: mcName || "", level: 0, rank: "", job: "", role: "Non assigné", group: "", team: "aucune", tags: [], online: true, room: null, vitals: null, joined: now };
    log(state, "SYSTÈME", `Nouvel arrivant : ${p.name}. Affectation en attente.`, "crew", now);
  } else if (mcName && p.mcName !== mcName) p.mcName = mcName;
  if (p && name && p.name !== name) {
    log(state, "SYSTÈME", `${p.name} s’identifie désormais comme ${name}.`, "crew", now);
    p.name = name;
  }
  return p;
}

/* telemetry : { rooms:{id:{p,o2,co2,t,g,power,fire,breach}}, doors:{id:{open}}, players:[{uuid,name,room,vitals}], stocks:{} , full:true } */
export function applyTelemetry(state, m, now = Date.now()) {
  for (const [id, e] of Object.entries(m.rooms || {})) {
    const r = state.rooms[id]; if (!r) continue;
    const { fire, breach, ...env } = e;
    Object.assign(r.env, env);
    if (fire !== undefined) r.flags.fire = !!fire;
    if (breach !== undefined) r.flags.breach = !!breach;
    if (r.mode === "pressurize" && r.env.p >= 100) r.mode = null;
    if (r.mode === "vent" && r.env.p <= 0.5) r.mode = null;
  }
  for (const [id, d] of Object.entries(m.doors || {})) if (state.doors[id]) Object.assign(state.doors[id].state, { open: !!d.open });
  if (m.players) {
    const seen = new Set();
    for (const pl of m.players) {
      const p = registerPlayer(state, pl, now); if (!p) continue;
      seen.add(p.id);
      const wasAlive = !p.vitals || p.vitals.alive !== false;
      p.online = pl.online !== false; p.room = pl.room || null; p.vitals = Object.assign(p.vitals || {}, pl.vitals || {});
      if (wasAlive && p.vitals.alive === false) log(state, "SYSTÈME", `Signal vital perdu : ${p.name}${p.room && state.rooms[p.room] ? " (" + state.rooms[p.room].name + ")" : ""}.`, "crit", now);
      if (!wasAlive && p.vitals.alive !== false) { p.vitals.reported = false; log(state, "SYSTÈME", `${p.name} est de nouveau en vie.`, "crew", now); }
    }
    if (m.full) for (const p of Object.values(state.people)) if (!seen.has(p.id) && !p.demo) p.online = false;
  }
  if (m.stocks) Object.assign(state.stocks, m.stocks);
}

/* ------------------------------ Actions ----------------------------- */
const ERR = (error) => ({ ok: false, error, cmds: [] });

export function apply(state, actor, a, ctx = {}) {
  const now = ctx.now || Date.now(), term = ctx.term || null;
  if (!actor) return ERR("Session inconnue.");
  if (!a || !a.type) return ERR("Action vide.");
  if (state.computer.refuse && !actor.admin) return ERR(state.computer.message || "ORDINATEUR : commande refusée.");
  const who = actor.name, cmds = [];
  const need = (perm) => { if (!can(state, actor, perm, term)) throw new Error("Niveau ou terminal insuffisant : " + ACTIONS[perm][0].toLowerCase() + "."); };
  const room = (id) => { const r = state.rooms[id]; if (!r) throw new Error("Pièce inconnue."); if (roomStatus(state, r) === "gone") throw new Error("Pièce éjectée."); return r; };
  const door = (id) => { const d = state.doors[id]; if (!d) throw new Error("Porte inconnue."); return d; };
  const person = (id) => { const p = state.people[id]; if (!p) throw new Error("Personne inconnue."); return p; };
  const L = (t, k) => log(state, who, t, k, now);
  try {
    switch (a.type) {
      /* Portes */
      case "door.open": {
        const d = door(a.door); need("door.remote");
        if (d.state.lockdown && !can(state, actor, "door.lockdown", term)) throw new Error("Porte scellée.");
        d.state.open = !!a.open; cmds.push({ type: "door.set", door: d.id, open: d.state.open });
        L(`${d.state.open ? "ouvre" : "ferme"} ${d.name}.`, "door"); break;
      }
      case "door.lock": {
        const d = door(a.door);
        if (!(d.managers || []).includes(actor.id)) need("door.lock");
        d.state.locked = !!a.locked; if (a.locked) d.state.open = false;
        cmds.push({ type: "door.set", door: d.id, locked: d.state.locked, open: d.state.open });
        L(`${d.state.locked ? "verrouille" : "déverrouille"} ${d.name}.`, "door"); break;
      }
      case "door.lockdown": {
        need("door.lockdown");
        const ids = a.room ? Object.values(state.doors).filter(d => d.rooms.includes(a.room)).map(d => d.id) : [a.door];
        for (const id of ids) { const d = door(id); d.state.lockdown = !!a.on; if (a.on) d.state.open = false; cmds.push({ type: "door.set", door: d.id, lockdown: d.state.lockdown, open: d.state.open }); }
        L(`${a.on ? "scelle" : "lève le scellé de"} ${a.room ? "toutes les portes de " + state.rooms[a.room].name : state.doors[a.door].name}.`, "door"); break;
      }
      case "door.setRule": { const d = door(a.door); need("access.edit"); d.rule = sanitizeRule(a.rule); L(`règle de ${d.name} : ${ruleText(state, effectiveRule(state, d))}.`, "access"); break; }
      case "door.setGroup": { const d = door(a.door); need("access.edit"); if (a.group && !state.accessGroups[a.group]) throw new Error("Groupe inconnu."); d.group = a.group || null; L(`${d.name} → groupe ${a.group ? state.accessGroups[a.group].name : "aucun"}.`, "access"); break; }
      case "door.setManagers": { const d = door(a.door); need("access.edit"); d.managers = (a.managers || []).filter(id => state.people[id]); L(`gestionnaires de ${d.name} : ${d.managers.map(id => state.people[id].name).join(", ") || "aucun"}.`, "access"); break; }
      case "door.grant": {
        const d = door(a.door), p = person(a.person);
        if (!(d.managers || []).includes(actor.id)) need("access.edit");
        d.grants = (d.grants || []).filter(x => x !== p.id); if (a.on) d.grants.push(p.id);
        L(`${a.on ? "autorise" : "retire l’autorisation de"} ${p.name} sur ${d.name}.`, "access"); break;
      }
      case "door.rename": { const d = door(a.door); need("structure.edit"); d.name = clean(a.name, 40) || d.name; d.named = true; break; }
      case "group.save": {
        need("access.edit");
        const id = a.id && state.accessGroups[a.id] ? a.id : "g" + (state.seq++);
        const g = state.accessGroups[id] = { id, name: clean(a.name, 40) || "Groupe " + id, rule: sanitizeRule(a.rule) };
        const set = new Set((a.doors || []).map(String));
        for (const d of Object.values(state.doors)) { if (set.has(d.id)) d.group = id; else if (d.group === id) d.group = null; }
        L(`enregistre le groupe d’accès « ${g.name} » (${set.size} portes, ${ruleText(state, g.rule)}).`, "access"); break;
      }
      case "group.delete": {
        need("access.edit"); const g = state.accessGroups[a.id]; if (!g) throw new Error("Groupe inconnu.");
        for (const d of Object.values(state.doors)) if (d.group === a.id) d.group = null;
        delete state.accessGroups[a.id]; L(`supprime le groupe « ${g.name} ».`, "access"); break;
      }
      /* Atmosphère */
      case "valve.set": {
        need("valve.set"); const v = state.valves[a.valve]; if (!v) throw new Error("Vanne inconnue."); room(v.room);
        v.open = !!a.open; cmds.push({ type: "valve.set", valve: v.id, open: v.open });
        L(`${v.open ? "ouvre" : "ferme"} la vanne ${v.name} (${state.rooms[v.room].name}).`, "atmos"); break;
      }
      case "room.pressurize": { need("room.pressurize"); const r = room(a.room); r.mode = "pressurize"; cmds.push({ type: "room.pressurize", room: r.id }); L(`lance la pressurisation de ${r.name}.`, "atmos"); break; }
      case "room.vent": { need("room.vent"); const r = room(a.room); r.mode = "vent"; cmds.push({ type: "room.vent", room: r.id }); L(`lance le vidage de l’air de ${r.name}.`, "crit"); break; }
      case "room.stop": { const r = room(a.room); need(r.mode === "vent" ? "room.vent" : "room.pressurize"); r.mode = null; cmds.push({ type: "room.stop", room: r.id }); L(`arrête le cycle d’air de ${r.name}.`, "atmos"); break; }
      case "room.alarm": { need("room.alarm"); const r = room(a.room); r.alarm = !!a.on; cmds.push({ type: "alarm.set", room: r.id, on: r.alarm, level: "jaune" }); if (!a.on) state.acks = state.acks.filter(k => k !== "man:" + r.id); L(`${a.on ? "déclenche" : "coupe"} l’alarme de ${r.name}.`, "alarm"); break; }
      case "room.rename": { need("structure.edit"); const r = state.rooms[a.room]; if (!r) throw new Error("Pièce inconnue."); r.name = clean(a.name, 40) || r.name; r.named = true; break; }
      case "room.setSection": { need("structure.edit"); const r = state.rooms[a.room]; if (!r) throw new Error("Pièce inconnue."); if (a.section && !state.sections[a.section]) throw new Error("Section inconnue."); r.section = a.section || null; r.sectionSet = true; break; }
      case "deck.rename": { need("structure.edit"); const d = state.decks.find(x => x.id === a.deck); if (!d) throw new Error("Pont inconnu."); d.name = clean(a.name, 40) || d.name; d.named = true; break; }
      case "section.save": {
        need("structure.edit");
        const id = a.id && state.sections[a.id] ? a.id : "s" + (state.seq++);
        const old = state.sections[id];
        state.sections[id] = { id, name: clean(a.name, 40) || id, named: true, ejectable: !!a.ejectable, state: old ? old.state : "attached", fromMod: old ? old.fromMod : false };
        if (a.rooms) for (const r of Object.values(state.rooms)) { if (a.rooms.includes(r.id)) { r.section = id; r.sectionSet = true; } else if (r.section === id) { r.section = null; r.sectionSet = true; } }
        L(`enregistre la section « ${state.sections[id].name} »${a.ejectable ? " (éjectable)" : ""}.`, "struct"); break;
      }
      case "terminal.save": { need("structure.edit"); const t = state.terminals[a.id]; if (!t) throw new Error("Terminal inconnu."); if (a.name) { t.name = clean(a.name, 40); t.named = true; } if (a.pages) t.pages = a.pages.filter(p => PAGES[p] && !ADMIN_PAGES.includes(p)); L(`configure le terminal ${t.name}.`, "struct"); break; }
      case "perms.set": {
        need("perms.edit"); if (!ACTIONS[a.action]) throw new Error("Action inconnue.");
        const v = Math.max(0, Math.min(7, a.level | 0));
        if (!actor.admin && (v > levelOf(actor) || state.perms[a.action] > levelOf(actor))) throw new Error("Impossible de régler un niveau au-dessus du vôtre.");
        state.perms[a.action] = v; L(`« ${ACTIONS[a.action][0]} » exige désormais le niveau ${v}.`, "struct"); break;
      }
      /* Alertes */
      case "alarm.general": { need("alarm.general"); state.ship.alert = a.level || null; cmds.push({ type: "alarm.set", room: null, on: !!a.level, level: a.level || null }); L(a.level ? `déclare l’alerte ${a.level}.` : "lève l’alerte générale.", "alarm"); break; }
      case "alarm.ack": { need("alarm.ack"); if (!state.acks.includes(a.key)) state.acks.push(a.key); if (a.key.startsWith("dead:") && state.people[a.key.slice(5)]) state.people[a.key.slice(5)].vitals.reported = true; L(`acquitte une alarme.`, "alarm"); break; }
      case "announce": { need("announce"); const text = clean(a.text, 280); if (!text) throw new Error("Annonce vide."); cmds.push({ type: "announce", text, from: who }); L(`annonce : « ${text} »`, "announce"); break; }
      /* Procédures */
      case "proc.eject.start": {
        need("proc.eject"); const s = state.sections[a.section];
        if (!s) throw new Error("Section inconnue."); if (!s.ejectable) throw new Error("Cette section n’est pas éjectable."); if (s.state !== "attached") throw new Error("Section déjà éjectée.");
        if (state.procs.some(p => p.target === s.id && (p.status === "wait" || p.status === "countdown"))) throw new Error("Une procédure est déjà en cours sur cette section.");
        state.procs.unshift({ id: "pr" + (state.seq++), type: "eject", target: s.id, codes: [{ id: actor.id, name: who, t: now }], need: 2, status: "wait", createdAt: now, endsAt: null });
        L(`saisit le code 1 pour l’éjection de ${s.name}.`, "crit"); break;
      }
      case "proc.confirm": {
        need("proc.eject"); const p = state.procs.find(x => x.id === a.id); if (!p || p.status !== "wait") throw new Error("Procédure introuvable ou close.");
        if (p.codes.some(c => c.id === actor.id)) throw new Error("Le second code doit venir d’une autre personne.");
        p.codes.push({ id: actor.id, name: who, t: now });
        if (p.codes.length >= p.need) { p.status = "countdown"; p.endsAt = now + EJECT_COUNTDOWN_MS; cmds.push({ type: "countdown", target: p.target, ms: EJECT_COUNTDOWN_MS }); }
        L(`saisit le code ${p.codes.length} pour l’éjection de ${state.sections[p.target].name}.${p.status === "countdown" ? " Compte à rebours lancé." : ""}`, "crit"); break;
      }
      case "proc.cancel": {
        const p = state.procs.find(x => x.id === a.id); if (!p || (p.status !== "wait" && p.status !== "countdown")) throw new Error("Procédure introuvable ou close.");
        if (!p.codes.some(c => c.id === actor.id)) need("proc.eject");
        p.status = "cancelled"; p.endsAt = null; cmds.push({ type: "countdown.cancel", target: p.target });
        L(`annule l’éjection de ${state.sections[p.target].name}.`, "crit"); break;
      }
      /* Équipage */
      case "crew.assign": {
        need("crew.assign"); const p = person(a.person), f = a.fields || {};
        if (!actor.admin && p.id !== actor.id && levelOf(p) >= levelOf(actor)) throw new Error("Vous ne pouvez pas modifier un supérieur ou un égal.");
        if (f.level !== undefined) { const lv = Math.max(0, Math.min(7, f.level | 0)); if (!actor.admin && (lv >= levelOf(actor) || p.id === actor.id)) throw new Error("Niveau au-delà de vos droits."); p.level = lv; }
        for (const k of ["rank", "job", "role", "group", "team"]) if (f[k] !== undefined) p[k] = clean(f[k], 40);
        if (f.tags) p.tags = f.tags.map(t => clean(t, 20)).filter(Boolean);
        if (f.name) p.name = clean(f.name, 32);
        L(`affecte ${p.name} : niv. ${p.level}, ${p.job || p.role || "sans poste"}${p.team && p.team !== "aucune" ? ", équipe de " + p.team : ""}.`, "crew"); break;
      }
      case "crew.remove": { need("crew.assign"); const p = person(a.person); if (!actor.admin && levelOf(p) >= levelOf(actor)) throw new Error("Vous ne pouvez pas retirer un supérieur."); delete state.people[p.id]; for (const d of Object.values(state.doors)) { d.managers = d.managers.filter(x => x !== p.id); d.grants = d.grants.filter(x => x !== p.id); } L(`retire ${p.name} du registre.`, "crew"); break; }
      /* Admin */
      case "admin.fault": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const f = FAULT_INDEX[a.key]; if (!f) throw new Error("Avarie inconnue.");
        const target = a.target || { kind: "ship" };
        const fault = { id: "f" + (state.seq++), key: f.key, target, silent: !!a.silent, active: true, t: now };
        state.faults.unshift(fault); faultEffect(state, fault, true);
        cmds.push({ type: "fault", id: fault.id, key: f.key, target, on: true, silent: fault.silent });
        log(state, "ORDINATEUR", `avarie « ${f.name} »${targetName(state, target)}${fault.silent ? " (silencieuse)" : ""}.`, "admin", now); break;
      }
      case "admin.clearFault": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const fault = state.faults.find(x => x.id === a.id); if (!fault) throw new Error("Avarie inconnue.");
        fault.active = false; faultEffect(state, fault, false); cmds.push({ type: "fault", id: fault.id, key: fault.key, target: fault.target, on: false });
        log(state, "ORDINATEUR", `avarie « ${FAULT_INDEX[fault.key]?.name} » résolue.`, "admin", now); break;
      }
      case "admin.computer": { if (!actor.admin) throw new Error("Réservé au poste admin."); state.computer.refuse = !!a.refuse; state.computer.message = clean(a.message, 140); log(state, "ORDINATEUR", a.refuse ? "refuse désormais les commandes de l’équipage." : "obéit de nouveau à l’équipage.", "admin", now); break; }
      case "admin.setAdmin": { if (!actor.admin) throw new Error("Réservé au poste admin."); const p = person(a.person); p.admin = !!a.on; log(state, "ORDINATEUR", `${p.name} ${a.on ? "reçoit" : "perd"} l’accès admin.`, "admin", now); break; }
      case "admin.env": { if (!actor.admin) throw new Error("Réservé au poste admin."); const r = room(a.room); cmds.push({ type: "env.set", room: r.id, env: a.env }); Object.assign(r.env, a.env); log(state, "ORDINATEUR", `force l’environnement de ${r.name}.`, "admin", now); break; }
      case "admin.stocks": { if (!actor.admin) throw new Error("Réservé au poste admin."); for (const k of Object.keys(state.stocks)) if (a.stocks && a.stocks[k] !== undefined) state.stocks[k] = Math.max(0, Math.min(100, +a.stocks[k])); cmds.push({ type: "stocks.set", stocks: state.stocks }); break; }
      /* Navigation */
      case "nav.jump": {
        need("nav.jump"); const r = navReach(state, a.system); if (!r.ok) throw new Error(r.why);
        const to = navSystem(state.nav.catalog, a.system);
        state.nav.jump = { to: to.id, seconds: r.seconds, startAt: now, pending: true };
        if (state.nav.fuelMode === "manual" || state.ship.demo) state.nav.fuel = Math.max(0, state.nav.fuel - r.fuel);
        cmds.push({ type: "nav.jump", system: to.id, by: who });
        L(`ordonne le saut vers ${to.name} (${r.dist.toFixed(1)} al, ${r.fuel.toFixed(2)} g d’antimatière).`, "nav"); break;
      }
      case "comlink.rename": {
        need("comlink.rename"); const c = (state.nav.comlinks || []).find(x => x.id === a.id); if (!c) throw new Error("Liaison com inconnue.");
        c.name = clean(a.name, 40) || c.name; cmds.push({ type: "comlink.rename", id: c.id, name: c.name }); L(`renomme la navette ${c.id} : ${c.name}.`, "nav"); break;
      }
      case "admin.nav.force": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const to = navSystem(state.nav.catalog, a.system); if (!to) throw new Error("Système inconnu.");
        const seconds = a.seconds ? Math.max(1, Math.min(86400, a.seconds | 0)) : null;
        const dir = ["north", "south", "east", "west", "up", "down"].includes(a.direction) ? a.direction : null;
        state.nav.jump = { to: to.id, seconds: seconds || navReach(state, to.id).seconds || 30, startAt: now, pending: true };
        cmds.push({ type: "nav.force", system: to.id, seconds, direction: dir, by: who });
        log(state, "ORDINATEUR", `saut forcé vers ${to.name}${seconds ? " (" + seconds + " s)" : ""}.`, "admin", now); break;
      }
      case "admin.nav.set": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const to = navSystem(state.nav.catalog, a.system); if (!to) throw new Error("Système inconnu.");
        state.nav.system = to.id; state.nav.jump = null; cmds.push({ type: "nav.set", system: to.id });
        log(state, "ORDINATEUR", `place le vaisseau dans le système ${to.name}.`, "admin", now); break;
      }
      case "admin.nav.fuel": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const mode = a.mode === "manual" ? "manual" : "tanks"; const value = Math.max(0, +a.value || 0);
        state.nav.fuelMode = mode; if (mode === "manual") state.nav.fuel = value;
        cmds.push({ type: "nav.fuel", mode, value }); log(state, "ORDINATEUR", mode === "manual" ? `fixe le carburant à ${value} g.` : "calcule le carburant sur les cuves.", "admin", now); break;
      }
      case "admin.screen.set": case "admin.screen.reset": case "admin.screen.meta": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const sc = state.screens || (state.screens = screensEmpty());
        const ids = (Array.isArray(a.ids) ? a.ids : []).map(x => clean(x, 24)).filter(Boolean).slice(0, 500);
        const grp = a.group ? clean(a.group, 40) : null;
        if (a.type === "admin.screen.set") {
          const cfg = cleanScreenCfg(a.cfg);
          if (grp && !ids.length) sc.groups[grp] = cfg; else for (const id of ids) sc.cfg[id] = cfg;
          L(`règle ${grp && !ids.length ? "le groupe d’écrans « " + grp + " »" : ids.length + " écran(s)"} : ${SCREEN_MODES[cfg.mode].toLowerCase()}${cfg.page ? " · " + PAGES[cfg.page] : ""}.`, "admin");
        } else if (a.type === "admin.screen.reset") {
          if (a.all) { sc.cfg = {}; sc.groups = {}; L("remet tous les écrans par défaut.", "admin"); }
          else if (grp && !ids.length) { delete sc.groups[grp]; for (const [id, m] of Object.entries(sc.meta)) if (m.group === grp) delete sc.cfg[id]; L(`remet le groupe d’écrans « ${grp} » par défaut.`, "admin"); }
          else { for (const id of ids) delete sc.cfg[id]; L(`remet ${ids.length} écran(s) par défaut.`, "admin"); }
        } else {
          for (const id of ids) { const m = sc.meta[id] || (sc.meta[id] = {}); if (a.name !== undefined) m.name = clean(a.name, 40); if (a.group !== undefined) m.group = grp || ""; }
        }
        break;
      }
      case "admin.nav.system.save": case "admin.nav.system.delete": case "admin.nav.planet.save": case "admin.nav.planet.delete":
      case "admin.nav.field.save": case "admin.nav.field.delete": case "admin.nav.rules": case "admin.nav.catalog": case "admin.nav.reset": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const cat = state.nav.catalog;
        const sysOf = (id) => { const s = navSystem(cat, id); if (!s) throw new Error("Système inconnu."); return s; };
        const num = (v, d) => isFinite(+v) ? +v : d;
        switch (a.type) {
          case "admin.nav.system.save": {
            const x = a.sys || {}; let s = x.id && navSystem(cat, x.id);
            if (!s) { s = { id: clean(x.id || x.name || "sys" + state.seq++, 40).replace(/[^a-z0-9_]/gi, "_").toLowerCase(), planets: [], fields: [] }; if (navSystem(cat, s.id)) throw new Error("Identifiant déjà utilisé."); cat.systems.push(s); }
            Object.assign(s, { name: clean(x.name, 60) || s.name || s.id, x: num(x.x, s.x || 0), y: num(x.y, s.y || 0), star: clean(x.star, 60), color: /^#[0-9a-f]{6}$/i.test(x.color || "") ? x.color : (s.color || "#ffd080"), description: clean(x.description, 400) });
            log(state, "ORDINATEUR", `enregistre le système ${s.name}.`, "admin", now); break;
          }
          case "admin.nav.system.delete": {
            if (a.id === state.nav.system) throw new Error("Impossible de supprimer le système où se trouve le vaisseau.");
            const s = sysOf(a.id); cat.systems = cat.systems.filter(x => x !== s); if (cat.start === s.id) cat.start = state.nav.system;
            log(state, "ORDINATEUR", `supprime le système ${s.name}.`, "admin", now); break;
          }
          case "admin.nav.planet.save": {
            const s = sysOf(a.system); const old = (a.planet && a.planet.id) ? s.planets.find(p => p.id === a.planet.id) : null;
            const p = cleanPlanet(a.planet || {}, old);
            if (!old && cat.systems.some(sy => sy.planets.some(q => q.id === p.id))) throw new Error("Identifiant de planète déjà utilisé.");
            if (old) s.planets[s.planets.indexOf(old)] = p; else s.planets.push(p);
            log(state, "ORDINATEUR", `enregistre la planète ${p.name} (${s.name}).`, "admin", now); break;
          }
          case "admin.nav.planet.delete": { const s = sysOf(a.system); s.planets = s.planets.filter(p => p.id !== a.id); log(state, "ORDINATEUR", `retire une planète de ${s.name}.`, "admin", now); break; }
          case "admin.nav.field.save": {
            const s = sysOf(a.system), f = a.field || {}; const old = f.id && s.fields.find(x => x.id === f.id);
            const n = { id: old ? old.id : "f" + (state.seq++), name: clean(f.name, 60) || "Champ de météorites", pos: [num((f.pos || [])[0], 0), num((f.pos || [])[1], 0)],
              radius: Math.max(10, num(f.radius, 200)), density: ["faible", "moyenne", "forte"].includes(f.density) ? f.density : "moyenne", show: f.show !== false };
            if (old) s.fields[s.fields.indexOf(old)] = n; else s.fields.push(n);
            log(state, "ORDINATEUR", `enregistre le champ « ${n.name} » (${s.name}).`, "admin", now); break;
          }
          case "admin.nav.field.delete": { const s = sysOf(a.system); s.fields = s.fields.filter(f => f.id !== a.id); break; }
          case "admin.nav.rules": {
            const j = cat.jump || (cat.jump = {});
            for (const k of ["maxLy", "fuelPerLy", "baseSeconds", "secondsPerLy"]) if (a[k] !== undefined && isFinite(+a[k])) j[k] = Math.max(0, +a[k]);
            if (a.ship) cat.ship = { x: num(a.ship.x, 0), y: num(a.ship.y, 100), z: num(a.ship.z, 0) };
            log(state, "ORDINATEUR", "modifie les règles de saut.", "admin", now); break;
          }
          case "admin.nav.catalog": {
            const c = typeof a.catalog === "string" ? JSON.parse(a.catalog) : a.catalog;
            if (!c || !Array.isArray(c.systems) || !c.systems.length) throw new Error("Catalogue invalide.");
            c.systems.forEach(sy => { sy.planets = (sy.planets || []).map(p => cleanPlanet(p)); sy.fields = sy.fields || []; });
            state.nav.catalog = c; log(state, "ORDINATEUR", `importe un catalogue de ${c.systems.length} systèmes.`, "admin", now); break;
          }
          case "admin.nav.reset": state.nav.catalog = clone(NAV_JSON); log(state, "ORDINATEUR", "recharge le catalogue de navigation par défaut.", "admin", now); break;
        }
        cmds.push({ type: "nav.catalog", catalog: state.nav.catalog }); break;
      }
      default: return ERR("Action inconnue : " + a.type);
    }
  } catch (e) { return ERR(e.message); }
  return { ok: true, cmds };
}

function faultEffect(state, f, on) {
  const r = f.target && f.target.kind === "room" ? state.rooms[f.target.id] : null;
  const d = f.target && f.target.kind === "door" ? state.doors[f.target.id] : null;
  if (r) {
    if (f.key === "fire") r.flags.fire = on;
    if (f.key === "hull.breach" || f.key === "ring.hull") r.flags.breach = on;
    if (f.key === "power.surge" || f.key === "power.breaker") r.env.power = !on;
    if (f.key === "alarm.false" && !f.silent) r.flags.alarm = on;
  }
  if (d && (f.key === "perms.corrupt")) d.broken = on;
  if (d && f.key === "airlock.open") { d.state.open = on; d.state.locked = false; }
}
function targetName(state, t) {
  if (!t || t.kind === "ship") return " sur tout le vaisseau";
  const o = t.kind === "room" ? state.rooms[t.id] : t.kind === "door" ? state.doors[t.id] : state.sections[t.id];
  return o ? " · " + o.name : "";
}
function clean(s, n) { return String(s ?? "").replace(/[<>]/g, "").trim().slice(0, n); }
function sanitizeRule(r) {
  if (!r || !Array.isArray(r.any) || !r.any.length) return null;
  const ok = ["min", "lv", "p", "role", "job", "grp", "team", "tag", "none"];
  const any = r.any.filter(c => c && ok.includes(c.t)).slice(0, 20).map(c => ({ t: c.t, v: c.t === "lv" ? [].concat(c.v).map(x => x | 0) : c.t === "min" ? c.v | 0 : c.t === "none" ? null : clean(c.v, 64) }));
  return any.length ? { any } : null;
}

/* Simulateur d'environnement : sert la démo et les tests sans mod.
   En production, c'est le mod qui calcule la physique et envoie la télémétrie. */
export function simulate(S, dt, now = Date.now()) {
  navSimulate(S, now);
  const valveOpen = (rid, kind) => { const v = Object.values(S.valves).filter(x => x.room === rid && x.kind === kind); return v.length ? v.some(x => x.open) : kind === "o2"; };
  for (const r of Object.values(S.rooms)) {
    const e = r.env, gone = roomStatus(S, r) === "gone";
    if (gone) { e.p = 0; e.o2 = 0; e.t = -120; continue; }
    const vent = r.mode === "vent" || valveOpen(r.id, "vent"), o2 = valveOpen(r.id, "o2");
    if (vent) e.p = Math.max(0, e.p - 9 * dt);
    else if (r.flags.breach) e.p = Math.max(0, e.p - 0.5 * dt);
    else if (r.mode === "pressurize") e.p = Math.min(101.3, e.p + 7 * dt);
    else if (o2 && e.p < 101.3) e.p = Math.min(101.3, e.p + 0.25 * dt);
    if (r.flags.fire && e.p > 30) { e.o2 = Math.max(9, e.o2 - 0.04 * dt); e.t = Math.min(85, e.t + 0.3 * dt); e.co2 = Math.min(4, e.co2 + 0.01 * dt); }
    else if (o2 && e.p > 40) { e.o2 += (20.9 - e.o2) * 0.03 * dt; e.co2 += (0.04 - e.co2) * 0.03 * dt; }
    else e.o2 = Math.max(0, e.o2 - 0.03 * dt);
    if (e.p < 2) e.o2 = 0;
    const tt = (r.flags.breach || e.p < 20) ? -30 : r.flags.fire ? e.t : 21;
    e.t += (tt - e.t) * 0.01 * dt;
    if (r.mode === "pressurize" && e.p >= 101) r.mode = null;
    if (r.mode === "vent" && e.p <= 0.5) r.mode = null;
  }
  for (const p of Object.values(S.people)) {
    if (!p.vitals || p.vitals.alive === false || !p.room || !S.rooms[p.room]) continue;
    const r = S.rooms[p.room], e = r.env, v = p.vitals, gone = roomStatus(S, r) === "gone";
    const bad = gone || e.p < 45 || e.o2 < 13;
    v.o2 = bad ? Math.max(0, v.o2 - 6 * dt) : Math.min(100, v.o2 + 4 * dt);
    if (v.o2 <= 0 || r.flags.fire) v.hp = Math.max(0, v.hp - (gone ? 20 : 0.25) * dt);
    if (v.hp <= 0) { v.alive = false; log(S, "SYSTÈME", `Signal vital perdu : ${p.name} (${r.name}).`, "crit", now); }
  }
}

/* Horloge : comptes à rebours des procédures. */
export function tick(state, now = Date.now()) {
  const cmds = [];
  for (const p of state.procs) {
    if (p.status === "countdown" && p.endsAt <= now) {
      const s = state.sections[p.target];
      p.status = "done"; s.state = "ejected";
      const rooms = Object.values(state.rooms).filter(r => r.section === s.id);
      const aboard = Object.values(state.people).filter(x => rooms.some(r => r.id === x.room));
      cmds.push({ type: "section.eject", section: s.id, rooms: rooms.map(r => r.id) });
      log(state, "ORDINATEUR", `Section ${s.name} éjectée${aboard.length ? " avec " + aboard.length + " personne(s) à bord" : ""}.`, "crit", now);
    }
  }
  if (state.procs.length > 30) state.procs.length = 30;
  return cmds;
}
export const needsTick = (state) => state.procs.some(p => p.status === "countdown");

/* Vue filtrée pour une session donnée. */
export function viewFor(state, actor, term) {
  const v = clone(state);
  const adm = !!(actor && actor.admin);
  const perms = Object.fromEntries(Object.keys(ACTIONS).map(k => [k, can(state, actor, k, term)]));
  const termPages = term && state.terminals[term] ? state.terminals[term].pages : Object.keys(PAGES);
  let pages = Object.keys(PAGES).filter(p => adm || (termPages.includes(p) && !ADMIN_PAGES.includes(p)));
  if (!adm && !perms["structure.edit"] && !perms["perms.edit"]) pages = pages.filter(p => p !== "structure");
  v.alerts = computeAlerts(state, adm);
  if (!adm) {
    v.faults = []; v.computer = { refuse: state.computer.refuse, message: state.computer.refuse ? state.computer.message : "" };
    for (const sf of state.faults) if (sf.active && sf.silent && sf.key === "sensor.lie" && sf.target.kind === "room" && v.rooms[sf.target.id]) Object.assign(v.rooms[sf.target.id].env, { p: 101.3, o2: 20.9, t: 21 });
    if (!perms["crew.vitals"]) for (const p of Object.values(v.people)) { if (p.id !== (actor && actor.id)) { p.vitals = null; p.room = null; } }
    for (const p of Object.values(v.people)) if (p.id !== (actor && actor.id)) delete p.joined;
    if (v.nav) for (const sys of v.nav.catalog.systems || []) {
      for (const pl of sys.planets || []) { pl.info = (pl.info || []).filter(i => i.show !== false); delete pl.env; }
      sys.fields = (sys.fields || []).filter(f => f.show !== false);
    }
    delete v.screens;
  }
  v.me = actor ? {
    id: actor.id, name: actor.name, level: actor.level | 0, admin: adm, role: actor.role, job: actor.job, rank: actor.rank, group: actor.group, team: actor.team,
    perms, pages, term: term || null,
    doors: Object.values(state.doors).filter(d => canOpenDoor(state, actor, d).ok).map(d => d.id),
    manages: Object.values(state.doors).filter(d => (d.managers || []).includes(actor.id)).map(d => d.id)
  } : null;
  return v;
}

/* =========================== Démo Meridian =========================== */
/* Vaisseau d'exemple tant que le mod n'a envoyé aucune structure. */
export function seedDemo(now = Date.now()) {
  const s = emptyShip("Meridian"); s.ship.demo = true;
  let door = 1; const D = (o) => { const id = String(door++); s.doors[id] = Object.assign({ id, name: "Porte " + id, state: { open: false, locked: false, lockdown: false }, rule: null, group: null, managers: [], grants: [], airtight: true }, o); return id; };
  const R = (o) => { s.rooms[o.id] = Object.assign({ env: envDefault(), flags: {}, alarm: false, mode: null, section: null, kind: "room" }, o); };
  const HULL = [
    ["Commandement", [["Passerelle", "n", 3], ["Salle com et drones", "n", 2], ["Salle du Conseil", "n", 2], ["Quartiers du commandement", "s", 2], ["Salle de briefing", "s", 2], ["Bureau du capitaine", "s", 1], ["Ascenseurs avant", "s", 1]]],
    ["Sécurité, justice et santé", [["Poste de sécurité", "n", 2], ["Armurerie", "n", 1], ["Cellules", "n", 2], ["Tribunal", "n", 2], ["Bureau RH", "s", 2], ["Intendance et archives", "s", 2], ["Infirmerie", "s", 3], ["Quarantaine", "s", 1]]],
    ["Habitat et vie sociale", [["Cabine 301", "n", 1], ["Cabine 302", "n", 1], ["Cabine 303", "n", 1], ["Cabine 304", "n", 1], ["Cabine 305", "n", 1], ["Cabine 306", "n", 1], ["Dortoir colons", "n", 2], ["Bar", "s", 2], ["Lieu de culte", "s", 1], ["Marché et troc", "s", 2], ["Salle des factions", "s", 2], ["Scène", "s", 1]]],
    ["Production", [["Serres hydroponiques", "n", 3], ["Cuisine", "n", 2], ["Cantine", "n", 2], ["Atelier de fabrication", "s", 3], ["Raffinerie", "s", 2], ["Stock atelier", "s", 1]]],
    ["Logistique et navettes", [["Soute principale", "n", 3], ["Soute vivres", "n", 2], ["Soute carburant", "n", 2], ["Hangar des navettes", "s", 4], ["Baie des drones SOL", "s", 2], ["Sas d’évacuation", "s", 1]]],
    ["Machines", [["Salle des machines", "n", 3], ["Réacteur", "n", 3], ["Équipe coque et avaries", "s", 2], ["Support vie et recyclage", "s", 3], ["Batteries", "s", 1]]]
  ];
  const LEN = 560;
  HULL.forEach(([dname, list], di) => {
    const did = "P" + (di + 1);
    s.decks.push({ id: did, name: dname, kind: "hull", order: di, y0: 200 - di * 16, y1: 215 - di * 16 });
    R({ id: did + "-cor", name: "Coursive pont " + (di + 1), deck: did, kind: "corridor", rects: [[0, 72, LEN, 88]] });
    for (const side of ["n", "s"]) {
      const items = list.filter(x => x[1] === side), tot = items.reduce((a, x) => a + x[2], 0);
      let x = 0;
      items.forEach((it, k) => {
        const w = Math.round(LEN * it[2] / tot), x2 = k === items.length - 1 ? LEN : x + w, id = did + "-" + side + k;
        R({ id, name: it[0], deck: did, rects: [side === "n" ? [x, 0, x2, 72] : [x, 88, x2, 160]] });
        D({ deck: did, x: (x + x2) / 2, z: side === "n" ? 72 : 88, rooms: [id, did + "-cor"], size: it[0].startsWith("Cabine") ? "1×2" : "3×3", name: it[0] });
        x = x2;
      });
    }
  });
  const RINGS = [["Alpha", "Anneau Alpha · habitat", ["Quartier résidentiel N", "Promenade", "Quartier résidentiel E", "Serre panoramique", "Cabines S1", "Cabines S2", "Salle commune", "Sas principal"]],
    ["Beta", "Anneau Bêta · industrie", ["Couloirs de canalisation", "Station de pompage", "Recyclage de l’eau", "Recyclage de l’air", "Maintenance extérieure", "Atelier lourd", "Stock de pièces", "Sas de service"]],
    ["Gamma", "Anneau Gamma · recherche", ["Laboratoire", "Analyse planétaire", "Archives scellées", "Cryogénie", "Observatoire du rotor", "Salle des capteurs", "Bureau scientifique", "Sas de recherche"]]];
  const RECT = [[0, 0, 100, 24], [100, 0, 200, 24], [176, 24, 200, 100], [176, 100, 200, 176], [100, 176, 200, 200], [0, 176, 100, 200], [0, 100, 24, 176], [0, 24, 24, 100]];
  const DOORS = [[100, 12], [188, 24], [188, 100], [188, 176], [100, 188], [12, 176], [12, 100], [12, 24]];
  const SIDES = ["Nord", "Est", "Sud", "Ouest"];
  RINGS.forEach(([rk, rname, rooms], ri) => {
    const did = "R" + rk[0];
    s.decks.push({ id: did, name: rname, kind: "ring", order: 6 + ri });
    SIDES.forEach((sd, k) => { s.sections[did + "-" + k] = { id: did + "-" + k, name: rk + " " + sd, named: true, ejectable: true, state: "attached" }; });
    rooms.forEach((n, k) => R({ id: did + "-" + k, name: n, deck: did, rects: [RECT[k]], section: did + "-" + Math.floor(k / 2) }));
    rooms.forEach((n, k) => D({ deck: did, x: DOORS[k][0], z: DOORS[k][1], rooms: [did + "-" + k, did + "-" + ((k + 1) % 8)], size: "3×3", name: rk + " " + (k + 1) + "→" + ((k + 1) % 8 + 1) }));
  });
  for (const r of Object.values(s.rooms)) if (r.kind !== "corridor") {
    s.valves["v-" + r.id + "-o2"] = { id: "v-" + r.id + "-o2", name: "Arrivée O₂", room: r.id, kind: "o2", open: true };
    s.valves["v-" + r.id + "-vent"] = { id: "v-" + r.id + "-vent", name: "Purge extérieure", room: r.id, kind: "vent", open: false };
  }
  const byName = (n) => Object.values(s.rooms).find(r => r.name === n).id;
  const doorOf = (n) => Object.values(s.doors).find(d => d.rooms[0] === byName(n)).id;
  s.terminals = {
    "T-PASS": { id: "T-PASS", name: "Console passerelle", room: byName("Passerelle"), pages: Object.keys(PAGES).filter(k => k !== "admin") },
    "T-ING": { id: "T-ING", name: "Poste ingénierie", room: byName("Salle des machines"), pages: ["overview", "plan", "atmos", "procs", "log"] },
    "T-RH": { id: "T-RH", name: "Bureau RH", room: byName("Bureau RH"), pages: ["overview", "doors", "crew", "log", "structure"] },
    "T-CAB": { id: "T-CAB", name: "Borne publique pont 3", room: "P3-cor", pages: ["overview", "doors", "log"] }
  };
  const P = (id, name, level, job, group, team, extra = {}) => { s.people[id] = Object.assign({ id, name, level, rank: "", job, role: job, group, team, tags: [], online: true, demo: true, room: null, vitals: { alive: true, hp: 20, maxHp: 20, food: 18, o2: 100, temp: 37 } }, extra); };
  P("p-vasseur", "Cdt Vasseur", 7, "Capitaine", "Équipage", "jour", { rank: "Commandant", room: byName("Passerelle") });
  P("p-roux", "Ilyan Roux", 6, "Second", "Équipage", "nuit", { rank: "Lieutenant-commandant", room: byName("Quartiers du commandement") });
  P("p-okafor", "Dr Okafor", 5, "Responsable RH et accès", "Équipage", "jour", { rank: "Lieutenant", room: byName("Bureau RH") });
  P("p-fabre", "Lina Fabre", 5, "Chef de sécurité", "Équipage", "jour", { rank: "Lieutenant", room: byName("Poste de sécurité") });
  P("p-moreau", "M. Moreau", 4, "Ingénieur énergie", "Équipage", "nuit", { rank: "Enseigne", room: byName("Salle des machines") });
  P("p-lopes", "Ana Lopes", 3, "Pilote de navette", "Équipage", "jour", { room: byName("Hangar des navettes") });
  P("p-haddad", "Noor Haddad", 3, "Standardiste", "Équipage", "nuit", { room: byName("Salle com et drones") });
  P("p-ek", "Tomas Ek", 3, "Technicien coque", "Équipage", "jour", { room: s.rooms["RB-4"].id, vitals: { alive: true, hp: 9, maxHp: 20, food: 12, o2: 41, temp: 35.8 } });
  P("p-brenner", "Sgt Brenner", 3, "Sergent de patrouille", "Militaires", "nuit", { tags: ["armurerie"], room: byName("Armurerie") });
  P("p-sato", "Kenji Sato", 2, "Fermier hydroponique", "Travailleurs", "jour", { room: byName("Serres hydroponiques") });
  P("p-mbaye", "Awa Mbaye", 2, "Cuisinière", "Travailleurs", "jour", { room: byName("Cuisine"), vitals: { alive: true, hp: 14, maxHp: 20, food: 16, o2: 100, temp: 38.1 } });
  P("p-elit", "Elit Varga", 1, "Médecin assistant", "Colons", "aucune", { room: byName("Infirmerie") });
  P("p-0417", "Colon 0417", 1, "Passager", "Colons", "aucune", { room: byName("Cabine 302") });
  P("p-ivo", "Ivo Kral", 2, "Mineur d’astéroïdes", "Travailleurs", "nuit", { online: false, room: byName("Soute principale"), vitals: { alive: false, hp: 0, maxHp: 20, food: 0, o2: 0, temp: 22 } });
  P("p-new", "Pyrrhus", 0, "", "", "aucune", { role: "Non assigné", room: "P3-cor" });
  P("admin", "ORDINATEUR", 7, "Poste admin", "", "aucune", { admin: true, demo: false, vitals: null, room: null });

  s.accessGroups = {
    g1: { id: "g1", name: "Commandement", rule: { any: [{ t: "min", v: 4 }] } },
    g2: { id: "g2", name: "Armurerie et cellules", rule: { any: [{ t: "lv", v: [3, 5, 6] }, { t: "grp", v: "Militaires" }] } },
    g3: { id: "g3", name: "Machines", rule: { any: [{ t: "min", v: 3 }, { t: "grp", v: "Travailleurs" }] } }
  };
  for (const d of Object.values(s.doors)) {
    if (d.deck === "P1" && d.rooms[0] !== "P1-cor") d.group = "g1";
    if (d.deck === "P6") d.group = "g3";
  }
  s.doors[doorOf("Armurerie")].group = "g2"; s.doors[doorOf("Cellules")].group = "g2";
  s.doors[doorOf("Quarantaine")].rule = { any: [{ t: "p", v: "p-elit" }, { t: "min", v: 5 }] };
  s.doors[doorOf("Bureau du capitaine")].rule = { any: [{ t: "p", v: "p-vasseur" }] };
  const cab = s.doors[doorOf("Cabine 302")]; cab.rule = { any: [{ t: "none" }] }; cab.managers = ["p-0417"]; cab.grants = ["p-elit"]; cab.state.locked = false;
  s.doors[doorOf("Cabine 301")].rule = { any: [{ t: "none" }] }; s.doors[doorOf("Cabine 301")].managers = ["p-sato"];

  s.rooms[byName("Cuisine")].flags.fire = true;
  s.rooms["RB-4"].env = { p: 64, o2: 14.2, co2: 0.6, t: -4, g: 1, power: true };
  s.rooms["RB-4"].flags.breach = true;
  s.rooms[byName("Hangar des navettes")].env.t = 9;
  s.faults = [
    { id: "f1", key: "fire", target: { kind: "room", id: byName("Cuisine") }, silent: false, active: true, t: now - 180000 },
    { id: "f2", key: "hull.breach", target: { kind: "room", id: "RB-4" }, silent: false, active: true, t: now - 420000 },
    { id: "f3", key: "fuel.leak", target: { kind: "ship" }, silent: true, active: true, t: now - 900000 }
  ];
  s.stocks = { fuel: 81, water: 74, food: 68, o2: 88, parts: 42 };
  s.screens = screensEmpty();
  [["SCR-4A1C", "screen", 4, 2, 120, 66, -8], ["SCR-7B20", "flatscreen", 2, 1, 132, 66, -4], ["SCR-90D3", "transparent", 3, 2, 104, 67, 2], ["SCR-B2E8", "flatscreen", 1, 1, 60, 66, 0]].forEach(([id, type, w, h, x, y, z]) => { s.screens.list[id] = { id, type, dim: "minecraft:overworld", x, y, z, w, h, relay: null, override: null, seen: now }; });
  s.screens.meta = { "SCR-4A1C": { name: "Passerelle · grand écran", group: "Passerelle" }, "SCR-7B20": { name: "Passerelle · console", group: "Passerelle" }, "SCR-90D3": { name: "Hublot navigation", group: "" }, "SCR-B2E8": { name: "Cantine", group: "Habitat" } };
  s.screens.groups = { Passerelle: { mode: "page", page: "starmap", level: 1 } };
  s.screens.cfg = { "SCR-B2E8": { mode: "text", text: "Repas servi de 12 h à 14 h.\nPensez à badger.", size: 3, color: "#62e6f2" } };
  s.nav = navEmpty(); s.nav.system = "rex_magna_1"; s.nav.fuel = 14.5; s.nav.tanks = 3;
  s.nav.comlinks = [
    { id: "COM-1A2F", name: "Navette Hirondelle", dim: "minecraft:overworld", x: 640, y: 120, z: -310, seen: now, shuttle: true },
    { id: "COM-7B03", name: "Navette Grue", dim: "rebirth:rethium", x: 12, y: 80, z: -4, seen: now, shuttle: true }];
  s.seq = 10;
  const L = (dt, who, t, k) => s.log.push({ t: now - dt, who, text: t, kind: k });
  L(60000, "Lina Fabre", "scelle toutes les portes de Cuisine.", "door");
  L(180000, "SYSTÈME", "Détecteur incendie : Cuisine, pont 4.", "crit");
  L(300000, "Dr Okafor", "autorise Elit Varga sur Cabine 302.", "access");
  L(420000, "SYSTÈME", "Chute de pression : Maintenance extérieure, anneau Bêta.", "crit");
  L(600000, "Cdt Vasseur", "annonce : « Relève de nuit dans trente minutes. »", "announce");
  L(900000, "SYSTÈME", "Mode démonstration : aucun mod connecté.", "sys");
  for (const id of Object.values(s.doors).filter(d => d.rooms[0] === byName("Cuisine")).map(d => d.id)) s.doors[id].state.lockdown = true;
  return s;
}
