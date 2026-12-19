package fr.wecraft.rebirth.door;

import java.util.List;

import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Porte pressurisée prête à poser. Vue de face, elle part de la case visée et s'étend vers la droite et vers le haut.
 * En visant le sol ou le plafond de très haut ou de très bas, elle se pose à plat (trappe), vers l'avant et la droite.
 */
public class PressureDoorItem extends Item {
    public final int w, h;

    public PressureDoorItem(int w, int h, Properties properties) {
        super(properties);
        this.w = w;
        this.h = h;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPlaceContext place = new BlockPlaceContext(ctx);
        BlockPos origin = place.getClickedPos();
        Direction facing = player.getDirection();
        boolean flat = Math.abs(player.getXRot()) > 60 && ctx.getClickedFace().getAxis() == Direction.Axis.Y;
        Direction normal = flat ? ctx.getClickedFace() : facing.getOpposite();
        Direction right = facing.getClockWise();
        Direction up = flat ? (normal == Direction.UP ? facing : facing.getOpposite()) : Direction.UP; // repère direct (droite × haut = normale)
        // Toutes les cases doivent être libres.
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = origin.relative(right, u).relative(up, v);
            BlockState s = level.getBlockState(q);
            if (!(s.canBeReplaced() || s.isAir()) || !level.isInWorldBounds(q)) {
                if (!level.isClientSide) player.displayClientMessage(Component.translatable("door.rebirth.no_room", w, h, q.toShortString()).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockState part = ModBlocks.PRESSURE_DOOR.get().defaultBlockState().setValue(PressureDoorBlock.AXIS, normal.getAxis());
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) level.setBlock(origin.relative(right, u).relative(up, v), part, 2);
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = origin.relative(right, u).relative(up, v);
            if (level.getBlockEntity(q) instanceof PressureDoorBlockEntity be) be.setController(origin);
        }
        if (level.getBlockEntity(origin) instanceof PressureDoorBlockEntity c) {
            c.setupController(Doors.nextId(level), w, h, normal, right, up);
            String preset = ctx.getItemInHand().get(fr.wecraft.rebirth.registry.ModDataComponents.DOOR_STYLE.get());
            if (preset != null) c.applyStyle(preset);
        }
        // Mise à jour des voisins (étanchéité) une fois la porte complète.
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = origin.relative(right, u).relative(up, v);
            level.sendBlockUpdated(q, part, part, 3);
            level.updateNeighborsAt(q, part.getBlock());
        }
        if (level.getBlockEntity(origin) instanceof PressureDoorBlockEntity c)
            player.displayClientMessage(Component.translatable("door.rebirth.placed", c.doorId(), w, h).withStyle(ChatFormatting.AQUA), true);
        if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getName(ItemStack stack) {
        String preset = stack.get(fr.wecraft.rebirth.registry.ModDataComponents.DOOR_STYLE.get());
        if (preset != null && preset.startsWith("ntm:")) {
            NtmDoorData.Decl d = NtmDoorData.byId(preset.substring(4));
            if (d != null) return Component.literal(d.name() + " (" + w + "×" + h + ")");
        } else if (preset != null) {
            try {
                DoorStyle st = DoorStyle.valueOf(preset);
                return Component.literal((w == 1 && h == 1 ? "Trappe " : "Porte ") + st.label.toLowerCase(java.util.Locale.ROOT) + " (" + w + "×" + h + ")");
            } catch (IllegalArgumentException ignored) {}
        }
        return w == 1 && h == 1 ? Component.translatable("item.rebirth.pressure_hatch") : Component.translatable("item.rebirth.pressure_door", w, h);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("door.rebirth.tip").withStyle(ChatFormatting.GRAY));
    }
}
