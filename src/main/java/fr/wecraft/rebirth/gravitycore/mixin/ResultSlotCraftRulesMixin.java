package fr.wecraft.rebirth.gravitycore.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import fr.wecraft.rebirth.craft.CraftRules;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Recette de remplacement prise dans le résultat : les ingrédients sont consommés normalement (pas de recette vanilla). */
@Mixin(ResultSlot.class)
public abstract class ResultSlotCraftRulesMixin {
    @Shadow
    @Final
    private CraftingContainer craftSlots;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Redirect(method = "onTake", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRemainingItemsFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Lnet/minecraft/core/NonNullList;"))
    private NonNullList<ItemStack> rebirth$altRemainders(RecipeManager rm, RecipeType type, RecipeInput input, Level level) {
        if (!level.isClientSide && CraftRules.isAlt(craftSlots)) return CraftRules.altRemainders(input);
        return rm.getRemainingItemsFor(type, input, level);
    }
}
