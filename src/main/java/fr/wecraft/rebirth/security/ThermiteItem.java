package fr.wecraft.rebirth.security;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Charge de thermite : ne se colle que sur une porte, un coffre ou un lecteur. */
public class ThermiteItem extends BlockItem {
    public ThermiteItem(Block b, Properties p) { super(b, p.stacksTo(4)); }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        var be = ctx.getLevel().getBlockEntity(ctx.getClickedPos());
        boolean target = be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity || be instanceof Lockable || be instanceof fr.wecraft.rebirth.door.reader.CardReaderBlockEntity;
        if (!target) {
            if (ctx.getPlayer() != null && !ctx.getLevel().isClientSide)
                ctx.getPlayer().displayClientMessage(Component.literal("La charge se colle sur une porte, un coffre ou un lecteur.").withStyle(ChatFormatting.GOLD), true);
            return net.minecraft.world.InteractionResult.FAIL;
        }
        return super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("À coller sur une porte, un coffre ou un lecteur.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Brûle 12 s puis détruit la serrure. Bruyant et visible.").withStyle(ChatFormatting.DARK_RED));
    }
}
