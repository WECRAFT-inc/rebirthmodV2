package fr.wecraft.rebirth.airlock;

import com.mojang.serialization.MapCodec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/** Cœur du sas : clic = état ; accroupi + clic main vide (créatif ou opérateur) = démonter tout le sas. */
public class AirlockCoreBlock extends BaseEntityBlock {
    public static final MapCodec<AirlockCoreBlock> CODEC = simpleCodec(AirlockCoreBlock::new);

    public AirlockCoreBlock(Properties p) { super(p); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

    @Nullable @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AirlockCoreBlockEntity(pos, state); }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == ModBlockEntities.AIRLOCK_CORE.get() ? (l, p, s, be) -> AirlockCoreBlockEntity.serverTick(l, p, s, (AirlockCoreBlockEntity) be) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel l) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof AirlockCoreBlockEntity c)) return InteractionResult.PASS;
        if (p.isShiftKeyDown() && (p.isCreative() || p.hasPermissions(2))) {
            AirlockGeo g = c.geo();
            if (g != null && !p.isCreative() && !c.handmade) {
                ItemStack kit = new ItemStack(g.w() * g.h() * g.d() > 200 ? fr.wecraft.rebirth.registry.ModItems.AIRLOCK_KIT_SHIP.get()
                        : g.w() * g.h() * g.d() > 40 ? fr.wecraft.rebirth.registry.ModItems.AIRLOCK_KIT_DRONE.get() : fr.wecraft.rebirth.registry.ModItems.AIRLOCK_KIT_HUMAN.get());
                AirlockKitItem.setDims(kit, g.w(), g.h(), g.d(), g.shape().ordinal());
                Block.popResource(l, pos, kit);
            }
            c.dismantle(l);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Sas démonté.").withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        p.displayClientMessage(c.status(l), true);
        return InteractionResult.CONSUME;
    }
}
