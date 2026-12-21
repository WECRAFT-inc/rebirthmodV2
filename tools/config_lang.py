"""Libellés lisibles de l'écran de configuration (évite les rebirth.configuration.*). python3 tools/config_lang.py"""
import json, re
L = {
# sections
"compartments": "Compartiments", "respiration": "Respiration", "machines": "Machines", "gforce": "Accélérations (g)", "gravity": "Gravité",
"chemistry": "Chimie et gaz", "decompression": "Décompression", "navigation": "Navigation", "display": "Affichage", "meridian": "Console Meridian",
"autoUpdate": "Mise à jour automatique", "sons": "Sons", "interface": "Interface", "espace": "Espace", "image": "Image",
# client
"rebirthGauges": "Jauges Rebirth", "rebirthInventories": "Inventaires aux couleurs du vaisseau", "hotbarAutohide": "Barre d'outils escamotable",
"gaugesX": "Jauges : position horizontale", "gaugesY": "Jauges : position verticale", "alertsX": "Alertes : position horizontale", "alertsY": "Alertes : position verticale",
"planetQuality": "Qualité des planètes", "asteroids": "Astéroïdes", "visuals": "Effets visuels",
# meridian
"enabled": "Activé", "url": "Adresse du serveur", "token": "Jeton d'accès", "deckHeight": "Hauteur d'un pont (blocs)", "telemetryTicks": "Envoi de la télémétrie (ticks)",
"repo": "Dépôt GitHub", "githubToken": "Jeton GitHub", "checkMinutes": "Vérification (minutes)", "updateClients": "Mettre à jour les joueurs",
# common
"maxVolume": "Volume max d'un compartiment", "rescanIntervalTicks": "Re-scan des compartiments (ticks)", "maxScansPerTick": "Scans max par tick",
"initialAtmosphere": "Atmosphère d'une nouvelle pièce", "vacuumDimensions": "Dimensions au vide spatial", "breachHalfLifeSeconds": "Égalisation d'une brèche (demi-vie, s)",
"leakSpeed": "Vitesse de fuite", "o2ConsumptionMolPerSecond": "O₂ consommé par joueur (mol/s)", "respiratoryQuotient": "CO₂ rejeté par O₂ consommé",
"hypoxiaKPa": "Seuil d'hypoxie (kPa)", "severeHypoxiaKPa": "Hypoxie sévère (kPa)", "asphyxiaKPa": "Asphyxie (kPa)", "lowPressureKPa": "Basse pression (kPa)",
"decompressionKPa": "Décompression (kPa)", "co2WarningKPa": "Alerte CO₂ (kPa)", "co2ToxicKPa": "CO₂ toxique (kPa)",
"electrolyzerFePerTick": "Électrolyseur : consommation (FE/t)", "electrolyzerWaterPerTick": "Électrolyseur : eau (mB/t)", "electrolyzerTargetO2KPa": "Électrolyseur : consigne O₂ (kPa)",
"scrubberFePerTick": "Épurateur : consommation (FE/t)", "scrubberCo2MolPerSecond": "Épurateur : CO₂ (mol/s)", "scrubberTargetCo2KPa": "Épurateur : consigne CO₂ (kPa)",
"gravityFePerTickBase": "Gravité : consommation de base (FE/t)", "gravityFePerTickPer1000Blocks": "Gravité : FE/t par 1000 blocs", "gravityTargetG": "Gravité : consigne par défaut (g)",
"gravityMaxG": "Gravité : consigne max (g)", "gravityChangeGPerSecond": "Gravité : vitesse de changement (g/s)", "gravitySetpoints": "Gravité : consignes proposées",
"heavyG": "Corps lourd (g)", "strainG": "Effort important (g)", "greyoutG": "Voile gris (g)", "blackoutG": "Perte de connaissance (g)", "exhaustionPerG": "Fatigue par g",
"defaultNormalDimension": "Dimension normale par défaut", "defaultVacuumDimension": "Dimension au vide par défaut", "zeroGravityDimensions": "Dimensions en apesanteur",
"energyScale": "Échelle d'énergie", "electrolyzerWaterMolPerSecond": "Électrolyseur : eau (mol/s)", "filterCo2MolPerSecond": "Filtre : CO₂ (mol/s)",
"separatorCo2MolPerSecond": "Séparateur : CO₂ (mol/s)", "filterCartridgeCarbonMol": "Cartouche filtrante : carbone (mol)", "carbonDepositFraction": "Part de carbone déposé",
"recyclerFilterFouling": "Encrassement du recycleur", "methanationCarbonMolPerSecond": "Méthanation : carbone (mol/s)", "compressorMolPerSecond": "Compresseur (mol/s)",
"compressorMaxKPa": "Compresseur : pression max (kPa)", "condenserMolPerSecond": "Condenseur (mol/s)", "lifepackCompressorMolPerSecond": "Compresseur de lifepack (mol/s)",
"lifepackCapacityMol": "Capacité d'un lifepack (mol)", "machinePortMaxKPa": "Bouche de machine : pression max (kPa)", "tankVolumeM3": "Volume d'une cuve (m³)",
"pipeFlowFraction": "Débit des tuyaux", "pipeMixingFraction": "Mélange dans les tuyaux", "centrifugeTicksPerFilter": "Centrifugeuse : durée par filtre (ticks)",
"centrifugeFePerTick": "Centrifugeuse : consommation (FE/t)", "pipeMaxMolPerSecond": "Tuyau : débit max (mol/s)", "portBufferM3": "Tampon d'une bouche (m³)",
"directionalPipeMolPerSecond": "Tuyau directionnel (mol/s)", "cryoTankCapacityMb": "Cuve cryogénique (mB)", "gasCylinderVolumeM3": "Bouteille de gaz (m³)",
"cryoBottleCapacityMb": "Bouteille cryogénique (mB)", "ergolCh4MolPerSecond": "Ergol : méthane (mol/s)", "lifepackO2MolPerSecond": "Lifepack : O₂ (mol/s)",
"evaCapacityMol": "Réserve d'une combinaison EVA (mol)", "lifepackVacuumDamage": "Dégâts du vide sans lifepack", "bulletsBreakGlass": "Les balles brisent le verre",
"jumpChargeJ": "Saut : énergie (J)", "jumpChargeW": "Saut : puissance de charge (W)", "antimatterGramsPerCrystal": "Antimatière par cristal (g)",
"antimatterSecondsPerCrystal": "Durée par cristal d'antimatière (s)", "fusionRatedWatts": "Réacteur à fusion : puissance (W)", "industrialElectrolyzerMolPerSecond": "Électrolyseur industriel (mol/s)",
"biowasteBasePerHour": "Déchets biologiques de base (/h)", "biowastePerCrewPerHour": "Déchets par habitant (/h)", "biomassSecondsPerBlock": "Cuve à biomasse : s par bloc",
"biomassNh3Mol": "Biomasse : ammoniac (mol)", "biomassCh4Mol": "Biomasse : méthane (mol)", "crackerNh3MolPerSecond": "Craqueur d'ammoniac (mol/s)",
"recyclerCo2MolPerSecond": "Recycleur : CO₂ (mol/s)", "powerRoomRatingW": "Plomb d'une pièce (W)", "powerSectionRatingW": "Plomb d'une section (W)", "powerDeckRatingW": "Plomb d'un pont (W)",
"powerRandomTripsPerHourShip": "Plombs qui sautent au hasard (/h)", "powerFiresPerHourShip": "Incendies électriques (/h)", "machineFailuresPerHour": "Pannes de machines (/h)",
"shortFireChance": "Risque d'incendie au court-circuit", "hullCracksPerHour": "Fissures de coque (/h)", "pipeLeaksPerHour": "Fuites de tuyaux (/h)",
"exteriorFaultsPerHour": "Avaries extérieures (/h)", "structCrackIntervalSeconds": "Intervalle des fissures (s)", "minDeltaKPa": "Écart de pression minimal (kPa)",
"halfLifeSeconds": "Demi-vie (s)", "maxSpeed": "Vitesse max", "affectsCreative": "S'applique en créatif", "safelineLength": "Longueur de la SAFELINE",
"spaceDimension": "Dimension de l'espace", "keepShipLoaded": "Garder tout le vaisseau chargé", "restraint": "Taser et menottes", "fusionOverdriveFaultsPerHour": "Pannes du réacteur en surrégime (par heure)", "lifeSupport": "Survie centrale (réserves d'air)", "storeO2Cap": "Réserve d'O₂ : capacité (mol)", "storeO2Start": "Réserve d'O₂ au départ (mol)", "storeN2Cap": "Réserve d'azote : capacité (mol)", "storeN2Start": "Réserve d'azote au départ (mol)", "storeH2Cap": "Réserve d'hydrogène : capacité (mol)", "storeH2Start": "Réserve d'hydrogène au départ (mol)", "storeN2RecoveryMolPerSecond": "Azote récupéré (mol/s)", "ventMolPerSecond": "Débit d'une bouche (mol/s)", "ventFastMolPerSecond": "Débit rapide d'une bouche (mol/s)", "taserStunSeconds": "Paralysie du taser (s)", "handcuffWearSeconds": "Frappe cumulée pour forcer des menottes (s)", "antimatterTankCapacityG": "Réservoir d'antimatière (g)", "antimatterCapsuleG": "Capsule d'antimatière (g)",
"rethiumSeconds": "Protection du Rethium (s)", "planetArrivalY": "Altitude d'arrivée sur planète", "joulesPerFE": "Joules par FE",
}
for f, title in (("fr_fr", None), ("en_us", None)):
    p = f"src/main/resources/assets/rebirth/lang/{f}.json"
    d = json.load(open(p))
    for k, v in L.items():
        d.setdefault(f"rebirth.configuration.{k}", v)
    d["rebirth.configuration.title"] = "Rebirth : réglages"
    d["rebirth.configuration.section.rebirth.client.toml"] = "Réglages du joueur"
    d["rebirth.configuration.section.rebirth.client.toml.title"] = "Rebirth : réglages du joueur"
    d["rebirth.configuration.section.rebirth.common.toml"] = "Réglages du vaisseau (communs)"
    d["rebirth.configuration.section.rebirth.common.toml.title"] = "Rebirth : réglages du vaisseau"
    d["rebirth.configuration.section.rebirth.server.toml"] = "Réglages du serveur"
    d["rebirth.configuration.section.rebirth.server.toml.title"] = "Rebirth : réglages du serveur"
    json.dump(d, open(p, "w"), indent=2, ensure_ascii=False)
print(len(L))
