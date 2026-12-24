package fr.wecraft.rebirth.sign;

import java.util.List;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Plaque de porte : clic sur une porte (elle se fixe sur le battant) ou sur le mur à côté pour y graver un nom et une fonction ; accroupi : la retirer. */
public class DoorPlateItem extends Item {
    public DoorPlateItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        PressureDoorBlockEntity door = door(ctx.getLevel(), ctx.getClickedPos());
        if (door == null) {
            if (ctx.getLevel().isClientSide) return InteractionResult.PASS;
            if (ctx.getPlayer() != null) ctx.getPlayer().displayClientMessage(Component.literal("Plaque de porte : visez une porte du vaisseau, ou le mur juste à côté.").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (sp.isShiftKeyDown()) SignService.removeDoor(sp, door);
        else { int s = side(door, ctx.getClickedPos(), sp); SignService.openDoor(sp, door, s < 0 && door.plate() == null ? 3 : s); }
        return InteractionResult.CONSUME;
    }

    /** Porte visée, ou porte à côté du mur visé (jusqu'à deux blocs). */
    private static PressureDoorBlockEntity door(net.minecraft.world.level.Level l, net.minecraft.core.BlockPos at) {
        if (l.getBlockEntity(at) instanceof PressureDoorBlockEntity p) return p.controller();
        PressureDoorBlockEntity best = null;
        double bd = 9;
        for (var q : net.minecraft.core.BlockPos.betweenClosed(at.offset(-2, -2, -2), at.offset(2, 2, 2)))
            if (l.getBlockEntity(q) instanceof PressureDoorBlockEntity p && p.controller() != null && q.distSqr(at) < bd) { bd = q.distSqr(at); best = p.controller(); }
        return best;
    }

    /** Côté du mur visé, vu par le joueur (-1 : la porte elle-même). */
    private static int side(PressureDoorBlockEntity door, net.minecraft.core.BlockPos at, ServerPlayer p) {
        var d = at.subtract(door.getBlockPos());
        var r = door.right(); var u = door.up(); var n = door.normal();
        int x = d.getX() * r.getStepX() + d.getY() * r.getStepY() + d.getZ() * r.getStepZ(), y = d.getX() * u.getStepX() + d.getY() * u.getStepY() + d.getZ() * u.getStepZ();
        if (x >= 0 && x < door.width()) return y >= door.height() ? 2 : -1;
        var eye = p.position().subtract(net.minecraft.world.phys.Vec3.atCenterOf(door.getBlockPos()));
        boolean front = eye.x * n.getStepX() + eye.y * n.getStepY() + eye.z * n.getStepZ() >= 0;
        return (x >= door.width()) == front ? 0 : 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Clic sur une porte : plaque vissée dessus. Clic sur le mur à côté ou au-dessus : plaque au mur.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Accroupi : retirer la plaque.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
