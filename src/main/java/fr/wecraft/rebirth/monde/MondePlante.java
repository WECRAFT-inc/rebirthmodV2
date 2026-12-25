package fr.wecraft.rebirth.monde;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Plante ou cristal d'un monde : deux plans croisés, posés sur n'importe quel sol, sous l'eau aussi. */
public class MondePlante extends Block implements Mondes.Vivant, SimpleWaterloggedBlock {
    public static final BooleanProperty EAU = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape FORME = Block.box(2, 0, 2, 14, 13, 14), RAS = Block.box(2, 0, 2, 14, 3, 14);
    private final Mondes.Bloc bloc;

    public MondePlante(BlockBehaviour.Properties p, Mondes.Bloc b) {
        super(b.k.equals("ras") ? p : p.offsetType(BlockBehaviour.OffsetType.XZ).dynamicShape());
        bloc = b;
        registerDefaultState(stateDefinition.any().setValue(EAU, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(EAU); }
    @Override public Mondes.Bloc bloc() { return bloc; }
    @Override protected FluidState getFluidState(BlockState s) { return s.getValue(EAU) ? Fluids.WATER.getSource(false) : super.getFluidState(s); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { Vec3 o = s.getOffset(l, p); return (bloc.k.equals("ras") ? RAS : FORME).move(o.x, o.y, o.z); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(EAU, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER); }
    @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { BlockState b = l.getBlockState(p.below()); return b.getBlock() instanceof MondeBloc || b.getBlock() instanceof MondeDecor.Matiere || b.isFaceSturdy(l, p.below(), Direction.UP); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return !s.getValue(EAU); }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) {
        if (s.getValue(EAU)) l.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(l));
        return d == Direction.DOWN && !canSurvive(s, l, p) ? (s.getValue(EAU) ? Blocks.WATER : Blocks.AIR).defaultBlockState() : super.updateShape(s, d, n, l, p, q);
    }

    /** Rose de verre : elle ne se cueille qu'à minuit. */
    @Override
    protected List<ItemStack> getDrops(BlockState s, LootParams.Builder b) {
        if (bloc.x.equals("rose") && !Mondes.cycle("minuit").actif(b.getLevel().getGameTime()) && Mondes.loi(b.getLevel()).equals("minuit")) return List.of();
        return super.getDrops(s, b);
    }

    @Override
    protected void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
        if (bloc.x.equals("eclat") && e instanceof LivingEntity v && !(e instanceof Bete) && e.tickCount % 12 == 0 && Math.hypot(e.getX() - e.xo, e.getZ() - e.zo) > 0.02) v.hurt(l.damageSources().cactus(), 1f);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) {
        if (!bloc.x.equals("pheromone")) return InteractionResult.PASS;
        if (pl instanceof ServerPlayer sp) { Lois.pheromone(sp); l.playSound(null, p, SoundEvents.FLOWERING_AZALEA_HIT, SoundSource.BLOCKS, 1f, 1.3f); }
        else for (int i = 0; i < 24; i++) l.addParticle(ParticleTypes.WAX_ON, pl.getX() + l.random.nextGaussian() * 0.4, pl.getY() + l.random.nextDouble() * 1.8, pl.getZ() + l.random.nextGaussian() * 0.4, 0, 0.02, 0);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        if (bloc.l > 0 && r.nextInt(14) == 0) l.addParticle(bloc.x.equals("rose") ? ParticleTypes.END_ROD : ParticleTypes.GLOW, p.getX() + 0.3 + r.nextDouble() * 0.4, p.getY() + 0.6, p.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.01, 0);
    }
}
