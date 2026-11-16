package fr.wecraft.rebirth.registry;

import java.util.EnumMap;
import java.util.List;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, RebirthMod.MODID);

    /** Combinaison EVA : peu protectrice contre les coups, étanche contre le vide. Textures : textures/models/armor/eva_layer_1/2. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> EVA = MATERIALS.register("eva", () -> {
        EnumMap<ArmorItem.Type, Integer> def = new EnumMap<>(ArmorItem.Type.class);
        def.put(ArmorItem.Type.BOOTS, 1); def.put(ArmorItem.Type.LEGGINGS, 2); def.put(ArmorItem.Type.CHESTPLATE, 3);
        def.put(ArmorItem.Type.HELMET, 1); def.put(ArmorItem.Type.BODY, 3);
        return new ArmorMaterial(def, 8, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.WHITE_WOOL),
                List.of(new ArmorMaterial.Layer(RebirthMod.id("eva"))), 0f, 0f);
    });

    /** Protection sanitaire : filtre l'air et bloque le contact, ne protège ni des coups ni du vide. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HAZMAT = MATERIALS.register("hazmat", () -> {
        EnumMap<ArmorItem.Type, Integer> def = new EnumMap<>(ArmorItem.Type.class);
        def.put(ArmorItem.Type.BOOTS, 1); def.put(ArmorItem.Type.LEGGINGS, 1); def.put(ArmorItem.Type.CHESTPLATE, 2);
        def.put(ArmorItem.Type.HELMET, 1); def.put(ArmorItem.Type.BODY, 2);
        return new ArmorMaterial(def, 6, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
                List.of(new ArmorMaterial.Layer(RebirthMod.id("hazmat"))), 0f, 0f);
    });

    private ModArmorMaterials() {}
}
