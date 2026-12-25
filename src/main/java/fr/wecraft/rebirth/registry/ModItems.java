package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.item.CryoBottleItem;
import fr.wecraft.rebirth.item.GasCylinderItem;
import fr.wecraft.rebirth.item.LifepackItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RebirthMod.MODID);

    public static final DeferredItem<BlockItem> SHIP_LIGHT = ITEMS.registerSimpleBlockItem("ship_light", ModBlocks.SHIP_LIGHT);
    public static final DeferredItem<BlockItem> CAMERA = ITEMS.registerSimpleBlockItem("camera", ModBlocks.CAMERA);
    public static final DeferredItem<BlockItem> HELM = ITEMS.registerSimpleBlockItem("helm", ModBlocks.HELM);
    public static final DeferredItem<BlockItem> BRIDGE_COMMAND_CHAIR = ITEMS.register("bridge_command_chair", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_COMMAND_CHAIR.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_NAVIGATION = ITEMS.register("bridge_navigation", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_NAVIGATION.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_ENGINES = ITEMS.register("bridge_engines", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_ENGINES.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_SENSORS = ITEMS.register("bridge_sensors", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_SENSORS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_COMMS = ITEMS.register("bridge_comms", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_COMMS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_TACTICAL = ITEMS.register("bridge_tactical", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_TACTICAL.get(), new Item.Properties()));
    // Bureaux doubles (2 blocs)
    public static final DeferredItem<BlockItem> BRIDGE_NAVIGATION_WIDE = ITEMS.register("bridge_navigation_wide", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.WideStationItem(ModBlocks.BRIDGE_NAVIGATION.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_ENGINES_WIDE = ITEMS.register("bridge_engines_wide", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.WideStationItem(ModBlocks.BRIDGE_ENGINES.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_SENSORS_WIDE = ITEMS.register("bridge_sensors_wide", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.WideStationItem(ModBlocks.BRIDGE_SENSORS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_COMMS_WIDE = ITEMS.register("bridge_comms_wide", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.WideStationItem(ModBlocks.BRIDGE_COMMS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_TACTICAL_WIDE = ITEMS.register("bridge_tactical_wide", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.WideStationItem(ModBlocks.BRIDGE_TACTICAL.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BRIDGE_HOLOTABLE = ITEMS.register("bridge_holotable", () -> new fr.wecraft.rebirth.bridge.BridgeStationBlock.StationItem(ModBlocks.BRIDGE_HOLOTABLE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> MERIDIAN_MODEL = ITEMS.registerSimpleBlockItem("meridian_model", ModBlocks.MERIDIAN_MODEL);
    public static final DeferredItem<BlockItem> AUTOPSY_TABLE = ITEMS.registerSimpleBlockItem("autopsy_table", ModBlocks.AUTOPSY_TABLE);
    public static final DeferredItem<BlockItem> MORGUE = ITEMS.registerSimpleBlockItem("morgue", ModBlocks.MORGUE);
    public static final DeferredItem<fr.wecraft.rebirth.coroner.BodyBagItem> BODY_BAG = ITEMS.registerItem("body_bag", p -> new fr.wecraft.rebirth.coroner.BodyBagItem(p.stacksTo(16)));
    public static final DeferredItem<BlockItem> VENT = ITEMS.registerSimpleBlockItem("vent", ModBlocks.VENT);
    public static final DeferredItem<BlockItem> TRANSFER_GRILLE = ITEMS.registerSimpleBlockItem("transfer_grille", ModBlocks.TRANSFER_GRILLE);

    public static final DeferredItem<BlockItem> GAS_PIPE = ITEMS.registerSimpleBlockItem("gas_pipe", ModBlocks.GAS_PIPE);
    public static final DeferredItem<BlockItem> AIR_DUCT = ITEMS.registerSimpleBlockItem("air_duct", ModBlocks.AIR_DUCT);
    public static final DeferredItem<BlockItem> DIRECTIONAL_PIPE = ITEMS.registerSimpleBlockItem("directional_pipe", ModBlocks.DIRECTIONAL_PIPE);
    public static final DeferredItem<BlockItem> DEPRESSURIZER = ITEMS.registerSimpleBlockItem("depressurizer", ModBlocks.DEPRESSURIZER);
    public static final DeferredItem<BlockItem> GAS_TANK = ITEMS.registerSimpleBlockItem("gas_tank", ModBlocks.GAS_TANK);
    public static final DeferredItem<BlockItem> CRYO_TANK = ITEMS.registerSimpleBlockItem("cryo_tank", ModBlocks.CRYO_TANK);
    public static final DeferredItem<BlockItem> COMPRESSOR = ITEMS.registerSimpleBlockItem("compressor", ModBlocks.COMPRESSOR);
    public static final DeferredItem<BlockItem> CONDENSER = ITEMS.registerSimpleBlockItem("condenser", ModBlocks.CONDENSER);
    public static final DeferredItem<BlockItem> BOTTLER = ITEMS.registerSimpleBlockItem("bottler", ModBlocks.BOTTLER);
    public static final DeferredItem<BlockItem> ERGOL_CATALYST = ITEMS.registerSimpleBlockItem("ergol_catalyst", ModBlocks.ERGOL_CATALYST);
    public static final DeferredItem<BlockItem> CENTRIFUGE = ITEMS.registerSimpleBlockItem("centrifuge", ModBlocks.CENTRIFUGE);
    public static final DeferredItem<BlockItem> LIFEPACK_COMPRESSOR = ITEMS.registerSimpleBlockItem("lifepack_compressor", ModBlocks.LIFEPACK_COMPRESSOR);

    /** Poudre de carbone : 1 objet = 1 mol de C (12 g). */
    public static final DeferredItem<Item> CARBON = ITEMS.registerSimpleItem("carbon");
    /** Cartouche filtrante du séparateur ; s'use au fil du carbone déposé. */
    public static final DeferredItem<Item> FILTER_CARTRIDGE = ITEMS.registerItem("filter_cartridge",
            p -> new Item(p.durability(1000)));
    /** Cartouche encrassée : à jeter. */
    public static final DeferredItem<Item> CLOGGED_FILTER = ITEMS.registerItem("clogged_filter", p -> new fr.wecraft.rebirth.item.CloggedFilterItem(p.stacksTo(16)));
    /** Manuel de bord : le wiki du mod, en jeu. */
    /** Puce d'identité : ouvre les portes, signe les actions sur le Meridian ; se ramasse sur un mort. */
    public static final DeferredItem<fr.wecraft.rebirth.identity.ChipItem> CHIP = ITEMS.registerItem("chip", p -> new fr.wecraft.rebirth.identity.ChipItem(p.stacksTo(1)));
    public static final DeferredItem<fr.wecraft.rebirth.item.ManualItem> MANUAL = ITEMS.registerItem("manual", p -> new fr.wecraft.rebirth.item.ManualItem(p.stacksTo(1)));
    public static final DeferredItem<GasCylinderItem> GAS_CYLINDER = ITEMS.registerItem("gas_cylinder", p -> new GasCylinderItem(p.stacksTo(1)));
    public static final DeferredItem<CryoBottleItem> CRYO_BOTTLE = ITEMS.registerItem("cryo_bottle", p -> new CryoBottleItem(p.stacksTo(1)));
    public static final DeferredItem<fr.wecraft.rebirth.suit.JetpackItem> JETPACK = ITEMS.registerItem("jetpack", p -> new fr.wecraft.rebirth.suit.JetpackItem(p.stacksTo(1)));
    public static final DeferredItem<LifepackItem> LIFEPACK = ITEMS.registerItem("lifepack", p -> new LifepackItem(p.stacksTo(1)));

    public static final DeferredItem<BlockItem> SAFELINE_ANCHOR = ITEMS.registerSimpleBlockItem("safeline_anchor", ModBlocks.SAFELINE_ANCHOR);
    /** Câble SAFELINE : s'attacher à une poignée pour ne pas être aspiré lors d'une décompression. */
    public static final DeferredItem<Item> SAFELINE = ITEMS.registerItem("safeline", p -> new fr.wecraft.rebirth.item.SafelineItem(p.stacksTo(16)));

    public static final DeferredItem<fr.wecraft.rebirth.item.AntimatterTankItem> ANTIMATTER_TANK = ITEMS.registerItem("antimatter_tank",
            p -> new fr.wecraft.rebirth.item.AntimatterTankItem(ModBlocks.ANTIMATTER_TANK.get(), p.stacksTo(1)));
    public static final DeferredItem<BlockItem> COMLINK = ITEMS.registerSimpleBlockItem("comlink", ModBlocks.COMLINK);
    /** Capsule de matière noire (fournie par les admins : aucune production pour l'instant). */
    public static final DeferredItem<Item> ANTIMATTER_CAPSULE = ITEMS.registerItem("antimatter_capsule",
            p -> new Item(p.stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final DeferredItem<BlockItem> SCREEN = ITEMS.registerSimpleBlockItem("screen", ModBlocks.SCREEN);
    public static final DeferredItem<BlockItem> FLATSCREEN = ITEMS.registerSimpleBlockItem("flatscreen", ModBlocks.FLATSCREEN);
    public static final DeferredItem<BlockItem> TRANSPARENT_SCREEN = ITEMS.registerSimpleBlockItem("transparentscreen", ModBlocks.TRANSPARENT_SCREEN);
    public static final DeferredItem<BlockItem> SCREEN_RELAY = ITEMS.registerSimpleBlockItem("screen_relay", ModBlocks.SCREEN_RELAY);
    public static final DeferredItem<BlockItem> MERIDIAN_COMPUTER = ITEMS.registerSimpleBlockItem("meridian_computer", ModBlocks.MERIDIAN_COMPUTER);
    static {
        for (int[] sz : fr.wecraft.rebirth.door.DoorSizes.SIZES) {
            final int w = sz[0], h = sz[1];
            fr.wecraft.rebirth.door.DoorSizes.ITEMS.put(fr.wecraft.rebirth.door.DoorSizes.key(w, h),
                    ITEMS.register("pressure_door_" + w + "x" + h, () -> new fr.wecraft.rebirth.door.PressureDoorItem(w, h, new Item.Properties().stacksTo(16))));
        }
    }
    // Fenêtres : un objet par modèle (forme, taille, décor)
    static {
        for (fr.wecraft.rebirth.window.WindowKind k : fr.wecraft.rebirth.window.WindowKind.values())
            fr.wecraft.rebirth.window.WindowItem.ITEMS.put(k.id, ITEMS.register("window_" + k.id,
                    () -> new fr.wecraft.rebirth.window.WindowItem(k, new Item.Properties().stacksTo(16))));
    }
    // Bâtons lumineux (à lancer)
    public static final java.util.List<DeferredItem<fr.wecraft.rebirth.glow.GlowstickItem>> GLOWSTICKS = new java.util.ArrayList<>();
    static {
        String[][] g = {{"vert", "7CFF6B", "en vert"}, {"bleu", "52C8FF", "en bleu"}, {"orange", "FF9A3C", "en orange"}, {"rouge", "FF4A5A", "en rouge"},
                {"violet", "C07CFF", "en violet"}, {"blanc", "F2F6FF", "en blanc"}};
        for (String[] c : g) {
            final int col = Integer.parseInt(c[1], 16); final String nm = c[2];
            GLOWSTICKS.add(ITEMS.register("glowstick_" + c[0], () -> new fr.wecraft.rebirth.glow.GlowstickItem(col, nm, new Item.Properties())));
        }
    }
    // Postes informatiques (NTM Doors)
    public static final java.util.Map<fr.wecraft.rebirth.screen.ComputerDeskBlock.Setup, DeferredItem<fr.wecraft.rebirth.screen.ComputerDeskBlock.SetupItem>> COMPUTER_SETUPS = new java.util.EnumMap<>(fr.wecraft.rebirth.screen.ComputerDeskBlock.Setup.class);
    static {
        for (var st : fr.wecraft.rebirth.screen.ComputerDeskBlock.Setup.values())
            COMPUTER_SETUPS.put(st, ITEMS.register("computer_" + st.getSerializedName(), () -> new fr.wecraft.rebirth.screen.ComputerDeskBlock.SetupItem(st, new Item.Properties())));
    }
    public static net.minecraft.world.item.Item computerSetup(fr.wecraft.rebirth.screen.ComputerDeskBlock.Setup s) {
        var d = COMPUTER_SETUPS.get(s);
        return d == null ? null : d.get();
    }
    /** Carte d'identité (registre du vaisseau) : clic droit pour la montrer. */
    public static final DeferredItem<fr.wecraft.rebirth.identity.IdCardItem> ID_CARD = ITEMS.registerItem("id_card", fr.wecraft.rebirth.identity.IdCardItem::new);
    /** Clé réseau des techniciens : ouvre la session informatique de n'importe qui. */
    public static final DeferredItem<Item> NETWORK_KEY = ITEMS.registerItem("network_key", p -> new Item(p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack st, TooltipContext c, java.util.List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag f) {
            tip.add(net.minecraft.network.chat.Component.literal("Technicien réseau : ouvre la session de n'importe quel membre d'équipage sur un ordinateur.").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });
    // Sécurité
    public static final DeferredItem<BlockItem> KEYPAD = ITEMS.registerSimpleBlockItem("keypad", ModBlocks.KEYPAD);
    public static final DeferredItem<BlockItem> SHIP_SIGN = ITEMS.registerSimpleBlockItem("ship_sign", ModBlocks.SHIP_SIGN);
    public static final DeferredItem<BlockItem> MEMORIAL_PLAQUE = ITEMS.registerSimpleBlockItem("memorial_plaque", ModBlocks.MEMORIAL_PLAQUE);
    public static final DeferredItem<fr.wecraft.rebirth.restraint.HandcuffsItem> HANDCUFFS = ITEMS.registerItem("handcuffs", fr.wecraft.rebirth.restraint.HandcuffsItem::new);
    public static final DeferredItem<fr.wecraft.rebirth.restraint.HandcuffKeyItem> HANDCUFF_KEY = ITEMS.registerItem("handcuff_key", fr.wecraft.rebirth.restraint.HandcuffKeyItem::new);
    public static final DeferredItem<fr.wecraft.rebirth.sign.DoorPlateItem> DOOR_PLATE = ITEMS.registerItem("door_plate", fr.wecraft.rebirth.sign.DoorPlateItem::new);
    public static final DeferredItem<BlockItem> BIOMETRIC_READER = ITEMS.registerSimpleBlockItem("biometric_reader", ModBlocks.BIOMETRIC_READER);
    public static final DeferredItem<BlockItem> MULTI_READER = ITEMS.registerSimpleBlockItem("multi_reader", ModBlocks.MULTI_READER);
    public static final DeferredItem<BlockItem> SAFE = ITEMS.registerSimpleBlockItem("safe", ModBlocks.SAFE);
    public static final DeferredItem<BlockItem> SAFE_BIOMETRIC = ITEMS.registerSimpleBlockItem("safe_biometric", ModBlocks.SAFE_BIOMETRIC);
    public static final DeferredItem<fr.wecraft.rebirth.security.ThermiteItem> THERMITE_CHARGE = ITEMS.register("thermite_charge",
            () -> new fr.wecraft.rebirth.security.ThermiteItem(ModBlocks.THERMITE_CHARGE.get(), new Item.Properties()));
    public static final DeferredItem<fr.wecraft.rebirth.security.MotionModuleItem> MOTION_MODULE = ITEMS.registerItem("motion_module", fr.wecraft.rebirth.security.MotionModuleItem::new);
    /** Tournevis de configuration des portes (styles et habillages). */
    public static final DeferredItem<fr.wecraft.rebirth.door.DoorToolItem> DOOR_TOOL = ITEMS.registerItem("door_tool", fr.wecraft.rebirth.door.DoorToolItem::new);
    public static final DeferredItem<BlockItem> SPEAKER = ITEMS.registerSimpleBlockItem("speaker", ModBlocks.SPEAKER);
    public static final DeferredItem<BlockItem> FIRE_DETECTOR = ITEMS.registerSimpleBlockItem("fire_detector", ModBlocks.FIRE_DETECTOR);
    public static final DeferredItem<BlockItem> FIRE_SUPPRESSOR = ITEMS.registerSimpleBlockItem("fire_suppressor", ModBlocks.FIRE_SUPPRESSOR);
    public static final DeferredItem<Item> ZONE_MARKER = ITEMS.registerItem("zone_marker", p -> new fr.wecraft.rebirth.zone.ZoneMarkerItem(p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<Item> HULL_CUTTER = ITEMS.registerItem("hull_cutter", p -> new fr.wecraft.rebirth.zone.HullCutterItem(p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<Item> DRONE = ITEMS.registerItem("drone", p -> new fr.wecraft.rebirth.drone.DroneItem(p.stacksTo(1)));
    public static final DeferredItem<Item> DRONE_REMOTE = ITEMS.registerItem("drone_remote", p -> new fr.wecraft.rebirth.drone.DroneRemoteItem(p.stacksTo(1)));
    public static final DeferredItem<Item> PORTABLE_CAMERA = ITEMS.registerItem("portable_camera", p -> new fr.wecraft.rebirth.camera.PortableCameraItem(p.stacksTo(1)));
    public static final DeferredItem<Item> INTRUSION_KIT = ITEMS.registerItem("intrusion_kit", p -> new fr.wecraft.rebirth.identity.IntrusionKitItem(p.stacksTo(1)));
    public static final DeferredItem<Item> EXTINGUISHER = ITEMS.registerItem("extinguisher", p -> new fr.wecraft.rebirth.fire.ExtinguisherItem(p.stacksTo(1)));
    public static final DeferredItem<BlockItem> MICROPHONE = ITEMS.registerSimpleBlockItem("microphone", ModBlocks.MICROPHONE);
    public static final DeferredItem<fr.wecraft.rebirth.screen.ScreenLinkerItem> SCREEN_LINKER = ITEMS.register("screen_linker",
            () -> new fr.wecraft.rebirth.screen.ScreenLinkerItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}

    public static final DeferredItem<fr.wecraft.rebirth.display.HangingDisplayItem> HANGING_DISPLAY = ITEMS.registerItem("hanging_display",
            p -> new fr.wecraft.rebirth.display.HangingDisplayItem(ModBlocks.HANGING_DISPLAY.get(), p));
    public static final DeferredItem<Item> UNIT_PATCH = ITEMS.registerItem("unit_patch", p -> new fr.wecraft.rebirth.identity.UnitPatchItem(p.stacksTo(16)));

    /** Combinaison E.T (Exploration de Terrain). */
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> ET_HELMET = ITEMS.registerItem("et_helmet",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.HELMET, fr.wecraft.rebirth.suit.SuitKind.ET, p));
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> ET_SUIT = ITEMS.registerItem("et_suit",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, fr.wecraft.rebirth.suit.SuitKind.ET, p));
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> ET_LEGGINGS = ITEMS.registerItem("et_leggings",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, fr.wecraft.rebirth.suit.SuitKind.ET, p));
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> ET_BOOTS = ITEMS.registerItem("et_boots",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.BOOTS, fr.wecraft.rebirth.suit.SuitKind.ET, p));
    public static final DeferredItem<Item> SUIT_PATCH = ITEMS.registerItem("suit_patch", p -> new fr.wecraft.rebirth.suit.SuitPatchItem(p.stacksTo(16)));
    /** Combinaison EVA (scaphandre de sortie). */
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> EVA_HELMET = ITEMS.registerItem("eva_helmet",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.HELMET, fr.wecraft.rebirth.suit.SuitKind.EVA, p));
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> EVA_SUIT = ITEMS.registerItem("eva_suit",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, fr.wecraft.rebirth.suit.SuitKind.EVA, p));
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> EVA_LEGGINGS = ITEMS.registerItem("eva_leggings",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, fr.wecraft.rebirth.suit.SuitKind.EVA, p));
    public static final DeferredItem<fr.wecraft.rebirth.item.EvaSuitItem> EVA_BOOTS = ITEMS.registerItem("eva_boots",
            p -> new fr.wecraft.rebirth.item.EvaSuitItem(ModArmorMaterials.EVA, net.minecraft.world.item.ArmorItem.Type.BOOTS, fr.wecraft.rebirth.suit.SuitKind.EVA, p));

    /* ================================================================ Grosse mise à jour */
    public static final DeferredItem<fr.wecraft.rebirth.power.ToolkitItem> TOOLKIT = ITEMS.registerItem("toolkit", p -> new fr.wecraft.rebirth.power.ToolkitItem(p.stacksTo(1)));
    public static final DeferredItem<Item> HULL_MODULE = ITEMS.registerSimpleItem("hull_module", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> REPAIR_PARTS = ITEMS.registerSimpleItem("repair_parts");
    public static final DeferredItem<BlockItem> POWER_PANEL = ITEMS.registerSimpleBlockItem("power_panel", ModBlocks.POWER_PANEL);
    public static final DeferredItem<BlockItem> DECK_METER = ITEMS.registerSimpleBlockItem("deck_meter", ModBlocks.DECK_METER);
    public static final DeferredItem<BlockItem> FORCE_FIELD_GENERATOR = ITEMS.registerSimpleBlockItem("force_field_generator", ModBlocks.FORCE_FIELD_GENERATOR);
    public static final DeferredItem<BlockItem> FE_CONVERTER = ITEMS.registerSimpleBlockItem("fe_converter", ModBlocks.FE_CONVERTER);
    public static final DeferredItem<BlockItem> WATER_PIPE = ITEMS.registerSimpleBlockItem("water_pipe", ModBlocks.WATER_PIPE);
    public static final DeferredItem<BlockItem> EXOTITE_ORE = ITEMS.registerSimpleBlockItem("exotite_ore", ModBlocks.EXOTITE_ORE);
    public static final DeferredItem<Item> EXOTITE = ITEMS.registerItem("exotite", p -> new Item(p.rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<BlockItem> CARD_READER_UNLINKED = ITEMS.registerSimpleBlockItem("card_reader_unlinked", ModBlocks.CARD_READER_UNLINKED);
    public static final DeferredItem<BlockItem> CARD_READER_MANAGED = ITEMS.registerSimpleBlockItem("card_reader_managed", ModBlocks.CARD_READER_MANAGED);
    public static final DeferredItem<BlockItem> AIRLOCK_HULL = ITEMS.registerSimpleBlockItem("airlock_hull", ModBlocks.AIRLOCK_HULL);
    public static final DeferredItem<BlockItem> AIRLOCK_FRAME = ITEMS.registerSimpleBlockItem("airlock_frame", ModBlocks.AIRLOCK_FRAME);
    public static final DeferredItem<BlockItem> AIRLOCK_FLOOR = ITEMS.registerSimpleBlockItem("airlock_floor", ModBlocks.AIRLOCK_FLOOR);
    public static final DeferredItem<BlockItem> AIRLOCK_LIGHT = ITEMS.registerSimpleBlockItem("airlock_light", ModBlocks.AIRLOCK_LIGHT);
    public static final DeferredItem<BlockItem> AIRLOCK_PLATFORM = ITEMS.registerSimpleBlockItem("airlock_platform", ModBlocks.AIRLOCK_PLATFORM);
    public static final DeferredItem<BlockItem> AIRLOCK_CORE = ITEMS.registerSimpleBlockItem("airlock_core", ModBlocks.AIRLOCK_CORE);
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockKitItem> AIRLOCK_KIT_HUMAN = ITEMS.registerItem("airlock_kit_human",
            p -> new fr.wecraft.rebirth.airlock.AirlockKitItem(fr.wecraft.rebirth.airlock.AirlockKitItem.Preset.HUMAN, p.stacksTo(16)));
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockKitItem> AIRLOCK_KIT_DRONE = ITEMS.registerItem("airlock_kit_drone",
            p -> new fr.wecraft.rebirth.airlock.AirlockKitItem(fr.wecraft.rebirth.airlock.AirlockKitItem.Preset.DRONE, p.stacksTo(16)));
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockKitItem> AIRLOCK_KIT_SHIP = ITEMS.registerItem("airlock_kit_ship",
            p -> new fr.wecraft.rebirth.airlock.AirlockKitItem(fr.wecraft.rebirth.airlock.AirlockKitItem.Preset.SHIP, p.stacksTo(16)));
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockGateItem> AIRLOCK_GATE_LATERAL = ITEMS.registerItem("airlock_gate_lateral",
            p -> new fr.wecraft.rebirth.airlock.AirlockGateItem(fr.wecraft.rebirth.airlock.GateType.LATERAL, p.stacksTo(16)));
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockGateItem> AIRLOCK_GATE_RAMP = ITEMS.registerItem("airlock_gate_ramp",
            p -> new fr.wecraft.rebirth.airlock.AirlockGateItem(fr.wecraft.rebirth.airlock.GateType.RAMP, p.stacksTo(16)));
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockGateItem> AIRLOCK_GATE_LIFT_UP = ITEMS.registerItem("airlock_gate_lift_up",
            p -> new fr.wecraft.rebirth.airlock.AirlockGateItem(fr.wecraft.rebirth.airlock.GateType.LIFT_UP, p.stacksTo(16)));
    public static final DeferredItem<fr.wecraft.rebirth.airlock.AirlockGateItem> AIRLOCK_GATE_LIFT_DOWN = ITEMS.registerItem("airlock_gate_lift_down",
            p -> new fr.wecraft.rebirth.airlock.AirlockGateItem(fr.wecraft.rebirth.airlock.GateType.LIFT_DOWN, p.stacksTo(16)));
    public static final DeferredItem<Item> CARD_HOLDER = ITEMS.registerItem("card_holder", fr.wecraft.rebirth.door.reader.CardHolderItem::new);
    public static final DeferredItem<Item> ACCESS_CARD = ITEMS.registerItem("access_card", p -> new fr.wecraft.rebirth.door.reader.AccessCardItem(p.stacksTo(16)));
    public static final DeferredItem<BlockItem> LIGHT_SWITCH = ITEMS.registerSimpleBlockItem("light_switch", ModBlocks.LIGHT_SWITCH);
    public static final DeferredItem<BlockItem> EXTERIOR_SHUTTER = ITEMS.registerSimpleBlockItem("exterior_shutter", ModBlocks.EXTERIOR_SHUTTER);
    public static final DeferredItem<BlockItem> AIRLOCK_PANEL = ITEMS.registerSimpleBlockItem("airlock_panel", ModBlocks.AIRLOCK_PANEL);
    public static final DeferredItem<BlockItem> MICROSCOPE = ITEMS.registerSimpleBlockItem("microscope", ModBlocks.MICROSCOPE);
    public static final DeferredItem<BlockItem> BLOOD_ANALYZER = ITEMS.registerSimpleBlockItem("blood_analyzer", ModBlocks.BLOOD_ANALYZER);
    public static final DeferredItem<BlockItem> INCUBATOR = ITEMS.registerSimpleBlockItem("incubator", ModBlocks.INCUBATOR);
    public static final DeferredItem<BlockItem> ASSAY_BENCH = ITEMS.registerSimpleBlockItem("assay_bench", ModBlocks.ASSAY_BENCH);
    public static final DeferredItem<BlockItem> PHARMA_SYNTHESIZER = ITEMS.registerSimpleBlockItem("pharma_synthesizer", ModBlocks.PHARMA_SYNTHESIZER);
    public static final DeferredItem<BlockItem> WORKSTATION_INGENIEUR = ITEMS.registerSimpleBlockItem("workstation_ingenieur", ModBlocks.WORKSTATION_INGENIEUR);
    public static final DeferredItem<BlockItem> WORKSTATION_MEDECIN = ITEMS.registerSimpleBlockItem("workstation_medecin", ModBlocks.WORKSTATION_MEDECIN);
    public static final DeferredItem<BlockItem> WORKSTATION_PILOTE = ITEMS.registerSimpleBlockItem("workstation_pilote", ModBlocks.WORKSTATION_PILOTE);
    public static final DeferredItem<BlockItem> WORKSTATION_SECURITE = ITEMS.registerSimpleBlockItem("workstation_securite", ModBlocks.WORKSTATION_SECURITE);
    public static final DeferredItem<BlockItem> WORKSTATION_CHERCHEUR = ITEMS.registerSimpleBlockItem("workstation_chercheur", ModBlocks.WORKSTATION_CHERCHEUR);
    public static final DeferredItem<BlockItem> WORKSTATION_COMMANDEMENT = ITEMS.registerSimpleBlockItem("workstation_commandement", ModBlocks.WORKSTATION_COMMANDEMENT);
    public static final DeferredItem<BlockItem> WORKSTATION_LOGISTIQUE = ITEMS.registerSimpleBlockItem("workstation_logistique", ModBlocks.WORKSTATION_LOGISTIQUE);
    public static final DeferredItem<BlockItem> WORKSTATION_COMMUNICATIONS = ITEMS.registerSimpleBlockItem("workstation_communications", ModBlocks.WORKSTATION_COMMUNICATIONS);
    public static final DeferredItem<BlockItem> WORKSTATION_AGRONOME = ITEMS.registerSimpleBlockItem("workstation_agronome", ModBlocks.WORKSTATION_AGRONOME);
    public static final DeferredItem<BlockItem> WORKSTATION_INGENIEUR_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_ingenieur_console", ModBlocks.WORKSTATION_INGENIEUR_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_INGENIEUR_WALL = ITEMS.registerSimpleBlockItem("workstation_ingenieur_wall", ModBlocks.WORKSTATION_INGENIEUR_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_MEDECIN_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_medecin_console", ModBlocks.WORKSTATION_MEDECIN_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_MEDECIN_WALL = ITEMS.registerSimpleBlockItem("workstation_medecin_wall", ModBlocks.WORKSTATION_MEDECIN_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_PILOTE_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_pilote_console", ModBlocks.WORKSTATION_PILOTE_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_PILOTE_WALL = ITEMS.registerSimpleBlockItem("workstation_pilote_wall", ModBlocks.WORKSTATION_PILOTE_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_SECURITE_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_securite_console", ModBlocks.WORKSTATION_SECURITE_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_SECURITE_WALL = ITEMS.registerSimpleBlockItem("workstation_securite_wall", ModBlocks.WORKSTATION_SECURITE_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_CHERCHEUR_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_chercheur_console", ModBlocks.WORKSTATION_CHERCHEUR_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_CHERCHEUR_WALL = ITEMS.registerSimpleBlockItem("workstation_chercheur_wall", ModBlocks.WORKSTATION_CHERCHEUR_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_COMMANDEMENT_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_commandement_console", ModBlocks.WORKSTATION_COMMANDEMENT_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_COMMANDEMENT_WALL = ITEMS.registerSimpleBlockItem("workstation_commandement_wall", ModBlocks.WORKSTATION_COMMANDEMENT_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_LOGISTIQUE_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_logistique_console", ModBlocks.WORKSTATION_LOGISTIQUE_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_LOGISTIQUE_WALL = ITEMS.registerSimpleBlockItem("workstation_logistique_wall", ModBlocks.WORKSTATION_LOGISTIQUE_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_COMMUNICATIONS_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_communications_console", ModBlocks.WORKSTATION_COMMUNICATIONS_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_COMMUNICATIONS_WALL = ITEMS.registerSimpleBlockItem("workstation_communications_wall", ModBlocks.WORKSTATION_COMMUNICATIONS_WALL);
    public static final DeferredItem<BlockItem> WORKSTATION_AGRONOME_CONSOLE = ITEMS.registerSimpleBlockItem("workstation_agronome_console", ModBlocks.WORKSTATION_AGRONOME_CONSOLE);
    public static final DeferredItem<BlockItem> WORKSTATION_AGRONOME_WALL = ITEMS.registerSimpleBlockItem("workstation_agronome_wall", ModBlocks.WORKSTATION_AGRONOME_WALL);
    public static java.util.List<DeferredItem<BlockItem>> workstations() { return java.util.List.of(WORKSTATION_INGENIEUR, WORKSTATION_INGENIEUR_CONSOLE, WORKSTATION_INGENIEUR_WALL, WORKSTATION_MEDECIN, WORKSTATION_MEDECIN_CONSOLE, WORKSTATION_MEDECIN_WALL, WORKSTATION_PILOTE, WORKSTATION_PILOTE_CONSOLE, WORKSTATION_PILOTE_WALL, WORKSTATION_SECURITE, WORKSTATION_SECURITE_CONSOLE, WORKSTATION_SECURITE_WALL, WORKSTATION_CHERCHEUR, WORKSTATION_CHERCHEUR_CONSOLE, WORKSTATION_CHERCHEUR_WALL, WORKSTATION_COMMANDEMENT, WORKSTATION_COMMANDEMENT_CONSOLE, WORKSTATION_COMMANDEMENT_WALL, WORKSTATION_LOGISTIQUE, WORKSTATION_LOGISTIQUE_CONSOLE, WORKSTATION_LOGISTIQUE_WALL, WORKSTATION_COMMUNICATIONS, WORKSTATION_COMMUNICATIONS_CONSOLE, WORKSTATION_COMMUNICATIONS_WALL, WORKSTATION_AGRONOME, WORKSTATION_AGRONOME_CONSOLE, WORKSTATION_AGRONOME_WALL); }
    public static final DeferredItem<BlockItem> FUSION_REACTOR = ITEMS.registerItem("fusion_reactor", p -> new BlockItem(ModBlocks.FUSION_REACTOR.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> FUEL_CELL = ITEMS.registerItem("fuel_cell", p -> new BlockItem(ModBlocks.FUEL_CELL.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> BATTERY_BANK = ITEMS.registerItem("battery_bank", p -> new BlockItem(ModBlocks.BATTERY_BANK.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> INDUSTRIAL_ELECTROLYZER = ITEMS.registerItem("industrial_electrolyzer", p -> new BlockItem(ModBlocks.INDUSTRIAL_ELECTROLYZER.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> ATMO_RECYCLER = ITEMS.registerItem("atmo_recycler", p -> new BlockItem(ModBlocks.ATMO_RECYCLER.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> HVAC = ITEMS.registerItem("hvac", p -> new BlockItem(ModBlocks.HVAC.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> WATER_TANK = ITEMS.registerItem("water_tank", p -> new BlockItem(ModBlocks.WATER_TANK.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> JUMP_DRIVE = ITEMS.registerItem("jump_drive", p -> new BlockItem(ModBlocks.JUMP_DRIVE.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> ANTIMATTER_SYNTH = ITEMS.registerItem("antimatter_synth", p -> new BlockItem(ModBlocks.ANTIMATTER_SYNTH.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> WASTE_COMPACTOR = ITEMS.registerItem("waste_compactor", p -> new BlockItem(ModBlocks.WASTE_COMPACTOR.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> BIOMASS_TANK = ITEMS.registerItem("biomass_tank", p -> new BlockItem(ModBlocks.BIOMASS_TANK.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> AMMONIA_CRACKER = ITEMS.registerItem("ammonia_cracker", p -> new BlockItem(ModBlocks.AMMONIA_CRACKER.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> HULL_PATCH = ITEMS.registerSimpleBlockItem("hull_patch", ModBlocks.HULL_PATCH);
    public static final DeferredItem<BlockItem> BIOWASTE = ITEMS.registerSimpleBlockItem("biowaste", ModBlocks.BIOWASTE);
    public static final DeferredItem<net.minecraft.world.item.BoneMealItem> FERTILIZER = ITEMS.registerItem("fertilizer", net.minecraft.world.item.BoneMealItem::new);
    public static final DeferredItem<BlockItem> HEATER = ITEMS.registerSimpleBlockItem("heater", ModBlocks.HEATER);
    public static final DeferredItem<BlockItem> COOLER = ITEMS.registerSimpleBlockItem("cooler", ModBlocks.COOLER);
    public static final DeferredItem<BlockItem> DISTRESS_BEACON = ITEMS.registerItem("distress_beacon", p -> new BlockItem(ModBlocks.DISTRESS_BEACON.get(), p.stacksTo(1)));
    /** Plan remis à qui reste en arrière : sans lui, la balise ne se fabrique pas. */
    public static final DeferredItem<Item> BEACON_PLAN = ITEMS.registerItem("beacon_plan", p -> new Item(p.stacksTo(1)));
    public static final DeferredItem<BlockItem> ATLAS_CORE = ITEMS.registerItem("atlas_core", p -> new BlockItem(ModBlocks.ATLAS_CORE.get(), p.stacksTo(1)));
    public static final DeferredItem<BlockItem> MERIDIAN_LOCKER = ITEMS.registerItem("meridian_locker", p -> new BlockItem(ModBlocks.MERIDIAN_LOCKER.get(), p.stacksTo(1)));
    public static final DeferredItem<BlockItem> MERIDIAN_RELAY = ITEMS.registerItem("meridian_relay", p -> new BlockItem(ModBlocks.MERIDIAN_RELAY.get(), p.stacksTo(1)));
    public static final DeferredItem<BlockItem> GRAVITY_CORE = ITEMS.registerItem("gravity_core", p -> new BlockItem(ModBlocks.GRAVITY_CORE.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<BlockItem> ANALYSEUR_TERRAIN = ITEMS.registerItem("analyseur_terrain", p -> new BlockItem(ModBlocks.ANALYSEUR_TERRAIN.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> COEUR_COLONIE = ITEMS.registerItem("coeur_colonie", p -> new BlockItem(ModBlocks.COEUR_COLONIE.get(), p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<Item> SIFFLET = ITEMS.registerItem("sifflet", p -> new fr.wecraft.rebirth.monde.Objets.Sifflet(p.stacksTo(1)));
    public static final DeferredItem<Item> DOUBLURE = ITEMS.registerItem("doublure_thermique", p -> new fr.wecraft.rebirth.monde.Objets.Doublure(p.stacksTo(4)));
    public static final DeferredItem<Item> SONDE = ITEMS.registerItem("sonde_de_releve", p -> new fr.wecraft.rebirth.monde.Objets.Sonde(p.stacksTo(4).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CATALYSEUR = ITEMS.registerItem("catalyseur_boreal", p -> new fr.wecraft.rebirth.monde.Objets.Catalyseur(p.stacksTo(4).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** Blocs de salle : un objet chacun, dans l'ordre de l'onglet créatif. */
    public static final java.util.List<DeferredItem<BlockItem>> SALLES = ModBlocks.salles().stream().map(b -> ITEMS.registerSimpleBlockItem(b.getId().getPath(), b)).toList();
    public static final DeferredItem<Item> MODULE_ATLAS = ITEMS.registerItem("module_atlas", p -> new fr.wecraft.rebirth.salle.ModuleItem("atlas", p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<Item> MODULE_REACTEUR = ITEMS.registerItem("module_reacteur", p -> new fr.wecraft.rebirth.salle.ModuleItem("reacteur", p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<Item> MODULE_SAUT = ITEMS.registerItem("module_saut", p -> new fr.wecraft.rebirth.salle.ModuleItem("saut", p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<Item> MODULE_VIE = ITEMS.registerItem("module_vie", p -> new fr.wecraft.rebirth.salle.ModuleItem("vie", p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static java.util.List<DeferredItem<Item>> modules() { return java.util.List.of(MODULE_ATLAS, MODULE_REACTEUR, MODULE_SAUT, MODULE_VIE); }
    public static Item module(String salle) { return switch (salle) { case "atlas" -> MODULE_ATLAS.get(); case "reacteur" -> MODULE_REACTEUR.get(); case "saut" -> MODULE_SAUT.get(); default -> MODULE_VIE.get(); }; }
    public static java.util.List<DeferredItem<? extends Item>> objetsDesMondes() { return java.util.List.of(ANALYSEUR_TERRAIN, COEUR_COLONIE, SONDE, CATALYSEUR, DOUBLURE, SIFFLET); }
    public static java.util.List<DeferredItem<BlockItem>> giants() { return java.util.List.of(ATLAS_CORE, GRAVITY_CORE, FUSION_REACTOR, FUEL_CELL, BATTERY_BANK, INDUSTRIAL_ELECTROLYZER, ATMO_RECYCLER, HVAC, WATER_TANK, JUMP_DRIVE, ANTIMATTER_SYNTH, WASTE_COMPACTOR, BIOMASS_TANK, AMMONIA_CRACKER); }
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> BANDAGE = ITEMS.registerItem("bandage", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(16), fr.wecraft.rebirth.health.MedicalItem.Kind.BANDAGE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> SPLINT = ITEMS.registerItem("splint", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(8), fr.wecraft.rebirth.health.MedicalItem.Kind.SPLINT));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> MEDKIT = ITEMS.registerItem("medkit", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(4), fr.wecraft.rebirth.health.MedicalItem.Kind.MEDKIT));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> MORPHINE = ITEMS.registerItem("morphine", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(8), fr.wecraft.rebirth.health.MedicalItem.Kind.MORPHINE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> BLOOD_BAG = ITEMS.registerItem("blood_bag", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(4), fr.wecraft.rebirth.health.MedicalItem.Kind.BLOOD_BAG));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> SYRINGE = ITEMS.registerItem("syringe", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(16), fr.wecraft.rebirth.health.MedicalItem.Kind.SYRINGE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> BLOOD_SAMPLE = ITEMS.registerItem("blood_sample", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(1), fr.wecraft.rebirth.health.MedicalItem.Kind.BLOOD_SAMPLE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> MEDICINE = ITEMS.registerItem("medicine", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(8), fr.wecraft.rebirth.health.MedicalItem.Kind.MEDICINE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> ANALYSIS_REPORT = ITEMS.registerItem("analysis_report", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(1), fr.wecraft.rebirth.health.MedicalItem.Kind.REPORT));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> SWAB = ITEMS.registerItem("swab", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(16), fr.wecraft.rebirth.health.MedicalItem.Kind.SWAB));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> SWAB_SAMPLE = ITEMS.registerItem("swab_sample", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(1), fr.wecraft.rebirth.health.MedicalItem.Kind.SWAB_SAMPLE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> CULTURE = ITEMS.registerItem("culture", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(4), fr.wecraft.rebirth.health.MedicalItem.Kind.CULTURE));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> REAGENT = ITEMS.registerItem("reagent", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(32), fr.wecraft.rebirth.health.MedicalItem.Kind.REAGENT));
    public static final DeferredItem<fr.wecraft.rebirth.health.MedicalItem> VACCINE = ITEMS.registerItem("vaccine", p -> new fr.wecraft.rebirth.health.MedicalItem(p.stacksTo(8), fr.wecraft.rebirth.health.MedicalItem.Kind.VACCINE));
    public static final DeferredItem<fr.wecraft.rebirth.health.HazmatSuitItem> HAZMAT_HOOD = ITEMS.registerItem("hazmat_hood",
            p -> new fr.wecraft.rebirth.health.HazmatSuitItem(ModArmorMaterials.HAZMAT, net.minecraft.world.item.ArmorItem.Type.HELMET, p));
    public static final DeferredItem<fr.wecraft.rebirth.health.HazmatSuitItem> HAZMAT_SUIT = ITEMS.registerItem("hazmat_suit",
            p -> new fr.wecraft.rebirth.health.HazmatSuitItem(ModArmorMaterials.HAZMAT, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p));
    public static final DeferredItem<fr.wecraft.rebirth.health.HazmatSuitItem> HAZMAT_LEGGINGS = ITEMS.registerItem("hazmat_leggings",
            p -> new fr.wecraft.rebirth.health.HazmatSuitItem(ModArmorMaterials.HAZMAT, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, p));
    public static final DeferredItem<fr.wecraft.rebirth.health.HazmatSuitItem> HAZMAT_BOOTS = ITEMS.registerItem("hazmat_boots",
            p -> new fr.wecraft.rebirth.health.HazmatSuitItem(ModArmorMaterials.HAZMAT, net.minecraft.world.item.ArmorItem.Type.BOOTS, p));
}
