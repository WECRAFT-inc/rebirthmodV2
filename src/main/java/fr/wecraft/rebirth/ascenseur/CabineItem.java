package fr.wecraft.rebirth.ascenseur;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** La cabine se pose au fond de la gaine, centrée sur le bloc visé, ses côtés ouverts devant et derrière soi. */
public class CabineItem extends Item {
    public CabineItem(Properties p) { super(p); }
    @Override public InteractionResult useOn(UseOnContext c) {
        if (c.getClickedFace() != Direction.UP || !(c.getLevel() instanceof ServerLevel l)) return c.getClickedFace() == Direction.UP ? InteractionResult.SUCCESS : InteractionResult.PASS;
        BlockPos p = c.getClickedPos(); double y = p.getY() + Math.max(0, l.getBlockState(p).getCollisionShape(l, p).max(Direction.Axis.Y)) - Ascenseur.SOL + 0.001; Vec3 v = new Vec3(p.getX() + .5, y, p.getZ() + .5);
        if (!l.noCollision(new AABB(v.x - 1.4, y + Ascenseur.SOL + .02, v.z - 1.4, v.x + 1.4, y + 2.9, v.z + 1.4))) { if (c.getPlayer() != null) c.getPlayer().displayClientMessage(Component.literal("Il faut une gaine de 3 × 3, trois blocs de haut.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.FAIL; }
        Ascenseur.poser(l, v, c.getHorizontalDirection().toYRot()); c.getItemInHand().consume(1, c.getPlayer()); l.playSound(null, p, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1); return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack st, TooltipContext c, List<Component> t, TooltipFlag f) { t.add(Component.literal("Gaine de 3 × 3. Une borne de palier à chaque étage.").withStyle(ChatFormatting.DARK_AQUA)); t.add(Component.literal("Clic sur la cabine : choisir l'étage. Accroupi + coup : démonter.").withStyle(ChatFormatting.DARK_GRAY)); }
}
