package fr.wecraft.rebirth.window;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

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
import net.neoforged.neoforge.registries.DeferredItem;

/** Fenêtre de w×h cases, posée comme une porte (à plat sur un sol/plafond si l'on regarde vers le bas ou le haut : verrière). */
public class WindowItem extends Item {
    public static final Map<String, DeferredItem<WindowItem>> ITEMS = new LinkedHashMap<>();
    public final WindowKind kind;
    public final int w, h;

    public WindowItem(WindowKind kind, Properties p) { super(p); this.kind = kind; this.w = kind.w; this.h = kind.h; }

    @Nullable
    public static Item item(WindowKind k) {
        var d = ITEMS.get(k.id);
        return d == null ? null : d.get();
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
        Direction up = flat ? (normal == Direction.UP ? facing : facing.getOpposite()) : Direction.UP;
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = origin.relative(right, u).relative(up, v);
            BlockState s = level.getBlockState(q);
            if (!(s.canBeReplaced() || s.isAir()) || !level.isInWorldBounds(q)) {
                if (!level.isClientSide) player.displayClientMessage(Component.literal("Pas la place pour une fenêtre " + w + "×" + h + " (bloqué en " + q.toShortString() + ").").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        place(level, origin, kind, normal, right, up);
        if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    /** Pose une fenêtre complète (les cases doivent être libres). */
    public static WindowBlockEntity place(Level level, BlockPos origin, WindowKind kind, Direction normal, Direction right, Direction up) {
        int w = kind.w, h = kind.h;
        BlockState part = fr.wecraft.rebirth.registry.ModBlocks.WINDOW.get().defaultBlockState().setValue(WindowBlock.AXIS, normal.getAxis());
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) level.setBlock(origin.relative(right, u).relative(up, v), part, 2);
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++)
            if (level.getBlockEntity(origin.relative(right, u).relative(up, v)) instanceof WindowBlockEntity be) be.setController(origin);
        WindowBlockEntity c = level.getBlockEntity(origin) instanceof WindowBlockEntity x ? x : null;
        if (c != null) c.setup(kind, normal, right, up);
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = origin.relative(right, u).relative(up, v);
            level.sendBlockUpdated(q, part, part, 3);
            level.updateNeighborsAt(q, part.getBlock());
        }
        return c;
    }

    @Override
    public Component getName(ItemStack st) { return Component.literal(kind.label + " (" + w + "×" + h + ")"); }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Étanche, cadre en relief, rideau de lamelles intégré.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Clic droit : rideau. Colorant : teinter la vitre (seau d'eau : la nettoyer).").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Tournevis : finition du cadre.").withStyle(ChatFormatting.GRAY));
    }
}
