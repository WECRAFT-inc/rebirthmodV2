package fr.wecraft.rebirth.perimetre;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Une case de barrière : invisible, intouchable, pleine pour ce qui vient du dehors, vide pour l'équipage. */
public class ChampBlock extends Block {
    public ChampBlock(Properties p) { super(p); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return c instanceof EntityCollisionContext e && e.getEntity() != null && !Perimetres.passe(e.getEntity()) ? Shapes.block() : Shapes.empty(); }
    @Override protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
    @Nullable @Override public PathType getBlockPathType(BlockState s, BlockGetter l, BlockPos p, @Nullable Mob m) { return m != null && Perimetres.passe(m) ? PathType.OPEN : PathType.BLOCKED; }
    /** Une case oubliée (monde recollé, tronçon revenu après la coupure) s'efface d'elle-même. */
    @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (!Perimetres.get(l).garde(p)) l.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
}
