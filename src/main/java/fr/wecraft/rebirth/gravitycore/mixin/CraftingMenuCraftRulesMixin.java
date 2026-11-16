package fr.wecraft.rebirth.gravitycore.mixin;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.craft.CraftRules;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * Règles de fabrication de l'ordinateur de bord (établi et grille de l'inventaire) : recette d'origine refusée selon
 * le métier ou la personne, recettes de remplacement ajoutées.
 */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuCraftRulesMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void rebirth$craftRules(AbstractContainerMenu menu, Level level, Player player, CraftingContainer grid, ResultContainer result,
                                           @Nullable RecipeHolder<CraftingRecipe> recipe, CallbackInfo ci) {
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return;
        ItemStack cur = result.getItem(0), out = cur;
        CraftRules.markAlt(grid, false);
        if (!cur.isEmpty() && !CraftRules.originalAllowed(player, cur)) out = ItemStack.EMPTY;
        if (out.isEmpty()) {
            ItemStack alt = CraftRules.alternative(player, grid);
            if (!alt.isEmpty()) {
                out = alt;
                CraftRules.markAlt(grid, true);
                result.setRecipeUsed(null);
            }
        }
        if (out != cur) {
            result.setItem(0, out);
            menu.setRemoteSlot(0, out);
            sp.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, out));
        }
    }
}
