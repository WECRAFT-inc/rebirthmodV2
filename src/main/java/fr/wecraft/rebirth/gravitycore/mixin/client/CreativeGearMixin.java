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
}
