package fr.wecraft.rebirth.registry;

import com.mojang.serialization.Codec;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(RebirthMod.MODID);

    /** Mélange gazeux contenu (bouteilles de gaz). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> GAS =
            COMPONENTS.registerComponentType("gas", b -> b.persistent(CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG));

    /** Puce d'identité : propriétaire (uuid), nom à bord, numéro de série. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> CHIP =
            COMPONENTS.registerComponentType("chip", b -> b.persistent(CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG));

    /** Oxygène sous pression d'un lifepack (mol). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> OXYGEN =
            COMPONENTS.registerComponentType("oxygen", b -> b.persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE));

    /** Liquide cryogénique contenu (bouteilles cryogéniques). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> FLUID =
            COMPONENTS.registerComponentType("fluid", b -> b.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));

    /** Matière noire stockée dans une cuve ramassée (g). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> ANTIMATTER =
            COMPONENTS.registerComponentType("antimatter", b -> b.persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE));

    private ModDataComponents() {}

    /** Combinaison EVA : charge de la batterie (0..1). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> SUIT_POWER =
            COMPONENTS.registerComponentType("suit_power", b -> b.persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE));
    /** Jetpack : ergol restant (mB). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> JET_FUEL =
            COMPONENTS.registerComponentType("jet_fuel", b -> b.persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE));

    /** Arme : cartouches dans le chargeur. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GUN_MAG =
            COMPONENTS.registerComponentType("gun_mag", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Arme : munition chargée (identifiant). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GUN_AMMO =
            COMPONENTS.registerComponentType("gun_ammo", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Toile suspendue : identifiant du dessin. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DISPLAY =
            COMPONENTS.registerComponentType("display", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Porte : style imposé à la pose (nom d'un DoorStyle, ou « ntm:<porte> » pour un modèle 3D repris de NTM Doors). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DOOR_STYLE =
            COMPONENTS.registerComponentType("door_style", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Porte posée à plat (au sol ou au plafond) au lieu de debout. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> DOOR_FLAT =
            COMPONENTS.registerComponentType("door_flat", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Écusson d'unité : dessin (forme;fond;bordure;motif;couleur;texte). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> UNIT_PATCH =
            COMPONENTS.registerComponentType("unit_patch", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
}
