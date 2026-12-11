package fr.wecraft.rebirth.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Maquette du Meridian à poser sur un bureau : modèle réduit tiré du schematic du vaisseau
 * (tools/models/meridian_model.py). Le socle tient dans le bloc ; la coque déborde de part et d'autre.
 */
public class ShipModelBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ShipModelBlock> CODEC = simpleCodec(ShipModelBlock::new);
    private static final VoxelShape NS = Shapes.or(Block.box(0, 0, 3, 16, 2, 13), Block.box(0, 2, 4.5, 16, 15, 11.5));
    private static final VoxelShape EW = Shapes.or(Block.box(3, 0, 0, 13, 2, 16), Block.box(4.5, 2, 0, 11.5, 15, 16));

    public ShipModelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // On voit la maquette de profil : le flanc fait face au joueur.
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }
}
