package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.item.LifepackItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RebirthMod.MODID);

    /** Torse de combinaison, réserve d'air pleine. */
    private static net.minecraft.world.item.ItemStack full(net.minecraft.world.item.Item i) {
        var s = new net.minecraft.world.item.ItemStack(i);
        fr.wecraft.rebirth.item.LifepackItem.setOxygen(s, fr.wecraft.rebirth.item.EvaSuitItem.capacity(s));
        return s;
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth"))
            .icon(() -> ModItems.VENT.get().getDefaultInstance())
            .displayItems((params, out) -> {
                out.accept(ModItems.MANUAL.get());
                out.accept(ModItems.ET_HELMET.get());
                out.accept(full(ModItems.ET_SUIT.get()));
                out.accept(ModItems.ET_LEGGINGS.get());
                out.accept(ModItems.ET_BOOTS.get());
                out.accept(ModItems.SUIT_PATCH.get());
                out.accept(ModItems.EVA_HELMET.get());
                { var jp = new net.minecraft.world.item.ItemStack(ModItems.JETPACK.get()); fr.wecraft.rebirth.suit.JetpackItem.setFuel(jp, fr.wecraft.rebirth.suit.JetpackItem.CAPACITY); out.accept(jp); }
                out.accept(full(ModItems.EVA_SUIT.get()));
                out.accept(ModItems.EVA_LEGGINGS.get());
                out.accept(ModItems.EVA_BOOTS.get());
                out.accept(ModItems.CHIP.get());
                out.accept(ModItems.VENT.get());
                out.accept(ModItems.TRANSFER_GRILLE.get());
                out.accept(ModItems.GAS_PIPE.get());
                out.accept(ModItems.AIR_DUCT.get());
                out.accept(ModItems.GAS_TANK.get());
                out.accept(ModItems.CRYO_TANK.get());
                out.accept(ModItems.ERGOL_CATALYST.get());
                out.accept(ModItems.CENTRIFUGE.get());
                out.accept(ModItems.LIFEPACK_COMPRESSOR.get());
                out.accept(ModItems.ANTIMATTER_TANK.get());
                out.accept(ModItems.ANTIMATTER_CAPSULE.get());
                out.accept(ModItems.COMLINK.get());
                out.accept(ModItems.MERIDIAN_COMPUTER.get());
                out.accept(ModItems.SCREEN.get());
                out.accept(ModItems.FLATSCREEN.get());
                out.accept(ModItems.TRANSPARENT_SCREEN.get());
                out.accept(ModItems.SCREEN_RELAY.get());
                out.accept(ModItems.SCREEN_LINKER.get());
                out.accept(ModItems.SPEAKER.get());
                out.accept(ModItems.MICROPHONE.get());
                out.accept(ModItems.FIRE_DETECTOR.get());
                out.accept(ModItems.FIRE_SUPPRESSOR.get());
                // Énergie et machines centrales
                out.accept(ModItems.TOOLKIT.get());
                out.accept(ModItems.REPAIR_PARTS.get());
                out.accept(ModItems.HULL_MODULE.get());
                out.accept(ModItems.HEATER.get());
                out.accept(ModItems.COOLER.get());
                out.accept(ModItems.BIOWASTE.get());
                out.accept(ModItems.FERTILIZER.get());
                out.accept(ModItems.SHIP_LIGHT.get());
                out.accept(ModItems.LIGHT_SWITCH.get());
                out.accept(ModItems.CARD_READER_UNLINKED.get());
                out.accept(ModItems.KEYPAD.get()); out.accept(ModItems.BIOMETRIC_READER.get()); out.accept(ModItems.MULTI_READER.get());
                out.accept(ModItems.SAFE.get()); out.accept(ModItems.SAFE_BIOMETRIC.get());
                out.accept(ModItems.MOTION_MODULE.get()); out.accept(ModItems.THERMITE_CHARGE.get());
                out.accept(ModItems.NETWORK_KEY.get());
                out.accept(ModItems.CARD_READER_MANAGED.get());
                out.accept(ModItems.ACCESS_CARD.get());
                out.accept(ModItems.CARD_HOLDER.get());
                out.accept(ModItems.EXTERIOR_SHUTTER.get());
                out.accept(ModItems.CAMERA.get());
                out.accept(ModItems.MERIDIAN_MODEL.get());
                out.accept(ModItems.HELM.get());
                out.accept(ModItems.BRIDGE_COMMAND_CHAIR.get());
                out.accept(ModItems.BRIDGE_NAVIGATION.get());
                out.accept(ModItems.BRIDGE_ENGINES.get());
                out.accept(ModItems.BRIDGE_SENSORS.get());
                out.accept(ModItems.BRIDGE_COMMS.get());
                out.accept(ModItems.BRIDGE_TACTICAL.get());
                out.accept(ModItems.BRIDGE_HOLOTABLE.get());
                out.accept(ModItems.BRIDGE_NAVIGATION_WIDE.get()); out.accept(ModItems.BRIDGE_ENGINES_WIDE.get()); out.accept(ModItems.BRIDGE_SENSORS_WIDE.get());
                out.accept(ModItems.BRIDGE_COMMS_WIDE.get()); out.accept(ModItems.BRIDGE_TACTICAL_WIDE.get());
                out.accept(ModItems.MORGUE.get());
                out.accept(ModItems.AUTOPSY_TABLE.get());
                out.accept(ModItems.BODY_BAG.get());
                out.accept(ModItems.DECK_METER.get());
                out.accept(ModItems.POWER_PANEL.get());
                out.accept(ModItems.FE_CONVERTER.get());
                out.accept(ModItems.FORCE_FIELD_GENERATOR.get());
                out.accept(ModItems.WATER_PIPE.get());
                ModItems.giants().forEach(g -> out.accept(g.get()));
                ModItems.modules().forEach(g -> out.accept(g.get()));
                out.accept(ModItems.EXOTITE_ORE.get());
                out.accept(ModItems.EXOTITE.get());
                out.accept(ModItems.AIRLOCK_PANEL.get());
                out.accept(ModItems.AIRLOCK_KIT_HUMAN.get()); out.accept(ModItems.AIRLOCK_KIT_DRONE.get()); out.accept(ModItems.AIRLOCK_KIT_SHIP.get());
                out.accept(ModItems.AIRLOCK_GATE_LATERAL.get()); out.accept(ModItems.AIRLOCK_GATE_RAMP.get());
                out.accept(ModItems.AIRLOCK_GATE_LIFT_UP.get()); out.accept(ModItems.AIRLOCK_GATE_LIFT_DOWN.get());
                out.accept(ModItems.AIRLOCK_HULL.get()); out.accept(ModItems.AIRLOCK_FRAME.get()); out.accept(ModItems.AIRLOCK_FLOOR.get());
                out.accept(ModItems.AIRLOCK_LIGHT.get()); out.accept(ModItems.AIRLOCK_PLATFORM.get());
                ModItems.workstations().forEach(w -> out.accept(w.get()));
                // Santé et laboratoire
                out.accept(ModItems.BANDAGE.get()); out.accept(ModItems.SPLINT.get()); out.accept(ModItems.MEDKIT.get());
                out.accept(ModItems.MORPHINE.get()); out.accept(ModItems.BLOOD_BAG.get()); out.accept(ModItems.SYRINGE.get());
                out.accept(ModItems.MICROSCOPE.get()); out.accept(ModItems.BLOOD_ANALYZER.get()); out.accept(ModItems.INCUBATOR.get()); out.accept(ModItems.ASSAY_BENCH.get()); out.accept(ModItems.PHARMA_SYNTHESIZER.get()); out.accept(ModItems.SWAB.get()); out.accept(ModItems.REAGENT.get());
                out.accept(ModItems.HAZMAT_HOOD.get()); out.accept(ModItems.HAZMAT_SUIT.get()); out.accept(ModItems.HAZMAT_LEGGINGS.get()); out.accept(ModItems.HAZMAT_BOOTS.get());
                out.accept(ModItems.EXTINGUISHER.get());
                out.accept(ModItems.INTRUSION_KIT.get());
                out.accept(ModItems.PORTABLE_CAMERA.get());
                out.accept(ModItems.DRONE.get());
                out.accept(ModItems.DISTRESS_BEACON.get());
                out.accept(ModItems.BEACON_PLAN.get());
                out.accept(ModItems.ZONE_MARKER.get());
                out.accept(ModItems.HULL_CUTTER.get());
                out.accept(ModItems.DRONE_REMOTE.get());
                out.accept(ModItems.MERIDIAN_LOCKER.get());
                out.accept(ModItems.MERIDIAN_RELAY.get());
                fr.wecraft.rebirth.door.DoorSizes.ITEMS.values().forEach(d -> out.accept(d.get()));
                out.accept(ModItems.SAFELINE_ANCHOR.get());
                out.accept(ModItems.SAFELINE.get());
                out.accept(ModItems.FILTER_CARTRIDGE.get());
                out.accept(ModItems.CLOGGED_FILTER.get());
                out.accept(ModItems.CARBON.get());
                out.accept(ModItems.GAS_CYLINDER.get());
                out.accept(ModItems.CRYO_BOTTLE.get());
                out.accept(ModItems.LIFEPACK.get());
                out.accept(LifepackItem.full());
            })
            .build());

    private ModCreativeTabs() {}

    /** Ajouts de l'onglet déco enregistrés par d'autres modules (portes NTM, fenêtres…). */
    public static final java.util.List<java.util.function.Consumer<CreativeModeTab.Output>> DECO_EXTRA = new java.util.ArrayList<>();

    /** Déco Rebirth : portes, fenêtres, éclairage, volets, postes de travail, mobilier, maquette. */
    /** Anciennes machines du circuit des gaz, devenues inutiles avec les réserves centrales : déco seulement, sans recette. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LEGACY = TABS.register("legacy_machines", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.legacy_machines"))
            .icon(() -> ModItems.COMPRESSOR.get().getDefaultInstance())
            .withTabsBefore(MAIN.getId())
            .displayItems((params, out) -> {
                out.accept(ModItems.COMPRESSOR.get());
                out.accept(ModItems.CONDENSER.get());
                out.accept(ModItems.BOTTLER.get());
                out.accept(ModItems.DEPRESSURIZER.get());
                out.accept(ModItems.DIRECTIONAL_PIPE.get());
            }).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DECO = TABS.register("deco", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.deco"))
            .icon(() -> ModItems.SHIP_LIGHT.get().getDefaultInstance())
            .withTabsBefore(MAIN.getId())
            .displayItems((params, out) -> {
                out.accept(ModItems.DOOR_TOOL.get());
                // Une porte par style et par taille (le tournevis ne sert plus qu'aux variantes de couleur)
                for (fr.wecraft.rebirth.door.DoorStyle stl : fr.wecraft.rebirth.door.DoorStyle.values())
                    for (int[] sz : fr.wecraft.rebirth.door.DoorSizes.SIZES) {
                        if (!stl.fits(sz[0], sz[1])) continue;
                        var it = fr.wecraft.rebirth.door.DoorSizes.item(sz[0], sz[1]);
                        if (it == null) continue;
                        net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(it);
                        st.set(ModDataComponents.DOOR_STYLE.get(), stl.name());
                        out.accept(st);
                    }
                // Modèles 3D repris de NTM Doors : porte de la bonne taille, style déjà choisi
                for (fr.wecraft.rebirth.door.NtmDoorData.Decl d : fr.wecraft.rebirth.door.NtmDoorData.ALL) {
                    var it = fr.wecraft.rebirth.door.DoorSizes.item(d.w(), d.h());
                    if (it == null) continue;
                    net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(it);
                    st.set(ModDataComponents.DOOR_STYLE.get(), "ntm:" + d.id());
                    out.accept(st);
                }
                fr.wecraft.rebirth.window.WindowItem.ITEMS.values().forEach(d -> out.accept(d.get()));
                out.accept(ModItems.DOOR_PLATE.get());
                out.accept(ModItems.SHIP_SIGN.get());
                out.accept(ModItems.MEMORIAL_PLAQUE.get());
                DECO_EXTRA.forEach(r -> r.accept(out));
                ModItems.GLOWSTICKS.forEach(d -> out.accept(d.get()));
                out.accept(ModItems.SHIP_LIGHT.get());
                out.accept(ModItems.LIGHT_SWITCH.get());
                out.accept(ModItems.EXTERIOR_SHUTTER.get());
                out.accept(ModItems.SCREEN.get());
                out.accept(ModItems.FLATSCREEN.get());
                out.accept(ModItems.TRANSPARENT_SCREEN.get());
                out.accept(ModItems.MERIDIAN_MODEL.get());
                ModItems.COMPUTER_SETUPS.values().forEach(d -> out.accept(d.get()));
                ModItems.modules().forEach(g -> out.accept(g.get())); ModItems.SALLES.forEach(g -> out.accept(g.get()));
                out.accept(ModItems.BRIDGE_COMMAND_CHAIR.get());
                out.accept(ModItems.BRIDGE_HOLOTABLE.get());
                out.accept(ModItems.BRIDGE_NAVIGATION_WIDE.get()); out.accept(ModItems.BRIDGE_ENGINES_WIDE.get()); out.accept(ModItems.BRIDGE_SENSORS_WIDE.get());
                out.accept(ModItems.BRIDGE_COMMS_WIDE.get()); out.accept(ModItems.BRIDGE_TACTICAL_WIDE.get());
                for (var f : ModItems.class.getFields()) {
                    if (!f.getName().startsWith("WORKSTATION_")) continue;
                    try { out.accept(((net.neoforged.neoforge.registries.DeferredItem<?>) f.get(null)).get()); } catch (ReflectiveOperationException ignored) { }
                }
                out.accept(ModItems.AUTOPSY_TABLE.get());
                out.accept(ModItems.MORGUE.get());
            })
            .build());

    /** Toiles d'identité visuelle (oriflammes, bannières, écussons) : des tableaux du jeu, un par format. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BRANDING = TABS.register("branding", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.branding"))
            .icon(() -> new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAINTING))
            .withTabsBefore(DECO.getId())
            .displayItems((params, out) -> {
                out.accept(ModItems.UNIT_PATCH.get());
                for (fr.wecraft.rebirth.display.HangingDesigns.Design d : fr.wecraft.rebirth.display.HangingDesigns.ALL) {
                    net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(ModItems.HANGING_DISPLAY.get());
                    st.set(ModDataComponents.DISPLAY.get(), d.id());
                    out.accept(st);
                }
                params.holders().lookup(Registries.PAINTING_VARIANT).ifPresent(reg -> {
                net.minecraft.resources.RegistryOps<net.minecraft.nbt.Tag> ops = params.holders().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
                reg.listElements()
                        .filter(h -> h.key().location().getNamespace().equals(RebirthMod.MODID))
                        .sorted(java.util.Comparator.comparing((net.minecraft.core.Holder.Reference<net.minecraft.world.entity.decoration.PaintingVariant> h) -> h.key().location().getPath()))
                        .forEach(h -> {
                            net.minecraft.world.item.component.CustomData data = net.minecraft.world.item.component.CustomData.EMPTY
                                    .update(ops, net.minecraft.world.entity.decoration.Painting.VARIANT_MAP_CODEC, h).getOrThrow()
                                    .update(t -> t.putString("id", "minecraft:painting"));
                            net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAINTING);
                            st.set(net.minecraft.core.component.DataComponents.ENTITY_DATA, data);
                            out.accept(st);
                        });
                });
            })
            .build());

    /** Armurerie : armes chargées, munitions, pièces, portique. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ARMORY = TABS.register("armory", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.armory"))
            .icon(() -> new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.weapon.WeaponItems.GUNS.get("ar7").get()))
            .withTabsBefore(BRANDING.getId())
            .displayItems((params, out) -> {
                for (var e : fr.wecraft.rebirth.weapon.WeaponItems.GUNS.entrySet()) {
                    var g = fr.wecraft.rebirth.weapon.Guns.gun(e.getKey());
                    net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(e.getValue().get());
                    st.set(ModDataComponents.GUN_MAG.get(), g.mag());
                    st.set(ModDataComponents.GUN_AMMO.get(), fr.wecraft.rebirth.weapon.Guns.ammoFor(g.caliber()).get(0).id());
                    out.accept(st);
                }
                for (var a : fr.wecraft.rebirth.weapon.WeaponItems.AMMO.values()) out.accept(a.get());
                out.accept(ModItems.HANDCUFFS.get());
                out.accept(ModItems.HANDCUFF_KEY.get());
                for (var p : fr.wecraft.rebirth.weapon.WeaponItems.PARTS.values()) out.accept(p.get());
                out.accept(fr.wecraft.rebirth.weapon.WeaponItems.SECURITY_GATE.get());
            })
            .build());

    /** Les quarante mondes : sols, roches, plantes et blocs à effet. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MONDES = TABS.register("mondes", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.mondes"))
            .icon(() -> new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.monde.Mondes.bloc("cristal_chronal")))
            .withTabsBefore(ARMORY.getId())
            .displayItems((params, out) -> { for (var o : ModItems.objetsDesMondes()) out.accept(o.get()); for (var b : fr.wecraft.rebirth.monde.Mondes.blocs()) out.accept(b.get()); })
            .build());

    /** Matières communes aux planètes : quinze teintes, huit formes. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MATIERES = TABS.register("matieres", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.matieres"))
            .icon(() -> net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RebirthMod.id("cristal_turquoise")).getDefaultInstance())
            .withTabsBefore(MONDES.getId())
            .displayItems((params, out) -> { for (var b : fr.wecraft.rebirth.monde.Mondes.matieres()) out.accept(b.get()); })
            .build());
}
