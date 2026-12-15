package fr.wecraft.rebirth.screen;

import java.util.Locale;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Poste informatique en plusieurs blocs (modèles de NTM Doors) : bureau sur 2 ou 3 colonnes et ses écrans au-dessus
 * (un, deux, quatre, trois ou un mur de six). Clic sur n'importe quelle partie : la session de l'ordinateur ;
 * casser une partie démonte tout le poste. Les bureaux nus (sans écran) sont du mobilier.
 */
public class ComputerDeskBlock extends HorizontalDirectionalBlock {
    public enum Setup implements StringRepresentable {
        SINGLE(2, 2, "Poste informatique"), DUAL(3, 2, "Poste double écran"), QUAD(2, 2, "Poste à quatre écrans"),
        TRIPLE(3, 2, "Poste triple écran"), WALL(3, 3, "Poste de surveillance (six écrans)"), DESK2(2, 1, "Bureau (2 places)"), DESK3(3, 1, "Bureau (3 places)");
        public final int width, height; public final String label;
        Setup(int w, int h, String l) { width = w; height = h; label = l; }
        public boolean computer() { return height > 1; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        /** Colonnes occupées (gauche → droite). */
        public Column[] columns() { return width == 2 ? new Column[]{Column.LEFT, Column.RIGHT} : Column.values(); }
    }

    public enum Layer implements StringRepresentable {
        BOTTOM, MIDDLE, TOP;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public enum Column implements StringRepresentable {
        LEFT(-1), CENTER(0), RIGHT(1);
        public final int dx;
        Column(int dx) { this.dx = dx; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Setup> SETUP = EnumProperty.create("setup", Setup.class);
    public static final EnumProperty<Layer> LAYER = EnumProperty.create("layer", Layer.class);
    public static final EnumProperty<Column> COLUMN = EnumProperty.create("column", Column.class);
    public static final MapCodec<ComputerDeskBlock> CODEC = simpleCodec(ComputerDeskBlock::new);

    public ComputerDeskBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SETUP, Setup.SINGLE).setValue(LAYER, Layer.BOTTOM).setValue(COLUMN, Column.LEFT));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, SETUP, LAYER, COLUMN); }

    /** Décalage monde d'une colonne (colonne -1 à gauche, comme dans NTM : axe x local tourné selon FACING). */
    public static BlockPos offset(Direction facing, Column c, Layer l) {
        Direction right = facing.getCounterClockWise();
        return BlockPos.ZERO.relative(right, -c.dx).above(l.ordinal());
    }

    /** Ancre du poste : bas de la première colonne. */
    public static BlockPos anchor(BlockState s, BlockPos pos) {
        Direction f = s.getValue(FACING);
        BlockPos rel = offset(f, s.getValue(COLUMN), s.getValue(LAYER));
        BlockPos origin = pos.subtract(rel);
        Setup st = s.getValue(SETUP);
        return origin.offset(offset(f, st.columns()[0], Layer.BOTTOM));
    }

    /** Toutes les cases du poste. */
    public static java.util.List<BlockPos> cells(BlockState s, BlockPos pos) {
        Direction f = s.getValue(FACING);
        BlockPos origin = pos.subtract(offset(f, s.getValue(COLUMN), s.getValue(LAYER)));
        java.util.List<BlockPos> l = new java.util.ArrayList<>();
        Setup st = s.getValue(SETUP);
        for (Column c : st.columns()) for (int y = 0; y < st.height; y++) l.add(origin.offset(offset(f, c, Layer.values()[y])));
        return l;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(LAYER) == Layer.BOTTOM ? Block.box(0, 0, 0, 16, 16, 16) : Block.box(0, 0, 1, 16, 13, 15);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(SETUP).computer()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) ComputerSessions.begin(sp, anchor(state, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            for (BlockPos q : cells(state, pos))
                if (!q.equals(pos) && level.getBlockState(q).is(this)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
            if (!player.getAbilities().instabuild) {
                var it = fr.wecraft.rebirth.registry.ModItems.computerSetup(state.getValue(SETUP));
                if (it != null) popResource(level, pos, new ItemStack(it));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Objet de pose d'un poste complet. */
    public static class SetupItem extends net.minecraft.world.item.Item {
        public final Setup setup;
        public SetupItem(Setup s, Properties p) { super(p); setup = s; }

        @Override
        public net.minecraft.network.chat.Component getName(ItemStack st) { return net.minecraft.network.chat.Component.literal(setup.label); }

        @Override
        public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
            Level level = ctx.getLevel();
            Player p = ctx.getPlayer();
            if (p == null) return InteractionResult.PASS;
            BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (!level.getBlockState(ctx.getClickedPos()).canBeReplaced()) at = ctx.getClickedPos().relative(ctx.getClickedFace());
            else at = ctx.getClickedPos();
            Direction f = p.getDirection().getOpposite();
            Block b = fr.wecraft.rebirth.registry.ModBlocks.COMPUTER_DESK.get();
            // la première colonne est posée sur la case visée, les autres partent vers la droite du joueur
            BlockPos origin = at.subtract(offset(f, setup.columns()[0], Layer.BOTTOM));
            java.util.List<BlockPos> cells = new java.util.ArrayList<>();
            for (Column c : setup.columns()) for (int y = 0; y < setup.height; y++) cells.add(origin.offset(offset(f, c, Layer.values()[y])));
            for (BlockPos q : cells) if (!level.getBlockState(q).canBeReplaced() || !level.isInWorldBounds(q)) {
                if (!level.isClientSide) p.displayClientMessage(net.minecraft.network.chat.Component.literal("Pas la place : il faut " + setup.width + " × " + setup.height + " blocs libres.").withStyle(net.minecraft.ChatFormatting.GOLD), true);
                return InteractionResult.FAIL;
            }
            if (level.isClientSide) return InteractionResult.SUCCESS;
            for (Column c : setup.columns()) for (int y = 0; y < setup.height; y++)
                level.setBlock(origin.offset(offset(f, c, Layer.values()[y])), b.defaultBlockState().setValue(FACING, f).setValue(SETUP, setup).setValue(LAYER, Layer.values()[y]).setValue(COLUMN, c), 3);
            if (!p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
            level.playSound(null, at, net.minecraft.sounds.SoundEvents.WOOD_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
            return InteractionResult.CONSUME;
        }
    }
}
