package fr.wecraft.rebirth;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Configuration commune de Rebirth (config/rebirth-common.toml).
 * Unités : pressions en kPa, quantités de gaz en mol, énergie en FE, fluides en mB.
 */
public final class RebirthConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public enum InitialAtmosphere { STANDARD, VACUUM }

    // --- Compartiments ---
    public static final ModConfigSpec.IntValue MAX_COMPARTMENT_VOLUME;
    public static final ModConfigSpec.IntValue RESCAN_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue MAX_SCANS_PER_TICK;
    public static final ModConfigSpec.EnumValue<InitialAtmosphere> INITIAL_ATMOSPHERE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> VACUUM_DIMENSIONS;
    public static final ModConfigSpec.DoubleValue BREACH_HALF_LIFE_SECONDS;
    public static final ModConfigSpec.DoubleValue LEAK_SPEED;

    // --- Respiration & seuils ---
    public static final ModConfigSpec.DoubleValue O2_CONSUMPTION_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue RESPIRATORY_QUOTIENT;
    public static final ModConfigSpec.DoubleValue HYPOXIA_KPA;
    public static final ModConfigSpec.DoubleValue SEVERE_HYPOXIA_KPA;
    public static final ModConfigSpec.DoubleValue ASPHYXIA_KPA;
    public static final ModConfigSpec.DoubleValue LOW_PRESSURE_KPA;
    public static final ModConfigSpec.DoubleValue DECOMPRESSION_KPA;
    public static final ModConfigSpec.DoubleValue CO2_WARNING_KPA;
    public static final ModConfigSpec.DoubleValue CO2_TOXIC_KPA;

    // --- Machines ---
    public static final ModConfigSpec.IntValue ELECTROLYZER_FE_PER_TICK;
    public static final ModConfigSpec.IntValue ELECTROLYZER_WATER_MB_PER_TICK;
    public static final ModConfigSpec.DoubleValue ELECTROLYZER_TARGET_O2_KPA;
    public static final ModConfigSpec.IntValue SCRUBBER_FE_PER_TICK;
    public static final ModConfigSpec.DoubleValue SCRUBBER_CO2_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue SCRUBBER_TARGET_CO2_KPA;
    public static final ModConfigSpec.IntValue GRAVITY_FE_PER_TICK_BASE;
    public static final ModConfigSpec.IntValue GRAVITY_FE_PER_TICK_PER_1000_BLOCKS;
    public static final ModConfigSpec.DoubleValue GRAVITY_TARGET_G;
    public static final ModConfigSpec.DoubleValue GRAVITY_MAX_G;
    public static final ModConfigSpec.ConfigValue<List<? extends Number>> GRAVITY_SETPOINTS;
    public static final ModConfigSpec.DoubleValue GRAVITY_CHANGE_G_PER_SECOND;

    // --- Effets des fortes gravités sur le corps ---
    public static final ModConfigSpec.DoubleValue G_HEAVY;
    public static final ModConfigSpec.DoubleValue G_STRAIN;
    public static final ModConfigSpec.DoubleValue G_GREYOUT;
    public static final ModConfigSpec.DoubleValue G_BLACKOUT;
    public static final ModConfigSpec.DoubleValue G_EXHAUSTION_PER_G;

    // --- Gravité par défaut ---
    public static final ModConfigSpec.DoubleValue DEFAULT_GRAVITY_NORMAL_DIM;
    public static final ModConfigSpec.DoubleValue DEFAULT_GRAVITY_VACUUM_DIM;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ZERO_GRAVITY_DIMENSIONS;

    // --- Chimie et réseau de gaz ---
    public static final ModConfigSpec.DoubleValue CHEMISTRY_ENERGY_SCALE;
    public static final ModConfigSpec.DoubleValue ELECTROLYZER_WATER_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue FILTER_CO2_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue SEPARATOR_CO2_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue FILTER_CARTRIDGE_CARBON_MOL;
    public static final ModConfigSpec.DoubleValue CARBON_DEPOSIT_FRACTION;
    public static final ModConfigSpec.DoubleValue METHANATION_CARBON_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue COMPRESSOR_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue COMPRESSOR_MAX_KPA;
    public static final ModConfigSpec.DoubleValue CONDENSER_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue LIFEPACK_COMPRESSOR_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue LIFEPACK_CAPACITY_MOL;
    public static final ModConfigSpec.DoubleValue MACHINE_PORT_MAX_KPA;
    public static final ModConfigSpec.DoubleValue TANK_VOLUME_M3;
    public static final ModConfigSpec.DoubleValue PIPE_FLOW_FRACTION;
    public static final ModConfigSpec.DoubleValue PIPE_MIXING_FRACTION;
    public static final ModConfigSpec.DoubleValue PIPE_MAX_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue DECOMPRESSION_MIN_DELTA_KPA;
    public static final ModConfigSpec.DoubleValue DECOMPRESSION_HALF_LIFE_SECONDS;
    public static final ModConfigSpec.DoubleValue DECOMPRESSION_MAX_SPEED;
    public static final ModConfigSpec.BooleanValue DECOMPRESSION_AFFECTS_CREATIVE;
    public static final ModConfigSpec.DoubleValue SAFELINE_LENGTH;
    public static final ModConfigSpec.DoubleValue ANTIMATTER_TANK_CAPACITY_G;
    public static final ModConfigSpec.DoubleValue ANTIMATTER_CAPSULE_G;
    public static final ModConfigSpec.IntValue RETHIUM_SECONDS;
    public static final ModConfigSpec.IntValue PLANET_ARRIVAL_Y;
    public static final ModConfigSpec.ConfigValue<String> SPACE_DIMENSION;
    public static final ModConfigSpec.BooleanValue KEEP_SHIP_LOADED;
    public static final ModConfigSpec.DoubleValue STORE_O2_CAP, STORE_N2_CAP, VENT_MOL_PER_SECOND, VENT_FAST_MOL_PER_SECOND;
    public static final ModConfigSpec.IntValue HANDCUFF_BREAK_SECONDS;
    public static final ModConfigSpec.IntValue TASER_STUN_SECONDS;
    public static final ModConfigSpec.IntValue CENTRIFUGE_TICKS_PER_FILTER;
    public static final ModConfigSpec.IntValue CENTRIFUGE_FE_PER_TICK;
    public static final ModConfigSpec.DoubleValue PORT_BUFFER_M3;
    public static final ModConfigSpec.DoubleValue DIRECTIONAL_PIPE_MOL_PER_SECOND;
    public static final ModConfigSpec.IntValue CRYO_TANK_CAPACITY_MB;
    public static final ModConfigSpec.DoubleValue GAS_CYLINDER_VOLUME_M3;
    public static final ModConfigSpec.IntValue CRYO_BOTTLE_CAPACITY_MB;
    public static final ModConfigSpec.DoubleValue LIFEPACK_O2_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue EVA_MINUTES, ET_MINUTES;
    public static final ModConfigSpec.IntValue ATLAS_SHUTDOWN, ATLAS_REBOOT;
    public static final ModConfigSpec.IntValue DISCOVERY_REWARD;
    public static final ModConfigSpec.DoubleValue LIFEPACK_VACUUM_DAMAGE;
    public static final ModConfigSpec.BooleanValue BULLETS_BREAK_GLASS;
    public static final ModConfigSpec.DoubleValue JUMP_CHARGE_J, JUMP_CHARGE_W, ANTIMATTER_GRAMS_PER_CRYSTAL, ANTIMATTER_SECONDS_PER_CRYSTAL;
    public static final ModConfigSpec.DoubleValue BIOWASTE_BASE_PER_HOUR, BIOWASTE_PER_CREW_PER_HOUR, BIOMASS_SECONDS_PER_BLOCK;
    /** Rythme des avaries spontanées, tout le vaisseau confondu. */
    public static final ModConfigSpec.DoubleValue AVARIES_MINUTES;
    public static final ModConfigSpec.IntValue AVARIES_MAX;
    public static final ModConfigSpec.DoubleValue COQUE_HEURES;
    /** Réserves du vaisseau : tout se compte en temps de jeu (un joueur au moins à bord). */
    public static final ModConfigSpec.DoubleValue COMBUSTIBLE_HEURES, TRAPPES_MINUTES, TRAPPES_RISQUE_REACTEUR, TRAPPES_RISQUE_PLOMBS, EAU_HEURES, AIR_RESERVE_MINUTES, AIR_RECHARGE_MINUTES,
            BRECHE_MINUTES, AIR_CHUTE_MINUTES, AIR_PLANCHER_KPA, METHANE_HEURES, USURE_PLEIN, USURE_HEURE, USURE_PANNE, SOIN_REACTEUR,
            FEU_ETAT, FEU_MINUTES, FEU_CHANCE, COM_NET, COM_MAX, COM_RADIO, COM_ANTENNE, COM_RETARD, COM_FOND;
    public static final ModConfigSpec.IntValue NAVETTE_DECOLLAGE_MB, FEU_DETECTION, COM_ACCROCHE;
    public static final ModConfigSpec.BooleanValue NAVETTE_CARBURANT, FEU_ACCIDENTS, LUMIERE_AIR, COM_DISTANCE;

    // --- Affichage ---
    public static final ModConfigSpec.DoubleValue JOULES_PER_FE;

    static {
        B.push("compartments");
        MAX_COMPARTMENT_VOLUME = B.comment("Volume max (blocs) d'un compartiment. Au-delà, il est considéré comme ouvert (brèche).")
                .defineInRange("maxVolume", 20000, 8, 500000);
        RESCAN_INTERVAL_TICKS = B.comment("Re-scan de sécurité de chaque compartiment (ticks). Les changements de blocs déclenchent aussi un re-scan immédiat.")
                .defineInRange("rescanIntervalTicks", 100, 20, 72000);
        MAX_SCANS_PER_TICK = B.comment("Nombre max de scans de compartiments par tick et par dimension.")
                .defineInRange("maxScansPerTick", 2, 1, 64);
        INITIAL_ATMOSPHERE = B.comment("Atmosphère d'un nouveau compartiment : STANDARD (air à 101.3 kPa) ou VACUUM (vide, à pressuriser).")
                .defineEnum("initialAtmosphere", InitialAtmosphere.STANDARD);
        VACUUM_DIMENSIONS = B.comment("Dimensions où l'extérieur des compartiments est le vide spatial (pas d'air).")
                .defineListAllowEmpty("vacuumDimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld", o -> o instanceof String);
        BREACH_HALF_LIFE_SECONDS = B.comment("Demi-vie (s) de l'égalisation d'un compartiment percé avec l'extérieur.")
                .defineInRange("breachHalfLifeSeconds", 4.0, 0.1, 3600.0);
        LEAK_SPEED = B.comment("Vidange d'une pièce percée : m³ par seconde et par m² de trou (τ = volume / (k × surface des trous)).",
                        "Écoulement réel de l'air vers le vide (sonique) : ~150. Défaut 60 : 100 m³ percés de 1 m² perdent l'essentiel",
                        "de leur air en ~5 s (τ ≈ 1,7 s) ; un pont de 3 000 m³ en ~2 min 30 (τ ≈ 50 s).")
                .defineInRange("leakSpeed", 60.0, 0.5, 500.0);
        B.pop();

        B.push("respiration");
        O2_CONSUMPTION_MOL_PER_SECOND = B.comment("O2 consommé par joueur (mol/s). Réel ≈ 0.0003 ; valeur accélérée pour le gameplay.")
                .defineInRange("o2ConsumptionMolPerSecond", 0.015, 0.0, 100.0);
        RESPIRATORY_QUOTIENT = B.comment("CO2 rejeté par mol d'O2 consommé.")
                .defineInRange("respiratoryQuotient", 0.85, 0.0, 2.0);
        HYPOXIA_KPA = B.comment("Pression partielle d'O2 sous laquelle commence l'hypoxie (normal : 21.2).")
                .defineInRange("hypoxiaKPa", 16.0, 0.0, 100.0);
        SEVERE_HYPOXIA_KPA = B.defineInRange("severeHypoxiaKPa", 10.0, 0.0, 100.0);
        ASPHYXIA_KPA = B.defineInRange("asphyxiaKPa", 6.0, 0.0, 100.0);
        LOW_PRESSURE_KPA = B.comment("Pression totale sous laquelle le joueur est gêné.")
                .defineInRange("lowPressureKPa", 50.0, 0.0, 500.0);
        DECOMPRESSION_KPA = B.comment("Pression totale sous laquelle le joueur subit des dégâts de décompression.")
                .defineInRange("decompressionKPa", 20.0, 0.0, 500.0);
        CO2_WARNING_KPA = B.defineInRange("co2WarningKPa", 2.0, 0.0, 100.0);
        CO2_TOXIC_KPA = B.defineInRange("co2ToxicKPa", 5.0, 0.0, 100.0);
        B.pop();

        B.push("machines");
        ELECTROLYZER_FE_PER_TICK = B.comment("Électrolyseur : consommation (FE/t).")
                .defineInRange("electrolyzerFePerTick", 80, 0, 1_000_000);
        ELECTROLYZER_WATER_MB_PER_TICK = B.comment("Électrolyseur : eau consommée (mB/t). 1 mB d'eau → 27.75 mmol d'O2.")
                .defineInRange("electrolyzerWaterPerTick", 5, 1, 10_000);
        ELECTROLYZER_TARGET_O2_KPA = B.comment("Électrolyseur : s'arrête quand la pression partielle d'O2 atteint cette valeur.")
                .defineInRange("electrolyzerTargetO2KPa", 21.2, 0.0, 200.0);
        SCRUBBER_FE_PER_TICK = B.defineInRange("scrubberFePerTick", 40, 0, 1_000_000);
        SCRUBBER_CO2_MOL_PER_SECOND = B.defineInRange("scrubberCo2MolPerSecond", 0.05, 0.0, 1000.0);
        SCRUBBER_TARGET_CO2_KPA = B.defineInRange("scrubberTargetCo2KPa", 0.04, 0.0, 100.0);
        GRAVITY_FE_PER_TICK_BASE = B.defineInRange("gravityFePerTickBase", 200, 0, 1_000_000);
        GRAVITY_FE_PER_TICK_PER_1000_BLOCKS = B.defineInRange("gravityFePerTickPer1000Blocks", 50, 0, 1_000_000);
        GRAVITY_TARGET_G = B.comment("Consigne par défaut d'un générateur de gravité neuf (g).")
                .defineInRange("gravityTargetG", 1.0, 0.0, 12.0);
        GRAVITY_MAX_G = B.comment("Consigne maximale autorisée pour un générateur (g). Limite technique : 12 g.")
                .defineInRange("gravityMaxG", 6.0, 0.0, 12.0);
        GRAVITY_SETPOINTS = B.comment("Consignes proposées en accroupi + clic droit sur un générateur (g).")
                .<Number>defineListAllowEmpty("gravitySetpoints", List.of(0.0, 0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 2.0, 3.0, 4.0, 6.0),
                        () -> 1.0, o -> o instanceof Number n && n.doubleValue() >= 0 && n.doubleValue() <= 12);
        GRAVITY_CHANGE_G_PER_SECOND = B.comment("Vitesse de montée/descente de la gravité artificielle (g/s).")
                .defineInRange("gravityChangeGPerSecond", 0.1, 0.001, 10.0);
        B.pop();

        B.push("gforce");
        G_HEAVY = B.comment("Au-delà : corps lourd (lenteur, fatigue accrue).")
                .defineInRange("heavyG", 1.5, 0.0, 12.0);
        G_STRAIN = B.comment("Au-delà : effort important (lenteur II, minage ralenti, faiblesse).")
                .defineInRange("strainG", 2.5, 0.0, 12.0);
        G_GREYOUT = B.comment("Au-delà : voile gris (assombrissement) et dégâts légers.")
                .defineInRange("greyoutG", 4.0, 0.0, 12.0);
        G_BLACKOUT = B.comment("Au-delà : perte de connaissance (cécité) et dégâts importants.")
                .defineInRange("blackoutG", 6.0, 0.0, 12.0);
        G_EXHAUSTION_PER_G = B.comment("Épuisement de la faim ajouté par seconde et par g au-dessus de 1 g.")
                .defineInRange("exhaustionPerG", 0.08, 0.0, 10.0);
        B.pop();

        B.push("gravity");
        DEFAULT_GRAVITY_NORMAL_DIM = B.comment("Gravité (g) d'un compartiment sans générateur, dans une dimension normale.")
                .defineInRange("defaultNormalDimension", 1.0, 0.0, 12.0);
        DEFAULT_GRAVITY_VACUUM_DIM = B.comment("Gravité (g) sans générateur dans une dimension spatiale.")
                .defineInRange("defaultVacuumDimension", 0.0, 0.0, 12.0);
        ZERO_GRAVITY_DIMENSIONS = B.comment("Dimensions « spatiales » : apesanteur (0 g) partout tant qu'aucun générateur de gravité n'agit,",
                        "y compris hors des compartiments. L'air reste respirable hors compartiment sauf si la dimension est aussi dans vacuumDimensions.")
                .defineListAllowEmpty("zeroGravityDimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld", o -> o instanceof String);
        B.pop();

        B.push("chemistry");
        CHEMISTRY_ENERGY_SCALE = B.comment("Multiplicateur de l'énergie des réactions (1 = enthalpies réelles ; 0.1 = dix fois moins cher).")
                .defineInRange("energyScale", 1.0, 0.0, 100.0);
        ELECTROLYZER_WATER_MOL_PER_SECOND = B.comment("Électrolyseur : eau décomposée (mol/s). 0.05 mol/s ≈ O₂ pour 1,7 personne.")
                .defineInRange("electrolyzerWaterMolPerSecond", 0.05, 0.0, 100.0);
        FILTER_CO2_MOL_PER_SECOND = B.comment("Filtreur : CO₂ capté au maximum (mol/s).")
                .defineInRange("filterCo2MolPerSecond", 0.02, 0.0, 100.0);
        SEPARATOR_CO2_MOL_PER_SECOND = B.comment("Séparateur : CO₂ traité au maximum (mol/s). 80 % est converti en C + O₂, le reste disparaît.")
                .defineInRange("separatorCo2MolPerSecond", 0.02, 0.0, 100.0);
        FILTER_CARTRIDGE_CARBON_MOL = B.comment("Carbone (mol) qu'une cartouche filtrante retient avant d'être encrassée.")
                .defineInRange("filterCartridgeCarbonMol", 48.0, 0.1, 100000.0);
        CARBON_DEPOSIT_FRACTION = B.comment("Part du carbone produit qui se dépose dans la cartouche (le reste sort en carbone récupérable).")
                .defineInRange("carbonDepositFraction", 0.25, 0.0, 1.0);
        METHANATION_CARBON_MOL_PER_SECOND = B.comment("Catalyseur à méthane : carbone converti au maximum (mol/s).")
                .defineInRange("methanationCarbonMolPerSecond", 0.02, 0.0, 100.0);
        COMPRESSOR_MOL_PER_SECOND = B.defineInRange("compressorMolPerSecond", 0.5, 0.0, 1000.0);
        COMPRESSOR_MAX_KPA = B.comment("Pression maximale de sortie d'un compresseur (kPa).")
                .defineInRange("compressorMaxKPa", 20000.0, 200.0, 100000.0);
        CONDENSER_MOL_PER_SECOND = B.defineInRange("condenserMolPerSecond", 0.1, 0.0, 1000.0);
        LIFEPACK_COMPRESSOR_MOL_PER_SECOND = B.defineInRange("lifepackCompressorMolPerSecond", 0.1, 0.0, 1000.0);
        LIFEPACK_CAPACITY_MOL = B.comment("O₂ (mol) contenu dans un lifepack plein. 12 mol ≈ 13 min au rythme de jeu par défaut.")
                .defineInRange("lifepackCapacityMol", 12.0, 0.1, 10000.0);
        MACHINE_PORT_MAX_KPA = B.comment("Pression au-delà de laquelle une machine arrête de remplir sa sortie (kPa).")
                .defineInRange("machinePortMaxKPa", 1000.0, 110.0, 100000.0);
        TANK_VOLUME_M3 = B.defineInRange("tankVolumeM3", 2.0, 0.1, 1000.0);
        PIPE_FLOW_FRACTION = B.comment("Part de l'écart de pression comblée à chaque échange dans un réseau de tuyaux (toutes les 5 ticks).")
                .defineInRange("pipeFlowFraction", 0.5, 0.01, 1.0);
        PIPE_MIXING_FRACTION = B.comment("Brassage de la composition entre les volumes reliés (ventilation), par échange.")
                .defineInRange("pipeMixingFraction", 0.3, 0.0, 1.0);
        CENTRIFUGE_TICKS_PER_FILTER = B.comment("Centrifugeuse à particules : durée de nettoyage d'une cartouche (ticks).")
                .defineInRange("centrifugeTicksPerFilter", 200, 1, 100_000);
        CENTRIFUGE_FE_PER_TICK = B.comment("Centrifugeuse à particules : consommation (FE/t) pendant le nettoyage.")
                .defineInRange("centrifugeFePerTick", 60, 0, 1_000_000);
        PIPE_MAX_MOL_PER_SECOND = B.comment("Débit maximal d'un réseau de tuyaux passif (mol/s). 400 mol/s ≈ 10 m³/s d'air.")
                .defineInRange("pipeMaxMolPerSecond", 400.0, 0.1, 1.0e6);
        PORT_BUFFER_M3 = B.comment("Volume tampon de chaque port gaz d'une machine (m³).")
                .defineInRange("portBufferM3", 1.0, 0.05, 100.0);
        DIRECTIONAL_PIPE_MOL_PER_SECOND = B.comment("Tuyau directionnel : débit maximal pompé (mol/s).")
                .defineInRange("directionalPipeMolPerSecond", 40.0, 0.0, 1.0e5);
        CRYO_TANK_CAPACITY_MB = B.defineInRange("cryoTankCapacityMb", 64000, 1000, 10_000_000);
        GAS_CYLINDER_VOLUME_M3 = B.comment("Volume intérieur d'une bouteille de gaz (m³). 0,05 m³ à 20 MPa ≈ 410 mol.")
                .defineInRange("gasCylinderVolumeM3", 0.05, 0.001, 10.0);
        CRYO_BOTTLE_CAPACITY_MB = B.defineInRange("cryoBottleCapacityMb", 4000, 100, 1_000_000);
        LIFEPACK_O2_MOL_PER_SECOND = B.comment("O₂ consommé depuis un lifepack (mol/s) quand l'air ambiant est irrespirable.")
                .defineInRange("lifepackO2MolPerSecond", 0.015, 0.0, 100.0);
        EVA_MINUTES = B.comment("Minutes d'air de la réserve d'une combinaison EVA (dans le vide comme sur une planète).").defineInRange("evaMinutes", 10.0, 0.5, 600.0);
        DISCOVERY_REWARD = B.comment("Prime versée au premier qui photographie une espèce (le cinquième pour une plante ou une roche). 0 : aucune.").defineInRange("primeDecouverte", 250, 0, 1_000_000);
        ET_MINUTES = B.comment("Minutes d'air de la réserve d'une combinaison E.T (Exploration de Terrain).").defineInRange("etMinutes", 20.0, 0.5, 600.0);
        ATLAS_SHUTDOWN = B.comment("Extinction de l'ordinateur de bord : secondes qui lui restent une fois ses six modules retirés.").defineInRange("atlasExtinctionSecondes", 180, 10, 3600);
        ATLAS_REBOOT = B.comment("Extinction de l'ordinateur de bord : secondes hors tension avant son redémarrage.").defineInRange("atlasRedemarrageSecondes", 60, 5, 3600);
        LIFEPACK_VACUUM_DAMAGE = B.comment("Dégâts par seconde dans le vide avec un simple lifepack (sans combinaison) : le corps n'est pas protégé.")
                .defineInRange("lifepackVacuumDamage", 1.5, 0.0, 100.0);
        BULLETS_BREAK_GLASS = B.comment("Les balles ordinaires et perforantes brisent les vitres (les frangibles jamais).")
                .define("bulletsBreakGlass", true);
        JUMP_CHARGE_J = B.comment("Moteur de saut : énergie électrique à accumuler avant un saut (J).").defineInRange("jumpChargeJ", 1.5e8, 1.0, 1.0e13);
        JUMP_CHARGE_W = B.comment("Moteur de saut : puissance de charge (W).").defineInRange("jumpChargeW", 800_000.0, 1.0, 1.0e10);
        ANTIMATTER_GRAMS_PER_CRYSTAL = B.comment("Synthétiseur : matière noire tirée d'un cristal d'exotite (g).").defineInRange("antimatterGramsPerCrystal", 0.05, 0.0, 1000.0);
        ANTIMATTER_SECONDS_PER_CRYSTAL = B.comment("Synthétiseur : durée de traitement d'un cristal (s).").defineInRange("antimatterSecondsPerCrystal", 60.0, 1.0, 100000.0);
        BIOWASTE_BASE_PER_HOUR = B.comment("Compacteur de déchets : blocs produits par heure, quel que soit le nombre de joueurs (la population RP du vaisseau).")
                .defineInRange("biowasteBasePerHour", 4.0, 0.0, 1000.0);
        BIOWASTE_PER_CREW_PER_HOUR = B.comment("Compacteur : blocs supplémentaires par heure et par joueur présent dans la dimension du vaisseau.")
                .defineInRange("biowastePerCrewPerHour", 1.5, 0.0, 1000.0);
        BIOMASS_SECONDS_PER_BLOCK = B.comment("Cuve à biomasse : durée de digestion d'un bloc de déchets (s).").defineInRange("biomassSecondsPerBlock", 180.0, 10.0, 100000.0);
        AVARIES_MINUTES = B.comment("Avaries qui arrivent seules : minutes de jeu au moins entre deux, pour tout le vaisseau. Une séance de 2 h 30 en voit une, parfois deux.")
                .defineInRange("avariesMinutesDeJeu", 75.0, 1.0, 1440.0);
        AVARIES_MAX = B.comment("Avaries ouvertes à la fois : au-delà, plus aucune n'arrive seule tant que l'équipage n'a pas réparé. 0 : jamais d'avarie spontanée.")
                .defineInRange("avariesEnMemeTemps", 1, 0, 100);
        COQUE_HEURES = B.comment("Dommages de coque qui arrivent seuls : heures de jeu au moins entre deux. 8 h : deux environ sur les neuf séances. 0 : jamais.")
                .defineInRange("dommageCoqueHeures", 8.0, 0.0, 1000.0);
        B.pop();

        B.comment("Réserves du vaisseau. Une machine tourne ou ne tourne pas : rien à doser. Les réserves ne baissent que pendant le jeu (un joueur au moins en ligne).").push("reserves");
        COMBUSTIBLE_HEURES = B.comment("Réacteur à fusion : heures de jeu avec un plein de combustible. 12 h : une recharge ou deux sur les neuf séances.").defineInRange("heuresParPleinDeCombustible", 12.0, 0.05, 1000.0);
        TRAPPES_MINUTES = B.comment("Trappes extérieures ouvertes : minutes pour refaire un plein complet de combustible.").defineInRange("trappesMinutes", 10.0, 0.1, 1000.0);
        TRAPPES_RISQUE_REACTEUR = B.comment("Trappes ouvertes le temps d'un plein complet : probabilité d'endommager le réacteur (0 à 1).").defineInRange("trappesRisqueReacteur", 0.25, 0.0, 1.0);
        TRAPPES_RISQUE_PLOMBS = B.comment("Trappes ouvertes le temps d'un plein complet : probabilité de faire sauter les plombs (0 à 1).").defineInRange("trappesRisquePlombs", 0.35, 0.0, 1.0);
        EAU_HEURES = B.comment("Eau : heures de jeu que dure une cuve d'eau pleine (256 seaux). 9 h : sur neuf séances de 2 h 30, il faut en retrouver une ou deux fois.").defineInRange("eauHeuresParCuve", 9.0, 0.05, 10000.0);
        AIR_RESERVE_MINUTES = B.comment("Réserve d'oxygène : minutes de jeu avant qu'elle soit vide quand l'air n'est plus produit.").defineInRange("reserveAirMinutes", 60.0, 1.0, 10000.0);
        AIR_RECHARGE_MINUTES = B.comment("Réserve d'oxygène : minutes pour la refaire quand l'air est produit.").defineInRange("rechargeAirMinutes", 30.0, 1.0, 10000.0);
        BRECHE_MINUTES = B.comment("Dommage de coque dans une pièce ventilée : minutes pour vider la réserve d'oxygène, production comprise.").defineInRange("dommageCoqueMinutes", 90.0, 1.0, 10000.0);
        AIR_CHUTE_MINUTES = B.comment("Réserve vide et air non produit : minutes pour que l'oxygène des pièces tombe à zéro.").defineInRange("airChuteMinutes", 40.0, 1.0, 10000.0);
        AIR_PLANCHER_KPA = B.comment("Quand seule l'eau manque, l'oxygène des pièces ne descend pas sous ce seuil (kPa) : l'équipage est lent et fatigué, il n'en meurt pas. Sous 10, l'asphyxie commence. 0 : aucun plancher.").defineInRange("airPlancherManqueEauKPa", 10.5, 0.0, 21.0);
        METHANE_HEURES = B.comment("Unité d'ergol cryogénique (méthane liquide) : heures pour remplir sa cuve (64 seaux). Pleine, elle s'arrête.").defineInRange("methaneHeures", 2.0, 0.01, 1000.0);
        NAVETTE_CARBURANT = B.comment("Les navettes (Create Aeronautics) ne décollent qu'avec de l'ergol cryogénique dans un réservoir à bord.").define("navetteCarburant", true);
        NAVETTE_DECOLLAGE_MB = B.comment("Carburant brûlé par une navette à chaque décollage (mB).").defineInRange("navetteDecollageMb", 4000, 0, 1_000_000);
        USURE_PLEIN = B.comment("État du réacteur : part perdue pour un plein complet, trappes extérieures ouvertes (0 à 1).").defineInRange("usureReacteurParPlein", 0.30, 0.0, 1.0);
        USURE_HEURE = B.comment("État du réacteur : part perdue par heure de marche (0 à 1).").defineInRange("usureReacteurParHeure", 0.02, 0.0, 1.0);
        USURE_PANNE = B.comment("État du réacteur : part perdue à chaque panne ou choc (0 à 1).").defineInRange("usureReacteurParPanne", 0.15, 0.0, 1.0);
        SOIN_REACTEUR = B.comment("État du réacteur : part rendue par un entretien (trousse à outils et un lot de pièces, 0 à 1).").defineInRange("entretienReacteur", 0.25, 0.01, 1.0);
        B.pop();

        B.comment("Incendies.").push("incendies");
        FEU_ETAT = B.comment("État du réacteur sous lequel des feux partent au hasard dans le vaisseau (0 à 1). 0 : jamais.").defineInRange("etatReacteurQuiDeclenche", 0.40, 0.0, 1.0);
        FEU_MINUTES = B.comment("Minutes de jeu au moins entre deux de ces feux.").defineInRange("minutesEntreFeux", 45.0, 1.0, 10000.0);
        FEU_DETECTION = B.comment("Secondes avant que les bouches d'aération sentent la fumée. Un détecteur incendie dans la pièce donne l'alerte tout de suite.").defineInRange("secondesAvantDetection", 12, 1, 600);
        FEU_ACCIDENTS = B.comment("Ce que font les joueurs peut mettre le feu : flamme nue (bougie, torche, feu de camp) près de ce qui brûle, tir, explosion, thermite.").define("accidents", true);
        LUMIERE_AIR = B.comment("Éclairage de bord : une pièce qui perd son air clignote en bleu, une pièce sans air reste bleue.").define("lumiereSansAir", true);
        FEU_CHANCE = B.comment("Multiplicateur du risque de chaque accident (1 : normal).").defineInRange("risqueAccident", 1.0, 0.0, 20.0);
        B.pop();

        B.comment("Communications : tout passe à bord ; plus on s'éloigne, plus c'est lent et brouillé.").push("communications");
        COM_DISTANCE = B.comment("Les communications dépendent de la distance au vaisseau.").define("distance", true);
        COM_NET = B.comment("Dans l'espace : distance de la coque jusqu'où tout passe net (blocs).").defineInRange("porteeNette", 150.0, 0.0, 100000.0);
        COM_MAX = B.comment("Dans l'espace : distance où il ne reste presque rien (blocs).").defineInRange("porteeMaximale", 3000.0, 1.0, 1000000.0);
        COM_RADIO = B.comment("Entre deux personnes du même lieu, sans passer par le vaisseau : portée de la radio (blocs).").defineInRange("porteeRadio", 400.0, 1.0, 100000.0);
        COM_ANTENNE = B.comment("Antenne relais posée sur une planète : rayon couvert (blocs).").defineInRange("porteeAntenne", 600.0, 1.0, 100000.0);
        COM_ACCROCHE = B.comment("Antenne relais : secondes pour trouver le vaisseau.").defineInRange("antenneAccrocheSecondes", 20, 1, 3600);
        COM_RETARD = B.comment("Retard des messages au plus mauvais signal (secondes).").defineInRange("retardMaximal", 12.0, 0.0, 120.0);
        COM_FOND = B.comment("Ce qui passe encore sur une planète sans antenne (0 à 1).").defineInRange("signalSansAntenne", 0.07, 0.0, 1.0);
        B.pop();

        B.push("decompression");
        DECOMPRESSION_MIN_DELTA_KPA = B.comment("Écart de pression (kPa) au-delà duquel une brèche devient une décompression explosive.")
                .defineInRange("minDeltaKPa", 20.0, 0.0, 10000.0);
        DECOMPRESSION_HALF_LIFE_SECONDS = B.comment("Demi-vie de la pression pendant une décompression explosive (s).")
                .defineInRange("halfLifeSeconds", 0.6, 0.05, 60.0);
        DECOMPRESSION_MAX_SPEED = B.comment("Vitesse d'aspiration maximale des entités (blocs/tick) à pleine pression.")
                .defineInRange("maxSpeed", 1.4, 0.0, 10.0);
        DECOMPRESSION_AFFECTS_CREATIVE = B.comment("Les joueurs en créatif sont-ils aspirés aussi ? (spectateurs jamais)")
                .define("affectsCreative", true);
        SAFELINE_LENGTH = B.comment("Longueur du câble SAFELINE (blocs).")
                .defineInRange("safelineLength", 6.0, 1.0, 64.0);
        B.pop();

        B.push("navigation");
        SPACE_DIMENSION = B.comment("Dimension où se trouve le vaisseau et où apparaissent les planètes.")
                .define("spaceDimension", "minecraft:overworld");
        ANTIMATTER_TANK_CAPACITY_G = B.comment("Capacité d'une cuve de matière noire pressurisée (g).")
                .defineInRange("antimatterTankCapacityG", 10.0, 0.1, 1.0e6);
        ANTIMATTER_CAPSULE_G = B.comment("Matière noire d'une capsule (g).")
                .defineInRange("antimatterCapsuleG", 2.0, 0.01, 1.0e6);
        RETHIUM_SECONDS = B.comment("Délai (s) pour quitter l'atmosphère d'une planète à Rethium avant l'explosion.")
                .defineInRange("rethiumSeconds", 15, 1, 3600);
        PLANET_ARRIVAL_Y = B.comment("Altitude d'arrivée dans une dimension planétaire.")
                .defineInRange("planetArrivalY", 220, 0, 2000);
        KEEP_SHIP_LOADED = B.comment("Garder tout le vaisseau chargé, même loin des joueurs : bouclier, réseau électrique, machines et saut marchent partout à bord.")
                .define("keepShipLoaded", true);
        B.pop();

        B.push("lifeSupport");
        STORE_O2_CAP = B.comment("Réserve d'oxygène : capacité (mol). Ne sert qu'aux bouteilles et LIFEPACK qu'on y remplit ; ce que tient l'air du bord se règle en minutes, plus bas.")
                .defineInRange("storeO2Cap", 60000.0, 0.0, 1.0e9);
        STORE_N2_CAP = B.comment("Réserve d'azote des diffuseurs anti-incendie : capacité (mol).")
                .defineInRange("storeN2Cap", 200000.0, 0.0, 1.0e9);
        VENT_MOL_PER_SECOND = B.comment("Débit d'une bouche en mode normal (mol/s) : renouvelle l'air de la pièce depuis les réserves.").defineInRange("ventMolPerSecond", 3.0, 0.0, 1000.0);
        VENT_FAST_MOL_PER_SECOND = B.comment("Débit d'une bouche en remplissage rapide ou en vidage (mol/s).").defineInRange("ventFastMolPerSecond", 30.0, 0.0, 10000.0);
        B.pop();

        B.push("restraint");
        TASER_STUN_SECONDS = B.comment("Durée de la paralysie d'une décharge de taser (s).")
                .defineInRange("taserStunSeconds", 6, 1, 60);
        HANDCUFF_BREAK_SECONDS = B.comment("Temps de frappe cumulé (comme pour casser un bloc, en une ou plusieurs fois) pour que des menottes cèdent (s).")
                .defineInRange("handcuffWearSeconds", 300, 5, 3600);
        B.pop();

        B.push("display");
        JOULES_PER_FE = B.comment("Conversion d'affichage : 1 FE = x joules (2.5 = convention Mekanism).")
                .defineInRange("joulesPerFE", 2.5, 0.0001, 1_000_000.0);
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private RebirthConfig() {}
}
