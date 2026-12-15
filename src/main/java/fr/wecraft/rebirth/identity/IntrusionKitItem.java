package fr.wecraft.rebirth.identity;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Boîtier d'intrusion : clic droit sur un ordinateur de bord pour lancer le piratage. */
public class IntrusionKitItem extends Item {
    public IntrusionKitItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel() instanceof net.minecraft.server.level.ServerLevel sl && fr.wecraft.rebirth.security.LockHack.hackable(sl, ctx.getClickedPos())) {
            if (ctx.getPlayer() instanceof ServerPlayer p) fr.wecraft.rebirth.security.LockHack.start(p, ctx.getClickedPos());
            return InteractionResult.CONSUME;
        }
        if (ctx.getLevel().isClientSide && ctx.getLevel().getBlockEntity(ctx.getClickedPos()) != null
                && (ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof fr.wecraft.rebirth.security.Lockable
                    || ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof fr.wecraft.rebirth.door.reader.CardReaderBlockEntity)) return InteractionResult.SUCCESS;
        if (ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof fr.wecraft.rebirth.camera.CameraBlock) {
            if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
            if (ctx.getPlayer() instanceof ServerPlayer p) fr.wecraft.rebirth.camera.CameraHack.start(p, ctx.getClickedPos());
            return InteractionResult.CONSUME;
        }
        if (!(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof fr.wecraft.rebirth.screen.MeridianComputerBlock)) return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (ctx.getPlayer() instanceof ServerPlayer p) Intrusion.start(p, ctx.getClickedPos());
        return InteractionResult.CONSUME;
    }

    /** Utilisé en l'air : brouilleur de communications (3 minutes, repérable au bout d'une minute). */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return net.minecraft.world.InteractionResultHolder.pass(st);
        if (!level.isClientSide && player instanceof ServerPlayer p) fr.wecraft.rebirth.damage.SystemFaults.startJammer(p);
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Clic droit sur un ordinateur de bord, puis restez à côté.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Sur une caméra : détourne son flux vers votre puce.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Sur un lecteur, un pavé ou un coffre : piratage (mini-jeu, restez à côté).").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Accroupi, clic droit en l'air : brouille les communications 3 minutes.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("L'ordinateur peut vous repérer avant la fin.").withStyle(ChatFormatting.DARK_RED));
    }
}
