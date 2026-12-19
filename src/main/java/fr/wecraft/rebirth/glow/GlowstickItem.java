package fr.wecraft.rebirth.glow;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Bâton lumineux (comme dans Subnautica) : on le plie, on le lance, il éclaire autour de lui pendant 5 minutes. */
public class GlowstickItem extends Item {
    public final int color;
    public final String colorName;

    public GlowstickItem(int color, String colorName, Properties p) { super(p.stacksTo(16)); this.color = color; this.colorName = colorName; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.5f, 1.8f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.7f);
        if (!level.isClientSide) {
            GlowstickEntity e = new GlowstickEntity(level, player, st.copyWithCount(1));
            e.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, player.isShiftKeyDown() ? 0.45f : 1.0f, 1.5f);
            level.addFreshEntity(e);
        }
        player.getCooldowns().addCooldown(this, 8);
        if (!player.getAbilities().instabuild) st.shrink(1);
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Clic droit : plier et lancer (accroupi : poser devant soi).").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Éclaire " + colorName + " pendant 5 minutes, aussi sous l'eau.").withStyle(ChatFormatting.GRAY));
    }
}
