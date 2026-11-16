package fr.wecraft.rebirth.chip;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Éclairage de bord : un panneau lumineux qui suit l'ambiance du cycle (briefing, jour, relève, nuit, rapport) et vire à la
 * couleur de l'alerte, localement (alarme d'une pièce) ou dans tout le vaisseau (alerte générale). FACING = côté éclairé.
 */
public class ShipLightBlock extends DirectionalBlock {
    public enum Ambiance implements StringRepresentable {
        BRIEFING(14, 0xFFD9A0), JOUR(15, 0xF2F6FF), RELEVE(13, 0xFFC27A), NUIT(7, 0x5A78FF), RAPPORT(12, 0xFFB070), HORS(11, 0xC9D6E2),
        ALERTE_JAUNE(13, 0xFFD23A), ALERTE_ORANGE(13, 0xFF7A1A), ALERTE_ROUGE(12, 0xFF2A2A), ETEINT(0, 0x2A2E33);
        public final int light, color;
        Ambiance(int light, int color) { this.light = light; this.color = color; }
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final MapCodec<ShipLightBlock> CODEC = simpleCodec(ShipLightBlock::new);
    public static final EnumProperty<Ambiance> AMBIANCE = EnumProperty.create("ambiance", Ambiance.class);
    private static final VoxelShape[] SHAPES = new VoxelShape[6];
    static {
        SHAPES[Direction.DOWN.ordinal()] = Block.box(1, 14, 1, 15, 16, 15);
        SHAPES[Direction.UP.ordinal()] = Block.box(1, 0, 1, 15, 2, 15);
        SHAPES[Direction.NORTH.ordinal()] = Block.box(1, 1, 14, 15, 15, 16);
        SHAPES[Direction.SOUTH.ordinal()] = Block.box(1, 1, 0, 15, 15, 2);
        SHAPES[Direction.WEST.ordinal()] = Block.box(14, 1, 1, 16, 15, 15);
        SHAPES[Direction.EAST.ordinal()] = Block.box(0, 1, 1, 2, 15, 15);
    }

    public ShipLightBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(AMBIANCE, Ambiance.JOUR));
    }

    @Override protected MapCodec<? extends DirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, AMBIANCE); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace()).setValue(AMBIANCE, ShipLights.current(ctx.getLevel(), ctx.getClickedPos(), ctx.getClickedFace()));
    }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).ordinal()]; }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (level instanceof ServerLevel sl && !old.is(this)) ShipLights.add(sl, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (level instanceof ServerLevel sl && !now.is(this)) ShipLights.remove(sl, pos);
        super.onRemove(state, level, pos, now, moving);
    }
}
