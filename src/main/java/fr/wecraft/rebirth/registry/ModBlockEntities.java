package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.blockentity.BottlerBlockEntity;
import fr.wecraft.rebirth.blockentity.CentrifugeBlockEntity;
import fr.wecraft.rebirth.blockentity.CompressorBlockEntity;
import fr.wecraft.rebirth.blockentity.CondenserBlockEntity;
import fr.wecraft.rebirth.blockentity.CryoTankBlockEntity;
import fr.wecraft.rebirth.blockentity.DepressurizerBlockEntity;
import fr.wecraft.rebirth.blockentity.DirectionalPipeBlockEntity;
import fr.wecraft.rebirth.blockentity.ErgolCatalystBlockEntity;
import fr.wecraft.rebirth.blockentity.GasTankBlockEntity;
import fr.wecraft.rebirth.blockentity.LifepackCompressorBlockEntity;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RebirthMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.camera.CameraBlockEntity>> CAMERA =
            BLOCK_ENTITIES.register("camera", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.camera.CameraBlockEntity::new, ModBlocks.CAMERA.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.coroner.AutopsyTableBlockEntity>> AUTOPSY_TABLE =
            BLOCK_ENTITIES.register("autopsy_table", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.coroner.AutopsyTableBlockEntity::new, ModBlocks.AUTOPSY_TABLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.coroner.MorgueBlockEntity>> MORGUE =
            BLOCK_ENTITIES.register("morgue", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.coroner.MorgueBlockEntity::new, ModBlocks.MORGUE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VentBlockEntity>> VENT =
            BLOCK_ENTITIES.register("vent", () -> BlockEntityType.Builder.of(VentBlockEntity::new, ModBlocks.VENT.get(), ModBlocks.TRANSFER_GRILLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DirectionalPipeBlockEntity>> DIRECTIONAL_PIPE =
            BLOCK_ENTITIES.register("directional_pipe", () -> BlockEntityType.Builder.of(DirectionalPipeBlockEntity::new, ModBlocks.DIRECTIONAL_PIPE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DepressurizerBlockEntity>> DEPRESSURIZER =
            BLOCK_ENTITIES.register("depressurizer", () -> BlockEntityType.Builder.of(DepressurizerBlockEntity::new, ModBlocks.DEPRESSURIZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GasTankBlockEntity>> GAS_TANK =
            BLOCK_ENTITIES.register("gas_tank", () -> BlockEntityType.Builder.of(GasTankBlockEntity::new, ModBlocks.GAS_TANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CryoTankBlockEntity>> CRYO_TANK =
            BLOCK_ENTITIES.register("cryo_tank", () -> BlockEntityType.Builder.of(CryoTankBlockEntity::new, ModBlocks.CRYO_TANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompressorBlockEntity>> COMPRESSOR =
            BLOCK_ENTITIES.register("compressor", () -> BlockEntityType.Builder.of(CompressorBlockEntity::new, ModBlocks.COMPRESSOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CondenserBlockEntity>> CONDENSER =
            BLOCK_ENTITIES.register("condenser", () -> BlockEntityType.Builder.of(CondenserBlockEntity::new, ModBlocks.CONDENSER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BottlerBlockEntity>> BOTTLER =
            BLOCK_ENTITIES.register("bottler", () -> BlockEntityType.Builder.of(BottlerBlockEntity::new, ModBlocks.BOTTLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ErgolCatalystBlockEntity>> ERGOL_CATALYST =
            BLOCK_ENTITIES.register("ergol_catalyst", () -> BlockEntityType.Builder.of(ErgolCatalystBlockEntity::new, ModBlocks.ERGOL_CATALYST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LifepackCompressorBlockEntity>> LIFEPACK_COMPRESSOR =
            BLOCK_ENTITIES.register("lifepack_compressor", () -> BlockEntityType.Builder.of(LifepackCompressorBlockEntity::new, ModBlocks.LIFEPACK_COMPRESSOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CentrifugeBlockEntity>> CENTRIFUGE =
            BLOCK_ENTITIES.register("centrifuge", () -> BlockEntityType.Builder.of(CentrifugeBlockEntity::new, ModBlocks.CENTRIFUGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.blockentity.ComLinkBlockEntity>> COMLINK =
            BLOCK_ENTITIES.register("comlink", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.blockentity.ComLinkBlockEntity::new, ModBlocks.COMLINK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.screen.ScreenBlockEntity>> SCREEN =
            BLOCK_ENTITIES.register("screen", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.screen.ScreenBlockEntity::new,
                    ModBlocks.SCREEN.get(), ModBlocks.FLATSCREEN.get(), ModBlocks.TRANSPARENT_SCREEN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.screen.ScreenRelayBlockEntity>> SCREEN_RELAY =
            BLOCK_ENTITIES.register("screen_relay", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.screen.ScreenRelayBlockEntity::new, ModBlocks.SCREEN_RELAY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.screen.MeridianComputerBlockEntity>> MERIDIAN_COMPUTER =
            BLOCK_ENTITIES.register("meridian_computer", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.screen.MeridianComputerBlockEntity::new, ModBlocks.MERIDIAN_COMPUTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.fire.FireDetectorBlockEntity>> FIRE_DETECTOR =
            BLOCK_ENTITIES.register("fire_detector", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.fire.FireDetectorBlockEntity::new, ModBlocks.FIRE_DETECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.fire.FireSuppressorBlockEntity>> FIRE_SUPPRESSOR =
            BLOCK_ENTITIES.register("fire_suppressor", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.fire.FireSuppressorBlockEntity::new, ModBlocks.FIRE_SUPPRESSOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.pa.PaDeviceBlockEntity>> PA_DEVICE =
            BLOCK_ENTITIES.register("pa_device", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.pa.PaDeviceBlockEntity::new, ModBlocks.SPEAKER.get(), ModBlocks.MICROPHONE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.door.PressureDoorBlockEntity>> PRESSURE_DOOR =
            BLOCK_ENTITIES.register("pressure_door", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.door.PressureDoorBlockEntity::new, ModBlocks.PRESSURE_DOOR.get()).build(null));
    /** Ordinateur de bord quand Refurbished Furniture est installé (c'est alors aussi un ordinateur Refurbished). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> MERIDIAN_COMPUTER_RF = fr.wecraft.rebirth.compat.RfCompat.loaded()
            ? BLOCK_ENTITIES.register("meridian_computer_rf", () -> fr.wecraft.rebirth.compat.rf.RfImpl.computerType(ModBlocks.MERIDIAN_COMPUTER.get()))
            : null;

    private ModBlockEntities() {}

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.display.HangingDisplayBlockEntity>> HANGING_DISPLAY =
            BLOCK_ENTITIES.register("hanging_display", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.display.HangingDisplayBlockEntity::new, ModBlocks.HANGING_DISPLAY.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.weapon.SecurityGateBlockEntity>> SECURITY_GATE =
            BLOCK_ENTITIES.register("security_gate", () -> BlockEntityType.Builder.of(fr.wecraft.rebirth.weapon.SecurityGateBlockEntity::new, ModBlocks.SECURITY_GATE.get()).build(null));

    /* ================================================================ Grosse mise à jour */
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> be(String n, BlockEntityType.BlockEntitySupplier<T> f, java.util.function.Supplier<java.util.List<net.minecraft.world.level.block.Block>> blocks) {
        return BLOCK_ENTITIES.register(n, () -> BlockEntityType.Builder.of(f, blocks.get().toArray(new net.minecraft.world.level.block.Block[0])).build(null));
    }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.cameleon.CameleonBlockEntity>> CAMELEON = be("cameleon", fr.wecraft.rebirth.cameleon.CameleonBlockEntity::new, () -> java.util.List.of(fr.wecraft.rebirth.cameleon.Cameleon.blocs()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.ascenseur.BorneBlockEntity>> BORNE_PALIER = be("borne_palier", fr.wecraft.rebirth.ascenseur.BorneBlockEntity::new, () -> java.util.List.of(ModBlocks.BORNE_PALIER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.perimetre.PiquetBlockEntity>> PIQUET = be("piquet_perimetre", fr.wecraft.rebirth.perimetre.PiquetBlockEntity::new, () -> java.util.List.of(ModBlocks.PIQUET.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.window.WindowBlockEntity>> WINDOW = be("window", fr.wecraft.rebirth.window.WindowBlockEntity::new,
            () -> java.util.List.of(ModBlocks.WINDOW.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.sign.ShipSignBlockEntity>> SHIP_SIGN = be("ship_sign", fr.wecraft.rebirth.sign.ShipSignBlockEntity::new,
            () -> java.util.List.of(ModBlocks.SHIP_SIGN.get(), ModBlocks.MEMORIAL_PLAQUE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.security.SecurityReaderBlockEntity>> SECURITY_READER = be("security_reader", fr.wecraft.rebirth.security.SecurityReaderBlockEntity::new,
            () -> java.util.List.of(ModBlocks.KEYPAD.get(), ModBlocks.BIOMETRIC_READER.get(), ModBlocks.MULTI_READER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.security.SafeBlockEntity>> SAFE = be("safe", fr.wecraft.rebirth.security.SafeBlockEntity::new,
            () -> java.util.List.of(ModBlocks.SAFE.get(), ModBlocks.SAFE_BIOMETRIC.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.security.ThermiteChargeBlockEntity>> THERMITE = be("thermite_charge", fr.wecraft.rebirth.security.ThermiteChargeBlockEntity::new,
            () -> java.util.List.of(ModBlocks.THERMITE_CHARGE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.shield.ForceFieldGeneratorBlockEntity>> FORCE_FIELD_GENERATOR = be("force_field_generator", fr.wecraft.rebirth.shield.ForceFieldGeneratorBlockEntity::new, () -> java.util.List.of(ModBlocks.FORCE_FIELD_GENERATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.power.FeConverterBlockEntity>> FE_CONVERTER = be("fe_converter", fr.wecraft.rebirth.power.FeConverterBlockEntity::new, () -> java.util.List.of(ModBlocks.FE_CONVERTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.GiantPartBlockEntity>> GIANT_PART = be("giant_part", fr.wecraft.rebirth.giant.GiantPartBlockEntity::new, () -> java.util.List.of(ModBlocks.GIANT_PART.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.water.WaterPipeBlockEntity>> WATER_PIPE = be("water_pipe", fr.wecraft.rebirth.water.WaterPipeBlockEntity::new, () -> java.util.List.of(ModBlocks.WATER_PIPE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.local.AirlockPanelBlockEntity>> AIRLOCK_PANEL = be("airlock_panel", fr.wecraft.rebirth.local.AirlockPanelBlockEntity::new, () -> java.util.List.of(ModBlocks.AIRLOCK_PANEL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.bridge.HoloTableBlockEntity>> HOLO_TABLE = be("holo_table", fr.wecraft.rebirth.bridge.HoloTableBlockEntity::new, () -> java.util.List.of(ModBlocks.BRIDGE_HOLOTABLE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity>> AIRLOCK_CORE = be("airlock_core", fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity::new, () -> java.util.List.of(ModBlocks.AIRLOCK_CORE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.door.reader.CardReaderBlockEntity>> CARD_READER = be("card_reader", fr.wecraft.rebirth.door.reader.CardReaderBlockEntity::new, () -> java.util.List.of(ModBlocks.CARD_READER_UNLINKED.get(), ModBlocks.CARD_READER_MANAGED.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.local.LightSwitchBlockEntity>> LIGHT_SWITCH = be("light_switch", fr.wecraft.rebirth.local.LightSwitchBlockEntity::new, () -> java.util.List.of(ModBlocks.LIGHT_SWITCH.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.local.WorkstationBlockEntity>> WORKSTATION = be("workstation", fr.wecraft.rebirth.local.WorkstationBlockEntity::new,
            () -> ModBlocks.workstations().stream().map(d -> (net.minecraft.world.level.block.Block) d.get()).toList());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.Fusion>> FUSION_REACTOR = be("fusion_reactor", fr.wecraft.rebirth.giant.Machines.Fusion::new, () -> java.util.List.of(ModBlocks.FUSION_REACTOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.FuelCell>> FUEL_CELL = be("fuel_cell", fr.wecraft.rebirth.giant.Machines.FuelCell::new, () -> java.util.List.of(ModBlocks.FUEL_CELL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.Battery>> BATTERY_BANK = be("battery_bank", fr.wecraft.rebirth.giant.Machines.Battery::new, () -> java.util.List.of(ModBlocks.BATTERY_BANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.Electrolyzer>> INDUSTRIAL_ELECTROLYZER = be("industrial_electrolyzer", fr.wecraft.rebirth.giant.Machines.Electrolyzer::new, () -> java.util.List.of(ModBlocks.INDUSTRIAL_ELECTROLYZER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.Recycler>> ATMO_RECYCLER = be("atmo_recycler", fr.wecraft.rebirth.giant.Machines.Recycler::new, () -> java.util.List.of(ModBlocks.ATMO_RECYCLER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.Hvac>> HVAC = be("hvac", fr.wecraft.rebirth.giant.Machines.Hvac::new, () -> java.util.List.of(ModBlocks.HVAC.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Machines.WaterTank>> WATER_TANK = be("water_tank", fr.wecraft.rebirth.giant.Machines.WaterTank::new, () -> java.util.List.of(ModBlocks.WATER_TANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Cuves.Gaz>> CUVE_GAZ = be("cuve_gaz", fr.wecraft.rebirth.giant.Cuves.Gaz::new, () -> java.util.List.of(ModBlocks.CUVE_GAZ.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Cuves.Cryo>> CUVE_CRYO = be("cuve_cryo", fr.wecraft.rebirth.giant.Cuves.Cryo::new, () -> java.util.List.of(ModBlocks.CUVE_CRYO.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Cuves.Noire>> CUVE_NOIRE = be("cuve_noire", fr.wecraft.rebirth.giant.Cuves.Noire::new, () -> java.util.List.of(ModBlocks.CUVE_NOIRE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Cuves.Ergol>> CATALYSEUR_ERGOL = be("catalyseur_ergol", fr.wecraft.rebirth.giant.Cuves.Ergol::new, () -> java.util.List.of(ModBlocks.CATALYSEUR_ERGOL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Cuves.Bouclier>> PROJECTEUR_BOUCLIER = be("projecteur_bouclier", fr.wecraft.rebirth.giant.Cuves.Bouclier::new, () -> java.util.List.of(ModBlocks.PROJECTEUR_BOUCLIER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.JumpDrive>> JUMP_DRIVE = be("jump_drive", fr.wecraft.rebirth.giant.JumpDrive::new, () -> java.util.List.of(ModBlocks.JUMP_DRIVE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.AntimatterSynth>> ANTIMATTER_SYNTH = be("antimatter_synth", fr.wecraft.rebirth.giant.AntimatterSynth::new, () -> java.util.List.of(ModBlocks.ANTIMATTER_SYNTH.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Nitrogen.Compactor>> WASTE_COMPACTOR = be("waste_compactor", fr.wecraft.rebirth.giant.Nitrogen.Compactor::new, () -> java.util.List.of(ModBlocks.WASTE_COMPACTOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Nitrogen.Digester>> BIOMASS_TANK = be("biomass_tank", fr.wecraft.rebirth.giant.Nitrogen.Digester::new, () -> java.util.List.of(ModBlocks.BIOMASS_TANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Nitrogen.Cracker>> AMMONIA_CRACKER = be("ammonia_cracker", fr.wecraft.rebirth.giant.Nitrogen.Cracker::new, () -> java.util.List.of(ModBlocks.AMMONIA_CRACKER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Cuves.Antenne>> ANTENNE_RELAIS = be("antenne_relais", fr.wecraft.rebirth.giant.Cuves.Antenne::new, () -> java.util.List.of(ModBlocks.ANTENNE_RELAIS.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.nav.DistressBeacon>> DISTRESS_BEACON = be("distress_beacon", fr.wecraft.rebirth.nav.DistressBeacon::new, () -> java.util.List.of(ModBlocks.DISTRESS_BEACON.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.atlas.AtlasCore>> ATLAS_CORE = be("atlas_core", fr.wecraft.rebirth.atlas.AtlasCore::new, () -> java.util.List.of(ModBlocks.ATLAS_CORE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.parcel.RelayPoint>> RELAY_POINT = be("relay_point", fr.wecraft.rebirth.parcel.RelayPoint::new,
            () -> java.util.List.of(ModBlocks.MERIDIAN_LOCKER.get(), ModBlocks.MERIDIAN_RELAY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.monde.Analyseur>> ANALYSEUR_TERRAIN = be("analyseur_terrain", fr.wecraft.rebirth.monde.Analyseur::new, () -> java.util.List.of(ModBlocks.ANALYSEUR_TERRAIN.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.monde.Colonie>> COEUR_COLONIE = be("coeur_colonie", fr.wecraft.rebirth.monde.Colonie::new, () -> java.util.List.of(ModBlocks.COEUR_COLONIE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Accessoires.Interrupteur>> INTERRUPTEUR_LAME = be("interrupteur_lame", fr.wecraft.rebirth.giant.Accessoires.Interrupteur::new, () -> java.util.List.of(ModBlocks.INTERRUPTEUR_LAME.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Accessoires.Bobine>> BOBINE_TESLA = be("bobine_tesla", fr.wecraft.rebirth.giant.Accessoires.Bobine::new, () -> java.util.List.of(ModBlocks.BOBINE_TESLA.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Accessoires.Armoire>> ARMOIRE_ELECTRIQUE = be("armoire_electrique", fr.wecraft.rebirth.giant.Accessoires.Armoire::new, () -> java.util.List.of(ModBlocks.ARMOIRE_ELECTRIQUE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Accessoires.Baie>> BAIE_MEMOIRE = be("baie_memoire", fr.wecraft.rebirth.giant.Accessoires.Baie::new, () -> java.util.List.of(ModBlocks.BAIE_MEMOIRE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Accessoires.Soufflerie>> VENTILATEUR_GEANT = be("ventilateur_geant", fr.wecraft.rebirth.giant.Accessoires.Soufflerie::new, () -> java.util.List.of(ModBlocks.VENTILATEUR_GEANT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.Accessoires.Couronne>> COURONNE_ATLAS = be("couronne_atlas", fr.wecraft.rebirth.giant.Accessoires.Couronne::new, () -> java.util.List.of(ModBlocks.COURONNE_ATLAS.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.giant.GravityCore>> GRAVITY_CORE = be("gravity_core", fr.wecraft.rebirth.giant.GravityCore::new, () -> java.util.List.of(ModBlocks.GRAVITY_CORE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.climate.ClimateBlockEntity>> CLIMATE = be("climate", fr.wecraft.rebirth.climate.ClimateBlockEntity::new, () -> java.util.List.of(ModBlocks.HEATER.get(), ModBlocks.COOLER.get()));
    /** Pièces mobiles des blocs sans données. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.block.VivantBlockEntity>> VIVANT = be("vivant", fr.wecraft.rebirth.block.VivantBlockEntity::new,
            () -> java.util.List.of(ModBlocks.ANTIMATTER_TANK.get(), ModBlocks.HELM.get(), ModBlocks.BRIDGE_NAVIGATION.get(), ModBlocks.BRIDGE_ENGINES.get(), ModBlocks.BRIDGE_SENSORS.get(), ModBlocks.BRIDGE_COMMS.get(), ModBlocks.BRIDGE_TACTICAL.get(),
                    ModBlocks.MICROSCOPE.get(), ModBlocks.BLOOD_ANALYZER.get(), ModBlocks.PHARMA_SYNTHESIZER.get(), ModBlocks.INCUBATOR.get(), ModBlocks.ASSAY_BENCH.get()));
    /** Machines à écran vivant. */
    public static java.util.List<DeferredHolder<BlockEntityType<?>, ? extends BlockEntityType<? extends fr.wecraft.rebirth.giant.GiantCoreBlockEntity>>> cadrans() { return java.util.List.of(CUVE_GAZ, CUVE_CRYO, CUVE_NOIRE, CATALYSEUR_ERGOL, PROJECTEUR_BOUCLIER, ANTENNE_RELAIS); }
    /** Types des cœurs de machines géantes (pour le rendu). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fr.wecraft.rebirth.deco.Grands.Decor>> GRAND_DECO = be("grand_deco", fr.wecraft.rebirth.deco.Grands.Decor::new, fr.wecraft.rebirth.deco.Grands::blocs);
    public static java.util.List<DeferredHolder<BlockEntityType<?>, ? extends BlockEntityType<? extends fr.wecraft.rebirth.giant.GiantCoreBlockEntity>>> giants() {
        return java.util.List.of(RELAY_POINT, DISTRESS_BEACON, FUSION_REACTOR, FUEL_CELL, BATTERY_BANK, INDUSTRIAL_ELECTROLYZER, ATMO_RECYCLER, HVAC, WATER_TANK, JUMP_DRIVE, ANTIMATTER_SYNTH, WASTE_COMPACTOR, BIOMASS_TANK, AMMONIA_CRACKER, GRAVITY_CORE, COEUR_COLONIE,
                GRAND_DECO, INTERRUPTEUR_LAME, ARMOIRE_ELECTRIQUE, BAIE_MEMOIRE, VENTILATEUR_GEANT, COURONNE_ATLAS);
    }
}
