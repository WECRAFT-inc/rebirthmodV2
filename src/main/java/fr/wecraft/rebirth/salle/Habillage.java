package fr.wecraft.rebirth.salle;

import fr.wecraft.rebirth.chip.ShipLightBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Parois à grandes plaques, chemins de câbles et câbles pendants. */
public final class Habillage {
    private Habillage() {}
    /** Part de la plaque de 3 × 3 × 3 blocs montrée par ce bloc. */
    public static final IntegerProperty PX = IntegerProperty.create("px", 0, 2), PY = IntegerProperty.create("py", 0, 2), PZ = IntegerProperty.create("pz", 0, 2);

    private static BlockState tourne(BlockState s, Rotation r) {
        int n = switch (r) { case CLOCKWISE_90 -> 1; case CLOCKWISE_180 -> 2; case COUNTERCLOCKWISE_90 -> 3; default -> 0; };
        for (int i = 0; i < n; i++) { int x = s.getValue(PX), z = s.getValue(PZ); s = s.setValue(PX, 2 - z).setValue(PZ, x); }
        return s;
    }

    /** Un mur se raccorde d'abord aux murs, un sol aux sols, un plafond aux plafonds. */
    public enum Pan { MUR, SOL, PLAFOND }
    public interface Plaque { Pan pan(); }

    /** Ce que le voisin v, décalé de (dx, dy, dz), impose à cette case pour que la plaque continue. */
    private static int[] voisin(BlockState v, int dx, int dy, int dz) {
        if (!(v.getBlock() instanceof Plaque)) return null;
        return new int[]{Math.floorMod(v.getValue(PX) - dx, 3), v.hasProperty(PY) ? Math.floorMod(v.getValue(PY) - dy, 3) : -1, Math.floorMod(v.getValue(PZ) - dz, 3)};
    }
    /**
     * Place d'un bloc dans sa plaque. Il prolonge la plaque voisine : celle qu'on vise d'abord, puis celles qui le touchent, puis celles des
     * coins. Sans voisine, une plaque neuve commence ici, au coin bas et gauche tel que le voit celui qui pose. Accroupi : plaque neuve aussi.
     */
    static int[] phase(BlockPlaceContext c, Pan pan) {
        var l = c.getLevel(); BlockPos p = c.getClickedPos(); Direction d = c.getHorizontalDirection(), f = c.getClickedFace(), g = d.getCounterClockWise(); int[] r = {-1, -1, -1};
        if (!c.isSecondaryUseActive()) for (int tour = 0; tour < 6 && (r[0] < 0 || r[1] < 0 || r[2] < 0); tour++) {   // même pan puis tous, par la face visée, les faces, les coins
            boolean meme = tour < 3; int genre = tour % 3;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                int n = Math.abs(dx) + Math.abs(dy) + Math.abs(dz); if (n == 0 || (genre == 2 ? n < 2 : n > 1) || genre == 0 && (dx != -f.getStepX() || dy != -f.getStepY() || dz != -f.getStepZ())) continue;
                BlockState v = l.getBlockState(p.offset(dx, dy, dz)); if (!(v.getBlock() instanceof Plaque q) || meme && q.pan() != pan) continue; int[] w = voisin(v, dx, dy, dz);
                for (int k = 0; k < 3; k++) if (r[k] < 0 && w[k] >= 0) r[k] = w[k];
            }
        }
        // plaque neuve
        boolean ns = d.getAxis() == Direction.Axis.Z; int gauche = g.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : 2, fond = d.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : 2; if (pan != Pan.MUR) fond = 2 - fond;
        if (r[0] < 0) r[0] = ns ? gauche : fond; if (r[2] < 0) r[2] = ns ? fond : gauche; if (r[1] < 0) r[1] = pan != Pan.MUR ? 1 : f == Direction.DOWN ? 2 : 0;
        return r;
    }

    public static class Paroi extends Block implements Plaque {
        private final Pan pan;
        public Paroi(Properties p) { this(p, Pan.MUR); }
        public Paroi(Properties p, Pan pan) { super(p); this.pan = pan; registerDefaultState(stateDefinition.any().setValue(PX, 1).setValue(PY, 1).setValue(PZ, 1)); }
        @Override public Pan pan() { return pan; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PX, PY, PZ); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { int[] r = phase(c, pan); return defaultBlockState().setValue(PX, r[0]).setValue(PY, r[1]).setValue(PZ, r[2]); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return tourne(s, r); }
    }

    /** Plancher à ligne guide : la ligne va dans le sens de la marche, ou prolonge celle du voisin. */
    public static class Guide extends Paroi {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public Guide(Properties p) { super(p, Pan.SOL); registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(AXIS); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction.Axis a = c.getHorizontalDirection().getAxis(); if (!c.isSecondaryUseActive()) for (Direction d : Direction.Plane.HORIZONTAL) { BlockState v = c.getLevel().getBlockState(c.getClickedPos().relative(d)); if (v.is(this)) { a = v.getValue(AXIS); break; } }
            return super.getStateForPlacement(c).setValue(AXIS, a);
        }
        @Override protected BlockState rotate(BlockState s, Rotation r) { BlockState n = super.rotate(s, r); return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? n.cycle(AXIS) : n; }
    }

    /** Verrière : même plaque de 3 × 3, transparente ; le cadre ne court qu'à son pourtour. */
    public static class Vitre extends Paroi {
        public Vitre(Properties p) { super(p); }
        @Override protected boolean skipRendering(BlockState s, BlockState v, Direction d) { return v.is(this) || super.skipRendering(s, v, d); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }
        @Override protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    }

    /** Tournevis sur une paroi : toutes les plaques d'un seul tenant glissent d'un bloc, de côté, ou vers le haut si l'on est accroupi. */
    public static net.minecraft.world.InteractionResult decaler(net.minecraft.world.item.context.UseOnContext c) {
        var l = c.getLevel(); BlockPos p = c.getClickedPos(); var j = c.getPlayer(); if (j == null || !j.getAbilities().mayBuild) return net.minecraft.world.InteractionResult.PASS; if (l.isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        Pan pan = ((Plaque) l.getBlockState(p).getBlock()).pan(); Direction.Axis a = j.isShiftKeyDown() ? pan == Pan.MUR ? Direction.Axis.Y : j.getDirection().getAxis() : j.getDirection().getClockWise().getAxis(); IntegerProperty q = a == Direction.Axis.X ? PX : a == Direction.Axis.Y ? PY : PZ;
        java.util.Set<BlockPos> vus = new java.util.HashSet<>(); java.util.ArrayDeque<BlockPos> file = new java.util.ArrayDeque<>(); file.add(p); vus.add(p);
        while (!file.isEmpty() && vus.size() < 4096) { BlockPos e = file.poll(); for (Direction d : Direction.values()) { BlockPos n = e.relative(d); if (l.isLoaded(n) && l.getBlockState(n).getBlock() instanceof Plaque v && v.pan() == pan && vus.add(n.immutable())) file.add(n.immutable()); } }
        for (BlockPos e : vus) { BlockState s = l.getBlockState(e); if (s.hasProperty(q)) l.setBlock(e, s.setValue(q, (s.getValue(q) + 1) % 3), net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE); }
        l.playSound(null, p, net.minecraft.sounds.SoundEvents.COPPER_BULB_TURN_ON, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 0.8f);
        j.displayClientMessage(net.minecraft.network.chat.Component.literal(vus.size() + " blocs décalés d'un cran" + (a == Direction.Axis.Y ? " vers le bas" : "") + "."), true); return net.minecraft.world.InteractionResult.CONSUME;
    }

    /** Ligne de lumière prise dans la paroi, ou plafond lumineux : même comportement que l'éclairage de bord (cycle, alertes, coupures). */
    public static class ParoiEclairee extends ShipLightBlock implements Plaque {
        private final Pan pan;
        public ParoiEclairee(Properties p) { this(p, Pan.MUR); }
        public ParoiEclairee(Properties p, Pan pan) { super(p); this.pan = pan; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(AMBIANCE, Ambiance.JOUR).setValue(PX, 1).setValue(PZ, 1)); }
        @Override public Pan pan() { return pan; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(PX, PZ); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { int[] r = phase(c, pan); return super.getStateForPlacement(c).setValue(PX, r[0]).setValue(PZ, r[2]); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.block(); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return tourne(s, r).setValue(FACING, r.rotate(s.getValue(FACING))); }
    }

    public static class CheminDeCables extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape X = Block.box(0, 8, 2, 16, 16, 14), Z = Block.box(2, 8, 0, 14, 16, 16);
        public CheminDeCables(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(AXIS, c.getHorizontalDirection().getAxis()); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(AXIS) == Direction.Axis.X ? X : Z; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? s.cycle(AXIS) : s; }
    }

    public static class CablesPendants extends Block {
        private static final VoxelShape F = Block.box(3, 0, 3, 13, 16, 13);
        public CablesPendants(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    }
}
