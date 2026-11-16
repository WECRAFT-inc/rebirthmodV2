package fr.wecraft.rebirth.gravitycore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.health.Gear;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Emplacements « puce » et « LIFEPACK » dans l'inventaire de survie, entre le joueur et la grille d'artisanat. */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuGearMixin extends AbstractContainerMenu {
    protected InventoryMenuGearMixin(MenuType<?> t, int id) { super(t, id); }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void rebirth$gear(Inventory inv, boolean active, Player owner, CallbackInfo ci) {
        Gear.Live s = new Gear.Live(owner);
        Gear.firstMenuSlot = this.slots.size();
        this.addSlot(new SlotItemHandler(s, Gear.CHIP, Gear.SURVIVAL_X, 8).setBackground(InventoryMenu.BLOCK_ATLAS, ResourceLocation.fromNamespaceAndPath("rebirth", "item/empty_slot_chip")));
        this.addSlot(new SlotItemHandler(s, Gear.LIFEPACK, Gear.SURVIVAL_X, 26).setBackground(InventoryMenu.BLOCK_ATLAS, ResourceLocation.fromNamespaceAndPath("rebirth", "item/empty_slot_lifepack")));
    }
}
