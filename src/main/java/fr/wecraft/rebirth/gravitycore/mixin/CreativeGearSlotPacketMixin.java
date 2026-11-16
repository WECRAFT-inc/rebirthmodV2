package fr.wecraft.rebirth.gravitycore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.health.Gear;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * En créatif, l'inventaire est géré par le client, qui envoie le contenu de chaque emplacement modifié. Le serveur
 * vanilla n'accepte que les emplacements 1 à 45 : la puce et le LIFEPACK posés dans leurs emplacements (46, 47)
 * étaient donc ignorés et disparaissaient. On les accepte ici.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativeGearSlotPacketMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleSetCreativeModeSlot", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"), cancellable = true)
    private void rebirth$gearSlot(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        int n = packet.slotNum();
        if (!player.hasInfiniteMaterials() || n < 0 || n >= player.inventoryMenu.slots.size()) return;
        Slot s = player.inventoryMenu.getSlot(n);
        if (Gear.gearIndex(s) < 0) return;
        ItemStack st = packet.itemStack();
        if (st.isEmpty() || s.mayPlace(st)) {
            s.setByPlayer(st.copy());
            player.inventoryMenu.setRemoteSlot(n, st.copy());
        }
        player.inventoryMenu.broadcastChanges();
        ci.cancel();
    }
}
