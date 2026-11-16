package fr.wecraft.rebirth.identity;

import java.util.List;

import fr.wecraft.rebirth.client.uniform.UniformPainter;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Écusson d'unité : clic droit pour le dessiner (forme, couleurs, motif, sigle), accroupi + clic droit pour le
 * coudre sur la manche gauche de l'uniforme (sous l'écusson de mission) ou le retirer.
 */
public class UnitPatchItem extends Item {
    public UnitPatchItem(Properties p) { super(p); }

    public static String design(ItemStack st) { return st.getOrDefault(ModDataComponents.UNIT_PATCH.get(), ""); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        String d = design(st);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer sp) {
                if (d.isEmpty()) {
                    sp.displayClientMessage(Component.literal("Dessinez d'abord l'écusson (clic droit).").withStyle(ChatFormatting.GOLD), true);
                } else {
                    var data = sp.getPersistentData();
                    boolean same = data.getString(Uniforms.PATCH).equals(d);
                    if (same) data.remove(Uniforms.PATCH); else data.putString(Uniforms.PATCH, d);
                    Uniforms.broadcast(sp.server);
                    sp.displayClientMessage(Component.literal(same ? "Écusson d'unité décousu." : "Écusson d'unité cousu sur la manche gauche.").withStyle(ChatFormatting.AQUA), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
        if (level.isClientSide) fr.wecraft.rebirth.client.identity.UnitPatchScreen.open(hand == InteractionHand.OFF_HAND, d);
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack st) {
        String d = design(st);
        String[] p = d.split(";", -1);
        return p.length >= 6 && !p[5].isEmpty() ? Component.literal("Écusson d'unité « " + p[5] + " »") : super.getName(st);
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(design(st).isEmpty() ? "Vierge : clic droit pour le dessiner." : "Clic droit : modifier le dessin.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Accroupi + clic droit : coudre sur l'uniforme / retirer.").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Paquet client → serveur : nouveau dessin pour l'écusson tenu en main. */
    public record Edit(boolean offhand, String design) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(fr.wecraft.rebirth.RebirthMod.id("unit_patch_edit"));
        public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Edit> CODEC = net.minecraft.network.codec.StreamCodec.composite(
                net.minecraft.network.codec.ByteBufCodecs.BOOL, Edit::offhand, net.minecraft.network.codec.ByteBufCodecs.stringUtf8(200), Edit::design, Edit::new);
        @Override public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() { return TYPE; }

        public static void handle(ServerPlayer sp, Edit e) {
            ItemStack st = sp.getItemInHand(e.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (!(st.getItem() instanceof UnitPatchItem)) return;
            String d = UniformPainter.cleanPatch(e.design());
            if (d.isEmpty()) return;
            String old = UnitPatchItem.design(st);
            st.set(ModDataComponents.UNIT_PATCH.get(), d);
            // l'écusson porté suit le dessin s'il était cousu
            if (!old.isEmpty() && sp.getPersistentData().getString(Uniforms.PATCH).equals(old)) {
                sp.getPersistentData().putString(Uniforms.PATCH, d);
                Uniforms.broadcast(sp.server);
            }
        }
    }
}
