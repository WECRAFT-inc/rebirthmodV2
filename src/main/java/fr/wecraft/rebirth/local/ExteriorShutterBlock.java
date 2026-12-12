package fr.wecraft.rebirth.local;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rideau extérieur à lamelles, posé dehors contre une fenêtre (FACING = vers l'extérieur). Fermé : un tablier de lamelles
 * horizontales masque la vitre ; ouvert : il remonte dans son caisson. Les rideaux voisins (même plan, même sens) se
 * raccordent en un seul grand tablier et s'ouvrent ou se ferment ensemble : par un interrupteur relié à la trousse, un
 * signal de redstone (bouton) sur l'un d'eux, ou un clic droit.
 */
public class ExteriorShutterBlock extends Block {
    public static final MapCodec<ExteriorShutterBlock> CODEC = simpleCodec(ExteriorShutterBlock::new);
    /** Vers l'extérieur (6 directions : vitres verticales, verrières et hublots de sol). */
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.FACING;
    /** Rideau posé à plat (FACING haut/bas) : côté du caisson dans le plan de la vitre. */
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty ROLL = net.minecraft.world.level.block.state.properties.DirectionProperty.create("roll", Direction.Plane.HORIZONTAL);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Part de la case couverte par les lamelles, en quarts (4 = fermé, 0 = ouvert) : sert à l'animation. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty COVER = net.minecraft.world.level.block.state.properties.IntegerProperty.create("cover", 0, 4);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Raccords : même tablier au-dessus, en dessous, à gauche (sens antihoraire de FACING), à droite (sens horaire). */
    public static final BooleanProperty UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");
    static final int MAX_GROUP = 512;

    /* Repère du rideau : « haut » (vers le caisson) et « droite » dans le plan de la vitre. */
    public static Direction upOf(BlockState s) { Direction f = s.getValue(FACING); return f.getAxis().isHorizontal() ? Direction.UP : s.getValue(ROLL); }
    static Direction rightOf(Direction f, Direction u) {
        var a = f.getNormal(); var b = u.getNormal();
        Direction d = Direction.fromDelta(a.getY() * b.getZ() - a.getZ() * b.getY(), a.getZ() * b.getX() - a.getX() * b.getZ(), a.getX() * b.getY() - a.getY() * b.getX());
        return d == null ? Direction.EAST : d;
    }
    static Direction rightOf(BlockState s) { return rightOf(s.getValue(FACING), upOf(s)); }

    private static final java.util.Map<Integer, VoxelShape[]> SHAPES = new java.util.concurrent.ConcurrentHashMap<>();
    /** Boîte exprimée dans le repère « nord » (vitre au sud, caisson en haut) placée dans le repère du rideau. */
    private static VoxelShape place(double x0, double y0, double z0, double x1, double y1, double z1, Direction f, Direction u) {
        Direction r = rightOf(f, u);
        double[][] c = new double[8][];
        int k = 0;
        for (double x : new double[] {x0 / 16, x1 / 16}) for (double y : new double[] {y0 / 16, y1 / 16}) for (double z : new double[] {z0 / 16, z1 / 16}) {
            double[] w = new double[3];
            for (int a = 0; a < 3; a++) {
                int rn = a == 0 ? r.getStepX() : a == 1 ? r.getStepY() : r.getStepZ();
                int un = a == 0 ? u.getStepX() : a == 1 ? u.getStepY() : u.getStepZ();
                int fn = a == 0 ? f.getStepX() : a == 1 ? f.getStepY() : f.getStepZ();
                w[a] = 0.5 + (x - .5) * rn + (y - .5) * un - (z - .5) * fn;
            }
            c[k++] = w;
        }
        double[] mn = {1, 1, 1}, mx = {0, 0, 0};
        for (double[] w : c) for (int a = 0; a < 3; a++) { mn[a] = Math.min(mn[a], w[a]); mx[a] = Math.max(mx[a], w[a]); }
        return Shapes.box(mn[0], mn[1], mn[2], mx[0], mx[1], mx[2]);
    }
    private static VoxelShape[] shapes(Direction f, Direction u) {
        return SHAPES.computeIfAbsent(f.ordinal() * 6 + u.ordinal(), k -> new VoxelShape[] {place(0, 0, 13, 16, 16, 16, f, u), place(0, 13, 11, 16, 16, 16, f, u),
                place(0, 0, 13, 2, 16, 16, f, u), place(14, 0, 13, 16, 16, 16, f, u)});
    }

    public ExteriorShutterBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ROLL, Direction.NORTH).setValue(OPEN, false).setValue(POWERED, false)
                .setValue(UP, false).setValue(DOWN, false).setValue(LEFT, false).setValue(RIGHT, false).setValue(COVER, 4));
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ROLL, OPEN, POWERED, UP, DOWN, LEFT, RIGHT, COVER); }

    @Override protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))).setValue(ROLL, r.rotate(s.getValue(ROLL))); }
    @Override protected BlockState mirror(BlockState s, net.minecraft.world.level.block.Mirror m) { return s.setValue(FACING, m.mirror(s.getValue(FACING))).setValue(ROLL, m.mirror(s.getValue(ROLL))); }

    /** Les quatre voisins du même tablier : haut, bas, droite, gauche dans le plan de la vitre. */
    static Direction[] around(BlockState s) { Direction u = upOf(s), r = rightOf(s); return new Direction[] {u, u.getOpposite(), r, r.getOpposite()}; }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // Posé contre la face cliquée : vitre verticale, verrière (dessus) ou hublot de sol (dessous).
        Direction f = ctx.getClickedFace();
        BlockState s = defaultBlockState().setValue(FACING, f).setValue(ROLL, ctx.getHorizontalDirection());
        // Un rideau posé à côté d'un tablier existant prend son sens et son état
        for (Direction d : Direction.values()) {
            if (d.getAxis() == f.getAxis()) continue;
            BlockState n = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d));
            if (n.is(this) && n.getValue(FACING) == f) { s = s.setValue(ROLL, n.getValue(ROLL)).setValue(OPEN, n.getValue(OPEN)).setValue(COVER, n.getValue(OPEN) ? 0 : 4); break; }
        }
        return connect(ctx.getLevel(), ctx.getClickedPos(), s);
    }

    public static BlockState connect(BlockGetter level, BlockPos pos, BlockState s) {
        Direction[] a = around(s);
        return s.setValue(UP, same(level, pos.relative(a[0]), s)).setValue(DOWN, same(level, pos.relative(a[1]), s))
                .setValue(LEFT, same(level, pos.relative(a[3]), s)).setValue(RIGHT, same(level, pos.relative(a[2]), s));
    }

    private static boolean same(BlockGetter level, BlockPos p, BlockState s) {
        BlockState n = level.getBlockState(p);
        return n.getBlock() instanceof ExteriorShutterBlock && n.getValue(FACING) == s.getValue(FACING)
                && (s.getValue(FACING).getAxis().isHorizontal() || n.getValue(ROLL) == s.getValue(ROLL));
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction dir, BlockState n, LevelAccessor level, BlockPos pos, BlockPos np) {
        return connect(level, pos, s);
    }

    /**
     * Fermé : le tablier. Ouvert : seul le caisson (case du haut du tablier) et les montants des bords gardent une
     * forme ; les cases intermédiaires sont libres, sinon chaque case gardait un rebord qui bloquait le passage.
     */
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        VoxelShape[] sh = shapes(s.getValue(FACING), upOf(s));
        if (!s.getValue(OPEN)) return sh[0];
        VoxelShape out = s.getValue(UP) ? Shapes.empty() : sh[1];
        if (!s.getValue(LEFT)) out = Shapes.or(out, sh[2]);
        if (!s.getValue(RIGHT)) out = Shapes.or(out, sh[3]);
        return out;
    }

    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return s.getValue(OPEN); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) toggle(sl, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Un signal de redstone (bouton, levier) sur un rideau fait basculer tout son tablier. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean pw = level.hasNeighborSignal(pos);
        if (pw != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, pw), Block.UPDATE_CLIENTS);
            if (pw) toggle(sl, pos);
        }
    }

    /** Toutes les cases du même tablier (voisins de même sens, dans le plan de la vitre). */
    public static List<BlockPos> group(Level level, BlockPos start) {
        List<BlockPos> out = new ArrayList<>();
        BlockState s0 = level.getBlockState(start);
        if (!(s0.getBlock() instanceof ExteriorShutterBlock)) return out;
        Direction[] around = around(s0);
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(start.immutable()); seen.add(start.immutable());
        while (!q.isEmpty() && out.size() < MAX_GROUP) {
            BlockPos p = q.poll();
            out.add(p);
            for (Direction d : around) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.isLoaded(n) && same(level, n, s0)) q.add(n);
            }
        }
        return out;
    }

    /** Ouvre ou ferme tout le tablier ; renvoie le nouvel état (vrai = ouvert). */
    public static boolean toggle(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof ExteriorShutterBlock)) return false;
        Anim a = animOf(level, pos);
        return setOpen(level, pos, a != null ? !a.open : !s.getValue(OPEN));
    }

    /* ---------------- Animation : le tablier s'enroule vers le caisson (ou descend), un quart de case tous les 2 ticks. */

    private static final class Anim {
        final ServerLevel level; final List<BlockPos> group; final java.util.Set<BlockPos> members; final int y0, rows; final Direction up;
        boolean open; int edge; // bord bas du tablier, en quarts de case depuis le bas (0 = fermé, 4 × rangées = ouvert)
        Anim(ServerLevel level, List<BlockPos> g, boolean openNow) {
            this.level = level; this.group = g; this.members = new java.util.HashSet<>(g);
            this.up = upOf(level.getBlockState(g.get(0)));
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            for (BlockPos p : g) { lo = Math.min(lo, row(p)); hi = Math.max(hi, row(p)); }
            y0 = lo; rows = hi - lo + 1; edge = openNow ? 4 * rows : 0;
        }
        /** Rang le long de l'axe « haut » du tablier. */
        int row(BlockPos p) { return p.getX() * up.getStepX() + p.getY() * up.getStepY() + p.getZ() * up.getStepZ(); }
    }
    private static final List<Anim> ANIMS = new java.util.ArrayList<>();

    private static Anim animOf(ServerLevel level, BlockPos pos) {
        for (Anim a : ANIMS) if (a.level == level && a.members.contains(pos)) return a;
        return null;
    }

    public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        if (ANIMS.isEmpty() || e.getServer().getTickCount() % 2 != 0) return;
        for (java.util.Iterator<Anim> it = ANIMS.iterator(); it.hasNext(); ) {
            Anim a = it.next();
            a.edge += a.open ? 1 : -1;
            boolean done = a.open ? a.edge >= 4 * a.rows : a.edge <= 0;
            for (BlockPos p : a.group) {
                BlockState s = a.level.getBlockState(p);
                if (!(s.getBlock() instanceof ExteriorShutterBlock)) continue;
                int r = a.row(p) - a.y0;
                int cover = Math.max(0, Math.min(4, 4 * (r + 1) - a.edge));
                BlockState n = s.setValue(COVER, cover).setValue(OPEN, done && a.open);
                if (n != s) a.level.setBlock(p, n, done ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS);
            }
            if (done) {
                it.remove();
                a.level.playSound(null, a.group.get(0), a.open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 0.5F);
            }
        }
    }

    public static boolean setOpen(ServerLevel level, BlockPos pos, boolean open) {
        Anim a = animOf(level, pos);
        if (a == null) {
            List<BlockPos> g = group(level, pos);
            if (g.isEmpty()) return open;
            BlockState s0 = level.getBlockState(pos);
            if (s0.getValue(OPEN) == open && s0.getValue(COVER) == (open ? 0 : 4)) return open;
            a = new Anim(level, g, s0.getValue(OPEN));
            ANIMS.add(a);
            // Pendant le mouvement, le rideau compte comme fermé (forme, lumière).
            for (BlockPos p : g) {
                BlockState s = level.getBlockState(p);
                int cover = Math.max(0, Math.min(4, 4 * (a.row(p) - a.y0 + 1) - a.edge));
                BlockState n = s.setValue(OPEN, false).setValue(COVER, cover);
                if (n != s) level.setBlock(p, n, Block.UPDATE_ALL);
            }
        }
        if (a.open != open || a.edge == 0 || a.edge == 4 * a.rows)
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, open ? 0.7F : 0.55F);
        a.open = open;
        return open;
    }
}
