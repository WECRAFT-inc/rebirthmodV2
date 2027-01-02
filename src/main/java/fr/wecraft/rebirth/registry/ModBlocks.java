package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.block.CryoTankBlock;
import fr.wecraft.rebirth.block.DepressurizerBlock;
import fr.wecraft.rebirth.block.DirectionalPipeBlock;
import fr.wecraft.rebirth.block.GasMachineBlock;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.block.GasTankBlock;
import fr.wecraft.rebirth.block.VentBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RebirthMod.MODID);

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5f, 6.0f)
                .sound(SoundType.METAL)
                .noOcclusion()          // modèles non pleins : sinon le sol dessous n'est pas dessiné (« trou » vers le vide)
                .requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties pipe() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(1.5f, 6.0f)
                .sound(SoundType.COPPER)
                .noOcclusion()
                .requiresCorrectToolForDrops();
    }

    /** Bouche de ventilation : ancre d'un compartiment scellé (face avant dans la pièce, arrière vers les tuyaux). */
    public static final DeferredBlock<VentBlock> VENT = BLOCKS.register("vent", () -> new VentBlock(machine()));
    /** Grille de transfert : relie une pièce sans bouche à la pièce voisine (couloir) à travers la paroi. */
    public static final DeferredBlock<VentBlock> TRANSFER_GRILLE = BLOCKS.register("transfer_grille", () -> new VentBlock(machine()));
    /** Filtreur à CO₂ (ancien « épurateur ») : capte le CO₂ et le renvoie vers le séparateur. */

    // --- Circuit des gaz ---
    public static final DeferredBlock<GasPipeBlock> GAS_PIPE = BLOCKS.register("gas_pipe", () -> new GasPipeBlock(pipe()));
    public static final DeferredBlock<fr.wecraft.rebirth.block.AirDuctBlock> AIR_DUCT = BLOCKS.register("air_duct", () -> new fr.wecraft.rebirth.block.AirDuctBlock(pipe()));
    public static final DeferredBlock<DirectionalPipeBlock> DIRECTIONAL_PIPE = BLOCKS.register("directional_pipe", () -> new DirectionalPipeBlock(pipe()));
    public static final DeferredBlock<DepressurizerBlock> DEPRESSURIZER = BLOCKS.register("depressurizer", () -> new DepressurizerBlock(machine()));
    public static final DeferredBlock<GasTankBlock> GAS_TANK = BLOCKS.register("gas_tank", () -> new GasTankBlock(machine()));
    public static final DeferredBlock<CryoTankBlock> CRYO_TANK = BLOCKS.register("cryo_tank", () -> new CryoTankBlock(machine()));
    public static final DeferredBlock<GasMachineBlock> COMPRESSOR = BLOCKS.register("compressor",
            () -> new GasMachineBlock(machine(), ModBlockEntities.COMPRESSOR));
    public static final DeferredBlock<GasMachineBlock> CONDENSER = BLOCKS.register("condenser",
            () -> new GasMachineBlock(machine(), ModBlockEntities.CONDENSER));
    public static final DeferredBlock<GasMachineBlock> BOTTLER = BLOCKS.register("bottler",
            () -> new GasMachineBlock(machine(), ModBlockEntities.BOTTLER));
    public static final DeferredBlock<GasMachineBlock> ERGOL_CATALYST = BLOCKS.register("ergol_catalyst",
            () -> new GasMachineBlock(machine(), ModBlockEntities.ERGOL_CATALYST));
    public static final DeferredBlock<GasMachineBlock> LIFEPACK_COMPRESSOR = BLOCKS.register("lifepack_compressor",
            () -> new GasMachineBlock(machine(), ModBlockEntities.LIFEPACK_COMPRESSOR));

    /** Centrifugeuse à particules : nettoie les cartouches encrassées et récupère le carbone. */
    public static final DeferredBlock<GasMachineBlock> CENTRIFUGE = BLOCKS.register("centrifuge",
            () -> new GasMachineBlock(machine(), ModBlockEntities.CENTRIFUGE));

    /** Ascenseur : borne de palier. */
    public static final DeferredBlock<fr.wecraft.rebirth.ascenseur.BorneBlock> BORNE_PALIER = BLOCKS.register("borne_palier", () -> new fr.wecraft.rebirth.ascenseur.BorneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2f, 12f).sound(SoundType.NETHERITE_BLOCK).noOcclusion().noCollission().lightLevel(s -> 4)));
    /** Piquet de périmètre de sécurité, et les cases invisibles de sa barrière. */
    public static final DeferredBlock<fr.wecraft.rebirth.perimetre.PiquetBlock> PIQUET = BLOCKS.register("piquet_perimetre", () -> new fr.wecraft.rebirth.perimetre.PiquetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 40f).sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(s -> s.getValue(fr.wecraft.rebirth.perimetre.PiquetBlock.ACTIF) ? 9 : 0)));
    public static final DeferredBlock<fr.wecraft.rebirth.perimetre.ChampBlock> CHAMP_PERIMETRE = BLOCKS.register("champ_perimetre", () -> new fr.wecraft.rebirth.perimetre.ChampBlock(BlockBehaviour.Properties.of().strength(-1f, 3600000f).noLootTable().noOcclusion().dynamicShape().randomTicks().noTerrainParticles().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, t) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    /** Poignée SAFELINE : point d'attache des câbles de sécurité. */
    public static final DeferredBlock<fr.wecraft.rebirth.block.SafelineAnchorBlock> SAFELINE_ANCHOR = BLOCKS.register("safeline_anchor",
            () -> new fr.wecraft.rebirth.block.SafelineAnchorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(2.0f, 6.0f).sound(SoundType.CHAIN).noOcclusion().requiresCorrectToolForDrops()));

    /** Cuve à matière noire pressurisée : carburant des sauts. */
    public static final DeferredBlock<fr.wecraft.rebirth.block.AntimatterTankBlock> ANTIMATTER_TANK = BLOCKS.register("antimatter_tank",
            () -> new fr.wecraft.rebirth.block.AntimatterTankBlock(machine().lightLevel(s -> 7)));
    /** Liaison com : balise de suivi des navettes (sans alimentation). */
    public static final DeferredBlock<fr.wecraft.rebirth.block.ComLinkBlock> COMLINK = BLOCKS.register("comlink",
            () -> new fr.wecraft.rebirth.block.ComLinkBlock(machine().noOcclusion().lightLevel(s -> 4)));

    /* ----- Écrans Meridian ----- */
    private static BlockBehaviour.Properties screenProps() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5f, 4.0f).sound(SoundType.METAL)
                .noOcclusion().lightLevel(s -> 3).isViewBlocking((s, l, p) -> false);
    }
    public static final DeferredBlock<fr.wecraft.rebirth.screen.ScreenBlock> SCREEN = BLOCKS.register("screen",
            () -> new fr.wecraft.rebirth.screen.ScreenBlock(fr.wecraft.rebirth.screen.ScreenBlock.Kind.SCREEN, screenProps()));
    public static final DeferredBlock<fr.wecraft.rebirth.screen.ScreenBlock> FLATSCREEN = BLOCKS.register("flatscreen",
            () -> new fr.wecraft.rebirth.screen.ScreenBlock(fr.wecraft.rebirth.screen.ScreenBlock.Kind.FLAT, screenProps()));
    public static final DeferredBlock<fr.wecraft.rebirth.screen.ScreenBlock> TRANSPARENT_SCREEN = BLOCKS.register("transparentscreen",
            () -> new fr.wecraft.rebirth.screen.ScreenBlock(fr.wecraft.rebirth.screen.ScreenBlock.Kind.TRANSPARENT, screenProps().sound(SoundType.GLASS)));
    public static final DeferredBlock<fr.wecraft.rebirth.screen.ScreenRelayBlock> SCREEN_RELAY = BLOCKS.register("screen_relay",
            () -> new fr.wecraft.rebirth.screen.ScreenRelayBlock(machine()));
    public static final DeferredBlock<fr.wecraft.rebirth.screen.MeridianComputerBlock> MERIDIAN_COMPUTER = BLOCKS.register("meridian_computer",
            () -> new fr.wecraft.rebirth.screen.MeridianComputerBlock(machine().noOcclusion().lightLevel(s -> 5)));

    /* ----- Diffusion ----- */
    public static final DeferredBlock<fr.wecraft.rebirth.pa.PaDeviceBlock> SPEAKER = BLOCKS.register("speaker",
            () -> new fr.wecraft.rebirth.pa.PaDeviceBlock(true, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 4.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<fr.wecraft.rebirth.pa.PaDeviceBlock> MICROPHONE = BLOCKS.register("microphone",
            () -> new fr.wecraft.rebirth.pa.PaDeviceBlock(false, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 4.0f).sound(SoundType.METAL).noOcclusion()));

    /* ----- Portes pressurisées ----- */
    public static final DeferredBlock<fr.wecraft.rebirth.door.PressureDoorBlock> PRESSURE_DOOR = BLOCKS.register("pressure_door",
            () -> new fr.wecraft.rebirth.door.PressureDoorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(25f, 1200f)
                    .sound(SoundType.NETHERITE_BLOCK).noOcclusion().requiresCorrectToolForDrops().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));

    /* ---------------- Incendie */
    public static final DeferredBlock<fr.wecraft.rebirth.fire.ShipFireBlock> SHIP_FIRE = BLOCKS.register("ship_fire",
            () -> new fr.wecraft.rebirth.fire.ShipFireBlock(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).noCollission()
                    .strength(-1.0f, 3600000f).lightLevel(s -> 15).sound(SoundType.WOOL).noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).noOcclusion()));
    public static final DeferredBlock<fr.wecraft.rebirth.fire.FireDeviceBlock> FIRE_DETECTOR = BLOCKS.register("fire_detector",
            () -> new fr.wecraft.rebirth.fire.FireDeviceBlock(true, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f, 3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<fr.wecraft.rebirth.fire.FireDeviceBlock> FIRE_SUPPRESSOR = BLOCKS.register("fire_suppressor",
            () -> new fr.wecraft.rebirth.fire.FireDeviceBlock(false, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 6.0f).sound(SoundType.METAL).noOcclusion()));

    private ModBlocks() {}

    public static final DeferredBlock<fr.wecraft.rebirth.display.HangingDisplayBlock> HANGING_DISPLAY = BLOCKS.register("hanging_display",
            () -> new fr.wecraft.rebirth.display.HangingDisplayBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.8f).sound(SoundType.METAL).noOcclusion()));

    public static final DeferredBlock<fr.wecraft.rebirth.weapon.SecurityGateBlock> SECURITY_GATE = BLOCKS.register("security_gate",
            () -> new fr.wecraft.rebirth.weapon.SecurityGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.METAL)
                    .noOcclusion().lightLevel(s -> s.getValue(fr.wecraft.rebirth.weapon.SecurityGateBlock.ALERT) ? 7 : 2)));

    /* ================================================================ Grosse mise à jour : énergie, machines, décor de labo */
    private static BlockBehaviour.Properties giant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(8f, 1200f).sound(SoundType.NETHERITE_BLOCK).noOcclusion()
                .requiresCorrectToolForDrops().isViewBlocking((s, l, p) -> false).lightLevel(s -> 6);
    }
    private static BlockBehaviour.Properties device() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 6f).sound(SoundType.METAL).noOcclusion();
    }
    /** Fenêtres étanches multi-cases (vitre teintée, rideau intégré). */
    public static final DeferredBlock<fr.wecraft.rebirth.window.WindowBlock> WINDOW = BLOCKS.register("window",
            () -> new fr.wecraft.rebirth.window.WindowBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(4f, 20f).sound(SoundType.GLASS).noOcclusion()
                    .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    /** Postes informatiques multi-blocs (bureaux et écrans repris de NTM Doors). */
    public static final DeferredBlock<fr.wecraft.rebirth.screen.ComputerDeskBlock> COMPUTER_DESK = BLOCKS.register("computer_desk",
            () -> new fr.wecraft.rebirth.screen.ComputerDeskBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(2f, 6f).sound(SoundType.WOOD).noOcclusion().noLootTable()));
    // Signalétique : panneaux de bord, plaques mémorielles
    public static final DeferredBlock<fr.wecraft.rebirth.sign.ShipSignBlock> SHIP_SIGN = BLOCKS.register("ship_sign",
            () -> new fr.wecraft.rebirth.sign.ShipSignBlock(device().noCollission().strength(1.5f, 6f), fr.wecraft.rebirth.sign.SignData.Kind.DIRECTION));
    public static final DeferredBlock<fr.wecraft.rebirth.sign.ShipSignBlock> MEMORIAL_PLAQUE = BLOCKS.register("memorial_plaque",
            () -> new fr.wecraft.rebirth.sign.ShipSignBlock(device().noCollission().strength(2f, 12f), fr.wecraft.rebirth.sign.SignData.Kind.MEMORIAL));
    // Sécurité : lecteurs électroniques, coffres-forts, thermite
    public static final DeferredBlock<fr.wecraft.rebirth.security.SecurityReaderBlock> KEYPAD = BLOCKS.register("keypad",
            () -> new fr.wecraft.rebirth.security.SecurityReaderBlock(device().noCollission().strength(3f, 1200f), fr.wecraft.rebirth.security.SecurityReaderBlock.Kind.KEYPAD));
    public static final DeferredBlock<fr.wecraft.rebirth.security.SecurityReaderBlock> BIOMETRIC_READER = BLOCKS.register("biometric_reader",
            () -> new fr.wecraft.rebirth.security.SecurityReaderBlock(device().noCollission().strength(3f, 1200f), fr.wecraft.rebirth.security.SecurityReaderBlock.Kind.BIOMETRIC));
    public static final DeferredBlock<fr.wecraft.rebirth.security.SecurityReaderBlock> MULTI_READER = BLOCKS.register("multi_reader",
            () -> new fr.wecraft.rebirth.security.SecurityReaderBlock(device().noCollission().strength(3f, 1200f), fr.wecraft.rebirth.security.SecurityReaderBlock.Kind.MULTI));
    public static final DeferredBlock<fr.wecraft.rebirth.security.SafeBlock> SAFE = BLOCKS.register("safe",
            () -> new fr.wecraft.rebirth.security.SafeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(25f, 1200f).sound(SoundType.NETHERITE_BLOCK).noOcclusion().requiresCorrectToolForDrops(), false));
    public static final DeferredBlock<fr.wecraft.rebirth.security.SafeBlock> SAFE_BIOMETRIC = BLOCKS.register("safe_biometric",
            () -> new fr.wecraft.rebirth.security.SafeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(25f, 1200f).sound(SoundType.NETHERITE_BLOCK).noOcclusion().requiresCorrectToolForDrops(), true));
    public static final DeferredBlock<fr.wecraft.rebirth.security.ThermiteChargeBlock> THERMITE_CHARGE = BLOCKS.register("thermite_charge",
            () -> new fr.wecraft.rebirth.security.ThermiteChargeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.5f).noCollission().noOcclusion().lightLevel(s -> 12)));
    public static final DeferredBlock<fr.wecraft.rebirth.chip.ShipLightBlock> SHIP_LIGHT = BLOCKS.register("ship_light",
            () -> new fr.wecraft.rebirth.chip.ShipLightBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f, 4f).sound(SoundType.GLASS).noOcclusion()
                    .lightLevel(s -> s.getValue(fr.wecraft.rebirth.chip.ShipLightBlock.AMBIANCE).light)));
    public static final DeferredBlock<fr.wecraft.rebirth.camera.CameraBlock> CAMERA = BLOCKS.register("camera",
            () -> new fr.wecraft.rebirth.camera.CameraBlock(machine().strength(2f, 6f)));
    public static final DeferredBlock<fr.wecraft.rebirth.coroner.AutopsyTableBlock> AUTOPSY_TABLE = BLOCKS.register("autopsy_table",
            () -> new fr.wecraft.rebirth.coroner.AutopsyTableBlock(machine()));
    public static final DeferredBlock<fr.wecraft.rebirth.coroner.MorgueBlock> MORGUE = BLOCKS.register("morgue",
            () -> new fr.wecraft.rebirth.coroner.MorgueBlock(machine().strength(3f, 6f)));
    public static final DeferredBlock<fr.wecraft.rebirth.power.ToolkitBlock> TOOLKIT = BLOCKS.register("toolkit",
            () -> new fr.wecraft.rebirth.power.ToolkitBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<fr.wecraft.rebirth.power.PowerPanelBlock> POWER_PANEL = BLOCKS.register("power_panel",
            () -> new fr.wecraft.rebirth.power.PowerPanelBlock(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.power.PowerPanelBlock.STATE) == 0 ? 4 : 1)));
    public static final DeferredBlock<fr.wecraft.rebirth.power.DeckMeterBlock> DECK_METER = BLOCKS.register("deck_meter",
            () -> new fr.wecraft.rebirth.power.DeckMeterBlock(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.power.PowerPanelBlock.STATE) == 0 ? 5 : 1)));
    public static final DeferredBlock<fr.wecraft.rebirth.shield.ForceFieldGeneratorBlock> FORCE_FIELD_GENERATOR = BLOCKS.register("force_field_generator", () -> new fr.wecraft.rebirth.shield.ForceFieldGeneratorBlock(machine().lightLevel(s -> s.getValue(fr.wecraft.rebirth.shield.ForceFieldGeneratorBlock.ACTIVE) ? 10 : 2)));
    public static final DeferredBlock<fr.wecraft.rebirth.power.FeConverterBlock> FE_CONVERTER = BLOCKS.register("fe_converter", () -> new fr.wecraft.rebirth.power.FeConverterBlock(machine()));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantPartBlock> GIANT_PART = BLOCKS.register("giant_part",
            () -> new fr.wecraft.rebirth.giant.GiantPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(8f, 1200f).sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion().dynamicShape().noLootTable().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).lightLevel(s -> 0)));
    public static final DeferredBlock<fr.wecraft.rebirth.water.WaterPipeBlock> WATER_PIPE = BLOCKS.register("water_pipe", () -> new fr.wecraft.rebirth.water.WaterPipeBlock(pipe()));
    public static final DeferredBlock<net.minecraft.world.level.block.DropExperienceBlock> EXOTITE_ORE = BLOCKS.register("exotite_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(3, 7),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(6f, 9f).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(s -> 5)));
    public static final DeferredBlock<fr.wecraft.rebirth.door.reader.CardReaderBlock> CARD_READER_UNLINKED = BLOCKS.register("card_reader_unlinked", () -> new fr.wecraft.rebirth.door.reader.CardReaderBlock(device().noCollission(), false));
    public static final DeferredBlock<fr.wecraft.rebirth.door.reader.CardReaderBlock> CARD_READER_MANAGED = BLOCKS.register("card_reader_managed", () -> new fr.wecraft.rebirth.door.reader.CardReaderBlock(device().noCollission(), true));
    public static final DeferredBlock<fr.wecraft.rebirth.local.LightSwitchBlock> LIGHT_SWITCH = BLOCKS.register("light_switch", () -> new fr.wecraft.rebirth.local.LightSwitchBlock(device().noCollission()));
    public static final DeferredBlock<fr.wecraft.rebirth.local.ExteriorShutterBlock> EXTERIOR_SHUTTER = BLOCKS.register("exterior_shutter", () -> new fr.wecraft.rebirth.local.ExteriorShutterBlock(machine().noOcclusion()));
    public static final DeferredBlock<fr.wecraft.rebirth.local.AirlockPanelBlock> AIRLOCK_PANEL = BLOCKS.register("airlock_panel", () -> new fr.wecraft.rebirth.local.AirlockPanelBlock(device().lightLevel(s -> 3)));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_INGENIEUR = BLOCKS.register("workstation_ingenieur", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "ingenieur"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_MEDECIN = BLOCKS.register("workstation_medecin", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "medecin"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_PILOTE = BLOCKS.register("workstation_pilote", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "pilote"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_SECURITE = BLOCKS.register("workstation_securite", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "securite"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_CHERCHEUR = BLOCKS.register("workstation_chercheur", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "chercheur"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_COMMANDEMENT = BLOCKS.register("workstation_commandement", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "commandement"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_LOGISTIQUE = BLOCKS.register("workstation_logistique", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "logistique"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_COMMUNICATIONS = BLOCKS.register("workstation_communications", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "communications"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_AGRONOME = BLOCKS.register("workstation_agronome", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "agronome"));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_INGENIEUR_CONSOLE = BLOCKS.register("workstation_ingenieur_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "ingenieur", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_INGENIEUR_WALL = BLOCKS.register("workstation_ingenieur_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "ingenieur", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_MEDECIN_CONSOLE = BLOCKS.register("workstation_medecin_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "medecin", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_MEDECIN_WALL = BLOCKS.register("workstation_medecin_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "medecin", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_PILOTE_CONSOLE = BLOCKS.register("workstation_pilote_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "pilote", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_PILOTE_WALL = BLOCKS.register("workstation_pilote_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "pilote", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_SECURITE_CONSOLE = BLOCKS.register("workstation_securite_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "securite", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_SECURITE_WALL = BLOCKS.register("workstation_securite_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "securite", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_CHERCHEUR_CONSOLE = BLOCKS.register("workstation_chercheur_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "chercheur", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_CHERCHEUR_WALL = BLOCKS.register("workstation_chercheur_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "chercheur", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_COMMANDEMENT_CONSOLE = BLOCKS.register("workstation_commandement_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "commandement", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_COMMANDEMENT_WALL = BLOCKS.register("workstation_commandement_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "commandement", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_LOGISTIQUE_CONSOLE = BLOCKS.register("workstation_logistique_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "logistique", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_LOGISTIQUE_WALL = BLOCKS.register("workstation_logistique_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "logistique", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_COMMUNICATIONS_CONSOLE = BLOCKS.register("workstation_communications_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "communications", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_COMMUNICATIONS_WALL = BLOCKS.register("workstation_communications_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "communications", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_AGRONOME_CONSOLE = BLOCKS.register("workstation_agronome_console", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "agronome", fr.wecraft.rebirth.local.WorkstationBlock.Style.CONSOLE));
    public static final DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock> WORKSTATION_AGRONOME_WALL = BLOCKS.register("workstation_agronome_wall", () -> new fr.wecraft.rebirth.local.WorkstationBlock(device().lightLevel(s -> 5), "agronome", fr.wecraft.rebirth.local.WorkstationBlock.Style.WALL));
    public static java.util.List<DeferredBlock<fr.wecraft.rebirth.local.WorkstationBlock>> workstations() {
        return java.util.List.of(WORKSTATION_INGENIEUR, WORKSTATION_INGENIEUR_CONSOLE, WORKSTATION_INGENIEUR_WALL, WORKSTATION_MEDECIN, WORKSTATION_MEDECIN_CONSOLE, WORKSTATION_MEDECIN_WALL, WORKSTATION_PILOTE, WORKSTATION_PILOTE_CONSOLE, WORKSTATION_PILOTE_WALL, WORKSTATION_SECURITE, WORKSTATION_SECURITE_CONSOLE, WORKSTATION_SECURITE_WALL, WORKSTATION_CHERCHEUR, WORKSTATION_CHERCHEUR_CONSOLE, WORKSTATION_CHERCHEUR_WALL, WORKSTATION_COMMANDEMENT, WORKSTATION_COMMANDEMENT_CONSOLE, WORKSTATION_COMMANDEMENT_WALL, WORKSTATION_LOGISTIQUE, WORKSTATION_LOGISTIQUE_CONSOLE, WORKSTATION_LOGISTIQUE_WALL, WORKSTATION_COMMUNICATIONS, WORKSTATION_COMMUNICATIONS_CONSOLE, WORKSTATION_COMMUNICATIONS_WALL, WORKSTATION_AGRONOME, WORKSTATION_AGRONOME_CONSOLE, WORKSTATION_AGRONOME_WALL);
    }
    public static final DeferredBlock<fr.wecraft.rebirth.deco.AppareilLabo> MICROSCOPE = BLOCKS.register("microscope", () -> new fr.wecraft.rebirth.deco.AppareilLabo(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.deco.AppareilLabo.LIT) ? 7 : 2), fr.wecraft.rebirth.deco.AppareilLabo.Kind.MICROSCOPE));
    public static final DeferredBlock<fr.wecraft.rebirth.deco.AppareilLabo> BLOOD_ANALYZER = BLOCKS.register("blood_analyzer", () -> new fr.wecraft.rebirth.deco.AppareilLabo(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.deco.AppareilLabo.LIT) ? 7 : 2), fr.wecraft.rebirth.deco.AppareilLabo.Kind.ANALYZER));
    public static final DeferredBlock<fr.wecraft.rebirth.deco.AppareilLabo> PHARMA_SYNTHESIZER = BLOCKS.register("pharma_synthesizer", () -> new fr.wecraft.rebirth.deco.AppareilLabo(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.deco.AppareilLabo.LIT) ? 7 : 2), fr.wecraft.rebirth.deco.AppareilLabo.Kind.SYNTHESIZER));
    public static final DeferredBlock<fr.wecraft.rebirth.deco.AppareilLabo> INCUBATOR = BLOCKS.register("incubator", () -> new fr.wecraft.rebirth.deco.AppareilLabo(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.deco.AppareilLabo.LIT) ? 7 : 2), fr.wecraft.rebirth.deco.AppareilLabo.Kind.INCUBATOR));
    public static final DeferredBlock<fr.wecraft.rebirth.deco.AppareilLabo> ASSAY_BENCH = BLOCKS.register("assay_bench", () -> new fr.wecraft.rebirth.deco.AppareilLabo(device().lightLevel(s -> s.getValue(fr.wecraft.rebirth.deco.AppareilLabo.LIT) ? 7 : 2), fr.wecraft.rebirth.deco.AppareilLabo.Kind.BENCH));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> FUSION_REACTOR = BLOCKS.register("fusion_reactor",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.FUSION, () -> ModBlockEntities.FUSION_REACTOR.get(), fr.wecraft.rebirth.giant.Machines.Fusion::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> FUEL_CELL = BLOCKS.register("fuel_cell",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.FUEL_CELL, () -> ModBlockEntities.FUEL_CELL.get(), fr.wecraft.rebirth.giant.Machines.FuelCell::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> BATTERY_BANK = BLOCKS.register("battery_bank",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.BATTERY, () -> ModBlockEntities.BATTERY_BANK.get(), fr.wecraft.rebirth.giant.Machines.Battery::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> INDUSTRIAL_ELECTROLYZER = BLOCKS.register("industrial_electrolyzer",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.ELECTROLYZER, () -> ModBlockEntities.INDUSTRIAL_ELECTROLYZER.get(), fr.wecraft.rebirth.giant.Machines.Electrolyzer::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> ATMO_RECYCLER = BLOCKS.register("atmo_recycler",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.RECYCLER, () -> ModBlockEntities.ATMO_RECYCLER.get(), fr.wecraft.rebirth.giant.Machines.Recycler::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> HVAC = BLOCKS.register("hvac",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.HVAC, () -> ModBlockEntities.HVAC.get(), fr.wecraft.rebirth.giant.Machines.Hvac::new));
    /** Autrefois un bloc chacun : cuves, catalyseur et bouclier en vraie grandeur. */
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> CUVE_GAZ = BLOCKS.register("cuve_gaz",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Cuves.GAZ, () -> ModBlockEntities.CUVE_GAZ.get(), fr.wecraft.rebirth.giant.Cuves.Gaz::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> CUVE_CRYO = BLOCKS.register("cuve_cryo",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Cuves.CRYO, () -> ModBlockEntities.CUVE_CRYO.get(), fr.wecraft.rebirth.giant.Cuves.Cryo::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> CUVE_NOIRE = BLOCKS.register("cuve_noire",
            () -> new fr.wecraft.rebirth.giant.Cuves.NoireBlock(giant()));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> CATALYSEUR_ERGOL = BLOCKS.register("catalyseur_ergol",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Cuves.ERGOL, () -> ModBlockEntities.CATALYSEUR_ERGOL.get(), fr.wecraft.rebirth.giant.Cuves.Ergol::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> PROJECTEUR_BOUCLIER = BLOCKS.register("projecteur_bouclier",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Cuves.BOUCLIER, () -> ModBlockEntities.PROJECTEUR_BOUCLIER.get(), fr.wecraft.rebirth.giant.Cuves.Bouclier::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> WATER_TANK = BLOCKS.register("water_tank",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Machines.WATER_TANK, () -> ModBlockEntities.WATER_TANK.get(), fr.wecraft.rebirth.giant.Machines.WaterTank::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> JUMP_DRIVE = BLOCKS.register("jump_drive",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.JumpDrive.SPEC, () -> ModBlockEntities.JUMP_DRIVE.get(), fr.wecraft.rebirth.giant.JumpDrive::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> WASTE_COMPACTOR = BLOCKS.register("waste_compactor",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Nitrogen.COMPACTOR, () -> ModBlockEntities.WASTE_COMPACTOR.get(), fr.wecraft.rebirth.giant.Nitrogen.Compactor::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> BIOMASS_TANK = BLOCKS.register("biomass_tank",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Nitrogen.DIGESTER, () -> ModBlockEntities.BIOMASS_TANK.get(), fr.wecraft.rebirth.giant.Nitrogen.Digester::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> AMMONIA_CRACKER = BLOCKS.register("ammonia_cracker",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Nitrogen.CRACKER, () -> ModBlockEntities.AMMONIA_CRACKER.get(), fr.wecraft.rebirth.giant.Nitrogen.Cracker::new));
    /** Déchets organiques compactés (produits par le compacteur, digérés par la cuve à biomasse). */
    /** Plaque soudée sur un trou de coque (posée à la trousse à outils). */
    public static final DeferredBlock<Block> HULL_PATCH = BLOCKS.register("hull_patch", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5f, 9f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> BIOWASTE = BLOCKS.register("biowaste", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.8f).sound(SoundType.MUD).noOcclusion()));
    public static final DeferredBlock<fr.wecraft.rebirth.climate.ClimateBlock> HEATER = BLOCKS.register("heater", () -> new fr.wecraft.rebirth.climate.ClimateBlock(machine(), false));
    public static final DeferredBlock<fr.wecraft.rebirth.climate.ClimateBlock> COOLER = BLOCKS.register("cooler", () -> new fr.wecraft.rebirth.climate.ClimateBlock(machine(), true));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> ANTENNE_RELAIS = BLOCKS.register("antenne_relais",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Cuves.ANTENNE, () -> ModBlockEntities.ANTENNE_RELAIS.get(), fr.wecraft.rebirth.giant.Cuves.Antenne::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> DISTRESS_BEACON = BLOCKS.register("distress_beacon",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.nav.DistressBeacon.SPEC, () -> ModBlockEntities.DISTRESS_BEACON.get(), fr.wecraft.rebirth.nav.DistressBeacon::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> ATLAS_CORE = BLOCKS.register("atlas_core",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.atlas.AtlasCore.SPEC, () -> ModBlockEntities.ATLAS_CORE.get(), fr.wecraft.rebirth.atlas.AtlasCore::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> MERIDIAN_LOCKER = BLOCKS.register("meridian_locker",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.parcel.RelayPoint.LOCKER, () -> ModBlockEntities.RELAY_POINT.get(), fr.wecraft.rebirth.parcel.RelayPoint::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> MERIDIAN_RELAY = BLOCKS.register("meridian_relay",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.parcel.RelayPoint.RELAY, () -> ModBlockEntities.RELAY_POINT.get(), fr.wecraft.rebirth.parcel.RelayPoint::new));
    /* ---- salles préfabriquées : parois à grandes plaques, passerelles, câbles, et ce qui entoure les machines */
    private static BlockBehaviour.Properties paroi() { return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5f, 12f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops(); }
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.Paroi> PAROI_BORD = BLOCKS.register("paroi_bord", () -> new fr.wecraft.rebirth.salle.Habillage.Paroi(paroi()));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.Paroi> PAROI_BORD_TRAPPE = BLOCKS.register("paroi_bord_trappe", () -> new fr.wecraft.rebirth.salle.Habillage.Paroi(paroi()));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.Paroi> PAROI_BORD_VENTILEE = BLOCKS.register("paroi_bord_ventilee", () -> new fr.wecraft.rebirth.salle.Habillage.Paroi(paroi()));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.Paroi> MONTANT_BORD = BLOCKS.register("montant_bord", () -> new fr.wecraft.rebirth.salle.Habillage.Paroi(paroi()));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.Paroi> PLANCHER_BORD = BLOCKS.register("plancher_bord", () -> new fr.wecraft.rebirth.salle.Habillage.Paroi(paroi(), fr.wecraft.rebirth.salle.Habillage.Pan.SOL));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.Paroi> PLAFOND_BORD = BLOCKS.register("plafond_bord", () -> new fr.wecraft.rebirth.salle.Habillage.Paroi(paroi(), fr.wecraft.rebirth.salle.Habillage.Pan.PLAFOND));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.ParoiEclairee> PAROI_BORD_ECLAIREE = BLOCKS.register("paroi_bord_eclairee",
            () -> new fr.wecraft.rebirth.salle.Habillage.ParoiEclairee(paroi().lightLevel(s -> s.getValue(fr.wecraft.rebirth.chip.ShipLightBlock.AMBIANCE).light)));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Passerelle> PASSERELLE = BLOCKS.register("passerelle", () -> new fr.wecraft.rebirth.salle.Passerelle(device().strength(3f, 9f).sound(SoundType.CHAIN)));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.EscalierPasserelle> PASSERELLE_ESCALIER = BLOCKS.register("passerelle_escalier", () -> new fr.wecraft.rebirth.salle.EscalierPasserelle(device().strength(3f, 9f).sound(SoundType.CHAIN)));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.CheminDeCables> CHEMIN_DE_CABLES = BLOCKS.register("chemin_de_cables", () -> new fr.wecraft.rebirth.salle.Habillage.CheminDeCables(device().noCollission()));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.Habillage.CablesPendants> CABLES_PENDANTS = BLOCKS.register("cables_pendants", () -> new fr.wecraft.rebirth.salle.Habillage.CablesPendants(device().strength(0.5f, 1f).noCollission()));
    public static final DeferredBlock<fr.wecraft.rebirth.salle.PlaqueModule> PLAQUE_MODULE = BLOCKS.register("plaque_module", () -> new fr.wecraft.rebirth.salle.PlaqueModule(device().strength(-1f, 3600000f).noCollission().noLootTable()));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> INTERRUPTEUR_LAME = BLOCKS.register("interrupteur_lame",
            () -> new fr.wecraft.rebirth.giant.Accessoires.LameBlock(giant()));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> BOBINE_TESLA = BLOCKS.register("bobine_tesla",
            () -> new fr.wecraft.rebirth.giant.Accessoires.BobineBlock(giant()));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> ARMOIRE_ELECTRIQUE = BLOCKS.register("armoire_electrique",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Accessoires.Armoire.SPEC, () -> ModBlockEntities.ARMOIRE_ELECTRIQUE.get(), fr.wecraft.rebirth.giant.Accessoires.Armoire::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> BAIE_MEMOIRE = BLOCKS.register("baie_memoire",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Accessoires.Baie.SPEC, () -> ModBlockEntities.BAIE_MEMOIRE.get(), fr.wecraft.rebirth.giant.Accessoires.Baie::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> VENTILATEUR_GEANT = BLOCKS.register("ventilateur_geant",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Accessoires.Soufflerie.SPEC, () -> ModBlockEntities.VENTILATEUR_GEANT.get(), fr.wecraft.rebirth.giant.Accessoires.Soufflerie::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> COURONNE_ATLAS = BLOCKS.register("couronne_atlas",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.Accessoires.Couronne.SPEC, () -> ModBlockEntities.COURONNE_ATLAS.get(), fr.wecraft.rebirth.giant.Accessoires.Couronne::new));
    public static java.util.List<DeferredBlock<? extends Block>> salles() {
        return java.util.List.of(PAROI_BORD, PAROI_BORD_TRAPPE, PAROI_BORD_VENTILEE, PAROI_BORD_ECLAIREE, MONTANT_BORD, PLANCHER_BORD, PLAFOND_BORD, PASSERELLE, PASSERELLE_ESCALIER, CHEMIN_DE_CABLES, CABLES_PENDANTS, INTERRUPTEUR_LAME, BOBINE_TESLA, ARMOIRE_ELECTRIQUE, BAIE_MEMOIRE, VENTILATEUR_GEANT, COURONNE_ATLAS);
    }
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> COEUR_COLONIE = BLOCKS.register("coeur_colonie",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant().lightLevel(s -> 12), fr.wecraft.rebirth.monde.Colonie.SPEC, () -> ModBlockEntities.COEUR_COLONIE.get(), fr.wecraft.rebirth.monde.Colonie::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> ANALYSEUR_TERRAIN = BLOCKS.register("analyseur_terrain",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant().strength(2.5f, 30f).lightLevel(s -> 7), fr.wecraft.rebirth.monde.Analyseur.SPEC, () -> ModBlockEntities.ANALYSEUR_TERRAIN.get(), fr.wecraft.rebirth.monde.Analyseur::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> GRAVITY_CORE = BLOCKS.register("gravity_core",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.GravityCore.SPEC, () -> ModBlockEntities.GRAVITY_CORE.get(), fr.wecraft.rebirth.giant.GravityCore::new));
    public static final DeferredBlock<fr.wecraft.rebirth.giant.GiantCoreBlock> ANTIMATTER_SYNTH = BLOCKS.register("antimatter_synth",
            () -> new fr.wecraft.rebirth.giant.GiantCoreBlock(giant(), fr.wecraft.rebirth.giant.AntimatterSynth.SPEC, () -> ModBlockEntities.ANTIMATTER_SYNTH.get(), fr.wecraft.rebirth.giant.AntimatterSynth::new));
    public static final DeferredBlock<fr.wecraft.rebirth.block.ShipModelBlock> MERIDIAN_MODEL = BLOCKS.register("meridian_model",
            () -> new fr.wecraft.rebirth.block.ShipModelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.8f, 3f).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 3)));
    public static final DeferredBlock<fr.wecraft.rebirth.nav.HelmBlock> HELM = BLOCKS.register("helm",
            () -> new fr.wecraft.rebirth.nav.HelmBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 5)));
    // Postes de passerelle (voir bridge.BridgeStation)
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.BridgeStationBlock> BRIDGE_COMMAND_CHAIR = BLOCKS.register("bridge_command_chair", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock(fr.wecraft.rebirth.bridge.BridgeStation.COMMAND, station()));
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.BridgeStationBlock> BRIDGE_NAVIGATION = BLOCKS.register("bridge_navigation", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock(fr.wecraft.rebirth.bridge.BridgeStation.NAVIGATION, station()));
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.BridgeStationBlock> BRIDGE_ENGINES = BLOCKS.register("bridge_engines", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock(fr.wecraft.rebirth.bridge.BridgeStation.ENGINES, station()));
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.BridgeStationBlock> BRIDGE_SENSORS = BLOCKS.register("bridge_sensors", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock(fr.wecraft.rebirth.bridge.BridgeStation.SENSORS, station()));
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.BridgeStationBlock> BRIDGE_COMMS = BLOCKS.register("bridge_comms", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock(fr.wecraft.rebirth.bridge.BridgeStation.COMMS, station()));
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.BridgeStationBlock> BRIDGE_TACTICAL = BLOCKS.register("bridge_tactical", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock(fr.wecraft.rebirth.bridge.BridgeStation.TACTICAL, station()));
    public static final DeferredBlock<fr.wecraft.rebirth.bridge.HoloTableBlock> BRIDGE_HOLOTABLE = BLOCKS.register("bridge_holotable", () -> new fr.wecraft.rebirth.bridge.HoloTableBlock(station()));
    private static BlockBehaviour.Properties station() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 6);
    }
    // Sas préfabriqué (structure posée par un kit, voir airlock.AirlockKitItem)
    private static BlockBehaviour.Properties hull() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(6f, 12f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops();
    }
    public static final DeferredBlock<Block> AIRLOCK_HULL = BLOCKS.register("airlock_hull", () -> new Block(hull()));
    public static final DeferredBlock<Block> AIRLOCK_FRAME = BLOCKS.register("airlock_frame", () -> new Block(hull()));
    public static final DeferredBlock<Block> AIRLOCK_FLOOR = BLOCKS.register("airlock_floor", () -> new Block(hull()));
    public static final DeferredBlock<Block> AIRLOCK_LIGHT = BLOCKS.register("airlock_light", () -> new fr.wecraft.rebirth.chip.ShipLightBlock.Plein(hull().lightLevel(s -> fr.wecraft.rebirth.chip.ShipLightBlock.lueur(s, 14))));
    public static final DeferredBlock<Block> AIRLOCK_PLATFORM = BLOCKS.register("airlock_platform", () -> new Block(hull()));
    /** Plateau mince de l'ascenseur de sas (3 px) : posé sur le plancher, on n'a pas de marche à monter. */
    public static final DeferredBlock<Block> AIRLOCK_LIFT_DECK = BLOCKS.register("airlock_lift_deck", () -> new Block(hull().noOcclusion()) {
        private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return SHAPE; }
    });
    public static final DeferredBlock<fr.wecraft.rebirth.airlock.AirlockCoreBlock> AIRLOCK_CORE = BLOCKS.register("airlock_core",
            () -> new fr.wecraft.rebirth.airlock.AirlockCoreBlock(hull().lightLevel(s -> 4)));
}
