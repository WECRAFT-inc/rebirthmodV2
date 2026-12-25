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

    /** Chaque objet n'a qu'un onglet : le premier qui le prend le garde. Un onglet peut en montrer plusieurs variantes (portes, armes). */
    private static final java.util.Map<net.minecraft.world.item.Item, String> PRIS = new java.util.concurrent.ConcurrentHashMap<>();
    private static CreativeModeTab.DisplayItemsGenerator seul(String onglet, CreativeModeTab.DisplayItemsGenerator g) {
        return (params, out) -> g.accept(params, (st, v) -> {
            String q = PRIS.putIfAbsent(st.getItem(), onglet); if (q == null || q.equals(onglet)) out.accept(st, v); else RebirthMod.LOGGER.warn("REBIRTH_ONGLET {} est déjà dans l'onglet {}, pas dans {}", st.getItem(), q, onglet);
        });
    }
    private static DeferredHolder<CreativeModeTab, CreativeModeTab> onglet(String id, String nom, net.minecraft.resources.ResourceLocation avant, java.util.function.Supplier<net.minecraft.world.item.ItemStack> icone, CreativeModeTab.DisplayItemsGenerator g) {
        return TABS.register(id, () -> { var b = CreativeModeTab.builder().title(Component.translatable(nom)).icon(icone).displayItems(seul(id, g)); if (avant != null) b.withTabsBefore(avant); return b.build(); });
    }

    /** Utils : tout ce qui sert au fonctionnement du vaisseau, réseaux, machines, postes, sécurité, laboratoire. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = onglet("main", "itemGroup.rebirth", null, () -> ModItems.VENT.get().getDefaultInstance(), (params, out) -> {
                // Machines centrales
                ModItems.giants().forEach(g -> out.accept(g.get()));
                out.accept(ModItems.FORCE_FIELD_GENERATOR.get()); out.accept(ModItems.ERGOL_CATALYST.get()); out.accept(ModItems.ANTIMATTER_TANK.get()); out.accept(ModItems.GAS_TANK.get()); out.accept(ModItems.CRYO_TANK.get());
                out.accept(ModItems.CENTRIFUGE.get());
                out.accept(ModItems.LIFEPACK_COMPRESSOR.get());
                out.accept(ModItems.HEATER.get());
                out.accept(ModItems.COOLER.get());
                out.accept(ModItems.DISTRESS_BEACON.get());
                out.accept(ModItems.MERIDIAN_LOCKER.get());
                out.accept(ModItems.MERIDIAN_RELAY.get());
                // Réseaux
                out.accept(ModItems.POWER_PANEL.get());
                out.accept(ModItems.DECK_METER.get());
                out.accept(ModItems.FE_CONVERTER.get());
                out.accept(ModItems.VENT.get());
                out.accept(ModItems.TRANSFER_GRILLE.get());
                out.accept(ModItems.GAS_PIPE.get());
                out.accept(ModItems.AIR_DUCT.get());
                out.accept(ModItems.WATER_PIPE.get());
                out.accept(ModItems.HULL_MODULE.get());
                out.accept(ModItems.HULL_PATCH.get());
                // Ordinateur, écrans, postes
                out.accept(ModItems.MERIDIAN_COMPUTER.get());
                out.accept(ModItems.SCREEN.get());
                out.accept(ModItems.FLATSCREEN.get());
                out.accept(ModItems.TRANSPARENT_SCREEN.get());
                out.accept(ModItems.SCREEN_RELAY.get());
                ModItems.COMPUTER_SETUPS.values().forEach(d -> out.accept(d.get()));
                ModItems.workstations().forEach(w -> out.accept(w.get()));
                out.accept(ModItems.HELM.get());
                out.accept(ModItems.BRIDGE_COMMAND_CHAIR.get());
                out.accept(ModItems.BRIDGE_HOLOTABLE.get());
                out.accept(ModItems.BRIDGE_NAVIGATION.get());
                out.accept(ModItems.BRIDGE_ENGINES.get());
                out.accept(ModItems.BRIDGE_SENSORS.get());
                out.accept(ModItems.BRIDGE_COMMS.get());
                out.accept(ModItems.BRIDGE_TACTICAL.get());
                out.accept(ModItems.BRIDGE_NAVIGATION_WIDE.get());
                out.accept(ModItems.BRIDGE_ENGINES_WIDE.get());
                out.accept(ModItems.BRIDGE_SENSORS_WIDE.get());
                out.accept(ModItems.BRIDGE_COMMS_WIDE.get());
                out.accept(ModItems.BRIDGE_TACTICAL_WIDE.get());
                out.accept(ModItems.COMLINK.get());
                out.accept(ModItems.SPEAKER.get());
                out.accept(ModItems.MICROPHONE.get());
                // Sécurité et incendie
                out.accept(fr.wecraft.rebirth.weapon.WeaponItems.SECURITY_GATE.get());
                out.accept(ModItems.CAMERA.get());
                out.accept(ModItems.MOTION_MODULE.get());
                out.accept(ModItems.CARD_READER_UNLINKED.get());
                out.accept(ModItems.CARD_READER_MANAGED.get());
                out.accept(ModItems.KEYPAD.get());
                out.accept(ModItems.BIOMETRIC_READER.get());
                out.accept(ModItems.MULTI_READER.get());
                out.accept(ModItems.SAFE.get());
                out.accept(ModItems.SAFE_BIOMETRIC.get());
                out.accept(ModItems.FIRE_DETECTOR.get());
                out.accept(ModItems.FIRE_SUPPRESSOR.get());
                out.accept(ModItems.SAFELINE_ANCHOR.get());
                // Santé et laboratoire
                out.accept(ModItems.MICROSCOPE.get());
                out.accept(ModItems.BLOOD_ANALYZER.get());
                out.accept(ModItems.INCUBATOR.get());
                out.accept(ModItems.ASSAY_BENCH.get());
                out.accept(ModItems.PHARMA_SYNTHESIZER.get());
                out.accept(ModItems.AUTOPSY_TABLE.get());
                out.accept(ModItems.MORGUE.get());
                // Matières
                out.accept(ModItems.EXOTITE_ORE.get());
                out.accept(ModItems.EXOTITE.get());
                out.accept(ModItems.BIOWASTE.get());
                out.accept(ModItems.FERTILIZER.get());
                out.accept(ModItems.CARBON.get());
            });

    private ModCreativeTabs() {}

    /** Outils : ce que l'on porte sur soi, des armes aux combinaisons, des cartes d'accès aux bâtons lumineux. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ARMORY = onglet("armory", "itemGroup.rebirth.armory", MAIN.getId(), () -> ModItems.TOOLKIT.get().getDefaultInstance(), (params, out) -> {
                out.accept(ModItems.MANUAL.get());
                out.accept(ModItems.CHIP.get());
                out.accept(ModItems.ACCESS_CARD.get());
                out.accept(ModItems.CARD_HOLDER.get());
                out.accept(ModItems.NETWORK_KEY.get());
                out.accept(ModItems.TOOLKIT.get());
                out.accept(ModItems.REPAIR_PARTS.get());
                out.accept(ModItems.DOOR_TOOL.get());
                out.accept(ModItems.SCREEN_LINKER.get());
                out.accept(ModItems.HULL_CUTTER.get());
                out.accept(ModItems.EXTINGUISHER.get());
                out.accept(ModItems.INTRUSION_KIT.get());
                out.accept(ModItems.THERMITE_CHARGE.get());
                out.accept(ModItems.PORTABLE_CAMERA.get());
                out.accept(ModItems.DRONE.get());
                out.accept(ModItems.DRONE_REMOTE.get());
                out.accept(ModItems.BEACON_PLAN.get());
                out.accept(ModItems.ZONE_MARKER.get());
                out.accept(ModItems.SAFELINE.get());
                ModItems.GLOWSTICKS.forEach(d -> out.accept(d.get()));
                // Combinaisons et réserves d'air
                out.accept(ModItems.ET_HELMET.get()); out.accept(full(ModItems.ET_SUIT.get())); out.accept(ModItems.ET_LEGGINGS.get()); out.accept(ModItems.ET_BOOTS.get());
                out.accept(ModItems.EVA_HELMET.get()); out.accept(full(ModItems.EVA_SUIT.get())); out.accept(ModItems.EVA_LEGGINGS.get()); out.accept(ModItems.EVA_BOOTS.get());
                { var jp = new net.minecraft.world.item.ItemStack(ModItems.JETPACK.get()); fr.wecraft.rebirth.suit.JetpackItem.setFuel(jp, fr.wecraft.rebirth.suit.JetpackItem.CAPACITY); out.accept(jp); }
                out.accept(ModItems.HAZMAT_HOOD.get());
                out.accept(ModItems.HAZMAT_SUIT.get());
                out.accept(ModItems.HAZMAT_LEGGINGS.get());
                out.accept(ModItems.HAZMAT_BOOTS.get());
                out.accept(ModItems.SUIT_PATCH.get());
                out.accept(ModItems.LIFEPACK.get());
                out.accept(LifepackItem.full());
                out.accept(ModItems.FILTER_CARTRIDGE.get());
                out.accept(ModItems.CLOGGED_FILTER.get());
                out.accept(ModItems.GAS_CYLINDER.get());
                out.accept(ModItems.CRYO_BOTTLE.get());
                out.accept(ModItems.ANTIMATTER_CAPSULE.get());
                // Soins
                out.accept(ModItems.BANDAGE.get());
                out.accept(ModItems.SPLINT.get());
                out.accept(ModItems.MEDKIT.get());
                out.accept(ModItems.MORPHINE.get());
                out.accept(ModItems.BLOOD_BAG.get());
                out.accept(ModItems.SYRINGE.get());
                out.accept(ModItems.SWAB.get());
                out.accept(ModItems.REAGENT.get());
                out.accept(ModItems.BODY_BAG.get());
                // Armes chargées, munitions, pièces
                for (var e : fr.wecraft.rebirth.weapon.WeaponItems.GUNS.entrySet()) {
                    var g = fr.wecraft.rebirth.weapon.Guns.gun(e.getKey());
                    net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(e.getValue().get());
                    st.set(ModDataComponents.GUN_MAG.get(), g.mag());
                    st.set(ModDataComponents.GUN_AMMO.get(), fr.wecraft.rebirth.weapon.Guns.ammoFor(g.caliber()).get(0).id());
                    out.accept(st);
                }
                for (var a : fr.wecraft.rebirth.weapon.WeaponItems.AMMO.values()) out.accept(a.get());
                for (var p : fr.wecraft.rebirth.weapon.WeaponItems.PARTS.values()) out.accept(p.get());
                out.accept(ModItems.HANDCUFFS.get());
                out.accept(ModItems.HANDCUFF_KEY.get());
            });

    /** Portes et fenêtres : une porte par style et par taille, vitrages, volets, sas. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PORTES = onglet("portes", "itemGroup.rebirth.portes", ARMORY.getId(), () -> fr.wecraft.rebirth.door.DoorSizes.item(3, 3).getDefaultInstance(), (params, out) -> {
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
                fr.wecraft.rebirth.deco.Deco.TOUS.values().stream().filter(b -> b.o.equals("portes")).forEach(b -> out.accept(fr.wecraft.rebirth.deco.Deco.BLOCS.get(b.id).get()));
                out.accept(ModItems.EXTERIOR_SHUTTER.get());
                out.accept(ModItems.DOOR_PLATE.get());
                out.accept(ModItems.AIRLOCK_KIT_HUMAN.get());
                out.accept(ModItems.AIRLOCK_KIT_DRONE.get());
                out.accept(ModItems.AIRLOCK_KIT_SHIP.get());
                out.accept(ModItems.AIRLOCK_PANEL.get());
                out.accept(ModItems.AIRLOCK_GATE_LATERAL.get());
                out.accept(ModItems.AIRLOCK_GATE_RAMP.get());
                out.accept(ModItems.AIRLOCK_GATE_LIFT_UP.get());
                out.accept(ModItems.AIRLOCK_GATE_LIFT_DOWN.get());
                out.accept(ModItems.AIRLOCK_HULL.get());
                out.accept(ModItems.AIRLOCK_FRAME.get());
                out.accept(ModItems.AIRLOCK_FLOOR.get());
                out.accept(ModItems.AIRLOCK_LIGHT.get());
                out.accept(ModItems.AIRLOCK_PLATFORM.get());
            });

    /** Ajouts de l'onglet déco enregistrés par d'autres modules. */
    public static final java.util.List<java.util.function.Consumer<CreativeModeTab.Output>> DECO_EXTRA = new java.util.ArrayList<>();
    private static final java.util.List<String> RAYONS = java.util.List.of("mur", "sol", "plafond", "structure", "lumiere", "mess", "quartiers", "sanitaire", "soins", "soute", "technique", "vert", "signaux");

    /** Déco : parois, sols, plafonds, structure, éclairage, mobilier de chaque pièce. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DECO = onglet("deco", "itemGroup.rebirth.deco", PORTES.getId(), () -> ModItems.SHIP_LIGHT.get().getDefaultInstance(), (params, out) -> {
                ModItems.SALLES.forEach(g -> out.accept(g.get()));
                for (String r : RAYONS) { fr.wecraft.rebirth.deco.Deco.TOUS.values().stream().filter(b -> b.o.equals(r)).forEach(b -> out.accept(fr.wecraft.rebirth.deco.Deco.BLOCS.get(b.id).get())); if (r.equals("lumiere")) { out.accept(ModItems.SHIP_LIGHT.get()); out.accept(ModItems.LIGHT_SWITCH.get()); } }
                out.accept(ModItems.SHIP_SIGN.get());
                out.accept(ModItems.MEMORIAL_PLAQUE.get());
                out.accept(ModItems.MERIDIAN_MODEL.get());
                DECO_EXTRA.forEach(r -> r.accept(out));
            });

    /** Salles préfabriquées : machines, pièces de vie, bases de terrain. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SALLES = onglet("salles", "itemGroup.rebirth.salles", DECO.getId(), () -> ModItems.module("mess").getDefaultInstance(), (params, out) -> ModItems.modules().forEach(g -> out.accept(g.get())));

    /** Anciennes machines du circuit des gaz, devenues inutiles avec les réserves centrales : déco seulement, sans recette. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LEGACY = onglet("legacy_machines", "itemGroup.rebirth.legacy_machines", SALLES.getId(), () -> ModItems.COMPRESSOR.get().getDefaultInstance(), (params, out) -> {
                out.accept(ModItems.COMPRESSOR.get());
                out.accept(ModItems.CONDENSER.get());
                out.accept(ModItems.BOTTLER.get());
                out.accept(ModItems.DEPRESSURIZER.get());
                out.accept(ModItems.DIRECTIONAL_PIPE.get());
            });

    /** Icône de l'onglet : la bannière du Meridian. */
    private static net.minecraft.world.item.ItemStack meridien() { var st = new net.minecraft.world.item.ItemStack(ModItems.HANGING_DISPLAY.get()); st.set(ModDataComponents.DISPLAY.get(), "meridian_ecusson_2"); return st; }

    /** Toiles d'identité visuelle (oriflammes, bannières, écussons) : des tableaux du jeu, un par format. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BRANDING = TABS.register("branding", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.branding"))
            .icon(() -> meridien())
            .withTabsBefore(LEGACY.getId())
            .displayItems(seul("branding", (params, out) -> {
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
            }))
            .build());

    /** Les quarante mondes : sols, roches, plantes et blocs à effet. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MONDES = TABS.register("mondes", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.mondes"))
            .icon(() -> new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.monde.Mondes.bloc("cristal_chronal")))
            .withTabsBefore(BRANDING.getId())
            .displayItems(seul("mondes", (params, out) -> { for (var o : ModItems.objetsDesMondes()) out.accept(o.get()); for (var b : fr.wecraft.rebirth.monde.Mondes.blocs()) out.accept(b.get()); }))
            .build());

    /** Matières communes aux planètes : quinze teintes, huit formes. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MATIERES = TABS.register("matieres", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rebirth.matieres"))
            .icon(() -> net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RebirthMod.id("cristal_turquoise")).getDefaultInstance())
            .withTabsBefore(MONDES.getId())
            .displayItems(seul("matieres", (params, out) -> { for (var b : fr.wecraft.rebirth.monde.Mondes.matieres()) out.accept(b.get()); }))
            .build());
}
