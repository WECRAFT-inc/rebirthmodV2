package fr.wecraft.rebirth.gravitycore.mixin.client;

import fr.wecraft.rebirth.gravitycore.mixin.SlotPosAccessor;
import fr.wecraft.rebirth.health.Gear;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/** En créatif, les emplacements puce et LIFEPACK forment une colonne à droite des armures (et non dans la barre d'objets). */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeGearMixin {
    @Inject(method = "selectTab", at = @At("TAIL"))
    private void rebirth$gear(CreativeModeTab tab, CallbackInfo ci) {
        var screen = (CreativeModeInventoryScreen) (Object) this;
        for (Slot s : screen.getMenu().slots) {
            if (!(s instanceof CreativeSlotWrapperAccessor w)) continue;
            int k = Gear.gearIndex(w.rebirth$target());
            if (k < 0) continue;
            ((SlotPosAccessor) s).rebirth$setX(Gear.CREATIVE_X);
            ((SlotPosAccessor) s).rebirth$setY(k == 0 ? 6 : 33);
        }
    }

    /**
     * Clic sur la puce ou le LIFEPACK/jetpack dans l'onglet inventaire du créatif : géré ici (prendre, poser, échanger,
     * clic maj vers l'inventaire), puis envoyé au serveur, qui l'accepte (CreativeGearSlotPacketMixin).
     */
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void rebirth$gearClick(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
        if (!(slot instanceof CreativeSlotWrapperAccessor w)) return;
        Slot target = w.rebirth$target();
        if (Gear.gearIndex(target) < 0) return;
        var screen = (CreativeModeInventoryScreen) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return;
        ItemStack carried = screen.getMenu().getCarried();
        ItemStack in = target.getItem();
        if (type == ClickType.QUICK_MOVE) {
            if (in.isEmpty()) { ci.cancel(); return; }
            ItemStack moved = in.copy();
            if (!mc.player.getInventory().add(moved)) { ci.cancel(); return; }
            target.set(ItemStack.EMPTY);
        } else if (type == ClickType.PICKUP || type == ClickType.SWAP || type == ClickType.CLONE) {
            if (type == ClickType.CLONE) { if (!in.isEmpty()) screen.getMenu().setCarried(in.copyWithCount(in.getMaxStackSize())); ci.cancel(); return; }
            if (carried.isEmpty()) {
                if (in.isEmpty()) { ci.cancel(); return; }
                screen.getMenu().setCarried(in.copy());
                target.set(ItemStack.EMPTY);
            } else {
                if (!target.mayPlace(carried)) { ci.cancel(); return; }
                ItemStack put = carried.copyWithCount(1);
                ItemStack rest = carried.copy(); rest.shrink(1);
                target.set(put);
                screen.getMenu().setCarried(rest.isEmpty() ? in.copy() : rest);
                if (!rest.isEmpty() && !in.isEmpty() && !mc.player.getInventory().add(in.copy())) mc.player.drop(in.copy(), true);
            }
        } else { ci.cancel(); return; }
        mc.gameMode.handleCreativeModeItemAdd(target.getItem(), target.index);
        ci.cancel();
    }
}
