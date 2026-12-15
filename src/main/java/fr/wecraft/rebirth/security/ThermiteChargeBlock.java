package fr.wecraft.rebirth.security;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Charge de thermite collée sur une porte, un coffre ou un lecteur : elle brûle 12 s (gerbes d'étincelles, métal en
 * fusion) puis détruit la serrure — porte forcée ouverte, coffre ouvert, lecteur fondu.
 */
public class ThermiteChargeBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = DirectionalBlock.FACING;

    public ThermiteChargeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(ThermiteChargeBlock::new); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getClickedFace()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ThermiteChargeBlockEntity(pos, state); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(FACING)) {
            case NORTH -> Block.box(4, 4, 13, 12, 12, 16);
            case SOUTH -> Block.box(4, 4, 0, 12, 12, 3);
            case WEST -> Block.box(13, 4, 4, 16, 12, 12);
            case EAST -> Block.box(0, 4, 4, 3, 12, 12);
            case UP -> Block.box(4, 0, 4, 12, 3, 12);
            case DOWN -> Block.box(4, 13, 4, 12, 16, 12);
        };
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, fr.wecraft.rebirth.registry.ModBlockEntities.THERMITE.get(), ThermiteChargeBlockEntity::tick);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        Direction f = state.getValue(FACING);
        double x = pos.getX() + 0.5 - f.getStepX() * 0.4, y = pos.getY() + 0.5 - f.getStepY() * 0.4, z = pos.getZ() + 0.5 - f.getStepZ() * 0.4;
        for (int i = 0; i < 6; i++)
            level.addParticle(i % 2 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, x, y, z,
                    (r.nextDouble() - 0.5) * 0.25 + f.getStepX() * 0.15, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.25 + f.getStepZ() * 0.15);
        level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.3, z, 0, 0.05, 0);
        if (r.nextInt(4) == 0) level.playLocalSound(x, y, z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.2f, 1.6f, false);
    }
}
