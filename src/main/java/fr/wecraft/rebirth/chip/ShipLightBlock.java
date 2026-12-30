package fr.wecraft.rebirth.chip;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
        ALERTE_JAUNE(13, 0xFFD23A), ALERTE_ORANGE(13, 0xFF7A1A), ALERTE_ROUGE(12, 0xFF2A2A), ETEINT(0, 0x2A2E33),
        /** Courant de secours ; feu dans la pièce ; pièce qui se vide ou sans air ; extinction à l'azote. */
        SECOURS(7, 0xE0402E), INCENDIE(13, 0xFF5A1E), VIDE(10, 0x4A7CFF), AZOTE(12, 0xA8F0FF),
        /** A.T.L.A.S. : hors de contrôle ; éteint, vaisseau en manuel. */
        ATLAS(10, 0xE8204E), MANUEL(6, 0x8E9BAA),
        /** Creux d'un clignotement, de la même famille de couleur. */
        BAS_ROUGE(3, 0x6A1A14), BAS_AMBRE(4, 0x6E4C12), BAS_BLEU(3, 0x1E3074);
        public final int light, color;
        Ambiance(int light, int color) { this.light = light; this.color = color; }
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final MapCodec<ShipLightBlock> CODEC = simpleCodec(ShipLightBlock::new);
    public static final EnumProperty<Ambiance> AMBIANCE = EnumProperty.create("ambiance", Ambiance.class);
    /** Lumière d'un bloc qui, au plus fort, éclaire à {@code max} : il baisse avec l'ambiance, sans jamais disparaître tant qu'elle éclaire. */
    public static int lueur(BlockState s, int max) { int l = s.getValue(AMBIANCE).light; return l == 0 ? 0 : Math.max(1, Math.round(l * max / 15f)); }

    /** Bloc plein qui éclaire (lumière de sas) : aucune orientation, le reste comme les autres. */
    public static class Plein extends Block {
        public Plein(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(AMBIANCE, Ambiance.JOUR)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AMBIANCE); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean m) { super.onPlace(s, l, p, old, m); ShipLights.pose(s, l, p, old); }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean m) { ShipLights.retire(s, l, p, now); super.onRemove(s, l, p, now, m); }
    }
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
        return defaultBlockState().setValue(FACING, ctx.getClickedFace()).setValue(AMBIANCE, ShipLights.current(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState().setValue(FACING, ctx.getClickedFace())));
    }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).ordinal()]; }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        ShipLights.pose(state, level, pos, old);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        ShipLights.retire(state, level, pos, now);
        super.onRemove(state, level, pos, now, moving);
    }
}
