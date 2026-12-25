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
    public static final ModConfigSpec.DoubleValue CARBON_DEPOSIT_FRACTION, RECYCLER_FILTER_FOULING;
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
    public static final ModConfigSpec.DoubleValue STORE_O2_CAP, STORE_O2_START, STORE_N2_CAP, STORE_N2_START, STORE_H2_CAP, STORE_H2_START, STORE_N2_RECOVERY,
            VENT_MOL_PER_SECOND, VENT_FAST_MOL_PER_SECOND;
    public static final ModConfigSpec.IntValue HANDCUFF_BREAK_SECONDS;
    public static final ModConfigSpec.IntValue TASER_STUN_SECONDS;
    public static final ModConfigSpec.IntValue CENTRIFUGE_TICKS_PER_FILTER;
    public static final ModConfigSpec.IntValue CENTRIFUGE_FE_PER_TICK;
    public static final ModConfigSpec.DoubleValue PORT_BUFFER_M3;
    public static final ModConfigSpec.DoubleValue DIRECTIONAL_PIPE_MOL_PER_SECOND;
    public static final ModConfigSpec.IntValue CRYO_TANK_CAPACITY_MB;
    public static final ModConfigSpec.DoubleValue GAS_CYLINDER_VOLUME_M3;
    public static final ModConfigSpec.IntValue CRYO_BOTTLE_CAPACITY_MB;
    public static final ModConfigSpec.DoubleValue ERGOL_CH4_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue LIFEPACK_O2_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue EVA_MINUTES, ET_MINUTES, OUTBREAKS_PER_HOUR;
    public static final ModConfigSpec.IntValue ATLAS_SHUTDOWN, ATLAS_REBOOT, REACTOR_MELTDOWN;
    public static final ModConfigSpec.IntValue OUTBREAK_MIN_PLAYERS, DISCOVERY_REWARD;
    public static final ModConfigSpec.DoubleValue LIFEPACK_VACUUM_DAMAGE;
    public static final ModConfigSpec.BooleanValue BULLETS_BREAK_GLASS;
    public static final ModConfigSpec.DoubleValue JUMP_CHARGE_J, JUMP_CHARGE_W, ANTIMATTER_GRAMS_PER_CRYSTAL, ANTIMATTER_SECONDS_PER_CRYSTAL;
    public static final ModConfigSpec.DoubleValue FUSION_OVERDRIVE_FAULTS_PER_HOUR, FUSION_RATED_W, INDUSTRIAL_ELECTROLYZER_MOL_PER_SECOND, RECYCLER_CO2_MOL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue BIOWASTE_BASE_PER_HOUR, BIOWASTE_PER_CREW_PER_HOUR, BIOMASS_SECONDS_PER_BLOCK, BIOMASS_NH3_MOL, BIOMASS_CH4_MOL, CRACKER_NH3_MOL_PER_SECOND;
    /** Rythme des avaries spontanées, tout le vaisseau confondu. */
    public static final ModConfigSpec.DoubleValue AVARIES_MINUTES;
    public static final ModConfigSpec.IntValue AVARIES_MAX;
    public static final ModConfigSpec.DoubleValue POWER_ROOM_RATING_W, POWER_SECTION_RATING_W, POWER_DECK_RATING_W, POWER_RANDOM_TRIPS_PER_HOUR, POWER_FIRES_PER_HOUR, MACHINE_FAILURES_PER_HOUR, SHORT_FIRE_CHANCE, HULL_CRACKS_PER_HOUR, PIPE_LEAKS_PER_HOUR, EXTERIOR_FAULTS_PER_HOUR, VENT_FAULTS_PER_HOUR, STRUCT_CRACK_INTERVAL_SECONDS;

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
        RECYCLER_FILTER_FOULING = B.comment("Recycleur atmosphérique : carbone déposé dans la cartouche par mole de CO₂ captée. 0,012 ≈ une cartouche toutes les 3 h à plein régime.")
                .defineInRange("recyclerFilterFouling", 0.012, 0.0, 1.0);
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
        ERGOL_CH4_MOL_PER_SECOND = B.comment("Catalyseur à ergol : méthane liquide mélangé (mol/s), avec 2 mol d'O₂ liquide par mol de CH₄.")
                .defineInRange("ergolCh4MolPerSecond", 0.5, 0.0, 1000.0);
        LIFEPACK_O2_MOL_PER_SECOND = B.comment("O₂ consommé depuis un lifepack (mol/s) quand l'air ambiant est irrespirable.")
                .defineInRange("lifepackO2MolPerSecond", 0.015, 0.0, 100.0);
        EVA_MINUTES = B.comment("Minutes d'air de la réserve d'une combinaison EVA (dans le vide comme sur une planète).").defineInRange("evaMinutes", 10.0, 0.5, 600.0);
        OUTBREAKS_PER_HOUR = B.comment("Foyers de maladie qui se déclarent seuls à bord, par heure (0 : aucun). Un vaisseau bien tenu en a moins.").defineInRange("foyersParHeure", 1.0, 0.0, 60.0);
        OUTBREAK_MIN_PLAYERS = B.comment("Joueurs à bord (hors créatif) en dessous desquels aucun foyer ne se déclare seul.").defineInRange("foyersJoueursMin", 3, 1, 200);
        DISCOVERY_REWARD = B.comment("Prime versée au premier qui photographie une espèce (le cinquième pour une plante ou une roche). 0 : aucune.").defineInRange("primeDecouverte", 250, 0, 1_000_000);
        ET_MINUTES = B.comment("Minutes d'air de la réserve d'une combinaison E.T (Exploration de Terrain).").defineInRange("etMinutes", 20.0, 0.5, 600.0);
        ATLAS_SHUTDOWN = B.comment("Extinction de l'ordinateur de bord : secondes qui lui restent une fois ses six modules retirés.").defineInRange("atlasExtinctionSecondes", 180, 10, 3600);
        ATLAS_REBOOT = B.comment("Extinction de l'ordinateur de bord : secondes hors tension avant son redémarrage.").defineInRange("atlasRedemarrageSecondes", 60, 5, 3600);
        REACTOR_MELTDOWN = B.comment("Réacteur en surchauffe : secondes avant la rupture si personne n'ouvre les vannes de purge.").defineInRange("reacteurRuptureSecondes", 360, 30, 7200);
        LIFEPACK_VACUUM_DAMAGE = B.comment("Dégâts par seconde dans le vide avec un simple lifepack (sans combinaison) : le corps n'est pas protégé.")
                .defineInRange("lifepackVacuumDamage", 1.5, 0.0, 100.0);
        BULLETS_BREAK_GLASS = B.comment("Les balles ordinaires et perforantes brisent les vitres (les frangibles jamais).")
                .define("bulletsBreakGlass", true);
        JUMP_CHARGE_J = B.comment("Moteur de saut : énergie électrique à accumuler avant un saut (J).").defineInRange("jumpChargeJ", 1.5e8, 1.0, 1.0e13);
        JUMP_CHARGE_W = B.comment("Moteur de saut : puissance de charge (W).").defineInRange("jumpChargeW", 800_000.0, 1.0, 1.0e10);
        ANTIMATTER_GRAMS_PER_CRYSTAL = B.comment("Synthétiseur : matière noire tirée d'un cristal d'exotite (g).").defineInRange("antimatterGramsPerCrystal", 0.05, 0.0, 1000.0);
        ANTIMATTER_SECONDS_PER_CRYSTAL = B.comment("Synthétiseur : durée de traitement d'un cristal (s).").defineInRange("antimatterSecondsPerCrystal", 60.0, 1.0, 100000.0);
        FUSION_OVERDRIVE_FAULTS_PER_HOUR = B.comment("Réacteur à fusion en surrégime : pertes de confinement par heure à 120 % (proportionnel au dépassement).")
                .defineInRange("fusionOverdriveFaultsPerHour", 1.5, 0.0, 1000.0);
        FUSION_RATED_W = B.comment("Réacteur à fusion : puissance nominale (W). 2,5 MW couvrent un vaisseau de 60 personnes avec la charge du moteur de saut ; ~1 mol/s d H₂ à plein régime.").defineInRange("fusionRatedWatts", 2.5e6, 1000.0, 1.0e10);
        INDUSTRIAL_ELECTROLYZER_MOL_PER_SECOND = B.comment("Électrolyseur industriel : eau décomposée (mol/s). 1 mol/s ≈ O₂ pour 35 personnes.")
                .defineInRange("industrialElectrolyzerMolPerSecond", 1.0, 0.0, 100.0);
        BIOWASTE_BASE_PER_HOUR = B.comment("Compacteur de déchets : blocs produits par heure, quel que soit le nombre de joueurs (la population RP du vaisseau).")
                .defineInRange("biowasteBasePerHour", 4.0, 0.0, 1000.0);
        BIOWASTE_PER_CREW_PER_HOUR = B.comment("Compacteur : blocs supplémentaires par heure et par joueur présent dans la dimension du vaisseau.")
                .defineInRange("biowastePerCrewPerHour", 1.5, 0.0, 1000.0);
        BIOMASS_SECONDS_PER_BLOCK = B.comment("Cuve à biomasse : durée de digestion d'un bloc de déchets (s).").defineInRange("biomassSecondsPerBlock", 180.0, 10.0, 100000.0);
        BIOMASS_NH3_MOL = B.comment("Cuve à biomasse : ammoniac tiré d'un bloc (mol).").defineInRange("biomassNh3Mol", 60.0, 0.0, 100000.0);
        BIOMASS_CH4_MOL = B.comment("Cuve à biomasse : biogaz (méthane) tiré d'un bloc (mol).").defineInRange("biomassCh4Mol", 80.0, 0.0, 100000.0);
        CRACKER_NH3_MOL_PER_SECOND = B.comment("Craqueur d'ammoniac : NH₃ traité au maximum (mol/s). 2 NH₃ → N₂ + 3 H₂.").defineInRange("crackerNh3MolPerSecond", 0.2, 0.0, 100.0);
        RECYCLER_CO2_MOL_PER_SECOND = B.comment("Recycleur atmosphérique : CO₂ capté au maximum (mol/s). 1 personne rejette ~0,005 mol/s.")
                .defineInRange("recyclerCo2MolPerSecond", 0.4, 0.0, 100.0);
        POWER_ROOM_RATING_W = B.comment("Calibre par défaut d'un plomb de pièce (W). Modifiable plomb par plomb depuis le site.")
                .defineInRange("powerRoomRatingW", 8000.0, 100.0, 1.0e9);
        POWER_SECTION_RATING_W = B.comment("Calibre par défaut d'un plomb de section (W).")
                .defineInRange("powerSectionRatingW", 60000.0, 100.0, 1.0e10);
        POWER_DECK_RATING_W = B.comment("Calibre par défaut d'un plomb de pont (W).")
                .defineInRange("powerDeckRatingW", 600000.0, 100.0, 1.0e11);
        POWER_RANDOM_TRIPS_PER_HOUR = B.comment("Plombs qui sautent sans surconsommation (pièce ou pont) : nombre moyen par heure, pour tout le vaisseau.")
                .defineInRange("powerRandomTripsPerHourShip", 0.25, 0.0, 100.0);
        POWER_FIRES_PER_HOUR = B.comment("Incendies électriques près d'un compteur : nombre moyen par heure, pour tout le vaisseau.")
                .defineInRange("powerFiresPerHourShip", 0.1, 0.0, 100.0);
        AVARIES_MINUTES = B.comment("Avaries spontanées (usure, fissures, fuites, plombs, ventilation, extérieur) : minutes au moins entre deux, pour tout le vaisseau.")
                .defineInRange("minutesEntreAvaries", 45.0, 1.0, 1440.0);
        AVARIES_MAX = B.comment("Avaries ouvertes à la fois : au-delà, plus aucune n'arrive seule tant que l'équipage n'a pas réparé. 0 : jamais d'avarie spontanée.")
                .defineInRange("avariesOuvertes", 2, 0, 100);
        MACHINE_FAILURES_PER_HOUR = B.comment("Pannes d'usure : probabilité par heure de marche pour un appareil de 5 kW (×0,3 à ×3 selon la puissance). 0 = jamais.")
                .defineInRange("machineFailuresPerHour", 0.02, 0.0, 100.0);
        SHORT_FIRE_CHANCE = B.comment("Court-circuit non réparé : probabilité par seconde de mettre le feu à côté.")
                .defineInRange("shortFireChance", 0.004, 0.0, 1.0);
        HULL_CRACKS_PER_HOUR = B.comment("Fissures de coque spontanées (micro-météorites) : probabilité par heure, joueurs présents. 0 = jamais.")
                .defineInRange("hullCracksPerHour", 0.15, 0.0, 100.0);
        PIPE_LEAKS_PER_HOUR = B.comment("Fuites spontanées sur les conduites de gaz : probabilité par heure.").defineInRange("pipeLeaksPerHour", 0.1, 0.0, 100.0);
        EXTERIOR_FAULTS_PER_HOUR = B.comment("Avaries extérieures spontanées (anneau, moteur, structure) : probabilité par heure.").defineInRange("exteriorFaultsPerHour", 0.06, 0.0, 100.0);
        VENT_FAULTS_PER_HOUR = B.comment("Pannes spontanées de ventilation (une pièce à la fois) : probabilité par heure. 0 = jamais.").defineInRange("ventFaultsPerHour", 0.1, 0.0, 100.0);
        STRUCT_CRACK_INTERVAL_SECONDS = B.comment("Structure endommagée : une nouvelle fissure apparaît autour toutes les N secondes tant qu'elle n'est pas réparée.")
                .defineInRange("structCrackIntervalSeconds", 300.0, 10.0, 100000.0);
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
        STORE_O2_CAP = B.comment("Réserve centrale d'oxygène : capacité (mol). 1 personne respire ~0,005 mol/s d'O₂ ; une pièce de 100 m³ en contient ~860 mol.")
                .defineInRange("storeO2Cap", 60000.0, 0.0, 1.0e9);
        STORE_O2_START = B.comment("Réserve d'oxygène au premier démarrage (mol).").defineInRange("storeO2Start", 40000.0, 0.0, 1.0e9);
        STORE_N2_CAP = B.comment("Réserve centrale d'azote : capacité (mol). Elle ne se perd qu'en vidant ou en perçant des pièces.")
                .defineInRange("storeN2Cap", 200000.0, 0.0, 1.0e9);
        STORE_N2_START = B.comment("Réserve d'azote au premier démarrage (mol).").defineInRange("storeN2Start", 150000.0, 0.0, 1.0e9);
        STORE_H2_CAP = B.comment("Réserve d'hydrogène (deutérium, carburant du réacteur à fusion) : capacité (mol).").defineInRange("storeH2Cap", 40000.0, 0.0, 1.0e9);
        STORE_H2_START = B.comment("Réserve d'hydrogène au premier démarrage (mol).").defineInRange("storeH2Start", 20000.0, 0.0, 1.0e9);
        STORE_N2_RECOVERY = B.comment("Azote récupéré chaque seconde par le recyclage des déchets (mol/s).").defineInRange("storeN2RecoveryMolPerSecond", 0.05, 0.0, 1000.0);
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
